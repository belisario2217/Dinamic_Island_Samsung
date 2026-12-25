package com.belisario.dynamicisland.ui.setup

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresPermission
import com.belisario.dynamicisland.R
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.model.ActionRole
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.Chronometer
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.model.MediaInfo
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Escenarios simulados para probar la isla sin depender de llamadas o apps reales.
 * Todas las actividades de demo usan ids "demo:*".
 */
object DemoScenarios {
    private var deliveryJob: Job? = null

    fun incomingCall() {
        IslandRepository.upsert(
            IslandActivity(
                id = "demo:call", kind = ActivityKind.INCOMING_CALL, appLabel = "Teléfono",
                title = "Ana García", subtitle = "Móvil", glyph = Glyph.PHONE, accent = GREEN, autoExpand = true,
                actions = listOf(
                    IslandAction("decline", "Rechazar", Glyph.CALL_END, ActionRole.DESTRUCTIVE) { IslandRepository.remove("demo:call") },
                    IslandAction("answer", "Contestar", Glyph.PHONE, ActionRole.POSITIVE) { ongoingCall() },
                ),
            )
        )
    }

    private fun ongoingCall() {
        IslandRepository.upsert(
            IslandActivity(
                id = "demo:call", kind = ActivityKind.ONGOING_CALL, appLabel = "Teléfono",
                title = "Ana García", subtitle = "En llamada", glyph = Glyph.PHONE, accent = GREEN,
                chronometer = Chronometer(System.currentTimeMillis(), countDown = false),
                actions = listOf(
                    IslandAction("hangup", "Colgar", Glyph.CALL_END, ActionRole.DESTRUCTIVE) { IslandRepository.remove("demo:call") },
                ),
            )
        )
    }

    fun timer(minutes: Int = 5) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        IslandRepository.upsert(
            IslandActivity(
                id = "demo:timer", kind = ActivityKind.TIMER, appLabel = "Reloj", title = "Temporizador",
                subtitle = "$minutes min", glyph = Glyph.TIMER, accent = ORANGE,
                chronometer = Chronometer(end, countDown = true),
                expiresAt = end,
                actions = listOf(
                    IslandAction("cancel", "Cancelar", Glyph.CLOSE, ActionRole.DESTRUCTIVE) { IslandRepository.remove("demo:timer") },
                    IslandAction("plus", "+1 min", Glyph.ADD) { extendTimer() },
                ),
            )
        )
    }

    private fun extendTimer() {
        val current = IslandRepository.get("demo:timer") ?: return
        val end = (current.chronometer?.baseMillis ?: System.currentTimeMillis()) + 60_000
        IslandRepository.upsert(current.copy(chronometer = Chronometer(end, true), expiresAt = end))
    }

    fun media() {
        fun publish(playing: Boolean, position: Long) {
            IslandRepository.upsert(
                IslandActivity(
                    id = "demo:media", kind = ActivityKind.MEDIA, appLabel = "Samsung Music",
                    title = "Canción de prueba", subtitle = "Artista demo", glyph = Glyph.MUSIC, accent = PINK,
                    media = MediaInfo(213_000, position, SystemClock.elapsedRealtime(), 1f, playing),
                    actions = listOf(
                        IslandAction("prev", "Anterior", Glyph.PREVIOUS) { publish(true, 0) },
                        if (playing) {
                            IslandAction("pause", "Pausa", Glyph.PAUSE) { publish(false, currentPosition()) }
                        } else {
                            IslandAction("play", "Reproducir", Glyph.PLAY) { publish(true, currentPosition()) }
                        },
                        IslandAction("next", "Siguiente", Glyph.NEXT) { publish(true, 0) },
                    ),
                )
            )
        }
        publish(true, 42_000)
    }

    private fun currentPosition(): Long {
        val m = IslandRepository.get("demo:media")?.media ?: return 0
        return if (m.isPlaying) m.positionMs + (SystemClock.elapsedRealtime() - m.positionUpdateElapsed) else m.positionMs
    }

    fun navigation() {
        IslandRepository.upsert(
            IslandActivity(
                id = "demo:nav", kind = ActivityKind.NAVIGATION, appLabel = "Maps",
                title = "Gira a la derecha", subtitle = "Av. Reforma · llegada 18:42", trailingText = "200 m",
                glyph = Glyph.NAVIGATION, accent = BLUE,
            )
        )
    }

    fun delivery(scope: CoroutineScope) {
        deliveryJob?.cancel()
        deliveryJob = scope.launch {
            var progress = 0.1f
            while (isActive && progress <= 1f) {
                val minutes = ((1f - progress) * 20).toInt()
                IslandRepository.upsert(
                    IslandActivity(
                        id = "demo:delivery", kind = ActivityKind.LIVE_UPDATE, appLabel = "Entregas",
                        title = if (progress < 1f) "Tu pedido va en camino" else "Pedido entregado",
                        subtitle = if (progress < 1f) "Llega en $minutes min" else "¡Que lo disfrutes!",
                        trailingText = if (progress < 1f) "$minutes min" else "Listo",
                        glyph = Glyph.DELIVERY, accent = GREEN, progress = progress,
                        autoExpand = progress >= 1f,
                        expiresAt = if (progress >= 1f) System.currentTimeMillis() + 5_000 else null,
                    )
                )
                progress += 0.1f
                delay(3_000)
            }
        }
    }

    fun screenRecording() {
        IslandRepository.upsert(
            IslandActivity(
                id = "demo:rec", kind = ActivityKind.SCREEN_RECORDING, appLabel = "Grabadora de pantalla",
                title = "Grabando pantalla", glyph = Glyph.SCREEN_RECORD, accent = RED,
                chronometer = Chronometer(System.currentTimeMillis(), false),
                actions = listOf(IslandAction("stop", "Detener", Glyph.STOP, ActionRole.DESTRUCTIVE) { IslandRepository.remove("demo:rec") }),
            )
        )
    }

    fun charging() = IslandRepository.showAlert(
        AlertTopic.CHARGING, Glyph.BOLT, "Cargando", subtitle = "Carga súper rápida",
        accent = GREEN, trailingText = "76 %", progress = 0.76f, durationMs = 3_000,
    )

    fun silent() = IslandRepository.showAlert(AlertTopic.RINGER, Glyph.BELL_OFF, "Silencio", accent = ORANGE)

    fun earbuds() = IslandRepository.showAlert(
        AlertTopic.BLUETOOTH, Glyph.HEADPHONES, "Galaxy Buds", subtitle = "Conectados",
        accent = BLUE, trailingText = "82 %", progress = 0.82f, durationMs = 3_500,
    )

    fun clear() {
        deliveryJob?.cancel()
        IslandRepository.removeWhere { it.id.startsWith("demo:") || it.id.startsWith("alert:") }
    }

    /**
     * Publica una notificación REAL que el sistema trata como Live Update en Android 16
     * (ProgressStyle + promoted ongoing) o como progreso clásico en versiones anteriores.
     * La isla la recoge a través del NotificationListener, igual que la de cualquier app.
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun postRealLiveUpdate(context: Context, progress: Int = 60) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Live Updates de prueba", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_island)
            .setContentTitle("Pedido en camino")
            .setContentText("Llega en ${(100 - progress) / 5} min")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .setColor(GREEN)
        if (Build.VERSION.SDK_INT >= 36) {
            // Equivale a setRequestPromotedOngoing(true); el extra funciona con cualquier SDK de compilación.
            builder.addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
            builder.setStyle(Notification.ProgressStyle().setProgress(progress))
        } else {
            builder.setProgress(100, progress, false)
        }
        nm.notify(LIVE_UPDATE_ID, builder.build())
    }

    fun cancelRealLiveUpdate(context: Context) =
        context.getSystemService(NotificationManager::class.java).cancel(LIVE_UPDATE_ID)

    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val CHANNEL = "live_updates_demo"
    private const val LIVE_UPDATE_ID = 4242
    private const val GREEN = 0xFF30D158.toInt()
    private const val ORANGE = 0xFFFF9F0A.toInt()
    private const val PINK = 0xFFFF375F.toInt()
    private const val BLUE = 0xFF0A84FF.toInt()
    private const val RED = 0xFFFF453A.toInt()
}
