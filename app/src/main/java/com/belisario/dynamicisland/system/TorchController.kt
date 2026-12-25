package com.belisario.dynamicisland.system

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build

/** Linterna con control de intensidad (Android 13+ en Galaxy compatibles). */
class TorchController(context: Context) {
    private val cameras = context.getSystemService(CameraManager::class.java)

    val cameraId: String? = runCatching {
        cameras.cameraIdList.firstOrNull { id ->
            val c = cameras.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    val maxLevel: Int = cameraId?.let { id ->
        if (Build.VERSION.SDK_INT >= 33) {
            cameras.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
        } else 1
    } ?: 1

    val supportsStrength: Boolean get() = maxLevel > 1

    fun currentLevel(): Int {
        val id = cameraId ?: return 1
        if (Build.VERSION.SDK_INT < 33 || !supportsStrength) return 1
        return runCatching { cameras.getTorchStrengthLevel(id) }.getOrDefault(1)
    }

    fun setEnabled(enabled: Boolean) {
        val id = cameraId ?: return
        runCatching { cameras.setTorchMode(id, enabled) }
    }

    fun setLevel(level: Int) {
        val id = cameraId ?: return
        if (Build.VERSION.SDK_INT < 33 || !supportsStrength) return
        runCatching { cameras.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, maxLevel)) }
    }
}
