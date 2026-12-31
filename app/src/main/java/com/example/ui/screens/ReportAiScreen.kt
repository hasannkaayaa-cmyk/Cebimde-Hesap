package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.AiAnomalyFinding
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.ChatMessage
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.CompactFilterDropdown
import com.example.ui.components.CompactMultiSelectDropdown
import com.example.ui.components.DualBarComparisonChart
import com.example.ui.components.LineSeriesChart
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.UtilityBrandBadge
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun ReportAiScreen(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    chatMessages: List<ChatMessage>,
    streamingAiReply: String?,
    isAiBusy: Boolean,
    aiAnomaly: AiAnomalyFinding?,
    onOpenAiChat: () -> Unit,
    onOpenExport: () -> Unit,
    onJumpToTransaction: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val allKey = "ALL"
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val liveQuotes by viewModel.quotes.collectAsStateWithLifecycle()
    val tz = remember(prefs.timeZoneId) { TimeZone.getTimeZone(prefs.timeZoneId) }

    val currentYear = remember(tz) { Calendar.getInstance(tz).get(Calendar.YEAR) }
    val availableYears = remember(transactions, debts, currentYear, tz) {
        val years = mutableSetOf(currentYear, 2026, 2025, 2024)
        val cal = Calendar.getInstance(tz)
        transactions.forEach {
            cal.timeInMillis = it.paymentDateEpoch
            years.add(cal.get(Calendar.YEAR))
        }
        debts.forEach {
            cal.timeInMillis = it.borrowDateEpoch
            years.add(cal.get(Calendar.YEAR))
        }
        listOf(allKey) + years.sortedDescending().map { it.toString() }
    }

    val monthOptions = remember(isEn, strings.allMonths) {
        if (isEn) {
            listOf(
                -1 to strings.allMonths,
                0 to "January",
                1 to "February",
                2 to "March",
                3 to "April",
                4 to "May",
                5 to "June",
                6 to "July",
                7 to "August",
                8 to "September",
                9 to "October",
                10 to "November",
                11 to "December"
            )
        } else {
            listOf(
                -1 to strings.allMonths,
                0 to "Ocak",
                1 to "Şubat",
                2 to "Mart",
                3 to "Nisan",
                4 to "Mayıs",
                5 to "Haziran",
                6 to "Temmuz",
                7 to "Ağustos",
                8 to "Eylül",
                9 to "Ekim",
                10 to "Kasım",
                11 to "Aralık"
            )
        }
    }

    var selectedYearFilter by remember { mutableStateOf(allKey) }
    var yearDropdownExpanded by remember { mutableStateOf(false) }
    var selectedMonthIndex by remember { mutableIntStateOf(-1) }
    var monthDropdownExpanded by remember { mutableStateOf(false) }
    val selectedMonthLabel = monthOptions.firstOrNull { it.first == selectedMonthIndex }?.second ?: strings.allMonths
    val yearDisplayLabel = if (selectedYearFilter == allKey) strings.allLabel else selectedYearFilter
    val periodDisplayTitle = buildString {
        append(yearDisplayLabel)
        if (selectedMonthIndex >= 0) {
            append(" / ")
            append(selectedMonthLabel)
        }
    }

    val activeTx = remember(transactions, selectedYearFilter, selectedMonthIndex, tz) {
        val cal = Calendar.getInstance(tz)
        transactions.filter { tx ->
            if (tx.deleted || tx.archived || tx.hidden) return@filter false
            cal.timeInMillis = tx.paymentDateEpoch
            val yearOk = selectedYearFilter == allKey || cal.get(Calendar.YEAR).toString() == selectedYearFilter
            val monthOk = selectedMonthIndex < 0 || cal.get(Calendar.MONTH) == selectedMonthIndex
            yearOk && monthOk
        }
    }

    val activeDebts = remember(debts, selectedYearFilter, selectedMonthIndex, tz) {
        val cal = Calendar.getInstance(tz)
        debts.filter { d ->
            if (d.deleted || d.archived || d.hidden) return@filter false
            cal.timeInMillis = d.borrowDateEpoch
            val yearOk = selectedYearFilter == allKey || cal.get(Calendar.YEAR).toString() == selectedYearFilter
            val monthOk = selectedMonthIndex < 0 || cal.get(Calendar.MONTH) == selectedMonthIndex
            yearOk && monthOk
        }
    }

    val activeAcc = remember(accounts) {
        accounts.filter { !it.deleted && !it.archived }
    }

    val totalIncome = remember(activeTx) { activeTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry } }
    val totalExpense = remember(activeTx) { activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry } }
    val totalVat = remember(activeTx) { activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.vatAmount } }
    val netBalance = totalIncome - totalExpense
    val totalDebt = remember(activeDebts, activeAcc, liveQuotes) {
        activeDebts.filter { it.direction != "LENT" }.sumOf {
            it.remainingAmount * viewModel.tryRateFor(it.currency)
        } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf {
            (-it.netCardBalance()).coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
        }
    }
    val totalLent = remember(activeDebts, liveQuotes) {
        activeDebts.filter { it.direction == "LENT" }.sumOf {
            it.remainingAmount * viewModel.tryRateFor(it.currency)
        }
    }

    val expenseByCategory = remember(activeTx) {
        activeTx.filter { it.kind == "EXPENSE" }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { (_, list) -> list.sumOf { it.amountTry } }
            .entries
            .sortedByDescending { it.value }
    }

    val monthlyBars = remember(activeTx, selectedYearFilter, selectedMonthIndex, isEn, tz) {
        val monthLabels = if (isEn) {
            listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        } else {
            listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
        }
        val targetBuckets: List<Pair<Int, Int>> = if (selectedYearFilter != allKey && selectedMonthIndex >= 0) {
            listOf((selectedYearFilter.toIntOrNull() ?: currentYear) to selectedMonthIndex)
        } else {
            val baseCal = Calendar.getInstance(tz)
            val selectedYr = selectedYearFilter.toIntOrNull()
            if (selectedYr != null && selectedYr != baseCal.get(Calendar.YEAR)) {
                baseCal.set(Calendar.YEAR, selectedYr)
                baseCal.set(Calendar.MONTH, Calendar.DECEMBER)
            }
            (5 downTo 0).map { offset ->
                val c = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
                c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
            }
        }
        val cal = Calendar.getInstance(tz)
        targetBuckets.map { (yr, mIdx) ->
            val monthTx = activeTx.filter {
                cal.timeInMillis = it.paymentDateEpoch
                cal.get(Calendar.YEAR) == yr && cal.get(Calendar.MONTH) == mIdx
            }
            val inc = monthTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
            val exp = monthTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
            Triple(monthLabels[mIdx], inc, exp)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Year + Month Filter Dropdowns + Export button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    OutlinedButton(
                        onClick = { yearDropdownExpanded = true },
                        modifier = Modifier.testTag("report_year_filter_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("${if (isEn) "Year" else "Yıl"}: $yearDisplayLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = yearDropdownExpanded,
                        onDismissRequest = { yearDropdownExpanded = false }
                    ) {
                        availableYears.forEach { yr ->
                            DropdownMenuItem(
                                text = { Text(if (yr == allKey) strings.allLabel else yr) },
                                onClick = {
                                    selectedYearFilter = yr
                                    yearDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { monthDropdownExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_month_filter_button")
                    ) {
                        Text(
                            text = if (selectedMonthIndex < 0) {
                                if (isEn) "Month: All" else "Ay: Tümü"
                            } else selectedMonthLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.size(2.dp))
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = monthDropdownExpanded,
                        onDismissRequest = { monthDropdownExpanded = false }
                    ) {
                        monthOptions.forEach { (idx, mLabel) ->
                            DropdownMenuItem(
                                text = { Text(mLabel) },
                                onClick = {
                                    selectedMonthIndex = idx
                                    monthDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenExport,
                    modifier = Modifier.testTag("report_export_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isEn) "Export" else "Aktar", maxLines = 1)
                }
            }
        }

        // Categorical Financial Summary Table
        item {
            com.example.ui.components.FintechSurfaceCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isEn) "Categorical Summary ($periodDisplayTitle)" else "Kategorik Özet Tablosu ($periodDisplayTitle)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider()
                    ReportSummaryRow(strings.totalIncome, FinanceFormatters.formatMoney(totalIncome), IncomeGreen)
                    ReportSummaryRow(strings.totalExpense, FinanceFormatters.formatMoney(totalExpense), ExpenseRed)
                    ReportSummaryRow(
                        if (isEn) "Net Cash Balance" else "Net Bütçe Dengesi",
                        FinanceFormatters.formatMoney(netBalance),
                        if (netBalance >= 0) IncomeGreen else ExpenseRed
                    )
                    ReportSummaryRow(if (isEn) "Total VAT Paid" else "Ödenen Toplam KDV", FinanceFormatters.formatMoney(totalVat), WarningAmber)
                    ReportSummaryRow(if (isEn) "Total Debt & Cards" else "Toplam Borç & Kart", FinanceFormatters.formatMoney(totalDebt), ExpenseRed)
                    ReportSummaryRow(strings.totalReceivable, FinanceFormatters.formatMoney(totalLent), InfoBlue)
                }
            }
        }

        // Monthly Income vs Expense Bar Chart with smooth transition
        item {
            com.example.ui.components.FintechSurfaceCard(
                accentColor = IncomeGreen,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = Triple(periodDisplayTitle, monthlyBars, selectedMonthIndex),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "report_bars_transition"
                ) { (_, bars, _) ->
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isEn) "Income / Expense Comparison ($periodDisplayTitle)" else "Gelir / Gider Karşılaştırması ($periodDisplayTitle)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        DualBarComparisonChart(
                            items = bars,
                            primaryLabel = if (isEn) "Income" else "Gelir",
                            secondaryLabel = if (isEn) "Expense" else "Gider",
                            primaryColor = IncomeGreen,
                            secondaryColor = ExpenseRed
                        )
                    }
                }
            }
        }

        // Category Expense Donut Chart + Table
        item {
            com.example.ui.components.FintechSurfaceCard(
                accentColor = InfoBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isEn) "Expense Category Breakdown" else "Gider Kategorileri Dağılımı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (expenseByCategory.isEmpty()) {
                        Text(
                            text = if (isEn) "No expense records for period ($periodDisplayTitle)." else "Seçili dönem ($periodDisplayTitle) için gider kaydı bulunmuyor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val palette = listOf(
                            MaterialTheme.colorScheme.primary,
                            GoldAccent,
                            InfoBlue,
                            ExpenseRed,
                            WarningAmber,
                            IncomeGreen,
                            Color(0xFF7C3AED),
                            Color(0xFF0D9488)
                        )
                        val slices = expenseByCategory.mapIndexed { idx, entry ->
                            ChartSlice(
                                label = localizedCategoryName(entry.key, lang),
                                value = entry.value,
                                color = palette[idx % palette.size]
                            )
                        }
                        CategoryDonutChart(
                            slices = slices,
                            centerTitle = if (isEn) "Expense" else "Gider",
                            centerValue = FinanceFormatters.formatMoney(totalExpense)
                        )
                        HorizontalDivider()
                        expenseByCategory.forEach { (cat, sum) ->
                            val pct = if (totalExpense > 0) (sum / totalExpense) * 100.0 else 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(localizedCategoryName(cat, lang), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${FinanceFormatters.formatMoney(sum)} (${"%.1f".format(pct)}%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card / Checking Category Spending Pie Chart
        item {
            var selectedAccountId by remember { mutableStateOf("ALL") }
            var accountDropdownExpanded by remember { mutableStateOf(false) }
            val chosenAcc = activeAcc.firstOrNull { it.id == selectedAccountId }
            val accountExpenses = remember(activeTx, selectedAccountId, chosenAcc) {
                activeTx.filter { tx ->
                    tx.kind == "EXPENSE" && tx.amountTry > 0.0 && (
                        selectedAccountId == "ALL" ||
                            tx.accountId == selectedAccountId ||
                            (chosenAcc?.last4Digits != null && tx.cardLast4 == chosenAcc.last4Digits)
                        )
                }
            }
            val accCatSlices = remember(accountExpenses, lang) {
                accountExpenses.groupBy { it.category.ifBlank { "Diğer" } }
                    .entries
                    .sortedByDescending { it.value.sumOf { t -> t.amountTry } }
                    .map { (cat, list) ->
                        ChartSlice(
                            label = localizedCategoryName(cat, lang),
                            value = list.sumOf { it.amountTry },
                            color = Color.Unspecified
                        )
                    }
            }
            val accTotalSpend = remember(accountExpenses) { accountExpenses.sumOf { it.amountTry } }

            com.example.ui.components.FintechSurfaceCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isEn) "Cards & Accounts Spending Pie" else "Kart & Hesap Harcama Dağılımı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box {
                        OutlinedButton(onClick = { accountDropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = chosenAcc?.let { "${it.bankName} • ${it.accountName}" }
                                    ?: (if (isEn) "All Cards & Accounts" else "Tüm Kartlar & Hesaplar"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = accountDropdownExpanded, onDismissRequest = { accountDropdownExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "All Cards & Accounts" else "Tüm Kartlar & Hesaplar") },
                                onClick = { selectedAccountId = "ALL"; accountDropdownExpanded = false }
                            )
                            activeAcc.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text("${acc.bankName} • ${acc.accountName}") },
                                    onClick = { selectedAccountId = acc.id; accountDropdownExpanded = false }
                                )
                            }
                        }
                    }
                    if (accCatSlices.isEmpty()) {
                        Text(
                            text = if (isEn) "No card/account spending for this period." else "Seçili hesap ve dönem için harcama bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        CategoryDonutChart(
                            slices = accCatSlices,
                            centerTitle = if (isEn) "Spent" else "Harcama",
                            centerValue = FinanceFormatters.formatMoney(accTotalSpend)
                        )
                    }
                }
            }
        }

        // Utility Consumption Comparative Chart & Table (based on Kesilme Tarihi)
        item {
            val utilityCats = remember { listOf("Doğalgaz", "Elektrik", "Su", "İnternet", "Telefon", "Abonelik") }
            var selectedUtilCat by remember { mutableStateOf("ALL") }
            var utilBarChart by remember { mutableStateOf(false) }
            var utilGranularity by remember { mutableIntStateOf(0) } // 0: Aylık, 1: Günlük Ort., 2: Yıllık
            var utilShowConsumption by remember { mutableStateOf(true) }

            val utilityTxs = remember(activeTx, selectedUtilCat) {
                activeTx.filter { tx ->
                    if (tx.kind != "EXPENSE") return@filter false
                    val normCat = com.example.ui.components.UtilityBrandCatalog.normalizeUtilityCategory(tx.category)
                    normCat in utilityCats && (selectedUtilCat == "ALL" || normCat == selectedUtilCat)
                }.sortedBy { it.effectiveBillingDateEpoch() }
            }
            val selectedTotalCons = remember(utilityTxs) { utilityTxs.sumOf { it.consumptionAmount ?: 0.0 } }
            val selectedUnit = remember(utilityTxs, selectedUtilCat) {
                utilityTxs.firstOrNull { !it.consumptionUnit.isNullOrBlank() }?.consumptionUnit?.let {
                    com.example.ui.components.UtilityBrandCatalog.normalizeUnit(it, selectedUtilCat)
                } ?: com.example.ui.components.UtilityBrandCatalog.defaultUnitForCategory(selectedUtilCat)
            }
            val useConsumptionPlot = selectedUtilCat != "ALL" && utilShowConsumption && selectedTotalCons > 0.0

            val monthFmt = remember(lang, tz) { SimpleDateFormat("MMM yy", if (isEn) Locale.ENGLISH else Locale("tr", "TR")).apply { timeZone = tz } }
            val dayFmt = remember(lang, tz) { SimpleDateFormat("dd MMM", if (isEn) Locale.ENGLISH else Locale("tr", "TR")).apply { timeZone = tz } }
            val utilPoints = remember(utilityTxs, selectedUtilCat, utilGranularity, useConsumptionPlot, monthFmt, dayFmt, tz) {
                if (selectedUtilCat == "ALL") {
                    utilityTxs.groupBy { com.example.ui.components.UtilityBrandCatalog.normalizeUtilityCategory(it.category) }
                        .map { (cat, list) -> localizedCategoryName(cat, lang) to list.sumOf { it.amountTry } }
                } else {
                    when (utilGranularity) {
                        0 -> utilityTxs.groupBy { tx ->
                            val c = Calendar.getInstance(tz).apply { timeInMillis = tx.effectiveBillingDateEpoch() }
                            c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH)
                        }.toSortedMap().entries.map { (_, list) ->
                            val lbl = monthFmt.format(java.util.Date(list.first().effectiveBillingDateEpoch()))
                            val value = if (useConsumptionPlot) list.sumOf { it.consumptionAmount ?: 0.0 } else list.sumOf { it.amountTry }
                            lbl to value
                        }
                        1 -> utilityTxs.map { tx ->
                            val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                            val lbl = dayFmt.format(java.util.Date(tx.effectiveBillingDateEpoch()))
                            val value = if (useConsumptionPlot) (tx.consumptionAmount ?: 0.0) / days else tx.amountTry / days
                            lbl to value
                        }
                        else -> utilityTxs.groupBy { tx ->
                            val c = Calendar.getInstance(tz).apply { timeInMillis = tx.effectiveBillingDateEpoch() }
                            c.get(Calendar.YEAR)
                        }.toSortedMap().entries.map { (year, list) ->
                            val value = if (useConsumptionPlot) list.sumOf { it.consumptionAmount ?: 0.0 } else list.sumOf { it.amountTry }
                            year.toString() to value
                        }
                    }
                }
            }

            com.example.ui.components.FintechSurfaceCard(
                accentColor = WarningAmber,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ElectricBolt, contentDescription = null, tint = WarningAmber)
                            Column {
                                Text(
                                    text = if (isEn) "Utility Consumption Comparison" else "Fatura Tüketim Karşılaştırması",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) "Based on invoice issue date" else "Kesilme tarihine göre hesaplanır",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val utilCatOptions = remember(utilityCats, lang, strings.allLabel) {
                            buildList {
                                add(Triple("ALL", strings.allLabel, true))
                                utilityCats.forEach { cat ->
                                    add(Triple(cat, localizedCategoryName(cat, lang), true))
                                }
                            }
                        }
                        val selectedUtilLabel = if (selectedUtilCat == "ALL") {
                            strings.allLabel
                        } else {
                            localizedCategoryName(selectedUtilCat, lang)
                        }
                        CompactFilterDropdown(
                            label = if (isEn) "Category" else "Fatura Türü",
                            selectedText = selectedUtilLabel,
                            options = utilCatOptions,
                            selectedValue = selectedUtilCat,
                            onSelect = { selectedUtilCat = it },
                            accentColor = WarningAmber,
                            modifier = Modifier.weight(1.25f),
                            testTag = "utility_category_dropdown"
                        )
                        CompactFilterDropdown(
                            label = if (isEn) "Chart" else "Grafik",
                            selectedText = if (utilBarChart) (if (isEn) "Bar" else "Sütun") else (if (isEn) "Line" else "Çizgi"),
                            options = listOf(
                                Triple(false, if (isEn) "Line" else "Çizgi", true),
                                Triple(true, if (isEn) "Bar" else "Sütun", true)
                            ),
                            selectedValue = utilBarChart,
                            onSelect = { utilBarChart = it },
                            accentColor = WarningAmber,
                            modifier = Modifier.weight(0.95f),
                            testTag = "utility_chart_type_dropdown"
                        )
                    }
                    if (selectedUtilCat != "ALL") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val granLabel = when (utilGranularity) {
                                0 -> if (isEn) "Monthly" else "Aylık"
                                1 -> if (isEn) "Daily" else "Günlük"
                                else -> if (isEn) "Yearly" else "Yıllık"
                            }
                            CompactFilterDropdown(
                                label = if (isEn) "Period" else "Periyot",
                                selectedText = granLabel,
                                options = listOf(
                                    Triple(0, if (isEn) "Monthly" else "Aylık", true),
                                    Triple(1, if (isEn) "Daily" else "Günlük", true),
                                    Triple(2, if (isEn) "Yearly" else "Yıllık", true)
                                ),
                                selectedValue = utilGranularity,
                                onSelect = { utilGranularity = it },
                                accentColor = WarningAmber,
                                modifier = Modifier.weight(1f),
                                testTag = "utility_granularity_dropdown"
                            )
                            CompactFilterDropdown(
                                label = if (isEn) "Unit" else "Birim",
                                selectedText = if (useConsumptionPlot) selectedUnit else "TL",
                                options = listOf(
                                    Triple(true, selectedUnit, selectedTotalCons > 0.0),
                                    Triple(false, "TL", true)
                                ),
                                selectedValue = useConsumptionPlot,
                                onSelect = { utilShowConsumption = it },
                                accentColor = WarningAmber,
                                modifier = Modifier.weight(1f),
                                testTag = "utility_unit_dropdown"
                            )
                        }
                    }
                    if (utilityTxs.isEmpty()) {
                        Text(
                            text = if (isEn) "No utility bill entries for selected period." else "Seçili dönem için fatura kaydı bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (selectedUtilCat != "ALL") {
                            val totalAmt = utilityTxs.sumOf { it.amountTry }
                            val totalDays = utilityTxs.sumOf { (it.readingDays ?: 30).coerceAtLeast(1) }.coerceAtLeast(1)
                            val avgPerBill = if (useConsumptionPlot) "${"%.1f".format(selectedTotalCons / utilityTxs.size)} $selectedUnit"
                            else FinanceFormatters.formatMoney(totalAmt / utilityTxs.size)
                            val avgDaily = if (useConsumptionPlot) "${"%.2f".format(selectedTotalCons / totalDays)} $selectedUnit"
                            else FinanceFormatters.formatMoney(totalAmt / totalDays)
                            Text(
                                text = "${if (isEn) "Avg/bill" else "Ort./fatura"}: $avgPerBill • ${if (isEn) "Daily" else "Günlük"}: $avgDaily",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        val utilUnitSuffix = if (useConsumptionPlot) selectedUnit else "₺"
                        if (utilBarChart) {
                            SimpleBarChart(bars = utilPoints, barColor = WarningAmber, unitSuffix = utilUnitSuffix)
                        } else {
                            LineSeriesChart(points = utilPoints, lineColor = WarningAmber, unitSuffix = utilUnitSuffix)
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isEn) "Bill / Category" else "Fatura / Kategori", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                            Text(if (isEn) "Usage" else "Tüketim", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                            Text(if (isEn) "Avg/Unit" else "TL/Br", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                        }
                        utilityTxs.groupBy { com.example.ui.components.UtilityBrandCatalog.normalizeUtilityCategory(it.category) }.forEach { (cat, list) ->
                            val sumCons = list.sumOf { it.consumptionAmount ?: 0.0 }
                            val sumTry = list.sumOf { it.amountTry }
                            val unit = list.firstOrNull { !it.consumptionUnit.isNullOrBlank() }?.consumptionUnit?.let {
                                com.example.ui.components.UtilityBrandCatalog.normalizeUnit(it, cat)
                            } ?: com.example.ui.components.UtilityBrandCatalog.defaultUnitForCategory(cat)
                            val avgUnit = if (sumCons > 0.0) sumTry / sumCons else 0.0
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${localizedCategoryName(cat, lang)} (${list.size})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
                                Text(
                                    text = if (sumCons > 0.0) "${"%.1f".format(sumCons)} $unit" else FinanceFormatters.formatMoney(sumTry),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = if (avgUnit > 0.0) "${"%.2f".format(avgUnit)}₺" else "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarningAmber,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Family Member Comparison Chart (Multi-select + Pie/Bar toggle + Period filter)
        item {
            val allCandidateNames = remember(familyMembers, transactions) {
                val base = familyMembers.map { it.name }.toMutableList()
                transactions.mapNotNull { it.familyMember?.takeIf { n -> n.isNotBlank() } }.forEach { name ->
                    if (name !in base) base.add(name)
                }
                transactions.flatMap { it.assignedLineItemMembers() }.forEach { name ->
                    if (!com.example.model.isPersonalAssignee(name) && base.none { it.equals(name, ignoreCase = true) }) {
                        base.add(name)
                    }
                }
                val selfLabel = "Kişisel / Kendim"
                val familyLabel = "Aile"
                if (familyLabel !in base) base.add(0, familyLabel)
                if (selfLabel !in base) base.add(0, selfLabel)
                base
            }
            val selectedMembers = remember(allCandidateNames) {
                mutableStateListOf<String>().apply { addAll(allCandidateNames) }
            }
            var familyPeriod by remember { mutableIntStateOf(2) } // 0: Bu Ay, 1: Bu Yıl, 2: Tümü
            var familyPieMode by remember { mutableStateOf(true) }

            val famTxs = remember(transactions, familyPeriod, tz) {
                val now = Calendar.getInstance(tz)
                val curY = now.get(Calendar.YEAR)
                val curM = now.get(Calendar.MONTH)
                transactions.filter { tx ->
                    if (tx.deleted || tx.archived || tx.hidden || tx.kind != "EXPENSE") return@filter false
                    val c = Calendar.getInstance(tz).apply { timeInMillis = tx.paymentDateEpoch }
                    when (familyPeriod) {
                        0 -> c.get(Calendar.YEAR) == curY && c.get(Calendar.MONTH) == curM
                        1 -> c.get(Calendar.YEAR) == curY
                        else -> true
                    }
                }
            }
            val memberSums = remember(famTxs, selectedMembers.toList()) {
                selectedMembers.mapNotNull { memberName ->
                    val key = if (memberName == "Kişisel / Kendim") "" else memberName
                    val sum = famTxs.sumOf { tx -> tx.familyMemberExpenseShareTry(key) }
                    if (sum > 0.0) memberName to sum else null
                }
            }

            com.example.ui.components.FintechSurfaceCard(
                accentColor = Color(0xFF7C3AED),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = Color(0xFF7C3AED))
                        Text(
                            text = if (isEn) "Family Member Spending Comparison" else "Aile Bireyi Harcama Karşılaştırması",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val periodLabel = when (familyPeriod) {
                            0 -> if (isEn) "This Month" else "Bu Ay"
                            1 -> if (isEn) "This Year" else "Bu Yıl"
                            else -> strings.allLabel
                        }
                        CompactFilterDropdown(
                            label = if (isEn) "Period" else "Dönem",
                            selectedText = periodLabel,
                            options = listOf(
                                Triple(0, if (isEn) "This Month" else "Bu Ay", true),
                                Triple(1, if (isEn) "This Year" else "Bu Yıl", true),
                                Triple(2, strings.allLabel, true)
                            ),
                            selectedValue = familyPeriod,
                            onSelect = { familyPeriod = it },
                            accentColor = Color(0xFF7C3AED),
                            modifier = Modifier.weight(1f),
                            testTag = "family_period_dropdown"
                        )
                        CompactFilterDropdown(
                            label = if (isEn) "Chart" else "Grafik",
                            selectedText = if (familyPieMode) (if (isEn) "Pie" else "Pasta") else (if (isEn) "Bar" else "Çubuk"),
                            options = listOf(
                                Triple(true, if (isEn) "Pie" else "Pasta", true),
                                Triple(false, if (isEn) "Bar" else "Çubuk", true)
                            ),
                            selectedValue = familyPieMode,
                            onSelect = { familyPieMode = it },
                            accentColor = Color(0xFF7C3AED),
                            modifier = Modifier.weight(1f),
                            testTag = "family_chart_type_dropdown"
                        )
                    }
                    val membersSummary = when {
                        selectedMembers.isEmpty() -> if (isEn) "None selected" else "Seçim yok"
                        selectedMembers.size == allCandidateNames.size -> if (isEn) "All (${allCandidateNames.size})" else "Tümü (${allCandidateNames.size})"
                        selectedMembers.size <= 2 -> selectedMembers.joinToString(", ")
                        else -> if (isEn) "${selectedMembers.size} selected" else "${selectedMembers.size} kişi seçili"
                    }
                    CompactMultiSelectDropdown(
                        label = if (isEn) "Members" else "Bireyler",
                        summaryText = membersSummary,
                        items = allCandidateNames,
                        selectedItems = selectedMembers.toList(),
                        onToggleItem = { name, checked ->
                            if (checked) {
                                if (name !in selectedMembers) selectedMembers.add(name)
                            } else {
                                selectedMembers.remove(name)
                            }
                        },
                        onSelectAll = {
                            selectedMembers.clear()
                            selectedMembers.addAll(allCandidateNames)
                        },
                        onClearAll = { selectedMembers.clear() },
                        selectAllLabel = if (isEn) "Select All" else "Tümünü Seç",
                        clearLabel = if (isEn) "Clear" else "Temizle",
                        accentColor = Color(0xFF7C3AED),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "family_members_dropdown"
                    )
                    if (memberSums.isEmpty()) {
                        Text(
                            text = if (isEn) "No expense data for selected members & period." else "Seçili bireyler ve dönem için gider verisi bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val famTotal = memberSums.sumOf { it.second }
                        if (familyPieMode) {
                            CategoryDonutChart(
                                slices = memberSums.map { ChartSlice(it.first, it.second, Color.Unspecified) },
                                centerTitle = if (isEn) "Family" else "Toplam",
                                centerValue = FinanceFormatters.formatMoney(famTotal)
                            )
                        } else {
                            SimpleBarChart(bars = memberSums, barColor = Color(0xFF7C3AED), unitSuffix = "₺")
                        }
                    }
                }
            }
        }

        // Family Member Breakdown & KDV Summary
        item {
            val memberNames = buildList<String> {
                activeTx.forEach { tx ->
                    val fm = tx.familyMember?.trim().orEmpty()
                    val fmKey = if (com.example.model.isPersonalAssignee(fm)) "Kişisel / Kendim" else fm
                    if (fmKey.isNotEmpty() && none { it.equals(fmKey, ignoreCase = true) }) add(fmKey)
                    tx.assignedLineItemMembers().forEach { lm ->
                        val lmKey = if (com.example.model.isPersonalAssignee(lm)) "Kişisel / Kendim" else lm.trim()
                        if (lmKey.isNotEmpty() && none { it.equals(lmKey, ignoreCase = true) }) add(lmKey)
                    }
                }
            }
            val memberTotals = memberNames.mapNotNull { memberName ->
                val lookupKey = if (memberName == "Kişisel / Kendim") "" else memberName
                val inc = activeTx
                    .filter {
                        it.kind == "INCOME" && if (lookupKey.isBlank()) it.familyMember.isNullOrBlank()
                        else it.familyMember.equals(lookupKey, ignoreCase = true)
                    }
                    .sumOf { it.amountTry }
                val exp = activeTx
                    .filter { it.kind == "EXPENSE" }
                    .sumOf { it.familyMemberExpenseShareTry(lookupKey) }
                if (inc > 0.005 || exp > 0.005) Triple(memberName, inc, exp) else null
            }
            com.example.ui.components.FintechSurfaceCard(
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isEn) "Family Member & VAT Report" else "Aile Bireyi & KDV Raporu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val vatRatio = if (totalExpense > 0) (totalVat / totalExpense) * 100.0 else 0.0
                    Text(
                        text = if (isEn) {
                            "An average of ${"%.1f".format(vatRatio)}% of your expenses comes from VAT."
                        } else {
                            "Harcamalarınızın ortalama %${"%.1f".format(vatRatio)} kadarı KDV vergisinden oluşmaktadır."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (memberTotals.isNotEmpty() || familyMembers.isNotEmpty()) {
                        HorizontalDivider()
                        if (memberTotals.isEmpty()) {
                            Text(
                                text = if (isEn) {
                                    "No transactions assigned yet for ${familyMembers.size} registered family members."
                                } else {
                                    "Kayıtlı ${familyMembers.size} aile üyesi için henüz işlem atanmadı."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            memberTotals.forEach { (member, inc, exp) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(member, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "+${FinanceFormatters.formatMoney(inc)} / -${FinanceFormatters.formatMoney(exp)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gemini AI Analysis & Anomaly Card
        item {
            val latestAiReply = streamingAiReply
                ?: chatMessages.lastOrNull { !it.isUser && it.id != "welcome" }?.text

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(if (isEn) "AI Financial Report" else "Yapay Zekâ Finans Raporu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (isAiBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }

                    aiAnomaly?.let { finding ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    if (isEn) "AI Potential Error: ${finding.title}" else "YZ Hatalı Kayıt Uyarısı: ${finding.title}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (finding.summaryLine.isNotBlank()) {
                                    Text(
                                        text = finding.summaryLine,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(finding.reason, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        onJumpToTransaction(finding.transactionId)
                                        viewModel.markAnomalyAsValid(
                                            transactionId = finding.transactionId,
                                            silent = true,
                                            explicitFinding = finding
                                        )
                                    }) {
                                        Text(strings.editButton)
                                    }
                                    OutlinedButton(onClick = {
                                        viewModel.markAnomalyAsValid(
                                            transactionId = finding.transactionId,
                                            explicitFinding = finding
                                        )
                                    }) {
                                        Text(strings.correctButton)
                                    }
                                }
                            }
                        }
                    }

                    val smartSuggestions by viewModel.smartReminderSuggestions.collectAsStateWithLifecycle()
                    if (smartSuggestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEn) {
                                        "Suggested Auto-Pay & Reminders (${smartSuggestions.size})"
                                    } else {
                                        "Önerilen Hatırlatma & Talimatlar (${smartSuggestions.size})"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                smartSuggestions.forEach { sug ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                UtilityBrandBadge(
                                                    provider = sug.provider,
                                                    category = sug.category,
                                                    size = 36.dp
                                                )
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = sug.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    val meta = buildList {
                                                        add(localizedCategoryName(sug.category, lang))
                                                        add(if (isEn) "Day ${sug.suggestedDueDay}" else "Her ay ${sug.suggestedDueDay}. gün")
                                                        sug.cardLast4?.let { add("*$it") }
                                                        sug.contractNo?.let { add("#$it") }
                                                    }.joinToString(" • ")
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (sug.reason.isNotBlank()) {
                                                Text(
                                                    text = sug.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { viewModel.applySmartReminderSuggestion(sug) },
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text(if (isEn) "Set Up" else "Kur / Ekle", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.dismissSmartReminderSuggestion(sug.id) },
                                                    modifier = Modifier.weight(0.8f).height(48.dp)
                                                ) {
                                                    Text(if (isEn) "Dismiss" else "Kapat", maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!latestAiReply.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = latestAiReply,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (isEn) {
                                "Analyze all your income, expenses, debts, cards, and VAT entries with AI to get tailored savings & debt payoff recommendations."
                            } else {
                                "Tüm gelir, gider, borç, kart ve KDV kayıtlarınızı yapay zekâ ile tarayıp tasarruf ve borç kapatma raporu oluşturun."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = !isAiBusy,
                            onClick = {
                                val prompt = if (isEn) {
                                    "Analyze my financial data for period $periodDisplayTitle: overall position, debt-to-income ratio, VAT burden, and 3 concrete savings recommendations. Respond in English."
                                } else {
                                    "$periodDisplayTitle dönemi finansal verilerimi incele: genel durum, borç/gelir oranı, KDV yükü ve 3 somut tasarruf önerisi ver."
                                }
                                viewModel.sendAiChatMessage(prompt)
                            },
                            modifier = Modifier.weight(1f).testTag("ai_generate_report_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isEn) "AI Analysis" else "YZ Analizi Al")
                        }
                        OutlinedButton(
                            enabled = !isAiBusy,
                            onClick = { viewModel.runAiAnomalyScan() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isEn) "Scan Errors" else "Hata Tara")
                        }
                    }

                    OutlinedButton(
                        enabled = !isAiBusy,
                        onClick = { viewModel.runAiSmartReminderScan() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Detect Missing Auto-Pay & Reminders" else "Eksik Hatırlatma & Talimat Tara")
                    }

                    OutlinedButton(
                        onClick = onOpenAiChat,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        val savedCount = (chatMessages.size - 1).coerceAtLeast(0)
                        Text(
                            when {
                                savedCount > 0 && isEn -> "Open AI Chat ($savedCount saved)"
                                savedCount > 0 -> "Yapay Zekâ Sohbet ($savedCount kayıtlı mesaj)"
                                isEn -> "Open AI Chat Assistant"
                                else -> "Yapay Zekâ Sohbet Penceresini Aç"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportSummaryRow(label: String, value: String, valueColor: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = valueColor.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(valueColor, RoundedCornerShape(4.dp))
                )
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
