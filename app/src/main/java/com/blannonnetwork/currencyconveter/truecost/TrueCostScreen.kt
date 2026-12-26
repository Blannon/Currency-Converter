package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.AmountText
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RouteResult
import com.blannonnetwork.currencyconveter.domain.Scenario
import com.blannonnetwork.currencyconveter.presentation.ExchangeAction
import com.blannonnetwork.currencyconveter.presentation.ExchangeViewModel
import com.blannonnetwork.currencyconveter.presentation.ui.badge
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.primaryButton
import com.blannonnetwork.currencyconveter.presentation.ui.screenTitle
import com.blannonnetwork.currencyconveter.presentation.ui.sectionLabel
import com.blannonnetwork.currencyconveter.presentation.ui.segmented
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Bad
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Locale

/** A route that loses more than this share is shown in red. */
private const val HIGH_LOSS_PERCENT = 5.0

fun money(value: Double): String {
    val format = NumberFormat.getNumberInstance(Locale.getDefault())
    format.maximumFractionDigits = 2
    format.minimumFractionDigits = 2
    return format.format(value)
}

@Composable
fun trueCostScreen(
    viewModel: ToolsViewModel = koinViewModel(),
    exchange: ExchangeViewModel = koinViewModel(),
) {
    // The pair is shared by every tab, so a choice made here also shows on Convert.
    val pair = exchange.state
    var picking by rememberSaveable { mutableStateOf<PairSide?>(null) }
    LaunchedEffect(pair.from.code, pair.to.code) { viewModel.syncPair() }
    picking?.let { side -> pairPicker(side, pair, exchange::onAction) { picking = null } }
    trueCostContent(
        state = viewModel.state,
        onAmount = {
            exchange.onAction(ExchangeAction.FollowSign(it, isFrom = true))
            viewModel.setAmount(it)
        },
        onScenario = viewModel::setScenario,
        onSwap = { exchange.onAction(ExchangeAction.Swap) },
        onPick = { picking = it },
    )
}

/** "What you really get": every route ranked by what actually arrives. */
@Composable
fun trueCostContent(
    state: ToolsState,
    onAmount: (String) -> Unit,
    onScenario: (Scenario) -> Unit,
    onSwap: () -> Unit,
    onPick: (PairSide) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Paper)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
    ) {
        screenTitle(stringResource(R.string.true_cost_title), subtitle = stringResource(R.string.true_cost_subtitle))
        Spacer(Modifier.height(12.dp))
        amountCard(state, onAmount, onScenario, onSwap, onPick)
        sectionLabel(
            stringResource(R.string.true_cost_cheapest),
            trailing = state.feesChecked.takeIf { it.isNotBlank() }?.let { stringResource(R.string.true_cost_fees_checked, it) },
        )
        if ((AmountText.parse(state.amount) ?: 0.0) <= 0.0) {
            Text(
                stringResource(R.string.true_cost_enter_amount),
                color = Ink,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        val worst = state.results.maxOfOrNull { it.lostPercent } ?: 0.0
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.results.forEachIndexed { index, result ->
                if (index == 0) bestRoute(result, state.to, worst) else otherRoute(result, state.to, worst)
            }
        }
        Text(
            stringResource(R.string.true_cost_disclaimer),
            color = Mute,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun amountCard(
    state: ToolsState,
    onAmount: (String) -> Unit,
    onScenario: (Scenario) -> Unit,
    onSwap: () -> Unit,
    onPick: (PairSide) -> Unit,
) {
    val scenarios = listOf(Scenario.RECEIVE, Scenario.SEND, Scenario.TRAVEL)
    Column(
        modifier =
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(OrangePrimary)
                .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        segmented(
            options =
                listOf(
                    stringResource(R.string.scenario_receive),
                    stringResource(R.string.scenario_send),
                    stringResource(R.string.scenario_travel),
                ),
            selected = scenarios.indexOf(state.scenario),
            onSelect = { onScenario(scenarios[it]) },
            onOrange = true,
        )
        Column {
            Text(stringResource(R.string.true_cost_amount, state.from), color = Ink, fontSize = 13.sp)
            BasicTextField(
                value = state.amount,
                onValueChange = onAmount,
                singleLine = true,
                textStyle = TextStyle(fontFamily = SpaceGrotesk, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Ink),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(Ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            currencyButton(state.from, onClick = { onPick(PairSide.FROM) })
            Text("→", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 10.dp))
            currencyButton(state.to, onClick = { onPick(PairSide.TO) })
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onSwap,
                modifier = Modifier.size(44.dp).background(Ink, CircleShape),
            ) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.swap), tint = Color.White)
            }
        }
        state.idealAmount?.let {
            Text(stringResource(R.string.true_cost_mid, state.to, money(it)), color = Ink, fontSize = 12.sp)
        }
    }
}

@Composable
private fun bestRoute(
    result: RouteResult,
    to: String,
    worst: Double,
) {
    val uriHandler = LocalUriHandler.current
    brandCard(border = BorderStroke(2.dp, OrangePrimary), radius = 16.dp, padding = 14.dp, spacing = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(result.route.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
            badge(stringResource(R.string.true_cost_best))
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "$to ${money(result.received)}",
                fontFamily = SpaceGrotesk,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = OrangeSecondary,
                modifier = Modifier.weight(1f),
            )
            loseText(result.lostPercent)
        }
        lossBar(result.lostPercent, worst, OrangePrimary)
        if (result.route.note.isNotBlank()) Text(result.route.note, fontSize = 11.sp, color = Mute)
        val url = result.route.partnerUrl
        if (url != null) {
            primaryButton(stringResource(R.string.true_cost_open, providerName(result)), onClick = { uriHandler.openUri(url) })
            Text(
                stringResource(R.string.true_cost_partner_note),
                fontSize = 10.sp,
                color = Mute,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun otherRoute(
    result: RouteResult,
    to: String,
    worst: Double,
) {
    brandCard(radius = 16.dp, padding = 14.dp, spacing = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(result.route.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Ink)
                loseText(result.lostPercent)
            }
            Text("$to ${money(result.received)}", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
        }
        lossBar(result.lostPercent, worst, Ink)
        if (result.route.note.isNotBlank()) Text(result.route.note, fontSize = 11.sp, color = Mute)
        val url = result.route.partnerUrl
        if (url != null) {
            val uriHandler = LocalUriHandler.current
            OutlinedButton(
                onClick = { uriHandler.openUri(url) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, LineColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeSecondary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Text(stringResource(R.string.true_cost_open, providerName(result)), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

/** "Wise account to bank, then PesaLink" -> "Wise". */
private fun providerName(result: RouteResult) = result.route.name.substringBefore(' ')

@Composable
private fun loseText(lostPercent: Double) {
    val high = lostPercent > HIGH_LOSS_PERCENT
    Text(
        stringResource(R.string.true_cost_lose, ConvertUseCase.formatPercent(lostPercent)),
        fontSize = 12.sp,
        color = if (high) Bad else Mute,
        fontWeight = if (high) FontWeight.SemiBold else FontWeight.Normal,
    )
}

/** Bar of what arrives: full width is the mid-market amount, the red tail is what the route keeps. */
@Composable
private fun lossBar(
    lostPercent: Double,
    worst: Double,
    color: Color,
) {
    // Stretch the scale so small differences between routes stay visible.
    val scale = (worst * 1.2).coerceAtLeast(1.0)
    val kept = (1.0 - lostPercent / scale).coerceIn(0.05, 1.0).toFloat()
    Row(
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(LineColor),
    ) {
        Box(Modifier.weight(kept).fillMaxHeight().background(color))
        if (kept < 1f) Box(Modifier.weight(1f - kept).fillMaxHeight().background(Bad.copy(alpha = 0.25f)))
    }
}
