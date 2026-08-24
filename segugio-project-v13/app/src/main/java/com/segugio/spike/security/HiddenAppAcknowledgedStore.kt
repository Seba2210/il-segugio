package com.segugio.spike.security

import android.content.Context

/**
 * Ricorda quali app "senza icona nel launcher" l'utente ha già rivisto e
 * riconosciuto come innocue (es. plugin di stampa, componenti di
 * smartwatch/auricolari). Serve perché questo controllo ha un rischio
 * concreto di falsi allarmi (vedi HiddenAppChecker): senza questo
 * meccanismo, la stessa app innocua verrebbe segnalata ad ogni controllo,
 * "assuefacendo" l'utente e rendendo l'allarme meno credibile quando conta
 * davvero.
 */
object HiddenAppAcknowledgedStore {
    private const val PREFS_NAME = "segugio_hidden_app_ack"
    private const val KEY_ACKNOWLEDGED = "acknowledged_packages"

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun getAcknowledged(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_ACKNOWLEDGED, emptySet()) ?: emptySet()
    }

    fun acknowledge(context: Context, packageName: String) {
        val updated = getAcknowledged(context).toMutableSet().apply { add(packageName) }
        prefs(context).edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    /** Utile se in futuro vogliamo un pulsante "dimentica tutte le app riconosciute". */
    fun clearAll(context: Context) {
        prefs(context).edit().remove(KEY_ACKNOWLEDGED).apply()
    }
}
