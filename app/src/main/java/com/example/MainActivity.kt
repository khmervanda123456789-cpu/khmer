package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppScreen
import com.example.media.ClickSoundPlayer
import com.example.media.KoreanTtsHelper
import com.example.ui.components.DropletFeedbackController
import com.example.ui.components.DropletOverlayHost
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.EpsUbtTheme
import com.example.ui.theme.LocalUbtPalette
import com.example.viewmodel.UbtViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: UbtViewModel by viewModels()
    private lateinit var ttsHelper: KoreanTtsHelper
    private lateinit var clickSoundPlayer: ClickSoundPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        ttsHelper = KoreanTtsHelper(this)
        clickSoundPlayer = ClickSoundPlayer()

        setContent {
            EpsUbtTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val palette = LocalUbtPalette.current
                val dropletController = remember {
                    DropletFeedbackController { clickSoundPlayer.playClick() }
                }

                DropletOverlayHost(controller = dropletController) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.bg)
                    ) {
                        when (state.screen) {
                            AppScreen.SPLASH -> SplashScreen(
                                showAdminPasswordBox = state.showAdminPasswordBox,
                                adminPasswordError = state.adminPasswordError,
                                onStartClick = viewModel::onGoToLogin,
                                onAdminToggleClick = viewModel::onToggleAdminPasswordBox,
                                onSubmitAdminPassword = viewModel::onSubmitAdminPassword
                            )

                            AppScreen.LOGIN -> LoginScreen(
                                loginError = state.loginError,
                                onSubmitLogin = viewModel::onLoginOrRegister,
                                onBack = viewModel::onBackFromSubScreen
                            )

                            AppScreen.HOME -> HomeScreen(
                                state = state,
                                onStartSet = viewModel::onStartSet,
                                onLogout = viewModel::onLogout
                            )

                            AppScreen.EXAM -> ExamScreen(
                                state = state,
                                onSelectOption = viewModel::onSelectOption,
                                onGoToQuestion = { idx ->
                                    ttsHelper.stop()
                                    viewModel.onGoToQuestion(idx)
                                },
                                onToggleTranslation = viewModel::onToggleTranslation,
                                onSpeakQuestion = { text ->
                                    val ok = ttsHelper.speak(text)
                                    viewModel.onSetTtsError(
                                        if (ok) "" else getString(R.string.tts_error)
                                    )
                                },
                                onSubmitClick = {
                                    ttsHelper.stop()
                                    viewModel.onSubmitExamClick()
                                },
                                onBack = {
                                    ttsHelper.stop()
                                    viewModel.onBackFromSubScreen()
                                }
                            )

                            AppScreen.RESULT -> ResultScreen(
                                state = state,
                                onGoHome = viewModel::onReturnHome,
                                onRetry = viewModel::onRetryExam,
                                onToggleReview = viewModel::onToggleReview
                            )

                            AppScreen.ADMIN -> AdminScreen(
                                state = state,
                                onSelectSet = viewModel::onAdminSelectSet,
                                onSaveQuestion = viewModel::onSaveManualQuestion,
                                onDeleteSingleQuestion = viewModel::onDeleteSingleQuestion,
                                onDeleteAllInSet = viewModel::onDeleteAllInSet,
                                onAiAttachmentsPicked = viewModel::onAiAttachmentsPicked,
                                onClearAiAttachments = viewModel::onClearAiAttachments,
                                onAiPdfStartPageChanged = viewModel::onAiPdfStartPageChanged,
                                onSendAiPrompt = viewModel::onSendAiPrompt,
                                onClearChat = viewModel::onClearChat,
                                onSaveAllAiQuestions = viewModel::onSaveAllAiQuestions,
                                onBack = viewModel::onBackFromSubScreen
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ttsHelper.release()
        super.onDestroy()
    }
}
