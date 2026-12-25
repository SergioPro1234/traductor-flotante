package com.traductorflotante

import android.app.Application
import com.traductorflotante.core.cache.TranslationLruCache
import com.traductorflotante.core.permissions.PermissionStatusChecker
import com.traductorflotante.core.preferences.DataStoreUserPreferencesRepository
import com.traductorflotante.core.preferences.UserPreferencesRepository
import com.traductorflotante.data.ocr.MlKitOcrProcessor
import com.traductorflotante.data.ocr.OcrProcessor
import com.traductorflotante.data.speech.SpeechToTextManager
import com.traductorflotante.data.speech.TextToSpeechManager
import com.traductorflotante.data.translation.MlKitLanguageDetector
import com.traductorflotante.data.translation.MlKitTranslationEngine
import com.traductorflotante.data.translation.MyMemoryTranslationEngine
import com.traductorflotante.data.translation.TranslationOrchestrator

/**
 * Contenedor de dependencias ligero para preparar la arquitectura
 * de futuras etapas sin añadir librerías ni backend innecesarios.
 */
class AppContainer(application: Application) {
    val preferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(application)
    }
    val permissionStatusChecker: PermissionStatusChecker by lazy {
        PermissionStatusChecker(application)
    }
    val translationOrchestrator: TranslationOrchestrator by lazy {
        TranslationOrchestrator(
            engine = MlKitTranslationEngine(),
            detector = MlKitLanguageDetector(),
            cache = TranslationLruCache(),
            onlineClient = MyMemoryTranslationEngine()
        )
    }
    val ocrProcessor: OcrProcessor by lazy {
        MlKitOcrProcessor()
    }
    val speechToTextManager: SpeechToTextManager by lazy {
        SpeechToTextManager(application)
    }
    val textToSpeechManager: TextToSpeechManager by lazy {
        TextToSpeechManager(application)
    }
}

class TraductorApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
