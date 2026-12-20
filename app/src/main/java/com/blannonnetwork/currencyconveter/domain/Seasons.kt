package com.blannonnetwork.currencyconveter.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A festive look (Christmas, Eid, Jamhuri Day...) from assets/seasons.json, the same file the website uses. */
@Serializable
data class Season(
    val id: String,
    val look: String,
    val regions: List<String>,
    val dates: List<List<String>>,
)

@Serializable
data class SeasonBook(
    val checked: String,
    val regions: Map<String, List<String>>,
    val seasons: List<Season>,
)

/**
 * Picks the festive look from the phone's own date and time zone, every time it's asked, so the app goes back
 * to its normal look by itself the day a holiday ends: no update and nothing to switch off. Same rule as the
 * website's head script (website/.../content/Seasons.kt).
 */
object Seasons {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): SeasonBook? =
        try {
            json.decodeFromString(SeasonBook.serializer(), text)
        } catch (ignored: IllegalArgumentException) {
            null
        }

    /**
     * @param isoDate today on the phone, as "2026-12-20".
     * @param zone the phone's time zone id, such as "Africa/Nairobi".
     */
    fun at(
        book: SeasonBook,
        isoDate: String,
        zone: String?,
    ): Season? {
        val md = isoDate.substring(MONTH_START)
        return book.seasons.firstOrNull { s ->
            val here = s.regions.any { it == "*" || (zone != null && zone in book.regions[it].orEmpty()) }
            here && s.dates.any { range -> range.size == 2 && matches(range[0], range[1], isoDate, md) }
        }
    }

    private fun matches(
        from: String,
        to: String,
        isoDate: String,
        md: String,
    ): Boolean =
        when {
            from.length == MONTH_DAY && from <= to -> md in from..to
            from.length == MONTH_DAY -> md >= from || md <= to // Wraps past New Year, such as 12-27..01-02.
            else -> isoDate in from..to
        }

    private const val MONTH_START = 5
    private const val MONTH_DAY = 5
}
