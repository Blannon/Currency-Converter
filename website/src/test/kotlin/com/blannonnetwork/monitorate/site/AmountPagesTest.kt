package com.blannonnetwork.monitorate.site

import com.blannonnetwork.monitorate.site.content.AmountPages
import com.blannonnetwork.monitorate.site.content.Markets
import com.blannonnetwork.monitorate.site.web.SiteController
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NOINDEX = """<meta name="robots" content="noindex">"""

private fun MockMvc.html(path: String): String =
    get(path).andExpect { status { isOk() } }.andReturn().response.contentAsString

private val everyAmountPage get() = Markets.all.flatMap { m -> Markets.amounts(m.from).map(m::amountPath) }

private fun locs(xml: String) = Regex("<loc>https://blannon\\.github\\.io/Currency-Converter/([^<]*)</loc>").findAll(xml).map { it.groupValues[1] }.toSet()

/** The default: only the amount pages on the keep list stay in search engines. */
@SpringBootTest
@AutoConfigureMockMvc
class AmountPagesTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val controller: SiteController) {
    @Test
    fun `the list names real amount pages`() {
        assertTrue(AmountPages.kept.isNotEmpty(), "the list is empty")
        assertEquals(emptySet(), AmountPages.kept - everyAmountPage.toSet(), "not amount pages of this site")
    }

    @Test
    fun `kept pages stay listed, the others are noindex and out of the sitemap`() {
        val listed = locs(mvc.html("/sitemap.xml"))
        val quiet = controller.quietPaths()
        assertEquals(AmountPages.kept, everyAmountPage.filter { it in listed }.toSet())
        assertEquals(everyAmountPage.size, quiet.size + AmountPages.kept.size)
        assertTrue(quiet.none { it in listed })
        AmountPages.kept.forEach { assertFalse(mvc.html("/$it").contains(NOINDEX), it) }
        // Every 50th page is enough: they all come from one template.
        quiet.filterIndexed { i, _ -> i % 50 == 0 }.forEach { assertTrue(mvc.html("/$it").contains(NOINDEX), it) }
    }

    @Test
    fun `the main page of every pair stays in search engines`() {
        Markets.all.filterIndexed { i, _ -> i % 10 == 0 }.forEach { assertFalse(mvc.html("/${it.path}").contains(NOINDEX), it.slug) }
    }
}

/** The way back: one setting lists every amount page again. */
@SpringBootTest(properties = ["site.hide-quiet-amount-pages=false"])
@AutoConfigureMockMvc
class AmountPagesAllListedTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val controller: SiteController) {
    @Test
    fun `switching the setting off lists every amount page`() {
        assertTrue(controller.quietPaths().isEmpty())
        assertTrue(locs(mvc.html("/sitemap.xml")).containsAll(everyAmountPage))
        assertFalse(mvc.html("/${everyAmountPage.first { it !in AmountPages.kept }}").contains(NOINDEX))
    }
}
