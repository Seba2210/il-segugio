package com.segugio.spike.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.segugio.spike.R

/**
 * Un singolo passo dell'onboarding (uno dei 3 permessi).
 * L'indice del passo determina quale azione reale eseguire quando
 * l'utente tocca "Consenti".
 *
 * NOTA: erano 5 passi, ne restano 3. Rimossi "Usage Access" e "Posizione
 * approssimativa" perché il codice richiedeva questi permessi ma non li
 * usava mai per nessuna funzione reale (vedi commento in OnboardingData.kt).
 */
class OnboardingStepFragment : Fragment(R.layout.fragment_onboarding_step) {

    private var stepIndex: Int = 0

    // Deve essere registrato incondizionatamente durante la costruzione del
    // fragment (non dentro un click listener), altrimenti Android lancia
    // un'eccezione se il fragment ha già superato lo stato STARTED.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            // Concesso o negato, il Segugio non blocca l'utente: si prosegue
            // comunque. Se negato, resta la via delle Impostazioni più avanti.
            (activity as? OnboardingActivity)?.goToNextStep()
        }

    companion object {
        private const val ARG_INDEX = "arg_index"
        private const val PREFS_NAME = "segugio_onboarding"
        private const val KEY_NOTIF_ASKED_ONCE = "notif_permission_asked_once"

        fun newInstance(index: Int): OnboardingStepFragment {
            val f = OnboardingStepFragment()
            f.arguments = Bundle().apply { putInt(ARG_INDEX, index) }
            return f
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        stepIndex = arguments?.getInt(ARG_INDEX) ?: 0
        val data = OnboardingData.getSteps(requireContext())[stepIndex]
        val total = OnboardingData.STEPS_COUNT

        view.findViewById<TextView>(R.id.txtStepCounter).text =
            getString(R.string.onboard_step_counter, stepIndex + 1, total)
        view.findViewById<TextView>(R.id.txtTitle).text = data.title
        view.findViewById<TextView>(R.id.txtPhrase).text = "\u201c${data.phrase}\u201d"
        view.findViewById<TextView>(R.id.txtWhy).text = data.why
        view.findViewById<TextView>(R.id.txtWont).text = data.wont

        view.findViewById<Button>(R.id.btnGrant).setOnClickListener {
            performRealAction()
        }
        view.findViewById<Button>(R.id.btnSkip).setOnClickListener {
            (activity as? OnboardingActivity)?.goToNextStep()
        }
    }

    /**
     * Ogni passo corrisponde a un'azione tecnica reale e diversa, coerente
     * con la specifica tecnica Android.
     */
    private fun performRealAction() {
        when (stepIndex) {
            0 -> {
                // Passo 1: Lista app installate - nessun permesso runtime necessario su questa versione
                (activity as? OnboardingActivity)?.goToNextStep()
            }
            1 -> requestNotificationPermission()
            2 -> {
                // Passo 3: Analisi approfondita - nessuna azione automatica, solo conferma
                (activity as? OnboardingActivity)?.finishOnboarding()
            }
        }
    }

    /**
     * Notifiche del Segugio (Passo 2). Prima di Android 13 il permesso è
     * concesso automaticamente all'installazione, quindi non c'è nulla da
     * chiedere. Da Android 13 in poi va richiesto con il vero dialogo di
     * sistema (non basta aprire le Impostazioni: quello non fa comparire
     * il popup "Consenti/Nega").
     *
     * Se il permesso è già stato negato una volta e l'utente lo ha negato
     * in modo permanente (il sistema non mostrerebbe più il dialogo),
     * l'unica via che gli resta è la schermata Impostazioni: lo portiamo
     * lì direttamente invece di richiamare un dialogo che non apparirebbe.
     */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            (activity as? OnboardingActivity)?.goToNextStep()
            return
        }

        val alreadyGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (alreadyGranted) {
            (activity as? OnboardingActivity)?.goToNextStep()
            return
        }

        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val askedBefore = prefs.getBoolean(KEY_NOTIF_ASKED_ONCE, false)
        val canShowDialog = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

        if (askedBefore && !canShowDialog) {
            // Negazione permanente: il dialogo di sistema non ricomparirebbe più.
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
                }
            )
            (activity as? OnboardingActivity)?.goToNextStep()
            return
        }

        prefs.edit().putBoolean(KEY_NOTIF_ASKED_ONCE, true).apply()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
