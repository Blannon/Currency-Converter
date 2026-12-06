package com.blannonnetwork.currencyconveter.alerts

import android.content.Context
import com.blannonnetwork.currencyconveter.domain.RateAlert
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Rate alerts and the daily-rate setting, kept on the device (no account, no server). */
class AlertStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(RateAlert.serializer())

    fun alerts(): List<RateAlert> =
        try {
            prefs.getString(KEY_ALERTS, null)?.let { json.decodeFromString(serializer, it) } ?: emptyList()
        } catch (ignored: IllegalArgumentException) {
            // Corrupt or outdated data (SerializationException is an IllegalArgumentException).
            emptyList()
        }

    fun add(
        from: String,
        to: String,
        target: Double,
        above: Boolean,
    ): RateAlert? {
        val current = alerts()
        if (current.size >= MAX_ALERTS) return null
        val alert = RateAlert(System.currentTimeMillis(), from, to, target, above)
        save(current + alert)
        return alert
    }

    fun remove(ids: Collection<Long>) = save(alerts().filterNot { it.id in ids })

    private fun save(alerts: List<RateAlert>) = prefs.edit().putString(KEY_ALERTS, json.encodeToString(serializer, alerts)).apply()

    /** "USD:KES" when the daily rate notification is on, else null. */
    var dailyPair: String?
        get() = prefs.getString(KEY_DAILY_PAIR, null)
        set(value) = prefs.edit().putString(KEY_DAILY_PAIR, value).apply()

    /** Provider update time of the last daily notification, so each update is announced once. */
    var lastDailyUpdateEpochSec: Long
        get() = prefs.getLong(KEY_LAST_DAILY, 0)
        set(value) = prefs.edit().putLong(KEY_LAST_DAILY, value).apply()

    companion object {
        const val MAX_ALERTS = 10
        private const val PREFS_NAME = "rate_alerts"
        private const val KEY_ALERTS = "alerts"
        private const val KEY_DAILY_PAIR = "daily_pair"
        private const val KEY_LAST_DAILY = "last_daily_update"
    }
}
