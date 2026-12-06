package com.blannonnetwork.monitorate.site.content

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Rates against USD (1 USD = n units). */
data class Rates(val perUsd: Map<String, Double>, val date: String, val live: Boolean) {
    fun rate(from: String, to: String): Double {
        val f = perUsd[from] ?: error("No rate for $from")
        val t = perUsd[to] ?: error("No rate for $to")
        return t / f
    }
}

data class Currency(val code: String, val name: String, val decimals: Int = 2)

object Currencies {
    val all = listOf(
        Currency("USD", "US dollar"),
        Currency("EUR", "Euro"),
        Currency("GBP", "British pound"),
        Currency("KES", "Kenyan shilling"),
        Currency("AED", "UAE dirham"),
        Currency("SAR", "Saudi riyal"),
        Currency("QAR", "Qatari riyal"),
        Currency("CAD", "Canadian dollar"),
        Currency("AUD", "Australian dollar"),
        Currency("CHF", "Swiss franc"),
        Currency("UGX", "Ugandan shilling", 0),
        Currency("TZS", "Tanzanian shilling", 0),
        Currency("RWF", "Rwandan franc", 0),
        Currency("NGN", "Nigerian naira"),
        Currency("ZAR", "South African rand"),
        Currency("INR", "Indian rupee"),
        Currency("JPY", "Japanese yen", 0),
    )
    private val byCode = all.associateBy { it.code }

    operator fun get(code: String): Currency = byCode.getValue(code)

    /**
     * Sample rates used only when today's rates can't be downloaded (offline builds and tests).
     * The page then says so instead of passing them off as today's.
     */
    val sample = Rates(
        perUsd = mapOf(
            "USD" to 1.0, "EUR" to 0.86, "GBP" to 0.75, "KES" to 129.3, "AED" to 3.6725, "SAR" to 3.75,
            "QAR" to 3.64, "CAD" to 1.39, "AUD" to 1.52, "CHF" to 0.8, "UGX" to 3600.0, "TZS" to 2450.0,
            "RWF" to 1450.0, "NGN" to 1450.0, "ZAR" to 17.3, "INR" to 89.0, "JPY" to 155.0,
        ),
        date = "sample rates",
        live = false,
    )

    fun format(amount: Double, code: String): String {
        val decimals = if (amount >= 10_000) 0 else byCode[code]?.decimals ?: 2
        val pattern = if (decimals == 0) "#,##0" else "#,##0." + "0".repeat(decimals)
        return DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(amount)
    }

    fun rate(value: Double): String {
        val pattern = when {
            value >= 100 -> "#,##0.00"
            value >= 1 -> "#,##0.0000"
            else -> "0.000000"
        }
        return DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(value)
    }
}
