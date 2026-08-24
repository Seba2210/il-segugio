package com.segugio.spike.common

import android.content.Context
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.segugio.spike.R

/**
 * Mostra una vignetta che spiega cosa sta per fare un controllo, prima di
 * eseguirlo davvero, con la possibilità di dire "non mostrarlo più".
 *
 * Coerente con la filosofia del Segugio: mai un'azione a sorpresa, sempre
 * spiegata prima con parole semplici.
 */
object ExplainDialog {
    private const val PREFS_NAME = "segugio_explain_dialogs"

    fun showBeforeAction(
        context: Context,
        key: String,
        title: String,
        message: String,
        onProceed: () -> Unit
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean("skip_$key", false)) {
            onProceed()
            return
        }

        val padding = (16 * context.resources.displayMetrics.density).toInt()

        val messageView = TextView(context).apply {
            text = message
            textSize = 17f
            setLineSpacing(6f, 1.1f)
            setPadding(0, 0, 0, padding)
        }
        val checkBox = CheckBox(context).apply {
            text = context.getString(R.string.explain_dialog_dont_show_again)
            textSize = 15f
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            addView(messageView)
            addView(checkBox)
        }

        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(container)
            .setPositiveButton(context.getString(R.string.explain_dialog_continue)) { _, _ ->
                if (checkBox.isChecked) {
                    prefs.edit().putBoolean("skip_$key", true).apply()
                }
                onProceed()
            }
            .setNegativeButton(context.getString(R.string.result_cancel), null)
            .show()
    }
}
