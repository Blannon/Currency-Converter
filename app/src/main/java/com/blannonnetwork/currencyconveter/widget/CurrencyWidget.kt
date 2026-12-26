package com.blannonnetwork.currencyconveter.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.blannonnetwork.currencyconveter.alerts.RateCheckWorker
import com.blannonnetwork.currencyconveter.domain.AmountText
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.presentation.MainActivity
import com.blannonnetwork.currencyconveter.widget.data.WidgetPrefs
import org.koin.core.context.GlobalContext
import java.util.Locale

/** What one widget shows, worked out from its settings and the stored rate table. */
data class WidgetData(
    val from: String,
    val to: String,
    val amount: String,
    val converted: String,
    val rateLine: String,
    val change: Double?,
    val updated: String,
)

class CurrencyGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val prefs = WidgetPrefs(context)
        val ratesRepository = GlobalContext.get().get<RatesRepository>()

        provideContent {
            // Re-read the settings whenever Swap/Refresh bump this stamp, and redraw whenever the
            // stored rates change. Reading them once before provideContent left the buttons dead.
            currentState(longPreferencesKey(WidgetKeys.STATE_REFRESH_TIME))
            val table by ratesRepository.rateTable.collectAsState()
            widgetContent(widgetData(prefs, appWidgetId, table))
        }
    }

    companion object {
        /** Redraws one widget after its settings changed. */
        suspend fun refresh(
            context: Context,
            glanceId: GlanceId,
        ) {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[longPreferencesKey(WidgetKeys.STATE_REFRESH_TIME)] = System.currentTimeMillis()
            }
            CurrencyGlanceWidget().update(context, glanceId)
        }

        fun widgetData(
            prefs: WidgetPrefs,
            appWidgetId: Int,
            table: RateTable?,
        ): WidgetData {
            val from = prefs.getFrom(appWidgetId)
            val to = prefs.getTo(appWidgetId)
            val amountText = prefs.getAmount(appWidgetId)
            val amount = AmountText.parse(amountText) ?: 1.0
            val converted = table?.convert(from, to, amount)
            val rate = table?.rate(from, to)
            return WidgetData(
                from = from,
                to = to,
                amount = ConvertUseCase.formatAmount(amount),
                converted = converted?.let { ConvertUseCase.formatAmount(it) } ?: "-",
                rateLine = rate?.let { "1 $from = ${ConvertUseCase.formatRate(it)} $to" } ?: "",
                change = table?.changePercent(from, to),
                updated =
                    table?.updatedAtEpochSec?.takeIf { it > 0 }?.let {
                        java.text.SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(java.util.Date(it * MILLIS))
                    } ?: "",
            )
        }

        private const val MILLIS = 1000L
    }
}

private fun color(value: Long) = ColorProvider(day = Color(value), night = Color(value))

@Composable
private fun widgetContent(data: WidgetData) {
    val cream = color(0xFFE8D5C6)
    val white = color(0xFFFFFFFF)
    val orange = color(0xFFFF8A3D)
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(color(0xFF1F140C))
                .cornerRadius(24.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "MONITORATE",
                style = TextStyle(color = orange, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                "⇅",
                style = TextStyle(color = white, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.padding(horizontal = 8.dp).clickable(actionRunCallback<SwapAction>()),
            )
            Text(
                "↻",
                style = TextStyle(color = white, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.padding(start = 8.dp).clickable(actionRunCallback<RefreshAction>()),
            )
        }
        Spacer(GlanceModifier.height(4.dp))
        Text("${data.amount} ${data.from} =", style = TextStyle(color = cream, fontSize = 13.sp))
        Text(
            "${data.converted} ${data.to}",
            style = TextStyle(color = white, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(data.rateLine, style = TextStyle(color = cream, fontSize = 11.sp), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
            data.change?.let { change ->
                Text(
                    RateCheckWorker.formatChange(change),
                    style =
                        TextStyle(
                            color = color(if (change < 0) 0xFFFF8A80 else 0xFF7FD483),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
            }
        }
        if (data.updated.isNotEmpty()) {
            Text("updated ${data.updated}", style = TextStyle(color = cream, fontSize = 10.sp), maxLines = 1)
        }
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        // Downloads only if the provider has published newer rates; the widget redraws from the table.
        GlobalContext.get().get<RatesRepository>().refresh(force = true)
        CurrencyGlanceWidget.refresh(context, glanceId)
    }
}

class SwapAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val prefs = WidgetPrefs(context)
        prefs.setConfig(appWidgetId, prefs.getTo(appWidgetId), prefs.getFrom(appWidgetId), prefs.getAmount(appWidgetId))
        CurrencyGlanceWidget.refresh(context, glanceId)
    }
}

class CurrencyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CurrencyGlanceWidget()
}
