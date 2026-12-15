package com.blannonnetwork.currencyconveter.domain

/**
 * Guesses the user's own currency and picks a first pair that fits them, the same way the website
 * does (website/src/main/resources/static/assets/site.js): people in countries that mostly receive
 * money from abroad start on "dollars in, my currency out"; everyone else starts on "my currency
 * abroad". Only signals already on the phone are used: no location permission, no IP lookup.
 */
object HomeCurrency {
    /** Currencies whose people mostly get paid from abroad: start on USD -> home. Same list as the website. */
    val RECEIVERS =
        setOf(
            "KES", "UGX", "TZS", "RWF", "ETB", "NGN", "GHS", "ZAR", "EGP", "MAD", "INR", "PKR", "BDT", "NPR",
            "LKR", "PHP", "IDR", "VND", "MXN", "BRL", "COP", "XOF", "XAF",
        )

    /** West and Central African CFA franc countries (ISO 3166 codes). */
    private val XOF_COUNTRIES = setOf("SN", "CI", "ML", "BF", "TG", "BJ", "NE", "GW")
    private val XAF_COUNTRIES = setOf("CM", "GA", "CG", "TD", "CF", "GQ")

    private val ZONES =
        mapOf(
            "Africa/Nairobi" to "KES", "Africa/Kampala" to "UGX", "Africa/Dar_es_Salaam" to "TZS",
            "Africa/Kigali" to "RWF", "Africa/Addis_Ababa" to "ETB", "Africa/Lagos" to "NGN", "Africa/Accra" to "GHS",
            "Africa/Johannesburg" to "ZAR", "Africa/Cairo" to "EGP", "Africa/Casablanca" to "MAD",
            "Africa/Dakar" to "XOF", "Africa/Abidjan" to "XOF", "Africa/Bamako" to "XOF", "Africa/Ouagadougou" to "XOF",
            "Africa/Lome" to "XOF", "Africa/Porto-Novo" to "XOF", "Africa/Niamey" to "XOF", "Africa/Bissau" to "XOF",
            "Africa/Douala" to "XAF", "Africa/Libreville" to "XAF", "Africa/Brazzaville" to "XAF",
            "Africa/Ndjamena" to "XAF", "Africa/Bangui" to "XAF", "Africa/Malabo" to "XAF",
            "Asia/Dubai" to "AED", "Asia/Riyadh" to "SAR", "Asia/Qatar" to "QAR", "Asia/Kuwait" to "KWD",
            "Asia/Kolkata" to "INR", "Asia/Calcutta" to "INR", "Asia/Karachi" to "PKR", "Asia/Dhaka" to "BDT",
            "Asia/Kathmandu" to "NPR", "Asia/Katmandu" to "NPR", "Asia/Colombo" to "LKR", "Asia/Manila" to "PHP",
            "Asia/Jakarta" to "IDR", "Asia/Kuala_Lumpur" to "MYR", "Asia/Bangkok" to "THB",
            "Asia/Ho_Chi_Minh" to "VND", "Asia/Saigon" to "VND", "Asia/Singapore" to "SGD", "Asia/Hong_Kong" to "HKD",
            "Asia/Shanghai" to "CNY", "Asia/Tokyo" to "JPY", "Asia/Seoul" to "KRW",
            "Europe/London" to "GBP", "Europe/Zurich" to "CHF", "Europe/Stockholm" to "SEK", "Europe/Oslo" to "NOK",
            "Europe/Copenhagen" to "DKK", "Europe/Warsaw" to "PLN", "Europe/Istanbul" to "TRY",
            "Pacific/Auckland" to "NZD", "America/Mexico_City" to "MXN", "America/Sao_Paulo" to "BRL",
            "America/Bogota" to "COP", "America/Toronto" to "CAD", "America/Vancouver" to "CAD",
            "America/Edmonton" to "CAD", "America/Winnipeg" to "CAD", "America/Halifax" to "CAD",
            "America/St_Johns" to "CAD", "America/Regina" to "CAD",
        )

    private val NON_EURO =
        Regex(
            "^Europe/(London|Zurich|Oslo|Stockholm|Copenhagen|Warsaw|Prague|Budapest|Bucharest|Sofia|Istanbul|Moscow|" +
                "Kiev|Kyiv|Minsk|Belgrade|Sarajevo|Skopje|Tirane|Chisinau|Gibraltar|Guernsey|Jersey|Isle_of_Man)$",
        )

    /**
     * @param countries ISO 3166 country codes, most trusted first: the mobile network's country, then the
     *   SIM's, then the language region (often "US" on phones set to US English anywhere in the world,
     *   so it comes last and loses to the time zone).
     * @param timeZoneId such as "Africa/Nairobi".
     * @param available codes the rate table has; a guess outside it is ignored.
     */
    fun guess(
        countries: List<String?>,
        timeZoneId: String?,
        localeCountry: String?,
        available: Set<String>,
    ): String? {
        val candidates =
            countries.map { fromCountry(it) } +
                listOf(fromZone(timeZoneId), fromCountry(localeCountry), broadZone(timeZoneId))
        return candidates.firstOrNull { it != null && it in available }
    }

    /** The first pair: the website's "story" for this currency. */
    fun startingPair(home: String?): Pair<String, String> =
        when {
            home == null || home == "USD" -> "USD" to "EUR"
            home in RECEIVERS -> "USD" to home
            home == "EUR" -> "EUR" to "USD"
            else -> home to "EUR"
        }

    /** Four favorites that include the user's own currency, without repeating the pair. */
    fun startingFavorites(
        home: String?,
        pair: Pair<String, String>,
    ): List<String> =
        (listOfNotNull(home) + listOf("USD", "EUR", "GBP", "JPY", "CAD", "AED"))
            .distinct()
            .filter { it != pair.first }
            .take(FAVORITE_COUNT)

    fun fromCountry(country: String?): String? {
        val c = country?.trim()?.uppercase()?.takeIf { it.length == 2 } ?: return null
        return when (c) {
            in XOF_COUNTRIES -> "XOF"
            in XAF_COUNTRIES -> "XAF"
            else ->
                try {
                    java.util.Currency.getInstance(java.util.Locale.Builder().setRegion(c).build())?.currencyCode
                } catch (ignored: IllegalArgumentException) {
                    null // IllformedLocaleException is an IllegalArgumentException too.
                }
        }
    }

    private fun fromZone(zone: String?): String? = zone?.let { ZONES[it] }

    private fun broadZone(zone: String?): String? =
        when {
            zone == null -> null
            zone.startsWith("Europe/") && !NON_EURO.matches(zone) -> "EUR"
            zone.startsWith("Australia/") -> "AUD"
            zone.startsWith("America/") || zone == "Pacific/Honolulu" -> "USD"
            else -> null
        }

    private const val FAVORITE_COUNT = 4
}
