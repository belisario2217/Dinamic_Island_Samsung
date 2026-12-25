package com.belisario.dynamicisland.notifications

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.media.MediaSessionTracker
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.Glyph

/**
 * Escucha todas las notificaciones del sistema (llamadas, temporizadores, navegación, Live
 * Updates…) y las traduce a actividades de la isla. También es la "llave" que Android exige
 * para leer las sesiones multimedia activas.
 */
class IslandNotificationListener : NotificationListenerService() {
    private var media: MediaSessionTracker? = null
    private val previewedKeys = mutableSetOf<String>()

    override fun onListenerConnected() {
        SettingsStore.init(this)
        IslandRepository.listenerConnected.value = true
        activeNotifications?.forEach { handle(it, initial = true) }
        media = MediaSessionTracker(this, ComponentName(this, IslandNotificationListener::class.java)).also { it.start() }
    }

    override fun onListenerDisconnected() {
        IslandRepository.listenerConnected.value = false
        media?.stop()
        media = null
        IslandRepository.removeWhere { it.id.startsWith("n:") }
        requestRebind(ComponentName(this, IslandNotificationListener::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap?) {
        handle(sbn, initial = false, rankingMap = rankingMap)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        IslandRepository.remove(NotificationMapper.idFor(sbn))
        previewedKeys.remove(sbn.key)
    }

    private fun handle(sbn: StatusBarNotification, initial: Boolean, rankingMap: RankingMap? = null) {
        val ranking = (rankingMap ?: currentRanking)?.let { map ->
            Ranking().takeIf { map.getRanking(sbn.key, it) }
        }
        val snapshot = NotificationMapper.snapshot(sbn, ranking)
        val kind = NotificationClassifier.classify(snapshot)
        val id = NotificationMapper.idFor(sbn)
        if (kind != null) {
            IslandRepository.upsert(NotificationMapper.toActivity(this, sbn, snapshot, kind))
            return
        }
        IslandRepository.remove(id)

        val wantsPreview = !initial &&
            SettingsStore.settings.value.notificationPreviews &&
            sbn.packageName != packageName &&
            NotificationClassifier.isPreviewable(snapshot) &&
            previewedKeys.add(sbn.key)
        if (wantsPreview) {
            val label = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
            }.getOrDefault("")
            IslandRepository.showAlert(
                topic = AlertTopic.NOTIFICATION,
                glyph = Glyph.NOTIFICATION,
                title = snapshot.title.orEmpty(),
                subtitle = listOfNotNull(label.takeIf { it.isNotBlank() }, snapshot.text).joinToString(" · "),
                durationMs = 4_000,
                tag = "notif",
                autoExpand = true,
                contentIntent = sbn.notification.contentIntent,
            )
        }
    }
}
