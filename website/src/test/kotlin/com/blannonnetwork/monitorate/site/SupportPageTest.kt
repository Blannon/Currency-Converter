package com.blannonnetwork.monitorate.site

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

private fun MockMvc.ok(path: String): String =
    get(path).andExpect { status { isOk() } }.andReturn().response.contentAsString

/** With no PayPal button id (the default), there is no support page and nothing links to one. */
@SpringBootTest
@AutoConfigureMockMvc
class SupportPageOffTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val controller: SiteController) {
    @Test
    fun `no button id means no support page`() {
        mvc.get("/support/").andExpect { status { isNotFound() } }
        assertFalse(mvc.ok("/").contains("/support/"))
        assertFalse(controller.publicPaths().contains("support/"))
        assertTrue(controller.hiddenPaths().isEmpty())
        assertFalse(mvc.ok("/privacy.html").contains("PayPal Privacy Statement"))
    }
}

/** Sandbox: a hidden, noindex test page that posts to PayPal's sandbox. */
@SpringBootTest(properties = ["site.paypal-donate-button-id=TESTBUTTON123", "site.paypal-sandbox=true"])
@AutoConfigureMockMvc
class SupportPageSandboxTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val controller: SiteController) {
    @Test
    fun `sandbox page is hidden and uses PayPal's sandbox`() {
        val html = mvc.ok("/support/")
        assertTrue(html.contains("""action="https://www.sandbox.paypal.com/donate""""))
        assertTrue(html.contains("""name="hosted_button_id" value="TESTBUTTON123""""))
        assertTrue(html.contains("""<meta name="robots" content="noindex">"""))
        assertTrue(html.contains("Test mode."))
        assertEquals(1, Regex("<h1[ >]").findAll(html).count())
        assertFalse(mvc.ok("/").contains("/support/"), "not linked while testing")
        assertFalse(controller.publicPaths().contains("support/"), "not in the sitemap while testing")
        assertEquals(listOf("support/"), controller.hiddenPaths(), "still exported so it can be tested on the site")
        assertFalse(html.contains("paypalobjects.com") || html.contains("paypal.com/sdk"), "no PayPal script on the page")
    }
}

/** Live: real payments, linked from the footer, indexed and in the sitemap. */
@SpringBootTest(properties = ["site.paypal-donate-button-id=LIVEBUTTON456", "site.paypal-sandbox=false"])
@AutoConfigureMockMvc
class SupportPageLiveTest(@param:Autowired private val mvc: MockMvc, @param:Autowired private val controller: SiteController) {
    @Test
    fun `live page posts to PayPal and is public`() {
        val html = mvc.ok("/support/")
        assertTrue(html.contains("""action="https://www.paypal.com/donate""""))
        assertFalse(html.contains("sandbox"))
        assertFalse(html.contains("noindex"))
        assertTrue(mvc.ok("/").contains("/Currency-Converter/support/"), "footer link")
        assertTrue(mvc.ok("/about/").contains("/Currency-Converter/support/"), "about page mentions support")
        assertTrue(mvc.ok("/privacy.html").contains("PayPal Privacy Statement"))
        assertTrue(controller.publicPaths().contains("support/"))
        assertTrue(mvc.ok("/sitemap.xml").contains("/Currency-Converter/support/</loc>"))
    }
}

/** Without a hosted button, the form names the account by its merchant id. */
@SpringBootTest(properties = ["site.paypal-merchant-id=MERCHANT789", "site.paypal-sandbox=true"])
@AutoConfigureMockMvc
class SupportPageMerchantIdTest(@param:Autowired private val mvc: MockMvc) {
    @Test
    fun `merchant id form posts to the sandbox`() {
        val html = mvc.ok("/support/")
        assertTrue(html.contains("""action="https://www.sandbox.paypal.com/donate""""))
        assertTrue(html.contains("""name="business" value="MERCHANT789""""))
        assertTrue(html.contains("""name="currency_code" value="USD""""))
        assertFalse(html.contains("hosted_button_id"))
    }
}
