package com.traductorflotante.service.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubblePositionCalculatorTest {

    @Test
    fun isTap_distinguishesTapFromDrag() {
        assertTrue(BubblePositionCalculator.isTap(100f, 200f, 106f, 205f, touchSlopPx = 16f))
        assertFalse(BubblePositionCalculator.isTap(100f, 200f, 140f, 200f, touchSlopPx = 16f))
        assertFalse(BubblePositionCalculator.isTap(100f, 200f, 100f, 250f, touchSlopPx = 16f))
    }

    @Test
    fun clampXAndY_keepBubbleInsideScreenBounds() {
        assertEquals(0, BubblePositionCalculator.clampX(-50, screenWidthPx = 1080, viewWidthPx = 160))
        assertEquals(920, BubblePositionCalculator.clampX(1200, screenWidthPx = 1080, viewWidthPx = 160))

        assertEquals(
            120,
            BubblePositionCalculator.clampY(
                y = 20,
                screenHeightPx = 2400,
                viewHeightPx = 160,
                topMarginPx = 120,
                bottomMarginPx = 140
            )
        )
        assertEquals(
            2100,
            BubblePositionCalculator.clampY(
                y = 2500,
                screenHeightPx = 2400,
                viewHeightPx = 160,
                topMarginPx = 120,
                bottomMarginPx = 140
            )
        )
    }

    @Test
    fun snapToNearestHorizontalEdge_snapsLeftOrRightCleanly() {
        assertEquals(
            24,
            BubblePositionCalculator.snapToNearestHorizontalEdge(
                currentX = 200,
                screenWidthPx = 1080,
                viewWidthPx = 160,
                edgeMarginPx = 24
            )
        )
        assertEquals(
            896,
            BubblePositionCalculator.snapToNearestHorizontalEdge(
                currentX = 700,
                screenWidthPx = 1080,
                viewWidthPx = 160,
                edgeMarginPx = 24
            )
        )
    }
}
