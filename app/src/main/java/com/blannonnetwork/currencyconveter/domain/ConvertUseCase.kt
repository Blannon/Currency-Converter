package com.blannonnetwork.currencyconveter.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class ConvertUseCase(
    private val exchangeRepository: ExchangeRepository,
) {
    suspend operator fun invoke(
        fromCurrency: String,
        toCurrency: String,
        amount: String,
    ): Result<String> {
        if (fromCurrency.isBlank() || toCurrency.isBlank() || amount.isBlank()) {
            return Result.success("")
        }
        if (fromCurrency == toCurrency) return Result.success(amount)

        val amountDouble = AmountText.parse(amount) ?: return Result.success("")

        return exchangeRepository.convert(fromCurrency, toCurrency, amountDouble)
            .map { formatAmount(it) }
    }

    companion object {
        /**
         * Two decimals for normal amounts; for values below 1, keeps 4 significant digits
         * so tiny results (e.g. 1 KES in BTC-like currencies) don't show as 0.00.
         */
        fun formatAmount(value: Double): String {
            if (!value.isFinite()) return ""
            val bd = BigDecimal.valueOf(value)
            val rounded =
                if (bd.abs() >= BigDecimal.ONE || bd.signum() == 0) {
                    bd.setScale(2, RoundingMode.HALF_UP)
                } else {
                    bd.round(MathContext(4, RoundingMode.HALF_UP))
                }
            return rounded.toPlainString()
        }

        /** Percentages always with two decimals, e.g. 0.63 or 2.00. */
        fun formatPercent(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)

        /** Exchange rates get 4 decimals, or 4 significant digits when very small. */
        fun formatRate(rate: Double): String {
            if (!rate.isFinite()) return ""
            val bd = BigDecimal.valueOf(rate)
            val rounded =
                if (bd.abs() >= BigDecimal("0.01")) {
                    bd.setScale(4, RoundingMode.HALF_UP)
                } else {
                    bd.round(MathContext(4, RoundingMode.HALF_UP))
                }
            return rounded.toPlainString()
        }
    }
}
