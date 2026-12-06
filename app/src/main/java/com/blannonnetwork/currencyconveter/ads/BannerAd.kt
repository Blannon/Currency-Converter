package com.blannonnetwork.currencyconveter.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.blannonnetwork.currencyconveter.BuildConfig
import com.blannonnetwork.currencyconveter.pro.ProRepository
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import org.koin.compose.koinInject

/** The app's one ad: a small banner above the tabs. Hidden for Pro and until consent allows ads. */
@Composable
fun bannerAd(
    modifier: Modifier = Modifier,
    ads: AdsManager = koinInject(),
    pro: ProRepository = koinInject(),
) {
    val canShow by ads.canShowAds.collectAsState()
    val isPro by pro.isPro.collectAsState()
    if (!canShow || isPro) return

    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    val adView =
        remember(widthDp) {
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                loadAd(AdRequest.Builder().build())
            }
        }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    AndroidView(factory = { adView }, modifier = modifier.fillMaxWidth())
}
