package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.CurrencySign
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencySignTest {
    private val known =
        setOf("USD", "EUR", "GBP", "KES", "CAD", "INR", "PKR", "ZAR", "EGP", "SEK", "NOK", "JPY", "CNY", "ALL", "MAD")

    private fun check(
        text: String,
        selected: String,
        expected: String,
        other: String? = null,
    ) = assertEquals("$text with $selected", expected, CurrencySign.currencyOf(text, selected, known, other))

    @Test
    fun theSignOrCodeSaysTheCurrency() {
        check("£72", "EUR", "GBP")
        check("72£", "EUR", "GBP")
        check("£", "EUR", "GBP")
        check("72 gbp", "EUR", "GBP")
        check("2 500,50 €", "USD", "EUR")
        check("KSh 32,000", "USD", "KES")
        check("Ksh.32,000/=", "USD", "KES")
        check("R250", "USD", "ZAR")
        check("US$ 2.99/mo", "EUR", "USD")
        check("Total: £72 today", "EUR", "GBP")
    }

    @Test
    fun plainNumbersAndUnclearTextChangeNothing() {
        listOf("", "72", "1,250.50", "72.", ".5", "r", "250K", "250 all in", "₴500", "$250 KES").forEach { check(it, "EUR", "EUR") }
    }

    @Test
    fun sharedSignsKeepTheSelectedCurrencyWhenItUsesThem() {
        check("$72", "CAD", "CAD")
        check("$72", "EUR", "USD", other = "CAD")
        check("¥72", "CNY", "CNY")
        check("￥72", "EUR", "JPY")
        check("Rs.500", "PKR", "PKR")
        check("Rs.500", "USD", "PKR", other = "PKR")
        check("Rs.500", "USD", "INR", other = "KES")
        check("CA$72", "USD", "CAD")
        check("$72 CAD", "USD", "CAD")
    }
}
