package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.PartnerLink
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Rates
import com.blannonnetwork.monitorate.site.content.Scenario
import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.fieldSet
import kotlinx.html.form
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.legend
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.option
import kotlinx.html.output
import kotlinx.html.p
import kotlinx.html.select
import kotlinx.html.span
import kotlinx.html.strong

/**
 * Interactive pieces. Each one is rendered complete on the server, so it reads well with JavaScript off and
 * search engines see real numbers; site.js then makes it live using the same formula as the app.
 */
object Widgets {
    /**
     * Shipments and rates this visitor chose to keep, with how they moved since. They live only in the visitor's
     * browser, so the server renders an empty, hidden box and site.js fills it.
     */
    fun FlowContent.savedBox(title: String) {
        div("saved") {
            attributes["data-saved"] = title
            attributes["data-clarity-mask"] = "True"
            attributes["hidden"] = ""
        }
    }

    val scenarioLabels = linkedMapOf(
        Scenario.RECEIVE to "Getting paid",
        Scenario.SEND to "Sending money",
        Scenario.TRAVEL to "Spending abroad",
    )

    fun FlowContent.currencySelect(name: String, labelText: String, selected: String, idPrefix: String) {
        label("field") {
            span("field-label") { +labelText }
            select {
                this.name = name
                id = "$idPrefix-$name"
                Currencies.all.forEach { c ->
                    option {
                        value = c.code
                        if (c.code == selected) this.selected = true
                        +"${c.code} · ${c.name}"
                    }
                }
            }
        }
    }

    fun FlowContent.amountField(name: String, labelText: String, amount: Double, idPrefix: String) {
        label("field field-amount") {
            span("field-label") { +labelText }
            input(InputType.text) {
                this.name = name
                id = "$idPrefix-$name"
                value = Currencies.format(amount, "USD").removeSuffix(".00")
                attributes["inputmode"] = "decimal"
                attributes["autocomplete"] = "off"
                attributes["spellcheck"] = "false"
            }
        }
    }

    /** The "What you really get" calculator. */
    fun FlowContent.trueCost(
        rates: Rates,
        scenario: Scenario,
        from: String,
        to: String,
        amount: Double,
        idPrefix: String = "tc",
        personal: Boolean = false,
        links: Map<String, PartnerLink> = emptyMap(),
        localize: Boolean = false,
        lang: String = I18n.DEFAULT,
    ) {
        fun t(key: String) = I18n.t(lang, key)
        form(classes = "calc") {
            attributes["data-calc"] = ""
            // Blog examples: site.js swaps in the reader's own currency, keeping the post's scenario.
            if (localize) attributes["data-localize"] = ""
            // The home page follows the visitor's currency; pair pages keep their own pair.
            if (personal) attributes["data-personal"] = ""
            attributes["aria-label"] = t("calc.aria")
            fieldSet("seg") {
                legend("sr") { +t("calc.what") }
                scenarioLabels.forEach { (sc, _) ->
                    val text = t("calc.${sc.name}")
                    input(InputType.radio) {
                        this.name = "scenario"
                        id = "$idPrefix-${sc.name.lowercase()}"
                        value = sc.name
                        if (sc == scenario) checked = true
                    }
                    label { htmlFor = "$idPrefix-${sc.name.lowercase()}"; +text }
                }
            }
            div("calc-row") {
                amountField("amount", t("calc.amount"), amount, idPrefix)
                currencySelect("from", t("calc.from"), from, idPrefix)
                button(type = ButtonType.button, classes = "swap") {
                    attributes["data-swap"] = ""
                    attributes["aria-label"] = t("calc.swap")
                    raw(Icons.swap)
                }
                currencySelect("to", t("calc.to"), to, idPrefix)
            }
            val ideal = amount * rates.rate(from, to)
            p("mid") {
                attributes["data-mid"] = ""
                +t("calc.mid")
                strong { +"$to ${Currencies.format(ideal, to)}" }
                +t("calc.most")
            }
            ol("routes") {
                attributes["data-routes"] = ""
                attributes["aria-live"] = "polite"
                val results = RouteBook.compare(amount, from, to, scenario, rates)
                results.forEachIndexed { i, r ->
                    val lost = ideal - r.received
                    // Routes that tie with the top one share the badge.
                    val best = !r.feeOverAmount && kotlin.math.abs(r.received - results.first().received) <= results.first().received * 1e-9
                    li(if (best) "route best" else if (r.feeOverAmount) "route route-out" else "route") {
                        div("r-top") {
                            span("r-name") { +r.name }
                            if (best) span("badge") { +t("calc.best") }
                        }
                        div("r-amt") { +(if (r.feeOverAmount) t("calc.nothing") else "$to ${Currencies.format(r.received, to)}") }
                        div("bar") {
                            attributes["aria-hidden"] = "true"
                            span { attributes["style"] = "--kept:${"%.1f".format(java.util.Locale.US, 100 - r.lostPercent)}%" }
                        }
                        div("r-lost") {
                            if (r.feeOverAmount) {
                                +t("calc.feeOver")
                            } else {
                                +"${t("calc.lose")} ${"%.1f".format(java.util.Locale.US, r.lostPercent)}% ($to ${Currencies.format(lost, to)})"
                                if (r.fixedFee > 0) +(" " + t("calc.fixed").replace("%s", "$from ${Currencies.format(r.fixedFee, from)}"))
                            }
                        }
                        val link = links[r.route.id]
                        if (best && link != null) partnerButton(link, lang)
                    }
                }
                if (results.isEmpty() && from == to) li("route route-msg") { +t("calc.same") }
            }
            // The shareable result card ("How much does PayPal take from you?"). site.js fills it in, because
            // sharing needs JavaScript anyway; with it off the card simply stays hidden.
            div("rcard") {
                attributes["data-rcard"] = ""
                attributes["hidden"] = ""
            }
        }
    }

    /** "Open Wise" on the cheapest route. Referral links are marked sponsored and disclosed next to the button. */
    fun FlowContent.partnerButton(link: PartnerLink, lang: String = I18n.DEFAULT) {
        div("r-go") {
            a(href = link.url, classes = "btn btn-deep btn-sm", target = "_blank") {
                rel = if (link.referral) "sponsored noopener" else "noopener"
                +"${I18n.t(lang, "calc.open")} ${link.name}"
            }
            if (link.referral) span("r-note") { +I18n.t(lang, "calc.partner") }
        }
    }

    /** Card machine check: pay in the local currency, or let the machine convert? */
    fun FlowContent.cardCheck(rates: Rates, idPrefix: String = "cc") {
        val bill = 50.0
        val local = "EUR"
        val home = "USD"
        val fair = bill * rates.rate(local, home)
        val offered = Math.round(fair * 1.07 * 100) / 100.0
        form(classes = "cardcheck") {
            attributes["data-card"] = ""
            attributes["aria-label"] = "Card machine check"
            div("terminal") {
                attributes["aria-hidden"] = "true"
                div("t-screen") {
                    div("t-q") { +"Pay in which currency?" }
                    div("t-opts") {
                        span("t-opt") { attributes["data-t-local"] = ""; +"$local ${Currencies.format(bill, local)}" }
                        span("t-opt") { attributes["data-t-home"] = ""; +"$home ${Currencies.format(offered, home)}" }
                    }
                }
                div("t-keys") { repeat(12) { span {} } }
            }
            div("cc-fields") {
                div("cc-pair") {
                    amountField("bill", "Price on the bill", bill, idPrefix)
                    currencySelect("local", "Local currency", local, idPrefix)
                }
                div("cc-pair") {
                    amountField("offered", "Machine offers", offered, idPrefix)
                    currencySelect("home", "Your currency", home, idPrefix)
                }
                output("verdict") {
                    attributes["data-verdict"] = ""
                    attributes["for"] = "$idPrefix-bill $idPrefix-offered"
                    val extra = offered - fair
                    strong { +"Pay in $local." }
                    +(" Paying in $home costs $home ${Currencies.format(extra, home)} more " +
                        "(${"%.1f".format(java.util.Locale.US, extra / fair * 100)}% above the real rate).")
                }
            }
        }
    }
}
