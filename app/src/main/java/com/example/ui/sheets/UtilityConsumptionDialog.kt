package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.ui.components.LineSeriesChart
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.UtilityBrandBadge
import com.example.ui.components.UtilityBrandCatalog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.theme.InfoBlue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun UtilityConsumptionDialog(
    category: String,
    providerFilter: String? = null,
    transactions: List<FinanceTransaction>,
    timeZoneId: String = "Europe/Istanbul",
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }

    var rangeFilter by remember { mutableIntStateOf(0) } // 0: Son 6 Ay, 1: Bu Yıl, 2: Tümü
    var granularity by remember { mutableIntStateOf(0) } // 0: Aylık, 1: Günlük Ort., 2: Yıllık
    var chartMode by remember { mutableIntStateOf(0) } // 0: Çizgi, 1: Sütun
    var metricMenuOpen by remember { mutableStateOf(false) }

    val brand = remember(category, providerFilter) {
        UtilityBrandCatalog.resolve(provider = providerFilter, category = category)
    }

    // All filtering, sorting, and grouping uses Kesilme Tarihi (invoiceDateEpoch ?: recordDateEpoch ?: paymentDateEpoch)
    val matchingTxs = remember(transactions, category, providerFilter, rangeFilter, tz) {
        val nowCal = Calendar.getInstance(tz)
        val sixMonthsAgo = Calendar.getInstance(tz).apply { add(Calendar.MONTH, -6) }.timeInMillis
        val currentYear = nowCal.get(Calendar.YEAR)

        transactions.filter { tx ->
            if (tx.deleted || tx.archived || tx.kind != "EXPENSE") return@filter false
            val normTxCat = UtilityBrandCatalog.normalizeUtilityCategory(tx.category)
            val normTargetCat = UtilityBrandCatalog.normalizeUtilityCategory(category)
            val catMatch = normTxCat.equals(normTargetCat, ignoreCase = true)
            if (!catMatch) return@filter false
            providerFilter.isNullOrBlank() || UtilityBrandCatalog.matchesProviderFilter(
                providerFilter = providerFilter,
                txProvider = tx.utilityProvider,
                txTitle = tx.title,
                txCategory = normTxCat
            )
        }.filter { tx ->
            val issueEpoch = tx.effectiveBillingDateEpoch()
            when (rangeFilter) {
                0 -> issueEpoch >= sixMonthsAgo
                1 -> {
                    val c = Calendar.getInstance(tz).apply { timeInMillis = issueEpoch }
                    c.get(Calendar.YEAR) == currentYear
                }
                else -> true
            }
        }.sortedBy { it.effectiveBillingDateEpoch() }
    }

    val totalAmount = remember(matchingTxs) { matchingTxs.sumOf { it.amountTry } }
    val totalConsumption = remember(matchingTxs) { matchingTxs.sumOf { it.consumptionAmount ?: 0.0 } }
    val hasConsumption = totalConsumption > 0.0
    var metricMode by remember(hasConsumption) { mutableIntStateOf(if (hasConsumption) 0 else 1) } // 0: Tüketim, 1: Tutar (TL)
    val showConsumptionMetric = metricMode == 0 && hasConsumption

    val totalDays = remember(matchingTxs) { matchingTxs.sumOf { (it.readingDays ?: 30).coerceAtLeast(1) } }
    val primaryUnit = remember(matchingTxs, category, isEn) {
        matchingTxs.firstOrNull { !it.consumptionUnit.isNullOrBlank() }?.consumptionUnit?.let {
            UtilityBrandCatalog.normalizeUnit(it, category)
        } ?: UtilityBrandCatalog.defaultUnitForCategory(category).ifBlank { if (isEn) "unit" else "birim" }
    }

    val monthFormat = remember(lang, tz) {
        SimpleDateFormat("MMM yy", locale).apply { timeZone = tz }
    }
    val dayFormat = remember(lang, tz) {
        SimpleDateFormat("dd MMM", locale).apply { timeZone = tz }
    }

    val monthlyBuckets = remember(matchingTxs, tz) {
        matchingTxs.groupBy { tx ->
            val c = Calendar.getInstance(tz).apply { timeInMillis = tx.effectiveBillingDateEpoch() }
            c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH)
        }.toSortedMap()
    }
    val yearlyBuckets = remember(matchingTxs, tz) {
        matchingTxs.groupBy { tx ->
            val c = Calendar.getInstance(tz).apply { timeInMillis = tx.effectiveBillingDateEpoch() }
            c.get(Calendar.YEAR)
        }.toSortedMap()
    }

    val chartPoints = remember(matchingTxs, monthlyBuckets, yearlyBuckets, granularity, showConsumptionMetric, monthFormat, dayFormat) {
        when (granularity) {
            // Aylık
            0 -> monthlyBuckets.entries.map { (_, list) ->
                val label = monthFormat.format(Date(list.first().effectiveBillingDateEpoch()))
                val value = if (showConsumptionMetric) {
                    list.sumOf { it.consumptionAmount ?: 0.0 }
                } else {
                    list.sumOf { it.amountTry }
                }
                label to value
            }
            // Günlük Ort.
            1 -> matchingTxs.map { tx ->
                val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                val label = dayFormat.format(Date(tx.effectiveBillingDateEpoch()))
                val value = if (showConsumptionMetric) {
                    (tx.consumptionAmount ?: 0.0) / days
                } else {
                    tx.amountTry / days
                }
                label to value
            }
            // Yıllık
            else -> yearlyBuckets.entries.map { (year, list) ->
                val label = year.toString()
                val value = if (showConsumptionMetric) {
                    list.sumOf { it.consumptionAmount ?: 0.0 }
                } else {
                    list.sumOf { it.amountTry }
                }
                label to value
            }
        }
    }

    val monthCount = monthlyBuckets.size.coerceAtLeast(1)
    val billCount = matchingTxs.size.coerceAtLeast(1)
    val monthlyAvgAmount = if (matchingTxs.isNotEmpty()) totalAmount / monthCount else 0.0
    val monthlyAvgCons = if (matchingTxs.isNotEmpty() && hasConsumption) totalConsumption / monthCount else 0.0
    val yearlyProjAmount = monthlyAvgAmount * 12.0
    val dailyAvgAmount = if (matchingTxs.isNotEmpty() && totalDays > 0) totalAmount / totalDays else 0.0
    val dailyAvgCons = if (matchingTxs.isNotEmpty() && totalDays > 0 && hasConsumption) totalConsumption / totalDays else 0.0
    val billAvgAmount = if (matchingTxs.isNotEmpty()) totalAmount / billCount else 0.0
    val billAvgCons = if (matchingTxs.isNotEmpty() && hasConsumption) totalConsumption / billCount else 0.0
    val unitPriceAvg = if (hasConsumption && totalConsumption > 0.0) totalAmount / totalConsumption else 0.0
    val chartAvgValue = if (chartPoints.isNotEmpty()) chartPoints.sumOf { it.second } / chartPoints.size else 0.0

    val chartTitle = remember(granularity, showConsumptionMetric, primaryUnit, isEn) {
        val metricLabel = if (showConsumptionMetric) {
            "${if (isEn) "Consumption" else "Tüketim"} ($primaryUnit)"
        } else {
            if (isEn) "Bill Amount (TRY)" else "Fatura Tutarı (TL)"
        }
        val periodLabel = when (granularity) {
            0 -> if (isEn) "Monthly" else "Aylık"
            1 -> if (isEn) "Daily Avg" else "Günlük Ort."
            else -> if (isEn) "Yearly" else "Yıllık"
        }
        "$periodLabel $metricLabel"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (providerFilter.isNullOrBlank()) {
                "${localizedCategoryName(category, lang)} ${if (isEn) "Consumption" else "Tüketim Analizi"}"
            } else {
                "$providerFilter • ${localizedCategoryName(category, lang)}"
            },
            accentColor = brand.primaryColor,
            onDismiss = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Badge
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = brand.primaryColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, brand.primaryColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UtilityBrandBadge(
                            provider = providerFilter,
                            category = category,
                            size = 42.dp
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = providerFilter?.takeIf { it.isNotBlank() } ?: brand.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${matchingTxs.size} ${if (isEn) "bills" else "fatura"} • ${if (isEn) "by issue date" else "kesilme tarihine göre"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            StatusPill(
                                text = FinanceFormatters.formatMoney(totalAmount),
                                tint = brand.primaryColor
                            )
                            if (hasConsumption) {
                                Text(
                                    text = "${"%.1f".format(totalConsumption)} $primaryUnit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.primaryColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Range & Chart Mode Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rangeFilter == 0,
                        onClick = { rangeFilter = 0 },
                        label = { Text(if (isEn) "Last 6 Mo" else "Son 6 Ay") }
                    )
                    FilterChip(
                        selected = rangeFilter == 1,
                        onClick = { rangeFilter = 1 },
                        label = { Text(if (isEn) "This Year" else "Bu Yıl") }
                    )
                    FilterChip(
                        selected = rangeFilter == 2,
                        onClick = { rangeFilter = 2 },
                        label = { Text(if (isEn) "All" else "Tümü") }
                    )
                    Spacer(Modifier.size(4.dp))
                    FilterChip(
                        selected = chartMode == 0,
                        onClick = { chartMode = 0 },
                        label = { Text(if (isEn) "Line" else "Çizgi") }
                    )
                    FilterChip(
                        selected = chartMode == 1,
                        onClick = { chartMode = 1 },
                        label = { Text(if (isEn) "Bar" else "Sütun") }
                    )
                }

                // Granularity & Metric Toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = granularity == 0,
                        onClick = { granularity = 0 },
                        label = { Text(if (isEn) "Monthly" else "Aylık") }
                    )
                    FilterChip(
                        selected = granularity == 1,
                        onClick = { granularity = 1 },
                        label = { Text(if (isEn) "Daily Avg" else "Günlük") }
                    )
                    FilterChip(
                        selected = granularity == 2,
                        onClick = { granularity = 2 },
                        label = { Text(if (isEn) "Yearly" else "Yıllık") }
                    )
                }

                // 2x2 KPI Summary (Monthly, Daily, Yearly, Bill Avg)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UtilityKpiCard(
                            title = if (isEn) "Monthly Avg" else "Aylık Ort.",
                            value = if (showConsumptionMetric) "${"%.1f".format(monthlyAvgCons)} $primaryUnit"
                            else FinanceFormatters.formatMoney(monthlyAvgAmount),
                            sub = if (showConsumptionMetric) FinanceFormatters.formatMoney(monthlyAvgAmount)
                            else if (hasConsumption) "${"%.1f".format(monthlyAvgCons)} $primaryUnit" else null,
                            accent = brand.primaryColor,
                            modifier = Modifier.weight(1f)
                        )
                        UtilityKpiCard(
                            title = if (isEn) "Daily Avg" else "Günlük Ort.",
                            value = if (showConsumptionMetric) "${"%.2f".format(dailyAvgCons)} $primaryUnit"
                            else FinanceFormatters.formatMoney(dailyAvgAmount),
                            sub = if (showConsumptionMetric) FinanceFormatters.formatMoney(dailyAvgAmount)
                            else if (hasConsumption) "${"%.2f".format(dailyAvgCons)} $primaryUnit" else null,
                            accent = brand.primaryColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UtilityKpiCard(
                            title = if (isEn) "Yearly Est." else "Yıllık Tahmin",
                            value = if (showConsumptionMetric) "${"%.1f".format(dailyAvgCons * 365)} $primaryUnit"
                            else FinanceFormatters.formatMoney(yearlyProjAmount),
                            sub = if (showConsumptionMetric) FinanceFormatters.formatMoney(yearlyProjAmount)
                            else if (hasConsumption) "${"%.1f".format(dailyAvgCons * 365)} $primaryUnit" else null,
                            accent = brand.primaryColor,
                            modifier = Modifier.weight(1f)
                        )
                        UtilityKpiCard(
                            title = if (isEn) "Per Bill Avg" else "Fatura Ort.",
                            value = if (showConsumptionMetric) "${"%.1f".format(billAvgCons)} $primaryUnit"
                            else FinanceFormatters.formatMoney(billAvgAmount),
                            sub = if (unitPriceAvg > 0.0) {
                                "${"%.2f".format(unitPriceAvg)} ₺/$primaryUnit"
                            } else null,
                            accent = brand.primaryColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Chart
                if (chartPoints.isNotEmpty()) {
                    ModalSectionCard(accentColor = brand.primaryColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = brand.primaryColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, brand.primaryColor.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { metricMenuOpen = true }
                                        .testTag("utility_chart_metric_dropdown")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (showConsumptionMetric) primaryUnit else "TL",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = brand.primaryColor,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = if (isEn) "Select chart metric" else "Grafik metriğini seç",
                                            tint = brand.primaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = metricMenuOpen,
                                    onDismissRequest = { metricMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) "TL • Bill Amount" else "TL • Fatura Tutarı",
                                                fontWeight = if (!showConsumptionMetric) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            metricMode = 1
                                            metricMenuOpen = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        enabled = hasConsumption,
                                        text = {
                                            Text(
                                                text = "$primaryUnit • ${if (isEn) "Usage" else "Tüketim"}",
                                                fontWeight = if (showConsumptionMetric) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            metricMode = 0
                                            metricMenuOpen = false
                                        }
                                    )
                                }
                            }
                            Text(
                                text = "${if (isEn) "Avg" else "Ort"}: " + if (showConsumptionMetric) {
                                    "${"%.1f".format(chartAvgValue)} $primaryUnit"
                                } else {
                                    FinanceFormatters.formatMoney(chartAvgValue)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.primaryColor
                            )
                        }
                        if (!hasConsumption) {
                            Text(
                                text = if (isEn) {
                                    "Add consumption values ($primaryUnit) when scanning or editing bills to plot usage charts."
                                } else {
                                    "Tüketim grafiği için faturaları taratırken veya düzenlerken tüketim ($primaryUnit) değeri girin."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val unitSuffix = if (showConsumptionMetric) primaryUnit else "₺"
                        if (chartMode == 0) {
                            LineSeriesChart(
                                points = chartPoints,
                                lineColor = brand.primaryColor,
                                unitSuffix = unitSuffix
                            )
                        } else {
                            SimpleBarChart(
                                bars = chartPoints,
                                barColor = brand.primaryColor,
                                unitSuffix = unitSuffix
                            )
                        }
                    }
                }

                // Consumption Table (based on Kesilme Tarihi)
                ModalSectionCard(accentColor = InfoBlue) {
                    Text(
                        text = if (isEn) "Consumption Table (by Issue Date)" else "Tüketim Tablosu (Kesilme Tarihi)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (matchingTxs.isEmpty()) {
                        Text(
                            text = if (isEn) "No utility bills found for this period." else "Bu dönem için fatura kaydı bulunamadı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(if (isEn) "Issue" else "Kesilme", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                            Text(if (isEn) "Usage" else "Tüketim", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
                            Text(if (isEn) "Days" else "Gün", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                            Text(if (isEn) "Amount" else "Tutar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
                            Text(if (isEn) "Unit" else "TL/Br", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
                        }
                        HorizontalDivider()
                        matchingTxs.sortedByDescending { it.effectiveBillingDateEpoch() }.forEach { tx ->
                            val cons = tx.consumptionAmount ?: 0.0
                            val unit = tx.consumptionUnit?.takeIf { it.isNotBlank() }?.let {
                                UtilityBrandCatalog.normalizeUnit(it, category)
                            } ?: primaryUnit
                            val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                            val unitPrice = if (cons > 0.0) tx.amountTry / cons else 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = FinanceFormatters.formatDate(tx.effectiveBillingDateEpoch(), timeZoneId),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.2f)
                                )
                                Column(
                                    modifier = Modifier.weight(1.2f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = if (cons > 0.0) "${"%.1f".format(cons)} $unit" else "-",
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.End,
                                        maxLines = 1
                                    )
                                    if (cons > 0.0) {
                                        Text(
                                            text = "${"%.2f".format(cons / days)}/${if (isEn) "d" else "gün"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "$days",
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.55f)
                                )
                                Text(
                                    text = FinanceFormatters.formatMoney(tx.amountTry),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1.2f)
                                )
                                Text(
                                    text = if (unitPrice > 0.0) "${"%.2f".format(unitPrice)}" else "-",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.primaryColor,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.85f)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityKpiCard(
    title: String,
    value: String,
    sub: String?,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sub.isNullOrBlank()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
