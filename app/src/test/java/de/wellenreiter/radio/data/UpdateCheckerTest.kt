package de.wellenreiter.radio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    private val releaseJson = """
        {
          "tag_name": "v0.2.0",
          "name": "Wellenreiter v0.2.0",
          "html_url": "https://github.com/wenzelpaul/radio-app/releases/tag/v0.2.0",
          "draft": false,
          "prerelease": false,
          "body": "Release notes",
          "assets": [
            {
              "name": "notes.txt",
              "browser_download_url": "https://example.com/notes.txt"
            },
            {
              "name": "wellenreiter-v0.2.0.apk",
              "browser_download_url": "https://example.com/wellenreiter-v0.2.0.apk"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun isNewer_detectsHigherVersions() {
        assertTrue(UpdateChecker.isNewer("0.1.5", "0.1.4"))
        assertTrue(UpdateChecker.isNewer("v0.2.0", "0.1.9"))
        assertTrue(UpdateChecker.isNewer("1.0", "0.9.9"))
        assertTrue(UpdateChecker.isNewer("0.1.5", "0.1.4-debug"))
        assertTrue(UpdateChecker.isNewer("0.10.0", "0.9.9"))
    }

    @Test
    fun isNewer_rejectsSameOlderAndInvalidVersions() {
        assertFalse(UpdateChecker.isNewer("0.1.4", "0.1.4"))
        assertFalse(UpdateChecker.isNewer("v0.1.4", "0.1.4"))
        assertFalse(UpdateChecker.isNewer("0.1.4", "0.1.4-debug"))
        assertFalse(UpdateChecker.isNewer("0.1.3", "0.1.4"))
        assertFalse(UpdateChecker.isNewer("0.1.4", "0.1.4.1"))
        assertFalse(UpdateChecker.isNewer("invalid", "0.1.4"))
        assertFalse(UpdateChecker.isNewer("0.1.5", "unknown"))
    }

    @Test
    fun parseRelease_extractsVersionUrlsAndApkAsset() {
        val release = UpdateChecker.parseRelease(releaseJson)

        assertEquals("0.2.0", release.version)
        assertEquals("https://github.com/wenzelpaul/radio-app/releases/tag/v0.2.0", release.releaseUrl)
        assertEquals("https://example.com/wellenreiter-v0.2.0.apk", release.downloadUrl)
    }

    @Test
    fun parseRelease_withoutApkAssetLeavesDownloadUrlEmpty() {
        val body = """
            {
              "tag_name": "v0.2.0",
              "html_url": "https://github.com/wenzelpaul/radio-app/releases/tag/v0.2.0",
              "assets": []
            }
        """.trimIndent()

        val release = UpdateChecker.parseRelease(body)

        assertEquals("0.2.0", release.version)
        assertNull(release.downloadUrl)
    }

    @Test
    fun parseRelease_rejectsMissingOrInvalidTag() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateChecker.parseRelease("""{"html_url":"https://example.com"}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpdateChecker.parseRelease("""{"tag_name":"nightly","html_url":"https://example.com"}""")
        }
    }
}
