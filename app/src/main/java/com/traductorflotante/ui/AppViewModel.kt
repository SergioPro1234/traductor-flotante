package com.traductorflotante.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.PermissionStatusItem
import com.traductorflotante.core.model.UserPreferences
import com.traductorflotante.core.permissions.PermissionStatusChecker
import com.traductorflotante.core.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppUiState {
    data object Loading : AppUiState
    data class Ready(
        val preferences: UserPreferences,
        val permissions: List<PermissionStatusItem>
    ) : AppUiState
}

class AppViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val permissionStatusChecker: PermissionStatusChecker
) : ViewModel() {

    private val permissionsFlow = MutableStateFlow(permissionStatusChecker.checkAll())

    val uiState: StateFlow<AppUiState> = combine(
        preferencesRepository.preferencesFlow,
        permissionsFlow
    ) { preferences, permissions ->
        AppUiState.Ready(
            preferences = preferences,
            permissions = permissions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState.Loading
    )

    fun refreshPermissions() {
        permissionsFlow.value = permissionStatusChecker.checkAll()
    }

    fun setBubbleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBubbleEnabled(enabled)
        }
    }

    fun completeOnboarding(primaryLanguage: AppLanguage, languageMode: LanguageMode) {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding(primaryLanguage, languageMode)
        }
    }

    fun updateLanguageSettings(primaryLanguage: AppLanguage, languageMode: LanguageMode) {
        viewModelScope.launch {
            preferencesRepository.updatePrimaryLanguage(primaryLanguage)
            preferencesRepository.updateLanguageMode(languageMode)
        }
    }

    fun updateCaptureMode(captureMode: com.traductorflotante.core.model.CaptureMode) {
        viewModelScope.launch {
            preferencesRepository.updateCaptureMode(captureMode)
        }
    }

    fun updateTranslationMode(translationMode: com.traductorflotante.core.model.TranslationMode) {
        viewModelScope.launch {
            preferencesRepository.updateTranslationMode(translationMode)
        }
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository,
        private val permissionStatusChecker: PermissionStatusChecker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(preferencesRepository, permissionStatusChecker) as T
        }
    }
}
