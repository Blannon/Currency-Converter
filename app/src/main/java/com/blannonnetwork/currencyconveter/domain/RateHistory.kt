package com.blannonnetwork.currencyconveter.domain

import kotlinx.serialization.Serializable

/** One day of rates against [RateTable.base], kept for the trend bars on the widgets. */
@Serializable
data class DailyRates(
    val updatedAtEpochSec: Long,
    val base: String,
    val rates: Map<String, Double>,
)

object RateHistory {
    const val MAX_DAYS = 14

    /** Adds [table] if the provider published new rates, keeping the newest [MAX_DAYS] days. */
    fun append(
        history: List<DailyRates>,
        table: RateTable,
    ): List<DailyRates> {
        if (history.lastOrNull()?.updatedAtEpochSec == table.updatedAtEpochSec) return history
        return (history + DailyRates(table.updatedAtEpochSec, table.base, table.rates))
            .sortedBy { it.updatedAtEpochSec }
            .takeLast(MAX_DAYS)
    }

    /** Units of [to] per [from] for each stored day, oldest first; days missing either code are skipped. */
    fun trend(
        history: List<DailyRates>,
        from: String,
        to: String,
        days: Int,
    ): List<Double> =
        history.takeLast(days).mapNotNull { day ->
            val f = if (from == day.base) 1.0 else day.rates[from]
            val t = if (to == day.base) 1.0 else day.rates[to]
            if (f != null && t != null && f > 0) t / f else null
        }

    /** Bar heights between [min] and [max] for [points]; a flat line gives mid-height bars. */
    fun barHeights(
        points: List<Double>,
        min: Int,
        max: Int,
    ): List<Int> {
        val low = points.minOrNull() ?: return emptyList()
        val high = points.max()
        if (high - low < high * FLAT_THRESHOLD) return points.map { (min + max) / 2 }
        return points.map { min + ((it - low) / (high - low) * (max - min)).toInt() }
    }

    private const val FLAT_THRESHOLD = 1e-6
}
