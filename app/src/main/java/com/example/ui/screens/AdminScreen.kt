package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiUiState
import com.example.ui.components.GlassButton
import com.example.ui.components.SimpleMarkdownText
import com.example.ui.components.UbtBox
import com.example.ui.components.UbtDoubleUnderlineHeader
import com.example.ui.theme.LocalUbtPalette
import com.example.viewmodel.UbtUiState

@Composable
fun AdminScreen(
    state: UbtUiState,
    onSelectSet: (Int) -> Unit,
    onSaveQuestion: (prompt: String, options: List<String>, answerKm: String, imageUri: Uri?, onDone: () -> Unit) -> Unit,
    onDeleteSingleQuestion: (String) -> Unit,
    onDeleteAllInSet: (Int) -> Unit,
    onAiAttachmentsPicked: (List<Uri>) -> Unit,
    onClearAiAttachments: () -> Unit,
    onAiPdfStartPageChanged: (String) -> Unit,
    onSendAiPrompt: (String, onDone: () -> Unit) -> Unit,
    onClearChat: () -> Unit,
    onSaveAllAiQuestions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val palette = LocalUbtPalette.current

    var setMenuExpanded by remember { mutableStateOf(false) }
    var promptKo by remember { mutableStateOf("다음 그림을 보고 맞는 것을 고르십시오.") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var answerKm by remember { mutableStateOf("") }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    var aiPromptText by remember { mutableStateOf("") }
    val expandedSets = remember { mutableStateMapOf<Int, Boolean>() }
    val confirmDeleteQuestionIds = remember { mutableStateMapOf<String, Boolean>() }
    val confirmDeleteSetNumbers = remember { mutableStateMapOf<Int, Boolean>() }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pickedImageUri = uri }

    val aiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAiAttachmentsPicked(uris)
        }
    }

    val isAiLoading = state.aiUiState is AiUiState.Loading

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
            UbtDoubleUnderlineHeader(title = stringResource(R.string.admin_screen_title))

            // 1. Add Question Form Card
            UbtBox {
                Text("Set", fontWeight = FontWeight.SemiBold, color = palette.ink)
                Spacer(modifier = Modifier.height(4.dp))
                Box {
                    GlassButton(
                        onClick = { setMenuExpanded = true },
                        testTag = "admin_set_selector",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Set ${state.adminSelectedSet}")
                            Text("▾")
                        }
                    }
                    DropdownMenu(
                        expanded = setMenuExpanded,
                        onDismissRequest = { setMenuExpanded = false }
                    ) {
                        for (s in 1..5) {
                            DropdownMenuItem(
                                text = { Text("Set $s") },
                                onClick = {
                                    onSelectSet(s)
                                    setMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("សំណួរ (កូរ៉េ)", fontWeight = FontWeight.SemiBold, color = palette.ink)
                OutlinedTextField(
                    value = promptKo,
                    onValueChange = { if (it.length <= 300) promptKo = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("admin_prompt_input")
                )

                val optionLabels = listOf("ចម្លើយត្រូវ", "ចម្លើយខុស ១", "ចម្លើយខុស ២", "ចម្លើយខុស ៣")
                val optionValues = listOf(opt0, opt1, opt2, opt3)
                val optionSetters = listOf<(String) -> Unit>(
                    { opt0 = it },
                    { opt1 = it },
                    { opt2 = it },
                    { opt3 = it }
                )
                optionLabels.forEachIndexed { idx, label ->
                    OutlinedTextField(
                        value = optionValues[idx],
                        onValueChange = { if (it.length <= 150) optionSetters[idx](it) },
                        placeholder = { Text(label) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("admin_option_$idx")
                    )
                }

                OutlinedTextField(
                    value = answerKm,
                    onValueChange = { if (it.length <= 200) answerKm = it },
                    placeholder = { Text("បកប្រែចម្លើយត្រូវជាខ្មែរ") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("admin_answer_km_input")
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text("រូបភាព (មិនដាក់ក៏បាន)", fontWeight = FontWeight.SemiBold, color = palette.ink)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        testTag = "admin_pick_image_button"
                    ) {
                        Text(if (pickedImageUri != null) "✓ បានជ្រើសរូបភាព" else "ជ្រើសរូបភាព")
                    }
                    if (pickedImageUri != null) {
                        GlassButton(
                            onClick = { pickedImageUri = null },
                            contentColor = palette.no
                        ) {
                            Text("ដកចេញ")
                        }
                    }
                }

                if (state.adminStatusMessage.isNotEmpty()) {
                    Text(
                        text = state.adminStatusMessage,
                        color = if (state.adminStatusMessage.startsWith("✓")) palette.ok else palette.ink,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    onClick = {
                        onSaveQuestion(
                            promptKo,
                            listOf(opt0, opt1, opt2, opt3),
                            answerKm,
                            pickedImageUri
                        ) {
                            opt0 = ""
                            opt1 = ""
                            opt2 = ""
                            opt3 = ""
                            answerKm = ""
                            pickedImageUri = null
                        }
                    },
                    enabled = !state.adminSaving,
                    isPrimary = true,
                    testTag = "admin_save_question_button"
                ) {
                    Text(
                        text = stringResource(R.string.admin_save_question),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 2. AI Chat Assistant Box matching HTML pdfBox()
            UbtBox {
                Text(
                    text = stringResource(R.string.admin_ai_title),
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    style = MaterialTheme.typography.titleMedium
                )

                if (state.chatHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.chatHistory.forEach { msg ->
                            val isUser = msg.role == "user"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (isUser) 44.dp else 0.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.card)
                                    .border(
                                        1.dp,
                                        if (isUser) palette.blue else palette.line,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (isUser) {
                                    Text(
                                        text = msg.displayText,
                                        color = palette.ink,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                } else {
                                    SimpleMarkdownText(
                                        markdown = msg.displayText,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                GlassButton(
                    onClick = onClearChat,
                    testTag = "ai_clear_chat_button"
                ) {
                    Text(stringResource(R.string.admin_ai_clear))
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "សរសេរអ្វីក៏បាន។ PDF មិនដាក់ក៏បាន។",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        onClick = {
                            aiFilePicker.launch(
                                arrayOf(
                                    "image/*",
                                    "video/*",
                                    "application/pdf",
                                    "text/plain",
                                    "text/csv",
                                    "text/markdown",
                                    "application/json"
                                )
                            )
                        },
                        testTag = "ai_pick_files_button"
                    ) {
                        Text(
                            if (state.aiAttachedNames.isNotEmpty()) {
                                "📎 ${state.aiAttachedNames.size} ឯកសារ"
                            } else {
                                "📎 ជ្រើសឯកសារ / PDF"
                            }
                        )
                    }
                    if (state.aiAttachedNames.isNotEmpty()) {
                        GlassButton(
                            onClick = onClearAiAttachments,
                            contentColor = palette.no
                        ) {
                            Text("លុបឯកសារ")
                        }
                    }
                }
                if (state.aiAttachedNames.isNotEmpty()) {
                    Text(
                        text = state.aiAttachedNames.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.ink.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("ទំព័រ PDF ចាប់ផ្តើម", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                OutlinedTextField(
                    value = state.aiPdfStartPage,
                    onValueChange = onAiPdfStartPageChanged,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("ai_pdf_start_page_input")
                )

                Text("សរសេរប្រាប់ថាចង់បានអ្វី", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                OutlinedTextField(
                    value = aiPromptText,
                    onValueChange = { aiPromptText = it },
                    placeholder = { Text("ឧ. បង្កើត 10 សំណួរអំពីរោងចក្រ ឬ ពន្យល់វេយ្យាករណ៍ -고 있다") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("ai_prompt_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                GlassButton(
                    onClick = { onSendAiPrompt(aiPromptText) { aiPromptText = "" } },
                    enabled = !isAiLoading,
                    isPrimary = true,
                    testTag = "ai_send_button"
                ) {
                    Text(
                        text = stringResource(R.string.admin_ai_send),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (state.aiStatusMessage.isNotEmpty()) {
                    Text(
                        text = state.aiStatusMessage,
                        color = when {
                            state.aiUiState is AiUiState.Error -> palette.no
                            state.aiStatusMessage.startsWith("✓") -> palette.ok
                            else -> palette.ink
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // Generated Questions Preview + Save All
                if (state.pendingAiQuestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    state.pendingAiQuestions.forEachIndexed { idx, g ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. ${g.promptKo}",
                                color = palette.ink,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "✓ ${g.options.firstOrNull().orEmpty()}",
                                color = palette.ok,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "✗ ${g.options.drop(1).joinToString(" / ")}",
                                color = palette.no,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassButton(
                        onClick = onSaveAllAiQuestions,
                        isPrimary = true,
                        testTag = "ai_save_all_button"
                    ) {
                        Text(stringResource(R.string.admin_ai_save_all), fontWeight = FontWeight.SemiBold)
                    }
                }

                // Confirm Delete Set action returned by AI
                if (state.pendingDeleteSet in 1..5) {
                    val ds = state.pendingDeleteSet
                    val countInSet = state.customQuestionsForSet(ds).size
                    Spacer(modifier = Modifier.height(8.dp))
                    if (countInSet == 0) {
                        Text(
                            text = "Set $ds មិនមានសំណួរដែលអាចលុបបានទេ។",
                            color = palette.ink
                        )
                    } else {
                        GlassButton(
                            onClick = { onDeleteAllInSet(ds) },
                            contentColor = palette.no,
                            borderColor = palette.no,
                            testTag = "ai_confirm_delete_set_button"
                        ) {
                            Text("🗑 បញ្ជាក់លុប Set $ds ($countInSet សំណួរ)")
                        }
                    }
                }
            }

            // 3. Collapsible Custom Question Set Folders (matching HTML list())
            for (setNum in 1..5) {
                val customInSet = state.customQuestionsForSet(setNum)
                val showFolder = customInSet.isNotEmpty() || state.emptySetMarks.contains(setNum)
                if (!showFolder) continue

                val isOpen = expandedSets[setNum] == true
                val confirmAll = confirmDeleteSetNumbers[setNum] == true

                UbtBox {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedSets[setNum] = !isOpen }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📁 Set $setNum · ${customInSet.size} សំណួរ ${if (isOpen) "▾" else "▸"}",
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        GlassButton(
                            onClick = {
                                if (!confirmAll) {
                                    confirmDeleteSetNumbers[setNum] = true
                                } else {
                                    confirmDeleteSetNumbers[setNum] = false
                                    onDeleteAllInSet(setNum)
                                }
                            },
                            contentColor = palette.no,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            testTag = "delete_set_${setNum}_button"
                        ) {
                            Text(
                                text = if (confirmAll) "ចុចម្តងទៀតដើម្បីលុប" else "🗑 លុបទាំងអស់",
                                fontSize = 13.sp
                            )
                        }
                    }

                    AnimatedVisibility(visible = isOpen) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            customInSet.forEachIndexed { idx, q ->
                                HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                                val sure = confirmDeleteQuestionIds[q.id] == true
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${q.promptKo}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButton(
                                        onClick = {
                                            if (!sure) {
                                                confirmDeleteQuestionIds[q.id] = true
                                            } else {
                                                confirmDeleteQuestionIds.remove(q.id)
                                                onDeleteSingleQuestion(q.id)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        testTag = "delete_q_${q.id}"
                                    ) {
                                        Text(if (sure) "លុប?" else "🗑")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Back button
            Row(modifier = Modifier.fillMaxWidth()) {
                GlassButton(
                    onClick = onBack,
                    testTag = "admin_back_button"
                ) {
                    Text(stringResource(R.string.go_back))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
