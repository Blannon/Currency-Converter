package com.blannonnetwork.currencyconveter.presentation

sealed interface ExchangeAction {
    data class Input(val value: String) : ExchangeAction

    data class SetAmount(val amount: String) : ExchangeAction

    /** Moves one side of the pair to the currency a typed or pasted amount names, such as "£72". */
    data class FollowSign(val text: String, val isFrom: Boolean) : ExchangeAction

    data object Clear : ExchangeAction

    data object Delete : ExchangeAction

    data object Swap : ExchangeAction

    data object RefreshRates : ExchangeAction

    data class SelectedFrom(val index: Int) : ExchangeAction

    data class SelectedTo(val index: Int) : ExchangeAction

    data class ToggleFavorite(val currencyCode: String) : ExchangeAction

    data class AddAlert(val target: String, val above: Boolean) : ExchangeAction

    data class RemoveAlert(val id: Long) : ExchangeAction

    data object ToggleDailyRate : ExchangeAction

    data class ReorderFavorites(val newOrder: List<String>) : ExchangeAction
}
