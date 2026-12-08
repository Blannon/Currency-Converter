package com.blannonnetwork.monitorate.site.web

import com.blannonnetwork.monitorate.site.SiteProperties
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.time.Instant
import javax.imageio.ImageIO

/**
 * Makes the site an installable, offline-capable Progressive Web App: manifest, app icons and a service worker
 * whose cache name changes with every build, so visitors get fresh rates after each daily rebuild.
 */
@RestController
class PwaController(private val site: SiteProperties, private val pages: SiteController) {
    private val version = Instant.now().epochSecond.toString()

    @GetMapping("/site.webmanifest", produces = ["application/manifest+json"])
    fun manifest() = """{"name":"MonitoRate: what you really get","short_name":"MonitoRate",""" +
        """"description":"Offline currency converter and true-cost calculator.",""" +
        """"id":"${site.href()}","start_url":"${site.href()}","scope":"${site.href()}","display":"standalone",""" +
        """"background_color":"#FFF8F3","theme_color":"#FF6D00","categories":["finance","travel","utilities"],""" +
        """"icons":[{"src":"${site.href("icon-192.png")}","sizes":"192x192","type":"image/png"},""" +
        """{"src":"${site.href("icon-512.png")}","sizes":"512x512","type":"image/png"},""" +
        """{"src":"${site.href("icon-maskable.png")}","sizes":"512x512","type":"image/png","purpose":"maskable"}],""" +
        """"related_applications":[{"platform":"play","url":"${site.playUrl}","id":"com.blannonnetwork.currencyconveter"}]}"""

    @GetMapping("/sw.js")
    fun serviceWorker(): ResponseEntity<String> {
        // Only the core pages: the thousands of pair and amount pages are cached as they're visited.
        val core = pages.publicPaths().filter { it.count { c -> c == '/' } <= 1 && !Regex("[a-z]{3}-to-[a-z]{3}/").matches(it) }
        val precache = (core + listOf("404.html", "assets/site.js", "assets/fonts/space-grotesk.woff2", "assets/fonts/inter.woff2", "favicon.svg", "icon-192.png"))
            .joinToString(",") { "\"${site.href(it)}\"" }
        val js = """
            const CACHE = "mr-$version";
            const PRECACHE = [$precache];
            self.addEventListener("install", e => {
              e.waitUntil(caches.open(CACHE).then(c => c.addAll(PRECACHE)).then(() => self.skipWaiting()));
            });
            self.addEventListener("activate", e => {
              e.waitUntil(caches.keys()
                .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
                .then(() => self.clients.claim()));
            });
            self.addEventListener("fetch", e => {
              const req = e.request;
              if (req.method !== "GET" || new URL(req.url).origin !== location.origin) return;
              if (req.mode === "navigate") {
                // Pages: fresh from the network when online, from the cache when offline.
                e.respondWith(fetch(req).then(res => {
                  const copy = res.clone(); caches.open(CACHE).then(c => c.put(req, copy)); return res;
                }).catch(() => caches.match(req).then(hit => hit || caches.match("${site.href("404.html")}"))));
                return;
              }
              e.respondWith(caches.match(req).then(hit => hit || fetch(req).then(res => {
                if (res.ok) { const copy = res.clone(); caches.open(CACHE).then(c => c.put(req, copy)); }
                return res;
              })));
            });
        """.trimIndent()
        return ResponseEntity.ok().cacheControl(CacheControl.noCache())
            .contentType(MediaType("text", "javascript", Charsets.UTF_8)).body(js)
    }

    @GetMapping("/icon-192.png")
    fun icon192() = png(icon(192, maskable = false))

    @GetMapping("/icon-512.png")
    fun icon512() = png(icon(512, maskable = false))

    @GetMapping("/icon-maskable.png")
    fun iconMaskable() = png(icon(512, maskable = true))

    private fun png(bytes: ByteArray) = ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(bytes)

    /** The app mark: white rising line on brand orange. Maskable icons keep the mark inside the safe zone. */
    private fun icon(size: Int, maskable: Boolean): ByteArray {
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.color = Color(0xFF6D00)
        val s = size.toDouble()
        if (maskable) g.fillRect(0, 0, size, size) else g.fill(RoundRectangle2D.Double(0.0, 0.0, s, s, s * .3, s * .3))
        val k = if (maskable) s / 34 * .7 else s / 34
        val o = if (maskable) s * .15 else 0.0
        g.color = Color.WHITE
        g.stroke = BasicStroke((3 * k).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Path2D.Double().apply { moveTo(o + 7 * k, o + 23 * k); lineTo(o + 14 * k, o + 16 * k); lineTo(o + 19 * k, o + 21 * k); lineTo(o + 27 * k, o + 12 * k) })
        g.draw(Path2D.Double().apply { moveTo(o + 21 * k, o + 12 * k); lineTo(o + 27 * k, o + 12 * k); lineTo(o + 27 * k, o + 18 * k) })
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(img, "png", it) }.toByteArray()
    }
}
