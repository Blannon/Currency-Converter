package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Markets
import com.blannonnetwork.monitorate.site.content.PartnerLink
import com.blannonnetwork.monitorate.site.content.Route
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Rates
import com.blannonnetwork.monitorate.site.content.Seasons
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.add
import kotlinx.html.BODY
import kotlinx.html.HTMLTag
import kotlinx.html.HEAD
import kotlinx.html.id
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.ButtonType
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.html
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.nav
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.stream.createHTML
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe

data class PageMeta(
    val path: String,
    val title: String,
    val description: String,
    val jsonLd: List<String> = emptyList(),
    val indexable: Boolean = true,
    val image: String? = null,
    val imageAlt: String? = null,
    val type: String = "website",
    /** Page language, and its versions in other languages (language code to absolute URL) for hreflang. */
    val lang: String = I18n.DEFAULT,
    val alternates: Map<String, String> = emptyMap(),
    /** The page has ad spaces, so load the ad script. Blog posts only. */
    val ads: Boolean = false,
)

/** The page shell: head, metadata, navigation and footer. All CSS is inlined; one small deferred script. */
class Layout(private val site: SiteProperties, private val css: String) {

    /** [data]: extra JSON for site.js, by script element id, such as the import-cost tables on importer pages. */
    fun page(
        meta: PageMeta,
        rates: Rates,
        links: Map<String, PartnerLink> = emptyMap(),
        data: Map<String, String> = emptyMap(),
        content: BODY.() -> Unit,
    ): String = "<!DOCTYPE html>" +
        createHTML(prettyPrint = false).html {
            lang = meta.lang
            attributes["dir"] = I18n.dir(meta.lang)
            head { headTags(meta) }
            body {
                a(href = "#main", classes = "skip") { +I18n.t(meta.lang, "skip") }
                siteHeader(meta.lang)
                // Festive greeting, filled and shown by site.js only while a holiday look is on.
                p("season-bar") {
                    attributes["data-season-bar"] = ""
                    attributes["hidden"] = ""
                }
                content()
                siteFooter(meta.lang, rateLine(rates, meta.lang))
                script(type = "application/json") {
                    id = "mr-data"
                    unsafe { +clientData(rates, links, meta.lang) }
                }
                data.forEach { (key, json) ->
                    script(type = "application/json") {
                        id = key
                        unsafe { +json.replace("</", "<\\/") }
                    }
                }
                script(src = site.href("assets/site.js")) { defer = true }
            }
        }

    private fun HEAD.headTags(meta: PageMeta) {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1, viewport-fit=cover")
        title(meta.title)
        meta(name = "description", content = meta.description)
        // Large image previews are what Google Discover needs to show a post with a big photo card.
        meta(name = "robots", content = if (meta.indexable) "max-image-preview:large" else "noindex")
        link(rel = "canonical", href = site.url(meta.path))
        if (meta.alternates.size > 1) {
            meta.alternates.forEach { (lang, url) -> link(rel = "alternate", href = url) { attributes["hreflang"] = lang } }
            meta.alternates[I18n.DEFAULT]?.let { link(rel = "alternate", href = it) { attributes["hreflang"] = "x-default" } }
        }
        meta(name = "theme-color", content = "#FF6D00")
        meta(name = "color-scheme", content = "light dark")
        link(rel = "icon", href = site.href("favicon.svg"), type = "image/svg+xml")
        link(rel = "apple-touch-icon", href = site.href("icon-192.png"))
        link(rel = "manifest", href = site.href("site.webmanifest"))
        link(rel = "alternate", href = site.href("blog/feed.xml"), type = "application/rss+xml") { attributes["title"] = "MonitoRate blog" }
        link(rel = "alternate", href = site.href("news/feed.xml"), type = "application/rss+xml") { attributes["title"] = "MonitoRate money news" }
        link(rel = "preload", href = site.href("assets/fonts/space-grotesk.woff2")) {
            attributes["as"] = "font"
            attributes["type"] = "font/woff2"
            attributes["crossorigin"] = ""
        }
        meta { attributes["property"] = "og:type"; content = meta.type }
        meta { attributes["property"] = "og:site_name"; content = "MonitoRate" }
        meta { attributes["property"] = "og:title"; content = meta.title }
        meta { attributes["property"] = "og:description"; content = meta.description }
        meta { attributes["property"] = "og:url"; content = site.url(meta.path) }
        meta { attributes["property"] = "og:image"; content = meta.image ?: site.url("og.png") }
        meta { attributes["property"] = "og:image:width"; content = "1200" }
        meta { attributes["property"] = "og:image:height"; content = "630" }
        meta { attributes["property"] = "og:image:alt"; content = meta.imageAlt ?: "MonitoRate: know what you really get" }
        meta(name = "twitter:card", content = "summary_large_image")
        style { unsafe { +(fontFaces() + css) } }
        // Festive look by the visitor's own date and region; ends by itself when the holiday does.
        script { unsafe { +Seasons.headScript() } }
        meta.jsonLd.forEach { ld -> script(type = "application/ld+json") { unsafe { +ld } } }
        if (site.googleVerification.isNotBlank()) meta(name = "google-site-verification", content = site.googleVerification)
        if (site.bingVerification.isNotBlank()) meta(name = "msvalidate.01", content = site.bingVerification)
        if (site.adsenseClient.isNotEmpty()) meta(name = "google-adsense-account", content = site.adsenseClient)
        if (site.adsOn && meta.ads) with(Ads) { adScript(site) }
        if (site.analyticsId.isNotBlank()) analytics(site.analyticsId)
        if (site.clarityId.isNotBlank()) clarity(site.clarityId)
    }

    /**
     * Microsoft Clarity. Visitors in a European time zone get Clarity's no-consent mode (no cookies, no
     * cross-page sessions), matching the Google Analytics setup. Ad storage is always denied.
     */
    private fun HEAD.clarity(id: String) {
        require(Regex("[a-z0-9]{6,16}").matches(id)) { "site.clarity-id looks wrong" }
        script {
            unsafe {
                +("(function(c,l,a,r,i,t,y){c[a]=c[a]||function(){(c[a].q=c[a].q||[]).push(arguments)};" +
                    "t=l.createElement(r);t.async=1;t.src=\"https://www.clarity.ms/tag/\"+i;" +
                    "y=l.getElementsByTagName(r)[0];y.parentNode.insertBefore(t,y);})(window,document,\"clarity\",\"script\",\"$id\");" +
                    "var eu=false;try{eu=/^(Europe|Atlantic\\/(Reykjavik|Canary|Madeira|Azores|Faroe))/.test(Intl.DateTimeFormat().resolvedOptions().timeZone||\"\")}catch(e){}" +
                    "clarity('consentv2',{ad_Storage:'denied',analytics_Storage:eu?'denied':'granted'});")
            }
        }
    }

    /**
     * Google Analytics 4 with Consent Mode: in the EEA, UK and Switzerland no analytics cookies are set (Google
     * receives cookieless pings only); elsewhere analytics cookies are allowed. Analytics' advertising signals are always off.
     */
    private fun HEAD.analytics(id: String) {
        require(Regex("G-[A-Z0-9]{4,20}").matches(id)) { "site.analytics-id must look like G-XXXXXXX" }
        script(src = "https://www.googletagmanager.com/gtag/js?id=$id") { async = true }
        script {
            unsafe {
                +("window.dataLayer=window.dataLayer||[];function gtag(){dataLayer.push(arguments)}" +
                    "var no={ad_storage:'denied',ad_user_data:'denied',ad_personalization:'denied'};" +
                    "gtag('consent','default',Object.assign({analytics_storage:'denied',region:$CONSENT_REGIONS},no));" +
                    "gtag('consent','default',Object.assign({analytics_storage:'granted'},no));" +
                    "gtag('js',new Date());gtag('config','$id',{allow_google_signals:false});")
            }
        }
    }

    private fun fontFaces() =
        "@font-face{font-family:'Space Grotesk';src:url(${site.href("assets/fonts/space-grotesk.woff2")}) format('woff2');" +
            "font-weight:300 700;font-display:swap}" +
            "@font-face{font-family:Inter;src:url(${site.href("assets/fonts/inter.woff2")}) format('woff2');" +
            "font-weight:100 900;font-display:swap}"

    private fun BODY.siteHeader(lang: String) {
        fun t(key: String) = I18n.t(lang, key)
        header("nav") {
            div("wrap nav-in") {
                a(href = site.href(), classes = "brand") {
                    attributes["aria-label"] = t("home")
                    unsafe { +Icons.mark }
                    span { +"MonitoRate" }
                }
                nav {
                    id = "site-menu"
                    attributes["aria-label"] = t("nav.main")
                    ul {
                        li { a(href = site.href("#true-cost")) { +t("nav.truecost") } }
                        li { a(href = site.href("#pro")) { +t("nav.pro") } }
                        li { a(href = site.href("import-cost-calculator/")) { +t("nav.import") } }
                        li { a(href = site.href(I18n.prefix(lang) + "blog/")) { +t("nav.blog") } }
                        li { a(href = site.href("news/")) { +t("nav.news") } }
                        li { a(href = site.href("scams/")) { +t("nav.scams") } }
                    }
                }
                a(href = site.playUrl, classes = "btn btn-ink btn-sm") {
                    unsafe { +Icons.play }
                    span { +t("app.get") }
                }
                // Phones: the links above fold into this menu. Hidden until site.js can open it.
                button(classes = "menu-btn") {
                    type = ButtonType.button
                    attributes["hidden"] = ""
                    attributes["aria-expanded"] = "false"
                    attributes["aria-controls"] = "site-menu"
                    attributes["aria-label"] = t("nav.menu")
                    unsafe { +Icons.menu }
                }
            }
        }
    }

    private fun BODY.siteFooter(lang: String, rateSource: String) {
        fun t(key: String) = I18n.t(lang, key)
        footer("foot") {
            div("wrap foot-in") {
                div {
                    a(href = site.href(), classes = "brand") {
                        attributes["aria-label"] = t("home")
                        unsafe { +Icons.mark }
                        span { +"MonitoRate" }
                    }
                    p("muted") { +t("foot.tagline") }
                }
                nav {
                    attributes["aria-label"] = t("foot.nav")
                    ul {
                        li { a(href = site.playUrl) { +"Google Play" } }
                        li { a(href = site.href("import-cost-calculator/")) { +t("nav.import") } }
                        li { a(href = site.href(I18n.prefix(lang) + "blog/")) { +t("nav.blog") } }
                        li { a(href = site.href("news/")) { +t("nav.news") } }
                        li { a(href = site.href("scams/")) { +t("nav.scams") } }
                        li { a(href = site.href("about/")) { +t("foot.about") } }
                        if (site.donationsLive) li { a(href = site.href("support/")) { +t("foot.support") } }
                        li { a(href = site.href("disclaimer/")) { +t("foot.disclaimer") } }
                        li { a(href = site.href("privacy.html")) { +t("foot.privacy") } }
                    }
                }
                // Filled by site.js with rate pages in the visitor's currency. Hidden until then; nothing is removed.
                p("small for-you") {
                    attributes["data-for-you"] = ""
                    attributes["hidden"] = ""
                }
                p("muted small") {
                    +rateSource
                    +" "
                    a(href = "https://www.exchangerate-api.com") { +t("foot.rates") }
                    +(". " + t("foot.fees") + " " +
                        if (site.analyticsId.isBlank() && site.clarityId.isBlank()) t("foot.nocookies") else t("foot.analytics"))
                }
            }
        }
    }

    companion object {
        private const val CONSENT_REGIONS = "['AT','BE','BG','HR','CY','CZ','DK','EE','FI','FR','DE','GR','HU','IS','IE','IT'," +
            "'LV','LI','LT','LU','MT','NL','NO','PL','PT','RO','SK','SI','ES','SE','GB','CH']"

        fun rateLine(r: Rates, lang: String = I18n.DEFAULT) =
            if (r.live) I18n.t(lang, "foot.live").format(r.date) else I18n.t(lang, "foot.sample")

        /** Rates, currencies and routes for site.js, so the browser runs the same numbers as the page. */
        fun clientData(r: Rates, links: Map<String, PartnerLink>, lang: String = I18n.DEFAULT): String = buildJsonObject {
            put("lang", lang)
            // The day these rates are from, so a saved shipment is only compared with a later day. Empty for sample rates.
            put("date", if (r.live) r.date else "")
            putJsonObject("t") { I18n.script(lang).forEach { (k, v) -> put(k, v) } }
            putJsonObject("rates") { r.perUsd.forEach { (k, v) -> put(k, v) } }
            putJsonObject("decimals") { Currencies.all.forEach { put(it.code, it.decimals) } }
            putJsonArray("pairs") { Markets.all.forEach { add(it.slug) } }
            put("routes", RouteBook.json.encodeToJsonElement(ListSerializer(Route.serializer()), RouteBook.catalog.routes))
            putJsonObject("links") {
                links.forEach { (id, l) ->
                    putJsonObject(id) {
                        put("name", l.name)
                        put("url", l.url)
                        put("referral", l.referral)
                    }
                }
            }
        }.toString().replace("</", "<\\/")

        /** Reads a classpath text file, stripping CSS comments and extra whitespace. */
        fun minifiedCss(path: String): String {
            val raw = requireNotNull(Layout::class.java.getResource(path)) { "$path missing" }.readText()
            return raw.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s*([{}:;,>])\\s*"), "$1")
                .replace(";}", "}")
                .trim()
        }
    }
}

internal fun HTMLTag.raw(html: String) = unsafe { +html }
