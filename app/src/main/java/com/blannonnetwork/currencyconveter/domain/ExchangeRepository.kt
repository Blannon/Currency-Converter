package com.blannonnetwork.currencyconveter.domain

interface ExchangeRepository {
    /** Converts using the stored rate table; fails only if no rates have ever been downloaded. */
    suspend fun convert(
        fromCurrency: String,
        toCurrency: String,
        amount: Double,
    ): Result<Double>

    suspend fun getAllCurrencies(): List<Currency>
}
