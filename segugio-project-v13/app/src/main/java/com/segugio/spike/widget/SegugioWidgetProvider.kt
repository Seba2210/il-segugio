package com.segugio.spike.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.segugio.spike.R
import com.segugio.spike.protection.ProtectionScoreActivity
import com.segugio.spike.protection.ProtectionScoreHistoryStore
import com.segugio.spike.protection.ProtectionStatusCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Widget per la schermata Home: mostra lo stesso semaforo (Verde/Giallo/Rosso)
 * della schermata "Il tuo livello di protezione", senza percentuali - stessa
 * scelta fatta lì, per non dare un falso senso di sicurezza con un numero.
 *
 * Espandibile (Segugio Plus, nuovo): ingrandendo il widget dalla Home compare
 * anche l'orario dell'ultimo controllo e i pallini degli ultimi giorni. La
 * versione piccola resta identica a prima - resizeMode="none" è stato
 * rimosso da segugio_widget_info.xml per permettere il ridimensionamento.
 */
class SegugioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        // L'utente ha ridimensionato il widget dalla Home: ridisegniamo,
        // scegliendo il layout compatto o quello espanso in base alla
        // larghezza attuale.
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        // Sotto questa larghezza (dp) resta il layout compatto originale; da
        // qui in su, ingrandendo il widget, compare la versione con più dettagli.
        private const val EXPANDED_WIDTH_THRESHOLD_DP = 250

        private val dotIds = intArrayOf(
            R.id.widgetDot1, R.id.widgetDot2, R.id.widgetDot3, R.id.widgetDot4,
            R.id.widgetDot5, R.id.widgetDot6, R.id.widgetDot7
        )

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val isExpanded = isWidgetWideEnough(appWidgetManager, appWidgetId)
            val layoutRes = if (isExpanded) R.layout.widget_segugio_expanded else R.layout.widget_segugio
            val views = RemoteViews(context.packageName, layoutRes)

            // Il widget è comodità (Segugio Plus): senza Plus mostra un invito
            // a scoprirlo, invece del vero stato di sicurezza - quello resta
            // sempre disponibile gratis aprendo l'app.
            if (!com.segugio.spike.billing.BillingHelper.isPlusUnlocked(context)) {
                views.setTextViewText(R.id.widgetIcon, "🐕")
                views.setTextViewText(R.id.widgetStatus, context.getString(R.string.widget_plus_locked))
                val plusIntent = Intent(context, com.segugio.spike.billing.SegugioPlusActivity::class.java)
                val plusPendingIntent = PendingIntent.getActivity(
                    context, 0, plusIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widgetContainer, plusPendingIntent)
                appWidgetManager.updateAppWidget(appWidgetId, views)
                return
            }

            val summary = ProtectionStatusCalculator.compute(context)

            val (icon, statusText) = when (summary.overallLevel) {
                ProtectionStatusCalculator.OverallLevel.OK -> "🟢" to context.getString(R.string.widget_status_ok)
                ProtectionStatusCalculator.OverallLevel.WARNING -> "🟡" to context.getString(R.string.widget_status_warning, summary.totalIssues)
                ProtectionStatusCalculator.OverallLevel.CRITICAL -> "🔴" to context.getString(R.string.widget_status_critical, summary.criticalCount)
            }

            views.setTextViewText(R.id.widgetIcon, icon)
            views.setTextViewText(R.id.widgetStatus, statusText)

            // Registriamo anche da qui lo stato di oggi nello storico: così il
            // "confronto nel tempo" si costruisce da solo anche solo guardando
            // il widget, senza dover aprire "Livello di protezione".
            ProtectionScoreHistoryStore.recordToday(context, summary.overallLevel)

            if (isExpanded) {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                views.setTextViewText(
                    R.id.widgetLastCheck,
                    context.getString(R.string.widget_last_check, timeFormat.format(Date()))
                )
                populateHistoryDots(context, views)
            }

            val intent = Intent(context, ProtectionScoreActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetContainer, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun isWidgetWideEnough(appWidgetManager: AppWidgetManager, appWidgetId: Int): Boolean {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            return minWidth >= EXPANDED_WIDTH_THRESHOLD_DP
        }

        /** Riempie i 7 pallini (dal più vecchio al più recente), nascondendo quelli senza dati. */
        private fun populateHistoryDots(context: Context, views: RemoteViews) {
            val history = ProtectionScoreHistoryStore.getHistory(context).takeLast(dotIds.size)
            val padCount = dotIds.size - history.size

            dotIds.forEachIndexed { index, viewId ->
                val historyIndex = index - padCount
                if (historyIndex in history.indices) {
                    val dotText = when (history[historyIndex].level) {
                        ProtectionStatusCalculator.OverallLevel.OK -> "🟢"
                        ProtectionStatusCalculator.OverallLevel.WARNING -> "🟡"
                        ProtectionStatusCalculator.OverallLevel.CRITICAL -> "🔴"
                    }
                    views.setTextViewText(viewId, dotText)
                    views.setViewVisibility(viewId, View.VISIBLE)
                } else {
                    views.setViewVisibility(viewId, View.GONE)
                }
            }
        }

        /** Chiamato da DashboardActivity dopo azioni che possono cambiare lo stato. */
        fun requestUpdate(context: Context) {
            val intent = Intent(context, SegugioWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            val ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(android.content.ComponentName(context, SegugioWidgetProvider::class.java))
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            context.sendBroadcast(intent)
        }
    }
}
