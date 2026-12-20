package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.content.Seasons
import com.blannonnetwork.monitorate.site.views.I18n
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.time.LocalDate

class SeasonsTest {
    private fun at(date: String, zone: String?) = Seasons.at(LocalDate.parse(date), zone)?.id

    @Test
    fun `the site and the app use the same holiday calendar`() {
        val app = File("../app/src/main/assets/seasons.json")
        if (app.exists()) assertEquals(app.readText(), Seasons.raw, "website seasons.json must match app/src/main/assets/seasons.json")
    }

    @Test
    fun `christmas shows everywhere in December and the site goes back to normal by itself`() {
        assertEquals("christmas", at("2026-12-20", "Europe/London"))
        assertEquals("christmas", at("2026-12-25", "America/New_York"))
        assertEquals("christmas", at("2026-12-25", null))
        assertEquals("new-year", at("2026-12-31", "Africa/Lagos"))
        assertEquals("new-year", at("2027-01-02", "Asia/Tokyo"))
        assertNull(at("2027-01-03", "Europe/London"))
        assertNull(at("2026-11-30", "Africa/Nairobi"))
    }

    @Test
    fun `regional days win over worldwide ones, only in their region`() {
        assertEquals("jamhuri", at("2026-12-12", "Africa/Nairobi"))
        assertEquals("christmas", at("2026-12-12", "Europe/Paris"))
        assertEquals("madaraka", at("2027-06-01", "Africa/Nairobi"))
        assertNull(at("2027-06-01", "Europe/Paris"))
        assertEquals("lunar-new-year", at("2027-02-06", "Asia/Shanghai"))
        assertNull(at("2027-02-06", "Europe/Berlin"))
        assertEquals("ramadan", at("2027-02-20", "Asia/Dubai"))
        assertEquals("eid-al-fitr", at("2027-03-10", "Asia/Dubai"))
        assertEquals("eid-al-fitr", at("2027-03-10", "Africa/Nairobi"))
        assertNull(at("2027-02-20", "Africa/Nairobi"))
        assertEquals("diwali", at("2027-10-29", "Asia/Kolkata"))
    }

    @Test
    fun `every holiday has a greeting in every language, a look the stylesheet draws and real dates`() {
        val book = Seasons.book
        book.seasons.forEach { s ->
            assertTrue("season.${s.id}" in I18n.seasonKeys, "no greeting for ${s.id}")
            I18n.languages.keys.forEach { lang -> assertTrue(I18n.t(lang, "season.${s.id}").contains("MonitoRate")) }
            assertTrue(s.look in Seasons.looks, "site.css has no look '${s.look}'")
            s.regions.forEach { assertTrue(it == "*" || it in book.regions, "unknown region $it") }
            s.dates.forEach { (from, to) ->
                assertEquals(from.length, to.length)
                if (from.length == 10) {
                    assertTrue(LocalDate.parse(from) <= LocalDate.parse(to), "${s.id} $from..$to")
                } else {
                    LocalDate.parse("2028-$from")
                    LocalDate.parse("2028-$to")
                }
            }
        }
        val css = requireNotNull(javaClass.getResource("/site.css")).readText()
        Seasons.looks.forEach { assertTrue("[data-season=$it]" in css, "site.css misses $it") }
    }
}
