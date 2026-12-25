package com.belisario.dynamicisland.ui.island

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.util.TimeFormat

/**
 * Vista compacta: información esencial a ambos lados del recorte de la cámara.
 * El centro queda libre para no tapar texto con la cámara perforada.
 */
@Composable
fun CompactContent(activity: IslandActivity, height: Dp, idleWidth: Dp) {
    val isAlert = activity.kind == ActivityKind.ALERT
    // Compacta: la cápsula más un hueco del alto de la isla a cada lado (proporción de iPhone).
    val width = if (isAlert) idleWidth + 140.dp else idleWidth + height * 2 + 16.dp
    Row(
        modifier = Modifier
            .animateContentSize(IslandMotion.size)
            .width(width)
            .height(height)
            .padding(horizontal = height * 0.16f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeadingVisual(activity, size = height - 8.dp)
        if (isAlert) {
            Spacer(Modifier.width(8.dp))
            Text(
                activity.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 104.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        CompactTrailing(activity, height)
    }
}

@Composable
private fun CompactTrailing(activity: IslandActivity, height: Dp) {
    val accent = activity.accentColor
    val textStyleSize = 13.sp
    Box(Modifier.widthIn(max = 72.dp), contentAlignment = Alignment.CenterEnd) {
        when {
            activity.kind == ActivityKind.MEDIA ->
                Waveform(accent, playing = activity.media?.isPlaying == true)

            activity.kind == ActivityKind.INCOMING_CALL ->
                Icon(Glyph.PHONE.vector(), null, tint = accent, modifier = Modifier.size(height - 14.dp))

            activity.chronometer != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (activity.kind == ActivityKind.SCREEN_RECORDING || activity.kind == ActivityKind.VOICE_RECORDING) {
                    PulsingDot(accent)
                }
                Text(
                    TimeFormat.chronometer(activity.chronometer, rememberNow()),
                    color = accent, fontSize = textStyleSize, fontWeight = FontWeight.SemiBold, maxLines = 1,
                )
            }

            activity.trailingText != null && activity.progress == null -> Text(
                activity.trailingText, color = accent, fontSize = textStyleSize,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )

            activity.progress != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (activity.kind == ActivityKind.ALERT && activity.trailingText != null) {
                    Text(activity.trailingText, color = accent, fontSize = textStyleSize, fontWeight = FontWeight.SemiBold)
                }
                ProgressRing(activity.progress, accent, size = height - 16.dp)
            }

            activity.kind == ActivityKind.SCREEN_RECORDING || activity.kind == ActivityKind.VOICE_RECORDING ->
                PulsingDot(accent, size = 10.dp)

            else -> Unit
        }
    }
}

/** Burbuja mínima para la segunda actividad cuando hay varias a la vez. */
@Composable
fun MinimalContent(activity: IslandActivity, height: Dp) {
    Box(Modifier.size(height), contentAlignment = Alignment.Center) {
        when {
            activity.progress != null && activity.kind != ActivityKind.MEDIA ->
                ProgressRing(activity.progress, activity.accentColor, size = height - 12.dp)
            else -> LeadingVisual(activity, size = height - 12.dp)
        }
    }
}
