package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.content.Pairs
import com.blannonnetwork.monitorate.site.content.Partners
import com.blannonnetwork.monitorate.site.rates.RateService
import com.blannonnetwork.monitorate.site.views.Layout
import com.blannonnetwork.monitorate.site.views.Pages
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
class SiteController(private val site: SiteProperties, rates: RateService, private val blog: Blog, partners: Partners) {
    val pages = Pages(site, Layout(site, Layout.minifiedCss("/site.css")), rates::rates, partners::links)

    /** Every public page, in sitemap order. The exporter starts from these and follows links. */
    fun publicPaths(): List<String> =
        listOf("") + Pairs.all.map { it.path } + "blog/" + blog.posts().map { it.path } + "privacy.html"

    private fun html(body: String, status: HttpStatus = HttpStatus.OK) =
        ResponseEntity.status(status).contentType(MediaType("text", "html", Charsets.UTF_8)).body(body)

    @GetMapping("/")
    fun home() = html(pages.home(blog.posts().take(3)))

    @GetMapping("/{slug:[a-z]{3}-to-[a-z]{3}}/")
    fun pair(@PathVariable slug: String): ResponseEntity<String> =
        Pairs.bySlug(slug)?.let { html(pages.pair(it)) } ?: html(pages.notFound(), HttpStatus.NOT_FOUND)

    @GetMapping("/privacy.html")
    fun privacy() = html(pages.privacy())

    @GetMapping("/404.html")
    fun notFound() = html(pages.notFound())

    @GetMapping("/sitemap.xml", produces = ["application/xml"])
    fun sitemap(): String {
        val today = LocalDate.now()
        val urls = publicPaths().joinToString("") { p ->
            val priority = when {
                p.isEmpty() -> "1.0"
                p.endsWith("/") -> "0.8"
                else -> "0.3"
            }
            "<url><loc>${site.url(p)}</loc><lastmod>$today</lastmod><priority>$priority</priority></url>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">$urls</urlset>"""
    }

    @GetMapping("/robots.txt", produces = ["text/plain"])
    fun robots() = "User-agent: *\nAllow: /\nSitemap: ${site.url("sitemap.xml")}\n"
}
