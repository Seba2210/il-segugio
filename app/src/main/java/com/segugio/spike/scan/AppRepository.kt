package com.segugio.spike.scan

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Legge l'elenco delle app "visibili" sul telefono (quelle con un'icona nel
 * launcher, come le vede l'utente). Usiamo questo approccio - invece di
 * PackageManager.getInstalledApplications() - perché non richiede permessi
 * speciali né dichiarazioni <queries> aggiuntive nel Manifest: è lo stesso
 * meccanismo standard usato dal launcher di sistema per mostrare le app.
 */
object AppRepository {

    fun getVisibleApps(context: Context): List<AppInfoLite> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

        return resolveInfos
            .map { resolveInfo ->
                AppInfoLite(
                    packageName = resolveInfo.activityInfo.packageName,
                    appName = resolveInfo.loadLabel(pm).toString()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }
}
