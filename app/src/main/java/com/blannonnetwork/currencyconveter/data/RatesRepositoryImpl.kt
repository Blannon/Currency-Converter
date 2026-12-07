package com.blannonnetwork.currencyconveter.data

import com.blannonnetwork.currencyconveter.data.network.ApiErrorException
import com.blannonnetwork.currencyconveter.data.network.dto.OpenRatesResponse
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Downloads the whole rate table from the free ExchangeRate-API open access endpoint
 * (no API key, commercial use allowed, attribution required) and stores it on the device.
 *
 * The provider updates once a day and rate-limits per IP, so we download only when the
 * stored table is stale, and never more than once per [minFetchIntervalMs].
 */
class RatesRepositoryImpl(
    private val httpClient: HttpClient,
    private val store: RateTableStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val minFetchIntervalMs: Long = MIN_FETCH_INTERVAL_MS,
    private val minFallbackCurrencies: Int = MIN_FALLBACK_CURRENCIES,
    private val history: RateHistoryStore? = null,
) : RatesRepository {
    private val mutex = Mutex()
    private val _rateTable = MutableStateFlow(store.read())
    override val rateTable: StateFlow<RateTable?> = _rateTable.asStateFlow()

    @Suppress("TooGenericExceptionCaught") // Network, parsing and I/O errors are all reported as a failed Result.
    override suspend fun refresh(force: Boolean): Result<RateTable> =
        mutex.withLock {
            val current = _rateTable.value
            val now = clock()
            if (current != null) {
                val fetchedRecently = now - current.fetchedAtEpochMs < minFetchIntervalMs
                if (fetchedRecently || (!force && !current.isStale(now))) {
                    return@withLock Result.success(current)
                }
            }
            try {
                val downloaded = withContext(Dispatchers.IO) { download(now) }
                val table = downloaded.copy(previousRates = previousRatesFor(current, downloaded))
                withContext(Dispatchers.IO) {
                    store.write(table)
                    history?.record(table)
                }
                _rateTable.value = table
                Result.success(table)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Keeps the rates from before the provider's latest update so the change can be shown. */
    private fun previousRatesFor(
        current: RateTable?,
        downloaded: RateTable,
    ): Map<String, Double> =
        when {
            current == null || current.base != downloaded.base -> emptyMap()
            current.updatedAtEpochSec != downloaded.updatedAtEpochSec -> current.rates
            else -> current.previousRates
        }

    @Suppress("TooGenericExceptionCaught") // Any failure of the main source means: try the backup source.
    private suspend fun download(now: Long): RateTable =
        try {
            downloadPrimary(now)
        } catch (primary: Exception) {
            FALLBACK_URLS.firstNotNullOfOrNull { url ->
                try {
                    downloadFallback(url, now)
                } catch (fallback: Exception) {
                    primary.addSuppressed(fallback)
                    null
                }
            } ?: throw primary
        }

    /**
     * The body is read as text and parsed here, so the result doesn't depend on the
     * Content-Type header the server or a mobile network proxy sends.
     */
    private suspend fun downloadPrimary(now: Long): RateTable {
        val response = json.decodeFromString(OpenRatesResponse.serializer(), httpClient.get("$BASE_URL/$BASE_CURRENCY").bodyAsText())
        if (response.result != "success" || response.rates.isEmpty()) {
            throw ApiErrorException(response.errorType ?: "unknown-error")
        }
        return RateTable(
            base = response.baseCode ?: BASE_CURRENCY,
            rates = response.rates,
            updatedAtEpochSec = response.timeLastUpdateUnix,
            nextUpdateAtEpochSec = response.timeNextUpdateUnix,
            fetchedAtEpochMs = now,
        )
    }

    /** Backup source: the free, public-domain currency-api (daily, no key), USD based. */
    private suspend fun downloadFallback(
        url: String,
        now: Long,
    ): RateTable {
        val root = json.parseToJsonElement(httpClient.get(url).bodyAsText()).jsonObject
        val rates =
            root["usd"]
                ?.jsonObject
                ?.mapNotNull { (code, value) ->
                    val rate = value.jsonPrimitive.doubleOrNull
                    val upper = code.uppercase()
                    if (rate != null && rate > 0 && upper in isoCodes) upper to rate else null
                }?.toMap()
                .orEmpty()
        if (rates.size < minFallbackCurrencies) throw ApiErrorException("fallback-empty")
        val dayStart =
            root["date"]?.jsonPrimitive?.contentOrNull?.let {
                runCatching { dayFormat().parse(it)?.time?.div(MILLIS_PER_SECOND) }.getOrNull()
            } ?: (now / MILLIS_PER_SECOND)
        return RateTable(
            base = BASE_CURRENCY,
            rates = rates + (BASE_CURRENCY to 1.0),
            updatedAtEpochSec = dayStart,
            nextUpdateAtEpochSec = dayStart + SECONDS_PER_DAY,
            fetchedAtEpochMs = now,
        )
    }

    companion object {
        const val BASE_URL = "https://open.er-api.com/v6/latest"
        const val BASE_CURRENCY = "USD"
        const val MIN_FETCH_INTERVAL_MS = 60 * 60 * 1000L
        const val ATTRIBUTION_URL = "https://www.exchangerate-api.com"
        val FALLBACK_URLS =
            listOf(
                "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json",
                "https://latest.currency-api.pages.dev/v1/currencies/usd.json",
            )
        private const val MIN_FALLBACK_CURRENCIES = 50
        private const val SECONDS_PER_DAY = 86_400L
        private const val MILLIS_PER_SECOND = 1000L
        private val json = Json { ignoreUnknownKeys = true }

        private fun dayFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

        private val isoCodes by lazy { java.util.Currency.getAvailableCurrencies().map { it.currencyCode }.toSet() }
    }
}
