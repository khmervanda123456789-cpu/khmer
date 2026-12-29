package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class LocalStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val imageDir = File(context.filesDir, "question_images").apply { mkdirs() }

    fun loadAccounts(): Map<String, UserAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, UserAccount>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.getJSONObject(key)
                val pin = obj.optString("p", "")
                val name = key.removePrefix("u:")
                val historyArr = obj.optJSONArray("h") ?: JSONArray()
                val history = buildList {
                    for (i in 0 until historyArr.length()) {
                        val h = historyArr.optJSONObject(i) ?: continue
                        add(
                            ExamAttempt(
                                dateText = h.optString("d", ""),
                                score = h.optInt("s", 0),
                                maxScore = h.optInt("m", 100),
                                setNumber = h.optInt("n", 1)
                            )
                        )
                    }
                }
                result[key] = UserAccount(name = name, pin = pin, history = history)
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveAccounts(accounts: Map<String, UserAccount>) {
        val root = JSONObject()
        accounts.forEach { (key, account) ->
            val hArr = JSONArray()
            account.history.take(20).forEach { attempt ->
                hArr.put(
                    JSONObject().apply {
                        put("d", attempt.dateText)
                        put("s", attempt.score)
                        put("m", attempt.maxScore)
                        put("n", attempt.setNumber)
                    }
                )
            }
            root.put(
                key,
                JSONObject().apply {
                    put("p", account.pin)
                    put("h", hArr)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, root.toString()).apply()
    }

    fun loadCustomQuestions(): List<ExamQuestion> {
        val raw = prefs.getString(KEY_CUSTOM_QUESTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val setNum = obj.optInt("set", 1).coerceIn(1, 5)
                    val prompt = obj.optString("k", "")
                    val answer = obj.optString("a", "")
                    val imgPath = obj.optString("img", "")
                    val optsArr = obj.optJSONArray("o") ?: continue
                    val options = buildList {
                        for (j in 0 until optsArr.length()) {
                            add(optsArr.optString(j, ""))
                        }
                    }
                    if (prompt.isNotBlank() && options.size == 4) {
                        val media = if (imgPath.isNotBlank() && File(imgPath).exists()) {
                            QuestionMedia.FileImage(imgPath)
                        } else {
                            QuestionMedia.None
                        }
                        add(
                            ExamQuestion(
                                id = id,
                                setNumber = setNum,
                                promptKo = prompt,
                                translationKm = "អានសំណួរ ហើយជ្រើសរើសចម្លើយត្រឹមត្រូវ។",
                                answerExplanationKm = answer,
                                options = options,
                                media = media,
                                isCustom = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomQuestions(questions: List<ExamQuestion>) {
        val arr = JSONArray()
        questions.forEach { q ->
            val imgPath = (q.media as? QuestionMedia.FileImage)?.path.orEmpty()
            val opts = JSONArray().apply { q.options.forEach { put(it) } }
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("set", q.setNumber)
                    put("k", q.promptKo)
                    put("a", q.answerExplanationKm)
                    put("img", imgPath)
                    put("o", opts)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_QUESTIONS, arr.toString()).apply()
    }

    fun loadEmptySetMarks(): Set<Int> {
        val raw = prefs.getStringSet(KEY_EMPTY_MARKS, emptySet()).orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.filter { it in 1..5 }.toSet()
    }

    fun saveEmptySetMarks(marks: Set<Int>) {
        prefs.edit().putStringSet(KEY_EMPTY_MARKS, marks.map { it.toString() }.toSet()).apply()
    }

    fun loadChatHistory(): List<ChatMessage> {
        val raw = prefs.getString(KEY_CHAT_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        ChatMessage(
                            role = obj.optString("role", "user"),
                            rawContent = obj.optString("content", ""),
                            displayText = obj.optString("show", "")
                        )
                    )
                }
            }.takeLast(20)
        }.getOrDefault(emptyList())
    }

    fun saveChatHistory(history: List<ChatMessage>) {
        val arr = JSONArray()
        history.takeLast(20).forEach { msg ->
            arr.put(
                JSONObject().apply {
                    put("role", msg.role)
                    put("content", msg.rawContent)
                    put("show", msg.displayText)
                }
            )
        }
        prefs.edit().putString(KEY_CHAT_HISTORY, arr.toString()).apply()
    }

    suspend fun savePickedQuestionImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("អានរូបភាពមិនបាន")
        val decoded = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("រូបភាពមិនត្រឹមត្រូវ")

        val scale = min(1f, 700f / max(decoded.width, decoded.height).toFloat())
        val targetW = max(1, (decoded.width * scale).roundToInt())
        val targetH = max(1, (decoded.height * scale).roundToInt())
        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val scaled = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } else {
            decoded
        }
        canvas.drawBitmap(scaled, 0f, 0f, null)

        val dest = File(imageDir, "q_${System.currentTimeMillis()}.jpg")
        FileOutputStream(dest).use { out ->
            output.compress(Bitmap.CompressFormat.JPEG, 80, out)
        }
        if (scaled !== decoded) scaled.recycle()
        output.recycle()
        decoded.recycle()
        dest.absolutePath
    }

    fun deleteImageFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == imageDir.absolutePath) {
                file.delete()
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "eps_ubt_store"
        const val KEY_ACCOUNTS = "eps"
        const val KEY_CUSTOM_QUESTIONS = "custom_questions"
        const val KEY_EMPTY_MARKS = "empty_set_marks"
        const val KEY_CHAT_HISTORY = "chat"
    }
}
