package com.traductorflotante.ui.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.ui.components.ResponsiveContentContainer
import com.traductorflotante.ui.components.SelectionOptionCard
import com.traductorflotante.ui.components.StatusPill
import com.traductorflotante.ui.components.copyFor

@Composable
fun OnboardingScreen(
    initialPrimaryLanguage: AppLanguage,
    initialLanguageMode: LanguageMode,
    onComplete: (AppLanguage, LanguageMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var primaryLanguage by rememberSaveable { mutableStateOf(initialPrimaryLanguage) }
    var languageMode by rememberSaveable { mutableStateOf(initialLanguageMode) }

    val copy = copyFor(primaryLanguage)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = step,
            label = "onboardingStep"
        ) { currentStep ->
            if (currentStep == 0) {
                WelcomeStep(
                    onContinue = { step = 1 },
                    primaryLanguage = primaryLanguage
                )
            } else {
                LanguageSetupStep(
                    primaryLanguage = primaryLanguage,
                    languageMode = languageMode,
                    onPrimaryLanguageChange = { primaryLanguage = it },
                    onLanguageModeChange = { languageMode = it },
                    onBack = { step = 0 },
                    onSave = { onComplete(primaryLanguage, languageMode) }
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    primaryLanguage: AppLanguage,
    onContinue: () -> Unit
) {
    val copy = copyFor(primaryLanguage)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ResponsiveContentContainer {
            Spacer(modifier = Modifier.height(12.dp))

            // Hero card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Column {
                        StatusPill(
                            text = copy.welcomeBadge,
                            backgroundColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = copy.appName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = copy.welcomeTitle,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = copy.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            FeatureBulletCard(
                icon = Icons.Rounded.Lock,
                title = copy.privacyBulletTitle,
                body = copy.privacyBulletBody
            )

            Spacer(modifier = Modifier.height(12.dp))

            FeatureBulletCard(
                icon = Icons.Rounded.Translate,
                title = copy.localBulletTitle,
                body = copy.localBulletBody
            )

            Spacer(modifier = Modifier.height(12.dp))

            FeatureBulletCard(
                icon = Icons.Rounded.Gamepad,
                title = copy.gamesBulletTitle,
                body = copy.gamesBulletBody
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text(
                    text = copy.getStarted,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LanguageSetupStep(
    primaryLanguage: AppLanguage,
    languageMode: LanguageMode,
    onPrimaryLanguageChange: (AppLanguage) -> Unit,
    onLanguageModeChange: (LanguageMode) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    val copy = copyFor(primaryLanguage)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 28.dp)
    ) {
        ResponsiveContentContainer {
            Text(
                text = copy.configTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = copy.configSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(26.dp))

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
                onClick = { onPrimaryLanguageChange(AppLanguage.SPANISH) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SelectionOptionCard(
                leadingBadge = "EN",
                title = copy.englishLabel,
                description = copy.englishDesc,
                selected = primaryLanguage == AppLanguage.ENGLISH,
                onClick = { onPrimaryLanguageChange(AppLanguage.ENGLISH) }
            )

            Spacer(modifier = Modifier.height(28.dp))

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
                onClick = { onLanguageModeChange(LanguageMode.SPANISH_ONLY) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SelectionOptionCard(
                title = copy.modeBothTitle,
                description = copy.modeBothDesc,
                selected = languageMode == LanguageMode.BOTH,
                onClick = { onLanguageModeChange(LanguageMode.BOTH) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            SelectionOptionCard(
                title = copy.modeEnglishOnlyTitle,
                description = copy.modeEnglishOnlyDesc,
                selected = languageMode == LanguageMode.ENGLISH_ONLY,
                onClick = { onLanguageModeChange(LanguageMode.ENGLISH_ONLY) }
            )

            Spacer(modifier = Modifier.height(30.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.back,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = copy.saveAndContinue,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureBulletCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
