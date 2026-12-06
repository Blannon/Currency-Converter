package com.blannonnetwork.monitorate.site.content

/** Currency pair landing pages. Each one is a real, useful page, written for the people who search it. */
data class Pair(
    val from: String,
    val to: String,
    val scenario: Scenario,
    val amount: Double,
    val who: String,
    val intro: String,
) {
    val slug get() = "${from.lowercase()}-to-${to.lowercase()}"
    val path get() = "$slug/"
}

object Pairs {
    val all = listOf(
        Pair(
            "USD", "KES", Scenario.RECEIVE, 500.0, "Freelancers and remote workers in Kenya",
            "Clients pay in dollars, rent is paid in shillings. Between the two sit PayPal, Payoneer, Wise and your " +
                "bank, and each one keeps a different slice. See which route leaves the most in your M-Pesa or bank account.",
        ),
        Pair(
            "GBP", "KES", Scenario.SEND, 300.0, "Kenyans in the UK sending money home",
            "Sending pounds home to family? The fee you see is only half the cost: the rest hides in the exchange " +
                "rate. Compare what actually lands in shillings before you send.",
        ),
        Pair(
            "EUR", "KES", Scenario.SEND, 300.0, "Kenyans in Europe sending money home",
            "From Germany, Italy, France or anywhere in the euro area, see what your euros become in shillings after " +
                "fees and the exchange-rate markup.",
        ),
        Pair(
            "AED", "KES", Scenario.SEND, 1000.0, "Kenyans working in the Gulf",
            "Working in Dubai or Abu Dhabi and supporting family at home? Know the real dirham to shilling rate and " +
                "spot an expensive transfer before you pay for it.",
        ),
        Pair(
            "SAR", "KES", Scenario.SEND, 1000.0, "Kenyans working in Saudi Arabia",
            "Check the mid-market riyal to shilling rate and compare what each way of sending money really delivers.",
        ),
        Pair(
            "USD", "EUR", Scenario.TRAVEL, 1000.0, "Americans travelling in Europe",
            "Card, ATM or exchange counter? The difference on a week of spending can buy a dinner. See the real cost " +
                "of each, and why you should always pay in euros.",
        ),
        Pair(
            "GBP", "EUR", Scenario.TRAVEL, 800.0, "UK travellers heading to Europe",
            "Holiday money without the airport surprise: compare cards, cash machines and bureaus against the " +
                "real pound to euro rate.",
        ),
        Pair(
            "USD", "GBP", Scenario.TRAVEL, 1000.0, "Visitors to the UK",
            "Spending dollars in London or Edinburgh? Compare paying by card, taking cash out and changing money " +
                "against the real rate.",
        ),
        Pair(
            "EUR", "USD", Scenario.TRAVEL, 1000.0, "Europeans visiting the US",
            "From euro to dollar without overpaying. See what each way of paying costs before you land.",
        ),
        Pair(
            "USD", "UGX", Scenario.RECEIVE, 500.0, "Freelancers in Uganda",
            "Turn client dollars into shillings with less lost on the way. Compare PayPal, Payoneer, Wise and bank wires.",
        ),
        Pair(
            "USD", "TZS", Scenario.RECEIVE, 500.0, "Freelancers in Tanzania",
            "See what a dollar payment becomes in Tanzanian shillings through each route, after every fee.",
        ),
        Pair(
            "USD", "NGN", Scenario.RECEIVE, 500.0, "Freelancers in Nigeria",
            "Dollar payments to naira, compared honestly: what each route keeps and what reaches you.",
        ),
    )

    fun bySlug(slug: String): Pair? = all.firstOrNull { it.slug == slug }
}
