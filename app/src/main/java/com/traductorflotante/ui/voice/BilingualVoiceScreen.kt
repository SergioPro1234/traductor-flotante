package com.traductorflotante.ui.voice

import android.Manifest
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
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.traductorflotante.core.model.UserPreferences
import com.traductorflotante.data.speech.SpeechErrorMapper
import com.traductorflotante.data.speech.SpeechListenState
import com.traductorflotante.data.speech.SpeechToTextManager
import com.traductorflotante.data.speech.TextToSpeechManager
import com.traductorflotante.data.speech.TtsPlaybackState
import com.traductorflotante.data.translation.SkipReason
import com.traductorflotante.data.translation.TranslationError
import com.traductorflotante.data.translation.TranslationOrchestrator
import com.traductorflotante.data.translation.TranslationOutcome
import com.traductorflotante.service.capture.CaptureOverlayBus
import com.traductorflotante.theme.StatusAmber
import com.traductorflotante.theme.StatusAmberContainer
import com.traductorflotante.theme.StatusBlue
import com.traductorflotante.theme.StatusBlueContainer
import com.traductorflotante.theme.StatusSlate
import com.traductorflotante.theme.StatusSlateContainer
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.StatusPill
import kotlinx.coroutines.launch

enum class VoiceDirection {
    ES_TO_EN,
    EN_TO_ES
}

/**
 * MÓDULO 2 — «ESPAÑOL ↔ INGLÉS»
 * Reúne en un solo módulo bilingüe:
 * 1. Hablar en español → traducir al inglés → escuchar pronunciación inglesa → copiar/compartir.
 * 2. Recibir inglés (escrito, pegado u OCR) → traducir al español → escuchar audio español.
 */
@Composable
fun BilingualVoiceScreen(
    preferences: UserPreferences,
    translationOrchestrator: TranslationOrchestrator,
    speechManager: SpeechToTextManager,
    ttsManager: TextToSpeechManager,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val speechState by speechManager.state.collectAsStateWithLifecycle()
    val partialText by speechManager.partialText.collectAsStateWithLifecycle()
    val ttsState by ttsManager.playbackState.collectAsStateWithLifecycle()
    val lastOcrOriginal by CaptureOverlayBus.lastOcrOriginal.collectAsStateWithLifecycle()

    var direction by rememberSaveable { mutableStateOf(VoiceDirection.ES_TO_EN) }
    var inputText by rememberSaveable { mutableStateOf("") }
    var isTranslating by remember { mutableStateOf(false) }
    var lastOutcome by remember { mutableStateOf<TranslationOutcome?>(null) }

    val sourceLanguage = if (direction == VoiceDirection.ES_TO_EN) AppLanguage.SPANISH else AppLanguage.ENGLISH
    val targetLanguage = if (direction == VoiceDirection.ES_TO_EN) AppLanguage.ENGLISH else AppLanguage.SPANISH

    LaunchedEffect(Unit) {
        ttsManager.ensureInitialized()
    }

    DisposableEffect(Unit) {
        onDispose {
            speechManager.cancel()
            ttsManager.stop()
        }
    }

    val runTranslation: (String) -> Unit = { textToTranslate ->
        val cleaned = textToTranslate.trim()
        if (cleaned.isEmpty()) {
            onShowMessage("Escribe, pega o dicta un mensaje primero.")
        } else {
            isTranslating = true
            scope.launch {
                val outcome = translationOrchestrator.translateExplicit(
                    text = cleaned,
                    source = sourceLanguage,
                    target = targetLanguage,
                    preferences = preferences,
                    respectPolicy = false
                )
                isTranslating = false
                lastOutcome = outcome
            }
        }
    }

    val startDictation = {
        speechManager.clearError()
        speechManager.startListening(sourceLanguage) { recognized ->
            inputText = recognized
            runTranslation(recognized)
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
                            text = "Español ↔ Inglés",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Comunicación por voz y texto bilingüe",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Selector claro de dirección
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = direction == VoiceDirection.ES_TO_EN,
                        onClick = {
                            direction = VoiceDirection.ES_TO_EN
                            lastOutcome = null
                            ttsManager.stop()
                        },
                        label = {
                            Text(
                                "Hablar ES → EN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = direction == VoiceDirection.EN_TO_ES,
                        onClick = {
                            direction = VoiceDirection.EN_TO_ES
                            lastOutcome = null
                            ttsManager.stop()
                        },
                        label = {
                            Text(
                                "Entender EN → ES",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Botón grande de micrófono
                Button(
                    onClick = onMicTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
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
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when (speechState) {
                            SpeechListenState.Listening -> "Escuchando… Toca para traducir"
                            SpeechListenState.Processing -> "Procesando voz…"
                            else -> if (direction == VoiceDirection.ES_TO_EN) {
                                "Hablar en español"
                            } else {
                                "Dictar en inglés"
                            }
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

                Spacer(modifier = Modifier.height(16.dp))

                // Entrada de texto
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            label = {
                                Text(
                                    if (direction == VoiceDirection.ES_TO_EN) {
                                        "Tu mensaje en español"
                                    } else {
                                        "Mensaje recibido en inglés"
                                    }
                                )
                            },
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
                                        inputText = pasted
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
                                    val ocr = lastOcrOriginal?.takeIf { it.isNotBlank() }
                                    if (ocr != null) {
                                        direction = VoiceDirection.EN_TO_ES
                                        inputText = ocr
                                        runTranslation(ocr)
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

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { runTranslation(inputText) },
                            enabled = !isTranslating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            if (isTranslating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (direction == VoiceDirection.ES_TO_EN) {
                                    "Traducir al inglés"
                                } else {
                                    "Traducir al español"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                // Resultado + Audio + Copiar/Compartir
                lastOutcome?.let { outcome ->
                    Spacer(modifier = Modifier.height(16.dp))
                    when (outcome) {
                        is TranslationOutcome.Translated -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = "${outcome.source.code.uppercase()} → ${outcome.target.code.uppercase()}",
                                            backgroundColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                        StatusPill(
                                            text = if (outcome.usedOnline) "ONLINE" else "OFFLINE",
                                            backgroundColor = if (outcome.usedOnline) {
                                                StatusBlueContainer
                                            } else {
                                                StatusSlateContainer
                                            },
                                            contentColor = if (outcome.usedOnline) {
                                                StatusBlue
                                            } else {
                                                StatusSlate
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = outcome.translatedText,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                ttsManager.speak(outcome.translatedText, outcome.target)
                                            },
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                        ) {
                                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (outcome.target == AppLanguage.ENGLISH) {
                                                    "Escuchar EN"
                                                } else {
                                                    "Escuchar ES"
                                                }
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { ttsManager.repeat() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = "Repetir", modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Repetir")
                                        }

                                        OutlinedButton(
                                            onClick = { ttsManager.stop() },
                                            modifier = Modifier.height(52.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Detener", modifier = Modifier.size(22.dp))
                                        }
                                    }

                                    if (ttsState is TtsPlaybackState.MissingVoice) {
                                        val missingLang = (ttsState as TtsPlaybackState.MissingVoice).language
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = StatusAmberContainer
                                        ) {
                                            Text(
                                                text = if (missingLang == AppLanguage.ENGLISH) {
                                                    "Falta la voz en inglés en Ajustes de síntesis de voz del dispositivo."
                                                } else {
                                                    "Falta la voz en español en Ajustes de síntesis de voz del dispositivo."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = StatusAmber,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(context, outcome.translatedText)
                                                onShowMessage("Traducción copiada para revisar y enviar.")
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copiar")
                                        }
                                        OutlinedButton(
                                            onClick = { sharePlainText(context, outcome.translatedText) },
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

                        is TranslationOutcome.Skipped -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = StatusSlateContainer
                            ) {
                                Text(
                                    text = when (outcome.reason) {
                                        SkipReason.POLICY_SINGLE_LANGUAGE -> "Traducción omitida por tu configuración de un solo idioma."
                                        SkipReason.ALREADY_IN_TARGET_LANGUAGE,
                                        SkipReason.SAME_AS_PRIMARY_LANGUAGE -> "El texto ya está en el idioma de destino."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusSlate,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        is TranslationOutcome.Failure -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = when (val err = outcome.error) {
                                        TranslationError.EmptyText -> "Escribe o dicta un texto."
                                        TranslationError.UnsupportedLanguage -> "No se reconoció español ni inglés."
                                        is TranslationError.ModelNotDownloaded ->
                                            "Falta descargar el modelo '${err.language.code}' desde Probar motor de traducción."
                                        is TranslationError.DownloadFailed -> "Error al descargar el modelo."
                                        is TranslationError.TranslationFailed -> err.detail ?: "No se pudo traducir."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
