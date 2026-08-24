package com.segugio.spike.security

import android.content.Context
import android.content.pm.PackageManager

/**
 * Cerca app installate il cui nome pacchetto contiene marchi noti di
 * spyware "consumer" (venduti apertamente per il controllo del partner,
 * dei figli, ecc.), tipo mSpy, FlexiSPY, Cerberus.
 *
 * NOTA DI ONESTÀ IMPORTANTE (vedi anche il testo da mostrare in app):
 * questo è un controllo per NOME, quindi ha due limiti reali:
 * - Chi installa uno spyware spesso lo rinomina o lo camuffa da app
 *   innocua: l'assenza di corrispondenza qui NON significa "sei al sicuro".
 * - Non rileva spyware di livello militare/statale (es. Pegasus), che
 *   opera in modo completamente diverso e non lascia un'app visibile.
 * Serve a scoprire i casi più semplici e diffusi, non tutti i casi.
 */
object SpywareNameChecker {

    data class SuspiciousApp(val packageName: String, val appName: String)

    // Lista non esaustiva di frammenti di nomi pacchetto associati a
    // spyware commerciali noti e diffusi. Va aggiornata nel tempo.
    private val KNOWN_SPYWARE_FRAGMENTS = listOf(
        "mspy", "flexispy", "cerberus", "spyzie", "hoverwatch",
        "spyera", "trackview", "spyic", "eyezy", "ikeymonitor",
        "thetruthspy", "familyorbit", "mobistealth", "spyhuman",
        "xnspy", "highstermobile",
    )

    fun findSuspiciousApps(context: Context): List<SuspiciousApp> {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { app ->
                val pkgLower = app.packageName.lowercase()
                KNOWN_SPYWARE_FRAGMENTS.any { pkgLower.contains(it) }
            }
            .map { app ->
                SuspiciousApp(app.packageName, pm.getApplicationLabel(app).toString())
            }
    }
}
