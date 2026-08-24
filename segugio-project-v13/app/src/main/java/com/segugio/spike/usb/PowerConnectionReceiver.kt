package com.segugio.spike.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.segugio.spike.common.SecureLog
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore
import com.segugio.spike.R
import com.segugio.spike.reminder.NotificationHelper

/**
 * Rileva quando viene collegato un cavo/caricatore (vedi brief, sezione 4).
 *
 * Nota tecnica: usiamo ACTION_POWER_CONNECTED, il broadcast ufficiale e
 * documentato di Android per "è stato collegato all'alimentazione".
 * Non è possibile, con un'app normale, distinguere via software se il
 * cavo trasferisce anche dati oppure solo corrente: per quello serve un
 * accessorio fisico blocca-dati, come spiegato nel brief. Qui ci
 * limitiamo ad avvisare che *qualcosa* è stato collegato.
 */
class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SecureLog.d("SegugioSpike", "PowerConnectionReceiver ha ricevuto: ${intent.action}")
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                SecureLog.d("SegugioSpike", "Cavo collegato rilevato - mostro la notifica")
                NotificationHelper.showUsbWarning(context)
                DiaryStore.addEntry(
                    context,
                    context.getString(R.string.diary_usb_cable_detected),
                    DiaryEntry.Tone.ALERT
                )
            }
        }
    }
}
