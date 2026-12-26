package com.blannonnetwork.currencyconveter.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.alerts.RateCheckWorker
import com.blannonnetwork.currencyconveter.data.DeviceSeason
import com.blannonnetwork.currencyconveter.data.RatesRepositoryImpl
import com.blannonnetwork.currencyconveter.moneylog.yearChartCard
import com.blannonnetwork.currencyconveter.presentation.ui.SeasonStyle
import com.blannonnetwork.currencyconveter.presentation.ui.seasonBanner
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Bad
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Glow
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Good
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeDeeper
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper2
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.pro.ProSales
import com.blannonnetwork.currencyconveter.domain.Currency as AppCurrency

/** Colours from the MonitoRate design concepts and website. */
object Brand {
    val Orange = OrangePrimary
    val DeepOrange = OrangeSecondary
    val Deeper = OrangeDeeper
    val Cream = Paper
    val Cream2 = Paper2
    val Ink = com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
    val Muted = Mute
    val Line = LineColor
    val Up = Good
    val Down = Bad
    val Peach = Glow
    val PeachSoft = com.blannonnetwork.currencyconveter.presentation.ui.theme.PeachSoft
}

/** Switches the bottom tab (0 Convert, 1 True cost, 2 Card check, 3 Alerts, 4 Money log). */
val LocalSelectTab = androidx.compose.runtime.compositionLocalOf<(Int) -> Unit> { {} }

const val TAB_CONVERT = 0
const val TAB_TRUE_COST = 1
const val TAB_CHECK = 2
const val TAB_ALERTS = 3
const val TAB_LOG = 4

@Composable
internal fun convertScreen(
    state: ExchangeState,
    onAction: (ExchangeAction) -> Unit,
) {
    var pickingFrom by rememberSaveable { mutableStateOf(true) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    if (showPicker) {
        currencyPickerBottomSheet(
            currencies = state.allCurrencies,
            favoriteCurrencies = state.favoriteCurrencies,
            onCurrencySelected = { currency ->
                val index = state.allCurrencies.indexOf(currency)
                if (index != -1) onAction(if (pickingFrom) ExchangeAction.SelectedFrom(index) else ExchangeAction.SelectedTo(index))
            },
            onToggleFavorite = { onAction(ExchangeAction.ToggleFavorite(it)) },
            onDismiss = { showPicker = false },
        )
    }

    val context = LocalContext.current
    // Read on each start, so a holiday look ends by itself; the app is reopened far more often than once a day.
    val season = remember { DeviceSeason.now(context) }
    val offlineMessage = stringResource(R.string.refresh_failed)
    LaunchedEffect(state.refreshFailures) {
        if (state.refreshFailures > 0) android.widget.Toast.makeText(context, offlineMessage, android.widget.Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Brand.Cream)
                .verticalScroll(rememberScrollState()),
    ) {
        header(isPro = state.isPro, seasonBadge = season?.let { SeasonStyle.badge(it.look) })
        seasonBanner(season)
        statusLine(state, onRefresh = { onAction(ExchangeAction.RefreshRates) })

        when {
            state.allCurrencies.isEmpty() && state.isLoading -> loadingCard()
            state.allCurrencies.isEmpty() -> noRatesCard(state.error, onRetry = { onAction(ExchangeAction.RefreshRates) })
            else -> {
                converterCard(
                    state = state,
                    onAction = onAction,
                    onPickFrom = {
                        pickingFrom = true
                        showPicker = true
                    },
                    onPickTo = {
                        pickingFrom = false
                        showPicker = true
                    },
                )
                yearChartCard(state.from.code, state.to.code, state.isPro)
                trueCostTeaser()
                favorites(
                    state = state,
                    onPick = { code ->
                        val index = state.allCurrencies.indexOfFirst { it.code == code }
                        if (index != -1) onAction(ExchangeAction.SelectedTo(index))
                    },
                    onEdit = {
                        pickingFrom = false
                        showPicker = true
                    },
                )
            }
        }
        attribution()
    }
}

@Composable
private fun header(
    isPro: Boolean,
    seasonBadge: String? = null,
) {
    val context = LocalContext.current
    val openPro = LocalOpenPro.current
    val selectTab = LocalSelectTab.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Brand.Orange),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            // Festive decoration on the mark's corner; the orange mark itself never changes.
            seasonBadge?.let {
                Text(it, fontSize = 15.sp, modifier = Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp))
            }
        }
        Text(
            stringResource(R.string.app_name),
            color = Brand.Ink,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 10.dp).weight(1f),
        )
        if (!isPro && ProSales.OPEN) {
            roundButton(onClick = openPro) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = stringResource(R.string.pro_get), tint = Brand.DeepOrange)
            }
        }
        roundButton(onClick = { tryPinWidget(context) }) {
            Icon(Icons.Filled.Widgets, contentDescription = stringResource(R.string.add_widget), tint = Brand.Ink)
        }
        roundButton(onClick = { selectTab(TAB_ALERTS) }) {
            Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.alerts_title), tint = Brand.Ink)
        }
    }
}

@Composable
private fun roundButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .padding(start = 6.dp)
                .size(44.dp)
                .shadow(2.dp, CircleShape)
                .background(Color.White, CircleShape),
    ) { content() }
}

@Composable
private fun statusLine(
    state: ExchangeState,
    onRefresh: () -> Unit,
) {
    val updated = formatRatesUpdated(state.ratesUpdatedAtEpochSec)
    val text =
        when {
            state.ratesUpdatedAtEpochSec == null -> stringResource(R.string.status_no_rates)
            state.isOffline -> stringResource(R.string.status_offline, updated)
            else -> stringResource(R.string.status_online, updated)
        }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onRefresh).padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 2.dp, color = Brand.Orange)
        } else {
            Box(Modifier.size(8.dp).background(if (state.isOffline) Brand.Muted else Brand.Up, CircleShape))
        }
        Text(text, color = Brand.Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun card(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = Brand.Ink.copy(alpha = 0.08f))
                .background(Color.White, RoundedCornerShape(20.dp))
                .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun loadingCard() {
    card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 3.dp, color = Brand.Orange)
            Text(stringResource(R.string.loading_currencies), color = Brand.Muted, modifier = Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
private fun noRatesCard(
    error: String?,
    onRetry: () -> Unit,
) {
    card {
        Text(stringResource(R.string.no_rates_title), color = Brand.Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Text(error ?: stringResource(R.string.no_rates_body), color = Brand.Muted, fontSize = 14.sp)
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Orange, contentColor = Brand.Ink),
        ) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun converterCard(
    state: ExchangeState,
    onAction: (ExchangeAction) -> Unit,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
) {
    card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            currencyChip(state.from, onPickFrom)
            BasicTextField(
                value = state.amount,
                onValueChange = { onAction(ExchangeAction.SetAmount(it)) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = SpaceGrotesk, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Brand.Ink, textAlign = TextAlign.End),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(Brand.Orange),
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (state.amount.isEmpty()) {
                            Text("0", fontFamily = SpaceGrotesk, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Brand.Line, textAlign = TextAlign.End)
                        }
                        inner()
                    }
                },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Brand.Line)
            IconButton(
                onClick = { onAction(ExchangeAction.Swap) },
                modifier = Modifier.padding(horizontal = 10.dp).size(40.dp).background(Brand.Orange, CircleShape),
            ) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.swap), tint = Color.White)
            }
            HorizontalDivider(modifier = Modifier.weight(1f), color = Brand.Line)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            currencyChip(state.to, onPickTo)
            Text(
                state.result.ifEmpty { "0" },
                fontFamily = SpaceGrotesk,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.DeepOrange,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
        }
        rateLine(state)
    }
}

@Composable
private fun rateLine(state: ExchangeState) {
    val rate = state.rate ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "1 ${state.from.code} = ${com.blannonnetwork.currencyconveter.domain.ConvertUseCase.formatRate(rate)} ${state.to.code}",
            color = Brand.Muted,
            fontSize = 13.sp,
        )
        state.changePercent?.let { change ->
            Text(
                "  " + RateCheckWorker.formatChange(change) + " " + stringResource(R.string.today),
                color = changeColor(change),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

fun changeColor(change: Double): Color =
    when {
        change > 0 -> Brand.Up
        change < 0 -> Brand.Down
        else -> Brand.Muted
    }

@Composable
private fun currencyChip(
    currency: AppCurrency,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        currencyBadge(currency.code, getCurrencyColor(currency.code))
        Text(
            currency.code,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = Brand.Ink,
            modifier = Modifier.padding(start = 8.dp),
        )
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.select_currency), tint = Brand.Muted)
    }
}

@Composable
fun currencyBadge(
    code: String,
    color: Color,
) {
    Box(modifier = Modifier.size(30.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(currencySymbol(code), color = if (color == Brand.Orange) Brand.Ink else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** A short symbol such as $, €, £ or KSh; falls back to the first letters of the code. */
fun currencySymbol(code: String): String {
    val known = mapOf("KES" to "KSh", "UGX" to "USh", "TZS" to "TSh", "NGN" to "₦", "AED" to "AED", "INR" to "₹", "XOF" to "CFA", "XAF" to "CFA")
    known[code]?.let { return it }
    val symbol =
        try {
            java.util.Currency.getInstance(code).getSymbol(java.util.Locale.US)
        } catch (ignored: IllegalArgumentException) {
            code
        }
    return if (symbol.length <= 2) symbol else code.take(2)
}

@Composable
private fun trueCostTeaser() {
    val selectTab = LocalSelectTab.current
    Row(
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brand.Ink)
                .clickable { selectTab(TAB_TRUE_COST) }
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.teaser_label), color = Brand.Peach, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
            Text(
                stringResource(R.string.teaser_body),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White)
    }
}

@Composable
private fun favorites(
    state: ExchangeState,
    onPick: (String) -> Unit,
    onEdit: () -> Unit,
) {
    val codes = state.favoriteCurrencies.filter { code -> state.allCurrencies.any { it.code == code } }
    Text(
        stringResource(R.string.favorites_header, state.amount.ifEmpty { "1" }, state.from.code),
        color = Brand.Muted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
    )
    val tiles: List<String?> = codes + listOf(null)
    tiles.chunked(2).forEach { row ->
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            row.forEach { code ->
                Box(modifier = Modifier.weight(1f)) {
                    if (code == null) {
                        addTile(onEdit)
                    } else {
                        favoriteTile(code, state.quickAccessRates[code].orEmpty(), state.quickAccessChanges[code], onPick)
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun favoriteTile(
    code: String,
    value: String,
    change: Double?,
    onPick: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .clickable { onPick(code) }
                .padding(12.dp),
    ) {
        Text(code, color = Brand.Muted, fontSize = 12.sp)
        Text(value.ifEmpty { "-" }, color = Brand.Ink, fontFamily = SpaceGrotesk, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            change?.let { RateCheckWorker.formatChange(it) } ?: " ",
            color = change?.let { changeColor(it) } ?: Brand.Muted,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun addTile(onClick: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brand.Line)
                .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Brand.DeepOrange)
        Text(stringResource(R.string.edit_favorites), color = Brand.DeepOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun attribution() {
    // Attribution is required by the free ExchangeRate-API open access terms.
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = { uriHandler.openUri(RatesRepositoryImpl.ATTRIBUTION_URL) },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(stringResource(R.string.rates_attribution), color = Brand.Muted, fontSize = 12.sp)
    }
    Spacer(Modifier.width(1.dp).height(8.dp))
}
