package com.traductorflotante.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.traductorflotante.core.model.PermissionKind
import com.traductorflotante.core.model.PermissionState
import com.traductorflotante.core.model.PermissionStatusItem

/**
 * Inspecciona el estado visual de los permisos necesarios en etapas futuras.
 * En la Etapa 1 es estrictamente de solo lectura: NO solicita ningún permiso.
 */
class PermissionStatusChecker(private val context: Context) {

    fun checkAll(): List<PermissionStatusItem> = listOf(
        PermissionStatusItem(
            kind = PermissionKind.OVERLAY,
            state = if (Settings.canDrawOverlays(context)) {
                PermissionState.GRANTED
            } else {
                PermissionState.PENDING
            }
        ),
        PermissionStatusItem(
            kind = PermissionKind.MICROPHONE,
            state = if (hasRuntimePermission(Manifest.permission.RECORD_AUDIO)) {
                PermissionState.GRANTED
            } else {
                PermissionState.PENDING
            }
        ),
        PermissionStatusItem(
            kind = PermissionKind.NOTIFICATIONS,
            state = if (areNotificationsAllowed()) {
                PermissionState.GRANTED
            } else {
                PermissionState.PENDING
            }
        ),
        PermissionStatusItem(
            kind = PermissionKind.SCREEN_CAPTURE,
            state = PermissionState.ON_DEMAND
        ),
        PermissionStatusItem(
            kind = PermissionKind.ACCESSIBILITY,
            state = PermissionState.OPTIONAL
        )
    )

    private fun hasRuntimePermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun areNotificationsAllowed(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasRuntimePermission(Manifest.permission.POST_NOTIFICATIONS) &&
                NotificationManagerCompat.from(context).areNotificationsEnabled()
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}
