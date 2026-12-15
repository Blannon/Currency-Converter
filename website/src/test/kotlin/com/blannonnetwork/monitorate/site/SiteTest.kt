package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.blog.Authors
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Section
import com.blannonnetwork.monitorate.site.content.Safety
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Pairs
import com.blannonnetwork.monitorate.site.content.RouteBook
import com.blannonnetwork.monitorate.site.content.Scenario
import com.blannonnetwork.monitorate.site.export.links
import com.blannonnetwork.monitorate.site.views.I18n
import com.blannonnetwork.monitorate.site.views.Layout
import com.blannonnetwork.monitorate.site.views.PageMeta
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

    @Autowired
    private lateinit var authors: Authors

    private val pages get() = listOf("/", "/privacy.html", "/404.html", "/blog/", "/news/", "/scams/", "/about/", "/disclaimer/") +
        authors.all().map { "/${it.path}" } +
        "/currencies/" + Pairs.all.map { "/${it.path}" } + blog.posts().map { "/${it.path}" } +
        I18n.translated.flatMap { lang -> listOf("/$lang/blog/") + blog.postsIn(lang).map { "/${it.path}" } } +
        listOf("/usd-to-kes/100/", "/usd-to-kes/10000/", "/aed-to-inr/", "/aed-to-inr/1000/", "/eur-to-jpy/", "/idr-to-usd/1000000/", "/kwd-to-inr/50/")

    @Test
    fun `every page has one h1, a title, a description and a canonical link`() {
        pages.forEach { path ->
            val html = page(path)
            assertEquals(1, Regex("<h1[ >]").findAll(html).count(), "h1 count on $path")
            assertTrue(Regex("<title>[^<]{10,70}</title>").containsMatchIn(html), "title on $path")
            assertTrue(Regex("""<meta name="description" content="[^"]{50,170}">""").containsMatchIn(html), "description on $path")
            assertTrue(Regex("""<link href="https://blannon\.github\.io/Currency-Converter/[^"]*" rel="canonical">""").containsMatchIn(html), "canonical on $path")
            val lang = I18n.translated.firstOrNull { path.startsWith("/$it/") } ?: "en"
            assertTrue(html.startsWith("<!DOCTYPE html><html lang=\"$lang\" dir=\"${I18n.dir(lang)}\">"), "doctype on $path")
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
        assertTrue(xml.contains("<loc>https://blannon.github.io/Currency-Converter/usd-to-kes/100/</loc>"))
        assertTrue(Regex("<loc>").findAll(xml).count() > 1000, "amount pages in sitemap")
    }

    @Test
    fun `amount page answers the search in the title, the h1 and structured data`() {
        val html = page("/usd-to-kes/100/")
        assertTrue(html.contains("<title>100 USD to KES: 100 US dollars in Kenyan shillings</title>"), "title")
        assertTrue(html.contains("<h1>100 USD to KES</h1>"))
        val expected = Currencies.format(100 * Currencies.sample.rate("USD", "KES"), "KES")
        assertTrue(html.contains("$expected Kenyan shillings"), "answer")
        assertTrue(html.contains("\"@type\":\"FAQPage\""))
        assertTrue(html.contains("\"@type\":\"BreadcrumbList\""))
        assertTrue(!html.contains("googletagmanager"), "no analytics without an id")
    }

    @Test
    fun `amounts that are not listed return 404`() {
        mvc.get("/usd-to-kes/123/").andExpect { status { isNotFound() } }
    }

    @Test
    fun `analytics and verification tags appear only when configured`() {
        val site = SiteProperties(analyticsId = "G-TEST1234", googleVerification = "abc123", clarityId = "zpscy2qggk")
        val html = Layout(site, "").page(PageMeta("", "Title of the page", "Description"), Currencies.sample) {}
        assertTrue(html.contains("googletagmanager.com/gtag/js?id=G-TEST1234"))
        assertTrue(html.contains("""<meta name="google-site-verification" content="abc123">"""))
        assertTrue(html.contains("analytics_storage:'denied',region:"))
        assertTrue(html.contains("clarity.ms/tag/") && html.contains("\"zpscy2qggk\"") && html.contains("consentv2"))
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
        assertTrue(page("/" + blog.postsIn(Section.GUIDES).first().path).contains("\"@type\":\"BlogPosting\""))
    }

    @Test
    fun `structured data names the site and every indexable page except home has breadcrumbs`() {
        val home = page("/")
        assertTrue(home.contains("\"@type\":\"WebSite\",\"name\":\"MonitoRate\""), "WebSite site name on home")
        (pages - "/" - "/404.html").forEach { path ->
            assertTrue(page(path).contains("\"@type\":\"BreadcrumbList\""), "breadcrumbs on $path")
        }
    }

    @Test
    fun `every blog post has a described cover image that is part of the site`() {
        blog.posts().forEach { p ->
            assertTrue(p.cover != null && p.coverAlt.length >= 15, "cover and alt text for ${p.slug}")
            val html = page("/" + p.path)
            assertTrue(html.contains("<figure class=\"post-figure\">"), "cover on ${p.slug}")
            mvc.get(p.cover.removePrefix("/Currency-Converter")).andExpect { status { isOk() } }
        }
    }

    @Test
    fun `blog posts have share links tagged for analytics`() {
        val p = blog.posts().first()
        val html = page("/" + p.path)
        listOf("wa.me/?text=", "facebook.com/sharer", "x.com/intent/post", "linkedin.com/sharing", "t.me/share").forEach {
            assertTrue(html.contains(it), "$it on ${p.slug}")
        }
        assertTrue(html.contains("utm_source%3Dwhatsapp%26utm_medium%3Dsocial%26utm_campaign%3Dshare"), "UTM tags on share links")
        assertTrue(html.contains("data-related=\"true\""), "related posts are marked for click tracking")
    }

    @Test
    fun `sitemap has accurate lastmod and no priority`() {
        val xml = page("/sitemap.xml")
        assertTrue(!xml.contains("<priority>"), "priority is ignored by Google")
        assertTrue(Regex("<loc>[^<]*privacy\\.html</loc></url>").containsMatchIn(xml), "privacy has no lastmod")
        blog.posts().forEach { p ->
            assertTrue(xml.contains("${p.path}</loc><lastmod>${p.modified}</lastmod>"), "lastmod for ${p.slug}")
        }
    }

    @Test
    fun `llms txt lists every blog post and blog posts report reading`() {
        val txt = page("/llms.txt")
        blog.posts().forEach { assertTrue(txt.contains(it.path), it.slug) }
        assertTrue(page("/" + blog.posts().first().path).contains("data-post=\""))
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

    @Test
    fun `every language has posts, and every translation links all its versions both ways`() {
        I18n.translated.forEach { lang ->
            val posts = blog.postsIn(lang)
            assertTrue(posts.isNotEmpty(), "no posts in $lang")
            posts.forEach { post ->
                val english = blog.post(post.key)
                assertTrue(english != null, "${post.slug}: translation_of '${post.key}' is not an English post")
                val versions = blog.versionsOf(post)
                versions.values.forEach { v ->
                    val html = page("/${v.path}")
                    versions.forEach { (l, other) ->
                        val url = "https://blannon.github.io/Currency-Converter/${other.path}"
                        assertTrue(html.contains("""<link href="$url" rel="alternate" hreflang="$l">"""), "/${v.path} misses hreflang $l")
                    }
                    assertTrue(html.contains("hreflang=\"x-default\""), "/${v.path} misses x-default")
                }
            }
        }
    }

    @Test
    fun `arabic pages read right to left and translated pages use their own words`() {
        val ar = page("/ar/blog/")
        assertTrue(ar.startsWith("<!DOCTYPE html><html lang=\"ar\" dir=\"rtl\">"))
        assertTrue(ar.contains(I18n.t("ar", "blog.pill")))
        val es = blog.postsIn("es").first()
        val html = page("/${es.path}")
        assertTrue(html.contains(I18n.t("es", "share.label")))
        assertTrue(html.contains("\"inLanguage\":\"es\""))
        assertTrue(!html.contains("Found this useful?"), "English share text on a Spanish page")
        assertTrue(page("/sitemap.xml").contains("https://blannon.github.io/Currency-Converter/${es.path}"))
    }

    @Test
    fun `news posts are NewsArticles with a linked author, a large image and a disclaimer`() {
        val news = blog.postsIn(Section.NEWS)
        assertTrue(news.isNotEmpty(), "no news posts")
        news.forEach { p ->
            val html = page("/" + p.path)
            assertTrue(html.contains("\"@type\":\"NewsArticle\""), "NewsArticle on ${p.slug}")
            assertTrue(html.contains("\"datePublished\":\"${p.published}\""), "datePublished on ${p.slug}")
            assertTrue(Regex("\"author\":\\[\\{\"@type\":\"(Person|Organization)\",\"name\":\"[^\"]+\",\"url\":\"https://").containsMatchIn(html), "author url on ${p.slug}")
            assertTrue(html.contains("\"width\":1200"), "1200 px image on ${p.slug}")
            assertTrue(html.contains("<meta name=\"robots\" content=\"max-image-preview:large\">"), "large previews on ${p.slug}")
            assertTrue(html.contains(I18n.t("en", "note.news")), "disclaimer on ${p.slug}")
            assertTrue(html.contains("rel=\"author\""), "byline link on ${p.slug}")
            assertTrue(page("/news/feed.xml").contains(p.path), "news feed lists ${p.slug}")
        }
        assertTrue(page("/news/").contains(news.first().title.replace("&", "&amp;")), "hub lists the latest story")
        assertTrue(page("/robots.txt").contains("news-sitemap.xml"))
        assertTrue(page("/news-sitemap.xml").contains("xmlns:news=\"http://www.google.com/schemas/sitemap-news/0.9\""))
    }

    @Test
    fun `scam page links every guide, lists each country and scam posts point to it`() {
        val html = page("/scams/")
        Safety.countries.forEach { assertTrue(html.contains("data-country=\"${it.code}\""), "country ${it.code}") }
        assertTrue(html.contains("id=\"report\""))
        Safety.types.mapNotNull { it.post }.forEach { slug ->
            assertTrue(blog.post(slug) != null, "scam type links to missing post $slug")
            assertTrue(html.contains("/blog/$slug/"), "scam page links $slug")
        }
        blog.postsIn(Section.SCAMS).forEach { p ->
            val post = page("/" + p.path)
            assertTrue(post.contains("scams/#report"), "report link on ${p.slug}")
            assertTrue(post.contains("\"@type\":\"BlogPosting\""), "scam guides stay BlogPosting")
        }
    }

    @Test
    fun `about page carries the publisher policies and every author has a profile`() {
        val about = page("/about/")
        listOf("id=\"standards\"", "id=\"corrections\"", "id=\"contact\"", "\"publishingPrinciples\"", "\"correctionsPolicy\"").forEach {
            assertTrue(about.contains(it), "$it on about")
        }
        authors.all().forEach { a ->
            val html = page("/${a.path}")
            assertTrue(html.contains("\"@type\":\"ProfilePage\""), "ProfilePage for ${a.id}")
        }
        mvc.get("/authors/nobody/").andExpect { status { isNotFound() } }
    }
}
