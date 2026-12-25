package com.traductorflotante.data.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Administrador de dictado por voz basado en Android [SpeechRecognizer].
 *
 * - Solo escucha después de una acción explícita del usuario.
 * - No guarda audio ni grabaciones.
 * - Prioriza el reconocedor local offline cuando el dispositivo lo soporta (Android 12+).
 * - Informa con transparencia si utiliza el reconocedor estándar del sistema.
 */
class SpeechToTextManager(context: Context) {

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var resultCallback: ((String) -> Unit)? = null

    private val _state = MutableStateFlow<SpeechListenState>(SpeechListenState.Idle)
    val state: StateFlow<SpeechListenState> = _state.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    val isOnDeviceSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)

    val isRecognitionAvailable: Boolean
        get() = isOnDeviceSupported || SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit
    ) {
        if (!isRecognitionAvailable) {
            _state.value = SpeechListenState.Error(SpeechErrorKind.UNAVAILABLE)
            return
        }

        resultCallback = onFinalResult
        _partialText.value = ""

        val activeRecognizer = ensureRecognizer()
        val localeTag = when (language) {
            AppLanguage.SPANISH -> "es-ES"
            AppLanguage.ENGLISH -> "en-US"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }

        try {
            activeRecognizer.cancel()
            activeRecognizer.startListening(intent)
            _state.value = SpeechListenState.Listening
        } catch (exception: Exception) {
            _state.value = SpeechListenState.Error(SpeechErrorKind.UNKNOWN, exception.localizedMessage)
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
        if (_state.value == SpeechListenState.Listening) {
            _state.value = SpeechListenState.Processing
        }
    }

    fun cancel() {
        recognizer?.cancel()
        _partialText.value = ""
        _state.value = SpeechListenState.Idle
    }

    fun clearError() {
        if (_state.value is SpeechListenState.Error) {
            _state.value = SpeechListenState.Idle
        }
    }

    fun release() {
        runCatching { recognizer?.destroy() }
        recognizer = null
        resultCallback = null
        _partialText.value = ""
        _state.value = SpeechListenState.Idle
    }

    private fun ensureRecognizer(): SpeechRecognizer {
        recognizer?.let { return it }

        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }

        instance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = SpeechListenState.Listening
            }

            override fun onBeginningOfSpeech() {
                _state.value = SpeechListenState.Listening
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = SpeechListenState.Processing
            }

            override fun onError(error: Int) {
                _partialText.value = ""
                _state.value = SpeechListenState.Error(SpeechErrorMapper.mapErrorCode(error))
            }

            override fun onResults(results: Bundle?) {
                val best = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                _partialText.value = ""
                _state.value = SpeechListenState.Idle
                if (best.isNotEmpty()) {
                    resultCallback?.invoke(best)
                } else {
                    _state.value = SpeechListenState.Error(SpeechErrorKind.NO_MATCH)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _partialText.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        recognizer = instance
        return instance
    }
}
