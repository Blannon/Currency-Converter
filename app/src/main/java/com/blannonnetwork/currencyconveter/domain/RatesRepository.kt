package com.blannonnetwork.currencyconveter.domain

import kotlinx.coroutines.flow.StateFlow

interface RatesRepository {
    /** The rate table stored on the device, or null before the first successful download. */
    val rateTable: StateFlow<RateTable?>

    /**
     * Downloads a fresh table when the stored one is missing or stale.
     * Never throws; on failure the stored table stays in place.
     */
    suspend fun refresh(force: Boolean = false): Result<RateTable>
}
