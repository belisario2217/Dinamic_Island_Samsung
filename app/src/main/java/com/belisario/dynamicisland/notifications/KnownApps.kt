package com.belisario.dynamicisland.notifications

/**
 * Paquetes de Samsung / Google cuyas notificaciones en curso se convierten en actividades.
 * Ampliar aquí al añadir soporte para nuevas apps.
 */
object KnownApps {
    val DIALERS = setOf(
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
    )
    val CLOCKS = setOf(
        "com.sec.android.app.clockpackage",
        "com.google.android.deskclock",
    )
    val NAVIGATION = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.here.app.maps",
        "com.sygic.aura",
    )
    val SCREEN_RECORDERS = setOf(
        "com.samsung.android.app.screenrecorder",
    )
    val VOICE_RECORDERS = setOf(
        "com.sec.android.app.voicenotes",
        "com.google.android.apps.recorder",
    )
    val CAST = setOf(
        "com.samsung.android.smartmirroring",
    )
}
