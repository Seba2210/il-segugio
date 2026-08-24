package com.segugio.spike.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.segugio.spike.R
import com.segugio.spike.billing.BillingHelper
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore
import com.segugio.spike.scan.AppRepository
import com.segugio.spike.scan.BaselineStore

/**
 * Controllo programmato (Segugio Plus): fa da solo, in background, lo
 * stesso confronto con la baseline della scansione manuale, senza che
 * l'utente debba aprire l'app. Se trova app nuove non riconosciute, avvisa
 * con una notifica e lo scrive nel diario - esattamente come farebbe una
 * scansione manuale, solo senza doverla avviare a mano.
 *
 * Non sostituisce la scansione manuale (che resta gratis per sempre): è
 * comodità pura, "non doverci pensare", per questo è dietro Segugio Plus.
 * Il controllo di sicurezza in sé (il confronto con la baseline) è lo
 * stesso codice gratuito usato da ScanActivity - cambia solo il fatto che
 * parte da solo.
 */
class AutoScanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Se Plus non risulta più attivo (non dovrebbe succedere, essendo un
        // acquisto singolo, ma per sicurezza) non facciamo nulla in silenzio.
        if (!BillingHelper.isPlusUnlocked(context)) return

        // Nessuna baseline salvata ancora (l'utente non ha mai fatto una
        // prima scansione manuale): non c'è nulla con cui confrontare.
        if (!BaselineStore.hasBaseline(context)) return

        // Il confronto con tutte le app installate, più la lettura/scrittura
        // cifrata (Keystore) nel diario, girano qui su un thread separato:
        // un BroadcastReceiver normale deve tornare quasi subito, altrimenti
        // rischia un ANR su telefoni lenti o con molte app installate.
        // goAsync() dice al sistema "sto ancora lavorando in background".
        val pendingResult = goAsync()
        Thread {
            try {
                runAutoScan(context)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    private fun runAutoScan(context: Context) {
        val currentApps = AppRepository.getVisibleApps(context)
        val knownPackages = BaselineStore.getKnownPackages(context)
        val unknownApps = currentApps.filter { it.packageName !in knownPackages }

        // Aggiorniamo comunque la baseline, come fa la scansione manuale a
        // fine controllo: altrimenti la stessa app verrebbe segnalata di
        // nuovo ad ogni controllo automatico invece che una volta sola.
        BaselineStore.saveBaseline(context, currentApps)

        if (unknownApps.isNotEmpty()) {
            NotificationHelper.showAutoScanAlert(context, unknownApps.size)
            DiaryStore.addEntry(
                context,
                context.getString(
                    R.string.diary_auto_scan_found,
                    unknownApps.size,
                    unknownApps.joinToString(", ") { it.appName }
                ),
                DiaryEntry.Tone.ALERT
            )
        } else {
            DiaryStore.addEntry(
                context,
                context.getString(R.string.diary_auto_scan_clean),
                DiaryEntry.Tone.CALM
            )
        }
    }
}
