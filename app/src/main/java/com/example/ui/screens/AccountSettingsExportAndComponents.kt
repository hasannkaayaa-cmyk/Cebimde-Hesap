package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExportScope
import com.example.ui.components.IconMedallion
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import kotlinx.coroutines.launch

enum class SettingsExportKind {
    PDF,
    EXCEL,
    OFFLINE_JSON
}

@Composable
internal fun SettingsSubSectionCard(
    title: String,
    subtitle: String = "",
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    initiallyExpanded: Boolean = false,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "sub_settings_chevron"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) accentColor.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconMedallion(
                    icon = icon,
                    tint = accentColor,
                    sizeDp = 32,
                    iconSizeDp = 17
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) (if (isEn) "Collapse" else "Daralt") else (if (isEn) "Expand" else "Genişlet"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(arrowRotation)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScopedExportPickerDialog(
    kind: SettingsExportKind,
    onDismiss: () -> Unit,
    onConfirm: (ExportScope) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    var selectedScope by remember(kind) { mutableStateOf(ExportScope.ALL) }
    var scopeExpanded by remember { mutableStateOf(false) }

    val (dialogTitle, dialogIcon, formatDesc) = when (kind) {
        SettingsExportKind.PDF -> Triple(
            if (isEn) "Export as PDF" else "PDF Olarak Dışa Aktar",
            Icons.Rounded.PictureAsPdf,
            if (isEn) "Creates a formatted PDF report with summary charts and tables."
            else "Özet grafikler ve tablolar içeren biçimlendirilmiş PDF raporu oluşturur."
        )
        SettingsExportKind.EXCEL -> Triple(
            if (isEn) "Export as Excel" else "Excel Olarak Dışa Aktar",
            Icons.Rounded.TableChart,
            if (isEn) "Creates a structured .xls spreadsheet ready for Excel or Sheets."
            else "Excel veya tablo uygulamalarında açılmaya hazır düzenli .xls dosyası oluşturur."
        )
        SettingsExportKind.OFFLINE_JSON -> Triple(
            if (isEn) "Offline Backup (.json)" else "Çevrimdışı Yedek (.json)",
            Icons.Rounded.DataObject,
            if (isEn) "Exports data in a format another Cebimde Hesap phone can import offline without internet."
            else "Başka bir telefondaki Cebimde Hesap uygulamasına internet olmadan yükleyebileceğiniz yedek dosyası oluşturur."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(dialogIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = formatDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(
                    expanded = scopeExpanded,
                    onExpandedChange = { scopeExpanded = !scopeExpanded }
                ) {
                    val selectedLabel = if (selectedScope == ExportScope.ALL) {
                        if (isEn) "All App Data" else "Tüm Uygulama Verileri"
                    } else {
                        selectedScope.localizedLabel(lang)
                    }
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = {
                            Text(
                                if (isEn) "Which section to export?" else "Hangi bölüm dışa aktarılsın?"
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(scopeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                            .testTag("export_scope_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = scopeExpanded,
                        onDismissRequest = { scopeExpanded = false }
                    ) {
                        ExportScope.entries.forEach { sc ->
                            val label = if (sc == ExportScope.ALL) {
                                if (isEn) "All App Data" else "Tüm Uygulama Verileri"
                            } else {
                                sc.localizedLabel(lang)
                            }
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedScope = sc
                                    scopeExpanded = false
                                }
                            )
                        }
                    }
                }
                if (kind == SettingsExportKind.OFFLINE_JSON && selectedScope != ExportScope.ALL) {
                    Text(
                        text = if (isEn) {
                            "Partial backups merge into the target phone without deleting existing records."
                        } else {
                            "Bölüm bazlı yedekler diğer telefona yüklendiğinde mevcut kayıtları silmeden eklenir."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedScope) },
                modifier = Modifier.testTag("export_scope_confirm_button")
            ) {
                Icon(dialogIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (isEn) "Export" else "Dışa Aktar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "Vazgeç")
            }
        }
    )
}

@Composable
internal fun AppUpdatesSettingsSubSection(
    savedUrl: String,
    lastCheckedEpoch: Long,
    onSaveUrl: (String) -> Unit,
    onCheckCompleted: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var isChecking by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<com.example.data.AppUpdateCheckResult?>(null) }
    var showGuide by remember { mutableStateOf(false) }

    val currentVersionName = com.example.BuildConfig.VERSION_NAME
    val currentVersionCode = com.example.BuildConfig.VERSION_CODE

    val safeInputUrl = remember(urlInput) {
        com.example.data.AppUpdateChecker.normalizeHttpsUrl(urlInput)
    }

    val openInBrowser: (String) -> Unit = { url ->
        val safe = com.example.data.AppUpdateChecker.normalizeHttpsUrl(url)
        if (safe == null) {
            onShowMessage(
                if (isEn) "Please enter a valid https:// link."
                else "Lütfen geçerli bir https:// bağlantısı girin."
            )
        } else {
            runCatching {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(safe)
                )
                context.startActivity(intent)
            }.onFailure {
                onShowMessage(
                    if (isEn) "Could not open browser for this link."
                    else "Bu bağlantı tarayıcıda açılamadı."
                )
            }
        }
    }

    val shareLink: (String, String?) -> Unit = { url, versionLabel ->
        val safe = com.example.data.AppUpdateChecker.normalizeHttpsUrl(url)
        if (safe != null) {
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
            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Cebimde Hesap Güncelleme")
                putExtra(android.content.Intent.EXTRA_TEXT, text)
            }
            runCatching {
                context.startActivity(
                    android.content.Intent.createChooser(
                        sendIntent,
                        if (isEn) "Share update link" else "Güncelleme bağlantısını paylaş"
                    )
                )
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
        icon = androidx.compose.material.icons.Icons.Rounded.SystemUpdate,
        accentColor = Color(0xFF059669),
        testTag = "settings_sub_app_updates"
    ) {
        Text(
            text = if (isEn) {
                "Enter an HTTPS release JSON link (or GitHub Releases URL) to check for newer versions and open the download page in your browser."
            } else {
                "Yeni sürümleri kontrol etmek ve tarayıcıdan indirmek için bir GitHub Releases bağlantısı, JSON sürüm adresi veya doğrudan indirme bağlantısı (https://) girin."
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
                            "Last checked: ${com.example.model.FinanceFormatters.formatDateTime(lastCheckedEpoch)}"
                        } else {
                            "Son kontrol: ${com.example.model.FinanceFormatters.formatDateTime(lastCheckedEpoch)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = {
                Text(
                    if (isEn) "Update URL (HTTPS)" else "Güncelleme Bağlantısı (HTTPS)"
                )
            },
            placeholder = {
                Text("https://github.com/.../releases")
            },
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
                enabled = !isChecking && urlInput.isNotBlank(),
                onClick = {
                    val target = urlInput.trim()
                    onSaveUrl(target)
                    isChecking = true
                    checkResult = null
                    scope.launch {
                        val res = com.example.data.AppUpdateChecker.checkForUpdates(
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
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    text = if (isEn) "Check Update" else "Güncelleme Kontrol Et",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Result status card
        when (val result = checkResult) {
            is com.example.data.AppUpdateCheckResult.UpdateAvailable -> {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { openInBrowser(result.release.downloadUrl) },
                                modifier = Modifier
                                    .weight(1.25f)
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_open_download_button")
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    if (isEn) "Open Download" else "İndirme Sayfasını Aç",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = { shareLink(result.release.downloadUrl, result.release.versionName) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_share_button")
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Rounded.Share,
                                    contentDescription = if (isEn) "Share link" else "Bağlantıyı paylaş",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            is com.example.data.AppUpdateCheckResult.UpToDate -> {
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
            is com.example.data.AppUpdateCheckResult.DirectDownloadLink -> {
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
                            text = if (isEn) {
                                "This link is a web download page (no JSON version info found). You can open it directly in your browser."
                            } else {
                                "Bu bağlantı doğrudan bir indirme sayfası (JSON sürüm bilgisi yok). Tarayıcıda açarak en güncel dosyayı indirebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { openInBrowser(result.url) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (isEn) "Open in Browser" else "Tarayıcıda Aç")
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = { shareLink(result.url, null) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    androidx.compose.material.icons.Icons.Rounded.Share,
                                    contentDescription = if (isEn) "Share link" else "Bağlantıyı paylaş",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            is com.example.data.AppUpdateCheckResult.InvalidUrl -> {
                Text(
                    text = if (isEn) result.reasonEn else result.reasonTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is com.example.data.AppUpdateCheckResult.Error -> {
                Text(
                    text = if (isEn) result.messageEn else result.messageTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            null -> Unit
        }

        if (safeInputUrl != null && checkResult !is com.example.data.AppUpdateCheckResult.UpdateAvailable && checkResult !is com.example.data.AppUpdateCheckResult.DirectDownloadLink) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { openInBrowser(safeInputUrl) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("app_update_open_saved_link_button")
                ) {
                    Icon(
                        androidx.compose.material.icons.Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (isEn) "Open Link" else "Bağlantıyı Aç",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = { shareLink(safeInputUrl, null) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_share_saved_link_button")
                ) {
                    Icon(
                        androidx.compose.material.icons.Icons.Rounded.Share,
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
                        "1) Upload your new APK to GitHub Releases or a trusted HTTPS link.\n2) Paste the Releases URL or a JSON file containing {\"versionCode\": 71, \"versionName\": \"71.0\", \"downloadUrl\": \"https://...\"}.\n3) Use the same signing key so Android updates over the existing app without losing data."
                    } else {
                        "1) Yeni APK'yı GitHub Releases'a veya güvenli bir HTTPS adresine yükleyin.\n2) Releases bağlantısını ya da şu formatta bir JSON adresini girin: {\"versionCode\": 71, \"versionName\": \"71.0\", \"downloadUrl\": \"https://...\"}.\n3) Verilerin silinmeden üstüne kurulması için aynı imza anahtarıyla üretilmiş APK kullanın; farklı anahtarsa önce Çevrimdışı Yedek (.json) alın."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
