package com.belisario.dynamicisland.notifications

/** Lo que importa de una notificación para clasificarla, sin tipos de Android (testeable). */
data class NotificationSnapshot(
    val packageName: String,
    val category: String? = null,
    val template: String? = null,
    val isOngoing: Boolean = false,
    val isPromotedOngoing: Boolean = false,
    val hasFullScreenIntent: Boolean = false,
    val isGroupSummary: Boolean = false,
    /** Notification.EXTRA_CALL_TYPE: 1 entrante, 2 en curso, 3 filtrado. 0 = desconocido. */
    val callType: Int = 0,
    val showChronometer: Boolean = false,
    val chronometerCountDown: Boolean = false,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val progressIndeterminate: Boolean = false,
    /** NotificationManager.IMPORTANCE_*; -1000 si se desconoce. */
    val importance: Int = -1000,
    val title: String? = null,
    val text: String? = null,
)
