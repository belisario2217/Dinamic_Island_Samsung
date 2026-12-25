package com.belisario.dynamicisland.ui.island

import android.content.res.Configuration
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.data.IslandSettings
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.data.ActivityIdentity
import com.belisario.dynamicisland.data.activitiesForPresentation
import com.belisario.dynamicisland.data.hideForegroundApp
import com.belisario.dynamicisland.data.presentationIdentity
import com.belisario.dynamicisland.data.reconcileActivityFocus
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.IslandActivity
import com.belisario.dynamicisland.model.PrivacyState
import com.belisario.dynamicisland.util.sendFromIsland
import com.belisario.dynamicisland.util.canInvokeIslandAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

private sealed interface IslandMode {
    val key: String

    data object Idle : IslandMode {
        override val key = "idle"
    }

    data class Compact(val activity: IslandActivity) : IslandMode {
        override val key get() = "c:${activity.id}"
    }

    data class Expanded(val activity: IslandActivity) : IslandMode {
        override val key get() = "e:${activity.id}"
    }
}

private const val AUTO_COLLAPSE_MS = 8_000L

/** Punto de entrada de la superposición. */
@Composable
fun IslandRoot() {
    val settings by SettingsStore.settings.collectAsState()
    val activities by IslandRepository.visible.collectAsState()
    val privacy by IslandRepository.privacy.collectAsState()
    val locked by IslandRepository.keyguardLocked.collectAsState()
    val foreground by IslandRepository.foregroundPackage.collectAsState()
    val orientation = LocalConfiguration.current.orientation

    if (!settings.enabled) return
    if (settings.hideInLandscape && orientation == Configuration.ORIENTATION_LANDSCAPE) return
    if (locked && !settings.showOnLockScreen) return

    val presented = remember(activities, locked, foreground, settings.hideForegroundApp) {
        val safe = activitiesForPresentation(activities, locked)
        if (settings.hideForegroundApp && !locked) hideForegroundApp(safe, foreground) else safe
    }
    // La ventana de dibujo tiene tamaño fijo; la posición calibrada se aplica aquí dentro,
    // así mover o redimensionar la isla nunca obliga a recolocar la ventana.
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = settings.offsetYDp.dp)
            .offset(x = settings.offsetXDp.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // No animar contenido de una sesión desbloqueada hacia la pantalla bloqueada:
        // descarta también el estado expandido y el contenido saliente de AnimatedContent.
        key(locked) {
            DynamicIsland(presented, privacy, settings, allowActions = !locked)
        }
    }
}

@Composable
fun DynamicIsland(
    activities: List<IslandActivity>,
    privacy: PrivacyState,
    settings: IslandSettings,
    allowActions: Boolean = true,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    var expandedId by remember { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var lastInteraction by remember { mutableLongStateOf(0L) }
    var lastSecondary by remember { mutableStateOf<IslandActivity?>(null) }
    var previousIdentities by remember { mutableStateOf(emptyList<ActivityIdentity>()) }

    fun haptic() {
        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    // Las actualizaciones de recencia, texto y progreso no reinician una elección.
    // El foco se calcula en la misma composición: si se esperara al LaunchedEffect, la isla
    // pintaría un fotograma en modo compacto antes de expandirse y la animación se cortaría
    // a medias (parpadeo). El efecto solo confirma el resultado en el estado.
    val identities = activities.map { it.presentationIdentity() }
    val focus = reconcileActivityFocus(previousIdentities, identities, selectedId, expandedId)
    LaunchedEffect(identities) {
        val next = reconcileActivityFocus(previousIdentities, identities, selectedId, expandedId)
        previousIdentities = identities
        selectedId = next.selectedId
        expandedId = next.expandedId
        if (next.autoExpanded) {
            lastInteraction = System.currentTimeMillis()
            // Solo una llamada entrante merece vibrar; una actualización de otra app no.
            if (activities.firstOrNull { it.id == next.expandedId }?.kind == ActivityKind.INCOMING_CALL) haptic()
        }
    }

    val top = activities.firstOrNull()
    val primary = activities.firstOrNull { it.id == focus.selectedId } ?: top
    val secondary = activities.firstOrNull { it.id != primary?.id }
    if (secondary != null) lastSecondary = secondary
    val expanded = activities.firstOrNull { it.id == focus.expandedId }
    // Contracción automática tras unos segundos sin tocar (salvo llamada entrante).
    LaunchedEffect(expandedId, lastInteraction, expanded?.kind) {
        val id = expandedId ?: return@LaunchedEffect
        if (activities.firstOrNull { it.id == id }?.kind == ActivityKind.INCOMING_CALL) return@LaunchedEffect
        delay(AUTO_COLLAPSE_MS)
        expandedId = null
    }

    val mode: IslandMode = when {
        expanded != null -> IslandMode.Expanded(expanded)
        primary != null -> IslandMode.Compact(primary)
        else -> IslandMode.Idle
    }
    if (mode is IslandMode.Idle && !settings.showIdlePill && !privacy.any) return

    val height = settings.heightDp.dp
    val idleWidth = settings.idleWidthDp.dp
    val expandedWidth = (screenWidth - 20.dp).coerceAtMost(440.dp)

    val currentMode by rememberUpdatedState(mode)
    val currentActivities by rememberUpdatedState(activities)

    val onTap: () -> Unit = {
        lastInteraction = System.currentTimeMillis()
        if (allowActions && canInvokeIslandAction(context)) {
            when (val m = currentMode) {
                is IslandMode.Compact -> {
                    if (m.activity.kind == ActivityKind.ALERT && m.activity.contentIntent == null) {
                        IslandRepository.remove(m.activity.id)
                    } else {
                        m.activity.contentIntent?.sendFromIsland(context)
                    }
                }
                is IslandMode.Expanded -> {
                    m.activity.contentIntent?.sendFromIsland(context)
                    expandedId = null
                }
                IslandMode.Idle -> Unit
            }
        }
    }
    val onLongPress: () -> Unit = {
        lastInteraction = System.currentTimeMillis()
        when (val m = currentMode) {
            is IslandMode.Compact -> {
                expandedId = m.activity.id
                haptic()
            }
            is IslandMode.Expanded -> expandedId = null
            IslandMode.Idle -> Unit
        }
    }
    val onSwipe: (Float) -> Unit = { dx ->
        lastInteraction = System.currentTimeMillis()
        when (val m = currentMode) {
            is IslandMode.Expanded -> expandedId = null
            is IslandMode.Compact -> {
                val list = currentActivities
                if (list.size > 1) {
                    val index = list.indexOfFirst { it.id == m.activity.id }.coerceAtLeast(0)
                    val step = if (dx < 0) 1 else -1
                    selectedId = list[(index + step + list.size) % list.size].id
                    haptic()
                }
            }
            IslandMode.Idle -> Unit
        }
    }

    val islandShape = remember { MorphingIslandShape() }

    // Al salir de una app con actividad (música, reloj, navegación…), la isla la "recibe":
    // se hincha un instante y rebota hasta su tamaño compacto, como al cerrar apps en iOS.
    val bulge = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        IslandRepository.arrivals.collectLatest { id ->
            selectedId = id
            expandedId = null
            bulge.snapTo(1f)
            bulge.animateTo(0f, IslandMotion.arrive)
        }
    }

    // Lo que se añade a la derecha (burbuja, punto de privacidad) se compensa a la izquierda
    // para que la isla principal siga centrada sobre la cámara.
    val showBubble = mode is IslandMode.Compact && secondary != null
    val showDot = privacy.any && mode !is IslandMode.Expanded
    val rightExtra by animateDpAsState(
        targetValue = (if (showBubble) height + 6.dp else 0.dp) + (if (showDot) 13.dp else 0.dp),
        animationSpec = IslandMotion.dp,
        label = "balance",
    )

    Row(verticalAlignment = Alignment.Top) {
        Spacer(Modifier.width(rightExtra))
        AnimatedContent(
            targetState = mode,
            contentKey = { it.key },
            // Crece desde el centro (la cámara), no desde la izquierda.
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                // Como en iOS: la forma se transforma con un muelle; lo que sale desaparece al
                // instante y lo nuevo aparece enseguida con un ligero crecimiento.
                (fadeIn(tween(durationMillis = 160, delayMillis = 50)) +
                    scaleIn(IslandMotion.contentScale, initialScale = 0.96f)) togetherWith
                    fadeOut(tween(durationMillis = 70)) using
                    SizeTransform(clip = true) { _, _ -> IslandMotion.size }
            },
            modifier = Modifier
                .graphicsLayer {
                    val b = bulge.value
                    scaleX = 1f + 0.08f * b
                    scaleY = 1f + 0.3f * b
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .touchRegion("island")
                .clip(islandShape)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
                }
                .pointerInput(Unit) {
                    var total = 0f
                    val threshold = 40.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (abs(total) > threshold) onSwipe(total) },
                        onHorizontalDrag = { change, delta ->
                            change.consume()
                            total += delta
                        },
                    )
                },
            label = "island",
        ) { m ->
            when (m) {
                IslandMode.Idle -> Box(Modifier.width(idleWidth).height(height))
                is IslandMode.Compact -> CompactContent(m.activity, height, idleWidth)
                is IslandMode.Expanded -> ExpandedContent(m.activity, expandedWidth, topBand = height + 4.dp) { action ->
                    lastInteraction = System.currentTimeMillis()
                    haptic()
                    if (allowActions && canInvokeIslandAction(context)) action.onInvoke()
                }
            }
        }

        // Segunda actividad como burbuja separada (estado "mínimo / múltiple").
        AnimatedVisibility(
            visible = showBubble,
            // La burbuja "se desprende" de la isla, como la vista múltiple de iOS.
            enter = expandHorizontally(IslandMotion.size, expandFrom = Alignment.Start) +
                scaleIn(IslandMotion.contentScale, initialScale = 0.6f) + fadeIn(tween(150)),
            exit = shrinkHorizontally(IslandMotion.size, shrinkTowards = Alignment.Start) +
                scaleOut(tween(120), targetScale = 0.6f) + fadeOut(tween(90)),
        ) {
            val bubble = secondary ?: lastSecondary
            Row {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .touchRegion("bubble")
                        .clip(CircleShape)
                        .background(Color.Black)
                        .pointerInput(bubble?.id) {
                            detectTapGestures(
                                onTap = { selectedId = bubble?.id; haptic() },
                                onLongPress = { expandedId = bubble?.id; haptic() },
                            )
                        },
                ) {
                    bubble?.let { MinimalContent(it, height) }
                }
            }
        }

        // Indicadores de privacidad: verde = cámara, naranja = micrófono.
        if (showDot) {
            Box(Modifier.height(height), contentAlignment = Alignment.Center) {
                Row {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.size(7.dp).clip(CircleShape)
                            .background(if (privacy.cameraInUse) Color(0xFF30D158) else Color(0xFFFF9F0A)),
                    )
                }
            }
        }
    }
}
