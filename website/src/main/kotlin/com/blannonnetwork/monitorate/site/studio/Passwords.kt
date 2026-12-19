package com.blannonnetwork.monitorate.site.studio

import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Password hashing with PBKDF2-HMAC-SHA256, built into Java, so Studio needs no extra library. */
object Passwords {
    private const val ITERATIONS = 310_000
    private val b64 = Base64.getEncoder().withoutPadding()

    fun hash(password: String, iterations: Int = ITERATIONS): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "pbkdf2$" + iterations + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(derive(password, salt, iterations))
    }

    fun matches(password: String, stored: String): Boolean {
        val parts = stored.trim().split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { Base64.getDecoder().decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { Base64.getDecoder().decode(parts[3]) }.getOrNull() ?: return false
        return MessageDigest.isEqual(derive(password, salt, iterations), expected)
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

/**
 * `./gradlew studioPassword`: asks for a password and writes website/studio.properties (git-ignored) with its hash,
 * so `./gradlew studio` starts the editor. Run it again to change the password.
 */
fun main(args: Array<String>) {
    val file = File(args.firstOrNull() ?: "studio.properties")
    val console = System.console()
    fun ask(prompt: String): String =
        console?.readPassword(prompt)?.let(::String) ?: run { print(prompt); System.out.flush(); readlnOrNull().orEmpty() }
    val password = ask("Choose a Studio password (at least 12 characters): ")
    require(password.length >= 12) { "Use at least 12 characters." }
    require(ask("Type it again: ") == password) { "The two passwords don't match." }
    val old = if (file.exists()) file.readLines().filterNot { it.startsWith("studio.password-hash=") } else emptyList()
    val keep = old.ifEmpty {
        listOf(
            "# MonitoRate Studio settings for this computer. Never commit this file.",
            "studio.enabled=true",
            "# Publish commits the post and pushes it to GitHub, which rebuilds the live site in about two minutes.",
            "studio.git-publish=true",
            "studio.git-push-drafts=false",
        )
    }
    file.writeText((keep + "studio.password-hash=${Passwords.hash(password)}").joinToString("\n") + "\n")
    println("Saved to ${file.absolutePath}. Start Studio with: ./gradlew studio")
}
