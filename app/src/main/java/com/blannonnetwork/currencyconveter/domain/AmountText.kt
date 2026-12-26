package com.blannonnetwork.currencyconveter.domain

import kotlin.math.abs
import kotlin.math.ln

/**
 * Reads amounts the way people type them or copy them from a shop or bank: "$250.28", "KSh 32,000", "2 500,50 €".
 * Same rules as amountOf() in the website's site.js.
 */
object AmountText {
    private const val MAX_LENGTH = 20
    private const val GROUP = 3

    /** The number inside pasted text. A dot straight after a letter belongs to the currency ("Rs.500"), not the number. */
    private val NUMBER = Regex("(?:(?<!\\p{L})[.,])?\\d[\\d.,\\s\\u00A0\\u202F'’]*")
    private val REPEATED_MARK = Regex("([.,])[.,]+")
    private val PLAIN = Regex("\\d[\\d.,]*|[.,]\\d+")
    private val SPACERS = Regex("[\\s\\u00A0\\u202F'’]")
    private val WESTERN_GROUPS = Regex("\\d{1,3}([.,]\\d{3})+")
    private val LAKH_GROUPS = Regex("\\d{1,2}([.,]\\d{2})*[.,]\\d{3}")

    /** What an amount field should hold after typing or pasting [text]: digits, dots and commas only. */
    fun clean(text: String): String {
        val ascii = toAscii(text).trim()
        if (ascii == "." || ascii == ",") return ascii
        return NUMBER.find(ascii)?.value.orEmpty()
            .filter { it in '0'..'9' || it == '.' || it == ',' }
            .replace(REPEATED_MARK, "$1")
            .take(MAX_LENGTH)
    }

    /** The amount in [text], zero included, or null when it isn't a number: "1,250" is 1250 and "12,50" is 12.5. */
    fun parse(text: String): Double? {
        val compact = toAscii(text).replace(SPACERS, "")
        if (!PLAIN.matches(compact)) return null
        val decimalAt = decimalMark(compact)
        val whole = if (decimalAt >= 0) compact.take(decimalAt) else compact
        val fraction = if (decimalAt >= 0) compact.drop(decimalAt + 1) else ""
        val grouped = whole.any { !it.isDigit() }
        val readable = fraction.all { it.isDigit() } && (!grouped || WESTERN_GROUPS.matches(whole) || LAKH_GROUPS.matches(whole))
        val plain = "${whole.filter { it.isDigit() }.ifEmpty { "0" }}.${fraction.ifEmpty { "0" }}"
        return plain.takeIf { readable }?.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /**
     * An exchange rate. Rates often have three decimals, so "1,085" could be 1.085 or 1085: this picks the one nearer
     * to today's rate, [near].
     */
    fun parseRate(
        text: String,
        near: Double?,
    ): Double? {
        val value = parse(text)
        val asDecimal = text.takeIf { it.count { c -> c == ',' } == 1 && '.' !in it }?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0 }
        return when {
            value == null || asDecimal == null -> value
            near == null || near <= 0 -> asDecimal
            else -> listOf(asDecimal, value).minByOrNull { abs(ln(it / near)) }
        }
    }

    /** Where the decimal mark is, or -1. One comma with exactly three digits after it separates thousands, unless it follows 0. */
    private fun decimalMark(text: String): Int {
        val last = text.indexOfLast { it == '.' || it == ',' }
        if (last < 0) return -1
        val mark = text[last]
        val bothMarks = text.any { it != mark && !it.isDigit() }
        val thousands = mark == ',' && text.length - last - 1 == GROUP && text.take(last).trimStart('0').isNotEmpty()
        return if (bothMarks || (text.count { it == mark } == 1 && !thousands)) last else -1
    }

    /** Arabic and Persian keyboards type their own digits and marks. */
    private fun toAscii(text: String): String =
        buildString {
            text.forEach { c ->
                when {
                    c == '٫' -> append('.')
                    c == '٬' -> append(',')
                    c.isDigit() -> append(c.digitToInt())
                    else -> append(c)
                }
            }
        }
}
