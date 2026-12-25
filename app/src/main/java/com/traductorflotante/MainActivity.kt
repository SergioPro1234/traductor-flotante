package com.traductorflotante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.traductorflotante.data.translation.TranslationOrchestrator
import com.traductorflotante.theme.TraductorFlotanteTheme
import com.traductorflotante.ui.AppUiState
import com.traductorflotante.ui.AppViewModel
import com.traductorflotante.ui.components.copyFor
import com.traductorflotante.ui.home.HomeScreen
import com.traductorflotante.ui.onboarding.OnboardingScreen
import com.traductorflotante.ui.settings.SettingsScreen
import com.traductorflotante.ui.translation.TranslationDemoScreen
import com.traductorflotante.ui.translation.TranslationDemoViewModel
import kotlinx.coroutines.launch

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val TRANSLATION_DEMO = "translation_demo"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as TraductorApp).container

        setContent {
            TraductorFlotanteTheme {
                val viewModel: AppViewModel = viewModel(
                    factory = AppViewModel.Factory(
                        preferencesRepository = container.preferencesRepository,
                        permissionStatusChecker = container.permissionStatusChecker
                    )
                )
                TraductorFlotanteRoot(
                    viewModel = viewModel,
                    translationOrchestrator = container.translationOrchestrator
                )
            }
        }
    }
}

@Composable
private fun TraductorFlotanteRoot(
    viewModel: AppViewModel,
    translationOrchestrator: TranslationOrchestrator
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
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
            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()
            val startDestination = if (state.preferences.onboardingCompleted) {
                Routes.HOME
            } else {
                Routes.ONBOARDING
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
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS)
                            },
                            onOpenTranslationDemo = {
                                navController.navigate(Routes.TRANSLATION_DEMO)
                            }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            initialPrimaryLanguage = state.preferences.primaryLanguage,
                            initialLanguageMode = state.preferences.languageMode,
                            onBack = { navController.popBackStack() },
                            onSave = { primary, mode ->
                                viewModel.updateLanguageSettings(primary, mode)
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
                            onClearCache = demoViewModel::clearCache
                        )
                    }
                }
            }
        }
    }
}
