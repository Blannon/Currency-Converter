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
) {
    /** Link inside the site, such as `href("usd-to-kes/")`. */
    fun href(path: String = ""): String = "$basePath/${path.removePrefix("/")}"

    /** Full public URL, for canonical links, the sitemap and social cards. */
    fun url(path: String = ""): String = origin + href(path)
}
