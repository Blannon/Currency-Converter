package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Pairs
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Scenario
import com.blannonnetwork.monitorate.site.export.links
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureMockMvc
class SiteTest(@param:Autowired private val mvc: MockMvc) {

    private fun page(path: String): String =
        mvc.get(path).andExpect { status { isOk() } }.andReturn().response.contentAsString

    @Autowired
    private lateinit var blog: Blog

    private val pages get() = listOf("/", "/privacy.html", "/404.html", "/blog/") +
        Pairs.all.map { "/${it.path}" } + blog.posts().map { "/${it.path}" }

    @Test
    fun `every page has one h1, a title, a description and a canonical link`() {
        pages.forEach { path ->
            val html = page(path)
            assertEquals(1, Regex("<h1[ >]").findAll(html).count(), "h1 count on $path")
            assertTrue(Regex("<title>[^<]{10,70}</title>").containsMatchIn(html), "title on $path")
            assertTrue(Regex("""<meta name="description" content="[^"]{50,170}">""").containsMatchIn(html), "description on $path")
            assertTrue(Regex("""<link href="https://blannon\.github\.io/Currency-Converter/[^"]*" rel="canonical">""").containsMatchIn(html), "canonical on $path")
            assertTrue(html.startsWith("<!DOCTYPE html><html lang=\"en\">"), "doctype on $path")
        }
    }

    @Test
    fun `every form control has a label and every image is described`() {
        pages.forEach { path ->
            val html = page(path)
            Regex("<input[^>]*>").findAll(html).map { it.value }.filter { !it.contains("type=\"radio\"") }.forEach { input ->
                val labelled = input.contains("aria-label=") ||
                    Regex("""id="([^"]+)"""").find(input)?.groupValues?.get(1)?.let { id ->
                        html.substringBefore(input).lastIndexOf("<label") > html.substringBefore(input).lastIndexOf("</label>") ||
                            html.contains("for=\"$id\"")
                    } == true
                assertTrue(labelled, "unlabelled $input on $path")
            }
            assertTrue(Regex("<svg(?![^>]*aria-hidden)").findAll(html).none(), "svg without aria-hidden on $path")
        }
    }

    @Test
    fun `internal links all resolve`() {
        pages.forEach { path ->
            links(page(path), "/Currency-Converter").filter { !it.startsWith("assets/") && it != "favicon.svg" }.forEach { link ->
                mvc.get("/$link").andExpect { status { isOk() } }
            }
        }
    }

    @Test
    fun `sitemap lists the home page and every pair page`() {
        val xml = page("/sitemap.xml")
        assertTrue(xml.contains("<loc>https://blannon.github.io/Currency-Converter/</loc>"))
        Pairs.all.forEach { assertTrue(xml.contains(it.path), it.slug) }
    }

    @Test
    fun `blog has the starter posts, an RSS feed and lists them in the sitemap`() {
        val posts = blog.posts()
        assertTrue(posts.size >= 2)
        val feed = page("/blog/feed.xml")
        val xml = page("/sitemap.xml")
        posts.forEach {
            assertTrue(feed.contains(it.path), it.slug)
            assertTrue(xml.contains(it.path), it.slug)
        }
        assertTrue(page("/" + posts.first().path).contains("\"@type\":\"BlogPosting\""))
    }

    @Test
    fun `unknown pair returns 404`() {
        mvc.get("/abc-to-xyz/").andExpect { status { isNotFound() } }
    }

    @Test
    fun `routes rank best first and match the app's formula`() {
        val results = RouteBook.compare(500.0, "USD", "KES", Scenario.RECEIVE, Currencies.sample)
        assertEquals(results.sortedByDescending { it.received }, results)
        val wise = results.first { it.route.id == "wise_receive" }
        val rate = Currencies.sample.rate("USD", "KES")
        assertEquals(500 * rate * (1 - 0.006) - 0.15 * rate, wise.received, 1e-6)
    }

    @Test
    fun `og image is a png`() {
        val bytes = mvc.get("/og.png").andExpect { status { isOk() } }.andReturn().response.contentAsByteArray
        assertEquals(0x89.toByte(), bytes[0])
    }
}
