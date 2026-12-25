package com.traductorflotante.data.capture

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Rectángulo puro en píxeles (sin dependencia de Android [android.graphics.Rect])
 * para facilitar pruebas unitarias en JVM.
 */
data class PixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

/**
 * Cálculos puros para normalizar, validar y escalar la región rectangular
 * marcada por el usuario hacia las dimensiones reales del fotograma capturado.
 */
object ScreenRegionCropper {

    fun normalize(startX: Float, startY: Float, endX: Float, endY: Float): PixelRect {
        val left = min(startX, endX).roundToInt()
        val top = min(startY, endY).roundToInt()
        val right = max(startX, endX).roundToInt()
        val bottom = max(startY, endY).roundToInt()
        return PixelRect(left = left, top = top, right = right, bottom = bottom)
    }

    /**
     * Normaliza un rectángulo usando coordenadas absolutas de pantalla (rawX, rawY)
     * acotadas a [0..screenWidth, 0..screenHeight] para evitar desplazamientos por
     * barra de estado, notch o barra de navegación.
     */
    fun normalizeClamped(
        startRawX: Float,
        startRawY: Float,
        endRawX: Float,
        endRawY: Float,
        screenWidthPx: Int,
        screenHeightPx: Int
    ): PixelRect {
        val maxW = screenWidthPx.coerceAtLeast(0).toFloat()
        val maxH = screenHeightPx.coerceAtLeast(0).toFloat()
        val sX = startRawX.coerceIn(0f, maxW)
        val sY = startRawY.coerceIn(0f, maxH)
        val eX = endRawX.coerceIn(0f, maxW)
        val eY = endRawY.coerceIn(0f, maxH)
        return normalize(sX, sY, eX, eY)
    }

    fun isValidSelection(rect: PixelRect, minSidePx: Int): Boolean {
        return rect.width >= minSidePx && rect.height >= minSidePx
    }

    /**
     * Convierte un rectángulo en coordenadas de pantalla hacia las dimensiones reales
     * del Bitmap capturado. Permite un margen controlado y pequeño para evitar cortar
     * la primera o última letra sin invadir mensajes vecinos.
     */
    fun mapToBitmap(
        rect: PixelRect,
        overlayWidthPx: Int,
        overlayHeightPx: Int,
        bitmapWidthPx: Int,
        bitmapHeightPx: Int,
        paddingXPx: Int = 0,
        paddingYPx: Int = 0
    ): PixelRect {
        if (overlayWidthPx <= 0 || overlayHeightPx <= 0 || bitmapWidthPx <= 0 || bitmapHeightPx <= 0) {
            return PixelRect(0, 0, 0, 0)
        }

        val scaleX = bitmapWidthPx.toFloat() / overlayWidthPx.toFloat()
        val scaleY = bitmapHeightPx.toFloat() / overlayHeightPx.toFloat()

        val left = ((rect.left * scaleX).roundToInt() - paddingXPx).coerceIn(0, bitmapWidthPx - 1)
        val top = ((rect.top * scaleY).roundToInt() - paddingYPx).coerceIn(0, bitmapHeightPx - 1)
        val right = ((rect.right * scaleX).roundToInt() + paddingXPx).coerceIn(left + 1, bitmapWidthPx)
        val bottom = ((rect.bottom * scaleY).roundToInt() + paddingYPx).coerceIn(top + 1, bitmapHeightPx)

        return PixelRect(left = left, top = top, right = right, bottom = bottom)
    }
}
