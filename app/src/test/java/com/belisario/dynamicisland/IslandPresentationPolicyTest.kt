package com.belisario.dynamicisland

import com.belisario.dynamicisland.data.activitiesForPresentation
import com.belisario.dynamicisland.data.presentationIdentity
import com.belisario.dynamicisland.data.reconcileActivityFocus
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandPresentationPolicyTest {
    private fun act(id: String, kind: ActivityKind, at: Long = 0, autoExpand: Boolean = false) =
        IslandActivity(id = id, kind = kind, updatedAt = at, autoExpand = autoExpand)

    @Test
    fun lockScreenExcludesPrivateSourcesEvenIfOngoing() {
        val list = listOf(
            act("n:call", ActivityKind.INCOMING_CALL).copy(title = "Contacto privado"),
            act("n:timer", ActivityKind.TIMER),
            act("media", ActivityKind.MEDIA),
            act("n:live", ActivityKind.LIVE_UPDATE),
            act("alert:notif", ActivityKind.ALERT).copy(topic = "NOTIFICATION"),
            act("alert:BLUETOOTH", ActivityKind.ALERT).copy(topic = "BLUETOOTH"),
            act("ext:charging", ActivityKind.ALERT).copy(topic = "CHARGING"),
            act("demo:torch", ActivityKind.TORCH),
        )
        assertTrue(activitiesForPresentation(list, locked = true).isEmpty())
        assertSame(list, activitiesForPresentation(list, locked = false))
    }

    @Test
    fun onlySafeSystemStatesRemainAndCannotInvokeActions() {
        val torch = act("sys:torch", ActivityKind.TORCH, autoExpand = true).copy(
            title = "Linterna",
            actions = listOf(IslandAction("off", "Apagar") { error("No debe invocarse") }),
            appLabel = "Ejemplo",
        )
        val charging = act("alert:CHARGING", ActivityKind.ALERT).copy(topic = "CHARGING", title = "Cargando")
        val spoofed = charging.copy(sourcePackage = "com.example.private")
        val displayed = activitiesForPresentation(listOf(torch, charging, spoofed), locked = true)
        assertEquals(listOf("sys:torch", "alert:CHARGING"), displayed.map { it.id })
        assertEquals("Linterna", displayed.first().title)
        for (activity in displayed) {
            assertTrue(activity.actions.isEmpty())
            assertNull(activity.contentIntent)
            assertNull(activity.appLabel)
            assertNull(activity.image)
            assertNull(activity.badge)
            assertFalse(activity.autoExpand)
        }
    }

    @Test
    fun timestampAndContentUpdatesPreserveManualSelectionAndExpansion() {
        val first = act("media", ActivityKind.MEDIA, 10)
        val second = act("sys:torch", ActivityKind.TORCH, 5)
        val before = listOf(first, second).map { it.presentationIdentity() }
        val after = listOf(first.copy(updatedAt = 20, title = "Nueva pista"), second).map { it.presentationIdentity() }
        assertEquals(before, after)
        val result = reconcileActivityFocus(before, after, selectedId = second.id, expandedId = second.id)
        assertEquals(second.id, result.selectedId)
        assertEquals(second.id, result.expandedId)
        assertFalse(result.autoExpanded)
    }

    @Test
    fun recencyReorderingOfExistingActivitiesDoesNotStealFocus() {
        val a = act("n:a", ActivityKind.TIMER).presentationIdentity()
        val b = act("n:b", ActivityKind.TIMER).presentationIdentity()
        val result = reconcileActivityFocus(listOf(a, b), listOf(b, a), a.id, a.id)
        assertEquals(a.id, result.selectedId)
        assertEquals(a.id, result.expandedId)
    }

    @Test
    fun newIncomingCallPreemptsButFollowingMetadataUpdateDoesNotReopenIt() {
        val media = act("media", ActivityKind.MEDIA).presentationIdentity()
        val call = act("n:call", ActivityKind.INCOMING_CALL, autoExpand = true).presentationIdentity()
        val current = listOf(call, media)
        val result = reconcileActivityFocus(listOf(media), current, media.id, media.id)
        assertNull(result.selectedId)
        assertEquals(call.id, result.expandedId)
        assertTrue(result.autoExpanded)
        val update = reconcileActivityFocus(current, current, media.id, null)
        assertEquals(media.id, update.selectedId)
        assertNull(update.expandedId)
        assertFalse(update.autoExpanded)
    }

    @Test
    fun removedSelectionIsClearedAndCannotReappearStale() {
        val a = act("media", ActivityKind.MEDIA).presentationIdentity()
        val b = act("sys:torch", ActivityKind.TORCH).presentationIdentity()
        val result = reconcileActivityFocus(listOf(a, b), listOf(a), b.id, b.id)
        assertNull(result.selectedId)
        assertNull(result.expandedId)
        val empty = reconcileActivityFocus(listOf(a), emptyList(), a.id, a.id)
        assertNull(empty.selectedId)
        assertNull(empty.expandedId)
    }

    @Test
    fun newlyHigherPriorityActivityWithoutAutoExpandTakesFocus() {
        val a = act("media", ActivityKind.MEDIA).presentationIdentity()
        val b = act("n:timer", ActivityKind.TIMER).presentationIdentity()
        val result = reconcileActivityFocus(listOf(a), listOf(b, a), a.id, a.id)
        assertNull(result.selectedId)
        assertNull(result.expandedId)
        assertFalse(result.autoExpanded)
    }
}
