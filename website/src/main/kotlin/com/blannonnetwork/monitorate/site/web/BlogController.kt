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
    fun post(@PathVariable slug: String): ResponseEntity<String> {
        val posts = blog.posts()
        val post = posts.firstOrNull { it.slug == slug } ?: return html(pages.pages.notFound(), HttpStatus.NOT_FOUND)
        return html(pages.pages.blogPost(post, posts.filter { it != post }.take(2)))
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
