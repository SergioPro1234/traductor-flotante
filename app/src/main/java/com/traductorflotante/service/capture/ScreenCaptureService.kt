package com.traductorflotante.service.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.traductorflotante.R
import com.traductorflotante.TraductorApp
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.data.capture.PixelRect
import com.traductorflotante.data.capture.ScreenRegionCropper
import com.traductorflotante.data.translation.SkipReason
import com.traductorflotante.data.translation.TranslationError
import com.traductorflotante.data.translation.TranslationOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Servicio efímero de captura única (foregroundServiceType="mediaProjection").
 * Captura exactamente un fotograma en memoria, recorta la región marcada,
 * ejecuta OCR + traducción local y libera todos los recursos de inmediato.
 * No guarda capturas ni conversaciones.
 */
class ScreenCaptureService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var handlerThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val frameHandled = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        handlerThread = HandlerThread("SingleFrameCapture").apply { start() }
        captureHandler = Handler(handlerThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val safeIntent = intent
        if (safeIntent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = safeIntent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            safeIntent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            safeIntent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val region = PixelRect(
            left = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_LEFT, 0),
            top = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_TOP, 0),
            right = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_RIGHT, 0),
            bottom = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_BOTTOM, 0)
        )
        val overlayW = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_WIDTH, 0)
        val overlayH = safeIntent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_HEIGHT, 0)

        startAsForeground()
        CaptureOverlayBus.emit(OverlayResultState.Processing)

        try {
            startSingleFrameCapture(resultCode, resultData, region, overlayW, overlayH)
        } catch (exception: Exception) {
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = "No se pudo capturar",
                    message = exception.localizedMessage ?: "Error al iniciar la captura de pantalla."
                )
            )
            finishAndStop()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseCaptureResources()
        handlerThread?.quitSafely()
        handlerThread = null
        captureHandler = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startSingleFrameCapture(
        resultCode: Int,
        resultData: Intent,
        region: PixelRect,
        overlayW: Int,
        overlayH: Int
    ) {
        val handler = captureHandler ?: run {
            finishAndStop()
            return
        }

        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = projectionManager.getMediaProjection(resultCode, resultData)
            ?: run {
                CaptureOverlayBus.emit(
                    OverlayResultState.Notice(
                        title = "Captura no disponible",
                        message = "El sistema no permitió obtener la imagen de pantalla."
                    )
                )
                finishAndStop()
                return
            }

        mediaProjection = projection
        projection.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    if (!frameHandled.get()) {
                        finishAndStop()
                    }
                }
            },
            handler
        )

        val (width, height, densityDpi) = realScreenMetrics()
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        // Timeout de seguridad si ninguna imagen llega (p. ej. FLAG_SECURE o pantalla apagada)
        handler.postDelayed(
            {
                if (frameHandled.compareAndSet(false, true)) {
                    CaptureOverlayBus.emit(
                        OverlayResultState.Notice(
                            title = "Sin imagen capturable",
                            message = "Esta pantalla puede estar protegida contra capturas."
                        )
                    )
                    finishAndStop()
                }
            },
            CAPTURE_TIMEOUT_MS
        )

        reader.setOnImageAvailableListener(
            { availableReader ->
                val image = availableReader.acquireLatestImage() ?: return@setOnImageAvailableListener
                if (!frameHandled.compareAndSet(false, true)) {
                    image.close()
                    return@setOnImageAvailableListener
                }

                val fullBitmap = try {
                    imageToBitmap(image, width, height)
                } finally {
                    image.close()
                    releaseCaptureResources()
                }

                if (fullBitmap == null) {
                    CaptureOverlayBus.emit(
                        OverlayResultState.Notice(
                            title = "Error de captura",
                            message = "No se pudo procesar la imagen seleccionada."
                        )
                    )
                    finishAndStop()
                    return@setOnImageAvailableListener
                }

                val cropRect = ScreenRegionCropper.mapToBitmap(
                    rect = region,
                    overlayWidthPx = overlayW.takeIf { it > 0 } ?: fullBitmap.width,
                    overlayHeightPx = overlayH.takeIf { it > 0 } ?: fullBitmap.height,
                    bitmapWidthPx = fullBitmap.width,
                    bitmapHeightPx = fullBitmap.height
                )

                val croppedBitmap = try {
                    Bitmap.createBitmap(
                        fullBitmap,
                        cropRect.left,
                        cropRect.top,
                        cropRect.width,
                        cropRect.height
                    )
                } finally {
                    fullBitmap.recycle()
                }

                scope.launch {
                    processCroppedBitmap(croppedBitmap)
                }
            },
            handler
        )

        virtualDisplay = projection.createVirtualDisplay(
            "TraductorFlotanteSingleCapture",
            width,
            height,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )
    }

    private suspend fun processCroppedBitmap(croppedBitmap: Bitmap) {
        val container = (application as TraductorApp).container
        val prefs = runCatching { container.preferencesRepository.preferencesFlow.first() }.getOrNull()
        val es = (prefs?.primaryLanguage ?: AppLanguage.SPANISH) == AppLanguage.SPANISH

        val ocrResult = try {
            container.ocrProcessor.extractText(croppedBitmap)
        } finally {
            croppedBitmap.recycle()
        }

        val extractedText = ocrResult.getOrNull()?.trim().orEmpty()
        if (ocrResult.isFailure) {
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = if (es) "Error de OCR" else "OCR error",
                    message = if (es) {
                        "No se pudo reconocer texto en la región seleccionada."
                    } else {
                        "Could not recognize text in the selected area."
                    }
                )
            )
            finishAndStop()
            return
        }

        if (extractedText.isEmpty()) {
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = if (es) "Sin texto detectado" else "No text found",
                    message = if (es) {
                        "No se encontró texto legible en el área marcada. Intenta seleccionar más cerca del texto."
                    } else {
                        "No readable text found in the selected area. Try selecting closer to the text."
                    }
                )
            )
            finishAndStop()
            return
        }

        val userPrefs = prefs ?: run {
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = if (es) "Error" else "Error",
                    message = if (es) "No se pudieron leer las preferencias." else "Could not read preferences.",
                    originalText = extractedText
                )
            )
            finishAndStop()
            return
        }

        val outcome = container.translationOrchestrator.translateIncoming(extractedText, userPrefs)
        when (outcome) {
            is TranslationOutcome.Translated -> {
                CaptureOverlayBus.emit(
                    OverlayResultState.Translated(
                        originalText = outcome.originalText,
                        translatedText = outcome.translatedText,
                        source = outcome.source,
                        target = outcome.target
                    )
                )
            }

            is TranslationOutcome.Skipped -> {
                val message = when (outcome.reason) {
                    SkipReason.POLICY_SINGLE_LANGUAGE -> if (es) {
                        "Tu configuración está en un solo idioma."
                    } else {
                        "Your language setting uses a single language."
                    }

                    SkipReason.SAME_AS_PRIMARY_LANGUAGE,
                    SkipReason.ALREADY_IN_TARGET_LANGUAGE -> if (es) {
                        "El texto ya está en tu idioma principal."
                    } else {
                        "The text is already in your primary language."
                    }
                }
                CaptureOverlayBus.emit(
                    OverlayResultState.Notice(
                        title = if (es) "Sin traducción necesaria" else "No translation needed",
                        message = message,
                        originalText = outcome.originalText
                    )
                )
            }

            is TranslationOutcome.Failure -> {
                val message = when (val err = outcome.error) {
                    TranslationError.EmptyText -> if (es) "No hay texto para traducir." else "No text to translate."
                    TranslationError.UnsupportedLanguage -> if (es) {
                        "No se reconoció español ni inglés."
                    } else {
                        "Could not detect Spanish or English."
                    }

                    is TranslationError.ModelNotDownloaded -> if (es) {
                        "Falta descargar el modelo '${err.language.code}'. Ábrelo desde la app una vez."
                    } else {
                        "Model '${err.language.code}' is not downloaded yet. Download it in the app once."
                    }

                    is TranslationError.DownloadFailed -> if (es) {
                        "Error al descargar el modelo."
                    } else {
                        "Model download failed."
                    }

                    is TranslationError.TranslationFailed -> err.detail ?: if (es) {
                        "No se pudo traducir el texto."
                    } else {
                        "Could not translate text."
                    }
                }
                CaptureOverlayBus.emit(
                    OverlayResultState.Notice(
                        title = if (es) "No se pudo traducir" else "Translation failed",
                        message = message,
                        originalText = extractedText
                    )
                )
            }
        }

        finishAndStop()
    }

    private fun imageToBitmap(image: android.media.Image, width: Int, height: Int): Bitmap? {
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * width
            val bitmapWithPadding = Bitmap.createBitmap(
                width + rowPadding / pixelStride,
                height,
                Bitmap.Config.ARGB_8888
            )
            bitmapWithPadding.copyPixelsFromBuffer(buffer)
            if (rowPadding == 0) {
                bitmapWithPadding
            } else {
                Bitmap.createBitmap(bitmapWithPadding, 0, 0, width, height).also {
                    bitmapWithPadding.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun realScreenMetrics(): Triple<Int, Int, Int> {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return Triple(metrics.widthPixels, metrics.heightPixels, metrics.densityDpi)
    }

    private fun releaseCaptureResources() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    private fun finishAndStop() {
        releaseCaptureResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Captura puntual de texto",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notificación breve al leer una región de pantalla seleccionada."
            setShowBadge(false)
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Traductor Flotante")
            .setContentText("Leyendo la región seleccionada…")
            .setOngoing(true)
            .build()
    }

    companion object {
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        private const val CHANNEL_ID = "traductor_flotante_capture"
        private const val NOTIFICATION_ID = 1002
        private const val CAPTURE_TIMEOUT_MS = 4_000L
    }
}
