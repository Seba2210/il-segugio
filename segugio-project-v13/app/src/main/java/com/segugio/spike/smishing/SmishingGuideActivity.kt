package com.segugio.spike.smishing

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R

/**
 * Contenuto puramente educativo su smishing e QR code malevoli (vedi
 * brief, sezione 15). Nessuna analisi automatica dei messaggi dell'utente:
 * solo pattern generali di riconoscimento, per rispetto della privacy.
 */
class SmishingGuideActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_smishing_guide)
    }
}
