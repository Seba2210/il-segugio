package com.segugio.spike.common

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Selettore di lingua dentro l'app, utile soprattutto per provare le
 * traduzioni senza dover cambiare la lingua di tutto il telefono.
 *
 * Usa il meccanismo nativo di AppCompat (setApplicationLocales), non uno
 * fatto in casa: Android/AppCompat si occupa da solo di salvare la scelta
 * e riapplicarla ad ogni riavvio dell'app - non serve nostro codice per
 * "ricordarla". Su Android 13+ questa stessa scelta è visibile e
 * modificabile anche da Impostazioni di sistema > App > Segugio Spike >
 * Lingua, grazie al locales_config.xml collegato nel Manifest.
 */
object LanguageHelper {

    // Codice lingua a "" significa "segui la lingua del telefono" (nessuna sovrascrittura).
    private val LANGUAGES = listOf(
        "" to "Segui il telefono / Follow phone / Seguir el teléfono",
        "it" to "Italiano",
        "en" to "English",
        "es" to "Español",
        "de" to "Deutsch",
        "pt" to "Português",
        "fr" to "Français",
    )

    fun showLanguagePicker(activity: AppCompatActivity) {
        val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val currentCode = LANGUAGES.map { it.first }.firstOrNull { it == currentTag } ?: ""
        val selectedIndex = LANGUAGES.indexOfFirst { it.first == currentCode }.coerceAtLeast(0)

        val labels = LANGUAGES.map { it.second }.toTypedArray()

        AlertDialog.Builder(activity)
            .setTitle("Lingua / Language / Idioma")
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                val chosenCode = LANGUAGES[which].first
                val locales = if (chosenCode.isEmpty()) {
                    LocaleListCompat.getEmptyLocaleList()
                } else {
                    LocaleListCompat.forLanguageTags(chosenCode)
                }
                AppCompatDelegate.setApplicationLocales(locales)
                dialog.dismiss()
                // Il cambio lingua richiede che le Activity vengano ricreate:
                // AppCompatDelegate lo fa da solo per quella corrente.
            }
            .setNegativeButton("Chiudi / Close / Cerrar", null)
            .show()
    }
}
