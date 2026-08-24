package com.segugio.spike.dashboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.segugio.spike.R
import com.segugio.spike.reminder.ReminderScheduler
import com.segugio.spike.widget.SegugioWidgetProvider
import com.segugio.spike.scan.ScanActivity
import com.segugio.spike.diary.DiaryActivity
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore
import com.segugio.spike.inactivity.LastSeenStore
import com.segugio.spike.inactivity.OwnerVerificationActivity
import com.segugio.spike.reminder.NotificationHelper
import com.segugio.spike.reminder.StatusNotificationHelper
import com.segugio.spike.comms.SecureAppsChecker
import com.segugio.spike.common.ExplainDialog
import com.segugio.spike.gmailguide.GmailGuideActivity
import com.segugio.spike.privatespace.AutoBlockerGuideActivity
import com.segugio.spike.protection.ProtectionScoreActivity
import com.segugio.spike.privatespace.BackupGuideActivity
import com.segugio.spike.privatespace.PrivateSpaceGuideActivity
import com.segugio.spike.privatespace.TrackerGuideActivity
import com.segugio.spike.security.DeviceAdminHelper
import com.segugio.spike.sideloading.NativeSettingsGuide
import com.segugio.spike.sideloading.SideloadingChecker
import com.segugio.spike.smishing.SmishingGuideActivity
import com.segugio.spike.threats.AccessibilityChecker
import com.segugio.spike.threats.OverlayChecker
import com.segugio.spike.vpn.VpnStatusChecker
import com.segugio.spike.vpn.WifiSecurityChecker
import com.segugio.spike.wireless.BluetoothNfcChecker
import com.segugio.spike.wireless.KeyboardChecker

/**
 * Dashboard base della Fase 1/2. Verrà arricchita nei prossimi passi con:
 * reset per inattività prolungata, VPN, comunicazioni sicure (Fase 2).
 */
class DashboardActivity : AppCompatActivity() {

    private val notificationPermissionRequestCode = 3001
    private val deviceAdminRequestCode = 4001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        com.segugio.spike.billing.BillingHelper.initialize(this)

        findViewById<TextView>(R.id.txtLanguagePicker).setOnClickListener {
            com.segugio.spike.common.LanguageHelper.showLanguagePicker(this)
        }

        findViewById<TextView>(R.id.btnSegugioPlus).setOnClickListener {
            startActivity(Intent(this@DashboardActivity, com.segugio.spike.billing.SegugioPlusActivity::class.java))
        }

        setupCollapsibleSections()

        findViewById<Button>(R.id.btnProtectionScore).setOnClickListener {
            startActivity(Intent(this, ProtectionScoreActivity::class.java))
        }

        findViewById<Button>(R.id.btnScanNow).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "scan",
                title = getString(R.string.vignette_scan_title),
                message = getString(R.string.vignette_scan_message)
            ) {
                startActivity(Intent(this, ScanActivity::class.java))
            }
        }

        findViewById<Button>(R.id.btnScheduleReminder).setOnClickListener {
            requirePlus {
                ExplainDialog.showBeforeAction(
                    this,
                    key = "reminder",
                    title = getString(R.string.vignette_reminder_title),
                    message = getString(R.string.vignette_reminder_message)
                ) {
                    scheduleReminderWithPermissionCheck()
                }
            }
        }

        findViewById<Button>(R.id.btnScheduleScanReminder).setOnClickListener {
            requirePlus {
                ExplainDialog.showBeforeAction(
                    this,
                    key = "scan_reminder",
                    title = getString(R.string.vignette_scan_reminder_title),
                    message = getString(R.string.vignette_scan_reminder_message, ReminderScheduler.DEFAULT_SCAN_INTERVAL_DAYS)
                ) {
                    scheduleScanReminderWithPermissionCheck()
                    android.widget.Toast.makeText(
                        this, getString(R.string.result_scan_reminder_activated), android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        findViewById<Button>(R.id.btnToggleAutoScan).setOnClickListener {
            requirePlus {
                if (ReminderScheduler.isAutoScanScheduled(this)) {
                    ReminderScheduler.cancelAutoScan(this)
                    updateAutoScanButtonLabel()
                    android.widget.Toast.makeText(
                        this, getString(R.string.result_auto_scan_deactivated), android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    ExplainDialog.showBeforeAction(
                        this,
                        key = "auto_scan",
                        title = getString(R.string.vignette_auto_scan_title),
                        message = getString(R.string.vignette_auto_scan_message, ReminderScheduler.DEFAULT_AUTO_SCAN_INTERVAL_DAYS)
                    ) {
                        scheduleAutoScanWithPermissionCheck()
                        android.widget.Toast.makeText(
                            this, getString(R.string.result_auto_scan_activated), android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        findViewById<Button>(R.id.btnOpenDiary).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "open_diary",
                title = getString(R.string.vignette_open_diary_title),
                message = getString(R.string.vignette_open_diary_message)
            ) {
                startActivity(Intent(this, DiaryActivity::class.java))
            }
        }

        findViewById<Button>(R.id.btnEnableAntiForzatura).setOnClickListener {
            // Prima c'erano DUE spiegazioni di fila prima di attivare (la
            // vignetta "cos'è questa funzione", poi l'avviso obbligatorio con
            // la casella di conferma) - ridondanti, dicevano quasi la stessa
            // cosa. Teniamo solo l'avviso obbligatorio (DeviceAdminHelper.
            // showPreActivationWarning), che è più completo e non è
            // disattivabile per sempre come lo era la vignetta: un passaggio
            // in meno senza perdere nessuna vera protezione.
            if (DeviceAdminHelper.isAntiForzaturaEnabled(this)) {
                showDisableAntiForzaturaConfirm()
            } else {
                enableAntiForzaturaFlow()
            }
        }

        findViewById<Button>(R.id.btnSetOwnerCode).setOnClickListener {
            showSetOwnerCodeDialog()
        }

        findViewById<Button>(R.id.btnSimulateInactivity).setOnClickListener {
            if (!LastSeenStore.hasOwnerCode(this)) {
                android.widget.Toast.makeText(
                    this, getString(R.string.result_set_owner_code_first), android.widget.Toast.LENGTH_LONG
                ).show()
            } else {
                ExplainDialog.showBeforeAction(
                    this,
                    key = "simulate_inactivity",
                    title = getString(R.string.vignette_simulate_inactivity_title),
                    message = getString(R.string.vignette_simulate_inactivity_message)
                ) {
                    startActivity(Intent(this, OwnerVerificationActivity::class.java))
                }
            }
        }

        findViewById<Button>(R.id.btnCheckVpn).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_vpn",
                title = getString(R.string.vignette_check_vpn_title),
                message = getString(R.string.vignette_check_vpn_message)
            ) {
                checkVpnStatus()
            }
        }

        findViewById<Button>(R.id.btnCheckWifi).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_wifi",
                title = getString(R.string.vignette_check_wifi_title),
                message = getString(R.string.vignette_check_wifi_message)
            ) {
                checkWifiSecurity()
            }
        }

        findViewById<Button>(R.id.btnCheckSecureComms).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_comms",
                title = getString(R.string.vignette_check_comms_title),
                message = getString(R.string.vignette_check_comms_message)
            ) {
                checkSecureComms()
            }
        }

        findViewById<Button>(R.id.btnGmailGuide).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "gmail_guide",
                title = getString(R.string.vignette_gmail_guide_title),
                message = getString(R.string.vignette_gmail_guide_message)
            ) {
                startActivity(Intent(this, GmailGuideActivity::class.java))
            }
        }

        findViewById<Button>(R.id.btnCheckAccessibilityThreat).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_accessibility",
                title = getString(R.string.vignette_check_accessibility_title),
                message = getString(R.string.vignette_check_accessibility_message)
            ) {
                checkAccessibilityThreat()
            }
        }

        findViewById<Button>(R.id.btnCheckOverlay).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_overlay",
                title = getString(R.string.vignette_check_overlay_title),
                message = getString(R.string.vignette_check_overlay_message)
            ) {
                checkOverlayThreat()
            }
        }

        findViewById<Button>(R.id.btnCheckSideloading).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_adb",
                title = getString(R.string.vignette_check_adb_title),
                message = getString(R.string.vignette_check_adb_message)
            ) {
                checkSideloading()
            }
        }

        findViewById<Button>(R.id.btnDisable2g).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "guide_2g",
                title = getString(R.string.vignette_guide_2g_title),
                message = getString(R.string.vignette_guide_2g_message)
            ) {
                NativeSettingsGuide.openNetworkSettings(this)
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_guided_2g),
                    DiaryEntry.Tone.INFO
                )
            }
        }

        findViewById<Button>(R.id.btnPrivateSpace).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "private_space",
                title = getString(R.string.vignette_private_space_title),
                message = getString(R.string.vignette_private_space_message)
            ) {
                startActivity(Intent(this, PrivateSpaceGuideActivity::class.java))
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_guided_private_space),
                    DiaryEntry.Tone.INFO
                )
            }
        }

        findViewById<Button>(R.id.btnCheckBluetoothNfc).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_bt_nfc",
                title = getString(R.string.vignette_check_bt_nfc_title),
                message = getString(R.string.vignette_check_bt_nfc_message)
            ) {
                checkBluetoothNfc()
            }
        }

        findViewById<Button>(R.id.btnTrackerGuide).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "tracker_guide",
                title = getString(R.string.vignette_tracker_guide_title),
                message = getString(R.string.vignette_tracker_guide_message)
            ) {
                startActivity(Intent(this, TrackerGuideActivity::class.java))
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_guided_tracker),
                    DiaryEntry.Tone.INFO
                )
            }
        }

        findViewById<Button>(R.id.btnCheckKeyboard).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "check_keyboard",
                title = getString(R.string.vignette_check_keyboard_title),
                message = getString(R.string.vignette_check_keyboard_message)
            ) {
                checkKeyboard()
            }
        }

        findViewById<Button>(R.id.btnSmishingGuide).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "smishing_guide",
                title = getString(R.string.vignette_smishing_guide_title),
                message = getString(R.string.vignette_smishing_guide_message)
            ) {
                startActivity(Intent(this, SmishingGuideActivity::class.java))
            }
        }

        findViewById<Button>(R.id.btnBackupGuide).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "backup_guide",
                title = getString(R.string.vignette_backup_guide_title),
                message = getString(R.string.vignette_backup_guide_message)
            ) {
                startActivity(Intent(this, BackupGuideActivity::class.java))
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_guided_backup),
                    DiaryEntry.Tone.INFO
                )
            }
        }

        findViewById<Button>(R.id.btnAutoBlockerGuide).setOnClickListener {
            ExplainDialog.showBeforeAction(
                this,
                key = "autoblocker_guide",
                title = getString(R.string.vignette_autoblocker_guide_title),
                message = getString(R.string.vignette_autoblocker_guide_message)
            ) {
                startActivity(Intent(this, AutoBlockerGuideActivity::class.java))
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_guided_autoblocker),
                    DiaryEntry.Tone.INFO
                )
            }
        }
    }

    private fun checkKeyboard() {
        val current = KeyboardChecker.getCurrentKeyboard(this) ?: getString(R.string.result_unknown)
        val trusted = KeyboardChecker.isCurrentKeyboardTrusted(this)

        val message = getString(R.string.result_keyboard_current, current) + "\n\n" +
            if (trusted) getString(R.string.result_keyboard_trusted) else getString(R.string.result_keyboard_untrusted)

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_keyboard_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)

        if (!trusted) {
            builder.setNeutralButton(getString(R.string.result_change_keyboard)) { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        builder.show()

        DiaryStore.addEntry(
            this,
            if (trusted) getString(R.string.diary_keyboard_trusted)
            else getString(R.string.diary_keyboard_untrusted),
            if (trusted) DiaryEntry.Tone.CALM else DiaryEntry.Tone.ALERT
        )
    }

    private fun checkBluetoothNfc() {
        val bluetoothOn = BluetoothNfcChecker.isBluetoothEnabled(this)
        val nfcOn = BluetoothNfcChecker.isNfcEnabled(this)

        fun label(state: Boolean?) = when (state) {
            true -> getString(R.string.result_state_on)
            false -> getString(R.string.result_state_off)
            null -> getString(R.string.result_state_unverifiable)
        }

        val message = getString(R.string.result_bluetooth_nfc, label(bluetoothOn), label(nfcOn))

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_bt_nfc_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)
            .show()

        DiaryStore.addEntry(
            this,
            getString(R.string.diary_bluetooth_nfc, message.replace("\n", " - ")),
            if (bluetoothOn == true) DiaryEntry.Tone.INFO else DiaryEntry.Tone.CALM
        )
    }

    private fun checkSideloading() {
        val adbOn = SideloadingChecker.isAdbEnabled(this)
        val devOptionsOn = SideloadingChecker.isDeveloperOptionsEnabled(this)

        val message = getString(
            R.string.result_sideloading,
            if (adbOn) getString(R.string.result_state_on_warning) else getString(R.string.result_state_off),
            if (devOptionsOn) getString(R.string.result_state_on_warning) else getString(R.string.result_state_off)
        )

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_adb_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)

        val anyOn = adbOn || devOptionsOn
        if (anyOn) {
            builder.setNeutralButton(getString(R.string.result_go_disable)) { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            }
        }
        builder.show()

        DiaryStore.addEntry(
            this,
            if (anyOn) getString(R.string.diary_sideloading_on) else getString(R.string.diary_sideloading_off),
            if (anyOn) DiaryEntry.Tone.ALERT else DiaryEntry.Tone.CALM
        )
    }

    private fun checkAccessibilityThreat() {
        val services = AccessibilityChecker.getEnabledServices(this)
        val message = if (services.isEmpty()) {
            getString(R.string.result_accessibility_none)
        } else {
            getString(R.string.result_accessibility_found, services.joinToString("\n") { "⚠️ $it" })
        }

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_accessibility_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)

        if (services.isNotEmpty()) {
            builder.setNeutralButton(getString(R.string.result_review_services)) { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        builder.show()

        DiaryStore.addEntry(
            this,
            if (services.isEmpty())
                getString(R.string.diary_accessibility_none)
            else
                getString(R.string.diary_accessibility_found, services.joinToString(", ")),
            if (services.isEmpty()) DiaryEntry.Tone.CALM else DiaryEntry.Tone.ALERT
        )
    }

    private fun checkOverlayThreat() {
        val apps = OverlayChecker.getAppsWithOverlayPermission(this)
        val message = if (apps.isEmpty()) {
            getString(R.string.result_overlay_none)
        } else {
            getString(
                R.string.result_overlay_found,
                apps.joinToString("\n") { "⚠️ ${it.appName}" },
                apps.firstOrNull()?.appName ?: ""
            )
        }

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_overlay_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)

        if (apps.size == 1) {
            builder.setNeutralButton(getString(R.string.result_review_permission)) { _, _ ->
                startActivity(
                    Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:${apps[0].packageName}")
                    )
                )
            }
        } else if (apps.size > 1) {
            builder.setNeutralButton(getString(R.string.result_view_all_apps_permission)) { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            }
        }
        builder.show()

        DiaryStore.addEntry(
            this,
            if (apps.isEmpty())
                getString(R.string.diary_overlay_none)
            else
                getString(R.string.diary_overlay_found, apps.joinToString(", ") { it.appName }),
            if (apps.isEmpty()) DiaryEntry.Tone.CALM else DiaryEntry.Tone.ALERT
        )
    }

    private fun checkSecureComms() {
        val results = SecureAppsChecker.checkAll(this)
        val installedCount = results.count { it.second }

        val message = results.joinToString("\n") { (app, installed) ->
            "${if (installed) "✅" else "⬜"} ${app.label}"
        } + if (installedCount == 0) {
            "\n\n" + getString(R.string.result_secure_comms_none)
        } else ""

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.vignette_check_comms_title))
            .setMessage(message)
            .setPositiveButton(getString(R.string.result_ok), null)

        if (installedCount == 0) {
            builder.setNeutralButton(getString(R.string.result_go_play_store_signal)) { _, _ ->
                try {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            android.net.Uri.parse("market://details?id=org.thoughtcrime.securesms")
                        )
                    )
                } catch (e: android.content.ActivityNotFoundException) {
                    startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://play.google.com/store/apps/details?id=org.thoughtcrime.securesms")
                        )
                    )
                }
            }
        }
        builder.show()

        DiaryStore.addEntry(
            this,
            getString(R.string.diary_secure_comms, installedCount),
            if (installedCount > 0) DiaryEntry.Tone.CALM else DiaryEntry.Tone.INFO
        )
    }

    private fun checkVpnStatus() {
        val active = VpnStatusChecker.isVpnActive(this)
        if (active) {
            android.widget.Toast.makeText(
                this, getString(R.string.result_vpn_active), android.widget.Toast.LENGTH_LONG
            ).show()
            DiaryStore.addEntry(
                this,
                getString(R.string.diary_vpn_active),
                DiaryEntry.Tone.CALM
            )
        } else {
            android.widget.Toast.makeText(
                this,
                getString(R.string.result_vpn_inactive),
                android.widget.Toast.LENGTH_LONG
            ).show()
            DiaryStore.addEntry(
                this,
                getString(R.string.diary_vpn_inactive),
                DiaryEntry.Tone.INFO
            )
        }
    }

    private fun checkWifiSecurity() {
        when (WifiSecurityChecker.checkCurrentWifi(this)) {
            WifiSecurityChecker.WifiStatus.NOT_CONNECTED -> {
                android.widget.Toast.makeText(
                    this, getString(R.string.result_wifi_not_connected), android.widget.Toast.LENGTH_LONG
                ).show()
                DiaryStore.addEntry(this, getString(R.string.diary_wifi_not_connected), DiaryEntry.Tone.CALM)
            }
            WifiSecurityChecker.WifiStatus.SECURED_NETWORK -> {
                android.widget.Toast.makeText(
                    this, getString(R.string.result_wifi_secured), android.widget.Toast.LENGTH_LONG
                ).show()
                DiaryStore.addEntry(this, getString(R.string.diary_wifi_secured), DiaryEntry.Tone.CALM)
            }
            WifiSecurityChecker.WifiStatus.OPEN_NETWORK -> {
                android.widget.Toast.makeText(
                    this,
                    getString(R.string.result_wifi_open),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_wifi_open),
                    DiaryEntry.Tone.ALERT
                )
            }
            WifiSecurityChecker.WifiStatus.UNKNOWN -> {
                android.widget.Toast.makeText(
                    this, getString(R.string.result_wifi_unknown), android.widget.Toast.LENGTH_LONG
                ).show()
                DiaryStore.addEntry(this, getString(R.string.diary_wifi_unknown), DiaryEntry.Tone.INFO)
            }
        }
    }

    private fun showSetOwnerCodeDialog() {
        val input = android.widget.EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint = getString(R.string.owner_code_hint, LastSeenStore.MIN_CODE_LENGTH)
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.dashboard_btn_set_owner_code))
            .setMessage(getString(R.string.owner_code_dialog_message, LastSeenStore.MIN_CODE_LENGTH))
            .setView(input)
            .setPositiveButton(getString(R.string.result_save)) { _, _ ->
                val code = input.text.toString()
                val saved = LastSeenStore.setOwnerCode(this, code)
                if (saved) {
                    android.widget.Toast.makeText(this, getString(R.string.owner_code_saved), android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(
                        this,
                        getString(R.string.owner_code_too_short, LastSeenStore.MIN_CODE_LENGTH),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
            .setNegativeButton(getString(R.string.result_cancel), null)
            .show()
    }

    private fun enableAntiForzaturaFlow() {
        if (DeviceAdminHelper.isAdminActive(this)) {
            val activated = DeviceAdminHelper.enableAntiForzatura(this)
            if (activated) {
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_anti_forzatura_activated, DeviceAdminHelper.MAX_FAILED_ATTEMPTS),
                    DiaryEntry.Tone.CALM
                )
            } else {
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_anti_forzatura_failed),
                    DiaryEntry.Tone.ALERT
                )
                android.widget.Toast.makeText(
                    this,
                    getString(R.string.result_anti_forzatura_threshold_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            updateAntiForzaturaButtonLabel()
        } else {
            DeviceAdminHelper.showPreActivationWarning(this, deviceAdminRequestCode)
        }
    }

    /**
     * Prima non esisteva un modo per tornare indietro: una volta attivata la
     * protezione anti-forzatura, il pulsante restava bloccato su "ATTIVA" e
     * ricliccarlo si limitava a riapplicare la stessa impostazione. Qui
     * offriamo davvero la disattivazione, con una conferma perché comunque
     * si sta spegnendo una protezione di sicurezza.
     */
    private fun showDisableAntiForzaturaConfirm() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.anti_forzatura_disable_title))
            .setMessage(getString(R.string.anti_forzatura_disable_message))
            .setPositiveButton(getString(R.string.anti_forzatura_disable_confirm)) { _, _ ->
                val disabled = DeviceAdminHelper.disableAntiForzatura(this)
                if (disabled) {
                    DiaryStore.addEntry(
                        this,
                        getString(R.string.diary_anti_forzatura_deactivated),
                        DiaryEntry.Tone.CALM
                    )
                }
                updateAntiForzaturaButtonLabel()
            }
            .setNegativeButton(getString(R.string.result_cancel), null)
            .show()
    }

    private fun updateAntiForzaturaButtonLabel() {
        val enabled = DeviceAdminHelper.isAntiForzaturaEnabled(this)
        findViewById<Button>(R.id.btnEnableAntiForzatura).text =
            if (enabled) getString(R.string.dashboard_btn_anti_forzatura_active)
            else getString(R.string.dashboard_btn_enable_anti_forzatura)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == deviceAdminRequestCode && DeviceAdminHelper.isAdminActive(this)) {
            // L'utente ha appena attivato il Device Admin: ora possiamo impostare la soglia.
            val activated = DeviceAdminHelper.enableAntiForzatura(this)
            if (activated) {
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_anti_forzatura_activated, DeviceAdminHelper.MAX_FAILED_ATTEMPTS),
                    DiaryEntry.Tone.CALM
                )
            } else {
                DiaryStore.addEntry(
                    this,
                    getString(R.string.diary_anti_forzatura_failed),
                    DiaryEntry.Tone.ALERT
                )
                android.widget.Toast.makeText(
                    this,
                    getString(R.string.result_anti_forzatura_threshold_failed),
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            updateAntiForzaturaButtonLabel()
        }
    }

    override fun onResume() {
        super.onResume()
        updateAntiForzaturaButtonLabel()
        updateAutoScanButtonLabel()
        LastSeenStore.updateLastSeen(this)
        StatusNotificationHelper.refreshStatusNotification(this)
        SegugioWidgetProvider.requestUpdate(this)
    }

    private fun updateAutoScanButtonLabel() {
        val enabled = ReminderScheduler.isAutoScanScheduled(this)
        findViewById<Button>(R.id.btnToggleAutoScan).text =
            if (enabled) getString(R.string.dashboard_btn_auto_scan_active)
            else getString(R.string.dashboard_btn_schedule_auto_scan)
    }

    private var pendingReminderIsScanType = false
    private var pendingAutoScanRequest = false

    /**
     * Le funzioni di comodità (promemoria automatici, widget, notifica di
     * stato, diario illimitato) richiedono Segugio Plus. I controlli di
     * sicurezza veri (tutto "Livello di protezione") non passano MAI da qui:
     * restano gratis per sempre, senza eccezioni.
     */
    private fun requirePlus(action: () -> Unit) {
        if (com.segugio.spike.billing.BillingHelper.isPlusUnlocked(this)) {
            action()
        } else {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.plus_title))
                .setMessage(getString(R.string.plus_required_message))
                .setPositiveButton(getString(R.string.plus_required_cta)) { _, _ ->
                    startActivity(Intent(this, com.segugio.spike.billing.SegugioPlusActivity::class.java))
                }
                .setNegativeButton(getString(R.string.result_cancel), null)
                .show()
        }
    }

    private fun scheduleReminderWithPermissionCheck() {
        pendingReminderIsScanType = false
        pendingAutoScanRequest = false
        if (requestNotificationPermissionIfNeeded()) return
        ReminderScheduler.scheduleRealReminder(this)
    }

    private fun scheduleScanReminderWithPermissionCheck() {
        pendingReminderIsScanType = true
        pendingAutoScanRequest = false
        if (requestNotificationPermissionIfNeeded()) return
        ReminderScheduler.scheduleScanReminder(this)
    }

    private fun scheduleAutoScanWithPermissionCheck() {
        pendingAutoScanRequest = true
        if (requestNotificationPermissionIfNeeded()) return
        ReminderScheduler.scheduleAutoScan(this)
        updateAutoScanButtonLabel()
    }

    /** Restituisce true se ha dovuto chiedere il permesso (e quindi bisogna aspettare). */
    private fun requestNotificationPermissionIfNeeded(): Boolean {
        // Da Android 13 (API 33) in poi, mostrare notifiche richiede un permesso esplicito.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    notificationPermissionRequestCode
                )
                return true
            }
        }
        return false
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == notificationPermissionRequestCode &&
            grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            when {
                pendingAutoScanRequest -> {
                    ReminderScheduler.scheduleAutoScan(this)
                    updateAutoScanButtonLabel()
                }
                pendingReminderIsScanType -> ReminderScheduler.scheduleScanReminder(this)
                else -> ReminderScheduler.scheduleRealReminder(this)
            }
        }
    }

    /**
     * Rende le sezioni della Dashboard "a fisarmonica": toccando il titolo,
     * il gruppo di pulsanti sotto si apre o si chiude. Serve a rendere la
     * lunga lista di pulsanti più comoda da usare su un telefono vero.
     */
    private fun setupCollapsibleSections() {
        val sections = listOf(
            R.id.headerControlliRapidi to R.id.sectionControlliRapidi,
            R.id.headerSicurezza to R.id.sectionSicurezza,
            R.id.headerComunicazioni to R.id.sectionComunicazioni,
            R.id.headerMinacce to R.id.sectionMinacce,
        )

        for ((headerId, sectionId) in sections) {
            val header = findViewById<android.widget.TextView>(headerId)
            val section = findViewById<android.view.View>(sectionId)

            header.setOnClickListener {
                val isOpening = section.visibility != android.view.View.VISIBLE
                section.visibility = if (isOpening) android.view.View.VISIBLE else android.view.View.GONE

                val text = header.text.toString()
                val withoutArrow = text.substring(2) // rimuove "▸ " o "▾ "
                header.text = (if (isOpening) "▾ " else "▸ ") + withoutArrow
            }
        }
    }
}
