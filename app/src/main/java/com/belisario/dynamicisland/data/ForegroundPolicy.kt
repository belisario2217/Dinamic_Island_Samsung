package com.belisario.dynamicisland.data

import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandActivity

/**
 * Ventanas que no cuentan como "app en primer plano": la propia isla, la barra de estado
 * y el panel de notificaciones, el sistema y los teclados.
 */
private val IGNORED_FOREGROUND = setOf(
    "com.android.systemui",
    "android",
    "com.samsung.android.honeyboard",
    "com.google.android.inputmethod.latin",
    "com.sec.android.inputmethod",
)

fun isTrackableForeground(packageName: String?, ownPackage: String): Boolean =
    !packageName.isNullOrBlank() && packageName != ownPackage && packageName !in IGNORED_FOREGROUND

/** Como en iOS: si estás dentro de la app, su actividad no se repite en la isla. */
fun hideForegroundApp(activities: List<IslandActivity>, foreground: String?): List<IslandActivity> {
    if (foreground == null) return activities
    return activities.filter { it.kind == ActivityKind.ALERT || it.sourcePackage != foreground }
}
