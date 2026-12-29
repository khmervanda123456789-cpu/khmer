const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = nowPast();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("questions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_1")
      .set({
        categorySlug: "vocab",
        difficulty: "BEGINNER",
        promptKo: "사과",
        promptKm: "តើពាក្យនេះមានន័យយ៉ាងណា?",
        options: ["ផ្លែប៉ោម", "ចេក", "ទឹក", "នំប៉័ង"],
        correctIndex: 0,
        explanationKm: "사과 មានន័យថាផ្លែប៉ោម។",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("User profile create, partial update, immutable checks, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Sokha",
      dailyWordGoal: 20,
      dailyQuestionGoal: 20,
      todayQuestionsDone: 0,
      todayWordsDone: 0,
      lastActivityDate: "2026-12-28",
      seedVersion: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving userId & createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWordGoal: 30,
      todayQuestionsDone: 10,
      updatedAt: nowPast(),
    })
  );

  // Reject mutating createdAt or injecting ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWordGoal: 25,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user denial & no root list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijack",
      updatedAt: nowPast(),
    })
  );
});

test("Categories CRUD aligns with Kotlin model without @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  // Empty list query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_vocab")
      .set({
        slug: "vocab",
        nameKm: "វាក្យសព្ទ",
        nameKo: "어휘",
        descriptionKm: "ពាក្យសំខាន់ៗសម្រាប់ការងារ",
        iconKey: "book",
        sortOrder: 0,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_bad")
      .set({
        id: "cat_bad",
        slug: "bad",
        nameKm: "តេស្ត",
        nameKo: "테스트",
        iconKey: "star",
        sortOrder: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );
});

test("Questions CRUD, bounds validation, and media fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_001")
      .set({
        categorySlug: "listening",
        difficulty: "INTERMEDIATE",
        promptKo: "다음을 듣고 알맞은 대답을 고르십시오.",
        promptKm: "សូមស្តាប់ហើយជ្រើសរើសចម្លើយត្រឹមត្រូវ។",
        options: ["네, 알겠습니다.", "아니요, 갑니다.", "사과입니다.", "내일입니다."],
        correctIndex: 0,
        explanationKm: "នៅពេលគេណែនាំ គួរឆ្លើយថា 네, 알겠습니다។",
        audioTextKo: "작업이 끝나면 도구를 정리해 주세요.",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Partial update with optional imageUri
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_001")
      .update({
        correctIndex: 1,
        imageUri: "/data/user/0/com.aistudio.epstopik.khkrbz/files/media/img1.jpg",
        updatedAt: nowPast(),
      })
  );

  // Reject invalid options count or out-of-range correctIndex
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_bad_opts")
      .set({
        categorySlug: "vocab",
        difficulty: "BEGINNER",
        promptKo: "가다",
        promptKm: "ជ្រើសរើស",
        options: ["ទៅ", "មក"],
        correctIndex: 0,
        explanationKm: "ខុសចំនួនជម្រើស",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_bad_idx")
      .set({
        categorySlug: "vocab",
        difficulty: "BEGINNER",
        promptKo: "가다",
        promptKm: "ជ្រើសរើស",
        options: ["ទៅ", "មក", "ញ៉ាំ", "ដេក"],
        correctIndex: 4,
        explanationKm: "សន្ទស្សន៍ខុស",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Vocabulary, vocabProgress, and immutable examResults", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("v_001")
      .set({
        korean: "안전모",
        khmer: "មួកសុវត្ថិភាព",
        romanization: "anjeonmo",
        pronunciationKm: "អានជន់ម៉ូ",
        exampleKo: "작업할 때 안전모를 써야 합니다.",
        exampleKm: "ពេលធ្វើការត្រូវពាក់មួកសុវត្ថិភាព។",
        topic: "សុវត្ថិភាព",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabProgress")
      .doc("v_001")
      .set({
        vocabId: "v_001",
        favorite: true,
        learned: false,
        reviewCount: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject mismatched vocabId
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabProgress")
      .doc("v_002")
      .set({
        vocabId: "v_001",
        favorite: true,
        learned: false,
        reviewCount: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Create immutable examResult
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examResults")
      .doc("res_001")
      .set({
        mode: "MOCK",
        titleKm: "ប្រឡងសាកល្បង EPS-TOPIK (20 សំណួរ)",
        categoryFilter: "all",
        totalQuestions: 20,
        correctCount: 17,
        percentage: 85,
        elapsedSeconds: 840,
        durationSeconds: 1500,
        categoryCorrect: { vocab: 5, grammar: 4, reading: 4, listening: 4 },
        categoryTotal: { vocab: 5, grammar: 5, reading: 5, listening: 5 },
        wrongQuestionIds: ["q_002", "q_007", "q_018"],
        createdAt: ts,
      })
  );

  // Exam results cannot be updated (immutable score record)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examResults")
      .doc("res_001")
      .update({ percentage: 100 })
  );

  // Cross-user exam result list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("examResults").get()
  );
});
