package com.segugio.spike.sideloading

import android.content.Context
import android.provider.Settings

/**
 * Verifica lo stato di Debug USB/ADB e delle Opzioni Sviluppatore (vedi
 * brief, sezione 11 - Sideloading APK e Debug USB/ADB).
 *
 * Nota tecnica: la vecchia impostazione globale "origini sconosciute"
 * (INSTALL_NON_MARKET_APPS) è ormai gestita per-app da Android 8+, quindi
 * non esiste più un unico interruttore globale da leggere in modo
 * affidabile. Qui ci concentriamo su ADB e Opzioni Sviluppatore, che
 * restano interruttori globali leggibili.
 */
object SideloadingChecker {

    fun isAdbEnabled(context: Context): Boolean {
        return Settings.Global.getInt(
            context.contentResolver, Settings.Global.ADB_ENABLED, 0
        ) == 1
    }

    fun isDeveloperOptionsEnabled(context: Context): Boolean {
        return Settings.Global.getInt(
            context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0
        ) == 1
    }
}
