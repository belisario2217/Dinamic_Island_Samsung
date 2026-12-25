package com.belisario.dynamicisland.ui.setup

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.belisario.dynamicisland.overlay.IslandAccessibilityService

object Permissions {
    fun accessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, IslandAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }

    fun notificationAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Antes de Android 13 no existe el permiso: las notificaciones están permitidas por defecto. */
    fun postNotifications(context: Context) =
        Build.VERSION.SDK_INT < 33 || granted(context, Manifest.permission.POST_NOTIFICATIONS)

    /** Permisos en tiempo de ejecución que hay que pedir en esta versión de Android. */
    fun runtimeToRequest(): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }.toTypedArray()
    fun bluetooth(context: Context) = granted(context, Manifest.permission.BLUETOOTH_CONNECT)

    fun batteryUnrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun openAccessibility(context: Context) = context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun openNotificationAccess(context: Context) = context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    /** Ajustes de notificaciones del sistema (en One UI, donde está el estilo de ventana emergente). */
    fun openSystemNotificationSettings(context: Context) {
        val intent = Intent("android.settings.NOTIFICATION_SETTINGS")
        if (runCatching { context.startActivity(intent) }.isFailure) context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    /** Android 13+: las apps instaladas fuera de Play deben "Permitir ajustes restringidos" aquí. */
    fun openAppDetails(context: Context) = context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
    )

    @android.annotation.SuppressLint("BatteryLife")
    fun requestBatteryUnrestricted(context: Context) = context.startActivity(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())
    )
}
