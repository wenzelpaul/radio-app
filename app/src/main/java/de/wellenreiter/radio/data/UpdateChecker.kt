package de.wellenreiter.radio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Latest published release of the app on GitHub. */
data class ReleaseInfo(
    val version: String,
    val releaseUrl: String,
    val downloadUrl: String? = null,
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

/**
 * Checks GitHub Releases for a newer app version. The repository is public, so the
 * release API works anonymously (rate limited to 60 requests per hour per IP, which
 * is plenty for one check per day plus manual checks).
 */
class UpdateChecker(
    private val client: OkHttpClient = defaultClient(),
    private val endpoint: String = LATEST_RELEASE_URL,
) {
    suspend fun fetchLatestRelease(): ReleaseInfo = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            parseRelease(response.body?.string().orEmpty())
        }
    }

    companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/wenzelpaul/radio-app/releases/latest"
        private const val USER_AGENT = "Wellenreiter (Android; Internet Radio App)"

        private val json = Json { ignoreUnknownKeys = true }

        /** Parses the GitHub "latest release" JSON into a [ReleaseInfo]. Pure function. */
        fun parseRelease(body: String): ReleaseInfo {
            val dto = json.decodeFromString<GitHubReleaseDto>(body)
            val version = dto.tagName.trim().removePrefix("v").removePrefix("V")
            require(version.isNotBlank()) { "Release has no tag_name" }
            require(versionParts(version) != null) { "Unsupported tag '$version'" }
            val releaseUrl = dto.htmlUrl.trim()
            require(releaseUrl.isNotBlank()) { "Release has no html_url" }
            val apk = dto.assets.firstOrNull { it.name == "wellenreiter-v$version.apk" }
                ?: dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            return ReleaseInfo(
                version = version,
                releaseUrl = releaseUrl,
                downloadUrl = apk?.browserDownloadUrl?.trim()?.takeIf { it.isNotBlank() },
            )
        }

        /**
         * Returns true if [latest] is a higher version than [current]. Handles a leading
         * "v" and suffixes such as the "-debug" of debug builds by comparing the numeric
         * dotted prefix only. Unparseable versions never count as an update.
         */
        fun isNewer(latest: String, current: String): Boolean {
            val latestParts = versionParts(latest) ?: return false
            val currentParts = versionParts(current) ?: return false
            for (i in 0 until maxOf(latestParts.size, currentParts.size)) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l > c
            }
            return false
        }

        /** Splits "v0.1.4-debug" into [0, 1, 4]; returns null if it is not a version. */
        fun versionParts(version: String): List<Int>? {
            val cleaned = version.trim().removePrefix("v").removePrefix("V")
            val core = cleaned.substringBefore('-').substringBefore('+')
            if (core.isEmpty()) return null
            val parts = core.split('.').map { it.toIntOrNull() ?: return null }
            return parts.takeIf { it.isNotEmpty() }
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
