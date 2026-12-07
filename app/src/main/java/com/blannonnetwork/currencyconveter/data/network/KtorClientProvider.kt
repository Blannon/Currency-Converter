package com.blannonnetwork.currencyconveter.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout

/**
 * OkHttp is the HTTP engine Android itself is built around. The CIO engine used before failed
 * on some phones ("Couldn't download exchange rates" while online).
 */
object KtorClientProvider {
    private const val CONNECT_TIMEOUT_MS = 15_000L
    private const val REQUEST_TIMEOUT_MS = 30_000L

    fun create(): HttpClient =
        HttpClient(OkHttp) {
            expectSuccess = true
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
            }
        }
}
