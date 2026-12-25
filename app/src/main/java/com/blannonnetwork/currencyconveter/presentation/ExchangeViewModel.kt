package com.blannonnetwork.currencyconveter.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blannonnetwork.currencyconveter.alerts.AlertStore
import com.blannonnetwork.currencyconveter.data.ExchangeRepositoryImpl
import com.blannonnetwork.currencyconveter.data.HomeCurrencySource
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.domain.AmountText
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.CurrencySign
import com.blannonnetwork.currencyconveter.domain.HomeCurrency
import com.blannonnetwork.currencyconveter.domain.RateTable
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.pro.ProLimits
import com.blannonnetwork.currencyconveter.pro.ProRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class ExchangeViewModel(
    private val convertUseCase: ConvertUseCase,
    private val ratesRepository: RatesRepository,
    private val userPrefs: UserPrefs,
    private val alertStore: AlertStore,
    private val proRepository: ProRepository,
    private val homeCurrency: HomeCurrencySource,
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
        viewModelScope.launch {
            proRepository.isPro.collect { isPro ->
                state = state.copy(isPro = isPro, alertLimit = ProLimits.maxAlerts(isPro))
            }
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
        // Save the starting pair so the other tabs use the same currencies.
        if (userPrefs.fromCode == null) userPrefs.fromCode = (state.from.takeIf { it.code.isNotEmpty() } ?: defaultFrom).code
        if (userPrefs.toCode == null) userPrefs.toCode = (state.to.takeIf { it.code.isNotEmpty() } ?: defaultTo).code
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

    /** First launch: the pair the website would show this person (see HomeCurrency). */
    private fun defaultPair(currencies: List<Currency>): Pair<Currency, Currency> {
        fun find(code: String?) = code?.let { c -> currencies.firstOrNull { it.code == c } }
        val home = homeCurrency.guess(currencies.map { it.code }.toSet())
        val (startFrom, startTo) = HomeCurrency.startingPair(home)
        if (userPrefs.favorites == null) {
            val favorites = HomeCurrency.startingFavorites(home, startFrom to startTo).filter { find(it) != null }
            userPrefs.favorites = favorites
            state = state.copy(favoriteCurrencies = favorites)
        }
        val from = find(userPrefs.fromCode) ?: find(startFrom) ?: find("USD") ?: currencies.first()
        val to =
            find(userPrefs.toCode)?.takeIf { it.code != from.code }
                ?: find(startTo)?.takeIf { it.code != from.code }
                ?: find(if (from.code == "USD") "EUR" else "USD")
                ?: currencies.getOrElse(1) { currencies.first() }
        return from to to
    }

    private fun refreshRates(force: Boolean) {
        viewModelScope.launch {
            val result = ratesRepository.refresh(force)
            state =
                if (result.isSuccess) {
                    state.copy(isOffline = false, isLoading = false)
                } else if (ratesRepository.rateTable.value != null) {
                    state.copy(isOffline = true, isLoading = false, refreshFailures = state.refreshFailures + if (force) 1 else 0)
                } else {
                    state.copy(
                        isOffline = true,
                        isLoading = false,
                        refreshFailures = state.refreshFailures + if (force) 1 else 0,
                        error = "Couldn't download exchange rates. Connect to the internet once and MonitoRate will work offline after that.",
                    )
                }
        }
    }

    fun onAction(action: ExchangeAction) {
        when (action) {
            ExchangeAction.Clear, ExchangeAction.Delete, is ExchangeAction.Input, is ExchangeAction.SetAmount -> onAmountAction(action)
            // Choosing the other side's currency swaps the two, so a pair is never USD to USD.
            is ExchangeAction.SelectedFrom -> state.allCurrencies.getOrNull(action.index)?.let { setPair(state.pairWith(it, isFrom = true)) }
            is ExchangeAction.SelectedTo -> state.allCurrencies.getOrNull(action.index)?.let { setPair(state.pairWith(it, isFrom = false)) }
            is ExchangeAction.FollowSign ->
                state.namedCurrency(action.text, action.isFrom)?.let { setPair(state.pairWith(it, action.isFrom)) }
            ExchangeAction.Swap -> setPair(state.to to state.from)
            ExchangeAction.RefreshRates -> {
                state = state.copy(alerts = alertStore.alerts(), isLoading = true)
                refreshRates(force = true)
            }
            is ExchangeAction.AddAlert, is ExchangeAction.RemoveAlert, ExchangeAction.ToggleDailyRate -> onAlertAction(action)
            is ExchangeAction.ToggleFavorite -> toggleFavorite(action.currencyCode)
            is ExchangeAction.ReorderFavorites -> {
                state = state.copy(favoriteCurrencies = action.newOrder)
                userPrefs.favorites = action.newOrder
            }
        }
    }

    private fun onAmountAction(action: ExchangeAction) {
        if (action is ExchangeAction.SetAmount) onAction(ExchangeAction.FollowSign(action.amount, isFrom = true))
        val newAmount =
            when (action) {
                ExchangeAction.Clear -> ""
                ExchangeAction.Delete -> state.amount.dropLast(1)
                is ExchangeAction.Input -> AmountText.clean(state.amount + action.value)
                is ExchangeAction.SetAmount -> AmountText.clean(action.amount)
                else -> null
            }
        newAmount?.let { setAmount(it) }
    }

    private fun setPair(pair: Pair<Currency, Currency>) {
        val (from, to) = pair
        state = state.copy(from = from, to = to)
        userPrefs.fromCode = from.code
        userPrefs.toCode = to.code
        convert()
    }

    private fun onAlertAction(action: ExchangeAction) {
        when (action) {
            is ExchangeAction.AddAlert -> {
                val target = AmountText.parseRate(action.target, state.rate)?.takeIf { it > 0 }
                if (target != null) alertStore.add(state.from.code, state.to.code, target, action.above, state.alertLimit)
            }
            is ExchangeAction.RemoveAlert -> alertStore.remove(listOf(action.id))
            ExchangeAction.ToggleDailyRate -> {
                val pair = pairKey
                alertStore.dailyPair = if (alertStore.dailyPair == pair) null else pair
                alertStore.lastDailyUpdateEpochSec = 0
            }
            else -> Unit
        }
        state = state.copy(alerts = alertStore.alerts(), dailyEnabledForPair = alertStore.dailyPair == pairKey)
    }

    private fun toggleFavorite(code: String) {
        val favorites = state.favoriteCurrencies.toMutableList()
        if (!favorites.remove(code) && favorites.size < MAX_FAVORITES) {
            favorites.add(code)
        }
        state = state.copy(favoriteCurrencies = favorites)
        userPrefs.favorites = favorites
        convert()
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
                val amountValue = AmountText.parse(snapshot.amount) ?: 1.0
                val changes = snapshot.favoriteCurrencies.associateWith { code -> table.changePercent(snapshot.from.code, code) }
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
                        quickAccessChanges = changes,
                        dailyEnabledForPair = alertStore.dailyPair == pairKey,
                    )
            }
    }

    private val pairKey: String get() = "${state.from.code}:${state.to.code}"

    private companion object {
        const val MAX_FAVORITES = 8
    }
}

/** The pair after choosing [currency] on one side. Choosing the other side's currency swaps the two. */
private fun ExchangeState.pairWith(
    currency: Currency,
    isFrom: Boolean,
): Pair<Currency, Currency> =
    if (isFrom) {
        Pair(currency, if (currency.code == to.code) from else to)
    } else {
        Pair(if (currency.code == from.code) to else from, currency)
    }

/** The currency an amount typed on one side names, or null when it is the one already there. */
private fun ExchangeState.namedCurrency(
    text: String,
    isFrom: Boolean,
): Currency? {
    val (side, other) = if (isFrom) Pair(from, to) else Pair(to, from)
    val code = CurrencySign.currencyOf(text, side.code, allCurrencies.map { it.code }.toSet(), other.code)
    return allCurrencies.firstOrNull { it.code == code && code != side.code }
}
