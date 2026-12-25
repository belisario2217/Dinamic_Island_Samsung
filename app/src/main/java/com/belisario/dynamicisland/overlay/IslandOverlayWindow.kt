package com.belisario.dynamicisland.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.belisario.dynamicisland.ui.island.IslandRoot
import com.belisario.dynamicisland.ui.island.LocalTouchRegionSink
import com.belisario.dynamicisland.ui.island.TouchRegionSink
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * Superposición de accesibilidad en DOS ventanas, para que expandir la isla no parpadee:
 *
 * - **Dibujo**: tamaño fijo (ancho de pantalla × alto máximo de la isla) y sin toques. Como
 *   nunca cambia de tamaño, las animaciones de Compose no obligan a WindowManager a
 *   redimensionar y recentrar la ventana en cada fotograma (eso causaba el temblor).
 * - **Toque**: invisible, ajustada a la zona que ocupa la isla. Reenvía los toques a la
 *   ventana de dibujo. Fuera de la isla los toques llegan a la app de debajo.
 *
 * Ambas quedan sobre la barra de estado, en el recorte de la cámara y en la pantalla de bloqueo.
 */
class IslandOverlayWindow(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val owner = OverlayLifecycleOwner()
    private var drawView: ComposeView? = null
    private var touchView: View? = null
    private val regions = mutableMapOf<String, Rect>()
    private var layoutScheduled = false

    private val drawParams = baseParams(
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
    ).apply {
        width = WindowManager.LayoutParams.MATCH_PARENT
        title = "IslaDinamica"
    }

    private val touchParams = baseParams(0).apply {
        width = 1
        height = 1
        flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        title = "IslaDinamicaToque"
    }

    private val sink = TouchRegionSink { key, bounds ->
        val changed = if (bounds == null || bounds.isEmpty) regions.remove(key) != null else regions.put(key, bounds) != bounds
        if (changed) scheduleTouchLayout()
    }

    fun show() {
        if (drawView != null) return
        owner.create()
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                CompositionLocalProvider(LocalTouchRegionSink provides sink) { IslandRoot() }
            }
        }
        val metrics = context.resources.displayMetrics
        drawParams.height = min((MAX_ISLAND_HEIGHT_DP * metrics.density).toInt(), (metrics.heightPixels * 0.6f).toInt())
        windowManager.addView(composeView, drawParams)
        drawView = composeView

        val touch = TouchForwardingView(context) { drawView }
        windowManager.addView(touch, touchParams)
        touchView = touch
        owner.resume()
    }

    fun hide() {
        touchView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        touchView = null
        drawView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        if (drawView != null) owner.destroy()
        drawView = null
        regions.clear()
    }

    /** Agrupa los cambios de un fotograma en una sola actualización de la ventana de toque. */
    private fun scheduleTouchLayout() {
        val view = drawView ?: return
        if (layoutScheduled) return
        layoutScheduled = true
        view.postOnAnimation {
            layoutScheduled = false
            updateTouchWindow()
        }
    }

    private fun updateTouchWindow() {
        val touch = touchView ?: return
        val union = regions.values.reduceOrNull { a, b ->
            Rect(min(a.left, b.left), min(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
        }
        if (union == null) {
            touchParams.flags = touchParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            touchParams.width = 1
            touchParams.height = 1
        } else {
            touchParams.flags = touchParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            touchParams.x = floor(union.left).toInt()
            touchParams.y = floor(union.top).toInt()
            touchParams.width = (ceil(union.right) - floor(union.left)).toInt().coerceAtLeast(1)
            touchParams.height = (ceil(union.bottom) - floor(union.top)).toInt().coerceAtLeast(1)
        }
        runCatching { windowManager.updateViewLayout(touch, touchParams) }
    }

    private fun baseParams(extraFlags: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            extraFlags,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
        x = 0
        y = 0
    }

    /**
     * Ventana invisible que traslada cada toque a las coordenadas de la ventana de dibujo.
     * El desplazamiento se fija al tocar (ACTION_DOWN) y se mantiene durante todo el gesto,
     * aunque la ventana de toque se recoloque mientras la isla se anima.
     */
    @SuppressLint("ViewConstructor")
    private class TouchForwardingView(context: Context, private val target: () -> View?) : View(context) {
        private var dx = 0f
        private var dy = 0f
        private val own = IntArray(2)
        private val other = IntArray(2)

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val view = target() ?: return false
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                getLocationOnScreen(own)
                view.getLocationOnScreen(other)
                dx = (own[0] - other[0]).toFloat()
                dy = (own[1] - other[1]).toFloat()
            }
            val copy = MotionEvent.obtain(event)
            copy.offsetLocation(dx, dy)
            view.dispatchTouchEvent(copy)
            copy.recycle()
            return true
        }
    }

    private companion object {
        /** Alto suficiente para la vista expandida más grande más el desplazamiento máximo. */
        const val MAX_ISLAND_HEIGHT_DP = 400
    }
}
