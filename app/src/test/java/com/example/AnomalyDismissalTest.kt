package com.example

import com.example.data.AiAnomalyFinding
import com.example.data.LocalFinanceAnalyzer
import com.example.model.FinanceTransaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AnomalyDismissalTest {

    @Test
    fun findingSignature_distinguishesLongMerchantNamesWithDifferentAmounts() {
        val findingA = AiAnomalyFinding(
            transactionId = "tx_1",
            targetType = "TX",
            title = "Olağandışı Yüksek Tutar (Yerel)",
            summaryLine = "HAKMAR GIDA TUR.HAY. VE INS.SAN.LTD.ŞTI . • Market • 1.100,17 ₺",
            reason = "Medyanın 4,5 katından fazla."
        )
        val findingB = findingA.copy(
            transactionId = "tx_2",
            summaryLine = "HAKMAR GIDA TUR.HAY. VE INS.SAN.LTD.ŞTI . • Market • 950,00 ₺"
        )

        val sigA = LocalFinanceAnalyzer.anomalySignatureForFinding(findingA)
        val sigB = LocalFinanceAnalyzer.anomalySignatureForFinding(findingB)

        assertNotEquals(sigA, sigB)
        assertFalse(sigA.contains(","))
        assertFalse(sigB.contains(","))
        assertEquals(sigA, LocalFinanceAnalyzer.anomalySignatureForFinding(findingA.copy()))
    }

    @Test
    fun txSignature_isStableAndCommaFree() {
        val dayMs = 86_400_000L
        val tx = FinanceTransaction(
            id = "tx_hakmar",
            kind = "EXPENSE",
            title = "HAKMAR GIDA TUR.HAY. VE INS.SAN.LTD.ŞTI .",
            category = "Market",
            amount = 1100.17,
            amountTry = 1100.17,
            paymentDateEpoch = 20_000L * dayMs + 3_600_000L
        )
        val sig1 = LocalFinanceAnalyzer.anomalySignatureForTx(tx)
        val sig2 = LocalFinanceAnalyzer.anomalySignatureForTx(tx.copy(id = "tx_other_id"))
        val sigDiffAmount = LocalFinanceAnalyzer.anomalySignatureForTx(tx.copy(amount = 500.0, amountTry = 500.0))

        assertEquals(sig1, sig2)
        assertNotEquals(sig1, sigDiffAmount)
        assertFalse(sig1.contains(","))
    }

    @Test
    fun detectWrongEntryOffline_skipsReviewedHighAmountOutlier() {
        val dayMs = 86_400_000L
        val baseEpoch = 20_000L * dayMs
        val normalTxs = listOf(
            FinanceTransaction(id = "n1", kind = "EXPENSE", title = "A101", category = "Market", amount = 140.0, amountTry = 140.0, paymentDateEpoch = baseEpoch),
            FinanceTransaction(id = "n2", kind = "EXPENSE", title = "BİM", category = "Market", amount = 144.0, amountTry = 144.0, paymentDateEpoch = baseEpoch + dayMs),
            FinanceTransaction(id = "n3", kind = "EXPENSE", title = "ŞOK", category = "Market", amount = 150.0, amountTry = 150.0, paymentDateEpoch = baseEpoch + 2 * dayMs)
        )
        val outlier = FinanceTransaction(
            id = "hakmar_1",
            kind = "EXPENSE",
            title = "HAKMAR GIDA TUR.HAY. VE INS.SAN.LTD.ŞTI .",
            category = "Market",
            amount = 1100.17,
            amountTry = 1100.17,
            paymentDateEpoch = baseEpoch + 3 * dayMs,
            aiFlagged = false
        )

        val firstFinding = LocalFinanceAnalyzer.detectWrongEntryOffline(
            transactions = normalTxs + outlier,
            debts = emptyList(),
            accounts = emptyList()
        )
        assertNotNull(firstFinding)
        assertEquals("hakmar_1", firstFinding?.transactionId)
        assertEquals("Olağandışı Yüksek Tutar (Yerel)", firstFinding?.title)

        val afterReview = LocalFinanceAnalyzer.detectWrongEntryOffline(
            transactions = normalTxs + outlier.copy(aiFlagged = true),
            debts = emptyList(),
            accounts = emptyList()
        )
        assertNull(afterReview)
    }
}
