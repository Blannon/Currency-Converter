package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.AlertChecker
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateAlert
import com.blannonnetwork.currencyconveter.domain.RateTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateAlertTest {
    private val table =
        RateTable(
            base = "USD",
            rates = mapOf("USD" to 1.0, "KES" to 130.0, "EUR" to 0.8),
            updatedAtEpochSec = 2_000,
            nextUpdateAtEpochSec = 3_000,
            fetchedAtEpochMs = 0,
            previousRates = mapOf("USD" to 1.0, "KES" to 128.0, "EUR" to 0.8),
        )

    @Test
    fun firesOnlyAlertsWhoseConditionHolds() {
        val above = RateAlert(1, "USD", "KES", 129.5, above = true)
        val notYet = RateAlert(2, "USD", "KES", 131.0, above = true)
        val below = RateAlert(3, "KES", "USD", 0.008, above = false) // 1/130 = 0.00769
        val unknown = RateAlert(4, "USD", "XYZ", 1.0, above = true)
        val fired = AlertChecker.triggered(listOf(above, notYet, below, unknown), table)
        assertEquals(listOf(1L, 3L), fired.map { it.first.id })
        assertEquals(130.0, fired.first().second, 1e-9)
    }

    @Test
    fun changePercentAgainstPreviousRates() {
        assertEquals(1.5625, table.changePercent("USD", "KES")!!, 1e-9)
        assertEquals(1.5625, table.changePercent("EUR", "KES")!!, 1e-9)
        assertEquals(0.0, table.changePercent("USD", "EUR")!!, 1e-9)
    }

    @Test
    fun changePercentUnknownWithoutHistory() {
        assertNull(table.copy(previousRates = emptyMap()).changePercent("EUR", "KES"))
    }

    @Test
    fun formatsRates() {
        assertEquals("129.4567", ConvertUseCase.formatRate(129.45671))
        assertEquals("0.007692", ConvertUseCase.formatRate(1 / 130.0))
    }
}
