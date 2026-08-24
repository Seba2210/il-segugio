package com.segugio.spike.wireless

import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Settings

/**
 * Verifica quale tastiera è impostata come predefinita (vedi brief,
 * sezione 14). Una tastiera malevola vede tutto ciò che l'utente scrive,
 * password comprese.
 *
 * NOTA (dalla revisione tecnica): oltre alla lista di tastiere note e
 * affidabili (Gboard, Samsung, AOSP), controlliamo anche se il pacchetto è
 * un'app di sistema (FLAG_SYSTEM) - copre le tastiere di altri produttori
 * (Xiaomi, OnePlus, ecc.) che non sono nella lista fissa, senza dover
 * inseguire ogni nome di pacchetto di ogni produttore esistente.
 */
object KeyboardChecker {

    /** Tastiere considerate affidabili (di sistema o dei principali produttori). */
    private val trustedKeyboardFragments = listOf(
        "com.google.android.inputmethod.latin", // Gboard
        "com.samsung.android.honeyboard",
        "com.android.inputmethod.latin", // AOSP keyboard
    )

    fun getCurrentKeyboard(context: Context): String? {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    }

    fun isCurrentKeyboardTrusted(context: Context): Boolean {
        val current = getCurrentKeyboard(context) ?: return true // nessuna tastiera di terze parti attiva

        if (trustedKeyboardFragments.any { current.contains(it) }) return true

        // Fallback: se non è nella lista nota, controlliamo se è comunque
        // un'app di sistema (tastiera pre-installata di un altro produttore).
        val packageName = current.substringBefore("/")
        return try {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (e: Exception) {
            false
        }
    }
}
