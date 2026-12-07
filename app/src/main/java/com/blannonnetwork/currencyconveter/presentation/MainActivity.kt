package com.blannonnetwork.currencyconveter.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.ads.AdsManager
import com.blannonnetwork.currencyconveter.ads.bannerAd
import com.blannonnetwork.currencyconveter.presentation.ui.theme.CurrencyConverterTheme
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.pro.ProRepository
import com.blannonnetwork.currencyconveter.pro.proDialog
import com.blannonnetwork.currencyconveter.truecost.rateCheckScreen
import com.blannonnetwork.currencyconveter.truecost.trueCostScreen
import com.blannonnetwork.currencyconveter.widget.family.refreshAllWidgets
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val proRepository: ProRepository by inject()
    private val adsManager: AdsManager by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!proRepository.isPro.value) adsManager.gatherConsent(this)
        setContent {
            CurrencyConverterTheme {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                var showPro by rememberSaveable { mutableStateOf(false) }
                if (showPro) proDialog(onDismiss = { showPro = false })
                CompositionLocalProvider(LocalOpenPro provides { showPro = true }, LocalSelectTab provides { tab = it }) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Brand.Cream,
                        bottomBar = {
                            Column {
                                bannerAd()
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = tab == 0,
                                        onClick = { tab = 0 },
                                        icon = { Icon(Icons.Filled.CurrencyExchange, contentDescription = null) },
                                        label = { Text(stringResource(R.string.tab_convert)) },
                                    )
                                    NavigationBarItem(
                                        selected = tab == 1,
                                        onClick = { tab = 1 },
                                        icon = { Icon(Icons.Filled.CompareArrows, contentDescription = null) },
                                        label = { Text(stringResource(R.string.tab_true_cost)) },
                                    )
                                    NavigationBarItem(
                                        selected = tab == 2,
                                        onClick = { tab = 2 },
                                        icon = { Icon(Icons.Filled.CreditCard, contentDescription = null) },
                                        label = { Text(stringResource(R.string.tab_check)) },
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier =
                                Modifier
                                    .padding(innerPadding)
                                    .fillMaxSize(),
                        ) {
                            when (tab) {
                                1 -> trueCostScreen()
                                2 -> rateCheckScreen()
                                else -> exchangeScreenCore()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Widgets follow the pair, amount and favorites chosen in the app.
        lifecycleScope.launch { refreshAllWidgets(applicationContext) }
    }

    override fun onResume() {
        super.onResume()
        // Picks up purchases made outside the app, renewals and refunds.
        proRepository.refresh()
    }
}
