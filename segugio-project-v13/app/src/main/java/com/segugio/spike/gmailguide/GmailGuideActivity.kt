package com.segugio.spike.gmailguide

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R
import com.segugio.spike.comms.SecureAppsChecker

/**
 * Guida passo-passo per rendere più sicura Gmail (vedi brief, sezione 9ter).
 * Livello 1 (Modalità riservata) e Livello 2 (PGP con FlowCrypt), con la
 * differenza tra i due sempre dichiarata con chiarezza.
 */
class GmailGuideActivity : AppCompatActivity() {

    private val flowCryptPackage = "com.flowcrypt.email"
    private val gmailPackage = "com.google.android.gm"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gmail_guide)

        findViewById<Button>(R.id.btnOpenGmail).setOnClickListener {
            openAppOrStore(gmailPackage)
        }

        val flowCryptInstalled = SecureAppsChecker.isInstalled(this, flowCryptPackage)
        findViewById<TextView>(R.id.txtFlowCryptStatus).text = if (flowCryptInstalled) {
            getString(R.string.gmail_flowcrypt_installed)
        } else {
            getString(R.string.gmail_flowcrypt_not_installed)
        }

        findViewById<Button>(R.id.btnFlowCryptAction).apply {
            text = if (flowCryptInstalled) getString(R.string.gmail_open_flowcrypt) else getString(R.string.gmail_go_play_store_flowcrypt)
            setOnClickListener { openAppOrStore(flowCryptPackage) }
        }
    }

    private fun openAppOrStore(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (e: android.content.ActivityNotFoundException) {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    )
                )
            }
        }
    }
}
