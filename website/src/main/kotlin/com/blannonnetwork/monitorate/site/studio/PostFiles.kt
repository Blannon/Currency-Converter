package com.blannonnetwork.monitorate.site.studio

import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Topic
import com.blannonnetwork.monitorate.site.views.I18n
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.springframework.stereotype.Service
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date

/** One post as Studio's editor sees it: the front matter fields plus the Markdown body. */
@Serializable
data class Draft(
    /** File name it was loaded from (2026-12-15-my-post.md); empty for a new post. */
    val file: String = "",
    val lang: String = I18n.DEFAULT,
    val slug: String = "",
    val title: String = "",
    val description: String = "",
    val section: String = "guides",
    val topics: List<String> = emptyList(),
    /** 2026-12-19 or 2026-12-19T09:30 (UTC). */
    val date: String = "",
    val updated: String = "",
    val author: String = "",
    val cover: String = "",
    val coverAlt: String = "",
    val coverCredit: String = "",
    val coverCreditUrl: String = "",
    val example: String = "",
    val translationOf: String = "",
    val draft: Boolean = true,
    val body: String = "",
)

/** A row in Studio's post list. */
@Serializable
data class PostSummary(
    val file: String,
    val lang: String,
    val title: String,
    val description: String,
    val section: String,
    val date: String,
    /** draft, scheduled or published. */
    val status: String,
    val words: Int,
    val cover: String,
    /** Public address once published, relative to the site root. */
    val path: String,
    val modified: Long,
)

/**
 * Reads and writes the post files in content/blog (and content/blog/<lang>/ for translations), the same files the
 * public site builds from. Studio never keeps posts anywhere else, so they stay plain files in the repo.
 */
@Service
class PostFiles(private val blog: Blog) {
    private val yaml get() = Yaml(SafeConstructor(LoaderOptions()))
    private val json = Json

    fun folder(lang: String): File {
        require(lang in I18n.languages.keys) { "Unknown language: $lang" }
        return if (lang == I18n.DEFAULT) blog.dir else File(blog.dir, lang)
    }

    /** The file inside a language folder, refusing anything that isn't a plain post file name. */
    fun file(lang: String, name: String): File {
        require(Regex("^[a-z0-9][a-z0-9-]*\\.md$").matches(name)) { "Not a post file name: $name" }
        return File(folder(lang), name)
    }

    fun list(): List<PostSummary> = I18n.languages.keys.flatMap { lang ->
        (folder(lang).listFiles { f -> f.isFile && f.name.endsWith(".md") } ?: emptyArray()).mapNotNull { f ->
            runCatching { summary(f, lang) }.getOrNull()
        }
    }.sortedWith(compareByDescending<PostSummary> { it.status == "draft" }.thenByDescending { it.date })

    private fun summary(f: File, lang: String): PostSummary {
        val d = load(lang, f.name)
        val today = LocalDate.now(ZoneOffset.UTC)
        val day = runCatching { LocalDate.parse(d.date.take(10)) }.getOrNull() ?: today
        val status = when {
            d.draft -> "draft"
            day.isAfter(today) -> "scheduled"
            else -> "published"
        }
        return PostSummary(
            file = f.name, lang = lang, title = d.title, description = d.description, section = d.section, date = d.date,
            status = status, words = d.body.split(Regex("\\s+")).count { it.isNotBlank() }, cover = d.cover,
            path = I18n.prefix(lang) + "blog/${d.slug}/", modified = f.lastModified(),
        )
    }

    fun load(lang: String, name: String): Draft {
        val f = file(lang, name)
        require(f.isFile) { "No such post: $name" }
        val text = f.readText().replace("\r\n", "\n")
        val m = Regex("^---\n(.*?)\n---\n?(.*)$", RegexOption.DOT_MATCHES_ALL).find(text)
        @Suppress("UNCHECKED_CAST")
        val meta = m?.let { yaml.load<Any?>(it.groupValues[1]) as? Map<String, Any?> }.orEmpty()
        fun str(key: String) = meta[key]?.let { if (it is Date) dateText(it) else it.toString().trim() }.orEmpty()
        val topics = when (val t = meta["topics"]) {
            is List<*> -> t.mapNotNull { it?.toString()?.trim() }
            null -> emptyList()
            else -> t.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        return Draft(
            file = name, lang = lang, slug = slugOf(name), title = str("title"), description = str("description"),
            section = str("section").ifEmpty { "guides" }, topics = topics,
            date = str("date").ifEmpty { Regex("^(\\d{4}-\\d{2}-\\d{2})").find(name)?.groupValues?.get(1).orEmpty() },
            updated = str("updated"), author = str("author"), cover = str("cover"), coverAlt = str("cover_alt"),
            coverCredit = str("cover_credit"), coverCreditUrl = str("cover_credit_url"), example = str("example"),
            translationOf = str("translation_of"), draft = meta["draft"] == true, body = m?.groupValues?.get(2) ?: text,
        )
    }

    /**
     * Writes a post and checks that the public site can build it, putting the old file back if not. Renames the file
     * when the date or web address changed. Returns the new file and any file it replaced.
     */
    fun save(d: Draft): Pair<File, File?> {
        val title = d.title.trim()
        require(title.isNotEmpty()) { "Give the post a title." }
        val date = normaliseDate(d.date.ifBlank { LocalDate.now(ZoneOffset.UTC).toString() })
        val slug0 = slugify(d.slug.ifBlank { title })
        require(slug0.isNotEmpty()) { "The web address needs at least one letter or number." }
        if (d.lang == I18n.DEFAULT && !d.draft) require(d.topics.isNotEmpty()) { "Pick who the post is for (one or two audiences) before publishing." }
        require(d.topics.size <= 2) { "Pick at most two audiences." }
        d.topics.forEach { t -> require(Topic.entries.any { it.id == t }) { "Unknown audience: $t" } }
        require(d.section in listOf("guides", "news", "scams")) { "Unknown section: ${d.section}" }
        if (d.lang != I18n.DEFAULT) require(d.translationOf.isNotBlank()) { "Say which English post this translates." }

        val old = d.file.takeIf { it.isNotBlank() }?.let { file(d.lang, it) }?.takeIf { it.isFile }
        var slug = slug0
        // A brand-new post with the same title as another that day gets the next free address (my-post-2).
        if (old == null) { var n = 2; while (file(d.lang, "${date.take(10)}-$slug.md").exists()) slug = "$slug0-${n++}" }
        val target = file(d.lang, "${date.take(10)}-$slug.md")
        if (target.exists() && target != old) error("Another post already uses this date and web address. Change the address.")

        val backup = old?.readText()
        val text = render(d.copy(title = title, date = date, slug = slug))
        target.parentFile.mkdirs()
        target.writeText(text)
        try {
            blog.parse(target, d.lang)
        } catch (e: Exception) {
            if (target != old) target.delete()
            if (old != null && backup != null) old.writeText(backup)
            throw IllegalArgumentException(e.message?.substringAfter(": ") ?: "The post couldn't be read.", e)
        }
        if (old != null && old != target) old.delete()
        return target to old?.takeIf { it != target }
    }

    /** Front matter in the same order and style as the hand-written posts. */
    fun render(d: Draft): String = buildString {
        fun q(s: String) = json.encodeToString(String.serializer(), s)
        appendLine("---")
        appendLine("title: ${q(d.title)}")
        if (d.lang != I18n.DEFAULT) appendLine("translation_of: ${q(slugify(d.translationOf))}")
        if (d.topics.isNotEmpty()) appendLine("topics: [${d.topics.joinToString(", ")}]")
        appendLine("description: ${q(d.description.trim().replace(Regex("\\s+"), " "))}")
        appendLine("date: ${d.date}")
        if (d.updated.isNotBlank()) appendLine("updated: ${normaliseDate(d.updated).take(10)}")
        appendLine("author: ${q(d.author.trim().ifEmpty { "MonitoRate Editorial Team" })}")
        if (d.section != "guides") appendLine("section: ${d.section}")
        appendLine("draft: ${d.draft}")
        if (d.cover.isNotBlank()) appendLine("cover: ${q(d.cover.trim())}")
        if (d.coverAlt.isNotBlank()) appendLine("cover_alt: ${q(d.coverAlt.trim())}")
        if (d.coverCredit.isNotBlank()) appendLine("cover_credit: ${q(d.coverCredit.trim())}")
        if (d.coverCreditUrl.isNotBlank()) appendLine("cover_credit_url: ${q(d.coverCreditUrl.trim())}")
        if (d.example.isNotBlank()) appendLine("example: ${q(d.example.trim())}")
        appendLine("---")
        appendLine()
        append(d.body.replace("\r\n", "\n").trim())
        appendLine()
    }

    companion object {
        fun slugify(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(80).trimEnd('-')

        fun slugOf(name: String) = name.removeSuffix(".md").replace(Regex("^\\d{4}-\\d{2}-\\d{2}-"), "")

        /** Accepts 2026-12-19, 2026-12-19T09:30 or a full ISO time; writes a day or a UTC time with seconds. */
        fun normaliseDate(s: String): String {
            val t = s.trim()
            if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(t)) return LocalDate.parse(t).toString()
            val local = Regex("^(\\d{4}-\\d{2}-\\d{2})[T ](\\d{2}:\\d{2})(:\\d{2})?Z?$").find(t)
                ?: error("Dates look like 2026-12-19 or 2026-12-19T09:30.")
            val (day, hm, sec) = local.destructured
            val time = LocalTime.parse(hm + sec.ifEmpty { ":00" })
            if (time == LocalTime.MIDNIGHT) return LocalDate.parse(day).toString()
            return LocalDate.parse(day).atTime(time).atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME).replace("+00:00", "Z")
        }

        private fun dateText(d: Date): String {
            val i: Instant = d.toInstant()
            val z = i.atZone(ZoneOffset.UTC)
            return if (z.toLocalTime() == LocalTime.MIDNIGHT) z.toLocalDate().toString() else i.toString()
        }
    }
}
