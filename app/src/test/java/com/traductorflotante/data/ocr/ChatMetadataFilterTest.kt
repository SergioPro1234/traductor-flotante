package com.traductorflotante.data.ocr

import com.traductorflotante.data.capture.PixelRect
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatMetadataFilterTest {

    @Test
    fun regression_v043_miLoveAllCheckVariantsAreStripped() {
        val variants = listOf(
            "Mi love is all for my dog 17:45 ✓✓",
            "Mi love is all for my dog 17:45 ✓",
            "Mi love is all for my dog 17:45 V",
            "Mi love is all for my dog 17:45 VV",
            "Mi love is all for my dog 17:45 VW",
            "Mi love is all for my dog 17:45 V!",
            "Mi love is all for my dog 17:45 /",
            "Mi love is all for my dog 17:45 //",
            "Mi love is all for my dog 17:45✓✓",
            "Mi love is all for my dog 17:45V!",
            "Mi love is all for my dog 17:45/"
        )

        for (raw in variants) {
            val doc = OcrDocument(
                lines = listOf(OcrLine(raw, PixelRect(20, 20, 960, 66))),
                imageWidth = 1000,
                imageHeight = 90
            )
            assertEquals("Falló variante: $raw", "Mi love is all for my dog", ChatMetadataFilter.extractCleanMessage(doc))
        }
    }

    @Test
    fun screenshot2_stripsFditedoTimestampAndJoinsWrappedLines() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("Idk bro, ur my best friend, i always support", PixelRect(24, 18, 960, 62)),
                OcrLine("you", PixelRect(24, 68, 120, 112)),
                OcrLine("Fditedo 17:16", PixelRect(620, 116, 950, 150))
            ),
            imageWidth = 1000,
            imageHeight = 160
        )

        assertEquals(
            "Idk bro, ur my best friend, i always support you",
            ChatMetadataFilter.extractCleanMessage(doc)
        )
    }

    @Test
    fun screenshot1_stripsEditadoTimeAndVwChecks() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("my best friend, i always support", PixelRect(20, 20, 920, 64)),
                OcrLine("Editado 17:16 vw", PixelRect(560, 80, 970, 114))
            ),
            imageWidth = 1000,
            imageHeight = 125
        )

        assertEquals(
            "my best friend, i always support",
            ChatMetadataFilter.extractCleanMessage(doc)
        )
    }

    @Test
    fun trailingInlineMetadata_andBottomRightChecksAreRemoved() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("See you tomorrow Editado 17:16 vw", PixelRect(20, 16, 960, 60)),
                OcrLine("✓✓", PixelRect(900, 68, 960, 96))
            ),
            imageWidth = 1000,
            imageHeight = 100
        )

        assertEquals("See you tomorrow", ChatMetadataFilter.extractCleanMessage(doc))
    }

    @Test
    fun legitimateNumbersSlashesAndExclamations_arePreserved() {
        val samples = listOf(
            "Meet me at 17:16 today with 2 friends",
            "Order #42: 3/5 ready!",
            "Price is 10/20!",
            "See you at 18:30!",
            "Mi love is all for my dog!"
        )

        for (sample in samples) {
            val doc = OcrDocument(
                lines = listOf(OcrLine(sample, PixelRect(20, 14, 940, 58))),
                imageWidth = 1000,
                imageHeight = 80
            )
            assertEquals("No debía alterarse: $sample", sample, ChatMetadataFilter.extractCleanMessage(doc))
        }
    }

    @Test
    fun metadataOnlyOrEmpty_returnsEmptyString() {
        val metadataOnly = OcrDocument(
            lines = listOf(
                OcrLine("Editado 17:16 vw", PixelRect(580, 40, 960, 74)),
                OcrLine("17:45 /", PixelRect(720, 80, 960, 110))
            ),
            imageWidth = 1000,
            imageHeight = 120
        )
        assertEquals("", ChatMetadataFilter.extractCleanMessage(metadataOnly))
        assertEquals("", ChatMetadataFilter.extractCleanMessage(OcrDocument(emptyList(), 1000, 100)))
    }

    @Test
    fun separateSentences_andLongMultiLineMessages_keepReadableFlow() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("First sentence.", PixelRect(20, 10, 600, 48)),
                OcrLine("Second line keeps going", PixelRect(20, 56, 750, 94)),
                OcrLine("until the end of the thought.", PixelRect(20, 102, 820, 140)),
                OcrLine("16:45 V!", PixelRect(780, 148, 960, 180))
            ),
            imageWidth = 1000,
            imageHeight = 190
        )

        assertEquals(
            "First sentence.\nSecond line keeps going until the end of the thought.",
            ChatMetadataFilter.extractCleanMessage(doc)
        )
    }

    @Test
    fun profanityAndSlang_areNeverCensoredOrRemoved() {
        val doc = OcrDocument(
            lines = listOf(OcrLine("Shut the fuck up, wtf bro! 17:45 /", PixelRect(20, 16, 960, 60))),
            imageWidth = 1000,
            imageHeight = 80
        )
        assertEquals("Shut the fuck up, wtf bro!", ChatMetadataFilter.extractCleanMessage(doc))
    }
}
