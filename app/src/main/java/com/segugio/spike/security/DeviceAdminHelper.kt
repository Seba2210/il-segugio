package com.segugio.spike.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R
import com.segugio.spike.SegugioDeviceAdminReceiver
import com.segugio.spike.common.SecureLog

/**
 * Gestisce l'attivazione del Device Admin e la protezione anti-forzatura
 * (vedi brief, sezione 10 - "Reset per tentativi di codice errato").
 *
 * Questa è una funzione GIÀ NATIVA di Android: non la reinventiamo, la
 * attiviamo e basta tramite l'API di sistema, spiegandola all'utente.
 */
object DeviceAdminHelper {

    /** Dopo questo numero di codici sbagliati di fila, Android cancella i dati da solo. */
    const val MAX_FAILED_ATTEMPTS = 10

    private fun adminComponent(context: Context) =
        ComponentName(context, SegugioDeviceAdminReceiver::class.java)

    fun isAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(adminComponent(context))
    }

    fun buildActivationIntent(context: Context): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "ATTENZIONE: se qualcuno sbaglia il codice di sblocco $MAX_FAILED_ATTEMPTS volte di " +
                    "fila, il Segugio farà cancellare TUTTO il telefono (foto, contatti, app, messaggi: " +
                    "un ripristino di fabbrica completo), non solo i dati dell'app Segugio. Assicurati " +
                    "di avere un backup di ciò che ti sta a cuore prima di attivare questa protezione."
            )
        }
    }

    /**
     * Attiva la protezione anti-forzatura: dopo MAX_FAILED_ATTEMPTS codici sbagliati,
     * Android esegue da solo un reset di sicurezza. Richiede il Device Admin già attivo.
     *
     * Restituisce true se attivata con successo, false se non è stato possibile
     * (l'app non deve mai chiudersi di colpo per questo: meglio segnalarlo con calma).
     */
    fun enableAntiForzatura(context: Context): Boolean {
        if (!isAdminActive(context)) return false
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            dpm.setMaximumFailedPasswordsForWipe(adminComponent(context), MAX_FAILED_ATTEMPTS)
            true
        } catch (e: SecurityException) {
            SecureLog.e("SegugioSpike", "Impossibile attivare anti-forzatura: ${e.message}")
            false
        }
    }

    fun isAntiForzaturaEnabled(context: Context): Boolean {
        if (!isAdminActive(context)) return false
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.getMaximumFailedPasswordsForWipe(adminComponent(context)) == MAX_FAILED_ATTEMPTS
    }

    /**
     * Disattiva la protezione anti-forzatura: azzera la soglia di tentativi
     * falliti, così il ripristino automatico non scatta più. L'app resta
     * amministratore del dispositivo (non chiediamo di nuovo il permesso di
     * sistema), in modo che l'utente possa riattivarla in un momento
     * successivo con un solo tocco, senza rifare tutta la procedura.
     *
     * Prima di questa funzione non esisteva un modo per annullare la
     * protezione una volta attivata dall'app - una volta premuto "Attiva",
     * il pulsante restava bloccato su "ATTIVA" per sempre.
     */
    fun disableAntiForzatura(context: Context): Boolean {
        if (!isAdminActive(context)) return false
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            dpm.setMaximumFailedPasswordsForWipe(adminComponent(context), 0)
            true
        } catch (e: SecurityException) {
            SecureLog.e("SegugioSpike", "Impossibile disattivare anti-forzatura: ${e.message}")
            false
        }
    }

    /**
     * Pre-avviso IN-APP, obbligatorio, prima di arrivare alla schermata di
     * sistema che attiva davvero il Device Admin. Non basta la spiegazione
     * di sistema (EXTRA_ADD_EXPLANATION) né una vignetta "non mostrare più":
     * questa azione porta a un ripristino di fabbrica automatico dopo
     * MAX_FAILED_ATTEMPTS codici sbagliati, quindi ogni volta che l'utente
     * arriva qui deve spuntare consapevolmente una casella prima di poter
     * proseguire. Il pulsante "Continua" resta disabilitato finché la
     * casella non è spuntata.
     */
    fun showPreActivationWarning(activity: AppCompatActivity, requestCode: Int) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(8))
        }
        val message = TextView(activity).apply {
            text = activity.getString(R.string.anti_forzatura_prewarning_message, MAX_FAILED_ATTEMPTS)
            textSize = 14f
            setPadding(0, 0, 0, dp(16))
        }
        val checkBox = CheckBox(activity).apply {
            text = activity.getString(R.string.anti_forzatura_prewarning_checkbox)
            textSize = 14f
        }
        container.addView(message)
        container.addView(checkBox)

        val dialog = AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.anti_forzatura_prewarning_title))
            .setView(container)
            .setPositiveButton(activity.getString(R.string.anti_forzatura_prewarning_continue), null)
            .setNegativeButton(activity.getString(R.string.result_cancel), null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.isEnabled = false
            checkBox.setOnCheckedChangeListener { _, isChecked -> positiveButton.isEnabled = isChecked }
            positiveButton.setOnClickListener {
                dialog.dismiss()
                @Suppress("DEPRECATION")
                activity.startActivityForResult(buildActivationIntent(activity), requestCode)
            }
        }
        dialog.show()
    }
}
