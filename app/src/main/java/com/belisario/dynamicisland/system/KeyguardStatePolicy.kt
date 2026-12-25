package com.belisario.dynamicisland.system

/** Política pura: una lectura incierta nunca habilita contenido privado. */
fun isIslandRestricted(
    screenOff: Boolean,
    interactive: Boolean?,
    keyguardLocked: Boolean?,
): Boolean = screenOff || interactive != true || keyguardLocked != false

enum class KeyguardSignal { START, SCREEN_OFF, SCREEN_ON, USER_PRESENT, WINDOW_CHANGED, RETRY, STOP }

data class IslandKeyguardState(
    val restricted: Boolean = true,
    val screenOff: Boolean = false,
    val unlockPending: Boolean = false,
)

data class KeyguardTransition(
    val state: IslandKeyguardState,
    val announceUnlock: Boolean = false,
)

/**
 * El apagado invalida lecturas anteriores hasta el siguiente SCREEN_ON. USER_PRESENT
 * solo solicita confirmar el desbloqueo: nunca vence a una lectura actual de Keyguard.
 */
fun advanceKeyguardState(
    previous: IslandKeyguardState,
    signal: KeyguardSignal,
    interactive: Boolean?,
    keyguardLocked: Boolean?,
): KeyguardTransition {
    if (signal == KeyguardSignal.SCREEN_OFF || signal == KeyguardSignal.STOP) {
        return KeyguardTransition(IslandKeyguardState(restricted = true, screenOff = true))
    }

    val screenOff = when (signal) {
        KeyguardSignal.START -> interactive == false
        KeyguardSignal.SCREEN_ON -> false
        else -> previous.screenOff
    }
    val pending = !screenOff && when (signal) {
        KeyguardSignal.START -> false
        KeyguardSignal.USER_PRESENT -> true
        else -> previous.unlockPending
    }
    val restricted = isIslandRestricted(screenOff, interactive, keyguardLocked)
    val announce = pending && !restricted
    return KeyguardTransition(
        IslandKeyguardState(
            restricted = restricted,
            screenOff = screenOff,
            unlockPending = pending && restricted,
        ),
        announceUnlock = announce,
    )
}
