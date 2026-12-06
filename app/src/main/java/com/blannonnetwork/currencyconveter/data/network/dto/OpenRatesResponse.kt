package com.blannonnetwork.currencyconveter.data.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Response of the free, keyless ExchangeRate-API open access endpoint (open.er-api.com). */
@Serializable
data class OpenRatesResponse(
    @SerialName("result") val result: String? = null,
    @SerialName("error-type") val errorType: String? = null,
    @SerialName("base_code") val baseCode: String? = null,
    @SerialName("time_last_update_unix") val timeLastUpdateUnix: Long = 0,
    @SerialName("time_next_update_unix") val timeNextUpdateUnix: Long = 0,
    @SerialName("rates") val rates: Map<String, Double> = emptyMap(),
)
