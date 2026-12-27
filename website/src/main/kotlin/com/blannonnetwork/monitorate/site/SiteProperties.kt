package com.blannonnetwork.monitorate.site

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("site")
data class SiteProperties(
    val origin: String = "https://blannon.github.io",
    val basePath: String = "/Currency-Converter",
    val playUrl: String = "https://play.google.com/store/apps/details?id=com.blannonnetwork.currencyconveter",
    /** Fetch today's rates while building. Off in tests; falls back to bundled sample rates on failure. */
    val fetchRates: Boolean = true,
    /** Folder holding blog/ posts and blog/images, relative to the working directory (website/). */
    val contentDir: String = "content",
    /** Google Analytics 4 measurement id (G-XXXXXXX). Empty: no analytics script at all. */
    val analyticsId: String = "",
    /** Microsoft Clarity project id (heatmaps and session recordings). Empty: no Clarity script. */
    val clarityId: String = "",
    /** Google Search Console "HTML tag" verification code (the content value only). */
    val googleVerification: String = "",
    /** Bing Webmaster Tools verification code (msvalidate.01). */
    val bingVerification: String = "",
    /** Public contact email shown on the about page. Google News asks publishers for clear contact details. */
    val contactEmail: String = "",
    /**
     * PayPal hosted Donate button id (the hosted_button_id value PayPal shows after you make a Donate button). It is
     * public: it only says which button to open. Never put a PayPal Client Secret or any other secret here.
     * Empty (and no merchant id): no support page at all.
     */
    val paypalDonateButtonId: String = "",
    /**
     * Alternative to a button id: the PayPal account's merchant id (Account info > Merchant ID; public, and keeps the
     * account email off the page). Used only when no button id is set.
     */
    val paypalMerchantId: String = "",
    /** true: the button opens PayPal's sandbox and the page is a hidden, noindex test page. false: real payments. */
    val paypalSandbox: Boolean = true,
    /**
     * Google AdSense publisher id (ca-pub-0000000000000000; public). On its own it only adds the tag Google checks to
     * see who owns the site. No ad and no ad script appears until both ad unit ids below are set too.
     */
    val adsenseClient: String = "",
    /** AdSense ad unit id (data-ad-slot, digits) for the ad in the middle of a blog post. */
    val adsenseMidSlot: String = "",
    /** AdSense ad unit id (data-ad-slot, digits) for the ad at the end of a blog post. */
    val adsenseEndSlot: String = "",
    /**
     * true: amount pages (/usd-to-kes/100/) that are not on the keep list get a noindex tag and leave
     * the sitemap; see AmountPages. false: search engines may list every amount page.
     */
    val hideQuietAmountPages: Boolean = true,
) {
    init {
        require(adsenseClient.isEmpty() || Regex("ca-pub-[0-9]{16}").matches(adsenseClient)) {
            "site.adsense-client must look like ca-pub-0000000000000000"
        }
        require(listOf(adsenseMidSlot, adsenseEndSlot).all { slot -> slot.all { it in '0'..'9' } }) {
            "site.adsense-mid-slot and site.adsense-end-slot must be the ad unit's data-ad-slot number"
        }
        require(paypalDonateButtonId.all { it.isLetterOrDigit() && it.code < 128 }) {
            "site.paypal-donate-button-id must be the hosted_button_id from PayPal (letters and digits only)"
        }
        require(paypalMerchantId.all { it.isLetterOrDigit() && it.code < 128 }) {
            "site.paypal-merchant-id must be the PayPal merchant id (letters and digits only, not an email)"
        }
    }

    /** The support page exists (in test or live mode). */
    val donationsOn: Boolean get() = paypalDonateButtonId.isNotBlank() || paypalMerchantId.isNotBlank()

    /** Real payments: the support page is linked from the footer, indexed and listed in the sitemap. */
    val donationsLive: Boolean get() = donationsOn && !paypalSandbox

    /** Ads show on blog posts. Needs the publisher id and both ad units, so nothing shows before AdSense approves the site. */
    val adsOn: Boolean get() = adsenseClient.isNotEmpty() && adsenseMidSlot.isNotEmpty() && adsenseEndSlot.isNotEmpty()

    /** PayPal's own hosted donate page. The form posts there, so payment details never touch this site. */
    val paypalDonateAction: String
        get() = if (paypalSandbox) "https://www.sandbox.paypal.com/donate" else "https://www.paypal.com/donate"

    /** Link inside the site, such as `href("usd-to-kes/")`. */
    fun href(path: String = ""): String = "$basePath/${path.removePrefix("/")}"

    /** Full public URL, for canonical links, the sitemap and social cards. */
    fun url(path: String = ""): String = origin + href(path)
}
