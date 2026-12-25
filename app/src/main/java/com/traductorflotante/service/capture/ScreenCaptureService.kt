package com.traductorflotante.service.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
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
import java.util.concurrent.atomic.AtomicReference

/**
 * Servicio que mantiene viva una única sesión válida de MediaProjection para
 * reutilizarla en múltiples selecciones OCR bajo demanda, sin repetir el diálogo
 * del sistema ni capturar continuamente.
 *
 * Mientras el usuario no marca una región, cada frame entrante se descarta al instante
 * con image.close() sin copiar bitmaps, sin ejecutar OCR y sin guardar nada.
 */
class ScreenCaptureService : Service() {

    private data class CaptureRequest(
        val region: PixelRect,
        val overlayWidth: Int,
        val overlayHeight: Int
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var handlerThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var currentWidth = 0
    private var currentHeight = 0
    private var currentDensity = 0

    private val awaitingCapture = AtomicBoolean(false)
    private val pendingRequest = AtomicReference<CaptureRequest?>(null)
    private val timeoutRunnable = Runnable {
        if (awaitingCapture.compareAndSet(true, false)) {
            pendingRequest.set(null)
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = "Sin imagen capturable",
                    message = "Esta pantalla puede estar protegida contra capturas o no respondió a tiempo."
                )
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        handlerThread = HandlerThread("CaptureSessionThread").apply { start() }
        captureHandler = Handler(handlerThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val safeIntent = intent ?: return START_NOT_STICKY

        when (safeIntent.action) {
            ACTION_STOP_SESSION -> {
                stopSession()
                return START_NOT_STICKY
            }

            ACTION_CAPTURE_REGION -> {
                val request = readRequest(safeIntent)
                if (mediaProjection == null || imageReader == null) {
                    CaptureOverlayBus.setSessionActive(false)
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureDisplayMatchesCurrentScreen()
                scheduleOneShotCapture(request)
                return START_STICKY
            }

            ACTION_START_SESSION, null -> {
                val resultCode = safeIntent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    safeIntent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    safeIntent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    stopSession()
                    return START_NOT_STICKY
                }

                startAsForeground()
                val initialized = initializeSession(resultCode, resultData)
                if (!initialized) {
                    CaptureOverlayBus.emit(
                        OverlayResultState.Notice(
                            title = "Captura no disponible",
                            message = "El sistema no permitió iniciar la sesión de captura."
                        )
                    )
                    stopSession()
                    return START_NOT_STICKY
                }

                val request = readRequest(safeIntent)
                if (request.region.width > 0 && request.region.height > 0) {
                    scheduleOneShotCapture(request)
                }
                return START_STICKY
            }

            else -> return START_NOT_STICKY
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (mediaProjection != null) {
            ensureDisplayMatchesCurrentScreen()
        }
    }

    override fun onDestroy() {
        releaseCaptureResources()
        CaptureOverlayBus.setSessionActive(false)
        handlerThread?.quitSafely()
        handlerThread = null
        captureHandler = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun readRequest(intent: Intent): CaptureRequest {
        val region = PixelRect(
            left = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_LEFT, 0),
            top = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_TOP, 0),
            right = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_RIGHT, 0),
            bottom = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_BOTTOM, 0)
        )
        val overlayW = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_WIDTH, 0)
        val overlayH = intent.getIntExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_HEIGHT, 0)
        return CaptureRequest(region = region, overlayWidth = overlayW, overlayHeight = overlayH)
    }

    private fun initializeSession(resultCode: Int, resultData: Intent): Boolean {
        val handler = captureHandler ?: return false
        releaseCaptureResources()

        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = try {
            projectionManager.getMediaProjection(resultCode, resultData)
        } catch (_: Exception) {
            null
        } ?: return false

        mediaProjection = projection
        projection.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    CaptureOverlayBus.setSessionActive(false)
                    releaseCaptureResources()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            },
            handler
        )

        val (width, height, densityDpi) = realScreenMetrics()
        currentWidth = width
        currentHeight = height
        currentDensity = densityDpi

        val reader = createConfiguredImageReader(width, height, handler)
        imageReader = reader

        virtualDisplay = projection.createVirtualDisplay(
            "TraductorFlotanteSession",
            width,
            height,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )

        CaptureOverlayBus.setSessionActive(true)
        return true
    }

    private fun ensureDisplayMatchesCurrentScreen() {
        val handler = captureHandler ?: return
        val display = virtualDisplay ?: return
        val (width, height, densityDpi) = realScreenMetrics()
        if (width == currentWidth && height == currentHeight && densityDpi == currentDensity) {
            return
        }

        currentWidth = width
        currentHeight = height
        currentDensity = densityDpi

        val oldReader = imageReader
        val newReader = createConfiguredImageReader(width, height, handler)
        imageReader = newReader
        display.resize(width, height, densityDpi)
        display.surface = newReader.surface
        runCatching { oldReader?.close() }
    }

    private fun createConfiguredImageReader(
        width: Int,
        height: Int,
        handler: Handler
    ): ImageReader {
        return ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2).apply {
            setOnImageAvailableListener(
                { availableReader ->
                    val image = availableReader.acquireLatestImage() ?: return@setOnImageAvailableListener
                    if (!awaitingCapture.get()) {
                        // Sin solicitud activa: descartamos al instante (cero copia, cero OCR)
                        image.close()
                        return@setOnImageAvailableListener
                    }

                    val request = pendingRequest.getAndSet(null)
                    if (request == null || !awaitingCapture.compareAndSet(true, false)) {
                        image.close()
                        return@setOnImageAvailableListener
                    }

                    handler.removeCallbacks(timeoutRunnable)

                    val fullBitmap = try {
                        imageToBitmap(image, currentWidth, currentHeight)
                    } finally {
                        image.close()
                    }

                    if (fullBitmap == null) {
                        CaptureOverlayBus.emit(
                            OverlayResultState.Notice(
                                title = "Error de captura",
                                message = "No se pudo procesar la imagen seleccionada."
                            )
                        )
                        return@setOnImageAvailableListener
                    }

                    val padX = (4f * resources.displayMetrics.density).toInt()
                    val padY = (2f * resources.displayMetrics.density).toInt()
                    val cropRect = ScreenRegionCropper.mapToBitmap(
                        rect = request.region,
                        overlayWidthPx = request.overlayWidth.takeIf { it > 0 } ?: fullBitmap.width,
                        overlayHeightPx = request.overlayHeight.takeIf { it > 0 } ?: fullBitmap.height,
                        bitmapWidthPx = fullBitmap.width,
                        bitmapHeightPx = fullBitmap.height,
                        paddingXPx = padX,
                        paddingYPx = padY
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
        }
    }

    private fun scheduleOneShotCapture(request: CaptureRequest) {
        val handler = captureHandler ?: return
        CaptureOverlayBus.emit(OverlayResultState.Processing)
        pendingRequest.set(request)
        awaitingCapture.set(true)
        handler.removeCallbacks(timeoutRunnable)
        handler.postDelayed(timeoutRunnable, CAPTURE_TIMEOUT_MS)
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
            return
        }

        if (extractedText.isEmpty()) {
            CaptureOverlayBus.emit(
                OverlayResultState.Notice(
                    title = if (es) "Sin texto detectado" else "No text found",
                    message = if (es) {
                        "No se encontró texto legible en el área marcada. Intenta ajustar el recuadro."
                    } else {
                        "No readable text found in the selected area. Try adjusting the box."
                    }
                )
            )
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
                        target = outcome.target,
                        usedOnline = outcome.usedOnline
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
    }

    private fun imageToBitmap(image: Image, width: Int, height: Int): Bitmap? {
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
        awaitingCapture.set(false)
        pendingRequest.set(null)
        captureHandler?.removeCallbacks(timeoutRunnable)
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    private fun stopSession() {
        releaseCaptureResources()
        CaptureOverlayBus.setSessionActive(false)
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
            "Sesión de captura OCR",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantiene lista la captura bajo demanda para traducir texto en pantalla."
            setShowBadge(false)
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, ScreenCaptureService::class.java).apply {
                action = ACTION_STOP_SESSION
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Traductor Flotante")
            .setContentText("Sesión de lectura lista (solo cuando seleccionas texto)")
            .setOngoing(true)
            .addAction(0, "Detener sesión", stopPendingIntent)
            .build()
    }

    companion object {
        const val ACTION_START_SESSION = "com.traductorflotante.action.START_CAPTURE_SESSION"
        const val ACTION_CAPTURE_REGION = "com.traductorflotante.action.CAPTURE_REGION"
        const val ACTION_STOP_SESSION = "com.traductorflotante.action.STOP_CAPTURE_SESSION"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private const val CHANNEL_ID = "traductor_flotante_capture"
        private const val NOTIFICATION_ID = 1002
        private const val CAPTURE_TIMEOUT_MS = 4_000L

        fun requestRegionCapture(
            context: Context,
            rect: PixelRect,
            overlayWidth: Int,
            overlayHeight: Int
        ) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_CAPTURE_REGION
                putExtra(ScreenCapturePermissionActivity.EXTRA_LEFT, rect.left)
                putExtra(ScreenCapturePermissionActivity.EXTRA_TOP, rect.top)
                putExtra(ScreenCapturePermissionActivity.EXTRA_RIGHT, rect.right)
                putExtra(ScreenCapturePermissionActivity.EXTRA_BOTTOM, rect.bottom)
                putExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_WIDTH, overlayWidth)
                putExtra(ScreenCapturePermissionActivity.EXTRA_OVERLAY_HEIGHT, overlayHeight)
            }
            context.startService(intent)
        }

        fun stopActiveSession(context: Context) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_STOP_SESSION
            }
            context.stopService(intent)
            CaptureOverlayBus.setSessionActive(false)
        }
    }
}
