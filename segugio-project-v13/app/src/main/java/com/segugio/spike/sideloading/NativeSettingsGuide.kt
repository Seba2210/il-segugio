package com.segugio.spike.sideloading

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Apre le impostazioni native per la disattivazione del 2G e per la
 * Cartella Sicura / Spazio Privato (vedi brief, sezione 9.1 e 9.2).
 *
 * Nessun controllo automatico qui: il Segugio guida solo l'utente al posto
 * giusto, mai attiva nulla da solo (specialmente il 2G, che può causare
 * problemi di copertura su alcuni dispositivi - deve restare una scelta
 * consapevole dell'utente).
 */
object NativeSettingsGuide {

    fun openNetworkSettings(context: Context) {
        openWithFallback(
            context,
            primaryAction = Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
            fallbackAction = Settings.ACTION_WIRELESS_SETTINGS
        )
    }

    fun openPrivateSpaceSettings(context: Context) {
        // Primo tentativo: comando specifico Samsung per aprire direttamente
        // la procedura di attivazione della Cartella Sicura.
        try {
            context.startActivity(
                Intent("com.samsung.android.knox.intent.action.SETUP_SECURE_FOLDER")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        } catch (e: ActivityNotFoundException) {
            // Non è un Samsung, o questo comando non esiste su questa versione: si prova altro.
        }
        // Secondo tentativo: azione più recente di Android per lo Spazio Privato.
        openWithFallback(
            context,
            primaryAction = "android.settings.PRIVATE_SPACE_SETTINGS",
            fallbackAction = Settings.ACTION_SECURITY_SETTINGS
        )
    }

    fun openBackupSettings(context: Context) {
        openWithFallback(
            context,
            primaryAction = "android.settings.backup.BACKUP_SETTINGS",
            fallbackAction = Settings.ACTION_SETTINGS
        )
    }

    /**
     * Apre le Impostazioni generali del telefono. Per il rilevatore di tracker
     * non esiste una scorciatoia diretta garantita su tutti i telefoni (è una
     * funzione recente, la cui posizione varia per produttore): la soluzione
     * più affidabile è aprire le Impostazioni e guidare l'utente a usare la
     * ricerca interna, che funziona allo stesso modo su qualunque dispositivo.
     */
    fun openTrackerDetectionSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openWithFallback(context: Context, primaryAction: String, fallbackAction: String) {
        try {
            context.startActivity(Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
