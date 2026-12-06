package com.blannonnetwork.monitorate.site.rates

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Rates
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import com.blannonnetwork.monitorate.site.content.RouteBook
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Today's mid-market rates, downloaded once when the site is built (the daily rebuild keeps them fresh).
 * Uses the same free, keyless source as the app, with the attribution it asks for in the footer.
 */
@Service
class RateService(private val props: SiteProperties) {
    private val log = LoggerFactory.getLogger(javaClass)

    val rates: Rates by lazy { if (props.fetchRates) download() ?: Currencies.sample else Currencies.sample }

    @Serializable
    private data class OpenRates(
        val result: String,
        val time_last_update_utc: String = "",
        val rates: Map<String, Double> = emptyMap(),
    )

    private fun download(): Rates? = runCatching {
        HttpClient(CIO) { install(HttpTimeout) { requestTimeoutMillis = 10_000 } }.use { client ->
            runBlocking {
                val response = client.get(SOURCE)
                check(response.status.isSuccess()) { "HTTP ${response.status}" }
                val body = RouteBook.json.decodeFromString(OpenRates.serializer(), response.bodyAsText())
                check(body.result == "success") { "result=${body.result}" }
                val wanted = Currencies.all.associate { it.code to (body.rates[it.code] ?: error("missing ${it.code}")) }
                val date = ZonedDateTime.parse(body.time_last_update_utc, DateTimeFormatter.RFC_1123_DATE_TIME)
                    .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK))
                Rates(wanted, date, live = true)
            }
        }
    }.onFailure { log.warn("Using sample rates: could not download rates ({})", it.message) }.getOrNull()

    companion object {
        const val SOURCE = "https://open.er-api.com/v6/latest/USD"
    }
}
