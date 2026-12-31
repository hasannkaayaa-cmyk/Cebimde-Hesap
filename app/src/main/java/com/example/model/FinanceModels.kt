package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AccountType(val label: String) {
    VADESIZ("Vadesiz Hesap"),
    VADELI("Vadeli Hesap"),
    KREDI_KARTI("Kredi Kartı"),
    DOVIZ_EMTIA("Döviz / Emtia Hesabı"),
    YATIRIM("Yatırım / Birikim");

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: VADESIZ
    }
}

enum class TxKind(val label: String) {
    EXPENSE("Gider"),
    INCOME("Gelir"),
    TRANSFER("Aktarım");

    companion object {
        fun fromRaw(raw: String?): TxKind =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class DebtDirection(val label: String) {
    BORROWED("Aldığım Borç"),
    LENT("Verdiğim Borç (Alacak)"),
    LOAN("Banka Kredisi");

    companion object {
        fun fromRaw(raw: String?): DebtDirection =
            entries.firstOrNull { it.name == raw } ?: BORROWED
    }
}

enum class DebtDueStatus(val label: String) {
    OVERDUE("Gecikmiş"),
    DUE_TODAY("Bugün Vadeli"),
    UPCOMING_SOON("Yaklaşıyor"),
    SCHEDULED("Planlı"),
    NO_DUE_DATE("Vade Tarihi Yok")
}

data class DebtNotificationSchedule(
    val debtId: String,
    val title: String,
    val dueDateEpoch: Long,
    val reminderEpoch: Long,
    val leadDays: Int,
    val status: DebtDueStatus,
    val remainingAmount: Double,
    val currency: String
)

data class DebtDueSummary(
    val overdueCount: Int = 0,
    val dueTodayCount: Int = 0,
    val upcomingSoonCount: Int = 0,
    val totalScheduledCount: Int = 0
)

enum class ReminderType(val label: String) {
    PAYMENT("Ödeme Hatırlatıcısı"),
    CARD_DUE("Ekstre / Kredi Kartı"),
    MATURITY("Vadeli Hesap Vadesi"),
    RATE_STALE("Kur Güncelleme"),
    SALARY_CHECK("Maaş Kontrolü"),
    AUTO_TRANSFER("Otomatik Aktarım"),
    RAISE_CHECK("Zam Dönemi"),
    RATE_ALERT("Kur Alarmı"),
    AI_ANOMALY("Yapay Zeka Önerisi");

    companion object {
        fun fromRaw(raw: String?): ReminderType =
            entries.firstOrNull { it.name == raw } ?: PAYMENT
    }
}

enum class PowerSavingMode(val key: String, val label: String) {
    OFF("OFF", "Kapalı"),
    BALANCED("BALANCED", "Dengeli Tasarruf"),
    ULTRA("ULTRA", "Ultra Tasarruf");

    companion object {
        fun fromKey(key: String?): PowerSavingMode =
            entries.firstOrNull { it.key == key } ?: OFF
    }
}

enum class ExportScope(val label: String) {
    ALL("Tüm Finansal Özet"),
    DEBTS("Borç & Alacaklar"),
    INCOMES("Gelirler"),
    EXPENSES("Giderler & KDV"),
    CARD_STATEMENT("Kredi Kartı Ekstresi")
}

enum class ExportFormat(val label: String, val ext: String, val mime: String) {
    PDF("PDF Rapor (Grafikli)", "pdf", "application/pdf"),
    EXCEL("Excel (.xls Tablo)", "xls", "application/vnd.ms-excel")
}

enum class AppLanguage(val code: String, val label: String) {
    TR("tr", "Türkçe"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TR
    }
}

enum class FloatingActionId(val defaultTitle: String) {
    QUICK_ADD("Hızlı Ekle"),
    AI_ASSISTANT("Yapay Zekâ"),
    SEARCH("Arama"),
    CALCULATOR("Hesap Makinesi"),
    EXPORT("Dışa Aktar"),
    BUG_NOTE("Hata, Öneri ve Not")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val workplace: String? = null,
    val jobTitle: String? = null,
    val hireDateEpoch: Long? = null,
    val currentSalary: Double? = null,
    val salaryCurrency: String? = null,
    val salaryPayDay: Int? = null,
    val salaryPayHour: Int? = null,
    val salaryPayMinute: Int? = null,
    val salaryPaidNextMonth: Boolean = true,
    val salaryAccountId: String? = null,
    val raiseMonth: Int? = null,
    val raiseDay: Int? = null,
    val autoTransferTargetId: String? = null,
    val autoTransferAmount: Double? = null,
    val careerLocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankName: String = "",
    val accountName: String = "",
    val accountType: String = AccountType.VADESIZ.name,
    val currency: String = "TRY",
    val balance: Double = 0.0,
    val flexLimit: Double = 0.0,
    val flexDebt: Double = 0.0,
    val flexStatementDay: Int? = null,
    val creditLimit: Double = 0.0,
    val currentDebt: Double = 0.0,
    val last4Digits: String? = null,
    val statementDay: Int? = null,
    val dueDay: Int? = null,
    val interestRate: Double? = null,
    val termDays: Int? = null,
    val maturityDateEpoch: Long? = null,
    val entryRate: Double? = null,
    val salaryAccount: Boolean = false,
    val sortOrder: Long = 0L,
    val requireAuthToView: Boolean = false,
    val disabled: Boolean = false,
    val archived: Boolean = false,
    val deleted: Boolean = false,
    val archivedAtEpoch: Long? = null,
    val deletedAtEpoch: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AccountType get() = AccountType.fromRaw(accountType)
    /** Unified banking-app balance for checking accounts (positive = cash, negative = KMH overdraft used). */
    fun netCheckingBalance(): Double = if (typeEnum == AccountType.VADESIZ) balance - flexDebt else balance
    /** Unified banking-app balance for credit cards (positive = overpayment credit, negative = debt). */
    fun netCardBalance(): Double = if (typeEnum == AccountType.KREDI_KARTI) balance - currentDebt else balance
    /** Normalizes VADESIZ (balance vs flexDebt) and KREDI_KARTI (balance vs currentDebt) so both are never positive simultaneously. */
    fun normalizedBalances(): BankAccount = when (typeEnum) {
        AccountType.VADESIZ -> {
            val net = balance - flexDebt
            when {
                net > 0.009 -> copy(balance = net, flexDebt = 0.0)
                net < -0.009 -> copy(balance = 0.0, flexDebt = -net)
                else -> copy(balance = 0.0, flexDebt = 0.0)
            }
        }
        AccountType.KREDI_KARTI -> {
            val net = balance - currentDebt
            when {
                net > 0.009 -> copy(balance = net, currentDebt = 0.0)
                net < -0.009 -> copy(balance = 0.0, currentDebt = -net)
                else -> copy(balance = 0.0, currentDebt = 0.0)
            }
        }
        else -> this
    }
    fun payableDebt(): Double = when (typeEnum) {
        AccountType.KREDI_KARTI -> (-netCardBalance()).coerceAtLeast(0.0)
        AccountType.VADESIZ -> (-netCheckingBalance()).coerceAtLeast(0.0)
        else -> 0.0
    }
    /** Converts an amount in this account's currency to TRY using live rate, falling back to entryRate when offline. */
    fun effectiveTryRate(liveRate: Double?): Double = when {
        currency.isBlank() || currency.equals("TRY", ignoreCase = true) -> 1.0
        liveRate != null && liveRate > 0.0 -> liveRate
        (entryRate ?: 0.0) > 0.0 -> entryRate!!
        else -> 1.0
    }
}

data class BugNoteEntry(
    val id: String,
    val text: String,
    val createdAtEpoch: Long,
    val category: String = "HATA",
    val screenName: String = "",
    val errorMessage: String = "",
    val screenshotPath: String? = null,
    val resolved: Boolean = false,
    val archived: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = TxKind.EXPENSE.name,
    val regular: Boolean = false,
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val currency: String = "TRY",
    val amountTry: Double = 0.0,
    val vatRate: Double = 0.0,
    val vatAmount: Double = 0.0,
    val accountId: String? = null,
    val targetAccountId: String? = null,
    val cardLast4: String? = null,
    val familyMember: String? = null,
    val recipient: String? = null,
    val invoiceNo: String? = null,
    val invoiceTime: String? = null,
    val contractNo: String? = null,
    val installationNo: String? = null,
    val utilityProvider: String? = null,
    val consumptionAmount: Double? = null,
    val consumptionUnit: String? = null,
    val readingDays: Int? = null,
    val tenantName: String? = null,
    val rentRaiseMonth: Int? = null,
    val rentRaiseDay: Int? = null,
    val lastRaiseAppliedYear: Int? = null,
    val receiptHash: String? = null,
    val invoiceDateEpoch: Long? = null,
    val recordDateEpoch: Long? = null,
    val paymentDateEpoch: Long = System.currentTimeMillis(),
    val dueDay: Int? = null,
    val reminderEpoch: Long? = null,
    val sortOrder: Long = 0L,
    val variableBill: Boolean = false,
    val autoPay: Boolean = false,
    @get:PropertyName("isPaid") val isPaid: Boolean = false,
    val contractEnded: Boolean = false,
    val contractEndedAtEpoch: Long? = null,
    val notes: String? = null,
    val lineItemsJson: String? = null,
    val hidden: Boolean = false,
    val archived: Boolean = false,
    val deleted: Boolean = false,
    val archivedAtEpoch: Long? = null,
    val deletedAtEpoch: Long? = null,
    val aiFlagged: Boolean = false,
    val aiSuggestion: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val kindEnum: TxKind get() = TxKind.fromRaw(kind)

    @Exclude
    fun effectiveBillingDateEpoch(): Long =
        invoiceDateEpoch?.takeIf { it > 0L }
            ?: paymentDateEpoch.takeIf { it > 0L }
            ?: recordDateEpoch
            ?: paymentDateEpoch

    @Exclude
    fun parsedLineItems(): List<ReceiptLineItem> =
        ReceiptLineItemCodec.decode(lineItemsJson)

    @Exclude
    fun lineItemCount(): Int =
        if (lineItemsJson.isNullOrBlank()) 0 else parsedLineItems().size

    @Exclude
    fun assignedLineItemMembers(): List<String> =
        parsedLineItems()
            .flatMap { it.assignments }
            .filter { it.memberName.isNotBlank() && it.amount > 0.0 }
            .map { it.memberName.trim() }
            .distinctBy { it.lowercase() }

    /**
     * Exact TRY share of this transaction belonging to [memberKey] (blank = personal / unassigned).
     * Explicit "Kendim" / "Kişisel" line-item assignments map into the blank personal bucket so
     * they never double-count or spawn duplicate chart slices.
     */
    @Exclude
    fun familyMemberExpenseShareTry(memberKey: String): Double {
        if (kind != TxKind.EXPENSE.name || amountTry <= 0.0) return 0.0
        val items = if (lineItemsJson.isNullOrBlank()) emptyList() else parsedLineItems()
        val scale = if (amount > 0.0) amountTry / amount else 1.0
        val assignedShares = items.flatMap { it.assignments }.filter { it.memberName.isNotBlank() && it.amount > 0.0 }
        val queryingPersonal = isPersonalAssignee(memberKey)
        if (assignedShares.isEmpty()) {
            val matches = if (queryingPersonal) familyMember.isNullOrBlank() || isPersonalAssignee(familyMember.orEmpty())
            else familyMember.equals(memberKey, ignoreCase = true)
            return if (matches) amountTry else 0.0
        }
        val totalAssignedTry = assignedShares.sumOf { it.amount * scale }.coerceAtMost(amountTry)
        val remainderTry = (amountTry - totalAssignedTry).coerceAtLeast(0.0)
        return if (queryingPersonal) {
            val personalItemShareTry = assignedShares
                .filter { isPersonalAssignee(it.memberName) }
                .sumOf { it.amount * scale }
            val ownerRemainderTry = if (familyMember.isNullOrBlank() || isPersonalAssignee(familyMember.orEmpty())) {
                remainderTry
            } else 0.0
            (personalItemShareTry + ownerRemainderTry).coerceAtMost(amountTry)
        } else {
            val itemShareTry = assignedShares
                .filter { it.memberName.equals(memberKey, ignoreCase = true) }
                .sumOf { it.amount * scale }
            val ownerRemainderTry = if (familyMember.equals(memberKey, ignoreCase = true)) remainderTry else 0.0
            (itemShareTry + ownerRemainderTry).coerceAtMost(amountTry)
        }
    }
}

fun isPersonalAssignee(name: String): Boolean {
    val clean = name.trim().lowercase()
    return clean.isEmpty() || clean == "kendim" || clean == "kişisel" || clean == "kisisel" || clean == "personal" || clean == "self"
}

@Keep
@IgnoreExtraProperties
data class DebtRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val direction: String = DebtDirection.BORROWED.name,
    val regular: Boolean = false,
    val title: String = "",
    val personOrBank: String = "",
    val contactPhone: String? = null,
    val currency: String = "TRY",
    val originalAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val rateAtBorrowDate: Double = 1.0,
    val borrowDateEpoch: Long = System.currentTimeMillis(),
    val dueDateEpoch: Long? = null,
    val finalDueDateEpoch: Long? = null,
    val reminderDaysBefore: Int? = 1,
    val notificationEnabled: Boolean = true,
    val interestRate: Double? = null,
    val deductionFee: Double? = null,
    val totalRepayment: Double? = null,
    val savingsGoalTry: Double? = null,
    val installmentCount: Int? = null,
    val paidInstallments: Int? = null,
    val installmentAmount: Double? = null,
    val autoPayAccountId: String? = null,
    val familyMember: String? = null,
    val notes: String? = null,
    val sortOrder: Long = 0L,
    val hidden: Boolean = false,
    val archived: Boolean = false,
    val deleted: Boolean = false,
    val archivedAtEpoch: Long? = null,
    val deletedAtEpoch: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val directionEnum: DebtDirection get() = DebtDirection.fromRaw(direction)

    @Exclude
    fun isInstallmentLoan(): Boolean =
        (installmentCount ?: 0) > 0 && (installmentAmount ?: 0.0) > 0.0

    @Exclude
    fun remainingInstallmentsCount(): Int {
        val total = installmentCount ?: 0
        if (total <= 0) return 0
        return (total - (paidInstallments ?: 0)).coerceAtLeast(0)
    }

    @Exclude
    fun isCompletedLoan(): Boolean {
        val total = installmentCount ?: 0
        return remainingAmount <= 0.01 || (total > 0 && (paidInstallments ?: 0) >= total)
    }

    @Exclude
    fun duePaymentAmount(): Double {
        return if (isInstallmentLoan()) {
            val inst = installmentAmount ?: 0.0
            if (remainingAmount > 0.0) minOf(inst, remainingAmount) else inst
        } else {
            remainingAmount.coerceAtLeast(0.0)
        }
    }

    @Exclude
    fun effectiveFinalDueDateEpoch(): Long? {
        if (finalDueDateEpoch != null && finalDueDateEpoch > 0L) return finalDueDateEpoch
        val due = dueDateEpoch ?: return null
        val total = installmentCount ?: 0
        if (total <= 0) return null
        val rem = remainingInstallmentsCount().coerceAtLeast(1)
        return Calendar.getInstance().apply {
            timeInMillis = due
            add(Calendar.MONTH, rem - 1)
        }.timeInMillis
    }

    @Exclude
    fun daysUntilDue(nowMillis: Long = System.currentTimeMillis()): Int? {
        val due = dueDateEpoch ?: return null
        val startOfToday = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfDue = Calendar.getInstance().apply {
            timeInMillis = due
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((startOfDue - startOfToday) / 86_400_000L).toInt()
    }

    @Exclude
    fun resolveDueStatus(nowMillis: Long = System.currentTimeMillis()): DebtDueStatus {
        val days = daysUntilDue(nowMillis) ?: return DebtDueStatus.NO_DUE_DATE
        return when {
            days < 0 -> DebtDueStatus.OVERDUE
            days == 0 -> DebtDueStatus.DUE_TODAY
            days <= 5 -> DebtDueStatus.UPCOMING_SOON
            else -> DebtDueStatus.SCHEDULED
        }
    }

    @Exclude
    fun buildNotificationSchedule(nowMillis: Long = System.currentTimeMillis()): DebtNotificationSchedule? {
        if (!notificationEnabled || isCompletedLoan() || deleted || archived || hidden) return null
        val due = dueDateEpoch ?: return null
        val lead = (reminderDaysBefore ?: 0).coerceIn(0, 30)
        val triggerEpoch = Calendar.getInstance().apply {
            timeInMillis = due
            add(Calendar.DAY_OF_YEAR, -lead)
        }.timeInMillis
        return DebtNotificationSchedule(
            debtId = id,
            title = title.ifBlank { personOrBank },
            dueDateEpoch = due,
            reminderEpoch = triggerEpoch,
            leadDays = lead,
            status = resolveDueStatus(nowMillis),
            remainingAmount = duePaymentAmount(),
            currency = currency
        )
    }
}

fun computeDebtDueSummary(debts: List<DebtRecord>, nowMillis: Long = System.currentTimeMillis()): DebtDueSummary {
    var overdue = 0
    var dueToday = 0
    var upcoming = 0
    var scheduled = 0
    debts.forEach { debt ->
        if (!debt.deleted && !debt.archived && !debt.hidden && debt.remainingAmount > 0.0) {
            when (debt.resolveDueStatus(nowMillis)) {
                DebtDueStatus.OVERDUE -> {
                    overdue++
                    scheduled++
                }
                DebtDueStatus.DUE_TODAY -> {
                    dueToday++
                    scheduled++
                }
                DebtDueStatus.UPCOMING_SOON -> {
                    upcoming++
                    scheduled++
                }
                DebtDueStatus.SCHEDULED -> scheduled++
                DebtDueStatus.NO_DUE_DATE -> Unit
            }
        }
    }
    return DebtDueSummary(
        overdueCount = overdue,
        dueTodayCount = dueToday,
        upcomingSoonCount = upcoming,
        totalScheduledCount = scheduled
    )
}

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val reminderType: String = ReminderType.PAYMENT.name,
    val relatedId: String? = null,
    val amount: Double? = null,
    val currency: String? = null,
    val dueDateEpoch: Long = System.currentTimeMillis(),
    val read: Boolean = false,
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: ReminderType get() = ReminderType.fromRaw(reminderType)
}

enum class SalaryEntryType(val labelTr: String, val labelEn: String) {
    SALARY("Maaş", "Salary"),
    BONUS("İkramiye", "Bonus")
}

@Keep
@IgnoreExtraProperties
data class SalaryHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodLabel: String = "",
    val entryType: String = SalaryEntryType.SALARY.name,
    val amountTry: Double = 0.0,
    val usdRate: Double = 34.0,
    val amountUsd: Double = 0.0,
    val raisePercentTry: Double = 0.0,
    val raisePercentUsd: Double = 0.0,
    val effectiveDateEpoch: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isBonus(): Boolean = entryType.equals(SalaryEntryType.BONUS.name, ignoreCase = true)
}

data class PaycheckOccurrence(
    val workYear: Int,
    val workMonth: Int, // 1..12
    val payDateEpoch: Long
)

object PayrollCalculator {
    fun payoutEpochForWorkMonth(
        workYear: Int,
        workMonth1Based: Int,
        payDay: Int,
        payHour: Int = 21,
        payMinute: Int = 0,
        paidNextMonth: Boolean = true,
        timeZoneId: String = "Europe/Istanbul"
    ): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            set(Calendar.YEAR, workYear)
            set(Calendar.MONTH, (workMonth1Based - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            if (paidNextMonth) add(Calendar.MONTH, 1)
            val clampedDay = payDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.DAY_OF_MONTH, clampedDay)
            set(Calendar.HOUR_OF_DAY, payHour.coerceIn(0, 23))
            set(Calendar.MINUTE, payMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun firstPaydayEpochForEffectiveDate(
        effectiveDateEpoch: Long,
        payDay: Int = 5,
        payHour: Int = 21,
        payMinute: Int = 0,
        paidNextMonth: Boolean = true,
        timeZoneId: String = "Europe/Istanbul"
    ): Long {
        val startCal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            timeInMillis = effectiveDateEpoch
        }
        var workY = startCal.get(Calendar.YEAR)
        var workM = startCal.get(Calendar.MONTH) + 1
        val startDay = startCal.get(Calendar.DAY_OF_MONTH)
        if (!paidNextMonth && payDay < startDay) {
            if (workM == 12) {
                workY += 1
                workM = 1
            } else {
                workM += 1
            }
        }
        return payoutEpochForWorkMonth(
            workYear = workY,
            workMonth1Based = workM,
            payDay = payDay,
            payHour = payHour,
            payMinute = payMinute,
            paidNextMonth = paidNextMonth,
            timeZoneId = timeZoneId
        )
    }

    fun computeTierPaychecks(
        startEpoch: Long,
        nextTierStartEpoch: Long?,
        payDay: Int = 5,
        payHour: Int = 21,
        payMinute: Int = 0,
        paidNextMonth: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = "Europe/Istanbul"
    ): List<PaycheckOccurrence> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val startCal = Calendar.getInstance(tz).apply { timeInMillis = startEpoch }
        var curY = startCal.get(Calendar.YEAR)
        var curM = startCal.get(Calendar.MONTH) + 1
        val startDay = startCal.get(Calendar.DAY_OF_MONTH)

        val nextYmIndex = nextTierStartEpoch?.let {
            val nc = Calendar.getInstance(tz).apply { timeInMillis = it }
            nc.get(Calendar.YEAR) * 12 + nc.get(Calendar.MONTH) // 0-based month index
        }

        val results = mutableListOf<PaycheckOccurrence>()
        var isFirstWorkMonth = true
        var safety = 0
        while (safety++ < 600) {
            val curYmIndex = curY * 12 + (curM - 1)
            if (nextYmIndex != null && curYmIndex >= nextYmIndex) {
                break
            }
            if (!paidNextMonth && isFirstWorkMonth && payDay < startDay) {
                isFirstWorkMonth = false
                if (curM == 12) {
                    curY += 1
                    curM = 1
                } else {
                    curM += 1
                }
                continue
            }
            isFirstWorkMonth = false

            val payoutEpoch = payoutEpochForWorkMonth(
                workYear = curY,
                workMonth1Based = curM,
                payDay = payDay,
                payHour = payHour,
                payMinute = payMinute,
                paidNextMonth = paidNextMonth,
                timeZoneId = timeZoneId
            )
            if (payoutEpoch > nowMillis) {
                break
            }
            results += PaycheckOccurrence(
                workYear = curY,
                workMonth = curM,
                payDateEpoch = payoutEpoch
            )
            if (curM == 12) {
                curY += 1
                curM = 1
            } else {
                curM += 1
            }
        }
        return results
    }

    fun paydayRateKey(epochMillis: Long, timeZoneId: String = "Europe/Istanbul"): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply { timeInMillis = epochMillis }
        val y = cal.get(Calendar.YEAR)
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y-$m-$d"
    }

    fun buildMonthlySalaryTimeline(
        entries: List<SalaryHistoryEntry>,
        payDay: Int = 5,
        payHour: Int = 21,
        payMinute: Int = 0,
        paidNextMonth: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = "Europe/Istanbul",
        newestFirst: Boolean = true,
        historicalUsdRates: Map<String, Double> = emptyMap()
    ): List<MonthlySalaryOccurrence> {
        val sorted = entries.sortedBy { it.effectiveDateEpoch }
        val salaryOnly = sorted.filter { !it.isBonus() }
        val tz = TimeZone.getTimeZone(timeZoneId)
        val rows = mutableListOf<MonthlySalaryOccurrence>()
        sorted.forEach { entry ->
            if (entry.isBonus()) {
                val cal = Calendar.getInstance(tz).apply { timeInMillis = entry.effectiveDateEpoch }
                val rateKey = paydayRateKey(minOf(entry.effectiveDateEpoch, nowMillis), timeZoneId)
                val historicalRate = historicalUsdRates[rateKey]?.takeIf { it.isFinite() && it > 0.01 }
                val effectiveRate = historicalRate ?: entry.usdRate
                val usdBonus = if (effectiveRate > 0.01) entry.amountTry / effectiveRate else entry.amountUsd
                rows += MonthlySalaryOccurrence(
                    sourceEntry = entry,
                    workYear = cal.get(Calendar.YEAR),
                    workMonth = cal.get(Calendar.MONTH) + 1,
                    payDateEpoch = entry.effectiveDateEpoch,
                    amountTry = entry.amountTry,
                    usdRate = effectiveRate,
                    amountUsd = usdBonus,
                    isBonus = true,
                    isRaiseMonth = false,
                    isInitialTier = false,
                    usesExactPaydayRate = historicalRate != null
                )
            } else {
                val salIdx = salaryOnly.indexOfFirst { it.id == entry.id }
                val nextTierStartEpoch = if (salIdx >= 0 && salIdx < salaryOnly.lastIndex) {
                    salaryOnly[salIdx + 1].effectiveDateEpoch
                } else null
                val paychecks = computeTierPaychecks(
                    startEpoch = entry.effectiveDateEpoch,
                    nextTierStartEpoch = nextTierStartEpoch,
                    payDay = payDay,
                    payHour = payHour,
                    payMinute = payMinute,
                    paidNextMonth = paidNextMonth,
                    nowMillis = nowMillis,
                    timeZoneId = timeZoneId
                )
                paychecks.forEachIndexed { pIdx, occurrence ->
                    val rateKey = paydayRateKey(minOf(occurrence.payDateEpoch, nowMillis), timeZoneId)
                    val historicalRate = historicalUsdRates[rateKey]?.takeIf { it.isFinite() && it > 0.01 }
                    val effectiveRate = historicalRate ?: entry.usdRate
                    val usdMonthly = if (effectiveRate > 0.01) entry.amountTry / effectiveRate else entry.amountUsd
                    rows += MonthlySalaryOccurrence(
                        sourceEntry = entry,
                        workYear = occurrence.workYear,
                        workMonth = occurrence.workMonth,
                        payDateEpoch = occurrence.payDateEpoch,
                        amountTry = entry.amountTry,
                        usdRate = effectiveRate,
                        amountUsd = usdMonthly,
                        isBonus = false,
                        isRaiseMonth = (pIdx == 0 && salIdx > 0),
                        isInitialTier = (pIdx == 0 && salIdx == 0),
                        usesExactPaydayRate = historicalRate != null
                    )
                }
            }
        }
        return if (newestFirst) {
            rows.sortedWith(compareByDescending<MonthlySalaryOccurrence> { it.payDateEpoch }.thenByDescending { it.isBonus })
        } else {
            rows.sortedWith(compareBy<MonthlySalaryOccurrence> { it.payDateEpoch }.thenBy { it.isBonus })
        }
    }
}

data class MonthlySalaryOccurrence(
    val sourceEntry: SalaryHistoryEntry,
    val workYear: Int,
    val workMonth: Int,
    val payDateEpoch: Long,
    val amountTry: Double,
    val usdRate: Double,
    val amountUsd: Double,
    val isBonus: Boolean,
    val isRaiseMonth: Boolean,
    val isInitialTier: Boolean,
    val usesExactPaydayRate: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val relation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MarketQuote(
    val code: String,
    val shortSymbol: String,
    val displayName: String,
    val priceTry: Double,
    val changePercent: Double,
    val isCommodity: Boolean,
    val weeklySeries: List<Double>,
    val buyPriceTry: Double = 0.0
)

data class ContactEntry(
    val name: String,
    val phone: String
)

data class ParsedReceiptResult(
    val merchant: String,
    val category: String,
    val totalAmount: Double,
    val vatRate: Double,
    val vatAmount: Double,
    val currency: String,
    val invoiceNo: String,
    val cardLast4: String,
    val dateText: String,
    val timeText: String = "",
    val isRegular: Boolean = false,
    val utilityProvider: String = "",
    val consumptionAmount: Double? = null,
    val consumptionUnit: String = "",
    val readingDays: Int? = null,
    val contractNo: String = "",
    val installationNo: String = "",
    val isDuplicate: Boolean = false,
    val duplicateReason: String = "",
    val duplicateReasonEn: String = "",
    val lineItems: List<ReceiptLineItem> = emptyList()
)

@Keep
data class ReceiptItemAssignment(
    val memberName: String = "",
    val quantity: Double = 0.0,
    val amount: Double = 0.0
)

@Keep
data class ReceiptLineItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "Adet",
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0,
    val vatRate: Double = 0.0,
    val vatAmount: Double = 0.0,
    val assignments: List<ReceiptItemAssignment> = emptyList()
) {
    val isDiscount: Boolean get() = totalPrice < 0.0

    fun totalAssignedQuantity(): Double =
        assignments.sumOf { it.quantity.coerceAtLeast(0.0) }

    fun totalAssignedAmount(): Double =
        assignments.sumOf { it.amount.coerceAtLeast(0.0) }

    fun remainingQuantity(): Double =
        (quantity - totalAssignedQuantity()).coerceAtLeast(0.0)
}

object ReceiptLineItemCodec {
    private const val MAX_JSON_CHARS = 23_500

    fun encode(items: List<ReceiptLineItem>): String? {
        if (items.isEmpty()) return null
        val arr = org.json.JSONArray()
        for (item in items) {
            val obj = org.json.JSONObject().apply {
                put("id", item.id.ifBlank { java.util.UUID.randomUUID().toString() }.take(48))
                put("n", item.name.trim().take(100))
                put("q", round3(item.quantity))
                put("u", item.unit.trim().take(16).ifBlank { "Adet" })
                put("up", round2(item.unitPrice))
                put("tp", round2(item.totalPrice))
                put("vr", round2(item.vatRate))
                put("va", round2(item.vatAmount))
                if (item.assignments.isNotEmpty()) {
                    put("a", org.json.JSONArray().apply {
                        item.assignments.forEach { share ->
                            if (share.memberName.isNotBlank() && share.amount > 0.0) {
                                put(org.json.JSONObject().apply {
                                    put("m", share.memberName.trim().take(60))
                                    put("q", round3(share.quantity))
                                    put("amt", round2(share.amount))
                                })
                            }
                        }
                    })
                }
            }
            if (arr.toString().length + obj.toString().length > MAX_JSON_CHARS) break
            arr.put(obj)
        }
        return if (arr.length() == 0) null else arr.toString()
    }

    fun decode(json: String?): List<ReceiptLineItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("n", "").trim()
                    if (name.isBlank()) continue
                    val sharesArr = o.optJSONArray("a")
                    val shares = if (sharesArr != null) {
                        buildList(sharesArr.length()) {
                            for (j in 0 until sharesArr.length()) {
                                val s = sharesArr.optJSONObject(j) ?: continue
                                val m = s.optString("m", "").trim()
                                val q = s.optDouble("q", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                                val amt = s.optDouble("amt", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                                if (m.isNotBlank() && amt > 0.0) {
                                    add(ReceiptItemAssignment(memberName = m, quantity = q, amount = amt))
                                }
                            }
                        }
                    } else emptyList()
                    val qty = o.optDouble("q", 1.0).takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                    val tp = o.optDouble("tp", 0.0).takeIf { it.isFinite() } ?: 0.0
                    val up = o.optDouble("up", 0.0).takeIf { it.isFinite() } ?: (if (qty > 0.0) tp / qty else tp)
                    val vr = o.optDouble("vr", 0.0).takeIf { it.isFinite() && it in 0.0..100.0 } ?: 0.0
                    val va = o.optDouble("va", 0.0).takeIf { it.isFinite() } ?: (if (vr > 0.0) tp * vr / (100.0 + vr) else 0.0)
                    add(
                        ReceiptLineItem(
                            id = o.optString("id", "").ifBlank { java.util.UUID.randomUUID().toString() },
                            name = name,
                            quantity = qty,
                            unit = o.optString("u", "Adet").ifBlank { "Adet" },
                            unitPrice = up,
                            totalPrice = tp,
                            vatRate = vr,
                            vatAmount = va,
                            assignments = shares
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun round2(v: Double): Double = if (v.isFinite()) Math.round(v * 100.0) / 100.0 else 0.0
    private fun round3(v: Double): Double = if (v.isFinite()) Math.round(v * 1000.0) / 1000.0 else 0.0
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ParsedStatementTx(
    val title: String,
    val category: String,
    val amount: Double,
    val currency: String = "TRY",
    val kind: String = "EXPENSE",
    val dayOfMonth: Int = 1,
    val isInstallment: Boolean = false
)

data class ParsedStatementResult(
    val bankName: String,
    val accountName: String,
    val accountType: String = AccountType.KREDI_KARTI.name,
    val cardLast4: String? = null,
    val statementMonth: Int,
    val statementYear: Int,
    val totalAmount: Double = 0.0,
    val transactions: List<ParsedStatementTx> = emptyList()
)

data class ParsedLoanInstallment(
    val number: Int,
    val dueDateText: String,
    val dueDateEpoch: Long,
    val amount: Double,
    val principalPart: Double = 0.0,
    val interestPart: Double = 0.0,
    val kkdfPart: Double = 0.0,
    val bsmvPart: Double = 0.0,
    val isPaid: Boolean = false
)

data class ParsedLoanPlanResult(
    val bankName: String,
    val title: String,
    val currency: String = "TRY",
    val principalAmount: Double,
    val totalRepayment: Double,
    val deductionFee: Double = 0.0,
    val interestRate: Double = 0.0,
    val annualInterestRate: Double = 0.0,
    val effectiveAnnualRate: Double = 0.0,
    val referenceNo: String = "",
    val installmentCount: Int,
    val installmentAmount: Double,
    val startDateEpoch: Long,
    val endDateEpoch: Long? = null,
    val installments: List<ParsedLoanInstallment> = emptyList()
)

object FinanceCategories {
    val regularExpenses = listOf(
        "Doğalgaz", "Elektrik", "Su", "İnternet", "Telefon", "Kira", "Aidat", "Aile Gideri", "Sigorta", "Abonelik"
    )
    val irregularExpenses = listOf(
        "Market", "Eğitim", "Sağlık", "Hukuk", "Kıyafet", "Yeme-İçme", "Ev Tamir", "Araç Tamir",
        "Otopark", "Ulaşım", "Nakit Çekim", "Harçlık", "Aile Gideri", "Diğer"
    )
    val regularIncomes = listOf(
        "Maaş", "Kira Geliri", "Vadeli Faiz Geliri", "Aile Geliri", "Düzenli Danışmanlık", "Emekli Maaşı", "Diğer"
    )
    val irregularIncomes = listOf(
        "Prim / İkramiye", "Freelance / Ek İş", "İkinci El Satış", "Vergi / Fatura İadesi",
        "Hediye / Harçlık", "Temettü / Yatırım Kârı", "Bahşiş / Komisyon", "Diğer Gelir"
    )
}

data class CustomCategory(
    val id: String,
    val name: String,
    val kind: String = TxKind.EXPENSE.name,
    val regular: Boolean = false,
    val iconKey: String = "CATEGORY"
)

data class VirtualCardInfo(
    val id: String,
    val parentAccountId: String,
    val name: String,
    val last4Digits: String,
    val zeroLimitEnabled: Boolean = false
)

data class SalaryExportRow(
    val periodLabel: String,
    val paydayEpoch: Long,
    val amountTry: Double,
    val usdRate: Double,
    val amountUsd: Double,
    val isInterpolated: Boolean = false
)

data class BudgetLimitAlert(
    val category: String,
    val spentTry: Double,
    val limitTry: Double,
    val ratio: Double,
    val isExceeded: Boolean,
    val monthLabel: String
)

fun computeMonthlyCategorySpend(
    transactions: List<FinanceTransaction>,
    timeZoneId: String,
    nowMillis: Long = System.currentTimeMillis()
): Map<String, Double> {
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val curYear = nowCal.get(Calendar.YEAR)
    val curMonth = nowCal.get(Calendar.MONTH)
    val txCal = Calendar.getInstance(tz)
    val spendMap = linkedMapOf<String, Double>()
    transactions.forEach { tx ->
        if (tx.deleted || tx.archived || tx.kind != TxKind.EXPENSE.name) return@forEach
        val cat = tx.category.trim()
        if (cat.isBlank()) return@forEach
        txCal.timeInMillis = tx.effectiveBillingDateEpoch()
        if (txCal.get(Calendar.YEAR) == curYear && txCal.get(Calendar.MONTH) == curMonth) {
            val key = cat.lowercase(Locale("tr", "TR"))
            spendMap[key] = (spendMap[key] ?: 0.0) + tx.amountTry.coerceAtLeast(0.0)
        }
    }
    return spendMap
}

fun computeMonthlyBudgetAlerts(
    transactions: List<FinanceTransaction>,
    limitsMap: Map<String, Double>,
    timeZoneId: String,
    nowMillis: Long = System.currentTimeMillis(),
    locale: Locale = Locale("tr", "TR")
): List<BudgetLimitAlert> {
    if (limitsMap.isEmpty()) return emptyList()
    val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { "Europe/Istanbul" })
    val monthLabel = SimpleDateFormat("MMMM yyyy", locale).apply { timeZone = tz }.format(Date(nowMillis))
    val spendMap = computeMonthlyCategorySpend(transactions, timeZoneId, nowMillis)
    val trLocale = Locale("tr", "TR")
    return limitsMap.entries.mapNotNull { (rawCategory, limitTry) ->
        val category = rawCategory.trim()
        if (category.isBlank() || limitTry <= 0.0) return@mapNotNull null
        val spent = spendMap[category.lowercase(trLocale)] ?: 0.0
        val ratio = spent / limitTry
        if (ratio >= 0.80) {
            BudgetLimitAlert(
                category = category,
                spentTry = spent,
                limitTry = limitTry,
                ratio = ratio,
                isExceeded = ratio >= 1.0,
                monthLabel = monthLabel
            )
        } else {
            null
        }
    }.sortedWith(compareByDescending<BudgetLimitAlert> { it.isExceeded }.thenByDescending { it.ratio })
}

object FinanceFormatters {
    private val trLocale = Locale("tr", "TR")

    private val moneyFormatter = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    private val dateFormatCache = ThreadLocal<MutableMap<String, SimpleDateFormat>>()

    private fun cachedSdf(pattern: String, timeZoneId: String): SimpleDateFormat {
        val map = dateFormatCache.get() ?: mutableMapOf<String, SimpleDateFormat>().also { dateFormatCache.set(it) }
        val key = "$pattern|$timeZoneId"
        return map.getOrPut(key) {
            SimpleDateFormat(pattern, trLocale).apply {
                timeZone = TimeZone.getTimeZone(timeZoneId)
            }
        }
    }

    fun formatMoney(amount: Double, currency: String = "TRY"): String {
        val formatter = moneyFormatter.get() ?: NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val symbol = currencySymbol(currency)
        return "${formatter.format(amount)} $symbol"
    }

    /** Formats money with explicit '+' for positive, '-' for negative, and unsigned zero. */
    fun formatSignedMoney(amount: Double, currency: String = "TRY"): String = when {
        amount > 0.009 -> "+${formatMoney(amount, currency)}"
        amount < -0.009 -> formatMoney(amount, currency)
        else -> formatMoney(0.0, currency)
    }

    fun formatMoneyFromTry(amountTry: Double, targetCurrency: String, targetRateToTry: Double): String {
        val code = targetCurrency.uppercase().ifBlank { "TRY" }
        val converted = if (code == "TRY" || code == "TL" || targetRateToTry <= 0.0001) {
            amountTry
        } else {
            amountTry / targetRateToTry
        }
        return formatMoney(converted, if (code == "TL") "TRY" else code)
    }

    fun formatCompactMoney(amount: Double, currency: String = "TRY"): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        val symbol = currencySymbol(currency)
        return when {
            absVal >= 1_000_000.0 -> "${sign}${"%.1f".format(trLocale, absVal / 1_000_000.0)}M $symbol"
            absVal >= 1_000.0 -> "${sign}${"%.1f".format(trLocale, absVal / 1_000.0)}B $symbol"
            else -> "${sign}${"%.0f".format(trLocale, absVal)} $symbol"
        }
    }

    fun formatCompactRate(rate: Double): String {
        val formatter = NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = if (rate < 10) 3 else 2
            maximumFractionDigits = if (rate < 10) 3 else 2
        }
        return formatter.format(rate)
    }

    fun formatVatRate(rate: Double): String {
        return if (rate % 1.0 == 0.0) rate.toInt().toString()
        else "%.1f".format(trLocale, rate).trimEnd('0').trimEnd(',')
    }

    fun formatTickerRate(rate: Double): String {
        if (rate >= 1_000_000.0) {
            val millions = rate / 1_000_000.0
            return "${"%.2f".format(trLocale, millions)}M"
        }
        val formatter = NumberFormat.getNumberInstance(trLocale).apply {
            when {
                rate >= 1000.0 -> {
                    minimumFractionDigits = 0
                    maximumFractionDigits = 0
                }
                rate >= 10.0 -> {
                    minimumFractionDigits = 2
                    maximumFractionDigits = 2
                }
                else -> {
                    minimumFractionDigits = 3
                    maximumFractionDigits = 3
                }
            }
        }
        return formatter.format(rate)
    }

    fun currencySymbol(code: String): String = when (code.uppercase()) {
        "TRY", "TL" -> "₺"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "CHF" -> "CHF"
        "JPY" -> "¥"
        "SAR" -> "SAR"
        "AED" -> "AED"
        "GRAM_ALTIN" -> "gr"
        "CEYREK_ALTIN" -> "Çeyrek"
        "YARIM_ALTIN" -> "Yarım"
        "TAM_ALTIN" -> "Tam"
        "CUMHURIYET_ALTIN" -> "Cumh."
        "GUMUS" -> "Gümüş"
        else -> code
    }

    fun formatDate(epochMillis: Long, timeZoneId: String = "Europe/Istanbul"): String =
        cachedSdf("dd.MM.yyyy", timeZoneId).format(Date(epochMillis))

    fun formatTime(epochMillis: Long, timeZoneId: String = "Europe/Istanbul", use24h: Boolean = true): String {
        val pattern = if (use24h) "HH:mm" else "hh:mm a"
        return cachedSdf(pattern, timeZoneId).format(Date(epochMillis))
    }

    fun formatDateTime(epochMillis: Long, timeZoneId: String = "Europe/Istanbul", use24h: Boolean = true): String =
        "${formatDate(epochMillis, timeZoneId)} ${formatTime(epochMillis, timeZoneId, use24h)}"

    fun parseInvoiceDateTimeEpoch(
        dateText: String?,
        timeText: String? = null,
        fallbackEpoch: Long = System.currentTimeMillis(),
        timeZoneId: String = "Europe/Istanbul"
    ): Long {
        val rawDate = dateText?.trim().orEmpty()
        if (rawDate.isBlank()) return fallbackEpoch
        val tz = TimeZone.getTimeZone(timeZoneId)
        val patterns = listOf("dd.MM.yyyy", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "yyyy/MM/dd", "d.M.yyyy", "d/M/yyyy", "d-M-yyyy", "yyyy.MM.dd")
        val fullDateToken = Regex("\\b(\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{4})\\b")
            .find(rawDate)?.value
        var parsedDate: Date? = if (fullDateToken != null) {
            patterns.firstNotNullOfOrNull { pattern ->
                runCatching {
                    SimpleDateFormat(pattern, trLocale).apply {
                        timeZone = tz
                        isLenient = false
                    }.parse(fullDateToken)
                }.getOrNull()
            }
        } else null

        // Handle year/month formats like "2020/10", "2021-01", "2022.07", "10/2020", "10.2020"
        if (parsedDate == null) {
            val ymMatch = Regex("\\b(\\d{4})[-/.](\\d{1,2})\\b").find(rawDate)
            val myMatch = Regex("\\b(\\d{1,2})[-/.](\\d{4})\\b").find(rawDate)
            val (y, m) = when {
                ymMatch != null -> ymMatch.groupValues[1].toIntOrNull() to ymMatch.groupValues[2].toIntOrNull()
                myMatch != null -> myMatch.groupValues[2].toIntOrNull() to myMatch.groupValues[1].toIntOrNull()
                else -> null to null
            }
            if (y != null && m != null && y in 2000..2100 && m in 1..12) {
                parsedDate = Calendar.getInstance(tz).apply {
                    clear()
                    set(y, m - 1, 1, 12, 0, 0)
                }.time
            }
        }

        // Handle Turkish / English month name + year like "Ekim 2020", "Ocak 2026"
        if (parsedDate == null) {
            val lower = rawDate.lowercase(trLocale)
            val yearOnly = Regex("\\b(20\\d{2})\\b").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            if (yearOnly != null) {
                val monthMap = mapOf(
                    "ocak" to 1, "jan" to 1, "şubat" to 2, "subat" to 2, "feb" to 2,
                    "mart" to 3, "mar" to 3, "nisan" to 4, "apr" to 4,
                    "mayıs" to 5, "mayis" to 5, "may" to 5, "haziran" to 6, "jun" to 6,
                    "temmuz" to 7, "jul" to 7, "ağustos" to 8, "agustos" to 8, "aug" to 8,
                    "eylül" to 9, "eylul" to 9, "sep" to 9, "ekim" to 10, "oct" to 10,
                    "kasım" to 11, "kasim" to 11, "nov" to 11, "aralık" to 12, "aralik" to 12, "dec" to 12
                )
                val foundMonth = monthMap.entries.firstOrNull { (k, _) -> lower.contains(k) }?.value ?: 1
                parsedDate = Calendar.getInstance(tz).apply {
                    clear()
                    set(yearOnly, foundMonth - 1, 1, 12, 0, 0)
                }.time
            }
        }

        if (parsedDate == null) return fallbackEpoch

        val cal = Calendar.getInstance(tz).apply {
            time = parsedDate
            val rawTime = timeText?.trim().orEmpty()
            val timeMatch = Regex("(\\d{1,2}):(\\d{2})").find(rawTime)
            if (timeMatch != null) {
                set(Calendar.HOUR_OF_DAY, timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 12)
                set(Calendar.MINUTE, timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0)
            } else {
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
            }
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val year = cal.get(Calendar.YEAR)
        return if (year in 2000..2100) cal.timeInMillis else fallbackEpoch
    }

    /**
     * Newton-Raphson monthly IRR solver to compute effective monthly & annual interest rate (%)
     * from loan principal, deduction fee, installment count, and monthly installment amount.
     */
    fun calculateEffectiveMonthlyInterest(
        principal: Double,
        deductionFee: Double,
        installments: Int,
        monthlyPayment: Double
    ): Double {
        if (principal <= 0 || installments <= 0 || monthlyPayment <= 0) return 0.0
        val netReceived = (principal - deductionFee).coerceAtLeast(1.0)
        if (monthlyPayment * installments <= netReceived) return 0.0
        var r = 0.03
        repeat(40) {
            val factor = (1.0 + r).pow(-installments)
            val f = monthlyPayment * (1.0 - factor) / r - netReceived
            val df = monthlyPayment * ((r * installments * (1.0 + r).pow(-installments - 1)) - (1.0 - factor)) / (r * r)
            if (abs(df) < 1e-9) return@repeat
            val next = (r - f / df).coerceIn(0.0001, 0.5)
            if (abs(next - r) < 1e-7) return next * 100.0
            r = next
        }
        return r * 100.0
    }
}

fun FinanceTransaction.isSalaryTransaction(): Boolean {
    if (kind != "INCOME") return false
    val normCat = category.trim().lowercase(Locale("tr", "TR"))
        .replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u')
        .replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
    val normTitle = title.trim().lowercase(Locale("tr", "TR"))
        .replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u')
        .replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
    return notes?.contains("[SALARY_SYNC:") == true ||
        normCat == "maas" ||
        normCat == "salary" ||
        normTitle.startsWith("maas ") ||
        normTitle == "maas" ||
        normTitle.contains("maas odemesi")
}

data class ParsedSalaryImportEntry(
    val periodLabel: String,
    val amountTry: Double,
    val effectiveDateText: String,
    val effectiveDateEpoch: Long
)

data class SmartReminderSuggestion(
    val id: String,
    val title: String,
    val category: String,
    val provider: String? = null,
    val contractNo: String? = null,
    val installationNo: String? = null,
    val accountId: String? = null,
    val cardLast4: String? = null,
    val suggestedDueDay: Int = 15,
    val averageAmount: Double = 0.0,
    val autoPaySuggested: Boolean = true,
    val reason: String = "",
    val matchingTxIds: List<String> = emptyList()
)

fun currentCycleStartEpoch(
    statementDay: Int?,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Long {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val nowCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val targetDay = statementDay?.takeIf { it in 1..31 } ?: 1
    val startCal = Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val maxDayThisMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
        val dayThisMonth = targetDay.coerceAtMost(maxDayThisMonth)
        if (nowCal.get(Calendar.DAY_OF_MONTH) >= dayThisMonth) {
            set(Calendar.DAY_OF_MONTH, dayThisMonth)
        } else {
            add(Calendar.MONTH, -1)
            val maxDayPrevMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, targetDay.coerceAtMost(maxDayPrevMonth))
        }
    }
    return startCal.timeInMillis
}

fun shouldDateAffectAccountBalance(
    txEpoch: Long,
    account: BankAccount,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Boolean {
    if (txEpoch <= 0L) return true
    val cycleStart = if (account.accountType == "KREDI_KARTI") {
        currentCycleStartEpoch(account.statementDay, nowMillis, timeZoneId)
    } else {
        currentCycleStartEpoch(null, nowMillis, timeZoneId)
    }
    return txEpoch >= cycleStart
}

enum class BillPaymentStatus {
    UPCOMING,
    CURRENT_UNPAID,
    PAST,
    PAID
}

enum class InstructionStatusFilter {
    ALL,
    UPCOMING,
    PAST,
    PAID,
    UNPAID
}

fun startOfTodayEpoch(
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Long {
    val tz = TimeZone.getTimeZone(timeZoneId)
    return Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun endOfTodayEpoch(
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Long {
    val tz = TimeZone.getTimeZone(timeZoneId)
    return Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun computeNextDueDateEpoch(
    dueDay: Int,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Long {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val targetDay = dueDay.coerceIn(1, 31)
    val todayStart = startOfTodayEpoch(nowMillis, timeZoneId)
    return Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        set(Calendar.DAY_OF_MONTH, targetDay.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
        if (timeInMillis < todayStart) {
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, targetDay.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
    }.timeInMillis
}

fun FinanceTransaction.resolveBillStatus(
    statementDay: Int? = null,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): BillPaymentStatus {
    if (isPaid) return BillPaymentStatus.PAID
    val billEpoch = if (kind == "EXPENSE") effectiveBillingDateEpoch() else paymentDateEpoch
    val cycleStart = currentCycleStartEpoch(statementDay, nowMillis, timeZoneId)
    val todayEnd = endOfTodayEpoch(nowMillis, timeZoneId)
    return when {
        billEpoch > todayEnd -> BillPaymentStatus.UPCOMING
        billEpoch in 1 until cycleStart -> BillPaymentStatus.PAST
        kind == "EXPENSE" && paymentDateEpoch in 1 until cycleStart -> BillPaymentStatus.PAID
        else -> BillPaymentStatus.CURRENT_UNPAID
    }
}

fun FinanceTransaction.matchesInstructionFilter(
    filter: InstructionStatusFilter,
    statementDay: Int? = null,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Boolean {
    if (filter == InstructionStatusFilter.ALL) return true
    val status = resolveBillStatus(statementDay, nowMillis, timeZoneId)
    return when (filter) {
        InstructionStatusFilter.ALL -> true
        InstructionStatusFilter.UPCOMING -> status == BillPaymentStatus.UPCOMING
        InstructionStatusFilter.PAST -> status == BillPaymentStatus.PAST
        InstructionStatusFilter.PAID -> status == BillPaymentStatus.PAID
        InstructionStatusFilter.UNPAID -> status == BillPaymentStatus.CURRENT_UNPAID || status == BillPaymentStatus.UPCOMING
    }
}

fun calculateCurrentCardCycleDebt(
    account: BankAccount,
    transactions: List<FinanceTransaction>,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul",
    extraLast4s: Set<String> = emptySet()
): Double {
    val cycleStart = currentCycleStartEpoch(account.statementDay, nowMillis, timeZoneId)
    val allLast4s = buildSet {
        account.last4Digits?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        extraLast4s.forEach { if (it.isNotBlank()) add(it.trim()) }
    }
    return transactions
        .filter { tx ->
            !tx.deleted && !tx.archived &&
                !tx.isPaid &&
                tx.kind == "EXPENSE" &&
                (
                    (!tx.accountId.isNullOrBlank() && tx.accountId == account.id) ||
                        (allLast4s.isNotEmpty() && !tx.cardLast4.isNullOrBlank() && tx.cardLast4.trim() in allLast4s)
                    ) &&
                tx.effectiveBillingDateEpoch() >= cycleStart &&
                (tx.paymentDateEpoch <= 0L || tx.paymentDateEpoch >= cycleStart)
        }
        .sumOf { it.amountTry }
}

fun countExcludedPastOrPaidCardBills(
    account: BankAccount,
    transactions: List<FinanceTransaction>,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul",
    extraLast4s: Set<String> = emptySet()
): Int {
    val cycleStart = currentCycleStartEpoch(account.statementDay, nowMillis, timeZoneId)
    val allLast4s = buildSet {
        account.last4Digits?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        extraLast4s.forEach { if (it.isNotBlank()) add(it.trim()) }
    }
    return transactions.count { tx ->
        !tx.deleted && !tx.archived &&
            tx.kind == "EXPENSE" &&
            (
                (!tx.accountId.isNullOrBlank() && tx.accountId == account.id) ||
                    (allLast4s.isNotEmpty() && !tx.cardLast4.isNullOrBlank() && tx.cardLast4.trim() in allLast4s)
                ) &&
            (
                tx.isPaid ||
                    tx.effectiveBillingDateEpoch() < cycleStart ||
                    (tx.paymentDateEpoch in 1 until cycleStart)
                )
    }
}

fun shouldTxAffectAccountBalance(
    tx: FinanceTransaction,
    account: BankAccount,
    nowMillis: Long = System.currentTimeMillis(),
    timeZoneId: String = "Europe/Istanbul"
): Boolean {
    if (tx.isPaid) return false
    val cycleStart = if (account.accountType == "KREDI_KARTI") {
        currentCycleStartEpoch(account.statementDay, nowMillis, timeZoneId)
    } else {
        currentCycleStartEpoch(null, nowMillis, timeZoneId)
    }
    if (tx.kind == "EXPENSE" && tx.paymentDateEpoch in 1 until cycleStart) return false
    val txEpoch = if (tx.kind == "EXPENSE") tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
    return shouldDateAffectAccountBalance(txEpoch, account, nowMillis, timeZoneId)
}
