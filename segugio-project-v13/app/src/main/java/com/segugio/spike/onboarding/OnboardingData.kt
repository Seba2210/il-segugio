package com.segugio.spike.onboarding

import android.content.Context
import com.segugio.spike.R

/**
 * Dati per ciascuno dei 3 passi di onboarding, coerenti con la Sezione 2
 * del brief di progetto ("Permessi: richiesta progressiva").
 *
 * NOTA: originariamente erano 5 passi, includevano anche "Utilizzo delle
 * app" (Usage Access) e "Posizione approssimativa" (per anti IMSI-catcher).
 * Rimossi perché il codice richiedeva questi permessi ma non li usava mai
 * per nessuna funzione reale - richiedere un permesso sensibile senza uno
 * scopo funzionale è sia scorretto verso l'utente sia a rischio di rifiuto
 * da parte di Google Play ("permessi dichiarati ma inutilizzati").
 */
data class PermissionStep(
    val title: String,
    val phrase: String,
    val why: String,
    val wont: String
)

object OnboardingData {
    const val STEPS_COUNT = 3

    fun getSteps(context: Context): List<PermissionStep> = listOf(
        PermissionStep(
            title = context.getString(R.string.onboard_step1_title),
            phrase = context.getString(R.string.onboard_step1_phrase),
            why = context.getString(R.string.onboard_step1_why),
            wont = context.getString(R.string.onboard_step1_wont)
        ),
        PermissionStep(
            title = context.getString(R.string.onboard_step3_title),
            phrase = context.getString(R.string.onboard_step3_phrase),
            why = context.getString(R.string.onboard_step3_why),
            wont = context.getString(R.string.onboard_step3_wont)
        ),
        PermissionStep(
            title = context.getString(R.string.onboard_step5_title),
            phrase = context.getString(R.string.onboard_step5_phrase),
            why = context.getString(R.string.onboard_step5_why),
            wont = context.getString(R.string.onboard_step5_wont)
        ),
    )
}
