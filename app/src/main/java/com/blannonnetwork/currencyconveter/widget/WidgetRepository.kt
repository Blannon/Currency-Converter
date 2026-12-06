package com.blannonnetwork.currencyconveter.widget

import com.blannonnetwork.currencyconveter.domain.RatesRepository
import org.koin.core.context.GlobalContext

/** Widget conversions use the same on-device rate table as the app. */
object WidgetRepository {
    private val ratesRepository: RatesRepository
        get() = GlobalContext.get().get()

    suspend fun convert(
        fromCurrency: String,
        toCurrency: String,
        amount: Double,
    ): Double {
        val table =
            ratesRepository.refresh().getOrNull()
                ?: ratesRepository.rateTable.value
                ?: throw IllegalStateException("No exchange rates downloaded yet")
        return table.convert(fromCurrency, toCurrency, amount)
            ?: throw IllegalArgumentException("Unsupported currency: $fromCurrency or $toCurrency")
    }
}
