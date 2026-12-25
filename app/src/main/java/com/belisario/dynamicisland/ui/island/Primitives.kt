package com.belisario.dynamicisland.ui.island

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.model.MediaInfo
import kotlinx.coroutines.delay

val IslandGrey = Color(0xFF8E8E93)

val IslandActivity.accentColor: Color get() = Color(accent)

/** Hora actual que se refresca cada [intervalMs] (para cronómetros y progreso). */
@Composable
fun rememberNow(intervalMs: Long = 1_000): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(intervalMs - now % intervalMs)
        }
    }
    return now
}

fun MediaInfo.positionAt(elapsedRealtime: Long = SystemClock.elapsedRealtime()): Long {
    val pos = if (isPlaying) positionMs + ((elapsedRealtime - positionUpdateElapsed) * speed).toLong() else positionMs
    return if (durationMs > 0) pos.coerceIn(0, durationMs) else pos.coerceAtLeast(0)
}

/** Imagen principal: carátula/foto, icono de la app teñido o glifo. */
@Composable
fun LeadingVisual(activity: IslandActivity, size: Dp, modifier: Modifier = Modifier) {
    val isPerson = activity.kind == ActivityKind.INCOMING_CALL || activity.kind == ActivityKind.ONGOING_CALL
    val shape = if (isPerson) CircleShape else RoundedCornerShape(size * 0.28f)
    when {
        activity.image != null -> Image(
            bitmap = activity.image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(shape),
        )
        activity.badge != null && activity.kind != ActivityKind.ALERT -> Box(
            modifier.size(size).clip(shape).background(activity.accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = activity.badge.asImageBitmap(),
                contentDescription = null,
                colorFilter = ColorFilter.tint(activity.accentColor),
                modifier = Modifier.size(size * 0.62f),
            )
        }
        else -> Icon(
            imageVector = activity.glyph.vector(),
            contentDescription = null,
            tint = activity.accentColor,
            modifier = modifier.size(size),
        )
    }
}

/** Ondas de audio animadas (vista compacta de multimedia). */
@Composable
fun Waveform(color: Color, playing: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wave")
    val bars = List(4) { i ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(380 + i * 110, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar$i",
        )
    }
    Canvas(modifier.size(22.dp, 16.dp)) {
        val unit = size.width / 7f
        bars.forEachIndexed { i, anim ->
            val h = size.height * if (playing) anim.value else 0.25f
            drawRoundRect(
                color = color,
                topLeft = Offset(i * unit * 2f, (size.height - h) / 2f),
                size = Size(unit, h),
                cornerRadius = CornerRadius(unit / 2f),
            )
        }
    }
}

@Composable
fun ProgressRing(progress: Float, color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier.size(size)) {
        val stroke = 3.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(color.copy(alpha = 0.25f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).clip(CircleShape).background(color))
    }
}

/** Punto parpadeante de "grabando". */
@Composable
fun PulsingDot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(1f, 0.25f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Box(modifier.size(size).alpha(alpha).clip(CircleShape).background(color))
}
