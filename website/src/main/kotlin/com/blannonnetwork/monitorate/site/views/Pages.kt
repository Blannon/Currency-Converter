package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Post
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Market
import com.blannonnetwork.monitorate.site.content.Markets
import com.blannonnetwork.monitorate.site.content.PartnerLink
import com.blannonnetwork.monitorate.site.content.Pairs
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Rates
import com.blannonnetwork.monitorate.site.content.Scenario
import com.blannonnetwork.monitorate.site.views.Widgets.cardCheck
import com.blannonnetwork.monitorate.site.views.Widgets.trueCost
import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.article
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
private val SENDERS = setOf("USD", "EUR", "GBP", "CAD", "AUD", "NZD", "CHF", "AED", "SAR", "QAR", "KWD", "SGD", "SEK", "NOK", "DKK", "JPY", "HKD")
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
        val gap = results.first().received - results.last().received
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

    private fun FlowContent.hero(r: Rates) {
        val rate = r.rate("USD", "KES")
        section("hero") {
            div("wrap hero-in") {
                div("hero-copy") {
                    p("pill") { span("dot") {}; +"Free on Android · works offline" }
                    h1 {
                        +"Know what you "
                        em { +"really" }
                        +" get."
                    }
                    p("lead") {
                        +("The currency converter that shows the hidden cost of every transfer, card payment and " +
                            "exchange counter, so more of your money arrives.")
                    }
                    div("cta-row") { playButton() }
                    ul("trust") {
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
                div("hero-calc") {
                    id = "true-cost"
                    div("calc-head") {
                        p("eyebrow") { +"What you really get" }
                        p("calc-sub") { +"Every route ranked by what actually arrives, after fees and the markup hidden in the rate." }
                    }
                    trueCost(r, Scenario.RECEIVE, "USD", "KES", 500.0, personal = true, links = links())
                    p("fine") {
                        +("Fees are estimates checked ${RouteBook.catalog.checked}. ${rateLine(r)} Ranked by money " +
                            "received, never by who pays us.")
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
                    span { +"160+ currencies" }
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
                    p("eyebrow eyebrow-dark") { +"Card machine check" }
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
                    tile(Icons.shield, "Private by design", "No account, no sign-up. Your alerts and favourites stay on your phone. This website has no cookies or trackers either.", wide = true)
                }
            }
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
                    aud(Icons.suitcase, "Travellers", "Card or cash? Bureau or ATM? Know before you pay, with or without data.")
                    aud(Icons.globe, "Expats and diaspora", "Sending money home from the UK, Europe, the Gulf or North America, without the hidden markup.")
                    aud(Icons.laptop, "Freelancers", "Getting paid in dollars? See whether PayPal, Payoneer, Wise or your bank leaves you the most.")
                    aud(Icons.home, "Kenya and East Africa", "Shillings first: M-Pesa, PesaLink, KES, UGX, TZS and RWF built in.")
                }
            }
        }
    }

    private fun FlowContent.aud(icon: String, title: String, text: String) {
        article("aud-card") {
            div("aud-ic") { raw(icon) }
            h3 { +title }
            p { +text }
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
                            li { raw(Icons.check); +"Converter, offline, 160+ currencies" }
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
                        div("post-meta") { +"${p.dateText} · ${I18n.t(p.lang, "post.min").format(p.minutes)}" }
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

    /** One post. [versions] holds every language version of it (this one included), for hreflang and the switcher. */
    fun blogPost(post: Post, more: List<Post>, versions: Map<String, Post> = mapOf(post.lang to post)): String {
        val lang = post.lang
        fun t(key: String) = I18n.t(lang, key)
        val r = rates()
        val blogPath = I18n.prefix(lang) + "blog/"
        val meta = PageMeta(
            path = post.path,
            title = fit("${post.title} | MonitoRate", post.title),
            description = post.description,
            image = post.cover?.let { if (it.startsWith("http")) it else site.origin + it },
            imageAlt = post.coverAlt.ifBlank { null },
            type = "article",
            jsonLd = listOf(
                articleLd(post),
                crumbsLd(listOf("MonitoRate" to site.url(), t("nav.blog") to site.url(blogPath), post.title to site.url(post.path))),
            ),
            lang = lang,
            alternates = versions.mapValues { (_, v) -> site.url(v.path) },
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
                        a(href = site.href(blogPath)) { +t("nav.blog") }
                    }
                    h1 { +post.title }
                    p("post-meta") {
                        time { attributes["datetime"] = post.date.toString(); +post.dateText }
                        post.updated?.let { u ->
                            +" · ${t("post.updated")} "
                            time { attributes["datetime"] = u.toString(); +post.updatedText.orEmpty() }
                        }
                        +" · ${t("post.min").format(post.minutes)} · ${post.author}"
                    }
                    languageLinks(versions.mapValues { (_, v) -> v.path }, lang)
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
                    div("post-body") { raw(post.html) }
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
                    shareBar(post)
                    div("post-cta") {
                        p { strong { +t("cta.strong") }; +t("cta.rest") }
                        playButton(t("app.play"))
                    }
                }
                if (more.isNotEmpty()) {
                    section("sec blog-sec") {
                        attributes["data-related"] = "true"
                        div("wrap") {
                            h2("h3") { +t("post.more") }
                            postCards(more)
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
            put("@type", "BlogPosting")
            put("headline", p.title)
            put("description", p.description)
            put("datePublished", p.date.toString())
            put("dateModified", p.modified.toString())
            put("url", site.url(p.path))
            put("mainEntityOfPage", site.url(p.path))
            put("inLanguage", p.lang)
            put("wordCount", JsonPrimitive(p.minutes * 220))
            p.cover?.let { put("image", if (it.startsWith("http")) it else site.origin + it) }
            putJsonObject("author") {
                // Google reads the author type: a named writer is a Person, the default byline is the site itself.
                if (p.author == "MonitoRate") {
                    put("@type", "Organization")
                    put("name", "MonitoRate")
                    put("url", site.url())
                } else {
                    put("@type", "Person")
                    put("name", p.author)
                }
            }
            putJsonObject("publisher") {
                put("@type", "Organization")
                put("name", "MonitoRate")
                putJsonObject("logo") { put("@type", "ImageObject"); put("url", site.url("icon-512.png")) }
            }
        },
    )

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
        val meta = PageMeta(
            path = "currencies/",
            title = "Currency converter for ${Currencies.all.size} currencies | MonitoRate",
            description = "Every currency pair MonitoRate covers, from US dollars and euros to shillings, rupees and " +
                "pesos. Real mid-market rates and what you really get after fees.",
            jsonLd = listOf(crumbsLd(listOf("MonitoRate" to site.url(), "Currencies" to site.url("currencies/")))),
        )
        return layout.page(meta, rates(), links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        h1 { +"Convert any of ${Currencies.all.size} currencies" }
                        p("lead") {
                            +("Pick a pair for today's real rate, ready answers for common amounts and an honest " +
                                "comparison of what actually arrives.")
                        }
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
                        "Of the ways we compare, ${routes.first().route.name} leaves the most: about " +
                            "${money(routes.first().received, m.to)}. ${routes.last().route.name} leaves the least: about " +
                            "${money(routes.last().received, m.to)}. Fees are estimates, so confirm with the provider.",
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
                article("wrap prose") { Privacy.render(this, site.analyticsId.isNotBlank() || site.clarityId.isNotBlank(), site.clarityId.isNotBlank()) }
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
