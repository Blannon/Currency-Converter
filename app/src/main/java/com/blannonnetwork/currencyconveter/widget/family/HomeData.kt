package com.blannonnetwork.currencyconveter.widget.family

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.blannonnetwork.currencyconveter.alerts.AlertStore
import com.blannonnetwork.currencyconveter.alerts.RateCheckWorker
import com.blannonnetwork.currencyconveter.data.RateHistoryStore
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateHistory
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.widget.CurrencyGlanceWidget
import com.blannonnetwork.currencyconveter.widget.WidgetKeys
import java.util.Locale

/** One favorite currency row: the home amount converted, and today's change. */
data class FavoriteRow(
    val code: String,
    val value: String,
    val change: String?,
    val down: Boolean,
)

/**
 * What the home-screen widgets show. They all follow the app's current pair and favorites,
 * so changing the pair in the app (or with a widget's swap button) changes every widget.
 */
data class HomeData(
    val from: String,
    val to: String,
    val amount: String,
    val converted: String,
    val rate: String,
    val change: String?,
    val down: Boolean,
    val updated: String,
    val trendBars: List<Int>,
    val alertTarget: String?,
    val favorites: List<FavoriteRow>,
) {
    val hasRates: Boolean get() = rate.isNotEmpty()

    companion object {
        private const val TREND_DAYS = 7
        private const val BAR_MIN = 6
        private const val BAR_MAX = 36
        private const val MAX_FAVORITES = 6
        private const val MILLIS = 1000L

        @Suppress("LongParameterList") // Plain inputs keep this testable without Android.
        fun build(
            from: String,
            to: String,
            amountText: String?,
            favorites: List<String>,
            table: RateTable?,
            history: List<com.blannonnetwork.currencyconveter.domain.DailyRates>,
            alertTarget: Double?,
            formatTime: (Long) -> String,
        ): HomeData {
            val amount = amountText?.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
            val change = table?.changePercent(from, to)
            val points = RateHistory.trend(history, from, to, TREND_DAYS)
            return HomeData(
                from = from,
                to = to,
                amount = ConvertUseCase.formatAmount(amount),
                converted = table?.convert(from, to, amount)?.let { ConvertUseCase.formatAmount(it) } ?: "-",
                rate = table?.rate(from, to)?.let { ConvertUseCase.formatRate(it) } ?: "",
                change = change?.let { RateCheckWorker.formatChange(it) },
                down = (change ?: 0.0) < 0,
                updated = table?.updatedAtEpochSec?.takeIf { it > 0 }?.let { formatTime(it * MILLIS) } ?: "",
                trendBars = if (points.size >= 2) RateHistory.barHeights(points, BAR_MIN, BAR_MAX) else emptyList(),
                alertTarget = alertTarget?.let { ConvertUseCase.formatRate(it) },
                favorites = favoriteRows(favorites, from, amount, table),
            )
        }

        private fun favoriteRows(
            codes: List<String>,
            from: String,
            amount: Double,
            table: RateTable?,
        ): List<FavoriteRow> {
            if (table == null) return emptyList()
            return codes.filter { it != from }.take(MAX_FAVORITES).mapNotNull { code ->
                val value = table.convert(from, code, amount) ?: return@mapNotNull null
                val change = table.changePercent(from, code)
                FavoriteRow(code, ConvertUseCase.formatAmount(value), change?.let { RateCheckWorker.formatChange(it) }, (change ?: 0.0) < 0)
            }
        }

        fun load(
            context: Context,
            table: RateTable?,
        ): HomeData {
            val koin = org.koin.core.context.GlobalContext.get()
            val prefs = koin.get<UserPrefs>()
            val historyStore = koin.get<RateHistoryStore>()
            if (table != null) historyStore.record(table) // Seeds the history for users who update the app.
            val from = prefs.fromCode ?: "USD"
            val to = prefs.toCode ?: localCode(from)
            val alert = koin.get<AlertStore>().alerts().firstOrNull { it.from == from && it.to == to }
            val timeFormat = java.text.SimpleDateFormat("d MMM HH:mm", Locale.getDefault())
            return build(
                from = from,
                to = to,
                amountText = prefs.amount,
                favorites = prefs.favorites ?: listOf("EUR", "GBP", "JPY", "CAD"),
                table = table,
                history = historyStore.read(),
                alertTarget = alert?.target,
                formatTime = { timeFormat.format(java.util.Date(it)) },
            )
        }

        private fun localCode(from: String): String {
            val local =
                try {
                    java.util.Currency.getInstance(Locale.getDefault()).currencyCode
                } catch (ignored: IllegalArgumentException) {
                    null
                }
            return local?.takeIf { it != from } ?: if (from == "EUR") "USD" else "EUR"
        }
    }
}

/** Every widget MonitoRate offers, so all can be redrawn together. */
val allWidgets: List<GlanceAppWidget>
    get() = listOf(CurrencyGlanceWidget(), QuickConvertWidget(), PairTileWidget(), TrendWidget(), FavoritesWidget())

/** Redraws every placed widget (after the pair, favorites or rates change). */
suspend fun refreshAllWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    allWidgets.forEach { widget ->
        manager.getGlanceIds(widget.javaClass).forEach { id ->
            updateAppWidgetState(context, id) { it[longPreferencesKey(WidgetKeys.STATE_REFRESH_TIME)] = System.currentTimeMillis() }
            widget.update(context, id)
        }
    }
}
