package com.belisario.dynamicisland.external

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.Glyph

/**
 * API mínima para automatizaciones (Tasker, MacroDroid…), equivalente a "Atajos" de iOS.
 *
 *   am broadcast -a com.belisario.dynamicisland.action.SHOW \
 *     --es title "Hola" --es text "Desde Tasker" --el duration_ms 4000 --es glyph CHECK
 *
 * Solo funciona si el usuario la activa en Ajustes > Avanzado.
 */
class ExternalCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SettingsStore.init(context)
        if (!SettingsStore.settings.value.externalApi) return
        val tag = "ext:" + (intent.getStringExtra("tag") ?: "default").take(32)
        when (intent.action) {
            ACTION_SHOW -> {
                val title = intent.getStringExtra("title")?.take(60) ?: return
                IslandRepository.showAlert(
                    topic = AlertTopic.EXTERNAL,
                    glyph = intent.getStringExtra("glyph")?.let { runCatching { Glyph.valueOf(it) }.getOrNull() } ?: Glyph.INFO,
                    title = title,
                    subtitle = intent.getStringExtra("text")?.take(120).orEmpty(),
                    durationMs = intent.getLongExtra("duration_ms", 3_000).coerceIn(500, 60_000),
                    tag = tag,
                )
            }
            ACTION_DISMISS -> IslandRepository.remove("alert:$tag")
        }
    }

    companion object {
        const val ACTION_SHOW = "com.belisario.dynamicisland.action.SHOW"
        const val ACTION_DISMISS = "com.belisario.dynamicisland.action.DISMISS"
    }
}
