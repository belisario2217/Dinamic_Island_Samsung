package com.belisario.dynamicisland

import com.belisario.dynamicisland.data.arrangeActivities
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandActivity
import org.junit.Assert.assertEquals
import org.junit.Test

class ArrangeActivitiesTest {
    private fun act(id: String, kind: ActivityKind, updatedAt: Long = 0, expiresAt: Long? = null, topic: String = kind.name) =
        IslandActivity(id = id, kind = kind, topic = topic, updatedAt = updatedAt, expiresAt = expiresAt)

    @Test
    fun sortsByPriorityThenRecency() {
        val list = listOf(
            act("media", ActivityKind.MEDIA, updatedAt = 10),
            act("call", ActivityKind.INCOMING_CALL),
            act("timerOld", ActivityKind.TIMER, updatedAt = 1),
            act("timerNew", ActivityKind.TIMER, updatedAt = 5),
        )
        assertEquals(listOf("call", "timerNew", "timerOld", "media"), arrangeActivities(list, emptySet(), 0).map { it.id })
    }

    @Test
    fun filtersDisabledAndExpired() {
        val list = listOf(
            act("media", ActivityKind.MEDIA),
            act("charging", ActivityKind.ALERT, topic = "CHARGING"),
            act("expired", ActivityKind.TIMER, expiresAt = 100),
            act("alive", ActivityKind.TIMER, expiresAt = 300),
        )
        val result = arrangeActivities(list, setOf("MEDIA", "CHARGING"), now = 200).map { it.id }
        assertEquals(listOf("alive"), result)
    }
}
