package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val versionCode: Int?,
    val versionName: String,
    val downloadUrl: String,
    val notes: String = "",
    val publishedAt: String = "",
    val sha256: String = ""
)

sealed class AppUpdateCheckResult {
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val checkedUrl: String,
        val latestVersionName: String = currentVersionName
    ) : AppUpdateCheckResult()

    data class UpdateAvailable(
        val release: AppReleaseInfo,
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateCheckResult()

    data class DirectDownloadLink(
        val url: String,
        val isApkFile: Boolean = false
    ) : AppUpdateCheckResult()

    data class InvalidUrl(
        val reasonTr: String,
        val reasonEn: String
    ) : AppUpdateCheckResult()

    data class Error(
        val messageTr: String,
        val messageEn: String
    ) : AppUpdateCheckResult()
}

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(
        val bytesRead: Long,
        val totalBytes: Long
    ) : ApkDownloadState() {
        val progress: Float?
            get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }
    data class ReadyToInstall(
        val apkFile: File,
        val versionLabel: String,
        val needsPermission: Boolean
    ) : ApkDownloadState()
    data class Failed(
        val messageTr: String,
        val messageEn: String
    ) : ApkDownloadState()
}

object AppUpdateChecker {

    const val AUTO_CHECK_INTERVAL_MS: Long = 12L * 60L * 60L * 1000L // 12 hours

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Accepts only valid HTTPS URLs to prevent unsafe schemes (`http://`, `file://`, `javascript:`).
     */
    fun normalizeHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host.isNullOrBlank()) return null
        return trimmed
    }

    fun isDirectApkUrl(rawUrl: String): Boolean {
        val safe = normalizeHttpsUrl(rawUrl) ?: return false
        val path = runCatching { URI(safe).path.orEmpty() }.getOrDefault("").lowercase()
        return path.endsWith(".apk")
    }

    /**
     * Converts a standard GitHub repository releases page URL into its API endpoint when possible,
     * so users can paste either `https://github.com/user/repo/releases` or the API URL directly.
     */
    internal fun resolveCheckEndpoint(httpsUrl: String): String {
        val uri = runCatching { URI(httpsUrl) }.getOrNull() ?: return httpsUrl
        val host = uri.host?.lowercase() ?: return httpsUrl
        if (host == "github.com" || host == "www.github.com") {
            val segments = uri.path.orEmpty().trim('/').split('/').filter { it.isNotBlank() }
            if (segments.size >= 2) {
                val owner = segments[0]
                val repo = segments[1].removeSuffix(".git")
                val isReleasesPath = segments.size == 2 || segments[2].equals("releases", ignoreCase = true)
                if (isReleasesPath) {
                    return "https://api.github.com/repos/$owner/$repo/releases/latest"
                }
            }
        }
        return httpsUrl
    }

    suspend fun checkForUpdates(
        rawUrl: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val safeUrl = normalizeHttpsUrl(rawUrl)
            ?: return@withContext AppUpdateCheckResult.InvalidUrl(
                reasonTr = "Lütfen geçerli bir https:// bağlantısı girin.",
                reasonEn = "Please enter a valid https:// URL."
            )

        // If user pasted a direct .apk URL, avoid loading the binary into memory as JSON.
        if (isDirectApkUrl(safeUrl)) {
            return@withContext AppUpdateCheckResult.DirectDownloadLink(
                url = safeUrl,
                isApkFile = true
            )
        }

        val endpoint = resolveCheckEndpoint(safeUrl)
        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json, text/plain;q=0.8, */*;q=0.5")
            .header("User-Agent", "CebimdeHesap-Android/$currentVersionName")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext AppUpdateCheckResult.Error(
                        messageTr = "Sunucu yanıt vermedi (HTTP ${response.code}).",
                        messageEn = "Server returned HTTP ${response.code}."
                    )
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("vnd.android.package-archive") || contentType.contains("octet-stream")) {
                    return@withContext AppUpdateCheckResult.DirectDownloadLink(
                        url = safeUrl,
                        isApkFile = true
                    )
                }
                val body = response.body?.string().orEmpty().trim()
                if (body.isBlank()) {
                    return@withContext AppUpdateCheckResult.Error(
                        messageTr = "Bağlantıdan boş yanıt döndü.",
                        messageEn = "The server returned an empty response."
                    )
                }

                val looksLikeJson = contentType.contains("json") || body.startsWith("{")
                if (!looksLikeJson) {
                    return@withContext AppUpdateCheckResult.DirectDownloadLink(
                        url = safeUrl,
                        isApkFile = false
                    )
                }

                val release = parseReleaseManifestJson(body, fallbackUrl = safeUrl)
                    ?: return@withContext AppUpdateCheckResult.Error(
                        messageTr = "JSON formatı okunamadı. Sürüm bilgisi alanı (versionCode/tag_name) eksik.",
                        messageEn = "Could not parse release JSON (missing versionCode/tag_name)."
                    )

                val updateNeeded = isNewerRelease(
                    release = release,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName
                )
                if (updateNeeded) {
                    AppUpdateCheckResult.UpdateAvailable(
                        release = release,
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                } else {
                    AppUpdateCheckResult.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        checkedUrl = safeUrl,
                        latestVersionName = release.versionName.ifBlank { currentVersionName }
                    )
                }
            }
        }.getOrElse { err ->
            AppUpdateCheckResult.Error(
                messageTr = "Güncelleme kontrolü başarısız: ${err.localizedMessage ?: "Bağlantı hatası"}",
                messageEn = "Update check failed: ${err.localizedMessage ?: "Connection error"}"
            )
        }
    }

    /**
     * Streams an APK from a validated HTTPS URL into `cacheDir/updates/`, verifies ZIP/APK magic bytes
     * (and optional SHA-256 digest from manifest), and reports download progress.
     */
    suspend fun downloadApk(
        context: Context,
        rawUrl: String,
        versionLabel: String,
        expectedSha256: String = "",
        onProgress: (ApkDownloadState.Downloading) -> Unit
    ): ApkDownloadState = withContext(Dispatchers.IO) {
        val safeUrl = normalizeHttpsUrl(rawUrl)
            ?: return@withContext ApkDownloadState.Failed(
                messageTr = "İndirme adresi geçerli bir https:// bağlantısı değil.",
                messageEn = "Download URL must be a valid https:// link."
            )

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous APKs / temp files to save storage.
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val safeVersion = versionLabel.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        val tmpFile = File(updatesDir, "cebimde_hesap_$safeVersion.apk.tmp")
        val targetFile = File(updatesDir, "cebimde_hesap_$safeVersion.apk")

        val request = Request.Builder()
            .url(safeUrl)
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            .header("User-Agent", "CebimdeHesap-Android")
            .get()
            .build()

        runCatching {
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadState.Failed(
                        messageTr = "APK indirilemedi (HTTP ${response.code}).",
                        messageEn = "APK download failed (HTTP ${response.code})."
                    )
                }
                val body = response.body
                    ?: return@withContext ApkDownloadState.Failed(
                        messageTr = "İndirme yanıtı boş geldi.",
                        messageEn = "Empty download response body."
                    )

                val totalBytes = body.contentLength()
                val digest = if (expectedSha256.isNotBlank()) MessageDigest.getInstance("SHA-256") else null
                var bytesReadTotal = 0L
                var lastReportedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest?.update(buffer, 0, read)
                            bytesReadTotal += read
                            if (bytesReadTotal - lastReportedBytes >= 64 * 1024 || bytesReadTotal == totalBytes) {
                                lastReportedBytes = bytesReadTotal
                                onProgress(ApkDownloadState.Downloading(bytesReadTotal, totalBytes))
                            }
                        }
                        output.flush()
                    }
                }

                if (!hasZipMagicBytes(tmpFile)) {
                    runCatching { tmpFile.delete() }
                    return@withContext ApkDownloadState.Failed(
                        messageTr = "İndirilen dosya geçerli bir APK değil. Lütfen doğrudan .apk indirme bağlantısı kullanın.",
                        messageEn = "Downloaded file is not a valid APK. Please use a direct .apk download link."
                    )
                }

                if (digest != null) {
                    val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                    val cleanExpected = expectedSha256.trim().lowercase()
                    if (!actualSha.equals(cleanExpected, ignoreCase = true)) {
                        runCatching { tmpFile.delete() }
                        return@withContext ApkDownloadState.Failed(
                            messageTr = "Güvenlik doğrulaması başarısız (SHA-256 uyuşmuyor).",
                            messageEn = "Integrity verification failed (SHA-256 mismatch)."
                        )
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }

                ApkDownloadState.ReadyToInstall(
                    apkFile = targetFile,
                    versionLabel = versionLabel,
                    needsPermission = !canInstallPackages(context)
                )
            }
        }.getOrElse { err ->
            runCatching { tmpFile.delete() }
            ApkDownloadState.Failed(
                messageTr = "İndirme hatası: ${err.localizedMessage ?: "Bağlantı kesildi"}",
                messageEn = "Download error: ${err.localizedMessage ?: "Connection interrupted"}"
            )
        }
    }

    internal fun hasZipMagicBytes(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun unknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        check(apkFile.exists() && apkFile.length() > 0L) {
            "İndirilen APK dosyası bulunamadı."
        }
        check(canInstallPackages(context)) {
            "Kurulum için önce 'Bilinmeyen uygulamaları yükle' iznini verin."
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }

    /**
     * Parses either:
     * 1) Custom JSON manifest: `{ "versionCode": 71, "versionName": "71.0", "downloadUrl": "https://...", "notes": "...", "sha256": "..." }`
     * 2) GitHub Releases API JSON: `{ "tag_name": "v71.0", "html_url": "https://...", "body": "...", "assets": [...] }`
     */
    internal fun parseReleaseManifestJson(json: String, fallbackUrl: String): AppReleaseInfo? {
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return null

        // GitHub Releases format detection
        if (obj.has("tag_name") || obj.has("html_url")) {
            val tagName = obj.optString("tag_name", "").trim()
            val versionName = tagName.ifBlank { obj.optString("name", "").trim() }
            if (versionName.isBlank()) return null

            val parsedCode = extractLeadingVersionNumber(versionName)
            var downloadUrl = normalizeHttpsUrl(obj.optString("html_url", "")) ?: fallbackUrl
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "").lowercase()
                    val browserUrl = normalizeHttpsUrl(asset.optString("browser_download_url", ""))
                    if (browserUrl != null && assetName.endsWith(".apk")) {
                        downloadUrl = browserUrl
                        break
                    }
                }
            }
            return AppReleaseInfo(
                versionCode = parsedCode,
                versionName = versionName.removePrefix("v").removePrefix("V").ifBlank { versionName },
                downloadUrl = downloadUrl,
                notes = obj.optString("body", "").trim().take(800),
                publishedAt = obj.optString("published_at", "").trim().take(32),
                sha256 = obj.optString("sha256", "").trim()
            )
        }

        // Custom JSON manifest format
        val rawCode = obj.optInt("versionCode", -1).takeIf { it > 0 }
        val versionName = obj.optString("versionName", "")
            .ifBlank { obj.optString("version", "") }
            .trim()
        if (rawCode == null && versionName.isBlank()) return null

        val candidateDownload = listOf(
            obj.optString("downloadUrl", ""),
            obj.optString("apkUrl", ""),
            obj.optString("url", "")
        ).firstNotNullOfOrNull { normalizeHttpsUrl(it) } ?: fallbackUrl

        val notes = obj.optString("notes", "")
            .ifBlank { obj.optString("changelog", "") }
            .trim()
            .take(800)

        return AppReleaseInfo(
            versionCode = rawCode ?: extractLeadingVersionNumber(versionName),
            versionName = versionName.ifBlank { rawCode?.toString().orEmpty() },
            downloadUrl = candidateDownload,
            notes = notes,
            publishedAt = obj.optString("publishedAt", "").trim().take(32),
            sha256 = obj.optString("sha256", "").trim()
        )
    }

    internal fun isNewerRelease(
        release: AppReleaseInfo,
        currentVersionCode: Int,
        currentVersionName: String
    ): Boolean {
        if (release.versionCode != null) {
            return release.versionCode > currentVersionCode
        }
        return compareDottedVersions(release.versionName, currentVersionName) > 0
    }

    internal fun extractLeadingVersionNumber(label: String): Int? {
        val match = Regex("(\\d+)").find(label) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    internal fun compareDottedVersions(remote: String, local: String): Int {
        val remoteParts = remote.trim().removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val localParts = local.trim().removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
