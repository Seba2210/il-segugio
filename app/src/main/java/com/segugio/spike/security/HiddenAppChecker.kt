package com.segugio.spike.security

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Rileva app installate che NON hanno un'icona nel launcher (non compaiono
 * nel cassetto delle app). È una tecnica classica per nascondere uno
 * spyware, ma anche alcune app legittime funzionano così di proposito
 * (componenti in background, plugin, alcune app aziendali).
 *
 * NOTA DI ONESTÀ IMPORTANTE: questo controllo ha un rischio concreto di
 * falsi allarmi (esattamente come era già successo con "Impostazioni" nel
 * controllo overlay). Va presentato come "da verificare", non come
 * conferma di qualcosa di pericoloso - per questo lo teniamo a livello
 * WARNING (giallo), non CRITICAL (rosso), a differenza degli altri due
 * nuovi controlli di questa serie.
 */
object HiddenAppChecker {

    data class HiddenApp(val packageName: String, val appName: String)

    fun findHiddenApps(context: Context): List<HiddenApp> {
        val pm = context.packageManager

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchablePackages = pm.queryIntentActivities(launcherIntent, 0)
            .map { it.activityInfo.packageName }
            .toSet()

        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { app ->
                val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                !isSystem &&
                    app.packageName != context.packageName &&
                    app.packageName !in launchablePackages
            }
            .map { app ->
                HiddenApp(app.packageName, pm.getApplicationLabel(app).toString())
            }
    }
}
