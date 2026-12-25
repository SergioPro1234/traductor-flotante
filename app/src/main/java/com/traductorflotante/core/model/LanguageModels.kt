package com.traductorflotante.core.model

/**
 * Idiomas soportados exclusivamente por la aplicación.
 */
enum class AppLanguage(val code: String) {
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SPANISH
    }
}

/**
 * Idiomas de uso/comunicación elegidos por el usuario.
 * Determina si la app debe traducir o mantenerse sin traducir.
 */
enum class LanguageMode(val key: String) {
    SPANISH_ONLY("es_only"),
    BOTH("both"),
    ENGLISH_ONLY("en_only");

    companion object {
        fun fromKey(key: String?): LanguageMode =
            entries.firstOrNull { it.key == key } ?: BOTH
    }
}

/**
 * Preferencias persistidas localmente en DataStore.
 */
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val primaryLanguage: AppLanguage = AppLanguage.SPANISH,
    val languageMode: LanguageMode = LanguageMode.BOTH,
    val bubbleEnabled: Boolean = false
)

enum class PermissionKind {
    OVERLAY,
    MICROPHONE,
    NOTIFICATIONS,
    SCREEN_CAPTURE,
    ACCESSIBILITY
}

enum class PermissionState {
    GRANTED,
    PENDING,
    ON_DEMAND,
    OPTIONAL
}

data class PermissionStatusItem(
    val kind: PermissionKind,
    val state: PermissionState
)
