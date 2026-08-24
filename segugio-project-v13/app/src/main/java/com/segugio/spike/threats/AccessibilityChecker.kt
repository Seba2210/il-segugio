package com.segugio.spike.threats

import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Settings

/**
 * Rileva servizi di Accessibilità attivi sul dispositivo (vedi brief,
 * sezione 10, e specifica tecnica sezione 11quinquies).
 *
 * Questo è il vettore più usato dai trojan bancari Android reali: un'app
 * con questo servizio attivo può leggere lo schermo e simulare tocchi al
 * posto dell'utente. Va segnalato con la massima priorità.
 *
 * NOTA (dalla revisione esterna): i servizi di Accessibilità di sistema
 * (es. TalkBack, sottotitoli automatici, Voice Access) sono app di
 * sistema legittime: segnalarli come "critico" creerebbe falsi allarmi
 * inutili, esattamente come era successo con "Impostazioni" nel controllo
 * overlay. Vengono quindi esclusi dall'elenco, per lo stesso motivo.
 */
object AccessibilityChecker {

    /**
     * Restituisce l'elenco dei servizi di Accessibilità attivi installati
     * dall'utente (esclude i servizi di sistema), in formato "package/component".
     */
    fun getEnabledServices(context: Context): List<String> {
        val raw = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        if (raw.isNullOrEmpty()) return emptyList()

        val pm = context.packageManager
        return raw.split(":")
            .filter { it.isNotBlank() }
            .filter { componentString ->
                val packageName = componentString.substringBefore("/")
                try {
                    val appInfo = pm.getApplicationInfo(packageName, 0)
                    (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                } catch (e: Exception) {
                    // Se non troviamo il pacchetto, meglio segnalarlo che nasconderlo.
                    true
                }
            }
    }

    fun hasAnyEnabled(context: Context): Boolean = getEnabledServices(context).isNotEmpty()
}
