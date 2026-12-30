package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.model.FinanceFormatters

data class WidgetSummarySnapshot(
    val netWorthTry: Double,
    val totalIncomeTry: Double,
    val totalExpenseTry: Double,
    val totalDebtTry: Double,
    val languageCode: String = "tr",
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

object WidgetSnapshotStore {
    private const val PREFS_NAME = "cebimde_widget_snapshot"

    fun saveAndUpdate(context: Context, snapshot: WidgetSummarySnapshot) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("net", snapshot.netWorthTry.toString())
            .putString("inc", snapshot.totalIncomeTry.toString())
            .putString("exp", snapshot.totalExpenseTry.toString())
            .putString("debt", snapshot.totalDebtTry.toString())
            .putString("lang", snapshot.languageCode)
            .putLong("ts", snapshot.updatedAtEpoch)
            .apply()
        notifyWidgetsUpdated(context)
    }

    fun load(context: Context): WidgetSummarySnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSummarySnapshot(
            netWorthTry = prefs.getString("net", null)?.toDoubleOrNull() ?: 0.0,
            totalIncomeTry = prefs.getString("inc", null)?.toDoubleOrNull() ?: 0.0,
            totalExpenseTry = prefs.getString("exp", null)?.toDoubleOrNull() ?: 0.0,
            totalDebtTry = prefs.getString("debt", null)?.toDoubleOrNull() ?: 0.0,
            languageCode = prefs.getString("lang", "tr") ?: "tr",
            updatedAtEpoch = prefs.getLong("ts", System.currentTimeMillis())
        )
    }

    fun notifyWidgetsUpdated(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, FinanceSummaryWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            val intent = Intent(context, FinanceSummaryWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}

class FinanceSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val snapshot = WidgetSnapshotStore.load(context)
        val isEn = snapshot.languageCode.equals("en", ignoreCase = true)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_finance_summary).apply {
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                setTextViewText(
                    R.id.widget_title,
                    if (isEn) "Cebimde Hesap • Summary" else "Cebimde Hesap • Özet"
                )
                setTextViewText(
                    R.id.widget_net_label,
                    if (isEn) "Net Worth" else "Net Varlık Durumu"
                )
                setTextViewText(
                    R.id.widget_updated,
                    FinanceFormatters.formatTime(snapshot.updatedAtEpoch)
                )
                setTextViewText(R.id.widget_net_worth, FinanceFormatters.formatMoney(snapshot.netWorthTry))
                setTextViewText(R.id.widget_income_label, if (isEn) "Income" else "Gelir")
                setTextViewText(R.id.widget_income_value, FinanceFormatters.formatMoney(snapshot.totalIncomeTry))
                setTextViewText(R.id.widget_expense_label, if (isEn) "Expense" else "Gider")
                setTextViewText(R.id.widget_expense_value, FinanceFormatters.formatMoney(snapshot.totalExpenseTry))
                setTextViewText(R.id.widget_debt_label, if (isEn) "Debt" else "Borçlar")
                setTextViewText(R.id.widget_debt_value, FinanceFormatters.formatMoney(snapshot.totalDebtTry))
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
