package com.blannonnetwork.currencyconveter.data

import com.blannonnetwork.currencyconveter.data.network.ApiErrorException
import com.blannonnetwork.currencyconveter.data.network.dto.OpenRatesResponse
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
                withContext(Dispatchers.IO) { store.write(table) }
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

    private suspend fun download(now: Long): RateTable {
        val response: OpenRatesResponse = httpClient.get("$BASE_URL/$BASE_CURRENCY").body()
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

    companion object {
        const val BASE_URL = "https://open.er-api.com/v6/latest"
        const val BASE_CURRENCY = "USD"
        const val MIN_FETCH_INTERVAL_MS = 60 * 60 * 1000L
        const val ATTRIBUTION_URL = "https://www.exchangerate-api.com"
    }
}
