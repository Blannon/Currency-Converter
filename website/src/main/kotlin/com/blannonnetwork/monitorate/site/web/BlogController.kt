package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Post
import com.blannonnetwork.monitorate.site.blog.Section
import com.blannonnetwork.monitorate.site.blog.Topic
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
        // Keep reading: posts for the same audience first, in the same language before English.
        val more = blog.related(post, posts + blog.posts())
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
        blog.postsIn(Section.GUIDES).forEach { appendLine("- [${it.title}](${site.url(it.path)}): ${it.description}") }
        appendLine()
        appendLine("## Money news (education, not financial advice)")
        appendLine("- [All money news](${site.url("news/")})")
        blog.postsIn(Section.NEWS).forEach { appendLine("- [${it.title}](${site.url(it.path)}): ${it.description}") }
        appendLine()
        appendLine("## Scam awareness")
        appendLine("- [Scam alerts, red flags and where to report by country](${site.url("scams/")})")
        blog.postsIn(Section.SCAMS).forEach { appendLine("- [${it.title}](${site.url(it.path)}): ${it.description}") }
        appendLine()
        appendLine("## Guides by audience")
        Topic.entries.forEach { appendLine("- [${it.label}](${site.url(it.path)}): ${it.description}") }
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
    fun feed(): String = rss("MonitoRate blog", "blog/", "Money across borders, without the hidden costs.", blog.posts())

    /** The money news feed, for Google News Publisher Center and feed readers. */
    @GetMapping("/news/feed.xml", produces = ["application/rss+xml"])
    fun newsFeed(): String = rss(
        "MonitoRate money news", "news/", "What currency and market news means for your money. Education, not advice.",
        blog.postsIn(Section.NEWS),
    )

    /** One feed per audience, so a traveller or an importer can follow only what's for them. */
    @GetMapping("/{path:travel-money|send-money-home|business|markets|scams}/feed.xml", produces = ["application/rss+xml"])
    fun topicFeed(@PathVariable path: String): ResponseEntity<String> {
        val topic = Topic.byPath("$path/") ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok().contentType(MediaType("application", "rss+xml"))
            .body(rss("MonitoRate: ${topic.label}", topic.path, topic.description, blog.postsIn(topic)))
    }

    private fun rss(title: String, path: String, description: String, posts: List<Post>): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val items = posts.joinToString("") { p ->
            val time = p.publishedAt?.atOffset(ZoneOffset.UTC) ?: p.date.atStartOfDay().atOffset(ZoneOffset.UTC)
            val image = p.cover?.let { if (it.startsWith("http")) it else site.origin + it }
            "<item><title>${esc(p.title)}</title><link>${site.url(p.path)}</link><guid>${site.url(p.path)}</guid>" +
                "<pubDate>${time.format(DateTimeFormatter.RFC_1123_DATE_TIME)}</pubDate><description>${esc(p.description)}</description>" +
                (if (p.section != Section.GUIDES) "<category>${p.section.id}</category>" else "") +
                p.topics.joinToString("") { "<category>${esc(it.label)}</category>" } +
                (image?.let { "<media:content url=\"${esc(it)}\" medium=\"image\" width=\"1200\" height=\"675\"/>" } ?: "") +
                "</item>"
        }
        return """<?xml version="1.0" encoding="UTF-8"?><rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">""" +
            "<channel><title>${esc(title)}</title><link>${site.url(path)}</link><description>${esc(description)}</description>" +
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
