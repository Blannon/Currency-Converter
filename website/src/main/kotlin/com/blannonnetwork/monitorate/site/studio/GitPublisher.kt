package com.blannonnetwork.monitorate.site.studio

import org.springframework.stereotype.Service
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Commits the files Studio changed and pushes them, so the GitHub Actions website workflow rebuilds the live site.
 * Runs plain `git` with fixed arguments (never a shell), only touches the files it's given, and refuses to commit
 * when the folder is on a different branch from the one the site is built from.
 */
@Service
class GitPublisher(private val studio: StudioProperties) {

    data class Result(val ok: Boolean, val message: String)

    @Synchronized
    fun publish(files: List<File>, message: String): Result {
        if (!studio.gitPublish) return Result(true, "Saved on this computer. Git publishing is off (studio.git-publish).")
        val dir = files.firstOrNull()?.absoluteFile?.parentFile ?: return Result(true, "Nothing to publish.")
        return try {
            val root = File(git(dir, "rev-parse", "--show-toplevel").trim())
            val branch = git(root, "rev-parse", "--abbrev-ref", "HEAD").trim()
            if (branch != studio.gitBranch) {
                return Result(false, "Saved, but not published: this folder is on branch '$branch', not '${studio.gitBranch}'.")
            }
            // A deleted file only counts if git knew it; a draft that never left this computer has nothing to remove.
            val paths = files.filter { it.exists() || git(root, "ls-files", "--", it.absolutePath).isNotBlank() }
                .map { it.absoluteFile.relativeTo(root).invariantSeparatorsPath }
            if (paths.isEmpty()) return Result(true, "Nothing to publish.")
            git(root, *(arrayOf("add", "-A", "--") + paths))
            val staged = git(root, *(arrayOf("diff", "--cached", "--name-only", "--") + paths)).trim()
            if (staged.isNotEmpty()) git(root, *(arrayOf("commit", "-m", message, "--") + paths))
            git(root, "pull", "--rebase", "--autostash", studio.gitRemote, studio.gitBranch)
            git(root, "push", studio.gitRemote, "HEAD:${studio.gitBranch}")
            Result(true, if (staged.isEmpty()) "Already up to date on GitHub." else "Pushed to GitHub. The live site updates in about two minutes.")
        } catch (e: Exception) {
            Result(false, "Saved on this computer, but publishing to GitHub failed: ${e.message?.take(400)}")
        }
    }

    private fun git(dir: File, vararg args: String): String {
        val p = ProcessBuilder(listOf("git", *args)).directory(dir).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(90, TimeUnit.SECONDS)) {
            p.destroyForcibly()
            error("git ${args.first()} timed out")
        }
        if (p.exitValue() != 0) error("git ${args.first()}: ${out.trim()}")
        return out
    }
}
