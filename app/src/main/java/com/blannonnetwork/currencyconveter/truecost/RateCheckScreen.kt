package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateCheckResult
import org.koin.androidx.compose.koinViewModel

/** Card machine "pay in local or home currency?" and exchange-board rate checks. */
@Composable
fun rateCheckScreen(viewModel: ToolsViewModel = koinViewModel()) {
    LaunchedEffect(Unit) { viewModel.syncPair() }
    val s = viewModel.state
    val home = s.from
    val local = s.to
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.check_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.check_pair, home, local), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text(stringResource(R.string.check_card_heading, local, home), fontWeight = FontWeight.SemiBold)
        numberField(s.cardLocal, viewModel::setCardLocal, stringResource(R.string.check_card_local, local))
        numberField(s.cardOffered, viewModel::setCardOffered, stringResource(R.string.check_card_offered, home))
        s.cardResult?.let { r ->
            verdict(
                title = if (r.extra > 0) stringResource(R.string.check_pay_local, local) else stringResource(R.string.check_pay_home, home),
                body = stringResource(R.string.check_card_body, ConvertUseCase.formatPercent(r.markupPercent), home, money(r.extra), money(r.fair)),
                good = r.extra <= 0,
            )
        }

        Text(stringResource(R.string.check_board_heading), fontWeight = FontWeight.SemiBold)
        numberField(s.boardRate, viewModel::setBoardRate, stringResource(R.string.check_board_label, home, local))
        s.boardResult?.let { r -> boardVerdict(r, home, local) }
    }
}

@Composable
private fun boardVerdict(
    r: RateCheckResult,
    home: String,
    local: String,
) {
    val fair = r.markupPercent <= FAIR_MARKUP
    verdict(
        title = stringResource(if (fair) R.string.check_board_fair else R.string.check_board_high, ConvertUseCase.formatPercent(r.markupPercent)),
        body = stringResource(R.string.check_board_body, home, ConvertUseCase.formatRate(r.fair), local),
        good = fair,
    )
}

private const val FAIR_MARKUP = 2.0

@Composable
private fun numberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun verdict(
    title: String,
    body: String,
    good: Boolean,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F140C), contentColor = Color.White),
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (good) Color(0xFF7FD483) else Color(0xFFFF8A3D))
            Text(body, fontSize = 14.sp, color = Color(0xFFFFE6D1))
        }
    }
}
