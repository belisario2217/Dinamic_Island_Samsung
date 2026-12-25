package com.belisario.dynamicisland.system

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.model.ActionRole
import com.belisario.dynamicisland.model.ActivityKind
import com.belisario.dynamicisland.model.AlertTopic
import com.belisario.dynamicisland.model.Glyph
import com.belisario.dynamicisland.model.IslandAction
import com.belisario.dynamicisland.model.IslandActivity

/**
 * Convierte eventos del sistema en avisos de la isla: carga, batería baja, modo de sonido,
 * No molestar, auriculares Bluetooth, zona Wi-Fi, desbloqueo, linterna e indicadores de
 * privacidad (cámara / micrófono).
 */
class SystemEventMonitor(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val cameras = context.getSystemService(CameraManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private var keyguardState = IslandKeyguardState()
    private var running = false
    private val keyguardRetry = Runnable { refreshKeyguard(KeyguardSignal.RETRY) }
    private val torch = TorchController(context)
    private val camerasInUse = mutableSetOf<String>()
    private var lastBluetoothName: String? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) = onBroadcast(intent, isInitialStickyBroadcast)
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torch.cameraId) publishTorch(enabled)
        }
        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId == torch.cameraId) publishTorch(true, newStrengthLevel)
        }
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            camerasInUse += cameraId
            updatePrivacy()
        }
        override fun onCameraAvailable(cameraId: String) {
            camerasInUse -= cameraId
            updatePrivacy()
        }
    }

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) = updatePrivacy()
    }

    fun start() {
        running = true
        refreshKeyguard(KeyguardSignal.START)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(ACTION_BT_BATTERY_LEVEL_CHANGED)
            addAction(ACTION_WIFI_AP_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        cameras.registerTorchCallback(torchCallback, handler)
        cameras.registerAvailabilityCallback(cameraCallback, handler)
        audio.registerAudioRecordingCallback(recordingCallback, handler)
        updatePrivacy()
    }

    fun stop() {
        refreshKeyguard(KeyguardSignal.STOP)
        running = false
        handler.removeCallbacks(keyguardRetry)
        IslandRepository.keyguardLocked.value = true
        runCatching { context.unregisterReceiver(receiver) }
        cameras.unregisterTorchCallback(torchCallback)
        cameras.unregisterAvailabilityCallback(cameraCallback)
        audio.unregisterAudioRecordingCallback(recordingCallback)
        IslandRepository.removeWhere { it.id.startsWith("sys:") }
    }

    private fun onBroadcast(intent: Intent, initialSticky: Boolean) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> showCharging()
            Intent.ACTION_BATTERY_LOW -> {
                val level = batteryLevel()
                IslandRepository.showAlert(
                    AlertTopic.CHARGING, Glyph.BATTERY_LOW, "Batería baja",
                    subtitle = "Conecta el cargador", accent = RED,
                    trailingText = level?.let { "$it %" }, progress = level?.div(100f), durationMs = 4_000,
                )
            }
            Intent.ACTION_SCREEN_OFF -> refreshKeyguard(KeyguardSignal.SCREEN_OFF)
            Intent.ACTION_SCREEN_ON -> refreshKeyguard(KeyguardSignal.SCREEN_ON)
            Intent.ACTION_USER_PRESENT -> {
                handler.removeCallbacks(keyguardRetry)
                refreshKeyguard(KeyguardSignal.USER_PRESENT)
                if (keyguardState.unlockPending) {
                    // One UI puede notificar USER_PRESENT antes de terminar su animación.
                    handler.postDelayed(keyguardRetry, 300L)
                    handler.postDelayed(keyguardRetry, 950L)
                }
            }
            AudioManager.RINGER_MODE_CHANGED_ACTION -> if (!initialSticky) showRinger()
            NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> showDnd()
            BluetoothDevice.ACTION_ACL_CONNECTED -> showBluetoothConnected(intent)
            ACTION_BT_BATTERY_LEVEL_CHANGED -> showBluetoothBattery(intent)
            ACTION_WIFI_AP_STATE_CHANGED -> publishHotspot(intent.getIntExtra("wifi_state", 0) == WIFI_AP_STATE_ENABLED)
        }
    }

    /** Se llama al cambiar de ventana, sin leer el contenido de la ventana. */
    fun onWindowStateChanged() {
        refreshKeyguard(KeyguardSignal.WINDOW_CHANGED)
    }

    private fun refreshKeyguard(signal: KeyguardSignal) {
        if (!running) return
        val forceRestricted = signal == KeyguardSignal.SCREEN_OFF || signal == KeyguardSignal.STOP
        val interactive = if (forceRestricted) null else runCatching { power?.isInteractive }.getOrNull()
        val locked = if (forceRestricted) null else runCatching { keyguard?.isKeyguardLocked }.getOrNull()
        val transition = advanceKeyguardState(keyguardState, signal, interactive, locked)
        keyguardState = transition.state
        IslandRepository.keyguardLocked.value = keyguardState.restricted

        // Cancelar reintentos obsoletos al apagar, detener o confirmar el desbloqueo.
        if (!keyguardState.unlockPending) handler.removeCallbacks(keyguardRetry)
        if (transition.announceUnlock) {
            IslandRepository.showAlert(AlertTopic.UNLOCK, Glyph.UNLOCK, "Desbloqueado", accent = WHITE, durationMs = 1_200)
        }
    }

    private fun batteryIntent(): Intent? =
        ContextCompat.registerReceiver(context, null, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)

    private fun batteryLevel(): Int? = batteryIntent()?.let { i ->
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0) null else level * 100 / scale
    }

    private fun showCharging() {
        val plugged = batteryIntent()?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val level = batteryLevel()
        IslandRepository.showAlert(
            AlertTopic.CHARGING, Glyph.BOLT,
            title = "Cargando",
            subtitle = if (plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS) "Carga inalámbrica" else "Cable conectado",
            accent = GREEN, trailingText = level?.let { "$it %" }, progress = level?.div(100f), durationMs = 3_000,
        )
    }

    private fun showRinger() {
        when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> IslandRepository.showAlert(AlertTopic.RINGER, Glyph.BELL_OFF, "Silencio", accent = ORANGE)
            AudioManager.RINGER_MODE_VIBRATE -> IslandRepository.showAlert(AlertTopic.RINGER, Glyph.VIBRATE, "Vibración", accent = ORANGE)
            else -> IslandRepository.showAlert(AlertTopic.RINGER, Glyph.BELL, "Sonido", accent = WHITE)
        }
    }

    private fun showDnd() {
        val on = notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        IslandRepository.showAlert(
            AlertTopic.DND, Glyph.DND,
            title = if (on) "No molestar" else "No molestar desactivado",
            accent = if (on) PURPLE else WHITE,
            trailingText = if (on) "Activado" else null,
        )
    }

    private fun hasBluetoothPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun showBluetoothConnected(intent: Intent) {
        val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        var name = "Accesorio"
        var glyph = Glyph.BLUETOOTH
        if (device != null && hasBluetoothPermission()) {
            try {
                name = device.alias ?: device.name ?: name
                if (device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO) glyph = Glyph.HEADPHONES
            } catch (_: SecurityException) {
            }
        }
        lastBluetoothName = name
        IslandRepository.showAlert(AlertTopic.BLUETOOTH, glyph, name, subtitle = "Conectado", accent = BLUE, durationMs = 3_500)
    }

    private fun showBluetoothBattery(intent: Intent) {
        val level = intent.getIntExtra(EXTRA_BT_BATTERY_LEVEL, -1)
        if (level < 0) return
        val current = IslandRepository.get("alert:${AlertTopic.BLUETOOTH.name}") ?: return
        // Solo se completa el aviso de conexión reciente; no se muestran cambios de batería sueltos.
        IslandRepository.upsert(current.copy(trailingText = "$level %", progress = level / 100f, title = lastBluetoothName ?: current.title))
    }

    private fun publishHotspot(enabled: Boolean) {
        if (!enabled) {
            IslandRepository.remove(ID_HOTSPOT)
            return
        }
        IslandRepository.upsert(
            IslandActivity(
                id = ID_HOTSPOT, kind = ActivityKind.HOTSPOT, title = "Zona Wi-Fi", subtitle = "Compartiendo conexión",
                glyph = Glyph.HOTSPOT, accent = BLUE,
            )
        )
    }

    private fun publishTorch(enabled: Boolean, level: Int = torch.currentLevel()) {
        if (!enabled) {
            IslandRepository.remove(ID_TORCH)
            return
        }
        val actions = buildList {
            if (torch.supportsStrength) {
                add(IslandAction("down", "Menos", Glyph.REMOVE) { torch.setLevel(torch.currentLevel() - 1) })
                add(IslandAction("up", "Más", Glyph.ADD) { torch.setLevel(torch.currentLevel() + 1) })
            }
            add(IslandAction("off", "Apagar", Glyph.FLASHLIGHT, ActionRole.DESTRUCTIVE) { torch.setEnabled(false) })
        }
        IslandRepository.upsert(
            IslandActivity(
                id = ID_TORCH, kind = ActivityKind.TORCH, title = "Linterna",
                subtitle = if (torch.supportsStrength) "Intensidad $level de ${torch.maxLevel}" else "Encendida",
                glyph = Glyph.FLASHLIGHT, accent = YELLOW,
                progress = if (torch.supportsStrength) level.toFloat() / torch.maxLevel else null,
                actions = actions,
                updatedAt = IslandRepository.get(ID_TORCH)?.updatedAt ?: System.currentTimeMillis(),
            )
        )
    }

    private fun updatePrivacy() {
        val mic = runCatching { audio.activeRecordingConfigurations.isNotEmpty() }.getOrDefault(false)
        IslandRepository.privacy.value = IslandRepository.privacy.value.copy(cameraInUse = camerasInUse.isNotEmpty(), micInUse = mic)
    }

    companion object {
        private const val ID_TORCH = "sys:torch"
        private const val ID_HOTSPOT = "sys:hotspot"
        // Difusiones del sistema no públicas en el SDK pero emitidas por Android / One UI.
        private const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BT_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val ACTION_WIFI_AP_STATE_CHANGED = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        private const val WIFI_AP_STATE_ENABLED = 13

        private const val GREEN = 0xFF30D158.toInt()
        private const val RED = 0xFFFF453A.toInt()
        private const val ORANGE = 0xFFFF9F0A.toInt()
        private const val PURPLE = 0xFF5E5CE6.toInt()
        private const val BLUE = 0xFF0A84FF.toInt()
        private const val YELLOW = 0xFFFFD60A.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
    }
}
