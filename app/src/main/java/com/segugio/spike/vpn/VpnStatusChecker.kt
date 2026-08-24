package com.segugio.spike.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Verifica lo stato del tunnel VPN (vedi brief, sezione 9ter e specifica
 * tecnica sezione 11ter). Il Segugio non crea una propria VPN: consiglia
 * un provider esterno verificato e ne controlla solo lo stato.
 */
object VpnStatusChecker {

    fun isVpnActive(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }
}
