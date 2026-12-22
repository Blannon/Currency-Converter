package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.views.Ads
import com.blannonnetwork.monitorate.site.views.I18n
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val CLIENT = "ca-pub-0000000000000000"

private fun MockMvc.ok(path: String): String =
    get(path).andExpect { status { isOk() } }.andReturn().response.contentAsString

private fun adSpaces(html: String) = Regex("<aside class=\"ad\"").findAll(html).count()

/** The default: no ad, no ad script and no mention of website ads anywhere. */
@SpringBootTest(properties = ["site.adsense-client=", "site.adsense-mid-slot=", "site.adsense-end-slot="])
@AutoConfigureMockMvc
class AdsOffTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val blog: Blog) {
    @Test
    fun `no ads without ids`() {
        listOf("/", "/" + blog.posts().first().path, "/privacy.html").forEach {
            val html = mvc.ok(it)
            assertEquals(0, adSpaces(html), it)
            assertFalse(html.contains("adsbygoogle.js") || html.contains("google-adsense-account"), it)
        }
        assertFalse(mvc.ok("/privacy.html").contains("Google AdSense"))
    }

    @Test
    fun `wrong ids are refused`() {
        assertFailsWith<IllegalArgumentException> { SiteProperties(adsenseClient = "pub-123") }
        assertFailsWith<IllegalArgumentException> { SiteProperties(adsenseMidSlot = "12\"34") }
    }
}

/** While Google reviews the site: the ownership tag is there, but visitors see no ads and load no ad script. */
@SpringBootTest(properties = ["site.adsense-client=$CLIENT", "site.adsense-mid-slot=", "site.adsense-end-slot="])
@AutoConfigureMockMvc
class AdsInReviewTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val blog: Blog) {
    @Test
    fun `publisher id alone shows nothing`() {
        listOf("/", "/" + blog.posts().first().path).forEach {
            val html = mvc.ok(it)
            assertTrue(html.contains("""<meta name="google-adsense-account" content="$CLIENT">"""), it)
            assertEquals(0, adSpaces(html), it)
            assertFalse(html.contains("adsbygoogle.js"), it)
        }
    }
}

/** Approved: two ads on every blog post, none on any page with a tool. */
@SpringBootTest(properties = ["site.adsense-client=$CLIENT", "site.adsense-mid-slot=1111111111", "site.adsense-end-slot=2222222222"])
@AutoConfigureMockMvc
class AdsOnTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val blog: Blog) {
    @Test
    fun `every post has its ads between sections and at the end`() {
        (blog.posts() + I18n.translated.flatMap(blog::postsIn)).forEach { p ->
            val html = mvc.ok("/" + p.path)
            assertEquals(1, Regex("adsbygoogle\\.js\\?client=$CLIENT").findAll(html).count(), p.path)
            val split = Ads.splitAtMiddle(p.html)
            assertEquals(if (split == null) 1 else 2, adSpaces(html), p.path)
            split?.let { (first, second) ->
                assertEquals(p.html, first + second, p.path)
                assertTrue(second.startsWith("<h2>"), p.path)
                assertTrue(first.length > p.html.length / 5 && second.length > p.html.length / 5, "near the middle of ${p.path}")
            }
            // The end ad comes after the calculator, the share buttons and the Play button.
            assertTrue(html.indexOf("data-ad-slot=\"2222222222\"") > html.indexOf("class=\"post-cta\""), p.path)
            assertTrue(html.contains(">${I18n.t(p.lang, "ad.label")}</p>"), p.path)
        }
    }

    @Test
    fun `tools and other pages never load ads`() {
        listOf("/", "/usd-to-kes/", "/usd-to-kes/100/", "/import-cost-calculator/", "/import-duty/germany/", "/currencies/", "/blog/", "/news/", "/scams/", "/about/").forEach {
            val html = mvc.ok(it)
            assertEquals(0, adSpaces(html), it)
            assertFalse(html.contains("adsbygoogle.js"), it)
        }
        assertTrue(mvc.ok("/privacy.html").contains("Google AdSense"))
    }

    @Test
    fun `short posts and posts without sections get no middle ad`() {
        assertNull(Ads.splitAtMiddle("<p>Short.</p>\n<h2>One</h2>\n<p>Text.</p>"))
        assertNull(Ads.splitAtMiddle("<p>" + "word ".repeat(400) + "</p>"))
    }
}
