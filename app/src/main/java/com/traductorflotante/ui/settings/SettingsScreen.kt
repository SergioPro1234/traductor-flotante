package com.traductorflotante.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.CaptureMode
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.TranslationMode
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.SelectionOptionCard
import com.traductorflotante.ui.components.copyFor

@Composable
fun SettingsScreen(
    initialPrimaryLanguage: AppLanguage,
    initialLanguageMode: LanguageMode,
    initialCaptureMode: CaptureMode,
    initialTranslationMode: TranslationMode,
    onBack: () -> Unit,
    onSave: (AppLanguage, LanguageMode, CaptureMode, TranslationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var primaryLanguage by rememberSaveable { mutableStateOf(initialPrimaryLanguage) }
    var languageMode by rememberSaveable { mutableStateOf(initialLanguageMode) }
    var captureMode by rememberSaveable { mutableStateOf(initialCaptureMode) }
    var translationMode by rememberSaveable { mutableStateOf(initialTranslationMode) }
    val copy = copyFor(primaryLanguage)
    val es = primaryLanguage == AppLanguage.SPANISH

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = copy.back
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = copy.settingsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = copy.settingsSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = copy.primaryLanguageLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))

                SelectionOptionCard(
                    leadingBadge = "ES",
                    title = copy.spanishLabel,
                    description = copy.spanishDesc,
                    selected = primaryLanguage == AppLanguage.SPANISH,
                    onClick = { primaryLanguage = AppLanguage.SPANISH }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SelectionOptionCard(
                    leadingBadge = "EN",
                    title = copy.englishLabel,
                    description = copy.englishDesc,
                    selected = primaryLanguage == AppLanguage.ENGLISH,
                    onClick = { primaryLanguage = AppLanguage.ENGLISH }
                )

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = copy.modeLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))

                SelectionOptionCard(
                    title = copy.modeSpanishOnlyTitle,
                    description = copy.modeSpanishOnlyDesc,
                    selected = languageMode == LanguageMode.SPANISH_ONLY,
                    onClick = { languageMode = LanguageMode.SPANISH_ONLY }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SelectionOptionCard(
                    title = copy.modeBothTitle,
                    description = copy.modeBothDesc,
                    selected = languageMode == LanguageMode.BOTH,
                    onClick = { languageMode = LanguageMode.BOTH }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SelectionOptionCard(
                    title = copy.modeEnglishOnlyTitle,
                    description = copy.modeEnglishOnlyDesc,
                    selected = languageMode == LanguageMode.ENGLISH_ONLY,
                    onClick = { languageMode = LanguageMode.ENGLISH_ONLY }
                )

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = if (es) "Motor de traducción" else "Translation engine",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (es) {
                        "Por defecto todo se traduce en tu dispositivo. Solo se envía texto a Internet si activas la opción online."
                    } else {
                        "By default everything translates on-device. Text is only sent online if you enable the online option."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                SelectionOptionCard(
                    title = if (es) "Offline (ML Kit local)" else "Offline (local ML Kit)",
                    description = if (es) {
                        "100 % local, sin conexión ni envío de textos a servidores externos."
                    } else {
                        "100% local, works without Internet and never sends text externally."
                    },
                    selected = translationMode == TranslationMode.OFFLINE || translationMode == TranslationMode.UNSET,
                    onClick = { translationMode = TranslationMode.OFFLINE }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SelectionOptionCard(
                    title = if (es) "Online opcional (MyMemory gratis)" else "Optional online (free MyMemory)",
                    description = if (es) {
                        "Hasta 5.000 caracteres/día sin cuenta. Envía el texto seleccionado al servidor externo de MyMemory. Si falla Internet, vuelve a ML Kit offline."
                    } else {
                        "Up to 5,000 chars/day without an account. Sends selected text to MyMemory's external server. Falls back to offline ML Kit if offline."
                    },
                    selected = translationMode == TranslationMode.ONLINE,
                    onClick = { translationMode = TranslationMode.ONLINE }
                )

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = if (es) "Modalidad de captura" else "Capture mode",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (es) {
                        "Cambiar esta opción puede pedir una nueva autorización del sistema."
                    } else {
                        "Changing this option may require a new system authorization."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                SelectionOptionCard(
                    title = if (es) "Toda la pantalla" else "Entire screen",
                    description = if (es) {
                        "Ideal para traducir entre distintas apps y juegos sin reiniciar la sesión."
                    } else {
                        "Best for translating across apps and games without restarting the session."
                    },
                    selected = captureMode == CaptureMode.FULL_SCREEN,
                    onClick = { captureMode = CaptureMode.FULL_SCREEN }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SelectionOptionCard(
                    title = if (es) "Solo una aplicación" else "Single app",
                    description = if (es) {
                        "Permite elegir una app concreta en el diálogo del sistema."
                    } else {
                        "Lets you pick a specific app in the system dialog."
                    },
                    selected = captureMode == CaptureMode.SINGLE_APP,
                    onClick = { captureMode = CaptureMode.SINGLE_APP }
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = { onSave(primaryLanguage, languageMode, captureMode, translationMode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = copy.saveChanges,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
