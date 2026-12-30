package com.example

import com.example.data.LocalFinanceAnalyzer
import com.example.model.BankAccount
import com.example.model.DebtRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class DebtAndAccountMathTest {

    @Test
    fun computeDebtFilterTotalsSeparatesDebtsAndReceivables() {
        val rates = mapOf("TRY" to 1.0, "USD" to 50.0, "EUR" to 55.0)
        val debts = listOf(
            DebtRecord(id = "loan", direction = "LOAN", remainingAmount = 10000.0, currency = "TRY", regular = true),
            DebtRecord(id = "bor", direction = "BORROWED", remainingAmount = 100.0, currency = "USD", regular = false),
            DebtRecord(id = "lent", direction = "LENT", remainingAmount = 200.0, currency = "EUR", regular = false)
        )

        val totals = LocalFinanceAnalyzer.computeDebtFilterTotals(debts) { rates[it] ?: 1.0 }
        assertEquals(15000.0, totals.debtRemainingTry, 0.001)
        assertEquals(11000.0, totals.receivableRemainingTry, 0.001)
        assertEquals(-4000.0, totals.netTry, 0.001)
        assertEquals(2, totals.debtCount)
        assertEquals(1, totals.receivableCount)
    }

    @Test
    fun computeDebtFilterTotalsReturnsPositiveNetWhenReceivablesExceedDebts() {
        val debts = listOf(
            DebtRecord(id = "bor", direction = "BORROWED", remainingAmount = 500.0, currency = "TRY"),
            DebtRecord(id = "lent", direction = "LENT", remainingAmount = 2000.0, currency = "TRY")
        )
        val totals = LocalFinanceAnalyzer.computeDebtFilterTotals(debts) { 1.0 }
        assertEquals(500.0, totals.debtRemainingTry, 0.001)
        assertEquals(2000.0, totals.receivableRemainingTry, 0.001)
        assertEquals(1500.0, totals.netTry, 0.001)
    }

    @Test
    fun bankAccountEffectiveTryRateUsesLiveRateThenEntryRateThenOne() {
        val tryAcc = BankAccount(id = "1", currency = "TRY", balance = 1000.0, entryRate = 50.0)
        assertEquals(1.0, tryAcc.effectiveTryRate(50.0), 0.001)

        val usdAcc = BankAccount(id = "2", currency = "USD", balance = 100.0, entryRate = 48.0)
        assertEquals(51.62, usdAcc.effectiveTryRate(51.62), 0.001)
        assertEquals(48.0, usdAcc.effectiveTryRate(null), 0.001)
        assertEquals(48.0, usdAcc.effectiveTryRate(0.0), 0.001)

        val goldNoEntry = BankAccount(id = "3", currency = "GA", balance = 5.0, entryRate = null)
        assertEquals(6036.0, goldNoEntry.effectiveTryRate(6036.0), 0.001)
        assertEquals(1.0, goldNoEntry.effectiveTryRate(null), 0.001)

        val lowercaseTry = BankAccount(id = "4", currency = "try", balance = 250.0, entryRate = 40.0)
        assertEquals(1.0, lowercaseTry.effectiveTryRate(40.0), 0.001)
    }
}
