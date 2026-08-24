package com.segugio.spike.security

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Controllo euristico di root/bootloader sbloccato.
 *
 * IMPORTANTE - onestà sui limiti, come per il resto dei controlli del
 * Segugio: nessuna di queste verifiche è infallibile. Un root nascosto
 * bene (Magisk con moduli anti-detection, ecc.) può eluderle tutte. Qui
 * cerchiamo solo i segnali più comuni e "poco furbi".
 *
 * Perché conta comunque mostrarlo: se il telefono è rootato, la
 * cifratura locale del diario e del codice proprietario (Android
 * Keystore) NON è più una garanzia affidabile - un'app con permessi di
 * root può leggere i dati di qualunque altra app, cifratura compresa.
 * Per questo, a differenza degli altri controlli, qui non basta un
 * semaforo giallo/rosso nella lista: mostriamo anche un banner fisso in
 * cima alla schermata (vedi ProtectionScoreActivity).
 */
object RootChecker {

    private val SU_PATHS = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/su",
        "/system/bin/.ext/.su",
        "/system/usr/we-need-root/su",
        "/cache/su",
        "/data/su",
        "/su/bin/su",
    )

    private val ROOT_MANAGEMENT_PACKAGES = listOf(
        "com.topjohnwu.magisk",
        "eu.chainfire.supersu",
        "com.noshufou.android.su",
        "com.koushikdutta.superuser",
        "com.thirdparty.superuser",
        "com.yellowes.su",
        "com.kingroot.kinguser",
        "com.kingo.root",
    )

    fun isDeviceRooted(context: Context): Boolean {
        return try {
            hasSuBinary() || hasTestKeys() || hasRootManagementApp(context)
        } catch (e: Exception) {
            // In caso di dubbio non blocchiamo l'app né mentiamo: se il
            // controllo stesso fallisce, meglio "non rilevato" che un crash.
            false
        }
    }

    private fun hasSuBinary(): Boolean {
        return SU_PATHS.any { path ->
            try {
                File(path).exists()
            } catch (e: Exception) {
                false
            }
        }
    }

    private fun hasTestKeys(): Boolean {
        val tags = Build.TAGS
        return tags != null && tags.contains("test-keys")
    }

    private fun hasRootManagementApp(context: Context): Boolean {
        val pm = context.packageManager
        return ROOT_MANAGEMENT_PACKAGES.any { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (e: Exception) {
                false
            }
        }
    }
}
