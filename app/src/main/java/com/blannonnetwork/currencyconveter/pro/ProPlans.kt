package com.blannonnetwork.currencyconveter.pro

/** Product ids. They must match the products created in Play Console. */
object ProProducts {
    /** Subscription with base plans [MONTHLY] and [YEARLY]. */
    const val SUBSCRIPTION = "monitorate_pro"
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"

    /** One-time purchase that unlocks Pro for good. */
    const val LIFETIME = "monitorate_pro_lifetime"

    val ALL = setOf(SUBSCRIPTION, LIFETIME)
}

/**
 * Whether the app offers Pro for sale. While false, every way into the paywall is hidden,
 * but anyone who already bought Pro keeps it. Off in 1.2.1; on since the Money log in 1.3.
 */
object ProSales {
    const val OPEN = true
}

/** What a free user and a Pro user may do. */
object ProLimits {
    const val FREE_ALERTS = 3
    const val PRO_ALERTS = 25

    fun maxAlerts(isPro: Boolean) = if (isPro) PRO_ALERTS else FREE_ALERTS
}

enum class PlanKind { YEARLY, MONTHLY, LIFETIME }

/** One price phase of a subscription offer, as Play reports it. */
data class PricePhase(
    val priceMicros: Long,
    val formattedPrice: String,
    /** ISO 8601 period such as P1M, P1Y or P7D. */
    val billingPeriod: String,
)

/** A subscription offer: a base plan, or a promotion (such as a free trial) on top of one. */
data class SubscriptionOffer(
    val basePlanId: String,
    val offerId: String?,
    val offerToken: String,
    val phases: List<PricePhase>,
)

/** A plan shown on the paywall. */
data class PlanOption(
    val kind: PlanKind,
    /** Price after any trial, e.g. "$14.99". */
    val price: String,
    /** Free trial length in days, or 0. */
    val trialDays: Int,
    /** Null for the one-time (lifetime) product. */
    val offerToken: String?,
)

object PlanPicker {
    /**
     * Picks one offer per base plan. A free-trial offer wins when Play offers one (Play only
     * returns offers the user is eligible for); otherwise the plain base plan is used.
     */
    fun subscriptionPlans(offers: List<SubscriptionOffer>): List<PlanOption> =
        listOf(PlanKind.YEARLY to ProProducts.YEARLY, PlanKind.MONTHLY to ProProducts.MONTHLY).mapNotNull { (kind, basePlan) ->
            val forPlan = offers.filter { it.basePlanId == basePlan && it.phases.isNotEmpty() }
            val chosen = forPlan.firstOrNull { offer -> trialDays(offer) > 0 } ?: forPlan.firstOrNull { it.offerId == null }
            chosen?.let { PlanOption(kind, it.phases.last().formattedPrice, trialDays(it), it.offerToken) }
        }

    fun trialDays(offer: SubscriptionOffer): Int =
        offer.phases
            .firstOrNull()
            ?.takeIf { offer.phases.size > 1 && it.priceMicros == 0L }
            ?.let { periodDays(it.billingPeriod) } ?: 0

    /** Days in an ISO 8601 period like P7D, P1W, P1M or P1Y (months as 30 days, years as 365). */
    fun periodDays(period: String): Int {
        val match = Regex("""P(?:(\d+)Y)?(?:(\d+)M)?(?:(\d+)W)?(?:(\d+)D)?""").matchEntire(period) ?: return 0
        val parts = match.groupValues.drop(1).map { it.toIntOrNull() ?: 0 }
        return parts[0] * DAYS_PER_YEAR + parts[1] * DAYS_PER_MONTH + parts[2] * DAYS_PER_WEEK + parts[3]
    }

    /** True when any owned, paid-for product unlocks Pro. */
    fun ownsPro(ownedProductIds: Collection<String>) = ownedProductIds.any { it in ProProducts.ALL }

    private const val DAYS_PER_YEAR = 365
    private const val DAYS_PER_MONTH = 30
    private const val DAYS_PER_WEEK = 7
}
