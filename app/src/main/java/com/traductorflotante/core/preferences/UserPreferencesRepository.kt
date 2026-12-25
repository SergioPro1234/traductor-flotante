package com.traductorflotante.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.traductorflotante.core.model.AppLanguage
import com.traductorflotante.core.model.CaptureMode
import com.traductorflotante.core.model.LanguageMode
import com.traductorflotante.core.model.TranslationMode
import com.traductorflotante.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "traductor_flotante_preferences"
)

interface UserPreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>

    suspend fun completeOnboarding(
        primaryLanguage: AppLanguage,
        languageMode: LanguageMode
    )

    suspend fun updatePrimaryLanguage(language: AppLanguage)

    suspend fun updateLanguageMode(mode: LanguageMode)

    suspend fun setBubbleEnabled(enabled: Boolean)

    suspend fun updateCaptureMode(mode: CaptureMode)

    suspend fun updateTranslationMode(mode: TranslationMode)
}

class DataStoreUserPreferencesRepository(
    context: Context
) : UserPreferencesRepository {

    private val dataStore = context.applicationContext.userPreferencesDataStore

    override val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                primaryLanguage = AppLanguage.fromCode(prefs[Keys.PRIMARY_LANGUAGE]),
                languageMode = LanguageMode.fromKey(prefs[Keys.LANGUAGE_MODE]),
                bubbleEnabled = prefs[Keys.BUBBLE_ENABLED] ?: false,
                captureMode = CaptureMode.fromKey(prefs[Keys.CAPTURE_MODE]),
                translationMode = TranslationMode.fromKey(prefs[Keys.TRANSLATION_MODE])
            )
        }

    override suspend fun completeOnboarding(
        primaryLanguage: AppLanguage,
        languageMode: LanguageMode
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.PRIMARY_LANGUAGE] = primaryLanguage.code
            prefs[Keys.LANGUAGE_MODE] = languageMode.key
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    override suspend fun updatePrimaryLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[Keys.PRIMARY_LANGUAGE] = language.code
        }
    }

    override suspend fun updateLanguageMode(mode: LanguageMode) {
        dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_MODE] = mode.key
        }
    }

    override suspend fun setBubbleEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BUBBLE_ENABLED] = enabled
        }
    }

    override suspend fun updateCaptureMode(mode: CaptureMode) {
        dataStore.edit { prefs ->
            prefs[Keys.CAPTURE_MODE] = mode.key
        }
    }

    override suspend fun updateTranslationMode(mode: TranslationMode) {
        dataStore.edit { prefs ->
            prefs[Keys.TRANSLATION_MODE] = mode.key
        }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PRIMARY_LANGUAGE = stringPreferencesKey("primary_language")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val BUBBLE_ENABLED = booleanPreferencesKey("bubble_enabled")
        val CAPTURE_MODE = stringPreferencesKey("capture_mode")
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
    }
}
