package com.belisario.dynamicisland.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.data.isTrackableForeground
import com.belisario.dynamicisland.system.SystemEventMonitor

/**
 * Servicio anfitrión. Se usa accesibilidad (y no SYSTEM_ALERT_WINDOW) porque es la única vía
 * sin root para dibujar encima de la barra de estado y de la pantalla de bloqueo de One UI.
 */
class IslandAccessibilityService : AccessibilityService() {
    private var overlay: IslandOverlayWindow? = null
    private var monitor: SystemEventMonitor? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        SettingsStore.init(this)
        monitor = SystemEventMonitor(this).also { it.start() }
        overlay = IslandOverlayWindow(this).also { it.show() }
        IslandRepository.overlayRunning.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            monitor?.onWindowStateChanged()
            // Solo se usa el nombre del paquete; nunca se lee el contenido de la ventana.
            val pkg = event.packageName?.toString()
            if (isTrackableForeground(pkg, packageName)) IslandRepository.onForegroundChanged(pkg!!)
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    private fun teardown() {
        monitor?.stop()
        monitor = null
        overlay?.hide()
        overlay = null
        IslandRepository.overlayRunning.value = false
    }
}
