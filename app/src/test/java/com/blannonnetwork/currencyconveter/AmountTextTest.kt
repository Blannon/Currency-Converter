package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.AmountText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountTextTest {
    @Test
    fun readsAmountsCopiedFromOtherSites() {
        mapOf(
            "$250.28" to 250.28,
            "US$ 250.28" to 250.28,
            "250.28 USD" to 250.28,
            "$2.99/mo" to 2.99,
            "KSh 32,000" to 32_000.0,
            "KSh 2,500/=" to 2500.0,
            "Rs.500" to 500.0,
            "Rs. 1,00,000.50" to 100_000.5,
            "2.500,50 €" to 2500.5,
            "2 500,50 €" to 2500.5,
            "CHF 1'250.00" to 1250.0,
            "٢٥٠٫٢٨" to 250.28,
            "1,250" to 1250.0,
            "12,50" to 12.5,
            "0,925" to 0.925,
            ".5" to 0.5,
            "250." to 250.0,
            "1,234,567" to 1_234_567.0,
        ).forEach { (text, expected) -> assertEquals(text, expected, AmountText.parse(AmountText.clean(text)) ?: Double.NaN, 1e-9) }
    }

    @Test
    fun cleanKeepsWhatIsBeingTyped() {
        assertEquals("", AmountText.clean(""))
        assertEquals(".", AmountText.clean("."))
        assertEquals("12.", AmountText.clean("12.."))
        assertEquals("1,250.5", AmountText.clean("1,250.5"))
        assertEquals("", AmountText.clean("abc"))
    }

    @Test
    fun refusesWhatIsNotAnAmount() {
        listOf("", ".", "abc", "-5", "1e9", "1.2,3.4", "12,34,5").forEach { assertNull(it, AmountText.parse(it)) }
    }

    @Test
    fun ratesUseTodaysRateToReadAComma() {
        assertEquals(1.085, AmountText.parseRate("1,085", 1.09)!!, 1e-9)
        assertEquals(15_900.0, AmountText.parseRate("15,900", 16_100.0)!!, 1e-9)
        assertEquals(1.085, AmountText.parseRate("1,085", null)!!, 1e-9)
        assertEquals(129.5, AmountText.parseRate("129.5", 129.0)!!, 1e-9)
    }
}
