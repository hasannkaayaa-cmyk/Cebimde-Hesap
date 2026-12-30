package com.example

import com.example.model.PayrollCalculator
import com.example.model.SalaryEntryType
import com.example.model.SalaryHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SalaryTimelineTest {

    private fun epoch(year: Int, month1: Int, day: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1 - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun buildsAllMonthlyPaychecksAndBonusAcrossTiers() {
        val entries = listOf(
            SalaryHistoryEntry(
                id = "t1",
                periodLabel = "Ocak 2026",
                effectiveDateEpoch = epoch(2026, 1, 1),
                amountTry = 40000.0,
                usdRate = 40.0,
                amountUsd = 1000.0
            ),
            SalaryHistoryEntry(
                id = "b1",
                periodLabel = "Bayram İkramiyesi",
                effectiveDateEpoch = epoch(2026, 3, 20),
                amountTry = 10000.0,
                usdRate = 40.0,
                amountUsd = 250.0,
                entryType = SalaryEntryType.BONUS.name
            ),
            SalaryHistoryEntry(
                id = "t2",
                periodLabel = "Nisan 2026 Zammı",
                effectiveDateEpoch = epoch(2026, 4, 1),
                amountTry = 50000.0,
                usdRate = 50.0,
                amountUsd = 1000.0,
                raisePercentTry = 25.0,
                raisePercentUsd = 0.0
            )
        )

        val now = epoch(2026, 6, 10)
        val rows = PayrollCalculator.buildMonthlySalaryTimeline(
            entries = entries,
            payDay = 5,
            payHour = 21,
            payMinute = 0,
            paidNextMonth = true,
            nowMillis = now,
            timeZoneId = "Europe/Istanbul",
            newestFirst = true
        )

        // Work months paid by June 10 (paidNextMonth = true, payDay = 5):
        // Jan -> Feb 5, Feb -> Mar 5, Mar -> Apr 5 (t1 = 3 months)
        // Apr -> May 5, May -> Jun 5 (t2 = 2 months)
        // + 1 bonus in Mar 2026
        assertEquals(6, rows.size)
        assertEquals(230000.0, rows.sumOf { it.amountTry }, 0.01)
        assertEquals(5250.0, rows.sumOf { it.amountUsd }, 0.01)
        assertTrue(rows.first().payDateEpoch >= rows.last().payDateEpoch)
        assertEquals(1, rows.count { it.isBonus })
        assertEquals(1, rows.count { it.isRaiseMonth })
        assertEquals(1, rows.count { it.isInitialTier })
    }

    @Test
    fun buildsIntermediatePaychecksWithExactPaydayUsdRates() {
        val entries = listOf(
            SalaryHistoryEntry(
                id = "t1",
                periodLabel = "Ocak 2026",
                effectiveDateEpoch = epoch(2026, 1, 1),
                amountTry = 40000.0,
                usdRate = 40.0,
                amountUsd = 1000.0
            )
        )
        // Work months Jan, Feb, Mar paid on Feb 5, Mar 5, Apr 5
        val rates = mapOf(
            "2026-02-05" to 40.0, // 1000 USD
            "2026-03-05" to 50.0, // 800 USD
            "2026-04-05" to 80.0  // 500 USD
        )
        val rows = PayrollCalculator.buildMonthlySalaryTimeline(
            entries = entries,
            payDay = 5,
            payHour = 21,
            payMinute = 0,
            paidNextMonth = true,
            nowMillis = epoch(2026, 4, 10),
            timeZoneId = "Europe/Istanbul",
            newestFirst = false,
            historicalUsdRates = rates
        )
        assertEquals(3, rows.size)
        assertEquals(40.0, rows[0].usdRate, 0.001)
        assertEquals(1000.0, rows[0].amountUsd, 0.01)
        assertEquals(50.0, rows[1].usdRate, 0.001)
        assertEquals(800.0, rows[1].amountUsd, 0.01)
        assertEquals(80.0, rows[2].usdRate, 0.001)
        assertEquals(500.0, rows[2].amountUsd, 0.01)
        assertEquals(2300.0, rows.sumOf { it.amountUsd }, 0.01)
        assertTrue(rows.all { it.usesExactPaydayRate })
    }
}
