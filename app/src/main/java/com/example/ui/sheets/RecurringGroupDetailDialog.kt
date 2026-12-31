package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.BillPaymentStatus
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.InstructionStatusFilter
import com.example.model.isSalaryTransaction
import com.example.model.matchesInstructionFilter
import com.example.model.resolveBillStatus
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.MonthPickerDropdown
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CategoryIconCatalog
import com.example.ui.components.LineSeriesChart
import com.example.ui.components.ModalActionFooter
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.SimpleBarChart
import com.example.ui.components.StatusPill
import com.example.ui.components.TxListEntry
import com.example.ui.components.UtilityBrandBadge
import com.example.ui.components.UtilityBrandCatalog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringGroupDetailDialog(
    group: TxListEntry.RecurringGroup,
    accounts: List<BankAccount> = emptyList(),
    timeZoneId: String = "Europe/Istanbul",
    onSelectTransaction: (FinanceTransaction) -> Unit,
    onEditTransaction: (FinanceTransaction) -> Unit,
    onUpdateInstruction: ((
        accountId: String?,
        autoPay: Boolean,
        dueDay: Int?,
        contractNo: String?,
        installationNo: String?,
        tenantName: String?,
        rentRaiseDay: Int?,
        rentRaiseMonth: Int?,
        applyToAll: Boolean
    ) -> Unit)? = null,
    onEndContract: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }

    var rangeFilter by remember { mutableIntStateOf(2) } // 0: Son 6 Ay, 1: Bu Yıl, 2: Tümü
    var granularity by remember { mutableIntStateOf(0) } // 0: Aylık, 1: Günlük, 2: Yıllık
    var chartMode by remember { mutableIntStateOf(0) } // 0: Çizgi, 1: Sütun
    var chartMetric by remember { mutableIntStateOf(0) } // 0: TL, 1: Tüketim (GB/kWh/m³)
    var chartMetricMenuOpen by remember { mutableStateOf(false) }
    var billStatusFilter by remember { mutableStateOf(InstructionStatusFilter.ALL) }
    var showInstructionEditor by remember { mutableStateOf(false) }
    var showContractEndConfirm by remember { mutableStateOf(false) }

    val isExpense = group.isExpense
    val isUtility = group.isUtility
    val salaryVisible = LocalSalaryVisible.current
    val isSalaryGroup = remember(group.items) {
        group.items.isNotEmpty() && group.items.all { it.isSalaryTransaction() }
    } && !salaryVisible
    val brand = remember(group.provider, group.category) {
        UtilityBrandCatalog.resolve(provider = group.provider, category = group.category)
    }
    val accentColor = when {
        isUtility -> brand.primaryColor
        isExpense -> CategoryIconCatalog.resolve(group.category).color
        else -> IncomeGreen
    }

    val dateOf: (FinanceTransaction) -> Long = { tx ->
        if (isExpense) tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
    }

    val filteredItems = remember(group.items, rangeFilter, tz) {
        val nowCal = Calendar.getInstance(tz)
        val sixMonthsAgo = Calendar.getInstance(tz).apply { add(Calendar.MONTH, -6) }.timeInMillis
        val currentYear = nowCal.get(Calendar.YEAR)

        group.items.filter { tx ->
            val d = dateOf(tx)
            when (rangeFilter) {
                0 -> d >= sixMonthsAgo
                1 -> {
                    val c = Calendar.getInstance(tz).apply { timeInMillis = d }
                    c.get(Calendar.YEAR) == currentYear
                }
                else -> true
            }
        }.sortedBy { dateOf(it) }
    }

    val visibleTotalAmount = remember(filteredItems) {
        filteredItems.filterNot { it.hidden }.sumOf { it.amountTry }
    }
    val totalAmountAll = remember(filteredItems) { filteredItems.sumOf { it.amountTry } }
    val allHidden = filteredItems.isNotEmpty() && filteredItems.all { it.hidden }
    val totalConsumption = remember(filteredItems) { filteredItems.sumOf { it.consumptionAmount ?: 0.0 } }
    val hasConsumption = isUtility && totalConsumption > 0.0
    val primaryUnit = group.primaryUnit
    val totalDays = remember(filteredItems) {
        filteredItems.sumOf { (it.readingDays ?: 30).coerceAtLeast(1) }
    }

    val monthFmt = remember(lang, tz) { SimpleDateFormat("MMM yy", locale).apply { timeZone = tz } }
    val dayFmt = remember(lang, tz) { SimpleDateFormat("dd MMM", locale).apply { timeZone = tz } }

    val monthlyBuckets = remember(filteredItems, tz) {
        filteredItems.groupBy { tx ->
            val c = Calendar.getInstance(tz).apply { timeInMillis = dateOf(tx) }
            c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH)
        }.toSortedMap()
    }
    val yearlyBuckets = remember(filteredItems, tz) {
        filteredItems.groupBy { tx ->
            val c = Calendar.getInstance(tz).apply { timeInMillis = dateOf(tx) }
            c.get(Calendar.YEAR)
        }.toSortedMap()
    }

    val amountPoints = remember(filteredItems, monthlyBuckets, yearlyBuckets, granularity, monthFmt, dayFmt) {
        when (granularity) {
            0 -> monthlyBuckets.entries.map { (_, list) ->
                monthFmt.format(Date(dateOf(list.first()))) to list.sumOf { it.amountTry }
            }
            1 -> filteredItems.map { tx ->
                val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                dayFmt.format(Date(dateOf(tx))) to (tx.amountTry / days)
            }
            else -> yearlyBuckets.entries.map { (year, list) ->
                year.toString() to list.sumOf { it.amountTry }
            }
        }
    }

    val consumptionPoints = remember(filteredItems, monthlyBuckets, yearlyBuckets, granularity, hasConsumption, monthFmt, dayFmt) {
        if (!hasConsumption) emptyList()
        else when (granularity) {
            0 -> monthlyBuckets.entries.map { (_, list) ->
                monthFmt.format(Date(dateOf(list.first()))) to list.sumOf { it.consumptionAmount ?: 0.0 }
            }
            1 -> filteredItems.map { tx ->
                val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                dayFmt.format(Date(dateOf(tx))) to ((tx.consumptionAmount ?: 0.0) / days)
            }
            else -> yearlyBuckets.entries.map { (year, list) ->
                year.toString() to list.sumOf { it.consumptionAmount ?: 0.0 }
            }
        }
    }

    val monthCount = monthlyBuckets.size.coerceAtLeast(1)
    val itemCount = filteredItems.size.coerceAtLeast(1)
    val monthlyAvgAmount = if (filteredItems.isNotEmpty()) totalAmountAll / monthCount else 0.0
    val yearlyProjAmount = monthlyAvgAmount * 12.0
    val dailyAvgAmount = if (filteredItems.isNotEmpty() && totalDays > 0) totalAmountAll / totalDays else 0.0
    val perEntryAvgAmount = if (filteredItems.isNotEmpty()) totalAmountAll / itemCount else 0.0

    val monthlyAvgCons = if (hasConsumption) totalConsumption / monthCount else 0.0
    val dailyAvgCons = if (hasConsumption && totalDays > 0) totalConsumption / totalDays else 0.0
    val unitPriceAvg = if (hasConsumption && totalConsumption > 0.0) totalAmountAll / totalConsumption else 0.0

    val periodTag = when (granularity) {
        0 -> if (isEn) "Monthly" else "Aylık"
        1 -> if (isEn) "Daily Avg" else "Günlük Ort."
        else -> if (isEn) "Yearly" else "Yıllık"
    }

    val dialogTitle = if (isUtility && !group.provider.isNullOrBlank()) {
        "${group.provider} • ${localizedCategoryName(group.category, lang)}"
    } else {
        "${group.title} • ${localizedCategoryName(group.category, lang)}"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = dialogTitle,
            accentColor = accentColor,
            onDismiss = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 590.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val resolveAccount: (FinanceTransaction) -> BankAccount? = remember(accounts) {
                    { tx ->
                        val byId = tx.accountId?.takeIf { it.isNotBlank() }?.let { id ->
                            accounts.firstOrNull { it.id == id }
                        }
                        byId ?: tx.cardLast4?.takeIf { it.isNotBlank() }?.let { last4 ->
                            accounts.firstOrNull { !it.last4Digits.isNullOrBlank() && it.last4Digits == last4 }
                        }
                    }
                }
                val linkedAccounts = remember(group.items, resolveAccount) {
                    group.items.mapNotNull(resolveAccount).distinctBy { it.id }
                }
                val unmatchedLast4s = remember(group.items, linkedAccounts) {
                    val matched = linkedAccounts.mapNotNull { it.last4Digits?.takeIf { d -> d.isNotBlank() } }.toSet()
                    group.items.mapNotNull { it.cardLast4?.takeIf { d -> d.isNotBlank() && d !in matched } }.distinct()
                }
                val hasAutoPay = remember(group.items) { group.items.any { it.autoPay } }
                val dueDays = remember(group.items) { group.items.mapNotNull { it.dueDay }.distinct().sorted() }
                val contractNos = remember(group.items) {
                    group.items.mapNotNull { it.contractNo?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
                }
                val installationNos = remember(group.items) {
                    group.items.mapNotNull { it.installationNo?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
                }
                val tenantNames = remember(group.items) {
                    group.items.mapNotNull { it.tenantName?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
                }
                val isRentIncome = !isExpense && (
                    group.category.contains("Kira", ignoreCase = true) ||
                        group.title.contains("Kira", ignoreCase = true) ||
                        tenantNames.isNotEmpty()
                )
                val rentRaises = remember(group.items) {
                    group.items.mapNotNull { tx ->
                        tx.rentRaiseMonth?.let { m -> (tx.rentRaiseDay ?: 1) to m }
                    }.distinct()
                }
                val recentPaymentDates = remember(group.items, timeZoneId) {
                    group.items
                        .map { it.paymentDateEpoch }
                        .filter { it > 0L }
                        .sortedDescending()
                        .map { FinanceFormatters.formatDate(it, timeZoneId) }
                        .distinct()
                }
                val showInstructionCard = !isSalaryGroup && (
                    hasAutoPay ||
                        linkedAccounts.isNotEmpty() ||
                        unmatchedLast4s.isNotEmpty() ||
                        dueDays.isNotEmpty() ||
                        contractNos.isNotEmpty() ||
                        installationNos.isNotEmpty() ||
                        tenantNames.isNotEmpty() ||
                        rentRaises.isNotEmpty() ||
                        recentPaymentDates.isNotEmpty() ||
                        onUpdateInstruction != null
                )

                // Header Summary Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isUtility) {
                            UtilityBrandBadge(provider = group.provider, category = group.category, size = 42.dp)
                        } else {
                            CategoryIconBadge(category = group.category, size = 42.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isExpense) {
                                    "${filteredItems.size} ${if (isEn) "bills" else "fatura"} • ${if (isEn) "by issue date" else "kesilme tarihine göre"}"
                                } else {
                                    "${filteredItems.size} ${if (isEn) "entries" else "kayıt"} • ${if (isEn) "regular income" else "düzenli gelir"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            StatusPill(
                                text = when {
                                    allHidden -> "••••"
                                    isSalaryGroup -> "•••••• ₺"
                                    else -> (if (isExpense) "" else "+") + FinanceFormatters.formatMoney(visibleTotalAmount)
                                },
                                tint = accentColor
                            )
                            if (hasConsumption) {
                                Text(
                                    text = "${"%.1f".format(totalConsumption)} $primaryUnit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Instruction / Card / Payment Dates Card
                if (showInstructionCard) {
                    ModalSectionCard(accentColor = if (hasAutoPay) InfoBlue else accentColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (hasAutoPay) Icons.Rounded.Autorenew else Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    tint = if (hasAutoPay) InfoBlue else accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isRentIncome -> if (isEn) "Rent & Payment Details" else "Kira & Ödeme Detayları"
                                        isExpense -> if (isEn) "Instruction & Payment Details" else "Talimat & Ödeme Detayları"
                                        else -> if (isEn) "Account & Payment Details" else "Hesap & Tahsilat Detayları"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(
                                    text = when {
                                        hasAutoPay -> if (isEn) "Auto-Pay" else "Otomatik"
                                        isExpense -> if (isEn) "Recurring" else "Düzenli"
                                        else -> if (isEn) "Recurring" else "Düzenli"
                                    },
                                    tint = if (hasAutoPay) InfoBlue else accentColor
                                )
                                if (onUpdateInstruction != null) {
                                    IconButton(onClick = { showInstructionEditor = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isEn) "Edit instruction" else "Talimatı düzenle",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Linked bank accounts / cards
                        if (linkedAccounts.isNotEmpty() || unmatchedLast4s.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                linkedAccounts.forEach { acc ->
                                    val accBrand = BankBrandCatalog.resolve(acc.bankName, acc.accountName)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, accBrand.primaryColor.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (onUpdateInstruction != null) {
                                                    Modifier.clickable { showInstructionEditor = true }
                                                } else Modifier
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BankLogoBadge(brand = accBrand, size = 28.dp)
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = "${acc.bankName} • ${acc.accountName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(if (isExpense) {
                                                            if (isEn) "Linked card/account" else "Talimat verilen kart/hesap"
                                                        } else {
                                                            if (isEn) "Deposit account" else "Yatırılan hesap"
                                                        })
                                                        acc.last4Digits?.takeIf { it.isNotBlank() }?.let {
                                                            append(" • •••• $it")
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (onUpdateInstruction != null) {
                                                Text(
                                                    text = if (isEn) "Change" else "Değiştir",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                                unmatchedLast4s.forEach { last4 ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (onUpdateInstruction != null) {
                                                    Modifier.clickable { showInstructionEditor = true }
                                                } else Modifier
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CreditCard,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (isEn) "Card •••• $last4" else "Kart •••• $last4",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (onUpdateInstruction != null) {
                                                Text(
                                                    text = if (isEn) "Change" else "Değiştir",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (isExpense && onUpdateInstruction != null) {
                            OutlinedButton(
                                onClick = { showInstructionEditor = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreditCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (isEn) "Select Card / Account for Instruction" else "Talimat Kartı / Hesabı Seç",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (isExpense && hasAutoPay) {
                            Text(
                                text = if (isEn) "No linked card/account assigned yet. Edit a bill row to select one."
                                else "Henüz talimat kartı/hesabı seçilmemiş. Bir satırı düzenleyerek ekleyebilirsiniz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Metadata chips: due day, contract, installation, tenant, rent raise
                        if (dueDays.isNotEmpty() || contractNos.isNotEmpty() || installationNos.isNotEmpty() || tenantNames.isNotEmpty() || rentRaises.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dueDays.forEach { day ->
                                    StatusPill(
                                        text = if (isEn) "Due: Day $day" else "Ödeme Günü: Her ay $day.",
                                        tint = InfoBlue
                                    )
                                }
                                tenantNames.forEach { tenant ->
                                    StatusPill(
                                        text = if (isEn) "Tenant: $tenant" else "Kiracı: $tenant",
                                        tint = IncomeGreen
                                    )
                                }
                                rentRaises.forEach { (d, m) ->
                                    val mText = m.toString().padStart(2, '0')
                                    val dText = d.toString().padStart(2, '0')
                                    StatusPill(
                                        text = if (isEn) "Raise: $dText/$mText" else "Kira Artış: $dText.$mText",
                                        tint = accentColor
                                    )
                                }
                                contractNos.forEach { cNo ->
                                    StatusPill(
                                        text = if (isEn) "Contract: $cNo" else "Sözleşme: $cNo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                installationNos.forEach { iNo ->
                                    StatusPill(
                                        text = if (isEn) "Meter: $iNo" else "Tesisat: $iNo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (group.items.isNotEmpty() && group.items.all { it.contractEnded }) {
                                    StatusPill(
                                        text = if (isEn) "Contract Ended" else "Sözleşme Bitti",
                                        tint = ExpenseRed
                                    )
                                }
                            }
                        }

                        val isContractAlreadyEnded = remember(group.items) {
                            group.items.isNotEmpty() && group.items.all { it.contractEnded }
                        }
                        if (isExpense && onEndContract != null && !isContractAlreadyEnded &&
                            (group.hasAutoPay || group.hasVariableBill || contractNos.isNotEmpty())
                        ) {
                            OutlinedButton(
                                onClick = { showContractEndConfirm = true },
                                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recurring_end_contract_button")
                            ) {
                                Text(
                                    text = if (isEn) "End Contract (Stop Instructions & Reminders)" else "Sözleşme Bitti (Talimatı & Hatırlatmayı Durdur)",
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        // Recent Payment Dates strip
                        if (recentPaymentDates.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isExpense) {
                                            if (isEn) "Payment Dates" else "Ödeme Tarihleri"
                                        } else {
                                            if (isEn) "Collection / Deposit Dates" else "Tahsilat Tarihleri"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val visibleDates = recentPaymentDates.take(8)
                                val extraCount = (recentPaymentDates.size - visibleDates.size).coerceAtLeast(0)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    visibleDates.forEach { dateLabel ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = dateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (extraCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = accentColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "+$extraCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Time Range + Granularity + Chart Mode
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            label = { Text(if (isEn) "Daily Avg" else "Günlük Ort.") }
                        )
                        FilterChip(
                            selected = granularity == 2,
                            onClick = { granularity = 2 },
                            label = { Text(if (isEn) "Yearly" else "Yıllık") }
                        )
                    }
                }

                // KPI 2x2 Summary
                if (!allHidden && !isSalaryGroup && filteredItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroupKpiCard(
                                title = if (isEn) "Monthly Avg" else "Aylık Ort.",
                                value = FinanceFormatters.formatMoney(monthlyAvgAmount),
                                sub = if (hasConsumption) "${"%.1f".format(monthlyAvgCons)} $primaryUnit" else null,
                                accent = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                            GroupKpiCard(
                                title = if (isEn) "Daily Avg" else "Günlük Ort.",
                                value = FinanceFormatters.formatMoney(dailyAvgAmount),
                                sub = if (hasConsumption) "${"%.2f".format(dailyAvgCons)} $primaryUnit" else null,
                                accent = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroupKpiCard(
                                title = if (isEn) "Yearly Est." else "Yıllık Tahmin",
                                value = FinanceFormatters.formatMoney(yearlyProjAmount),
                                sub = if (hasConsumption) "${"%.1f".format(dailyAvgCons * 365)} $primaryUnit" else null,
                                accent = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                            GroupKpiCard(
                                title = if (isExpense) (if (isEn) "Per Bill Avg" else "Fatura Ort.") else (if (isEn) "Per Entry Avg" else "Kayıt Ort."),
                                value = FinanceFormatters.formatMoney(perEntryAvgAmount),
                                sub = if (unitPriceAvg > 0.0) "${"%.2f".format(unitPriceAvg)} ₺/$primaryUnit" else null,
                                accent = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 1) Unified Dynamic Chart (TL / Consumption Unit dropdown)
                if (!allHidden && !isSalaryGroup && (amountPoints.isNotEmpty() || isUtility)) {
                    val showConsumption = isUtility && chartMetric == 1
                    val activeAccent = if (showConsumption) InfoBlue else accentColor
                    val activePoints = if (showConsumption) consumptionPoints else amountPoints
                    val activeUnitSuffix = if (showConsumption) primaryUnit else "₺"
                    val amountLabel = if (isExpense) {
                        if (isEn) "TL • Bill" else "TL • Fatura"
                    } else {
                        if (isEn) "TL • Income" else "TL • Gelir"
                    }
                    val usageLabel = "$primaryUnit • ${if (isEn) "Usage" else "Tüketim"}"

                    ModalSectionCard(accentColor = activeAccent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isUtility) {
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = activeAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable { chartMetricMenuOpen = true }
                                            .testTag("recurring_chart_metric_dropdown")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "$periodTag • ${if (showConsumption) primaryUnit else "TL"}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = activeAccent,
                                                maxLines = 1
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = if (isEn) "Select chart metric" else "Grafik metriğini seç",
                                                tint = activeAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = chartMetricMenuOpen,
                                        onDismissRequest = { chartMetricMenuOpen = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = amountLabel,
                                                    fontWeight = if (!showConsumption) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                chartMetric = 0
                                                chartMetricMenuOpen = false
                                            },
                                            modifier = Modifier.testTag("recurring_chart_metric_tl")
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = usageLabel,
                                                    fontWeight = if (showConsumption) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                chartMetric = 1
                                                chartMetricMenuOpen = false
                                            },
                                            modifier = Modifier.testTag("recurring_chart_metric_usage")
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "$periodTag ${if (isExpense) (if (isEn) "Bill Amount (TL)" else "Fatura Tutarı (TL)") else (if (isEn) "Income Amount (TL)" else "Gelir Tutarı (TL)")}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (activePoints.isNotEmpty()) {
                                val avgText = if (showConsumption) {
                                    "${"%.1f".format(activePoints.sumOf { it.second } / activePoints.size)} $primaryUnit"
                                } else {
                                    FinanceFormatters.formatMoney(activePoints.sumOf { it.second } / activePoints.size)
                                }
                                Text(
                                    text = "${if (isEn) "Avg" else "Ort"}: $avgText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (activePoints.isNotEmpty()) {
                            if (chartMode == 0) {
                                LineSeriesChart(points = activePoints, lineColor = activeAccent, unitSuffix = activeUnitSuffix)
                            } else {
                                SimpleBarChart(bars = activePoints, barColor = activeAccent, unitSuffix = activeUnitSuffix)
                            }
                        } else if (showConsumption) {
                            Text(
                                text = if (isEn) {
                                    "No consumption ($primaryUnit) recorded yet. Tap any bill below to add its usage value."
                                } else {
                                    "Henüz tüketim ($primaryUnit) değeri girilmemiş. Aşağıdaki fatura satırına dokunup düzenleyerek ekleyebilirsiniz."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3) Individual Bill / Record Rows
                ModalSectionCard(accentColor = accentColor) {
                    val nowMillisForStatus = remember { System.currentTimeMillis() }
                    val statusFilteredRows = remember(filteredItems, billStatusFilter, timeZoneId) {
                        filteredItems.filter {
                            it.matchesInstructionFilter(billStatusFilter, null, nowMillisForStatus, timeZoneId)
                        }
                    }
                    Text(
                        text = if (isExpense) {
                            "${if (isEn) "Bills" else "Faturalar"} (${statusFilteredRows.size})"
                        } else {
                            "${if (isEn) "Income Entries" else "Gelir Kayıtları"} (${statusFilteredRows.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filterOptions = listOf(
                            InstructionStatusFilter.ALL to (if (isEn) "All" else "Tümü"),
                            InstructionStatusFilter.UPCOMING to (if (isEn) "Upcoming" else "Gelecek"),
                            InstructionStatusFilter.PAST to (if (isEn) "Past" else "Geçmiş"),
                            InstructionStatusFilter.PAID to (if (isEn) "Paid" else "Ödendi"),
                            InstructionStatusFilter.UNPAID to (if (isEn) "Unpaid" else "Ödenmedi")
                        )
                        filterOptions.forEach { (filter, label) ->
                            val count = filteredItems.count {
                                it.matchesInstructionFilter(filter, null, nowMillisForStatus, timeZoneId)
                            }
                            FilterChip(
                                selected = billStatusFilter == filter,
                                onClick = { billStatusFilter = filter },
                                label = { Text("$label ($count)") },
                                modifier = Modifier.testTag("recurring_bill_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = if (isEn) "Tap a row to view full details, edit, archive or delete."
                        else "Detay, düzenleme, arşivleme veya silme için bir satıra dokunun.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.size(2.dp))
                    if (statusFilteredRows.isEmpty()) {
                        Text(
                            text = if (isEn) "No records match the selected filter." else "Seçili filtreye uyan kayıt bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val sortedRows = remember(statusFilteredRows, isExpense) {
                            statusFilteredRows.sortedByDescending { dateOf(it) }
                        }
                        var lastTappedEditId by remember { mutableStateOf<String?>(null) }
                        val editedInfo = remember(sortedRows) {
                            sortedRows.associate { tx ->
                                val uMs = tx.updatedAt?.toDate()?.time ?: 0L
                                val cMs = tx.createdAt?.toDate()?.time ?: 0L
                                val wasEdited = uMs > 0L && (cMs <= 0L || (uMs - cMs) > 5_000L)
                                tx.id to (if (wasEdited) uMs else 0L)
                            }
                        }
                        val latestEditedMs = remember(editedInfo) {
                            editedInfo.values.maxOrNull() ?: 0L
                        }

                        sortedRows.forEachIndexed { idx, tx ->
                            val cons = tx.consumptionAmount ?: 0.0
                            val unit = tx.consumptionUnit?.takeIf { it.isNotBlank() }?.let {
                                UtilityBrandCatalog.normalizeUnit(it, group.category)
                            } ?: primaryUnit
                            val days = (tx.readingDays ?: 30).coerceAtLeast(1)
                            val unitPrice = if (cons > 0.0) tx.amountTry / cons else 0.0

                            val updatedMs = editedInfo[tx.id] ?: 0L
                            val isEdited = updatedMs > 0L || lastTappedEditId == tx.id
                            val isMostRecentEdited = (latestEditedMs > 0L && updatedMs == latestEditedMs) ||
                                (lastTappedEditId == tx.id && (latestEditedMs == 0L || updatedMs >= latestEditedMs))
                            val cardBgColor = when {
                                isMostRecentEdited -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f)
                                isEdited -> MaterialTheme.colorScheme.surfaceContainerHigh
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val cardBorderColor = when {
                                isMostRecentEdited -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                isEdited -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                            val displayUpdateEpoch = when {
                                updatedMs > 0L -> updatedMs
                                else -> null
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cardBgColor,
                                border = BorderStroke(if (isMostRecentEdited) 1.25.dp else 1.dp, cardBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectTransaction(tx)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 8.dp, bottom = 6.dp, end = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Row sequence number badge
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isMostRecentEdited) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            }
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMostRecentEdited) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                        val rowAccount = resolveAccount(tx)
                                        val rowAccountLabel = when {
                                            rowAccount != null && !rowAccount.last4Digits.isNullOrBlank() ->
                                                "${rowAccount.bankName} *${rowAccount.last4Digits}"
                                            rowAccount != null ->
                                                "${rowAccount.bankName} • ${rowAccount.accountName}"
                                            !tx.cardLast4.isNullOrBlank() ->
                                                "*${tx.cardLast4}"
                                            else -> null
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val rowBillStatus = tx.resolveBillStatus(null, nowMillisForStatus, timeZoneId)
                                            val (rowStatusLabel, rowStatusTint) = when (rowBillStatus) {
                                                BillPaymentStatus.UPCOMING -> (if (isEn) "Upcoming" else "Gelecek") to InfoBlue
                                                BillPaymentStatus.PAID -> (if (isEn) "Paid" else "Ödendi") to IncomeGreen
                                                BillPaymentStatus.PAST -> (if (isEn) "Past" else "Geçmiş") to MaterialTheme.colorScheme.onSurfaceVariant
                                                BillPaymentStatus.CURRENT_UNPAID -> (if (isEn) "Current" else "Güncel") to WarningAmber
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = buildString {
                                                        append(if (isExpense) (if (isEn) "Issue: " else "Kesilme: ") else "")
                                                        append(FinanceFormatters.formatDate(dateOf(tx), timeZoneId))
                                                        tx.invoiceTime?.takeIf { it.isNotBlank() }?.let { append(" $it") }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = rowStatusTint.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = rowStatusLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = rowStatusTint,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = buildString {
                                                    append(tx.title)
                                                    tx.invoiceNo?.takeIf { it.isNotBlank() }?.let { append(" • #$it") }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val paymentDetailLine = buildString {
                                                if (isExpense && tx.paymentDateEpoch > 0L) {
                                                    append(if (isEn) "Paid: " else "Ödeme: ")
                                                    append(FinanceFormatters.formatDate(tx.paymentDateEpoch, timeZoneId))
                                                }
                                                rowAccountLabel?.let { lbl ->
                                                    if (isNotEmpty()) append(" • ")
                                                    append(lbl)
                                                }
                                                if (tx.autoPay) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append(if (isEn) "Auto" else "Oto")
                                                }
                                            }
                                            if (paymentDetailLine.isNotEmpty()) {
                                                Text(
                                                    text = paymentDetailLine,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (tx.autoPay) InfoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (tx.autoPay) FontWeight.Medium else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isUtility && cons > 0.0) {
                                                Text(
                                                    text = "${"%.1f".format(cons)} $unit • ${"%.2f".format(cons / days)}/${if (isEn) "d" else "gün"}" +
                                                        if (unitPrice > 0.0) " • ${"%.2f".format(unitPrice)} ₺/$unit" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InfoBlue,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (tx.hidden) {
                                            Icon(
                                                Icons.Rounded.VisibilityOff,
                                                contentDescription = if (isEn) "Hidden" else "Gizli",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else if (tx.isSalaryTransaction() && !salaryVisible) {
                                            Text(
                                                text = "•••••• ₺",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                text = (if (isExpense) "" else "+") + FinanceFormatters.formatMoney(tx.amountTry),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isExpense) ExpenseRed else IncomeGreen
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                lastTappedEditId = tx.id
                                                onEditTransaction(tx)
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = if (isEn) "Edit" else "Düzenle",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (displayUpdateEpoch != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 8.dp, top = 2.dp),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Text(
                                                text = if (isEn) {
                                                    "Updated: ${FinanceFormatters.formatDateTime(displayUpdateEpoch, timeZoneId)}"
                                                } else {
                                                    "Güncellendi: ${FinanceFormatters.formatDateTime(displayUpdateEpoch, timeZoneId)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMostRecentEdited) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < sortedRows.lastIndex) {
                                Spacer(Modifier.size(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstructionEditor && onUpdateInstruction != null) {
        val latestTx = remember(group.items) {
            group.items.maxByOrNull { dateOf(it) } ?: group.items.firstOrNull()
        }
        val initialAccId = remember(latestTx, accounts) {
            latestTx?.accountId?.takeIf { it.isNotBlank() }?.let { id ->
                accounts.firstOrNull { it.id == id && !it.deleted && !it.archived }?.id
            } ?: latestTx?.cardLast4?.takeIf { it.isNotBlank() }?.let { last4 ->
                accounts.firstOrNull { !it.deleted && !it.archived && !it.last4Digits.isNullOrBlank() && it.last4Digits == last4 }?.id
            } ?: group.items.firstNotNullOfOrNull { tx ->
                tx.accountId?.takeIf { it.isNotBlank() }?.let { id ->
                    accounts.firstOrNull { it.id == id && !it.deleted && !it.archived }?.id
                }
            }
        }
        RecurringInstructionEditDialog(
            title = dialogTitle,
            isExpense = isExpense,
            isRentIncome = !isExpense && (
                group.category.contains("Kira", ignoreCase = true) ||
                    group.title.contains("Kira", ignoreCase = true) ||
                    group.items.any { !it.tenantName.isNullOrBlank() }
                ),
            totalRecordsCount = group.items.size,
            accounts = accounts.filter { !it.deleted && !it.archived },
            initialAccountId = initialAccId,
            initialAutoPay = group.items.any { it.autoPay },
            initialDueDay = latestTx?.dueDay ?: group.items.firstNotNullOfOrNull { it.dueDay },
            initialContractNo = latestTx?.contractNo ?: group.items.firstNotNullOfOrNull { it.contractNo?.takeIf { s -> s.isNotBlank() } },
            initialInstallationNo = latestTx?.installationNo ?: group.items.firstNotNullOfOrNull { it.installationNo?.takeIf { s -> s.isNotBlank() } },
            initialTenantName = latestTx?.tenantName ?: group.items.firstNotNullOfOrNull { it.tenantName?.takeIf { s -> s.isNotBlank() } },
            initialRentRaiseDay = latestTx?.rentRaiseDay ?: group.items.firstNotNullOfOrNull { it.rentRaiseDay },
            initialRentRaiseMonth = latestTx?.rentRaiseMonth ?: group.items.firstNotNullOfOrNull { it.rentRaiseMonth },
            accentColor = accentColor,
            onSave = { accountId, autoPay, dueDay, contractNo, installationNo, tenantName, rentRaiseDay, rentRaiseMonth, applyToAll ->
                onUpdateInstruction(
                    accountId,
                    autoPay,
                    dueDay,
                    contractNo,
                    installationNo,
                    tenantName,
                    rentRaiseDay,
                    rentRaiseMonth,
                    applyToAll
                )
                showInstructionEditor = false
            },
            onDismiss = { showInstructionEditor = false }
        )
    }

    if (showContractEndConfirm && onEndContract != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showContractEndConfirm = false },
            title = {
                Text(if (isEn) "End Contract?" else "Sözleşme Bitirilsin mi?")
            },
            text = {
                Text(
                    if (isEn) {
                        "Auto-pay instructions and future reminders for this bill will stop. Past paid bills will stay in your card/account statements. When you move to a new address, you can add a new instruction with the new contract number."
                    } else {
                        "Bu fatura için otomatik ödeme talimatı ve gelecek hatırlatmalar durdurulacaktır. Geçmişte ödenen faturalar kart ve hesap ekstrelerinizde kalmaya devam eder. Yeni bir eve taşındığınızda yeni sözleşme numarasıyla tekrar talimat oluşturabilirsiniz."
                    }
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showContractEndConfirm = false
                        onEndContract()
                        onDismiss()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    modifier = Modifier.testTag("confirm_end_contract_button")
                ) {
                    Text(if (isEn) "End Contract" else "Sözleşmeyi Bitir")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showContractEndConfirm = false }) {
                    Text(if (isEn) "Cancel" else "İptal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringInstructionEditDialog(
    title: String,
    isExpense: Boolean,
    isRentIncome: Boolean,
    totalRecordsCount: Int,
    accounts: List<BankAccount>,
    initialAccountId: String?,
    initialAutoPay: Boolean,
    initialDueDay: Int?,
    initialContractNo: String?,
    initialInstallationNo: String?,
    initialTenantName: String?,
    initialRentRaiseDay: Int?,
    initialRentRaiseMonth: Int?,
    accentColor: Color,
    onSave: (
        accountId: String?,
        autoPay: Boolean,
        dueDay: Int?,
        contractNo: String?,
        installationNo: String?,
        tenantName: String?,
        rentRaiseDay: Int?,
        rentRaiseMonth: Int?,
        applyToAll: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)

    var selectedAccountId by remember { mutableStateOf(initialAccountId) }
    var accountExpanded by remember { mutableStateOf(false) }
    var autoPay by remember { mutableStateOf(initialAutoPay) }
    var dueDayStr by remember { mutableStateOf(initialDueDay?.toString().orEmpty()) }
    var contractNoStr by remember { mutableStateOf(initialContractNo.orEmpty()) }
    var installationNoStr by remember { mutableStateOf(initialInstallationNo.orEmpty()) }
    var tenantNameStr by remember { mutableStateOf(initialTenantName.orEmpty()) }
    var rentRaiseDayStr by remember { mutableStateOf(initialRentRaiseDay?.toString().orEmpty()) }
    var rentRaiseMonth by remember { mutableIntStateOf((initialRentRaiseMonth ?: 1).coerceIn(1, 12)) }
    var rentRaiseMonthSet by remember { mutableStateOf(initialRentRaiseMonth != null) }
    var applyToAll by remember { mutableStateOf(true) }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val accountLabel = selectedAccount?.let { acc ->
        buildString {
            append("${acc.bankName} • ${acc.accountName}")
            acc.last4Digits?.takeIf { it.isNotBlank() }?.let { append(" (•••• $it)") }
        }
    } ?: if (isEn) "Not assigned / Cash" else "Seçilmemiş / Nakit"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (isEn) "Edit Instruction" else "Talimatı Düzenle",
            accentColor = accentColor,
            onDismiss = onDismiss
        ) { requestDismiss ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Auto-Pay Instruction" else "Otomatik Ödeme Talimatı",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) "Show this item under the selected card/account instructions."
                                else "Seçili kart/hesabın talimatları altında listelensin.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                    }
                }

                ModalLabeledField(
                    label = when {
                        isExpense -> if (isEn) "Instruction Card / Account" else "Talimat Verilen Kart / Hesap"
                        else -> if (isEn) "Deposit Account" else "Yatırılan Hesap"
                    }
                ) {
                    ExposedDropdownMenuBox(
                        expanded = accountExpanded,
                        onExpandedChange = { accountExpanded = !accountExpanded }
                    ) {
                        OutlinedTextField(
                            value = accountLabel,
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = selectedAccount?.let { acc ->
                                {
                                    BankLogoBadge(
                                        brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                        size = 24.dp
                                    )
                                }
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accountExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = accountExpanded,
                            onDismissRequest = { accountExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isEn) "Not assigned / Cash" else "Seçilmemiş / Nakit")
                                },
                                onClick = {
                                    selectedAccountId = null
                                    accountExpanded = false
                                }
                            )
                            accounts.forEach { acc ->
                                val accBrand = BankBrandCatalog.resolve(acc.bankName, acc.accountName)
                                DropdownMenuItem(
                                    leadingIcon = { BankLogoBadge(brand = accBrand, size = 24.dp) },
                                    text = {
                                        Text(
                                            buildString {
                                                append("${acc.bankName} • ${acc.accountName}")
                                                acc.last4Digits?.takeIf { it.isNotBlank() }?.let { append(" (•••• $it)") }
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        selectedAccountId = acc.id
                                        accountExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                ModalLabeledField(
                    label = if (isEn) "Monthly Due / Payment Day (1–31)" else "Aylık Ödeme Günü (1–31)"
                ) {
                    OutlinedTextField(
                        value = dueDayStr,
                        onValueChange = { s ->
                            dueDayStr = s.filter { it.isDigit() }.take(2)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("15") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isExpense) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            ModalLabeledField(if (isEn) "Contract No" else "Sözleşme No") {
                                OutlinedTextField(
                                    value = contractNoStr,
                                    onValueChange = { contractNoStr = it.take(60) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            ModalLabeledField(if (isEn) "Meter / Subscriber No" else "Tesisat / Abone No") {
                                OutlinedTextField(
                                    value = installationNoStr,
                                    onValueChange = { installationNoStr = it.take(60) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (isRentIncome) {
                    ModalLabeledField(if (isEn) "Tenant Name" else "Kiracı Adı") {
                        OutlinedTextField(
                            value = tenantNameStr,
                            onValueChange = { tenantNameStr = it.take(80) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            ModalLabeledField(if (isEn) "Raise Day (1–31)" else "Kira Artış Günü") {
                                OutlinedTextField(
                                    value = rentRaiseDayStr,
                                    onValueChange = { s -> rentRaiseDayStr = s.filter { it.isDigit() }.take(2) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            ModalLabeledField(if (isEn) "Raise Month" else "Kira Artış Ayı") {
                                MonthPickerDropdown(
                                    selectedMonth = rentRaiseMonth,
                                    onMonthSelected = {
                                        rentRaiseMonth = it
                                        rentRaiseMonthSet = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (totalRecordsCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Apply to all records ($totalRecordsCount)" else "Tüm kayıtlara uygula ($totalRecordsCount kayıt)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (applyToAll) {
                                        if (isEn) "Updates the linked card and settings across all bills in this group."
                                        else "Bu gruptaki tüm faturaların kart/talimat bilgilerini günceller."
                                    } else {
                                        if (isEn) "Updates only the most recent bill in this group."
                                        else "Yalnızca en güncel kaydı günceller."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
                        }
                    }
                }

                ModalActionFooter(
                    cancelText = strings.cancel,
                    saveText = strings.save,
                    accentColor = accentColor,
                    onCancel = requestDismiss,
                    onSave = {
                        onSave(
                            selectedAccountId,
                            autoPay,
                            dueDayStr.toIntOrNull()?.coerceIn(1, 31),
                            contractNoStr.trim().takeIf { it.isNotBlank() },
                            installationNoStr.trim().takeIf { it.isNotBlank() },
                            tenantNameStr.trim().takeIf { it.isNotBlank() },
                            rentRaiseDayStr.toIntOrNull()?.coerceIn(1, 31),
                            if (rentRaiseMonthSet || rentRaiseDayStr.isNotBlank()) rentRaiseMonth.coerceIn(1, 12) else null,
                            applyToAll
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupKpiCard(
    title: String,
    value: String,
    sub: String?,
    accent: Color,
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
