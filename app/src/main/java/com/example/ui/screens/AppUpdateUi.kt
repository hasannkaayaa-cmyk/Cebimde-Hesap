package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdateCheckResult
import com.example.data.AppUpdateChecker
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.launch
import java.io.File

private fun openHttpsInBrowser(
    context: Context,
    url: String,
    isEn: Boolean,
    onShowMessage: (String) -> Unit
) {
    val safe = AppUpdateChecker.normalizeHttpsUrl(url)
    if (safe == null) {
        onShowMessage(
            if (isEn) "Please enter a valid https:// link."
            else "Lütfen geçerli bir https:// bağlantısı girin."
        )
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
    }.onFailure {
        onShowMessage(
            if (isEn) "Could not open browser for this link."
            else "Bu bağlantı tarayıcıda açılamadı."
        )
    }
}

private fun shareUpdateLink(
    context: Context,
    url: String,
    versionLabel: String?,
    isEn: Boolean
) {
    val safe = AppUpdateChecker.normalizeHttpsUrl(url) ?: return
    val text = if (isEn) {
        buildString {
            append("Cebimde Hesap")
            if (!versionLabel.isNullOrBlank()) append(" v$versionLabel")
            append(" update download link:\n$safe")
        }
    } else {
        buildString {
            append("Cebimde Hesap")
            if (!versionLabel.isNullOrBlank()) append(" v$versionLabel")
            append(" güncelleme indirme bağlantısı:\n$safe")
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap Güncelleme")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(
                sendIntent,
                if (isEn) "Share update link" else "Güncelleme bağlantısını paylaş"
            )
        )
    }
}

@Composable
internal fun AppUpdatesSettingsSubSection(
    savedUrl: String,
    lastCheckedEpoch: Long,
    autoCheckEnabled: Boolean,
    onSaveUrl: (String) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckCompleted: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val scope = rememberCoroutineScope()

    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var isChecking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<AppUpdateCheckResult?>(null) }
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    var pendingInstallFile by remember { mutableStateOf<File?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    val currentVersionName = BuildConfig.VERSION_NAME
    val currentVersionCode = BuildConfig.VERSION_CODE
    val safeInputUrl = remember(urlInput) { AppUpdateChecker.normalizeHttpsUrl(urlInput) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingInstallFile
        if (file != null && file.exists()) {
            if (AppUpdateChecker.canInstallPackages(context)) {
                downloadState = ApkDownloadState.ReadyToInstall(file, "", needsPermission = false)
                AppUpdateChecker.launchApkInstaller(context, file).onFailure { err ->
                    onShowMessage(err.localizedMessage ?: if (isEn) "Install failed." else "Kurulum başlatılamadı.")
                }
            } else {
                onShowMessage(
                    if (isEn) "Allow 'Install unknown apps' to finish updating."
                    else "Güncelleme için 'Bilinmeyen uygulamaları yükle' iznini açmanız gerekiyor."
                )
            }
        }
    }

    val triggerInstall: (File) -> Unit = { apkFile ->
        if (!AppUpdateChecker.canInstallPackages(context)) {
            pendingInstallFile = apkFile
            runCatching {
                unknownSourcesLauncher.launch(AppUpdateChecker.unknownSourcesSettingsIntent(context))
            }.onFailure {
                onShowMessage(
                    if (isEn) "Please enable 'Install unknown apps' in Android settings."
                    else "Lütfen Android ayarlarından 'Bilinmeyen uygulamaları yükle' iznini açın."
                )
            }
        } else {
            AppUpdateChecker.launchApkInstaller(context, apkFile).onFailure { err ->
                onShowMessage(err.localizedMessage ?: if (isEn) "Install failed." else "Kurulum başlatılamadı.")
            }
        }
    }

    val startDownloadAndInstall: (String, String, String) -> Unit = { url, versionLabel, sha256 ->
        if (downloadState !is ApkDownloadState.Downloading) {
            downloadState = ApkDownloadState.Downloading(0L, -1L)
            scope.launch {
                val result = AppUpdateChecker.downloadApk(
                    context = context,
                    rawUrl = url,
                    versionLabel = versionLabel,
                    expectedSha256 = sha256
                ) { progress ->
                    downloadState = progress
                }
                downloadState = result
                if (result is ApkDownloadState.ReadyToInstall) {
                    pendingInstallFile = result.apkFile
                    if (!result.needsPermission) {
                        AppUpdateChecker.launchApkInstaller(context, result.apkFile).onFailure { err ->
                            onShowMessage(err.localizedMessage ?: if (isEn) "Install failed." else "Kurulum başlatılamadı.")
                        }
                    }
                }
            }
        }
    }

    SettingsSubSectionCard(
        title = if (isEn) "App Updates" else "Uygulama Güncellemeleri",
        subtitle = if (isEn) {
            "Current: v$currentVersionName ($currentVersionCode)"
        } else {
            "Mevcut: v$currentVersionName (Kod: $currentVersionCode)"
        },
        icon = Icons.Rounded.SystemUpdate,
        accentColor = Color(0xFF059669),
        testTag = "settings_sub_app_updates"
    ) {
        Text(
            text = if (isEn) {
                "Enter a GitHub Releases URL, JSON release manifest, or direct .apk HTTPS link to check, download, and install updates inside the app."
            } else {
                "Yeni sürümleri uygulama içinden otomatik kontrol edip APK olarak indirip kurmak için GitHub Releases bağlantısı, JSON sürüm adresi veya doğrudan .apk linki (https://) girin."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEn) {
                        "Installed version: v$currentVersionName (Code: $currentVersionCode)"
                    } else {
                        "Yüklü sürüm: v$currentVersionName (Kod: $currentVersionCode)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (lastCheckedEpoch > 0L) {
                    Text(
                        text = if (isEn) {
                            "Last checked: ${FinanceFormatters.formatDateTime(lastCheckedEpoch)}"
                        } else {
                            "Son kontrol: ${FinanceFormatters.formatDateTime(lastCheckedEpoch)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Auto-check toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = if (isEn) "Automatic update check" else "Otomatik güncelleme kontrolü",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (isEn) "Checks every 12 hours when app opens" else "Uygulama açılışında 12 saatte bir kontrol eder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = autoCheckEnabled,
                onCheckedChange = onToggleAutoCheck,
                modifier = Modifier.testTag("app_update_auto_check_switch")
            )
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text(if (isEn) "Update URL (HTTPS)" else "Güncelleme Bağlantısı (HTTPS)") },
            placeholder = { Text("https://github.com/.../releases") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_url_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isNotEmpty() && safeInputUrl == null) {
                        onShowMessage(
                            if (isEn) "URL must start with https://"
                            else "Bağlantı https:// ile başlamalıdır."
                        )
                    } else {
                        onSaveUrl(trimmed)
                        onShowMessage(
                            if (trimmed.isEmpty()) {
                                if (isEn) "Update URL cleared." else "Güncelleme bağlantısı temizlendi."
                            } else {
                                if (isEn) "Update URL saved." else "Güncelleme bağlantısı kaydedildi."
                            }
                        )
                    }
                },
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 48.dp)
                    .testTag("app_update_save_url_button")
            ) {
                Text(if (isEn) "Save" else "Kaydet", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                enabled = !isChecking && urlInput.isNotBlank() && downloadState !is ApkDownloadState.Downloading,
                onClick = {
                    val target = urlInput.trim()
                    onSaveUrl(target)
                    isChecking = true
                    checkResult = null
                    downloadState = ApkDownloadState.Idle
                    scope.launch {
                        val res = AppUpdateChecker.checkForUpdates(
                            rawUrl = target,
                            currentVersionCode = currentVersionCode,
                            currentVersionName = currentVersionName
                        )
                        checkResult = res
                        onCheckCompleted(System.currentTimeMillis())
                        isChecking = false
                    }
                },
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 48.dp)
                    .testTag("app_update_check_button")
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    text = if (isEn) "Check Update" else "Güncelleme Kontrol Et",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Download progress / ready / error panel
        ApkDownloadStatusPanel(
            state = downloadState,
            isEn = isEn,
            onInstallClick = triggerInstall
        )

        // Check result status card
        when (val result = checkResult) {
            is AppUpdateCheckResult.UpdateAvailable -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF059669).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) {
                                "New version available: v${result.release.versionName}"
                            } else {
                                "Yeni sürüm hazır: v${result.release.versionName}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
                        if (result.release.notes.isNotBlank()) {
                            Text(
                                text = result.release.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val directApk = AppUpdateChecker.isDirectApkUrl(result.release.downloadUrl)
                        if (directApk) {
                            Button(
                                enabled = downloadState !is ApkDownloadState.Downloading,
                                onClick = {
                                    startDownloadAndInstall(
                                        result.release.downloadUrl,
                                        result.release.versionName,
                                        result.release.sha256
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_download_install_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (isEn) "Download & Install APK" else "İndir ve Kur (APK)")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { openHttpsInBrowser(context, result.release.downloadUrl, isEn, onShowMessage) },
                                modifier = Modifier
                                    .weight(1.25f)
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_open_download_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    if (isEn) "Open in Browser" else "Tarayıcıda Aç",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { shareUpdateLink(context, result.release.downloadUrl, result.release.versionName, isEn) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_share_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = if (isEn) "Share link" else "Bağlantıyı paylaş",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            is AppUpdateCheckResult.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) {
                            "You are on the latest version (v${result.currentVersionName})."
                        } else {
                            "Uygulamanız güncel (v${result.currentVersionName})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            is AppUpdateCheckResult.DirectDownloadLink -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (result.isApkFile) {
                                if (isEn) "Direct APK link detected. You can download and install it directly inside the app."
                                else "Doğrudan APK bağlantısı algılandı. Uygulama içinden indirip kurabilirsiniz."
                            } else {
                                if (isEn) "This link is a web download page (no JSON version info found). You can open it in your browser."
                                else "Bu bağlantı doğrudan bir indirme sayfası (JSON sürüm bilgisi yok). Tarayıcıda açarak güncel dosyayı indirebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (result.isApkFile) {
                            Button(
                                enabled = downloadState !is ApkDownloadState.Downloading,
                                onClick = { startDownloadAndInstall(result.url, "latest", "") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_direct_apk_install_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (isEn) "Download & Install APK" else "İndir ve Kur (APK)")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { openHttpsInBrowser(context, result.url, isEn, onShowMessage) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (isEn) "Open in Browser" else "Tarayıcıda Aç")
                            }
                            OutlinedButton(
                                onClick = { shareUpdateLink(context, result.url, null, isEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = if (isEn) "Share link" else "Bağlantıyı paylaş",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            is AppUpdateCheckResult.InvalidUrl -> {
                Text(
                    text = if (isEn) result.reasonEn else result.reasonTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is AppUpdateCheckResult.Error -> {
                Text(
                    text = if (isEn) result.messageEn else result.messageTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            null -> Unit
        }

        if (safeInputUrl != null && checkResult !is AppUpdateCheckResult.UpdateAvailable && checkResult !is AppUpdateCheckResult.DirectDownloadLink) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openHttpsInBrowser(context, safeInputUrl, isEn, onShowMessage) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("app_update_open_saved_link_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (isEn) "Open Link" else "Bağlantıyı Aç",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { shareUpdateLink(context, safeInputUrl, null, isEn) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_share_saved_link_button")
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = if (isEn) "Share link" else "Bağlantıyı paylaş",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        TextButton(
            onClick = { showGuide = !showGuide },
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                if (showGuide) {
                    if (isEn) "Hide Setup Info" else "Kurulum Bilgisini Gizle"
                } else {
                    if (isEn) "How to publish updates?" else "Güncelleme nasıl yayınlanır?"
                }
            )
        }
        AnimatedVisibility(visible = showGuide) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEn) {
                        "1) Upload your new APK to GitHub Releases (or HTTPS server).\n2) Paste the Releases URL or a JSON file containing {\"versionCode\": 71, \"versionName\": \"71.0\", \"downloadUrl\": \"https://.../app.apk\", \"sha256\": \"...\"}.\n3) Sign with the same keystore so Android updates over the existing app without losing data."
                    } else {
                        "1) Yeni APK'yı GitHub Releases'a veya güvenli HTTPS sunucusuna yükleyin.\n2) Releases bağlantısını ya da şu formatta JSON adresini girin: {\"versionCode\": 71, \"versionName\": \"71.0\", \"downloadUrl\": \"https://.../app.apk\", \"sha256\": \"...\"}.\n3) Verilerin silinmeden üstüne kurulması için aynı imza anahtarıyla üretilmiş APK kullanın."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun ApkDownloadStatusPanel(
    state: ApkDownloadState,
    isEn: Boolean,
    onInstallClick: (File) -> Unit
) {
    when (state) {
        ApkDownloadState.Idle -> Unit
        is ApkDownloadState.Downloading -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val progressText = if (state.totalBytes > 0L) {
                        val pct = ((state.bytesRead * 100L) / state.totalBytes).coerceIn(0L, 100L)
                        "${AppUpdateChecker.formatBytes(state.bytesRead)} / ${AppUpdateChecker.formatBytes(state.totalBytes)} (%$pct)"
                    } else {
                        AppUpdateChecker.formatBytes(state.bytesRead)
                    }
                    Text(
                        text = if (isEn) "Downloading APK... $progressText" else "APK indiriliyor... $progressText",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    val p = state.progress
                    if (p != null) {
                        LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        is ApkDownloadState.ReadyToInstall -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF059669).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (state.needsPermission) {
                            if (isEn) "APK downloaded. Allow 'Install unknown apps' to start installation."
                            else "APK indirildi. Kurulumu başlatmak için 'Bilinmeyen uygulamaları yükle' iznini açın."
                        } else {
                            if (isEn) "APK ready to install." else "APK kuruluma hazır."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Button(
                        onClick = { onInstallClick(state.apkFile) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("app_update_retry_install_button")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (state.needsPermission) {
                                if (isEn) "Allow & Install" else "İzni Aç ve Kur"
                            } else {
                                if (isEn) "Start Installation" else "Kurulumu Başlat"
                            }
                        )
                    }
                }
            }
        }
        is ApkDownloadState.Failed -> {
            Text(
                text = if (isEn) state.messageEn else state.messageTr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
internal fun AppUpdateAvailableDialog(
    release: AppReleaseInfo,
    currentVersionName: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val scope = rememberCoroutineScope()
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    var pendingInstallFile by remember { mutableStateOf<File?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingInstallFile
        if (file != null && file.exists() && AppUpdateChecker.canInstallPackages(context)) {
            downloadState = ApkDownloadState.ReadyToInstall(file, release.versionName, needsPermission = false)
            AppUpdateChecker.launchApkInstaller(context, file).onFailure { err ->
                onShowMessage(err.localizedMessage ?: if (isEn) "Install failed." else "Kurulum başlatılamadı.")
            }
        }
    }

    val triggerInstall: (File) -> Unit = { apkFile ->
        if (!AppUpdateChecker.canInstallPackages(context)) {
            pendingInstallFile = apkFile
            runCatching {
                unknownSourcesLauncher.launch(AppUpdateChecker.unknownSourcesSettingsIntent(context))
            }.onFailure {
                onShowMessage(
                    if (isEn) "Please enable 'Install unknown apps' in settings."
                    else "Lütfen ayarlardan 'Bilinmeyen uygulamaları yükle' iznini açın."
                )
            }
        } else {
            AppUpdateChecker.launchApkInstaller(context, apkFile).onFailure { err ->
                onShowMessage(err.localizedMessage ?: if (isEn) "Install failed." else "Kurulum başlatılamadı.")
            }
        }
    }

    val isDirectApk = remember(release.downloadUrl) { AppUpdateChecker.isDirectApkUrl(release.downloadUrl) }

    AlertDialog(
        onDismissRequest = { if (downloadState !is ApkDownloadState.Downloading) onDismiss() },
        icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF059669)) },
        title = {
            Text(
                if (isEn) "New Version Available (v${release.versionName})"
                else "Yeni Sürüm Hazır (v${release.versionName})"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isEn) {
                        "Installed: v$currentVersionName → Latest: v${release.versionName}"
                    } else {
                        "Yüklü: v$currentVersionName → Yeni: v${release.versionName}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (release.notes.isNotBlank()) {
                    Text(
                        text = release.notes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                ApkDownloadStatusPanel(
                    state = downloadState,
                    isEn = isEn,
                    onInstallClick = triggerInstall
                )
            }
        },
        confirmButton = {
            if (isDirectApk) {
                Button(
                    enabled = downloadState !is ApkDownloadState.Downloading,
                    onClick = {
                        downloadState = ApkDownloadState.Downloading(0L, -1L)
                        scope.launch {
                            val result = AppUpdateChecker.downloadApk(
                                context = context,
                                rawUrl = release.downloadUrl,
                                versionLabel = release.versionName,
                                expectedSha256 = release.sha256
                            ) { progress ->
                                downloadState = progress
                            }
                            downloadState = result
                            if (result is ApkDownloadState.ReadyToInstall) {
                                pendingInstallFile = result.apkFile
                                if (!result.needsPermission) {
                                    AppUpdateChecker.launchApkInstaller(context, result.apkFile)
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("startup_update_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (isEn) "Download & Install" else "İndir ve Kur")
                }
            } else {
                Button(
                    onClick = { openHttpsInBrowser(context, release.downloadUrl, isEn, onShowMessage) },
                    modifier = Modifier.testTag("startup_update_open_browser_button")
                ) {
                    Text(if (isEn) "Open Download" else "İndirme Sayfasını Aç")
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = downloadState !is ApkDownloadState.Downloading,
                onClick = onDismiss
            ) {
                Text(if (isEn) "Later" else "Daha Sonra")
            }
        }
    )
}
