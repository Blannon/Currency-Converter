package com.blannonnetwork.currencyconveter

import com.blannonnetwork.currencyconveter.domain.Seasons
import com.blannonnetwork.currencyconveter.presentation.ui.SeasonStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class SeasonsTest {
    private val book = requireNotNull(Seasons.parse(File("src/main/assets/seasons.json").readText()))

    private fun at(
        date: String,
        zone: String?,
    ) = Seasons.at(book, date, zone)?.id

    @Test
    fun christmasThenNewYearThenBackToNormalByItself() {
        assertEquals("christmas", at("2026-12-20", "Europe/London"))
        assertEquals("christmas", at("2026-12-25", null))
        assertEquals("new-year", at("2026-12-31", "America/New_York"))
        assertEquals("new-year", at("2027-01-01", "Asia/Tokyo"))
        assertNull(at("2027-01-03", "Europe/London"))
        assertNull(at("2027-07-15", "Africa/Nairobi"))
    }

    @Test
    fun regionalDaysOnlyInTheirRegion() {
        assertEquals("jamhuri", at("2026-12-12", "Africa/Nairobi"))
        assertEquals("christmas", at("2026-12-12", "Europe/Paris"))
        assertEquals("mashujaa", at("2027-10-20", "Africa/Nairobi"))
        assertNull(at("2027-10-20", "Europe/Paris"))
        assertEquals("eid-al-fitr", at("2027-03-10", "Africa/Nairobi"))
        assertEquals("ramadan", at("2027-02-20", "Asia/Dubai"))
        assertEquals("lunar-new-year", at("2027-02-06", "Asia/Shanghai"))
        assertEquals("diwali", at("2027-10-29", "Asia/Kolkata"))
    }

    @Test
    fun everyHolidayHasAGreetingAndABadge() {
        book.seasons.forEach {
            assertNotNull("no greeting for ${it.id}", SeasonStyle.greeting(it.id))
            assertNotNull("no badge for ${it.look}", SeasonStyle.badge(it.look))
        }
    }

    @Test
    fun aBrokenFileMeansTheNormalLook() {
        assertNull(Seasons.parse("not json"))
    }
}
