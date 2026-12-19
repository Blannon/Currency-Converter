package com.blannonnetwork.monitorate.site.studio

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * MonitoRate Studio, the site's own private editor at /admin/. Off unless switched on, so the public build and the
 * static export never contain it. `./gradlew studioPassword` writes these settings to the git-ignored
 * website/studio.properties; on a server, set them as environment variables (STUDIO_ENABLED, STUDIO_PASSWORD_HASH...).
 */
@ConfigurationProperties("studio")
data class StudioProperties(
    val enabled: Boolean = false,
    /** PBKDF2 hash of the password (`pbkdf2$iterations$salt$hash`), never the password itself. */
    val passwordHash: String = "",
    /** After Publish, Unpublish or Delete: commit the changed files and push, so GitHub Actions rebuilds the site. */
    val gitPublish: Boolean = false,
    /** Also commit and push drafts. Off: drafts stay only on this computer or server until published. */
    val gitPushDrafts: Boolean = false,
    /** Branch the site is built from. Studio refuses to commit if the folder is on another branch. */
    val gitBranch: String = "master",
    val gitRemote: String = "origin",
    /** Signed-in session length in hours. */
    val sessionHours: Int = 12,
) {
    /** Studio answers only when it's switched on and has a password. */
    val active: Boolean get() = enabled && passwordHash.isNotBlank()
}
