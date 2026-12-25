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
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.service.capture.OverlayResultState

/**
 * Tarjeta flotante arrastrable que muestra la traducción o aviso directamente
 * sobre la aplicación actual, sin abrir MainActivity.
 */
class FloatingResultCard(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onSelectAnother: () -> Unit,
    private val onClose: () -> Unit,
    private val onSpeak: ((text: String, language: AppLanguage) -> Unit)? = null
) {
    private var cardView: View? = null
    private var cardParams: WindowManager.LayoutParams? = null

    val isShowing: Boolean get() = cardView != null

    fun show(state: OverlayResultState, language: AppLanguage) {
        val prevParams = cardParams
        hide()

        val (screenW, screenH) = screenSize()
        val cardWidth = (screenW - dp(32)).coerceAtMost(dp(360))
        val content = buildCardView(state, language)

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = prevParams?.x ?: 0
            y = prevParams?.y ?: dp(96).coerceAtMost(screenH / 4)
        }

        attachDragBehavior(content, params, cardWidth)
        cardView = content
        cardParams = params
        windowManager.addView(content, params)
    }

    fun hide() {
        cardView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
                // Ya removida
            }
        }
        cardView = null
        cardParams = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragBehavior(
        root: View,
        params: WindowManager.LayoutParams,
        cardWidth: Int
    ) {
        val header = root.findViewWithTag<View>("drag_header") ?: return
        var initialX = 0
        var initialY = 0
        var downRawX = 0f
        var downRawY = 0f

        header.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val (w, h) = screenSize()
                    val halfMaxOffset = ((w - cardWidth) / 2).coerceAtLeast(0)
                    params.x = (initialX + (event.rawX - downRawX).toInt())
                        .coerceIn(-halfMaxOffset, halfMaxOffset)
                    params.y = BubblePositionCalculator.clampY(
                        y = initialY + (event.rawY - downRawY).toInt(),
                        screenHeightPx = h,
                        viewHeightPx = dp(120),
                        topMarginPx = dp(36),
                        bottomMarginPx = dp(48)
                    )
                    try {
                        windowManager.updateViewLayout(root, params)
                    } catch (_: IllegalArgumentException) {
                        // Ignorar
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun buildCardView(state: OverlayResultState, language: AppLanguage): View {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val es = language == AppLanguage.SPANISH

        val cardBg = if (isDark) Color.parseColor("#151F32") else Color.WHITE
        val borderColor = if (isDark) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")
        val titleColor = if (isDark) Color.parseColor("#F1F5F9") else Color.parseColor("#0F172A")
        val subtleColor = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val primaryBg = Color.parseColor("#0E6BA8")
        val secondaryBg = if (isDark) Color.parseColor("#1E293B") else Color.parseColor("#EBF0F5")

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(cardBg)
                setStroke(dp(1), borderColor)
            }
            elevation = dp(14).toFloat()
        }

        // Draggable header
        val header = LinearLayout(context).apply {
            tag = "drag_header"
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val badgeText = when (state) {
            OverlayResultState.Processing -> if (es) "Reconociendo…" else "Reading text…"
            is OverlayResultState.Translated -> "${state.source.code.uppercase()} → ${state.target.code.uppercase()}"
            is OverlayResultState.Notice -> state.title
        }

        header.addView(
            TextView(context).apply {
                text = badgeText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(50).toFloat()
                    setColor(
                        when (state) {
                            is OverlayResultState.Translated -> primaryBg
                            OverlayResultState.Processing -> Color.parseColor("#0F766E")
                            is OverlayResultState.Notice -> Color.parseColor("#475569")
                        }
                    )
                }
            }
        )

        if (state is OverlayResultState.Translated) {
            header.addView(
                View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(6), 1)
                }
            )
            val engineBg = if (state.usedOnline) {
                if (isDark) Color.parseColor("#1E3A5F") else Color.parseColor("#DBEAFE")
            } else {
                if (isDark) Color.parseColor("#283548") else Color.parseColor("#E2E8F0")
            }
            val engineFg = if (state.usedOnline) {
                if (isDark) Color.parseColor("#93C5FD") else Color.parseColor("#1D4ED8")
            } else {
                if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#334155")
            }
            header.addView(
                TextView(context).apply {
                    text = state.engineLabel
                    setTextColor(engineFg)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(50).toFloat()
                        setColor(engineBg)
                    }
                }
            )
        }

        header.addView(
            View(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            }
        )

        header.addView(
            TextView(context).apply {
                text = "✕"
                setTextColor(subtleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setPadding(dp(12), dp(2), dp(2), dp(2))
                contentDescription = if (es) "Cerrar" else "Close"
                setOnClickListener {
                    hide()
                    onClose()
                }
            }
        )

        root.addView(header)
        root.addView(spacer(dp(10)))

        when (state) {
            OverlayResultState.Processing -> {
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(6), 0, dp(6))
                }
                row.addView(
                    ProgressBar(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
                    }
                )
                row.addView(
                    TextView(context).apply {
                        text = if (es) "Leyendo y traduciendo región…" else "Reading and translating area…"
                        setTextColor(titleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        setPadding(dp(12), 0, 0, 0)
                    }
                )
                root.addView(row)
            }

            is OverlayResultState.Translated -> {
                val scroll = ScrollView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                val textColumn = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                }
                textColumn.addView(
                    TextView(context).apply {
                        text = state.translatedText
                        setTextColor(titleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        setLineSpacing(dp(2).toFloat(), 1f)
                    }
                )
                textColumn.addView(spacer(dp(8)))
                textColumn.addView(
                    TextView(context).apply {
                        text = state.originalText
                        setTextColor(subtleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        maxLines = 4
                    }
                )
                scroll.addView(textColumn)
                root.addView(scroll)
            }

            is OverlayResultState.Notice -> {
                root.addView(
                    TextView(context).apply {
                        text = state.message
                        setTextColor(titleColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    }
                )
                state.originalText?.takeIf { it.isNotBlank() }?.let { orig ->
                    root.addView(spacer(dp(6)))
                    root.addView(
                        TextView(context).apply {
                            text = orig
                            setTextColor(subtleColor)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            maxLines = 3
                        }
                    )
                }
            }
        }

        if (state != OverlayResultState.Processing) {
            root.addView(spacer(dp(12)))
            if (state is OverlayResultState.Translated && onSpeak != null) {
                root.addView(
                    TextView(context).apply {
                        text = if (es) "🔊 Escuchar traducción" else "🔊 Listen translation"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(12).toFloat()
                            setColor(Color.parseColor("#0F766E"))
                        }
                        setOnClickListener {
                            onSpeak.invoke(state.translatedText, state.target)
                        }
                    }
                )
                root.addView(spacer(dp(8)))
            }
            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            actions.addView(
                actionButton(
                    label = if (es) "Seleccionar otra" else "Select another",
                    backgroundColor = primaryBg,
                    textColor = Color.WHITE,
                    modifierWeight = 1f
                ) {
                    hide()
                    onSelectAnother()
                }
            )
            actions.addView(
                View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(8), 1)
                }
            )
            actions.addView(
                actionButton(
                    label = if (es) "Cerrar" else "Close",
                    backgroundColor = secondaryBg,
                    textColor = titleColor,
                    modifierWeight = 0.7f
                ) {
                    hide()
                    onClose()
                }
            )
            root.addView(actions)
        }

        return root
    }

    private fun actionButton(
        label: String,
        backgroundColor: Int,
        textColor: Int,
        modifierWeight: Float,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(11), dp(10), dp(11))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, modifierWeight)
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

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}
