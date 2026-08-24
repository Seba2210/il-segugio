package com.segugio.spike.diary

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.segugio.spike.R
import com.segugio.spike.billing.BillingHelper
import com.segugio.spike.billing.SegugioPlusActivity

/**
 * Il diario contiene metadati sensibili (quali app hai installato, se hai
 * la VPN attiva, se usi Signal/Threema...): prima di mostrarlo, chiediamo
 * conferma con impronta/PIN del telefono (dalla revisione di sicurezza).
 *
 * Questa protezione è a livello di interfaccia, non di storage: il
 * diario resta sempre scrivibile in background (promemoria, avviso USB,
 * verifica dopo riavvio) - solo la LETTURA a schermo richiede conferma.
 *
 * Se il dispositivo non ha nessun blocco schermo/biometria impostato,
 * mostriamo il diario direttamente: non possiamo imporre una protezione
 * che il telefono stesso non supporta.
 */
class DiaryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diary)

        val biometricManager = BiometricManager.from(this)
        val canAuthenticate = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )

        if (canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS) {
            requestAuthentication()
        } else {
            // Nessun blocco schermo/biometria disponibile: mostriamo il
            // diario direttamente, non possiamo bloccare ciò che il
            // telefono stesso non supporta.
            showDiaryContent()
        }
    }

    private fun requestAuthentication() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    showDiaryContent()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Annullato o troppi errori: usciamo senza mostrare nulla.
                    finish()
                }
            }
        )

        @Suppress("DEPRECATION")
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Apri il diario")
            .setSubtitle("Conferma che sei tu per leggere il diario del Segugio")
            .setDeviceCredentialAllowed(true)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    private fun showDiaryContent() {
        val entries = DiaryStore.getEntries(this)
        val listView = findViewById<ListView>(R.id.listDiary)
        val txtEmpty = findViewById<TextView>(R.id.txtEmpty)

        if (entries.isEmpty()) {
            txtEmpty.visibility = TextView.VISIBLE
            listView.visibility = ListView.GONE
        } else {
            listView.adapter = DiaryAdapter(this, entries)
        }

        findViewById<Button>(R.id.btnExportPdf).setOnClickListener {
            exportPdf()
        }
    }

    /**
     * Esportazione PDF (Segugio Plus: comodità, non sicurezza - il diario
     * resta leggibile gratis nell'app). Genera il file in cache e lo apre
     * subito con il selettore di condivisione di Android, così l'utente
     * decide lui dove mandarlo (email, un'altra app, salvarlo).
     */
    private fun exportPdf() {
        if (!BillingHelper.isPlusUnlocked(this)) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.plus_title))
                .setMessage(getString(R.string.plus_required_message))
                .setPositiveButton(getString(R.string.plus_required_cta)) { _, _ ->
                    startActivity(Intent(this, SegugioPlusActivity::class.java))
                }
                .setNegativeButton(getString(R.string.result_cancel), null)
                .show()
            return
        }

        val entries = DiaryStore.getEntries(this)
        if (entries.isEmpty()) {
            Toast.makeText(this, getString(R.string.diary_export_empty), Toast.LENGTH_SHORT).show()
            return
        }

        // Il diario nell'app è cifrato (Keystore), ma il PDF esportato NO:
        // una volta uscito dal Segugio va dove lo manda l'utente (email,
        // chat, salvato sul telefono) in chiaro. Lo avvisiamo sempre,
        // prima di generarlo, non solo la prima volta - la destinazione
        // cambia ogni volta.
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.diary_export_unencrypted_title))
            .setMessage(getString(R.string.diary_export_unencrypted_message))
            .setPositiveButton(getString(R.string.diary_export_unencrypted_continue)) { _, _ ->
                generateAndSharePdf(entries)
            }
            .setNegativeButton(getString(R.string.result_cancel), null)
            .show()
    }

    private fun generateAndSharePdf(entries: List<DiaryEntry>) {
        try {
            val file = DiaryPdfExporter.export(this, entries)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.diary_export_share_title)))
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.diary_export_error), Toast.LENGTH_LONG).show()
        }
    }
}
