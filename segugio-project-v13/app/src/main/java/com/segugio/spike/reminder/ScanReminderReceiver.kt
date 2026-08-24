package com.segugio.spike.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.segugio.spike.R
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore

class ScanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.showScanReminder(context)
        DiaryStore.addEntry(
            context,
            context.getString(R.string.diary_scan_reminder_shown),
            DiaryEntry.Tone.INFO
        )
    }
}
