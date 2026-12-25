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
    fun normalizeClamped_topMessage_doesNotDriftDownward() {
        val screenW = 1224
        val screenH = 2700
        val topMessage = ScreenRegionCropper.normalizeClamped(
            startRawX = 60f,
            startRawY = 180f,
            endRawX = 950f,
            endRawY = 310f,
            screenWidthPx = screenW,
            screenHeightPx = screenH
        )
        val mapped = ScreenRegionCropper.mapToBitmap(topMessage, screenW, screenH, screenW, screenH)
        assertEquals(PixelRect(60, 180, 950, 310), mapped)
    }

    @Test
    fun normalizeClamped_bottomLastMessage_clampsCleanlyToScreenEdge() {
        val screenW = 1224
        val screenH = 2700
        val lastMessage = ScreenRegionCropper.normalizeClamped(
            startRawX = 40f,
            startRawY = 2460f,
            endRawX = 1260f,
            endRawY = 2750f,
            screenWidthPx = screenW,
            screenHeightPx = screenH
        )
        val mapped = ScreenRegionCropper.mapToBitmap(lastMessage, screenW, screenH, screenW, screenH)
        assertEquals(PixelRect(40, 2460, 1224, 2700), mapped)
    }

    @Test
    fun normalizeClamped_leftRightEdgesAndMultiLine() {
        val screenW = 1224
        val screenH = 2700
        val multiLine = ScreenRegionCropper.normalizeClamped(
            startRawX = -15f,
            startRawY = 1500f,
            endRawX = 1240f,
            endRawY = 980f,
            screenWidthPx = screenW,
            screenHeightPx = screenH
        )
        assertEquals(PixelRect(0, 980, 1224, 1500), multiLine)
    }

    @Test
    fun isValidSelection_rejectsTinyAccidentalTaps() {
        assertFalse(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 20, 50), minSidePx = 16))
        assertFalse(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 60, 20), minSidePx = 16))
        assertTrue(ScreenRegionCropper.isValidSelection(PixelRect(10, 10, 100, 80), minSidePx = 16))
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

    @Test
    fun mapToBitmap_appliesControlledPaddingSafely() {
        val padded = ScreenRegionCropper.mapToBitmap(
            rect = PixelRect(40, 200, 900, 320),
            overlayWidthPx = 1224,
            overlayHeightPx = 2700,
            bitmapWidthPx = 1224,
            bitmapHeightPx = 2700,
            paddingXPx = 12,
            paddingYPx = 6
        )
        assertEquals(PixelRect(28, 194, 912, 326), padded)
    }
}
