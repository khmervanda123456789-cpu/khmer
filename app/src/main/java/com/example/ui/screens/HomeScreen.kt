package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassButton
import com.example.ui.components.UbtBox
import com.example.ui.components.UbtDoubleUnderlineHeader
import com.example.ui.theme.LocalUbtPalette
import com.example.viewmodel.UbtUiState
import kotlin.math.ceil

@Composable
fun HomeScreen(
    state: UbtUiState,
    onStartSet: (Int) -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onLogout() }

    val palette = LocalUbtPalette.current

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
            UbtDoubleUnderlineHeader(title = "សួស្តី ${state.currentUserName}")

            for (setNum in 1..5) {
                val count = state.questionsForSet(setNum).size
                if (count > 0) {
                    val minutes = ceil(count * 1.5).toInt()
                    GlassButton(
                        onClick = { onStartSet(setNum) },
                        containerColor = palette.card,
                        contentColor = palette.ink,
                        borderColor = palette.blue,
                        borderWidth = 2.dp,
                        cornerRadius = 8.dp,
                        contentPadding = PaddingValues(16.dp),
                        testTag = "start_set_$setNum",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "📦 Set $setNum",
                                color = palette.blue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                lineHeight = 36.sp
                            )
                            Text(
                                text = "$count សំណួរ · $minutes នាទី · ពិន្ទុពេញ 100",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.ink
                            )
                            Text(
                                text = "ចាប់ផ្តើមប្រឡង ▸",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink
                            )
                        }
                    }
                } else if (state.emptySetMarks.contains(setNum)) {
                    UbtBox {
                        Text(
                            text = "📦 Set $setNum",
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        Text(
                            text = "មិនទាន់មានសំណួរទេ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.ink.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            // Score History Card
            UbtBox {
                Text(
                    text = stringResource(R.string.score_history_title),
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                val history = state.currentUserHistory
                if (history.isEmpty()) {
                    Text(
                        text = stringResource(R.string.score_history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink.copy(alpha = 0.8f)
                    )
                } else {
                    history.forEach { attempt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Set ${attempt.setNumber} · ${attempt.dateText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${attempt.score} / ${attempt.maxScore}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                GlassButton(
                    onClick = onLogout,
                    testTag = "logout_button"
                ) {
                    Text(stringResource(R.string.logout))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
