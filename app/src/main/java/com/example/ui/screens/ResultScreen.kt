package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassButton
import com.example.ui.components.QuestionMediaView
import com.example.ui.components.UbtBox
import com.example.ui.theme.LocalUbtPalette
import com.example.ui.theme.ResultBorder
import com.example.ui.theme.ResultButtonBlue
import com.example.ui.theme.ResultButtonRetry
import com.example.ui.theme.ResultCorrectBar
import com.example.ui.theme.ResultRingActive
import com.example.ui.theme.ResultRingInner
import com.example.ui.theme.ResultRingTrack
import com.example.ui.theme.ResultTrackBg
import com.example.ui.theme.ResultWrongBar
import com.example.ui.theme.SplashBlueBottom
import com.example.ui.theme.SplashBlueTop
import com.example.viewmodel.UbtUiState
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    state: UbtUiState,
    onGoHome: () -> Unit,
    onRetry: () -> Unit,
    onToggleReview: () -> Unit
) {
    BackHandler { onGoHome() }

    val palette = LocalUbtPalette.current
    val total = state.examQuestions.size.coerceAtLeast(1)
    val correct = state.lastCorrectCount
    val wrong = (total - correct).coerceAtLeast(0)
    val targetScore = state.lastScore

    val progress = remember(state.resultAnimationKey) { Animatable(0f) }
    LaunchedEffect(state.resultAnimationKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
        )
    }

    val animatedScore = (targetScore * progress.value).roundToInt()
    val sweepAngle = 360f * (targetScore / 100f) * progress.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Gradient Result Card matching CSS .res
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(SplashBlueTop, SplashBlueBottom)))
                    .padding(horizontal = 14.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.result_title),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.result_subtitle),
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                // User name pill
                Box(
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, ResultBorder, RoundedCornerShape(99.dp))
                        .padding(horizontal = 28.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = state.currentUserName,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }

                // Animated Score Ring matching CSS .ring
                Box(
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(220.dp)) {
                        val strokeW = 15.dp.toPx()
                        drawArc(
                            color = ResultRingTrack,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW)
                        )
                        drawArc(
                            color = ResultRingActive,
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(190.dp)
                            .clip(CircleShape)
                            .background(ResultRingInner),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.result_total_label),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp
                            )
                            Text(
                                text = "$animatedScore",
                                color = Color.White,
                                fontSize = 62.sp,
                                lineHeight = 68.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "/ 100",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // 2-column Correct / Wrong cards matching CSS .cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultStatCard(
                        title = stringResource(R.string.result_correct_label),
                        count = correct,
                        total = total,
                        barColor = ResultCorrectBar,
                        modifier = Modifier.weight(1f)
                    )
                    ResultStatCard(
                        title = stringResource(R.string.result_wrong_label),
                        count = wrong,
                        total = total,
                        barColor = ResultWrongBar,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Action pills row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    GlassButton(
                        onClick = onGoHome,
                        containerColor = ResultButtonBlue,
                        contentColor = Color.White,
                        cornerRadius = 99.dp,
                        testTag = "result_home_button"
                    ) {
                        Text(stringResource(R.string.result_home), fontWeight = FontWeight.SemiBold)
                    }
                    GlassButton(
                        onClick = onRetry,
                        containerColor = ResultButtonRetry,
                        contentColor = Color.White,
                        cornerRadius = 99.dp,
                        testTag = "result_retry_button"
                    ) {
                        Text(stringResource(R.string.result_retry), fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GlassButton(
                    onClick = onToggleReview,
                    containerColor = ResultButtonBlue,
                    contentColor = Color.White,
                    cornerRadius = 99.dp,
                    testTag = "result_toggle_review_button"
                ) {
                    Text(
                        text = stringResource(
                            if (state.showReview) R.string.result_hide_review else R.string.result_show_review
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Expandable Review Section matching CSS #rev
            AnimatedVisibility(visible = state.showReview) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.examQuestions.forEachIndexed { idx, item ->
                        val isCorrect = item.selectedOption == item.correctOption
                        UbtBox {
                            Text(
                                text = "${idx + 1}. ${if (isCorrect) "✓ ត្រូវ" else "✗ ខុស"}",
                                color = if (isCorrect) palette.ok else palette.no,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = item.question.sayKo ?: item.question.promptKo,
                                fontSize = 17.sp,
                                lineHeight = 26.sp,
                                color = palette.ink
                            )
                            QuestionMediaView(
                                media = item.question.media,
                                animateBars = false,
                                animationKey = "rev_$idx"
                            )
                            Text(
                                text = item.question.subtitle ?: item.question.translationKm,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink
                            )
                            if (!isCorrect) {
                                Text(
                                    text = "ចម្លើយអ្នក៖ ${item.selectedOption ?: "មិនបានឆ្លើយ"}",
                                    color = palette.no,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            Text(
                                text = buildString {
                                    append("ចម្លើយត្រូវ៖ ${item.correctOption}")
                                    if (item.question.answerExplanationKm.isNotBlank()) {
                                        append("\n${item.question.answerExplanationKm}")
                                    }
                                },
                                color = palette.ok,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ResultStatCard(
    title: String,
    count: Int,
    total: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = (count.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, ResultBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 14.sp
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)) {
                    append("$count")
                }
                withStyle(SpanStyle(fontSize = 15.sp, color = Color.White.copy(alpha = 0.85f))) {
                    append("/$total")
                }
            }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(ResultTrackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(9.dp))
                    .background(barColor)
            )
        }
    }
}
