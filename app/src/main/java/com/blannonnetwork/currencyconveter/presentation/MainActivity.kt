package com.blannonnetwork.currencyconveter.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.blannonnetwork.currencyconveter.ads.AdsManager
import com.blannonnetwork.currencyconveter.ads.bannerAd
import com.blannonnetwork.currencyconveter.moneylog.moneyLogScreen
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
                    appScaffold(tab = tab, onTab = { tab = it }, aboveTabs = { bannerAd() }) {
                        when (tab) {
                            TAB_TRUE_COST -> trueCostScreen()
                            TAB_CHECK -> rateCheckScreen()
                            TAB_ALERTS -> alertsScreen()
                            TAB_LOG -> moneyLogScreen()
                            else -> exchangeScreenCore()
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
