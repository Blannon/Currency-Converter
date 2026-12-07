package com.blannonnetwork.currencyconveter.presentation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.alerts.Notifier
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.pro.ProLimits

/** Bottom sheet to manage rate alerts and the daily rate notification for the current pair. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun alertsSheet(
    state: ExchangeState,
    onAction: (ExchangeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<ExchangeAction?>(null) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionDenied = !granted
            pendingAction?.let(onAction)
            pendingAction = null
        }

    // Ask for notification permission (Android 13+) the first time an alert is set up.
    fun runWithPermission(action: ExchangeAction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.canNotify(context)) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onAction(action)
        }
    }

    val from = state.from.code
    val to = state.to.code
    var target by remember(from, to) { mutableStateOf(state.rate?.let { ConvertUseCase.formatRate(it) } ?: "") }
    var above by remember(from, to) { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.alerts_title), style = MaterialTheme.typography.titleLarge)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.daily_toggle, from, to),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = state.dailyEnabledForPair,
                    onCheckedChange = { runWithPermission(ExchangeAction.ToggleDailyRate) },
                )
            }

            HorizontalDivider()

            Text(stringResource(R.string.alert_when, from), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = above, onClick = { above = true }, label = { Text(stringResource(R.string.alert_above)) })
                FilterChip(selected = !above, onClick = { above = false }, label = { Text(stringResource(R.string.alert_below)) })
            }
            OutlinedTextField(
                value = target,
                onValueChange = { target = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                label = { Text(stringResource(R.string.alert_target_hint, to)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            val atLimit = state.alerts.size >= state.alertLimit
            Button(
                onClick = { runWithPermission(ExchangeAction.AddAlert(target, above)) },
                enabled = !atLimit && target.replace(',', '.').toDoubleOrNull()?.let { it > 0 } == true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.alert_add))
            }
            if (atLimit && state.isPro) {
                Text(stringResource(R.string.alert_limit, state.alertLimit), style = MaterialTheme.typography.bodySmall)
            } else if (atLimit) {
                val openPro = LocalOpenPro.current
                Text(
                    stringResource(R.string.alert_limit_free, ProLimits.FREE_ALERTS, ProLimits.PRO_ALERTS),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = openPro) { Text(stringResource(R.string.pro_get)) }
            }
            if (permissionDenied) {
                Text(
                    stringResource(R.string.notifications_denied),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(Modifier.height(4.dp))
            if (state.alerts.isEmpty()) {
                Text(stringResource(R.string.alerts_empty), style = MaterialTheme.typography.bodySmall)
            }
            state.alerts.forEach { alert ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val sign = if (alert.above) "≥" else "≤"
                    Text(
                        "1 ${alert.from} $sign ${ConvertUseCase.formatRate(alert.target)} ${alert.to}",
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onAction(ExchangeAction.RemoveAlert(alert.id)) }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.alert_delete))
                    }
                }
            }
        }
    }
}
