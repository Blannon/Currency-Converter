package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.blog.Blog
import com.blannonnetwork.monitorate.site.studio.Draft
import com.blannonnetwork.monitorate.site.studio.Passwords
import com.blannonnetwork.monitorate.site.studio.PostFiles
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.mock.web.MockHttpSession
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.post
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Studio is off by default: nothing answers, so the public build and the static export never include it. */
@SpringBootTest
@AutoConfigureMockMvc
class StudioOffTest(@param:Autowired private val mvc: MockMvc) {
    @Test
    fun `studio is not there unless switched on`() {
        mvc.get("/admin/").andExpect { status { isNotFound() } }
        mvc.get("/admin/studio.js").andExpect { status { isNotFound() } }
        mvc.get("/admin/api/posts").andExpect { status { isNotFound() } }
        mvc.post("/admin/login") { param("password", "anything") }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `passwords are hashed and checked`() {
        val hash = Passwords.hash("correct horse battery", 1000)
        assertTrue(hash.startsWith("pbkdf2$1000$"))
        assertFalse(hash.contains("correct"))
        assertTrue(Passwords.matches("correct horse battery", hash))
        assertFalse(Passwords.matches("wrong horse battery", hash))
        assertFalse(Passwords.matches("x", "not-a-hash"))
    }
}

/** Studio switched on, writing to a scratch copy of the content folder. */
@SpringBootTest
@AutoConfigureMockMvc
class StudioOnTest(
    @param:Autowired private val mvc: MockMvc,
    @param:Autowired private val files: PostFiles,
    @param:Autowired private val blog: Blog,
) {
    companion object {
        private val content: File = File("build/studio-test-content").apply {
            deleteRecursively()
            File("content").copyRecursively(this)
        }

        @JvmStatic
        @DynamicPropertySource
        fun props(r: DynamicPropertyRegistry) {
            r.add("studio.enabled") { "true" }
            r.add("studio.password-hash") { Passwords.hash("test-password-123", 1000) }
            r.add("studio.git-publish") { "false" }
            r.add("site.content-dir") { content.path }
        }
    }

    private fun signIn(): Pair<MockHttpSession, String> {
        val result = mvc.post("/admin/login") { param("password", "test-password-123") }
            .andExpect { status { is3xxRedirection() } }.andReturn()
        val session = result.request.getSession(false) as MockHttpSession
        val page = mvc.get("/admin/") { this.session = session }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(page)!!.groupValues[1]
        return session to csrf
    }

    @Test
    fun `sign in is required and wrong passwords are refused`() {
        val login = mvc.get("/admin/").andExpect { status { isOk() } }.andReturn().response
        assertTrue(login.contentAsString.contains("type=\"password\""))
        assertEquals("noindex, nofollow", login.getHeader("X-Robots-Tag"))
        mvc.post("/admin/login") { param("password", "nope") }
            .andExpect { status { is3xxRedirection() }; header { string("Location", "/Currency-Converter/admin/?error=wrong") } }
        mvc.get("/admin/api/posts").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `writes need the page's token`() {
        val (session, _) = signIn()
        mvc.get("/admin/api/posts") { this.session = session }.andExpect { status { isOk() } }
        mvc.post("/admin/api/posts?action=draft") {
            this.session = session
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content = """{"title":"Sneaky"}"""
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `draft stays private, publishing puts it on the site, delete removes it`() {
        val (session, csrf) = signIn()
        fun save(action: String, json: String) = mvc.post("/admin/api/posts?action=$action") {
            this.session = session
            header("X-CSRF-Token", csrf)
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content = json
        }.andReturn().response

        val draft = save(
            "draft",
            """{"title":"Studio test post","description":"A post written in MonitoRate Studio to check drafts stay private until published.",
               "date":"2026-12-01","body":"Hello **world**.\n\n## A heading\n\n- one\n- two\n"}""",
        )
        assertEquals(200, draft.status, draft.contentAsString)
        assertTrue(draft.contentAsString.contains("\"status\":\"draft\""))
        val file = File(content, "blog/2026-12-01-studio-test-post.md")
        assertTrue(file.readText().contains("draft: true"))
        mvc.get("/blog/studio-test-post/").andExpect { status { isNotFound() } }

        val noTopic = save("publish", """{"file":"2026-12-01-studio-test-post.md","title":"Studio test post","date":"2026-12-01","body":"x"}""")
        assertEquals(400, noTopic.status, "an English post needs an audience before it's published")

        val published = save(
            "publish",
            """{"file":"2026-12-01-studio-test-post.md","title":"Studio test post","topics":["travel"],
               "description":"A post written in MonitoRate Studio to check drafts stay private until published.",
               "date":"2026-12-01","body":"Hello **world**.\n\n## A heading\n"}""",
        )
        assertEquals(200, published.status, published.contentAsString)
        assertTrue(published.contentAsString.contains("\"status\":\"published\""))
        val page = mvc.get("/blog/studio-test-post/").andExpect { status { isOk() } }.andReturn().response.contentAsString
        assertTrue(page.contains("<strong>world</strong>"))

        val preview = mvc.post("/admin/preview") {
            this.session = session
            param("csrf", csrf)
            param("post", """{"title":"Unsaved change","topics":["travel"],"description":"d","date":"2026-12-01","body":"New *words*"}""")
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        assertTrue(preview.contains("<em>words</em>"))

        mvc.delete("/admin/api/posts/en/2026-12-01-studio-test-post.md") { this.session = session; header("X-CSRF-Token", csrf) }
            .andExpect { status { isOk() } }
        assertFalse(file.exists())
        mvc.get("/blog/studio-test-post/").andExpect { status { isNotFound() } }
    }

    @Test
    fun `only real images can be uploaded`() {
        val (session, csrf) = signIn()
        mvc.multipart("/admin/api/images") {
            this.session = session
            header("X-CSRF-Token", csrf)
            file(MockMultipartFile("file", "evil.png", "image/png", "<script>alert(1)</script>".toByteArray()))
        }.andExpect { status { isBadRequest() } }
        val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10, 0, 0)
        val ok = mvc.multipart("/admin/api/images") {
            this.session = session
            header("X-CSRF-Token", csrf)
            file(MockMultipartFile("file", "My Photo.png", "image/png", png))
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        assertTrue(ok.contains("\"path\":\"images/my-photo.png\""))
    }

    @Test
    fun `every existing post survives a load and save unchanged in meaning`() {
        files.list().forEach { s ->
            val d = files.load(s.lang, s.file)
            val before = blog.parse(files.file(s.lang, s.file), s.lang)
            val tmp = File(content, "roundtrip/${s.file}").apply { parentFile.mkdirs() }
            tmp.writeText(files.render(d))
            val after = blog.parse(tmp, s.lang)
            assertEquals(before.copy(cover = null), after.copy(cover = null), s.file)
            assertEquals(before.cover, after.cover, s.file)
        }
    }

    @Test
    fun `dates are written the way the blog reads them`() {
        assertEquals("2026-12-19", PostFiles.normaliseDate("2026-12-19"))
        assertEquals("2026-12-19T09:30:00Z", PostFiles.normaliseDate("2026-12-19T09:30"))
        assertEquals("2026-12-19", PostFiles.normaliseDate("2026-12-19T00:00"))
        assertEquals("cash-in-japan", PostFiles.slugify("Cash in Japan!"))
        assertEquals(Draft().draft, true)
    }
}
