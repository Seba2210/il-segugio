package com.segugio.spike.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build

/**
 * Verifica se la rete Wi-Fi a cui sei connesso è protetta da password o
 * aperta (vedi brief, sezione 9ter e specifica tecnica 11ter). Una rete
 * aperta è tipica di bar, aeroporti, stazioni: chiunque nelle vicinanze
 * potrebbe vedere il traffico non protetto da altre app.
 *
 * NOTA (dalla revisione tecnica): su Android 12+ (API 31) usiamo
 * WifiInfo.currentSecurityType, un'informazione che il sistema fornisce
 * direttamente - più affidabile del confronto manuale con scanResults, che
 * può fallire se la scansione è vuota/non aggiornata o l'SSID è nascosto.
 * Sulle versioni precedenti (29-30) resta il confronto con scanResults,
 * che è l'unico modo disponibile su quelle API.
 */
object WifiSecurityChecker {

    enum class WifiStatus { NOT_CONNECTED, OPEN_NETWORK, SECURED_NETWORK, UNKNOWN }

    fun checkCurrentWifi(context: Context): WifiStatus {
        val connMgr = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return WifiStatus.UNKNOWN
        val wifiManager = context.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return WifiStatus.UNKNOWN

        val activeNetwork = connMgr.activeNetwork ?: return WifiStatus.NOT_CONNECTED
        val caps = connMgr.getNetworkCapabilities(activeNetwork) ?: return WifiStatus.NOT_CONNECTED

        if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return WifiStatus.NOT_CONNECTED
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                when (wifiManager.connectionInfo.currentSecurityType) {
                    WifiInfo.SECURITY_TYPE_OPEN, WifiInfo.SECURITY_TYPE_OWE -> WifiStatus.OPEN_NETWORK
                    else -> WifiStatus.SECURED_NETWORK
                }
            } else {
                val connectionInfo = wifiManager.connectionInfo
                if (connectionInfo == null || connectionInfo.networkId == -1) {
                    return WifiStatus.NOT_CONNECTED
                }
                val currentSsid = connectionInfo.ssid?.trim('"')
                val matching = wifiManager.scanResults.firstOrNull { it.SSID == currentSsid }
                when {
                    matching == null -> WifiStatus.UNKNOWN
                    matching.capabilities.contains("WPA") || matching.capabilities.contains("RSN") ->
                        WifiStatus.SECURED_NETWORK
                    else -> WifiStatus.OPEN_NETWORK
                }
            }
        } catch (e: SecurityException) {
            WifiStatus.UNKNOWN
        }
    }
}
