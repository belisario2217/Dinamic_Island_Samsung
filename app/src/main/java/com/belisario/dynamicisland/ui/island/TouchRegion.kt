package com.belisario.dynamicisland.ui.island

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** Recibe las zonas de la isla que deben aceptar toques (en píxeles de la ventana). */
fun interface TouchRegionSink {
    fun update(key: String, bounds: Rect?)
}

val LocalTouchRegionSink = staticCompositionLocalOf<TouchRegionSink?> { null }

/** Declara este elemento como zona táctil; se retira sola al salir de la composición. */
@Composable
fun Modifier.touchRegion(key: String): Modifier {
    val sink = LocalTouchRegionSink.current ?: return this
    DisposableEffect(key, sink) {
        onDispose { sink.update(key, null) }
    }
    return this.onGloballyPositioned { sink.update(key, it.boundsInWindow()) }
}
