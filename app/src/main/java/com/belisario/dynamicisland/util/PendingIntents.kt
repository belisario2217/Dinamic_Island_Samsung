package com.belisario.dynamicisland.util

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Lanza un PendingIntent ajeno (acción de una notificación) permitiendo abrir actividades
 * desde segundo plano, cosa que Android 14+ bloquea por defecto.
 */
@Suppress("DEPRECATION")
fun PendingIntent.sendFromIsland(context: Context): Boolean = try {
    if (Build.VERSION.SDK_INT >= 34) {
        val mode = if (Build.VERSION.SDK_INT >= 36) {
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
        } else {
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
        }
        val options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode)
        send(context, 0, null, null, null, null, options.toBundle())
    } else {
        send()
    }
    true
} catch (e: PendingIntent.CanceledException) {
    Log.w("Island", "PendingIntent cancelado", e)
    false
}
