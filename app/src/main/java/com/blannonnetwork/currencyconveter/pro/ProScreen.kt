package com.blannonnetwork.currencyconveter.pro

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.ads.AdsManager
import com.blannonnetwork.currencyconveter.truecost.DeepOrange
import org.koin.compose.koinInject

/** Opens the Pro screen from anywhere in the app. */
val LocalOpenPro = compositionLocalOf<() -> Unit> { {} }

private const val MANAGE_URL = "https://play.google.com/store/account/subscriptions"

@Composable
fun proDialog(
    onDismiss: () -> Unit,
    repository: ProRepository = koinInject(),
) {
    val isPro by repository.isPro.collectAsState()
    val plans by repository.plans.collectAsState()
    LaunchedEffect(Unit) { repository.refresh() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = DeepOrange)
                    Text(
                        stringResource(R.string.pro_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
                    }
                }
                if (isPro) {
                    proThanks()
                } else {
                    proOffer(plans, repository)
                }
                adPrivacyButton()
            }
        }
    }
}

@Composable
private fun proThanks() {
    val uriHandler = LocalUriHandler.current
    Text(stringResource(R.string.pro_active), style = MaterialTheme.typography.titleMedium)
    benefits()
    TextButton(onClick = { uriHandler.openUri(MANAGE_URL) }) {
        Text(stringResource(R.string.pro_manage))
    }
}

@Composable
private fun proOffer(
    plans: List<PlanOption>,
    repository: ProRepository,
) {
    val activity = LocalContext.current as? Activity
    var selected by rememberSaveable { mutableStateOf(PlanKind.YEARLY) }
    val chosen = plans.firstOrNull { it.kind == selected } ?: plans.firstOrNull()
    val trialDays = chosen?.trialDays ?: 0

    Text(stringResource(R.string.pro_pitch), style = MaterialTheme.typography.bodyLarge)
    benefits()
    if (plans.isEmpty()) {
        Text(stringResource(R.string.pro_unavailable), style = MaterialTheme.typography.bodyMedium)
        return
    }
    plans.forEach { plan ->
        planCard(plan, selected = plan == chosen, onClick = { selected = plan.kind })
    }
    Button(
        onClick = { if (activity != null && chosen != null) repository.buy(activity, chosen) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = Color.White),
    ) {
        Text(
            if (trialDays > 0) {
                stringResource(R.string.pro_start_trial, trialDays)
            } else {
                stringResource(R.string.pro_continue)
            },
        )
    }
    Text(stringResource(R.string.pro_fine_print), style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { repository.refresh() }) {
        Text(stringResource(R.string.pro_restore))
    }
}

@Composable
private fun adPrivacyButton(ads: AdsManager = koinInject()) {
    val activity = LocalContext.current as? Activity
    if (activity != null && ads.privacyOptionsRequired) {
        TextButton(onClick = { ads.showPrivacyOptions(activity) }) {
            Text(stringResource(R.string.ads_privacy))
        }
    }
}

@Composable
private fun benefits() {
    listOf(
        R.string.pro_benefit_ads,
        R.string.pro_benefit_alerts,
        R.string.pro_benefit_support,
        R.string.pro_benefit_free_tools,
    ).forEach { res ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = DeepOrange)
            Text(stringResource(res), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun planCard(
    plan: PlanOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val title =
        when (plan.kind) {
            PlanKind.YEARLY -> stringResource(R.string.pro_plan_yearly)
            PlanKind.MONTHLY -> stringResource(R.string.pro_plan_monthly)
            PlanKind.LIFETIME -> stringResource(R.string.pro_plan_lifetime)
        }
    val price =
        when (plan.kind) {
            PlanKind.YEARLY -> stringResource(R.string.pro_price_year, plan.price)
            PlanKind.MONTHLY -> stringResource(R.string.pro_price_month, plan.price)
            PlanKind.LIFETIME -> stringResource(R.string.pro_price_once, plan.price)
        }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) DeepOrange else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (plan.kind == PlanKind.YEARLY) {
                    Text(stringResource(R.string.pro_best_value), color = DeepOrange, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(price, style = MaterialTheme.typography.bodyMedium)
            if (plan.trialDays > 0) {
                Text(stringResource(R.string.pro_trial, plan.trialDays), color = DeepOrange, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
