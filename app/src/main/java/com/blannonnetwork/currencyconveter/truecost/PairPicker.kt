package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.presentation.ExchangeAction
import com.blannonnetwork.currencyconveter.presentation.ExchangeState
import com.blannonnetwork.currencyconveter.presentation.currencyPickerBottomSheet
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute

/** Which side of the pair is being chosen. */
enum class PairSide { FROM, TO }

/** The currency list for one side. The choice is the app's shared pair, so every tab follows it. */
@Composable
fun pairPicker(
    side: PairSide,
    exchange: ExchangeState,
    onAction: (ExchangeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    currencyPickerBottomSheet(
        currencies = exchange.allCurrencies,
        favoriteCurrencies = exchange.favoriteCurrencies,
        onCurrencySelected = {
            val index = exchange.allCurrencies.indexOf(it)
            onAction(if (side == PairSide.FROM) ExchangeAction.SelectedFrom(index) else ExchangeAction.SelectedTo(index))
        },
        onToggleFavorite = { onAction(ExchangeAction.ToggleFavorite(it)) },
        onDismiss = onDismiss,
    )
}

/** A currency code that opens the list. */
@Composable
fun currencyButton(
    code: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, LineColor, shape)
                .clickable(onClick = onClick)
                .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(code, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.select_currency), tint = Mute)
    }
}
