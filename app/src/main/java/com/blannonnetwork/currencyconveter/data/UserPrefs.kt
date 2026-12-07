package com.blannonnetwork.currencyconveter.data

import android.content.Context

/** Remembers the user's favorites and last conversion between launches. */
class UserPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var favorites: List<String>?
        get() = prefs.getString(KEY_FAVORITES, null)?.split(',')?.filter { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_FAVORITES, value?.joinToString(",")).apply()

    var fromCode: String?
        get() = prefs.getString(KEY_FROM, null)
        set(value) = prefs.edit().putString(KEY_FROM, value).apply()

    var toCode: String?
        get() = prefs.getString(KEY_TO, null)
        set(value) = prefs.edit().putString(KEY_TO, value).apply()

    var amount: String?
        get() = prefs.getString(KEY_AMOUNT, null)
        set(value) = prefs.edit().putString(KEY_AMOUNT, value).apply()

    private companion object {
        const val PREFS_NAME = "user_prefs"
        const val KEY_FAVORITES = "favorites"
        const val KEY_FROM = "from_code"
        const val KEY_TO = "to_code"
        const val KEY_AMOUNT = "amount"
    }
}
