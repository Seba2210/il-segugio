package com.segugio.spike.protection

import android.content.Context
import com.segugio.spike.comms.SecureAppsChecker
import com.segugio.spike.inactivity.LastSeenStore
import com.segugio.spike.security.DeviceAdminHelper
import com.segugio.spike.security.HiddenAppAcknowledgedStore
import com.segugio.spike.security.HiddenAppChecker
import com.segugio.spike.security.LockscreenChecker
import com.segugio.spike.security.PermissionMapAcknowledgedStore
import com.segugio.spike.security.PermissionMapChecker
import com.segugio.spike.security.PlayProtectChecker
import com.segugio.spike.security.SpywareNameChecker
import com.segugio.spike.security.SuspiciousAdminChecker
import com.segugio.spike.sideloading.SideloadingChecker
import com.segugio.spike.threats.AccessibilityChecker
import com.segugio.spike.threats.OverlayChecker
import com.segugio.spike.vpn.VpnStatusChecker
import com.segugio.spike.vpn.WifiSecurityChecker
import com.segugio.spike.wireless.KeyboardChecker
import com.segugio.spike.R

/**
 * Versione "leggera" del calcolo del livello di protezione: solo i conteggi
 * (quanti a posto/da verificare/critici), senza spiegazioni né pulsanti di
 * risoluzione - quelli restano in ProtectionScoreActivity, che ha bisogno
 * di un'Activity vera per aprire Impostazioni e dialoghi.
 *
 * Usato dal widget in home e dalla notifica persistente, che hanno bisogno
 * solo del riepilogo, non serve un'Activity per calcolarlo.
 *
 * NOTA PER CHI MANTIENE IL CODICE: questa logica va tenuta allineata a
 * mano con ProtectionScoreActivity.computeChecks() - se aggiungi/togli un
 * controllo là, aggiornalo anche qui.
 */
object ProtectionStatusCalculator {

    enum class OverallLevel { OK, WARNING, CRITICAL }

    data class Summary(
        val okCount: Int,
        val warningCount: Int,
        val criticalCount: Int,
        val issueTitles: List<String> = emptyList()
    ) {
        val overallLevel: OverallLevel
            get() = when {
                criticalCount > 0 -> OverallLevel.CRITICAL
                warningCount > 0 -> OverallLevel.WARNING
                else -> OverallLevel.OK
            }
        val totalIssues: Int get() = warningCount + criticalCount
    }

    fun compute(context: Context): Summary {
        var ok = 0
        var warning = 0
        var critical = 0
        val issueTitles = mutableListOf<String>()

        fun add(isOk: Boolean, title: String, isCriticalIfNot: Boolean = false) {
            when {
                isOk -> ok++
                isCriticalIfNot -> { critical++; issueTitles += title }
                else -> { warning++; issueTitles += title }
            }
        }

        add(LockscreenChecker.isLockscreenSecure(context), context.getString(R.string.check_lockscreen_title))
        add(DeviceAdminHelper.isAntiForzaturaEnabled(context), context.getString(R.string.check_anti_forzatura_title))
        add(LastSeenStore.hasOwnerCode(context), context.getString(R.string.check_owner_code_title))
        add(
            AccessibilityChecker.getEnabledServices(context).isEmpty(),
            context.getString(R.string.check_accessibility_title),
            isCriticalIfNot = true
        )
        add(OverlayChecker.getAppsWithOverlayPermission(context).isEmpty(), context.getString(R.string.check_overlay_title))
        add(
            !SideloadingChecker.isAdbEnabled(context) && !SideloadingChecker.isDeveloperOptionsEnabled(context),
            context.getString(R.string.check_adb_title)
        )
        add(KeyboardChecker.isCurrentKeyboardTrusted(context), context.getString(R.string.check_keyboard_title))

        val wifiStatus = WifiSecurityChecker.checkCurrentWifi(context)
        val vpnActive = VpnStatusChecker.isVpnActive(context)
        add(
            wifiStatus != WifiSecurityChecker.WifiStatus.OPEN_NETWORK || vpnActive,
            context.getString(R.string.check_network_title)
        )

        add(SecureAppsChecker.checkAll(context).any { it.second }, context.getString(R.string.check_secure_comms_title))
        add(
            PlayProtectChecker.hasGooglePlayServices(context) && PlayProtectChecker.isPlayProtectEnabled(context),
            context.getString(R.string.check_play_protect_title)
        )
        val acknowledgedPermissionApps = PermissionMapAcknowledgedStore.getAcknowledged(context)
        add(
            PermissionMapChecker.getPermissionMap(context, acknowledgedPermissionApps).isEmpty(),
            context.getString(R.string.check_permission_map_title)
        )
        add(
            SpywareNameChecker.findSuspiciousApps(context).isEmpty(),
            context.getString(R.string.check_spyware_title),
            isCriticalIfNot = true
        )
        val acknowledgedHidden = HiddenAppAcknowledgedStore.getAcknowledged(context)
        add(
            HiddenAppChecker.findHiddenApps(context).none { it.packageName !in acknowledgedHidden },
            context.getString(R.string.check_hidden_apps_title)
        )
        add(
            SuspiciousAdminChecker.findSuspiciousAdmins(context).isEmpty(),
            context.getString(R.string.check_suspicious_admin_title),
            isCriticalIfNot = true
        )

        return Summary(ok, warning, critical, issueTitles)
    }
}
