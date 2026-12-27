package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Authors
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Section
import com.blannonnetwork.monitorate.site.blog.Topic
import com.blannonnetwork.monitorate.site.content.ImportCosts
import com.blannonnetwork.monitorate.site.content.Markets
import com.blannonnetwork.monitorate.site.content.Partners
import com.blannonnetwork.monitorate.site.rates.RateService
import com.blannonnetwork.monitorate.site.views.ImportPages
import com.blannonnetwork.monitorate.site.views.Layout
import com.blannonnetwork.monitorate.site.views.Pages
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import com.blannonnetwork.monitorate.site.views.I18n
import java.time.LocalDate
import java.time.ZoneOffset

@RestController
class SiteController(
    private val site: SiteProperties,
    rates: RateService,
    private val blog: Blog,
    partners: Partners,
    private val authors: Authors,
) {
    private val layout = Layout(site, Layout.minifiedCss("/site.css"))
    val pages = Pages(site, layout, rates::rates, partners::links, authors::all)
    val importPages = ImportPages(site, layout, rates::rates, partners::links, pages)

    /** Every public page, in sitemap order. The exporter starts from these and follows links. */
    fun publicPaths(): List<String> =
        listOf("", "currencies/", ImportPages.PATH, ImportPages.GULF_PATH) + ImportCosts.book.countries.map { it.path } + Markets.all.flatMap { m ->
            listOf(m.path) + Markets.amounts(m.from).filter { pages.amountListed(m, it) }.map(m::amountPath)
        } + I18n.languages.keys.flatMap { lang -> listOf(I18n.prefix(lang) + "blog/") + blog.postsIn(lang).map { it.path } } +
            listOf("news/", "scams/") + Topic.entries.filter { it.ownPage }.map { it.path } + listOf("about/", "disclaimer/") + listOfNotNull("support/".takeIf { site.donationsLive }) +
            authors.all().map { it.path } + "privacy.html"

    /** Amount pages that work for visitors but are kept out of search engines. The static export still includes them. */
    fun quietPaths(): List<String> =
        Markets.all.flatMap { m -> Markets.amounts(m.from).filterNot { pages.amountListed(m, it) }.map(m::amountPath) }

    /** Pages the static export must include although they aren't public yet, such as the PayPal sandbox test page. */
    fun hiddenPaths(): List<String> = listOfNotNull("support/".takeIf { site.donationsOn && !site.donationsLive })

    private fun html(body: String, status: HttpStatus = HttpStatus.OK) =
        ResponseEntity.status(status).contentType(MediaType("text", "html", Charsets.UTF_8)).body(body)

    @GetMapping("/")
    fun home() = html(pages.home(blog.posts().take(3)))

    @GetMapping("/{slug:[a-z]{3}-to-[a-z]{3}}/")
    fun pair(@PathVariable slug: String): ResponseEntity<String> =
        Markets.bySlug(slug)?.let { html(pages.market(it)) } ?: html(pages.notFound(), HttpStatus.NOT_FOUND)

    @GetMapping("/{slug:[a-z]{3}-to-[a-z]{3}}/{amount:[0-9]+}/")
    fun amount(@PathVariable slug: String, @PathVariable amount: Long): ResponseEntity<String> {
        val m = Markets.bySlug(slug)
        return if (m != null && amount in Markets.amounts(m.from)) html(pages.amount(m, amount))
        else html(pages.notFound(), HttpStatus.NOT_FOUND)
    }

    @GetMapping("/import-cost-calculator/")
    fun importCalculator() = html(importPages.calculatorPage(blog.posts()))

    @GetMapping("/import-duty/gcc/")
    fun gulfImports() = html(importPages.gulfPage(blog.posts()))

    @GetMapping("/import-duty/{slug:[a-z-]+}/")
    fun importCountry(@PathVariable slug: String): ResponseEntity<String> =
        ImportCosts.bySlug(slug)?.let { html(importPages.countryPage(it, blog.posts())) } ?: html(pages.notFound(), HttpStatus.NOT_FOUND)

    @GetMapping("/currencies/")
    fun currencies() = html(pages.currencies())

    @GetMapping("/news/")
    fun news() = html(pages.newsHub(blog.postsIn(Section.NEWS)))

    @GetMapping("/scams/")
    fun scams() = html(pages.scamsHub(blog.postsIn(Topic.SCAMS), blog.posts()))

    /** Audience pages: travellers, sending money home, importers and small business, markets and rates. */
    @GetMapping("/{path:travel-money|send-money-home|business|markets}/")
    fun topic(@PathVariable path: String): ResponseEntity<String> {
        val topic = Topic.byPath("$path/") ?: return html(pages.notFound(), HttpStatus.NOT_FOUND)
        return html(pages.topicPage(topic, blog.postsIn(topic)))
    }

    @GetMapping("/about/")
    fun about() = html(pages.about())

    @GetMapping("/support/")
    fun support() = if (site.donationsOn) html(pages.support()) else html(pages.notFound(), HttpStatus.NOT_FOUND)

    @GetMapping("/disclaimer/")
    fun disclaimer() = html(pages.disclaimer())

    @GetMapping("/authors/{id:[a-z0-9-]+}/")
    fun author(@PathVariable id: String): ResponseEntity<String> {
        val a = authors.byId(id) ?: return html(pages.notFound(), HttpStatus.NOT_FOUND)
        val posts = I18n.languages.keys.flatMap { blog.postsIn(it) }.filter { it.author == a.name || it.author == a.id }
        return html(pages.author(a, posts))
    }

    /**
     * Google News sitemap: only news articles from the last two days, as Google asks. It's often empty, which is
     * fine. Older articles stay in the main sitemap.
     */
    @GetMapping("/news-sitemap.xml", produces = ["application/xml"])
    fun newsSitemap(): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val since = LocalDate.now(ZoneOffset.UTC).minusDays(2)
        val urls = blog.postsIn(Section.NEWS).filter { !it.date.isBefore(since) }.joinToString("") { p ->
            "<url><loc>${site.url(p.path)}</loc><news:news><news:publication><news:name>MonitoRate</news:name>" +
                "<news:language>${p.lang}</news:language></news:publication><news:publication_date>${p.published}</news:publication_date>" +
                "<news:title>${esc(p.title)}</news:title></news:news></url>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" """ +
            """xmlns:news="http://www.google.com/schemas/sitemap-news/0.9">$urls</urlset>"""
    }

    @GetMapping("/privacy.html")
    fun privacy() = html(pages.privacy())

    @GetMapping("/404.html")
    fun notFound() = html(pages.notFound())

    /**
     * Google ignores priority and changefreq, and only trusts lastmod when it's accurate. Pages that show rates
     * change with every daily rebuild; blog posts change when they are published or updated; the privacy policy
     * has no reliable date, so it gets none.
     */
    @GetMapping("/sitemap.xml", produces = ["application/xml"])
    fun sitemap(): String {
        val today = LocalDate.now(ZoneOffset.UTC)
        val byLang = I18n.languages.keys.associateWith { blog.postsIn(it) }
        val posts = byLang.values.flatten().associateBy { it.path }
        val indexes = byLang.mapKeys { (lang, _) -> I18n.prefix(lang) + "blog/" } +
            Section.entries.mapNotNull { sec -> sec.hub?.let { it to blog.postsIn(sec) } } +
            Topic.entries.associate { it.path to blog.postsIn(it) }
        val urls = publicPaths().joinToString("") { p ->
            val lastmod = when {
                p == "privacy.html" || p == "about/" || p == "disclaimer/" || p == "support/" || p.startsWith("authors/") -> null
                p in indexes -> indexes.getValue(p).maxOfOrNull { it.modified }
                p in posts -> posts.getValue(p).modified
                else -> today
            }
            "<url><loc>${site.url(p)}</loc>" + (lastmod?.let { "<lastmod>$it</lastmod>" } ?: "") + "</url>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">$urls</urlset>"""
    }

    @GetMapping("/robots.txt", produces = ["text/plain"])
    fun robots() = "User-agent: *\nAllow: /\nSitemap: ${site.url("sitemap.xml")}\nSitemap: ${site.url("news-sitemap.xml")}\n"
}
