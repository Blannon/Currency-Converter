package com.blannonnetwork.currencyconveter.moneylog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.AmountText
import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.CurrencySign
import com.blannonnetwork.currencyconveter.presentation.currencyPickerBottomSheet
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.choiceButton
import com.blannonnetwork.currencyconveter.presentation.ui.numberField
import com.blannonnetwork.currencyconveter.presentation.ui.primaryButton
import com.blannonnetwork.currencyconveter.presentation.ui.screenTitle
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Bad
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper

private const val MAX_TEXT = 60

private enum class Picking { NONE, SENT, RECEIVED, DAY, DELETE }

/** Adding or changing one exchange. */
@Composable
fun logFormScreen(
    form: LogForm,
    suggestions: List<String>,
    saveFailed: Boolean,
    currencies: List<Currency>,
    favorites: List<String>,
    onToggleFavorite: (String) -> Unit,
    onChange: (LogForm) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(Picking.NONE) }
    BackHandler(onBack = onClose)
    val codes = remember(currencies) { currencies.map { it.code }.toSet() }

    // "£72" typed while euros are selected means pounds.
    fun named(
        text: String,
        selected: String,
        other: String,
    ) = CurrencySign.currencyOf(text, selected, codes, other)
    when (picking) {
        Picking.SENT, Picking.RECEIVED ->
            currencyPickerBottomSheet(
                currencies = currencies,
                favoriteCurrencies = favorites,
                onCurrencySelected = { onChange(if (picking == Picking.SENT) form.copy(sentCode = it.code) else form.copy(receivedCode = it.code)) },
                onToggleFavorite = onToggleFavorite,
                onDismiss = { picking = Picking.NONE },
            )
        Picking.DAY -> dayPicker(form.day, onPick = { onChange(form.copy(day = it)) }, onDismiss = { picking = Picking.NONE })
        Picking.DELETE -> deleteQuestion(onDelete, onDismiss = { picking = Picking.NONE })
        Picking.NONE -> Unit
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Paper)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
    ) {
        screenTitle(stringResource(if (form.original == null) R.string.log_add else R.string.log_edit))
        Spacer(Modifier.height(12.dp))
        brandCard {
            amountRow(
                label = stringResource(R.string.log_sent),
                value = form.sent,
                code = form.sentCode,
                onValue = { onChange(form.copy(sent = AmountText.clean(it), sentCode = named(it, form.sentCode, form.receivedCode))) },
                onPick = { picking = Picking.SENT },
            )
            amountRow(
                label = stringResource(R.string.log_received),
                value = form.received,
                code = form.receivedCode,
                onValue = { onChange(form.copy(received = AmountText.clean(it), receivedCode = named(it, form.receivedCode, form.sentCode))) },
                onPick = { picking = Picking.RECEIVED },
            )
            pickerBox(stringResource(R.string.log_date), form.day, day = true) { picking = Picking.DAY }
            textField(stringResource(R.string.log_service), stringResource(R.string.log_service_hint), form.service) { onChange(form.copy(service = it)) }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { name ->
                    choiceButton(name, selected = form.service.equals(name, ignoreCase = true), onClick = { onChange(form.copy(service = name)) })
                }
            }
            textField(stringResource(R.string.log_note), stringResource(R.string.log_note_hint), form.note) { onChange(form.copy(note = it)) }
            if (saveFailed) Text(stringResource(R.string.log_save_failed), color = Bad, fontSize = 13.sp)
            primaryButton(stringResource(R.string.log_save), onClick = onSave, enabled = form.isValid)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.log_cancel), color = Mute, fontWeight = FontWeight.SemiBold) }
                if (form.original != null) {
                    TextButton(onClick = { picking = Picking.DELETE }) { Text(stringResource(R.string.log_delete), color = Bad, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun amountRow(
    label: String,
    value: String,
    code: String,
    onValue: (String) -> Unit,
    onPick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        numberField(
            label = label,
            value = value,
            onValueChange = onValue,
            modifier = Modifier.weight(1f),
        )
        pickerBox(null, code, day = false, onClick = onPick)
    }
}

/** A box that looks like a field and opens a picker. */
@Composable
private fun pickerBox(
    label: String?,
    value: String,
    day: Boolean,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let { Text(it, color = Mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
        val shape = RoundedCornerShape(12.dp)
        Row(
            modifier =
                (if (day) Modifier.fillMaxWidth() else Modifier)
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .background(Paper)
                    .border(1.dp, LineColor, shape)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = if (day) Modifier.weight(1f) else Modifier)
            Icon(
                if (day) Icons.Filled.CalendarMonth else Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(if (day) R.string.log_date else R.string.select_currency),
                tint = Mute,
            )
        }
    }
}

@Composable
private fun textField(
    label: String,
    hint: String,
    value: String,
    onValue: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = value,
            onValueChange = { onValue(it.take(MAX_TEXT)) },
            placeholder = { Text(hint, color = Mute) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                    focusedBorderColor = OrangePrimary,
                    unfocusedBorderColor = LineColor,
                ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun dayPicker(
    day: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val first = PastRatesRepository.FIRST_DAY
    val today = Day.today()
    val picker =
        rememberDatePickerState(
            initialSelectedDateMillis = Day.utcMillis(day),
            yearRange = first.take(4).toInt()..today.take(4).toInt(),
            selectableDates =
                object : SelectableDates {
                    // Only days that can have a market rate.
                    override fun isSelectableDate(utcTimeMillis: Long) = Day.ofUtcMillis(utcTimeMillis) in first..today
                },
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    picker.selectedDateMillis?.let { onPick(Day.ofUtcMillis(it)) }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.log_date_ok), color = OrangeSecondary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.log_cancel), color = Mute) } },
    ) { DatePicker(state = picker) }
}

@Composable
private fun deleteQuestion(
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        text = { Text(stringResource(R.string.log_delete_ask), color = Ink) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onDelete()
                },
            ) { Text(stringResource(R.string.log_delete_yes), color = Bad, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.log_cancel), color = Mute) } },
    )
}
