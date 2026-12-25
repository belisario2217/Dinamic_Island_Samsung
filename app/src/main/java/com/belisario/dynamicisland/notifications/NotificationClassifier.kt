package com.belisario.dynamicisland.notifications

import com.belisario.dynamicisland.model.ActivityKind

object NotificationClassifier {
    const val TEMPLATE_CALL = "android.app.Notification\$CallStyle"
    const val TEMPLATE_MEDIA = "android.app.Notification\$MediaStyle"
    const val TEMPLATE_DECORATED_MEDIA = "android.app.Notification\$DecoratedMediaCustomViewStyle"
    const val TEMPLATE_PROGRESS = "android.app.Notification\$ProgressStyle"

    private const val CATEGORY_CALL = "call"
    private const val CATEGORY_NAVIGATION = "navigation"
    private const val CATEGORY_STOPWATCH = "stopwatch"
    private const val CATEGORY_PROGRESS = "progress"
    private val CATEGORIES_WITHOUT_PREVIEW = setOf("service", "sys", "status", "transport", "progress")

    private const val CALL_TYPE_INCOMING = 1
    private const val CALL_TYPE_ONGOING = 2
    private const val CALL_TYPE_SCREENING = 3
    private const val IMPORTANCE_DEFAULT = 3

    /** Devuelve el tipo de actividad persistente o null si la notificación no debe vivir en la isla. */
    fun classify(s: NotificationSnapshot): ActivityKind? {
        if (s.isGroupSummary) return null
        // La música se toma de MediaSession (más rica y con controles), no de la notificación.
        if (s.template == TEMPLATE_MEDIA || s.template == TEMPLATE_DECORATED_MEDIA) return null

        val isCall = s.template == TEMPLATE_CALL ||
            (s.category == CATEGORY_CALL && (s.isOngoing || s.hasFullScreenIntent)) ||
            (s.packageName in KnownApps.DIALERS && s.isOngoing)
        if (isCall) {
            return when (s.callType) {
                CALL_TYPE_INCOMING, CALL_TYPE_SCREENING -> ActivityKind.INCOMING_CALL
                CALL_TYPE_ONGOING -> ActivityKind.ONGOING_CALL
                else -> if (s.hasFullScreenIntent && !s.showChronometer) ActivityKind.INCOMING_CALL else ActivityKind.ONGOING_CALL
            }
        }

        if (s.isOngoing && s.packageName in KnownApps.SCREEN_RECORDERS) return ActivityKind.SCREEN_RECORDING
        if (s.isOngoing && s.packageName in KnownApps.VOICE_RECORDERS) return ActivityKind.VOICE_RECORDING
        if (s.category == CATEGORY_NAVIGATION || (s.isOngoing && s.packageName in KnownApps.NAVIGATION)) {
            return ActivityKind.NAVIGATION
        }
        if (s.category == CATEGORY_STOPWATCH) return ActivityKind.STOPWATCH
        if (s.isOngoing && s.packageName in KnownApps.CLOCKS && s.showChronometer) {
            return if (s.chronometerCountDown) ActivityKind.TIMER else ActivityKind.STOPWATCH
        }
        if (s.isOngoing && s.showChronometer && s.chronometerCountDown) return ActivityKind.TIMER
        if (s.isOngoing && s.packageName in KnownApps.CAST) return ActivityKind.CAST
        // Android 16 "Live Updates": el equivalente directo a las Live Activities de iOS.
        if (s.isPromotedOngoing || s.template == TEMPLATE_PROGRESS) return ActivityKind.LIVE_UPDATE
        if (s.isOngoing && (s.progressMax > 0 || (s.progressIndeterminate && s.category == CATEGORY_PROGRESS))) {
            return ActivityKind.PROGRESS
        }
        return null
    }

    /** Notificación normal que merece un aviso breve en la isla (si el usuario lo activa). */
    fun isPreviewable(s: NotificationSnapshot): Boolean =
        !s.isOngoing &&
            !s.isGroupSummary &&
            s.importance >= IMPORTANCE_DEFAULT &&
            !s.title.isNullOrBlank() &&
            s.category !in CATEGORIES_WITHOUT_PREVIEW
}
