package com.segugio.spike.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.segugio.spike.R

/**
 * Fotografa quali app di terze parti (non di sistema) hanno permessi
 * "pericolosi" (SMS, microfono, camera, posizione, contatti, storage).
 * L'utente merita di vedere questa mappa completa in un colpo d'occhio,
 * invece di doverla ricostruire app per app dentro le Impostazioni.
 *
 * NOTA (bug corretto): su un telefono vero, QUALCHE app con un permesso
 * pericoloso concesso c'è sempre (la fotocamera ha bisogno della camera,
 * WhatsApp di microfono/contatti, ecc.) - senza un modo per l'utente di
 * dire "questa la riconosco, è legittima", questo controllo restava
 * sempre giallo per sempre, anche dopo aver rivisto le app in
 * Impostazioni. Stesso problema già risolto per HiddenAppChecker, stessa
 * soluzione: PermissionMapAcknowledgedStore.
 */
object PermissionMapChecker {

    data class PermissionSummary(
        val permission: String,
        val label: String,
        val appCount: Int,
        val apps: List<String> // nomi delle app, al massimo 3 mostrati
    )

    data class AppPermissionHolder(
        val packageName: String,
        val appName: String,
        val permissionLabels: List<String>
    )

    private val PERMISSIONS_TO_CHECK = listOf(
        android.Manifest.permission.READ_SMS to R.string.perm_read_sms,
        android.Manifest.permission.SEND_SMS to R.string.perm_send_sms,
        android.Manifest.permission.RECORD_AUDIO to R.string.perm_record_audio,
        android.Manifest.permission.CAMERA to R.string.perm_camera,
        android.Manifest.permission.ACCESS_FINE_LOCATION to R.string.perm_fine_location,
        android.Manifest.permission.READ_CONTACTS to R.string.perm_contacts,
        android.Manifest.permission.READ_PHONE_STATE to R.string.perm_phone_state,
        android.Manifest.permission.READ_EXTERNAL_STORAGE to R.string.perm_storage,
    )

    /** Ogni app di terze parti con almeno un permesso pericoloso concesso, e quali. */
    fun getAppsWithDangerousPermissions(context: Context): List<AppPermissionHolder> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)

        return packages.mapNotNull { pkg ->
            val isSystem = (pkg.applicationInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM)) != 0
            if (isSystem) return@mapNotNull null

            val requested = pkg.requestedPermissions ?: return@mapNotNull null
            val granted = pkg.requestedPermissionsFlags ?: IntArray(0)

            val heldLabels = PERMISSIONS_TO_CHECK.mapNotNull { (perm, labelRes) ->
                val index = requested.indexOf(perm)
                if (index == -1) return@mapNotNull null
                // REQUESTED_PERMISSION_GRANTED = 2 (costante storica di PackageInfo)
                if ((granted.getOrNull(index)?.and(2) ?: 0) == 0) return@mapNotNull null
                context.getString(labelRes)
            }

            if (heldLabels.isEmpty()) return@mapNotNull null

            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            AppPermissionHolder(
                packageName = pkg.packageName,
                appName = pm.getApplicationLabel(appInfo).toString(),
                permissionLabels = heldLabels
            )
        }
    }

    /**
     * Riepilogo per permesso (per la vista principale), escludendo le app
     * che l'utente ha già riconosciuto come legittime - altrimenti il
     * controllo resterebbe giallo per sempre (vedi nota sopra).
     */
    fun getPermissionMap(context: Context, excludingAcknowledged: Set<String> = emptySet()): List<PermissionSummary> {
        val holders = getAppsWithDangerousPermissions(context)
            .filter { it.packageName !in excludingAcknowledged }

        return PERMISSIONS_TO_CHECK.mapNotNull { (perm, labelRes) ->
            val label = context.getString(labelRes)
            val matching = holders.filter { label in it.permissionLabels }
            if (matching.isEmpty()) return@mapNotNull null

            PermissionSummary(
                permission = perm,
                label = label,
                appCount = matching.size,
                apps = matching.take(3).map { it.appName }
            )
        }
    }
}
