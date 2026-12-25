package com.belisario.dynamicisland.model

import android.app.PendingIntent
import android.graphics.Bitmap

/**
 * Tipos de actividad que la isla sabe representar.
 *
 * [priority] decide qué se muestra primero cuando hay varias a la vez
 * (equivalente a la prioridad que iOS aplica a sus actividades).
 */
enum class ActivityKind(val priority: Int, val label: String) {
    INCOMING_CALL(100, "Llamada entrante"),
    ALERT(90, "Avisos del sistema"),
    ONGOING_CALL(80, "Llamada en curso"),
    SCREEN_RECORDING(72, "Grabación de pantalla"),
    VOICE_RECORDING(70, "Grabadora de voz"),
    NAVIGATION(62, "Navegación"),
    TIMER(60, "Temporizador"),
    STOPWATCH(58, "Cronómetro"),
    MEDIA(50, "Multimedia"),
    LIVE_UPDATE(48, "Actividades en vivo"),
    PROGRESS(40, "Transferencias y descargas"),
    TORCH(36, "Linterna"),
    CAST(34, "Smart View / transmisión"),
    HOTSPOT(30, "Zona Wi-Fi"),
}

/** Temas de los avisos breves ([ActivityKind.ALERT]); se pueden desactivar uno a uno. */
enum class AlertTopic(val label: String) {
    CHARGING("Carga y batería"),
    BLUETOOTH("Auriculares y accesorios"),
    RINGER("Sonido / vibración / silencio"),
    DND("No molestar"),
    UNLOCK("Desbloqueo"),
    NOTIFICATION("Vista previa de notificaciones"),
    EXTERNAL("Automatizaciones externas"),
}

/** Iconos semánticos; la UI los traduce a vectores. Así el modelo no depende de Compose. */
enum class Glyph {
    APP, PHONE, CALL_END, MUSIC, TIMER, STOPWATCH, NAVIGATION, MIC, SCREEN_RECORD, DOWNLOAD,
    DELIVERY, BOLT, BATTERY_LOW, BLUETOOTH, HEADPHONES, BELL, BELL_OFF, VIBRATE, DND, UNLOCK,
    FLASHLIGHT, HOTSPOT, CAST, NOTIFICATION, SPORTS, FLIGHT, CAR, WORKOUT, INFO, PLAY, PAUSE,
    NEXT, PREVIOUS, CLOSE, CHECK, ADD, REMOVE, STOP,
}

enum class ActionRole { NEUTRAL, POSITIVE, DESTRUCTIVE }

class IslandAction(
    val id: String,
    val label: String,
    val glyph: Glyph? = null,
    val role: ActionRole = ActionRole.NEUTRAL,
    val onInvoke: () -> Unit,
)

/** Reloj de una actividad: cuenta hacia arriba desde [baseMillis] o hacia abajo hasta él. */
data class Chronometer(val baseMillis: Long, val countDown: Boolean)

/** Estado de reproducción para dibujar la barra de progreso sin refrescar el modelo cada segundo. */
data class MediaInfo(
    val durationMs: Long,
    val positionMs: Long,
    val positionUpdateElapsed: Long,
    val speed: Float,
    val isPlaying: Boolean,
)

/**
 * Una actividad visible en la isla. Viene de una notificación, de una sesión multimedia,
 * de un evento del sistema o de la demo.
 */
data class IslandActivity(
    val id: String,
    val kind: ActivityKind,
    val topic: String = kind.name,
    val sourcePackage: String? = null,
    val appLabel: String? = null,
    val title: String = "",
    val subtitle: String = "",
    /** Texto corto para el lado derecho de la vista compacta ("12 min", "85 %"). */
    val trailingText: String? = null,
    /** Imagen a color: carátula, foto del contacto, icono grande de la notificación. */
    val image: Bitmap? = null,
    /** Icono monocromo de la app (se tiñe con [accent]). */
    val badge: Bitmap? = null,
    val glyph: Glyph = Glyph.APP,
    val accent: Int = DEFAULT_ACCENT,
    /** 0..1, o null si no hay progreso. */
    val progress: Float? = null,
    val chronometer: Chronometer? = null,
    val media: MediaInfo? = null,
    val actions: List<IslandAction> = emptyList(),
    val contentIntent: PendingIntent? = null,
    /** Mostrar directamente la vista expandida al aparecer (llamadas entrantes, avisos importantes). */
    val autoExpand: Boolean = false,
    /** Momento (epoch ms) en que la actividad desaparece sola; null = hasta que se retire. */
    val expiresAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val DEFAULT_ACCENT: Int = 0xFF6E8BFF.toInt()
    }
}

data class PrivacyState(val cameraInUse: Boolean = false, val micInUse: Boolean = false) {
    val any: Boolean get() = cameraInUse || micInUse
}
