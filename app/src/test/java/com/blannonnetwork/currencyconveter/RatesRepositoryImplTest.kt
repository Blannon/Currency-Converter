package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.data.RateTableStore
import com.blannonnetwork.currencyconveter.data.RatesRepositoryImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RatesRepositoryImplTest {
    private val body =
        """
        {"result":"success","base_code":"USD","time_last_update_unix":1000,
         "time_next_update_unix":2000,"rates":{"USD":1,"KES":129.5,"EUR":0.86}}
        """.trimIndent()

    private var calls = 0
    private var responseBody: String? = null
    private var failNetwork = false
    private var failPrimaryOnly = false
    private var primaryContentType = "application/json"
    private val fallbackBody = """{"date":"2026-12-06","usd":{"usd":1,"kes":129.1,"eur":0.86,"btc":0.00001}}"""

    private fun client() =
        HttpClient(
            MockEngine { request ->
                val primary = request.url.host == "open.er-api.com"
                if (primary) {
                    calls++
                    assertEquals("/v6/latest/USD", request.url.encodedPath)
                }
                when {
                    failNetwork || (primary && failPrimaryOnly) -> respondError(HttpStatusCode.ServiceUnavailable)
                    primary -> respond(responseBody ?: body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, primaryContentType))
                    else -> respond(fallbackBody, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        ) {
            expectSuccess = true
        }

    private fun store() = RateTableStore(File(kotlin.io.path.createTempDirectory("rates").toFile(), "rates.json"))

    @Test
    fun downloadsAndStoresTable() =
        runBlocking {
            val store = store()
            val repo = RatesRepositoryImpl(client(), store, clock = { 1_500_000L })
            val table = repo.refresh().getOrThrow()
            assertEquals(129.5, table.rates["KES"]!!, 0.0)
            assertEquals(table, store.read())
            assertEquals(table, repo.rateTable.value)
        }

    @Test
    fun skipsDownloadWhileStoredTableIsFresh() =
        runBlocking {
            var now = 1_500_000L
            val repo = RatesRepositoryImpl(client(), store(), clock = { now }, minFetchIntervalMs = 0)
            repo.refresh()
            now = 1_900_000L // before next_update (2000s)
            repo.refresh()
            assertEquals(1, calls)
            now = 2_100_000L // provider has newer rates
            repo.refresh()
            assertEquals(2, calls)
        }

    @Test
    fun keepsPreviousRatesWhenProviderUpdates() =
        runBlocking {
            var now = 1_500_000L
            val repo = RatesRepositoryImpl(client(), store(), clock = { now }, minFetchIntervalMs = 0)
            repo.refresh()
            responseBody = body.replace("129.5", "131.0").replace(":1000,", ":2500,").replace(":2000,", ":3000,")
            now = 2_100_000L
            val table = repo.refresh().getOrThrow()
            assertEquals(131.0, table.rates["KES"]!!, 0.0)
            assertEquals(129.5, table.previousRates["KES"]!!, 0.0)
        }

    @Test
    fun keepsStoredTableWhenOffline() =
        runBlocking {
            val store = store()
            var now = 1_500_000L
            RatesRepositoryImpl(client(), store, clock = { now }).refresh()
            failNetwork = true
            now = 10_000_000L
            val repo = RatesRepositoryImpl(client(), store, clock = { now })
            val result = repo.refresh()
            assertTrue(result.isFailure)
            assertEquals(129.5, repo.rateTable.value!!.rates["KES"]!!, 0.0)
        }

    @Test
    fun parsesRatesWhateverTheContentType() =
        runBlocking {
            primaryContentType = "text/plain"
            val table = RatesRepositoryImpl(client(), store(), clock = { 1_500_000L }).refresh().getOrThrow()
            assertEquals(129.5, table.rates["KES"]!!, 0.0)
        }

    @Test
    fun usesBackupSourceWhenMainSourceFails() =
        runBlocking {
            failPrimaryOnly = true
            val table = RatesRepositoryImpl(client(), store(), clock = { 1_500_000L }, minFallbackCurrencies = 2).refresh().getOrThrow()
            assertEquals(129.1, table.rates["KES"]!!, 0.0)
            assertEquals(1.0, table.rates["USD"]!!, 0.0)
            assertTrue("crypto is dropped", "BTC" !in table.rates)
            assertEquals(1_796_515_200L, table.updatedAtEpochSec) // 2026-12-06T00:00Z
        }
}
