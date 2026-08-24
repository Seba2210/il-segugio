package com.segugio.spike.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Pianifica il promemoria "spegni e riaccendi" (vedi brief, sezione 8).
 *
 * Due modalità distinte e mai confuse tra loro:
 * - scheduleRealReminder(): quella vera, usata dal pulsante principale, con
 *   l'intervallo reale in giorni.
 * - scheduleTestReminder(): solo per gli Strumenti sviluppatore, un ritardo
 *   di 30 secondi per verificare velocemente che il meccanismo funzioni.
 */
object ReminderScheduler {

    private const val TEST_DELAY_MILLIS = 30_000L // 30 secondi, solo per la prova
    const val DEFAULT_REAL_INTERVAL_DAYS = 1
    const val DEFAULT_SCAN_INTERVAL_DAYS = 2
    const val DEFAULT_AUTO_SCAN_INTERVAL_DAYS = 1

    fun scheduleRealReminder(context: Context, intervalDays: Int = DEFAULT_REAL_INTERVAL_DAYS) {
        val triggerAt = SystemClock.elapsedRealtime() + intervalDays * 24L * 60 * 60 * 1000
        schedule(context, triggerAt)
    }

    fun scheduleTestReminder(context: Context) {
        val triggerAt = SystemClock.elapsedRealtime() + TEST_DELAY_MILLIS
        schedule(context, triggerAt)
    }

    /**
     * Pianifica il promemoria di controllo periodico (nuovo), che si ripete
     * da solo ogni intervalDays giorni, a differenza del promemoria
     * spegni-e-riaccendi che va riprogrammato manualmente ogni volta.
     */
    fun scheduleScanReminder(context: Context, intervalDays: Int = DEFAULT_SCAN_INTERVAL_DAYS) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScanReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1, intent, // requestCode 1: diverso da quello del promemoria riavvio
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMillis = intervalDays * 24L * 60 * 60 * 1000
        val triggerAt = SystemClock.elapsedRealtime() + intervalMillis

        // Qui usiamo la versione ripetuta: a differenza del promemoria riavvio,
        // questo deve continuare a ripresentarsi da solo ogni intervalDays giorni.
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAt,
            intervalMillis,
            pendingIntent
        )
    }

    fun cancelScanReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScanReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    /**
     * Vero controllo (non un'ipotesi): FLAG_NO_CREATE restituisce null se
     * nessun allarme con questo PendingIntent è attualmente programmato,
     * senza crearne uno nuovo solo per il controllo.
     */
    fun isReminderScheduled(context: Context): Boolean {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        return pendingIntent != null
    }

    /**
     * Controllo automatico (Segugio Plus): esegue da solo, ogni intervalDays
     * giorni, lo stesso confronto con la baseline della scansione manuale
     * (vedi AutoScanReceiver). Salva anche il flag di preferenza, usato solo
     * per ripristinare l'allarme dopo un riavvio (vedi BootReceiver).
     */
    fun scheduleAutoScan(context: Context, intervalDays: Int = DEFAULT_AUTO_SCAN_INTERVAL_DAYS) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AutoScanReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 2, intent, // requestCode 2: diverso dagli altri due promemoria
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMillis = intervalDays * 24L * 60 * 60 * 1000
        val triggerAt = SystemClock.elapsedRealtime() + intervalMillis

        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAt,
            intervalMillis,
            pendingIntent
        )
        AutoScanPreference.setEnabled(context, true)
    }

    fun cancelAutoScan(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AutoScanReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 2, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        AutoScanPreference.setEnabled(context, false)
    }

    /** Vero controllo, stessa logica di isReminderScheduled(), non un'ipotesi. */
    fun isAutoScanScheduled(context: Context): Boolean {
        val intent = Intent(context, AutoScanReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 2, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        return pendingIntent != null
    }

    private fun schedule(context: Context, triggerAtElapsedRealtime: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Usiamo la versione "non esatta": per un promemoria gentile non serve la
        // precisione al secondo, ed evitiamo così di dover chiedere il permesso
        // aggiuntivo "Allarmi e promemoria" che Android 12+ richiede per le sveglie esatte.
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAtElapsedRealtime,
            pendingIntent
        )
    }
}
