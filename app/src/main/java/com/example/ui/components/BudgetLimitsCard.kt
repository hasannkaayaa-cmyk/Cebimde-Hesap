package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BudgetLimitAlert
import com.example.model.FinanceCategories
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.computeMonthlyCategorySpend
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Collapsible card for defining monthly TRY budget limits per expense category
 * and visualizing live spending progress with warning / exceeded states.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyBudgetLimitsCard(
    transactions: List<FinanceTransaction>,
    limitsMap: Map<String, Double>,
    alertsEnabled: Boolean,
    customExpenseCategories: List<String>,
    timeZoneId: String,
    onSetLimit: (category: String, limitTry: Double?) -> Unit,
    onToggleAlertsEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val trLocale = remember { Locale("tr", "TR") }

    val spendMap = remember(transactions, timeZoneId) {
        computeMonthlyCategorySpend(transactions, timeZoneId)
    }

    val rows = remember(limitsMap, spendMap) {
        limitsMap.entries
            .filter { it.key.isNotBlank() && it.value > 0.0 }
            .map { (cat, limit) ->
                val spent = spendMap[cat.trim().lowercase(trLocale)] ?: 0.0
                val ratio = spent / limit
                Triple(cat, spent, limit) to ratio
            }
            .sortedByDescending { it.second }
    }

    val exceededCount = rows.count { it.second >= 1.0 }
    val nearCount = rows.count { it.second in 0.80..<1.0 }

    var expanded by remember(exceededCount > 0) { mutableStateOf(exceededCount > 0) }
    var showEditor by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<String?>(null) }
    var editingInitialLimit by remember { mutableStateOf("") }

    val accentColor = when {
        !alertsEnabled -> MaterialTheme.colorScheme.outline
        exceededCount > 0 -> ExpenseRed
        nearCount > 0 -> WarningAmber
        else -> IncomeGreen
    }

    val availableCategories = remember(customExpenseCategories, transactions, limitsMap) {
        val txCats = transactions
            .filter { !it.deleted && !it.archived && it.kind == "EXPENSE" }
            .map { it.category.trim() }
            .filter { it.isNotBlank() }
        (FinanceCategories.regularExpenses +
            FinanceCategories.irregularExpenses +
            customExpenseCategories +
            txCats +
            limitsMap.keys)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(trLocale) }
            .sortedBy { it.lowercase(trLocale) }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (exceededCount > 0 && alertsEnabled) {
            ExpenseRed.copy(alpha = 0.07f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (exceededCount > 0 && alertsEnabled) 1.2.dp else 1.dp,
            color = accentColor.copy(alpha = if (exceededCount > 0) 0.50f else 0.30f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("budget_limits_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("budget_limits_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (exceededCount > 0) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Monthly Budget Limits" else "Aylık Bütçe Limitleri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when {
                            rows.isEmpty() -> if (isEn) "Set category limits for visual warnings" else "Kategori limiti belirleyip uyarı alın"
                            !alertsEnabled -> if (isEn) "Alerts paused • ${rows.size} limit(s)" else "Uyarılar kapalı • ${rows.size} limit"
                            exceededCount > 0 && nearCount > 0 -> if (isEn) "$exceededCount exceeded • $nearCount near limit" else "$exceededCount aşıldı • $nearCount limite yaklaştı"
                            exceededCount > 0 -> if (isEn) "$exceededCount category limit exceeded!" else "$exceededCount kategori limiti aşıldı!"
                            nearCount > 0 -> if (isEn) "$nearCount category approaching limit" else "$nearCount kategori limite yaklaştı"
                            else -> if (isEn) "${rows.size} active limit(s) • On track" else "${rows.size} limit aktif • Kontrol altında"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (exceededCount > 0 && alertsEnabled) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) (if (isEn) "Collapse" else "Daralt") else (if (isEn) "Expand" else "Genişlet"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isEn) "Visual budget alerts" else "Görsel bütçe aşım uyarıları",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = alertsEnabled,
                            onCheckedChange = onToggleAlertsEnabled,
                            modifier = Modifier.testTag("budget_alerts_switch")
                        )
                    }

                    if (rows.isEmpty()) {
                        Text(
                            text = if (isEn) {
                                "No monthly limits configured yet. Tap the button below to track categories like Market, Rent, or Dining."
                            } else {
                                "Henüz aylık limit tanımlanmadı. Market, Kira veya Yeme-İçme gibi kategoriler için limit ekleyebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { (triple, ratio) ->
                                val (cat, spent, limit) = triple
                                val pct = (ratio * 100.0).roundToInt()
                                val barColor = when {
                                    ratio >= 1.0 -> ExpenseRed
                                    ratio >= 0.80 -> WarningAmber
                                    else -> IncomeGreen
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = barColor.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = localizedCategoryName(cat, lang),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (ratio >= 0.80) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = barColor.copy(alpha = 0.20f)
                                                        ) {
                                                            Text(
                                                                text = if (ratio >= 1.0) {
                                                                    if (isEn) "Exceeded!" else "Aşıldı!"
                                                                } else {
                                                                    if (isEn) "Near" else "Yaklaştı"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = barColor,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "${FinanceFormatters.formatMoney(spent, "TRY")} / ${FinanceFormatters.formatMoney(limit, "TRY")} (%$pct)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingCategory = cat
                                                    editingInitialLimit = if (limit % 1.0 == 0.0) limit.toLong().toString() else limit.toString()
                                                    showEditor = true
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = if (isEn) "Edit limit" else "Limiti düzenle",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { onSetLimit(cat, null) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = if (isEn) "Delete limit" else "Limiti sil",
                                                    tint = ExpenseRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { ratio.toFloat().coerceIn(0f, 1f) },
                                            color = barColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 8.dp)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            editingCategory = null
                            editingInitialLimit = ""
                            showEditor = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("budget_limit_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Add Category Limit" else "Kategori Limiti Ekle")
                    }
                }
            }
        }
    }

    if (showEditor) {
        var selectedCat by remember(editingCategory) {
            mutableStateOf(editingCategory ?: availableCategories.firstOrNull().orEmpty())
        }
        var catMenuExpanded by remember { mutableStateOf(false) }
        var limitText by remember(editingCategory, editingInitialLimit) { mutableStateOf(editingInitialLimit) }
        val parsedLimit = limitText.replace(",", ".").trim().toDoubleOrNull()

        AlertDialog(
            onDismissRequest = { showEditor = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    if (editingCategory != null) {
                        if (isEn) "Edit Monthly Limit" else "Aylık Limiti Düzenle"
                    } else {
                        if (isEn) "New Category Limit" else "Yeni Kategori Limiti"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = catMenuExpanded,
                        onExpandedChange = { if (editingCategory == null) catMenuExpanded = !catMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (selectedCat.isBlank()) "" else localizedCategoryName(selectedCat, lang),
                            onValueChange = {},
                            readOnly = true,
                            enabled = editingCategory == null,
                            label = { Text(if (isEn) "Expense Category" else "Gider Kategorisi") },
                            trailingIcon = {
                                if (editingCategory == null) {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false }
                        ) {
                            availableCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(localizedCategoryName(cat, lang)) },
                                    onClick = {
                                        selectedCat = cat
                                        catMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text(if (isEn) "Monthly Limit (TRY)" else "Aylık Limit (₺)") },
                        placeholder = { Text("Örn: 5000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_limit_amount_input")
                    )
                    Text(
                        text = if (isEn) {
                            "You will get an amber alert at 80% and a red alert at 100%."
                        } else {
                            "%80'e ulaşınca sarı, %100 aşılınca kırmızı görsel uyarı alırsınız."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedCat.isNotBlank() && parsedLimit != null && parsedLimit > 0.0,
                    onClick = {
                        parsedLimit?.let { onSetLimit(selectedCat, it) }
                        showEditor = false
                    },
                    modifier = Modifier.testTag("budget_limit_save_button")
                ) {
                    Text(if (isEn) "Save" else "Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) {
                    Text(if (isEn) "Cancel" else "İptal")
                }
            }
        )
    }
}

/**
 * Compact prominent banner rendered on the Summary screen whenever one or more
 * monthly category budget limits are exceeded or close to being exceeded.
 */
@Composable
fun SummaryBudgetAlertBanner(
    alerts: List<BudgetLimitAlert>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (alerts.isEmpty()) return
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val exceededCount = alerts.count { it.isExceeded }
    val hasExceeded = exceededCount > 0
    val accent = if (hasExceeded) ExpenseRed else WarningAmber
    val topAlert = alerts.first()
    val topPct = (topAlert.ratio * 100.0).roundToInt()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("summary_budget_alert_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasExceeded) {
                        if (isEn) "$exceededCount budget limit(s) exceeded" else "$exceededCount bütçe limiti aşıldı"
                    } else {
                        if (isEn) "${alerts.size} budget limit(s) nearly reached" else "${alerts.size} kategori limite yaklaştı"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${localizedCategoryName(topAlert.category, lang)}: ${FinanceFormatters.formatMoney(topAlert.spentTry, "TRY")} / ${FinanceFormatters.formatMoney(topAlert.limitTry, "TRY")} (%$topPct)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (isEn) "View" else "Gör",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
