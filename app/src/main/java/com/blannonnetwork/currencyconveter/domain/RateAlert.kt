package com.blannonnetwork.currencyconveter.domain

import kotlinx.serialization.Serializable

/** "Tell me when 1 [from] is worth [above ? more : less] than [target] [to]." One-shot. */
@Serializable
data class RateAlert(
    val id: Long,
    val from: String,
    val to: String,
    val target: Double,
    val above: Boolean,
) {
    fun isTriggered(rate: Double): Boolean = if (above) rate >= target else rate <= target
}

object AlertChecker {
    /** Alerts whose condition holds in [table], paired with the current rate. */
    fun triggered(
        alerts: List<RateAlert>,
        table: RateTable,
    ): List<Pair<RateAlert, Double>> =
        alerts.mapNotNull { alert ->
            table.rate(alert.from, alert.to)?.takeIf { alert.isTriggered(it) }?.let { alert to it }
        }
}
