package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.Scenario
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Locale

val DeepOrange = Color(0xFFC43600)

fun money(value: Double): String {
    val format = NumberFormat.getNumberInstance(Locale.getDefault())
    format.maximumFractionDigits = 2
    format.minimumFractionDigits = 2
    return format.format(value)
}

@Composable
fun trueCostScreen(viewModel: ToolsViewModel = koinViewModel()) {
    LaunchedEffect(Unit) { viewModel.syncPair() }
    val state = viewModel.state
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.true_cost_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            scenarioChip(state.scenario, Scenario.RECEIVE, stringResource(R.string.scenario_receive), viewModel::setScenario)
            scenarioChip(state.scenario, Scenario.SEND, stringResource(R.string.scenario_send), viewModel::setScenario)
            scenarioChip(state.scenario, Scenario.TRAVEL, stringResource(R.string.scenario_travel), viewModel::setScenario)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepOrange, contentColor = Color.White),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.amount,
                    onValueChange = viewModel::setAmount,
                    label = { Text(stringResource(R.string.true_cost_amount, state.from), color = Color.White) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${state.from} → ${state.to}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::swap) { Text("⇅ " + stringResource(R.string.swap), color = Color.White) }
                }
                state.idealAmount?.let {
                    Text(stringResource(R.string.true_cost_mid, state.to, money(it)), fontSize = 13.sp)
                }
            }
        }
        Text(
            stringResource(R.string.true_cost_checked, state.feesChecked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.results.forEachIndexed { index, result ->
            val best = index == 0
            Card(
                shape = RoundedCornerShape(16.dp),
                border = if (best) BorderStroke(2.dp, Color(0xFFFF6D00)) else null,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(Modifier.padding(14.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(result.route.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (best) Text(stringResource(R.string.true_cost_best), color = DeepOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${state.to} ${money(result.received)}",
                            fontSize = if (best) 22.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (best) DeepOrange else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            stringResource(R.string.true_cost_lose, ConvertUseCase.formatPercent(result.lostPercent)),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (result.route.note.isNotBlank()) {
                        Text(result.route.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val url = result.route.partnerUrl
                    if (best && url != null) {
                        Button(
                            onClick = { uriHandler.openUri(url) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.true_cost_open, result.route.name.substringBefore(' '))) }
                        Text(stringResource(R.string.true_cost_partner_note), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text(stringResource(R.string.true_cost_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun scenarioChip(
    current: Scenario,
    value: Scenario,
    label: String,
    onSelect: (Scenario) -> Unit,
) {
    FilterChip(selected = current == value, onClick = { onSelect(value) }, label = { Text(label) })
}
