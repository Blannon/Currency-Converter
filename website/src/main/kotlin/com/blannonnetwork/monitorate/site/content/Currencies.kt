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

/** [plural] reads naturally after a number: "100 Kenyan shillings". */
data class Currency(val code: String, val name: String, val plural: String, val decimals: Int = 2)

/** Currencies the site and its pair pages cover, chosen for where people send, earn and travel worldwide. */
object Currencies {
    val all = listOf(
        Currency("USD", "US dollar", "US dollars", 2),
        Currency("EUR", "Euro", "euros", 2),
        Currency("GBP", "British pound", "British pounds", 2),
        Currency("KES", "Kenyan shilling", "Kenyan shillings", 2),
        Currency("AED", "UAE dirham", "UAE dirhams", 2),
        Currency("SAR", "Saudi riyal", "Saudi riyals", 2),
        Currency("QAR", "Qatari riyal", "Qatari riyals", 2),
        Currency("KWD", "Kuwaiti dinar", "Kuwaiti dinars", 3),
        Currency("OMR", "Omani rial", "Omani rials", 3),
        Currency("BHD", "Bahraini dinar", "Bahraini dinars", 3),
        Currency("CAD", "Canadian dollar", "Canadian dollars", 2),
        Currency("AUD", "Australian dollar", "Australian dollars", 2),
        Currency("NZD", "New Zealand dollar", "New Zealand dollars", 2),
        Currency("CHF", "Swiss franc", "Swiss francs", 2),
        Currency("SEK", "Swedish krona", "Swedish kronor", 2),
        Currency("NOK", "Norwegian krone", "Norwegian kroner", 2),
        Currency("DKK", "Danish krone", "Danish kroner", 2),
        Currency("PLN", "Polish zloty", "Polish zlotys", 2),
        Currency("TRY", "Turkish lira", "Turkish lira", 2),
        Currency("UGX", "Ugandan shilling", "Ugandan shillings", 0),
        Currency("TZS", "Tanzanian shilling", "Tanzanian shillings", 0),
        Currency("RWF", "Rwandan franc", "Rwandan francs", 0),
        Currency("ETB", "Ethiopian birr", "Ethiopian birr", 2),
        Currency("NGN", "Nigerian naira", "Nigerian naira", 2),
        Currency("GHS", "Ghanaian cedi", "Ghanaian cedis", 2),
        Currency("ZAR", "South African rand", "South African rand", 2),
        Currency("EGP", "Egyptian pound", "Egyptian pounds", 2),
        Currency("MAD", "Moroccan dirham", "Moroccan dirhams", 2),
        Currency("XOF", "West African CFA franc", "West African CFA francs", 0),
        Currency("XAF", "Central African CFA franc", "Central African CFA francs", 0),
        Currency("INR", "Indian rupee", "Indian rupees", 2),
        Currency("PKR", "Pakistani rupee", "Pakistani rupees", 2),
        Currency("BDT", "Bangladeshi taka", "Bangladeshi taka", 2),
        Currency("NPR", "Nepalese rupee", "Nepalese rupees", 2),
        Currency("LKR", "Sri Lankan rupee", "Sri Lankan rupees", 2),
        Currency("PHP", "Philippine peso", "Philippine pesos", 2),
        Currency("IDR", "Indonesian rupiah", "Indonesian rupiah", 0),
        Currency("MYR", "Malaysian ringgit", "Malaysian ringgit", 2),
        Currency("THB", "Thai baht", "Thai baht", 2),
        Currency("VND", "Vietnamese dong", "Vietnamese dong", 0),
        Currency("SGD", "Singapore dollar", "Singapore dollars", 2),
        Currency("HKD", "Hong Kong dollar", "Hong Kong dollars", 2),
        Currency("CNY", "Chinese yuan", "Chinese yuan", 2),
        Currency("JPY", "Japanese yen", "Japanese yen", 0),
        Currency("KRW", "South Korean won", "South Korean won", 0),
        Currency("MXN", "Mexican peso", "Mexican pesos", 2),
        Currency("BRL", "Brazilian real", "Brazilian reais", 2),
        Currency("COP", "Colombian peso", "Colombian pesos", 0),
    )
    private val byCode = all.associateBy { it.code }

    operator fun get(code: String): Currency = byCode.getValue(code)

    fun contains(code: String) = code in byCode

    /**
     * Sample rates used only when today's rates can't be downloaded (offline builds and tests).
     * The page then says so instead of passing them off as today's.
     */
    val sample = Rates(
        perUsd = mapOf("USD" to 1.0, "EUR" to 0.86, "GBP" to 0.75, "KES" to 129.3, "AED" to 3.6725, "SAR" to 3.75, "QAR" to 3.64, "KWD" to 0.307, "OMR" to 0.3845, "BHD" to 0.376, "CAD" to 1.39, "AUD" to 1.52, "NZD" to 1.74, "CHF" to 0.8, "SEK" to 9.4, "NOK" to 10.1, "DKK" to 6.4, "PLN" to 3.65, "TRY" to 42.0, "UGX" to 3600.0, "TZS" to 2450.0, "RWF" to 1450.0, "ETB" to 140.0, "NGN" to 1450.0, "GHS" to 12.0, "ZAR" to 17.3, "EGP" to 48.0, "MAD" to 9.3, "XOF" to 564.0, "XAF" to 564.0, "INR" to 89.0, "PKR" to 280.0, "BDT" to 120.0, "NPR" to 142.0, "LKR" to 300.0, "PHP" to 58.0, "IDR" to 16500.0, "MYR" to 4.2, "THB" to 32.5, "VND" to 26000.0, "SGD" to 1.3, "HKD" to 7.78, "CNY" to 7.1, "JPY" to 155.0, "KRW" to 1400.0, "MXN" to 18.5, "BRL" to 5.4, "COP" to 3900.0),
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
