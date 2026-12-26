package com.blannonnetwork.currencyconveter.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Tells which currency a typed or pasted amount is in: "£72" is pounds even while euros are selected.
 * Same table and rules as currencyOf() in the website's site.js.
 */
object CurrencySign {
    /** The currencies each mark can mean, the usual one first. */
    private val SIGNS =
        mapOf(
            "$" to "USD CAD AUD NZD SGD HKD MXN COP", "£" to "GBP EGP", "€" to "EUR", "¥" to "JPY CNY", "₹" to "INR", "₦" to "NGN",
            "₵" to "GHS", "₱" to "PHP", "₫" to "VND", "₩" to "KRW", "₺" to "TRY", "฿" to "THB", "৳" to "BDT", "₽" to "RUB", "₴" to "UAH",
            "₪" to "ILS", "r$" to "BRL", "s$" to "SGD", "a$" to "AUD", "c$" to "CAD", "mex$" to "MXN", "e£" to "EGP", "gh₵" to "GHS",
            "us" to "USD", "ksh" to "KES", "kshs" to "KES", "tsh" to "TZS", "tshs" to "TZS", "ush" to "UGX", "sh" to "KES UGX TZS",
            "shs" to "KES UGX TZS", "rs" to "INR PKR NPR LKR", "re" to "INR PKR NPR LKR", "kr" to "SEK NOK DKK ISK", "zł" to "PLN",
            "kč" to "CZK", "ft" to "HUF", "lei" to "RON MDL", "fr" to "CHF XOF XAF RWF", "sfr" to "CHF", "rm" to "MYR", "rp" to "IDR",
            "cfa" to "XOF XAF", "fcfa" to "XOF XAF", "f cfa" to "XOF XAF", "dh" to "AED MAD", "dhs" to "AED MAD", "sr" to "SAR",
            "qr" to "QAR", "br" to "ETB", "rmb" to "CNY",
        ).mapValues { it.value.split(' ') }

    /** One letter counts only in front of the number ("R250"): behind it can mean thousands or millions ("250K"). */
    private val FRONT_SIGNS = mapOf("r" to listOf("ZAR"), "n" to listOf("NGN"))

    private val DIGIT = Regex("\\d")
    private val SPACES = Regex("\\s+")
    private val LETTERS_AND_SIGN = Regex("([a-z]{2,3})\\s?(\\p{Sc})")
    private val ANY_SIGN = Regex("\\p{Sc}")

    /**
     * The currency [text] names, out of the [known] ones, else [selected]. A sign several currencies use keeps
     * [selected] if it fits; "$", "£" and "¥" otherwise mean USD, GBP and JPY, and marks without one usual owner
     * ("Rs", "kr") mean [other], the other currency in play, if that fits.
     */
    fun currencyOf(
        text: String,
        selected: String,
        known: Set<String>,
        other: String? = null,
    ): String {
        // NFKC turns look-alikes such as the full-width yen sign and hard spaces into the usual ones.
        val plain = Normalizer.normalize(text, Normalizer.Form.NFKC).trim()
        val codes = named(plain, known)
        val shared = other?.takeIf { it in codes && plain.none { c -> c in "$£¥" } }
        return if (selected in codes) selected else shared ?: codes.firstOrNull() ?: selected
    }

    private fun named(
        text: String,
        known: Set<String>,
    ): List<String> {
        val first = DIGIT.find(text)?.range?.first
        // A sign typed before any number counts already, because the amount field itself keeps only digits.
        if (first == null) return if (ANY_SIGN.containsMatchIn(text)) meanings(text, true, known) else emptyList()
        val front = beside(text.take(first).trimEnd('.', ',', ' '), true, known)
        val back = beside(text.drop(text.indexOfLast { it.isDigit() } + 1), false, known)
        return if (front.isEmpty() || back.isEmpty()) front + back else front.filter { it in back }
    }

    /** The currencies named in the words on one side of the number. In a sentence only the word next to it counts. */
    private fun beside(
        side: String,
        front: Boolean,
        known: Set<String>,
    ): List<String> {
        val words = side.trim().split(SPACES)
        val next = if (front) words.last() else words.first()
        return meanings(side, front, known).ifEmpty {
            // Lowercase words in a sentence ("250 all in") are words, not currency codes.
            if (words.size > 1 && (ANY_SIGN.containsMatchIn(next) || next.any { it.isUpperCase() })) meanings(next, front, known) else emptyList()
        }
    }

    private fun meanings(
        side: String,
        front: Boolean,
        known: Set<String>,
    ): List<String> {
        val mark = side.trim().trimEnd('.').lowercase(Locale.ROOT).replace(SPACES, " ")
        val code = mark.uppercase(Locale.ROOT)
        val withLetters =
            LETTERS_AND_SIGN.matchEntire(mark)?.destructured?.let { (letters, sign) ->
                SIGNS[sign]?.filter { it.startsWith(letters.uppercase(Locale.ROOT)) }
            }
        val codes = if (code in known) listOf(code) else SIGNS[mark] ?: FRONT_SIGNS[mark].takeIf { front } ?: withLetters
        return codes.orEmpty().filter { it in known }
    }
}
