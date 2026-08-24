package com.segugio.spike.inactivity

import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore
import com.segugio.spike.security.DeviceAdminHelper

/**
 * Schermata di verifica proprietario dopo lunga inattività (vedi brief, sezione 6).
 *
 * NOTA IMPORTANTE SUI TEMPI: qui il timer è impostato a 60 secondi solo per
 * poterlo testare subito. Il brief raccomanda 3-5 minuti nella versione reale,
 * con un cuscinetto di 24 ore prima di un reset definitivo (non implementato
 * in questo spike: qui, allo scadere del tempo o con codice errato, ci
 * limitiamo a bloccare lo schermo - un'azione visibile e sicura - invece di
 * cancellare i dati, che richiede logica aggiuntiva di persistenza del
 * cuscinetto temporale, da costruire in un secondo momento).
 */
class OwnerVerificationActivity : AppCompatActivity() {

    private val countdownMillis = 60_000L // 60 secondi per il test - in produzione: 3-5 minuti
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_verification)

        // Volutamente non permettiamo di uscire da questa schermata con "indietro"
        // (gesto o tasto fisico): deve essere completata o scadere, non aggirata.
        onBackPressedDispatcher.addCallback(this) {
            // Non fare nulla: blocca l'uscita.
        }

        val txtCountdown = findViewById<TextView>(R.id.txtCountdown)
        val editCode = findViewById<EditText>(R.id.editCode)
        val txtError = findViewById<TextView>(R.id.txtError)
        val btnVerify = findViewById<Button>(R.id.btnVerify)

        val lockoutRemaining = LastSeenStore.getLockoutRemainingMillis(this)
        if (lockoutRemaining > 0) {
            editCode.isEnabled = false
            btnVerify.isEnabled = false
            val minutesLeft = (lockoutRemaining / 60_000) + 1
            txtError.text = getString(R.string.owner_verification_locked_out, minutesLeft)
            txtError.visibility = TextView.VISIBLE
            timer = object : CountDownTimer(lockoutRemaining, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    val seconds = (millisUntilFinished / 1000)
                    txtCountdown.text = String.format("%02d:%02d", seconds / 60, seconds % 60)
                }

                override fun onFinish() {
                    editCode.isEnabled = true
                    btnVerify.isEnabled = true
                    txtError.visibility = TextView.GONE
                }
            }.start()
            return
        }

        timer = object : CountDownTimer(countdownMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000)
                txtCountdown.text = String.format("%02d:%02d", seconds / 60, seconds % 60)
            }

            override fun onFinish() {
                handleTimeoutOrFailure(getString(R.string.owner_verification_reason_timeout))
            }
        }.start()

        btnVerify.setOnClickListener {
            val entered = editCode.text.toString()
            val expected = LastSeenStore.getOwnerCode(this)

            if (expected != null && entered == expected) {
                timer?.cancel()
                LastSeenStore.resetFailedAttempts(this)
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_owner_verification_success),
                    DiaryEntry.Tone.CALM
                )
                LastSeenStore.updateLastSeen(this)
                finish()
            } else {
                val remaining = LastSeenStore.recordFailedAttempt(this)
                if (remaining <= 0) {
                    handleTimeoutOrFailure(getString(R.string.owner_verification_reason_too_many_attempts))
                } else {
                    txtError.text = getString(R.string.owner_verification_wrong_code, remaining)
                    txtError.visibility = TextView.VISIBLE
                }
            }
        }
    }

    private fun handleTimeoutOrFailure(reason: String) {
        DiaryStore.addEntry(
            this,
            getString(R.string.diary_owner_verification_failed, reason),
            DiaryEntry.Tone.ALERT
        )
        if (DeviceAdminHelper.isAdminActive(this)) {
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
            dpm.lockNow()
        }
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }
}
