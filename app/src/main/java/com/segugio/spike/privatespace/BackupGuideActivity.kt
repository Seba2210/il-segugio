package com.segugio.spike.privatespace

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.segugio.spike.R
import com.segugio.spike.sideloading.NativeSettingsGuide

class BackupGuideActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup_guide)

        findViewById<Button>(R.id.btnOpenBackupSettingsGuide).setOnClickListener {
            NativeSettingsGuide.openBackupSettings(this)
        }
    }
}
