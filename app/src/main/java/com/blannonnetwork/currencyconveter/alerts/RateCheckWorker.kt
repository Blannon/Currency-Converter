package com.blannonnetwork.currencyconveter.alerts

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.AlertChecker
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.widget.CurrencyGlanceWidget
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Runs on the phone every few hours: refreshes rates (only downloads when the provider has
 * new ones), fires rate alerts, posts the optional daily rate, and refreshes widgets.
 * No server and no push service are needed, so it costs nothing to run.
 */
class RateCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {
    private val ratesRepository: RatesRepository by inject()
    private val alertStore: AlertStore by inject()

    override suspend fun doWork(): Result {
        ratesRepository.refresh()
        val table = ratesRepository.rateTable.value ?: return Result.retry()

        val fired = AlertChecker.triggered(alertStore.alerts(), table)
        fired.forEach { (alert, rate) ->
            val direction = applicationContext.getString(if (alert.above) R.string.alert_rose else R.string.alert_fell)
            Notifier.showAlert(
                applicationContext,
                alert.id.toInt(),
                "${alert.from}/${alert.to} $direction ${ConvertUseCase.formatRate(alert.target)}",
                applicationContext.getString(R.string.alert_body, alert.from, ConvertUseCase.formatRate(rate), alert.to),
            )
        }
        if (fired.isNotEmpty()) alertStore.remove(fired.map { it.first.id })

        postDailyRate(table)

        CurrencyGlanceWidget().updateAll(applicationContext)
        return Result.success()
    }

    private fun postDailyRate(table: com.blannonnetwork.currencyconveter.domain.RateTable) {
        val pair = alertStore.dailyPair?.split(':')?.takeIf { it.size == 2 } ?: return
        if (alertStore.lastDailyUpdateEpochSec == table.updatedAtEpochSec) return
        val (from, to) = pair
        val rate = table.rate(from, to) ?: return
        val change = table.changePercent(from, to)
        val changeText = change?.let { " (" + formatChange(it) + ")" } ?: ""
        Notifier.showDaily(
            applicationContext,
            applicationContext.getString(R.string.daily_title, from, to),
            "1 $from = ${ConvertUseCase.formatRate(rate)} $to$changeText",
        )
        alertStore.lastDailyUpdateEpochSec = table.updatedAtEpochSec
    }

    companion object {
        private const val WORK_NAME = "rate_check"

        fun formatChange(percent: Double): String {
            val arrow =
                when {
                    percent > 0 -> "▲"
                    percent < 0 -> "▼"
                    else -> ""
                }
            return arrow + String.format(Locale.US, "%.2f%%", kotlin.math.abs(percent))
        }

        fun schedule(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<RateCheckWorker>(4, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
