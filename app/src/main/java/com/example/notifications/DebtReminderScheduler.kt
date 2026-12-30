package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.UserProfile
import java.util.Calendar

private const val PREF_SCHEDULED_ALARMS = "cebimde_scheduled_alarms"
private const val KEY_IDS = "scheduled_ids"

object DebtReminderScheduler {

    private data class ScheduledAlert(
        val requestCode: Int,
        val triggerEpoch: Long,
        val title: String,
        val message: String
    )

    fun syncScheduledNotifications(
        context: Context,
        debts: List<DebtRecord>,
        transactions: List<FinanceTransaction>,
        accounts: List<BankAccount>,
        profile: UserProfile?
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val alerts = mutableListOf<ScheduledAlert>()

        // 1. Debts & Bank Loans (strictly skip if notificationEnabled == false, completed, or dueDateEpoch == null)
        debts.filter { !it.deleted && !it.archived && !it.hidden && !it.isCompletedLoan() && it.remainingAmount > 0.0 }
            .forEach { debt ->
                val schedule = debt.buildNotificationSchedule(now) ?: return@forEach
                val amountToPay = debt.duePaymentAmount()
                val amountLabel = FinanceFormatters.formatMoney(amountToPay, debt.currency)
                val leadTrigger = schedule.reminderEpoch
                if (leadTrigger > now + 60_000L && schedule.leadDays > 0) {
                    alerts += ScheduledAlert(
                        requestCode = ("debt_lead_${debt.id}").hashCode(),
                        triggerEpoch = leadTrigger,
                        title = "${debt.personOrBank} - ${if (debt.isInstallmentLoan()) "Taksit Yaklaşıyor" else "Ödeme Yaklaşıyor"}",
                        message = "${schedule.title} için ${schedule.leadDays} gün kaldı ($amountLabel)."
                    )
                }
                val dueTrigger = schedule.dueDateEpoch
                if (dueTrigger > now + 60_000L) {
                    alerts += ScheduledAlert(
                        requestCode = ("debt_due_${debt.id}").hashCode(),
                        triggerEpoch = dueTrigger,
                        title = "${debt.personOrBank} - ${if (debt.isInstallmentLoan()) "Taksit Günü" else "Vade Günü"}",
                        message = "${schedule.title} ödemesinin son günü bugün ($amountLabel)."
                    )
                }
            }

        // 2. Credit Cards with dueDay & debt > 0
        accounts.filter { !it.deleted && !it.archived && !it.disabled && it.accountType == "KREDI_KARTI" && (it.dueDay ?: 0) > 0 && it.currentDebt > 0.0 }
            .forEach { card ->
                val dueEpoch = nextMonthlyOccurrence(card.dueDay ?: 15, hour = 9)
                val leadEpoch = dueEpoch - 2 * 86_400_000L
                val amountLabel = FinanceFormatters.formatMoney(card.currentDebt, card.currency)
                if (leadEpoch > now + 60_000L) {
                    alerts += ScheduledAlert(
                        requestCode = ("card_lead_${card.id}").hashCode(),
                        triggerEpoch = leadEpoch,
                        title = "${card.bankName} *${card.last4Digits ?: ""} Son Ödeme",
                        message = "${card.accountName} kart ekstreniz ($amountLabel) için son 2 gün."
                    )
                }
                if (dueEpoch > now + 60_000L) {
                    alerts += ScheduledAlert(
                        requestCode = ("card_due_${card.id}").hashCode(),
                        triggerEpoch = dueEpoch,
                        title = "${card.bankName} - Ekstre Son Ödeme Günü",
                        message = "${card.accountName} kartınızın son ödeme günü bugün ($amountLabel)."
                    )
                }
            }

        // 3. Regular expenses with dueDay & Rental income raise dates
        transactions.filter { !it.deleted && !it.archived && !it.hidden && !it.contractEnded && it.regular }
            .forEach { tx ->
                val dueDay = tx.dueDay
                if (tx.kind == "EXPENSE" && dueDay != null && dueDay > 0) {
                    val trigger = nextMonthlyOccurrence(dueDay, hour = 9)
                    if (trigger > now + 60_000L) {
                        alerts += ScheduledAlert(
                            requestCode = ("bill_due_${tx.id}").hashCode(),
                            triggerEpoch = trigger,
                            title = "${tx.title} Ödeme Günü",
                            message = "${tx.category} ödemeniz (${FinanceFormatters.formatMoney(tx.amountTry)}) bugün vadesinde."
                        )
                    }
                }
                val rMonth = tx.rentRaiseMonth
                val rDay = tx.rentRaiseDay
                if (tx.kind == "INCOME" && tx.category.contains("Kira", ignoreCase = true) && rMonth != null && rDay != null) {
                    val curYear = Calendar.getInstance().get(Calendar.YEAR)
                    val alreadyAppliedThisYear = (tx.lastRaiseAppliedYear ?: 0) >= curYear
                    val raiseEpoch = nextYearlyOccurrence(rMonth, rDay, hour = 10, forceNextYear = alreadyAppliedThisYear)
                    if (raiseEpoch > now + 60_000L) {
                        alerts += ScheduledAlert(
                            requestCode = ("rent_raise_${tx.id}").hashCode(),
                            triggerEpoch = raiseEpoch,
                            title = "Kira Artış Dönemi: ${tx.title}",
                            message = "${tx.tenantName?.takeIf { it.isNotBlank() } ?: "Kiracı"} için yıllık kira artış tarihi geldi."
                        )
                    }
                }
            }

        // 4. Career salary payday & raise check date
        val activeSalary = profile?.currentSalary ?: 0.0
        if (activeSalary > 0.0) {
            val payDay = (profile?.salaryPayDay ?: 5).coerceIn(1, 31)
            val payHour = (profile?.salaryPayHour ?: 21).coerceIn(0, 23)
            val payMinute = (profile?.salaryPayMinute ?: 0).coerceIn(0, 59)
            val salaryEpoch = nextMonthlyOccurrence(payDay, hour = payHour, minute = payMinute)
            if (salaryEpoch > now + 60_000L) {
                alerts += ScheduledAlert(
                    requestCode = "profile_salary_payday".hashCode(),
                    triggerEpoch = salaryEpoch,
                    title = "Maaş Ödeme Zamanı",
                    message = "${FinanceFormatters.formatMoney(activeSalary, profile?.salaryCurrency ?: "TRY")} tutarındaki maaşınız bugün saat ${"%02d:%02d".format(payHour, payMinute)} itibarıyla yatabilir."
                )
            }
        }
        val raiseMonth = profile?.raiseMonth ?: 1
        val raiseDay = profile?.raiseDay ?: 1
        val raiseEpoch = nextYearlyOccurrence(raiseMonth, raiseDay, hour = 10)
        if (raiseEpoch > now + 60_000L && (profile != null)) {
            alerts += ScheduledAlert(
                requestCode = "profile_salary_raise".hashCode(),
                triggerEpoch = raiseEpoch,
                title = "Yıllık Maaş Zam Dönemi",
                message = "Planlanan maaş zam tarihiniz geldi. Güncel maaşınızı işlemeyi unutmayın."
            )
        }

        // Cancel old request codes not present in the new schedule
        val prefs = context.getSharedPreferences(PREF_SCHEDULED_ALARMS, Context.MODE_PRIVATE)
        val oldIds = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        val newIdSet = alerts.map { it.requestCode }.toSet()

        (oldIds - newIdSet).forEach { code ->
            cancelAlarm(context, alarmManager, code)
        }

        alerts.take(40).forEach { alert ->
            scheduleAlarm(context, alarmManager, alert)
        }

        prefs.edit().putStringSet(KEY_IDS, newIdSet.map { it.toString() }.toSet()).apply()
    }

    private fun scheduleAlarm(context: Context, alarmManager: AlarmManager, alert: ScheduledAlert) {
        val intent = Intent(context, DebtReminderReceiver::class.java).apply {
            putExtra(DebtReminderReceiver.EXTRA_NOTIFICATION_ID, alert.requestCode)
            putExtra(DebtReminderReceiver.EXTRA_TITLE, alert.title)
            putExtra(DebtReminderReceiver.EXTRA_MESSAGE, alert.message)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alert.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alert.triggerEpoch, pi)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, DebtReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun atNineAmOnDay(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun nextMonthlyOccurrence(dayOfMonth: Int, hour: Int, minute: Int = 0): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now) {
            cal.add(Calendar.MONTH, 1)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
        return cal.timeInMillis
    }

    private fun nextYearlyOccurrence(
        month1Based: Int,
        dayOfMonth: Int,
        hour: Int,
        forceNextYear: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val monthIdx = (month1Based - 1).coerceIn(0, 11)
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.MONTH, monthIdx)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceNextYear || cal.timeInMillis <= now) {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.YEAR, 1)
            cal.set(Calendar.MONTH, monthIdx)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
        }
        return cal.timeInMillis
    }
}
