package com.segugio.spike.protection

import android.content.SharedPreferences
import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Storico giornaliero del semaforo di protezione (Segugio Plus: comodità di
 * vedere l'andamento nel tempo, non una funzione di sicurezza in sé - il
 * controllo del momento resta sempre gratis in "Livello di protezione").
 *
 * Un solo punteggio salvato al giorno (non ad ogni apertura dell'app):
 * altrimenti lo storico si riempirebbe di decine di punti identici nello
 * stesso giorno, senza aggiungere informazione utile. La registrazione
 * avviene sempre gratis (anche senza Plus, in modo che lo storico esista
 * già quando l'utente eventualmente lo sblocca) - solo la VISTA è dietro
 * Plus, coerente con "si paga la comodità, mai la sicurezza".
 *
 * Niente percentuali salvate, solo il livello complessivo (OK/WARNING/
 * CRITICAL): stessa scelta fatta ovunque nell'app.
 */
object ProtectionScoreHistoryStore {
    private const val PREFS_NAME = "segugio_score_history_secure"
    private const val KEY_HISTORY = "daily_snapshots"
    private const val MAX_DAYS = 30

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    private fun dayKeyFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }

    /** Registra lo stato di oggi, sovrascrivendo l'eventuale voce già salvata oggi. */
    fun recordToday(context: Context, level: ProtectionStatusCalculator.OverallLevel) {
        val p = prefs(context)
        val todayKey = dayKeyFormat().format(Date())
        val array = readRaw(p)

        if (array.length() > 0) {
            val last = array.getJSONObject(array.length() - 1)
            if (last.getString("day") == todayKey) {
                last.put("level", level.name)
                p.edit().putString(KEY_HISTORY, array.toString()).apply()
                return
            }
        }

        array.put(JSONObject().apply {
            put("day", todayKey)
            put("level", level.name)
        })

        // Teniamo solo gli ultimi MAX_DAYS giorni.
        val trimmed = JSONArray()
        val start = maxOf(0, array.length() - MAX_DAYS)
        for (i in start until array.length()) trimmed.put(array.get(i))

        p.edit().putString(KEY_HISTORY, trimmed.toString()).apply()
    }

    data class DaySnapshot(val day: String, val level: ProtectionStatusCalculator.OverallLevel)

    /** Più vecchio prima, pronto per essere mostrato in ordine cronologico. */
    fun getHistory(context: Context): List<DaySnapshot> {
        val array = readRaw(prefs(context))
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            DaySnapshot(
                day = obj.getString("day"),
                level = ProtectionStatusCalculator.OverallLevel.valueOf(obj.getString("level"))
            )
        }
    }

    private fun readRaw(prefs: SharedPreferences): JSONArray {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return JSONArray()
        return JSONArray(raw)
    }
}
