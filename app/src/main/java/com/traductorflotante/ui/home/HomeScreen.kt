package com.traductorflotante.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traductorflotante.core.language.LanguagePolicy
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.PermissionKind
import com.traductorflotante.core.model.PermissionState
import com.traductorflotante.core.model.PermissionStatusItem
import com.traductorflotante.core.model.UserPreferences
import com.traductorflotante.theme.StatusGreen
import com.traductorflotante.theme.StatusGreenContainer
import com.traductorflotante.theme.StatusSlate
import com.traductorflotante.theme.StatusSlateContainer
import com.traductorflotante.ui.components.PermissionStatusRow
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.StatusPill
import com.traductorflotante.ui.components.copyFor

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    permissions: List<PermissionStatusItem>,
    isBubbleRunning: Boolean,
    onToggleBubble: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTranslationDemo: () -> Unit,
    onOpenMyLanguage: () -> Unit,
    onOpenBilingualVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = copyFor(preferences.primaryLanguage)
    val es = preferences.primaryLanguage == AppLanguage.SPANISH
    val translationActive = LanguagePolicy.isTranslationActive(preferences)
    val overlayGranted = permissions.any {
        it.kind == PermissionKind.OVERLAY && it.state == PermissionState.GRANTED
    }
    val notificationsGranted = permissions.any {
        it.kind == PermissionKind.NOTIFICATIONS && it.state == PermissionState.GRANTED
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = copy.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (es) "Etapa 4 · Comunicación por voz" else "Stage 4 · Voice communication",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = copy.settingsTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = copy.homeGreeting,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = copy.homeSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Active Language Configuration Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = copy.activeConfigTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text(
                                    text = copy.changeConfig,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfoChip(
                                label = copy.primaryLanguageLabel,
                                value = if (preferences.primaryLanguage == AppLanguage.SPANISH) {
                                    copy.spanishLabel
                                } else {
                                    copy.englishLabel
                                },
                                modifier = Modifier.weight(1f)
                            )
                            InfoChip(
                                label = copy.modeLabel,
                                value = copy.modeLabelFor(preferences.languageMode),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        StatusPill(
                            text = if (translationActive) {
                                copy.translationStatusActive
                            } else {
                                copy.translationStatusPaused
                            },
                            backgroundColor = if (translationActive) {
                                StatusGreenContainer
                            } else {
                                StatusSlateContainer
                            },
                            contentColor = if (translationActive) {
                                StatusGreen
                            } else {
                                StatusSlate
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (translationActive) {
                                copy.translationStatusActiveDetail
                            } else {
                                copy.translationStatusPausedDetail
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive Floating Bubble Card (Stage 3)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = if (isBubbleRunning) 0.6f else 0.35f
                    ),
                    border = BorderStroke(
                        width = if (isBubbleRunning) 1.5.dp else 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(
                            alpha = if (isBubbleRunning) 0.6f else 0.25f
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isBubbleRunning) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BubbleChart,
                                    contentDescription = null,
                                    tint = if (isBubbleRunning) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.bubbleCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill(
                                    text = if (isBubbleRunning) {
                                        if (es) "Activa" else "Active"
                                    } else {
                                        if (es) "Desactivada" else "Off"
                                    },
                                    backgroundColor = if (isBubbleRunning) StatusGreenContainer else StatusSlateContainer,
                                    contentColor = if (isBubbleRunning) StatusGreen else StatusSlate
                                )
                            }
                            Switch(
                                checked = isBubbleRunning,
                                onCheckedChange = onToggleBubble
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isBubbleRunning) {
                                if (es) {
                                    "Muévela sobre otras apps. Tócala para abrir el panel o desactivarla."
                                } else {
                                    "Drag it over other apps. Tap to open the compact panel or turn it off."
                                }
                            } else if (!overlayGranted) {
                                if (es) {
                                    "Actívala para conceder el permiso de superposición y mostrarla sobre otras apps."
                                } else {
                                    "Turn it on to grant overlay permission and display it over other apps."
                                }
                            } else {
                                if (es) {
                                    "Lista para usarse sobre tus juegos y aplicaciones."
                                } else {
                                    "Ready to use over your games and apps."
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!overlayGranted || !notificationsGranted) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!overlayGranted) {
                                    TextButton(onClick = onRequestOverlayPermission) {
                                        Text(
                                            if (es) "Permitir superposición"
                                            else "Allow overlay"
                                        )
                                    }
                                }
                                if (!notificationsGranted) {
                                    TextButton(onClick = onRequestNotificationPermission) {
                                        Text(
                                            if (es) "Permitir notificaciones"
                                            else "Allow notifications"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Etapa 4 — Módulo 1: Mi idioma (Español)
                Surface(
                    onClick = onOpenMyLanguage,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mi idioma",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (es) {
                                    "Dictar, escribir y escuchar textos en español."
                                } else {
                                    "Dictate, type, and listen to Spanish text."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Etapa 4 — Módulo 2: Español ↔ Inglés
                Surface(
                    onClick = onOpenBilingualVoice,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Español ↔ Inglés",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (es) {
                                    "Habla en español para traducir o escucha mensajes en inglés."
                                } else {
                                    "Speak Spanish to translate or listen to English messages."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stage 2: Translation engine demo entry card
                Surface(
                    onClick = onOpenTranslationDemo,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (preferences.primaryLanguage == AppLanguage.SPANISH) {
                                    "Probar motor de traducción"
                                } else {
                                    "Test translation engine"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (preferences.primaryLanguage == AppLanguage.SPANISH) {
                                    "Descarga los modelos ES/EN y prueba la traducción local."
                                } else {
                                    "Download ES/EN models and test local translation."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Read-only permissions overview card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = copy.permissionsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = copy.permissionsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        permissions.forEachIndexed { index, item ->
                            val (icon, title, desc) = permissionMetadata(item.kind, copy)
                            val label = when (item.state) {
                                PermissionState.GRANTED -> copy.statusGranted
                                PermissionState.PENDING -> copy.statusPending
                                PermissionState.ON_DEMAND -> copy.statusOnDemand
                                PermissionState.OPTIONAL -> copy.statusOptional
                            }

                            PermissionStatusRow(
                                icon = icon,
                                title = title,
                                description = desc,
                                state = item.state,
                                statusLabel = label
                            )

                            if (index < permissions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = copy.permissionsReadOnlyNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Privacy & zero cost card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.privacyCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = copy.privacyCardBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun InfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun permissionMetadata(
    kind: PermissionKind,
    copy: com.traductorflotante.ui.components.AppCopy
): Triple<ImageVector, String, String> = when (kind) {
    PermissionKind.OVERLAY -> Triple(
        Icons.Rounded.Layers,
        copy.permOverlayTitle,
        copy.permOverlayDesc
    )
    PermissionKind.MICROPHONE -> Triple(
        Icons.Rounded.Mic,
        copy.permMicTitle,
        copy.permMicDesc
    )
    PermissionKind.NOTIFICATIONS -> Triple(
        Icons.Rounded.Notifications,
        copy.permNotificationsTitle,
        copy.permNotificationsDesc
    )
    PermissionKind.SCREEN_CAPTURE -> Triple(
        Icons.Rounded.Screenshot,
        copy.permScreenCaptureTitle,
        copy.permScreenCaptureDesc
    )
    PermissionKind.ACCESSIBILITY -> Triple(
        Icons.Rounded.AccessibilityNew,
        copy.permAccessibilityTitle,
        copy.permAccessibilityDesc
    )
}
