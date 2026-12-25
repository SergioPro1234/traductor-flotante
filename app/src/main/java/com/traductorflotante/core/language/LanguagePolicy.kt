package com.traductorflotante.core.language

import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.UserPreferences

/**
 * Decisión pura sobre si un texto requiere traducción según la configuración del usuario.
 */
sealed interface TranslationDecision {
    data object NoTranslationNeeded : TranslationDecision
    data class Translate(
        val source: AppLanguage,
        val target: AppLanguage
    ) : TranslationDecision
}

/**
 * Política central de idiomas.
 * Garantiza que nunca se traduzca innecesariamente y que solo se usen español e inglés.
 */
object LanguagePolicy {

    /**
     * Evalúa si debe traducirse un texto recibido/en pantalla con idioma detectado [detectedLanguage].
     */
    fun evaluateIncoming(
        preferences: UserPreferences,
        detectedLanguage: AppLanguage
    ): TranslationDecision {
        return when (preferences.languageMode) {
            LanguageMode.SPANISH_ONLY -> TranslationDecision.NoTranslationNeeded
            LanguageMode.ENGLISH_ONLY -> TranslationDecision.NoTranslationNeeded
            LanguageMode.BOTH -> {
                if (detectedLanguage == preferences.primaryLanguage) {
                    TranslationDecision.NoTranslationNeeded
                } else {
                    TranslationDecision.Translate(
                        source = detectedLanguage,
                        target = preferences.primaryLanguage
                    )
                }
            }
        }
    }

    /**
     * Evalúa si un mensaje dictado o escrito por el usuario en su idioma principal
     * debe traducirse para responder en [targetLanguage].
     */
    fun evaluateOutgoing(
        preferences: UserPreferences,
        targetLanguage: AppLanguage
    ): TranslationDecision {
        return when (preferences.languageMode) {
            LanguageMode.SPANISH_ONLY -> TranslationDecision.NoTranslationNeeded
            LanguageMode.ENGLISH_ONLY -> TranslationDecision.NoTranslationNeeded
            LanguageMode.BOTH -> {
                if (preferences.primaryLanguage == targetLanguage) {
                    TranslationDecision.NoTranslationNeeded
                } else {
                    TranslationDecision.Translate(
                        source = preferences.primaryLanguage,
                        target = targetLanguage
                    )
                }
            }
        }
    }

    /**
     * Indica si la configuración actual habilita traducción automática bajo demanda.
     */
    fun isTranslationActive(preferences: UserPreferences): Boolean =
        preferences.languageMode == LanguageMode.BOTH
}
