package com.blannonnetwork.currencyconveter.domain

import kotlinx.serialization.Serializable

/**
 * A full table of exchange rates relative to [base], stored on the device so every
 * conversion is computed locally (instant, offline, and free of per-conversion API calls).
 *
 * @param rates units of each currency per 1 unit of [base]; the base itself maps to 1.0.
 * @param updatedAtEpochSec when the provider last updated the rates.
 * @param nextUpdateAtEpochSec when the provider says new rates will be available.
 * @param fetchedAtEpochMs when this device last downloaded the table.
 * @param previousRates the provider's previous rates (same base), used to show today's change.
 */
@Serializable
data class RateTable(
    val base: String,
    val rates: Map<String, Double>,
    val updatedAtEpochSec: Long,
    val nextUpdateAtEpochSec: Long,
    val fetchedAtEpochMs: Long,
    val previousRates: Map<String, Double> = emptyMap(),
) {
    val currencyCodes: Set<String> get() = rates.keys

    /** Units of [to] for one unit of [from], or null if either currency is unknown. */
    fun rate(
        from: String,
        to: String,
    ): Double? {
        if (from == to) return 1.0
        val fromRate = rates[from]?.takeIf { it > 0.0 } ?: return null
        val toRate = rates[to] ?: return null
        return toRate / fromRate
    }

    fun convert(
        from: String,
        to: String,
        amount: Double,
    ): Double? = rate(from, to)?.let { it * amount }

    /** Percent change of the [from]->[to] rate since the previous update, or null if unknown. */
    fun changePercent(
        from: String,
        to: String,
    ): Double? {
        val now = rate(from, to) ?: return null
        if (from == to) return 0.0
        val prevFrom = (previousRates[from] ?: if (from == base) 1.0 else null)?.takeIf { it > 0.0 } ?: return null
        val prevTo = (previousRates[to] ?: if (to == base) 1.0 else null) ?: return null
        val before = prevTo / prevFrom
        if (before <= 0.0) return null
        return (now - before) / before * 100.0
    }

    /** True when the provider has published newer rates than the ones stored here. */
    fun isStale(nowEpochMs: Long): Boolean = nowEpochMs / 1000 >= nextUpdateAtEpochSec
}
