package com.traductorflotante.service.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.data.capture.PixelRect
import com.traductorflotante.data.capture.ScreenRegionCropper

/**
 * Superposición temporal de pantalla completa (borde a borde, incluyendo cutout y barras)
 * que usa coordenadas absolutas de pantalla (rawX/rawY) para que el recorte coincida
 * exactamente con el texto seleccionado — tanto arriba como en el último mensaje abajo.
 */
class RegionSelectionOverlay(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onRegionSelected: (rect: PixelRect, screenWidth: Int, screenHeight: Int) -> Unit,
    private val onCancelled: () -> Unit
) {
    private var rootView: FrameLayout? = null
    val isShowing: Boolean get() = rootView != null

    fun show(language: AppLanguage) {
        if (rootView != null) return
        val es = language == AppLanguage.SPANISH
        val (realW, realH) = realScreenSize()

        val container = FrameLayout(context)
        val selectionCanvas = SelectionCanvasView(
            context = context,
            realScreenWidth = realW,
            realScreenHeight = realH,
            minSidePx = dp(16),
            onSelected = { rect ->
                hide()
                onRegionSelected(rect, realW, realH)
            }
        )
        container.addView(
            selectionCanvas,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(10), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#E60F172A"))
            }
            elevation = dp(8).toFloat()
        }

        topBar.addView(
            TextView(context).apply {
                text = if (es) "Marca el área de texto" else "Drag over text area"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setPadding(0, 0, dp(12), 0)
            }
        )

        topBar.addView(
            TextView(context).apply {
                text = if (es) "Cancelar" else "Cancel"
                setTextColor(Color.parseColor("#0F172A"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(18).toFloat()
                    setColor(Color.WHITE)
                }
                setOnClickListener {
                    hide()
                    onCancelled()
                }
            }
        )

        val topParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            topMargin = dp(44)
        }
        container.addView(topBar, topParams)

        val params = WindowManager.LayoutParams(
            realW,
            realH,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        rootView = container
        windowManager.addView(container, params)
    }

    fun hide() {
        rootView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
                // Ya removida
            }
        }
        rootView = null
    }

    private fun realScreenSize(): Pair<Int, Int> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}

private class SelectionCanvasView(
    context: Context,
    private val realScreenWidth: Int,
    private val realScreenHeight: Int,
    private val minSidePx: Int,
    private val onSelected: (rect: PixelRect) -> Unit
) : View(context) {

    private var startRawX = 0f
    private var startRawY = 0f
    private var currentRawX = 0f
    private var currentRawY = 0f
    private var isDragging = false
    private val viewLocation = IntArray(2)

    private val dimPaint = Paint().apply {
        color = Color.parseColor("#660F172A")
        style = Paint.Style.FILL
    }
    private val clearPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            2.5f,
            resources.displayMetrics
        )
    }
    private val drawRect = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)
        if (isDragging) {
            getLocationOnScreen(viewLocation)
            val rawRect = ScreenRegionCropper.normalizeClamped(
                startRawX = startRawX,
                startRawY = startRawY,
                endRawX = currentRawX,
                endRawY = currentRawY,
                screenWidthPx = realScreenWidth,
                screenHeightPx = realScreenHeight
            )
            // Traducir a coordenadas locales solo para dibujar exactamente bajo el dedo
            drawRect.set(
                (rawRect.left - viewLocation[0]).toFloat(),
                (rawRect.top - viewLocation[1]).toFloat(),
                (rawRect.right - viewLocation[0]).toFloat(),
                (rawRect.bottom - viewLocation[1]).toFloat()
            )
            canvas.drawRoundRect(drawRect, 14f, 14f, clearPaint)
            canvas.drawRoundRect(drawRect, 14f, 14f, borderPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startRawX = event.rawX
                startRawY = event.rawY
                currentRawX = event.rawX
                currentRawY = event.rawY
                isDragging = true
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                currentRawX = event.rawX
                currentRawY = event.rawY
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP -> {
                currentRawX = event.rawX
                currentRawY = event.rawY
                val rect = ScreenRegionCropper.normalizeClamped(
                    startRawX = startRawX,
                    startRawY = startRawY,
                    endRawX = currentRawX,
                    endRawY = currentRawY,
                    screenWidthPx = realScreenWidth,
                    screenHeightPx = realScreenHeight
                )
                isDragging = false
                invalidate()
                if (ScreenRegionCropper.isValidSelection(rect, minSidePx)) {
                    onSelected(rect)
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
