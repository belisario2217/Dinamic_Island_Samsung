package com.belisario.dynamicisland.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class IslandSettings(
    val enabled: Boolean = true,
    /** Posición y tamaño: se calibran para que la cápsula rodee la cámara perforada del Galaxy. */
    val offsetXDp: Int = 0,
    val offsetYDp: Int = 8,
    val idleWidthDp: Int = 96,
    val heightDp: Int = 34,
    val showIdlePill: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideInLandscape: Boolean = true,
    val haptics: Boolean = true,
    val notificationPreviews: Boolean = false,
    val externalApi: Boolean = false,
    /** Nombres de [com.belisario.dynamicisland.model.ActivityKind] o de AlertTopic desactivados. */
    val disabledTopics: Set<String> = emptySet(),
)

object SettingsStore {
    private const val FILE = "island_settings"
    private var prefs: SharedPreferences? = null
    private val state = MutableStateFlow(IslandSettings())
    val settings: StateFlow<IslandSettings> = state

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        val d = IslandSettings()
        state.value = IslandSettings(
            enabled = p.getBoolean("enabled", d.enabled),
            offsetXDp = p.getInt("offsetX", d.offsetXDp),
            offsetYDp = p.getInt("offsetY", d.offsetYDp),
            idleWidthDp = p.getInt("idleWidth", d.idleWidthDp),
            heightDp = p.getInt("height", d.heightDp),
            showIdlePill = p.getBoolean("idlePill", d.showIdlePill),
            showOnLockScreen = p.getBoolean("lockScreen", d.showOnLockScreen),
            hideInLandscape = p.getBoolean("hideLandscape", d.hideInLandscape),
            haptics = p.getBoolean("haptics", d.haptics),
            notificationPreviews = p.getBoolean("previews", d.notificationPreviews),
            externalApi = p.getBoolean("externalApi", d.externalApi),
            disabledTopics = p.getStringSet("disabled", d.disabledTopics)?.toSet() ?: emptySet(),
        )
    }

    fun update(transform: (IslandSettings) -> IslandSettings) {
        val s = transform(state.value)
        state.value = s
        prefs?.edit {
            putBoolean("enabled", s.enabled)
            putInt("offsetX", s.offsetXDp)
            putInt("offsetY", s.offsetYDp)
            putInt("idleWidth", s.idleWidthDp)
            putInt("height", s.heightDp)
            putBoolean("idlePill", s.showIdlePill)
            putBoolean("lockScreen", s.showOnLockScreen)
            putBoolean("hideLandscape", s.hideInLandscape)
            putBoolean("haptics", s.haptics)
            putBoolean("previews", s.notificationPreviews)
            putBoolean("externalApi", s.externalApi)
            putStringSet("disabled", s.disabledTopics)
        }
    }
}
