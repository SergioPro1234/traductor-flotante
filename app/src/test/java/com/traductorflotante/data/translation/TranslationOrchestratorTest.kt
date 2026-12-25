package com.traductorflotante.data.translation

import com.traductorflotante.core.cache.TranslationLruCache
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.UserPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationOrchestratorTest {

    private class FakeDetector(
        private val mapping: Map<String, AppLanguage?>
    ) : LanguageDetector {
        override suspend fun detect(text: String): AppLanguage? = mapping[text.trim()]
    }

    private class FakeEngine(
        private val downloaded: MutableSet<AppLanguage> = mutableSetOf(
            AppLanguage.SPANISH,
            AppLanguage.ENGLISH
        ),
        private val customTranslations: Map<String, String> = emptyMap(),
        private val failWith: Throwable? = null
    ) : TranslationEngine {
        var translateCalls = 0

        override suspend fun isModelDownloaded(language: AppLanguage): Boolean =
            language in downloaded

        override suspend fun downloadModel(language: AppLanguage, requireWifi: Boolean): Result<Unit> {
            downloaded.add(language)
            return Result.success(Unit)
        }

        override suspend fun deleteModel(language: AppLanguage): Result<Unit> {
            downloaded.remove(language)
            return Result.success(Unit)
        }

        override suspend fun translate(
            text: String,
            source: AppLanguage,
            target: AppLanguage
        ): Result<String> {
            translateCalls++
            failWith?.let { return Result.failure(it) }
            val key = "${source.code}->${target.code}:$text"
            return Result.success(customTranslations[key] ?: "[${source.code}->${target.code}] $text")
        }
    }

    private val bothSpanishPrimary = UserPreferences(
        onboardingCompleted = true,
        primaryLanguage = AppLanguage.SPANISH,
        languageMode = LanguageMode.BOTH
    )

    private val bothEnglishPrimary = UserPreferences(
        onboardingCompleted = true,
        primaryLanguage = AppLanguage.ENGLISH,
        languageMode = LanguageMode.BOTH
    )

    @Test
    fun emptyText_returnsEmptyTextError() = runTest {
        val engine = FakeEngine()
        val orchestrator = TranslationOrchestrator(engine, FakeDetector(emptyMap()))

        val outcome = orchestrator.translateIncoming("   ", bothSpanishPrimary)
        assertEquals(TranslationOutcome.Failure(TranslationError.EmptyText), outcome)
        assertEquals(0, engine.translateCalls)
    }

    @Test
    fun singleLanguageMode_skipsTranslationWithoutCallingEngine() = runTest {
        val engine = FakeEngine()
        val detector = FakeDetector(mapOf("Hello" to AppLanguage.ENGLISH))
        val orchestrator = TranslationOrchestrator(engine, detector)

        val spanishOnly = bothSpanishPrimary.copy(languageMode = LanguageMode.SPANISH_ONLY)
        val outcome = orchestrator.translateIncoming("Hello", spanishOnly)

        assertTrue(outcome is TranslationOutcome.Skipped)
        assertEquals(SkipReason.POLICY_SINGLE_LANGUAGE, (outcome as TranslationOutcome.Skipped).reason)
        assertEquals(0, engine.translateCalls)
    }

    @Test
    fun textAlreadyInPrimaryLanguage_isSkipped() = runTest {
        val engine = FakeEngine()
        val detector = FakeDetector(mapOf("Hola amigo" to AppLanguage.SPANISH))
        val orchestrator = TranslationOrchestrator(engine, detector)

        val outcome = orchestrator.translateIncoming("Hola amigo", bothSpanishPrimary)
        assertTrue(outcome is TranslationOutcome.Skipped)
        assertEquals(SkipReason.SAME_AS_PRIMARY_LANGUAGE, (outcome as TranslationOutcome.Skipped).reason)
        assertEquals(0, engine.translateCalls)
    }

    @Test
    fun singleWordUndetected_perro_attemptsTranslationWithoutBlocking() = runTest {
        val engine = FakeEngine(
            customTranslations = mapOf(
                "es->en:perro" to "dog",
                "en->es:perro" to "perro"
            )
        )
        val detector = FakeDetector(mapOf("perro" to null))
        val orchestrator = TranslationOrchestrator(engine, detector)

        // Si el idioma principal es inglés, "perro" se traduce ES -> EN aunque ML Kit devuelva null
        val toEnglish = orchestrator.translateIncoming("perro", bothEnglishPrimary)
        assertEquals(
            TranslationOutcome.Translated(
                originalText = "perro",
                translatedText = "dog",
                source = AppLanguage.SPANISH,
                target = AppLanguage.ENGLISH,
                fromCache = false
            ),
            toEnglish
        )

        // Si el idioma principal es español y el resultado no cambia, se omite limpiamente
        val unchangedInSpanish = orchestrator.translateIncoming("perro", bothSpanishPrimary)
        assertTrue(unchangedInSpanish is TranslationOutcome.Skipped)
        assertEquals(
            SkipReason.SAME_AS_PRIMARY_LANGUAGE,
            (unchangedInSpanish as TranslationOutcome.Skipped).reason
        )
    }

    @Test
    fun slangExpression_idkBro_isNotBlockedByMissingOrWrongDetection() = runTest {
        val engine = FakeEngine(
            customTranslations = mapOf(
                "en->es:idk bro" to "no sé hermano"
            )
        )
        // Simulamos que el detector falla o confunde el idioma de "idk bro"
        val detector = FakeDetector(mapOf("idk bro" to null))
        val orchestrator = TranslationOrchestrator(engine, detector)

        // En Auto intenta traducir y entrega resultado natural sin censura
        val autoOutcome = orchestrator.translateIncoming("idk bro", bothSpanishPrimary)
        assertEquals(
            TranslationOutcome.Translated(
                originalText = "idk bro",
                translatedText = "no sé, hermano",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH,
                fromCache = false
            ),
            autoOutcome
        )

        // En dirección explícita EN -> ES aunque el detector diga ES erróneamente, respeta la dirección
        val misdetectedOrchestrator = TranslationOrchestrator(
            engine = FakeEngine(customTranslations = mapOf("en->es:idk bro" to "no sé hermano")),
            detector = FakeDetector(mapOf("idk bro" to AppLanguage.SPANISH))
        )
        val explicitOutcome = misdetectedOrchestrator.translateExplicit(
            text = "idk bro",
            source = AppLanguage.ENGLISH,
            target = AppLanguage.SPANISH,
            preferences = bothSpanishPrimary
        )
        assertEquals(
            TranslationOutcome.Translated(
                originalText = "idk bro",
                translatedText = "no sé, hermano",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH,
                fromCache = false
            ),
            explicitOutcome
        )
    }

    @Test
    fun missingModel_returnsModelNotDownloadedError() = runTest {
        val engine = FakeEngine(downloaded = mutableSetOf(AppLanguage.SPANISH))
        val detector = FakeDetector(mapOf("Press start" to AppLanguage.ENGLISH))
        val orchestrator = TranslationOrchestrator(engine, detector)

        val outcome = orchestrator.translateIncoming("Press start", bothSpanishPrimary)
        assertEquals(
            TranslationOutcome.Failure(TranslationError.ModelNotDownloaded(AppLanguage.ENGLISH)),
            outcome
        )
    }

    @Test
    fun bidirectionalTranslation_reusesInternalCacheOnRepeatedCall() = runTest {
        val engine = FakeEngine()
        val detector = FakeDetector(
            mapOf(
                "Press start" to AppLanguage.ENGLISH,
                "Hola mundo" to AppLanguage.SPANISH
            )
        )
        val orchestrator = TranslationOrchestrator(engine, detector, TranslationLruCache(10))

        // EN -> ES primera vez (motor)
        val firstEnEs = orchestrator.translateIncoming("Press start", bothSpanishPrimary)
        assertEquals(
            TranslationOutcome.Translated(
                originalText = "Press start",
                translatedText = "[en->es] Press start",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH,
                fromCache = false
            ),
            firstEnEs
        )

        // EN -> ES segunda vez (caché LRU interna)
        val secondEnEs = orchestrator.translateIncoming("Press start", bothSpanishPrimary)
        assertTrue((secondEnEs as TranslationOutcome.Translated).fromCache)
        assertEquals(1, engine.translateCalls)
        assertEquals(1, orchestrator.cacheSize())

        // ES -> EN explícito
        val esEn = orchestrator.translateExplicit(
            text = "Hola mundo",
            source = AppLanguage.SPANISH,
            target = AppLanguage.ENGLISH,
            preferences = bothSpanishPrimary
        )
        assertEquals(
            TranslationOutcome.Translated(
                originalText = "Hola mundo",
                translatedText = "[es->en] Hola mundo",
                source = AppLanguage.SPANISH,
                target = AppLanguage.ENGLISH,
                fromCache = false
            ),
            esEn
        )
        assertEquals(2, engine.translateCalls)
    }

    @Test
    fun engineFailure_returnsTranslationFailedError() = runTest {
        val engine = FakeEngine(failWith = IllegalStateException("offline failure"))
        val detector = FakeDetector(mapOf("Hello" to AppLanguage.ENGLISH))
        val orchestrator = TranslationOrchestrator(engine, detector)

        val outcome = orchestrator.translateIncoming("Hello", bothSpanishPrimary)
        assertEquals(
            TranslationOutcome.Failure(TranslationError.TranslationFailed("offline failure")),
            outcome
        )
    }
}
