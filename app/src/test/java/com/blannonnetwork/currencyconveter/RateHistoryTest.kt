package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.DailyRates
import com.blannonnetwork.currencyconveter.domain.RateHistory
import com.blannonnetwork.currencyconveter.domain.RateTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RateHistoryTest {
    private fun table(
        day: Long,
        kes: Double,
    ) = RateTable("USD", mapOf("USD" to 1.0, "KES" to kes, "EUR" to 0.5), day, day + 1, 0)

    @Test
    fun appendsOnlyNewProviderUpdatesAndKeepsTwoWeeks() {
        var history = emptyList<DailyRates>()
        (1L..20L).forEach { history = RateHistory.append(history, table(it, 100.0 + it)) }
        assertEquals(RateHistory.MAX_DAYS, history.size)
        assertEquals(20L, history.last().updatedAtEpochSec)
        assertSame(history, RateHistory.append(history, table(20, 999.0)))
    }

    @Test
    fun trendWorksForAnyPair() {
        val history = listOf(DailyRates(1, "USD", mapOf("KES" to 100.0, "EUR" to 0.5)), DailyRates(2, "USD", mapOf("KES" to 110.0, "EUR" to 0.5)))
        assertEquals(listOf(100.0, 110.0), RateHistory.trend(history, "USD", "KES", 7))
        assertEquals(listOf(200.0, 220.0), RateHistory.trend(history, "EUR", "KES", 7))
        assertEquals(emptyList<Double>(), RateHistory.trend(history, "USD", "GBP", 7))
    }

    @Test
    fun barHeightsSpanTheRange() {
        assertEquals(listOf(6, 21, 36), RateHistory.barHeights(listOf(1.0, 1.5, 2.0), 6, 36))
        assertEquals(listOf(21, 21), RateHistory.barHeights(listOf(5.0, 5.0), 6, 36))
    }
}
