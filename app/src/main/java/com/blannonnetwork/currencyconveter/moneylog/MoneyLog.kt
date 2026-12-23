package com.blannonnetwork.currencyconveter.moneylog

import com.blannonnetwork.currencyconveter.domain.RateTable
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Calendar days as "yyyy-MM-dd" text. Plain Java dates, because java.time needs Android 8. */
object Day {
    private const val MILLIS = 86_400_000L

    private fun format() =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }

    /** Day number since 1970, or null when [day] isn't a real date. */
    fun number(day: String): Long? = runCatching { format().parse(day)?.time?.floorDiv(MILLIS) }.getOrNull()

    fun of(number: Long): String = format().format(Date(number * MILLIS))

    fun ofUtcMillis(millis: Long): String = of(millis.floorDiv(MILLIS))

    fun utcMillis(day: String): Long? = number(day)?.times(MILLIS)

    /** Today where the phone is, not in UTC. */
    fun today(now: Calendar = Calendar.getInstance()): String =
        String.format(Locale.US, "%04d-%02d-%02d", now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
}

/** One real exchange: what was sent, what arrived, and the market rate that day. */
@Serializable
data class MoneyEntry(
    val id: Long,
    val day: String,
    val service: String,
    val sent: Double,
    val sentCode: String,
    val received: Double,
    val receivedCode: String,
    val note: String = "",
    /** Market units of [receivedCode] per 1 [sentCode]. Kept with the entry, so it never depends on the feed again. */
    val marketRate: Double? = null,
    /** The day [marketRate] is from: usually [day], or a day or two before when that day has no rates. */
    val rateDay: String? = null,
) {
    val year: String get() = day.take(YEAR_LENGTH)

    /** What would have arrived at the market rate with no fees. */
    val marketValue: Double? get() = marketRate?.let { sent * it }

    /** What the exchange cost, in [sentCode]. Negative when it beat the market rate. */
    val cost: Double? get() = marketRate?.takeIf { it > 0 }?.let { sent - received / it }

    val costPercent: Double? get() = cost?.let { it / sent * PERCENT }
}

data class ServiceTotal(
    val service: String,
    val sent: Double,
    val cost: Double,
    val count: Int,
) {
    val percent: Double get() = if (sent > 0) cost / sent * 100 else 0.0
}

/**
 * Totals for money sent in one currency. Different sent currencies are never added together,
 * so every total is exact and needs no extra conversion.
 */
data class CurrencyTotal(
    val code: String,
    val sent: Double,
    val cost: Double,
    val services: List<ServiceTotal>,
)

object MoneyLog {
    const val FREE_ENTRIES = 5

    fun canAdd(
        count: Int,
        isPro: Boolean,
    ) = isPro || count < FREE_ENTRIES

    fun newestFirst(entries: List<MoneyEntry>) = entries.sortedWith(compareByDescending<MoneyEntry> { it.day }.thenByDescending { it.id })

    fun years(entries: List<MoneyEntry>): List<String> = entries.map { it.year }.distinct().sortedDescending()

    /** Totals of the entries that have a market rate, the most used currency and the costliest service first. */
    fun totals(entries: List<MoneyEntry>): List<CurrencyTotal> =
        entries
            .filter { it.cost != null }
            .groupBy { it.sentCode }
            .toList()
            .sortedByDescending { it.second.size }
            .map { (code, sameCurrency) ->
                CurrencyTotal(
                    code = code,
                    sent = sameCurrency.sumOf { it.sent },
                    cost = sameCurrency.sumOf { it.cost ?: 0.0 },
                    services =
                        sameCurrency
                            .groupBy { it.service.lowercase() }
                            .map { (_, same) -> ServiceTotal(same.first().service, same.sumOf { it.sent }, same.sumOf { it.cost ?: 0.0 }, same.size) }
                            .sortedByDescending { it.cost },
                )
            }

    /** Reads "1,234.56", "1234,56" and "1 234.56" as people type them; null when it isn't a positive number. */
    fun parseAmount(text: String): Double? {
        val compact = text.filterNot { it.isWhitespace() }
        val lastComma = compact.lastIndexOf(',')
        val lastDot = compact.lastIndexOf('.')
        val normal =
            when {
                lastComma >= 0 && lastDot >= 0 ->
                    if (lastDot > lastComma) compact.replace(",", "") else compact.replace(".", "").replace(',', '.')
                compact.count { it == ',' } > 1 -> compact.replace(",", "")
                compact.count { it == '.' } > 1 -> compact.replace(".", "")
                else -> compact.replace(',', '.')
            }
        return normal.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    }
}

data class DayRate(
    val rate: Double,
    val day: String,
)

/** The rate of [table] as a [DayRate], when it is recent enough to stand for [day]. */
fun RateTable.rateFor(
    from: String,
    to: String,
    day: String,
): DayRate? {
    val tableDay = Day.ofUtcMillis(updatedAtEpochSec * MILLIS_PER_SECOND)
    val wanted = Day.number(day)
    val published = Day.number(tableDay)
    val recent = wanted != null && published != null && wanted - published in 0..MAX_AGE_DAYS
    return if (recent) rate(from, to)?.takeIf { it > 0 }?.let { DayRate(it, tableDay) } else null
}

private const val MILLIS_PER_SECOND = 1000L
private const val YEAR_LENGTH = 4
private const val PERCENT = 100.0

/** A rate may stand for a day up to this much later, for days the feed skipped. */
const val MAX_AGE_DAYS = 3L
