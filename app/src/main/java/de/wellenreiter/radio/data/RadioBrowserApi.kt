package de.wellenreiter.radio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Thin client for the free radio-browser.info station directory.
 * Tries several mirrors in order and returns stations ordered by popularity.
 */
class RadioBrowserApi(
    private val client: OkHttpClient = defaultClient(),
    private val baseUrls: List<String> = DEFAULT_BASE_URLS,
) {
    suspend fun searchStations(
        query: String,
        countryCode: String? = null,
        limit: Int = DEFAULT_LIMIT,
    ): List<Station> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        var lastError: IOException? = null
        for (baseUrl in baseUrls) {
            val request = Request.Builder()
                .url(buildSearchUrl(baseUrl, trimmed, countryCode, limit))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastError = IOException("HTTP ${response.code}")
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    return@withContext RadioBrowserMapper.toStations(RadioBrowserMapper.parseStations(body))
                }
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: IOException("No radio-browser mirror reachable")
    }

    private fun buildSearchUrl(baseUrl: String, query: String, countryCode: String?, limit: Int): String {
        val builder = (baseUrl.trimEnd('/') + "/json/stations/search").toHttpUrl().newBuilder()
        builder.addQueryParameter("name", query)
        builder.addQueryParameter("hidebroken", "true")
        builder.addQueryParameter("order", "clickcount")
        builder.addQueryParameter("reverse", "true")
        builder.addQueryParameter("limit", limit.toString())
        if (!countryCode.isNullOrBlank()) {
            builder.addQueryParameter("countrycode", countryCode)
        }
        return builder.build().toString()
    }

    companion object {
        private const val USER_AGENT = "Wellenreiter/0.1.0 (Android; Internet Radio App)"
        private const val DEFAULT_LIMIT = 40

        val DEFAULT_BASE_URLS: List<String> = listOf(
            "https://all.api.radio-browser.info",
            "https://de1.api.radio-browser.info",
            "https://fi1.api.radio-browser.info",
        )

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
