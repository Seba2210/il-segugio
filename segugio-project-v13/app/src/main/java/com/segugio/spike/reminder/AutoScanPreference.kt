package com.segugio.spike.reminder

import android.content.Context

/**
 * Flag "l'utente ha attivato i controlli automatici" (Segugio Plus).
 *
 * Serve solo a ripristinare l'allarme dopo un riavvio del telefono: gli
 * allarmi di AlarmManager non sopravvivono al riavvio, quindi BootReceiver
 * ha bisogno di sapere se ripianificarlo. Non è un dato sensibile (è solo
 * un interruttore acceso/spento), quindi qui non serve lo storage cifrato
 * usato per diario e baseline.
 *
 * Lo stato mostrato in Dashboard non si basa su questo flag, ma su un
 * controllo reale dell'allarme (ReminderScheduler.isAutoScanScheduled) -
 * questo serve solo per il riavvio.
 */
object AutoScanPreference {
    private const val PREFS_NAME = "segugio_auto_scan_prefs"
    private const val KEY_ENABLED = "enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }
}
