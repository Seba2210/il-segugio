package com.segugio.spike.privatespace

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R

/**
 * Guida a "Blocco Automatico" (vedi feedback utente): una funzione di
 * massima protezione specifica dei telefoni Samsung (One UI 6.1+), che
 * copre insieme sideloading, comandi USB, immagini malware e aggiornamenti
 * non ufficiali. Non esiste su telefoni di altri produttori: la guida lo
 * dichiara con chiarezza per non confondere chi non ha un Samsung.
 */
class AutoBlockerGuideActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_autoblocker_guide)

        findViewById<Button>(R.id.btnOpenAutoBlockerSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        }
    }
}
