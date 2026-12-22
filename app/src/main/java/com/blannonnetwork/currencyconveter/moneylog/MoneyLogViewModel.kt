package com.blannonnetwork.currencyconveter.moneylog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blannonnetwork.currencyconveter.data.UserPrefs
import com.blannonnetwork.currencyconveter.pro.ProRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What is typed into the "Add an exchange" form. */
data class LogForm(
    /** The entry being changed, or null for a new one. */
    val original: MoneyEntry? = null,
    val day: String,
    val service: String = "",
    val sent: String = "",
    val sentCode: String,
    val received: String = "",
    val receivedCode: String,
    val note: String = "",
) {
    val isValid: Boolean get() = service.isNotBlank() && MoneyLog.parseAmount(sent) != null && MoneyLog.parseAmount(received) != null
}

data class MoneyLogState(
    val entries: List<MoneyEntry> = emptyList(),
    val year: String = Day.today().take(4),
    val isPro: Boolean = false,
    /** Open form, or null when the list is shown. */
    val form: LogForm? = null,
    /** True while market rates are being looked up. */
    val loadingRates: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val years: List<String> get() = (MoneyLog.years(entries) + year).distinct().sortedDescending()
    val yearEntries: List<MoneyEntry> get() = MoneyLog.newestFirst(entries.filter { it.year == year })
    val canAdd: Boolean get() = MoneyLog.canAdd(entries.size, isPro)

    /** Services used before, most used first, then common ones, for one-tap entry. */
    val suggestions: List<String>
        get() {
            val used = entries.groupingBy { it.service }.eachCount().toList().sortedByDescending { it.second }.map { it.first }
            return (used + COMMON_SERVICES).distinctBy { it.lowercase() }.take(MAX_SUGGESTIONS)
        }

    private companion object {
        val COMMON_SERVICES = listOf("Wise", "PayPal", "Payoneer", "WorldRemit", "Bank", "ATM")
        const val MAX_SUGGESTIONS = 8
    }
}

class MoneyLogViewModel(
    private val store: MoneyLogStore,
    private val pastRates: PastRatesRepository,
    private val userPrefs: UserPrefs,
    proRepository: ProRepository,
) : ViewModel() {
    var state by mutableStateOf(MoneyLogState())
        private set

    private var rateJob: Job? = null

    init {
        viewModelScope.launch { store.entries.collect { state = state.copy(entries = it) } }
        viewModelScope.launch { proRepository.isPro.collect { state = state.copy(isPro = it) } }
    }

    fun selectYear(year: String) {
        state = state.copy(year = year)
    }

    fun openNew() {
        val last = MoneyLog.newestFirst(state.entries).firstOrNull()
        state =
            state.copy(
                saveFailed = false,
                form =
                    LogForm(
                        day = Day.today(),
                        sentCode = last?.sentCode ?: userPrefs.fromCode ?: "USD",
                        receivedCode = last?.receivedCode ?: userPrefs.toCode ?: "EUR",
                    ),
            )
    }

    fun openExisting(entry: MoneyEntry) {
        state =
            state.copy(
                saveFailed = false,
                form =
                    LogForm(
                        original = entry,
                        day = entry.day,
                        service = entry.service,
                        sent = plain(entry.sent),
                        sentCode = entry.sentCode,
                        received = plain(entry.received),
                        receivedCode = entry.receivedCode,
                        note = entry.note,
                    ),
            )
    }

    fun changeForm(form: LogForm) {
        state = state.copy(form = form)
    }

    fun closeForm() {
        state = state.copy(form = null, saveFailed = false)
    }

    fun save() {
        val form = state.form ?: return
        val sent = MoneyLog.parseAmount(form.sent)
        val received = MoneyLog.parseAmount(form.received)
        if (sent == null || received == null || !form.isValid) return
        if (form.original == null && !state.canAdd) return
        // The market rate stays valid only for the same day and currencies.
        val old = form.original?.takeIf { it.day == form.day && it.sentCode == form.sentCode && it.receivedCode == form.receivedCode }
        val entry =
            MoneyEntry(
                id = form.original?.id ?: System.currentTimeMillis(),
                day = form.day,
                service = form.service.trim(),
                sent = sent,
                sentCode = form.sentCode,
                received = received,
                receivedCode = form.receivedCode,
                note = form.note.trim(),
                marketRate = old?.marketRate,
                rateDay = old?.rateDay,
            )
        if (store.save(entry)) {
            state = state.copy(form = null, saveFailed = false, year = entry.year)
            findMissingRates()
        } else {
            state = state.copy(saveFailed = true)
        }
    }

    fun deleteOpen() {
        val id = state.form?.original?.id ?: return
        state = if (store.remove(id)) state.copy(form = null, saveFailed = false) else state.copy(saveFailed = true)
    }

    /** Looks up rates for entries saved without internet. Runs each time the screen opens. */
    fun findMissingRates() {
        val previous = rateJob
        rateJob =
            viewModelScope.launch {
                previous?.join()
                val missing = store.entries.value.filter { it.marketRate == null }
                if (missing.isEmpty()) return@launch
                state = state.copy(loadingRates = true)
                missing.forEach { entry ->
                    pastRates.rateOn(entry.sentCode, entry.receivedCode, entry.day)?.let { store.setRate(entry, it) }
                }
                state = state.copy(loadingRates = false)
            }
    }

    private fun plain(value: Double) = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
