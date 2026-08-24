package com.segugio.spike.common

import android.util.Log
import com.segugio.spike.BuildConfig

/**
 * Log visibili solo nelle build di debug. In un'app di sicurezza, anche
 * log innocui non devono comparire nella build che arriva agli utenti:
 * meglio l'abitudine pulita, anche se il contenuto attuale non è sensibile.
 */
object SecureLog {
    fun d(tag: String, msg: String) {
        if (BuildConfig.DEBUG) Log.d(tag, msg)
    }

    fun e(tag: String, msg: String, tr: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            if (tr != null) Log.e(tag, msg, tr) else Log.e(tag, msg)
        }
    }
}
