package com.belisario.dynamicisland.ui.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.belisario.dynamicisland.model.Glyph

fun Glyph.vector(): ImageVector = when (this) {
    Glyph.APP -> Icons.Rounded.Apps
    Glyph.PHONE -> Icons.Rounded.Call
    Glyph.CALL_END -> Icons.Rounded.CallEnd
    Glyph.MUSIC -> Icons.Rounded.MusicNote
    Glyph.TIMER -> Icons.Rounded.Timer
    Glyph.STOPWATCH -> Icons.Rounded.AvTimer
    Glyph.NAVIGATION -> Icons.Rounded.Navigation
    Glyph.MIC -> Icons.Rounded.Mic
    Glyph.SCREEN_RECORD -> Icons.Rounded.RadioButtonChecked
    Glyph.DOWNLOAD -> Icons.Rounded.Download
    Glyph.DELIVERY -> Icons.Rounded.LocalShipping
    Glyph.BOLT -> Icons.Rounded.Bolt
    Glyph.BATTERY_LOW -> Icons.Rounded.BatteryAlert
    Glyph.BLUETOOTH -> Icons.Rounded.Bluetooth
    Glyph.HEADPHONES -> Icons.Rounded.Headphones
    Glyph.BELL -> Icons.Rounded.NotificationsActive
    Glyph.BELL_OFF -> Icons.Rounded.NotificationsOff
    Glyph.VIBRATE -> Icons.Rounded.Vibration
    Glyph.DND -> Icons.Rounded.DoNotDisturbOn
    Glyph.UNLOCK -> Icons.Rounded.LockOpen
    Glyph.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    Glyph.HOTSPOT -> Icons.Rounded.WifiTethering
    Glyph.CAST -> Icons.Rounded.Cast
    Glyph.NOTIFICATION -> Icons.Rounded.Notifications
    Glyph.SPORTS -> Icons.Rounded.SportsSoccer
    Glyph.FLIGHT -> Icons.Rounded.Flight
    Glyph.CAR -> Icons.Rounded.DirectionsCar
    Glyph.WORKOUT -> Icons.Rounded.FitnessCenter
    Glyph.INFO -> Icons.Rounded.Info
    Glyph.PLAY -> Icons.Rounded.PlayArrow
    Glyph.PAUSE -> Icons.Rounded.Pause
    Glyph.NEXT -> Icons.Rounded.SkipNext
    Glyph.PREVIOUS -> Icons.Rounded.SkipPrevious
    Glyph.CLOSE -> Icons.Rounded.Close
    Glyph.CHECK -> Icons.Rounded.Check
    Glyph.ADD -> Icons.Rounded.Add
    Glyph.REMOVE -> Icons.Rounded.Remove
    Glyph.STOP -> Icons.Rounded.Stop
}
