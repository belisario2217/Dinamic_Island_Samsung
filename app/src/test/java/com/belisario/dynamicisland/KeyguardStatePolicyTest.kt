package com.belisario.dynamicisland

import com.belisario.dynamicisland.system.IslandKeyguardState
import com.belisario.dynamicisland.system.KeyguardSignal
import com.belisario.dynamicisland.system.advanceKeyguardState
import com.belisario.dynamicisland.system.isIslandRestricted
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyguardStatePolicyTest {
    @Test
    fun userPresentWhileKeyguardStillLockedDoesNotExposeContent() {
        val result = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, true, true)
        assertTrue(result.state.restricted)
        assertTrue(result.state.unlockPending)
        assertFalse(result.announceUnlock)
    }

    @Test
    fun delayedRetryConfirmsUnlockAndAnnouncesOnlyOnce() {
        val pending = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, true, true)
        val firstRetry = advanceKeyguardState(pending.state, KeyguardSignal.RETRY, true, true)
        assertTrue(firstRetry.state.restricted)
        val unlocked = advanceKeyguardState(firstRetry.state, KeyguardSignal.RETRY, true, false)
        assertFalse(unlocked.state.restricted)
        assertFalse(unlocked.state.unlockPending)
        assertTrue(unlocked.announceUnlock)
        val duplicate = advanceKeyguardState(unlocked.state, KeyguardSignal.RETRY, true, false)
        assertFalse(duplicate.announceUnlock)
    }

    @Test
    fun accessibilityWindowChangeRecoversWithoutScreenCycle() {
        val pending = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, true, true)
        val result = advanceKeyguardState(pending.state, KeyguardSignal.WINDOW_CHANGED, true, false)
        assertFalse(result.state.restricted)
        assertTrue(result.announceUnlock)
        assertFalse(result.state.unlockPending)
    }

    @Test
    fun screenOffInvalidatesPendingUnlockAndRejectsLateRetry() {
        val pending = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, true, true)
        val off = advanceKeyguardState(pending.state, KeyguardSignal.SCREEN_OFF, null, null)
        assertTrue(off.state.restricted)
        assertFalse(off.state.unlockPending)
        val late = advanceKeyguardState(off.state, KeyguardSignal.RETRY, true, false)
        assertTrue(late.state.restricted)
        assertFalse(late.announceUnlock)
        val onLocked = advanceKeyguardState(late.state, KeyguardSignal.SCREEN_ON, true, true)
        assertTrue(onLocked.state.restricted)
        val unlocked = advanceKeyguardState(onLocked.state, KeyguardSignal.USER_PRESENT, true, false)
        assertFalse(unlocked.state.restricted)
        assertTrue(unlocked.announceUnlock)
    }

    @Test
    fun unknownOrNoninteractiveStateFailsClosed() {
        assertTrue(isIslandRestricted(false, null, false))
        assertTrue(isIslandRestricted(false, true, null))
        assertTrue(isIslandRestricted(false, false, false))
        assertTrue(isIslandRestricted(false, true, true))
        assertTrue(isIslandRestricted(true, true, false))
        assertFalse(isIslandRestricted(false, true, false))
        val pending = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, null, null)
        assertTrue(pending.state.restricted)
        assertTrue(pending.state.unlockPending)
        assertFalse(pending.announceUnlock)
    }

    @Test
    fun stopAndStartupDoNotRetainOldUnlockNotification() {
        val pending = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.USER_PRESENT, true, true)
        val stopped = advanceKeyguardState(pending.state, KeyguardSignal.STOP, null, null)
        assertTrue(stopped.state.restricted)
        assertFalse(stopped.state.unlockPending)
        val restarted = advanceKeyguardState(stopped.state, KeyguardSignal.START, true, false)
        assertFalse(restarted.state.restricted)
        assertFalse(restarted.announceUnlock)
    }

    @Test
    fun laterWindowChangeCanRestoreRestrictionIfDeviceRelocks() {
        val unlocked = advanceKeyguardState(IslandKeyguardState(), KeyguardSignal.START, true, false)
        val relocked = advanceKeyguardState(unlocked.state, KeyguardSignal.WINDOW_CHANGED, true, true)
        assertTrue(relocked.state.restricted)
        assertFalse(relocked.announceUnlock)
    }
}
