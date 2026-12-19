package com.valry.app

import com.valry.app.data.repository.GitHubReleaseParser
import com.valry.app.domain.update.AppVersionHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateVersionTest {

    @Test
    fun isRemoteNewerComparesSemanticSegmentsAccurately() {
        assertTrue(AppVersionHelper.isRemoteNewer("1.4.1", "v1.4.2"))
        assertTrue(AppVersionHelper.isRemoteNewer("1.4.2", "v1.4.10"))
        assertTrue(AppVersionHelper.isRemoteNewer("1.4.2", "v1.5.0"))
        assertTrue(AppVersionHelper.isRemoteNewer("1.4.2", "v2.0.0"))

        assertFalse(AppVersionHelper.isRemoteNewer("1.4.2", "v1.4.2"))
        assertFalse(AppVersionHelper.isRemoteNewer("1.4.2", "1.4.1"))
        assertFalse(AppVersionHelper.isRemoteNewer("1.4.10", "v1.4.2"))
        assertFalse(AppVersionHelper.isRemoteNewer("2.0.0", "v1.9.9"))
    }

    @Test
    fun cleanReleaseNotesStripsInstallGuideAndNormalizesMarkdown() {
        val rawBody = """
            ## Valry v1.4.2

            ### Added
            - **In-App Updater (`SettingsScreen`)**: Download `valry-v1.4.2.apk` directly \u2014 zero browser steps.
            * Permanent release signing key in CI.

            ### Direct APK Installation (Android 8.0+ / API 26+)
            1. Download APK below.
        """.trimIndent()

        val cleaned = AppVersionHelper.cleanReleaseNotes(rawBody)
        assertFalse(cleaned.contains("Direct APK Installation"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("`"))
        assertFalse(cleaned.contains("\u2014"))
        assertTrue(cleaned.contains("• In-App Updater (SettingsScreen):"))
        assertTrue(cleaned.contains("• Permanent release signing key in CI."))
    }

    @Test
    fun parseReleaseJsonExtractsApkAssetAndSha256Digest() {
        val sampleJson = """
            {
              "tag_name": "v1.4.2",
              "name": "Valry v1.4.2",
              "html_url": "https://github.com/ariefmohajerani/valry/releases/tag/v1.4.2",
              "body": "## Valry v1.4.2\n- Direct update support",
              "assets": [
                {
                  "name": "valry-v1.4.2.apk",
                  "content_type": "application/vnd.android.package-archive",
                  "size": 2215936,
                  "digest": "sha256:da7040cacc4489f2e94fd032f796ffd6cf595c9625f7145dca31db915274a4da",
                  "browser_download_url": "https://github.com/ariefmohajerani/valry/releases/download/v1.4.2/valry-v1.4.2.apk"
                }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseParser.parseReleaseJson(sampleJson)
        assertEquals("v1.4.2", release.tagName)
        assertEquals("1.4.2", release.versionName)
        assertEquals("valry-v1.4.2.apk", release.apkFileName)
        assertEquals(2215936L, release.apkSizeBytes)
        assertEquals(
            "da7040cacc4489f2e94fd032f796ffd6cf595c9625f7145dca31db915274a4da",
            release.sha256Hex,
        )
        assertEquals(
            "https://github.com/ariefmohajerani/valry/releases/download/v1.4.2/valry-v1.4.2.apk",
            release.apkDownloadUrl,
        )
        assertEquals("2,2 MB", AppVersionHelper.formatFileSize(release.apkSizeBytes))
    }

    @Test
    fun parseReleaseJsonAllowsMissingApkAssetForPlayStoreChangelogMode() {
        val sampleJson = """
            {
              "tag_name": "v1.9.5",
              "name": "Valry v1.9.5",
              "html_url": "https://github.com/ariefmohajerani/valry/releases/tag/v1.9.5",
              "body": "## Valry v1.9.5\n- Check updates via Google Play with release notes\n- Update notification when a newer version is found",
              "assets": [
                {
                  "name": "valry-v1.9.5-playstore.aab",
                  "content_type": "application/octet-stream",
                  "size": 11611468,
                  "browser_download_url": "https://github.com/ariefmohajerani/valry/releases/download/v1.9.5/valry-v1.9.5-playstore.aab"
                }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseParser.parseReleaseJson(sampleJson, requireApkAsset = false)
        assertEquals("v1.9.5", release.tagName)
        assertEquals("1.9.5", release.versionName)
        assertEquals("", release.apkFileName)
        assertEquals("", release.apkDownloadUrl)
        assertEquals(0L, release.apkSizeBytes)
        assertTrue(release.releaseNotes.contains("Check updates via Google Play with release notes"))
        assertTrue(release.releaseNotes.contains("Update notification when a newer version is found"))
    }

    @Test(expected = IllegalStateException::class)
    fun parseReleaseJsonRequiresApkAssetWhenSelfUpdateEnabled() {
        val sampleJson = """
            {
              "tag_name": "v1.9.5",
              "name": "Valry v1.9.5",
              "body": "- Notes only",
              "assets": []
            }
        """.trimIndent()

        GitHubReleaseParser.parseReleaseJson(sampleJson, requireApkAsset = true)
    }
}
