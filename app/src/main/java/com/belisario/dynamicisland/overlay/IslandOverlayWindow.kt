package com.belisario.dynamicisland.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.ui.island.IslandRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Ventana superpuesta de accesibilidad: queda por encima de la barra de estado, se dibuja en la
 * zona del recorte de la cámara y también aparece en la pantalla de bloqueo.
 * Es WRAP_CONTENT, así que fuera de la isla los toques llegan a la app de debajo.
 */
class IslandOverlayWindow(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val owner = OverlayLifecycleOwner()
    private var view: ComposeView? = null
    private var scope: CoroutineScope? = null

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
        title = "IslaDinamica"
    }

    fun show() {
        if (view != null) return
        owner.create()
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent { IslandRoot() }
        }
        applyOffsets()
        windowManager.addView(composeView, params)
        view = composeView
        owner.resume()

        scope = MainScope().also { s ->
            s.launch {
                SettingsStore.settings
                    .map { it.offsetXDp to it.offsetYDp }
                    .distinctUntilChanged()
                    .collect {
                        applyOffsets()
                        view?.let { v -> windowManager.updateViewLayout(v, params) }
                    }
            }
        }
    }

    fun hide() {
        scope?.cancel()
        scope = null
        view?.let { runCatching { windowManager.removeViewImmediate(it) } }
        if (view != null) owner.destroy()
        view = null
    }

    private fun applyOffsets() {
        val density = context.resources.displayMetrics.density
        val s = SettingsStore.settings.value
        params.x = (s.offsetXDp * density).toInt()
        params.y = (s.offsetYDp * density).toInt()
    }
}
