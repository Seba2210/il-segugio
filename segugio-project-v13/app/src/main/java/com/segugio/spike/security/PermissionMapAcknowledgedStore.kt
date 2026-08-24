package com.segugio.spike.security

import android.content.Context

/**
 * Ricorda quali app con permessi pericolosi (microfono, camera, contatti,
 * SMS, posizione...) l'utente ha già rivisto e riconosciuto come legittime
 * (es. l'app Fotocamera, WhatsApp, Google Maps). Senza questo meccanismo,
 * "Mappa permessi pericolosi" restava sempre in giallo per sempre: su un
 * telefono vero c'è sempre almeno un'app con un permesso pericoloso
 * concesso, quindi il controllo non poteva mai diventare verde nemmeno
 * dopo aver rivisto tutto in Impostazioni. Stesso pattern già usato per
 * le app senza icona (HiddenAppAcknowledgedStore).
 */
object PermissionMapAcknowledgedStore {
    private const val PREFS_NAME = "segugio_permission_map_ack"
    private const val KEY_ACKNOWLEDGED = "acknowledged_packages"

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun getAcknowledged(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_ACKNOWLEDGED, emptySet()) ?: emptySet()
    }

    fun acknowledge(context: Context, packageName: String) {
        val updated = getAcknowledged(context).toMutableSet().apply { add(packageName) }
        prefs(context).edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    fun unacknowledge(context: Context, packageName: String) {
        val updated = getAcknowledged(context).toMutableSet().apply { remove(packageName) }
        prefs(context).edit().putStringSet(KEY_ACKNOWLEDGED, updated).apply()
    }

    /** Utile se in futuro vogliamo un pulsante "dimentica tutte le app riconosciute". */
    fun clearAll(context: Context) {
        prefs(context).edit().remove(KEY_ACKNOWLEDGED).apply()
    }
}
