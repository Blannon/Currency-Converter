package com.blannonnetwork.monitorate.site.blog

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.content.Currencies
import com.blannonnetwork.monitorate.site.content.Scenario
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.springframework.stereotype.Service
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

data class Post(
    val slug: String,
    val title: String,
    val description: String,
    val date: LocalDate,
    /** When the post was last meaningfully changed, from the `updated` front matter field. */
    val updated: LocalDate? = null,
    val author: String,
    val cover: String?,
    val coverAlt: String,
    /** Photographer credit shown under the cover, such as an Unsplash photographer, and a link to their page. */
    val coverCredit: String? = null,
    val coverCreditUrl: String? = null,
    /** The post's worked example, run live in a calculator under the post and switched to the reader's currency. */
    val example: Example? = null,
    val html: String,
    val minutes: Int,
) {
    val path get() = "blog/$slug/"
    val dateText: String get() = date.format(DAY)
    val updatedText: String? get() = updated?.format(DAY)

    /** Last change, for the sitemap's lastmod and the article's dateModified. */
    val modified: LocalDate get() = updated?.takeIf { it.isAfter(date) } ?: date

    private companion object {
        val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}

/** `example: SEND 15000 GBP KES` in a post's front matter: scenario, amount, from, to. */
data class Example(val scenario: Scenario, val amount: Double, val from: String, val to: String) {
    companion object {
        fun parse(text: String, file: String): Example {
            val p = text.trim().split(Regex("\\s+"))
            require(p.size == 4) { "$file: example must look like 'SEND 15000 GBP KES'" }
            val ex = Example(Scenario.valueOf(p[0].uppercase()), p[1].replace(",", "").toDouble(), p[2].uppercase(), p[3].uppercase())
            require(Currencies.all.any { it.code == ex.from } && Currencies.all.any { it.code == ex.to }) { "$file: unknown currency in example" }
            return ex
        }
    }
}

/**
 * Blog posts are Markdown files with YAML front matter in `content/blog/`, so anyone can write one in Pages CMS
 * (a free editor that saves straight to GitHub) or in any text editor. File name: `2026-12-06-my-post.md`;
 * the part after the date becomes the URL. Posts marked `draft: true` or dated in the future are not published.
 */
@Service
class Blog(private val site: SiteProperties) {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    val dir: File get() = File(site.contentDir, "blog")

    /** Newest first. Read on each call so a running dev server picks up edits. */
    fun posts(): List<Post> = (dir.listFiles { f -> f.isFile && f.name.endsWith(".md") } ?: emptyArray())
        .mapNotNull(::read)
        .filter { !it.date.isAfter(LocalDate.now(ZoneOffset.UTC)) }
        .sortedByDescending { it.date }

    fun post(slug: String): Post? = posts().firstOrNull { it.slug == slug }

    private fun read(file: File): Post? {
        val text = file.readText().replace("\r\n", "\n")
        val match = Regex("^---\n(.*?)\n---\n?(.*)$", RegexOption.DOT_MATCHES_ALL).find(text)
            ?: error("${file.name}: front matter (--- ... ---) missing")
        val (yaml, body) = match.destructured
        @Suppress("UNCHECKED_CAST")
        val meta = (Yaml(SafeConstructor(LoaderOptions())).load<Any?>(yaml) as? Map<String, Any?>).orEmpty()
        if (meta["draft"] == true) return null
        val title = meta["title"]?.toString()?.trim().orEmpty().ifEmpty { error("${file.name}: title missing") }
        val date = day(meta["date"])
            ?: Regex("^(\\d{4}-\\d{2}-\\d{2})").find(file.name)?.groupValues?.get(1)?.let(LocalDate::parse)
            ?: error("${file.name}: date missing")
        val slug = file.nameWithoutExtension.replace(Regex("^\\d{4}-\\d{2}-\\d{2}-"), "")
            .lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val words = body.split(Regex("\\s+")).count { it.isNotBlank() }
        return Post(
            slug = slug,
            title = title,
            description = meta["description"]?.toString()?.trim().orEmpty().ifEmpty { body.take(150).trim() },
            date = date,
            updated = day(meta["updated"]),
            author = meta["author"]?.toString() ?: "MonitoRate",
            cover = meta["cover"]?.toString()?.takeIf { it.isNotBlank() }?.let(::imageUrl),
            coverAlt = meta["cover_alt"]?.toString().orEmpty(),
            coverCredit = meta["cover_credit"]?.toString()?.trim()?.takeIf { it.isNotEmpty() },
            example = meta["example"]?.toString()?.let { Example.parse(it, file.name) },
            coverCreditUrl = meta["cover_credit_url"]?.toString()?.trim()?.takeIf { it.startsWith("https://") },
            html = renderer.render(parser.parse(body)).let(::fixImagePaths),
            minutes = maxOf(1, words / 220),
        )
    }

    private fun day(value: Any?): LocalDate? = when (value) {
        is Date -> value.toInstant().atZone(ZoneOffset.UTC).toLocalDate()
        null -> null
        else -> value.toString().trim().takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it.take(10)) }
    }

    /** Images uploaded in the CMS live in content/blog/images and are served from /blog/images. */
    private fun imageUrl(path: String): String = when {
        path.startsWith("http") -> path
        else -> site.href("blog/images/" + path.substringAfterLast("/images/").substringAfterLast("images/").removePrefix("/"))
    }

    private fun fixImagePaths(html: String) =
        Regex("""<img src="([^"]+)"""").replace(fixLinks(html)) { m -> """<img loading="lazy" src="${imageUrl(m.groupValues[1])}"""" }

    /**
     * Posts link to site pages from the root, such as `[100 USD to JPY](/usd-to-jpy/100/)`, so writers never
     * need to know the base path. The static export fails the build if any of these pages doesn't exist.
     */
    private fun fixLinks(html: String) =
        Regex("""<a href="/(?!/)([^"]*)"""").replace(html) { m -> """<a href="${site.href(m.groupValues[1])}"""" }
}
