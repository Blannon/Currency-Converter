package com.blannonnetwork.currencyconveter.data

import com.blannonnetwork.currencyconveter.domain.RateTable
import kotlinx.serialization.json.Json
import java.io.File

/** Keeps the last downloaded [RateTable] in a small JSON file in the app's private storage. */
class RateTableStore(
    private val file: File,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(): RateTable? =
        try {
            if (file.exists()) json.decodeFromString(RateTable.serializer(), file.readText()) else null
        } catch (ignored: java.io.IOException) {
            null
        } catch (ignored: IllegalArgumentException) {
            // Corrupt or outdated file (SerializationException is an IllegalArgumentException).
            null
        }

    fun write(table: RateTable) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(RateTable.serializer(), table))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }
}
