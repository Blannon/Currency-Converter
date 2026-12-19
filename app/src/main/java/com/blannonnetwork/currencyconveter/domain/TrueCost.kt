package com.blannonnetwork.currencyconveter.domain

import kotlinx.serialization.Serializable

enum class Scenario { RECEIVE, SEND, TRAVEL }

/**
 * One way of moving money. Fees are estimates kept in routes.json so they can be updated
 * without an app release. Fixed fees are in USD and converted with the stored rates.
 */
@Serializable
data class Route(
    val id: String,
    val name: String,
    val scenario: Scenario,
    val fixedFeeUsd: Double = 0.0,
    val percentFee: Double = 0.0,
    val fxMarkupPercent: Double = 0.0,
    val lastMileFeeUsd: Double = 0.0,
    val note: String = "",
    val partnerUrl: String? = null,
    /** Names for one payout currency, when the last step differs there, such as M-Pesa for KES. Same as the website. */
    val names: Map<String, String> = emptyMap(),
) {
    /** What to call this route when the money lands in [to]. */
    fun nameFor(to: String): String = names[to] ?: name
}

@Serializable
data class RouteCatalog(
    val checked: String,
    val routes: List<Route>,
)

data class RouteResult(
    val route: Route,
    val received: Double,
    val lostPercent: Double,
)

object TrueCostCalculator {
    /** What arrives in [to] for [amount] of [from] through each of [routes], best first. */
    fun compare(
        amount: Double,
        from: String,
        to: String,
        table: RateTable,
        routes: List<Route>,
    ): List<RouteResult> {
        val rate = table.rate(from, to) ?: return emptyList()
        val usdToFrom = table.rate("USD", from) ?: return emptyList()
        val usdToTo = table.rate("USD", to) ?: return emptyList()
        val ideal = amount * rate
        if (ideal <= 0.0) return emptyList()
        return routes
            .map { route ->
                val afterFees = (amount - route.fixedFeeUsd * usdToFrom) * (1 - route.percentFee / 100)
                val converted = afterFees * rate * (1 - route.fxMarkupPercent / 100)
                val received = (converted - route.lastMileFeeUsd * usdToTo).coerceAtLeast(0.0)
                RouteResult(route.copy(name = route.nameFor(to)), received, (ideal - received) / ideal * 100)
            }
            .sortedByDescending { it.received }
    }
}

data class RateCheckResult(
    /** Fair amount at the mid-market rate. */
    val fair: Double,
    /** Extra paid (positive) compared with the fair amount. */
    val extra: Double,
    val markupPercent: Double,
)

object RateCheck {
    /**
     * Card machine: a price of [localAmount] in [local] is offered as [offeredHome] in [home].
     * Positive markup means paying in the home currency costs more.
     */
    fun cardMachine(
        localAmount: Double,
        offeredHome: Double,
        local: String,
        home: String,
        table: RateTable,
    ): RateCheckResult? {
        val fair = table.convert(local, home, localAmount)?.takeIf { it > 0 } ?: return null
        val extra = offeredHome - fair
        return RateCheckResult(fair, extra, extra / fair * 100)
    }

    /**
     * Exchange board: you hand over [home] and get [boardRate] units of [local] for each one.
     * Positive markup means you get less than the mid-market rate.
     */
    fun boardRate(
        boardRate: Double,
        home: String,
        local: String,
        table: RateTable,
    ): RateCheckResult? {
        val mid = table.rate(home, local)?.takeIf { it > 0 } ?: return null
        return RateCheckResult(mid, mid - boardRate, (mid - boardRate) / mid * 100)
    }
}
