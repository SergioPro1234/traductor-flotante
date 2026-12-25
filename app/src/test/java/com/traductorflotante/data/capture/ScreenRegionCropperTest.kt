package com.traductorflotante.data.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenRegionCropperTest {

    @Test
    fun normalize_worksRegardlessOfDragDirection() {
        val rect = ScreenRegionCropper.normalize(
            startX = 500f,
            startY = 800f,
            endX = 120f,
            endY = 300f
        )
        assertEquals(PixelRect(120, 300, 500, 800), rect)
        assertEquals(380, rect.width)
        assertEquals(500, rect.height)
    }

    @Test
    fun isValidSelection_rejectsTinyAccidentalTaps() {
        assertFalse(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 20, 50), minSidePx = 24))
        assertFalse(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 60, 20), minSidePx = 24))
        assertTrue(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 100, 80), minSidePx = 24))
    }

    @Test
    fun mapToBitmap_scalesAndClampsSafely() {
        val mapped = ScreenRegionCropper.mapToBitmap(
            rect = PixelRect(100, 200, 600, 800),
            overlayWidthPx = 1000,
            overlayHeightPx = 2000,
            bitmapWidthPx = 1080,
            bitmapHeightPx = 2400
        )
        assertEquals(PixelRect(108, 240, 648, 960), mapped)

        val clamped = ScreenRegionCropper.mapToBitmap(
            rect = PixelRect(-50, -50, 1500, 2500),
            overlayWidthPx = 1000,
            overlayHeightPx = 2000,
            bitmapWidthPx = 1080,
            bitmapHeightPx = 2400
        )
        assertEquals(PixelRect(0, 0, 1080, 2400), clamped)
    }
}
