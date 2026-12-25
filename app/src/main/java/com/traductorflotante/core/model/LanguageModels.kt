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
 * Modalidad de autorización de captura preferida por el usuario.
 */
enum class CaptureMode(val key: String) {
    UNSET("unset"),
    FULL_SCREEN("full_screen"),
    SINGLE_APP("single_app");

    companion object {
        fun fromKey(key: String?): CaptureMode =
            entries.firstOrNull { it.key == key } ?: UNSET
    }
}

/**
 * Motor de traducción preferido por el usuario.
 * Por defecto permanece local (ML Kit offline); online solo se activa con autorización explícita.
 */
enum class TranslationMode(val key: String) {
    UNSET("unset"),
    OFFLINE("offline"),
    ONLINE("online");

    companion object {
        fun fromKey(key: String?): TranslationMode =
            entries.firstOrNull { it.key == key } ?: UNSET
    }
}

/**
 * Preferencias persistidas localmente en DataStore.
 */
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val primaryLanguage: AppLanguage = AppLanguage.SPANISH,
    val languageMode: LanguageMode = LanguageMode.BOTH,
    val bubbleEnabled: Boolean = false,
    val captureMode: CaptureMode = CaptureMode.UNSET,
    val translationMode: TranslationMode = TranslationMode.UNSET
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
