package com.segugio.spike.comms

import android.content.Context
import android.content.pm.PackageManager

/**
 * Verifica se app di comunicazione sicura sono installate (vedi brief,
 * sezione 9ter - Comunicazioni sicure). Il Segugio non integra queste app:
 * consiglia e verifica solo la presenza, senza mai leggere il contenuto.
 */
object SecureAppsChecker {

    data class SecureApp(val label: String, val packageName: String)

    val knownApps = listOf(
        SecureApp("Signal", "org.thoughtcrime.securesms"),
        SecureApp("Threema", "ch.threema.app"),
        SecureApp("Proton Mail", "ch.protonmail.android"),
        SecureApp("Tutanota", "de.tutao.tutanota"),
        SecureApp("FlowCrypt", "com.flowcrypt.email"),
    )

    fun isInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun checkAll(context: Context): List<Pair<SecureApp, Boolean>> {
        return knownApps.map { it to isInstalled(context, it.packageName) }
    }
}
