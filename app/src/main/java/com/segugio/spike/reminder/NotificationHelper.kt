package com.segugio.spike.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.segugio.spike.R

/**
 * Mostra il promemoria "spegni e riaccendi" (vedi brief, sezione 8), e il
 * promemoria di controllo periodico (nuovo, ogni 2 giorni di default).
 * Tono volutamente gentile, mai allarmistico: nessuna icona rossa,
 * nessun suono d'emergenza.
 */
object NotificationHelper {
    private const val CHANNEL_ID = "segugio_promemoria"
    private const val NOTIFICATION_ID = 1001
    private const val USB_NOTIFICATION_ID = 1002
    private const val SCAN_NOTIFICATION_ID = 1003
    private const val AUTO_SCAN_NOTIFICATION_ID = 1004

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showRestartReminder(context: Context) {
        ensureChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notif_title_suggests))
            .setContentText(context.getString(R.string.notif_restart_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    /**
     * Promemoria periodico per fare un controllo veloce (nuovo): toccando la
     * notifica si apre direttamente la schermata di scansione.
     */
    fun showScanReminder(context: Context) {
        ensureChannel(context)

        val scanIntent = Intent(context, com.segugio.spike.scan.ScanActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, 0, scanIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notif_title_suggests))
            .setContentText(context.getString(R.string.notif_scan_reminder_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(SCAN_NOTIFICATION_ID, notification)
    }

    /**
     * Controllo automatico (Segugio Plus, nuovo): a differenza del promemoria
     * di scansione, questo compare solo se il controllo automatico ha
     * davvero trovato qualcosa - niente notifiche vuote "va tutto bene" ad
     * ogni giro, per non abituare l'utente a ignorarle.
     */
    fun showAutoScanAlert(context: Context, unknownCount: Int) {
        ensureChannel(context)

        val diaryIntent = Intent(context, com.segugio.spike.diary.DiaryActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, 0, diaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notif_auto_scan_title))
            .setContentText(context.getString(R.string.notif_auto_scan_text, unknownCount))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(AUTO_SCAN_NOTIFICATION_ID, notification)
    }

    /**
     * Avviso quando viene collegato un cavo (vedi brief, sezione 4 - Protezione porta USB).
     * Non blocca nulla via software: informa e consiglia l'adattatore blocca-dati.
     */
    fun showUsbWarning(context: Context) {
        ensureChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notif_usb_title))
            .setContentText(context.getString(R.string.notif_usb_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(USB_NOTIFICATION_ID, notification)
    }
}
