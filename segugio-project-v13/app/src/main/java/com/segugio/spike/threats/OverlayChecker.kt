package com.segugio.spike.threats

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import com.segugio.spike.scan.AppRepository

/**
 * Rileva app con permesso di disegnare sopra le altre app (vedi brief,
 * sezione 10). Usato dagli attacchi overlay/tapjacking per mostrare uno
 * schermo finto sopra quello vero (es. una finta pagina di login).
 *
 * NOTA IMPORTANTE: le app di sistema (quelle già presenti sul telefono di
 * fabbrica, come "Impostazioni") vengono escluse dal controllo. Non sono
 * installate da nessuno: hanno questo permesso per motivi tecnici legittimi
 * (es. mostrare finestre di sistema), e segnalarle creerebbe solo falsi
 * allarmi inutili e confusione, contro lo spirito calmo del Segugio.
 */
object OverlayChecker {

    data class OverlayApp(val appName: String, val packageName: String)

    fun getAppsWithOverlayPermission(context: Context): List<OverlayApp> {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val pm = context.packageManager

        return AppRepository.getVisibleApps(context)
            .filter { app -> app.packageName != context.packageName }
            .filter { app ->
                try {
                    val appInfo = pm.getApplicationInfo(app.packageName, 0)
                    val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    !isSystemApp
                } catch (e: Exception) {
                    false
                }
            }
            .filter { app ->
                try {
                    val uid = pm.getApplicationInfo(app.packageName, 0).uid
                    val mode = appOps.checkOpNoThrow(
                        AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                        uid,
                        app.packageName
                    )
                    mode == AppOpsManager.MODE_ALLOWED
                } catch (e: Exception) {
                    false
                }
            }
            .map { OverlayApp(it.appName, it.packageName) }
    }
}
