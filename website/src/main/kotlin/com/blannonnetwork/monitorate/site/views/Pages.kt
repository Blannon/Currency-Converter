package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Author
import com.blannonnetwork.monitorate.site.blog.Post
import com.blannonnetwork.monitorate.site.blog.Section
import com.blannonnetwork.monitorate.site.blog.Topic
import com.blannonnetwork.monitorate.site.content.AmountPages
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Market
import com.blannonnetwork.monitorate.site.content.Markets
import com.blannonnetwork.monitorate.site.content.PartnerLink
import com.blannonnetwork.monitorate.site.content.Pairs
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Rates
import com.blannonnetwork.monitorate.site.content.Scenario
import com.blannonnetwork.monitorate.site.content.Safety
import com.blannonnetwork.monitorate.site.views.Widgets.cardCheck
import com.blannonnetwork.monitorate.site.views.Widgets.trueCost
import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.aside
import kotlinx.html.details
import kotlinx.html.div
import kotlinx.html.em
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.li
import kotlinx.html.main
import kotlinx.html.nav
import kotlinx.html.option
import kotlinx.html.output
import kotlinx.html.select
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.summary
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.br
import kotlinx.html.button
import kotlinx.html.ButtonType
import kotlinx.html.figcaption
import kotlinx.html.figure
import kotlinx.html.time
import kotlinx.html.ul
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.add
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.net.URLEncoder
import java.util.Locale

object Pro {
    // Keep in step with the prices set in Play Console. Play shows local prices; these are the US ones.
    const val MONTHLY = "$2.99"
    const val YEARLY = "$14.99"
    const val LIFETIME = "$29.99"
    const val TRIAL_DAYS = 7
    const val FREE_ALERTS = 3
    const val PRO_ALERTS = 25
}

data class Faq(val q: String, val a: String)

/** Currencies people mostly send money from, and those they mostly send it to: decides the default comparison. */
private val SENDERS = setOf("USD", "EUR", "GBP", "CAD", "AUD", "NZD", "CHF", "AED", "SAR", "QAR", "KWD", "OMR", "BHD", "SGD", "SEK", "NOK", "DKK", "JPY", "HKD")
private val RECEIVERS = setOf(
    "KES", "UGX", "TZS", "RWF", "ETB", "NGN", "GHS", "ZAR", "EGP", "MAD", "INR", "PKR", "BDT", "NPR", "LKR",
    "PHP", "IDR", "VND", "MXN", "BRL", "COP", "TRY", "XOF", "XAF",
)

/** Every page of the site. */
class Pages(
    private val site: SiteProperties,
    private val layout: Layout,
    private val rates: () -> Rates,
    private val links: () -> Map<String, PartnerLink> = { emptyMap() },
    private val authors: () -> List<Author> = { emptyList() },
) {

    private val faqs = listOf(
        Faq(
            "Is MonitoRate free?",
            "Yes. The converter, the true-cost calculator, the card machine and exchange board checks, the widget and " +
                "${Pro.FREE_ALERTS} rate alerts are free for everyone. The free version shows one small banner ad. " +
                "Pro removes it and raises alerts to ${Pro.PRO_ALERTS}.",
        ),
        Faq(
            "Does it work without internet?",
            "Yes. MonitoRate saves the latest rates on your phone, so converting, the widget and the checks keep " +
                "working on a plane, abroad without roaming, or anywhere the signal drops.",
        ),
        Faq(
            "Where do the exchange rates come from?",
            "Mid-market rates come from ExchangeRate-API and update daily. The mid-market rate is the real rate " +
                "between two currencies, before any bank, card or bureau adds its markup.",
        ),
        Faq(
            "How accurate are the fees in the true-cost calculator?",
            "They are estimates of each provider's published fees and typical exchange-rate markup, and we update " +
                "them without needing an app update. Fees change often, so check the final amount with the provider " +
                "before you send.",
        ),
        Faq(
            "Do providers pay to be ranked higher?",
            "No. Routes are always ranked by how much money arrives. Some links may be referral links that earn us a " +
                "small fee if you sign up, and they never change the order.",
        ),
        Faq(
            "Does MonitoRate send or hold my money?",
            "Never. MonitoRate only shows you the numbers. You send money with the provider you choose, in their app.",
        ),
        Faq(
            "Should I pay in my own currency when a card machine asks?",
            "Almost never. Paying in your home currency lets the shop's bank pick the exchange rate, which is usually " +
                "3 to 8% worse. Pay in the local currency. The card machine check shows you the difference in seconds.",
        ),
    )

    // ---------- Home ----------

    fun home(latest: List<Post> = emptyList()): String {
        val r = rates()
        val results = RouteBook.compare(500.0, "USD", "KES", Scenario.RECEIVE, r)
        // What the worst route loses against the mid-market rate, the same figure the calculator shows.
        val gap = 500.0 * r.rate("USD", "KES") - results.last().received
        val gapUsd = gap * r.rate("KES", "USD")
        val meta = PageMeta(
            path = "",
            title = "MonitoRate: currency converter that shows what you really get",
            description = "Free offline currency converter for Android. See what really arrives after fees and hidden " +
                "exchange-rate markups, check card machines and set rate alerts.",
            jsonLd = listOf(websiteLd(), appLd(), faqListLd(faqs), orgLd()),
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                hero(r)
                div("wrap") { with(Widgets) { savedBox("Welcome back") } }
                homeCalc(r)
                ticker()
                statement(r, gap, gapUsd)
                cardSection(r)
                features()
                audience()
                pro()
                if (latest.isNotEmpty()) blogTeaser(latest)
                faq()
                pairLinks()
                finalCta()
            }
        }
    }

    /** One slide of the home hero: the changing words, who it is for, and the card that matches them. */
    private class Slide(
        val words: String,
        val who: String,
        val cta: String,
        val href: String,
        val tone: String,
        val icon: String,
        val title: String,
        val meta: String,
        val body: FlowContent.() -> Unit,
    )

    /** Rows of routes with a leak bar: how much of the money each route loses, scaled to the worst one. */
    private fun FlowContent.leakRows(rows: List<com.blannonnetwork.monitorate.site.content.RouteResult>, to: String) {
        val worst = rows.maxOf { it.lostPercent }.coerceAtLeast(0.01)
        ul("rh-rows") {
            rows.forEachIndexed { n, x ->
                li(if (n == 0) "best" else null) {
                    span("rh-name") {
                        +x.name
                        if (n == 0) span("rh-tag") { +"Most arrives" }
                    }
                    strong { +money(x.received, to) }
                    span("rh-leak") {
                        attributes["aria-hidden"] = "true"
                        span { attributes["style"] = "width:${"%.1f".format(Locale.US, (x.lostPercent / worst * 100).coerceIn(4.0, 100.0))}%" }
                    }
                    span("rh-lost") { +"loses ${"%.1f".format(Locale.US, x.lostPercent)}%" }
                }
            }
        }
    }

    private fun slides(r: Rates): List<Slide> {
        val paid = RouteBook.compare(2000.0, "USD", "EUR", Scenario.RECEIVE, r)
        val home = RouteBook.compare(500.0, "EUR", "TRY", Scenario.SEND, r)
        val trip = RouteBook.compare(1000.0, "EUR", "JPY", Scenario.TRAVEL, r)
        val de = com.blannonnetwork.monitorate.site.content.ImportCosts.country("DE")
        val landed = com.blannonnetwork.monitorate.site.content.ImportCosts
            .landed(de, "CN", "electronics", 1200.0, 150.0, 0.0, "USD", r)
        val jpyEur = r.rate("JPY", "EUR")
        val dcc = trip.firstOrNull { it.route.id == "card_home_currency" }
        val local = trip.firstOrNull { it.route.id == "card_abroad" }
        return listOf(
            Slide(
                "get paid in dollars", "Freelancers", "Compare payout routes", "#true-cost", "light", Icons.laptop,
                "A US client pays you \$2,000", "What reaches your euro account",
            ) {
                p("rh-big") { +money(paid.first().received, "EUR") }
                p("rh-sub") { +"land through the route that keeps the most" }
                leakRows(paid, "EUR")
            },
            Slide(
                "send money home", "Families", "Compare transfer routes", "#true-cost", "peach", Icons.send,
                "€500 from Germany to Türkiye", "What your family receives in lira",
            ) {
                p("rh-big") { +money(home.first().received, "TRY") }
                p("rh-sub") { +"reach your family through the best route" }
                leakRows(home, "TRY")
                p("rh-foot") {
                    +"The best route keeps "
                    strong { +money((home.first().received - home.last().received) * r.rate("TRY", "EUR"), "EUR") }
                    +" more than a bank wire."
                }
            },
            Slide(
                "pay abroad", "Travellers", "Check the card machine", "#card-check", "dark", Icons.plane,
                "€1,000 spent in Japan", "Card, cash or the airport desk",
            ) {
                leakRows(trip.take(4), "JPY")
                if (dcc != null && local != null) p("rh-foot") {
                    +"Paying in euros at the card machine costs "
                    strong { +money((local.received - dcc.received) * jpyEur, "EUR") }
                    +" more. Always pick yen."
                }
            },
            Slide(
                "import from China", "Importers", "Work out your landed cost", site.href(de.path), "light", Icons.box,
                "Electronics from China into Germany", "\$1,200 of goods + \$150 shipping",
            ) {
                ul("rh-lines") {
                    landed.lines.forEach { l ->
                        li { span { +l.label }; strong { +money(l.amount, "EUR") } }
                    }
                }
                p("rh-total") { span { +"Landed cost" }; strong { +money(landed.total, "EUR") } }
                if (landed.recoverable > 0) p("rh-foot") { +"VAT-registered businesses can usually reclaim the import VAT." }
            },
        )
    }

    private fun FlowContent.hero(r: Rates) {
        val all = slides(r)
        section("rhero") {
            attributes["data-rhero"] = ""
            div("wrap") {
                div("rh-panel") {
                    div("rh-copy") {
                        p("rh-kicker") { raw(Icons.globe); +"For money that crosses borders" }
                        h1 {
                            +"Know what you really get when you "
                            span("rh-rot") {
                                attributes["aria-hidden"] = "true"
                                all.forEachIndexed { n, s -> span(if (n == 0) "on" else null) { +s.words } }
                            }
                            span("sr-only") { +"get paid in dollars, send money home, pay abroad or import from China." }
                        }
                        ul("rh-who") {
                            all.forEachIndexed { n, s ->
                                li {
                                    button(type = ButtonType.button, classes = if (n == 0) "on" else null) {
                                        attributes["data-rh"] = n.toString()
                                        attributes["aria-label"] = "Show the example for ${s.who.lowercase()}"
                                        +s.who
                                    }
                                }
                            }
                        }
                        p("rh-lead") {
                            +("Every transfer, card payment and exchange counter takes a cut, most of it hidden in the rate. " +
                                "MonitoRate shows you the real number before you pay.")
                        }
                        div("rh-cta") {
                            a(href = all[0].href, classes = "btn btn-ink rh-go") {
                                attributes["data-rh-go"] = ""
                                span { +all[0].cta }
                                raw(Icons.arrowRight)
                            }
                            a(href = site.playUrl, classes = "rh-app") { +"Get the free Android app" }
                        }
                    }
                    div("rh-stage") {
                        div("rh-ring") { attributes["aria-hidden"] = "true" }
                        div("rh-stack") {
                            all.forEachIndexed { n, s ->
                                article("rh-card rh-${s.tone}") {
                                    attributes["data-pos"] = n.toString()
                                    attributes["data-cta"] = s.cta
                                    attributes["data-href"] = s.href
                                    if (n != 0) attributes["aria-hidden"] = "true"
                                    div("rh-head") {
                                        span("rh-ic") { raw(s.icon) }
                                        span { strong { +s.title }; span("rh-meta") { +s.meta } }
                                    }
                                    s.body(this)
                                }
                            }
                        }
                        p("rh-live") {
                            span("dot") {}
                            +"Worked out with today's rates · ${RouteBook.catalog.checked} fees"
                        }
                    }
                    div("rh-dots") {
                        attributes["aria-hidden"] = "true"
                        all.forEachIndexed { n, _ -> span(if (n == 0) "on" else null) {} }
                    }
                }
            }
        }
    }

    private fun FlowContent.homeCalc(r: Rates) {
        section("sec calc-sec home-calc") {
            id = "true-cost"
            div("wrap calc-grid") {
                div("sec-head") {
                    p("eyebrow") { +"What you really get" }
                    h2 { +"Try it with your own amount." }
                    p("lead") {
                        +("Every route ranked by what actually arrives, after fees and the markup hidden in the rate. " +
                            "Ranked by money received, never by who pays us.")
                    }
                    ul("ticks") {
                        li { raw(Icons.check); +"No account" }
                        li { raw(Icons.check); +"No weekly plans" }
                        li { raw(Icons.check); +"Rates update daily" }
                    }
                    label("home-pick") {
                        span { +"Show amounts in" }
                        select {
                            name = "home"
                            attributes["data-home"] = ""
                            Currencies.all.forEach { c ->
                                option {
                                    value = c.code
                                    if (c.code == "KES") selected = true
                                    +"${c.code} · ${c.name}"
                                }
                            }
                        }
                    }
                }
                div("calc-wrap") {
                    trueCost(r, Scenario.RECEIVE, "USD", "KES", 500.0, personal = true, links = links())
                    p("fine") {
                        +("Fees are estimates checked ${RouteBook.catalog.checked}. ${rateLine(r)} Check with the " +
                            "provider before you send.")
                    }
                }
            }
        }
    }

    private fun FlowContent.phoneArt(r: Rates) {
        val rate = r.rate("USD", "KES")
        div("hero-art") {
            div("phone") {
                div("ph-screen") {
                    div("ph-top") {
                        raw(Icons.mark)
                        strong { +"MonitoRate" }
                    }
                    p("ph-status") { span("dot") {}; +"Rates saved · works offline" }
                    div("ph-card") {
                        label("ph-row") {
                            span("ph-cur") { span("chip chip-ink") { attributes["data-ph-sym-from"] = ""; +"$" }; span { attributes["data-ph-from"] = ""; +"USD" } }
                            input(InputType.text, classes = "ph-in") {
                                value = "500"
                                attributes["inputmode"] = "decimal"
                                attributes["aria-label"] = "Amount to convert"
                                attributes["data-hero-in"] = ""
                                attributes["data-rate"] = rate.toString()
                            }
                        }
                        div("ph-sep") { raw(Icons.swap) }
                        div("ph-row") {
                            span("ph-cur") { span("chip chip-deep") { attributes["data-ph-sym-to"] = ""; +"KSh" }; span { attributes["data-ph-to"] = ""; +"KES" } }
                            output("ph-out") {
                                attributes["data-hero-out"] = ""
                                +Currencies.format(500 * rate, "KES")
                            }
                        }
                        p("ph-rate") { attributes["data-ph-rate"] = ""; +"1 USD = ${Currencies.rate(rate)} KES" }
                    }
                    div("ph-dark") {
                        span("ph-eyebrow") { +"What you really get" }
                        strong { +"See the cheapest route home" }
                    }
                    div("ph-favs") {
                        attributes["data-ph-favs"] = ""
                        listOf("EUR", "GBP", "AED", "UGX").forEach { c ->
                            div("ph-fav") {
                                span { +c }
                                strong { +Currencies.format(500 * r.rate("USD", c), c) }
                            }
                        }
                    }
                }
            }
            div("float f1") { raw(Icons.plane); span { +"Airplane mode? Still works." } }
            div("float f2") { raw(Icons.bell); span { attributes["data-ph-alert"] = ""; +"1 USD hit 130 KES" } }
            div("float f3") { strong { +"−7.6%" }; span { +"hidden in one route" } }
        }
    }

    private fun FlowContent.ticker() {
        val codes = listOf("USD", "EUR", "GBP", "KES", "AED", "CAD", "AUD", "UGX", "TZS", "NGN", "ZAR", "INR", "SAR", "JPY")
        div("ticker") {
            attributes["aria-hidden"] = "true"
            div("ticker-track") {
                repeat(2) {
                    codes.forEach { c -> span { +c } ; span("tk-dot") { +"•" } }
                    span { +"${Currencies.all.size} currencies on this site, 160+ in the app" }
                    span("tk-dot") { +"•" }
                }
            }
        }
    }

    private fun FlowContent.statement(r: Rates, gap: Double, gapUsd: Double) {
        section("statement") {
            div("wrap statement-in") {
                p("big") {
                    attributes["data-stmt"] = ""
                    +"A client pays you $500. Depending on the route, up to "
                    span("hl") { +"KES ${"%,.0f".format(Locale.US, gap)}" }
                    +" (about $${"%.0f".format(Locale.US, gapUsd)}) never reaches you. "
                    span("soft") { +"Nobody shows you that number. We do." }
                }
                phoneArt(r)
            }
        }
    }

    private fun FlowContent.trueCostSection(
        r: Rates,
        sc: Scenario,
        from: String,
        to: String,
        amount: Double,
        h: String,
        personal: Boolean = false,
    ) {
        section("sec calc-sec") {
            id = "true-cost"
            div("wrap calc-grid") {
                div("sec-head") {
                    p("eyebrow") { +"The signature feature" }
                    h2 { +h }
                    p("lead") {
                        +("Pick what you're doing and the amount. MonitoRate ranks every way to move it by what " +
                            "actually arrives, after fixed fees, percentage fees and the markup hidden in the rate.")
                    }
                    ul("ticks") {
                        li { raw(Icons.check); +"PayPal, Payoneer, Wise, bank wires, WorldRemit" }
                        li { raw(Icons.check); +"Cards, ATMs, city and airport bureaus" }
                        li { raw(Icons.check); +"Ranked by money received, never by who pays us" }
                    }
                }
                div("calc-wrap") {
                    trueCost(r, sc, from, to, amount, personal = personal, links = links())
                    p("fine") {
                        +("Fees are estimates checked ${RouteBook.catalog.checked}. ${rateLine(r)} Check with the " +
                            "provider before you send.")
                    }
                }
            }
        }
    }

    private fun FlowContent.cardSection(r: Rates) {
        section("sec card-sec") {
            id = "card-check"
            div("wrap card-grid") {
                div("sec-head") {
                    p("eyebrow") { +"Card machine check" }
                    h2 { +"The card machine is asking you a trick question." }
                    p("lead") {
                        +("\"Pay in your own currency?\" sounds helpful. It usually costs 3 to 8% more. Type both prices " +
                            "and MonitoRate tells you which button to press before you tap.")
                    }
                }
                cardCheck(r)
            }
        }
    }

    private fun FlowContent.features() {
        section("sec") {
            id = "features"
            div("wrap") {
                div("sec-head center") {
                    p("eyebrow") { +"Everything else, done properly" }
                    h2 { +"Small app. No clutter. Works everywhere." }
                }
                div("bento") {
                    article("tile tile-xl tile-orange") {
                        raw(Icons.plane)
                        h3 { +"Offline first" }
                        p {
                            +("Rates are saved on your phone. Convert on the plane, at the border, or in a market with " +
                                "one bar of signal.")
                        }
                        div("offline-demo") {
                            attributes["aria-hidden"] = "true"
                            span("sig") { span {}; span {}; span {}; span {} }
                            span { +"No connection" }
                            strong { +"500 USD = still converting" }
                        }
                    }
                    tile(Icons.bell, "Rate alerts", "Pick a target like 1 USD above 130 KES. Your phone tells you when it happens. ${Pro.FREE_ALERTS} free alerts, ${Pro.PRO_ALERTS} with Pro.")
                    tile(Icons.widget, "Home-screen widget", "Today's rate for your pair, right on your home screen. Updates itself, works offline.")
                    tile(Icons.board, "Exchange board check", "Type the rate on the bureau's board. See how much it hides compared with the real rate.")
                    tile(Icons.star, "Favourites", "Your currencies, one tap away, converted together.")
                    tile(Icons.shield, "Private by design", "No account, no sign-up. Your alerts and favourites stay on your phone. ${websitePrivacy()}", wide = true)
                }
            }
        }
    }

    /** Must match what the site really loads: the analytics line only when an analytics id is set. */
    private fun websitePrivacy(): String {
        val tools = listOfNotNull(
            "Google Analytics".takeIf { site.analyticsId.isNotBlank() },
            "Microsoft Clarity".takeIf { site.clarityId.isNotBlank() },
        )
        return if (tools.isEmpty()) {
            "This website has no cookies or trackers either."
        } else {
            "This website has no ads and no ad tracking. It counts visits with ${tools.joinToString(" and ")}, " +
                "which set cookies for visitors outside the EEA, UK and Switzerland. The privacy policy explains what they collect."
        }
    }

    private fun FlowContent.tile(icon: String, title: String, text: String, wide: Boolean = false) {
        article(if (wide) "tile tile-wide" else "tile") {
            raw(icon)
            h3 { +title }
            p { +text }
        }
    }

    private fun FlowContent.audience() {
        section("sec aud-sec") {
            div("wrap") {
                div("sec-head") {
                    p("eyebrow") { +"Made for money that crosses borders" }
                    h2 { +"Whoever you are, wherever it's going." }
                }
                div("aud") {
                    aud(Icons.suitcase, "Travellers", "Card or cash? Bureau or ATM? Know before you pay, with or without data.", Topic.TRAVEL)
                    aud(Icons.globe, "Expats and diaspora", "Sending money home from the UK, Europe, the Gulf or North America, without the hidden markup.", Topic.SENDING)
                    aud(Icons.laptop, "Freelancers", "Getting paid in dollars? See whether PayPal, Payoneer, Wise or your bank leaves you the most.", Topic.BUSINESS)
                    aud(Icons.home, "Kenya and East Africa", "Shillings first: M-Pesa, PesaLink, KES, UGX, TZS and RWF built in.")
                }
            }
        }
    }

    private fun FlowContent.aud(icon: String, title: String, text: String, topic: Topic? = null) {
        article("aud-card") {
            div("aud-ic") { raw(icon) }
            h3 { +title }
            p { +text }
            if (topic != null) a(href = site.href(topic.path), classes = "aud-link") { +"Guides for you"; raw(Icons.arrowRight) }
        }
    }

    private fun FlowContent.pro() {
        section("sec pro-sec") {
            id = "pro"
            div("wrap") {
                div("sec-head center") {
                    p("eyebrow eyebrow-dark") { +"Honest Pro" }
                    h2 { +"Free does the job. Pro says thanks." }
                    p("lead") {
                        +("Every money-saving tool stays free. Pro removes the one ad and gives you more alerts. " +
                            "No weekly plans, no tricks, cancel in Google Play in two taps.")
                    }
                }
                div("plans") {
                    article("plan") {
                        h3 { +"Free" }
                        p("price") { strong { +"$0" } }
                        ul("ticks") {
                            li { raw(Icons.check); +"Offline converter: 160+ currencies in the app, ${Currencies.all.size} on this site" }
                            li { raw(Icons.check); +"True cost, card and board checks" }
                            li { raw(Icons.check); +"Widget and favourites" }
                            li { raw(Icons.check); +"${Pro.FREE_ALERTS} rate alerts" }
                            li { raw(Icons.check); +"One small banner ad, never over the keypad" }
                        }
                    }
                    article("plan plan-pro") {
                        span("badge") { +"${Pro.TRIAL_DAYS} days free" }
                        h3 { +"Pro" }
                        p("price") { strong { +Pro.YEARLY }; span { +" a year" } }
                        p("alt") { +"or ${Pro.MONTHLY} a month, or ${Pro.LIFETIME} once" }
                        ul("ticks") {
                            li { raw(Icons.check); +"Everything in Free" }
                            li { raw(Icons.check); +"No ads at all" }
                            li { raw(Icons.check); +"Up to ${Pro.PRO_ALERTS} rate alerts" }
                            li { raw(Icons.check); +"Keeps an independent app independent" }
                        }
                        playButton("Start free trial")
                    }
                }
                p("fine center") {
                    +("US prices shown; Google Play shows the price in your currency. Subscriptions renew until you " +
                        "cancel in Google Play.")
                }
            }
        }
    }

    private fun FlowContent.faq() {
        section("sec") {
            id = "faq"
            div("wrap faq-grid") {
                div("sec-head") {
                    p("eyebrow") { +"Questions" }
                    h2 { +"Straight answers." }
                }
                div("faq") {
                    faqs.forEach { f ->
                        details {
                            summary { +f.q }
                            p { +f.a }
                        }
                    }
                }
            }
        }
    }

    private fun FlowContent.pairLinks() {
        section("sec pairs-sec") {
            div("wrap") {
                h2("h3") { +"Popular conversions" }
                nav {
                    attributes["aria-label"] = "Popular conversions"
                    ul("pairs") {
                        Pairs.all.forEach { p ->
                            li {
                                a(href = site.href(p.path)) {
                                    strong { +"${p.from} → ${p.to}" }
                                    span { +p.who }
                                }
                            }
                        }
                    }
                    ul("chips") {
                        listOf("USD" to "KES", "USD" to "INR", "GBP" to "INR", "EUR" to "USD", "AED" to "INR", "USD" to "NGN", "USD" to "PHP", "GBP" to "KES")
                            .forEach { (f, t) ->
                                val m = Market(f, t)
                                li { a(href = site.href(m.amountPath(100))) { +"100 $f to $t" } }
                            }
                        li { a(href = site.href("currencies/")) { +"All ${Currencies.all.size} currencies" } }
                    }
                }
            }
        }
    }

    internal fun FlowContent.finalCta(lang: String = I18n.DEFAULT) {
        section("final") {
            div("wrap final-in") {
                h2 { +I18n.t(lang, "final.h2") }
                p { +I18n.t(lang, "final.p") }
                playButton(I18n.t(lang, "app.play"), dark = false)
            }
        }
    }

    private fun FlowContent.playButton(text: String = "Get it on Google Play", dark: Boolean = true) {
        a(href = site.playUrl, classes = if (dark) "btn btn-ink" else "btn btn-light") {
            raw(Icons.play)
            span { +text }
        }
    }

    private fun rateLine(r: Rates) = Layout.rateLine(r)

    // ---------- Blog ----------

    private fun FlowContent.blogTeaser(posts: List<Post>) {
        section("sec blog-sec") {
            div("wrap") {
                div("sec-head row-head") {
                    div {
                        p("eyebrow") { +"From the blog" }
                        h2 { +"Money across borders, explained." }
                    }
                    a(href = site.href("blog/"), classes = "btn btn-ghost") { +"All posts"; raw(Icons.arrowRight) }
                }
                postCards(posts)
            }
        }
    }

    private fun FlowContent.postCards(posts: List<Post>) {
        ul("posts") {
            posts.forEach { p ->
                li {
                    a(href = site.href(p.path), classes = "post-card") {
                        if (p.lang != I18n.DEFAULT) attributes["hreflang"] = p.lang
                        if (p.cover != null) {
                            img(src = p.cover, alt = p.coverAlt) {
                                attributes["loading"] = "lazy"
                                attributes["width"] = "800"
                                attributes["height"] = "450"
                            }
                        } else {
                            div("post-art") { attributes["aria-hidden"] = "true"; raw(Icons.mark) }
                        }
                        div("post-meta") {
                            sectionLabel(p)?.let { span("kicker") { +it }; +" · " }
                            +"${p.dateText} · ${I18n.t(p.lang, "post.min").format(p.minutes)}"
                        }
                        h3 { +p.title }
                        p { +p.description }
                    }
                }
            }
        }
    }

    /**
     * The blog index for one language. Every language's index lists the others (hreflang), and a translated
     * index also links to the English guides, so no reader is locked out of anything.
     */
    fun blogIndex(posts: List<Post>, lang: String = I18n.DEFAULT, english: List<Post> = emptyList()): String {
        fun t(key: String) = I18n.t(lang, key)
        val r = rates()
        val blogPath = I18n.prefix(lang) + "blog/"
        val meta = PageMeta(
            path = blogPath,
            title = t("blog.metatitle"),
            description = t("blog.metadesc"),
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), t("nav.blog") to site.url(blogPath)))),
            lang = lang,
            alternates = I18n.languages.keys.associateWith { site.url(I18n.prefix(it) + "blog/") },
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        p("pill") { span("dot") {}; +t("blog.pill") }
                        h1 {
                            +t("blog.h1a")
                            em { +t("blog.h1b") }
                            +"."
                        }
                        p("lead") { +t("blog.lead") }
                        languageLinks(I18n.languages.keys.associateWith { I18n.prefix(it) + "blog/" }, lang)
                        if (lang == I18n.DEFAULT) topicNav()
                    }
                }
                section("sec blog-sec") {
                    div("wrap") {
                        if (posts.isEmpty()) p("lead") { +t("blog.empty") } else postCards(posts)
                    }
                }
                if (english.isNotEmpty()) {
                    section("sec blog-sec") {
                        div("wrap") {
                            h2("h3") { +t("blog.english") }
                            postCards(english)
                        }
                    }
                }
                finalCta(lang)
            }
        }
    }

    /** "Read in: English · Español · …", linking each version of this page. */
    private fun FlowContent.languageLinks(paths: Map<String, String>, current: String) {
        if (paths.size < 2) return
        nav("langs") {
            attributes["aria-label"] = I18n.t(current, "post.readin")
            span("muted") { +I18n.t(current, "post.readin") }
            paths.forEach { (lang, path) ->
                if (lang == current) {
                    span("lang-on") { attributes["lang"] = lang; attributes["aria-current"] = "page"; +I18n.languages.getValue(lang) }
                } else {
                    a(href = site.href(path)) {
                        attributes["lang"] = lang
                        attributes["hreflang"] = lang
                        +I18n.languages.getValue(lang)
                    }
                }
            }
        }
    }

    /**
     * One post. [versions] holds every language version of it (this one included), for hreflang and the switcher.
     * [ads] is off for Studio's preview, so writing a post never counts as an ad view.
     */
    fun blogPost(
        post: Post,
        more: List<Post>,
        versions: Map<String, Post> = mapOf(post.lang to post),
        ads: Boolean = site.adsOn,
    ): String {
        val lang = post.lang
        fun t(key: String) = I18n.t(lang, key)
        val r = rates()
        val blogPath = I18n.prefix(lang) + "blog/"
        // News and scam posts sit under their own hub in the breadcrumb trail, so Google shows the section.
        val (parentName, parentPath) = when {
            post.section.hub != null && lang == I18n.DEFAULT -> sectionName(post.section) to post.section.hub
            else -> t("nav.blog") to blogPath
        }
        val author = authorOf(post)
        val meta = PageMeta(
            path = post.path,
            title = fit("${post.title} | MonitoRate", post.title),
            description = post.description,
            image = post.cover?.let { if (it.startsWith("http")) it else site.origin + it },
            imageAlt = post.coverAlt.ifBlank { null },
            type = "article",
            jsonLd = listOf(
                articleLd(post),
                crumbsLd(listOf("MonitoRate" to site.url(), parentName to site.url(parentPath), post.title to site.url(post.path))),
            ),
            lang = lang,
            alternates = versions.mapValues { (_, v) -> site.url(v.path) },
            ads = ads,
        )
        return layout.page(meta, r, links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose post") {
                    // site.js reports how far readers get (25/50/75/100%) and a "read" when they reach the end.
                    attributes["data-post"] = post.slug
                    nav("crumbs") {
                        attributes["aria-label"] = t("crumbs")
                        a(href = site.href()) { +"MonitoRate" }
                        span { +" / " }
                        a(href = site.href(parentPath)) { +parentName }
                    }
                    h1 { +post.title }
                    p("post-meta") {
                        time { attributes["datetime"] = post.date.toString(); +post.dateText }
                        post.updated?.let { u ->
                            +" · ${t("post.updated")} "
                            time { attributes["datetime"] = u.toString(); +post.updatedText.orEmpty() }
                        }
                        +" · ${t("post.min").format(post.minutes)} · ${t("post.by")} "
                        val profile = author?.path ?: "about/".takeIf { post.author == "MonitoRate" }
                        if (profile != null) a(href = site.href(profile)) { attributes["rel"] = "author"; +post.author } else +post.author
                    }
                    languageLinks(versions.mapValues { (_, v) -> v.path }, lang)
                    if (lang == I18n.DEFAULT) topicNav(post.topics, "Topics")
                    if (post.cover != null) {
                        figure("post-figure") {
                            img(src = post.cover, alt = post.coverAlt, classes = "post-cover") {
                                attributes["width"] = "1200"
                                attributes["height"] = "675"
                                // The cover is the largest thing above the fold, so load it first.
                                attributes["fetchpriority"] = "high"
                            }
                            post.coverCredit?.let { who ->
                                figcaption("muted small") {
                                    +"${t("post.photo")} "
                                    val url = post.coverCreditUrl
                                    if (url != null) a(href = url) { +who } else +who
                                    val on = " ${t("post.on")} "
                                    when {
                                        url?.contains("unsplash.com") == true -> +"${on}Unsplash"
                                        url?.contains("pexels.com") == true -> +"${on}Pexels"
                                        url?.contains("pixabay.com") == true -> +"${on}Pixabay"
                                    }
                                }
                            }
                        }
                    }
                    val halves = if (ads) Ads.splitAtMiddle(post.html) else null
                    div("post-body") {
                        if (halves == null) {
                            raw(post.html)
                        } else {
                            raw(halves.first)
                            with(Ads) { adSpace(site, site.adsenseMidSlot, lang) }
                            raw(halves.second)
                        }
                    }
                    sectionNote(post)
                    post.example?.let { ex ->
                        section("post-try") {
                            attributes["aria-label"] = t("try.aria")
                            h2 { +t("try.h2") }
                            p("muted") {
                                attributes["data-localize-note"] = ""
                                +t("try.note")
                            }
                            trueCost(r, ex.scenario, ex.from, ex.to, ex.amount, idPrefix = "post", links = links(), localize = true, lang = lang)
                        }
                    }
                    if (lang == I18n.DEFAULT) postTools(post)
                    shareBar(post)
                    div("post-cta") {
                        p { strong { +t("cta.strong") }; +t("cta.rest") }
                        playButton(t("app.play"))
                    }
                    if (ads) with(Ads) { adSpace(site, site.adsenseEndSlot, lang) }
                }
                if (more.isNotEmpty()) {
                    section("sec blog-sec") {
                        attributes["data-related"] = "true"
                        div("wrap") {
                            val topic = post.topics.firstOrNull()?.takeIf { lang == I18n.DEFAULT && topicOf(more.first(), it) }
                            h2("h3") { +(topic?.let { "More for ${it.label.lowercase()}" } ?: t("post.more")) }
                            postCards(more)
                            if (topic != null) {
                                p {
                                    a(href = site.href(topic.path), classes = "btn btn-ghost") {
                                        +"All ${topic.label.lowercase()} guides"; raw(Icons.arrowRight)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Share links that work without JavaScript. Each shared URL carries UTM tags, so visits from a shared link
     * show up in Google Analytics under the network it was shared on (the canonical link keeps search clean).
     * site.js adds "Copy link" and the phone's own share sheet, and reports every share as a GA4 "share" event.
     */
    private fun FlowContent.shareBar(post: Post) {
        fun t(key: String) = I18n.t(post.lang, key)
        fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8).replace("+", "%20")
        fun tagged(network: String) = site.url(post.path) + "?utm_source=$network&utm_medium=social&utm_campaign=share"
        // Regional networks (the last field) are shown only to visitors from those countries; site.js also puts
        // each country's favourite apps first. Apps with no web share link, such as WeChat and KakaoTalk, are
        // reached through the phone's own share sheet ("Share…").
        val networks = listOf(
            ShareLink("whatsapp", "WhatsApp", "https://wa.me/?text=" + enc(post.title + " " + tagged("whatsapp"))),
            ShareLink("facebook", "Facebook", "https://www.facebook.com/sharer/sharer.php?u=" + enc(tagged("facebook"))),
            ShareLink("x", "X", "https://x.com/intent/post?text=" + enc(post.title) + "&url=" + enc(tagged("x"))),
            ShareLink("linkedin", "LinkedIn", "https://www.linkedin.com/sharing/share-offsite/?url=" + enc(tagged("linkedin"))),
            ShareLink("telegram", "Telegram", "https://t.me/share/url?url=" + enc(tagged("telegram")) + "&text=" + enc(post.title)),
            ShareLink("line", "LINE", "https://social-plugins.line.me/lineit/share?url=" + enc(tagged("line")), "JP,TH,TW"),
            ShareLink("vk", "VK", "https://vk.com/share.php?url=" + enc(tagged("vk")) + "&title=" + enc(post.title), "RU,BY,KZ,KG,UZ,AM"),
            ShareLink("email", t("share.email"), "mailto:?subject=" + enc(post.title) + "&body=" + enc(tagged("email"))),
        )
        div("share") {
            attributes["data-share"] = post.slug
            attributes["data-share-title"] = post.title
            attributes["data-share-url"] = site.url(post.path)
            p("share-label") { +t("share.label") }
            div("share-row") {
                button(classes = "share-btn share-native") {
                    type = ButtonType.button
                    attributes["hidden"] = ""
                    attributes["data-method"] = "native"
                    +t("share.native")
                }
                networks.forEach { n ->
                    a(href = n.href, classes = "share-btn share-${n.id}") {
                        if (n.id != "email") target = "_blank"
                        rel = "noopener nofollow"
                        attributes["data-method"] = n.id
                        n.regions?.let { attributes["data-regions"] = it }
                        attributes["aria-label"] = t("share.on").format(n.label)
                        +n.label
                    }
                }
                button(classes = "share-btn share-copy") {
                    type = ButtonType.button
                    attributes["hidden"] = ""
                    attributes["data-method"] = "copy_link"
                    +t("share.copy")
                }
            }
        }
    }

    private data class ShareLink(val id: String, val label: String, val href: String, val regions: String? = null)

    private fun articleLd(p: Post) = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            // NewsArticle tells Google News and Discover this is timely reporting; guides stay BlogPosting.
            put("@type", if (p.section == Section.NEWS) "NewsArticle" else "BlogPosting")
            put("headline", p.title)
            put("description", p.description)
            put("datePublished", p.published)
            put("dateModified", if (p.updated != null && p.updated.isAfter(p.date)) p.updated.toString() else p.published)
            if (p.section != Section.GUIDES) put("articleSection", sectionName(p.section))
            put("isAccessibleForFree", JsonPrimitive(true))
            put("url", site.url(p.path))
            put("mainEntityOfPage", site.url(p.path))
            put("inLanguage", p.lang)
            put("wordCount", JsonPrimitive(p.minutes * 220))
            p.cover?.let {
                putJsonArray("image") {
                    add(buildJsonObject {
                        put("@type", "ImageObject")
                        put("url", if (it.startsWith("http")) it else site.origin + it)
                        put("width", JsonPrimitive(1200))
                        put("height", JsonPrimitive(675))
                    })
                }
            }
            putJsonArray("author") {
                // Google reads the author type and follows the url to learn who wrote it. A writer with a profile
                // links to it; the default byline is the site itself and links to the about page.
                val a = authorOf(p)
                add(buildJsonObject {
                    when {
                        a != null -> {
                            put("@type", a.type)
                            put("name", a.name)
                            put("url", site.url(a.path))
                        }
                        p.author == "MonitoRate" -> {
                            put("@type", "Organization")
                            put("name", "MonitoRate")
                            put("url", site.url("about/"))
                        }
                        else -> {
                            put("@type", "Person")
                            put("name", p.author)
                        }
                    }
                })
            }
            putJsonObject("publisher") {
                put("@type", "Organization")
                put("name", "MonitoRate")
                put("url", site.url())
                putJsonObject("logo") { put("@type", "ImageObject"); put("url", site.url("icon-512.png")) }
            }
        },
    )

    private fun authorOf(p: Post): Author? = authors().firstOrNull { it.name == p.author || it.id == p.author }

    private fun sectionName(section: Section) = when (section) {
        Section.NEWS -> "Money news"
        Section.SCAMS -> "Scam alerts"
        Section.GUIDES -> "Blog"
    }

    /** "Money news" or "Scam alert" over a post card, in the card's language. */
    private fun sectionLabel(p: Post): String? = when (p.section) {
        Section.NEWS -> I18n.t(p.lang, "nav.news")
        Section.SCAMS -> I18n.t(p.lang, "nav.scams")
        Section.GUIDES -> null
    }

    /** The disclaimer under every news post, and where to report under every scam post. */
    private fun FlowContent.sectionNote(post: Post) {
        fun t(key: String) = I18n.t(post.lang, key)
        when (post.section) {
            Section.NEWS -> aside("note") {
                p { +(t("note.news") + " "); a(href = site.href("disclaimer/")) { +t("note.more") } }
            }
            Section.SCAMS -> aside("note note-warn") {
                p { +(t("note.scams") + " "); a(href = site.href("scams/#report")) { +t("note.report") } }
            }
            Section.GUIDES -> Unit
        }
    }

    // ---------- Pair and amount pages ----------

    private fun scenarioFor(m: Market): Scenario = m.story?.scenario ?: when {
        m.from in SENDERS && m.to in RECEIVERS -> Scenario.SEND
        else -> Scenario.TRAVEL
    }

    private fun money(amount: Double, code: String) = "${Currencies.format(amount, code)} $code"

    private fun count(amount: Long) = "%,d".format(Locale.US, amount)

    /** Picks the first title that fits in a search result. */
    private fun fit(vararg titles: String) = titles.firstOrNull { it.length <= 62 } ?: titles.last()

    private fun clip(text: String) = if (text.length <= 160) text else text.take(157).substringBeforeLast(' ') + "…"

    fun market(m: Market): String {
        val r = rates()
        val rate = r.rate(m.from, m.to)
        val f = Currencies[m.from]
        val t = Currencies[m.to]
        val story = m.story
        val sc = scenarioFor(m)
        val sample = story?.amount ?: Markets.amounts(m.from).let { it[it.size / 2].toDouble() }
        val day = if (r.live) r.date else "today"
        val meta = PageMeta(
            path = m.path,
            title = fit(
                "${m.from} to ${m.to}: convert ${f.plural} to ${t.plural} | MonitoRate",
                "${m.from} to ${m.to}: convert ${f.plural} to ${t.plural}",
                "${m.from} to ${m.to} exchange rate today | MonitoRate",
            ),
            description = clip(
                "1 ${m.from} = ${Currencies.rate(rate)} ${m.to} ($day). Convert ${f.plural} to ${t.plural} at the " +
                    "real mid-market rate and see what you really get after fees.",
            ),
            jsonLd = listOf(
                crumbsLd(listOf("MonitoRate" to site.url(), "${m.from} to ${m.to}" to site.url(m.path))),
                faqListLd(marketFaqs(m, r)),
            ),
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        nav("crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = site.href()) { +"MonitoRate" }
                            span { +" / " }
                            a(href = site.href("currencies/")) { +"Currencies" }
                            span { +" / " }
                            span { +"${m.from} to ${m.to}" }
                        }
                        if (story != null) p("pill") { span("dot") {}; +story.who }
                        h1 {
                            +"${m.from} to ${m.to}: ${f.name} to ${t.name}"
                        }
                        p("lead") {
                            +(story?.intro ?: ("Today's real exchange rate from ${f.plural} to ${t.plural}, what common " +
                                "amounts are worth, and what actually arrives once banks, cards and transfer services take their cut."))
                        }
                        rateCard(m, r, sample, sc)
                        // Shown by site.js: remembers today's rate in this browser and shows the change on the next visit.
                        div("follow") {
                            attributes["data-follow"] = m.slug
                            attributes["hidden"] = ""
                        }
                        quickConvert(m, rate)
                        amountChips(m, r)
                    }
                }
                trueCostSection(r, sc, m.from, m.to, sample, h = "What you really get for ${m.from} to ${m.to}")
                section("sec") {
                    div("wrap two") {
                        div {
                            h2("h3") { +"${m.from} to ${m.to} at the real rate" }
                            conversionTable(m, rate)
                        }
                        div {
                            h2("h3") { +"${m.to} to ${m.from} at the real rate" }
                            conversionTable(m.reverse, 1 / rate)
                        }
                    }
                    p("fine center") { +"${rateLine(r)} Banks, cards and bureaus add their own markup on top." }
                }
                faqBlock(marketFaqs(m, r))
                if (story != null) cardSection(r)
                relatedLinks(m)
                finalCta()
            }
        }
    }

    /** Whether search engines may list this amount page. */
    fun amountListed(m: Market, amount: Long) =
        !site.hideQuietAmountPages || m.amountPath(amount) in AmountPages.kept

    fun amount(m: Market, amount: Long): String {
        val r = rates()
        val rate = r.rate(m.from, m.to)
        val f = Currencies[m.from]
        val t = Currencies[m.to]
        val value = amount * rate
        val sc = scenarioFor(m)
        val day = if (r.live) r.date else "today"
        val n = count(amount)
        val routes = RouteBook.compare(amount.toDouble(), m.from, m.to, sc, r)
        val meta = PageMeta(
            path = m.amountPath(amount),
            indexable = amountListed(m, amount),
            title = fit(
                "$n ${m.from} to ${m.to}: $n ${f.plural} in ${t.plural}",
                "$n ${m.from} to ${m.to} today: ${f.plural} in ${t.plural}",
                "$n ${m.from} to ${m.to} today | MonitoRate",
            ),
            description = clip(
                "$n ${m.from} = ${money(value, m.to)} at the mid-market rate ($day). See what $n ${f.plural} " +
                    "really become in ${t.plural} after bank, card and transfer fees.",
            ),
            jsonLd = listOf(
                crumbsLd(
                    listOf(
                        "MonitoRate" to site.url(),
                        "${m.from} to ${m.to}" to site.url(m.path),
                        "$n ${m.from}" to site.url(m.amountPath(amount)),
                    ),
                ),
                faqListLd(amountFaqs(m, amount, r, routes)),
            ),
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        nav("crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = site.href()) { +"MonitoRate" }
                            span { +" / " }
                            a(href = site.href(m.path)) { +"${m.from} to ${m.to}" }
                            span { +" / " }
                            span { +"$n ${m.from}" }
                        }
                        h1 { +"$n ${m.from} to ${m.to}" }
                        div("answer") {
                            p("answer-big") {
                                +"$n ${f.plural} = "
                                strong { +"${Currencies.format(value, m.to)} ${t.plural}" }
                            }
                            p("answer-sub") {
                                +"Mid-market rate ${if (r.live) "on ${r.date}" else "today"}: 1 ${m.from} = ${Currencies.rate(rate)} ${m.to} · "
                                +"1 ${m.to} = ${Currencies.rate(1 / rate)} ${m.from}"
                            }
                        }
                        if (routes.isNotEmpty()) {
                            p("lead") {
                                +("That is the most anyone could get. Through the ways people usually ${verb(sc)}, " +
                                    "$n ${m.from} becomes between ${money(routes.last().received, m.to)} and " +
                                    "${money(routes.first().received, m.to)}. The difference is fees and the markup hidden in the rate.")
                            }
                        }
                        quickConvert(m, rate, amount.toDouble())
                        amountChips(m, r, current = amount)
                    }
                }
                trueCostSection(r, sc, m.from, m.to, amount.toDouble(), h = "Where your $n ${m.from} goes furthest")
                faqBlock(amountFaqs(m, amount, r, routes))
                relatedLinks(m)
                finalCta()
            }
        }
    }

    /** Every pair, grouped by the currency you start with: one crawlable hub for all of them. */
    fun currencies(): String {
        val r = rates()
        val meta = PageMeta(
            path = "currencies/",
            title = "Free currency converter for ${Currencies.all.size} currencies | MonitoRate",
            description = "Free currency converter with today's mid-market rates for ${Currencies.all.size} currencies, from euros " +
                "and dollars to rupees and pesos, plus what you really get after fees.",
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), "Currencies" to site.url("currencies/")))),
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        h1 { +"Free currency converter for ${Currencies.all.size} currencies" }
                        p("lead") {
                            +("Convert any amount at today's real rate and see what actually arrives after fees. Or pick a " +
                                "pair below for ready answers to common amounts.")
                        }
                    }
                }
                section("sec calc-sec") {
                    id = "converter"
                    div("wrap") {
                        trueCost(r, Scenario.TRAVEL, "EUR", "USD", 100.0, idPrefix = "cv", personal = true, links = links())
                    }
                }
                section("sec") {
                    div("wrap") {
                        Markets.all.groupBy { it.from }.toSortedMap(compareBy { Currencies.all.indexOf(Currencies[it]) })
                            .forEach { (from, list) ->
                                h2("h3") { +"From ${Currencies[from].plural}" }
                                ul("chips") {
                                    list.forEach { m -> li { a(href = site.href(m.path)) { +"${m.from} to ${m.to}" } } }
                                }
                            }
                    }
                }
                finalCta()
            }
        }
    }

    private fun verb(sc: Scenario) = when (sc) {
        Scenario.RECEIVE -> "get paid"
        Scenario.SEND -> "send money"
        Scenario.TRAVEL -> "pay abroad"
    }

    private fun FlowContent.rateCard(m: Market, r: Rates, sample: Double, sc: Scenario) {
        val rate = r.rate(m.from, m.to)
        val results = RouteBook.compare(sample, m.from, m.to, sc, r)
        div("rate-card") {
            div {
                span("rc-label") { +"Mid-market rate" }
                strong("rc-rate") { +"1 ${m.from} = ${Currencies.rate(rate)} ${m.to}" }
                span("rc-sub") { +"1 ${m.to} = ${Currencies.rate(1 / rate)} ${m.from} · ${if (r.live) r.date else "sample rate"}" }
            }
            if (results.size > 1) {
                div("rc-gap") {
                    span("rc-label") { +"On ${Currencies.format(sample, m.from).removeSuffix(".00")} ${m.from}, best vs worst route" }
                    strong { +"${m.to} ${Currencies.format(results.first().received - results.last().received, m.to)}" }
                }
            }
        }
    }

    /** A plain one-line converter for this pair. Rendered with real numbers; site.js makes it live. */
    private fun FlowContent.quickConvert(m: Market, rate: Double, amount: Double = 1.0) {
        form(classes = "quick") {
            attributes["data-quick"] = ""
            attributes["data-from"] = m.from
            attributes["data-to"] = m.to
            attributes["aria-label"] = "Convert ${m.from} to ${m.to}"
            label("field field-amount") {
                span("field-label") { +"Amount in ${m.from}" }
                input(InputType.text) {
                    name = "amount"
                    id = "q-amount"
                    value = Currencies.format(amount, m.from).removeSuffix(".00").removeSuffix(".000")
                    attributes["inputmode"] = "decimal"
                    attributes["autocomplete"] = "off"
                }
            }
            output("quick-out") {
                attributes["for"] = "q-amount"
                attributes["data-quick-out"] = ""
                +"= ${money(amount * rate, m.to)}"
            }
        }
    }

    private fun FlowContent.amountChips(m: Market, r: Rates, current: Long? = null) {
        nav("amounts") {
            attributes["aria-label"] = "Common amounts"
            ul("chips") {
                Markets.amounts(m.from).filter { it != current }.forEach { a ->
                    li { a(href = site.href(m.amountPath(a))) { +"${count(a)} ${m.from} to ${m.to}" } }
                }
            }
        }
    }

    private fun FlowContent.conversionTable(m: Market, rate: Double) {
        val linked = m in Markets.all
        val amounts = listOf(1L) + Markets.amounts(m.from)
        table("conv") {
            thead { tr { th { +m.from }; th { +m.to } } }
            tbody {
                amounts.forEach { a ->
                    tr {
                        td {
                            if (linked && a != 1L) a(href = site.href(m.amountPath(a))) { +Currencies.format(a.toDouble(), m.from) }
                            else +Currencies.format(a.toDouble(), m.from)
                        }
                        td { +Currencies.format(a * rate, m.to) }
                    }
                }
            }
        }
    }

    private fun FlowContent.relatedLinks(m: Market) {
        section("sec pairs-sec") {
            div("wrap") {
                h2("h3") { +"More conversions" }
                nav {
                    attributes["aria-label"] = "More conversions"
                    ul("chips") {
                        Markets.related(m).forEach { o -> li { a(href = site.href(o.path)) { +"${o.from} to ${o.to}" } } }
                        li { a(href = site.href("currencies/")) { +"All currencies" } }
                    }
                }
            }
        }
    }

    internal fun FlowContent.faqBlock(list: List<Faq>) {
        section("sec") {
            div("wrap faq-grid") {
                div("sec-head") {
                    p("eyebrow") { +"Questions" }
                    h2 { +"Quick answers." }
                }
                div("faq") {
                    list.forEach { f ->
                        details {
                            summary { +f.q }
                            p { +f.a }
                        }
                    }
                }
            }
        }
    }

    private fun marketFaqs(m: Market, r: Rates): List<Faq> {
        val rate = r.rate(m.from, m.to)
        val f = Currencies[m.from]
        val t = Currencies[m.to]
        val hundred = Markets.amounts(m.from).first { it >= 100 }
        return listOf(
            Faq(
                "How much is 1 ${m.from} in ${m.to} today?",
                "At the mid-market rate${if (r.live) " on ${r.date}" else ""}, 1 ${f.name} is ${money(rate, m.to)}, " +
                    "and 1 ${t.name} is ${money(1 / rate, m.from)}.",
            ),
            Faq(
                "How much is ${count(hundred)} ${m.from} in ${m.to}?",
                "${count(hundred)} ${f.plural} is ${money(hundred * rate, m.to)} at the mid-market rate. Banks, cards " +
                    "and transfer services usually give you less, because they add a markup to the rate.",
            ),
            Faq(
                "Why is the rate I'm offered different?",
                "This page shows the mid-market rate, the real rate between ${f.plural} and ${t.plural}. Most " +
                    "providers add 1 to 10% on top, sometimes hidden as \"no fee\". The comparison above shows " +
                    "what each way of paying really delivers.",
            ),
        )
    }

    private fun amountFaqs(m: Market, amount: Long, r: Rates, routes: List<com.blannonnetwork.monitorate.site.content.RouteResult>): List<Faq> {
        val rate = r.rate(m.from, m.to)
        val f = Currencies[m.from]
        val t = Currencies[m.to]
        val n = count(amount)
        return buildList {
            add(
                Faq(
                    "How much is $n ${m.from} in ${m.to}?",
                    "$n ${f.plural} is ${money(amount * rate, m.to)} at the mid-market rate" +
                        "${if (r.live) " on ${r.date}" else ""} (1 ${m.from} = ${Currencies.rate(rate)} ${m.to}).",
                ),
            )
            if (routes.isNotEmpty()) {
                add(
                    Faq(
                        "What is the cheapest way to convert $n ${m.from} to ${m.to}?",
                        "Of the ways we compare, ${routes.first().name} leaves the most: about " +
                            "${money(routes.first().received, m.to)}. " +
                            (
                                if (routes.last().feeOverAmount) {
                                    "With ${routes.last().name} the fee is more than the amount itself. "
                                } else {
                                    "${routes.last().name} leaves the least: about ${money(routes.last().received, m.to)}. "
                                }
                                ) +
                            "Fees are estimates, so confirm with the provider.",
                    ),
                )
            }
            add(
                Faq(
                    "How many ${f.plural} is ${Currencies.format(amount * rate, m.to)} ${m.to}?",
                    "${money(amount * rate, m.to)} is $n ${m.from} at today's mid-market rate, before any fees.",
                ),
            )
        }
    }

    // ---------- Money news and scam awareness ----------

    /** The money news hub: timely explainers on currency and market moves, newest first. */
    fun newsHub(posts: List<Post>): String {
        val meta = PageMeta(
            path = "news/",
            title = "Money news: what it means for your money | MonitoRate",
            description = "Plain-English explainers on currency, interest rate and market news, and what each story means for " +
                "travellers, expats, freelancers and families sending money home.",
            jsonLd = listOf(
                collectionLd("news/", "Money news", posts),
                crumbsLd(listOf("MonitoRate" to site.url(), "Money news" to site.url("news/"))),
            ),
        )
        return layout.page(meta, rates(), links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        nav("crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = site.href()) { +"MonitoRate" }
                            span { +" / Money news" }
                        }
                        p("pill") { span("dot") {}; +"Money news" }
                        h1 { +"What the news means for "; em { +"your money" }; +"." }
                        p("lead") {
                            +("When a central bank moves rates, a currency jumps or a famous investor makes headlines, we explain " +
                                "what changes for people who earn, spend, save or send money across borders. No hype, no tips.")
                        }
                        topicNav()
                    }
                }
                section("sec blog-sec") {
                    div("wrap") {
                        aside("note") {
                            p {
                                strong { +"Education, not advice. " }
                                +"We explain the news; we don't tell anyone what to buy or sell. "
                                a(href = site.href("disclaimer/")) { +"Read our disclaimer" }
                                +" and "
                                a(href = site.href("about/#standards")) { +"how we write the news" }
                                +"."
                            }
                        }
                        if (posts.isEmpty()) p("lead") { +"The first stories are on their way." } else postCards(posts)
                        p("muted small") {
                            +"Follow along: "
                            a(href = site.href("news/feed.xml")) { +"news RSS feed" }
                            +"."
                        }
                    }
                }
                finalCta()
            }
        }
    }

    /** The scam-awareness hub: red flags, the main scam types, and where to check and report, by country. */
    fun scamsHub(posts: List<Post>, all: List<Post> = posts): String {
        // Scam types link to their guide in any section: the deepfake one, for example, is a news story.
        val bySlug = all.associateBy { it.slug }
        val meta = PageMeta(
            path = "scams/",
            title = "Money scams: how to spot them and where to report",
            description = "Fake forex and crypto brokers, mobile money tricks, romance scams and fake exchange bureaus: the " +
                "warning signs, and where to report a scam in your country.",
            image = site.url("blog/images/scams-hub.webp"),
            imageAlt = "A yellow road sign with a large exclamation mark among trees",
            jsonLd = listOf(
                collectionLd("scams/", "Scam alerts", posts),
                crumbsLd(listOf("MonitoRate" to site.url(), "Scam alerts" to site.url("scams/"))),
            ),
        )
        return layout.page(meta, rates(), links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        nav("crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = site.href()) { +"MonitoRate" }
                            span { +" / Scam alerts" }
                        }
                        p("pill") { span("dot") {}; +"Scam awareness" }
                        h1 { +"Spot a money scam "; em { +"before it costs you" }; +"." }
                        p("lead") {
                            +("Scammers follow the money, and money that crosses borders is their favourite. Here's how the " +
                                "common tricks work, the signs they share, and where to check a company or report a scam wherever you live.")
                        }
                        topicNav(current = Topic.SCAMS)
                    }
                }
                section("sec") {
                    div("wrap two") {
                        div {
                            h2 { +"Seven red flags" }
                            p("muted") { +"Almost every money scam shows at least one of these. Two or more: walk away." }
                        }
                        ul("checklist") { Safety.redFlags.forEach { li { +it } } }
                    }
                }
                section("sec blog-sec") {
                    div("wrap") {
                        h2 { +"The scams we see most" }
                        ul("scam-grid") {
                            Safety.types.forEach { type ->
                                li {
                                    val post = type.post?.let(bySlug::get)
                                    h3 { +type.title }
                                    p { +type.text }
                                    if (post != null) {
                                        a(href = site.href(post.path)) { +"How it works and what to do"; raw(Icons.arrowRight) }
                                    }
                                }
                            }
                        }
                    }
                }
                section("sec") {
                    id = "report"
                    div("wrap") {
                        h2 { +"Check a company, report a scam" }
                        aside("note note-warn") {
                            p { strong { +"Lost money? Act in the first hour. " }; +Safety.FIRST_STEP }
                        }
                        p("muted") {
                            attributes["data-report-hint"] = ""
                            +"Official services only. Your country is shown first when we can tell where you are."
                        }
                        ul("report-grid") {
                            (Safety.countries + Safety.everywhere).forEach { c ->
                                li("report-card") {
                                    if (c.code.isNotEmpty()) attributes["data-country"] = c.code
                                    h3 { +c.name }
                                    p("rc-label") { +"Report" }
                                    channels(c.report)
                                    p("rc-label") { +"Check a licence" }
                                    channels(c.check)
                                }
                            }
                        }
                        p("muted small") {
                            +("Links and numbers checked December 2026. This page is general information, not legal advice. " +
                                "Spotted an outdated link? ")
                            a(href = site.href("about/#contact")) { +"Tell us" }
                            +"."
                        }
                    }
                }
                if (posts.isNotEmpty()) {
                    section("sec blog-sec") {
                        div("wrap") {
                            h2 { +"Scam alerts and guides" }
                            postCards(posts)
                        }
                    }
                }
                finalCta()
            }
        }
    }

    private fun FlowContent.channels(list: List<com.blannonnetwork.monitorate.site.content.Channel>) {
        ul("channels") {
            list.forEach { ch ->
                li {
                    if (ch.url != null) a(href = ch.url) { rel = "noopener"; +ch.name } else strong { +ch.name }
                    br()
                    span("muted") { +ch.note }
                }
            }
        }
    }

    // ---------- Audience topics ----------

    private fun topicOf(p: Post, topic: Topic) = topic in p.topics || (topic == Topic.SCAMS && p.section == Section.SCAMS)

    /** Links to the audience pages: every topic on hubs and the blog, or one post's own topics. */
    private fun FlowContent.topicNav(topics: List<Topic> = Topic.entries, label: String = "Browse by who you are", current: Topic? = null) {
        if (topics.isEmpty()) return
        nav("topics") {
            attributes["aria-label"] = label
            ul("chips") {
                topics.forEach { t ->
                    li {
                        if (t == current) span("chip-on") { attributes["aria-current"] = "page"; +t.label }
                        else a(href = site.href(t.path)) { +t.label }
                    }
                }
            }
        }
    }

    private fun FlowContent.toolCards(topic: Topic) {
        ul("scam-grid tool-grid") {
            topic.tools.forEach { tool ->
                li {
                    h3 { +tool.label }
                    p { +tool.text }
                    a(href = site.href(tool.path)) { attributes["aria-label"] = "Open ${tool.label}"; +"Open"; raw(Icons.arrowRight) }
                }
            }
        }
    }

    /** Under a post: the tools that fit its main audience, so a reader can act on what they just read. */
    private fun FlowContent.postTools(post: Post) {
        val topic = post.topics.firstOrNull() ?: return
        aside("note post-tools") {
            p {
                strong { +"Tools for ${topic.label.lowercase()}: " }
                topic.tools.forEachIndexed { i, tool ->
                    if (i > 0) +" · "
                    a(href = site.href(tool.path)) { +tool.label }
                }
            }
        }
    }

    /** One audience's page: its tools first, then every post for it, newest first, and its own feed. */
    fun topicPage(topic: Topic, posts: List<Post>): String {
        val meta = PageMeta(
            path = topic.path,
            title = topic.title,
            description = topic.description,
            jsonLd = listOf(
                collectionLd(topic.path, topic.label, posts),
                crumbsLd(listOf("MonitoRate" to site.url(), "Blog" to site.url("blog/"), topic.label to site.url(topic.path))),
            ),
        )
        return layout.page(meta, rates(), links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        nav("crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = site.href()) { +"MonitoRate" }
                            span { +" / " }
                            a(href = site.href("blog/")) { +"Blog" }
                            span { +" / ${topic.label}" }
                        }
                        p("pill") { span("dot") {}; +topic.label }
                        h1 { +topic.h1; em { +topic.h1em }; +"." }
                        p("lead") { +topic.lead }
                        topicNav(current = topic)
                    }
                }
                section("sec") {
                    div("wrap") {
                        h2 { +"Tools for ${topic.label.lowercase()}" }
                        toolCards(topic)
                    }
                }
                section("sec blog-sec") {
                    div("wrap") {
                        h2 { +"Guides and news" }
                        if (topic == Topic.MARKETS) {
                            aside("note") {
                                p {
                                    strong { +"Education, not advice. " }
                                    +"We explain the news; we don't tell anyone what to buy or sell. "
                                    a(href = site.href("disclaimer/")) { +"Read our disclaimer" }
                                    +"."
                                }
                            }
                        }
                        if (posts.isEmpty()) p("lead") { +"The first guides are on their way." } else postCards(posts)
                        p("muted small") {
                            +"Follow along: "
                            a(href = site.href(topic.feed)) { +"${topic.label} RSS feed" }
                            +"."
                        }
                    }
                }
                finalCta()
            }
        }
    }

    private fun collectionLd(path: String, name: String, posts: List<Post>) = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "CollectionPage")
            put("name", name)
            put("url", site.url(path))
            putJsonObject("isPartOf") { put("@type", "WebSite"); put("name", "MonitoRate"); put("url", site.url()) }
            putJsonObject("mainEntity") {
                put("@type", "ItemList")
                putJsonArray("itemListElement") {
                    posts.forEachIndexed { i, p ->
                        add(buildJsonObject {
                            put("@type", "ListItem")
                            put("position", JsonPrimitive(i + 1))
                            put("url", site.url(p.path))
                        })
                    }
                }
            }
        },
    )

    // ---------- About, disclaimer and authors ----------

    fun about(): String {
        val meta = PageMeta(
            path = "about/",
            title = "About MonitoRate: who we are and how we work",
            description = "Who makes MonitoRate, how the site and app make money, our editorial standards for money news and " +
                "scam alerts, how we correct mistakes, and how to contact us.",
            jsonLd = listOf(aboutLd(), crumbsLd(listOf("MonitoRate" to site.url(), "About us" to site.url("about/")))),
        )
        val team = authors()
        return layout.page(meta, rates(), links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose") {
                    h1 { +"About MonitoRate" }
                    p("lead") {
                        +("MonitoRate is an independent currency converter and money guide for people whose money crosses borders: " +
                            "travellers, expats, students, freelancers paid from abroad, importers and families sending money home.")
                    }
                    h2 { +"What we do" }
                    p {
                        +("Our free Android app and this website show today's mid-market exchange rate and, more importantly, what you " +
                            "really receive after fees and hidden exchange-rate markups. Our guides explain how to move money cheaply, our ")
                        a(href = site.href("news/")) { +"money news" }
                        +" explains what market moves mean for ordinary people, and our "
                        a(href = site.href("scams/")) { +"scam alerts" }
                        +" help people keep their money. MonitoRate is made by Blannon Network, an independent developer."
                    }
                    h2 { +"How we make money" }
                    p {
                        +("The app has one small banner ad and an optional Pro upgrade. Some \"Open\" buttons are referral links that may " +
                            "earn us a fee if you sign up; they are marked, and they never change the order of the results. Nobody pays to be " +
                            "ranked, reviewed or mentioned in an article. MonitoRate never holds or moves your money.")
                        if (site.donationsLive) {
                            +" Readers can also "
                            a(href = site.href("support/")) { +"support MonitoRate" }
                            +" through PayPal. Support never buys a place in our results or articles."
                        }
                    }
                    h2 { id = "standards"; +"Editorial standards" }
                    ul {
                        li { +"Facts come from primary sources where possible: central banks, regulators, police, courts and official statistics. We link to them." }
                        li { +"Every article shows when it was published and, when the facts change, when it was updated." }
                        li { +"News is labelled as news. We explain what happened and what it can mean for your money; we don't predict prices or tell anyone to buy or sell." }
                        li { +"Scam alerts name the trick, not innocent people, and point only to official places to report." }
                        li { +"Example numbers use the rates and fee estimates in our calculator, and we say when they are estimates." }
                        li { +"We use AI tools to help research and draft some articles. A person checks every article and its sources before it's published, and is responsible for it." }
                    }
                    h2 { id = "corrections"; +"Corrections" }
                    p {
                        +("If we get something wrong, we fix it quickly and openly: the article gets an \"Updated\" date and, for anything " +
                            "more than a typo, a note at the end saying what changed. Tell us about a mistake using the contact details below.")
                    }
                    if (team.isNotEmpty()) {
                        h2 { +"Who writes for us" }
                        ul {
                            team.forEach { a -> li { a(href = site.href(a.path)) { +a.name }; if (a.role.isNotEmpty()) +", ${a.role}" } }
                        }
                    }
                    h2 { id = "contact"; +"Contact" }
                    p {
                        if (site.contactEmail.isNotBlank()) {
                            +"Email "
                            a(href = "mailto:${site.contactEmail}") { +site.contactEmail }
                            +", or open an issue on "
                        } else {
                            +"Open an issue on "
                        }
                        a(href = "https://github.com/Blannon/Currency-Converter/issues") { +"GitHub" }
                        +". For help with the app, use the contact link on our "
                        a(href = site.playUrl) { +"Google Play page" }
                        +"."
                    }
                }
            }
        }
    }

    /**
     * "Support MonitoRate": a PayPal hosted Donate button. It is a plain form that posts to PayPal's own page, so the
     * site loads no PayPal script and never sees payment details. Not linked from the app: Google Play only lets apps
     * point to other ways to pay for tax-exempt donations.
     */
    fun support(): String {
        val meta = PageMeta(
            path = "support/",
            title = "Support MonitoRate | MonitoRate",
            description = "MonitoRate is free, with no sign-up. If it saved you money, you can support it through PayPal. " +
                "You pay on PayPal's own secure page.",
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), "Support MonitoRate" to site.url("support/")))),
            indexable = site.donationsLive,
        )
        return layout.page(meta, rates(), links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose support") {
                    h1 { +"Support MonitoRate" }
                    p("lead") {
                        +("MonitoRate is free, with no account and no sign-up. If it helped you keep more of your money, you can " +
                            "chip in to keep it free and independent.")
                    }
                    if (site.paypalSandbox) {
                        p("note") {
                            strong { +"Test mode. " }
                            +"This button uses PayPal's sandbox, so no real money moves. Sign in with a sandbox buyer account to test it."
                        }
                    }
                    form(action = site.paypalDonateAction, classes = "support-form") {
                        attributes["method"] = "post"
                        attributes["target"] = "_top"
                        if (site.paypalDonateButtonId.isNotBlank()) {
                            input(type = InputType.hidden, name = "hosted_button_id") { value = site.paypalDonateButtonId }
                        } else {
                            input(type = InputType.hidden, name = "business") { value = site.paypalMerchantId }
                            input(type = InputType.hidden, name = "no_recurring") { value = "0" }
                            input(type = InputType.hidden, name = "item_name") { value = "Support MonitoRate" }
                            input(type = InputType.hidden, name = "currency_code") { value = "USD" }
                        }
                        button(classes = "btn btn-deep") {
                            type = ButtonType.submit
                            +"Support with PayPal"
                        }
                    }
                    p("muted small") { +"You choose the amount on PayPal's page. You can pay with a PayPal account or, where PayPal offers it, a card." }
                    h2 { +"Good to know" }
                    ul {
                        li { +"You pay on PayPal's own secure page. Your card and bank details go to PayPal and never reach MonitoRate." }
                        li { +"PayPal tells us your name, email address and the amount, as it does for any payment. We don't add you to any mailing list." }
                        li { +"MonitoRate isn't a charity, so support isn't tax-deductible." }
                        li { +"Support is a thank-you, not a purchase. It doesn't unlock Pro or anything else, and it never changes our rankings or articles." }
                        li {
                            +"Questions or a mistake? "
                            a(href = site.href("about/#contact")) { +"Contact us" }
                            +"."
                        }
                    }
                    h2 { +"Free ways to help" }
                    ul {
                        li { +"Rate the app on "; a(href = site.playUrl) { +"Google Play" }; +"." }
                        li { +"Share a calculator result with someone who sends or spends money abroad." }
                        li { +"Tell us when a fee or rate looks wrong, so we can fix it for everyone." }
                    }
                }
            }
        }
    }

    fun disclaimer(): String {
        val meta = PageMeta(
            path = "disclaimer/",
            title = "Disclaimer: education, not financial advice | MonitoRate",
            description = "MonitoRate's articles, calculators and alerts are general information and education. They are not " +
                "financial, investment, tax or legal advice. Read what that means.",
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), "Disclaimer" to site.url("disclaimer/")))),
        )
        return layout.page(meta, rates(), links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose") {
                    h1 { +"Disclaimer" }
                    p("lead") { +"Everything on MonitoRate is general information to help you understand money. It is not advice for your situation." }
                    h2 { +"Not financial advice" }
                    p {
                        +("Our guides, money news, scam alerts, calculators and rate alerts are education. They are not financial, " +
                            "investment, tax, legal or accounting advice, and nothing here is a recommendation to buy, sell or hold any " +
                            "currency, stock, crypto-asset or other investment. MonitoRate is not a licensed financial adviser, broker or bank.")
                    }
                    p { +"Before a big money decision, speak to a qualified adviser who is licensed where you live and who knows your circumstances." }
                    h2 { +"Rates and fees" }
                    p {
                        +("Exchange rates are mid-market reference rates, updated daily, and can differ from the rate you're offered. Fees " +
                            "and markups in the true-cost calculator are estimates from providers' published prices and change often. " +
                            "Always check the final amount with the provider before you send money.")
                    }
                    h2 { +"News" }
                    p {
                        +("Money news articles are accurate when published, to the best of our knowledge, and are dated. Markets move " +
                            "quickly, so an article can become out of date. Past moves don't predict future ones.")
                    }
                    h2 { +"Scam information" }
                    p {
                        +("Scam alerts describe common tricks and point to official places to report them. They are not legal advice, " +
                            "and we can't investigate cases or recover money. If you've lost money, contact your bank or provider and " +
                            "the police straight away. Be wary of anyone who offers to \"recover\" lost money for a fee.")
                    }
                    h2 { +"Links and referrals" }
                    p {
                        +("We link to other websites for your convenience and don't control their content. Some links are referral " +
                            "links that may earn us a fee; they are marked and never change our rankings. See ")
                        a(href = site.href("about/")) { +"About us" }
                        +" for how we make money."
                    }
                }
            }
        }
    }

    /** A writer's profile: who they are, why they can be trusted, and what they've written. */
    fun author(a: Author, posts: List<Post>): String {
        val meta = PageMeta(
            path = a.path,
            title = fit("${a.name} | MonitoRate", a.name),
            description = clip(a.bio).let { if (it.length < 50) "${a.name} writes for MonitoRate. $it" else it },
            type = "profile",
            jsonLd = listOf(
                profileLd(a),
                crumbsLd(listOf("MonitoRate" to site.url(), "About us" to site.url("about/"), a.name to site.url(a.path))),
            ),
        )
        return layout.page(meta, rates(), links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose") {
                    nav("crumbs") {
                        attributes["aria-label"] = "Breadcrumb"
                        a(href = site.href()) { +"MonitoRate" }
                        span { +" / " }
                        a(href = site.href("about/")) { +"About us" }
                    }
                    h1 { +a.name }
                    if (a.role.isNotEmpty()) p("lead") { +a.role }
                    p { +a.bio }
                    if (a.sameAs.isNotEmpty()) {
                        p("muted") {
                            +"Elsewhere: "
                            a.sameAs.forEachIndexed { i, url ->
                                if (i > 0) +" · "
                                a(href = url) { rel = "me noopener"; +url.removePrefix("https://").removePrefix("www.").substringBefore('/') }
                            }
                        }
                    }
                }
                if (posts.isNotEmpty()) {
                    section("sec blog-sec") {
                        div("wrap") {
                            h2("h3") { +"Articles" }
                            postCards(posts)
                        }
                    }
                }
            }
        }
    }

    private fun profileLd(a: Author) = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "ProfilePage")
            put("url", site.url(a.path))
            putJsonObject("mainEntity") {
                put("@type", a.type)
                put("name", a.name)
                put("description", a.bio)
                if (a.role.isNotEmpty()) put(if (a.person) "jobTitle" else "slogan", a.role)
                a.image?.let { put("image", it) }
                put("url", site.url(a.path))
                if (a.sameAs.isNotEmpty()) putJsonArray("sameAs") { a.sameAs.forEach { add(it) } }
                if (a.person) putJsonObject("worksFor") { put("@type", "Organization"); put("name", "MonitoRate"); put("url", site.url()) }
            }
        },
    )

    /** The publisher, with the policies Google News looks for. */
    private fun aboutLd() = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "AboutPage")
            put("url", site.url("about/"))
            putJsonObject("mainEntity") {
                put("@type", "Organization")
                put("name", "MonitoRate")
                put("url", site.url())
                put("logo", site.url("icon-512.png"))
                put("publishingPrinciples", site.url("about/#standards"))
                put("correctionsPolicy", site.url("about/#corrections"))
                put("ethicsPolicy", site.url("about/#standards"))
                putJsonArray("sameAs") { add(site.playUrl) }
            }
        },
    )

    // ---------- Privacy and 404 ----------

    fun privacy(): String {
        val meta = PageMeta(
            path = "privacy.html",
            title = "Privacy policy | MonitoRate",
            description = "What data the MonitoRate app uses and why. No accounts, no server: your data stays on your phone.",
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), "Privacy policy" to site.url("privacy.html")))),
        )
        return layout.page(meta, rates(), links()) {
            main("prose-page") {
                id = "main"
                article("wrap prose") { Privacy.render(this, site.analyticsId.isNotBlank() || site.clarityId.isNotBlank(), site.clarityId.isNotBlank(), site.donationsLive, site.adsOn) }
            }
        }
    }

    fun notFound(): String {
        val meta = PageMeta(
            path = "404.html",
            title = "Page not found | MonitoRate",
            description = "This page doesn't exist. Go back to MonitoRate, the offline currency converter that shows what you really get.",
            indexable = false,
        )
        return layout.page(meta, rates(), links()) {
            main("nf") {
                id = "main"
                div("wrap") {
                    p("nf-code") { +"404" }
                    h1 { +"This page went somewhere without us." }
                    p("lead") { +"Even the best rate can't convert a missing page." }
                    a(href = site.href(), classes = "btn btn-ink") { +"Back to MonitoRate"; raw(Icons.arrowRight) }
                }
            }
        }
    }

    // ---------- Structured data ----------

    internal fun ld(o: JsonObject) = Json.encodeToString(JsonObject.serializer(), o).replace("</", "<\\/")

    private fun appLd() = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "MobileApplication")
            put("name", "MonitoRate")
            put("operatingSystem", "Android")
            put("applicationCategory", "FinanceApplication")
            put("description", "Offline currency converter with a true-cost calculator, card machine check and rate alerts.")
            put("url", site.url())
            put("installUrl", site.playUrl)
            put("image", site.url("og.png"))
            putJsonObject("offers") {
                put("@type", "Offer")
                put("price", "0")
                put("priceCurrency", "USD")
            }
        },
    )

    /** Tells Google the site's name, so results show "MonitoRate" rather than "blannon.github.io". */
    private fun websiteLd() = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "WebSite")
            put("name", "MonitoRate")
            putJsonArray("alternateName") { add("MonitoRate currency converter") }
            put("url", site.url())
            put("inLanguage", "en")
        },
    )

    private fun orgLd() = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "Organization")
            put("name", "Blannon Network")
            put("url", site.url())
            // A square raster logo, at least 112 px, is what Google's logo guidelines ask for.
            put("logo", site.url("icon-512.png"))
            putJsonArray("sameAs") { add(site.playUrl) }
        },
    )

    internal fun crumbsLd(items: List<kotlin.Pair<String, String>>) = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "BreadcrumbList")
            putJsonArray("itemListElement") {
                items.forEachIndexed { i, (name, url) -> add(crumb(i + 1, name, url)) }
            }
        },
    )

    internal fun faqListLd(list: List<Faq>) = ld(
        buildJsonObject {
            put("@context", "https://schema.org")
            put("@type", "FAQPage")
            put(
                "mainEntity",
                JsonArray(
                    list.map { f ->
                        buildJsonObject {
                            put("@type", "Question")
                            put("name", f.q)
                            putJsonObject("acceptedAnswer") {
                                put("@type", "Answer")
                                put("text", f.a)
                            }
                        }
                    },
                ),
            )
        },
    )

    private fun crumb(pos: Int, name: String, url: String) = buildJsonObject {
        put("@type", "ListItem")
        put("position", JsonPrimitive(pos))
        put("name", name)
        put("item", url)
    }
}
