package com.example.data

import androidx.annotation.DrawableRes

data class GraphItem(
    val label: String,
    val value: Int
)

data class GraphData(
    val title: String,
    val items: List<GraphItem>,
    val unit: String,
    val maxValue: Int
)

sealed interface QuestionMedia {
    data object None : QuestionMedia
    data class BarGraph(val graph: GraphData) : QuestionMedia
    data class Emoji(val symbol: String) : QuestionMedia
    data class DrawableImage(@DrawableRes val resId: Int) : QuestionMedia
    data class FileImage(val path: String) : QuestionMedia
}

data class ExamQuestion(
    val id: String = "",
    val setNumber: Int,
    val promptKo: String,
    val translationKm: String,
    val answerExplanationKm: String,
    val options: List<String>, // Index 0 is always the correct answer before shuffling
    val media: QuestionMedia = QuestionMedia.None,
    val sayKo: String? = null,
    val subtitle: String? = null,
    val isCustom: Boolean = false
)

data class ActiveExamQuestion(
    val question: ExamQuestion,
    val correctOption: String,
    val shuffledOptions: List<String>,
    val selectedOption: String? = null
)

data class ExamAttempt(
    val dateText: String,
    val score: Int,
    val maxScore: Int = 100,
    val setNumber: Int
)

data class UserAccount(
    val name: String,
    val pin: String,
    val history: List<ExamAttempt> = emptyList()
)

data class ChatMessage(
    val role: String, // "user" or "assistant"
    val rawContent: String,
    val displayText: String
)

data class GeneratedQuestion(
    val promptKo: String,
    val options: List<String>, // [correct, wrong1, wrong2, wrong3]
    val answerKm: String
)

data class AiStructuredResult(
    val reply: String,
    val deleteSet: Int,
    val createSet: Int,
    val questions: List<GeneratedQuestion>
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Loading(val elapsedSeconds: Int) : AiUiState
    data class Success(val result: AiStructuredResult) : AiUiState
    data class Error(val message: String) : AiUiState
}

enum class AppScreen {
    SPLASH,
    LOGIN,
    HOME,
    EXAM,
    RESULT,
    ADMIN
}
