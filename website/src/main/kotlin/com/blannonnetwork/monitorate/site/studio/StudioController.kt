package com.blannonnetwork.monitorate.site.studio

import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.blog.Authors
import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.blog.Topic
import com.blannonnetwork.monitorate.site.views.I18n
import com.blannonnetwork.monitorate.site.web.SiteController
import jakarta.servlet.http.HttpServletRequest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.addJsonObject
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class SaveResult(val ok: Boolean, val message: String, val file: String = "", val status: String = "", val path: String = "")

/**
 * MonitoRate Studio: the site's own private writing room at /admin/, in the spirit of Substack's dashboard. One
 * password, a list of posts, a rich editor with drafts, preview, scheduling and publishing. It answers 404 to
 * everything unless `studio.enabled` is true and a password hash is set, so the public build never has it.
 */
@RestController
class StudioController(
    private val studio: StudioProperties,
    private val site: SiteProperties,
    private val files: PostFiles,
    private val git: GitPublisher,
    private val blog: Blog,
    private val authors: Authors,
    private val pages: SiteController,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val random = SecureRandom()
    private val failures = ConcurrentHashMap<String, MutableList<Long>>()
    private val markdown = listOf(TablesExtension.create()).let { ext ->
        Parser.builder().extensions(ext).build() to HtmlRenderer.builder().extensions(ext).build()
    }

    // ---- responses -------------------------------------------------------------------------------------------

    private fun respond(body: String, type: MediaType, status: HttpStatus = HttpStatus.OK, csp: Boolean = true): ResponseEntity<String> {
        val r = ResponseEntity.status(status).contentType(type)
            .header("Cache-Control", "no-store")
            .header("X-Robots-Tag", "noindex, nofollow")
            .header("X-Frame-Options", "SAMEORIGIN")
            .header("Referrer-Policy", "same-origin")
            .header("X-Content-Type-Options", "nosniff")
        if (csp) {
            r.header(
                "Content-Security-Policy",
                "default-src 'self'; img-src 'self' https: data: blob:; style-src 'self'; script-src 'self'; " +
                    "connect-src 'self'; frame-src 'self'; frame-ancestors 'self'; form-action 'self'; base-uri 'none'",
            )
        }
        return r.body(body)
    }

    private fun html(body: String, status: HttpStatus = HttpStatus.OK) = respond(body, MediaType("text", "html", Charsets.UTF_8), status)
    private fun jsonOk(body: String, status: HttpStatus = HttpStatus.OK) = respond(body, MediaType.APPLICATION_JSON, status)
    private fun fail(message: String, status: HttpStatus = HttpStatus.BAD_REQUEST) =
        jsonOk(json.encodeToString(SaveResult.serializer(), SaveResult(false, message)), status)

    private fun notFound(): ResponseEntity<String> = ResponseEntity.status(HttpStatus.NOT_FOUND).build()

    // ---- sign-in ---------------------------------------------------------------------------------------------

    private fun signedIn(req: HttpServletRequest) = req.getSession(false)?.getAttribute(USER) == true

    /** API calls need the session and the CSRF token the page was given, sent back in a header. */
    private fun allowed(req: HttpServletRequest): Boolean {
        if (!studio.active || !signedIn(req)) return false
        if (req.method == "GET") return true
        val token = req.getSession(false)?.getAttribute(CSRF) as? String ?: return false
        return java.security.MessageDigest.isEqual(token.toByteArray(), (req.getHeader("X-CSRF-Token") ?: "").toByteArray())
    }

    private fun guard(req: HttpServletRequest): ResponseEntity<String>? = when {
        !studio.active -> notFound()
        !allowed(req) -> fail("Your session ended. Reload the page and sign in again.", HttpStatus.UNAUTHORIZED)
        else -> null
    }

    @GetMapping("/admin", "/admin/")
    fun home(req: HttpServletRequest, @RequestParam(required = false) error: String?): ResponseEntity<String> {
        if (!studio.active) return notFound()
        if (!signedIn(req)) return html(StudioPages.login(site, error))
        val session = req.getSession(false)!!
        val csrf = session.getAttribute(CSRF) as String
        val config = buildJsonObject {
            put("base", site.href())
            put("csrf", csrf)
            put("gitPublish", studio.gitPublish)
            put("pushDrafts", studio.gitPushDrafts)
            putJsonArray("languages") { I18n.languages.forEach { (k, v) -> addJsonObject { put("id", k); put("label", v) } } }
            putJsonArray("topics") { Topic.entries.forEach { addJsonObject { put("id", it.id); put("label", it.label) } } }
            putJsonArray("authors") { runCatching { authors.all() }.getOrDefault(emptyList()).forEach { addJsonObject { put("name", it.name) } } }
        }
        return html(StudioPages.app(site, config.toString()))
    }

    @PostMapping("/admin/login")
    fun login(req: HttpServletRequest, @RequestParam password: String): ResponseEntity<String> {
        if (!studio.active) return notFound()
        val ip = req.remoteAddr ?: "?"
        val now = System.currentTimeMillis()
        val recent = failures.computeIfAbsent(ip) { mutableListOf() }
        synchronized(recent) { recent.removeAll { now - it > LOCKOUT_MS } }
        if (synchronized(recent) { recent.size } >= MAX_FAILURES) return redirect("admin/?error=locked")
        if (!Passwords.matches(password, studio.passwordHash)) {
            synchronized(recent) { recent += now }
            Thread.sleep(400)
            return redirect("admin/?error=wrong")
        }
        failures.remove(ip)
        req.getSession(false)?.invalidate()
        val session = req.getSession(true)
        session.maxInactiveInterval = studio.sessionHours * 3600
        session.setAttribute(USER, true)
        session.setAttribute(CSRF, Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes)))
        return redirect("admin/")
    }

    @PostMapping("/admin/logout")
    fun logout(req: HttpServletRequest): ResponseEntity<String> {
        if (!studio.active) return notFound()
        if (allowed(req) || req.getParameter("csrf") == req.getSession(false)?.getAttribute(CSRF)) req.getSession(false)?.invalidate()
        return redirect("admin/")
    }

    private fun redirect(path: String): ResponseEntity<String> =
        ResponseEntity.status(HttpStatus.SEE_OTHER).header("Location", site.href(path)).header("Cache-Control", "no-store").build()

    // ---- assets ----------------------------------------------------------------------------------------------

    @GetMapping("/admin/studio.js")
    fun script(): ResponseEntity<String> =
        if (!studio.active) notFound() else respond(asset("studio.js"), MediaType("text", "javascript", Charsets.UTF_8))

    @GetMapping("/admin/studio.css")
    fun style(): ResponseEntity<String> =
        if (!studio.active) notFound() else respond(asset("studio.css"), MediaType("text", "css", Charsets.UTF_8))

    private fun asset(name: String) = javaClass.getResource("/studio/$name")!!.readText()

    // ---- posts API -------------------------------------------------------------------------------------------

    @GetMapping("/admin/api/posts")
    fun list(req: HttpServletRequest): ResponseEntity<String> =
        guard(req) ?: jsonOk(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(PostSummary.serializer()), files.list()))

    @GetMapping("/admin/api/posts/{lang}/{file}")
    fun load(req: HttpServletRequest, @PathVariable lang: String, @PathVariable file: String): ResponseEntity<String> {
        guard(req)?.let { return it }
        return try {
            val d = files.load(lang, file)
            val (parser, renderer) = markdown
            val out = buildJsonObject {
                put("post", json.encodeToJsonElement(Draft.serializer(), d))
                put("html", renderer.render(parser.parse(d.body)))
            }
            jsonOk(out.toString())
        } catch (e: IllegalArgumentException) {
            fail(e.message ?: "Couldn't open the post.", HttpStatus.NOT_FOUND)
        }
    }

    /** action: draft (save, not public), publish (public now or on its date), unpublish (back to draft). */
    @PostMapping("/admin/api/posts", consumes = ["application/json"])
    fun save(req: HttpServletRequest, @RequestParam action: String, @RequestBody body: String): ResponseEntity<String> {
        guard(req)?.let { return it }
        val draft = try {
            json.decodeFromString(Draft.serializer(), body)
        } catch (_: Exception) {
            return fail("The editor sent something Studio couldn't read.")
        }.copy(draft = action != "publish")
        if (action !in listOf("draft", "publish", "unpublish")) return fail("Unknown action.")
        val wasPublic = draft.file.isNotBlank() && runCatching { !files.load(draft.lang, draft.file).draft }.getOrDefault(false)
        val (saved, replaced) = try {
            files.save(draft)
        } catch (e: IllegalArgumentException) {
            return fail(e.message ?: "Couldn't save.")
        } catch (e: IllegalStateException) {
            return fail(e.message ?: "Couldn't save.")
        }
        val summary = files.list().first { it.file == saved.name && it.lang == draft.lang }
        val push = action == "publish" || wasPublic || studio.gitPushDrafts
        val gitResult = if (push) {
            val verb = when { action == "publish" -> "Publish"; wasPublic -> "Unpublish"; else -> "Draft" }
            git.publish(listOfNotNull(saved, replaced) + images(draft), "$verb: ${draft.title.trim()}")
        } else {
            GitPublisher.Result(true, "Draft saved. Only you can see it.")
        }
        val message = when {
            action == "publish" && summary.status == "scheduled" && gitResult.ok -> "Scheduled for ${summary.date.take(10)}. " + gitResult.message
            else -> gitResult.message
        }
        return jsonOk(json.encodeToString(SaveResult.serializer(), SaveResult(gitResult.ok, message, saved.name, summary.status, summary.path)))
    }

    @DeleteMapping("/admin/api/posts/{lang}/{file}")
    fun delete(req: HttpServletRequest, @PathVariable lang: String, @PathVariable file: String): ResponseEntity<String> {
        guard(req)?.let { return it }
        val f = try { files.file(lang, file) } catch (e: IllegalArgumentException) { return fail(e.message ?: "") }
        if (!f.isFile) return fail("No such post.", HttpStatus.NOT_FOUND)
        val title = runCatching { files.load(lang, file).title }.getOrDefault(file)
        f.delete()
        val r = git.publish(listOf(f), "Delete: $title")
        return jsonOk(json.encodeToString(SaveResult.serializer(), SaveResult(r.ok, if (r.ok) "Deleted. " + r.message else r.message)))
    }

    /** Images uploaded with a post, saved to content/blog/images so they're committed with it. */
    @PostMapping("/admin/api/images")
    fun upload(req: HttpServletRequest, @RequestParam("file") upload: MultipartFile): ResponseEntity<String> {
        guard(req)?.let { return it }
        val bytes = upload.bytes
        if (bytes.size > MAX_IMAGE) return fail("Images can be up to 8 MB.")
        val ext = imageType(bytes) ?: return fail("Use a JPG, PNG, WebP or GIF image.")
        val base = PostFiles.slugify(upload.originalFilename?.substringBeforeLast('.').orEmpty()).ifEmpty { "image" }.take(60)
        val dir = File(blog.dir, "images").also { it.mkdirs() }
        var name = "$base.$ext"
        var n = 2
        while (File(dir, name).exists()) name = "$base-${n++}.$ext"
        File(dir, name).writeBytes(bytes)
        val out = buildJsonObject {
            put("ok", true)
            put("path", "images/$name")
            put("url", site.href("blog/images/$name"))
        }
        return jsonOk(out.toString())
    }

    /** Markdown to editor HTML, for switching back from the Markdown view and restoring unsaved work. */
    @PostMapping("/admin/api/render", consumes = ["application/json"])
    fun render(req: HttpServletRequest, @RequestBody body: String): ResponseEntity<String> {
        guard(req)?.let { return it }
        val md = runCatching { json.parseToJsonElement(body).jsonObject["markdown"]?.jsonPrimitive?.content }.getOrNull()
            ?: return fail("Nothing to show.")
        val (parser, renderer) = markdown
        return jsonOk(buildJsonObject { put("html", renderer.render(parser.parse(md))) }.toString())
    }

    /**
     * The post exactly as the public site will show it, from what's in the editor right now (saved or not), so a
     * change to a live post can be checked before anyone sees it. Posted from a form so it opens in its own tab.
     */
    @PostMapping("/admin/preview")
    fun preview(req: HttpServletRequest, @RequestParam csrf: String, @RequestParam post: String): ResponseEntity<String> {
        if (!studio.active) return notFound()
        val token = req.getSession(false)?.getAttribute(CSRF) as? String
        if (!signedIn(req) || token == null || !java.security.MessageDigest.isEqual(token.toByteArray(), csrf.toByteArray())) return redirect("admin/")
        val tmp = java.nio.file.Files.createTempDirectory("studio-preview").toFile()
        return try {
            val d = json.decodeFromString(Draft.serializer(), post)
            val date = runCatching { PostFiles.normaliseDate(d.date.ifBlank { java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString() }) }
                .getOrDefault(java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString())
            val slug = PostFiles.slugify(d.slug.ifBlank { d.title }).ifEmpty { "preview" }
            val f = File(tmp, "${date.take(10)}-$slug.md")
            f.writeText(files.render(d.copy(date = date, translationOf = d.translationOf.ifBlank { slug })))
            val p = blog.parse(f, d.lang)
            val more = blog.related(p, blog.postsIn(d.lang) + blog.posts())
            respond(pages.pages.blogPost(p, more, ads = false), MediaType("text", "html", Charsets.UTF_8), csp = false)
        } catch (e: Exception) {
            html(StudioPages.message(site, "Preview isn't available", e.message?.substringAfter(": ") ?: "The post couldn't be read."), HttpStatus.BAD_REQUEST)
        } finally {
            tmp.deleteRecursively()
        }
    }

    /** Uploaded images a post uses (cover and body), so publishing commits them along with the post. */
    private fun images(d: Draft): List<File> {
        val dir = File(blog.dir, "images")
        val names = (Regex("""(?:^|[("\s])images/([A-Za-z0-9._-]+)""").findAll(d.body).map { it.groupValues[1] } +
            listOfNotNull(d.cover.takeIf { it.startsWith("images/") }?.removePrefix("images/"))).toSet()
        return names.map { File(dir, it) }.filter { it.isFile && it.parentFile == dir }
    }

    private fun imageType(b: ByteArray): String? = when {
        b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte() -> "jpg"
        b.size > 8 && b[0] == 0x89.toByte() && String(b, 1, 3) == "PNG" -> "png"
        b.size > 12 && String(b, 0, 4) == "RIFF" && String(b, 8, 4) == "WEBP" -> "webp"
        b.size > 6 && String(b, 0, 4) == "GIF8" -> "gif"
        else -> null
    }

    companion object {
        private const val USER = "studio.user"
        private const val CSRF = "studio.csrf"
        private const val MAX_FAILURES = 5
        private const val LOCKOUT_MS = 15 * 60 * 1000L
        private const val MAX_IMAGE = 8 * 1024 * 1024
    }
}
