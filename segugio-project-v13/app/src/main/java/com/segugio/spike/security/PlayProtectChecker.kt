package com.segugio.spike.security

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Verifica se Google Play Protect è attivo (scansiona le app che installi).
 *
 * NOTA DI ONESTÀ TECNICA: "package_verifier_user_consent" è una chiave
 * interna di Android, non un'API pubblica documentata da Google - funziona
 * bene sui Pixel e sulla maggior parte dei telefoni con Google Play
 * Services, ma potrebbe comportarsi diversamente su alcuni produttori o
 * versioni future. Non è garantita al 100% come le altre nostre API.
 *
 * Su dispositivi senza Google Play Services (es. alcuni Huawei), Play
 * Protect semplicemente non esiste: lo segnaliamo come "da verificare",
 * non come "critico", perché potrebbe essere un dispositivo legittimo.
 */
object PlayProtectChecker {

    /**
     * Stato a tre valori invece di un semplice booleano: se la lettura della
     * chiave interna fallisce (es. Google la rinomina/rimuove in un
     * aggiornamento di Play Services), non vogliamo dire "disattivato" per
     * errore - diciamo onestamente che non siamo in grado di verificarlo.
     */
    enum class PlayProtectStatus { ENABLED, DISABLED, UNKNOWN }

    fun getPlayProtectStatus(context: Context): PlayProtectStatus {
        return try {
            val verifier = Settings.Global.getInt(
                context.contentResolver,
                "package_verifier_user_consent",
                0
            )
            if (verifier == 1) PlayProtectStatus.ENABLED else PlayProtectStatus.DISABLED
        } catch (e: Exception) {
            PlayProtectStatus.UNKNOWN
        }
    }

    /** Compatibilità con il codice esistente che vuole solo un booleano. */
    fun isPlayProtectEnabled(context: Context): Boolean =
        getPlayProtectStatus(context) == PlayProtectStatus.ENABLED

    fun hasGooglePlayServices(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.google.android.gms", 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            // Difensivo: su alcuni OEM personalizzati l'accesso al
            // PackageManager può lanciare eccezioni diverse da quella
            // documentata - non deve mai far crashare il controllo.
            false
        }
    }
}
