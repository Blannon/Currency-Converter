package com.blannonnetwork.currencyconveter.presentation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.alerts.Notifier
import com.blannonnetwork.currencyconveter.domain.AmountText
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.RateAlert
import com.blannonnetwork.currencyconveter.presentation.ui.brandCard
import com.blannonnetwork.currencyconveter.presentation.ui.choiceButton
import com.blannonnetwork.currencyconveter.presentation.ui.numberField
import com.blannonnetwork.currencyconveter.presentation.ui.primaryButton
import com.blannonnetwork.currencyconveter.presentation.ui.screenTitle
import com.blannonnetwork.currencyconveter.presentation.ui.sectionLabel
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Bad
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.LineColor
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangeSecondary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Paper
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.pro.ProLimits
import com.blannonnetwork.currencyconveter.pro.ProSales
import com.blannonnetwork.currencyconveter.truecost.PairSide
import com.blannonnetwork.currencyconveter.truecost.currencyButton
import com.blannonnetwork.currencyconveter.truecost.pairPicker
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

/** The Alerts tab: rate alerts and the daily rate notification for the current pair. */
@Composable
fun alertsScreen(viewModel: ExchangeViewModel = koinViewModel()) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<ExchangeAction?>(null) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionDenied = !granted
            pendingAction?.let(viewModel::onAction)
            pendingAction = null
        }

    // Ask for notification permission (Android 13+) the first time an alert is set up.
    fun runWithPermission(action: ExchangeAction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.canNotify(context)) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onAction(action)
        }
    }

    alertsContent(
        state = viewModel.state,
        permissionDenied = permissionDenied,
        onNeedsPermission = ::runWithPermission,
        onAction = viewModel::onAction,
    )
}

@Composable
fun alertsContent(
    state: ExchangeState,
    permissionDenied: Boolean,
    onNeedsPermission: (ExchangeAction) -> Unit,
    onAction: (ExchangeAction) -> Unit,
) {
    val from = state.from.code
    val to = state.to.code
    var target by remember(from, to) { mutableStateOf(state.rate?.let { ConvertUseCase.formatRate(it) } ?: "") }
    var above by remember(from, to) { mutableStateOf(true) }
    val atLimit = state.alerts.size >= state.alertLimit
    // The pair is shared by every tab, so a choice made here also shows on Convert.
    var picking by rememberSaveable { mutableStateOf<PairSide?>(null) }
    picking?.let { side -> pairPicker(side, state, onAction) { picking = null } }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Paper)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
    ) {
        screenTitle(stringResource(R.string.alerts_title), subtitle = stringResource(R.string.alerts_subtitle))
        Spacer(Modifier.height(12.dp))
        brandCard {
            Text(stringResource(R.string.alert_pair), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                currencyButton(from, onClick = { picking = PairSide.FROM })
                Text("→", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                currencyButton(to, onClick = { picking = PairSide.TO })
            }
            Text(stringResource(R.string.alert_when, from), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                choiceButton(stringResource(R.string.alert_above), above, { above = true }, Modifier.weight(1f))
                choiceButton(stringResource(R.string.alert_below), !above, { above = false }, Modifier.weight(1f))
            }
            numberField(
                label = stringResource(R.string.alert_target_hint, to),
                value = target,
                onValueChange = { target = AmountText.clean(it) },
            )
            primaryButton(
                stringResource(R.string.alert_add),
                onClick = { onNeedsPermission(ExchangeAction.AddAlert(target, above)) },
                enabled = !atLimit && AmountText.parseRate(target, state.rate)?.let { it > 0 } == true,
            )
            limitNote(state, atLimit)
            if (permissionDenied) {
                Text(stringResource(R.string.notifications_denied), color = Bad, fontSize = 12.sp)
            }
        }

        sectionLabel(stringResource(R.string.alerts_yours))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.alerts.isEmpty()) {
                brandCard(radius = 14.dp, padding = 14.dp) {
                    Text(stringResource(R.string.alerts_empty), color = Mute, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
            state.alerts.forEach { alert ->
                alertRow(alert, if (alert.from == from && alert.to == to) state.rate else null) {
                    onAction(ExchangeAction.RemoveAlert(alert.id))
                }
            }
            dailyRow(from, to, state.dailyEnabledForPair) { onNeedsPermission(ExchangeAction.ToggleDailyRate) }
        }
    }
}

@Composable
private fun limitNote(
    state: ExchangeState,
    atLimit: Boolean,
) {
    if (!atLimit) return
    if (state.isPro || !ProSales.OPEN) {
        Text(stringResource(R.string.alert_limit, state.alertLimit), color = Mute, fontSize = 12.sp)
    } else {
        val openPro = LocalOpenPro.current
        Text(stringResource(R.string.alert_limit_free, ProLimits.FREE_ALERTS, ProLimits.PRO_ALERTS), color = Mute, fontSize = 12.sp)
        TextButton(onClick = openPro) { Text(stringResource(R.string.pro_get), color = OrangeSecondary, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun alertRow(
    alert: RateAlert,
    rate: Double?,
    onDelete: () -> Unit,
) {
    brandCard(radius = 14.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                val sign = if (alert.above) "≥" else "≤"
                Text(
                    "1 ${alert.from} $sign ${ConvertUseCase.formatRate(alert.target)} ${alert.to}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Ink,
                )
                rate?.let {
                    val toGo = abs(alert.target - it) / it * 100
                    Text(
                        stringResource(R.string.alert_progress, ConvertUseCase.formatRate(it), ConvertUseCase.formatPercent(toGo)),
                        fontSize = 12.sp,
                        color = Mute,
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.alert_delete), tint = Mute)
            }
        }
    }
}

@Composable
private fun dailyRow(
    from: String,
    to: String,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    brandCard(radius = 14.dp, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.daily_toggle, from, to), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Ink)
                Text(stringResource(R.string.daily_hint), fontSize = 12.sp, color = Mute)
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors =
                    SwitchDefaults.colors(
                        checkedTrackColor = OrangePrimary,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = LineColor,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = LineColor,
                    ),
            )
        }
    }
}
