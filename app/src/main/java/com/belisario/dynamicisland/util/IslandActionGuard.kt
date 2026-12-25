package com.belisario.dynamicisland.util

import android.app.KeyguardManager
import android.content.Context
import com.belisario.dynamicisland.data.IslandRepository

/**
 * Comprueba el bloqueo de nuevo al ejecutar, por si la ventana recibe un gesto
 * de una composición anterior antes de que Compose procese el cambio de estado.
 * Si no podemos consultar el servicio, no permitimos la acción.
 */
fun canInvokeIslandAction(context: Context): Boolean =
    !IslandRepository.keyguardLocked.value &&
        runCatching { context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false }
            .getOrDefault(false)
