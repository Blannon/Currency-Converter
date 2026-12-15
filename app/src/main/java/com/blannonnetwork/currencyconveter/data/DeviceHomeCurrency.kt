package com.blannonnetwork.currencyconveter.data

import android.content.Context
import android.telephony.TelephonyManager
import com.blannonnetwork.currencyconveter.domain.HomeCurrency
import java.util.Locale
import java.util.TimeZone

/** Guesses the user's currency from where the phone is. Needs no permission. */
fun interface HomeCurrencySource {
    fun guess(available: Set<String>): String?
}

class DeviceHomeCurrency(
    private val context: Context,
) : HomeCurrencySource {
    override fun guess(available: Set<String>): String? {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return HomeCurrency.guess(
            countries = listOf(telephony?.networkCountryIso, telephony?.simCountryIso),
            timeZoneId = TimeZone.getDefault().id,
            localeCountry = Locale.getDefault().country,
            available = available,
        )
    }
}
