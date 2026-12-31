package com.example

import com.example.model.FinanceTransaction
import com.example.model.FxAlertDirection
import com.example.model.FxRateAlert
import com.example.model.FxRateAlertCodec
import com.example.model.FxRateAlertEvaluator
import com.example.model.MarketQuote
import com.google.firebase.firestore.PropertyName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FxRateAlertModelsTest {

    private fun quote(code: String, price: Double) = MarketQuote(
        code = code,
        shortSymbol = code,
        displayName = code,
        priceTry = price,
        changePercent = 0.0,
        isCommodity = code.contains("ALTIN"),
        weeklySeries = emptyList()
    )

    @Test
    fun aboveAlertTriggersOnceRearmsOnPullbackAndTriggersAgain() {
        val alert = FxRateAlert(
            id = "a1",
            code = "USD",
            direction = FxAlertDirection.ABOVE.key,
            targetRate = 52.0,
            enabled = true,
            triggered = false,
            autoRearm = true
        )

        // Below threshold -> no trigger
        val step1 = FxRateAlertEvaluator.evaluate(listOf(alert), listOf(quote("USD", 51.5)))
        assertTrue(step1.newlyTriggered.isEmpty())
        assertFalse(step1.updatedAlerts.single().triggered)

        // Crosses above threshold -> triggers once
        val step2 = FxRateAlertEvaluator.evaluate(step1.updatedAlerts, listOf(quote("USD", 52.1)))
        assertEquals(1, step2.newlyTriggered.size)
        assertTrue(step2.updatedAlerts.single().triggered)

        // Stays above threshold -> does NOT spam trigger again
        val step3 = FxRateAlertEvaluator.evaluate(step2.updatedAlerts, listOf(quote("USD", 52.8)))
        assertTrue(step3.newlyTriggered.isEmpty())
        assertTrue(step3.updatedAlerts.single().triggered)

        // Tiny dip within hysteresis -> stays triggered
        val step4 = FxRateAlertEvaluator.evaluate(step3.updatedAlerts, listOf(quote("USD", 51.9)))
        assertTrue(step4.rearmedIds.isEmpty())
        assertTrue(step4.updatedAlerts.single().triggered)

        // Pulls back > 0.5% below threshold -> auto re-arms
        val step5 = FxRateAlertEvaluator.evaluate(step4.updatedAlerts, listOf(quote("USD", 51.5)))
        assertEquals(listOf("a1"), step5.rearmedIds)
        assertFalse(step5.updatedAlerts.single().triggered)

        // Crosses above again -> triggers again
        val step6 = FxRateAlertEvaluator.evaluate(step5.updatedAlerts, listOf(quote("USD", 52.2)))
        assertEquals(1, step6.newlyTriggered.size)
        assertTrue(step6.updatedAlerts.single().triggered)
    }

    @Test
    fun belowAlertTriggersWhenRateDropsBelowTarget() {
        val alert = FxRateAlert(
            id = "b1",
            code = "GRAM_ALTIN",
            direction = FxAlertDirection.BELOW.key,
            targetRate = 5800.0,
            enabled = true
        )
        val res = FxRateAlertEvaluator.evaluate(listOf(alert), listOf(quote("GRAM_ALTIN", 5790.0)))
        assertEquals(1, res.newlyTriggered.size)
        assertTrue(res.updatedAlerts.single().triggered)
    }

    @Test
    fun codecRoundTripsFxRateAlerts() {
        val items = listOf(
            FxRateAlert(
                id = "x1",
                code = "EUR",
                direction = FxAlertDirection.ABOVE.key,
                targetRate = 56.5,
                enabled = true,
                triggered = true,
                autoRearm = false,
                lastTriggeredEpoch = 1700000000000L,
                lastSeenRate = 56.7,
                note = "Satış hedefi"
            )
        )
        val decoded = FxRateAlertCodec.decode(FxRateAlertCodec.encode(items))
        assertEquals(1, decoded.size)
        val a = decoded.single()
        assertEquals("x1", a.id)
        assertEquals("EUR", a.code)
        assertEquals(56.5, a.targetRate, 0.001)
        assertTrue(a.triggered)
        assertFalse(a.autoRearm)
        assertEquals("Satış hedefi", a.note)
    }

    @Test
    fun financeTransactionIsPaidUsesExplicitFirestorePropertyName() {
        val getter = FinanceTransaction::class.java.getMethod("isPaid")
        val ann = getter.getAnnotation(PropertyName::class.java)
        assertEquals("isPaid", ann?.value)
    }
}
