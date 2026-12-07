package com.blannonnetwork.currencyconveter.data

import com.blannonnetwork.currencyconveter.domain.DailyRates
import com.blannonnetwork.currencyconveter.domain.RateHistory
import com.blannonnetwork.currencyconveter.domain.RateTable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/** Up to two weeks of daily rate tables on the device (about 30 KB), for widget trends. */
class RateHistoryStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(DailyRates.serializer())

    @Synchronized
    fun read(): List<DailyRates> =
        try {
            if (file.exists()) json.decodeFromString(serializer, file.readText()) else emptyList()
        } catch (ignored: IOException) {
            emptyList()
        } catch (ignored: IllegalArgumentException) {
            emptyList()
        }

    @Synchronized
    fun record(table: RateTable) {
        val current = read()
        val updated = RateHistory.append(current, table)
        if (updated === current) return
        try {
            file.writeText(json.encodeToString(serializer, updated))
        } catch (ignored: IOException) {
            // History is a nice-to-have; conversions never depend on it.
        }
    }
}
