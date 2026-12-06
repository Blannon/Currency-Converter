package com.blannonnetwork.currencyconveter.data

import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.CurrencyCode
import com.blannonnetwork.currencyconveter.domain.ExchangeRepository
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import java.util.Locale

/** Converts locally from the stored rate table: no network call per conversion. */
class ExchangeRepositoryImpl(
    private val ratesRepository: RatesRepository,
) : ExchangeRepository {
    override suspend fun convert(
        fromCurrency: String,
        toCurrency: String,
        amount: Double,
    ): Result<Double> {
        val table = ratesRepository.rateTable.value ?: ratesRepository.refresh().getOrNull()
        if (table == null) return Result.failure(NoRatesException())
        val result =
            table.convert(fromCurrency, toCurrency, amount)
                ?: return Result.failure(IllegalArgumentException("Unsupported currency: $fromCurrency or $toCurrency"))
        return Result.success(result)
    }

    override suspend fun getAllCurrencies(): List<Currency> {
        val table = ratesRepository.rateTable.value ?: ratesRepository.refresh().getOrThrow()
        return currenciesFor(table.currencyCodes)
    }

    companion object {
        /** Builds display names on the device, so no extra API call is needed. */
        fun currenciesFor(
            codes: Collection<String>,
            locale: Locale = Locale.getDefault(),
        ): List<Currency> =
            codes
                .filter { CurrencyCode.isValid(it) }
                .map { code -> Currency(name = displayName(code, locale), code = code) }
                .sortedBy { it.code }

        private fun displayName(
            code: String,
            locale: Locale,
        ): String =
            try {
                java.util.Currency.getInstance(code).getDisplayName(locale)
            } catch (e: IllegalArgumentException) {
                code
            }
    }
}

class NoRatesException : RuntimeException("No exchange rates downloaded yet")
