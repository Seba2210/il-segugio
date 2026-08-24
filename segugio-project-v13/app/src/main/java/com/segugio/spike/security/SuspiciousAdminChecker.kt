package com.segugio.spike.security

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * Rileva app di terze parti (non di sistema, non il Segugio stesso) che
 * hanno privilegi di amministratore del dispositivo. Un'app con questo
 * privilegio può bloccare il telefono o cancellarne i dati da remoto:
 * è un permesso raramente legittimo per un'app comune.
 *
 * NOTA DI ONESTÀ: su un telefono aziendale gestito con un MDM (Mobile
 * Device Management), è normale e legittimo che l'app di gestione
 * aziendale compaia qui. Non è automaticamente un segnale di spyware.
 */
object SuspiciousAdminChecker {

    data class SuspiciousAdmin(val packageName: String, val appName: String)

    fun findSuspiciousAdmins(context: Context): List<SuspiciousAdmin> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val pm = context.packageManager

        return dpm.activeAdmins
            ?.mapNotNull { admin ->
                val pkg = admin.packageName
                // Escludi il Device Admin di Segugio stesso
                if (pkg == context.packageName) return@mapNotNull null

                // Escludi app di sistema (es. Google, Samsung)
                val isSystem = try {
                    val info = pm.getPackageInfo(pkg, 0)
                    (info.applicationInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM)) != 0
                } catch (e: Exception) {
                    false
                }
                if (isSystem) return@mapNotNull null

                val appName = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (e: Exception) {
                    pkg
                }

                SuspiciousAdmin(pkg, appName)
            } ?: emptyList()
    }
}
