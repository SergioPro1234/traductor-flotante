package com.traductorflotante.ui.voice

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.data.speech.SpeechErrorMapper
import com.traductorflotante.data.speech.SpeechListenState
import com.traductorflotante.data.speech.SpeechToTextManager
import com.traductorflotante.data.speech.TextToSpeechManager
import com.traductorflotante.data.speech.TtsPlaybackState
import com.traductorflotante.service.capture.CaptureOverlayBus
import com.traductorflotante.theme.StatusAmber
import com.traductorflotante.theme.StatusAmberContainer
import com.traductorflotante.theme.StatusBlue
import com.traductorflotante.theme.StatusBlueContainer
import com.traductorflotante.theme.StatusGreen
import com.traductorflotante.theme.StatusGreenContainer
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.StatusPill

/**
 * MÓDULO 1 — «MI IDIOMA» (ESPAÑOL)
 * Reúne en una sola pantalla accesible:
 * 1. Dictar y escribir (voz → texto español editable, copiar y compartir).
 * 2. Escribir y escuchar (texto → voz española, repetir y detener).
 * 3. Escuchar textos pegados u obtenidos por OCR.
 */
@Composable
fun MyLanguageScreen(
    speechManager: SpeechToTextManager,
    ttsManager: TextToSpeechManager,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speechState by speechManager.state.collectAsStateWithLifecycle()
    val partialText by speechManager.partialText.collectAsStateWithLifecycle()
    val ttsState by ttsManager.playbackState.collectAsStateWithLifecycle()
    val ttsAvailability by ttsManager.availability.collectAsStateWithLifecycle()
    val lastOcrTranslated by CaptureOverlayBus.lastOcrTranslated.collectAsStateWithLifecycle()
    val lastOcrOriginal by CaptureOverlayBus.lastOcrOriginal.collectAsStateWithLifecycle()

    var spanishText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        ttsManager.ensureInitialized()
    }

    DisposableEffect(Unit) {
        onDispose {
            speechManager.cancel()
            ttsManager.stop()
        }
    }

    val startDictation = {
        speechManager.clearError()
        speechManager.startListening(AppLanguage.SPANISH) { recognized ->
            spanishText = recognized
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startDictation()
        } else {
            onShowMessage("Necesitas permitir el micrófono para dictar.")
        }
    }

    val onMicTap = {
        when (speechState) {
            SpeechListenState.Listening -> speechManager.stopListening()
            else -> {
                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    startDictation()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val latestOcrCandidate = lastOcrTranslated?.takeIf { it.isNotBlank() }
        ?: lastOcrOriginal?.takeIf { it.isNotBlank() }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp)
        ) {
            ResponsiveContentContainer {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Atrás"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mi idioma",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Dictar, escribir y escuchar en español",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Estado de voz offline / sistema
                StatusPill(
                    text = if (speechManager.isOnDeviceSupported) {
                        "Dictado en dispositivo disponible"
                    } else {
                        "Dictado mediante servicio de voz del sistema"
                    },
                    backgroundColor = if (speechManager.isOnDeviceSupported) {
                        StatusGreenContainer
                    } else {
                        StatusAmberContainer
                    },
                    contentColor = if (speechManager.isOnDeviceSupported) {
                        StatusGreen
                    } else {
                        StatusAmber
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Botón grande de micrófono
                Button(
                    onClick = onMicTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (speechState == SpeechListenState.Listening) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        imageVector = if (speechState == SpeechListenState.Listening) {
                            Icons.Rounded.GraphicEq
                        } else {
                            Icons.Rounded.Mic
                        },
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = when (speechState) {
                            SpeechListenState.Listening -> "Escuchando… Toca para terminar"
                            SpeechListenState.Processing -> "Procesando voz…"
                            else -> "Hablar en español"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (partialText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StatusBlueContainer
                    ) {
                        Text(
                            text = partialText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusBlue,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (speechState is SpeechListenState.Error) {
                    val err = speechState as SpeechListenState.Error
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = SpeechErrorMapper.userMessage(err.reason, isSpanishUi = true),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Área principal editable (dictado, escritura, pegado u OCR)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = spanishText,
                            onValueChange = { spanishText = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            label = { Text("Texto en español (revisa o escribe)") },
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val pasted = readClipboardText(context)
                                    if (pasted.isNullOrBlank()) {
                                        onShowMessage("No hay texto en el portapapeles.")
                                    } else {
                                        spanishText = pasted
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pegar")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (latestOcrCandidate != null) {
                                        spanishText = latestOcrCandidate
                                    } else {
                                        onShowMessage("Primero selecciona un texto con la burbuja flotante.")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Último OCR")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Controles grandes de audio
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (spanishText.isBlank()) {
                                        onShowMessage("Escribe, pega o dicta un texto para escuchar.")
                                    } else {
                                        ttsManager.speak(spanishText, AppLanguage.SPANISH)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Escuchar")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (ttsManager.hasLastText) {
                                        ttsManager.repeat()
                                    } else if (spanishText.isNotBlank()) {
                                        ttsManager.speak(spanishText, AppLanguage.SPANISH)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = "Repetir", modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Repetir")
                            }

                            OutlinedButton(
                                onClick = { ttsManager.stop() },
                                modifier = Modifier.height(54.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Detener", modifier = Modifier.size(22.dp))
                            }
                        }

                        if (ttsState is TtsPlaybackState.MissingVoice || (ttsAvailability.initialized && !ttsAvailability.spanishAvailable)) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = StatusAmberContainer
                            ) {
                                Text(
                                    text = "No se encontró una voz en español instalada en este dispositivo. Revisa Ajustes → Síntesis de voz.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusAmber,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Copiar y Compartir
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (spanishText.isBlank()) {
                                        onShowMessage("No hay texto para copiar.")
                                    } else {
                                        copyToClipboard(context, spanishText)
                                        onShowMessage("Texto copiado.")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copiar")
                            }

                            OutlinedButton(
                                onClick = {
                                    if (spanishText.isBlank()) {
                                        onShowMessage("No hay texto para compartir.")
                                    } else {
                                        sharePlainText(context, spanishText)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Compartir")
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
}

internal fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Traductor Flotante", text))
}

internal fun sharePlainText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir texto"))
}
