package com.segugio.spike.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Crea uno storage cifrato tramite Android Keystore, invece delle normali
 * SharedPreferences in chiaro. La chiave di cifratura è gestita interamente
 * dal sistema operativo: non serve chiedere nessuna password aggiuntiva
 * all'utente, ma il contenuto resta illeggibile se il file viene estratto
 * dal telefono (es. telefono rubato, backup non autorizzato).
 *
 * NOTA DI SICUREZZA (dalla revisione esterna): di default, questa chiave
 * protegge dall'estrazione del file grezzo, ma NON da chi ha già in mano
 * il telefono sbloccato/acceso mentre l'app gira - in quel caso il sistema
 * concede la decifratura senza ulteriori conferme.
 *
 * Per i dati più sensibili, usa requireUserAuthentication = true: la
 * chiave richiederà che il telefono sia stato sbloccato negli ultimi 30
 * secondi (PIN/impronta/sequenza) per poter essere usata.
 *
 * FAIL-CLOSE: se requireUserAuthentication = true e il dispositivo non ha
 * nessun blocco schermo impostato, questa funzione FALLISCE con un errore
 * esplicito, invece di ripiegare silenziosamente su una chiave meno
 * sicura. È una scelta deliberata: chi chiama questa funzione con quel
 * parametro sta dichiarando che quei dati richiedono quella protezione, e
 * deve saperlo subito se il dispositivo non può garantirla - non scoprirlo
 * mesi dopo con un buco di sicurezza silenzioso.
 */
object EncryptedPrefsHelper {

    fun get(
        context: Context,
        fileName: String,
        requireUserAuthentication: Boolean = false
    ): SharedPreferences {
        try {
            return create(context, fileName, requireUserAuthentication)
        } catch (e: Exception) {
            if (requireUserAuthentication) {
                throw SecurityException(
                    "Impossibile proteggere \"$fileName\" con autenticazione utente: probabilmente " +
                        "questo dispositivo non ha nessun blocco schermo (PIN/impronta/sequenza) " +
                        "impostato. Imposta un blocco schermo prima di usare questa funzione.",
                    e
                )
            }
            throw e
        }
    }

    private fun create(
        context: Context,
        fileName: String,
        requireUserAuthentication: Boolean
    ): SharedPreferences {
        val keyBuilder = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)

        if (requireUserAuthentication) {
            // Richiede che il telefono sia stato sbloccato negli ultimi 30 secondi.
            keyBuilder.setUserAuthenticationRequired(true, 30)
        }

        val masterKey = keyBuilder.build()

        return EncryptedSharedPreferences.create(
            context,
            fileName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}
