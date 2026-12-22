package com.blannonnetwork.currencyconveter.di

import com.blannonnetwork.currencyconveter.ads.AdsManager
import com.blannonnetwork.currencyconveter.alerts.AlertStore
import com.blannonnetwork.currencyconveter.data.DeviceHomeCurrency
import com.blannonnetwork.currencyconveter.data.ExchangeRepositoryImpl
import com.blannonnetwork.currencyconveter.data.HomeCurrencySource
import com.blannonnetwork.currencyconveter.data.RateHistoryStore
import com.blannonnetwork.currencyconveter.data.RateTableStore
import com.blannonnetwork.currencyconveter.data.RatesRepositoryImpl
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.data.network.KtorClientProvider
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.ExchangeRepository
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.moneylog.MoneyLogStore
import com.blannonnetwork.currencyconveter.moneylog.MoneyLogViewModel
import com.blannonnetwork.currencyconveter.moneylog.PastRatesRepository
import com.blannonnetwork.currencyconveter.presentation.ExchangeViewModel
import com.blannonnetwork.currencyconveter.pro.ProRepository
import com.blannonnetwork.currencyconveter.truecost.RoutesRepository
import com.blannonnetwork.currencyconveter.truecost.ToolsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.io.File

val appModule =
    module {
        single { KtorClientProvider.create() }

        single { RateTableStore(File(androidContext().filesDir, "rates.json")) }
        single { RateHistoryStore(File(androidContext().filesDir, "rate_history.json")) }
        single<RatesRepository> { RatesRepositoryImpl(get(), get(), history = get()) }
        single<ExchangeRepository> { ExchangeRepositoryImpl(get()) }
        single { UserPrefs(androidContext()) }
        single<HomeCurrencySource> { DeviceHomeCurrency(androidContext()) }
        single { AlertStore(androidContext()) }
        single { ProRepository(androidContext()) }
        single { AdsManager(androidContext()) }
        single {
            RoutesRepository(get(), File(androidContext().filesDir, "routes.json")) {
                androidContext().assets.open("routes.json").bufferedReader().use { it.readText() }
            }
        }

        single { MoneyLogStore(File(androidContext().filesDir, "money_log.json")) }
        single { PastRatesRepository(get(), File(androidContext().cacheDir, "past_rates"), get()) }

        single { ConvertUseCase(get()) }

        viewModel { ExchangeViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { ToolsViewModel(get(), get(), get()) }
        viewModel { MoneyLogViewModel(get(), get(), get(), get()) }
    }
