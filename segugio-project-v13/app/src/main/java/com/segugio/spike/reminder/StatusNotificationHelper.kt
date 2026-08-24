package com.segugio.spike.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.segugio.spike.R
import com.segugio.spike.protection.ProtectionScoreActivity
import com.segugio.spike.protection.ProtectionStatusCalculator

/**
 * Notifica persistente (non chiudibile) che compare solo quando c'è
 * qualcosa da controllare o risolvere - sparisce da sola quando tutto
 * torna a posto. Usa lo stesso semaforo della schermata "Livello di
 * protezione", non un numero percentuale.
 */
object StatusNotificationHelper {

    private const val CHANNEL_ID = "segugio_status"
    private const val NOTIF_ID = 2001

    fun refreshStatusNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // La notifica persistente è comodità (Segugio Plus), non un controllo
        // di sicurezza: senza Plus, semplicemente non compare - l'utente vede
        // comunque tutto aprendo "Livello di protezione", gratis come sempre.
        if (!com.segugio.spike.billing.BillingHelper.isPlusUnlocked(context)) {
            nm.cancel(NOTIF_ID)
            return
        }

        val summary = ProtectionStatusCalculator.compute(context)

        if (summary.overallLevel == ProtectionStatusCalculator.OverallLevel.OK) {
            nm.cancel(NOTIF_ID)
            return
        }

        createChannel(context, nm)

        // Elenco leggibile dei controlli da sistemare (es. "Rete Wi-Fi, Play Protect"),
        // così la notifica dice esattamente cosa guardare invece di un numero generico.
        val issuesList = summary.issueTitles.joinToString(", ")

        val (title, text) = when (summary.overallLevel) {
            ProtectionStatusCalculator.OverallLevel.CRITICAL ->
                context.getString(R.string.notif_status_critical_title) to
                    context.getString(R.string.notif_status_critical_text, issuesList)
            else ->
                context.getString(R.string.notif_status_warning_title) to
                    context.getString(R.string.notif_status_warning_text, issuesList)
            // OK già gestito sopra con il return
        }

        val intent = Intent(context, ProtectionScoreActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        nm.notify(NOTIF_ID, notification)
    }

    fun cancelStatusNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
    }

    private fun createChannel(context: Context, nm: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_status_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_status_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }
}
