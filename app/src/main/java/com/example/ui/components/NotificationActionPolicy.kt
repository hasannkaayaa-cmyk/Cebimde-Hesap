package com.example.ui.components

import com.example.data.LocalFinanceAnalyzer
import com.example.model.DebtRecord
import com.example.model.ReminderItem
import com.example.model.ReminderType

/**
 * Shared semantic classification of a notification so the floating banner and the notification
 * bell sheet always display context-appropriate buttons for every reminder and AI alert type.
 */
enum class NotificationActionKind {
    RATE_UPDATE,
    SALARY_CHECK,
    AUTO_TRANSFER,
    MATURITY,
    RAISE_CHECK,
    RATE_ALERT,
    CARD_DUE,
    INSTALLMENT_PAYMENT,
    VARIABLE_BILL,
    PAYMENT,
    AI_UNASSIGNED_ACCOUNT,
    AI_BUDGET_LIMIT,
    AI_SECURITY,
    AI_CARD_LIMIT,
    AI_BUG_NOTE,
    AI_IDEA_NOTE,
    AI_GENERAL
}

fun resolveNotificationActionKind(
    item: ReminderItem,
    linkedDebt: DebtRecord? = null
): NotificationActionKind {
    return when (item.reminderType) {
        ReminderType.RATE_STALE.name -> NotificationActionKind.RATE_UPDATE
        ReminderType.RATE_ALERT.name -> NotificationActionKind.RATE_ALERT
        ReminderType.SALARY_CHECK.name -> NotificationActionKind.SALARY_CHECK
        ReminderType.AUTO_TRANSFER.name -> NotificationActionKind.AUTO_TRANSFER
        ReminderType.MATURITY.name -> NotificationActionKind.MATURITY
        ReminderType.RAISE_CHECK.name -> NotificationActionKind.RAISE_CHECK
        ReminderType.CARD_DUE.name -> NotificationActionKind.CARD_DUE
        ReminderType.AI_ANOMALY.name -> resolveAiAnomalyActionKind(item)
        else -> when {
            linkedDebt?.isInstallmentLoan() == true -> NotificationActionKind.INSTALLMENT_PAYMENT
            (item.amount ?: 0.0) == 0.0 && !item.relatedId.isNullOrBlank() -> NotificationActionKind.VARIABLE_BILL
            else -> NotificationActionKind.PAYMENT
        }
    }
}

private fun resolveAiAnomalyActionKind(item: ReminderItem): NotificationActionKind {
    val rid = item.relatedId.orEmpty()
    val haystack = "${item.title} ${item.message}".lowercase()

    return when {
        rid.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX) ->
            NotificationActionKind.AI_UNASSIGNED_ACCOUNT

        haystack.contains("bütçe limiti") ||
            haystack.contains("butce limiti") ||
            haystack.contains("budget limit") ||
            haystack.contains("aylık bütçe") ||
            haystack.contains("kategori bazlı bütçe") ->
            NotificationActionKind.AI_BUDGET_LIMIT

        haystack.contains("pin / biyometrik") ||
            haystack.contains("biyometrik kilit") ||
            haystack.contains("uygulama kilidi") ||
            haystack.contains("biometric") ||
            haystack.contains("app lock") ->
            NotificationActionKind.AI_SECURITY

        haystack.contains("limit kullanımı") ||
            haystack.contains("card utilization") ||
            haystack.contains("limit utilization") ->
            NotificationActionKind.AI_CARD_LIMIT

        rid.startsWith("bug_note:") && haystack.contains("hata") ->
            NotificationActionKind.AI_BUG_NOTE

        rid.startsWith("bug_note:") ->
            NotificationActionKind.AI_IDEA_NOTE

        else -> NotificationActionKind.AI_GENERAL
    }
}

fun notificationTargetTab(kind: NotificationActionKind): Int? = when (kind) {
    NotificationActionKind.AI_BUDGET_LIMIT,
    NotificationActionKind.AI_CARD_LIMIT,
    NotificationActionKind.CARD_DUE,
    NotificationActionKind.MATURITY -> 2
    NotificationActionKind.SALARY_CHECK,
    NotificationActionKind.RAISE_CHECK,
    NotificationActionKind.AI_SECURITY -> 4
    else -> null
}
