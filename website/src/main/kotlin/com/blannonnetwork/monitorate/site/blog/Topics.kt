package com.blannonnetwork.monitorate.site.blog

/** A tool page that suits one audience, linked from its topic page and from the posts in it. */
data class TopicTool(val label: String, val text: String, val path: String)

/**
 * Who a post is for. Every English post carries one or two topics in its front matter (`topics: [travel, markets]`),
 * and each topic has its own page, RSS feed and tools, so each audience finds its corner of the site and Google
 * gets one focused page per audience. [Section] says what kind of writing a post is; a topic says who it's for.
 */
enum class Topic(
    val id: String,
    val label: String,
    /** Page address. Scams and safety reuses the scams hub, so the site doesn't have two pages on the same thing. */
    val path: String,
    val title: String,
    val description: String,
    val h1: String,
    val h1em: String,
    val lead: String,
    val tools: List<TopicTool>,
) {
    TRAVEL(
        id = "travel",
        label = "Travellers",
        path = "travel-money/",
        title = "Travel money guides: cards, cash and ATMs abroad",
        description = "Card or cash, ATM or bureau, pay in local currency or your own? Plain guides for spending abroad " +
            "without the hidden exchange-rate markups.",
        h1 = "Spend abroad ",
        h1em = "without the hidden markup",
        lead = "Card machines, ATMs and exchange counters all take a slice when you pay in another currency. These " +
            "guides show where the slice hides, country by country, and how to keep it.",
        tools = listOf(
            TopicTool("Card or cash check", "See what a card, an ATM and a bureau really cost for your trip.", "#card-check"),
            TopicTool("Dollar to euro today", "Today's mid-market rate and common amounts.", "usd-to-eur/"),
            TopicTool("Pound to euro today", "Holiday money against the real rate.", "gbp-to-eur/"),
            TopicTool("Dollar to yen today", "For a trip to Japan.", "usd-to-jpy/"),
        ),
    ),
    SENDING(
        id = "sending-money",
        label = "Sending money home",
        path = "send-money-home/",
        title = "Sending money home: real transfer costs explained",
        description = "What your family really receives after fees and exchange-rate markups, from the US, UK, Europe " +
            "and the Gulf to Kenya, India, the Philippines, Mexico and more.",
        h1 = "Send more home, ",
        h1em = "lose less on the way",
        lead = "The transfer fee is only half the cost; the rest hides in the exchange rate. These guides are for " +
            "anyone supporting family across a border, with the real cost of each way to send.",
        tools = listOf(
            TopicTool("Compare transfer costs", "Enter an amount and see what lands after every fee.", "#true-cost"),
            TopicTool("Pound to shilling", "UK to Kenya, with each route compared.", "gbp-to-kes/"),
            TopicTool("Dirham to rupee", "UAE to India, the busiest corridor.", "aed-to-inr/"),
            TopicTool("Dollar to peso", "US to Mexico and the Philippines.", "usd-to-mxn/"),
        ),
    ),
    BUSINESS(
        id = "business",
        label = "Importers and small business",
        path = "business/",
        title = "Importers, freelancers and small business money guides",
        description = "Paying suppliers in China, India or Dubai, landing goods through customs, and getting paid in " +
            "dollars as a freelancer: what each route really costs.",
        h1 = "Pay suppliers and get paid, ",
        h1em = "for less",
        lead = "For importers, shop owners, freelancers and anyone who buys or sells across borders: how to pay " +
            "suppliers safely, what customs will add, and which payout route keeps the most of a client's dollars.",
        tools = listOf(
            TopicTool("Import cost calculator", "Duty, VAT and customs fees for your goods, plus the cheapest way to pay.", "import-cost-calculator/"),
            TopicTool("Import duty in Kenya", "Duty, IDF, RDL and VAT worked out.", "import-duty/kenya/"),
            TopicTool("Dollar to shilling payouts", "PayPal, Payoneer, Wise and banks compared.", "usd-to-kes/"),
            TopicTool("Dollar to naira payouts", "What reaches a Nigerian freelancer.", "usd-to-ngn/"),
        ),
    ),
    SCAMS(
        id = "scams",
        label = "Scams and safety",
        path = "scams/",
        title = "Money scams: how to spot them and where to report",
        description = "Fake forex and crypto brokers, mobile money tricks, romance scams and fake exchange bureaus: the " +
            "warning signs, and where to report a scam in your country.",
        h1 = "Spot a money scam ",
        h1em = "before it costs you",
        lead = "",
        tools = listOf(
            TopicTool("Where to report a scam", "Official services in your country.", "scams/#report"),
            TopicTool("Check a rate is fair", "Compare any quote with today's mid-market rate.", "currencies/"),
        ),
    ),
    MARKETS(
        id = "markets",
        label = "Markets and rates",
        path = "markets/",
        title = "Currency markets and rates, explained for your money",
        description = "Central bank decisions, the dollar's moves, gold and oil, explained in plain English with what " +
            "each change means for travellers, families and freelancers.",
        h1 = "Rates and markets, ",
        h1em = "in plain words",
        lead = "When the Fed, the ECB or the Bank of Japan moves, or the dollar has a big week, we explain what " +
            "changes for the money you earn, spend and send. Education, not advice.",
        tools = listOf(
            TopicTool("All currency rates", "About 300 pairs with today's rate.", "currencies/"),
            TopicTool("Money news", "Every explainer, newest first.", "news/"),
            TopicTool("Euro to dollar today", "The world's most traded pair.", "eur-to-usd/"),
        ),
    ),
    ;

    val feed: String get() = path + "feed.xml"

    /** Has its own topic page, rather than reusing an existing hub. */
    val ownPage: Boolean get() = this != SCAMS

    companion object {
        fun byPath(path: String): Topic? = entries.firstOrNull { it.path == path }

        /** `topics:` in front matter: a list, or a single value, of topic ids. */
        fun parse(value: Any?, file: String): List<Topic> {
            val items = when (value) {
                null -> emptyList()
                is List<*> -> value.map { it.toString() }
                else -> value.toString().split(",")
            }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            return items.map { id ->
                entries.firstOrNull { it.id == id }
                    ?: error("$file: unknown topic '$id' (use ${entries.joinToString { it.id }})")
            }.distinct()
        }
    }
}
