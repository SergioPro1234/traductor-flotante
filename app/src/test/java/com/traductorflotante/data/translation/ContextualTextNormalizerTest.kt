package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextualTextNormalizerTest {

    private val glossary = SlangGlossary()

    @Test
    fun urMiBestFriend_resolvesUrAsYouAreAndMiAsMy() {
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = "Ur mi best friend",
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )
        assertEquals("You're my best friend", prepared.textForEngine)
        assertTrue(prepared.protectedSpans.isEmpty())
    }

    @Test
    fun urMyBestFriend_resolvesUrAsYouAre() {
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = "Ur my best friend",
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )
        assertEquals("You're my best friend", prepared.textForEngine)
    }

    @Test
    fun thisAPruebaOfTheApp_infersIsAndProtectsPruebaFromMlKitDistortion() {
        val original = "This a prueba of the app"
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = original,
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )

        assertEquals("This is a 90800 of the app", prepared.textForEngine)
        assertEquals(mapOf("90800" to "prueba"), prepared.protectedSpans)

        // Simulando que ML Kit traduce el marco con género neutro/masculino sobre el marcador
        val restored = ContextualTextNormalizer.polishOutput(
            originalText = original,
            translatedText = "Esto es un 90800 de la aplicación",
            source = AppLanguage.ENGLISH,
            target = AppLanguage.SPANISH,
            preparedInput = prepared
        )
        assertEquals("Esta es una prueba de la aplicación", restored)
    }

    @Test
    fun iLoveMiPerro_normalizesMiAndProtectsPerro() {
        val original = "I love mi perro"
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = original,
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )

        assertEquals("I love my 90800", prepared.textForEngine)
        assertEquals(mapOf("90800" to "perro"), prepared.protectedSpans)

        val restored = ContextualTextNormalizer.polishOutput(
            originalText = original,
            translatedText = "Amo a mi 90800",
            source = AppLanguage.ENGLISH,
            target = AppLanguage.SPANISH,
            preparedInput = prepared
        )
        assertEquals("Amo a mi perro", restored)
    }

    @Test
    fun myAmigoIsHere_protectsAmigo() {
        val original = "My amigo is here"
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = original,
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )

        assertEquals("My 90800 is here", prepared.textForEngine)
        assertEquals(mapOf("90800" to "amigo"), prepared.protectedSpans)

        val restored = ContextualTextNormalizer.polishOutput(
            originalText = original,
            translatedText = "Mi 90800 está aquí",
            source = AppLanguage.ENGLISH,
            target = AppLanguage.SPANISH,
            preparedInput = prepared
        )
        assertEquals("Mi amigo está aquí", restored)
    }

    @Test
    fun pureEnglishAndPureSpanish_areNotCorruptedByProtection() {
        val pureEnglish = ContextualTextNormalizer.prepareForTranslation(
            text = "Press start to begin your next mission.",
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )
        assertEquals("Press start to begin your next mission.", pureEnglish.textForEngine)
        assertTrue(pureEnglish.protectedSpans.isEmpty())

        val pureSpanish = ContextualTextNormalizer.prepareForTranslation(
            text = "Esta es una prueba de la aplicación",
            source = AppLanguage.SPANISH,
            glossary = glossary
        )
        assertEquals("Esta es una prueba de la aplicación", pureSpanish.textForEngine)
        assertTrue(pureSpanish.protectedSpans.isEmpty())
    }

    @Test
    fun accentedSpanishWordInEnglishFrame_isProtected() {
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = "That canción is amazing",
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )
        assertEquals("That 90800 is amazing", prepared.textForEngine)
        assertEquals(mapOf("90800" to "canción"), prepared.protectedSpans)
    }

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
        assertEquals(
            "modelo r",
            ContextualTextNormalizer.normalizeForTranslation("modelo r", AppLanguage.ENGLISH, glossary)
        )
    }

    @Test
    fun meetExpressions_fixMistranslationWithoutBreakingNiceToMeetYou() {
        assertEquals(
            "¡Encuéntrame a las 17:16 con 2 amigos! Código 3/5",
            ContextualTextNormalizer.polishOutput(
                originalText = "Meet me at 17:16 with 2 friends! Code 3/5",
                translatedText = "¡Nos conoce a las 17:16 con 2 amigos! Código 3/5",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH
            )
        )

        assertEquals(
            "Encantado de conocerte",
            ContextualTextNormalizer.polishOutput(
                originalText = "Nice to meet you",
                translatedText = "Encantado de conocerte",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH
            )
        )

        assertEquals(
            "Reunámonos mañana",
            ContextualTextNormalizer.polishOutput(
                originalText = "Let's meet tomorrow",
                translatedText = "Vamos a conocernos mañana",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH
            )
        )

        assertEquals(
            "Deberíamos reunirnos de nuevo",
            ContextualTextNormalizer.polishOutput(
                originalText = "We should meet again",
                translatedText = "Deberíamos conocernos de nuevo",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH
            )
        )
    }

    @Test
    fun meetMeWithSpanglish_preservesAmigoAndFixesMeetMe() {
        val original = "Meet me at 17:16 with mi amigo"
        val prepared = ContextualTextNormalizer.prepareForTranslation(
            text = original,
            source = AppLanguage.ENGLISH,
            glossary = glossary
        )
        assertEquals("Meet me at 17:16 with my 90800", prepared.textForEngine)
        assertEquals(
            "Encuéntrame a las 17:16 con mi amigo",
            ContextualTextNormalizer.polishOutput(
                originalText = original,
                translatedText = "Nos conoce a las 17:16 con mi 90800",
                source = AppLanguage.ENGLISH,
                target = AppLanguage.SPANISH,
                preparedInput = prepared
            )
        )
    }
}
