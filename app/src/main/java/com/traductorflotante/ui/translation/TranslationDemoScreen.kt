package com.traductorflotante.ui.translation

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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.UserPreferences
import com.traductorflotante.data.translation.ModelState
import com.traductorflotante.data.translation.SkipReason
import com.traductorflotante.data.translation.TranslationError
import com.traductorflotante.data.translation.TranslationOutcome
import com.traductorflotante.theme.StatusAmber
import com.traductorflotante.theme.StatusAmberContainer
import com.traductorflotante.theme.StatusBlue
import com.traductorflotante.theme.StatusBlueContainer
import com.traductorflotante.theme.StatusGreen
import com.traductorflotante.theme.StatusGreenContainer
import com.traductorflotante.theme.StatusSlate
import com.traductorflotante.theme.StatusSlateContainer
import com.traductorflotante.core.model.TranslationMode
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.StatusPill

@Composable
fun TranslationDemoScreen(
    preferences: UserPreferences,
    uiState: TranslationDemoUiState,
    onBack: () -> Unit,
    onToggleWifi: (Boolean) -> Unit,
    onDownloadModel: (AppLanguage) -> Unit,
    onDeleteModel: (AppLanguage) -> Unit,
    onRefreshModels: () -> Unit,
    onDirectionChange: (DemoDirection) -> Unit,
    onInputChange: (String) -> Unit,
    onTranslate: () -> Unit,
    onSelectTranslationMode: (TranslationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val es = preferences.primaryLanguage == AppLanguage.SPANISH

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
                            contentDescription = if (es) "Atrás" else "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (es) "Motor de traducción" else "Translation engine",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (es) {
                                "Etapa 2 · ML Kit local ES ↔ EN"
                            } else {
                                "Stage 2 · On-device ML Kit ES ↔ EN"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefreshModels) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (es) "Actualizar modelos" else "Refresh models"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Models section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (es) "Modelos offline (~30 MB c/u)" else "Offline models (~30 MB each)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (es) {
                                "Descárgalos una vez para traducir sin conexión y a costo \$0."
                            } else {
                                "Download once to translate offline at \$0 cost."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (es) "Descargar solo con Wi-Fi" else "Download on Wi-Fi only",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = uiState.requireWifi,
                                onCheckedChange = onToggleWifi
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        ModelRow(
                            label = if (es) "Español (es)" else "Spanish (es)",
                            state = uiState.spanishModelState,
                            isSpanishUi = es,
                            onDownload = { onDownloadModel(AppLanguage.SPANISH) },
                            onDelete = { onDeleteModel(AppLanguage.SPANISH) }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        ModelRow(
                            label = if (es) "Inglés (en)" else "English (en)",
                            state = uiState.englishModelState,
                            isSpanishUi = es,
                            onDownload = { onDownloadModel(AppLanguage.ENGLISH) },
                            onDelete = { onDeleteModel(AppLanguage.ENGLISH) }
                        )

                        uiState.downloadError?.let { errorDetail ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = if (es) {
                                        "Descarga interrumpida o fallida. Revisa tu conexión${if (uiState.requireWifi) " Wi-Fi" else ""} ($errorDetail)."
                                    } else {
                                        "Download interrupted or failed. Check your${if (uiState.requireWifi) " Wi-Fi" else ""} connection ($errorDetail)."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (preferences.translationMode == TranslationMode.UNSET) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = if (es) {
                                    "¿Quieres usar traducción online gratuita?"
                                } else {
                                    "Use optional free online translation?"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (es) {
                                    "Si la activas, el texto seleccionado se enviará al servicio gratuito MyMemory (5.000 caracteres/día, sin cuenta). Si falla Internet, usa ML Kit offline automáticamente. Puedes cambiarlo cuando quieras en Ajustes."
                                } else {
                                    "If enabled, selected text is sent to the free MyMemory service (5,000 chars/day, no account). Falls back to offline ML Kit if unavailable. You can change this anytime in Settings."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSelectTranslationMode(TranslationMode.OFFLINE) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (es) "Solo offline" else "Offline only")
                                }
                                Button(
                                    onClick = { onSelectTranslationMode(TranslationMode.ONLINE) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(if (es) "Activar online" else "Enable online")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Demo translation section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (es) "Probar traducción" else "Test translation",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = uiState.direction == DemoDirection.AUTO,
                                onClick = { onDirectionChange(DemoDirection.AUTO) },
                                label = { Text(if (es) "Auto" else "Auto") }
                            )
                            FilterChip(
                                selected = uiState.direction == DemoDirection.EN_TO_ES,
                                onClick = { onDirectionChange(DemoDirection.EN_TO_ES) },
                                label = { Text("EN → ES") }
                            )
                            FilterChip(
                                selected = uiState.direction == DemoDirection.ES_TO_EN,
                                onClick = { onDirectionChange(DemoDirection.ES_TO_EN) },
                                label = { Text("ES → EN") }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = uiState.inputText,
                            onValueChange = onInputChange,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            label = {
                                Text(
                                    if (es) "Escribe un texto en español o inglés"
                                    else "Type text in Spanish or English"
                                )
                            },
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    onInputChange("Press start to begin your next mission.")
                                }
                            ) {
                                Text(if (es) "Ejemplo EN" else "EN sample")
                            }
                            TextButton(
                                onClick = {
                                    onInputChange("Hola, ¿cómo estás hoy? Vamos a jugar.")
                                }
                            ) {
                                Text(if (es) "Ejemplo ES" else "ES sample")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = onTranslate,
                            enabled = !uiState.isTranslating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            if (uiState.isTranslating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (es) "Traducir" else "Translate",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        uiState.lastOutcome?.let { outcome ->
                            Spacer(modifier = Modifier.height(16.dp))
                            OutcomeCard(outcome = outcome, isSpanishUi = es)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ModelRow(
    label: String,
    state: ModelState,
    isSpanishUi: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val (pillText, pillBg, pillFg) = when (state) {
        ModelState.DOWNLOADED -> Triple(
            if (isSpanishUi) "Descargado" else "Downloaded",
            StatusGreenContainer,
            StatusGreen
        )
        ModelState.DOWNLOADING -> Triple(
            if (isSpanishUi) "Descargando..." else "Downloading...",
            StatusBlueContainer,
            StatusBlue
        )
        ModelState.ERROR -> Triple(
            if (isSpanishUi) "Error" else "Error",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        ModelState.NOT_DOWNLOADED, ModelState.UNKNOWN -> Triple(
            if (isSpanishUi) "No descargado" else "Not downloaded",
            StatusAmberContainer,
            StatusAmber
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusPill(text = pillText, backgroundColor = pillBg, contentColor = pillFg)
            }

            if (state == ModelState.DOWNLOADED) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = if (isSpanishUi) "Eliminar modelo" else "Delete model",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onDownload,
                    enabled = state != ModelState.DOWNLOADING,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSpanishUi) "Descargar" else "Download")
                }
            }
        }

        if (state == ModelState.DOWNLOADING) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OutcomeCard(
    outcome: TranslationOutcome,
    isSpanishUi: Boolean
) {
    when (outcome) {
        is TranslationOutcome.Translated -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "${outcome.source.code.uppercase()} → ${outcome.target.code.uppercase()}",
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                        if (outcome.usedOnline) {
                            StatusPill(
                                text = "Online",
                                backgroundColor = StatusBlueContainer,
                                contentColor = StatusBlue
                            )
                        } else if (outcome.fellBackToOffline) {
                            StatusPill(
                                text = if (isSpanishUi) "Sin conexión → Offline" else "Offline fallback",
                                backgroundColor = StatusAmberContainer,
                                contentColor = StatusAmber
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = outcome.translatedText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        is TranslationOutcome.Skipped -> {
            val message = when (outcome.reason) {
                SkipReason.POLICY_SINGLE_LANGUAGE -> if (isSpanishUi) {
                    "Traducción omitida: tu configuración actual es de un solo idioma."
                } else {
                    "Translation skipped: your current setting uses a single language."
                }
                SkipReason.ALREADY_IN_TARGET_LANGUAGE -> if (isSpanishUi) {
                    "Traducción omitida: el texto ya está en el idioma de destino."
                } else {
                    "Translation skipped: text is already in the target language."
                }
                SkipReason.SAME_AS_PRIMARY_LANGUAGE -> if (isSpanishUi) {
                    "Traducción omitida: el texto ya está en tu idioma principal."
                } else {
                    "Translation skipped: text is already in your primary language."
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StatusSlateContainer
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusSlate,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        is TranslationOutcome.Failure -> {
            val message = when (val error = outcome.error) {
                TranslationError.EmptyText -> if (isSpanishUi) {
                    "Escribe un texto antes de traducir."
                } else {
                    "Enter some text before translating."
                }
                TranslationError.UnsupportedLanguage -> if (isSpanishUi) {
                    "No se detectó español ni inglés con suficiente confianza."
                } else {
                    "Could not detect Spanish or English with enough confidence."
                }
                is TranslationError.ModelNotDownloaded -> if (isSpanishUi) {
                    "El modelo '${error.language.code}' no está descargado. Descárgalo arriba primero."
                } else {
                    "Model '${error.language.code}' is not downloaded. Download it above first."
                }
                is TranslationError.DownloadFailed -> if (isSpanishUi) {
                    "Error al descargar el modelo: ${error.detail ?: "desconocido"}"
                } else {
                    "Model download failed: ${error.detail ?: "unknown"}"
                }
                is TranslationError.TranslationFailed -> if (isSpanishUi) {
                    "No se pudo traducir el texto: ${error.detail ?: "error desconocido"}"
                } else {
                    "Could not translate text: ${error.detail ?: "unknown error"}"
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}
