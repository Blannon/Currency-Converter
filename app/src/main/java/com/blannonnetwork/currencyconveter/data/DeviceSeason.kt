package com.blannonnetwork.currencyconveter.data

import android.content.Context
import com.blannonnetwork.currencyconveter.domain.Season
import com.blannonnetwork.currencyconveter.domain.SeasonBook
import com.blannonnetwork.currencyconveter.domain.Seasons
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Today's festive look on this phone, or null for the normal look. Reads the calendar once per process. */
object DeviceSeason {
    @Volatile private var book: SeasonBook? = null

    fun now(context: Context): Season? {
        val loaded = book ?: load(context)?.also { book = it } ?: return null
        val c = Calendar.getInstance()
        val today =
            String.format(
                Locale.US,
                "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH),
            )
        return Seasons.at(loaded, today, TimeZone.getDefault().id)
    }

    @Suppress("TooGenericExceptionCaught") // A missing or broken file just means no festive look.
    private fun load(context: Context): SeasonBook? =
        try {
            context.assets
                .open("seasons.json")
                .bufferedReader()
                .use { Seasons.parse(it.readText()) }
        } catch (ignored: Exception) {
            null
        }
}
