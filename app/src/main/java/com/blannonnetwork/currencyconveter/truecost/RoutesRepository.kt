package com.blannonnetwork.currencyconveter.truecost

import com.blannonnetwork.currencyconveter.domain.RouteCatalog
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Route fees ship inside the app (assets/routes.json) and are refreshed from the same file
 * on GitHub, so fees can be corrected without an app release and at no cost.
 */
class RoutesRepository(
    private val httpClient: HttpClient,
    private val cacheFile: File,
    private val bundled: () -> String,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _catalog = MutableStateFlow(load())
    val catalog: StateFlow<RouteCatalog?> = _catalog.asStateFlow()

    private fun parse(text: String): RouteCatalog? =
        try {
            json.decodeFromString(RouteCatalog.serializer(), text).takeIf { it.routes.isNotEmpty() }
        } catch (ignored: IllegalArgumentException) {
            null
        }

    private fun load(): RouteCatalog? {
        val cached = if (cacheFile.exists()) parse(cacheFile.readText()) else null
        val shipped = parse(bundled())
        return listOfNotNull(cached, shipped).maxByOrNull { it.checked }
    }

    @Suppress("TooGenericExceptionCaught") // Any network or I/O failure just keeps the current fees.
    suspend fun refresh() {
        try {
            val text = withContext(Dispatchers.IO) { httpClient.get(REMOTE_URL).bodyAsText() }
            val remote = parse(text) ?: return
            val current = _catalog.value
            if (current == null || remote.checked >= current.checked) {
                withContext(Dispatchers.IO) { cacheFile.writeText(text) }
                _catalog.value = remote
            }
        } catch (ignored: Exception) {
            // Offline or not published yet: keep what we have.
        }
    }

    companion object {
        const val REMOTE_URL = "https://raw.githubusercontent.com/Blannon/Currency-Converter/master/app/src/main/assets/routes.json"
    }
}
