package com.blannonnetwork.monitorate.site.export

import com.blannonnetwork.monitorate.site.SiteApplication
import com.blannonnetwork.monitorate.site.SiteProperties
import com.blannonnetwork.monitorate.site.web.SiteController
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import java.io.File
import kotlin.system.exitProcess

/**
 * Starts the Spring Boot site on a free port, crawls it with the Ktor client from the home page and the known
 * pages, and writes every page and asset it reaches to the output folder. Any broken internal link fails the build.
 */
fun main(args: Array<String>) {
    System.setProperty("java.awt.headless", "true")
    val out = File(args.firstOrNull() ?: "build/site")
    out.deleteRecursively()
    out.mkdirs()

    val ctx = SpringApplicationBuilder(SiteApplication::class.java).properties("server.port=0").run()
    val failures = mutableListOf<String>()
    try {
        val site = ctx.getBean(SiteProperties::class.java)
        val port = ctx.environment.getRequiredProperty("local.server.port")
        val origin = "http://localhost:$port"
        val assets = PathMatchingResourcePatternResolver().getResources("classpath:/static/**/*.*")
            .mapNotNull { it.url.toString().substringAfter("/static/", "").ifEmpty { null } }
        val controller = ctx.getBean(SiteController::class.java)
        val seeds = controller.publicPaths() + controller.quietPaths() + controller.hiddenPaths() +
            com.blannonnetwork.monitorate.site.blog.Topic.entries.map { it.feed } +
            listOf("404.html", "blog/feed.xml", "news/feed.xml", "news-sitemap.xml", "llms.txt", "sitemap.xml", "robots.txt", "site.webmanifest", "og.png", "sw.js", "icon-192.png", "icon-512.png", "icon-maskable.png") + assets

        val queue = ArrayDeque(seeds)
        val seen = seeds.toMutableSet()
        HttpClient(CIO) { expectSuccess = false }.use { client ->
            runBlocking {
                while (queue.isNotEmpty()) {
                    val path = queue.removeFirst()
                    val response = client.get(origin + site.href(path))
                    if (response.status != HttpStatusCode.OK) {
                        failures += "${response.status.value} ${site.href(path)}"
                        continue
                    }
                    val bytes = response.bodyAsBytes()
                    val file = File(out, if (path.isEmpty() || path.endsWith("/")) path + "index.html" else path)
                    file.parentFile.mkdirs()
                    file.writeBytes(bytes)
                    if (file.name.endsWith(".html")) {
                        links(String(bytes), site.basePath).filter { seen.add(it) }.forEach(queue::addLast)
                    }
                }
            }
        }
        File(out, ".nojekyll").writeText("")
        println("Exported ${seen.size - failures.size} files to ${out.absolutePath}")
    } finally {
        ctx.close()
    }
    if (failures.isNotEmpty()) {
        System.err.println("Broken links:\n" + failures.joinToString("\n"))
        exitProcess(1)
    }
    exitProcess(0)
}

/** Internal href/src targets of a page, relative to the site root, without fragments or queries. */
internal fun links(html: String, basePath: String): List<String> =
    Regex("""(?:href|src)="([^"]+)"""").findAll(html)
        .map { it.groupValues[1].substringBefore('#').substringBefore('?') }
        .filter { it.startsWith("$basePath/") }
        .map { it.removePrefix("$basePath/") }
        .distinct()
        .toList()
