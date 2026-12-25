package com.traductorflotante.service.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.traductorflotante.MainActivity
import com.traductorflotante.R
import com.traductorflotante.TraductorApp
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.CaptureMode
import com.traductorflotante.data.capture.PixelRect
import com.traductorflotante.service.capture.CaptureOverlayBus
import com.traductorflotante.service.capture.ScreenCapturePermissionActivity
import com.traductorflotante.service.capture.ScreenCaptureService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Servicio persistente en primer plano que mantiene activa la burbuja flotante
 * sobre otras aplicaciones y coordina la selección rectangular, la reutilización
 * de la sesión MediaProjection y la tarjeta flotante de resultados.
 */
class FloatingBubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var viewManager: BubbleViewManager
    private lateinit var selectionOverlay: RegionSelectionOverlay
    private lateinit var resultCard: FloatingResultCard
    private lateinit var modePrompt: FloatingCaptureModePrompt

    private var primaryLanguage: AppLanguage = AppLanguage.SPANISH
    private var captureMode: CaptureMode = CaptureMode.UNSET
    private var pendingSelection: Triple<PixelRect, Int, Int>? = null

    override fun onCreate() {
        super.onCreate()
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        viewManager = BubbleViewManager(
            context = this,
            windowManager = windowManager,
            onSelectText = { startRegionSelection() },
            onDisableBubble = { disableAndStop() }
        )

        modePrompt = FloatingCaptureModePrompt(
            context = this,
            windowManager = windowManager,
            onModeSelected = { selectedMode ->
                captureMode = selectedMode
                val repo = (application as TraductorApp).container.preferencesRepository
                serviceScope.launch {
                    repo.updateCaptureMode(selectedMode)
                }
                pendingSelection?.let { (rect, w, h) ->
                    pendingSelection = null
                    ScreenCapturePermissionActivity.launch(
                        context = this,
                        rect = rect,
                        overlayWidth = w,
                        overlayHeight = h,
                        captureMode = selectedMode
                    )
                }
            },
            onCancel = {
                pendingSelection = null
                viewManager.setBubbleVisible(true)
            }
        )

        selectionOverlay = RegionSelectionOverlay(
            context = this,
            windowManager = windowManager,
            onRegionSelected = { rect, screenW, screenH ->
                mainHandler.postDelayed(
                    {
                        handleRegionSelected(rect, screenW, screenH)
                    },
                    160L
                )
            },
            onCancelled = {
                viewManager.setBubbleVisible(true)
            }
        )

        resultCard = FloatingResultCard(
            context = this,
            windowManager = windowManager,
            onSelectAnother = {
                (application as TraductorApp).container.textToSpeechManager.stop()
                CaptureOverlayBus.clear()
                startRegionSelection()
            },
            onClose = {
                (application as TraductorApp).container.textToSpeechManager.stop()
                CaptureOverlayBus.clear()
                viewManager.setBubbleVisible(true)
            },
            onSpeak = { text, language ->
                (application as TraductorApp).container.textToSpeechManager.speak(text, language)
            }
        )

        createNotificationChannel()
        observePreferences()
        observeCaptureResults()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == BubbleOverlayController.ACTION_STOP) {
            disableAndStop()
            return START_NOT_STICKY
        }

        if (!BubbleOverlayController.canDrawOverlays(this)) {
            disableAndStop()
            return START_NOT_STICKY
        }

        startAsForeground()

        try {
            viewManager.showBubble()
            BubbleOverlayController.setRunning(true)
        } catch (_: Exception) {
            disableAndStop()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewManager.onConfigurationChanged()
        if (selectionOverlay.isShowing) {
            selectionOverlay.hide()
            viewManager.setBubbleVisible(true)
        }
    }

    override fun onDestroy() {
        BubbleOverlayController.setRunning(false)
        CaptureOverlayBus.clear()
        modePrompt.hide()
        selectionOverlay.hide()
        resultCard.hide()
        viewManager.hideBubble()
        mainHandler.removeCallbacksAndMessages(null)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun handleRegionSelected(rect: PixelRect, screenW: Int, screenH: Int) {
        if (CaptureOverlayBus.isSessionActive.value) {
            // Reutilizar la sesión activa de MediaProjection sin volver a pedir permiso
            ScreenCaptureService.requestRegionCapture(
                context = this,
                rect = rect,
                overlayWidth = screenW,
                overlayHeight = screenH
            )
            return
        }

        if (captureMode == CaptureMode.UNSET) {
            // Preguntar UNA sola vez y guardar en DataStore
            pendingSelection = Triple(rect, screenW, screenH)
            modePrompt.show(primaryLanguage)
            return
        }

        ScreenCapturePermissionActivity.launch(
            context = this,
            rect = rect,
            overlayWidth = screenW,
            overlayHeight = screenH,
            captureMode = captureMode
        )
    }

    private fun startRegionSelection() {
        modePrompt.hide()
        resultCard.hide()
        viewManager.hidePanel()
        viewManager.setBubbleVisible(false)
        selectionOverlay.show(primaryLanguage)
    }

    private fun observePreferences() {
        val repo = (application as TraductorApp).container.preferencesRepository
        serviceScope.launch {
            repo.preferencesFlow.collect { prefs ->
                primaryLanguage = prefs.primaryLanguage
                captureMode = prefs.captureMode
                viewManager.updatePreferences(prefs)
                if (BubbleOverlayController.isRunning.value) {
                    val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, buildNotification())
                }
            }
        }
    }

    private fun observeCaptureResults() {
        serviceScope.launch {
            CaptureOverlayBus.state.collect { resultState ->
                if (resultState == null) {
                    resultCard.hide()
                } else {
                    selectionOverlay.hide()
                    modePrompt.hide()
                    viewManager.hidePanel()
                    viewManager.setBubbleVisible(false)
                    resultCard.show(resultState, primaryLanguage)
                }
            }
        }
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun disableAndStop() {
        val repo = (application as TraductorApp).container.preferencesRepository
        BubbleOverlayController.setRunning(false)
        ScreenCaptureService.stopActiveSession(this)
        CaptureOverlayBus.clear()
        modePrompt.hide()
        selectionOverlay.hide()
        resultCard.hide()
        viewManager.hideBubble()
        serviceScope.launch {
            runCatching {
                val current = repo.preferencesFlow.first()
                if (current.bubbleEnabled) {
                    repo.setBubbleEnabled(false)
                }
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Burbuja flotante",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantiene activa la burbuja de Traductor Flotante sobre otras apps."
            setShowBadge(false)
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val es = primaryLanguage == AppLanguage.SPANISH

        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingBubbleService::class.java).apply {
                action = BubbleOverlayController.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Traductor Flotante")
            .setContentText(
                if (es) "Burbuja activa sobre otras aplicaciones"
                else "Bubble active over other apps"
            )
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                0,
                if (es) "Desactivar" else "Turn off",
                stopPendingIntent
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "traductor_flotante_bubble"
        private const val NOTIFICATION_ID = 1001
    }
}
