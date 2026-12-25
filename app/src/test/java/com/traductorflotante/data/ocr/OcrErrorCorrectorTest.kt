package com.traductorflotante.data.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class OcrErrorCorrectorTest {

    @Test
    fun correctsKnownDigitLetterConfusionsInSentenceContext() {
        assertEquals(
            "Mi love is all for my dog",
            OcrErrorCorrector.correct("Mi love is all for my do9")
        )
        assertEquals(
            "That is good news",
            OcrErrorCorrector.correct("That is g00d news")
        )
        assertEquals(
            "My amigo is here",
            OcrErrorCorrector.correct("My ami9o is here")
        )
    }

    @Test
    fun preservesUsernamesCodesAndLegitimateNumbers() {
        assertEquals("Contact @do9 now", OcrErrorCorrector.correct("Contact @do9 now"))
        assertEquals("Use code do9", OcrErrorCorrector.correct("Use code do9"))
        assertEquals("My user is do9", OcrErrorCorrector.correct("My user is do9"))
        assertEquals("PS5 game at 60fps", OcrErrorCorrector.correct("PS5 game at 60fps"))
        assertEquals("Order #42 is ready", OcrErrorCorrector.correct("Order #42 is ready"))
        assertEquals("Code AB92 verified", OcrErrorCorrector.correct("Code AB92 verified"))
        assertEquals("do9", OcrErrorCorrector.correct("do9"))
        assertEquals("I bought 2 dogs", OcrErrorCorrector.correct("I bought 2 dogs"))
    }

    @Test
    fun keepsProfanityAndAmbiguousTextUnchanged() {
        assertEquals(
            "Wtf are you doing?",
            OcrErrorCorrector.correct("Wtf are you doing?")
        )
        assertEquals(
            "That ca7 is weird",
            OcrErrorCorrector.correct("That ca7 is weird")
        )
        assertEquals("", OcrErrorCorrector.correct(""))
    }

    @Test
    fun normalizesInconsistentCasingInCommonWordsOnly() {
        assertEquals(
            "Nice to meet you, i see you later",
            OcrErrorCorrector.correct("Nice to meet yOu, i see you later")
        )
        assertEquals(
            "See the friend later",
            OcrErrorCorrector.correct("See tHe friend later")
        )
        assertEquals(
            "Open YouTube and NASA docs with code A7B9",
            OcrErrorCorrector.correct("Open YouTube and NASA docs with code A7B9")
        )
        assertEquals(
            "Use WhatsApp on iPhone now",
            OcrErrorCorrector.correct("Use WhatsApp on iPhone now")
        )
    }
}
