package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Blog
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
class SiteController(private val site: SiteProperties, rates: RateService, private val blog: Blog, partners: Partners) {
    private val layout = Layout(site, Layout.minifiedCss("/site.css"))
    val pages = Pages(site, layout, rates::rates, partners::links)
    val importPages = ImportPages(site, layout, rates::rates, partners::links, pages)

    /** Every public page, in sitemap order. The exporter starts from these and follows links. */
    fun publicPaths(): List<String> =
        listOf("", "currencies/", ImportPages.PATH) + ImportCosts.book.countries.map { it.path } + Markets.all.flatMap { m ->
            listOf(m.path) + Markets.amounts(m.from).map(m::amountPath)
        } + I18n.languages.keys.flatMap { lang -> listOf(I18n.prefix(lang) + "blog/") + blog.postsIn(lang).map { it.path } } +
            "privacy.html"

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

    @GetMapping("/import-duty/{slug:[a-z-]+}/")
    fun importCountry(@PathVariable slug: String): ResponseEntity<String> =
        ImportCosts.bySlug(slug)?.let { html(importPages.countryPage(it, blog.posts())) } ?: html(pages.notFound(), HttpStatus.NOT_FOUND)

    @GetMapping("/currencies/")
    fun currencies() = html(pages.currencies())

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
        val indexes = byLang.mapKeys { (lang, _) -> I18n.prefix(lang) + "blog/" }
        val urls = publicPaths().joinToString("") { p ->
            val lastmod = when {
                p == "privacy.html" -> null
                p in indexes -> indexes.getValue(p).maxOfOrNull { it.modified }
                p in posts -> posts.getValue(p).modified
                else -> today
            }
            "<url><loc>${site.url(p)}</loc>" + (lastmod?.let { "<lastmod>$it</lastmod>" } ?: "") + "</url>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">$urls</urlset>"""
    }

    @GetMapping("/robots.txt", produces = ["text/plain"])
    fun robots() = "User-agent: *\nAllow: /\nSitemap: ${site.url("sitemap.xml")}\n"
}
