package com.belisario.dynamicisland

import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.notifications.NotificationClassifier
import com.belisario.dynamicisland.notifications.NotificationClassifier.classify
import com.belisario.dynamicisland.notifications.NotificationSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationClassifierTest {
    private fun snap(pkg: String = "com.example", block: NotificationSnapshot.() -> NotificationSnapshot = { this }) =
        NotificationSnapshot(packageName = pkg).block()

    @Test
    fun incomingCallStyleIsIncomingCall() {
        val s = snap { copy(template = NotificationClassifier.TEMPLATE_CALL, callType = 1, hasFullScreenIntent = true) }
        assertEquals(ActivityKind.INCOMING_CALL, classify(s))
    }

    @Test
    fun ongoingSamsungCallWithoutCallTypeIsOngoing() {
        val s = snap("com.samsung.android.incallui") { copy(isOngoing = true, showChronometer = true) }
        assertEquals(ActivityKind.ONGOING_CALL, classify(s))
    }

    @Test
    fun mediaStyleIsIgnoredBecauseMediaSessionHandlesIt() {
        val s = snap { copy(template = NotificationClassifier.TEMPLATE_MEDIA, isOngoing = true) }
        assertNull(classify(s))
    }

    @Test
    fun samsungClockCountdownIsTimer() {
        val s = snap("com.sec.android.app.clockpackage") { copy(isOngoing = true, showChronometer = true, chronometerCountDown = true) }
        assertEquals(ActivityKind.TIMER, classify(s))
    }

    @Test
    fun samsungClockCountUpIsStopwatch() {
        val s = snap("com.sec.android.app.clockpackage") { copy(isOngoing = true, showChronometer = true) }
        assertEquals(ActivityKind.STOPWATCH, classify(s))
    }

    @Test
    fun navigationCategoryIsNavigation() {
        assertEquals(ActivityKind.NAVIGATION, classify(snap { copy(category = "navigation") }))
        assertEquals(ActivityKind.NAVIGATION, classify(snap("com.google.android.apps.maps") { copy(isOngoing = true) }))
    }

    @Test
    fun promotedOngoingIsLiveUpdate() {
        assertEquals(ActivityKind.LIVE_UPDATE, classify(snap { copy(isOngoing = true, isPromotedOngoing = true) }))
        assertEquals(ActivityKind.LIVE_UPDATE, classify(snap { copy(template = NotificationClassifier.TEMPLATE_PROGRESS) }))
    }

    @Test
    fun ongoingWithProgressIsProgress() {
        assertEquals(ActivityKind.PROGRESS, classify(snap { copy(isOngoing = true, progress = 3, progressMax = 10) }))
    }

    @Test
    fun recordersAreRecognised() {
        assertEquals(ActivityKind.SCREEN_RECORDING, classify(snap("com.samsung.android.app.screenrecorder") { copy(isOngoing = true) }))
        assertEquals(ActivityKind.VOICE_RECORDING, classify(snap("com.sec.android.app.voicenotes") { copy(isOngoing = true) }))
    }

    @Test
    fun plainMessageIsNotAnActivityButCanBePreviewed() {
        val s = snap { copy(title = "Hola", text = "¿Qué tal?", importance = 4, category = "msg") }
        assertNull(classify(s))
        assertTrue(NotificationClassifier.isPreviewable(s))
    }

    @Test
    fun groupSummaryAndSilentAreNeverPreviewed() {
        assertFalse(NotificationClassifier.isPreviewable(snap { copy(title = "x", importance = 4, isGroupSummary = true) }))
        assertFalse(NotificationClassifier.isPreviewable(snap { copy(title = "x", importance = 2) }))
    }
}
