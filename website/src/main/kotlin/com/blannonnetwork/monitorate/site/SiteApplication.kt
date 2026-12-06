package com.blannonnetwork.monitorate.site

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/**
 * The MonitoRate website. Spring Boot renders every page from Kotlin (kotlinx.html) while you work on it
 * (`./gradlew bootRun`), and [com.blannonnetwork.monitorate.site.export] freezes the same pages into static
 * files for GitHub Pages, so hosting costs nothing.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
class SiteApplication

fun main(args: Array<String>) {
    System.setProperty("java.awt.headless", "true")
    runApplication<SiteApplication>(*args)
}
