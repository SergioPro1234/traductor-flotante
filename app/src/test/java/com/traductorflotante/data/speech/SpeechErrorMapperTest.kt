package com.traductorflotante.data.speech

import com.traductorflotante.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechErrorMapperTest {

    @Test
    fun mapsAllStandardSpeechRecognizerErrors() {
        assertEquals(
            SpeechErrorKind.PERMISSION_REQUIRED,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_INSUFFICIENT_PERMISSIONS)
        )
        assertEquals(
            SpeechErrorKind.NO_MATCH,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_NO_MATCH)
        )
        assertEquals(
            SpeechErrorKind.SPEECH_TIMEOUT,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_SPEECH_TIMEOUT)
        )
        assertEquals(
            SpeechErrorKind.NETWORK_REQUIRED,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_NETWORK)
        )
        assertEquals(
            SpeechErrorKind.NETWORK_REQUIRED,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_NETWORK_TIMEOUT)
        )
        assertEquals(
            SpeechErrorKind.NETWORK_REQUIRED,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_SERVER)
        )
        assertEquals(
            SpeechErrorKind.NETWORK_REQUIRED,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_SERVER_DISCONNECTED)
        )
        assertEquals(
            SpeechErrorKind.AUDIO_ERROR,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_AUDIO)
        )
        assertEquals(
            SpeechErrorKind.BUSY,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_RECOGNIZER_BUSY)
        )
        assertEquals(
            SpeechErrorKind.UNAVAILABLE,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_LANGUAGE_UNAVAILABLE)
        )
        assertEquals(
            SpeechErrorKind.UNAVAILABLE,
            SpeechErrorMapper.mapErrorCode(SpeechErrorMapper.ERROR_LANGUAGE_NOT_SUPPORTED)
        )
        assertEquals(
            SpeechErrorKind.UNKNOWN,
            SpeechErrorMapper.mapErrorCode(999)
        )
    }

    @Test
    fun userMessagesAreNonBlankInSpanishAndEnglish() {
        for (kind in SpeechErrorKind.entries) {
            val es = SpeechErrorMapper.userMessage(kind, isSpanishUi = true)
            val en = SpeechErrorMapper.userMessage(kind, isSpanishUi = false)
            assertTrue("Spanish message blank for $kind", es.isNotBlank())
            assertTrue("English message blank for $kind", en.isNotBlank())
        }
    }

    @Test
    fun ttsAvailabilityChecksPerLanguage() {
        val esOnly = TtsAvailability(initialized = true, spanishAvailable = true, englishAvailable = false)
        assertTrue(esOnly.isAvailable(AppLanguage.SPANISH))
        assertFalse(esOnly.isAvailable(AppLanguage.ENGLISH))

        val enOnly = TtsAvailability(initialized = true, spanishAvailable = false, englishAvailable = true)
        assertFalse(enOnly.isAvailable(AppLanguage.SPANISH))
        assertTrue(enOnly.isAvailable(AppLanguage.ENGLISH))

        val none = TtsAvailability()
        assertFalse(none.isAvailable(AppLanguage.SPANISH))
        assertFalse(none.isAvailable(AppLanguage.ENGLISH))
    }
}
