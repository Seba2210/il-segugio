package com.segugio.spike

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.segugio.spike.common.SecureLog

/**
 * SPIKE FASE 0 - Verifica 4: Device Admin
 *
 * Necessario per validare, sul dispositivo di test, che l'app possa diventare
 * amministratore del dispositivo - passo indispensabile per la futura funzione
 * di reset dopo inattività prolungata (vedi specifica tecnica, sezione 9).
 *
 * In questo spike NON invochiamo mai wipeData() - serve solo a confermare che
 * l'attivazione/disattivazione da parte dell'utente funzioni correttamente.
 */
class SegugioDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        SecureLog.d("SegugioSpike", "Device Admin ATTIVATO - il permesso funziona")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        SecureLog.d("SegugioSpike", "Device Admin disattivato")
    }
}
