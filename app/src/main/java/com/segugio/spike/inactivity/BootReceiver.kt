package com.segugio.spike.inactivity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Verifica reale, al riavvio del telefono, se è passato troppo tempo
 * dall'ultimo utilizzo (vedi brief, sezione 6). Nella versione definitiva
 * la soglia sarà scelta dall'utente (es. 10 giorni); qui usiamo un valore
 * fisso di esempio per il codice di produzione, separato dal pulsante di
 * simulazione usato per i test rapidi.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        const val INACTIVITY_THRESHOLD_MILLIS = 10L * 24 * 60 * 60 * 1000 // 10 giorni
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val lastSeen = LastSeenStore.getLastSeen(context)
        val elapsed = System.currentTimeMillis() - lastSeen

        if (elapsed >= INACTIVITY_THRESHOLD_MILLIS && LastSeenStore.hasOwnerCode(context)) {
            val verificationIntent = Intent(context, OwnerVerificationActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(verificationIntent)
        }

        // Gli allarmi di AlarmManager non sopravvivono al riavvio: se l'utente
        // aveva attivato i controlli automatici (Segugio Plus), li ripianifichiamo.
        if (com.segugio.spike.reminder.AutoScanPreference.isEnabled(context) &&
            com.segugio.spike.billing.BillingHelper.isPlusUnlocked(context)
        ) {
            com.segugio.spike.reminder.ReminderScheduler.scheduleAutoScan(context)
        }
    }
}
