package com.blannonnetwork.currencyconveter.moneylog

import com.blannonnetwork.currencyconveter.domain.RateTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.io.path.createTempDirectory

class MoneyLogTest {
    private fun entry(
        id: Long,
        service: String = "PayPal",
        day: String = "2026-05-10",
        sent: Double = 100.0,
        code: String = "USD",
        received: Double = 12_000.0,
        rate: Double? = 125.0,
    ) = MoneyEntry(id, day, service, sent, code, received, "KES", marketRate = rate, rateDay = day)

    @Test
    fun costIsWhatWasSentMinusWhatArrivedIsWorth() {
        val e = entry(1)
        // 12,000 KES at 125 is worth 96 USD, so 4 of the 100 USD were lost.
        assertEquals(4.0, e.cost!!, 1e-9)
        assertEquals(4.0, e.costPercent!!, 1e-9)
        assertEquals(12_500.0, e.marketValue!!, 1e-9)
        assertTrue(entry(2, received = 12_600.0).cost!! < 0)
        assertNull(entry(3, rate = null).cost)
    }

    @Test
    fun totalsNeverMixSentCurrencies() {
        val totals =
            MoneyLog.totals(
                listOf(
                    entry(1),
                    entry(2, service = "paypal", received = 11_875.0),
                    entry(3, service = "Wise", received = 12_450.0),
                    entry(4, service = "Bank", code = "EUR", rate = 150.0, received = 14_250.0),
                    entry(5, rate = null),
                ),
            )
        assertEquals(listOf("USD", "EUR"), totals.map { it.code })
        val usd = totals.first()
        assertEquals(300.0, usd.sent, 1e-9)
        assertEquals(4.0 + 5.0 + 0.4, usd.cost, 1e-9)
        // "PayPal" and "paypal" are one service, and the costliest comes first.
        assertEquals(listOf("PayPal", "Wise"), usd.services.map { it.service })
        assertEquals(9.0, usd.services.first().cost, 1e-9)
        assertEquals(4.5, usd.services.first().percent, 1e-9)
        assertEquals(5.0, totals.last().cost, 1e-9)
    }

    @Test
    fun freeUsersGetFiveEntries() {
        assertTrue(MoneyLog.canAdd(4, isPro = false))
        assertFalse(MoneyLog.canAdd(5, isPro = false))
        assertTrue(MoneyLog.canAdd(500, isPro = true))
    }

    @Test
    fun readsAmountsTheWayPeopleTypeThem() {
        mapOf(
            "1234.56" to 1234.56,
            "1,234.56" to 1234.56,
            "1.234,56" to 1234.56,
            "1234,56" to 1234.56,
            "1 234.56" to 1234.56,
            "1,250" to 1250.0,
            "1,234,567" to 1_234_567.0,
            "1.234.567" to 1_234_567.0,
        ).forEach { (text, expected) -> assertEquals(text, expected, MoneyLog.parseAmount(text)!!, 1e-9) }
        listOf("", ".", "0", "abc", "-5").forEach { assertNull(it, MoneyLog.parseAmount(it)) }
    }

    @Test
    fun daysAreCalendarDaysWhereThePhoneIs() {
        assertEquals("2024-02-29", Day.of(Day.number("2024-02-29")!!))
        assertNull(Day.number("2026-02-30"))
        val nairobi = Calendar.getInstance(TimeZone.getTimeZone("Africa/Nairobi")).apply { timeInMillis = Day.utcMillis("2026-12-22")!! + 22 * 3_600_000L }
        assertEquals("2026-12-23", Day.today(nairobi))
    }

    @Test
    fun currentTableOnlyStandsForItsOwnDayAndTheNextFew() {
        val table = RateTable("USD", mapOf("USD" to 1.0, "KES" to 130.0), Day.utcMillis("2026-12-20")!! / 1000, 0, 0)
        assertEquals(DayRate(130.0, "2026-12-20"), table.rateFor("USD", "KES", "2026-12-20"))
        assertEquals(DayRate(130.0, "2026-12-20"), table.rateFor("USD", "KES", "2026-12-23"))
        assertNull(table.rateFor("USD", "KES", "2026-12-24"))
        assertNull(table.rateFor("USD", "KES", "2026-12-19"))
    }

    @Test
    fun storeKeepsEntriesBetweenLaunches() {
        val file = createTempDirectory("log").resolve("money_log.json").toFile()
        val store = MoneyLogStore(file)
        assertTrue(store.save(entry(1, rate = null)))
        assertTrue(store.save(entry(2)))
        assertTrue(store.save(entry(2, sent = 50.0)))
        assertTrue(store.setRate(entry(1, rate = null), DayRate(126.0, "2026-05-09")))
        assertTrue(store.remove(2))
        val again = MoneyLogStore(file).entries.value
        assertEquals(1, again.size)
        assertEquals(126.0, again.first().marketRate!!, 0.0)
        assertEquals("2026-05-09", again.first().rateDay)
        // A rate that arrives after the entry was deleted must not bring it back.
        assertFalse(store.setRate(entry(2), DayRate(1.0, "2026-05-10")))
    }

    @Test
    fun unreadableLogIsSetAsideNotOverwritten() {
        val folder = createTempDirectory("log").toFile()
        val file = folder.resolve("money_log.json").apply { writeText("{broken") }
        val store = MoneyLogStore(file)
        assertTrue(store.save(entry(1)))
        val kept = folder.listFiles()!!.single { it.name.contains("unreadable") }
        assertEquals("{broken", kept.readText())
    }

    @Test
    fun spreadsheetIsSafeAndComplete() {
        val csv = MoneyReport.csv(listOf(entry(2, service = "Bank \"A\", Nairobi", day = "2026-06-01"), entry(1).copy(note = "=1+1"), entry(3, day = "2026-07-01", rate = null)))
        val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
        assertEquals(4, lines.size)
        assertEquals("2026-05-10,\"PayPal\",100.00,USD,12000.00,KES,125.0000,2026-05-10,12500.00,4.00,4.00,\"'=1+1\"", lines[1])
        assertTrue(lines[2].startsWith("2026-06-01,\"Bank \"\"A\"\", Nairobi\","))
        assertTrue(lines[3].endsWith("KES,,2026-07-01,,,,\"\""))
    }

    @Test
    fun yearSummaryNeedsEnoughPoints() {
        val points = (1..11).map { DayRate(if (it == 11) 7.5 else it.toDouble(), Day.of(20_000L + it * 7)) }
        val summary = YearSummary.of(points)!!
        assertEquals(1.0, summary.low, 0.0)
        assertEquals(10.0, summary.high, 0.0)
        assertEquals(70, summary.abovePercent)
        assertNull(YearSummary.of(points.take(3)))
    }
}
