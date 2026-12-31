package com.example.ui.sheets

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.model.FinanceFormatters
import com.example.model.FxAlertDirection
import com.example.model.FxRateAlert
import com.example.model.MarketQuote
import com.example.ui.components.MarketAssetIcon
import com.example.ui.components.PullDownSheetContainer
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedQuoteName
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FxRateAlertsSheet(
    quotes: List<MarketQuote>,
    alerts: List<FxRateAlert>,
    initialCode: String? = null,
    isRefreshing: Boolean = false,
    onRefreshRates: () -> Unit,
    onSaveAlert: (FxRateAlert) -> Unit,
    onToggleAlert: (String, Boolean) -> Unit,
    onRearmAlert: (String) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val safeQuotes = remember(quotes) { quotes.filter { it.priceTry > 0.0 } }
    var selectedCode by remember(initialCode, safeQuotes) {
        mutableStateOf(
            initialCode?.takeIf { c -> safeQuotes.any { it.code.equals(c, ignoreCase = true) } }
                ?: safeQuotes.firstOrNull { it.code == "USD" }?.code
                ?: safeQuotes.firstOrNull()?.code
                ?: "USD"
        )
    }
    var codeMenuOpen by remember { mutableStateOf(false) }
    var direction by remember { mutableStateOf(FxAlertDirection.ABOVE) }
    var targetInput by remember(selectedCode) {
        val current = safeQuotes.firstOrNull { it.code.equals(selectedCode, ignoreCase = true) }?.priceTry ?: 0.0
        val suggested = if (current > 0.0) current * 1.05 else 0.0
        mutableStateOf(if (suggested > 0.0) formatEditableRate(suggested) else "")
    }
    var noteInput by remember { mutableStateOf("") }
    var autoRearm by remember { mutableStateOf(true) }

    val activeQuote = safeQuotes.firstOrNull { it.code.equals(selectedCode, ignoreCase = true) }
    val currentRate = activeQuote?.priceTry ?: 0.0
    val parsedTarget = parseFlexibleRate(targetInput)
    val canSave = currentRate > 0.0 && parsedTarget > 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (isEn) "FX & Commodity Alerts" else "Kur Alarmları & Takip",
            onDismiss = onDismiss
        ) { _ ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onRefreshRates,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fx_alerts_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = if (isEn) "Refresh Rates" else "Kurları Güncelle",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "Refresh Rates" else "Kurları Güncelle")
                        }
                    }
                }
                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarningAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = WarningAmber
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEn) "Notification permission required" else "Bildirim izni gerekiyor",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Allow notifications so you receive alerts when rates hit your target."
                                        } else {
                                            "Kur hedef seviyeye ulaştığında bildirim alabilmek için izin verin."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.testTag("fx_alerts_enable_notif_button")
                                ) {
                                    Text(if (isEn) "Allow" else "İzin Ver")
                                }
                            }
                        }
                    }
                }

                // Add Alert Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAlert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isEn) "Create New Rate Alert" else "Yeni Kur Alarmı Oluştur",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Asset selector dropdown
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { codeMenuOpen = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("fx_alert_asset_dropdown")
                                ) {
                                    if (activeQuote != null) {
                                        MarketAssetIcon(
                                            code = activeQuote.code,
                                            shortSymbol = activeQuote.shortSymbol,
                                            size = 22.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${localizedQuoteName(activeQuote.code, activeQuote.displayName, lang)} • ${FinanceFormatters.formatTickerRate(activeQuote.priceTry)} ₺",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Text(selectedCode, modifier = Modifier.weight(1f))
                                    }
                                }
                                DropdownMenu(
                                    expanded = codeMenuOpen,
                                    onDismissRequest = { codeMenuOpen = false }
                                ) {
                                    safeQuotes.forEach { q ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                MarketAssetIcon(code = q.code, shortSymbol = q.shortSymbol, size = 20.dp)
                                            },
                                            text = {
                                                Text("${localizedQuoteName(q.code, q.displayName, lang)} (${FinanceFormatters.formatTickerRate(q.priceTry)} ₺)")
                                            },
                                            onClick = {
                                                selectedCode = q.code
                                                codeMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Direction selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FxAlertDirection.entries.forEach { dir ->
                                    val selected = direction == dir
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            direction = dir
                                            if (currentRate > 0.0) {
                                                val mult = if (dir == FxAlertDirection.ABOVE) 1.05 else 0.95
                                                targetInput = formatEditableRate(currentRate * mult)
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (dir == FxAlertDirection.ABOVE) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (isEn) dir.labelEn else dir.labelTr) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("fx_alert_dir_${dir.key.lowercase()}")
                                    )
                                }
                            }

                            // Target rate input
                            OutlinedTextField(
                                value = targetInput,
                                onValueChange = { input ->
                                    targetInput = input.filter { it.isDigit() || it == '.' || it == ',' }
                                },
                                label = {
                                    Text(if (isEn) "Target Level (TRY)" else "Hedef Kur Seviyesi (₺)")
                                },
                                suffix = { Text("₺") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                supportingText = {
                                    if (currentRate > 0.0) {
                                        Text(
                                            if (isEn) "Current: ${FinanceFormatters.formatTickerRate(currentRate)} ₺"
                                            else "Güncel: ${FinanceFormatters.formatTickerRate(currentRate)} ₺"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fx_alert_target_input")
                            )

                            // Quick percentage presets
                            if (currentRate > 0.0) {
                                val percents = if (direction == FxAlertDirection.ABOVE) listOf(1, 2, 5, 10) else listOf(-1, -2, -5, -10)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    percents.forEach { pct ->
                                        val label = if (pct > 0) "+$pct%" else "$pct%"
                                        OutlinedButton(
                                            onClick = {
                                                val v = currentRate * (1.0 + pct / 100.0)
                                                targetInput = formatEditableRate(v)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it.take(80) },
                                label = { Text(if (isEn) "Optional Note (e.g. Buy signal)" else "Not (isteğe bağlı, örn: Alım hedefi)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fx_alert_note_input")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEn) "Auto Re-arm" else "Otomatik Yeniden Kur",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Re-enables alert if rate pulls back across threshold."
                                        } else {
                                            "Kur tekrar seviyenin gerisine dönerse alarmı yeniden aktif eder."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoRearm,
                                    onCheckedChange = { autoRearm = it },
                                    modifier = Modifier.testTag("fx_alert_autorearm_switch")
                                )
                            }

                            Button(
                                enabled = canSave,
                                onClick = {
                                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onSaveAlert(
                                        FxRateAlert(
                                            code = selectedCode,
                                            direction = direction.key,
                                            targetRate = parsedTarget,
                                            enabled = true,
                                            triggered = false,
                                            autoRearm = autoRearm,
                                            lastSeenRate = currentRate.takeIf { it > 0.0 },
                                            note = noteInput.trim()
                                        )
                                    )
                                    noteInput = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("fx_alert_save_button")
                            ) {
                                Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isEn) "Add Rate Alert" else "Alarmı Kaydet ve Takip Et")
                            }
                        }
                    }
                }

                // Tracked Alerts Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Tracked Alerts (${alerts.size})" else "Takip Edilen Alarmlar (${alerts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (isRefreshing) {
                            Text(
                                text = if (isEn) "Updating..." else "Güncelleniyor...",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfoBlue
                            )
                        }
                    }
                }

                if (alerts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isEn) {
                                    "No rate alerts yet. Add one above to get notified when FX or gold crosses your level."
                                } else {
                                    "Henüz kur alarmı eklemediniz. Döviz veya altın belirlediğiniz seviyeyi aştığında bildirim almak için yukarıdan alarm ekleyin."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(alerts, key = { it.id }) { alert ->
                        val q = safeQuotes.firstOrNull { it.code.equals(alert.code, ignoreCase = true) }
                        val liveRate = q?.priceTry ?: alert.lastSeenRate ?: 0.0
                        val progress = alert.progressTowardTarget(liveRate)
                        val distPct = alert.distancePercent(liveRate)
                        val accent = when {
                            alert.triggered -> IncomeGreen
                            !alert.enabled -> MaterialTheme.colorScheme.outline
                            alert.directionEnum == FxAlertDirection.ABOVE -> WarningAmber
                            else -> InfoBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, accent.copy(alpha = if (alert.triggered) 0.7f else 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fx_alert_item_${alert.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MarketAssetIcon(
                                        code = alert.code,
                                        shortSymbol = q?.shortSymbol ?: alert.code,
                                        size = 26.dp
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = localizedQuoteName(alert.code, q?.displayName ?: alert.code, lang),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(
                                                    if (alert.directionEnum == FxAlertDirection.ABOVE) {
                                                        if (isEn) "Above " else "Üstü: "
                                                    } else {
                                                        if (isEn) "Below " else "Altı: "
                                                    }
                                                )
                                                append("${FinanceFormatters.formatTickerRate(alert.targetRate)} ₺")
                                                if (alert.note.isNotBlank()) append(" • ${alert.note}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = alert.enabled,
                                        onCheckedChange = { onToggleAlert(alert.id, it) },
                                        modifier = Modifier.testTag("fx_alert_toggle_${alert.id}")
                                    )
                                }

                                if (liveRate > 0.0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) {
                                                "Live: ${FinanceFormatters.formatTickerRate(liveRate)} ₺"
                                            } else {
                                                "Güncel: ${FinanceFormatters.formatTickerRate(liveRate)} ₺"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = when {
                                                alert.triggered -> if (isEn) "TRIGGERED" else "TETİKLENDİ"
                                                else -> {
                                                    val sign = if (distPct >= 0) "+" else ""
                                                    "${sign}${"%.1f".format(Locale.US, distPct)}%"
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                alert.triggered -> IncomeGreen
                                                abs(distPct) <= 1.5 -> ExpenseRed
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (alert.triggered) {
                                        OutlinedButton(
                                            onClick = { onRearmAlert(alert.id) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("fx_alert_rearm_${alert.id}")
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isEn) "Re-arm" else "Yeniden Kur")
                                        }
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteAlert(alert.id) },
                                        modifier = Modifier.testTag("fx_alert_delete_${alert.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = if (isEn) "Delete alert" else "Alarmı sil",
                                            tint = ExpenseRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

private fun formatEditableRate(value: Double): String {
    return if (value >= 1000.0) {
        String.format(Locale.US, "%.0f", value)
    } else if (value >= 10.0) {
        String.format(Locale.US, "%.2f", value)
    } else {
        String.format(Locale.US, "%.4f", value)
    }
}

private fun parseFlexibleRate(raw: String): Double {
    val clean = raw.trim().replace(" ", "")
    if (clean.isEmpty()) return 0.0
    val normalized = when {
        clean.contains(',') && clean.contains('.') -> {
            if (clean.lastIndexOf(',') > clean.lastIndexOf('.')) {
                clean.replace(".", "").replace(',', '.')
            } else {
                clean.replace(",", "")
            }
        }
        clean.contains(',') -> clean.replace(',', '.')
        else -> clean
    }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
}
