import java.util.Properties

plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin")
    alias(libs.plugins.google.firebase.appdistribution)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.blannonnetwork.currencyconveter"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.blannonnetwork.currencyconveter"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.2.1"

        // AdMob ids are public, not secrets. Debug and preview builds always use Google's test ids,
        // so nobody taps a live ad while testing. Only release builds use the real MonitoRate ids.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/9214589741\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Release signing: put keystore.properties next to settings.gradle.kts (never commit it):
    //   storeFile=C:/Users/you/dev/keys/monitorate-upload.jks
    //   storePassword=...
    //   keyAlias=upload
    //   keyPassword=...
    // Without it, release builds come out unsigned (CI still builds them).
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps =
        Properties().apply {
            if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
        }
    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // Installable next to the Play Store version: different package id, so no signature clash
        // ("App not installed"). CI uploads this APK for testing.
        create("preview") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
            matchingFallbacks += listOf("debug")
        }
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Real AdMob ids (app "MonitoRate", banner unit "MonitoRate banner"). Can be overridden with
            // ADMOB_APP_ID / ADMOB_BANNER_ID in gradle.properties.
            val admobAppId = (project.findProperty("ADMOB_APP_ID") as String?) ?: "ca-app-pub-6095121837058746~9790551375"
            val admobBannerId = (project.findProperty("ADMOB_BANNER_ID") as String?) ?: "ca-app-pub-6095121837058746/8926869720"
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            // Screenshot tests render the real Compose screens with the app's fonts and strings.
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("roborazzi.record.filePathStrategy", "relativePathFromCurrentDirectory")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}
kotlin {
    jvmToolchain(17)
}
ktlint {
    android.set(true)
    outputColorName.set("RED")
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(files("$rootDir/detekt.yml"))
    baseline = file("$rootDir/detekt-baseline.xml")
}

dependencies {
    // Espresso and androidx.test need 1.2.0; without this the runtime classpath settles on 1.1.0 and the test classpath can't resolve.
    constraints {
        implementation("androidx.concurrent:concurrent-futures:1.2.0")
        androidTestImplementation("androidx.concurrent:concurrent-futures:1.2.0")
    }

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    testImplementation(libs.ktor.client.mock)
    // Screenshot tests (Robolectric + Roborazzi): PNGs of every screen, uploaded by CI.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    // Needed: the androidTest classpath doesn't inherit the BOM from implementation, so the IDE's
    // "declared multiple times" warning on this line is expected.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    // Ktor
    implementation(libs.bundles.ktor)

// Koin
    implementation(libs.bundles.koin)

// Extended Icons
    implementation(libs.androidx.material.icons.extended)

// Navigation
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

//    WorkManager (background rate checks)
    implementation(libs.androidx.work.runtime.ktx)

    // Google Play Billing for MonitoRate Pro
    implementation(libs.billing)

    // One banner ad for free users, with Google's free consent tool (GDPR/US states)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
//    glance
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.kotlinx.coroutines.android)
    testImplementation(kotlin("test"))
}
