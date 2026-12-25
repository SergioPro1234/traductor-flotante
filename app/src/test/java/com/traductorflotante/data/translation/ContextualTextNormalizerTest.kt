package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class ContextualTextNormalizerTest {

    private val glossary = SlangGlossary()

    @Test
    fun referenceMessage_resolvesUrAsYouAreAndNormalizesVocativeAndPronoun() {
        val input = "Idk bro, ur my best friend, i always support you"
        val normalized = ContextualTextNormalizer.normalizeForTranslation(
            text = input,
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )

        assertEquals(
            "I don't know, bro, you're my best friend, I always support you",
            normalized
        )

        val polished = ContextualTextNormalizer.polishOutput(
            originalText = input,
            translatedText = "No sé hermano, eres mi mejor amigo, siempre te apoyo",
            source = AppLanguage.ENGLISH,
            target = AppLanguage.SPANISH
        )
        assertEquals(
            "No sé, bro, eres mi mejor amigo, siempre te apoyo",
            polished
        )
    }

    @Test
    fun ur_distinguishesYouAreVsYourByContext() {
        assertEquals(
            "you're a genius",
            ContextualTextNormalizer.normalizeForTranslation("ur a genius", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "you're so funny",
            ContextualTextNormalizer.normalizeForTranslation("ur so funny", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "you're lying",
            ContextualTextNormalizer.normalizeForTranslation("ur lying", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "you're right",
            ContextualTextNormalizer.normalizeForTranslation("ur right", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "your phone is ringing",
            ContextualTextNormalizer.normalizeForTranslation("ur phone is ringing", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "your fault",
            ContextualTextNormalizer.normalizeForTranslation("ur fault", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "your best friend",
            ContextualTextNormalizer.normalizeForTranslation("ur best friend", AppLanguage.ENGLISH, glossary)
        )
    }

    @Test
    fun ambiguousR_andInformalContractions_resolveContextually() {
        assertEquals(
            "how are you",
            ContextualTextNormalizer.normalizeForTranslation("how r u", AppLanguage.ENGLISH, glossary)
        )
        assertEquals(
            "I'm not going to lie, don't be mad",
            ContextualTextNormalizer.normalizeForTranslation("im ngl, dont be mad", AppLanguage.ENGLISH, glossary)
        )
        // "r" aislado sin sujeto/contexto verbal no se modifica a ciegas
        assertEquals(
            "modelo r",
            ContextualTextNormalizer.normalizeForTranslation("modelo r", AppLanguage.ENGLISH, glossary)
        )
    }
}
