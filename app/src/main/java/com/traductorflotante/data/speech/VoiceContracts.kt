package com.traductorflotante.data.speech

import com.traductorflotante.core.model.AppLanguage

sealed interface SpeechListenState {
    data object Idle : SpeechListenState
    data object Listening : SpeechListenState
    data object Processing : SpeechListenState
    data class Error(val reason: SpeechErrorKind, val detail: String? = null) : SpeechListenState
}

enum class SpeechErrorKind {
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    NO_MATCH,
    SPEECH_TIMEOUT,
    NETWORK_REQUIRED,
    AUDIO_ERROR,
    BUSY,
    UNKNOWN
}

data class TtsAvailability(
    val initialized: Boolean = false,
    val spanishAvailable: Boolean = false,
    val englishAvailable: Boolean = false,
    val initFailed: Boolean = false
) {
    fun isAvailable(language: AppLanguage): Boolean = when (language) {
        AppLanguage.SPANISH -> spanishAvailable
        AppLanguage.ENGLISH -> englishAvailable
    }
}

sealed interface TtsPlaybackState {
    data object Idle : TtsPlaybackState
    data class Speaking(val language: AppLanguage) : TtsPlaybackState
    data class MissingVoice(val language: AppLanguage) : TtsPlaybackState
    data class Error(val message: String?) : TtsPlaybackState
}

/**
 * Mapeo puro de códigos de error de Android SpeechRecognizer (probado en JVM).
 */
object SpeechErrorMapper {
    // Valores constantes oficiales de android.speech.SpeechRecognizer
    const val ERROR_NETWORK_TIMEOUT = 1
    const val ERROR_NETWORK = 2
    const val ERROR_AUDIO = 3
    const val ERROR_SERVER = 4
    const val ERROR_CLIENT = 5
    const val ERROR_SPEECH_TIMEOUT = 6
    const val ERROR_NO_MATCH = 7
    const val ERROR_RECOGNIZER_BUSY = 8
    const val ERROR_INSUFFICIENT_PERMISSIONS = 9
    const val ERROR_SERVER_DISCONNECTED = 11
    const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    const val ERROR_LANGUAGE_UNAVAILABLE = 13

    fun mapErrorCode(code: Int): SpeechErrorKind = when (code) {
        ERROR_INSUFFICIENT_PERMISSIONS -> SpeechErrorKind.PERMISSION_REQUIRED
        ERROR_NO_MATCH -> SpeechErrorKind.NO_MATCH
        ERROR_SPEECH_TIMEOUT -> SpeechErrorKind.SPEECH_TIMEOUT
        ERROR_NETWORK, ERROR_NETWORK_TIMEOUT, ERROR_SERVER, ERROR_SERVER_DISCONNECTED ->
            SpeechErrorKind.NETWORK_REQUIRED
        ERROR_AUDIO -> SpeechErrorKind.AUDIO_ERROR
        ERROR_RECOGNIZER_BUSY -> SpeechErrorKind.BUSY
        ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> SpeechErrorKind.UNAVAILABLE
        else -> SpeechErrorKind.UNKNOWN
    }

    fun userMessage(kind: SpeechErrorKind, isSpanishUi: Boolean): String = when (kind) {
        SpeechErrorKind.UNAVAILABLE -> if (isSpanishUi) {
            "El reconocimiento de voz no está disponible en este dispositivo."
        } else {
            "Speech recognition is not available on this device."
        }
        SpeechErrorKind.PERMISSION_REQUIRED -> if (isSpanishUi) {
            "Se necesita permiso de micrófono para dictar."
        } else {
            "Microphone permission is required for dictation."
        }
        SpeechErrorKind.NO_MATCH -> if (isSpanishUi) {
            "No se pudo entender lo que dijiste. Intenta hablar más claro o cerca del micrófono."
        } else {
            "Could not understand your speech. Try speaking clearly closer to the microphone."
        }
        SpeechErrorKind.SPEECH_TIMEOUT -> if (isSpanishUi) {
            "No se detectó voz. Toca el micrófono para intentar de nuevo."
        } else {
            "No speech detected. Tap the microphone to try again."
        }
        SpeechErrorKind.NETWORK_REQUIRED -> if (isSpanishUi) {
            "El reconocimiento de voz de este equipo requiere conexión a Internet."
        } else {
            "Speech recognition on this device requires an Internet connection."
        }
        SpeechErrorKind.AUDIO_ERROR -> if (isSpanishUi) {
            "Error de audio con el micrófono. Revisa que no esté en uso por otra app."
        } else {
            "Microphone audio error. Make sure no other app is using it."
        }
        SpeechErrorKind.BUSY -> if (isSpanishUi) {
            "El reconocedor está ocupado. Espera un momento e intenta de nuevo."
        } else {
            "Speech recognizer is busy. Wait a moment and try again."
        }
        SpeechErrorKind.UNKNOWN -> if (isSpanishUi) {
            "No se pudo completar el dictado. Intenta nuevamente."
        } else {
            "Dictation failed. Please try again."
        }
    }
}
