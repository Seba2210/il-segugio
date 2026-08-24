package com.segugio.spike.protection

import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper

/**
 * Alcuni consigli nella schermata "Livello di protezione" (2G, Cartella
 * Sicura, backup cifrato, Blocco Automatico) non sono verificabili in modo
 * affidabile con le API pubbliche di Android: nessuna app può leggere se
 * l'utente li ha davvero attivati. Senza questo storage, quelle voci
 * resterebbero gialle per sempre, anche dopo che l'utente le ha sistemate
 * - un problema segnalato direttamente dall'utente durante il test.
 *
 * Qui l'utente stesso dichiara "l'ho già fatto": è un'autocertificazione,
 * non una verifica tecnica, e lo diciamo chiaramente nel dialogo.
 */
object RecommendationAcknowledgedStore {
    private const val PREFS_NAME = "segugio_recommendations_ack"
    private const val KEY_ACKNOWLEDGED = "acknowledged_keys"

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun isAcknowledged(context: Context, key: String): Boolean {
        return key in (prefs(context).getStringSet(KEY_ACKNOWLEDGED, emptySet()) ?: emptySet())
    }

    fun acknowledge(context: Context, key: String) {
        val updated = (prefs(context).getStringSet(KEY_ACKNOWLEDGED, emptySet()) ?: emptySet())
            .toMutableSet().apply { add(key) }
        prefs(context).edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    fun unacknowledge(context: Context, key: String) {
        val updated = (prefs(context).getStringSet(KEY_ACKNOWLEDGED, emptySet()) ?: emptySet())
            .toMutableSet().apply { remove(key) }
        prefs(context).edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }
}
