package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage

enum class ModelState {
    UNKNOWN,
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    ERROR
}

sealed interface TranslationError {
    data object EmptyText : TranslationError
    data object UnsupportedLanguage : TranslationError
    data class ModelNotDownloaded(val language: AppLanguage) : TranslationError
    data class DownloadFailed(val detail: String?) : TranslationError
    data class TranslationFailed(val detail: String?) : TranslationError
}

sealed interface TranslationOutcome {
    data class Translated(
        val originalText: String,
        val translatedText: String,
        val source: AppLanguage,
        val target: AppLanguage,
        val fromCache: Boolean,
        val usedOnline: Boolean = false,
        val fellBackToOffline: Boolean = false
    ) : TranslationOutcome

    data class Skipped(
        val originalText: String,
        val reason: SkipReason,
        val detectedLanguage: AppLanguage? = null
    ) : TranslationOutcome

    data class Failure(val error: TranslationError) : TranslationOutcome
}

enum class SkipReason {
    POLICY_SINGLE_LANGUAGE,
    ALREADY_IN_TARGET_LANGUAGE,
    SAME_AS_PRIMARY_LANGUAGE
}

/**
 * Detector de idioma limitado exclusivamente a español e inglés.
 */
interface LanguageDetector {
    /**
     * Devuelve [AppLanguage.SPANISH], [AppLanguage.ENGLISH], o `null` si el idioma
     * no puede determinarse con confianza suficiente o no pertenece al par soportado.
     */
    suspend fun detect(text: String): AppLanguage?
    fun close() {}
}

/**
 * Motor local de traducción bidireccional español ↔ inglés.
 */
interface TranslationEngine {
    suspend fun isModelDownloaded(language: AppLanguage): Boolean
    suspend fun downloadModel(
        language: AppLanguage,
        requireWifi: Boolean
    ): Result<Unit>
    suspend fun deleteModel(language: AppLanguage): Result<Unit>
    suspend fun translate(
        text: String,
        source: AppLanguage,
        target: AppLanguage
    ): Result<String>
    fun close() {}
}
