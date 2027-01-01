package com.example.data.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val expectedSha256: String? = null,
    val versionCode: Long? = null
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data class Checking(val userInitiated: Boolean) : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class UpdateAvailable(val release: GitHubReleaseInfo) : AppUpdateState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class Downloaded(
        val release: GitHubReleaseInfo,
        val apkFile: File
    ) : AppUpdateState
    data class Error(
        val message: String,
        val release: GitHubReleaseInfo? = null,
        val userInitiated: Boolean = true
    ) : AppUpdateState
}

/**
 * Checks GitHub Releases directly inside the app (no Play Store routing) and streams
 * APK updates into cache storage with live progress updates and SHA-256 verification.
 *
 * Downloaded APKs are verified (archive integrity, package name, versionCode, and
 * signing certificate) and installed through Android's in-app PackageInstaller session.
 */
class GitHubUpdateManager(
    context: Context,
    private val githubRepo: String = DEFAULT_GITHUB_REPO
) {
    companion object {
        // Exact public GitHub repository slug hosting Deen Space releases.
        const val DEFAULT_GITHUB_REPO = "linux070/deen-space-app-"

        private val TRUSTED_GITHUB_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
        )
        private const val USER_AGENT = "DeenSpace-Android-Updater"
        private const val DOWNLOAD_BUFFER_BYTES = 16 * 1024

        fun isTrustedGitHubHttpsUrl(url: String): Boolean {
            return runCatching {
                val parsed = java.net.URI(url)
                val scheme = parsed.scheme?.lowercase(Locale.US) ?: return@runCatching false
                val host = parsed.host?.lowercase(Locale.US) ?: return@runCatching false
                scheme == "https" && (host in TRUSTED_GITHUB_HOSTS || host.endsWith(".githubusercontent.com"))
            }.getOrDefault(false)
        }

        fun extractSha256FromNotes(rawBody: String): String? {
            val match = Regex("""SHA-256[:\s\*`]*([a-fA-F0-9]{64})""").find(rawBody)
            return match?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
        }

        fun extractVersionCodeFromNotes(rawBody: String): Long? {
            val match = Regex("""Version Code[:\s\*`]*(\d+)""", RegexOption.IGNORE_CASE).find(rawBody)
            return match?.groupValues?.getOrNull(1)?.toLongOrNull()
        }

        fun computeFileSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(DOWNLOAD_BUFFER_BYTES)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    digest.update(buf, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun normalizeVersion(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .trim()
        }

        fun isReleaseNewer(
            release: GitHubReleaseInfo,
            currentVersionName: String,
            currentVersionCode: Long
        ): Boolean {
            // Prefer Android's monotonic versionCode when published on the release.
            val remoteCode = release.versionCode
            if (remoteCode != null && currentVersionCode > 0L) {
                return remoteCode > currentVersionCode
            }
            // Legacy 1.17.x releases predate the 0.10 restart and have lower versionCode.
            val remoteParts = parseNumericParts(release.tagName)
            val currentParts = parseNumericParts(currentVersionName)
            if (remoteParts.size >= 2 && currentParts.isNotEmpty() &&
                currentParts[0] == 0 && remoteParts[0] == 1 && remoteParts[1] == 17
            ) {
                return false
            }
            return isNewerVersion(release.tagName, currentVersionName)
        }

        fun isNewerVersion(remoteTagOrVersion: String, currentVersion: String): Boolean {
            val remoteParts = parseNumericParts(remoteTagOrVersion)
            val currentParts = parseNumericParts(currentVersion)
            if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseNumericParts(raw: String): List<Int> {
            val clean = normalizeVersion(raw)
            if (clean.isEmpty()) return emptyList()
            return clean.split('.')
                .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
        }

        fun cleanReleaseNotes(rawBody: String): String {
            val lines = rawBody.lines()
                .map { it.trim() }
                .filterNot { line ->
                    line.startsWith("### Verification") ||
                        line.startsWith("- **SHA-256:**") ||
                        line.startsWith("- **Version Code:**") ||
                        line.startsWith("- **File:**") ||
                        line.startsWith("SHA-256:") ||
                        line.startsWith("1. Download") ||
                        line.startsWith("2. Open the file")
                }
                .map { line ->
                    line.replace(Regex("^#+\\s*"), "")
                        .replace("**", "")
                        .replace("`", "")
                        .trim()
                }
                .filter { it.isNotEmpty() }

            return lines.take(6).joinToString("\n").ifBlank {
                "Includes stability improvements, visual refinements, and the latest updates."
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 0.1) {
                val kb = (bytes / 1024.0).coerceAtLeast(1.0)
                "${kb.toInt()} KB"
            } else {
                String.format(Locale.US, "%.1f MB", mb)
            }
        }
    }

    private val updatesDir = File(context.applicationContext.cacheDir, "updates").apply { mkdirs() }
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeDownloadCall: Call? = null

    fun getReleasesPageUrl(): String = "https://github.com/$githubRepo/releases/latest"

    suspend fun fetchLatestRelease(): Result<GitHubReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.github.com/repos/$githubRepo/releases/latest"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> error("No updates found yet.")
                    403 -> error("Update check is temporarily unavailable. Try again shortly.")
                    !in 200..299 -> error("Could not check for updates (HTTP ${response.code}).")
                }

                val body = response.body?.string().orEmpty()
                if (body.isBlank()) error("Could not read update details.")

                val json = JSONObject(body)
                val tagName = json.optString("tag_name").trim()
                val versionName = normalizeVersion(tagName).ifBlank { tagName }
                val rawHtmlUrl = json.optString("html_url")
                val htmlUrl = if (isTrustedGitHubHttpsUrl(rawHtmlUrl)) rawHtmlUrl else getReleasesPageUrl()
                val title = json.optString("name").ifBlank { "Deen Space v$versionName" }
                val rawBody = json.optString("body")
                val expectedSha256 = extractSha256FromNotes(rawBody)
                val versionCode = extractVersionCodeFromNotes(rawBody)
                val notes = cleanReleaseNotes(rawBody)

                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                var apkFileName = "Deen-Space-v$versionName.apk"
                var apkSize = 0L

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url")
                            apkFileName = name
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (apkUrl.isBlank()) {
                    error("Latest release has no APK attached yet.")
                }
                if (!isTrustedGitHubHttpsUrl(apkUrl)) {
                    error("Untrusted update download URL blocked.")
                }

                GitHubReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    title = title,
                    releaseNotes = notes,
                    htmlUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkFileName,
                    apkSizeBytes = apkSize,
                    expectedSha256 = expectedSha256,
                    versionCode = versionCode
                )
            }
        }
    }

    suspend fun downloadReleaseApk(
        release: GitHubReleaseInfo,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isTrustedGitHubHttpsUrl(release.apkDownloadUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Untrusted update download URL blocked."))
        }
        val safeName = release.apkFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").trimStart('.')
            .ifBlank { "Deen-Space-update.apk" }
        val baseCanonical = updatesDir.canonicalPath + File.separator
        val targetFile = File(updatesDir, safeName).canonicalFile
        val tempFile = File(updatesDir, "$safeName.part").canonicalFile
        if (!targetFile.path.startsWith(baseCanonical) || !tempFile.path.startsWith(baseCanonical)) {
            return@withContext Result.failure(SecurityException("Invalid update file destination."))
        }

        try {
            updatesDir.listFiles()?.forEach { old ->
                if (old.name != safeName && old.name != "$safeName.part") {
                    old.delete()
                }
            }

            if (targetFile.exists() && release.apkSizeBytes > 0L && targetFile.length() == release.apkSizeBytes) {
                val expected = release.expectedSha256
                if (expected == null || computeFileSha256(targetFile) == expected) {
                    onProgress(1f, targetFile.length(), targetFile.length())
                    return@withContext Result.success(targetFile)
                } else {
                    targetFile.delete()
                }
            }

            val request = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            val call = httpClient.newCall(request)
            activeDownloadCall = call

            call.execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code}).")
                }

                val responseBody = response.body ?: error("Empty download stream.")
                val totalBytes = responseBody.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                var downloadedBytes = 0L
                val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                var lastReportedPercent = -1

                onProgress(0f, 0L, totalBytes)

                responseBody.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val fraction = if (totalBytes > 0L) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val pct = (fraction * 100f).toInt()
                            if (pct != lastReportedPercent) {
                                lastReportedPercent = pct
                                onProgress(fraction, downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                // Verify APK integrity against release SHA-256 checksum when provided
                val expected = release.expectedSha256
                if (expected != null) {
                    val actual = computeFileSha256(targetFile)
                    if (!actual.equals(expected, ignoreCase = true)) {
                        targetFile.delete()
                        error("Downloaded APK failed integrity check (SHA-256 mismatch) and was removed.")
                    }
                }

                onProgress(1f, downloadedBytes, if (totalBytes > 0L) totalBytes else downloadedBytes)
                Result.success(targetFile)
            }
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        } finally {
            activeDownloadCall = null
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
        activeDownloadCall = null
    }
}
