plugins {
    kotlin("jvm") version "2.3.21"
    kotlin("plugin.spring") version "2.3.21"
    kotlin("plugin.serialization") version "2.3.21"
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.blannonnetwork.monitorate"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
    compilerOptions { allWarningsAsErrors.set(true) }
}

val ktorVersion = "3.6.2"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlinx:kotlinx-html-jvm:0.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    // Blog: Markdown posts with front matter, written in Pages CMS or any editor.
    implementation("org.commonmark:commonmark:0.33.0")
    implementation("org.commonmark:commonmark-ext-gfm-tables:0.33.0")
    implementation("org.yaml:snakeyaml")
    // Ktor client: fetches the day's rates while building and crawls the running site to export it.
    implementation("io.ktor:ktor-client-cio:$ktorVersion")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-webmvc-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // The suite renders every page (3,000+) in one JVM; Gradle's default 512 MB test heap runs out.
    maxHeapSize = "1g"
}

/** Renders every page to static files in build/site, ready for GitHub Pages. */
val exportSite by tasks.registering(JavaExec::class) {
    group = "website"
    description = "Pre-renders the site to build/site"
    dependsOn(tasks.classes)
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.blannonnetwork.monitorate.site.export.StaticExporterKt")
    args(layout.buildDirectory.dir("site").get().asFile.absolutePath)
}
