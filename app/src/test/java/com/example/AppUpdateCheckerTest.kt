package com.example

import com.example.data.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppUpdateCheckerTest {

    @Test
    fun normalizeHttpsUrl_acceptsOnlyHttps() {
        assertNull(AppUpdateChecker.normalizeHttpsUrl(""))
        assertNull(AppUpdateChecker.normalizeHttpsUrl("http://example.com/app.json"))
        assertNull(AppUpdateChecker.normalizeHttpsUrl("javascript:alert(1)"))
        assertNull(AppUpdateChecker.normalizeHttpsUrl("file:///sdcard/app.apk"))
        assertEquals(
            "https://github.com/hasan/cebimde-hesap/releases",
            AppUpdateChecker.normalizeHttpsUrl("  https://github.com/hasan/cebimde-hesap/releases  ")
        )
    }

    @Test
    fun resolveCheckEndpoint_convertsGithubReleasesUrlToApi() {
        assertEquals(
            "https://api.github.com/repos/hasan/cebimde-hesap/releases/latest",
            AppUpdateChecker.resolveCheckEndpoint("https://github.com/hasan/cebimde-hesap/releases")
        )
        assertEquals(
            "https://example.com/updates/latest.json",
            AppUpdateChecker.resolveCheckEndpoint("https://example.com/updates/latest.json")
        )
    }

    @Test
    fun parseReleaseManifestJson_parsesGithubReleaseAndPrefersApkAsset() {
        val json = """
            {
              "tag_name": "v71.0",
              "html_url": "https://github.com/hasan/cebimde-hesap/releases/tag/v71.0",
              "body": "Hata düzeltmeleri ve hız artışı",
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/hasan/cebimde-hesap/releases/download/v71.0/notes.txt"
                },
                {
                  "name": "cebimde-hesap-71.apk",
                  "browser_download_url": "https://github.com/hasan/cebimde-hesap/releases/download/v71.0/cebimde-hesap-71.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateChecker.parseReleaseManifestJson(json, fallbackUrl = "https://github.com/hasan/cebimde-hesap/releases")
        assertNotNull(release)
        assertEquals(71, release!!.versionCode)
        assertEquals("71.0", release.versionName)
        assertEquals(
            "https://github.com/hasan/cebimde-hesap/releases/download/v71.0/cebimde-hesap-71.apk",
            release.downloadUrl
        )
        assertTrue(AppUpdateChecker.isNewerRelease(release, currentVersionCode = 70, currentVersionName = "70.0"))
        assertFalse(AppUpdateChecker.isNewerRelease(release, currentVersionCode = 71, currentVersionName = "71.0"))
    }

    @Test
    fun parseReleaseManifestJson_parsesCustomManifest() {
        val json = """
            {
              "versionCode": 72,
              "versionName": "72.0",
              "downloadUrl": "https://example.com/downloads/cebimde-72.apk",
              "notes": "Yeni yedekleme özelliği"
            }
        """.trimIndent()

        val release = AppUpdateChecker.parseReleaseManifestJson(json, fallbackUrl = "https://example.com/latest.json")
        assertNotNull(release)
        assertEquals(72, release!!.versionCode)
        assertEquals("72.0", release.versionName)
        assertEquals("https://example.com/downloads/cebimde-72.apk", release.downloadUrl)
        assertTrue(AppUpdateChecker.isNewerRelease(release, currentVersionCode = 70, currentVersionName = "70.0"))
    }

    @Test
    fun isDirectApkUrl_andFormatBytes_workAsExpected() {
        assertTrue(AppUpdateChecker.isDirectApkUrl("https://example.com/releases/cebimde.apk?token=abc"))
        assertFalse(AppUpdateChecker.isDirectApkUrl("https://github.com/user/repo/releases"))
        assertFalse(AppUpdateChecker.isDirectApkUrl("http://example.com/app.apk"))
        assertEquals("512 B", AppUpdateChecker.formatBytes(512L))
        assertEquals("1.5 MB", AppUpdateChecker.formatBytes((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun hasZipMagicBytes_validatesApkHeader() {
        val valid = java.io.File.createTempFile("valid_apk_", ".apk").apply {
            deleteOnExit()
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
        }
        val invalid = java.io.File.createTempFile("invalid_apk_", ".apk").apply {
            deleteOnExit()
            writeText("<html>Not an APK</html>")
        }
        assertTrue(AppUpdateChecker.hasZipMagicBytes(valid))
        assertFalse(AppUpdateChecker.hasZipMagicBytes(invalid))
    }

    @Test
    fun parseReleaseManifestJson_readsOptionalSha256() {
        val json = """
            {
              "versionCode": 73,
              "versionName": "73.0",
              "downloadUrl": "https://example.com/cebimde-73.apk",
              "sha256": "abcdef123456"
            }
        """.trimIndent()
        val release = AppUpdateChecker.parseReleaseManifestJson(json, fallbackUrl = "https://example.com/latest.json")
        assertNotNull(release)
        assertEquals("abcdef123456", release!!.sha256)
    }
}
