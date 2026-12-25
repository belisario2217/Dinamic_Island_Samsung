package com.belisario.dynamicisland.ui.setup

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.belisario.dynamicisland.data.IslandSettings
import com.belisario.dynamicisland.data.SettingsStore
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.AlertTopic
import kotlin.math.roundToInt

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by SettingsStore.settings.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }

    val runtimePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    // Se recalcula en cada vuelta a la app (refresh).
    val status = remember(refresh) {
        PermissionStatus(
            accessibility = Permissions.accessibilityEnabled(context),
            notifications = Permissions.notificationAccess(context),
            post = Permissions.postNotifications(context),
            bluetooth = Permissions.bluetooth(context),
            battery = Permissions.batteryUnrestricted(context),
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { LargeTopAppBar(title = { Text("Isla Dinámica") }, scrollBehavior = scroll) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Section("1 · Permisos") {
                    PermissionRow("Servicio de accesibilidad", "Dibuja la isla sobre la barra de estado y la pantalla de bloqueo.", status.accessibility) {
                        Permissions.openAccessibility(context)
                    }
                    PermissionRow("Acceso a notificaciones", "Llamadas, temporizadores, navegación, música y Live Updates.", status.notifications) {
                        Permissions.openNotificationAccess(context)
                    }
                    PermissionRow("Notificaciones y dispositivos cercanos", "Demo de Live Update y nombre/batería de auriculares.", status.post && status.bluetooth) {
                        runtimePermissions.launch(Permissions.runtimeToRequest())
                    }
                    PermissionRow("Batería sin restricciones", "Evita que One UI cierre la isla en segundo plano.", status.battery) {
                        Permissions.requestBatteryUnrestricted(context)
                    }
                    if (!status.accessibility || !status.notifications) {
                        Text(
                            "¿El interruptor aparece bloqueado? Abre Info de la app > ⋮ > \"Permitir ajustes restringidos\" (Android 13+ al instalar el APK fuera de Galaxy Store / Play).",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        TextButton(onClick = { Permissions.openAppDetails(context) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text("Abrir Info de la app")
                        }
                    }
                }
            }

            item {
                Section("2 · Posición y tamaño") {
                    Text(
                        "Ajusta la cápsula para que rodee la cámara frontal de tu Galaxy.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SwitchRow("Isla activada", settings.enabled) { v -> SettingsStore.update { it.copy(enabled = v) } }
                    SwitchRow("Mostrar cápsula en reposo", settings.showIdlePill) { v -> SettingsStore.update { it.copy(showIdlePill = v) } }
                    SliderRow("Distancia desde arriba", settings.offsetYDp, 0..80) { v -> SettingsStore.update { it.copy(offsetYDp = v) } }
                    SliderRow("Desplazamiento horizontal", settings.offsetXDp, -120..120) { v -> SettingsStore.update { it.copy(offsetXDp = v) } }
                    SliderRow("Ancho en reposo", settings.idleWidthDp, 40..200) { v -> SettingsStore.update { it.copy(idleWidthDp = v) } }
                    SliderRow("Alto", settings.heightDp, 24..48) { v -> SettingsStore.update { it.copy(heightDp = v) } }
                    OutlinedButton(onClick = { SettingsStore.update { IslandSettings(disabledTopics = it.disabledTopics) } }, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("Restablecer posición")
                    }
                }
            }

            item {
                Section("3 · Comportamiento") {
                    SwitchRow("Mostrar estados seguros en pantalla de bloqueo", settings.showOnLockScreen) { v -> SettingsStore.update { it.copy(showOnLockScreen = v) } }
                    SwitchRow("Ocultar en horizontal (vídeos, juegos)", settings.hideInLandscape) { v -> SettingsStore.update { it.copy(hideInLandscape = v) } }
                    SwitchRow("Vibración al interactuar", settings.haptics) { v -> SettingsStore.update { it.copy(haptics = v) } }
                    SwitchRow("Vista previa de notificaciones nuevas", settings.notificationPreviews) { v -> SettingsStore.update { it.copy(notificationPreviews = v) } }
                    SwitchRow("Ocultar la actividad de la app abierta", settings.hideForegroundApp) { v -> SettingsStore.update { it.copy(hideForegroundApp = v) } }
                    SwitchRow("API para Tasker / automatizaciones", settings.externalApi) { v -> SettingsStore.update { it.copy(externalApi = v) } }
                }
            }

            item {
                Section("Coherencia con One UI") {
                    Text(
                        "Android no permite que una app desactive las ventanas emergentes de Samsung por ti. " +
                            "Para que no aparezcan detrás de la isla: Ajustes › Notificaciones › Estilo de ventana emergente, " +
                            "y desactiva las ventanas emergentes en las apps que más avisan. Después activa aquí la vista previa " +
                            "de notificaciones para verlas en la isla.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { Permissions.openSystemNotificationSettings(context) }) { Text("Abrir ajustes") }
                        if (!settings.notificationPreviews) {
                            OutlinedButton(onClick = { SettingsStore.update { it.copy(notificationPreviews = true) } }) { Text("Usar la isla") }
                        }
                    }
                    Text(
                        "El indicador de música junto a la hora lo dibuja One UI y no se puede quitar sin root; " +
                            "Good Lock › QuickStar permite ocultar iconos de la barra de estado.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item {
                Section("4 · Actividades") {
                    ActivityKind.entries.filter { it != ActivityKind.ALERT }.forEach { kind ->
                        TopicRow(kind.label, kind.name, settings)
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    AlertTopic.entries.forEach { topic -> TopicRow(topic.label, topic.name, settings) }
                }
            }

            item {
                Section("5 · Probar") {
                    Text(
                        "Simula actividades para ver la isla. Mantén pulsado para expandir, toca para abrir, desliza para cambiar.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DemoButton("Llamada") { DemoScenarios.incomingCall() }
                        DemoButton("Música") { DemoScenarios.media() }
                        DemoButton("Temporizador") { DemoScenarios.timer() }
                        DemoButton("Navegación") { DemoScenarios.navigation() }
                        DemoButton("Pedido (en vivo)") { DemoScenarios.delivery(scope) }
                        DemoButton("Grabar pantalla") { DemoScenarios.screenRecording() }
                        DemoButton("Carga") { DemoScenarios.charging() }
                        DemoButton("Silencio") { DemoScenarios.silent() }
                        DemoButton("Auriculares") { DemoScenarios.earbuds() }
                        DemoButton("Live Update real") {
                            if (Permissions.postNotifications(context)) DemoScenarios.postRealLiveUpdate(context)
                            else runtimePermissions.launch(Permissions.runtimeToRequest())
                        }
                    }
                    Row(Modifier.padding(horizontal = 16.dp)) {
                        OutlinedButton(onClick = {
                            DemoScenarios.clear()
                            DemoScenarios.cancelRealLiveUpdate(context)
                        }) { Text("Limpiar demos") }
                    }
                }
            }
        }
    }
}

private data class PermissionStatus(
    val accessibility: Boolean,
    val notifications: Boolean,
    val post: Boolean,
    val bluetooth: Boolean,
    val battery: Boolean,
)

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun PermissionRow(title: String, description: String, granted: Boolean, onClick: () -> Unit) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (granted) Color(0xFF30D158) else MaterialTheme.colorScheme.error,
            )
        },
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { if (!granted) FilledTonalButton(onClick = onClick) { Text("Activar") } },
    )
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(title) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
    )
}

@Composable
private fun TopicRow(label: String, topic: String, settings: IslandSettings) {
    SwitchRow(label, topic !in settings.disabledTopics) { enabled ->
        SettingsStore.update { s -> s.copy(disabledTopics = if (enabled) s.disabledTopics - topic else s.disabledTopics + topic) }
    }
}

@Composable
private fun SliderRow(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text("$value dp", style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
        )
    }
}

@Composable
private fun DemoButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) { Text(label) }
}
