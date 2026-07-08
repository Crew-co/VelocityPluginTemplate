package com.example.template.update

import org.slf4j.Logger
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Checks a GitHub repository's latest release against the running version.
 *
 * Runs entirely off the main thread (the JDK HTTP client uses its own executor).
 * Enable it via `updater.enabled` in config. Results are read by
 * [com.example.template.listener.impl.UpdateNotifyListener].
 *
 * It reads only the release *tag* from the API response — a single, simple field
 * — with a small regex, and builds the release link itself, so no JSON library is
 * needed. GitHub's unauthenticated API allows ~60 requests/hour per IP, which is
 * plenty for a once-per-startup check.
 */
class UpdateChecker(
    private val logger: Logger,
    private val currentVersion: String,
    private val repository: String,
) {
    @Volatile
    var updateAvailable: Boolean = false
        private set

    @Volatile
    var latestVersion: String? = null
        private set

    /** Link to the latest release page (GitHub redirects this to the newest one). */
    val releaseUrl: String
        get() = "https://github.com/$repository/releases/latest"

    private val client: HttpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()

    private val tagPattern = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")

    /** Fire the check asynchronously. Safe to call once on startup. */
    fun checkAsync() {
        if (!repository.contains("/") || repository.startsWith("YourName/")) {
            logger.warn(
                "Updater is enabled but 'updater.repository' isn't set to a real owner/repo — skipping.",
            )
            return
        }

        val request =
            HttpRequest.newBuilder()
                .uri(URI.create("https://api.github.com/repos/$repository/releases/latest"))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "velocity-plugin-template-updater")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build()

        client
            .sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenAccept { response -> handle(response) }
            .exceptionally { error ->
                logger.warn("Update check failed: {}", error.message)
                null
            }
    }

    private fun handle(response: HttpResponse<String>) {
        when (response.statusCode()) {
            200 -> Unit
            404 -> {
                logger.warn("Update check: no releases found for '{}' (or the repo is private).", repository)
                return
            }
            403 -> {
                logger.warn("Update check: GitHub rate limit reached — try again later.")
                return
            }
            else -> {
                logger.warn("Update check: unexpected HTTP {} from GitHub.", response.statusCode())
                return
            }
        }

        val tag = tagPattern.find(response.body())?.groupValues?.get(1)
        if (tag == null) {
            logger.warn("Update check: couldn't read the release tag from GitHub's response.")
            return
        }

        val latest = tag.removePrefix("v")
        latestVersion = latest

        if (isNewer(latest, currentVersion)) {
            updateAvailable = true
            logger.info(
                "An update is available: {} (running {}). Download: {}",
                latest,
                currentVersion,
                releaseUrl,
            )
        } else {
            logger.info("You're on the latest version ({}).", currentVersion)
        }
    }

    /** True if [remote] is a higher version than [local], compared segment by segment. */
    private fun isNewer(
        remote: String,
        local: String,
    ): Boolean {
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    /** "v1.10.2-SNAPSHOT" -> [1, 10, 2]; ignores non-numeric suffixes. */
    private fun parts(version: String): List<Int> =
        version
            .trim()
            .removePrefix("v")
            .split('.', '-', '+')
            .mapNotNull { segment -> segment.takeWhile(Char::isDigit).toIntOrNull() }
}
