package com.belisario.dynamicisland.data

import com.belisario.dynamicisland.model.IslandActivity

/**
 * Ordena y filtra las actividades: primero por prioridad del tipo y después la más reciente.
 * Función pura para poder probarla sin Android.
 */
fun arrangeActivities(
    activities: Collection<IslandActivity>,
    disabledTopics: Set<String>,
    now: Long,
): List<IslandActivity> = activities
    .asSequence()
    .filter { it.topic !in disabledTopics && it.kind.name !in disabledTopics }
    .filter { it.expiresAt == null || it.expiresAt > now }
    .sortedWith(compareByDescending<IslandActivity> { it.kind.priority }.thenByDescending { it.updatedAt })
    .toList()
