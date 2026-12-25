package com.traductorflotante.service.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.CaptureMode

/**
 * Pregunta breve que aparece UNA SOLA VEZ (cuando CaptureMode == UNSET)
 * para guardar si el usuario prefiere autorizar toda la pantalla o una sola app.
 */
class FloatingCaptureModePrompt(
    private val context: Context,
    private val windowManager: WindowManager,
    private val onModeSelected: (CaptureMode) -> Unit,
    private val onCancel: () -> Unit
) {
    private var view: View? = null

    fun show(language: AppLanguage) {
        if (view != null) return
        val es = language == AppLanguage.SPANISH
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val cardBg = if (isDark) Color.parseColor("#151F32") else Color.WHITE
        val borderColor = if (isDark) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")
        val titleColor = if (isDark) Color.parseColor("#F1F5F9") else Color.parseColor("#0F172A")
        val subtitleColor = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val primaryBg = Color.parseColor("#0E6BA8")
        val secondaryBg = if (isDark) Color.parseColor("#1E293B") else Color.parseColor("#EBF0F5")

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val width = (metrics.widthPixels - dp(40)).coerceAtMost(dp(340))

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(22).toFloat()
                setColor(cardBg)
                setStroke(dp(1), borderColor)
            }
            elevation = dp(16).toFloat()
        }

        card.addView(
            TextView(context).apply {
                text = if (es) "¿Qué prefieres leer?" else "What do you prefer to read?"
                setTextColor(titleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                typeface = Typeface.DEFAULT_BOLD
            }
        )
        card.addView(spacer(dp(6)))
        card.addView(
            TextView(context).apply {
                text = if (es) {
                    "Guardaremos esta opción para no volver a preguntarte. Podrás cambiarla en Ajustes."
                } else {
                    "We'll remember this choice so we don't ask again. You can change it in Settings."
                }
                setTextColor(subtitleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            }
        )
        card.addView(spacer(dp(14)))

        card.addView(
            bigButton(
                label = if (es) "Toda la pantalla" else "Entire screen",
                bgColor = primaryBg,
                fgColor = Color.WHITE
            ) {
                hide()
                onModeSelected(CaptureMode.FULL_SCREEN)
            }
        )
        card.addView(spacer(dp(10)))
        card.addView(
            bigButton(
                label = if (es) "Solo una aplicación" else "Single app",
                bgColor = secondaryBg,
                fgColor = titleColor
            ) {
                hide()
                onModeSelected(CaptureMode.SINGLE_APP)
            }
        )
        card.addView(spacer(dp(8)))
        card.addView(
            TextView(context).apply {
                text = if (es) "Cancelar" else "Cancel"
                setTextColor(subtitleColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(6))
                setOnClickListener {
                    hide()
                    onCancel()
                }
            }
        )

        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        view = card
        windowManager.addView(card, params)
    }

    fun hide() {
        view?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
                // Ya removida
            }
        }
        view = null
    }

    private fun bigButton(label: String, bgColor: Int, fgColor: Int, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            setTextColor(fgColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(bgColor)
            }
            setOnClickListener { onClick() }
        }

    private fun spacer(heightPx: Int): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, heightPx)
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
}
