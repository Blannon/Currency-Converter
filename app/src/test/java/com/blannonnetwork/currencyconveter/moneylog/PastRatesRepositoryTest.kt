package com.blannonnetwork.currencyconveter.moneylog

import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.io.path.createTempDirectory

class PastRatesRepositoryTest {
    private val asked = ConcurrentLinkedQueue<String>()
    private var offline = false
    private var mainDown = false
    private val missing = mutableSetOf<String>()

    private val table = RateTable("USD", mapOf("USD" to 1.0, "KES" to 130.0, "EUR" to 0.9), Day.utcMillis("2026-12-22")!! / 1000, 0, 0)

    private val current =
        object : RatesRepository {
            override val rateTable = MutableStateFlow<RateTable?>(table)

            override suspend fun refresh(force: Boolean) = Result.success(table)
        }

    private val client =
        HttpClient(
            MockEngine { request ->
                val day = Regex("""\d{4}-\d{2}-\d{2}""").find(request.url.toString())!!.value
                asked += "${request.url.host} $day"
                when {
                    offline -> throw IOException("no internet")
                    day in missing || (mainDown && request.url.host == "cdn.jsdelivr.net") -> respondError(HttpStatusCode.NotFound)
                    else -> respond("""{"date":"$day","usd":{"usd":1,"kes":120,"eur":0.8}}""")
                }
            },
        ) { expectSuccess = true }

    private val cache = createTempDirectory("past").toFile()

    private fun repo() = PastRatesRepository(client, cache, current) { "2026-12-22" }

    @Test
    fun todayUsesTheRatesAlreadyOnThePhone() =
        runBlocking {
            offline = true
            assertEquals(DayRate(130.0, "2026-12-22"), repo().rateOn("USD", "KES", "2026-12-22"))
            assertTrue(asked.isEmpty())
        }

    @Test
    fun pastDayIsDownloadedOnceForAllPairs() =
        runBlocking {
            assertEquals(DayRate(120.0, "2025-06-01"), repo().rateOn("USD", "KES", "2025-06-01"))
            offline = true
            assertEquals(150.0, repo().rateOn("EUR", "KES", "2025-06-01")!!.rate, 1e-9)
            assertEquals(1, asked.size)
        }

    @Test
    fun usesTheSecondAddressThenTheDayBefore() =
        runBlocking {
            mainDown = true
            assertEquals("2025-06-01", repo().rateOn("USD", "KES", "2025-06-01")!!.day)
            missing += "2025-07-05"
            assertEquals("2025-07-04", repo().rateOn("USD", "KES", "2025-07-05")!!.day)
        }

    @Test
    fun givesUpHonestly() =
        runBlocking {
            assertNull(repo().rateOn("USD", "XXX", "2025-06-01"))
            assertNull(repo().rateOn("USD", "KES", "2023-06-01"))
            offline = true
            assertNull(repo().rateOn("USD", "KES", "2025-01-01"))
        }

    @Test
    fun yearChartIsWeeklyAndEndsWithTheLatestRate() =
        runBlocking {
            val points = repo().pastYear("USD", "KES")
            assertEquals(54, points.size)
            assertEquals(DayRate(130.0, "2026-12-22"), points.last())
            assertEquals(points.sortedBy { it.day }, points)
            val before = asked.size
            repo().pastYear("EUR", "KES")
            assertEquals("a second pair needs no download", before, asked.size)
            Unit
        }

    @Test
    fun yearChartIsEmptyOffline() =
        runBlocking {
            offline = true
            assertTrue(repo().pastYear("USD", "KES").isEmpty())
        }
}
