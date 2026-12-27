package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.blog.Authors
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Section
import com.blannonnetwork.monitorate.site.blog.Topic
import com.blannonnetwork.monitorate.site.content.Safety
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.ImportCosts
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
        Topic.entries.map { "/${it.path}" } +
        authors.all().map { "/${it.path}" } +
        "/currencies/" + Pairs.all.map { "/${it.path}" } + blog.posts().map { "/${it.path}" } +
        I18n.translated.flatMap { lang -> listOf("/$lang/blog/") + blog.postsIn(lang).map { "/${it.path}" } } +
        listOf("/usd-to-kes/100/", "/usd-to-kes/10000/", "/aed-to-inr/", "/aed-to-inr/1000/", "/eur-to-jpy/", "/idr-to-usd/1000000/", "/kwd-to-inr/50/") +
        listOf("/import-cost-calculator/", "/import-duty/kenya/", "/import-duty/united-states/", "/import-duty/germany/", "/import-duty/hong-kong/", "/import-duty/gcc/", "/import-duty/oman/", "/import-duty/bahrain/", "/import-duty/uae/", "/import-duty/saudi-arabia/", "/import-duty/india/")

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
    fun `calculators have a shareable result card with translated text`() {
        listOf("/", "/usd-to-kes/").forEach { assertTrue(page(it).contains("data-rcard"), "result card on $it") }
        assertTrue(page("/").contains("\"rcard.text\":"), "share text reaches the script")
        val es = I18n.script("es")
        listOf("rcard.head", "rcard.more", "rcard.text").forEach { key ->
            listOf("{route}").forEach { assertTrue(I18n.script("en").getValue(key).contains(it) || key == "rcard.more", "$key placeholder") }
            assertTrue(es.getValue(key) != I18n.script("en").getValue(key), "$key is translated")
        }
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
    fun `route names fit where the money lands`() {
        val kes = RouteBook.compare(500.0, "USD", "KES", Scenario.RECEIVE, Currencies.sample).map { it.name }
        val inr = RouteBook.compare(500.0, "GBP", "INR", Scenario.RECEIVE, Currencies.sample).map { it.name }
        assertTrue(kes.any { "M-Pesa" in it })
        assertTrue(inr.none { "M-Pesa" in it || "PesaLink" in it }, inr.toString())
    }

    @Test
    fun `same currency on both sides has nothing to compare`() {
        assertTrue(RouteBook.compare(1000.0, "GBP", "GBP", Scenario.RECEIVE, Currencies.sample).isEmpty())
    }

    @Test
    fun `a fee bigger than the amount is flagged, not shown as a 100 percent loss`() {
        val wire = RouteBook.compare(10.0, "USD", "KES", Scenario.RECEIVE, Currencies.sample)
            .first { it.route.id == "bank_wire_receive" }
        assertTrue(wire.feeOverAmount)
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

    // ---------- Import cost calculator ----------

    private val r = Currencies.sample

    @Test
    fun `import data is complete and every reference resolves`() {
        val book = ImportCosts.book
        val ids = book.categories.map { it.id }.toSet()
        book.countries.forEach { c ->
            assertTrue(Currencies.contains(c.currency), "${c.code} currency ${c.currency}")
            assertEquals(ids, c.duty.keys, "${c.code} duty categories")
            assertTrue(c.authority.url.startsWith("https://"), "${c.code} official source")
            assertTrue(c.valuation == "CIF" || c.valuation == "FOB", "${c.code} valuation")
            (c.preferences.flatMap { it.origins } + c.surcharges.flatMap { it.origins }).forEach { o ->
                if (o.startsWith("@")) assertTrue(o.drop(1) in book.groups, "${c.code} group $o")
                else assertTrue(o == "*" || Regex("[A-Z]{2}").matches(o), "${c.code} origin $o")
            }
        }
        book.origins.forEach { assertTrue(Currencies.contains(it.currency), "origin ${it.code} currency") }
        assertEquals(book.countries.size, book.countries.map { it.slug }.toSet().size, "unique slugs")
    }

    @Test
    fun `kenya landed cost adds duty, IDF, RDL and VAT on the duty-paid value`() {
        val ke = ImportCosts.country("KE")
        val c = ImportCosts.landed(ke, "CN", "general", 1000.0, 200.0, 0.0, "USD", r)
        val v = 1200 * r.rate("USD", "KES")
        val duty = v * 0.25
        val expected = v + duty + v * 0.025 + v * 0.02 + (v + duty) * 0.16
        assertEquals(expected, c.total, 1e-6)
        assertEquals((v + duty) * 0.16, c.recoverable, 1e-6)
        // Goods made in the EAC enter duty-free without ticking anything.
        assertEquals(0.0, ImportCosts.landed(ke, "UG", "general", 1000.0, 0.0, 0.0, "USD", r).lines.first { it.kind == "duty" }.amount)
    }

    @Test
    fun `us duty is on the goods only, with the minimum processing fee and china tariffs`() {
        val us = ImportCosts.country("US")
        val c = ImportCosts.landed(us, "CN", "general", 1000.0, 500.0, 0.0, "USD", r)
        val expected = 1500 + 1000 * 0.034 + 1000 * 0.375 + 33.58 + 1000 * 0.00125
        assertEquals(expected, c.total, 1e-6)
        assertEquals(0.0, c.recoverable)
        // USMCA goods skip duty and the extra tariff once claimed; a US FTA keeps the tariff.
        val mx = ImportCosts.landed(us, "MX", "general", 1000.0, 0.0, 0.0, "USD", r, claimPreference = true)
        assertTrue(mx.lines.none { it.kind == "duty" && it.amount > 0 })
        val kr = ImportCosts.landed(us, "KR", "general", 1000.0, 0.0, 0.0, "USD", r, claimPreference = true)
        assertTrue(kr.surcharge != null)
    }

    @Test
    fun `no customs inside the eu, and overrides replace the typical rates`() {
        val de = ImportCosts.country("DE")
        val inside = ImportCosts.landed(de, "FR", "clothing", 1000.0, 0.0, 0.0, "EUR", r)
        assertTrue(inside.lines.none { it.kind == "duty" })
        assertEquals(1000 * 1.19, inside.total, 1e-6)
        val own = ImportCosts.landed(de, "CN", "clothing", 1000.0, 0.0, 0.0, "EUR", r, dutyOverride = 5.0, vatOverride = 7.0)
        assertEquals(1000 + 50 + 1050 * 0.07, own.total, 1e-6)
        // South Africa adds 10% to the value before VAT.
        val za = ImportCosts.landed(ImportCosts.country("ZA"), "CN", "general", 1000.0, 0.0, 0.0, "ZAR", r)
        assertEquals(1000 + 150 + (1100 + 150) * 0.15, za.total, 1e-6)
    }

    @Test
    fun `gulf countries share the 5 percent tariff, with their own vat and fees`() {
        ImportCosts.book.groups.getValue("GCC").forEach { code ->
            val c = ImportCosts.country(code)
            assertEquals(5.0, c.duty["general"], "$code general duty")
            assertEquals(0.0, c.duty["electronics_it"], "$code phones and laptops")
        }
        // Oman: 5% duty, then 5% VAT on the value plus duty. Bahrain: 5% and 10%.
        assertEquals(1000 * 1.05 * 1.05, ImportCosts.landed(ImportCosts.country("OM"), "CN", "general", 1000.0, 0.0, 0.0, "OMR", r).total, 1e-6)
        assertEquals(1000 * 1.05 * 1.10, ImportCosts.landed(ImportCosts.country("BH"), "CN", "general", 1000.0, 0.0, 0.0, "BHD", r).total, 1e-6)
        // The Saudi customs service fee is 0.15%, never under SAR 15 or over SAR 500.
        val sa = ImportCosts.country("SA")
        fun fee(goods: Double) = ImportCosts.landed(sa, "CN", "general", goods, 0.0, 0.0, "SAR", r).lines.first { it.kind == "fee" }.amount
        assertEquals(15.0, fee(1000.0), 1e-9)
        assertEquals(150.0, fee(100_000.0), 1e-9)
        assertEquals(500.0, fee(1_000_000.0), 1e-9)
        val html = page("/import-duty/gcc/")
        // The 0% on phones was only read in the Saudi tariff, so the other pages have to call it an estimate.
        assertTrue(html.contains("it is our estimate"))
        listOf("uae", "qatar", "kuwait", "oman", "bahrain").forEach { assertTrue(page("/import-duty/$it/").contains("is our estimate"), it) }
        // The intro states the VAT rates in words, so it has to move with the data.
        val vat = ImportCosts.book.groups.getValue("GCC").associateWith { ImportCosts.country(it).taxes.firstOrNull()?.percent }
        assertEquals(mapOf("SA" to 15.0, "BH" to 10.0, "AE" to 5.0, "OM" to 5.0, "QA" to null, "KW" to null), vat)
        listOf("uae", "saudi-arabia", "qatar", "kuwait", "oman", "bahrain").forEach { assertTrue(html.contains("import-duty/$it/"), it) }
    }

    @Test
    fun `supplier payments rank cheapest first and skip fx markups in the same currency`() {
        val list = ImportCosts.payments(5000.0, "KES", "USD", r)
        assertEquals(list.sortedBy { it.pay }, list)
        val ideal = 5000 / r.rate("KES", "USD")
        val bank = list.first { it.route.id == "bank_wire_business" }
        assertEquals(((5000 + 20) / 0.975) / r.rate("KES", "USD") + 35 * r.rate("USD", "KES"), bank.pay, 1e-6)
        assertTrue(list.all { it.pay > ideal })
        assertTrue(ImportCosts.payments(5000.0, "KES", "USD", r, "KE").none { it.route.id == "airwallex_business" }, "Airwallex isn't open in Kenya")
        assertTrue(ImportCosts.payments(5000.0, "GBP", "USD", r, "GB").any { it.route.id == "airwallex_business" })
        val same = ImportCosts.payments(5000.0, "USD", "USD", r).first { it.route.id == "paypal_business" }
        assertEquals(5000.0, same.pay, 1e-9)
    }

    @Test
    fun `visitors can save a shipment or follow a rate, and nothing shows before they do`() {
        val hiddenBox = Regex("""<div class="saved" data-saved="[^"]+" data-clarity-mask="True" hidden=""></div>""")
        listOf("/", "/import-cost-calculator/", "/import-duty/kenya/").forEach { assertTrue(hiddenBox.containsMatchIn(page(it)), it) }
        assertTrue(page("/import-duty/kenya/").contains("data-imp-save"))
        assertTrue(page("/usd-to-kes/").contains("data-follow=\"usd-to-kes\""))
        assertTrue(page("/privacy.html").contains("If you save a shipment or follow a rate"))
    }

    @Test
    fun `currencies page has a working converter, not only a list of pairs`() {
        val html = page("/currencies/")
        assertTrue(html.contains("<h1>Free currency converter for"))
        assertTrue(html.contains("data-calc"))
        assertTrue(html.contains("id=\"converter\""))
    }

    @Test
    fun `import pages are in the sitemap and server-render real numbers`() {
        val xml = page("/sitemap.xml")
        assertTrue(xml.contains("/import-cost-calculator/</loc>"))
        ImportCosts.book.countries.forEach { assertTrue(xml.contains("/${it.path}</loc>"), it.slug) }
        val ke = page("/import-duty/kenya/")
        assertTrue(ke.contains("Import Declaration Fee (IDF)"))
        assertTrue(ke.contains("Landed cost in Kenya"))
        assertTrue(ke.contains("id=\"mr-import\""))
        assertTrue(ke.contains("Wise Business"))
        mvc.get("/import-duty/atlantis/").andExpect { status { isNotFound() } }
    }

    @Test
    fun `import pages show the same shipment by product type, by origin and step by step`() {
        ImportCosts.book.countries.forEach { c ->
            val html = page("/${c.path}")
            assertTrue(html.contains("import duty by product type</h2>"), c.slug)
            assertTrue(html.contains("Does it matter where the goods are made?"), c.slug)
            ImportCosts.book.categories.forEach { cat ->
                val cost = ImportCosts.landed(c, "CN", cat.id, 5000.0, 600.0, 30.0, "USD", r)
                assertTrue(html.contains("<td>${c.currency} ${Currencies.format(cost.total, c.currency)}</td>"), "${c.slug} ${cat.id}")
            }
        }
        // Goods from inside the EU have no customs duty, and the page says the deal is already in the number.
        assertTrue(page("/import-duty/france/").contains("EU single market, already applied"))
        // The parcel guide is about German customs, so only Germany's page links it.
        assertTrue(page("/import-duty/germany/").contains("ordering-from-outside-eu-3-euro-duty-germany"))
        assertTrue(!page("/import-duty/kenya/").contains("ordering-from-outside-eu-3-euro-duty-germany"))
        assertTrue(page("/import-cost-calculator/").contains("a worked example</h2>"))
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

    @Test
    fun `every post is for one or two audiences, and each audience has a page, a feed and its tools`() {
        blog.posts().forEach { p -> assertTrue(p.topics.size in 1..2, "${p.slug} needs one or two topics, has ${p.topics}") }
        val sitemap = page("/sitemap.xml")
        val llms = page("/llms.txt")
        Topic.entries.forEach { t ->
            val posts = blog.postsIn(t)
            assertTrue(posts.size >= 5, "${t.id} has only ${posts.size} posts")
            val html = page("/${t.path}")
            posts.forEach { p -> assertTrue(html.contains("/${p.path}\""), "${t.id} page lists ${p.slug}") }
            t.tools.forEach { tool -> assertTrue(html.contains("/Currency-Converter/${tool.path}\"") || t == Topic.SCAMS, "${t.id} links ${tool.path}") }
            val feed = page("/${t.feed}")
            assertTrue(feed.startsWith("<?xml") && posts.all { feed.contains(it.path) }, "${t.id} feed")
            assertTrue(sitemap.contains("Currency-Converter/${t.path}</loc>"), "${t.id} in sitemap")
            assertTrue(llms.contains(t.path), "${t.id} in llms.txt")
        }
        mvc.get("/travel-money/nothing/").andExpect { status { isNotFound() } }
    }

    @Test
    fun `posts link their audiences and suggest more for the same audience`() {
        blog.posts().forEach { p ->
            val html = page("/" + p.path)
            val main = p.topics.first()
            assertTrue(html.contains("href=\"/Currency-Converter/${main.path}\""), "${p.slug} links ${main.path}")
            val related = blog.related(p, blog.posts())
            assertTrue(related.size == 3 && related.none { it.slug == p.slug }, "related for ${p.slug}")
            assertTrue(main in related.first().topics, "${p.slug} suggests a post for ${main.id} first")
            assertTrue(html.contains("More for ${main.label.lowercase()}"), "related heading on ${p.slug}")
        }
    }
}
