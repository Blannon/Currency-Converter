package com.blannonnetwork.monitorate.site.views

import com.blannonnetwork.monitorate.site.SiteProperties
import kotlinx.html.FlowContent
import kotlinx.html.HEAD
import kotlinx.html.aside
import kotlinx.html.ins
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.unsafe

/**
 * Calm Google ads: one in the middle of a blog post and one at its end, and nowhere else. Calculators, rate pages and
 * the home page never load the ad script. The ads sit in the page (no pop-ups, nothing that follows the reader), so
 * Auto ads must stay off in AdSense. Google's own consent message, published in AdSense under Privacy & messaging,
 * arrives with the same script.
 */
object Ads {
    /** Posts shorter than this get only the ad at the end. */
    private const val MIN_WORDS_FOR_MID = 300

    fun HEAD.adScript(site: SiteProperties) {
        // Blocked or offline: hide the ad spaces instead of leaving gaps.
        script(src = "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=${site.adsenseClient}") {
            async = true
            attributes["crossorigin"] = "anonymous"
            attributes["onerror"] = "document.documentElement.classList.add('no-ads')"
        }
    }

    /** Google allows only "Advertisements" or "Sponsored links" as a label above its ads. */
    fun FlowContent.adSpace(site: SiteProperties, slot: String, lang: String) {
        val label = I18n.t(lang, "ad.label")
        aside("ad") {
            attributes["aria-label"] = label
            p("ad-label") { +label }
            ins("adsbygoogle") {
                attributes["data-ad-client"] = site.adsenseClient
                attributes["data-ad-slot"] = slot
                // Wide or square shapes only, never a tall banner, and never wider than the text on phones.
                attributes["data-ad-format"] = "horizontal, rectangle"
                attributes["data-full-width-responsive"] = "false"
            }
            script { unsafe { +"(adsbygoogle=window.adsbygoogle||[]).push({});" } }
        }
    }

    /**
     * Splits a post's HTML at the section heading nearest its middle, so the ad falls between two sections and never
     * inside a paragraph, list or table. Null when the post is short or has no heading to split at.
     */
    fun splitAtMiddle(html: String): Pair<String, String>? {
        val words = html.replace(Regex("<[^>]*>"), " ").split(Regex("\\s+")).count { it.isNotBlank() }
        if (words < MIN_WORDS_FOR_MID) return null
        val at = Regex("^<h2>", RegexOption.MULTILINE).findAll(html).map { it.range.first }.filter { it > 0 }
            .minByOrNull { kotlin.math.abs(it - html.length / 2) } ?: return null
        return html.substring(0, at) to html.substring(at)
    }
}
