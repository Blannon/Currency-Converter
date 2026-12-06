package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.data.ExchangeRepositoryImpl
import com.blannonnetwork.currencyconveter.data.NoRatesException
import com.blannonnetwork.currencyconveter.data.RateTableStore
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class RateTableTest {
    private val table =
        RateTable(
            base = "USD",
            rates = mapOf("USD" to 1.0, "EUR" to 0.8, "KES" to 129.0, "GBP" to 0.75),
            updatedAtEpochSec = 1_000,
            nextUpdateAtEpochSec = 2_000,
            fetchedAtEpochMs = 1_000_000,
        )

    @Test
    fun convertsFromBase() {
        assertEquals(129.0, table.convert("USD", "KES", 1.0)!!, 1e-9)
    }

    @Test
    fun convertsBetweenNonBaseCurrencies() {
        // 100 EUR -> USD 125 -> KES 16125
        assertEquals(16_125.0, table.convert("EUR", "KES", 100.0)!!, 1e-6)
    }

    @Test
    fun sameCurrencyIsIdentity() {
        assertEquals(1.0, table.rate("XYZ", "XYZ")!!, 0.0)
    }

    @Test
    fun unknownCurrencyReturnsNull() {
        assertNull(table.convert("USD", "ABC", 1.0))
        assertNull(table.convert("ABC", "USD", 1.0))
    }

    @Test
    fun staleAfterNextUpdateTime() {
        assertFalse(table.isStale(1_999_000))
        assertTrue(table.isStale(2_000_000))
    }

    @Test
    fun formatsAmounts() {
        assertEquals("1234.57", ConvertUseCase.formatAmount(1234.5678))
        assertEquals("0.007752", ConvertUseCase.formatAmount(0.0077519))
        assertEquals("0.00", ConvertUseCase.formatAmount(0.0))
        assertEquals("", ConvertUseCase.formatAmount(Double.NaN))
    }

    @Test
    fun storeRoundTrips() {
        val store = RateTableStore(File(tempDir(), "rates.json"))
        assertNull(store.read())
        store.write(table)
        assertEquals(table, store.read())
    }

    @Test
    fun storeIgnoresCorruptFile() {
        val file = File(tempDir(), "rates.json").apply { writeText("{not json") }
        assertNull(RateTableStore(file).read())
    }

    @Test
    fun repositoryConvertsOfflineFromStoredTable() =
        runBlocking {
            val repo = ExchangeRepositoryImpl(FakeRates(table))
            assertEquals(80.0, repo.convert("USD", "EUR", 100.0).getOrThrow(), 1e-9)
            val names = ExchangeRepositoryImpl.currenciesFor(table.currencyCodes, Locale.US)
            assertEquals(listOf("EUR", "GBP", "KES", "USD"), names.map { it.code })
            assertEquals("Kenyan Shilling", names.first { it.code == "KES" }.name)
        }

    @Test
    fun repositoryFailsClearlyWithoutRates() =
        runBlocking {
            val result = ExchangeRepositoryImpl(FakeRates(null)).convert("USD", "EUR", 1.0)
            assertTrue(result.exceptionOrNull() is NoRatesException)
        }

    private fun tempDir(): File = kotlin.io.path.createTempDirectory("rates").toFile()

    private class FakeRates(table: RateTable?) : RatesRepository {
        private val flow = MutableStateFlow(table)
        override val rateTable: StateFlow<RateTable?> = flow

        override suspend fun refresh(force: Boolean): Result<RateTable> =
            flow.value?.let { Result.success(it) } ?: Result.failure(IllegalStateException("offline"))
    }
}
