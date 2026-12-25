package com.belisario.dynamicisland.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belisario.dynamicisland.model.ActionRole
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.util.TimeFormat

private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)

/**
 * Vista expandida: información adicional y controles. La franja superior (a la altura de la
 * cámara) solo lleva etiquetas cortas a los lados para no quedar tapada por el recorte.
 */
@Composable
fun ExpandedContent(activity: IslandActivity, width: Dp, topBand: Dp, onAction: (IslandAction) -> Unit) {
    val accent = activity.accentColor
    Column(Modifier.width(width).padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
        Row(Modifier.fillMaxWidth().height(topBand), verticalAlignment = Alignment.CenterVertically) {
            Text(
                activity.appLabel ?: activity.kind.label,
                color = IslandGrey, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(56.dp)) // hueco de la cámara
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { TopTrailing(activity) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            LeadingVisual(activity, size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    activity.title.ifBlank { activity.kind.label },
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (activity.subtitle.isNotBlank()) {
                    Text(activity.subtitle, color = IslandGrey, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            BigTrailing(activity)
        }

        Body(activity)

        val actions = activity.actions
        if (actions.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            when (activity.kind) {
                ActivityKind.MEDIA -> Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions.forEach { action ->
                        val primary = action.id == "play" || action.id == "pause"
                        Box(
                            Modifier.size(if (primary) 52.dp else 44.dp).clip(CircleShape)
                                .clickable { onAction(action) },
                            contentAlignment = Alignment.Center,
                        ) {
                            action.glyph?.let { Icon(it.vector(), action.label, tint = Color.White, modifier = Modifier.size(if (primary) 38.dp else 30.dp)) }
                        }
                    }
                }

                ActivityKind.INCOMING_CALL, ActivityKind.ONGOING_CALL -> Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (actions.size == 1) Arrangement.Center else Arrangement.SpaceBetween,
                ) {
                    actions.forEach { action -> CallButton(action) { onAction(action) } }
                }

                else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    actions.take(3).forEach { action -> PillButton(action, Modifier.weight(1f)) { onAction(action) } }
                }
            }
        }
    }
}

@Composable
private fun TopTrailing(activity: IslandActivity) {
    when {
        activity.kind == ActivityKind.MEDIA -> Waveform(activity.accentColor, activity.media?.isPlaying == true)
        activity.trailingText != null -> Text(activity.trailingText, color = activity.accentColor, fontSize = 12.sp, maxLines = 1)
        else -> Unit
    }
}

@Composable
private fun BigTrailing(activity: IslandActivity) {
    val chrono = activity.chronometer ?: return
    if (activity.kind == ActivityKind.INCOMING_CALL) return
    Spacer(Modifier.width(10.dp))
    Text(
        TimeFormat.chronometer(chrono, rememberNow()),
        color = activity.accentColor, fontSize = 30.sp, fontWeight = FontWeight.Medium, maxLines = 1,
    )
}

@Composable
private fun Body(activity: IslandActivity) {
    val media = activity.media
    if (activity.kind == ActivityKind.MEDIA && media != null && media.durationMs > 0) {
        rememberNow(500)
        val position = media.positionAt()
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(TimeFormat.duration(position), color = IslandGrey, fontSize = 11.sp)
            ProgressBar(position.toFloat() / media.durationMs, Color.White, Modifier.weight(1f).padding(horizontal = 10.dp))
            Text("-" + TimeFormat.duration(media.durationMs - position), color = IslandGrey, fontSize = 11.sp)
        }
        return
    }
    val progress = activity.progress ?: return
    Spacer(Modifier.height(14.dp))
    ProgressBar(progress, activity.accentColor)
}

@Composable
private fun CallButton(action: IslandAction, onClick: () -> Unit) {
    val color = when (action.role) {
        ActionRole.POSITIVE -> Green
        ActionRole.DESTRUCTIVE -> Red
        ActionRole.NEUTRAL -> Color.White.copy(alpha = 0.2f)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(58.dp).clip(CircleShape).background(color).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            action.glyph?.let { Icon(it.vector(), action.label, tint = Color.White, modifier = Modifier.size(28.dp)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(action.label, color = IslandGrey, fontSize = 11.sp)
    }
}

@Composable
private fun PillButton(action: IslandAction, modifier: Modifier, onClick: () -> Unit) {
    val bg = when (action.role) {
        ActionRole.POSITIVE -> Green
        ActionRole.DESTRUCTIVE -> Red.copy(alpha = 0.85f)
        ActionRole.NEUTRAL -> Color.White.copy(alpha = 0.16f)
    }
    Row(
        modifier.height(42.dp).clip(CircleShape).background(bg).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        action.glyph?.let {
            Icon(it.vector(), null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(action.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
