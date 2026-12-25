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
        val target: AppLanguage
    ) : OverlayResultState

    data class Notice(
        val title: String,
        val message: String,
        val originalText: String? = null
    ) : OverlayResultState
}

/**
 * Canal interno en memoria (no usa Broadcast ni almacenamiento) para comunicar
 * [ScreenCaptureService] con [com.traductorflotante.service.overlay.FloatingBubbleService].
 */
object CaptureOverlayBus {
    private val _state = MutableStateFlow<OverlayResultState?>(null)
    val state: StateFlow<OverlayResultState?> = _state.asStateFlow()

    fun emit(newState: OverlayResultState?) {
        _state.value = newState
    }

    fun clear() {
        _state.value = null
    }
}
