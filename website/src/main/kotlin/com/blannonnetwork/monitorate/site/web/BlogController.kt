package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Blog
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import com.blannonnetwork.monitorate.site.views.I18n
import java.io.File
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@RestController
class BlogController(private val site: SiteProperties, private val blog: Blog, private val pages: SiteController) {

    private fun html(body: String, status: HttpStatus = HttpStatus.OK) =
        ResponseEntity.status(status).contentType(MediaType("text", "html", Charsets.UTF_8)).body(body)

    @GetMapping("/blog/")
    fun index() = html(pages.pages.blogIndex(blog.posts()))

    @GetMapping("/blog/{slug:[a-z0-9-]+}/")
    fun post(@PathVariable slug: String) = post(I18n.DEFAULT, slug)

    /** Translated blogs: /es/blog/, /fr/blog/, /pt/blog/, /ar/blog/. They also list the English guides. */
    @GetMapping("/{lang:es|fr|pt|ar}/blog/")
    fun index(@PathVariable lang: String): ResponseEntity<String> {
        val posts = blog.postsIn(lang)
        val translated = posts.map { it.key }.toSet()
        return html(pages.pages.blogIndex(posts, lang, blog.posts().filter { it.slug !in translated }))
    }

    @GetMapping("/{lang:es|fr|pt|ar}/blog/{slug:[a-z0-9-]+}/")
    fun post(@PathVariable lang: String, @PathVariable slug: String): ResponseEntity<String> {
        val posts = blog.postsIn(lang)
        val post = posts.firstOrNull { it.slug == slug } ?: return html(pages.pages.notFound(), HttpStatus.NOT_FOUND)
        // Keep reading: other posts in the same language first, then English ones.
        val more = (posts + blog.posts()).filter { it.key != post.key }.distinctBy { it.key }.take(2)
        return html(pages.pages.blogPost(post, more, blog.versionsOf(post)))
    }

    /** A plain-text guide for AI assistants and answer engines (llmstxt.org): what the site is and its best pages. */
    @GetMapping("/llms.txt", produces = ["text/plain;charset=UTF-8"])
    fun llms(): String = buildString {
        appendLine("# MonitoRate")
        appendLine()
        appendLine("> Free, offline currency converter for Android that shows what you really get after fees and hidden " +
            "exchange-rate markups. Compares PayPal, Payoneer, Wise, bank wires, cards, ATMs and exchange bureaus by the " +
            "money that actually arrives. Mid-market rates are updated daily. MonitoRate never holds or moves money.")
        appendLine()
        appendLine("## Guides")
        blog.posts().forEach { appendLine("- [${it.title}](${site.url(it.path)}): ${it.description}") }
        appendLine()
        appendLine("## Converters")
        appendLine("- [All currency pairs](${site.url("currencies/")}): about 300 pairs with today's rate and common amounts, e.g. ${site.url("usd-to-kes/100/")}")
        appendLine("- [Home and true-cost calculator](${site.url()})")
        appendLine("- [Import cost calculator](${site.url("import-cost-calculator/")}): landed cost (duty, VAT/GST, customs fees) " +
            "for ${com.blannonnetwork.monitorate.site.content.ImportCosts.book.countries.size} countries, plus the cheapest way to pay suppliers. " +
            "One page per country, e.g. ${site.url("import-duty/kenya/")}")
        appendLine("- [Android app on Google Play](${site.playUrl})")
    }

    @GetMapping("/blog/feed.xml", produces = ["application/rss+xml"])
    fun feed(): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val items = blog.posts().joinToString("") { p ->
            val date = p.date.atStartOfDay().atOffset(ZoneOffset.UTC).format(DateTimeFormatter.RFC_1123_DATE_TIME)
            "<item><title>${esc(p.title)}</title><link>${site.url(p.path)}</link><guid>${site.url(p.path)}</guid>" +
                "<pubDate>$date</pubDate><description>${esc(p.description)}</description></item>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><rss version="2.0"><channel><title>MonitoRate blog</title>""" +
            "<link>${site.url("blog/")}</link><description>Money across borders, without the hidden costs.</description>" +
            "<language>en</language>$items</channel></rss>"
    }
}

/** Serves images uploaded through the CMS from content/blog/images at /blog/images/. */
@Configuration
class BlogImages(private val site: SiteProperties) : WebMvcConfigurer {
    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        val dir = File(site.contentDir, "blog/images").absoluteFile
        registry.addResourceHandler("/blog/images/**").addResourceLocations(dir.toURI().toString())
    }
}
