package com.blannonnetwork.monitorate.site.content

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Same model as the app's routes.json, so the site and the app rank money routes the same way. */
@Serializable
enum class Scenario { RECEIVE, SEND, TRAVEL }

@Serializable
data class Route(
    val id: String,
    val name: String,
    /** Names for one payout currency, when the last step differs there, such as M-Pesa for KES. */
    val names: Map<String, String> = emptyMap(),
    val scenario: Scenario,
    val fixedFeeUsd: Double = 0.0,
    val percentFee: Double = 0.0,
    val fxMarkupPercent: Double = 0.0,
    val lastMileFeeUsd: Double = 0.0,
    val note: String = "",
    val partnerUrl: String? = null,
    /** Supplier payments only: countries where businesses can open it. Null means widely available. */
    val availableIn: List<String>? = null,
) {
    /** What to call this route when the money lands in [to]. */
    fun nameFor(to: String): String = names[to] ?: name
}

@Serializable
data class RouteCatalog(val checked: String, val routes: List<Route>)

data class RouteResult(
    val route: Route,
    val received: Double,
    val lostPercent: Double,
    val name: String = route.name,
    /** The fixed fee in the sender's currency when it is most of the loss, else 0. */
    val fixedFee: Double = 0.0,
) {
    /** The fees eat the whole amount, so nothing arrives. */
    val feeOverAmount: Boolean get() = received <= 0.0
}

object RouteBook {
    val json = Json { ignoreUnknownKeys = true }

    val catalog: RouteCatalog by lazy {
        val text = requireNotNull(javaClass.getResource("/routes.json")) { "routes.json missing" }.readText()
        json.decodeFromString(RouteCatalog.serializer(), text)
    }

    /** What arrives in [to] for [amount] of [from] through each route of [scenario], best first. */
    fun compare(amount: Double, from: String, to: String, scenario: Scenario, rates: Rates): List<RouteResult> {
        val rate = rates.rate(from, to)
        val usdToFrom = rates.rate("USD", from)
        val usdToTo = rates.rate("USD", to)
        val ideal = amount * rate
        // Same currency on both sides: nothing is converted, so there is nothing to compare.
        if (ideal <= 0.0 || from == to) return emptyList()
        return catalog.routes
            .filter { it.scenario == scenario }
            .map { route ->
                val afterFees = (amount - route.fixedFeeUsd * usdToFrom) * (1 - route.percentFee / 100)
                val converted = afterFees * rate * (1 - route.fxMarkupPercent / 100)
                val received = (converted - route.lastMileFeeUsd * usdToTo).coerceAtLeast(0.0)
                val fixed = route.fixedFeeUsd * usdToFrom
                val fixedShown = if (fixed > 0 && fixed * rate > (ideal - received) / 2) fixed else 0.0
                RouteResult(route, received, (ideal - received) / ideal * 100, route.nameFor(to), fixedShown)
            }.sortedByDescending { it.received }
    }
}
