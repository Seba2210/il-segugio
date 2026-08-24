package com.segugio.spike.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.segugio.spike.R
import com.segugio.spike.diary.DiaryEntry
import com.segugio.spike.diary.DiaryStore

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.showRestartReminder(context)
        DiaryStore.addEntry(
            context,
            context.getString(R.string.diary_restart_reminder_shown),
            DiaryEntry.Tone.INFO
        )
    }
}
