package com.traductorflotante.data.translation

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.tasks.await

/**
 * Detector de idioma on-device mediante ML Kit Language ID.
 * Acepta únicamente español ("es") e inglés ("en").
 */
class MlKitLanguageDetector(
    confidenceThreshold: Float = DEFAULT_CONFIDENCE_THRESHOLD
) : LanguageDetector {

    private val identifier: LanguageIdentifier = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(confidenceThreshold)
            .build()
    )

    override suspend fun detect(text: String): AppLanguage? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null

        return try {
            when (identifier.identifyLanguage(cleaned).await()) {
                "es" -> AppLanguage.SPANISH
                "en" -> AppLanguage.ENGLISH
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun close() {
        identifier.close()
    }

    companion object {
        const val DEFAULT_CONFIDENCE_THRESHOLD = 0.35f
    }
}
