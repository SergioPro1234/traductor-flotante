package com.traductorflotante

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.data.translation.TranslationOrchestrator
import com.traductorflotante.service.overlay.BubbleOverlayController
import com.traductorflotante.theme.TraductorFlotanteTheme
import com.traductorflotante.ui.AppUiState
import com.traductorflotante.ui.AppViewModel
import com.traductorflotante.ui.components.copyFor
import com.traductorflotante.ui.home.HomeScreen
import com.traductorflotante.data.speech.SpeechToTextManager
import com.traductorflotante.data.speech.TextToSpeechManager
import com.traductorflotante.ui.onboarding.OnboardingScreen
import com.traductorflotante.ui.settings.SettingsScreen
import com.traductorflotante.ui.translation.TranslationDemoScreen
import com.traductorflotante.ui.translation.TranslationDemoViewModel
import com.traductorflotante.ui.voice.BilingualVoiceScreen
import com.traductorflotante.ui.voice.MyLanguageScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val TRANSLATION_DEMO = "translation_demo"
    const val MY_LANGUAGE = "my_language"
    const val BILINGUAL_VOICE = "bilingual_voice"
}

class MainActivity : ComponentActivity() {

    private val openTranslatorSignal = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIntent(intent)

        val container = (application as TraductorApp).container

        setContent {
            TraductorFlotanteTheme {
                val viewModel: AppViewModel = viewModel(
                    factory = AppViewModel.Factory(
                        preferencesRepository = container.preferencesRepository,
                        permissionStatusChecker = container.permissionStatusChecker
                    )
                )
                val shouldOpenTranslator by openTranslatorSignal.collectAsStateWithLifecycle()

                TraductorFlotanteRoot(
                    viewModel = viewModel,
                    translationOrchestrator = container.translationOrchestrator,
                    speechManager = container.speechToTextManager,
                    ttsManager = container.textToSpeechManager,
                    shouldOpenTranslator = shouldOpenTranslator,
                    onTranslatorNavigated = { openTranslatorSignal.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(BubbleOverlayController.EXTRA_OPEN_TRANSLATION_DEMO, false) == true) {
            openTranslatorSignal.value = true
            intent.removeExtra(BubbleOverlayController.EXTRA_OPEN_TRANSLATION_DEMO)
        }
    }
}

@Composable
private fun TraductorFlotanteRoot(
    viewModel: AppViewModel,
    translationOrchestrator: TranslationOrchestrator,
    speechManager: SpeechToTextManager,
    ttsManager: TextToSpeechManager,
    shouldOpenTranslator: Boolean,
    onTranslatorNavigated: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isBubbleRunning by BubbleOverlayController.isRunning.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showOverlayGuideDialog by rememberSaveable { mutableStateOf(false) }
    var pendingBubbleActivation by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val activateBubble: () -> Unit = {
        if (!BubbleOverlayController.canDrawOverlays(context)) {
            pendingBubbleActivation = true
            showOverlayGuideDialog = true
        } else {
            val started = BubbleOverlayController.start(context)
            viewModel.setBubbleEnabled(started)
            pendingBubbleActivation = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                if (pendingBubbleActivation && BubbleOverlayController.canDrawOverlays(context)) {
                    val started = BubbleOverlayController.start(context)
                    viewModel.setBubbleEnabled(started)
                    pendingBubbleActivation = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val state = uiState) {
        AppUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is AppUiState.Ready -> {
            val es = state.preferences.primaryLanguage == AppLanguage.SPANISH

            // Restaurar burbuja si el usuario la dejó activa o limpiar si el permiso fue revocado
            LaunchedEffect(state.preferences.bubbleEnabled, state.preferences.onboardingCompleted) {
                if (!state.preferences.onboardingCompleted) return@LaunchedEffect
                if (state.preferences.bubbleEnabled) {
                    if (BubbleOverlayController.canDrawOverlays(context)) {
                        if (!BubbleOverlayController.isRunning.value) {
                            BubbleOverlayController.start(context)
                        }
                    } else {
                        BubbleOverlayController.stop(context)
                        viewModel.setBubbleEnabled(false)
                    }
                }
            }

            if (showOverlayGuideDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showOverlayGuideDialog = false
                        pendingBubbleActivation = false
                    },
                    title = {
                        Text(
                            if (es) "Permitir mostrar sobre otras apps"
                            else "Allow display over other apps"
                        )
                    },
                    text = {
                        Text(
                            if (es) {
                                "Para mostrar la burbuja flotante sobre tus juegos y aplicaciones, activa el permiso \"Mostrar sobre otras aplicaciones\" para Traductor Flotante."
                            } else {
                                "To display the floating bubble over your games and apps, enable \"Display over other apps\" for Traductor Flotante."
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showOverlayGuideDialog = false
                                runCatching {
                                    context.startActivity(
                                        BubbleOverlayController.buildOverlayPermissionIntent(context)
                                    )
                                }
                            }
                        ) {
                            Text(if (es) "Abrir ajustes" else "Open settings")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showOverlayGuideDialog = false
                                pendingBubbleActivation = false
                            }
                        ) {
                            Text(if (es) "Cancelar" else "Cancel")
                        }
                    }
                )
            }

            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()
            val startDestination = if (state.preferences.onboardingCompleted) {
                Routes.HOME
            } else {
                Routes.ONBOARDING
            }

            LaunchedEffect(shouldOpenTranslator, state.preferences.onboardingCompleted) {
                if (shouldOpenTranslator && state.preferences.onboardingCompleted) {
                    navController.navigate(Routes.TRANSLATION_DEMO) {
                        launchSingleTop = true
                    }
                    onTranslatorNavigated()
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(
                            initialPrimaryLanguage = state.preferences.primaryLanguage,
                            initialLanguageMode = state.preferences.languageMode,
                            onComplete = { primary, mode ->
                                viewModel.completeOnboarding(primary, mode)
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        HomeScreen(
                            preferences = state.preferences,
                            permissions = state.permissions,
                            isBubbleRunning = isBubbleRunning,
                            onToggleBubble = { enable ->
                                if (enable) {
                                    activateBubble()
                                } else {
                                    BubbleOverlayController.stop(context)
                                    viewModel.setBubbleEnabled(false)
                                }
                            },
                            onRequestOverlayPermission = {
                                showOverlayGuideDialog = true
                            },
                            onRequestNotificationPermission = requestNotificationPermission,
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS)
                            },
                            onOpenTranslationDemo = {
                                navController.navigate(Routes.TRANSLATION_DEMO)
                            },
                            onOpenMyLanguage = {
                                navController.navigate(Routes.MY_LANGUAGE)
                            },
                            onOpenBilingualVoice = {
                                navController.navigate(Routes.BILINGUAL_VOICE)
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            initialPrimaryLanguage = state.preferences.primaryLanguage,
                            initialLanguageMode = state.preferences.languageMode,
                            initialCaptureMode = state.preferences.captureMode,
                            initialTranslationMode = state.preferences.translationMode,
                            onBack = { navController.popBackStack() },
                            onSave = { primary, mode, newCaptureMode, newTranslationMode ->
                                val captureModeChanged = newCaptureMode != state.preferences.captureMode
                                viewModel.updateLanguageSettings(primary, mode)
                                if (captureModeChanged) {
                                    viewModel.updateCaptureMode(newCaptureMode)
                                    com.traductorflotante.service.capture.ScreenCaptureService
                                        .stopActiveSession(context)
                                }
                                if (newTranslationMode != state.preferences.translationMode) {
                                    viewModel.updateTranslationMode(newTranslationMode)
                                }
                                val feedback = copyFor(primary).savedFeedback
                                navController.popBackStack()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(feedback)
                                }
                            }
                        )
                    }

                    composable(Routes.TRANSLATION_DEMO) {
                        val demoViewModel: TranslationDemoViewModel = viewModel(
                            factory = TranslationDemoViewModel.Factory(translationOrchestrator)
                        )
                        val demoState by demoViewModel.uiState.collectAsStateWithLifecycle()

                        TranslationDemoScreen(
                            preferences = state.preferences,
                            uiState = demoState,
                            onBack = { navController.popBackStack() },
                            onToggleWifi = demoViewModel::setRequireWifi,
                            onDownloadModel = demoViewModel::downloadModel,
                            onDeleteModel = demoViewModel::deleteModel,
                            onRefreshModels = demoViewModel::refreshModelStates,
                            onDirectionChange = demoViewModel::setDirection,
                            onInputChange = demoViewModel::updateInputText,
                            onTranslate = { demoViewModel.translate(state.preferences) },
                            onSelectTranslationMode = viewModel::updateTranslationMode
                        )
                    }

                    composable(Routes.MY_LANGUAGE) {
                        MyLanguageScreen(
                            speechManager = speechManager,
                            ttsManager = ttsManager,
                            onBack = { navController.popBackStack() },
                            onShowMessage = { message ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )
                    }

                    composable(Routes.BILINGUAL_VOICE) {
                        BilingualVoiceScreen(
                            preferences = state.preferences,
                            translationOrchestrator = translationOrchestrator,
                            speechManager = speechManager,
                            ttsManager = ttsManager,
                            onBack = { navController.popBackStack() },
                            onShowMessage = { message ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
