package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateCheckResult
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.inkCard
import com.blannonnetwork.currencyconveter.presentation.ui.numberField
import com.blannonnetwork.currencyconveter.presentation.ui.screenTitle
import com.blannonnetwork.currencyconveter.presentation.ui.sectionLabel
import com.blannonnetwork.currencyconveter.presentation.ui.statTile
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper
import com.blannonnetwork.currencyconveter.presentation.ui.theme.PeachSoft
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import org.koin.androidx.compose.koinViewModel

private const val FAIR_MARKUP = 2.0

/** Card machine "pay in local or home currency?" and exchange-board rate checks. */
@Composable
fun rateCheckScreen(viewModel: ToolsViewModel = koinViewModel()) {
    LaunchedEffect(Unit) { viewModel.syncPair() }
    rateCheckContent(
        state = viewModel.state,
        onCardLocal = viewModel::setCardLocal,
        onCardOffered = viewModel::setCardOffered,
        onBoardRate = viewModel::setBoardRate,
    )
}

@Composable
fun rateCheckContent(
    state: ToolsState,
    onCardLocal: (String) -> Unit,
    onCardOffered: (String) -> Unit,
    onBoardRate: (String) -> Unit,
) {
    val home = state.from
    val local = state.to
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Paper)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
    ) {
        screenTitle(
            stringResource(R.string.check_card_heading, local, home),
            eyebrow = stringResource(R.string.check_eyebrow),
            subtitle = stringResource(R.string.check_pair, home, local),
        )
        Spacer(Modifier.height(12.dp))
        brandCard {
            numberField(stringResource(R.string.check_card_local, local), state.cardLocal, onCardLocal)
            numberField(stringResource(R.string.check_card_offered, home), state.cardOffered, onCardOffered)
        }
        state.cardResult?.let { r ->
            Spacer(Modifier.height(12.dp))
            verdict(
                title = if (r.extra > 0) stringResource(R.string.check_pay_local, local) else stringResource(R.string.check_pay_home, home),
                body = stringResource(R.string.check_card_body, ConvertUseCase.formatPercent(r.markupPercent), home, money(r.extra), money(r.fair)),
                // Either way the answer is clear, so it gets the tick.
                good = true,
            ) {
                statTile(stringResource(R.string.check_fair_price), "$home ${money(r.fair)}", Modifier.weight(1f))
                statTile(stringResource(R.string.check_machine_price), "$home ${money(r.fair + r.extra)}", Modifier.weight(1f))
            }
        }

        sectionLabel(stringResource(R.string.check_board_heading))
        brandCard {
            numberField(stringResource(R.string.check_board_label, home, local), state.boardRate, onBoardRate)
        }
        state.boardResult?.let { r ->
            Spacer(Modifier.height(12.dp))
            boardVerdict(r, home, local)
        }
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
    ) {
        statTile(stringResource(R.string.check_mid_market), ConvertUseCase.formatRate(r.fair), Modifier.weight(1f))
        statTile(stringResource(R.string.check_their_rate), ConvertUseCase.formatRate(r.fair - r.extra), Modifier.weight(1f))
    }
}

/** Dark verdict card: an orange tick when the answer is clear, a warning when money is being lost. */
@Composable
private fun verdict(
    title: String,
    body: String,
    good: Boolean,
    tiles: @Composable RowScope.() -> Unit,
) {
    inkCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(if (good) OrangePrimary else PeachSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (good) Icons.Filled.Check else Icons.Filled.PriorityHigh, contentDescription = null, tint = Ink)
            }
            Text(
                title,
                color = Color.White,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Text(body, color = PeachSoft, fontSize = 14.sp, lineHeight = 20.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = tiles)
    }
}
