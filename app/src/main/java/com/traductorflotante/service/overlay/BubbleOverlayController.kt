package com.traductorflotante.service.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Utilidades puras de posicionamiento para la burbuja flotante
 * (fáciles de probar con pruebas unitarias en JVM).
 */
object BubblePositionCalculator {

    fun isTap(
        downRawX: Float,
        downRawY: Float,
        upRawX: Float,
        upRawY: Float,
        touchSlopPx: Float
    ): Boolean {
        return abs(upRawX - downRawX) <= touchSlopPx &&
            abs(upRawY - downRawY) <= touchSlopPx
    }

    fun clampX(x: Int, screenWidthPx: Int, viewWidthPx: Int): Int {
        val maxX = (screenWidthPx - viewWidthPx).coerceAtLeast(0)
        return x.coerceIn(0, maxX)
    }

    fun clampY(
        y: Int,
        screenHeightPx: Int,
        viewHeightPx: Int,
        topMarginPx: Int = 0,
        bottomMarginPx: Int = 0
    ): Int {
        val maxY = (screenHeightPx - viewHeightPx - bottomMarginPx).coerceAtLeast(topMarginPx)
        return y.coerceIn(topMarginPx, maxY)
    }

    fun snapToNearestHorizontalEdge(
        currentX: Int,
        screenWidthPx: Int,
        viewWidthPx: Int,
        edgeMarginPx: Int
    ): Int {
        val maxX = (screenWidthPx - viewWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val centerX = currentX + (viewWidthPx / 2)
        return if (centerX < screenWidthPx / 2) edgeMarginPx else maxX
    }
}

/**
 * Controlador central para iniciar, detener y observar el estado real
 * del servicio de burbuja flotante sin acoplar la UI al servicio.
 */
object BubbleOverlayController {

    const val ACTION_START = "com.traductorflotante.action.START_BUBBLE"
    const val ACTION_STOP = "com.traductorflotante.action.STOP_BUBBLE"
    const val EXTRA_OPEN_TRANSLATION_DEMO = "com.traductorflotante.extra.OPEN_TRANSLATION_DEMO"

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    internal fun setRunning(running: Boolean) {
        _isRunning.value = running
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun buildOverlayPermissionIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )

    fun start(context: Context): Boolean {
        if (!canDrawOverlays(context)) {
            return false
        }
        val intent = Intent(context, FloatingBubbleService::class.java).apply {
            action = ACTION_START
        }
        ContextCompat.startForegroundService(context, intent)
        return true
    }

    fun stop(context: Context) {
        val intent = Intent(context, FloatingBubbleService::class.java).apply {
            action = ACTION_STOP
        }
        context.stopService(intent)
        setRunning(false)
    }
}
