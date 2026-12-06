package com.blannonnetwork.currencyconveter.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blannonnetwork.currencyconveter.alerts.AlertStore
import com.blannonnetwork.currencyconveter.data.ExchangeRepositoryImpl
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.Locale

class ExchangeViewModel(
    private val convertUseCase: ConvertUseCase,
    private val ratesRepository: RatesRepository,
    private val userPrefs: UserPrefs,
    private val alertStore: AlertStore,
) : ViewModel() {
    var state by mutableStateOf(
        ExchangeState(
            favoriteCurrencies = userPrefs.favorites ?: ExchangeState().favoriteCurrencies,
            amount = userPrefs.amount ?: "",
            alerts = alertStore.alerts(),
            isLoading = true,
        ),
    )
        private set

    private var conversionJob: Job? = null

    init {
        viewModelScope.launch {
            ratesRepository.rateTable.filterNotNull().collect { onRateTable(it) }
        }
        refreshRates(force = false)
    }

    private fun onRateTable(table: RateTable) {
        val currencies =
            if (state.allCurrencies.map { it.code }.toSet() == table.currencyCodes) {
                state.allCurrencies
            } else {
                ExchangeRepositoryImpl.currenciesFor(table.currencyCodes)
            }
        val (defaultFrom, defaultTo) = defaultPair(currencies)
        state =
            state.copy(
                allCurrencies = currencies,
                from = state.from.takeIf { it.code.isNotEmpty() } ?: defaultFrom,
                to = state.to.takeIf { it.code.isNotEmpty() } ?: defaultTo,
                ratesUpdatedAtEpochSec = table.updatedAtEpochSec,
                isLoading = false,
                error = null,
            )
        convert()
    }

    private fun defaultPair(currencies: List<Currency>): Pair<Currency, Currency> {
        fun find(code: String?) = code?.let { c -> currencies.firstOrNull { it.code == c } }
        val localCode = localCurrencyCode()
        val from = find(userPrefs.fromCode) ?: find(localCode) ?: find("USD") ?: currencies.first()
        val fallbackTo = if (from.code == "USD") "EUR" else "USD"
        val to = find(userPrefs.toCode) ?: find(fallbackTo) ?: currencies.getOrElse(1) { currencies.first() }
        return from to to
    }

    private fun localCurrencyCode(): String? =
        try {
            java.util.Currency.getInstance(Locale.getDefault()).currencyCode
        } catch (e: IllegalArgumentException) {
            null
        }

    private fun refreshRates(force: Boolean) {
        viewModelScope.launch {
            val result = ratesRepository.refresh(force)
            state =
                if (result.isSuccess) {
                    state.copy(isOffline = false, isLoading = false)
                } else if (ratesRepository.rateTable.value != null) {
                    state.copy(isOffline = true, isLoading = false)
                } else {
                    state.copy(
                        isOffline = true,
                        isLoading = false,
                        error = "Couldn't download exchange rates. Connect to the internet once and MonitoRate will work offline after that.",
                    )
                }
        }
    }

    fun onAction(action: ExchangeAction) {
        when (action) {
            ExchangeAction.Clear -> {
                conversionJob?.cancel()
                state = state.copy(amount = "", result = "", quickAccessRates = emptyMap())
                userPrefs.amount = ""
            }
            ExchangeAction.Delete -> {
                if (state.amount.isBlank()) return
                setAmount(state.amount.dropLast(1))
            }
            is ExchangeAction.Input -> {
                val candidate = state.amount + action.value
                if (AMOUNT_PATTERN.matches(candidate)) setAmount(candidate)
            }
            is ExchangeAction.SetAmount -> {
                if (action.amount.isEmpty() || AMOUNT_PATTERN.matches(action.amount)) setAmount(action.amount)
            }
            is ExchangeAction.SelectedFrom -> {
                val currency = state.allCurrencies.getOrNull(action.index) ?: return
                state = state.copy(from = currency)
                userPrefs.fromCode = currency.code
                convert()
            }
            is ExchangeAction.SelectedTo -> {
                val currency = state.allCurrencies.getOrNull(action.index) ?: return
                state = state.copy(to = currency)
                userPrefs.toCode = currency.code
                convert()
            }
            ExchangeAction.Swap -> {
                state = state.copy(from = state.to, to = state.from)
                userPrefs.fromCode = state.from.code
                userPrefs.toCode = state.to.code
                convert()
            }
            ExchangeAction.RefreshRates -> {
                refreshRates(force = true)
                state = state.copy(alerts = alertStore.alerts())
            }
            is ExchangeAction.AddAlert -> {
                val target = action.target.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: return
                alertStore.add(state.from.code, state.to.code, target, action.above) ?: return
                state = state.copy(alerts = alertStore.alerts())
            }
            is ExchangeAction.RemoveAlert -> {
                alertStore.remove(listOf(action.id))
                state = state.copy(alerts = alertStore.alerts())
            }
            ExchangeAction.ToggleDailyRate -> {
                val pair = pairKey()
                alertStore.dailyPair = if (alertStore.dailyPair == pair) null else pair
                alertStore.lastDailyUpdateEpochSec = 0
                state = state.copy(dailyEnabledForPair = alertStore.dailyPair == pair)
            }
            is ExchangeAction.ToggleFavorite -> {
                val favorites = state.favoriteCurrencies.toMutableList()
                if (!favorites.remove(action.currencyCode) && favorites.size < MAX_FAVORITES) {
                    favorites.add(action.currencyCode)
                }
                state = state.copy(favoriteCurrencies = favorites)
                userPrefs.favorites = favorites
                convert()
            }
            is ExchangeAction.ReorderFavorites -> {
                state = state.copy(favoriteCurrencies = action.newOrder)
                userPrefs.favorites = action.newOrder
            }
        }
    }

    private fun setAmount(amount: String) {
        state = state.copy(amount = amount)
        userPrefs.amount = amount
        convert()
    }

    /** Conversion is local (no network), so it runs on every change without debouncing. */
    private fun convert() {
        conversionJob?.cancel()
        val table = ratesRepository.rateTable.value ?: return
        val snapshot = state
        if (snapshot.from.code.isEmpty() || snapshot.to.code.isEmpty()) return
        val rate = table.rate(snapshot.from.code, snapshot.to.code)
        val change = table.changePercent(snapshot.from.code, snapshot.to.code)
        conversionJob =
            viewModelScope.launch {
                val result =
                    convertUseCase(snapshot.from.code, snapshot.to.code, snapshot.amount)
                        .getOrElse { "" }
                val amountValue = snapshot.amount.toDoubleOrNull() ?: 1.0
                val quick =
                    snapshot.favoriteCurrencies.associateWith { code ->
                        table.convert(snapshot.from.code, code, amountValue)
                            ?.let { ConvertUseCase.formatAmount(it) } ?: ""
                    }
                state =
                    state.copy(
                        result = result,
                        rate = rate,
                        changePercent = change,
                        quickAccessRates = quick,
                        dailyEnabledForPair = alertStore.dailyPair == pairKey(),
                    )
            }
    }

    private fun pairKey(): String = "${state.from.code}:${state.to.code}"

    private companion object {
        val AMOUNT_PATTERN = Regex("^(\\d{0,9})(?:\\.(\\d{0,2}))?$")
        const val MAX_FAVORITES = 8
    }
}
