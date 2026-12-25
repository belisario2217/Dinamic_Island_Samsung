package com.belisario.dynamicisland.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import androidx.core.os.BundleCompat
import com.belisario.dynamicisland.model.ActionRole
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.Chronometer
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.util.sendFromIsland

object NotificationMapper {
    /** Notification.FLAG_PROMOTED_ONGOING (API 36); literal para compilar sin depender de la constante. */
    private const val FLAG_PROMOTED_ONGOING = 0x00040000
    /** Notification.EXTRA_CALL_TYPE; la clave existe desde Android 12 aunque el SDK la marque como API 34. */
    private const val EXTRA_CALL_TYPE = "android.callType"

    private val POSITIVE_WORDS = listOf("contestar", "responder", "aceptar", "answer", "accept")
    private val DESTRUCTIVE_WORDS = listOf("rechazar", "colgar", "finalizar", "terminar", "decline", "reject", "end", "hang")

    fun snapshot(sbn: StatusBarNotification, ranking: Ranking?): NotificationSnapshot {
        val n = sbn.notification
        val e = n.extras
        return NotificationSnapshot(
            packageName = sbn.packageName,
            category = n.category,
            template = e.getString(Notification.EXTRA_TEMPLATE),
            isOngoing = sbn.isOngoing || (n.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0,
            isPromotedOngoing = (n.flags and FLAG_PROMOTED_ONGOING) != 0,
            hasFullScreenIntent = n.fullScreenIntent != null,
            isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
            callType = e.getInt(EXTRA_CALL_TYPE, 0),
            showChronometer = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),
            chronometerCountDown = e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
            progress = e.getInt(Notification.EXTRA_PROGRESS),
            progressMax = e.getInt(Notification.EXTRA_PROGRESS_MAX),
            progressIndeterminate = e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE),
            importance = ranking?.importance ?: -1000,
            title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = (e.getCharSequence(Notification.EXTRA_TEXT) ?: e.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString(),
        )
    }

    fun toActivity(context: Context, sbn: StatusBarNotification, s: NotificationSnapshot, kind: ActivityKind): IslandActivity {
        val n = sbn.notification
        val e = n.extras
        val person: Person? = BundleCompat.getParcelable(e, Notification.EXTRA_CALL_PERSON, Person::class.java)

        val title = person?.name?.toString() ?: s.title.orEmpty()
        val image = (person?.icon ?: n.getLargeIcon())?.toBitmap(context, 128)
        val badge = n.smallIcon?.toBitmap(context, 64)
        val accent = if (n.color != Notification.COLOR_DEFAULT && n.color != 0) n.color else defaultAccent(kind)
        val chronometer = if (s.showChronometer || kind == ActivityKind.ONGOING_CALL) {
            Chronometer(baseMillis = n.`when`, countDown = s.chronometerCountDown)
        } else null
        val progress = if (s.progressMax > 0) (s.progress.toFloat() / s.progressMax).coerceIn(0f, 1f) else null

        return IslandActivity(
            id = idFor(sbn),
            kind = kind,
            sourcePackage = sbn.packageName,
            appLabel = appLabel(context, sbn.packageName),
            title = title,
            subtitle = when (kind) {
                ActivityKind.INCOMING_CALL -> s.text ?: "Llamada entrante"
                else -> s.text.orEmpty()
            },
            trailingText = when (kind) {
                ActivityKind.NAVIGATION -> s.title
                ActivityKind.PROGRESS, ActivityKind.LIVE_UPDATE -> progress?.let { "${(it * 100).toInt()} %" }
                else -> null
            },
            image = image,
            badge = badge,
            glyph = defaultGlyph(kind),
            accent = accent,
            progress = progress,
            chronometer = chronometer,
            actions = actionsFor(context, n, kind),
            contentIntent = if (kind == ActivityKind.INCOMING_CALL) n.fullScreenIntent ?: n.contentIntent else n.contentIntent,
            autoExpand = kind == ActivityKind.INCOMING_CALL,
            updatedAt = sbn.postTime,
        )
    }

    fun idFor(sbn: StatusBarNotification) = "n:${sbn.key}"

    private fun actionsFor(context: Context, n: Notification, kind: ActivityKind): List<IslandAction> {
        val e = n.extras
        if ((kind == ActivityKind.INCOMING_CALL || kind == ActivityKind.ONGOING_CALL)) {
            val answer = BundleCompat.getParcelable(e, Notification.EXTRA_ANSWER_INTENT, PendingIntent::class.java)
            val decline = BundleCompat.getParcelable(e, Notification.EXTRA_DECLINE_INTENT, PendingIntent::class.java)
            val hangUp = BundleCompat.getParcelable(e, Notification.EXTRA_HANG_UP_INTENT, PendingIntent::class.java)
            val fromStyle = buildList {
                decline?.let { add(IslandAction("decline", "Rechazar", Glyph.CALL_END, ActionRole.DESTRUCTIVE) { it.sendFromIsland(context) }) }
                hangUp?.let { add(IslandAction("hangup", "Colgar", Glyph.CALL_END, ActionRole.DESTRUCTIVE) { it.sendFromIsland(context) }) }
                answer?.let { add(IslandAction("answer", "Contestar", Glyph.PHONE, ActionRole.POSITIVE) { it.sendFromIsland(context) }) }
            }
            if (fromStyle.isNotEmpty()) return fromStyle
        }
        return n.actions.orEmpty()
            .filter { it.remoteInputs.isNullOrEmpty() && it.actionIntent != null }
            .take(3)
            .mapIndexed { index, action ->
                val label = action.title?.toString().orEmpty()
                val lower = label.lowercase()
                val role = when {
                    POSITIVE_WORDS.any { it in lower } -> ActionRole.POSITIVE
                    DESTRUCTIVE_WORDS.any { it in lower } -> ActionRole.DESTRUCTIVE
                    else -> ActionRole.NEUTRAL
                }
                val glyph = when (role) {
                    ActionRole.POSITIVE -> if (kind.isCall()) Glyph.PHONE else Glyph.CHECK
                    ActionRole.DESTRUCTIVE -> if (kind.isCall()) Glyph.CALL_END else Glyph.CLOSE
                    ActionRole.NEUTRAL -> null
                }
                IslandAction("a$index", label, glyph, role) { action.actionIntent.sendFromIsland(context) }
            }
    }

    private fun ActivityKind.isCall() = this == ActivityKind.INCOMING_CALL || this == ActivityKind.ONGOING_CALL

    fun defaultGlyph(kind: ActivityKind): Glyph = when (kind) {
        ActivityKind.INCOMING_CALL, ActivityKind.ONGOING_CALL -> Glyph.PHONE
        ActivityKind.SCREEN_RECORDING -> Glyph.SCREEN_RECORD
        ActivityKind.VOICE_RECORDING -> Glyph.MIC
        ActivityKind.NAVIGATION -> Glyph.NAVIGATION
        ActivityKind.TIMER -> Glyph.TIMER
        ActivityKind.STOPWATCH -> Glyph.STOPWATCH
        ActivityKind.MEDIA -> Glyph.MUSIC
        ActivityKind.LIVE_UPDATE -> Glyph.DELIVERY
        ActivityKind.PROGRESS -> Glyph.DOWNLOAD
        ActivityKind.TORCH -> Glyph.FLASHLIGHT
        ActivityKind.CAST -> Glyph.CAST
        ActivityKind.HOTSPOT -> Glyph.HOTSPOT
        ActivityKind.ALERT -> Glyph.NOTIFICATION
    }

    fun defaultAccent(kind: ActivityKind): Int = when (kind) {
        ActivityKind.INCOMING_CALL, ActivityKind.ONGOING_CALL -> 0xFF30D158
        ActivityKind.SCREEN_RECORDING, ActivityKind.VOICE_RECORDING -> 0xFFFF453A
        ActivityKind.NAVIGATION, ActivityKind.HOTSPOT, ActivityKind.CAST -> 0xFF0A84FF
        ActivityKind.TIMER, ActivityKind.STOPWATCH -> 0xFFFF9F0A
        ActivityKind.MEDIA -> 0xFFFF375F
        ActivityKind.TORCH -> 0xFFFFD60A
        else -> IslandActivity.DEFAULT_ACCENT.toLong() and 0xFFFFFFFF
    }.toInt()

    private val labelCache = mutableMapOf<String, String>()

    private fun appLabel(context: Context, pkg: String): String = labelCache.getOrPut(pkg) {
        runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }

    private fun Icon.toBitmap(context: Context, sizePx: Int): Bitmap? =
        runCatching { loadDrawable(context)?.toBitmap(sizePx, sizePx) }.getOrNull()
}
