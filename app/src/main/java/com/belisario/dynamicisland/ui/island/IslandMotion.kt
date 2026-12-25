package com.belisario.dynamicisland.ui.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Movimiento de la isla, inspirado en las curvas de muelle de iOS: respuesta de ~0,3 s con
 * un rebote apenas perceptible. Forma, tamaño y contenido usan el mismo muelle para que
 * todo se mueva como una sola pieza.
 */
object IslandMotion {
    private const val DAMPING = 0.8f
    private const val STIFFNESS = 520f

    val size: FiniteAnimationSpec<IntSize> =
        spring(dampingRatio = DAMPING, stiffness = STIFFNESS, visibilityThreshold = IntSize.VisibilityThreshold)

    val dp: FiniteAnimationSpec<Dp> =
        spring(dampingRatio = DAMPING, stiffness = STIFFNESS, visibilityThreshold = Dp.VisibilityThreshold)

    val float: FiniteAnimationSpec<Float> = spring(dampingRatio = DAMPING, stiffness = STIFFNESS)

    /** "Trago" al recibir una app que pasa a segundo plano: rebote marcado y breve. */
    val arrive: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.45f, stiffness = 260f)

    /** El contenido que llega casi no rebota: solo la forma lo hace. */
    val contentScale: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 700f)
}

/**
 * Cápsula que se transforma: el radio depende del tamaño actual (mitad del alto, hasta
 * [maxRadius]). Mientras la isla es baja es una píldora perfecta y, al crecer, se convierte
 * sin saltos en un rectángulo redondeado, como en iOS.
 */
class MorphingIslandShape(private val maxRadius: Dp = 40.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = minOf(size.height / 2f, with(density) { maxRadius.toPx() })
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
    }

    override fun equals(other: Any?) = other is MorphingIslandShape && other.maxRadius == maxRadius
    override fun hashCode() = maxRadius.hashCode()
}
