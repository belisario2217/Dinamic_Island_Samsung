package com.belisario.dynamicisland.data

import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.IslandActivity

/**
 * No podemos conocer con fiabilidad todas las reglas privadas de visibilidad de One UI.
 * Por ello, en el bloqueo solo mostramos estados generados por nuestros propios monitores
 * del sistema: nunca notificaciones, contenido multimedia, accesorios con nombre ni demos.
 */
fun activitiesForPresentation(activities: List<IslandActivity>, locked: Boolean): List<IslandActivity> {
    if (!locked) return activities
    return activities.filter { activity ->
        activity.sourcePackage == null && when (activity.kind) {
            ActivityKind.ALERT -> activity.topic in safeAlertTopics && activity.id == "alert:${activity.topic}"
            ActivityKind.TORCH -> activity.id == "sys:torch"
            ActivityKind.HOTSPOT -> activity.id == "sys:hotspot"
            else -> false
        }
    }.map { activity ->
        // La presentación bloqueada es solo informativa, sin imágenes ni acciones externas.
        activity.copy(
            appLabel = null,
            image = null,
            badge = null,
            actions = emptyList(),
            contentIntent = null,
            autoExpand = false,
        )
    }
}

private val safeAlertTopics = setOf(
    AlertTopic.CHARGING.name,
    AlertTopic.RINGER.name,
    AlertTopic.DND.name,
)

/** Identidad semántica, sin marcas de tiempo ni cambios de texto/progreso. */
data class ActivityIdentity(val id: String, val kind: ActivityKind, val autoExpand: Boolean)

fun IslandActivity.presentationIdentity() = ActivityIdentity(id, kind, autoExpand)

data class FocusUpdate(
    val selectedId: String?,
    val expandedId: String?,
    val autoExpanded: Boolean = false,
)

/**
 * Conserva la elección manual mientras la actividad exista. Solo una nueva actividad
 * prioritaria (o un cambio real de prioridad) puede reemplazarla. Una actualización
 * de texto, progreso o recencia no se interpreta como una actividad nueva.
 */
fun reconcileActivityFocus(
    previous: List<ActivityIdentity>,
    current: List<ActivityIdentity>,
    selectedId: String?,
    expandedId: String?,
): FocusUpdate {
    val selected = current.firstOrNull { it.id == selectedId }
    val expanded = current.firstOrNull { it.id == expandedId }
    val top = current.firstOrNull() ?: return FocusUpdate(null, null)
    val previousTop = previous.firstOrNull { it.id == top.id }
    val newlyImportant = previousTop == null ||
        top.kind.priority > previousTop.kind.priority ||
        (top.autoExpand && !previousTop.autoExpand)

    if (newlyImportant && top.autoExpand) {
        return FocusUpdate(null, top.id, autoExpanded = true)
    }
    return FocusUpdate(
        selectedId = selected?.takeUnless { newlyImportant && top.kind.priority > it.kind.priority }?.id,
        expandedId = expanded?.takeUnless { newlyImportant && top.kind.priority > it.kind.priority }?.id,
    )
}
