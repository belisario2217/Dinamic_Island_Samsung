package com.belisario.dynamicisland.data

import android.app.PendingIntent
import android.graphics.Bitmap
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.model.PrivacyState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Fuente única de verdad de la isla. Los productores (notificaciones, multimedia, sistema,
 * demo) publican aquí y la superposición solo observa [visible].
 */
object IslandRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val raw = MutableStateFlow<Map<String, IslandActivity>>(emptyMap())
    private val expiryJobs = mutableMapOf<String, Job>()

    val privacy = MutableStateFlow(PrivacyState())
    // No presentar contenido privado hasta que el monitor confirme el estado.
    val keyguardLocked = MutableStateFlow(true)
    val overlayRunning = MutableStateFlow(false)
    val listenerConnected = MutableStateFlow(false)

    /** Paquete de la app visible (lo informa el servicio de accesibilidad). */
    val foregroundPackage = MutableStateFlow<String?>(null)

    /** Ids de actividades cuya app acaba de pasar a segundo plano ("entra" en la isla). */
    val arrivals = MutableSharedFlow<String>(extraBufferCapacity = 4)

    fun onForegroundChanged(packageName: String) {
        val previous = foregroundPackage.value
        if (previous == packageName) return
        foregroundPackage.value = packageName
        if (previous == null) return
        raw.value.values
            .filter { it.sourcePackage == previous && it.kind != ActivityKind.ALERT }
            .forEach { arrivals.tryEmit(it.id) }
    }

    val visible: StateFlow<List<IslandActivity>> =
        combine(raw, SettingsStore.settings) { map, settings ->
            arrangeActivities(map.values, settings.disabledTopics, System.currentTimeMillis())
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun get(id: String): IslandActivity? = raw.value[id]

    fun upsert(activity: IslandActivity) {
        raw.update { it + (activity.id to activity) }
        synchronized(expiryJobs) {
            expiryJobs.remove(activity.id)?.cancel()
            val expiresAt = activity.expiresAt ?: return
            expiryJobs[activity.id] = scope.launch {
                delay((expiresAt - System.currentTimeMillis()).coerceAtLeast(0))
                raw.update { current ->
                    // Solo se retira si nadie la ha renovado mientras tanto.
                    if (current[activity.id]?.expiresAt == expiresAt) current - activity.id else current
                }
            }
        }
    }

    fun remove(id: String) {
        raw.update { it - id }
        synchronized(expiryJobs) { expiryJobs.remove(id)?.cancel() }
    }

    fun removeWhere(predicate: (IslandActivity) -> Boolean) {
        raw.value.values.filter(predicate).forEach { remove(it.id) }
    }

    /** Aviso breve del sistema (carga, silencio, auriculares…). */
    fun showAlert(
        topic: AlertTopic,
        glyph: Glyph,
        title: String,
        subtitle: String = "",
        accent: Int = IslandActivity.DEFAULT_ACCENT,
        trailingText: String? = null,
        progress: Float? = null,
        durationMs: Long = 2_500,
        tag: String = topic.name,
        autoExpand: Boolean = false,
        contentIntent: PendingIntent? = null,
        image: Bitmap? = null,
    ) {
        val now = System.currentTimeMillis()
        upsert(
            IslandActivity(
                id = "alert:$tag",
                kind = ActivityKind.ALERT,
                topic = topic.name,
                title = title,
                subtitle = subtitle,
                glyph = glyph,
                accent = accent,
                trailingText = trailingText,
                progress = progress,
                autoExpand = autoExpand,
                contentIntent = contentIntent,
                image = image,
                expiresAt = now + durationMs,
                updatedAt = now,
            )
        )
    }
}
