package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassButton
import com.example.ui.components.QuestionMediaView
import com.example.ui.components.UbtBox
import com.example.ui.components.formatClock
import com.example.ui.theme.LocalUbtPalette
import com.example.viewmodel.UbtUiState

private val CIRCLED_NUMBERS = listOf("①", "②", "③", "④")

@Composable
fun ExamScreen(
    state: UbtUiState,
    onSelectOption: (String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onToggleTranslation: () -> Unit,
    onSpeakQuestion: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = LocalUbtPalette.current
    val active = state.currentActiveQuestion ?: return
    val total = state.examQuestions.size
    val currentIndex = state.currentQuestionIndex
    val answered = state.answeredCount
    val lowTime = state.remainingSeconds < 300
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: Set N · សំណួរ X/Y + Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Set ${state.activeSetNumber} · សំណួរ ${currentIndex + 1}/$total",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = formatClock(state.remainingSeconds),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (lowTime) palette.no else palette.ink,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            // Animated Question Card (slide-in transition matching CSS .slide)
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    if (targetState >= initialState) {
                        (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 5 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 5 } + fadeOut())
                    }
                },
                label = "question_slide"
            ) { idx ->
                val item = state.examQuestions.getOrNull(idx) ?: active
                UbtBox {
                    Text(
                        text = item.question.promptKo,
                        fontSize = 18.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.ink
                    )

                    QuestionMediaView(
                        media = item.question.media,
                        animateBars = true,
                        animationKey = idx
                    )

                    if (!item.question.sayKo.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        GlassButton(
                            onClick = { onSpeakQuestion(item.question.sayKo) },
                            testTag = "play_tts_button"
                        ) {
                            Text(stringResource(R.string.listen_audio))
                        }
                        if (state.ttsErrorMessage.isNotEmpty()) {
                            Text(
                                text = state.ttsErrorMessage,
                                color = palette.no,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    if (state.showTranslation) {
                        Text(
                            text = item.question.translationKm,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    GlassButton(
                        onClick = onToggleTranslation,
                        testTag = "toggle_translation_button"
                    ) {
                        Text(
                            text = stringResource(
                                if (state.showTranslation) R.string.hide_translation else R.string.show_translation
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    item.shuffledOptions.forEachIndexed { optIdx, optText ->
                        val isSelected = item.selectedOption == optText
                        val label = CIRCLED_NUMBERS.getOrElse(optIdx) { "${optIdx + 1}." }
                        GlassButton(
                            onClick = { onSelectOption(optText) },
                            containerColor = palette.card,
                            contentColor = palette.ink,
                            borderColor = if (isSelected) palette.blue else palette.line,
                            borderWidth = if (isSelected) 3.dp else 1.5.dp,
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            testTag = "option_button_$optIdx",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 18.sp,
                                    color = if (isSelected) palette.blue else palette.ink
                                )
                                Text(
                                    text = optText,
                                    fontSize = 18.sp,
                                    lineHeight = 26.sp,
                                    color = palette.ink,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Prev / Next row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassButton(
                    onClick = { onGoToQuestion(currentIndex - 1) },
                    enabled = currentIndex > 0,
                    testTag = "prev_question_button"
                ) {
                    Text(stringResource(R.string.back))
                }
                GlassButton(
                    onClick = { onGoToQuestion(currentIndex + 1) },
                    enabled = currentIndex < total - 1,
                    isPrimary = true,
                    testTag = "next_question_button"
                ) {
                    Text(stringResource(R.string.next))
                }
            }

            // 8-column rounded number sheet matching CSS .sheet
            UbtBox {
                val rows = state.examQuestions.chunked(8)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEachIndexed { rowIdx, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEachIndexed { colIdx, q ->
                                val qIdx = rowIdx * 8 + colIdx
                                val isDone = q.selectedOption != null
                                val isCur = qIdx == currentIndex
                                GlassButton(
                                    onClick = { onGoToQuestion(qIdx) },
                                    containerColor = if (isDone) palette.ink else palette.card,
                                    contentColor = if (isDone) palette.card else palette.ink,
                                    borderColor = if (isCur) palette.blue else palette.line,
                                    borderWidth = if (isCur) 3.dp else 1.5.dp,
                                    cornerRadius = 99.dp,
                                    contentPadding = PaddingValues(0.dp),
                                    testTag = "sheet_q_${qIdx + 1}",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${qIdx + 1}",
                                        fontSize = 13.sp,
                                        fontWeight = if (isCur || isDone) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                            repeat(8 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Two-tap confirm submit button
            GlassButton(
                onClick = onSubmitClick,
                testTag = "submit_exam_button",
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(
                    text = if (state.confirmSubmit) {
                        "ឆ្លើយបាន $answered/$total។ ចុចម្តងទៀតដើម្បីបញ្ជូន"
                    } else {
                        stringResource(R.string.submit_answer)
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
