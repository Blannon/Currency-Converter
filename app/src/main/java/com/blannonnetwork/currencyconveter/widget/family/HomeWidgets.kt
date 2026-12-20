package com.blannonnetwork.currencyconveter.widget.family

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
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.data.DeviceSeason
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.presentation.MainActivity
import com.blannonnetwork.currencyconveter.presentation.ui.SeasonStyle
import com.blannonnetwork.currencyconveter.widget.WidgetKeys
import org.koin.core.context.GlobalContext
import androidx.glance.unit.ColorProvider as GlanceColor

private fun c(value: Long): GlanceColor = ColorProvider(day = Color(value), night = Color(value))

private object W {
    val orange = c(0xFFFF6D00)
    val deep = c(0xFFC43600)
    val ink = c(0xFF1F140C)
    val cream = c(0xFFFFF8F3)
    val sand = c(0xFFE8D5C6)
    val muted = c(0xFF6B5A4E)
    val white = c(0xFFFFFFFF)
    val upOnDark = c(0xFF7FD483)
    val downOnDark = c(0xFFFF8A80)
    val up = c(0xFF2E7D32)
    val down = c(0xFFB3261E)
    val glass = c(0x14FFFFFF)
}

/** Shared plumbing: redraw on Swap/Refresh (state stamp) and whenever new rates are stored. */
abstract class HomeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val repository = GlobalContext.get().get<RatesRepository>()
        provideContent {
            currentState(longPreferencesKey(WidgetKeys.STATE_REFRESH_TIME))
            val table by repository.rateTable.collectAsState()
            content(HomeData.load(context, table))
        }
    }

    @Composable
    abstract fun content(data: HomeData)
}

private val openApp get() = actionStartActivity<MainActivity>()

@Composable
private fun label(
    text: String,
    color: GlanceColor,
    size: Int,
    bold: Boolean = false,
    modifier: GlanceModifier = GlanceModifier,
) = Text(
    text,
    style = TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
    maxLines = 1,
    modifier = modifier,
)

@Composable
private fun iconButton(
    symbol: String,
    color: GlanceColor,
    background: GlanceColor,
    action: androidx.glance.action.Action,
) {
    Box(
        modifier = GlanceModifier.width(34.dp).height(34.dp).cornerRadius(17.dp).background(background).clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        label(symbol, color, 17, bold = true)
    }
}

/** 4x1: one line converter with swap. */
class QuickConvertWidget : HomeWidget() {
    @Composable
    override fun content(data: HomeData) {
        Row(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(W.ink)
                    .cornerRadius(28.dp)
                    .padding(horizontal = 14.dp)
                    .clickable(openApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The orange mark, with a small festive emoji on its corner during a holiday. Widgets redraw at least
            // every few hours (RateCheckWorker), so the decoration goes away by itself when the holiday ends.
            val badge = DeviceSeason.now(LocalContext.current)?.let { SeasonStyle.badge(it.look) }
            Box(modifier = GlanceModifier.width(34.dp).height(34.dp), contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier =
                        GlanceModifier
                            .fillMaxSize()
                            .padding(top = 4.dp, end = 4.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_mark),
                        contentDescription = null,
                        modifier = GlanceModifier.width(30.dp).height(30.dp),
                    )
                }
                badge?.let { Text(it, style = TextStyle(fontSize = 11.sp)) }
            }
            Column(modifier = GlanceModifier.defaultWeight().padding(start = 10.dp)) {
                label("${data.amount} ${data.from} =", W.sand, 11)
                label("${data.converted} ${data.to}", W.white, 18, bold = true)
            }
            data.change?.let { label(it, if (data.down) W.downOnDark else W.upOnDark, 12, bold = true, GlanceModifier.padding(end = 8.dp)) }
            iconButton("⇅", W.ink, W.orange, actionRunCallback<SwapPairAction>())
        }
    }
}

/** 2x2: orange tile with the pair's rate, today's change and the alert target. */
class PairTileWidget : HomeWidget() {
    @Composable
    override fun content(data: HomeData) {
        Column(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(W.orange)
                    .cornerRadius(24.dp)
                    .padding(14.dp)
                    .clickable(openApp),
        ) {
            label("${data.from} → ${data.to}", W.ink, 13, bold = true)
            Spacer(GlanceModifier.defaultWeight())
            label(data.rate.ifEmpty { "-" }, W.ink, 30, bold = true)
            label(data.change?.let { "$it today" } ?: " ", W.ink, 12, bold = true)
            Spacer(GlanceModifier.defaultWeight())
            label(data.alertTarget?.let { "Alert at $it" } ?: "Tap to set an alert", W.ink, 11)
        }
    }
}

/** 4x2: converter with a 7-day trend and Swap / Refresh buttons. */
class TrendWidget : HomeWidget() {
    @Composable
    override fun content(data: HomeData) {
        Column(modifier = GlanceModifier.fillMaxSize().background(W.cream).cornerRadius(24.dp)) {
            Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 14.dp, vertical = 10.dp).clickable(openApp)) {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    label("MONITORATE", W.deep, 11, bold = true, GlanceModifier.defaultWeight())
                    label(data.updated, W.muted, 10)
                }
                Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        label("${data.amount} ${data.from} =", W.muted, 12)
                        label("${data.converted} ${data.to}", W.ink, 22, bold = true)
                        label(
                            listOfNotNull("1 ${data.from} = ${data.rate} ${data.to}".takeIf { data.hasRates }, data.change).joinToString("  "),
                            if (data.down) W.down else W.up,
                            11,
                        )
                    }
                    trendBars(data.trendBars)
                }
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(40.dp).background(W.orange),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxSize().clickable(actionRunCallback<SwapPairAction>()),
                    contentAlignment = Alignment.Center,
                ) { label("⇅  Swap", W.white, 14, bold = true) }
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxSize().clickable(actionRunCallback<RefreshRatesAction>()),
                    contentAlignment = Alignment.Center,
                ) { label("↻  Refresh", W.white, 14, bold = true) }
            }
        }
    }

    @Composable
    private fun trendBars(heights: List<Int>) {
        if (heights.isEmpty()) {
            label("Trend after 2 days", W.muted, 10)
            return
        }
        Row(verticalAlignment = Alignment.Bottom) {
            heights.forEachIndexed { index, h ->
                Box(
                    modifier =
                        GlanceModifier
                            .padding(start = 3.dp)
                            .width(7.dp)
                            .height(h.dp)
                            .cornerRadius(3.dp)
                            .background(if (index == heights.lastIndex) W.deep else W.orange),
                ) {}
            }
        }
    }
}

/** 4x4: the home amount in every favorite currency. */
class FavoritesWidget : HomeWidget() {
    @Composable
    override fun content(data: HomeData) {
        Column(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(W.ink)
                    .cornerRadius(24.dp)
                    .padding(14.dp)
                    .clickable(openApp),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    label("MONITORATE", c(0xFFFF8A3D), 11, bold = true)
                    label("${data.amount} ${data.from} in your favorites", W.sand, 12)
                }
                iconButton("↻", W.white, W.glass, actionRunCallback<RefreshRatesAction>())
            }
            Spacer(GlanceModifier.height(6.dp))
            if (data.favorites.isEmpty()) {
                label("Add favorites in the app", W.sand, 13)
            }
            data.favorites.forEach { row ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    label(row.code, W.sand, 13, bold = true, GlanceModifier.width(48.dp))
                    label(row.value, W.white, 16, bold = true, GlanceModifier.defaultWeight())
                    label(row.change ?: "", if (row.down) W.downOnDark else W.upOnDark, 12, bold = true)
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            label(if (data.updated.isEmpty()) "" else "updated ${data.updated}", W.sand, 10)
        }
    }
}

/** Swaps the app's current pair; every widget follows. */
class SwapPairAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val prefs = GlobalContext.get().get<UserPrefs>()
        val from = prefs.fromCode
        val to = prefs.toCode
        if (from != null && to != null) {
            prefs.fromCode = to
            prefs.toCode = from
        }
        refreshAllWidgets(context)
    }
}

/** Downloads new rates if the provider has them, then redraws all widgets. */
class RefreshRatesAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        GlobalContext.get().get<RatesRepository>().refresh(force = true)
        refreshAllWidgets(context)
    }
}

class QuickConvertWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickConvertWidget()
}

class PairTileWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PairTileWidget()
}

class TrendWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrendWidget()
}

class FavoritesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoritesWidget()
}
