package com.segugio.spike.scan

/** Rappresenta un'app installata, così come la vede il Segugio durante la scansione. */
data class AppInfoLite(
    val packageName: String,
    val appName: String
)
