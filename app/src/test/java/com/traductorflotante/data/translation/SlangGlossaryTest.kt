package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SlangGlossaryTest {

    private val glossary = SlangGlossary()

    @Test
    fun exactExpressions_enToEs_preservesToneWithoutCensorship() {
        assertEquals(
            "¿qué mierda estás haciendo?",
            glossary.matchExactExpression("Wtf are you doing?", AppLanguage.ENGLISH, AppLanguage.SPANISH)
        )
        assertEquals(
            "cierra la puta boca",
            glossary.matchExactExpression("Shut the fuck up", AppLanguage.ENGLISH, AppLanguage.SPANISH)
        )
        assertEquals(
            "eres un imbécil",
            glossary.matchExactExpression("You're an asshole", AppLanguage.ENGLISH, AppLanguage.SPANISH)
        )
        assertEquals(
            "¿qué chucha?",
            glossary.matchExactExpression("What the fuck?", AppLanguage.ENGLISH, AppLanguage.SPANISH)
        )
        assertEquals(
            "no sé, hermano",
            glossary.matchExactExpression("idk bro", AppLanguage.ENGLISH, AppLanguage.SPANISH)
        )
    }

    @Test
    fun exactExpressions_esToEn_handlesChileanAndLatAmSlang() {
        assertEquals(
            "what the fuck?",
            glossary.matchExactExpression("¿Qué chucha?", AppLanguage.SPANISH, AppLanguage.ENGLISH)
        )
        assertEquals(
            "shut the fuck up",
            glossary.matchExactExpression("Cierra la puta boca", AppLanguage.SPANISH, AppLanguage.ENGLISH)
        )
        assertEquals(
            "motherfucker",
            glossary.matchExactExpression("ctm", AppLanguage.SPANISH, AppLanguage.ENGLISH)
        )
        assertNull(
            glossary.matchExactExpression("La casa azul es grande", AppLanguage.SPANISH, AppLanguage.ENGLISH)
        )
    }

    @Test
    fun expandAbbreviations_expandsInlineTokensForMlKit() {
        assertEquals(
            "I don't know bro, I am away from keyboard right now",
            glossary.expandAbbreviations("idk bro, I am afk rn", AppLanguage.ENGLISH)
        )
        assertEquals(
            "no te entiendo weón culiao",
            glossary.expandAbbreviations("no te entiendo wn qlo", AppLanguage.SPANISH)
        )
    }
}
