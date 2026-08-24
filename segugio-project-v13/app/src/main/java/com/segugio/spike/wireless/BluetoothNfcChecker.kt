package com.segugio.spike.wireless

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.nfc.NfcAdapter
import android.os.Build

/**
 * Verifica lo stato di Bluetooth e NFC (vedi brief, sezione 13). Bluetooth
 * sempre attivo è superficie d'attacco non necessaria quando non in uso.
 *
 * Il rilevatore di tracker sconosciuti (tipo AirTag) è già nativo su
 * Android recenti: il Segugio non lo reimplementa, guida solo l'utente
 * alle impostazioni di sicurezza dove si trova di solito.
 *
 * NOTA (dalla revisione tecnica): BluetoothAdapter.getDefaultAdapter() è
 * deprecato da API 31 e su alcuni dispositivi/versioni può restituire null
 * anche quando il Bluetooth esiste; da API 31 il modo corretto è ottenere
 * l'adapter tramite BluetoothManager.
 */
object BluetoothNfcChecker {

    /** Restituisce null se lo stato non è verificabile (permesso mancante/non supportato). */
    fun isBluetoothEnabled(context: Context): Boolean? {
        return try {
            val adapter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                manager?.adapter
            } else {
                @Suppress("DEPRECATION")
                BluetoothAdapter.getDefaultAdapter()
            }
            adapter?.isEnabled
        } catch (e: SecurityException) {
            null
        }
    }

    fun isNfcEnabled(context: Context): Boolean? {
        return try {
            NfcAdapter.getDefaultAdapter(context)?.isEnabled
        } catch (e: SecurityException) {
            null
        }
    }
}
