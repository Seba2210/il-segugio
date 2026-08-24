package com.segugio.spike.scan

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.segugio.spike.R

enum class RowStatus { WAITING, ACTIVE, OK, FLAGGED }

data class ScanRow(
    val app: AppInfoLite,
    var status: RowStatus,
    var isKnownForSummary: Boolean = true
)

class ScanAdapter(context: Context, private val rows: List<ScanRow>) :
    ArrayAdapter<ScanRow>(context, R.layout.item_scan_app, rows) {

    private val activeRowColor = Color.parseColor("#212A3E") // bg_panel, coerente col tema

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_scan_app, parent, false)

        val row = rows[position]
        view.findViewById<TextView>(R.id.txtAppName).text = row.app.appName

        val iconView = view.findViewById<ImageView>(R.id.imgAppIcon)
        try {
            iconView.setImageDrawable(context.packageManager.getApplicationIcon(row.app.packageName))
        } catch (e: PackageManager.NameNotFoundException) {
            iconView.setImageResource(android.R.drawable.sym_def_app_icon)
        }

        val statusView = view.findViewById<TextView>(R.id.txtAppStatus)
        val statusIcon = view.findViewById<ImageView>(R.id.imgStatusSegugio)
        statusIcon.visibility = ImageView.GONE
        statusView.visibility = TextView.VISIBLE

        statusView.text = when (row.status) {
            RowStatus.WAITING -> ""
            RowStatus.ACTIVE -> "\uD83D\uDC15" // emoji cane, il Segugio sta annusando qui
            RowStatus.OK -> "\u2713"
            RowStatus.FLAGGED -> "\u26A0"
        }
        statusView.setTextColor(
            when (row.status) {
                RowStatus.OK -> Color.parseColor("#7FA37A") // sage, coerente col brand
                RowStatus.FLAGGED -> Color.parseColor("#C97B3D") // ember
                else -> Color.parseColor("#D9A441") // gold, per lo stato "in corso"
            }
        )

        // Un piccolo risalto sulla riga controllata proprio ora, come fanno
        // le scansioni di sicurezza dei telefoni Samsung.
        view.setBackgroundColor(if (row.status == RowStatus.ACTIVE) activeRowColor else Color.TRANSPARENT)

        return view
    }
}
