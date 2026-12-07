package com.blannonnetwork.currencyconveter.presentation

import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.RateAlert
import com.blannonnetwork.currencyconveter.pro.ProLimits

data class ExchangeState(
    val allCurrencies: List<Currency> = emptyList(),
    val favoriteCurrencies: List<String> = listOf("EUR", "GBP", "JPY", "CAD"),
    val quickAccessRates: Map<String, String> = emptyMap(),
    /** Today's percent change of each favorite against [from]. */
    val quickAccessChanges: Map<String, Double?> = emptyMap(),
    /** Increases each time a manual refresh fails, so the screen can say so once. */
    val refreshFailures: Int = 0,
    val from: Currency = Currency("", ""),
    val to: Currency = Currency("", ""),
    val amount: String = "",
    val result: String = "",
    /** Units of [to] for one unit of [from], from the stored rate table. */
    val rate: Double? = null,
    /** Percent change of [rate] since the provider's previous update; null if unknown. */
    val changePercent: Double? = null,
    val alerts: List<RateAlert> = emptyList(),
    val isPro: Boolean = false,
    val alertLimit: Int = ProLimits.FREE_ALERTS,
    /** True when the daily notification is on for the current from/to pair. */
    val dailyEnabledForPair: Boolean = false,
    /** When the provider last updated the stored rates (epoch seconds); null before the first download. */
    val ratesUpdatedAtEpochSec: Long? = null,
    /** True when the last attempt to download new rates failed and stored rates are shown. */
    val isOffline: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
)
