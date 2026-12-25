package com.traductorflotante.core.language

import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePolicyTest {

    @Test
    fun spanishOnly_neverTranslatesIncomingOrOutgoing() {
        val prefs = UserPreferences(
            onboardingCompleted = true,
            primaryLanguage = AppLanguage.SPANISH,
            languageMode = LanguageMode.SPANISH_ONLY
        )

        assertFalse(LanguagePolicy.isTranslationActive(prefs))
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateIncoming(prefs, AppLanguage.ENGLISH)
        )
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateIncoming(prefs, AppLanguage.SPANISH)
        )
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateOutgoing(prefs, AppLanguage.ENGLISH)
        )
    }

    @Test
    fun englishOnly_neverTranslatesIncomingOrOutgoing() {
        val prefs = UserPreferences(
            onboardingCompleted = true,
            primaryLanguage = AppLanguage.ENGLISH,
            languageMode = LanguageMode.ENGLISH_ONLY
        )

        assertFalse(LanguagePolicy.isTranslationActive(prefs))
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateIncoming(prefs, AppLanguage.SPANISH)
        )
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateOutgoing(prefs, AppLanguage.SPANISH)
        )
    }

    @Test
    fun bothMode_translatesOnlyWhenLanguagesDiffer() {
        val prefs = UserPreferences(
            onboardingCompleted = true,
            primaryLanguage = AppLanguage.SPANISH,
            languageMode = LanguageMode.BOTH
        )

        assertTrue(LanguagePolicy.isTranslationActive(prefs))
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateIncoming(prefs, AppLanguage.SPANISH)
        )
        assertEquals(
            TranslationDecision.Translate(source = AppLanguage.ENGLISH, target = AppLanguage.SPANISH),
            LanguagePolicy.evaluateIncoming(prefs, AppLanguage.ENGLISH)
        )
        assertEquals(
            TranslationDecision.Translate(source = AppLanguage.SPANISH, target = AppLanguage.ENGLISH),
            LanguagePolicy.evaluateOutgoing(prefs, AppLanguage.ENGLISH)
        )
        assertEquals(
            TranslationDecision.NoTranslationNeeded,
            LanguagePolicy.evaluateOutgoing(prefs, AppLanguage.SPANISH)
        )
    }

    @Test
    fun preferenceKeys_roundTripAndSafeDefaults() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode(null))

        assertEquals(LanguageMode.SPANISH_ONLY, LanguageMode.fromKey("es_only"))
        assertEquals(LanguageMode.BOTH, LanguageMode.fromKey("both"))
        assertEquals(LanguageMode.ENGLISH_ONLY, LanguageMode.fromKey("en_only"))
        assertEquals(LanguageMode.BOTH, LanguageMode.fromKey("unknown"))

        assertEquals(
            com.traductorflotante.core.model.CaptureMode.FULL_SCREEN,
            com.traductorflotante.core.model.CaptureMode.fromKey("full_screen")
        )
        assertEquals(
            com.traductorflotante.core.model.CaptureMode.SINGLE_APP,
            com.traductorflotante.core.model.CaptureMode.fromKey("single_app")
        )
        assertEquals(
            com.traductorflotante.core.model.CaptureMode.UNSET,
            com.traductorflotante.core.model.CaptureMode.fromKey(null)
        )

        assertEquals(
            com.traductorflotante.core.model.TranslationMode.OFFLINE,
            com.traductorflotante.core.model.TranslationMode.fromKey("offline")
        )
        assertEquals(
            com.traductorflotante.core.model.TranslationMode.ONLINE,
            com.traductorflotante.core.model.TranslationMode.fromKey("online")
        )
        assertEquals(
            com.traductorflotante.core.model.TranslationMode.UNSET,
            com.traductorflotante.core.model.TranslationMode.fromKey(null)
        )
    }
}
