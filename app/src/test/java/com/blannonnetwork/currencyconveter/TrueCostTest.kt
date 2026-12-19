package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.RateCheck
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.Route
import com.blannonnetwork.currencyconveter.domain.RouteCatalog
import com.blannonnetwork.currencyconveter.domain.Scenario
import com.blannonnetwork.currencyconveter.domain.TrueCostCalculator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TrueCostTest {
    private val table =
        RateTable(
            base = "USD",
            rates = mapOf("USD" to 1.0, "KES" to 130.0, "EUR" to 0.9),
            updatedAtEpochSec = 0,
            nextUpdateAtEpochSec = 0,
            fetchedAtEpochMs = 0,
        )

    @Test
    fun ranksRoutesByWhatArrives() {
        val routes =
            listOf(
                Route("pct", "Percent", Scenario.RECEIVE, percentFee = 1.0),
                Route("fx", "Markup", Scenario.RECEIVE, fxMarkupPercent = 3.0),
                Route("fixed", "Fixed", Scenario.RECEIVE, fixedFeeUsd = 15.0, lastMileFeeUsd = 1.0),
            )
        val results = TrueCostCalculator.compare(500.0, "USD", "KES", table, routes)
        assertEquals(listOf("pct", "fx", "fixed"), results.map { it.route.id })
        assertEquals(64_350.0, results[0].received, 1e-6) // 495 * 130
        assertEquals(1.0, results[0].lostPercent, 1e-9)
        assertEquals(63_050.0, results[1].received, 1e-6) // 500 * 130 * 0.97
        assertEquals(62_920.0, results[2].received, 1e-6) // 485 * 130 - 130
    }

    @Test
    fun fixedFeesConvertFromUsd() {
        val route = Route("fixed", "Fixed", Scenario.SEND, fixedFeeUsd = 10.0)
        // 100 EUR, fee $10 = 9 EUR; 91 EUR -> KES at 130/0.9
        val result = TrueCostCalculator.compare(100.0, "EUR", "KES", table, listOf(route)).single()
        assertEquals(91.0 * 130.0 / 0.9, result.received, 1e-6)
    }

    @Test
    fun routeNamesFollowThePayoutCurrency() {
        val route = Route("wise", "Wise account, then to your bank", Scenario.RECEIVE, names = mapOf("KES" to "Wise, then PesaLink"))
        assertEquals("Wise, then PesaLink", TrueCostCalculator.compare(100.0, "USD", "KES", table, listOf(route)).single().route.name)
        assertEquals("Wise account, then to your bank", TrueCostCalculator.compare(100.0, "USD", "EUR", table, listOf(route)).single().route.name)
    }

    @Test
    fun cardMachineMarkup() {
        // EUR 84 is fair at $93.33; machine asks $98
        val r = RateCheck.cardMachine(84.0, 98.0, "EUR", "USD", table)!!
        assertEquals(93.3333, r.fair, 1e-3)
        assertEquals(5.0, r.markupPercent, 1e-6)
        assertTrue(r.extra > 0)
    }

    @Test
    fun boardRateMarkup() {
        val r = RateCheck.boardRate(126.1, "USD", "KES", table)!!
        assertEquals(3.0, r.markupPercent, 1e-6)
    }

    @Test
    fun bundledRoutesFileIsValid() {
        val text = File("src/main/assets/routes.json").takeIf { it.exists() } ?: File("app/src/main/assets/routes.json")
        val catalog = Json.decodeFromString(RouteCatalog.serializer(), text.readText())
        assertTrue(catalog.routes.size >= 9)
        Scenario.entries.forEach { s -> assertTrue("no routes for $s", catalog.routes.any { it.scenario == s }) }
        assertEquals(catalog.routes.size, catalog.routes.map { it.id }.toSet().size)
    }
}
