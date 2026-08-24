package com.segugio.spike.inactivity

import android.content.Context
import com.segugio.spike.security.EncryptedPrefsHelper

/**
 * Salva "l'ultima volta che l'app era in uso" (per calcolare l'inattività),
 * il codice proprietario scelto dall'utente (vedi brief, sezione 6), e i
 * tentativi falliti per il rate limiting.
 *
 * Il codice proprietario è indipendente dal PIN di sblocco dello schermo:
 * è un secondo livello di verifica, gestito interamente dalla nostra app.
 * Viene salvato in storage cifrato (Android Keystore), non in chiaro.
 *
 * NOTA DI SICUREZZA: qui NON usiamo requireUserAuthentication (a differenza
 * del diario) perché la verifica del codice proprietario può scattare
 * subito dopo un riavvio del telefono, prima che l'utente abbia sbloccato
 * nulla di recente - è proprio lo scenario che questa funzione deve
 * gestire. Richiedere un'autenticazione recente per leggere il codice
 * bloccherebbe la verifica stessa nel momento in cui serve di più.
 */
object LastSeenStore {
    private const val PREFS_NAME = "segugio_inactivity"
    private const val KEY_LAST_SEEN = "last_seen_millis"
    private const val KEY_OWNER_CODE = "owner_code"
    private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
    private const val KEY_LOCKOUT_UNTIL = "lockout_until_millis"

    const val MIN_CODE_LENGTH = 6
    const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
    const val LOCKOUT_DURATION_MILLIS = 5 * 60 * 1000L // 5 minuti

    private fun prefs(context: Context) =
        EncryptedPrefsHelper.get(context, PREFS_NAME)

    fun updateLastSeen(context: Context) {
        prefs(context).edit()
            .putLong(KEY_LAST_SEEN, System.currentTimeMillis())
            .apply()
    }

    fun getLastSeen(context: Context): Long {
        return prefs(context).getLong(KEY_LAST_SEEN, System.currentTimeMillis())
    }

    /**
     * Imposta il codice proprietario. Restituisce false se il codice è
     * troppo corto (meno di MIN_CODE_LENGTH caratteri) e non lo salva.
     */
    fun setOwnerCode(context: Context, code: String): Boolean {
        if (code.length < MIN_CODE_LENGTH) return false
        prefs(context).edit()
            .putString(KEY_OWNER_CODE, code)
            .apply()
        return true
    }

    fun getOwnerCode(context: Context): String? {
        return prefs(context).getString(KEY_OWNER_CODE, null)
    }

    fun hasOwnerCode(context: Context): Boolean = getOwnerCode(context) != null

    /** Millisecondi rimanenti di blocco per troppi tentativi sbagliati (0 se non bloccato). */
    fun getLockoutRemainingMillis(context: Context): Long {
        val lockoutUntil = prefs(context).getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remaining = lockoutUntil - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0L
    }

    /** Registra un tentativo sbagliato. Restituisce i tentativi rimasti prima del blocco. */
    fun recordFailedAttempt(context: Context): Int {
        val p = prefs(context)
        val current = p.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (current >= MAX_ATTEMPTS_BEFORE_LOCKOUT) {
            p.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, System.currentTimeMillis() + LOCKOUT_DURATION_MILLIS)
                .apply()
            0
        } else {
            p.edit().putInt(KEY_FAILED_ATTEMPTS, current).apply()
            MAX_ATTEMPTS_BEFORE_LOCKOUT - current
        }
    }

    fun resetFailedAttempts(context: Context) {
        prefs(context).edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }
}
