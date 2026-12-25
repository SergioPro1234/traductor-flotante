package com.traductorflotante.data.ocr

import com.traductorflotante.data.capture.PixelRect
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatMetadataFilterTest {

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
    fun realTimeAndNumbersInsideMessage_arePreserved() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("Meet me at 17:16 today with 2 friends", PixelRect(20, 14, 940, 58)),
                OcrLine("17:20 vw", PixelRect(760, 72, 960, 104))
            ),
            imageWidth = 1000,
            imageHeight = 112
        )

        assertEquals(
            "Meet me at 17:16 today with 2 friends",
            ChatMetadataFilter.extractCleanMessage(doc)
        )
    }

    @Test
    fun separateSentences_keepLineBreak() {
        val doc = OcrDocument(
            lines = listOf(
                OcrLine("First sentence.", PixelRect(20, 10, 600, 48)),
                OcrLine("Second sentence.", PixelRect(20, 56, 650, 94)),
                OcrLine("16:45 vv", PixelRect(780, 100, 960, 130))
            ),
            imageWidth = 1000,
            imageHeight = 140
        )

        assertEquals(
            "First sentence.\nSecond sentence.",
            ChatMetadataFilter.extractCleanMessage(doc)
        )
    }
}
