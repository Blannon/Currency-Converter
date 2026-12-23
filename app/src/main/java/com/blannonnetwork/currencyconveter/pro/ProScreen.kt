package com.blannonnetwork.currencyconveter.pro

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.ads.AdsManager
import com.blannonnetwork.currencyconveter.presentation.ui.primaryButton
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Glow
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Ink
import com.blannonnetwork.currencyconveter.presentation.ui.theme.Mute
import com.blannonnetwork.currencyconveter.presentation.ui.theme.OrangePrimary
import com.blannonnetwork.currencyconveter.presentation.ui.theme.PeachSoft
import com.blannonnetwork.currencyconveter.presentation.ui.theme.SpaceGrotesk
import org.koin.compose.koinInject

/** Opens the Pro screen from anywhere in the app. */
val LocalOpenPro = compositionLocalOf<() -> Unit> { {} }

private const val MANAGE_URL = "https://play.google.com/store/account/subscriptions"

private val SoftText = Color(0xFFE8D5C6)

@Composable
fun proDialog(
    onDismiss: () -> Unit,
    repository: ProRepository = koinInject(),
) {
    val activity = LocalActivity.current
    val isPro by repository.isPro.collectAsState()
    val plans by repository.plans.collectAsState()
    LaunchedEffect(Unit) { repository.refresh() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        proContent(
            isPro = isPro,
            plans = plans,
            onBuy = { plan -> if (activity != null) repository.buy(activity, plan) },
            onRestore = repository::refresh,
            onClose = onDismiss,
            footer = { adPrivacyButton() },
        )
    }
}

/** The Pro paywall in the dark brand style of the design concepts. */
@Composable
fun proContent(
    isPro: Boolean,
    plans: List<PlanOption>,
    onBuy: (PlanOption) -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    footer: @Composable () -> Unit = {},
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Ink)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
            }
        }
        Box(
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(OrangePrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Ink, modifier = Modifier.size(30.dp))
        }
        Text(
            stringResource(if (isPro) R.string.pro_active else R.string.pro_headline),
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 34.sp,
        )
        Text(stringResource(R.string.pro_pitch), color = PeachSoft, fontSize = 14.sp, lineHeight = 20.sp)
        benefits()
        if (isPro) {
            val uriHandler = LocalUriHandler.current
            TextButton(onClick = { uriHandler.openUri(MANAGE_URL) }) {
                Text(stringResource(R.string.pro_manage), color = Glow, fontWeight = FontWeight.SemiBold)
            }
        } else {
            proOffer(plans, onBuy, onRestore)
        }
        footer()
    }
}

@Composable
private fun proOffer(
    plans: List<PlanOption>,
    onBuy: (PlanOption) -> Unit,
    onRestore: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(PlanKind.YEARLY) }
    val chosen = plans.firstOrNull { it.kind == selected } ?: plans.firstOrNull()
    val trialDays = chosen?.trialDays ?: 0

    if (plans.isEmpty()) {
        Text(stringResource(R.string.pro_unavailable), color = PeachSoft, fontSize = 14.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        plans.forEach { plan ->
            planCard(plan, selected = plan == chosen, onClick = { selected = plan.kind })
        }
    }
    primaryButton(
        text =
            if (trialDays > 0) {
                stringResource(R.string.pro_start_trial, trialDays)
            } else {
                stringResource(R.string.pro_continue)
            },
        onClick = { chosen?.let(onBuy) },
        container = OrangePrimary,
        content = Ink,
    )
    Text(
        stringResource(R.string.pro_fine_print),
        color = SoftText,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.pro_restore), color = Glow, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun adPrivacyButton(ads: AdsManager = koinInject()) {
    val activity = LocalActivity.current
    if (activity != null && ads.privacyOptionsRequired) {
        TextButton(onClick = { ads.showPrivacyOptions(activity) }) {
            Text(stringResource(R.string.ads_privacy), color = Glow)
        }
    }
}

@Composable
private fun benefits() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            R.string.pro_benefit_log,
            R.string.pro_benefit_totals,
            R.string.pro_benefit_reports,
            R.string.pro_benefit_chart,
            R.string.pro_benefit_ads,
            R.string.pro_benefit_alerts,
            R.string.pro_benefit_free_tools,
        ).forEach { res ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFFFF8A3D), modifier = Modifier.size(18.dp))
                Text(stringResource(res), color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
            }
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
    val shape = RoundedCornerShape(16.dp)
    val border = if (selected) BorderStroke(3.dp, OrangePrimary) else BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                .border(border, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val main = if (selected) Ink else Color.White
        val sub = if (selected) Mute else SoftText
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = main, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (plan.kind == PlanKind.YEARLY) {
                    Text(
                        stringResource(R.string.pro_best_value),
                        color = if (selected) Color(0xFF8F2700) else Ink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier =
                            Modifier
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) PeachSoft else Glow)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            if (plan.trialDays > 0) {
                Text(stringResource(R.string.pro_trial, plan.trialDays), color = sub, fontSize = 12.sp)
            }
        }
        Text(price, color = main, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
