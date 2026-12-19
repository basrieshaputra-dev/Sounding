package com.example

import com.example.util.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun isRemoteVersionNewer_detectsHigherSemanticVersions() {
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, "v1.0.1"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.0", 1, "v1.1.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.2", 1, "v1.0.10"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.9.9", 1, "v2.0.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1-beta.1", 1, "v1.0.1"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, "v1.0+2"))
    }

    @Test
    fun isRemoteVersionNewer_returnsFalseForSameOrOlderVersions() {
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, "v1.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, "v1.0.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.2.0", 2, "v1.1.9"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.1", 1, "v1.0.1-rc1"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0", 2, "v1.0+2"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, ""))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0", 1, "not-a-version"))
    }

    @Test
    fun parseGitHubReleaseJson_prefersApkAssetAndFallsBackToHtmlUrl() {
        val withApkJson = """
            {
              "tag_name": "v1.0.1",
              "name": "Sounding Tangki v1.0.1",
              "body": "- Perbaikan stabilitas\n- Tema Corporate Executive",
              "draft": false,
              "html_url": "https://github.com/basrieshaputra-dev/Sounding/releases/tag/v1.0.1",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/basrieshaputra-dev/Sounding/releases/download/v1.0.1/checksums.txt"
                },
                {
                  "name": "sounding-tangki-v1.0.1.apk",
                  "browser_download_url": "https://github.com/basrieshaputra-dev/Sounding/releases/download/v1.0.1/sounding-tangki-v1.0.1.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseGitHubReleaseJson(withApkJson)
        assertNotNull(parsed)
        assertEquals("v1.0.1", parsed!!.displayVersion)
        assertTrue(parsed.hasDirectApkAsset)
        assertEquals(
            "https://github.com/basrieshaputra-dev/Sounding/releases/download/v1.0.1/sounding-tangki-v1.0.1.apk",
            parsed.bestDownloadUrl
        )

        val noApkJson = """
            {
              "tag_name": "1.0.2",
              "name": "Release 1.0.2",
              "body": "",
              "draft": false,
              "html_url": "https://github.com/basrieshaputra-dev/Sounding/releases/tag/1.0.2",
              "assets": []
            }
        """.trimIndent()

        val parsedFallback = AppUpdateChecker.parseGitHubReleaseJson(noApkJson)
        assertNotNull(parsedFallback)
        assertEquals("v1.0.2", parsedFallback!!.displayVersion)
        assertFalse(parsedFallback.hasDirectApkAsset)
        assertEquals(
            "https://github.com/basrieshaputra-dev/Sounding/releases/tag/1.0.2",
            parsedFallback.bestDownloadUrl
        )
    }

    @Test
    fun parseGitHubReleaseJson_handlesDraftAndMalformedJsonSafely() {
        val draftJson = """{"tag_name":"v2.0.0","draft":true,"html_url":"https://github.com/basrieshaputra-dev/Sounding/releases/tag/v2.0.0"}"""
        assertNull(AppUpdateChecker.parseGitHubReleaseJson(draftJson))
        assertNull(AppUpdateChecker.parseGitHubReleaseJson(""))
        assertNull(AppUpdateChecker.parseGitHubReleaseJson("{invalid json"))
    }

    @Test
    fun isSafeReleaseUrl_validatesHttpsGithubHostsOnly() {
        assertTrue(AppUpdateChecker.isSafeReleaseUrl("https://github.com/basrieshaputra-dev/Sounding/releases/latest"))
        assertTrue(AppUpdateChecker.isSafeReleaseUrl("https://objects.githubusercontent.com/github-production-release-asset/test.apk"))
        assertFalse(AppUpdateChecker.isSafeReleaseUrl("http://github.com/basrieshaputra-dev/Sounding/releases/latest"))
        assertFalse(AppUpdateChecker.isSafeReleaseUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdateChecker.isSafeReleaseUrl("javascript:alert(1)"))
    }

    @Test
    fun isSafeDirectDownloadUrl_allowsPublicHttpsAndBlocksUnsafeOrPrivateTargets() {
        assertTrue(AppUpdateChecker.isSafeDirectDownloadUrl("https://github.com/basrieshaputra-dev/Sounding/releases/download/v1.0.11/e-txt.apk"))
        assertTrue(AppUpdateChecker.isSafeDirectDownloadUrl("https://firebasestorage.googleapis.com/v0/b/app/o/e-txt-v1.0.11.apk"))
        assertTrue(AppUpdateChecker.isSafeDirectDownloadUrl("https://releases.company.co.id/android/e-txt.apk"))

        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("http://releases.company.co.id/android/e-txt.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("javascript:alert(1)"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("file:///sdcard/app.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("intent://scan/#Intent;end"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://localhost/app.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://127.0.0.1/app.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://192.168.1.5/app.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://10.0.0.1/app.apk"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://169.254.169.254/latest/meta-data/"))
        assertFalse(AppUpdateChecker.isSafeDirectDownloadUrl("https://user:pass@github.com/app.apk"))
    }

    @Test
    fun parseVersionMetadataJson_andEvaluateForceOptionalAndUpToDate() {
        val rawJson = """
            {
              "latest_version_code": 14,
              "min_required_version_code": 12,
              "version_name": "1.0.13",
              "download_url": "https://github.com/basrieshaputra-dev/Sounding/releases/download/v1.0.13/e-txt.apk",
              "release_notes": "Pembaruan keamanan dan perhitungan Preblend"
            }
        """.trimIndent()

        val metadata = AppUpdateChecker.parseVersionMetadataJson(rawJson)
        assertNotNull(metadata)
        assertEquals(14, metadata!!.latestVersionCode)
        assertEquals(12, metadata.minRequiredVersionCode)
        assertEquals("1.0.13", metadata.versionName)

        // Build 11 < min_required_version_code (12) -> Force Update Blocking Gate
        val forceResult = AppUpdateChecker.evaluateVersionPolicy("1.0.10", 11, metadata)
        assertTrue(forceResult is com.example.util.AppUpdateCheckResult.ForceUpdateRequired)
        val forced = forceResult as com.example.util.AppUpdateCheckResult.ForceUpdateRequired
        assertEquals(12, forced.minRequiredVersionCode)
        assertEquals(14, forced.latestVersionCode)
        assertEquals("v1.0.13", forced.release.displayVersion)

        // Build 12 >= min_required (12), but < latest (14) -> Optional Update
        val optionalResult = AppUpdateChecker.evaluateVersionPolicy("1.0.11", 12, metadata)
        assertTrue(optionalResult is com.example.util.AppUpdateCheckResult.UpdateAvailable)

        // Build 14 >= latest (14) & >= min_required (12) -> UpToDate
        val upToDateResult = AppUpdateChecker.evaluateVersionPolicy("1.0.13", 14, metadata)
        assertTrue(upToDateResult is com.example.util.AppUpdateCheckResult.UpToDate)
    }

    @Test
    fun parseVersionMetadataMap_coercesFirestoreLongNumbersSafely() {
        val firestoreDoc: Map<String, Any?> = mapOf(
            "latest_version_code" to 15L,
            "min_required_version_code" to 13L,
            "version_name" to "1.0.14",
            "download_url" to "https://firebasestorage.googleapis.com/v0/b/demo/o/e-txt.apk",
            "release_notes" to "Perbaikan bug penting"
        )
        val parsed = AppUpdateChecker.parseVersionMetadataMap(firestoreDoc)
        assertNotNull(parsed)
        assertEquals(15, parsed!!.latestVersionCode)
        assertEquals(13, parsed.minRequiredVersionCode)
        assertEquals("1.0.14", parsed.versionName)
    }

    @Test
    fun parseGitHubReleaseJson_readsMinRequiredVersionCodeDirectiveFromBody() {
        val releaseJson = """
            {
              "tag_name": "v1.0.11",
              "name": "E - TXT v1.0.11",
              "body": "min_required_version_code: 12\nlatest_version_code: 12\n- Wajib update untuk sinkronisasi terbaru",
              "draft": false,
              "html_url": "https://github.com/basrieshaputra-dev/Sounding/releases/tag/v1.0.11",
              "assets": []
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseGitHubReleaseJson(releaseJson)
        assertNotNull(parsed)
        assertEquals(12, parsed!!.minRequiredVersionCode)
        assertEquals(12, parsed.latestVersionCode)
        assertFalse(parsed.body.contains("min_required_version_code"))

        val decision = AppUpdateChecker.evaluateGitHubRelease("1.0.10", 11, parsed)
        assertTrue(decision is com.example.util.AppUpdateCheckResult.ForceUpdateRequired)
    }
}
