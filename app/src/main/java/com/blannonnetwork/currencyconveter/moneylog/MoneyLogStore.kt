package com.blannonnetwork.currencyconveter.moneylog

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * The money log, in one file on the phone (no account, no server). People can't get these records
 * back from anywhere else, so a file that can't be read is set aside, never overwritten.
 */
class MoneyLogStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(MoneyEntry.serializer())

    private val _entries = MutableStateFlow(read())
    val entries: StateFlow<List<MoneyEntry>> = _entries.asStateFlow()

    /** Adds [entry], or replaces the one with the same id. Returns false when it couldn't be saved. */
    @Synchronized
    fun save(entry: MoneyEntry): Boolean = write(_entries.value.filterNot { it.id == entry.id } + entry)

    @Synchronized
    fun remove(id: Long): Boolean = write(_entries.value.filterNot { it.id == id })

    /** Fills in the market rate, unless the entry was deleted or changed while the rate was loading. */
    @Synchronized
    fun setRate(
        original: MoneyEntry,
        rate: DayRate,
    ): Boolean {
        if (original !in _entries.value) return false
        return save(original.copy(marketRate = rate.rate, rateDay = rate.day))
    }

    private fun read(): List<MoneyEntry> {
        if (!file.exists()) return emptyList()
        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (ignored: IllegalArgumentException) {
            file.renameTo(File(file.parentFile, "${file.name}.unreadable-${System.currentTimeMillis()}"))
            emptyList()
        }
    }

    private fun write(updated: List<MoneyEntry>): Boolean =
        try {
            // Written next to the real file first, so a crash halfway can't damage the log.
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(json.encodeToString(serializer, updated))
            // Some file systems won't rename over an existing file; then the text is copied across.
            if (!temp.renameTo(file)) temp.copyTo(file, overwrite = true)
            _entries.value = updated
            true
        } catch (ignored: IOException) {
            false
        }
}
