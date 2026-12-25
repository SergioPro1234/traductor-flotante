package com.traductorflotante.data.translation

import com.traductorflotante.core.cache.TranslationLruCache
import com.traductorflotante.core.language.LanguagePolicy
import com.traductorflotante.core.language.TranslationDecision
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.UserPreferences

/**
 * Orquestador central de traducción.
 * Garantiza:
 * 1. Validación de texto no vacío.
 * 2. Respeto estricto a [LanguagePolicy].
 * 3. Detección de idioma para no traducir textos que ya están en destino.
 * 4. Verificación explícita de modelos descargados.
 * 5. Uso de caché LRU en memoria antes de invocar ML Kit.
 */
class TranslationOrchestrator(
    private val engine: TranslationEngine,
    private val detector: LanguageDetector,
    private val cache: TranslationLruCache = TranslationLruCache(),
    private val slangGlossary: SlangGlossary = SlangGlossary()
) {

    /**
     * Traduce un texto detectando automáticamente si está en español o inglés,
     * respetando el idioma principal y el modo configurado por el usuario.
     */
    suspend fun translateIncoming(
        text: String,
        preferences: UserPreferences
    ): TranslationOutcome {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return TranslationOutcome.Failure(TranslationError.EmptyText)
        }

        if (!LanguagePolicy.isTranslationActive(preferences)) {
            return TranslationOutcome.Skipped(
                originalText = cleaned,
                reason = SkipReason.POLICY_SINGLE_LANGUAGE
            )
        }

        val detected = detector.detect(cleaned)
        if (detected == null) {
            // Para palabras aisladas o jerga corta (p. ej. "perro", "idk bro") donde ML Kit
            // no tiene confianza suficiente, intentamos traducir hacia el idioma principal
            // en lugar de bloquear con un error innecesario.
            val fallbackSource = if (preferences.primaryLanguage == AppLanguage.SPANISH) {
                AppLanguage.ENGLISH
            } else {
                AppLanguage.SPANISH
            }
            return executeTranslation(
                text = cleaned,
                source = fallbackSource,
                target = preferences.primaryLanguage,
                skipIfUnchanged = true
            )
        }

        return when (val decision = LanguagePolicy.evaluateIncoming(preferences, detected)) {
            TranslationDecision.NoTranslationNeeded -> TranslationOutcome.Skipped(
                originalText = cleaned,
                reason = SkipReason.SAME_AS_PRIMARY_LANGUAGE,
                detectedLanguage = detected
            )

            is TranslationDecision.Translate -> executeTranslation(
                text = cleaned,
                source = decision.source,
                target = decision.target
            )
        }
    }

    /**
     * Traduce de forma explícita entre [source] y [target] (por ejemplo EN → ES o ES → EN),
     * respetando la política de idioma del usuario y la dirección elegida sin bloquear
     * por detecciones imprecisas en palabras cortas o abreviaciones (como "idk bro").
     */
    suspend fun translateExplicit(
        text: String,
        source: AppLanguage,
        target: AppLanguage,
        preferences: UserPreferences,
        respectPolicy: Boolean = true
    ): TranslationOutcome {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return TranslationOutcome.Failure(TranslationError.EmptyText)
        }

        if (respectPolicy && !LanguagePolicy.isTranslationActive(preferences)) {
            return TranslationOutcome.Skipped(
                originalText = cleaned,
                reason = SkipReason.POLICY_SINGLE_LANGUAGE
            )
        }

        if (source == target) {
            return TranslationOutcome.Skipped(
                originalText = cleaned,
                reason = SkipReason.ALREADY_IN_TARGET_LANGUAGE,
                detectedLanguage = source
            )
        }

        return executeTranslation(
            text = cleaned,
            source = source,
            target = target
        )
    }

    suspend fun isModelDownloaded(language: AppLanguage): Boolean =
        engine.isModelDownloaded(language)

    suspend fun downloadModel(language: AppLanguage, requireWifi: Boolean): Result<Unit> =
        engine.downloadModel(language, requireWifi)

    suspend fun deleteModel(language: AppLanguage): Result<Unit> =
        engine.deleteModel(language)

    fun cacheSize(): Int = cache.size()

    fun clearCache() {
        cache.clear()
    }

    fun close() {
        engine.close()
        detector.close()
    }

    private suspend fun executeTranslation(
        text: String,
        source: AppLanguage,
        target: AppLanguage,
        skipIfUnchanged: Boolean = false
    ): TranslationOutcome {
        cache.get(source, target, text)?.let { cached ->
            return if (skipIfUnchanged && cached.trim().equals(text, ignoreCase = true)) {
                TranslationOutcome.Skipped(
                    originalText = text,
                    reason = SkipReason.SAME_AS_PRIMARY_LANGUAGE,
                    detectedLanguage = target
                )
            } else {
                TranslationOutcome.Translated(
                    originalText = text,
                    translatedText = cached,
                    source = source,
                    target = target,
                    fromCache = true
                )
            }
        }

        slangGlossary.matchExactExpression(text, source, target)?.let { naturalTranslation ->
            cache.put(source, target, text, naturalTranslation)
            return TranslationOutcome.Translated(
                originalText = text,
                translatedText = naturalTranslation,
                source = source,
                target = target,
                fromCache = false
            )
        }

        if (!engine.isModelDownloaded(source)) {
            return TranslationOutcome.Failure(TranslationError.ModelNotDownloaded(source))
        }
        if (!engine.isModelDownloaded(target)) {
            return TranslationOutcome.Failure(TranslationError.ModelNotDownloaded(target))
        }

        val preparedInput = ContextualTextNormalizer.prepareForTranslation(
            text = text,
            source = source,
            glossary = slangGlossary
        )

        return engine.translate(preparedInput.textForEngine, source, target).fold(
            onSuccess = { rawTranslated ->
                val translated = ContextualTextNormalizer.polishOutput(
                    originalText = text,
                    translatedText = rawTranslated,
                    source = source,
                    target = target,
                    preparedInput = preparedInput
                )
                cache.put(source, target, text, translated)
                if (skipIfUnchanged && translated.trim().equals(text, ignoreCase = true)) {
                    TranslationOutcome.Skipped(
                        originalText = text,
                        reason = SkipReason.SAME_AS_PRIMARY_LANGUAGE,
                        detectedLanguage = target
                    )
                } else {
                    TranslationOutcome.Translated(
                        originalText = text,
                        translatedText = translated,
                        source = source,
                        target = target,
                        fromCache = false
                    )
                }
            },
            onFailure = { error ->
                TranslationOutcome.Failure(TranslationError.TranslationFailed(error.localizedMessage))
            }
        )
    }
}
