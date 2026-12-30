package com.example

import com.example.data.LocalFinanceAnalyzer
import com.example.model.BankAccount
import com.example.model.FinanceTransaction
import com.example.model.VirtualCardInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnassignedAccountAlertTest {

    private val checking = BankAccount(
        id = "acc-checking",
        bankName = "Garanti",
        accountName = "Vadesiz",
        accountType = "VADESIZ",
        last4Digits = "1111"
    )

    private val card = BankAccount(
        id = "acc-card",
        bankName = "Yapı Kredi",
        accountName = "Hepsiburada Premium",
        accountType = "KREDI_KARTI",
        last4Digits = "1343"
    )

    private val virtualCard = VirtualCardInfo(
        id = "vc-1",
        parentAccountId = "acc-card",
        name = "Sanal Kart",
        last4Digits = "8217"
    )

    private val archivedCard = BankAccount(
        id = "acc-old",
        bankName = "Eski Banka",
        accountName = "Kapalı Kart",
        accountType = "KREDI_KARTI",
        last4Digits = "9999",
        archived = true
    )

    @Test
    fun returnsEmptyWhenNoActiveAccountsExist() {
        val tx = FinanceTransaction(
            id = "tx-1",
            kind = "EXPENSE",
            title = "Hakmar Market",
            amount = 250.0,
            amountTry = 250.0
        )

        assertTrue(LocalFinanceAnalyzer.detectUnassignedAccountTransactions(listOf(tx), emptyList()).isEmpty())
        assertTrue(LocalFinanceAnalyzer.detectUnassignedAccountTransactions(listOf(tx), listOf(archivedCard)).isEmpty())
        assertNull(LocalFinanceAnalyzer.buildUnassignedAccountAlert(listOf(tx), emptyList()))
    }

    @Test
    fun ignoresDeletedArchivedHiddenZeroAmountAndTransfers() {
        val accounts = listOf(checking, card)
        val txs = listOf(
            FinanceTransaction(id = "d", kind = "EXPENSE", title = "Silinmiş", amountTry = 100.0, deleted = true),
            FinanceTransaction(id = "a", kind = "EXPENSE", title = "Arşiv", amountTry = 100.0, archived = true),
            FinanceTransaction(id = "h", kind = "EXPENSE", title = "Gizli", amountTry = 100.0, hidden = true),
            FinanceTransaction(id = "z", kind = "INCOME", title = "Sıfır", amountTry = 0.0),
            FinanceTransaction(id = "t", kind = "TRANSFER", title = "Virman", amountTry = 500.0)
        )

        assertTrue(LocalFinanceAnalyzer.detectUnassignedAccountTransactions(txs, accounts).isEmpty())
    }

    @Test
    fun treatsAccountIdCardLast4AndVirtualCardLast4AsAssigned() {
        val accounts = listOf(checking, card, archivedCard)
        val txs = listOf(
            FinanceTransaction(id = "by-acc", kind = "INCOME", title = "Maaş", amountTry = 30000.0, accountId = "acc-checking"),
            FinanceTransaction(id = "by-card-last4", kind = "EXPENSE", title = "Hakmar", amountTry = 949.14, cardLast4 = "1343"),
            FinanceTransaction(id = "by-vc-last4", kind = "EXPENSE", title = "Şok", amountTry = 139.45, cardLast4 = "8217")
        )

        val unassigned = LocalFinanceAnalyzer.detectUnassignedAccountTransactions(
            transactions = txs,
            accounts = accounts,
            virtualCards = listOf(virtualCard)
        )
        assertTrue(unassigned.isEmpty())
    }

    @Test
    fun detectsUnassignedIncomeAndExpenseIncludingUnknownOrArchivedCardLast4() {
        val accounts = listOf(checking, card, archivedCard)
        val txs = listOf(
            FinanceTransaction(
                id = "inc-missing",
                kind = "INCOME",
                title = "Serbest Gelir",
                amountTry = 2500.0,
                paymentDateEpoch = 3000L
            ),
            FinanceTransaction(
                id = "exp-unknown-last4",
                kind = "EXPENSE",
                title = "BİM",
                amountTry = 732.76,
                cardLast4 = "4567",
                paymentDateEpoch = 2000L
            ),
            FinanceTransaction(
                id = "exp-archived-acc",
                kind = "EXPENSE",
                title = "Eski Kart Harcaması",
                amountTry = 400.0,
                accountId = "acc-old",
                cardLast4 = "9999",
                paymentDateEpoch = 1000L
            ),
            FinanceTransaction(
                id = "exp-ok",
                kind = "EXPENSE",
                title = "Hakmar",
                amountTry = 22.49,
                accountId = "acc-card",
                paymentDateEpoch = 4000L
            )
        )

        val unassigned = LocalFinanceAnalyzer.detectUnassignedAccountTransactions(
            transactions = txs,
            accounts = accounts,
            virtualCards = listOf(virtualCard)
        )
        assertEquals(listOf("inc-missing", "exp-unknown-last4", "exp-archived-acc"), unassigned.map { it.id })
    }

    @Test
    fun buildsSingleAndGroupedTurkishAlertsWithStablePrefix() {
        val accounts = listOf(checking, card)
        val singleTx = listOf(
            FinanceTransaction(id = "only-1", kind = "EXPENSE", title = "Kahve", amountTry = 120.0, paymentDateEpoch = 1000L)
        )

        val singleAlert = LocalFinanceAnalyzer.buildUnassignedAccountAlert(singleTx, accounts)
        assertNotNull(singleAlert)
        assertEquals(1, singleAlert!!.count)
        assertEquals(0, singleAlert.incomeCount)
        assertEquals(1, singleAlert.expenseCount)
        assertEquals("Hesapsız Gider Tespit Edildi", singleAlert.title)
        assertTrue(singleAlert.relatedId.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX))

        val singleIncome = listOf(
            FinanceTransaction(id = "inc-1", kind = "INCOME", title = "Prim", amountTry = 5000.0, paymentDateEpoch = 2000L)
        )
        val singleIncomeAlert = LocalFinanceAnalyzer.buildUnassignedAccountAlert(singleIncome, accounts)
        assertEquals("Hesapsız Gelir Tespit Edildi", singleIncomeAlert!!.title)

        val multiple = listOf(
            FinanceTransaction(id = "inc-1", kind = "INCOME", title = "Prim", amountTry = 5000.0, paymentDateEpoch = 3000L),
            FinanceTransaction(id = "exp-1", kind = "EXPENSE", title = "Market", amountTry = 300.0, paymentDateEpoch = 2000L),
            FinanceTransaction(id = "exp-2", kind = "EXPENSE", title = "Kafe", amountTry = 150.0, paymentDateEpoch = 1000L)
        )
        val groupedAlert = LocalFinanceAnalyzer.buildUnassignedAccountAlert(multiple, accounts)
        assertNotNull(groupedAlert)
        assertEquals(3, groupedAlert!!.count)
        assertEquals(1, groupedAlert.incomeCount)
        assertEquals(2, groupedAlert.expenseCount)
        assertEquals("3 İşlem Hesaba Atanmamış", groupedAlert.title)
        assertTrue(groupedAlert.message.contains("1 gelir ve 2 gider"))
        assertTrue(groupedAlert.message.contains("+1"))
        assertTrue(groupedAlert.relatedId.startsWith(LocalFinanceAnalyzer.UNASSIGNED_ACCOUNT_REMINDER_PREFIX))
    }
}
