package com.segugio.spike.protection

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.segugio.spike.R
import com.segugio.spike.billing.BillingHelper
import com.segugio.spike.billing.SegugioPlusActivity
import com.segugio.spike.comms.SecureAppsChecker
import com.segugio.spike.inactivity.LastSeenStore
import com.segugio.spike.privatespace.AutoBlockerGuideActivity
import com.segugio.spike.privatespace.BackupGuideActivity
import com.segugio.spike.privatespace.PrivateSpaceGuideActivity
import com.segugio.spike.reminder.ReminderScheduler
import com.segugio.spike.security.DeviceAdminHelper
import com.segugio.spike.security.HiddenAppAcknowledgedStore
import com.segugio.spike.security.HiddenAppChecker
import com.segugio.spike.security.LockscreenChecker
import com.segugio.spike.security.PermissionMapAcknowledgedStore
import com.segugio.spike.security.PermissionMapChecker
import com.segugio.spike.security.PlayProtectChecker
import com.segugio.spike.security.RootChecker
import com.segugio.spike.security.SpywareNameChecker
import com.segugio.spike.security.SuspiciousAdminChecker
import com.segugio.spike.sideloading.NativeSettingsGuide
import com.segugio.spike.sideloading.SideloadingChecker
import com.segugio.spike.threats.AccessibilityChecker
import com.segugio.spike.threats.OverlayChecker
import com.segugio.spike.vpn.VpnStatusChecker
import com.segugio.spike.vpn.WifiSecurityChecker
import com.segugio.spike.wireless.KeyboardChecker

/**
 * Riepilogo del livello di protezione, a semaforo (Verde/Giallo/Rosso),
 * non a percentuale: una percentuale unica darebbe un falso senso di
 * sicurezza. Ogni voce è valutata per conto suo, con la sua gravità,
 * una spiegazione, la conseguenza di non risolverla, e un pulsante
 * "Risolvi" che porta DIRETTAMENTE all'azione giusta.
 *
 * La schermata si ricalcola da sola ogni volta che si torna qui (onResume),
 * così il pulsante "Risolvi" ha un senso: dopo aver sistemato qualcosa in
 * Impostazioni e essere tornati indietro, il semaforo si aggiorna da solo.
 */
class ProtectionScoreActivity : AppCompatActivity() {

    enum class Level { OK, WARNING, CRITICAL }

    private data class CheckResult(
        val title: String,
        val level: Level,
        val explanation: String,
        val consequence: String,
        val resolveAction: (() -> Unit)? = null,
        // true per i controlli che Android non permette di verificare in
        // automatico, dove ci fidiamo della parola dell'utente: va reso
        // visibile anche quando il semaforo è verde, altrimenti sembra un
        // controllo verificato per davvero come tutti gli altri.
        val selfCertified: Boolean = false
    )

    private val deviceAdminRequestCode = 3001
    private val scanReminderPermissionRequestCode = 3002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_protection_score)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        // Banner fisso e sempre visibile se il dispositivo risulta rootato:
        // a differenza degli altri controlli, qui una singola riga nella
        // lista non basta, perché il root rende inaffidabile la cifratura
        // di TUTTI gli altri controlli (vedi RootChecker.kt).
        findViewById<LinearLayout>(R.id.containerRootBanner).visibility =
            if (RootChecker.isDeviceRooted(this)) LinearLayout.VISIBLE else LinearLayout.GONE

        val results = computeChecks()
        val criticalCount = results.count { it.level == Level.CRITICAL }
        val warningCount = results.count { it.level == Level.WARNING }
        val okCount = results.count { it.level == Level.OK }

        findViewById<TextView>(R.id.txtScorePercent).text = when {
            criticalCount > 0 -> "🔴"
            warningCount > 0 -> "🟡"
            else -> "🟢"
        }
        findViewById<TextView>(R.id.txtScoreSummary).text =
            getString(R.string.score_summary, okCount, warningCount, criticalCount)

        val checklistContainer = findViewById<LinearLayout>(R.id.containerChecklist)
        checklistContainer.removeAllViews()
        results.forEach { result -> checklistContainer.addView(buildRow(result)) }

        val recommendationsContainer = findViewById<LinearLayout>(R.id.containerRecommendations)
        recommendationsContainer.removeAllViews()
        recommendations().forEach { rec -> recommendationsContainer.addView(buildRow(rec)) }

        // Registriamo lo stato di oggi nello storico: gratis da registrare,
        // solo la vista "andamento nel tempo" qui sotto è dietro Plus.
        val overallLevel = when {
            criticalCount > 0 -> ProtectionStatusCalculator.OverallLevel.CRITICAL
            warningCount > 0 -> ProtectionStatusCalculator.OverallLevel.WARNING
            else -> ProtectionStatusCalculator.OverallLevel.OK
        }
        ProtectionScoreHistoryStore.recordToday(this, overallLevel)
        updateHistorySection()
    }

    /**
     * Sezione "Andamento nel tempo" (Segugio Plus): un pallino colorato al
     * giorno, stesso semaforo usato ovunque - niente numeri o percentuali,
     * coerente con tutto il resto della schermata.
     */
    private fun updateHistorySection() {
        val locked = findViewById<LinearLayout>(R.id.containerHistoryLocked)
        val scrollDots = findViewById<HorizontalScrollView>(R.id.scrollHistoryDots)
        val dotsContainer = findViewById<LinearLayout>(R.id.containerHistoryDots)

        if (!BillingHelper.isPlusUnlocked(this)) {
            locked.visibility = LinearLayout.VISIBLE
            scrollDots.visibility = HorizontalScrollView.GONE
            findViewById<Button>(R.id.btnHistoryUnlockPlus).setOnClickListener {
                startActivity(Intent(this, SegugioPlusActivity::class.java))
            }
            return
        }

        locked.visibility = LinearLayout.GONE
        scrollDots.visibility = HorizontalScrollView.VISIBLE
        dotsContainer.removeAllViews()

        val history = ProtectionScoreHistoryStore.getHistory(this)
        if (history.isEmpty()) {
            dotsContainer.addView(TextView(this).apply {
                text = getString(R.string.protection_score_history_empty)
                setTextColor(ContextCompat.getColor(context, R.color.text_muted))
                textSize = 12f
            })
            return
        }

        history.forEach { snapshot ->
            dotsContainer.addView(TextView(this).apply {
                text = when (snapshot.level) {
                    ProtectionStatusCalculator.OverallLevel.OK -> "🟢"
                    ProtectionStatusCalculator.OverallLevel.WARNING -> "🟡"
                    ProtectionStatusCalculator.OverallLevel.CRITICAL -> "🔴"
                }
                textSize = 20f
                setPadding(6, 0, 6, 0)
            })
        }
    }

    private fun computeChecks(): List<CheckResult> {
        val list = mutableListOf<CheckResult>()

        // Il fondamento di tutto: se il telefono si sblocca senza codice,
        // tutte le altre protezioni (diario cifrato, anti-forzatura, ecc.)
        // perdono di significato - va controllato per primo.
        list += CheckResult(
            getString(R.string.check_lockscreen_title),
            if (LockscreenChecker.isLockscreenSecure(this)) Level.OK else Level.CRITICAL,
            getString(R.string.check_lockscreen_explanation),
            getString(R.string.check_lockscreen_consequence),
            resolveAction = { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        )

        list += CheckResult(
            getString(R.string.check_anti_forzatura_title),
            if (DeviceAdminHelper.isAntiForzaturaEnabled(this)) Level.OK else Level.WARNING,
            getString(R.string.check_anti_forzatura_explanation),
            getString(R.string.check_anti_forzatura_consequence),
            resolveAction = { enableAntiForzaturaHere() }
        )

        list += CheckResult(
            getString(R.string.check_owner_code_title),
            if (LastSeenStore.hasOwnerCode(this)) Level.OK else Level.WARNING,
            getString(R.string.check_owner_code_explanation),
            getString(R.string.check_owner_code_consequence),
            resolveAction = { showSetOwnerCodeDialogHere() }
        )

        val accessibilityServices = AccessibilityChecker.getEnabledServices(this)
        list += CheckResult(
            getString(R.string.check_accessibility_title),
            if (accessibilityServices.isEmpty()) Level.OK else Level.CRITICAL,
            getString(R.string.check_accessibility_explanation),
            getString(R.string.check_accessibility_consequence),
            resolveAction = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        )

        val overlayApps = OverlayChecker.getAppsWithOverlayPermission(this)
        list += CheckResult(
            getString(R.string.check_overlay_title),
            if (overlayApps.isEmpty()) Level.OK else Level.WARNING,
            getString(R.string.check_overlay_explanation),
            getString(R.string.check_overlay_consequence),
            resolveAction = {
                if (overlayApps.size == 1) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${overlayApps[0].packageName}")
                        )
                    )
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                }
            }
        )

        val adbOff = !SideloadingChecker.isAdbEnabled(this) && !SideloadingChecker.isDeveloperOptionsEnabled(this)
        list += CheckResult(
            getString(R.string.check_adb_title),
            if (adbOff) Level.OK else Level.WARNING,
            getString(R.string.check_adb_explanation),
            getString(R.string.check_adb_consequence),
            resolveAction = { startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
        )

        list += CheckResult(
            getString(R.string.check_keyboard_title),
            if (KeyboardChecker.isCurrentKeyboardTrusted(this)) Level.OK else Level.WARNING,
            getString(R.string.check_keyboard_explanation),
            getString(R.string.check_keyboard_consequence),
            resolveAction = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        )

        val wifiStatus = WifiSecurityChecker.checkCurrentWifi(this)
        val vpnActive = VpnStatusChecker.isVpnActive(this)
        // Su Android 10/10.1 (API 29-30), senza il permesso di localizzazione
        // (rimosso di proposito dall'app) questo controllo a volte non riesce
        // a leggere la rete Wi-Fi corrente e risulta UNKNOWN invece di
        // OPEN_NETWORK/SECURED_NETWORK - non è un bug, è un limite tecnico di
        // Android su quelle versioni. Lo mostriamo come "da verificare" invece
        // di dare per scontato che vada tutto bene, così l'utente sa perché.
        val networkUnknown = wifiStatus == WifiSecurityChecker.WifiStatus.UNKNOWN && !vpnActive
        val networkOpen = wifiStatus == WifiSecurityChecker.WifiStatus.OPEN_NETWORK && !vpnActive
        list += CheckResult(
            getString(R.string.check_network_title),
            if (networkOpen || networkUnknown) Level.WARNING else Level.OK,
            if (networkUnknown) getString(R.string.check_network_unknown_explanation)
            else getString(R.string.check_network_explanation),
            getString(R.string.check_network_consequence),
            resolveAction = { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        )

        val secureCommsOk = SecureAppsChecker.checkAll(this).any { it.second }
        list += CheckResult(
            getString(R.string.check_secure_comms_title),
            if (secureCommsOk) Level.OK else Level.WARNING,
            getString(R.string.check_secure_comms_explanation),
            getString(R.string.check_secure_comms_consequence),
            resolveAction = {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=org.thoughtcrime.securesms")))
                } catch (e: android.content.ActivityNotFoundException) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=org.thoughtcrime.securesms")))
                }
            }
        )

        // Google Play Protect: scansiona le app che installi. Su dispositivi
        // senza Google (es. alcuni Huawei) non esiste - lo segnaliamo come
        // "da verificare", non critico, perché potrebbe essere legittimo.
        val hasPlayServices = PlayProtectChecker.hasGooglePlayServices(this)
        val playProtectStatus = PlayProtectChecker.getPlayProtectStatus(this)
        val playProtectOk = hasPlayServices && playProtectStatus == PlayProtectChecker.PlayProtectStatus.ENABLED
        list += CheckResult(
            getString(R.string.check_play_protect_title),
            if (playProtectOk) Level.OK else Level.WARNING,
            when {
                !hasPlayServices -> getString(R.string.check_play_protect_no_gms_explanation)
                playProtectStatus == PlayProtectChecker.PlayProtectStatus.UNKNOWN ->
                    getString(R.string.check_play_protect_unknown_explanation)
                else -> getString(R.string.check_play_protect_explanation)
            },
            if (!hasPlayServices) getString(R.string.check_play_protect_no_gms_consequence)
            else getString(R.string.check_play_protect_consequence),
            resolveAction = {
                try {
                    startActivity(Intent("com.google.android.gms.settings.VERIFY_APPS_SETTINGS"))
                } catch (e: android.content.ActivityNotFoundException) {
                    try {
                        startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.gms"))
                        )
                    } catch (e2: android.content.ActivityNotFoundException) {
                        startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                    }
                }
            }
        )

        // Mappa permessi: qui l'azione apre un riepilogo invece di un Intent diretto.
        // Le app che l'utente ha già riconosciuto come legittime (es. Fotocamera,
        // WhatsApp) non vengono più conteggiate qui - altrimenti il controllo
        // resterebbe giallo per sempre, dato che su un telefono vero c'è sempre
        // almeno un'app con un permesso pericoloso concesso.
        val acknowledgedPermissionApps = PermissionMapAcknowledgedStore.getAcknowledged(this)
        val permissionMap = PermissionMapChecker.getPermissionMap(this, acknowledgedPermissionApps)
        val totalAppsWithDangerousPerms = permissionMap.sumOf { it.appCount }
        list += CheckResult(
            getString(R.string.check_permission_map_title),
            if (permissionMap.isEmpty()) Level.OK else Level.WARNING,
            if (permissionMap.isEmpty()) getString(R.string.check_permission_map_none_explanation)
            else getString(R.string.check_permission_map_found_explanation, permissionMap.size, totalAppsWithDangerousPerms),
            getString(R.string.check_permission_map_consequence),
            resolveAction = { showPermissionMapDialog() }
        )

        // Spyware "consumer" (venduti apertamente, non di livello statale):
        // cerca marchi noti nel nome del pacchetto installato.
        val suspiciousApps = SpywareNameChecker.findSuspiciousApps(this)
        list += CheckResult(
            getString(R.string.check_spyware_title),
            if (suspiciousApps.isEmpty()) Level.OK else Level.CRITICAL,
            getString(R.string.check_spyware_explanation),
            getString(R.string.check_spyware_consequence, suspiciousApps.take(3).joinToString(", ") { it.appName }),
            resolveAction = { startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS)) }
        )

        // App installate ma senza icona nel cassetto: tecnica classica per
        // nascondersi, ma anche alcune app legittime funzionano così apposta
        // (per questo resta WARNING, non CRITICAL). Le app che l'utente ha
        // già riconosciuto come innocue non vengono più segnalate.
        val acknowledgedHidden = HiddenAppAcknowledgedStore.getAcknowledged(this)
        val allHiddenApps = HiddenAppChecker.findHiddenApps(this)
        val hiddenApps = allHiddenApps.filter { it.packageName !in acknowledgedHidden }
        list += CheckResult(
            getString(R.string.check_hidden_apps_title),
            if (hiddenApps.isEmpty()) Level.OK else Level.WARNING,
            getString(R.string.check_hidden_apps_explanation),
            getString(R.string.check_hidden_apps_consequence, hiddenApps.size, hiddenApps.take(3).joinToString(", ") { it.appName }),
            resolveAction = { showHiddenAppsDialog(hiddenApps) }
        )

        // App di terze parti con privilegi di amministratore dispositivo.
        val suspiciousAdmins = SuspiciousAdminChecker.findSuspiciousAdmins(this)
        list += CheckResult(
            getString(R.string.check_suspicious_admin_title),
            if (suspiciousAdmins.isEmpty()) Level.OK else Level.CRITICAL,
            getString(R.string.check_suspicious_admin_explanation),
            getString(R.string.check_suspicious_admin_consequence, suspiciousAdmins.size, suspiciousAdmins.joinToString(", ") { it.appName }),
            resolveAction = { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        )

        return list
    }

    private fun recommendations(): List<CheckResult> {
        // "2g", "private_space", "backup", "autoblocker": Android non offre un
        // modo pubblico per verificare se l'utente li ha attivati - qui usiamo
        // l'autocertificazione (l'utente stesso dichiara di averlo fatto),
        // spiegata chiaramente nel dialogo di scelta.
        fun selfReportedCheck(
            key: String,
            title: String,
            explanation: String,
            consequence: String,
            openGuide: () -> Unit
        ): CheckResult {
            val done = RecommendationAcknowledgedStore.isAcknowledged(this, key)
            return CheckResult(
                title,
                if (done) Level.OK else Level.WARNING,
                explanation,
                consequence,
                resolveAction = { showSelfReportDialog(key, title, openGuide) },
                selfCertified = true
            )
        }

        val reminderScheduled = ReminderScheduler.isReminderScheduled(this)

        return listOf(
            selfReportedCheck(
                "2g",
                getString(R.string.check_2g_title),
                getString(R.string.check_2g_explanation),
                getString(R.string.check_2g_consequence)
            ) { NativeSettingsGuide.openNetworkSettings(this) },
            selfReportedCheck(
                "private_space",
                getString(R.string.check_private_space_title),
                getString(R.string.check_private_space_explanation),
                getString(R.string.check_private_space_consequence)
            ) { startActivity(Intent(this, PrivateSpaceGuideActivity::class.java)) },
            selfReportedCheck(
                "backup",
                getString(R.string.check_backup_title),
                getString(R.string.check_backup_explanation),
                getString(R.string.check_backup_consequence)
            ) { startActivity(Intent(this, BackupGuideActivity::class.java)) },
            selfReportedCheck(
                "autoblocker",
                getString(R.string.check_autoblocker_title),
                getString(R.string.check_autoblocker_explanation),
                getString(R.string.check_autoblocker_consequence)
            ) { startActivity(Intent(this, AutoBlockerGuideActivity::class.java)) },
            // Questo invece è verificabile per davvero: nessuna autocertificazione necessaria.
            CheckResult(
                getString(R.string.check_reminder_title),
                if (reminderScheduled) Level.OK else Level.WARNING,
                getString(R.string.check_reminder_explanation),
                getString(R.string.check_reminder_consequence),
                resolveAction = { scheduleReminderHere() }
            ),
        )
    }

    /**
     * Per i consigli che Android non permette di verificare in automatico:
     * l'utente può aprire la guida, oppure dichiarare di averlo già fatto.
     * È un'autocertificazione, lo diciamo chiaramente nel testo.
     */
    private fun showSelfReportDialog(key: String, title: String, openGuide: () -> Unit) {
        val alreadyDone = RecommendationAcknowledgedStore.isAcknowledged(this, key)
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(getString(R.string.self_report_dialog_message))
            .setPositiveButton(getString(R.string.self_report_open_guide)) { _, _ -> openGuide() }
            .setNeutralButton(
                if (alreadyDone) getString(R.string.self_report_undo)
                else getString(R.string.self_report_already_done)
            ) { _, _ ->
                if (alreadyDone) {
                    RecommendationAcknowledgedStore.unacknowledge(this, key)
                } else {
                    RecommendationAcknowledgedStore.acknowledge(this, key)
                }
                refresh()
            }
            .setNegativeButton(getString(R.string.result_cancel), null)
            .show()
    }

    // ---------- Azioni che richiedono logica in-app, non solo un Intent ----------

    private fun enableAntiForzaturaHere() {
        if (DeviceAdminHelper.isAdminActive(this)) {
            DeviceAdminHelper.enableAntiForzatura(this)
            refresh()
        } else {
            DeviceAdminHelper.showPreActivationWarning(this, deviceAdminRequestCode)
        }
    }

    @Deprecated("Coerente con il resto del progetto, che usa ancora questa API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == deviceAdminRequestCode && resultCode == Activity.RESULT_OK) {
            DeviceAdminHelper.enableAntiForzatura(this)
        }
        // refresh() viene comunque richiamato da onResume() al ritorno.
    }

    private fun showSetOwnerCodeDialogHere() {
        val input = android.widget.EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint = getString(R.string.owner_code_hint, LastSeenStore.MIN_CODE_LENGTH)
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.dashboard_btn_set_owner_code))
            .setMessage(getString(R.string.owner_code_dialog_message_short, LastSeenStore.MIN_CODE_LENGTH))
            .setView(input)
            .setPositiveButton(getString(R.string.result_save)) { _, _ ->
                val saved = LastSeenStore.setOwnerCode(this, input.text.toString())
                if (saved) {
                    android.widget.Toast.makeText(this, getString(R.string.owner_code_saved), android.widget.Toast.LENGTH_SHORT).show()
                    refresh()
                } else {
                    android.widget.Toast.makeText(
                        this,
                        getString(R.string.owner_code_too_short_no_retry, LastSeenStore.MIN_CODE_LENGTH),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton(getString(R.string.result_cancel), null)
            .show()
    }

    private fun scheduleReminderHere() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                androidx.core.app.ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    scanReminderPermissionRequestCode
                )
                return
            }
        }
        ReminderScheduler.scheduleRealReminder(this)
        android.widget.Toast.makeText(this, getString(R.string.result_reminder_activated), android.widget.Toast.LENGTH_SHORT).show()
        refresh()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == scanReminderPermissionRequestCode &&
            grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ReminderScheduler.scheduleRealReminder(this)
            refresh()
        }
    }

    /**
     * Mostra le app con permessi pericolosi concessi, con la possibilità di
     * riconoscere quelle legittime (es. Fotocamera, WhatsApp): non verranno
     * più segnalate nei controlli successivi. Senza questo, il controllo
     * restava sempre giallo, perché su un telefono vero c'è sempre almeno
     * un'app con un permesso pericoloso attivo - stessa correzione già
     * fatta per le app senza icona.
     *
     * NOTA (bug corretto): la prima versione usava setMultiChoiceItems con
     * nome app e permessi nella stessa stringa multi-riga ("AppName\nPerm").
     * Su alcuni dispositivi/temi di sistema (es. Samsung), la voce di lista
     * predefinita tronca il testo lungo dall'inizio invece che dalla fine,
     * facendo sparire proprio il nome dell'app e lasciando visibili solo i
     * permessi. Qui costruiamo la lista a mano (CheckBox + TextView separati
     * per riga), per avere il pieno controllo sul layout invece di dipendere
     * dal tema di sistema del dialogo.
     */
    private fun showPermissionMapDialog() {
        val acknowledged = PermissionMapAcknowledgedStore.getAcknowledged(this)
        val allHolders = PermissionMapChecker.getAppsWithDangerousPermissions(this)
        val holders = allHolders.filter { it.packageName !in acknowledged }
        if (holders.isEmpty()) return

        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(8))
        }

        val checkBoxes = holders.map { holder ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val checkBox = android.widget.CheckBox(this).apply {
                text = holder.appName
                textSize = 15f
            }
            val permsText = TextView(this).apply {
                text = holder.permissionLabels.joinToString(", ")
                textSize = 12f
                setTextColor(androidx.core.content.ContextCompat.getColor(this@ProtectionScoreActivity, R.color.text_muted))
                setPadding(dp(32), 0, 0, 0)
            }
            row.addView(checkBox)
            row.addView(permsText)
            container.addView(row)
            checkBox
        }

        val scroll = android.widget.ScrollView(this).apply { addView(container) }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.permission_map_dialog_title))
            .setMessage(getString(R.string.permission_map_dialog_message))
            .setView(scroll)
            .setPositiveButton(getString(R.string.permission_map_mark_recognized)) { _, _ ->
                holders.forEachIndexed { index, holder ->
                    if (checkBoxes[index].isChecked) PermissionMapAcknowledgedStore.acknowledge(this, holder.packageName)
                }
                refresh()
            }
            .setNeutralButton(getString(R.string.result_go_settings)) { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS))
            }
            .setNegativeButton(getString(R.string.result_close), null)
            .show()
    }

    /**
     * Mostra le app senza icona trovate, con la possibilità di selezionare
     * quelle che l'utente riconosce come innocue: non verranno più
     * segnalate nei controlli successivi.
     */
    private fun showHiddenAppsDialog(apps: List<HiddenAppChecker.HiddenApp>) {
        if (apps.isEmpty()) return

        val labels = apps.map { "${it.appName}\n${it.packageName}" }.toTypedArray()
        val checked = BooleanArray(apps.size)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.hidden_apps_dialog_title))
            .setMessage(getString(R.string.hidden_apps_dialog_message))
            .setMultiChoiceItems(labels, checked) { _, which, isChecked -> checked[which] = isChecked }
            .setPositiveButton(getString(R.string.hidden_apps_mark_recognized)) { _, _ ->
                apps.forEachIndexed { index, app ->
                    if (checked[index]) HiddenAppAcknowledgedStore.acknowledge(this, app.packageName)
                }
                refresh()
            }
            .setNeutralButton(getString(R.string.result_go_settings)) { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS))
            }
            .setNegativeButton(getString(R.string.result_close), null)
            .show()
    }

    // ---------- Costruzione della riga ----------

    private fun buildRow(result: CheckResult): android.view.View {
        val row = LayoutInflater.from(this).inflate(R.layout.item_protection_row, null)

        row.findViewById<TextView>(R.id.txtRowIcon).text = when (result.level) {
            Level.OK -> "🟢"
            Level.WARNING -> "🟡"
            Level.CRITICAL -> "🔴"
        }
        row.findViewById<TextView>(R.id.txtRowTitle).text =
            if (result.selfCertified) getString(R.string.self_certified_title_suffix, result.title)
            else result.title
        row.findViewById<TextView>(R.id.txtRowHint).text =
            if (result.level == Level.OK) getString(R.string.row_ok_hint) else result.explanation

        val consequenceView = row.findViewById<TextView>(R.id.txtRowConsequence)
        val resolveButton = row.findViewById<Button>(R.id.btnRowResolve)

        if (result.level != Level.OK) {
            consequenceView.visibility = TextView.VISIBLE
            consequenceView.text = getString(R.string.row_consequence_prefix, result.consequence)
            if (result.resolveAction != null) {
                resolveButton.visibility = Button.VISIBLE
                resolveButton.setOnClickListener { result.resolveAction.invoke() }
            }
        }

        return row
    }
}
