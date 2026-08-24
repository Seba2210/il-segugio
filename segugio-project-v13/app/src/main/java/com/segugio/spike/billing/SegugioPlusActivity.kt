package com.segugio.spike.billing

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R

/**
 * Schermata "Segugio Plus": qui e SOLO qui si parla di acquisto. Tutte le
 * altre schermate dell'app restano gratis senza mai menzionare denaro -
 * coerente con la scelta "la sicurezza non si paga mai".
 */
class SegugioPlusActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_segugio_plus)

        BillingHelper.initialize(this)

        val txtPrice = findViewById<TextView>(R.id.txtPlusPrice)
        val btnPurchase = findViewById<Button>(R.id.btnPlusPurchase)
        val btnRestore = findViewById<Button>(R.id.btnPlusRestore)
        val btnNoThanks = findViewById<Button>(R.id.btnPlusNoThanks)

        updateUiForEntitlement()

        btnPurchase.setOnClickListener {
            BillingHelper.launchPurchaseFlow(this) { errorMessage ->
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
        }

        btnRestore.setOnClickListener {
            Toast.makeText(this, getString(R.string.plus_restoring), Toast.LENGTH_SHORT).show()
            BillingHelper.refreshEntitlement { unlocked ->
                runOnUiThread {
                    updateUiForEntitlement()
                    val message = if (unlocked) getString(R.string.plus_restored)
                    else getString(R.string.plus_nothing_to_restore)
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }

        btnNoThanks.setOnClickListener { finish() }

        // Se il prezzo reale non arriva entro un attimo (prima connessione lenta,
        // o il prodotto non è ancora configurato in Play Console), resta comunque
        // visibile un prezzo indicativo invece di un campo vuoto.
        txtPrice.text = getString(R.string.plus_price_fallback)
    }

    override fun onResume() {
        super.onResume()
        BillingHelper.addEntitlementListener(::onEntitlementChanged)
    }

    override fun onPause() {
        super.onPause()
        BillingHelper.removeEntitlementListener(::onEntitlementChanged)
    }

    private fun onEntitlementChanged(unlocked: Boolean) {
        runOnUiThread { updateUiForEntitlement() }
    }

    private fun updateUiForEntitlement() {
        val unlocked = BillingHelper.isPlusUnlocked(this)
        val btnPurchase = findViewById<Button>(R.id.btnPlusPurchase)
        val btnRestore = findViewById<Button>(R.id.btnPlusRestore)

        if (unlocked) {
            btnPurchase.text = getString(R.string.plus_already_active)
            btnPurchase.isEnabled = false
            btnRestore.visibility = Button.GONE
        } else {
            btnPurchase.text = getString(R.string.plus_cta)
            btnPurchase.isEnabled = true
            btnRestore.visibility = Button.VISIBLE
        }
    }
}
