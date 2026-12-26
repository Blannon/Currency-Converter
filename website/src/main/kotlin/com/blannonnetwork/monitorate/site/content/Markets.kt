package com.blannonnetwork.monitorate.site.content

/**
 * A currency pair with its own page, such as /usd-to-kes/, and one page per common amount, such as
 * /usd-to-kes/100/. These answer searches like "100 usd to ksh" or "500 euros in rupees" directly.
 */
data class Market(val from: String, val to: String) {
    val slug get() = "${from.lowercase()}-to-${to.lowercase()}"
    val path get() = "$slug/"
    fun amountPath(amount: Long) = "$slug/$amount/"

    /** The written-up story for this pair, if it has one (who uses it and why). */
    val story: Pair? get() = Pairs.bySlug(slug)

    val reverse get() = Market(to, from)
}

object Markets {
    /** Where money is mostly sent from: earners, senders and travellers. */
    private val majors = listOf("USD", "EUR", "GBP", "CAD", "AUD")

    /** Gulf and Asian corridors with large remittance flows. */
    private val corridors = listOf(
        "AED" to "INR", "AED" to "PKR", "AED" to "PHP", "AED" to "BDT", "AED" to "NPR", "AED" to "LKR", "AED" to "KES",
        "AED" to "EGP", "SAR" to "INR", "SAR" to "PKR", "SAR" to "PHP", "SAR" to "BDT", "SAR" to "EGP", "SAR" to "KES",
        "SAR" to "NPR", "SAR" to "LKR", "QAR" to "INR", "QAR" to "KES", "QAR" to "PHP", "QAR" to "PKR", "QAR" to "NPR", "QAR" to "BDT",
        "KWD" to "INR", "KWD" to "PHP", "KWD" to "PKR", "KWD" to "EGP", "KWD" to "KES",
        "OMR" to "INR", "OMR" to "PKR", "OMR" to "BDT", "OMR" to "PHP", "OMR" to "KES",
        "BHD" to "INR", "BHD" to "PKR", "BHD" to "BDT", "BHD" to "PHP", "BHD" to "KES",
        "SGD" to "INR", "SGD" to "MYR", "NZD" to "INR",
        "CHF" to "EUR", "EUR" to "CHF", "SEK" to "EUR", "NOK" to "EUR", "DKK" to "EUR", "PLN" to "EUR",
        "EUR" to "PLN", "EUR" to "TRY", "GBP" to "TRY", "JPY" to "USD", "CNY" to "USD", "INR" to "USD",
        "KES" to "UGX", "KES" to "TZS", "UGX" to "KES", "TZS" to "KES", "KES" to "EUR", "KES" to "GBP",
        "ZAR" to "USD", "NGN" to "USD", "MXN" to "USD", "BRL" to "USD", "PHP" to "USD",
    )

    val all: List<Market> = buildList {
        Pairs.all.forEach { add(Market(it.from, it.to)) }
        majors.forEach { from ->
            Currencies.all.map { it.code }.filter { it != from }.forEach { to -> add(Market(from, to)) }
        }
        Currencies.all.map { it.code }.filter { it !in majors }.forEach { add(Market(it, "USD")) }
        corridors.forEach { (f, t) -> add(Market(f, t)) }
    }.distinct()

    private val bySlug = all.associateBy { it.slug }

    fun bySlug(slug: String): Market? = bySlug[slug]

    /**
     * Round amounts people actually search for, in the units that make sense for the currency:
     * 100 dollars, but 1,000 shillings. Based on the fixed sample rates so page addresses never move.
     */
    fun amounts(from: String): List<Long> {
        val perUsd = Currencies.sample.perUsd[from] ?: 1.0
        return when {
            perUsd >= 1000 -> listOf(10_000, 50_000, 100_000, 500_000, 1_000_000)
            perUsd >= 50 -> listOf(100, 500, 1000, 2000, 5000, 10_000, 50_000, 100_000)
            perUsd >= 5 -> listOf(10, 50, 100, 500, 1000, 5000, 10_000)
            else -> listOf(5, 10, 20, 50, 100, 200, 500, 1000, 5000, 10_000)
        }
    }

    /** Pairs worth linking from a pair page: the reverse, the same source to big targets, and others into the target. */
    fun related(m: Market): List<Market> {
        val picks = listOf(m.reverse) +
            all.filter { it.from == m.from && it.to != m.to }.take(8) +
            all.filter { it.to == m.to && it.from != m.from }.take(6)
        return picks.filter { it in bySlug.values }.distinct().take(14)
    }
}
