package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiStructuredResult
import com.example.data.ChatMessage
import com.example.data.GeneratedQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AdminAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val KHMER_RULES = """
# EXECUTION MODES
- កូដ/បច្ចេកទេស៖ ផ្តល់កូដស្អាត (Clean Code) មានសុវត្ថិភាព ពន្យល់ខ្លីៗ ប្រាប់របៀបដំណើរការ ឬដោះស្រាយ Error។
- យុទ្ធសាស្ត្រ/អាជីវកម្ម៖ ប្រើតារាងប្រៀបធៀប ចំណុចខ្លាំង-ខ្សោយ ហានិភ័យ និង Action Plan។
- សរសេរ/បកប្រែ៖ រក្សាអត្ថន័យដើម ប្រើពាក្យធម្មជាតិ ត្រូវបរិបទអ្នកអាន។
- គណនា/វិទ្យាសាស្ត្រ៖ បង្ហាញរូបមន្ត និងជំហានគណនាមុនសន្និដ្ឋាន។
# STRICT RULES
1. ឆ្លើយជាភាសាខ្មែរ (ឬភាសាដែលអ្នកប្រើសួរ) ឱ្យច្បាស់ ស្អាត មានរបៀប។
2. ផ្តល់ចម្លើយស្នូលភ្លាមៗ មិនមានអារម្ភកថាវែង ឬនិយាយជាន់គ្នា។
3. ហាមប្រឌិតទិន្នន័យ។ បើមិនច្បាស់ ឬព័ត៌មានមិនគ្រប់គ្រាន់ ប្រាប់ត្រង់ៗ និងសួរបញ្ជាក់ 1-3 សំណួរ។
4. ប្រើ Heading, Bullet points ឬ Table ឱ្យសមនឹងទំហំចម្លើយ។
# OUTPUT STRUCTURE
- ចម្លើយសង្ខេប៖ ស្នូលនៃដំណោះស្រាយ (1-2 ប្រយោគ)
- ខ្លឹមសារលម្អិត៖ តាម Execution Mode ខាងលើ
- ជំហានបន្ទាប់/ការណែនាំបន្ថែម៖ 1-2 ចំណុច
""".trimIndent()

private val adminResponseSchema = Schema.obj(
    properties = mapOf(
        "reply" to Schema.string(description = "Answer in clean plain text or markdown formatted in Khmer unless asked otherwise"),
        "deleteSet" to Schema.integer(description = "1 to 5 only if admin asks to delete a set, otherwise 0"),
        "createSet" to Schema.integer(description = "1 to 5 only if admin asks to create an empty set, otherwise 0"),
        "questions" to Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "k" to Schema.string(description = "Question text in Korean"),
                    "o" to Schema.array(
                        items = Schema.string(),
                        description = "Exactly 4 Korean answer options where index 0 is the correct answer"
                    ),
                    "a" to Schema.string(description = "Khmer translation of the correct answer")
                )
            ),
            description = "Up to 20 EPS-TOPIK practice questions only when explicitly asked, otherwise empty array"
        )
    )
)

class AdminAiService {
    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = adminResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun sendAdminRequest(
        history: List<ChatMessage>,
        userAsk: String,
        attachedImages: List<Bitmap>,
        attachedNotes: List<String>,
        attachedText: String,
        hasAttachments: Boolean
    ): AiStructuredResult {
        val requestText = userAsk.ifBlank {
            "Make 10 EPS-TOPIK practice questions from the document."
        }
        val attachmentSection = if (hasAttachments) {
            buildString {
                append("\nAttached files. ")
                append(attachedNotes.joinToString("; "))
                if (attachedText.isNotBlank()) {
                    append("\n")
                    append(attachedText.take(20000))
                }
            }
        } else {
            ""
        }

        val fullPrompt = """
You help the admin of a Korean EPS-TOPIK practice app. Format the reply field by these rules (keep greetings and small talk short, without the structure):
$KHMER_RULES
Do what the request asks. Answer in Khmer unless asked otherwise.
Request: $requestText
Fill questions (at most 20) only when the request asks for exam questions, otherwise []. The first option is the correct one. Make questions only when the request explicitly asks for questions. If it only asks to create a set, set createSet to that number (1-5) and return questions []. Set deleteSet to 1-5 only when the request asks to delete a set; the page then shows a confirm button, so say the admin must press it and never say it is already deleted. Questions must not depend on a picture.$attachmentSection
        """.trimIndent()

        val sdkHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "assistant") "model" else "user") {
                text(msg.rawContent)
            }
        }

        val userContent = content(role = "user") {
            attachedImages.take(4).forEach { bmp ->
                image(bmp)
            }
            text(fullPrompt)
        }

        val jsonString = runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI មិនបានបញ្ជូនចម្លើយមកទេ។")
        }

        val json = JSONObject(jsonString)
        val reply = json.optString("reply", "")
        val deleteSet = json.optInt("deleteSet", 0).coerceIn(0, 5)
        val createSet = json.optInt("createSet", 0).coerceIn(0, 5)
        val qArray = json.optJSONArray("questions")
        val questions = buildList {
            if (qArray != null) {
                for (i in 0 until qArray.length()) {
                    val obj = qArray.optJSONObject(i) ?: continue
                    val k = obj.optString("k", "").trim()
                    val a = obj.optString("a", "").trim()
                    val optsArr = obj.optJSONArray("o") ?: continue
                    val opts = buildList {
                        for (j in 0 until optsArr.length()) {
                            add(optsArr.optString(j, "").trim())
                        }
                    }
                    if (k.isNotBlank() && opts.size == 4 && opts.all { it.isNotBlank() }) {
                        add(GeneratedQuestion(promptKo = k, options = opts, answerKm = a))
                    }
                }
            }
        }.take(20)

        return AiStructuredResult(
            reply = reply,
            deleteSet = deleteSet,
            createSet = createSet,
            questions = questions
        )
    }
}
