package com.traductorflotante.service.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.UserPreferences

/**
 * Administra la burbuja flotante circular y su panel compacto usando vistas nativas
 * ligeras sobre [WindowManager] para máxima estabilidad en Android 8–15 / HONOR MagicOS.
 */
class BubbleViewManager(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onOpenTranslator: () -> Unit,
    private val onOpenHome: () -> Unit,
    private val onDisableBubble: () -> Unit
) {

    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var currentPreferences: UserPreferences = UserPreferences()
    private val touchSlopPx = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    val isBubbleAttached: Boolean get() = bubbleView != null
    val isPanelOpen: Boolean get() = panelView != null

    fun updatePreferences(preferences: UserPreferences) {
        currentPreferences = preferences
        if (isPanelOpen) {
            hidePanel()
            showPanel()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showBubble() {
        if (bubbleView != null) return

        val (screenW, screenH) = screenSize()
        val bubbleSize = dp(56)
        val edgeMargin = dp(12)
        val topMargin = dp(64)
        val bottomMargin = dp(72)

        val params = WindowManager.LayoutParams(
            bubbleSize,
            bubbleSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenW - bubbleSize - edgeMargin
            y = BubblePositionCalculator.clampY(
                y = screenH / 3,
                screenHeightPx = screenH,
                viewHeightPx = bubbleSize,
                topMarginPx = topMargin,
                bottomMarginPx = bottomMargin
            )
        }

        val view = createBubbleView(bubbleSize)
        var initialX = 0
        var initialY = 0
        var downRawX = 0f
        var downRawY = 0f

        view.setOnTouchListener { _, event ->
            val currentParams = bubbleParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = currentParams.x
                    initialY = currentParams.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val (w, h) = screenSize()
                    val deltaX = (event.rawX - downRawX).toInt()
                    val deltaY = (event.rawY - downRawY).toInt()
                    currentParams.x = BubblePositionCalculator.clampX(
                        x = initialX + deltaX,
                        screenWidthPx = w,
                        viewWidthPx = bubbleSize
                    )
                    currentParams.y = BubblePositionCalculator.clampY(
                        y = initialY + deltaY,
                        screenHeightPx = h,
                        viewHeightPx = bubbleSize,
                        topMarginPx = topMargin,
                        bottomMarginPx = bottomMargin
                    )
                    updateViewLayoutSafely(view, currentParams)
                    if (isPanelOpen) {
                        hidePanel()
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val (w, _) = screenSize()
                    if (BubblePositionCalculator.isTap(
                            downRawX = downRawX,
                            downRawY = downRawY,
                            upRawX = event.rawX,
                            upRawY = event.rawY,
                            touchSlopPx = touchSlopPx
                        )
                    ) {
                        togglePanel()
                    } else {
                        currentParams.x = BubblePositionCalculator.snapToNearestHorizontalEdge(
                            currentX = currentParams.x,
                            screenWidthPx = w,
                            viewWidthPx = bubbleSize,
                            edgeMarginPx = edgeMargin
                        )
                        updateViewLayoutSafely(view, currentParams)
                    }
                    true
                }

                else -> false
            }
        }

        bubbleView = view
        bubbleParams = params
        windowManager.addView(view, params)
    }

    fun hideBubble() {
        hidePanel()
        bubbleView?.let { removeViewSafely(it) }
        bubbleView = null
        bubbleParams = null
    }

    fun togglePanel() {
        if (isPanelOpen) hidePanel() else showPanel()
    }

    fun showPanel() {
        if (panelView != null) return
        val anchor = bubbleParams ?: return

        val (screenW, screenH) = screenSize()
        val panelWidth = dp(248).coerceAtMost(screenW - dp(32))
        val approxPanelHeight = dp(232)
        val margin = dp(12)
        val bubbleSize = dp(56)

        val openOnRight = anchor.x + (bubbleSize / 2) < screenW / 2
        val targetX = if (openOnRight) {
            anchor.x + bubbleSize + dp(8)
        } else {
            anchor.x - panelWidth - dp(8)
        }
        val clampedX = BubblePositionCalculator.clampX(
            x = targetX,
            screenWidthPx = screenW - margin,
            viewWidthPx = panelWidth
        ).coerceAtLeast(margin)

        val clampedY = BubblePositionCalculator.clampY(
            y = anchor.y - dp(8),
            screenHeightPx = screenH,
            viewHeightPx = approxPanelHeight,
            topMarginPx = dp(48),
            bottomMarginPx = dp(48)
        )

        val params = WindowManager.LayoutParams(
            panelWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = clampedX
            y = clampedY
        }

        val view = createPanelView()
        view.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                hidePanel()
                true
            } else {
                false
            }
        }

        panelView = view
        panelParams = params
        windowManager.addView(view, params)
    }

    fun hidePanel() {
        panelView?.let { removeViewSafely(it) }
        panelView = null
        panelParams = null
    }

    fun onConfigurationChanged() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val (w, h) = screenSize()
        val bubbleSize = dp(56)
        params.x = BubblePositionCalculator.snapToNearestHorizontalEdge(
            currentX = params.x,
            screenWidthPx = w,
            viewWidthPx = bubbleSize,
            edgeMarginPx = dp(12)
        )
        params.y = BubblePositionCalculator.clampY(
            y = params.y,
            screenHeightPx = h,
            viewHeightPx = bubbleSize,
            topMarginPx = dp(64),
            bottomMarginPx = dp(72)
        )
        updateViewLayoutSafely(view, params)
        if (isPanelOpen) {
            hidePanel()
        }
    }

    private fun createBubbleView(sizePx: Int): View {
        val container = ImageView(context).apply {
            setImageResource(com.traductorflotante.R.drawable.ic_launcher_foreground)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0E6BA8"))
                setStroke(dp(2), Color.WHITE)
            }
            elevation = dp(10).toFloat()
            clipToOutline = true
            contentDescription = if (currentPreferences.primaryLanguage == AppLanguage.SPANISH) {
                "Burbuja de Traductor Flotante"
            } else {
                "Floating Translator bubble"
            }
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
        }
        return container
    }

    private fun createPanelView(): View {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val es = currentPreferences.primaryLanguage == AppLanguage.SPANISH

        val cardBg = if (isDark) Color.parseColor("#151F32") else Color.WHITE
        val borderColor = if (isDark) Color.parseColor("#283548") else Color.parseColor("#E2E8F0")
        val titleColor = if (isDark) Color.parseColor("#F1F5F9") else Color.parseColor("#0F172A")
        val subtitleColor = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val primaryBg = Color.parseColor("#0E6BA8")
        val secondaryBg = if (isDark) Color.parseColor("#1E293B") else Color.parseColor("#EBF0F5")
        val dangerBg = if (isDark) Color.parseColor("#451A1A") else Color.parseColor("#FEE2E2")
        val dangerFg = if (isDark) Color.parseColor("#FCA5A5") else Color.parseColor("#B91C1C")

        val modeText = when (currentPreferences.languageMode) {
            LanguageMode.SPANISH_ONLY -> if (es) "Solo español" else "Spanish only"
            LanguageMode.BOTH -> "ES ↔ EN"
            LanguageMode.ENGLISH_ONLY -> if (es) "Solo inglés" else "English only"
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(cardBg)
                setStroke(dp(1), borderColor)
            }
            elevation = dp(12).toFloat()
        }

        // Header row
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleColumn.addView(
            TextView(context).apply {
                text = "Traductor Flotante"
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        titleColumn.addView(
            TextView(context).apply {
                text = modeText
                setTextColor(subtitleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            }
        )
        header.addView(titleColumn)

        header.addView(
            TextView(context).apply {
                text = "✕"
                setTextColor(subtitleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(4), dp(4))
                contentDescription = if (es) "Cerrar panel" else "Close panel"
                setOnClickListener { hidePanel() }
            }
        )
        root.addView(header)

        root.addView(spacer(dp(12)))

        // Primary action: Open translator
        root.addView(
            panelButton(
                label = if (es) "Abrir traductor" else "Open translator",
                backgroundColor = primaryBg,
                textColor = Color.WHITE
            ) {
                hidePanel()
                onOpenTranslator()
            }
        )

        root.addView(spacer(dp(8)))

        // Secondary action: Open home
        root.addView(
            panelButton(
                label = if (es) "Abrir inicio" else "Open home",
                backgroundColor = secondaryBg,
                textColor = titleColor
            ) {
                hidePanel()
                onOpenHome()
            }
        )

        root.addView(spacer(dp(8)))

        // Danger action: Disable bubble
        root.addView(
            panelButton(
                label = if (es) "Desactivar burbuja" else "Turn off bubble",
                backgroundColor = dangerBg,
                textColor = dangerFg
            ) {
                hidePanel()
                onDisableBubble()
            }
        )

        return root
    }

    private fun panelButton(
        label: String,
        backgroundColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(backgroundColor)
        }
        setOnClickListener { onClick() }
    }

    private fun spacer(heightPx: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heightPx)
    }

    private fun screenSize(): Pair<Int, Int> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun updateViewLayoutSafely(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // La vista ya fue removida por el sistema
        }
    }

    private fun removeViewSafely(view: View) {
        try {
            windowManager.removeView(view)
        } catch (_: IllegalArgumentException) {
            // Ignorar si ya fue removida
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}
