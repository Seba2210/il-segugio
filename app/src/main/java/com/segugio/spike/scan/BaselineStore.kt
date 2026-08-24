package com.segugio.spike.scan

import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper
import org.json.JSONArray

/**
 * Salva la "foto iniziale" (baseline) delle app installate, e permette di
 * confrontarla con lo stato attuale per capire cosa è cambiato.
 *
 * Storage cifrato (Android Keystore): anche l'elenco delle app installate
 * è un metadato che vale la pena proteggere in caso di telefono rubato.
 */
object BaselineStore {
    private const val PREFS_NAME = "segugio_baseline_secure"
    private const val KEY_PACKAGES = "known_packages"

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun hasBaseline(context: Context): Boolean {
        return prefs(context).contains(KEY_PACKAGES)
    }

    fun saveBaseline(context: Context, apps: List<AppInfoLite>) {
        val jsonArray = JSONArray()
        apps.forEach { jsonArray.put(it.packageName) }
        prefs(context).edit().putString(KEY_PACKAGES, jsonArray.toString()).apply()
    }

    /** Restituisce l'insieme dei nomi pacchetto conosciuti dall'ultima baseline salvata. */
    fun getKnownPackages(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_PACKAGES, null) ?: return emptySet()
        val jsonArray = JSONArray(raw)
        return (0 until jsonArray.length()).map { jsonArray.getString(it) }.toSet()
    }
}
