package com.traductorflotante.data.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Administrador gratuito de lectura y pronunciación mediante Android [TextToSpeech].
 * Comprueba disponibilidad real de voces españolas e inglesas en el dispositivo
 * y permite detener inmediatamente cualquier reproducción.
 */
class TextToSpeechManager(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitializing = false

    private var lastSpokenText: String? = null
    private var lastSpokenLanguage: AppLanguage = AppLanguage.SPANISH
    private var pendingSpeak: Pair<String, AppLanguage>? = null

    private val _availability = MutableStateFlow(TtsAvailability())
    val availability: StateFlow<TtsAvailability> = _availability.asStateFlow()

    private val _playbackState = MutableStateFlow<TtsPlaybackState>(TtsPlaybackState.Idle)
    val playbackState: StateFlow<TtsPlaybackState> = _playbackState.asStateFlow()

    val hasLastText: Boolean get() = !lastSpokenText.isNullOrBlank()

    fun ensureInitialized() {
        if (tts != null || isInitializing) return
        isInitializing = true
        tts = TextToSpeech(appContext) { status ->
            isInitializing = false
            if (status == TextToSpeech.SUCCESS) {
                configureListener()
                refreshAvailability()
                pendingSpeak?.let { (text, lang) ->
                    pendingSpeak = null
                    speakInternal(text, lang)
                }
            } else {
                _availability.value = TtsAvailability(initialized = false, initFailed = true)
                _playbackState.value = TtsPlaybackState.Error("TTS initialization failed")
            }
        }
    }

    fun refreshAvailability() {
        val engine = tts ?: return
        val esAvailable = resolveSpanishLocale(engine) != null
        val enAvailable = resolveEnglishLocale(engine) != null
        _availability.value = TtsAvailability(
            initialized = true,
            spanishAvailable = esAvailable,
            englishAvailable = enAvailable,
            initFailed = false
        )
    }

    fun speak(text: String, language: AppLanguage) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return

        lastSpokenText = cleaned
        lastSpokenLanguage = language

        if (!_availability.value.initialized) {
            pendingSpeak = cleaned to language
            ensureInitialized()
            return
        }

        speakInternal(cleaned, language)
    }

    fun repeat() {
        val text = lastSpokenText ?: return
        speak(text, lastSpokenLanguage)
    }

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        _playbackState.value = TtsPlaybackState.Idle
    }

    fun shutdown() {
        pendingSpeak = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        _availability.value = TtsAvailability()
        _playbackState.value = TtsPlaybackState.Idle
    }

    private fun speakInternal(text: String, language: AppLanguage) {
        val engine = tts ?: return
        val locale = when (language) {
            AppLanguage.SPANISH -> resolveSpanishLocale(engine)
            AppLanguage.ENGLISH -> resolveEnglishLocale(engine)
        }

        if (locale == null) {
            _playbackState.value = TtsPlaybackState.MissingVoice(language)
            return
        }

        val setResult = engine.setLanguage(locale)
        if (setResult == TextToSpeech.LANG_MISSING_DATA ||
            setResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            _playbackState.value = TtsPlaybackState.MissingVoice(language)
            return
        }

        engine.stop()
        val utteranceId = UUID.randomUUID().toString()
        _playbackState.value = TtsPlaybackState.Speaking(language)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun configureListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                _playbackState.value = TtsPlaybackState.Idle
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _playbackState.value = TtsPlaybackState.Error(null)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _playbackState.value = TtsPlaybackState.Error("TTS error $errorCode")
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _playbackState.value = TtsPlaybackState.Idle
            }
        })
    }

    private fun resolveSpanishLocale(engine: TextToSpeech): Locale? {
        val candidates = listOf(
            Locale("es", "CL"),
            Locale("es", "ES"),
            Locale("es", "MX"),
            Locale("es")
        )
        return candidates.firstOrNull { isLocaleUsable(engine, it) }
    }

    private fun resolveEnglishLocale(engine: TextToSpeech): Locale? {
        val candidates = listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        return candidates.firstOrNull { isLocaleUsable(engine, it) }
    }

    private fun isLocaleUsable(engine: TextToSpeech, locale: Locale): Boolean {
        val result = engine.isLanguageAvailable(locale)
        return result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
    }
}
