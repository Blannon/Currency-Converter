package com.blannonnetwork.currencyconveter.moneylog

import com.blannonnetwork.currencyconveter.domain.RatesRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException

/**
 * Market rates of past days, from the free public-domain currency-api: one small file per day,
 * no key. Each file covers every currency and is cached, so one download serves all pairs.
 */
class PastRatesRepository(
    private val httpClient: HttpClient,
    private val cacheDir: File,
    private val current: RatesRepository,
    private val today: () -> String = { Day.today() },
) {
    /** The market rate on [day], or on the nearest of the few days before it; null when there is none or no internet. */
    suspend fun rateOn(
        from: String,
        to: String,
        day: String,
    ): DayRate? =
        if (from == to) {
            DayRate(1.0, day)
        } else {
            // The table for normal conversions is already on the phone, so recent days work offline.
            current.rateTable.value?.rateFor(from, to, day) ?: Day.number(day)?.let { downloadedRate(from, to, it) }
        }

    private suspend fun downloadedRate(
        from: String,
        to: String,
        number: Long,
    ): DayRate? =
        try {
            (number downTo number - MAX_AGE_DAYS).firstNotNullOfOrNull { n ->
                val date = Day.of(n)
                rates(date)?.let { cross(it, from, to) }?.let { DayRate(it, date) }
            }
        } catch (ignored: IOException) {
            null
        }

    /** One rate a week for the past year, oldest first. Weeks that can't be loaded are left out. */
    suspend fun pastYear(
        from: String,
        to: String,
    ): List<DayRate> =
        coroutineScope {
            val gate = Semaphore(PARALLEL)
            val now = Day.number(today()) ?: return@coroutineScope emptyList()
            // Always the same weekday, so next week's chart downloads one new file, not 52.
            val lastWeek = now - 1 - (now - 1) % DAYS_PER_WEEK
            val weeks =
                (WEEKS - 1 downTo 0).map { back ->
                    async {
                        gate.withPermit {
                            val date = Day.of(lastWeek - back * DAYS_PER_WEEK)
                            val rates =
                                try {
                                    rates(date)
                                } catch (ignored: IOException) {
                                    null
                                }
                            rates?.let { cross(it, from, to) }?.let { DayRate(it, date) }
                        }
                    }
                }.awaitAll().filterNotNull()
            val latest = current.rateTable.value?.rateFor(from, to, today())
            if (weeks.isEmpty()) weeks else weeks + listOfNotNull(latest?.takeIf { it.day > weeks.last().day })
        }

    private fun cross(
        usdRates: Map<String, Double>,
        from: String,
        to: String,
    ): Double? {
        val f = usdRates[from] ?: return null
        val t = usdRates[to] ?: return null
        return t / f
    }

    /** All rates per 1 USD on [date], or null when nothing was published for it. Throws when there is no internet. */
    private suspend fun rates(date: String): Map<String, Double>? =
        withContext(Dispatchers.IO) {
            if (date < FIRST_DAY) return@withContext null
            val cached = File(cacheDir, "$date.json")
            if (cached.exists()) parse(cached.readText(), date)?.let { return@withContext it }
            val text = download(date) ?: return@withContext null
            parse(text, date)?.also {
                cacheDir.mkdirs()
                // A unique temp name: the chart and an entry may want the same day at once.
                val temp = File.createTempFile(date, ".tmp", cacheDir)
                temp.writeText(text)
                if (!temp.renameTo(cached)) temp.delete()
            }
        }

    private suspend fun download(date: String): String? {
        var offline: IOException? = null
        for (url in urls(date)) {
            try {
                return httpClient.get(url).bodyAsText()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (ignored: ResponseException) {
                // Not published at this address: try the next one.
            } catch (e: IOException) {
                offline = e
            }
        }
        offline?.let { throw it }
        return null
    }

    private fun parse(
        text: String,
        date: String,
    ): Map<String, Double>? =
        try {
            val root = json.parseToJsonElement(text).jsonObject
            root["usd"]
                ?.takeIf { root["date"]?.jsonPrimitive?.content == date }
                ?.jsonObject
                ?.mapNotNull { (code, value) -> value.jsonPrimitive.doubleOrNull?.takeIf { it > 0 }?.let { code.uppercase() to it } }
                ?.toMap()
                ?.takeIf { it.isNotEmpty() }
        } catch (ignored: IllegalArgumentException) {
            null
        }

    companion object {
        /** The feed's first published day. */
        const val FIRST_DAY = "2024-03-02"
        private const val WEEKS = 53
        private const val DAYS_PER_WEEK = 7L
        private const val PARALLEL = 6
        private val json = Json { ignoreUnknownKeys = true }

        private fun urls(date: String) =
            listOf(
                "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@$date/v1/currencies/usd.min.json",
                "https://$date.currency-api.pages.dev/v1/currencies/usd.min.json",
            )
    }
}
