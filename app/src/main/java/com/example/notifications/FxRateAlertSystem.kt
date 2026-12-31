package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.MarketRateService
import com.example.data.PreferencesRepository
import com.example.model.FinanceFormatters
import com.example.model.FxAlertDirection
import com.example.model.FxRateAlert
import com.example.model.FxRateAlertEvaluator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object FxRateAlertNotifier {
    const val CHANNEL_ID = "cebimde_rate_alerts"

    fun showTriggeredNotification(
        context: Context,
        alert: FxRateAlert,
        currentRate: Double,
        displayName: String,
        isEn: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)

        val currentStr = "${FinanceFormatters.formatTickerRate(currentRate)} ₺"
        val targetStr = "${FinanceFormatters.formatTickerRate(alert.targetRate)} ₺"
        val title = if (alert.directionEnum == FxAlertDirection.ABOVE) {
            if (isEn) "$displayName crossed $targetStr!" else "$displayName $targetStr seviyesini aştı!"
        } else {
            if (isEn) "$displayName dropped below $targetStr!" else "$displayName $targetStr seviyesinin altına düştü!"
        }
        val body = buildString {
            append(if (isEn) "Current rate: $currentStr" else "Güncel kur: $currentStr")
            if (alert.note.isNotBlank()) append(" • ${alert.note}")
        }

        val notifId = 4100 + (alert.id.hashCode() and 0x0FFF)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Döviz & Emtia Kur Alarmları",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Takip edilen döviz ve emtia kurları hedef seviyeye ulaştığında bildirim gönderir"
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }
}

object FxRateAlertScheduler {
    private const val REQUEST_CODE = 4201
    private const val CHECK_INTERVAL_MS = AlarmManager.INTERVAL_HALF_HOUR

    fun syncSchedule(context: Context, hasEnabledAlerts: Boolean) {
        val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, FxRateAlertReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!hasEnabledAlerts) {
            mgr.cancel(pi)
            return
        }
        val firstTrigger = SystemClock.elapsedRealtime() + CHECK_INTERVAL_MS
        runCatching {
            mgr.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                firstTrigger,
                CHECK_INTERVAL_MS,
                pi
            )
        }
    }
}

class FxRateAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsRepo = PreferencesRepository(appContext)
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.fxRateAlerts.none { it.enabled }) {
                    FxRateAlertScheduler.syncSchedule(appContext, hasEnabledAlerts = false)
                    return@launch
                }
                val service = MarketRateService()
                val res = service.fetchLiveRates(prefs.rateSource)
                val quotes = res.getOrNull().orEmpty()
                if (quotes.isEmpty()) return@launch

                prefsRepo.saveCachedRates(System.currentTimeMillis(), service.serializeQuotes(quotes))
                val eval = FxRateAlertEvaluator.evaluate(prefs.fxRateAlerts, quotes)
                if (eval.updatedAlerts != prefs.fxRateAlerts) {
                    prefsRepo.saveFxRateAlerts(eval.updatedAlerts)
                }
                val quoteByCode = quotes.associateBy { it.code.uppercase() }
                val isEn = prefs.appLanguage.equals("EN", ignoreCase = true)
                eval.newlyTriggered.forEach { (alert, currentRate) ->
                    val name = quoteByCode[alert.code.uppercase()]?.displayName ?: alert.code
                    FxRateAlertNotifier.showTriggeredNotification(
                        context = appContext,
                        alert = alert,
                        currentRate = currentRate,
                        displayName = name,
                        isEn = isEn
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
