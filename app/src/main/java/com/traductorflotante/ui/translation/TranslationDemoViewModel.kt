package com.traductorflotante.ui.translation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.UserPreferences
import com.traductorflotante.data.translation.ModelState
import com.traductorflotante.data.translation.TranslationOrchestrator
import com.traductorflotante.data.translation.TranslationOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DemoDirection {
    AUTO,
    EN_TO_ES,
    ES_TO_EN
}

data class TranslationDemoUiState(
    val spanishModelState: ModelState = ModelState.UNKNOWN,
    val englishModelState: ModelState = ModelState.UNKNOWN,
    val requireWifi: Boolean = true,
    val direction: DemoDirection = DemoDirection.AUTO,
    val inputText: String = "",
    val isTranslating: Boolean = false,
    val lastOutcome: TranslationOutcome? = null,
    val downloadError: String? = null,
    val cacheSize: Int = 0
)

class TranslationDemoViewModel(
    private val orchestrator: TranslationOrchestrator
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TranslationDemoUiState(cacheSize = orchestrator.cacheSize())
    )
    val uiState: StateFlow<TranslationDemoUiState> = _uiState.asStateFlow()

    init {
        refreshModelStates()
    }

    fun refreshModelStates() {
        viewModelScope.launch {
            val esDownloaded = orchestrator.isModelDownloaded(AppLanguage.SPANISH)
            val enDownloaded = orchestrator.isModelDownloaded(AppLanguage.ENGLISH)
            _uiState.update { state ->
                state.copy(
                    spanishModelState = if (state.spanishModelState == ModelState.DOWNLOADING) {
                        ModelState.DOWNLOADING
                    } else if (esDownloaded) {
                        ModelState.DOWNLOADED
                    } else {
                        ModelState.NOT_DOWNLOADED
                    },
                    englishModelState = if (state.englishModelState == ModelState.DOWNLOADING) {
                        ModelState.DOWNLOADING
                    } else if (enDownloaded) {
                        ModelState.DOWNLOADED
                    } else {
                        ModelState.NOT_DOWNLOADED
                    },
                    cacheSize = orchestrator.cacheSize()
                )
            }
        }
    }

    fun setRequireWifi(enabled: Boolean) {
        _uiState.update { it.copy(requireWifi = enabled) }
    }

    fun setDirection(direction: DemoDirection) {
        _uiState.update { it.copy(direction = direction, lastOutcome = null) }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun downloadModel(language: AppLanguage) {
        val currentState = _uiState.value
        val alreadyDownloading = when (language) {
            AppLanguage.SPANISH -> currentState.spanishModelState == ModelState.DOWNLOADING
            AppLanguage.ENGLISH -> currentState.englishModelState == ModelState.DOWNLOADING
        }
        if (alreadyDownloading) return

        setModelState(language, ModelState.DOWNLOADING)
        _uiState.update { it.copy(downloadError = null) }

        viewModelScope.launch {
            val result = orchestrator.downloadModel(
                language = language,
                requireWifi = _uiState.value.requireWifi
            )
            result.fold(
                onSuccess = {
                    setModelState(language, ModelState.DOWNLOADED)
                },
                onFailure = { error ->
                    setModelState(language, ModelState.ERROR)
                    _uiState.update {
                        it.copy(downloadError = error.localizedMessage ?: "download_error")
                    }
                }
            )
        }
    }

    fun deleteModel(language: AppLanguage) {
        viewModelScope.launch {
            orchestrator.deleteModel(language).onSuccess {
                setModelState(language, ModelState.NOT_DOWNLOADED)
                orchestrator.clearCache()
                _uiState.update { it.copy(cacheSize = orchestrator.cacheSize()) }
            }
        }
    }

    fun translate(preferences: UserPreferences) {
        val state = _uiState.value
        _uiState.update { it.copy(isTranslating = true) }

        viewModelScope.launch {
            val outcome = when (state.direction) {
                DemoDirection.AUTO -> orchestrator.translateIncoming(
                    text = state.inputText,
                    preferences = preferences
                )

                DemoDirection.EN_TO_ES -> orchestrator.translateExplicit(
                    text = state.inputText,
                    source = AppLanguage.ENGLISH,
                    target = AppLanguage.SPANISH,
                    preferences = preferences,
                    respectPolicy = true
                )

                DemoDirection.ES_TO_EN -> orchestrator.translateExplicit(
                    text = state.inputText,
                    source = AppLanguage.SPANISH,
                    target = AppLanguage.ENGLISH,
                    preferences = preferences,
                    respectPolicy = true
                )
            }

            _uiState.update {
                it.copy(
                    isTranslating = false,
                    lastOutcome = outcome,
                    cacheSize = orchestrator.cacheSize()
                )
            }
        }
    }

    fun clearCache() {
        orchestrator.clearCache()
        _uiState.update { it.copy(cacheSize = orchestrator.cacheSize()) }
    }

    private fun setModelState(language: AppLanguage, modelState: ModelState) {
        _uiState.update { state ->
            when (language) {
                AppLanguage.SPANISH -> state.copy(spanishModelState = modelState)
                AppLanguage.ENGLISH -> state.copy(englishModelState = modelState)
            }
        }
    }

    class Factory(
        private val orchestrator: TranslationOrchestrator
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TranslationDemoViewModel(orchestrator) as T
        }
    }
}
