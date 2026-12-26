package com.blannonnetwork.monitorate.site.content

import kotlinx.serialization.Serializable

/**
 * Landed cost for importers: goods + shipping + insurance, then the destination's duty, extra tariffs, fees and
 * VAT/GST, converted at the mid-market rate. Rates live in resources/import-costs.json. They are typical rates
 * for a product category, not the rate for a specific HS code, so every page labels them as estimates and links
 * the official source. site.js runs the same formula in the browser; keep the two in step.
 */
@Serializable
enum class TaxBase {
    /** The customs value: goods, plus shipping and insurance when the country values goods CIF. */
    VALUE,

    /** A percentage of the duty itself, such as India's Social Welfare Surcharge. */
    DUTY,

    /** Customs value (with any uplift) plus duty and extra tariffs. Most VAT and GST. */
    DUTY_PAID,

    /** Everything so far: goods, shipping, insurance, duty, tariffs, fees and earlier taxes. */
    LANDED,
}

@Serializable
data class ImportCategory(val id: String, val name: String)

@Serializable
data class ImportOrigin(val code: String, val name: String, val currency: String)

@Serializable
data class ImportTax(
    val name: String,
    val percent: Double,
    val base: TaxBase = TaxBase.DUTY_PAID,
    /** VAT-registered businesses can usually claim it back. */
    val recoverable: Boolean = true,
    /** Extra percentage of the customs value added to the tax base (South Africa adds 10%). */
    val upliftPercent: Double = 0.0,
    val byCategory: Map<String, Double> = emptyMap(),
) {
    fun rate(category: String) = byCategory[category] ?: percent
}

/** A percentage fee (with an optional floor and cap) and/or a fixed amount, in the destination's currency. */
@Serializable
data class ImportFee(
    val name: String,
    val percent: Double = 0.0,
    val base: TaxBase = TaxBase.VALUE,
    val fixed: Double = 0.0,
    val min: Double? = null,
    val max: Double? = null,
)

/** An extra tariff on goods from some origins. "*" matches any origin; the first match wins. */
@Serializable
data class ImportSurcharge(val name: String, val percent: Double, val origins: List<String>, val note: String = "")

/**
 * A trade deal that can lower duty to 0. [internal] means no customs at all (a single market); [auto] means a
 * customs union that applies without a choice. Other deals need a certificate of origin, so the visitor ticks them.
 */
@Serializable
data class ImportPreference(
    val name: String,
    val origins: List<String>,
    val auto: Boolean = false,
    val internal: Boolean = false,
    val note: String = "",
    /** The deal removes duty but not the extra tariffs. */
    val keepSurcharge: Boolean = false,
)

@Serializable
data class Authority(val name: String, val url: String)

@Serializable
data class ImportCountry(
    val code: String,
    val name: String,
    val slug: String,
    val currency: String,
    /** CIF: duty on goods + shipping + insurance. FOB: duty on the goods only. */
    val valuation: String = "CIF",
    val duty: Map<String, Double>,
    val taxes: List<ImportTax> = emptyList(),
    val fees: List<ImportFee> = emptyList(),
    val surcharges: List<ImportSurcharge> = emptyList(),
    val preferences: List<ImportPreference> = emptyList(),
    val notes: List<String> = emptyList(),
    val authority: Authority,
    val tariffUrl: String? = null,
    /** When this country was last checked, if later than the whole book. */
    val checked: String? = null,
) {
    val path get() = "import-duty/$slug/"
    val cif get() = valuation == "CIF"
}

@Serializable
data class ImportBook(
    val checked: String,
    val categories: List<ImportCategory>,
    val groups: Map<String, List<String>>,
    val origins: List<ImportOrigin>,
    val countries: List<ImportCountry>,
)

data class CostLine(val label: String, val amount: Double, val kind: String, val recoverable: Boolean = false)

data class LandedCost(
    val lines: List<CostLine>,
    val total: Double,
    /** Duty, tariffs, fees and taxes together. */
    val charges: Double,
    val recoverable: Double,
    val preference: ImportPreference?,
    val surcharge: ImportSurcharge?,
)

data class SupplierPayment(val route: Route, val pay: Double, val extra: Double, val extraPercent: Double)

object ImportCosts {
    val book: ImportBook by lazy {
        val text = requireNotNull(javaClass.getResource("/import-costs.json")) { "import-costs.json missing" }.readText()
        RouteBook.json.decodeFromString(ImportBook.serializer(), text)
    }

    val supplierRoutes: RouteCatalog by lazy {
        val text = requireNotNull(javaClass.getResource("/supplier-routes.json")) { "supplier-routes.json missing" }.readText()
        RouteBook.json.decodeFromString(RouteCatalog.serializer(), text)
    }

    val raw: String by lazy { requireNotNull(javaClass.getResource("/import-costs.json")).readText() }

    fun country(code: String) = book.countries.first { it.code == code }

    fun bySlug(slug: String) = book.countries.firstOrNull { it.slug == slug }

    fun originName(code: String) =
        book.origins.firstOrNull { it.code == code }?.name ?: book.countries.firstOrNull { it.code == code }?.name
            ?: if (code == "CD") "DR Congo" else java.util.Locale.of("", code).getDisplayCountry(java.util.Locale.ENGLISH)

    private fun matches(origins: List<String>, origin: String) = origins.any { o ->
        o == "*" || o == origin || (o.startsWith("@") && origin in book.groups[o.drop(1)].orEmpty())
    }

    /** The trade deal that covers goods from [origin], if any; buying at home counts as internal. */
    fun preferenceFor(dest: ImportCountry, origin: String): ImportPreference? =
        if (origin == dest.code) ImportPreference("Bought in ${dest.name}", listOf(origin), internal = true)
        else dest.preferences.firstOrNull { matches(it.origins, origin) }

    fun surchargeFor(dest: ImportCountry, origin: String) = dest.surcharges.firstOrNull { matches(it.origins, origin) }

    /**
     * Amounts are in the invoice currency; the result is in the destination's currency.
     * [claimPreference] applies a deal that needs a certificate of origin; customs unions apply anyway.
     */
    fun landed(
        dest: ImportCountry,
        origin: String,
        category: String,
        goods: Double,
        shipping: Double,
        insurance: Double,
        invoiceCurrency: String,
        rates: Rates,
        claimPreference: Boolean = false,
        dutyOverride: Double? = null,
        vatOverride: Double? = null,
    ): LandedCost {
        val fx = rates.rate(invoiceCurrency, dest.currency)
        val g = goods * fx
        val s = shipping * fx
        val i = insurance * fx
        val value = if (dest.cif) g + s + i else g
        val pref = preferenceFor(dest, origin)
        val applied = pref?.takeIf { it.internal || it.auto || claimPreference }
        val internal = applied?.internal == true
        val lines = mutableListOf(
            CostLine("Goods", g, "base"),
            CostLine("Shipping and insurance", s + i, "base"),
        )
        val dutyRate = if (applied != null) 0.0 else dutyOverride ?: dest.duty[category] ?: dest.duty.getValue("general")
        val duty = value * dutyRate / 100
        if (!internal) lines += CostLine("Import duty (${pct(dutyRate)})", duty, "duty")
        val sur = if (applied != null && !applied.keepSurcharge) null else surchargeFor(dest, origin)
        val surAmount = sur?.let { value * it.percent / 100 } ?: 0.0
        if (sur != null) lines += CostLine("${sur.name} (${pct(sur.percent)})", surAmount, "duty")
        var fees = 0.0
        if (!internal) dest.fees.forEach { f ->
            var a = f.fixed + when (f.base) {
                TaxBase.DUTY -> duty * f.percent / 100
                else -> value * f.percent / 100
            }
            f.min?.let { a = maxOf(a, it) }
            f.max?.let { a = minOf(a, it) }
            fees += a
            lines += CostLine(f.name + if (f.percent > 0 && f.fixed == 0.0) " (${pct(f.percent)})" else "", a, "fee")
        }
        var taxes = 0.0
        var recoverable = 0.0
        dest.taxes.forEachIndexed { n, t ->
            val rate = if (n == 0 && vatOverride != null) vatOverride else t.rate(category)
            val base = when (t.base) {
                TaxBase.VALUE -> value
                TaxBase.DUTY -> duty
                TaxBase.DUTY_PAID -> value * (1 + t.upliftPercent / 100) + duty + surAmount
                TaxBase.LANDED -> g + s + i + duty + surAmount + fees + taxes
            }
            val a = base * rate / 100
            taxes += a
            if (t.recoverable) recoverable += a
            lines += CostLine("${t.name} (${pct(rate)})", a, "tax", t.recoverable)
        }
        val charges = duty + surAmount + fees + taxes
        return LandedCost(lines, g + s + i + charges, charges, recoverable, pref, sur)
    }

    /**
     * What each way of paying a supplier costs, from [from] (the importer's money) so that [target] of [to]
     * arrives in full. Exchange-rate markups only apply when the two currencies differ. Cheapest first. Routes
     * that aren't open to businesses in [country] are left out.
     */
    fun payments(target: Double, from: String, to: String, rates: Rates, country: String? = null): List<SupplierPayment> {
        val rate = rates.rate(from, to)
        val ideal = target / rate
        if (!(ideal > 0)) return emptyList()
        val usdFrom = rates.rate("USD", from)
        val usdTo = rates.rate("USD", to)
        return supplierRoutes.routes.filter { r -> country == null || r.availableIn?.contains(country) != false }.map { r ->
            val markup = if (from == to) 0.0 else r.fxMarkupPercent
            val needed = (target + r.lastMileFeeUsd * usdTo) / (1 - markup / 100) / rate
            val pay = needed / (1 - r.percentFee / 100) + r.fixedFeeUsd * usdFrom
            SupplierPayment(r, pay, pay - ideal, (pay - ideal) / ideal * 100)
        }.sortedBy { it.pay }
    }

    fun pct(v: Double): String = (if (v % 1.0 == 0.0) "%.0f" else if ((v * 10) % 1.0 == 0.0) "%.1f" else "%.2f")
        .format(java.util.Locale.US, v).let { if (it.contains('.')) it.trimEnd('0').trimEnd('.') else it } + "%"
}
