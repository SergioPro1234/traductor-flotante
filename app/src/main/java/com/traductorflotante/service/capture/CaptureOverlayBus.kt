package com.traductorflotante.service.capture

import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estado efímero en memoria para mostrar el resultado de OCR y traducción
 * directamente sobre la aplicación actual sin guardar texto ni capturas.
 */
sealed interface OverlayResultState {
    data object Processing : OverlayResultState

    data class Translated(
        val originalText: String,
        val translatedText: String,
        val source: AppLanguage,
        val target: AppLanguage,
        val usedOnline: Boolean = false
    ) : OverlayResultState {
        val engineLabel: String get() = if (usedOnline) "ONLINE" else "OFFLINE"
    }

    data class Notice(
        val title: String,
        val message: String,
        val originalText: String? = null
    ) : OverlayResultState
}

/**
 * Canal interno en memoria para comunicar [ScreenCaptureService] con
 * [com.traductorflotante.service.overlay.FloatingBubbleService] y observar si
 * existe una sesión activa y reutilizable de MediaProjection.
 */
object CaptureOverlayBus {
    private val _state = MutableStateFlow<OverlayResultState?>(null)
    val state: StateFlow<OverlayResultState?> = _state.asStateFlow()

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _lastOcrOriginal = MutableStateFlow<String?>(null)
    val lastOcrOriginal: StateFlow<String?> = _lastOcrOriginal.asStateFlow()

    private val _lastOcrTranslated = MutableStateFlow<String?>(null)
    val lastOcrTranslated: StateFlow<String?> = _lastOcrTranslated.asStateFlow()

    fun emit(newState: OverlayResultState?) {
        _state.value = newState
        if (newState is OverlayResultState.Translated) {
            _lastOcrOriginal.value = newState.originalText
            _lastOcrTranslated.value = newState.translatedText
        }
    }

    fun clear() {
        _state.value = null
    }

    fun setSessionActive(active: Boolean) {
        _isSessionActive.value = active
    }
}
