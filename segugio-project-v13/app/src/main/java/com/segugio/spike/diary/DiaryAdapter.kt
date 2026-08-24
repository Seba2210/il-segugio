package com.segugio.spike.diary

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.segugio.spike.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DiaryAdapter(context: Context, private val entries: List<DiaryEntry>) :
    ArrayAdapter<DiaryEntry>(context, R.layout.item_diary_entry, entries) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_diary_entry, parent, false)

        val entry = entries[position]
        view.findViewById<TextView>(R.id.txtEntryTime).text = formatTimestamp(entry.timestampMillis)
        view.findViewById<TextView>(R.id.txtEntryText).text = entry.text

        val color = when (entry.tone) {
            DiaryEntry.Tone.CALM -> Color.parseColor("#7FA37A")
            DiaryEntry.Tone.INFO -> Color.parseColor("#D9A441")
            DiaryEntry.Tone.ALERT -> Color.parseColor("#C97B3D")
        }
        view.findViewById<View>(R.id.dotTone).setBackgroundColor(color)

        return view
    }

    private fun formatTimestamp(millis: Long): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = millis }
        val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALY)

        val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)

        now.add(Calendar.DAY_OF_YEAR, -1)
        val isYesterday = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)

        val dayLabel = when {
            sameDay -> "Oggi"
            isYesterday -> "Ieri"
            else -> SimpleDateFormat("d MMM", Locale.ITALY).format(then.time)
        }
        return "$dayLabel, ${timeFormat.format(then.time)}"
    }
}
