package com.belisario.dynamicisland.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.palette.graphics.Palette
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.model.MediaInfo

/**
 * Sigue las sesiones multimedia (Samsung Music, Spotify, YouTube Music, podcasts…) y publica
 * una actividad MEDIA con carátula, progreso y controles.
 */
class MediaSessionTracker(private val context: Context, private val listenerComponent: ComponentName) {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val tracked = mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private var accentCache: Pair<Int, Int>? = null // (generationId de la carátula, color)
    private var pausedSince: Long? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        rebind(controllers.orEmpty())
    }

    fun start() {
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
            rebind(manager.getActiveSessions(listenerComponent))
        } catch (e: SecurityException) {
            // Sin acceso a notificaciones no hay sesiones; la UI de ajustes lo indica.
        }
    }

    fun stop() {
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        tracked.values.forEach { (controller, callback) -> controller.unregisterCallback(callback) }
        tracked.clear()
        IslandRepository.remove(ID)
    }

    private fun rebind(controllers: List<MediaController>) {
        val tokens = controllers.map { it.sessionToken }.toSet()
        tracked.keys.filter { it !in tokens }.forEach { token ->
            tracked.remove(token)?.let { (c, cb) -> c.unregisterCallback(cb) }
        }
        controllers.filter { it.sessionToken !in tracked }.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
                override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
                override fun onSessionDestroyed() {
                    tracked.remove(controller.sessionToken)
                    publish()
                }
            }
            controller.registerCallback(callback, handler)
            tracked[controller.sessionToken] = controller to callback
        }
        publish()
    }

    private fun publish() {
        val controllers = tracked.values.map { it.first }
        val controller = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED && it.metadata != null }
        if (controller == null) {
            IslandRepository.remove(ID)
            pausedSince = null
            return
        }

        val metadata = controller.metadata
        val state = controller.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L

        // En pausa la isla vuelve a ser pequeña a los pocos segundos; al reanudar reaparece.
        val now = System.currentTimeMillis()
        pausedSince = if (playing) null else (pausedSince ?: now)
        val expiresAt = pausedSince?.let { it + PAUSED_TIMEOUT_MS }

        val controls = controller.transportControls
        val available = state?.actions ?: 0L
        val actions = buildList {
            if (available and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) {
                add(IslandAction("prev", "Anterior", Glyph.PREVIOUS) { controls.skipToPrevious() })
            }
            if (playing) {
                add(IslandAction("pause", "Pausa", Glyph.PAUSE) { controls.pause() })
            } else {
                add(IslandAction("play", "Reproducir", Glyph.PLAY) { controls.play() })
            }
            if (available and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) {
                add(IslandAction("next", "Siguiente", Glyph.NEXT) { controls.skipToNext() })
            }
        }

        IslandRepository.upsert(
            IslandActivity(
                id = ID,
                kind = ActivityKind.MEDIA,
                sourcePackage = controller.packageName,
                appLabel = appLabel(controller.packageName),
                title = title,
                subtitle = artist,
                image = art,
                glyph = Glyph.MUSIC,
                accent = accentFor(art),
                media = MediaInfo(
                    durationMs = duration,
                    positionMs = state?.position ?: 0L,
                    positionUpdateElapsed = state?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
                    speed = state?.playbackSpeed ?: 1f,
                    isPlaying = playing,
                ),
                actions = actions,
                contentIntent = controller.sessionActivity,
                expiresAt = expiresAt,
                updatedAt = if (playing) now else (IslandRepository.get(ID)?.updatedAt ?: now),
            )
        )
    }

    private fun accentFor(art: Bitmap?): Int {
        if (art == null || art.isRecycled) return DEFAULT_MEDIA_ACCENT
        accentCache?.let { (gen, color) -> if (gen == art.generationId) return color }
        val color = runCatching {
            val palette = Palette.from(art).maximumColorCount(12).generate()
            palette.getVibrantColor(palette.getLightVibrantColor(palette.getDominantColor(DEFAULT_MEDIA_ACCENT)))
        }.getOrDefault(DEFAULT_MEDIA_ACCENT)
        accentCache = art.generationId to color
        return color
    }

    private fun appLabel(pkg: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    companion object {
        const val ID = "media"
        private const val PAUSED_TIMEOUT_MS = 3_000L
        private const val DEFAULT_MEDIA_ACCENT = 0xFFFF375F.toInt()
    }
}
