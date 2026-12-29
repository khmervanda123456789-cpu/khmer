package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AdminAiService
import com.example.data.ActiveExamQuestion
import com.example.data.AiStructuredResult
import com.example.data.AiUiState
import com.example.data.AppScreen
import com.example.data.BuiltInSets
import com.example.data.ChatMessage
import com.example.data.ExamAttempt
import com.example.data.ExamQuestion
import com.example.data.GeneratedQuestion
import com.example.data.LocalStore
import com.example.data.QuestionMedia
import com.example.data.UserAccount
import com.example.media.AttachmentProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "UbtViewModel"
private const val ADMIN_PASSWORD = "1030"

data class UbtUiState(
    val screen: AppScreen = AppScreen.SPLASH,
    val showAdminPasswordBox: Boolean = false,
    val adminPasswordError: String = "",
    val loginError: String = "",
    val currentUserKey: String? = null,
    val currentUserName: String = "",
    val accounts: Map<String, UserAccount> = emptyMap(),
    val customQuestions: List<ExamQuestion> = emptyList(),
    val emptySetMarks: Set<Int> = emptySet(),
    // Exam state
    val activeSetNumber: Int = 1,
    val examQuestions: List<ActiveExamQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val showTranslation: Boolean = false,
    val confirmSubmit: Boolean = false,
    val remainingSeconds: Int = 0,
    val ttsErrorMessage: String = "",
    // Result state
    val lastScore: Int = 0,
    val lastCorrectCount: Int = 0,
    val showReview: Boolean = false,
    val resultAnimationKey: Int = 0,
    // Admin add question state
    val adminSelectedSet: Int = 1,
    val adminStatusMessage: String = "",
    val adminSaving: Boolean = false,
    // Admin AI chat state
    val chatHistory: List<ChatMessage> = emptyList(),
    val aiUiState: AiUiState = AiUiState.Idle,
    val pendingAiQuestions: List<GeneratedQuestion> = emptyList(),
    val pendingDeleteSet: Int = 0,
    val aiStatusMessage: String = "",
    val aiAttachedUris: List<Uri> = emptyList(),
    val aiAttachedNames: List<String> = emptyList(),
    val aiPdfStartPage: String = "1"
) {
    fun questionsForSet(setNumber: Int): List<ExamQuestion> {
        return BuiltInSets.getBuiltInSet(setNumber) + customQuestions.filter { it.setNumber == setNumber }
    }

    fun customQuestionsForSet(setNumber: Int): List<ExamQuestion> {
        return customQuestions.filter { it.setNumber == setNumber }
    }

    val currentUserHistory: List<ExamAttempt>
        get() = currentUserKey?.let { accounts[it]?.history }.orEmpty()

    val currentActiveQuestion: ActiveExamQuestion?
        get() = examQuestions.getOrNull(currentQuestionIndex)

    val answeredCount: Int
        get() = examQuestions.count { it.selectedOption != null }
}

class UbtViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LocalStore(application.applicationContext)
    private val aiService = AdminAiService()

    private val _uiState = MutableStateFlow(
        UbtUiState(
            accounts = store.loadAccounts(),
            customQuestions = store.loadCustomQuestions(),
            emptySetMarks = store.loadEmptySetMarks(),
            chatHistory = store.loadChatHistory()
        )
    )
    val uiState: StateFlow<UbtUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var examEndTimeMillis: Long = 0L

    fun onToggleAdminPasswordBox() {
        _uiState.update {
            it.copy(
                showAdminPasswordBox = !it.showAdminPasswordBox,
                adminPasswordError = ""
            )
        }
    }

    fun onSubmitAdminPassword(password: String) {
        if (password == ADMIN_PASSWORD) {
            _uiState.update {
                it.copy(
                    screen = AppScreen.ADMIN,
                    showAdminPasswordBox = false,
                    adminPasswordError = "",
                    adminStatusMessage = ""
                )
            }
        } else {
            _uiState.update {
                it.copy(adminPasswordError = "ពាក្យសម្ងាត់មិនត្រឹមត្រូវ")
            }
        }
    }

    fun onGoToLogin() {
        _uiState.update {
            it.copy(
                screen = AppScreen.LOGIN,
                loginError = "",
                showAdminPasswordBox = false
            )
        }
    }

    fun onLoginOrRegister(rawName: String, pin: String) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(loginError = "សូមបញ្ចូលឈ្មោះ") }
            return
        }
        if (pin.length < 4) {
            _uiState.update { it.copy(loginError = "លេខសម្ងាត់ត្រូវមាន 4 ខ្ទង់ឡើង") }
            return
        }
        val key = "u:$name"
        val currentAccounts = _uiState.value.accounts.toMutableMap()
        val existing = currentAccounts[key]
        if (existing != null && existing.pin != pin) {
            _uiState.update { it.copy(loginError = "លេខសម្ងាត់មិនត្រឹមត្រូវ") }
            return
        }
        if (existing == null) {
            currentAccounts[key] = UserAccount(name = name, pin = pin, history = emptyList())
            store.saveAccounts(currentAccounts)
        }
        _uiState.update {
            it.copy(
                accounts = currentAccounts,
                currentUserKey = key,
                currentUserName = name,
                loginError = "",
                screen = AppScreen.HOME
            )
        }
    }

    fun onLogout() {
        stopTimer()
        _uiState.update {
            it.copy(
                currentUserKey = null,
                currentUserName = "",
                screen = AppScreen.SPLASH,
                showAdminPasswordBox = false,
                adminPasswordError = ""
            )
        }
    }

    fun onBackFromSubScreen() {
        stopTimer()
        val s = _uiState.value
        val next = when (s.screen) {
            AppScreen.LOGIN -> AppScreen.SPLASH
            AppScreen.ADMIN -> if (s.currentUserKey != null) AppScreen.HOME else AppScreen.SPLASH
            AppScreen.EXAM, AppScreen.RESULT -> if (s.currentUserKey != null) AppScreen.HOME else AppScreen.SPLASH
            AppScreen.HOME -> AppScreen.SPLASH
            AppScreen.SPLASH -> AppScreen.SPLASH
        }
        _uiState.update { it.copy(screen = next, confirmSubmit = false, ttsErrorMessage = "") }
    }

    fun onStartSet(setNumber: Int) {
        val pool = _uiState.value.questionsForSet(setNumber)
        if (pool.isEmpty()) return
        val activeList = pool.shuffled().map { q ->
            ActiveExamQuestion(
                question = q,
                correctOption = q.options.first(),
                shuffledOptions = q.options.shuffled(),
                selectedOption = null
            )
        }
        val durationSec = activeList.size * 90
        examEndTimeMillis = System.currentTimeMillis() + durationSec * 1000L
        _uiState.update {
            it.copy(
                activeSetNumber = setNumber,
                examQuestions = activeList,
                currentQuestionIndex = 0,
                showTranslation = false,
                confirmSubmit = false,
                remainingSeconds = durationSec,
                ttsErrorMessage = "",
                screen = AppScreen.EXAM
            )
        }
        startTimer()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                val left = max(0, ceil((examEndTimeMillis - System.currentTimeMillis()) / 1000.0).toInt())
                _uiState.update { it.copy(remainingSeconds = left) }
                if (left <= 0) {
                    finishExam()
                    break
                }
                delay(500L)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun onSelectOption(option: String) {
        _uiState.update { state ->
            val idx = state.currentQuestionIndex
            val updated = state.examQuestions.mapIndexed { i, q ->
                if (i == idx) q.copy(selectedOption = option) else q
            }
            state.copy(examQuestions = updated, confirmSubmit = false)
        }
    }

    fun onGoToQuestion(index: Int) {
        val clamped = index.coerceIn(0, max(0, _uiState.value.examQuestions.lastIndex))
        _uiState.update {
            it.copy(
                currentQuestionIndex = clamped,
                confirmSubmit = false,
                ttsErrorMessage = ""
            )
        }
    }

    fun onToggleTranslation() {
        _uiState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun onSetTtsError(msg: String) {
        _uiState.update { it.copy(ttsErrorMessage = msg) }
    }

    fun onSubmitExamClick() {
        if (_uiState.value.confirmSubmit) {
            finishExam()
        } else {
            _uiState.update { it.copy(confirmSubmit = true) }
        }
    }

    fun finishExam() {
        stopTimer()
        val state = _uiState.value
        val total = state.examQuestions.size
        if (total == 0) {
            _uiState.update { it.copy(screen = AppScreen.HOME) }
            return
        }
        val correctCount = state.examQuestions.count { it.selectedOption == it.correctOption }
        val score = ((correctCount.toDouble() / total.toDouble()) * 100.0).roundToInt()

        val userKey = state.currentUserKey
        val accountsCopy = state.accounts.toMutableMap()
        if (userKey != null) {
            val acc = accountsCopy[userKey]
            if (acc != null) {
                val dateStr = SimpleDateFormat("dd/MM/yyyy, HH:mm:ss", Locale.UK).format(Date())
                val newHistory = (listOf(ExamAttempt(dateStr, score, 100, state.activeSetNumber)) + acc.history).take(20)
                accountsCopy[userKey] = acc.copy(history = newHistory)
                store.saveAccounts(accountsCopy)
            }
        }

        _uiState.update {
            it.copy(
                accounts = accountsCopy,
                lastScore = score,
                lastCorrectCount = correctCount,
                showReview = false,
                confirmSubmit = false,
                resultAnimationKey = it.resultAnimationKey + 1,
                screen = AppScreen.RESULT
            )
        }
    }

    fun onToggleReview() {
        _uiState.update { it.copy(showReview = !it.showReview) }
    }

    fun onReturnHome() {
        stopTimer()
        _uiState.update { it.copy(screen = AppScreen.HOME, showReview = false) }
    }

    fun onRetryExam() {
        onStartSet(_uiState.value.activeSetNumber)
    }

    // ---------------- Admin Manual Question CRUD ----------------

    fun onAdminSelectSet(setNumber: Int) {
        _uiState.update { it.copy(adminSelectedSet = setNumber.coerceIn(1, 5)) }
    }

    fun onSaveManualQuestion(
        promptKo: String,
        options: List<String>,
        answerKm: String,
        imageUri: Uri?,
        onSuccessClear: () -> Unit
    ) {
        val cleanPrompt = promptKo.trim()
        val cleanOpts = options.map { it.trim() }
        if (cleanPrompt.isEmpty() || cleanOpts.size != 4 || cleanOpts.any { it.isEmpty() } || cleanOpts.toSet().size < 4) {
            _uiState.update { it.copy(adminStatusMessage = "សូមបំពេញសំណួរ និងចម្លើយ 4 ផ្សេងគ្នា។") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminSaving = true, adminStatusMessage = "កំពុងរក្សាទុក...") }
            try {
                val imgPath = if (imageUri != null) {
                    store.savePickedQuestionImage(imageUri)
                } else {
                    ""
                }
                val newQ = ExamQuestion(
                    id = "q${System.currentTimeMillis()}",
                    setNumber = _uiState.value.adminSelectedSet,
                    promptKo = cleanPrompt,
                    translationKm = "អានសំណួរ ហើយជ្រើសរើសចម្លើយត្រឹមត្រូវ។",
                    answerExplanationKm = answerKm.trim(),
                    options = cleanOpts,
                    media = if (imgPath.isNotEmpty()) QuestionMedia.FileImage(imgPath) else QuestionMedia.None,
                    isCustom = true
                )
                val updated = _uiState.value.customQuestions + newQ
                store.saveCustomQuestions(updated)
                val updatedMarks = _uiState.value.emptySetMarks - newQ.setNumber
                store.saveEmptySetMarks(updatedMarks)
                _uiState.update {
                    it.copy(
                        customQuestions = updated,
                        emptySetMarks = updatedMarks,
                        adminSaving = false,
                        adminStatusMessage = "✓ បានរក្សាទុក"
                    )
                }
                onSuccessClear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving question", e)
                _uiState.update {
                    it.copy(
                        adminSaving = false,
                        adminStatusMessage = "រក្សាទុកមិនបាន៖ ${e.localizedMessage ?: "Error"}"
                    )
                }
            }
        }
    }

    fun onDeleteSingleQuestion(questionId: String) {
        val current = _uiState.value.customQuestions
        val target = current.firstOrNull { it.id == questionId }
        if (target?.media is QuestionMedia.FileImage) {
            store.deleteImageFile(target.media.path)
        }
        val updated = current.filterNot { it.id == questionId }
        store.saveCustomQuestions(updated)
        _uiState.update {
            it.copy(customQuestions = updated, adminStatusMessage = "✓ បានលុបសំណួរ")
        }
    }

    fun onDeleteAllInSet(setNumber: Int) {
        val current = _uiState.value.customQuestions
        current.filter { it.setNumber == setNumber }.forEach { q ->
            if (q.media is QuestionMedia.FileImage) {
                store.deleteImageFile(q.media.path)
            }
        }
        val updated = current.filterNot { it.setNumber == setNumber }
        val updatedMarks = _uiState.value.emptySetMarks - setNumber
        store.saveCustomQuestions(updated)
        store.saveEmptySetMarks(updatedMarks)
        _uiState.update {
            it.copy(
                customQuestions = updated,
                emptySetMarks = updatedMarks,
                pendingDeleteSet = if (it.pendingDeleteSet == setNumber) 0 else it.pendingDeleteSet,
                adminStatusMessage = "✓ បានលុប Set $setNumber"
            )
        }
    }

    // ---------------- Admin AI Chat ----------------

    fun onAiAttachmentsPicked(uris: List<Uri>) {
        val ctx = getApplication<Application>().applicationContext
        val names = uris.map { AttachmentProcessor.queryDisplayName(ctx, it) }
        _uiState.update {
            it.copy(aiAttachedUris = uris, aiAttachedNames = names)
        }
    }

    fun onClearAiAttachments() {
        _uiState.update { it.copy(aiAttachedUris = emptyList(), aiAttachedNames = emptyList()) }
    }

    fun onAiPdfStartPageChanged(value: String) {
        _uiState.update { it.copy(aiPdfStartPage = value.filter { ch -> ch.isDigit() }) }
    }

    fun onClearChat() {
        store.saveChatHistory(emptyList())
        _uiState.update {
            it.copy(
                chatHistory = emptyList(),
                pendingAiQuestions = emptyList(),
                pendingDeleteSet = 0,
                aiStatusMessage = "",
                aiUiState = AiUiState.Idle
            )
        }
    }

    fun onSendAiPrompt(rawAsk: String, onClearInput: () -> Unit) {
        val ask = rawAsk.trim()
        val uris = _uiState.value.aiAttachedUris
        val names = _uiState.value.aiAttachedNames
        if (ask.isEmpty() && uris.isEmpty()) {
            _uiState.update { it.copy(aiStatusMessage = "សូមសរសេរអ្វីដែលអ្នកចង់បានសិន។") }
            return
        }

        // Auto-detect target Set from Khmer/English digits (matching HTML regex)
        val setMatch = Regex("(?:set|សិត|សេត)\\s*([1-5១-៥])", RegexOption.IGNORE_CASE).find(ask)
        if (setMatch != null) {
            val ch = setMatch.groupValues[1]
            val khIdx = "១២៣៤៥".indexOf(ch)
            val parsedSet = if (khIdx >= 0) khIdx + 1 else ch.toIntOrNull() ?: _uiState.value.adminSelectedSet
            _uiState.update { it.copy(adminSelectedSet = parsedSet.coerceIn(1, 5)) }
        }

        viewModelScope.launch {
            var elapsed = 0
            val tickerJob = launch {
                while (true) {
                    delay(1000L)
                    elapsed += 1
                    _uiState.update {
                        it.copy(
                            aiUiState = AiUiState.Loading(elapsed),
                            aiStatusMessage = "AI កំពុងគិត... $elapsed វិនាទី (សូមកុំចាកចេញ)"
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    aiUiState = AiUiState.Loading(0),
                    aiStatusMessage = "កំពុងដំណើរការ...",
                    pendingAiQuestions = emptyList(),
                    pendingDeleteSet = 0
                )
            }

            val bitmapsToRecycle = mutableListOf<Bitmap>()
            try {
                val ctx = getApplication<Application>().applicationContext
                val pdfStart = _uiState.value.aiPdfStartPage.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val notes = mutableListOf<String>()
                val textBuilder = StringBuilder()

                for (uri in uris) {
                    val processed = AttachmentProcessor.processUri(ctx, uri, pdfStart)
                    notes.add(processed.note)
                    if (processed.textContent.isNotEmpty()) {
                        textBuilder.append(processed.textContent)
                    }
                    bitmapsToRecycle.addAll(processed.images)
                }

                val attachedImages = bitmapsToRecycle.take(4)
                if (bitmapsToRecycle.size > 4) {
                    notes.add("only the first 4 images were attached")
                }

                val result: AiStructuredResult = aiService.sendAdminRequest(
                    history = _uiState.value.chatHistory,
                    userAsk = ask,
                    attachedImages = attachedImages,
                    attachedNotes = notes,
                    attachedText = textBuilder.toString(),
                    hasAttachments = uris.isNotEmpty()
                )

                val userDisplay = buildString {
                    if (names.isNotEmpty()) {
                        append("📎 ${names.joinToString(", ")}\n")
                    }
                    append(ask.ifEmpty { "(files)" })
                }
                val assistantDisplay = result.reply.ifBlank {
                    "បានបង្កើត ${result.questions.size} សំណួរ"
                }

                val updatedHistory = (
                    _uiState.value.chatHistory + listOf(
                        ChatMessage("user", ask.ifEmpty { "(files)" }, userDisplay),
                        ChatMessage("assistant", assistantDisplay, assistantDisplay)
                    )
                    ).takeLast(20)
                store.saveChatHistory(updatedHistory)

                var statusMsg = if (result.questions.isNotEmpty()) {
                    "បាន ${result.questions.size} សំណួរ។ ពិនិត្យចម្លើយ រួចរក្សាទុក។"
                } else {
                    ""
                }

                var updatedMarks = _uiState.value.emptySetMarks
                if (result.createSet in 1..5) {
                    updatedMarks = updatedMarks + result.createSet
                    store.saveEmptySetMarks(updatedMarks)
                    statusMsg = "✓ បានបង្កើត Set ${result.createSet}"
                }

                _uiState.update {
                    it.copy(
                        chatHistory = updatedHistory,
                        emptySetMarks = updatedMarks,
                        pendingAiQuestions = result.questions,
                        pendingDeleteSet = if (result.deleteSet in 1..5) result.deleteSet else 0,
                        aiAttachedUris = emptyList(),
                        aiAttachedNames = emptyList(),
                        aiStatusMessage = statusMsg,
                        aiUiState = AiUiState.Success(result)
                    )
                }
                onClearInput()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                val msg = "មានបញ្ហា៖ ការភ្ជាប់ទៅ AI យូរពេក។ សូមព្យាយាមម្តងទៀត។"
                _uiState.update { it.copy(aiUiState = AiUiState.Error(msg), aiStatusMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Admin AI request failed", e)
                val msg = "មានបញ្ហា៖ ${e.localizedMessage ?: "មិនអាចភ្ជាប់ AI បានទេ"}"
                _uiState.update { it.copy(aiUiState = AiUiState.Error(msg), aiStatusMessage = msg) }
            } finally {
                tickerJob.cancel()
                bitmapsToRecycle.forEach { bmp ->
                    runCatching { if (!bmp.isRecycled) bmp.recycle() }
                }
            }
        }
    }

    fun onSaveAllAiQuestions() {
        val pending = _uiState.value.pendingAiQuestions
        if (pending.isEmpty()) return
        val targetSet = _uiState.value.adminSelectedSet
        val now = System.currentTimeMillis()
        val newItems = pending.mapIndexed { idx, g ->
            ExamQuestion(
                id = "q${now}_$idx",
                setNumber = targetSet,
                promptKo = g.promptKo,
                translationKm = "អានសំណួរ ហើយជ្រើសរើសចម្លើយត្រឹមត្រូវ។",
                answerExplanationKm = g.answerKm,
                options = g.options,
                media = QuestionMedia.None,
                isCustom = true
            )
        }
        val updated = _uiState.value.customQuestions + newItems
        val updatedMarks = _uiState.value.emptySetMarks - targetSet
        store.saveCustomQuestions(updated)
        store.saveEmptySetMarks(updatedMarks)
        val totalCount = BuiltInSets.getBuiltInSet(targetSet).size + updated.count { it.setNumber == targetSet }
        _uiState.update {
            it.copy(
                customQuestions = updated,
                emptySetMarks = updatedMarks,
                pendingAiQuestions = emptyList(),
                aiStatusMessage = "✓ បានរក្សាទុកចូល Set $targetSet។ ឥឡូវ Set $targetSet មាន $totalCount សំណួរ។ ចុច «ត្រឡប់ក្រោយ» ដើម្បីមើល។"
            )
        }
    }

    override fun onCleared() {
        stopTimer()
        super.onCleared()
    }
}
