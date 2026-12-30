package com.example

import com.example.data.LocalFinanceAnalyzer
import com.example.model.DebtRecord
import com.example.model.ReminderItem
import com.example.model.ReminderType
import com.example.ui.components.NotificationActionKind
import com.example.ui.components.notificationTargetTab
import com.example.ui.components.resolveNotificationActionKind
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationActionPolicyTest {

    @Test
    fun mapsAllCoreReminderTypesToAppropriateActions() {
        assertEquals(
            NotificationActionKind.RATE_UPDATE,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.RATE_STALE.name))
        )
        assertEquals(
            NotificationActionKind.SALARY_CHECK,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.SALARY_CHECK.name))
        )
        assertEquals(
            NotificationActionKind.AUTO_TRANSFER,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.AUTO_TRANSFER.name))
        )
        assertEquals(
            NotificationActionKind.MATURITY,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.MATURITY.name))
        )
        assertEquals(
            NotificationActionKind.RAISE_CHECK,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.RAISE_CHECK.name))
        )
        assertEquals(
            NotificationActionKind.CARD_DUE,
            resolveNotificationActionKind(ReminderItem(reminderType = ReminderType.CARD_DUE.name))
        )
    }

    @Test
    fun mapsPaymentSubtypesForInstallmentsVariableBillsAndRegularPayments() {
        val installmentDebt = DebtRecord(
            id = "loan-1",
            direction = "LOAN",
            regular = true,
            installmentCount = 12,
            paidInstallments = 4,
            installmentAmount = 5000.0,
            remainingAmount = 40000.0
        )
        assertEquals(
            NotificationActionKind.INSTALLMENT_PAYMENT,
            resolveNotificationActionKind(
                ReminderItem(reminderType = ReminderType.PAYMENT.name, relatedId = "loan-1", amount = 5000.0),
                linkedDebt = installmentDebt
            )
        )
        assertEquals(
            NotificationActionKind.VARIABLE_BILL,
            resolveNotificationActionKind(
                ReminderItem(reminderType = ReminderType.PAYMENT.name, relatedId = "tx-bill", amount = 0.0)
            )
        )
        assertEquals(
            NotificationActionKind.PAYMENT,
            resolveNotificationActionKind(
                ReminderItem(reminderType = ReminderType.PAYMENT.name, relatedId = "tx-rent", amount = 15000.0)
            )
        )
    }

    @Test
    fun mapsAiBudgetLimitAndOtherAiSubtypesAccurately() {
        val budgetLimitRem = ReminderItem(
            title = "Yeni Yerel YZ Önerisi: Kategori Bazlı Bütçe Limiti Tanımlayın",
            message = "Gelir / Bütçe — Henüz hiç aylık bütçe limiti tanımlı değil.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "bug_note:abc123"
        )
        assertEquals(NotificationActionKind.AI_BUDGET_LIMIT, resolveNotificationActionKind(budgetLimitRem))
        assertEquals(2, notificationTargetTab(NotificationActionKind.AI_BUDGET_LIMIT))

        val unassignedRem = ReminderItem(
            title = "YZ: 2 İşlem Hesaba Atanmamış",
            message = "2 gider herhangi bir karta atanmamış.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "${LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX}2_a1b2"
        )
        assertEquals(NotificationActionKind.AI_UNASSIGNED_ACCOUNT, resolveNotificationActionKind(unassignedRem))

        val securityRem = ReminderItem(
            title = "Yeni Yerel YZ Önerisi: PIN / Biyometrik Kilit Önerisi",
            message = "Hesap & Ayarlar bölümünden uygulama kilidini etkinleştirebilirsiniz.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "bug_note:sec1"
        )
        assertEquals(NotificationActionKind.AI_SECURITY, resolveNotificationActionKind(securityRem))
        assertEquals(4, notificationTargetTab(NotificationActionKind.AI_SECURITY))

        val cardUtilRem = ReminderItem(
            title = "Yeni Yerel YZ Hata Kaydı: Yüksek Kredi Kartı Limit Kullanımı",
            message = "Banka & Kart — Kullanım oranı %85 üzerine çıkmış.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "bug_note:card1"
        )
        assertEquals(NotificationActionKind.AI_CARD_LIMIT, resolveNotificationActionKind(cardUtilRem))

        val genericBugRem = ReminderItem(
            title = "Yeni Yerel YZ Hata Kaydı: Yakalanan Son Uygulama Hatası",
            message = "Diğer — Son oturumda hata kaydedildi.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "bug_note:bug1"
        )
        assertEquals(NotificationActionKind.AI_BUG_NOTE, resolveNotificationActionKind(genericBugRem))

        val genericIdeaRem = ReminderItem(
            title = "Yeni Yerel YZ Önerisi: Kategorisiz İşlemleri Düzenleme",
            message = "Gider / Borç — Kategori atama kolaylığı artırılabilir.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "bug_note:idea1"
        )
        assertEquals(NotificationActionKind.AI_IDEA_NOTE, resolveNotificationActionKind(genericIdeaRem))

        val generalAnomaly = ReminderItem(
            title = "YZ: Kategori Uyumsuzluğu",
            message = "Tutar beklenenden yüksek.",
            reminderType = ReminderType.AI_ANOMALY.name,
            relatedId = "tx-99"
        )
        assertEquals(NotificationActionKind.AI_GENERAL, resolveNotificationActionKind(generalAnomaly))
    }
}
