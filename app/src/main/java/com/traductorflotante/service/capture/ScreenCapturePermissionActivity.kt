package com.traductorflotante.service.capture

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.traductorflotante.data.capture.PixelRect

/**
 * Actividad transparente sin interfaz que solicita el permiso de captura puntual
 * (MediaProjection) directamente sobre la aplicación actual, sin abrir MainActivity.
 */
class ScreenCapturePermissionActivity : Activity() {

    private var left = 0
    private var top = 0
    private var right = 0
    private var bottom = 0
    private var overlayWidth = 0
    private var overlayHeight = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        left = intent.getIntExtra(EXTRA_LEFT, 0)
        top = intent.getIntExtra(EXTRA_TOP, 0)
        right = intent.getIntExtra(EXTRA_RIGHT, 0)
        bottom = intent.getIntExtra(EXTRA_BOTTOM, 0)
        overlayWidth = intent.getIntExtra(EXTRA_OVERLAY_WIDTH, 0)
        overlayHeight = intent.getIntExtra(EXTRA_OVERLAY_HEIGHT, 0)

        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CODE_CAPTURE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                    putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                    putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
                    putExtra(EXTRA_LEFT, left)
                    putExtra(EXTRA_TOP, top)
                    putExtra(EXTRA_RIGHT, right)
                    putExtra(EXTRA_BOTTOM, bottom)
                    putExtra(EXTRA_OVERLAY_WIDTH, overlayWidth)
                    putExtra(EXTRA_OVERLAY_HEIGHT, overlayHeight)
                }
                ContextCompat.startForegroundService(this, serviceIntent)
            } else {
                CaptureOverlayBus.emit(
                    OverlayResultState.Notice(
                        title = "Captura cancelada",
                        message = "No se otorgó permiso para leer la región seleccionada."
                    )
                )
            }
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val REQUEST_CODE_CAPTURE = 4001
        const val EXTRA_LEFT = "extra_left"
        const val EXTRA_TOP = "extra_top"
        const val EXTRA_RIGHT = "extra_right"
        const val EXTRA_BOTTOM = "extra_bottom"
        const val EXTRA_OVERLAY_WIDTH = "extra_overlay_width"
        const val EXTRA_OVERLAY_HEIGHT = "extra_overlay_height"

        fun launch(
            context: Context,
            rect: PixelRect,
            overlayWidth: Int,
            overlayHeight: Int
        ) {
            val intent = Intent(context, ScreenCapturePermissionActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
                putExtra(EXTRA_LEFT, rect.left)
                putExtra(EXTRA_TOP, rect.top)
                putExtra(EXTRA_RIGHT, rect.right)
                putExtra(EXTRA_BOTTOM, rect.bottom)
                putExtra(EXTRA_OVERLAY_WIDTH, overlayWidth)
                putExtra(EXTRA_OVERLAY_HEIGHT, overlayHeight)
            }
            context.startActivity(intent)
        }
    }
}
