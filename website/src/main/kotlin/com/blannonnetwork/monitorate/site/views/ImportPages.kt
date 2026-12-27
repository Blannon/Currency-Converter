package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Post
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.ImportCosts
import com.blannonnetwork.monitorate.site.content.ImportCountry
import com.blannonnetwork.monitorate.site.content.LandedCost
import com.blannonnetwork.monitorate.site.content.PartnerLink
import com.blannonnetwork.monitorate.site.content.Rates
import com.blannonnetwork.monitorate.site.content.Route
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.TaxBase
import com.blannonnetwork.monitorate.site.views.Widgets.amountField
import com.blannonnetwork.monitorate.site.views.Widgets.currencySelect
import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.OL
import kotlinx.html.a
import kotlinx.html.details
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.li
import kotlinx.html.main
import kotlinx.html.nav
import kotlinx.html.ol
import kotlinx.html.option
import kotlinx.html.output
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.select
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.summary
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.tfoot
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.ul
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The importer pages: a landed-cost calculator for any destination, one page per destination country, and a
 * comparison of ways to pay suppliers. Everything is rendered with real numbers on the server; site.js makes it
 * live, follows the visitor's country (time zone only) on the main page, and never hides any country.
 */
class ImportPages(
    private val site: SiteProperties,
    private val layout: Layout,
    private val rates: () -> Rates,
    private val links: () -> Map<String, PartnerLink>,
    private val pages: Pages,
) {
    companion object {
        const val PATH = "import-cost-calculator/"
        const val GULF_PATH = "import-duty/gcc/"

        /** Slugs of the importer guides, shown on every importer page when they're published. */
        val guideSlugs = listOf("paying-suppliers-in-china", "paying-suppliers-in-india", "importing-from-dubai-uae")

        /** Shown first on one country's page only: its own rules, not a guide for every importer. */
        private val countryGuides = mapOf("DE" to "ordering-from-outside-eu-3-euro-duty-germany")

        /** Where the "same goods from somewhere else" table buys from. */
        private val compareOrigins = listOf("CN", "IN", "VN", "TR", "AE", "US", "GB", "DE")

        private const val GOODS = 5000.0
        private const val SHIPPING = 600.0
        private const val INSURANCE = 30.0
    }

    private val book get() = ImportCosts.book

    /** Countries in alphabetical order, for every select and list. */
    private val countries get() = book.countries.sortedBy { it.name }

    /** Every place a visitor might buy from: the supplier countries plus every destination. */
    private val origins get() =
        (book.origins.map { it.code to it.name } + book.countries.map { it.code to it.name }).distinctBy { it.first }.sortedBy { it.second }

    private fun data(): Map<String, String> {
        val json = buildJsonObject {
            put("book", Json.parseToJsonElement(ImportCosts.raw))
            put("routes", RouteBook.json.encodeToJsonElement(ListSerializer(Route.serializer()), ImportCosts.supplierRoutes.routes))
        }
        return mapOf("mr-import" to json.toString())
    }

    private fun money(v: Double, code: String) = "$code ${Currencies.format(v, code)}"

    // ---------- The calculator ----------

    private fun FlowContent.calculator(dest: ImportCountry, personal: Boolean) {
        val r = rates()
        val origin = if (dest.code == "CN") "US" else "CN"
        val invoice = book.origins.firstOrNull { it.code == origin }?.currency ?: "USD"
        val cost = ImportCosts.landed(dest, origin, "general", GOODS, SHIPPING, INSURANCE, invoice, r)
        with(Widgets) { savedBox("Your saved shipments") }
        form(classes = "calc imp") {
            attributes["data-import"] = ""
            attributes["aria-label"] = "Import cost calculator"
            if (personal) attributes["data-personal"] = ""
            div("imp-grid") {
                label("field") {
                    span("field-label") { +"Importing to" }
                    select {
                        name = "dest"
                        id = "imp-dest"
                        countries.forEach { c ->
                            option { value = c.code; if (c.code == dest.code) selected = true; +c.name }
                        }
                    }
                }
                label("field") {
                    span("field-label") { +"Buying from" }
                    select {
                        name = "origin"
                        id = "imp-origin"
                        origins.forEach { (code, n) ->
                            option { value = code; if (code == origin) selected = true; +n }
                        }
                    }
                }
                label("field") {
                    span("field-label") { +"What you're importing" }
                    select {
                        name = "cat"
                        id = "imp-cat"
                        book.categories.forEach { c -> option { value = c.id; if (c.id == "general") selected = true; +c.name } }
                    }
                }
            }
            p("imp-hint") {
                attributes["data-imp-hint"] = ""
                attributes["hidden"] = ""
            }
            div("imp-grid imp-money") {
                amountField("goods", "Price of the goods", GOODS, "imp")
                currencySelect("currency", "Invoice currency", invoice, "imp")
                amountField("shipping", "Shipping", SHIPPING, "imp")
                amountField("insurance", "Insurance", INSURANCE, "imp")
            }
            details("imp-adjust") {
                summary { +"Adjust rates, units and trade deals" }
                div("imp-grid") {
                    rateField("duty", "Duty rate for your HS code (%)", ImportCosts.pct(dest.duty.getValue("general")).removeSuffix("%"))
                    rateField("vat", "${dest.taxes.firstOrNull()?.name ?: "VAT or GST"} rate (%)", dest.taxes.firstOrNull()?.percent?.let { ImportCosts.pct(it).removeSuffix("%") } ?: "0")
                    label("field") {
                        span("field-label") { +"Units in the shipment (optional)" }
                        input(InputType.text) {
                            name = "units"
                            id = "imp-units"
                            attributes["inputmode"] = "numeric"
                            attributes["autocomplete"] = "off"
                            placeholder = "e.g. 200"
                        }
                    }
                }
                label("imp-check") {
                    input(InputType.checkBox) { name = "claim"; id = "imp-claim" }
                    span { +"I have a certificate of origin: apply the trade-deal rate when one exists" }
                }
            }
            output("imp-out") {
                attributes["data-imp-out"] = ""
                attributes["for"] = "imp-dest imp-origin imp-cat imp-goods imp-shipping imp-insurance"
                breakdown(dest, cost, origin)
            }
            div("imp-notes") {
                attributes["data-imp-notes"] = ""
                notes(dest, origin, cost)
            }
            // Filled by site.js: keeps this shipment in the visitor's own browser.
            div("imp-save") {
                attributes["data-imp-save"] = ""
                attributes["hidden"] = ""
            }
            h3("imp-pay-h") { +"Paying your supplier" }
            p("mid") {
                attributes["data-pay-head"] = ""
                payHead(GOODS, invoice, dest.currency, r)
            }
            ol("routes") {
                attributes["data-pay"] = ""
                attributes["aria-live"] = "polite"
                payRoutes(GOODS, invoice, dest.currency, r, dest.code)
            }
            p("fine") {
                +("Duty, tax and fee rates are typical estimates for each product type, checked ${dest.checked ?: book.checked}. Your product's HS code " +
                    "decides the real rate, so confirm it with the official tariff or a customs broker before you order. Not tax advice.")
            }
        }
    }

    private fun FlowContent.rateField(name: String, text: String, placeholder: String) {
        label("field") {
            span("field-label") { +text }
            input(InputType.text) {
                this.name = name
                id = "imp-$name"
                this.placeholder = placeholder
                attributes["inputmode"] = "decimal"
                attributes["autocomplete"] = "off"
            }
        }
    }

    private fun FlowContent.breakdown(dest: ImportCountry, cost: LandedCost, origin: String) {
        val cur = dest.currency
        table("imp-lines") {
            thead { tr { th { +"Cost" }; th { +cur } } }
            tbody {
                cost.lines.forEach { l ->
                    tr(if (l.kind == "base") "imp-base" else "imp-charge") {
                        td { +l.label }
                        td { +Currencies.format(l.amount, cur) }
                    }
                }
            }
            tfoot {
                tr("imp-total") {
                    th { +"Landed cost in ${dest.name}" }
                    td { +money(cost.total, cur) }
                }
            }
        }
        val goods = cost.lines.first().amount
        p("imp-sum") {
            strong { +"Duty, taxes and fees: ${money(cost.charges, cur)}" }
            +", ${"%.1f".format(java.util.Locale.US, cost.charges / goods * 100)}% on top of the goods price."
            if (cost.recoverable > 0) {
                +" ${money(cost.recoverable, cur)} of it is VAT or tax that registered businesses can usually claim back."
            }
        }
    }

    private fun FlowContent.notes(dest: ImportCountry, origin: String, cost: LandedCost) {
        val pref = cost.preference
        if (pref != null && (pref.internal || pref.auto)) {
            p { strong { +"${pref.name}: " }; +(pref.note.ifEmpty { "no import duty on goods from ${ImportCosts.originName(origin)}." }) }
        } else if (pref != null) {
            p { strong { +"${pref.name}: " }; +"${pref.note} Tick 'certificate of origin' under 'Adjust rates' to apply it." }
        }
        cost.surcharge?.takeIf { it.note.isNotEmpty() }?.let { s -> p { strong { +"Extra tariff: " }; +s.note } }
        dest.notes.forEach { p { +it } }
        p {
            +"Official source: "
            a(href = dest.authority.url, target = "_blank") { rel = "noopener"; +dest.authority.name }
            dest.tariffUrl?.let { u -> +" · "; a(href = u, target = "_blank") { rel = "noopener"; +"tariff lookup" } }
        }
    }

    private fun FlowContent.payHead(target: Double, to: String, from: String, r: Rates) {
        +"To pay ${money(target, to)} from $from. The real rate makes it "
        strong { +money(target / r.rate(from, to), from) }
        +"; here's what each way really costs."
    }

    private fun OL.payRoutes(target: Double, to: String, from: String, r: Rates, country: String) {
        val all = links()
        ImportCosts.payments(target, from, to, r, country).forEachIndexed { i, p ->
            li(if (i == 0) "route best" else "route") {
                div("r-top") {
                    span("r-name") { +p.route.name }
                    if (i == 0) span("badge") { +"Cheapest" }
                }
                div("r-amt") { +money(p.pay, from) }
                div("r-lost") { +"Costs ${money(p.extra, from)} more than the real rate (${"%.1f".format(java.util.Locale.US, p.extraPercent)}%). ${p.route.note}" }
                all[p.route.id]?.let { with(Widgets) { partnerButton(it) } }
            }
        }
    }

    // ---------- Shared sections ----------

    private fun FlowContent.guides(posts: List<Post>, country: String? = null) {
        val list = (listOfNotNull(countryGuides[country]) + guideSlugs).mapNotNull { s -> posts.firstOrNull { it.slug == s } }
        if (list.isEmpty()) return
        section("sec pairs-sec") {
            div("wrap") {
                h2("h3") { +"Guides for importers" }
                ul("chips") { list.forEach { p -> li { a(href = site.href(p.path)) { +p.title } } } }
            }
        }
    }

    private fun FlowContent.countryChips(except: String? = null) {
        nav {
            attributes["aria-label"] = "Import duty by country"
            ul("chips") {
                countries.filter { it.code != except }.forEach { c -> li { a(href = site.href(c.path)) { +c.name } } }
            }
        }
    }

    private fun crumbs(vararg items: kotlin.Pair<String, String>) =
        pages.crumbsLd(listOf("MonitoRate" to site.url()) + items.toList())

    private fun FlowContent.crumbNav(vararg items: kotlin.Pair<String, String?>) {
        nav("crumbs") {
            attributes["aria-label"] = "Breadcrumb"
            a(href = site.href()) { +"MonitoRate" }
            items.forEach { (n, path) ->
                span { +" / " }
                if (path != null) a(href = site.href(path)) { +n } else span { +n }
            }
        }
    }

    private fun typicalDuty(c: ImportCountry): String {
        val lo = c.duty.values.min()
        val hi = c.duty.values.max()
        return if (lo == hi) ImportCosts.pct(lo) else "${ImportCosts.pct(lo)} to ${ImportCosts.pct(hi)}"
    }

    private fun taxesText(c: ImportCountry) =
        c.taxes.joinToString(" + ") { "${it.name} ${ImportCosts.pct(it.percent)}" }.ifEmpty { "None" }

    private fun feesText(c: ImportCountry) =
        c.fees.joinToString("; ") { f ->
            f.name + when {
                f.percent > 0 && f.base == TaxBase.DUTY -> " ${ImportCosts.pct(f.percent)} of duty"
                f.percent > 0 -> " ${ImportCosts.pct(f.percent)}"
                else -> " ${money(f.fixed, c.currency)}"
            }
        }.ifEmpty { "None" }

    // ---------- Worked examples ----------

    /** The sample shipment every example uses, so the numbers can be compared between pages. */
    private fun sample(dest: ImportCountry, origin: String, category: String = "general") =
        ImportCosts.landed(dest, origin, category, GOODS, SHIPPING, INSURANCE, "USD", rates())

    private fun sampleOrigin(dest: ImportCountry) = if (dest.code == "CN") "US" else "CN"

    private val shipment = "US${'$'}${"%,.0f".format(java.util.Locale.US, GOODS)}"

    private val freight = "US${'$'}${"%,.0f".format(java.util.Locale.US, SHIPPING + INSURANCE)}"

    /** The sum customs does, one line per charge, for [shipment] of ordinary goods. */
    private fun FlowContent.workedExample(dest: ImportCountry) {
        val origin = sampleOrigin(dest)
        val cost = sample(dest, origin)
        val base = cost.lines.filter { it.kind == "base" }.sumOf { it.amount }
        val goods = cost.lines.first().amount
        val cur = dest.currency
        p {
            +("Say you buy $shipment of ordinary goods from ${ImportCosts.originName(origin)} and pay $freight for shipping and insurance. " +
                "At the rates on this page, the sum looks like this:")
        }
        ol("imp-steps") {
            li {
                strong { +"Customs value: ${money(if (dest.cif) base else goods, cur)}. " }
                +(if (dest.cif) "Goods, shipping and insurance together (CIF)." else "The goods only (FOB); shipping and insurance are left out.")
            }
            cost.lines.filter { it.kind != "base" }.forEach { l ->
                li { strong { +"${l.label}: ${money(l.amount, cur)}. " }; if (l.recoverable) +"Registered businesses can usually claim this back." }
            }
            li {
                strong { +"Landed cost: ${money(cost.total, cur)}. " }
                +"That includes ${money(cost.charges, cur)} of duty, taxes and fees."
            }
        }
    }

    /** Duty and full charges for each product type, for the same shipment. */
    private fun FlowContent.productTable(dest: ImportCountry) {
        val origin = sampleOrigin(dest)
        div("imp-table-wrap") {
            table("conv imp-table slim") {
                thead { tr { th { +"Product type" }; th { +"Import duty" }; th { +"Duty, taxes and fees" }; th { +"Landed cost" } } }
                tbody {
                    book.categories.forEach { cat ->
                        val cost = sample(dest, origin, cat.id)
                        tr {
                            td { +cat.name }
                            td { +ImportCosts.pct(dest.duty.getValue(cat.id)) }
                            td { +money(cost.charges, dest.currency) }
                            td { +money(cost.total, dest.currency) }
                        }
                    }
                }
            }
        }
    }

    /** The same goods made in different countries. Deals that need a certificate are named, not applied. */
    private fun FlowContent.originTable(dest: ImportCountry) {
        div("imp-table-wrap") {
            table("conv imp-table slim") {
                thead { tr { th { +"Goods made in" }; th { +"Duty, taxes and fees" }; th { +"Trade deal" } } }
                tbody {
                    compareOrigins.filter { it != dest.code }.forEach { o ->
                        val cost = sample(dest, o)
                        val deal = cost.preference
                        tr {
                            td { +ImportCosts.originName(o) }
                            td { +money(cost.charges, dest.currency) }
                            td {
                                +when {
                                    deal == null -> "None in our data"
                                    deal.internal || deal.auto -> "${deal.name}, already applied"
                                    else -> "${deal.name}: can be lower with proof of origin"
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- Main calculator page ----------

    private val faqs = listOf(
        Faq(
            "What is landed cost?",
            "Landed cost is everything it takes to get goods to your door: the price you pay the supplier, shipping, " +
                "insurance, import duty, VAT or GST, customs fees, and the cost of paying the supplier in their currency.",
        ),
        Faq(
            "How is import duty calculated?",
            "Customs multiplies the customs value by the duty rate for your product's HS code. Most countries use the CIF value " +
                "(goods, shipping and insurance). The US, Canada, Australia, New Zealand and South Africa use the FOB value (goods only).",
        ),
        Faq(
            "Is VAT charged on shipping and duty?",
            "Usually, yes. Import VAT or GST is normally charged on the customs value plus the duty, and sometimes on fees too. " +
                "VAT-registered businesses can usually claim it back, so it costs cash flow rather than profit.",
        ),
        Faq(
            "Why are these rates only estimates?",
            "Every product has its own HS code and duty rate, and rates change with budgets and trade deals. The calculator uses a " +
                "typical rate for each product type and links each country's official tariff, so you can check your exact code.",
        ),
        Faq(
            "What's the cheapest way to pay an overseas supplier?",
            "Usually a business account that converts close to the mid-market rate, such as Wise Business or Airwallex, where it's " +
                "available. Bank wires cost the most on small and medium orders because of fixed fees and a wide exchange-rate spread.",
        ),
        Faq(
            "Does MonitoRate handle customs or payments?",
            "No. MonitoRate only shows the numbers. You pay your supplier and customs yourself, or through your freight forwarder or broker.",
        ),
    )

    fun calculatorPage(posts: List<Post>): String {
        val dest = ImportCosts.country("US")
        val meta = PageMeta(
            path = PATH,
            title = "Import cost calculator: customs duty, VAT and landed cost",
            description = "Free import cost calculator for ${book.countries.size} countries, from Germany and the UK to the US: " +
                "customs duty, VAT or GST, fees and shipping at the real exchange rate.",
            jsonLd = listOf(crumbs("Import cost calculator" to site.url(PATH)), pages.faqListLd(faqs)),
        )
        return layout.page(meta, rates(), links(), data()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        crumbNav("Import cost calculator" to null)
                        p("pill") { span("dot") {}; +"For importers and online sellers in ${book.countries.size} countries" }
                        h1 { +"Import cost calculator: what your goods really cost to land" }
                        p("lead") {
                            +("Pick where you're importing to and where you're buying from. We add that country's typical duty, " +
                                "VAT or GST and customs fees, convert at the real mid-market rate, and compare the cheapest ways to pay your supplier.")
                        }
                    }
                }
                section("sec calc-sec imp-sec") {
                    div("wrap") { calculator(dest, personal = true) }
                }
                section("sec") {
                    div("wrap prose-wide") {
                        h2 { +"How the calculator works" }
                        p {
                            +("It converts your supplier's price, shipping and insurance into your currency at today's mid-market rate. " +
                                "Then it applies your country's rules in the same order customs does:")
                        }
                        ol("imp-steps") {
                            li { strong { +"Customs value. " }; +"Goods plus shipping and insurance (CIF) in most countries; goods only (FOB) in the US, Canada, Australia, New Zealand and South Africa." }
                            li { strong { +"Import duty. " }; +"A typical rate for your product type, or your own rate from your HS code. Trade deals can bring it to 0%." }
                            li { strong { +"Extra tariffs and fees. " }; +"Such as US Section 301 tariffs, Kenya's IDF and Railway Levy, or Mexico's DTA." }
                            li { strong { +"VAT, GST or sales tax. " }; +"Usually on the value plus duty. Registered businesses can often claim it back." }
                        }
                        p {
                            +("Then it shows what paying your supplier really costs with a bank wire, Wise Business, Airwallex, Payoneer, " +
                                "PayPal or a card, using the same honest true-cost method as the rest of MonitoRate.")
                        }
                        val example = ImportCosts.country("DE")
                        h2 { +"How to calculate import costs: a worked example" }
                        workedExample(example)
                        p {
                            +"This example is for ${example.name}. "
                            a(href = site.href(example.path)) { +"See ${example.name}'s duty by product type" }
                            +", or pick your own country below."
                        }
                    }
                }
                section("sec calc-sec") {
                    div("wrap") {
                        h2 { +"Import taxes by country" }
                        p("lead") { +"Typical rates, checked ${book.checked} or later. The last column is the duty, taxes and fees on $shipment of ordinary goods from China, plus $freight for shipping and insurance. Open a country for its full breakdown." }
                        p { a(href = site.href(GULF_PATH)) { +"The six Gulf countries compared" } }
                        div("imp-table-wrap") {
                            table("conv imp-table") {
                                thead { tr { th { +"Country" }; th { +"Typical duty" }; th { +"VAT / GST" }; th { +"Other fees" }; th { +"On $shipment" } } }
                                tbody {
                                    countries.forEach { c ->
                                        tr {
                                            td { a(href = site.href(c.path)) { +c.name } }
                                            td { +typicalDuty(c) }
                                            td { +taxesText(c) }
                                            td { +feesText(c) }
                                            td { +money(sample(c, sampleOrigin(c)).charges * rates().rate(c.currency, "USD"), "USD") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                guides(posts)
                with(pages) { faqBlock(faqs) }
                with(pages) { finalCta() }
            }
        }
    }

    // ---------- One page per destination ----------

    fun countryPage(c: ImportCountry, posts: List<Post>): String {
        val vatName = c.taxes.firstOrNull()?.name?.substringBefore(" (") ?: "tax"
        val faqs = listOf(
            Faq(
                "How much is import duty in ${c.name}?",
                "Typically ${typicalDuty(c)} depending on the product, charged on the ${if (c.cif) "CIF value (goods, shipping and insurance)" else "FOB value (the goods only)"}. " +
                    "Your product's HS code decides the exact rate.",
            ),
            Faq(
                "What taxes are charged on imports into ${c.name}?",
                (if (c.taxes.isEmpty()) "${c.name} charges no VAT or GST on imports. " else "${taxesText(c)}. ") +
                    (if (c.fees.isEmpty()) "" else "Customs fees: ${feesText(c)}."),
            ),
            Faq(
                "Do I pay less duty with a trade agreement?",
                if (c.preferences.isEmpty()) "${c.name} charges the same rates whatever the origin."
                else c.preferences.joinToString(" ") { p ->
                    "${p.name}: ${p.origins.joinToString(", ") { o -> if (o.startsWith("@")) o.drop(1) + " countries" else ImportCosts.originName(o) }}."
                } + " Deals usually need a certificate or statement of origin.",
            ),
        )
        val title = listOf(
            "${c.name} import duty calculator: duty, $vatName and fees",
            "${c.name} import duty and $vatName calculator",
            "${c.name} import duty calculator",
        ).first { it.length <= 62 }
        val meta = PageMeta(
            path = c.path,
            title = title,
            description = ("Estimate import duty, $vatName and customs fees for goods shipped to ${c.name}, in ${c.currency} at the real " +
                "exchange rate. Typical rates by product, trade deals and the cheapest way to pay suppliers.").let {
                if (it.length <= 165) it else it.take(162).substringBeforeLast(' ') + "…"
            },
            jsonLd = listOf(
                crumbs("Import cost calculator" to site.url(PATH), c.name to site.url(c.path)),
                pages.faqListLd(faqs),
            ),
        )
        return layout.page(meta, rates(), links(), data()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        crumbNav("Import cost calculator" to PATH, c.name to null)
                        h1 { +"${c.name} import duty and tax calculator" }
                        p("lead") {
                            +("What goods really cost once they land in ${c.name}: duty, $vatName and customs fees on top of the price " +
                                "and shipping, in ${Currencies[c.currency].plural} at the real exchange rate.")
                        }
                    }
                }
                section("sec calc-sec imp-sec") {
                    div("wrap") { calculator(c, personal = false) }
                }
                section("sec") {
                    div("wrap") {
                        h2 { +"${c.name} import duty by product type" }
                        p("lead") {
                            +("Duty, taxes and fees on $shipment of goods from ${ImportCosts.originName(sampleOrigin(c))}, plus $freight for shipping and insurance, " +
                                "at today's exchange rate. Typical rates, checked ${c.checked ?: book.checked}.")
                        }
                        productTable(c)
                        p("fine") { +"Duty is charged on the ${if (c.cif) "CIF value: goods, shipping and insurance" else "FOB value: the goods only"}. Extra tariffs on some origins are in the total, not in the duty column." }
                    }
                }
                section("sec calc-sec") {
                    div("wrap") {
                        h2 { +"Does it matter where the goods are made?" }
                        p("lead") { +"The same $shipment of ordinary goods, made in different countries, before you claim any trade deal." }
                        originTable(c)
                        p("fine") { +"Customs looks at where the goods were made, not where the seller is." }
                    }
                }
                section("sec") {
                    div("wrap two") {
                        div {
                            h2("h3") { +"How import duty in ${c.name} is worked out" }
                            workedExample(c)
                        }
                        div("imp-facts") {
                            h2("h3") { +"Taxes and fees" }
                            ul {
                                if (c.taxes.isEmpty()) li { +"No VAT or GST on imports." }
                                c.taxes.forEach { t ->
                                    li {
                                        strong { +"${t.name}: " }
                                        +(ImportCosts.pct(t.percent) + when (t.base) {
                                            TaxBase.VALUE -> " of the customs value"
                                            TaxBase.DUTY -> " of the duty"
                                            TaxBase.DUTY_PAID -> " of the value plus duty" + if (t.upliftPercent > 0) " (value raised by ${ImportCosts.pct(t.upliftPercent)} first)" else ""
                                            TaxBase.LANDED -> " of the value plus duty and fees"
                                        } + if (t.byCategory.isNotEmpty()) " (lower for some goods)" else "")
                                    }
                                }
                                c.fees.forEach { f -> li { strong { +"${f.name}: " }; +feesText(c.copy(fees = listOf(f))).removePrefix(f.name).trim() } }
                                c.surcharges.forEach { s ->
                                    li {
                                        strong { +"${s.name}: " }
                                        +"${ImportCosts.pct(s.percent)} on goods from ${s.origins.joinToString(", ") { o -> if (o == "*") "other countries" else if (o.startsWith("@")) o.drop(1) else ImportCosts.originName(o) }}"
                                    }
                                }
                            }
                            if (c.preferences.isNotEmpty()) {
                                h2("h3") { +"Trade deals" }
                                ul {
                                    c.preferences.forEach { p ->
                                        li {
                                            strong { +"${p.name}: " }
                                            +p.origins.joinToString(", ") { o -> if (o.startsWith("@")) o.drop(1) + " countries" else ImportCosts.originName(o) }
                                            if (p.note.isNotEmpty()) +". ${p.note}"
                                        }
                                    }
                                }
                            }
                            c.notes.forEach { p("fine") { +it } }
                            p {
                                +"Official source: "
                                a(href = c.authority.url, target = "_blank") { rel = "noopener"; +c.authority.name }
                                c.tariffUrl?.let { u -> +" · "; a(href = u, target = "_blank") { rel = "noopener"; +"tariff lookup" } }
                            }
                        }
                    }
                }
                guides(posts, c.code)
                with(pages) { faqBlock(faqs) }
                section("sec pairs-sec") {
                    div("wrap") {
                        h2("h3") { +"Import duty in other countries" }
                        countryChips(c.code)
                        if (c.code in book.groups.getValue("GCC")) p { a(href = site.href(GULF_PATH)) { +"The six Gulf countries compared" } }
                        p { a(href = site.href(PATH)) { +"All countries compared" } }
                    }
                }
                with(pages) { finalCta() }
            }
        }
    }

    // ---------- The Gulf (GCC) compared ----------

    /** The same shipment landed in all six Gulf states, cheapest first. The rates come from import-costs.json. */
    fun gulfPage(posts: List<Post>): String {
        val r = rates()
        val gulf = book.groups.getValue("GCC").map { ImportCosts.country(it) }
        fun usd(c: ImportCountry, category: String) =
            ImportCosts.landed(c, "CN", category, GOODS, SHIPPING, INSURANCE, "USD", r).let { it.charges * r.rate(c.currency, "USD") }
        val ranked = gulf.sortedBy { usd(it, "general") }
        val faqs = listOf(
            Faq(
                "How much is import duty in the GCC?",
                "Usually 5% of the CIF value: goods, shipping and insurance. Saudi Arabia lists phones, laptops and tablets at 0%, and we estimate " +
                    "the same for the other five, so check with customs. Saudi Arabia charges " +
                    "more on some goods, such as 15% on desks and wardrobes. Tobacco and alcohol pay much higher rates.",
            ),
            Faq(
                "Which Gulf countries charge VAT on imports?",
                gulf.filter { it.taxes.isNotEmpty() }.joinToString(", ") { "${it.name} ${ImportCosts.pct(it.taxes.first().percent)}" } +
                    ". Qatar and Kuwait had no VAT in December 2026.",
            ),
            Faq(
                "Do goods made in one Gulf country pay duty in another?",
                "Goods made in a GCC country normally move to the other five without customs duty. VAT still applies where the country " +
                    "charges it. Goods only bought in Dubai but made elsewhere, such as in China, are not Gulf-made.",
            ),
        )
        val meta = PageMeta(
            path = GULF_PATH,
            title = "GCC import duty and VAT compared: UAE, Saudi, Oman and more",
            description = "Import duty and VAT in the UAE, Saudi Arabia, Qatar, Kuwait, Oman and Bahrain, side by side, with the same " +
                "shipment landed in all six Gulf countries.",
            jsonLd = listOf(
                crumbs("Import cost calculator" to site.url(PATH), "Gulf (GCC)" to site.url(GULF_PATH)),
                pages.faqListLd(faqs),
            ),
        )
        return layout.page(meta, r, links()) {
            main {
                id = "main"
                section("hero hero-pair") {
                    div("wrap") {
                        crumbNav("Import cost calculator" to PATH, "Gulf (GCC)" to null)
                        h1 { +"Import duty and VAT in the Gulf, compared" }
                        p("lead") {
                            +("The six GCC countries share one customs tariff, so duty is mostly 5% everywhere. VAT is what changes the bill: " +
                                "15% in Saudi Arabia, 10% in Bahrain, 5% in the UAE and Oman, and none in Qatar and Kuwait.")
                        }
                    }
                }
                section("sec calc-sec") {
                    div("wrap") {
                        h2 { +"The same shipment in all six countries" }
                        p("lead") {
                            +("Goods worth ${money(GOODS, "USD")} from China, plus ${money(SHIPPING + INSURANCE, "USD")} for shipping and insurance, " +
                                "at the typical rate for general goods. Lowest charges first.")
                        }
                        div("imp-table-wrap") {
                            table("conv imp-table") {
                                thead { tr { th { +"Country" }; th { +"Duty" }; th { +"VAT" }; th { +"Other fees" }; th { +"Duty, VAT and fees" }; th { +"In US dollars" } } }
                                tbody {
                                    ranked.forEach { c ->
                                        val cost = ImportCosts.landed(c, "CN", "general", GOODS, SHIPPING, INSURANCE, "USD", r)
                                        tr {
                                            td { a(href = site.href(c.path)) { +c.name } }
                                            td { +ImportCosts.pct(c.duty.getValue("general")) }
                                            td { +(c.taxes.firstOrNull()?.let { ImportCosts.pct(it.percent) } ?: "None") }
                                            td { +feesText(c) }
                                            td { +money(cost.charges, c.currency) }
                                            td { +money(usd(c, "general"), "USD") }
                                        }
                                    }
                                }
                            }
                        }
                        p("fine") {
                            +("Typical rates, checked ${gulf.mapNotNull { it.checked }.min()}. VAT-registered businesses can usually claim the VAT back. " +
                                "Port, broker and courier charges are extra. Your HS code decides the real rate.")
                        }
                    }
                }
                section("sec") {
                    div("wrap prose-wide") {
                        h2 { +"What importers in the Gulf should know" }
                        ul {
                            li { strong { +"Phones and laptops: probably 0% duty. " }; +"Saudi Arabia's customs tariff lists them at 0%. For the other five it is our estimate, because all six joined the WTO Information Technology Agreement. Check with customs before you order. VAT still applies where there is one." }
                            li { strong { +"Saudi Arabia is the exception. " }; +"It charges more than 5% on some fridges, furniture and car parts, plus a customs service fee of 0.15%, from SAR 15 to SAR 500." }
                            li { strong { +"The UAE has the most trade deals. " }; +"They include India, Turkey, Australia, South Korea and Vietnam. Many goods made there enter the UAE at 0% with a certificate of origin." }
                            li { strong { +"Oman has a deal with India. " }; +"Since 1 June 2026 most Indian-made goods can enter Oman at 0%." }
                            li { strong { +"Oman and Bahrain have deals with the US. " }; +"Nearly all US-made goods enter both at 0% with proof of origin." }
                        }
                        h2 { +"Work out your own shipment" }
                        ul("chips") { gulf.sortedBy { it.name }.forEach { c -> li { a(href = site.href(c.path)) { +c.name } } } }
                        h2 { +"Today's Gulf exchange rates" }
                        ul("chips") { gulf.forEach { c -> li { a(href = site.href("usd-to-${c.currency.lowercase()}/")) { +"USD to ${c.currency}" } } } }
                    }
                }
                guides(posts)
                with(pages) { faqBlock(faqs) }
                with(pages) { finalCta() }
            }
        }
    }
}
