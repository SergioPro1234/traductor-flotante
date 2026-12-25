package com.traductorflotante

import android.app.Application
import com.traductorflotante.core.permissions.PermissionStatusChecker
import com.traductorflotante.core.preferences.DataStoreUserPreferencesRepository
import com.traductorflotante.core.preferences.UserPreferencesRepository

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
}

class TraductorApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
