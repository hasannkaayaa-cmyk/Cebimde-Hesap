package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.FinanceFormatters
import com.example.model.MonthlySalaryOccurrence
import com.example.model.SalaryHistoryEntry
import com.example.ui.i18n.UiStrings
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen

internal data class ComputedSalaryRow(
    val entry: SalaryHistoryEntry,
    val paycheckCount: Int,
    val totalTryInTier: Double,
    val totalUsdInTier: Double,
    val isFirstEntry: Boolean,
    val firstPaydayEpoch: Long? = null
)

private val MONTH_NAMES_TR = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
)
private val MONTH_NAMES_EN = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

internal fun formatSalaryMonthLabel(workYear: Int, workMonth: Int, isEn: Boolean): String {
    val names = if (isEn) MONTH_NAMES_EN else MONTH_NAMES_TR
    val idx = (workMonth - 1).coerceIn(0, 11)
    return "${names[idx]} $workYear"
}

@Composable
internal fun SalaryHistoryTableDialog(
    isEn: Boolean,
    strings: UiStrings,
    monthlyTimeline: List<MonthlySalaryOccurrence>,
    computedTierRows: List<ComputedSalaryRow>,
    pinnedSalaryIds: List<String>,
    lockedSalaryIds: Set<String>,
    totalTryEarned: Double,
    totalUsdEarned: Double,
    totalPaycheckCount: Int,
    totalBonusCount: Int,
    firstDateStr: String,
    isLoadingHistoricalRates: Boolean = false,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onEditEntry: (SalaryHistoryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // 0: All Months, 1: Raise Tiers
    var viewTab by remember { mutableIntStateOf(0) }
    var newestFirst by remember { mutableStateOf(true) }
    val horizontalScrollState = rememberScrollState()

    val sortedMonthlyRows = remember(monthlyTimeline, newestFirst) {
        if (newestFirst) {
            monthlyTimeline.sortedWith(
                compareByDescending<MonthlySalaryOccurrence> { it.payDateEpoch }
                    .thenByDescending { it.isBonus }
            )
        } else {
            monthlyTimeline.sortedWith(
                compareBy<MonthlySalaryOccurrence> { it.payDateEpoch }
                    .thenBy { it.isBonus }
            )
        }
    }

    val displayTierRows = remember(computedTierRows, pinnedSalaryIds, newestFirst) {
        computedTierRows.sortedWith(
            compareBy<ComputedSalaryRow> {
                val pos = pinnedSalaryIds.indexOf(it.entry.id)
                if (pos >= 0) pos else Int.MAX_VALUE
            }.let { base ->
                if (newestFirst) base.thenByDescending { it.entry.effectiveDateEpoch }
                else base.thenBy { it.entry.effectiveDateEpoch }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 780.dp)
                .fillMaxHeight(0.84f)
                .testTag("salary_history_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Past Salary Table" else "Geçmiş Dönem Maaş Tablosu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEn) {
                                    "Scroll sideways and down to view all periods"
                                } else {
                                    "Tüm ayları görmek için sağa-sola ve aşağı kaydırın"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_salary_table_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isEn) "Close" else "Kapat"
                        )
                    }
                }

                // Controls: View toggle + Sort order
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = viewTab == 0,
                        onClick = { viewTab = 0 },
                        label = {
                            Text(
                                text = if (isEn) "All Months (${sortedMonthlyRows.size})" else "Tüm Aylar (${sortedMonthlyRows.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("salary_tab_all_months")
                    )
                    FilterChip(
                        selected = viewTab == 1,
                        onClick = { viewTab = 1 },
                        label = {
                            Text(
                                text = if (isEn) "Tiers (${displayTierRows.size})" else "Dönemler (${displayTierRows.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("salary_tab_tiers")
                    )
                    Spacer(Modifier.weight(1f))
                    FilterChip(
                        selected = false,
                        onClick = { newestFirst = !newestFirst },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (newestFirst) (if (isEn) "New→Old" else "Yeni→Eski") else (if (isEn) "Old→New" else "Eski→Yeni"),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("salary_sort_toggle")
                    )
                }

                // Internally scrollable (horizontal + vertical) table with sticky header
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    if (viewTab == 0) {
                        AllMonthsScrollableTable(
                            isEn = isEn,
                            rows = sortedMonthlyRows,
                            horizontalScrollState = horizontalScrollState,
                            onEditEntry = onEditEntry
                        )
                    } else {
                        TierSummaryScrollableTable(
                            isEn = isEn,
                            strings = strings,
                            rows = displayTierRows,
                            pinnedSalaryIds = pinnedSalaryIds,
                            lockedSalaryIds = lockedSalaryIds,
                            horizontalScrollState = horizontalScrollState,
                            onTogglePin = onTogglePin,
                            onToggleLock = onToggleLock,
                            onEditEntry = onEditEntry,
                            onDeleteEntry = onDeleteEntry
                        )
                    }
                }

                // Cumulative totals footer
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IncomeGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when {
                                totalBonusCount > 0 && isEn ->
                                    "Total Since $firstDateStr ($totalPaycheckCount Paychecks + $totalBonusCount Bonus)"
                                totalBonusCount > 0 ->
                                    "İlk Tarihten ($firstDateStr) Bugüne ($totalPaycheckCount Maaş + $totalBonusCount İkramiye)"
                                isEn ->
                                    "Total Since $firstDateStr ($totalPaycheckCount Paychecks)"
                                else ->
                                    "İlk Tarihten ($firstDateStr) Bugüne ($totalPaycheckCount Maaş)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = FinanceFormatters.formatMoney(totalTryEarned),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = IncomeGreen
                            )
                            Text(
                                text = "≈ ${"%,.0f".format(totalUsdEarned)} USD",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isLoadingHistoricalRates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.6.dp
                                )
                            }
                            Text(
                                text = if (isLoadingHistoricalRates) {
                                    if (isEn) "Updating USD rates for each payday..."
                                    else "Ara maaşların yatış günü dolar kurları güncelleniyor..."
                                } else {
                                    if (isEn) "USD equivalents use each paycheck's actual payday exchange rate."
                                    else "Ara maaşlar dahil dolar karşılıkları ilgili maaşın yattığı günkü kurla hesaplanır."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllMonthsScrollableTable(
    isEn: Boolean,
    rows: List<MonthlySalaryOccurrence>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    onEditEntry: (SalaryHistoryEntry) -> Unit
) {
    if (rows.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isEn) {
                    "No completed monthly paychecks yet based on your payday settings."
                } else {
                    "Maaş yatış günü ayarlarınıza göre henüz tamamlanmış aylık maaş ödemesi bulunmuyor."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .horizontalScroll(horizontalScrollState)
    ) {
        // Sticky header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(if (isEn) "Month & Payday" else "Ay & Yatış Tarihi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(142.dp))
            Text(if (isEn) "Type" else "Tür", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(82.dp))
            Text(if (isEn) "Amount (TRY)" else "Tutar (TL)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(126.dp))
            Text(if (isEn) "Rate (₺/$)" else "Kur (₺/$)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(82.dp))
            Text(if (isEn) "USD Eq." else "Dolar ($)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(106.dp))
            Text(if (isEn) "Edit" else "Düzenle", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(
                items = rows,
                key = { "${it.sourceEntry.id}_${it.workYear}_${it.workMonth}_${it.payDateEpoch}_${it.isBonus}" }
            ) { item ->
                val bonusColor = Color(0xFFD97706)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            if (item.isBonus) bonusColor.copy(alpha = 0.06f)
                            else if (item.isRaiseMonth) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                            else Color.Transparent
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.width(142.dp)) {
                        Text(
                            text = if (item.isBonus) item.sourceEntry.periodLabel
                            else formatSalaryMonthLabel(item.workYear, item.workMonth, isEn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FinanceFormatters.formatDate(item.payDateEpoch),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(modifier = Modifier.width(82.dp)) {
                        val badgeColor = when {
                            item.isBonus -> bonusColor
                            item.isRaiseMonth -> IncomeGreen
                            item.isInitialTier -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val badgeLabel = when {
                            item.isBonus -> if (isEn) "Bonus" else "İkramiye"
                            item.isRaiseMonth -> if (isEn) "Raise" else "Zamlı"
                            item.isInitialTier -> if (isEn) "Start" else "İlk Maaş"
                            else -> if (isEn) "Salary" else "Maaş"
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }

                    Column(modifier = Modifier.width(126.dp)) {
                        Text(
                            text = FinanceFormatters.formatMoney(item.amountTry),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (item.isRaiseMonth) {
                            val sgn = if (item.sourceEntry.raisePercentTry >= 0) "+" else ""
                            Text(
                                text = "TL: $sgn${"%.1f".format(item.sourceEntry.raisePercentTry)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.sourceEntry.raisePercentTry >= 0) IncomeGreen else ExpenseRed
                            )
                        }
                    }

                    Text(
                        text = "${"%.2f".format(item.usdRate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(82.dp)
                    )

                    Column(modifier = Modifier.width(106.dp)) {
                        Text(
                            text = "${"%,.0f".format(item.amountUsd)} $",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (item.isRaiseMonth) {
                            val sgn = if (item.sourceEntry.raisePercentUsd >= 0) "+" else ""
                            Text(
                                text = "USD: $sgn${"%.1f".format(item.sourceEntry.raisePercentUsd)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.sourceEntry.raisePercentUsd >= 0) IncomeGreen else ExpenseRed
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.width(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = { onEditEntry(item.sourceEntry) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isEn) "Edit tier" else "Dönemi düzenle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        }
    }
}

@Composable
private fun TierSummaryScrollableTable(
    isEn: Boolean,
    strings: UiStrings,
    rows: List<ComputedSalaryRow>,
    pinnedSalaryIds: List<String>,
    lockedSalaryIds: Set<String>,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onEditEntry: (SalaryHistoryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .horizontalScroll(horizontalScrollState)
    ) {
        // Sticky header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(if (isEn) "Period & Date" else "Dönem & Tarih", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(138.dp))
            Text(if (isEn) "Count" else "Adet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp))
            Text(if (isEn) "Salary (TRY) & %" else "Maaş (TL) & Zam%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
            Text(if (isEn) "USD & Raise%" else "Dolar & Zam%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(132.dp))
            Text(if (isEn) "Actions" else "İşlem", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(96.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items = rows, key = { it.entry.id }) { row ->
                val entry = row.entry
                val isSalPinned = entry.id in pinnedSalaryIds
                val isSalLocked = entry.id in lockedSalaryIds
                var salMenuOpen by remember(entry.id) { mutableStateOf(false) }
                val usdPerMonth = if (entry.usdRate > 0.01) entry.amountTry / entry.usdRate else entry.amountUsd
                val isBonusEntry = entry.isBonus()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.width(138.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (isSalPinned) {
                                Icon(Icons.Rounded.PushPin, contentDescription = if (isEn) "Pinned" else "Sabitlendi", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                            }
                            if (isSalLocked) {
                                Icon(Icons.Rounded.Lock, contentDescription = if (isEn) "Locked" else "Kilitli", tint = Color(0xFFD97706), modifier = Modifier.size(12.dp))
                            }
                            Text(
                                text = entry.periodLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isBonusEntry) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFD97706).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isEn) "Bonus" else "İkramiye",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD97706),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = FinanceFormatters.formatDate(entry.effectiveDateEpoch),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${if (isEn) "Rate" else "Kur"}: ${"%.2f".format(entry.usdRate)} ₺/$",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(modifier = Modifier.width(68.dp)) {
                        Text(
                            text = if (isBonusEntry) {
                                if (isEn) "1x" else "1 ikr."
                            } else {
                                if (isEn) "${row.paycheckCount}x" else "${row.paycheckCount} maaş"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isBonusEntry) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(modifier = Modifier.width(130.dp)) {
                        Text(
                            text = FinanceFormatters.formatMoney(entry.amountTry),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                isBonusEntry -> if (isEn) "One-time" else "Tek seferlik"
                                row.isFirstEntry -> if (isEn) "Initial" else "Başlangıç"
                                else -> {
                                    val sgn = if (entry.raisePercentTry >= 0) "+" else ""
                                    "TL: $sgn${"%.1f".format(entry.raisePercentTry)}%"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isBonusEntry -> Color(0xFFD97706)
                                row.isFirstEntry -> MaterialTheme.colorScheme.onSurfaceVariant
                                entry.raisePercentTry >= 0 -> IncomeGreen
                                else -> ExpenseRed
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(modifier = Modifier.width(132.dp)) {
                        Text(
                            text = if (isBonusEntry) {
                                "${"%,.0f".format(usdPerMonth)} $"
                            } else {
                                "${"%,.0f".format(usdPerMonth)} $ / ${if (isEn) "mo" else "ay"}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                isBonusEntry -> if (isEn) "Bonus USD" else "İkramiye USD"
                                row.isFirstEntry -> "${if (isEn) "Total" else "Toplam"}: ${"%,.0f".format(row.totalUsdInTier)} $"
                                else -> {
                                    val sgn = if (entry.raisePercentUsd >= 0) "+" else ""
                                    "USD: $sgn${"%.1f".format(entry.raisePercentUsd)}%"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isBonusEntry -> Color(0xFFD97706)
                                row.isFirstEntry -> MaterialTheme.colorScheme.onSurfaceVariant
                                entry.raisePercentUsd >= 0 -> IncomeGreen
                                else -> ExpenseRed
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.width(96.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onTogglePin(entry.id) },
                            modifier = Modifier.testTag("salary_pin_${entry.id}")
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (isSalPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                                tint = if (isSalPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { salMenuOpen = true },
                                modifier = Modifier.testTag("salary_menu_${entry.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = salMenuOpen,
                                onDismissRequest = { salMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isSalPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                    onClick = { salMenuOpen = false; onTogglePin(entry.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isSalLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                    leadingIcon = { Icon(if (isSalLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = { salMenuOpen = false; onToggleLock(entry.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.editButton) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = { salMenuOpen = false; onEditEntry(entry) }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.delete, color = ExpenseRed) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                    onClick = { salMenuOpen = false; onDeleteEntry(entry.id) }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
        }
    }
}
