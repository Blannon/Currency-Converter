package com.blannonnetwork.currencyconveter.moneylog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.presentation.ui.badge
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import org.koin.compose.koinInject

/** What the chart says in numbers. */
data class YearSummary(
    val low: Double,
    val average: Double,
    val high: Double,
    /** How many percent of the earlier rates the latest one is above. */
    val abovePercent: Int,
) {
    companion object {
        private const val MIN_POINTS = 8

        /** Null when there are too few points to say anything honest about a year. */
        fun of(points: List<DayRate>): YearSummary? {
            if (points.size < MIN_POINTS) return null
            val rates = points.map { it.rate }
            val earlier = rates.dropLast(1)
            return YearSummary(rates.min(), rates.average(), rates.max(), earlier.count { it < rates.last() } * 100 / earlier.size)
        }
    }
}

/** Row on the Convert tab that opens the past year's chart, or the Pro page for free users. */
@Composable
fun yearChartCard(
    from: String,
    to: String,
    isPro: Boolean,
) {
    val openPro = LocalOpenPro.current
    var open by rememberSaveable { mutableStateOf(false) }
    if (open && isPro) yearChartDialog(from, to) { open = false }
    brandCard(
        modifier = Modifier.padding(vertical = 8.dp).clickable { if (isPro) open = true else openPro() },
        padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.chart_teaser, from, to), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(stringResource(R.string.chart_teaser_sub), color = Mute, fontSize = 12.sp)
            }
            if (!isPro) badge(stringResource(R.string.chart_pro))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Mute)
        }
    }
}

@Composable
private fun yearChartDialog(
    from: String,
    to: String,
    repository: PastRatesRepository = koinInject(),
    onDismiss: () -> Unit,
) {
    val points by produceState<List<DayRate>?>(null, from, to) { value = repository.pastYear(from, to) }
    Dialog(onDismissRequest = onDismiss) { yearChartContent(from, to, points, onDismiss) }
}

/** The chart itself; [points] is null while loading. */
@Composable
fun yearChartContent(
    from: String,
    to: String,
    points: List<DayRate>?,
    onClose: () -> Unit,
) {
    brandCard {
        Text(stringResource(R.string.chart_title, from, to), color = Ink, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        val summary = points?.let { YearSummary.of(it) }
        when {
            points == null ->
                Column(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    CircularProgressIndicator(color = OrangePrimary)
                    Text(stringResource(R.string.chart_loading), color = Mute, fontSize = 13.sp)
                }
            summary == null -> Text(stringResource(R.string.chart_failed), color = Mute, fontSize = 14.sp)
            else -> {
                rateLine(points, summary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(points.first().day, color = Mute, fontSize = 11.sp)
                    Text(points.last().day, color = Mute, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.chart_low to summary.low, R.string.chart_average to summary.average, R.string.chart_high to summary.high).forEach { (label, rate) ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(label), color = Mute, fontSize = 12.sp)
                            Text(ConvertUseCase.formatRate(rate), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        }
                    }
                }
                Text(stringResource(R.string.chart_position, summary.abovePercent), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                Text(stringResource(R.string.chart_note), color = Mute, fontSize = 12.sp, lineHeight = 17.sp)
                Text(stringResource(R.string.rates_attribution), color = Mute, fontSize = 12.sp)
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.close), color = OrangeSecondary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun rateLine(
    points: List<DayRate>,
    summary: YearSummary,
) {
    Canvas(modifier = Modifier.fillMaxWidth().height(160.dp).padding(vertical = 6.dp)) {
        val firstDay = Day.number(points.first().day) ?: return@Canvas
        val lastDay = Day.number(points.last().day) ?: return@Canvas
        val days = (lastDay - firstDay).coerceAtLeast(1).toFloat()
        val range = summary.high - summary.low

        fun y(rate: Double) = if (range > 0) size.height * (1 - (rate - summary.low) / range).toFloat() else size.height / 2

        // By date, not by position, so a missing week leaves the right gap.
        fun x(day: String) = ((Day.number(day) ?: firstDay) - firstDay) / days * size.width

        drawLine(LineColor, Offset(0f, y(summary.average)), Offset(size.width, y(summary.average)), strokeWidth = 1.dp.toPx())
        val path = Path()
        points.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p.day), y(p.rate)) else path.lineTo(x(p.day), y(p.rate)) }
        drawPath(path, OrangePrimary, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(OrangeSecondary, radius = 4.dp.toPx(), center = Offset(x(points.last().day), y(points.last().rate)))
    }
}
