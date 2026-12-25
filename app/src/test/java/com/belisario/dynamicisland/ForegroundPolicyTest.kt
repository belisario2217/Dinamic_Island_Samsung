package com.belisario.dynamicisland

import com.belisario.dynamicisland.data.hideForegroundApp
import com.belisario.dynamicisland.data.isTrackableForeground
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundPolicyTest {
    private val music = IslandActivity(id = "media", kind = ActivityKind.MEDIA, sourcePackage = "com.apple.android.music")
    private val timer = IslandActivity(id = "n:t", kind = ActivityKind.TIMER, sourcePackage = "com.sec.android.app.clockpackage")
    private val alert = IslandActivity(id = "alert:X", kind = ActivityKind.ALERT, sourcePackage = "com.apple.android.music")

    @Test
    fun activityOfOpenAppIsHiddenButOthersAndAlertsStay() {
        val result = hideForegroundApp(listOf(music, timer, alert), "com.apple.android.music")
        assertEquals(listOf("n:t", "alert:X"), result.map { it.id })
    }

    @Test
    fun nothingHiddenWithoutForegroundApp() {
        assertEquals(3, hideForegroundApp(listOf(music, timer, alert), null).size)
    }

    @Test
    fun systemWindowsKeyboardsAndOwnAppDoNotCountAsForeground() {
        assertFalse(isTrackableForeground("com.android.systemui", "own"))
        assertFalse(isTrackableForeground("com.samsung.android.honeyboard", "own"))
        assertFalse(isTrackableForeground("own", "own"))
        assertFalse(isTrackableForeground(null, "own"))
        assertTrue(isTrackableForeground("com.sec.android.app.launcher", "own"))
    }
}
