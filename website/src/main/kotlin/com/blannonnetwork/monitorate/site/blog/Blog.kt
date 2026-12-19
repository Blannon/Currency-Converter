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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import com.blannonnetwork.monitorate.site.views.I18n
import java.util.Date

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
    /** Language of the post. English posts live in content/blog/, translations in content/blog/<lang>/. */
    val lang: String = I18n.DEFAULT,
    /** For a translation, the slug of the English post it translates (`translation_of`). */
    val translationOf: String? = null,
    /** Which part of the site the post belongs to: guides (the default), money news or scam awareness. */
    val section: Section = Section.GUIDES,
    /** Publication time, when the `date` field gives one (2026-12-15T09:00:00Z). News posts should. */
    val publishedAt: Instant? = null,
    /** Who the post is for (one or two), from `topics:` in the front matter. Translations share the English post's. */
    val topics: List<Topic> = emptyList(),
) {
    /** For structured data and the news sitemap: the exact time when known, otherwise the day. */
    val published: String get() = publishedAt?.toString() ?: date.toString()

    val path get() = I18n.prefix(lang) + "blog/$slug/"
    val dateText: String get() = I18n.date(date, lang)
    val updatedText: String? get() = updated?.let { I18n.date(it, lang) }

    /** The English slug shared by a post and all its translations. */
    val key: String get() = translationOf ?: slug

    /** Last change, for the sitemap's lastmod and the article's dateModified. */
    val modified: LocalDate get() = updated?.takeIf { it.isAfter(date) } ?: date
}

/**
 * The site's three kinds of writing. Every post is in the blog; news and scam posts are also listed on their own
 * hub pages, get a disclaimer, and news posts are marked up as NewsArticle for Google News and Discover.
 */
enum class Section(val id: String, val hub: String?) {
    GUIDES("guides", null),
    NEWS("news", "news/"),
    SCAMS("scams", "scams/"),
    ;

    companion object {
        fun parse(value: Any?, file: String): Section {
            val text = value?.toString()?.trim()?.lowercase().orEmpty()
            if (text.isEmpty()) return GUIDES
            return entries.firstOrNull { it.id == text } ?: error("$file: section must be guides, news or scams")
        }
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

    /** English posts, newest first. Read on each call so a running dev server picks up edits. */
    fun posts(): List<Post> = postsIn(I18n.DEFAULT)

    /** Posts in one language, newest first. */
    fun postsIn(lang: String): List<Post> {
        val folder = if (lang == I18n.DEFAULT) dir else File(dir, lang)
        val posts = (folder.listFiles { f -> f.isFile && f.name.endsWith(".md") } ?: emptyArray())
            .mapNotNull { read(it, lang) }
            .filter { !it.date.isAfter(LocalDate.now(ZoneOffset.UTC)) }
            .sortedByDescending { it.date }
        if (lang == I18n.DEFAULT) return posts
        val english = posts().associate { it.slug to it.topics }
        return posts.map { p -> if (p.topics.isEmpty()) p.copy(topics = english[p.key].orEmpty()) else p }
    }

    /** English posts for one audience, newest first. Every scam-alert post counts as scams and safety. */
    fun postsIn(topic: Topic): List<Post> =
        posts().filter { topic in it.topics || (topic == Topic.SCAMS && it.section == Section.SCAMS) }

    /**
     * Posts to read next: the same audience first (the post's main topic, then its second), then the newest others.
     * Keeps readers on the site and gives every post internal links from its neighbours.
     */
    fun related(post: Post, pool: List<Post>, count: Int = 3): List<Post> {
        val others = pool.filter { it.key != post.key }.distinctBy { it.key }
        val ranked = post.topics.flatMap { t -> others.filter { t in it.topics } } + others
        return ranked.distinctBy { it.key }.take(count)
    }

    fun post(slug: String): Post? = posts().firstOrNull { it.slug == slug }

    /** English posts in one section, newest first. */
    fun postsIn(section: Section): List<Post> = posts().filter { it.section == section }

    /** Every published language version of a post, the post itself included, keyed by language. */
    fun versionsOf(post: Post): Map<String, Post> = I18n.languages.keys
        .mapNotNull { lang -> postsIn(lang).firstOrNull { it.key == post.key }?.let { lang to it } }
        .toMap()

    /**
     * Reads one post file even if it's a draft or dated in the future, for MonitoRate Studio's preview and to check a
     * post before saving it. Throws with a plain message if the file wouldn't build.
     */
    fun parse(file: File, lang: String): Post = read(file, lang, includeDrafts = true)!!

    private fun read(file: File, lang: String, includeDrafts: Boolean = false): Post? {
        val text = file.readText().replace("\r\n", "\n")
        val match = Regex("^---\n(.*?)\n---\n?(.*)$", RegexOption.DOT_MATCHES_ALL).find(text)
            ?: error("${file.name}: front matter (--- ... ---) missing")
        val (yaml, body) = match.destructured
        @Suppress("UNCHECKED_CAST")
        val meta = (Yaml(SafeConstructor(LoaderOptions())).load<Any?>(yaml) as? Map<String, Any?>).orEmpty()
        if (meta["draft"] == true && !includeDrafts) return null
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
            lang = lang,
            section = Section.parse(meta["section"], file.name),
            topics = Topic.parse(meta["topics"], file.name),
            publishedAt = (meta["date"] as? Date)?.toInstant()?.takeIf { it.atZone(ZoneOffset.UTC).toLocalTime() != LocalTime.MIDNIGHT },
            translationOf = if (lang == I18n.DEFAULT) null else
                meta["translation_of"]?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: error("${file.name}: translation_of (the English post's slug) missing"),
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
