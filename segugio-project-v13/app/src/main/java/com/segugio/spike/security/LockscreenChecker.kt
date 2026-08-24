package com.segugio.spike.security

import android.app.KeyguardManager
import android.content.Context

/**
 * Verifica se il telefono ha un blocco schermo impostato (PIN, password,
 * sequenza o impronta). Dalla revisione tecnica: è il fondamento di tutte
 * le altre protezioni. Se il telefono si sblocca senza codice, il diario
 * cifrato, il BiometricPrompt, l'anti-forzatura - tutto il resto - perdono
 * di significato: chi trova il telefono ha già accesso a tutto.
 */
object LockscreenChecker {

    /** true se è impostato un blocco schermo sicuro (non "nessuno" o "scorri"). */
    fun isLockscreenSecure(context: Context): Boolean {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return keyguardManager.isKeyguardSecure
    }
}
