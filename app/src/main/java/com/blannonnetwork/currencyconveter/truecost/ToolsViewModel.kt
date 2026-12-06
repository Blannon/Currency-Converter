package com.blannonnetwork.currencyconveter.truecost

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.domain.RateCheck
import com.blannonnetwork.currencyconveter.domain.RateCheckResult
import com.blannonnetwork.currencyconveter.domain.RatesRepository
import com.blannonnetwork.currencyconveter.domain.RouteResult
import com.blannonnetwork.currencyconveter.domain.Scenario
import com.blannonnetwork.currencyconveter.domain.TrueCostCalculator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ToolsState(
    val from: String = "USD",
    val to: String = "KES",
    val scenario: Scenario = Scenario.RECEIVE,
    val amount: String = "500",
    val results: List<RouteResult> = emptyList(),
    val idealAmount: Double? = null,
    val feesChecked: String = "",
    val cardLocal: String = "",
    val cardOffered: String = "",
    val cardResult: RateCheckResult? = null,
    val boardRate: String = "",
    val boardResult: RateCheckResult? = null,
)

/** State for the "What you really get" and "Check a rate" tabs. All maths runs on the phone. */
class ToolsViewModel(
    private val ratesRepository: RatesRepository,
    private val routesRepository: RoutesRepository,
    private val userPrefs: UserPrefs,
) : ViewModel() {
    var state by mutableStateOf(ToolsState())
        private set

    init {
        syncPair()
        viewModelScope.launch {
            ratesRepository.rateTable.combine(routesRepository.catalog) { _, _ -> }.collect { recompute() }
        }
        viewModelScope.launch { routesRepository.refresh() }
    }

    /** Uses the pair chosen on the Convert tab. */
    fun syncPair() {
        val from = userPrefs.fromCode ?: state.from
        val to = userPrefs.toCode ?: state.to
        if (from != state.from || to != state.to) {
            state = state.copy(from = from, to = to)
            recompute()
        }
    }

    fun swap() {
        state = state.copy(from = state.to, to = state.from)
        recompute()
    }

    fun setScenario(scenario: Scenario) {
        state = state.copy(scenario = scenario)
        recompute()
    }

    fun setAmount(value: String) = update { copy(amount = clean(value)) }

    fun setCardLocal(value: String) = update { copy(cardLocal = clean(value)) }

    fun setCardOffered(value: String) = update { copy(cardOffered = clean(value)) }

    fun setBoardRate(value: String) = update { copy(boardRate = clean(value)) }

    private fun update(change: ToolsState.() -> ToolsState) {
        state = state.change()
        recompute()
    }

    private fun clean(value: String) = value.replace(',', '.').filter { it.isDigit() || it == '.' }.take(12)

    private fun recompute() {
        val table = ratesRepository.rateTable.value ?: return
        val catalog = routesRepository.catalog.value
        val s = state
        val amount = s.amount.toDoubleOrNull() ?: 0.0
        val results =
            if (catalog == null || amount <= 0) {
                emptyList()
            } else {
                TrueCostCalculator.compare(amount, s.from, s.to, table, catalog.routes.filter { it.scenario == s.scenario })
            }
        // Card machine and board checks: home currency = "from", local currency = "to".
        val card =
            s.cardLocal.toDoubleOrNull()?.let { local ->
                s.cardOffered.toDoubleOrNull()?.let { offered -> RateCheck.cardMachine(local, offered, s.to, s.from, table) }
            }
        val board = s.boardRate.toDoubleOrNull()?.let { RateCheck.boardRate(it, s.from, s.to, table) }
        state =
            s.copy(
                results = results,
                idealAmount = table.convert(s.from, s.to, amount),
                feesChecked = catalog?.checked ?: "",
                cardResult = card,
                boardResult = board,
            )
    }
}
