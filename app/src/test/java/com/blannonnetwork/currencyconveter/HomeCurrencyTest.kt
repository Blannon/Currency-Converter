package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.HomeCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class HomeCurrencyTest {
    private val all = setOf("USD", "EUR", "GBP", "KES", "XOF", "XAF", "NGN", "CAD", "AUD", "JPY", "AED", "INR", "MXN")

    @Test
    fun networkCountryWinsOverUsEnglishLocale() {
        assertEquals("KES", HomeCurrency.guess(listOf("ke", null), "UTC", "US", all))
    }

    @Test
    fun timeZoneBeatsTheLanguageRegion() {
        // A phone set to US English in Nairobi, with no SIM: the time zone says Kenya.
        assertEquals("KES", HomeCurrency.guess(listOf(null, null), "Africa/Nairobi", "US", all))
    }

    @Test
    fun cfaCountriesAndZonesMapToTheRightFranc() {
        assertEquals("XOF", HomeCurrency.guess(listOf("SN"), null, null, all))
        assertEquals("XOF", HomeCurrency.guess(emptyList(), "Africa/Abidjan", null, all))
        assertEquals("XAF", HomeCurrency.guess(listOf("CM"), null, null, all))
        assertEquals("XAF", HomeCurrency.guess(emptyList(), "Africa/Douala", "FR", all))
    }

    @Test
    fun broadZonesFallBackLikeTheWebsite() {
        assertEquals("EUR", HomeCurrency.guess(emptyList(), "Europe/Berlin", null, all))
        assertEquals("GBP", HomeCurrency.guess(emptyList(), "Europe/London", null, all))
        assertEquals("AUD", HomeCurrency.guess(emptyList(), "Australia/Sydney", null, all))
        assertEquals("USD", HomeCurrency.guess(emptyList(), "America/Chicago", null, all))
    }

    @Test
    fun ignoresCurrenciesTheRateTableLacks() {
        assertNull(HomeCurrency.guess(listOf("SN"), null, null, setOf("USD", "EUR")))
    }

    @Test
    fun startingPairFollowsTheWebsiteStory() {
        assertEquals("USD" to "KES", HomeCurrency.startingPair("KES"))
        assertEquals("USD" to "XOF", HomeCurrency.startingPair("XOF"))
        assertEquals("GBP" to "EUR", HomeCurrency.startingPair("GBP"))
        assertEquals("EUR" to "USD", HomeCurrency.startingPair("EUR"))
        assertEquals("USD" to "EUR", HomeCurrency.startingPair("USD"))
        assertEquals("USD" to "EUR", HomeCurrency.startingPair(null))
    }

    @Test
    fun startingFavoritesLeadWithHomeAndSkipTheFromCurrency() {
        val favorites = HomeCurrency.startingFavorites("XAF", "USD" to "XAF")
        assertEquals("XAF", favorites.first())
        assertFalse("USD" in favorites)
        assertEquals(4, favorites.size)
    }
}
