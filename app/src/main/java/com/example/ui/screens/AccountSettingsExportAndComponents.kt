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
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
