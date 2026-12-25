package com.belisario.dynamicisland.util

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import com.belisario.dynamicisland.data.IslandRepository
import com.belisario.dynamicisland.system.isIslandRestricted

/**
 * Comprueba el bloqueo de nuevo al ejecutar, por si la ventana recibe un gesto
 * de una composición anterior antes de que Compose procese el cambio de estado.
 * Si no podemos consultar el servicio, no permitimos la acción.
 */
fun canInvokeIslandAction(context: Context): Boolean =
    !IslandRepository.keyguardLocked.value &&
        runCatching {
            !isIslandRestricted(
                screenOff = false,
                interactive = context.getSystemService(PowerManager::class.java)?.isInteractive,
                keyguardLocked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked,
            )
        }.getOrDefault(false)
