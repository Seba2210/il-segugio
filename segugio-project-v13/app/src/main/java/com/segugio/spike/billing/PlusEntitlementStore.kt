package com.segugio.spike.billing

import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper

/**
 * Cache locale dello stato "Segugio Plus acquistato".
 *
 * IMPORTANTE - onestà tecnica: questa è una cache LOCALE, aggiornata dalle
 * risposte di Google Play Billing. Non essendoci un server nostro (per
 * scelta di design: "niente server, mai"), la verifica dell'acquisto si
 * appoggia interamente al client ufficiale di Google Play, che include un
 * controllo di firma sulla ricevuta d'acquisto. È lo standard per app
 * indipendenti di piccole dimensioni, con un rischio teorico minimo di
 * aggiramento da parte di utenti molto esperti (es. dispositivi rootati
 * con app modificate) - un compromesso ragionevole per un acquisto da
 * pochi euro, ma va detto chiaramente: non è verificabile lato server
 * perché non esiste un server.
 */
object PlusEntitlementStore {
    private const val PREFS_NAME = "segugio_billing"
    private const val KEY_UNLOCKED = "plus_unlocked"

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun isUnlocked(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_UNLOCKED, false)
    }

    fun setUnlocked(context: Context, unlocked: Boolean) {
        prefs(context).edit().putBoolean(KEY_UNLOCKED, unlocked).apply()
    }
}
