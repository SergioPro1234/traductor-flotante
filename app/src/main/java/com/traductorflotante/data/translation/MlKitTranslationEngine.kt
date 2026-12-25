package com.traductorflotante.data.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Motor gratuito de traducción on-device con Google ML Kit.
 * Limitado exclusivamente a los modelos de español e inglés (~30 MB c/u).
 */
class MlKitTranslationEngine : TranslationEngine {

    private val modelManager = RemoteModelManager.getInstance()
    private val translators = ConcurrentHashMap<Pair<AppLanguage, AppLanguage>, Translator>()

    override suspend fun isModelDownloaded(language: AppLanguage): Boolean {
        return try {
            val model = TranslateRemoteModel.Builder(language.toMlKitCode()).build()
            modelManager.isModelDownloaded(model).await()
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun downloadModel(
        language: AppLanguage,
        requireWifi: Boolean
    ): Result<Unit> {
        return try {
            val model = TranslateRemoteModel.Builder(language.toMlKitCode()).build()
            val conditions = DownloadConditions.Builder().apply {
                if (requireWifi) {
                    requireWifi()
                }
            }.build()
            modelManager.download(model, conditions).await()
            Result.success(Unit)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    override suspend fun deleteModel(language: AppLanguage): Result<Unit> {
        return try {
            val model = TranslateRemoteModel.Builder(language.toMlKitCode()).build()
            modelManager.deleteDownloadedModel(model).await()
            Result.success(Unit)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    override suspend fun translate(
        text: String,
        source: AppLanguage,
        target: AppLanguage
    ): Result<String> {
        if (source == target) return Result.success(text)
        return try {
            val translator = getOrCreateTranslator(source, target)
            val result = translator.translate(text).await()
            Result.success(result)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    override fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
    }

    private fun getOrCreateTranslator(
        source: AppLanguage,
        target: AppLanguage
    ): Translator {
        return translators.getOrPut(source to target) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source.toMlKitCode())
                .setTargetLanguage(target.toMlKitCode())
                .build()
            Translation.getClient(options)
        }
    }

    private fun AppLanguage.toMlKitCode(): String = when (this) {
        AppLanguage.SPANISH -> TranslateLanguage.SPANISH
        AppLanguage.ENGLISH -> TranslateLanguage.ENGLISH
    }
}
