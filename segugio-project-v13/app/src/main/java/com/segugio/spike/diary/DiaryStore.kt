package com.segugio.spike.diary

import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper
import org.json.JSONArray
import org.json.JSONObject

/**
 * Salva e legge le voci del diario, in storage cifrato (Android Keystore)
 * invece che in chiaro. Il diario contiene metadati sensibili (quali app
 * hai installato, se hai la VPN attiva, se usi Signal/Threema...): se il
 * telefono viene rubato, non deve essere leggibile da chi lo estrae.
 *
 * NOTA DI SICUREZZA: qui NON usiamo requireUserAuthentication a livello di
 * storage, perché il diario viene scritto anche in background (promemoria
 * che parte da solo, avviso USB al collegamento di un cavo, verifica dopo
 * riavvio) - situazioni dove non c'è nessuno sblocco recente garantito.
 * La protezione con sblocco richiesto è applicata invece a livello di
 * interfaccia, solo quando si apre la schermata per LEGGERE il diario
 * (vedi DiaryActivity), lasciando le scritture sempre libere di avvenire.
 *
 * Nota: il nome del file di storage è cambiato rispetto alla versione in
 * chiaro di prima, per evitare conflitti nel leggere vecchi dati non
 * cifrati con il nuovo sistema (il diario di test si azzera una volta,
 * non è un problema per lo spike).
 */
object DiaryStore {
    private const val PREFS_NAME = "segugio_diary_secure"
    private const val KEY_ENTRIES = "entries"

    /** Senza Plus: le ultime 50 voci. Con Plus: nessun limite (comodità, non sicurezza). */
    private const val MAX_ENTRIES_FREE = 50
    private val diaryLock = Any()

    private fun prefs(context: Context) = EncryptedPrefsHelper.get(context, PREFS_NAME)

    /**
     * Protetto da un lock: il diario può essere scritto da più punti quasi
     * contemporaneamente (es. un promemoria che scatta proprio mentre si
     * collega un cavo USB). Senza sincronizzazione, una scrittura potrebbe
     * sovrascrivere l'altra prima che venga salvata.
     */
    fun addEntry(context: Context, text: String, tone: DiaryEntry.Tone) {
        synchronized(diaryLock) {
            val p = prefs(context)
            val current = readRaw(p)

            val newEntry = JSONObject().apply {
                put("timestamp", System.currentTimeMillis())
                put("text", text)
                put("tone", tone.name)
            }
            current.put(newEntry)

            val unlocked = com.segugio.spike.billing.BillingHelper.isPlusUnlocked(context)
            if (unlocked) {
                // Nessun taglio: con Plus il diario è illimitato.
                p.edit().putString(KEY_ENTRIES, current.toString()).apply()
                return
            }

            // Senza Plus: teniamo solo le ultime MAX_ENTRIES_FREE voci.
            val trimmed = JSONArray()
            val start = maxOf(0, current.length() - MAX_ENTRIES_FREE)
            for (i in start until current.length()) {
                trimmed.put(current.get(i))
            }

            p.edit().putString(KEY_ENTRIES, trimmed.toString()).apply()
        }
    }

    /** Restituisce le voci più recenti prima, pronte da mostrare nella lista. */
    fun getEntries(context: Context): List<DiaryEntry> {
        val array = readRaw(prefs(context))

        return (0 until array.length())
            .map { i ->
                val obj = array.getJSONObject(i)
                DiaryEntry(
                    timestampMillis = obj.getLong("timestamp"),
                    text = obj.getString("text"),
                    tone = DiaryEntry.Tone.valueOf(obj.getString("tone"))
                )
            }
            .sortedByDescending { it.timestampMillis }
    }

    private fun readRaw(prefs: android.content.SharedPreferences): JSONArray {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return JSONArray()
        return JSONArray(raw)
    }
}
