package com.blannonnetwork.currencyconveter.moneylog

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.presentation.ExchangeAction
import com.blannonnetwork.currencyconveter.presentation.ExchangeViewModel
import com.blannonnetwork.currencyconveter.presentation.ui.badge
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.choiceButton
import com.blannonnetwork.currencyconveter.presentation.ui.inkCard
import com.blannonnetwork.currencyconveter.presentation.ui.primaryButton
import com.blannonnetwork.currencyconveter.presentation.ui.screenTitle
import com.blannonnetwork.currencyconveter.presentation.ui.sectionLabel
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Bad
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Glow
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Good
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper
import com.blannonnetwork.currencyconveter.presentation.ui.theme.PeachSoft
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.truecost.money
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

/** Above this, a typing mistake or a swapped currency is more likely than a real cost. */
private const val ODD_PERCENT = 40.0

/** The Money log tab: real exchanges, what each one cost, and the year's totals. */
@Composable
fun moneyLogScreen(
    viewModel: MoneyLogViewModel = koinViewModel(),
    exchange: ExchangeViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.report_failed)
    LaunchedEffect(Unit) { viewModel.findMissingRates() }

    val state = viewModel.state
    val form = state.form
    if (form != null) {
        logFormScreen(
            form = form,
            suggestions = state.suggestions,
            saveFailed = state.saveFailed,
            currencies = exchange.state.allCurrencies,
            favorites = exchange.state.favoriteCurrencies,
            onToggleFavorite = { exchange.onAction(ExchangeAction.ToggleFavorite(it)) },
            onChange = viewModel::changeForm,
            onSave = viewModel::save,
            onDelete = viewModel::deleteOpen,
            onClose = viewModel::closeForm,
        )
    } else {
        moneyLogContent(
            state = state,
            onYear = viewModel::selectYear,
            onAdd = viewModel::openNew,
            onOpen = viewModel::openExisting,
            onReport = { kind ->
                scope.launch {
                    if (!ReportSharer.share(context, kind, state.year, state.yearEntries)) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

@Composable
fun moneyLogContent(
    state: MoneyLogState,
    onYear: (String) -> Unit,
    onAdd: () -> Unit,
    onOpen: (MoneyEntry) -> Unit,
    onReport: (ReportKind) -> Unit,
) {
    val openPro = LocalOpenPro.current
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Paper)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
    ) {
        screenTitle(stringResource(R.string.log_title), subtitle = stringResource(R.string.log_subtitle))
        Spacer(Modifier.height(12.dp))
        if (state.years.size > 1) yearPicker(state, onYear)

        val entries = state.yearEntries
        val totals = MoneyLog.totals(entries)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            totals.forEach { totalCard(it, state.year) }
            primaryButton(
                stringResource(R.string.log_add),
                onClick = if (state.canAdd) onAdd else openPro,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            freeNote(state)
        }

        if (totals.isNotEmpty()) byService(totals, state.isPro)
        if (entries.isNotEmpty()) reportButtons(state.isPro, onReport)

        sectionLabel(stringResource(R.string.log_entries, state.year))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (entries.isEmpty()) {
                brandCard(radius = 14.dp, padding = 14.dp) {
                    Text(stringResource(R.string.log_empty), color = Mute, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
            entries.forEach { entryRow(it, state.loadingRates) { onOpen(it) } }
        }
        listOf(R.string.log_storage_note, R.string.log_rates_note, R.string.rates_attribution).forEach {
            Text(stringResource(it), color = Mute, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
        }
    }
}

@Composable
private fun yearPicker(
    state: MoneyLogState,
    onYear: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.years.forEach { year -> choiceButton(year, selected = year == state.year, onClick = { onYear(year) }) }
    }
}

@Composable
private fun totalCard(
    total: CurrencyTotal,
    year: String,
) {
    inkCard {
        val label = if (total.cost >= 0) R.string.log_cost_label else R.string.log_gain_label
        Text(stringResource(label, year), color = Glow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "${money(abs(total.cost))} ${total.code}",
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (total.cost >= 0 && total.sent > 0) {
            Text(
                stringResource(R.string.log_cost_of, ConvertUseCase.formatPercent(total.cost / total.sent * 100), "${money(total.sent)} ${total.code}"),
                color = PeachSoft,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun freeNote(state: MoneyLogState) {
    if (state.isPro) return
    val openPro = LocalOpenPro.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        if (state.canAdd) {
            Text(stringResource(R.string.log_free_left, state.entries.size, MoneyLog.FREE_ENTRIES), color = Mute, fontSize = 12.sp)
        } else {
            Text(stringResource(R.string.log_free_full, MoneyLog.FREE_ENTRIES), color = Mute, fontSize = 13.sp, lineHeight = 18.sp)
            TextButton(onClick = openPro) { Text(stringResource(R.string.pro_get), color = OrangeSecondary, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun byService(
    totals: List<CurrencyTotal>,
    isPro: Boolean,
) {
    sectionLabel(stringResource(R.string.log_by_service))
    if (!isPro) {
        lockedRow(stringResource(R.string.log_by_service_locked))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        totals.forEach { total ->
            brandCard(radius = 14.dp, padding = 14.dp) {
                total.services.forEach { service ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            service.service,
                            color = Ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        costText(service.cost, service.percent, total.code)
                    }
                }
            }
        }
    }
}

/** A row that says what Pro would show here, and opens the Pro page. */
@Composable
private fun lockedRow(text: String) {
    val openPro = LocalOpenPro.current
    brandCard(modifier = Modifier.clickable(onClick = openPro), radius = 14.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            badge(stringResource(R.string.chart_pro))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Mute)
        }
    }
}

@Composable
private fun reportButtons(
    isPro: Boolean,
    onReport: (ReportKind) -> Unit,
) {
    val openPro = LocalOpenPro.current
    val suffix = if (isPro) "" else " · " + stringResource(R.string.chart_pro)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(ReportKind.PDF to R.string.report_pdf, ReportKind.SPREADSHEET to R.string.report_sheet).forEach { (kind, label) ->
            choiceButton(
                stringResource(label) + suffix,
                selected = false,
                onClick = { if (isPro) onReport(kind) else openPro() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun entryRow(
    entry: MoneyEntry,
    loading: Boolean,
    onClick: () -> Unit,
) {
    brandCard(modifier = Modifier.clickable(onClick = onClick), radius = 14.dp, padding = 14.dp, spacing = 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                entry.service,
                color = Ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(entry.day, color = Mute, fontSize = 12.sp)
        }
        Text("${money(entry.sent)} ${entry.sentCode} → ${money(entry.received)} ${entry.receivedCode}", color = Ink, fontSize = 14.sp)
        val cost = entry.cost
        val percent = entry.costPercent
        if (cost == null || percent == null) {
            Text(stringResource(if (loading) R.string.log_rate_loading else R.string.log_rate_missing), color = Mute, fontSize = 12.sp, lineHeight = 16.sp)
        } else {
            costText(cost, percent, entry.sentCode)
            if (abs(percent) > ODD_PERCENT) Text(stringResource(R.string.log_row_check), color = Bad, fontSize = 12.sp, lineHeight = 16.sp)
        }
        if (entry.note.isNotEmpty()) Text(entry.note, color = Mute, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun costText(
    cost: Double,
    percent: Double,
    code: String,
) {
    val amount = "${money(abs(cost))} $code"
    Text(
        if (cost >= 0) stringResource(R.string.log_row_cost, amount, ConvertUseCase.formatPercent(percent)) else stringResource(R.string.log_row_gain, amount),
        color = if (cost >= 0) OrangeSecondary else Good,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
    )
}
