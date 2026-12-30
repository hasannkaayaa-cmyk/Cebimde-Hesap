package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloatAsState
import com.example.ui.components.smoothSectionTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.UiState
import com.example.model.isSalaryTransaction
import androidx.compose.material.icons.rounded.Receipt
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CardLimitBar
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.ChartSlice
import com.example.ui.components.CompactSparklineChart
import com.example.ui.components.DebtDetailDialog
import com.example.ui.components.DualBarComparisonChart
import com.example.ui.components.LineSeriesChart
import com.example.ui.components.RecurringGroupCard
import com.example.ui.components.RecurringGrouping
import com.example.ui.components.SecurityVerifyDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TopMultiSelectState
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.TxListEntry
import com.example.ui.components.dragReorderHandle
import com.example.ui.components.rememberLazyColumnReorderState
import com.example.ui.components.reorderWithSelectionBlock
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.sheets.BankAccountEditorDialog
import com.example.ui.sheets.BankAccountStatementDialog
import com.example.ui.sheets.DebtEditorDialog
import com.example.ui.sheets.MemberStatementDialog
import com.example.ui.sheets.QuickAddMode
import com.example.ui.sheets.RecurringGroupDetailDialog
import com.example.ui.sheets.TransactionEditorDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private enum class IncomeSortMode(val labelTr: String, val labelEn: String) {
    CUSTOM_OR_DATE("Tarih (Yeni → Eski)", "Date (Newest)"),
    DATE_ASC("Tarih (Eski → Yeni)", "Date (Oldest)"),
    NAME_ASC("Ada Göre (A → Z)", "Name (A → Z)"),
    AMOUNT_DESC("Tutara Göre (Yüksek → Düşük)", "Amount (High → Low)"),
    MANUAL_ORDER("Özel Sıram", "Custom Order");

    fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelTr
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun IncomeBudgetScreen(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    debts: List<DebtRecord> = emptyList(),
    onOpenQuickAdd: (QuickAddMode) -> Unit
) {
    val lang = LocalAppLanguage.current
    val salaryVisible = LocalSalaryVisible.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")

    var selectedSection by remember { mutableIntStateOf(0) } // 0: Gelirler, 1: Banka & Kartlar, 2: Aile Kişileri
    var incomeFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Düzenli, 2: Düzensiz
    var incomeCategoryFilter by remember { mutableStateOf<String?>(null) }
    var incomeSortMode by remember { mutableStateOf(IncomeSortMode.CUSTOM_OR_DATE) }
    var selectedMonthFilter by remember { mutableIntStateOf(-1) } // -1 = Tümü, 0..11 = Month
    var selectedIncomeIds by remember { mutableStateOf(listOf<String>()) }
    var multiSelectIncomeMode by remember { mutableStateOf(false) }
    var selectedAccountIds by remember { mutableStateOf(listOf<String>()) }
    var multiSelectAccountMode by remember { mutableStateOf(false) }
    var selectedFamilyIds by remember { mutableStateOf(listOf<String>()) }
    var multiSelectFamilyMode by remember { mutableStateOf(false) }
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<BankAccount?>(null) }
    var selectedAccountDetail by remember { mutableStateOf<BankAccount?>(null) }
    var selectedMemberDetail by remember { mutableStateOf<FamilyMember?>(null) }
    var detailIncome by remember { mutableStateOf<FinanceTransaction?>(null) }
    var editingIncome by remember { mutableStateOf<FinanceTransaction?>(null) }
    var selectedIncomeGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedAccountInstructionGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedAccountInstructionKind by remember { mutableStateOf("EXPENSE") }
    var detailLoanDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var editingLoanDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var actionMenuGroupKey by remember { mutableStateOf<String?>(null) }
    var actionMenuTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var actionMenuAccountId by remember { mutableStateOf<String?>(null) }
    var actionMenuFamilyId by remember { mutableStateOf<String?>(null) }
    var pendingSecurityAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var unlockedAccountIds by remember { mutableStateOf(setOf<String>()) }
    var incomeSortInitialized by remember { mutableStateOf(false) }
    var pendingAccountCloseReassign by remember { mutableStateOf<Pair<BankAccount, String>?>(null) }

    val requestAccountClose: (BankAccount, String) -> Unit = { acc, closeAction ->
        val activeInstr = viewModel.activeInstructionsForAccount(acc.id)
        if (activeInstr.isNotEmpty()) {
            pendingAccountCloseReassign = acc to closeAction
        } else {
            when (closeAction) {
                "DISABLE" -> viewModel.setAccountDisabled(acc.id, true)
                "ARCHIVE" -> viewModel.archiveAccount(acc.id, true)
                "TRASH" -> viewModel.trashAccount(acc.id, true)
            }
        }
    }

    val monthFormat = remember(lang) { SimpleDateFormat("MMMM yyyy", locale) }
    val monthOptions = remember(lang, strings.allMonths) {
        listOf(-1 to strings.allMonths) + (0..11).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
            offset to monthFormat.format(cal.time)
        }
    }

    val activeIncomes = transactions.filter { !it.deleted && !it.archived && it.kind == "INCOME" }
    val activeExpenses = remember(transactions) {
        transactions.filter { !it.deleted && !it.archived && it.kind == "EXPENSE" }
    }
    val activeAccounts = remember(accounts, locale, prefs.pinnedAccountIds) {
        val pinnedOrder = prefs.pinnedAccountIds.toList()
        accounts
            .filter { !it.deleted && !it.archived }
            .sortedWith(
                compareBy<BankAccount> {
                    val pos = pinnedOrder.indexOf(it.id)
                    if (pos >= 0) pos else Int.MAX_VALUE
                }
                    .thenByDescending { it.sortOrder }
                    .thenBy { it.bankName.lowercase(locale) }
                    .thenBy { it.accountName.lowercase(locale) }
            )
    }

    LaunchedEffect(activeIncomes) {
        if (!incomeSortInitialized && activeIncomes.isNotEmpty()) {
            incomeSortInitialized = true
            if (activeIncomes.any { it.sortOrder > 0L }) {
                incomeSortMode = IncomeSortMode.MANUAL_ORDER
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.setTopMultiSelectState(null) }
    }
    LaunchedEffect(selectedSection) {
        if (selectedSection == 0 && !multiSelectIncomeMode) {
            viewModel.setTopMultiSelectState(null)
        } else if (selectedSection == 1 && !multiSelectAccountMode) {
            viewModel.setTopMultiSelectState(null)
        } else if (selectedSection == 2 && !multiSelectFamilyMode) {
            viewModel.setTopMultiSelectState(null)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.SegmentedSectionBar(
            options = if (isEn) listOf("Incomes", "Banks & Cards", "Family") else listOf("Gelirler", "Banka & Kart", "Aile"),
            selectedIndex = selectedSection,
            onSelect = { selectedSection = it }
        )

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = { smoothSectionTransition(forward = targetState >= initialState) },
            label = "income_budget_section",
            modifier = Modifier.weight(1f)
        ) { sectionIdx ->
        when (sectionIdx) {
            0 -> {
                val availableIncomeCategories = remember(activeIncomes) {
                    activeIncomes.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                }
                val baseFiltered = activeIncomes.filter { tx ->
                    val kindMatch = when (incomeFilter) {
                        1 -> tx.regular
                        2 -> !tx.regular
                        else -> true
                    }
                    val catMatch = incomeCategoryFilter == null || tx.category == incomeCategoryFilter
                    val monthMatch = if (selectedMonthFilter < 0) true else {
                        val targetCal = Calendar.getInstance().apply { add(Calendar.MONTH, -selectedMonthFilter) }
                        val txCal = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
                        txCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                            txCal.get(Calendar.MONTH) == targetCal.get(Calendar.MONTH)
                    }
                    kindMatch && catMatch && monthMatch
                }

                val groupedIncomes = remember(baseFiltered) {
                    RecurringGrouping.groupTransactions(baseFiltered, "INCOME")
                }
                val filteredIncomeEntries = remember(groupedIncomes, incomeSortMode, prefs.pinnedTxIds) {
                    val sorted = when (incomeSortMode) {
                        IncomeSortMode.CUSTOM_OR_DATE -> groupedIncomes.sortedByDescending { it.latestEpoch }
                        IncomeSortMode.DATE_ASC -> groupedIncomes.sortedBy { it.latestEpoch }
                        IncomeSortMode.NAME_ASC -> groupedIncomes.sortedBy { it.displayTitle.lowercase(Locale("tr", "TR")) }
                        IncomeSortMode.AMOUNT_DESC -> groupedIncomes.sortedByDescending { it.totalAmountTry }
                        IncomeSortMode.MANUAL_ORDER -> groupedIncomes.sortedWith(
                            compareByDescending<TxListEntry> { it.sortOrder }
                                .thenByDescending { it.latestEpoch }
                        )
                    }
                    val pinnedOrder = prefs.pinnedTxIds.toList()
                    sorted.sortedWith(
                        compareBy { entry ->
                            val pos = when (entry) {
                                is TxListEntry.Single -> pinnedOrder.indexOf(entry.tx.id)
                                is TxListEntry.RecurringGroup -> entry.items.map { pinnedOrder.indexOf(it.id) }.filter { it >= 0 }.minOrNull() ?: -1
                            }
                            if (pos >= 0) pos else Int.MAX_VALUE
                        }
                    )
                }
                val incomeListState = rememberLazyListState()
                val incomeReorderState = rememberLazyColumnReorderState(incomeListState)
                SideEffect { incomeReorderState.updateKeys(filteredIncomeEntries.map { it.key }) }

                LaunchedEffect(selectedSection, multiSelectIncomeMode, selectedIncomeIds, filteredIncomeEntries, prefs.pinnedTxIds, prefs.lockedTxIds, activeIncomes) {
                    if (selectedSection == 0 && multiSelectIncomeMode && selectedIncomeIds.isNotEmpty()) {
                        val allPinned = selectedIncomeIds.all { it in prefs.pinnedTxIds }
                        val allLocked = selectedIncomeIds.all { it in prefs.lockedTxIds }
                        val allHidden = activeIncomes.filter { it.id in selectedIncomeIds }.all { it.hidden }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedIncomeIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = allHidden,
                                supportsHide = true,
                                onTogglePin = {
                                    viewModel.setTxPinnedBulk(selectedIncomeIds, !allPinned)
                                    multiSelectIncomeMode = false
                                    selectedIncomeIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setTxLockedBulk(selectedIncomeIds, !allLocked)
                                    multiSelectIncomeMode = false
                                    selectedIncomeIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleHide = {
                                    viewModel.setTransactionsHiddenBulk(selectedIncomeIds, !allHidden)
                                    multiSelectIncomeMode = false
                                    selectedIncomeIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {
                                    val ordered = filteredIncomeEntries.toMutableList()
                                    val isEntrySelected: (TxListEntry) -> Boolean = { e ->
                                        when (e) {
                                            is TxListEntry.Single -> e.tx.id in selectedIncomeIds
                                            is TxListEntry.RecurringGroup -> e.items.isNotEmpty() && e.items.all { it.id in selectedIncomeIds }
                                        }
                                    }
                                    var moved = false
                                    for (i in 1 until ordered.size) {
                                        if (isEntrySelected(ordered[i]) && !isEntrySelected(ordered[i - 1])) {
                                            val tmp = ordered[i - 1]
                                            ordered[i - 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val flattened = RecurringGrouping.flattenForReorder(ordered)
                                        viewModel.reorderTransactions(flattened)
                                        val newPinnedInOrder = flattened.filter { it in prefs.pinnedTxIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedTxIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedTxIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setTxPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                        incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                    }
                                },
                                onMoveDown = {
                                    val ordered = filteredIncomeEntries.toMutableList()
                                    val isEntrySelected: (TxListEntry) -> Boolean = { e ->
                                        when (e) {
                                            is TxListEntry.Single -> e.tx.id in selectedIncomeIds
                                            is TxListEntry.RecurringGroup -> e.items.isNotEmpty() && e.items.all { it.id in selectedIncomeIds }
                                        }
                                    }
                                    var moved = false
                                    for (i in ordered.lastIndex - 1 downTo 0) {
                                        if (isEntrySelected(ordered[i]) && !isEntrySelected(ordered[i + 1])) {
                                            val tmp = ordered[i + 1]
                                            ordered[i + 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val flattened = RecurringGrouping.flattenForReorder(ordered)
                                        viewModel.reorderTransactions(flattened)
                                        val newPinnedInOrder = flattened.filter { it in prefs.pinnedTxIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedTxIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedTxIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setTxPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                        incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                    }
                                },
                                onClose = {
                                    multiSelectIncomeMode = false
                                    selectedIncomeIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 0) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                val selectedIncomeEntryKeys = remember(filteredIncomeEntries, selectedIncomeIds) {
                    selectedIncomeIds.mapNotNull { id ->
                        filteredIncomeEntries.firstOrNull { e ->
                            (e is TxListEntry.Single && e.tx.id == id) ||
                                (e is TxListEntry.RecurringGroup && e.items.any { it.id == id })
                        }?.key
                    }.distinct()
                }

                val visibleFilteredIncomes = remember(baseFiltered) { baseFiltered.filter { !it.hidden } }
                val hiddenIncomeCount = (baseFiltered.size - visibleFilteredIncomes.size).coerceAtLeast(0)
                val filteredIncomeTotalTry = remember(visibleFilteredIncomes) { visibleFilteredIncomes.sumOf { it.amountTry } }
                val showIncomeTotalBar = baseFiltered.isNotEmpty() || incomeFilter != 0 || incomeCategoryFilter != null || selectedMonthFilter >= 0
                val incomeFilterLabel = remember(incomeFilter, incomeCategoryFilter, selectedMonthFilter, monthOptions, lang) {
                    val parts = mutableListOf<String>()
                    parts += when (incomeFilter) {
                        1 -> if (isEn) "Regular" else "Düzenli"
                        2 -> if (isEn) "Irregular" else "Düzensiz"
                        else -> if (isEn) "All Income" else "Tüm Gelirler"
                    }
                    incomeCategoryFilter?.let { parts += localizedCategoryName(it, lang) }
                    if (selectedMonthFilter >= 0) {
                        monthOptions.firstOrNull { it.first == selectedMonthFilter }?.second?.let { parts += it }
                    }
                    parts.joinToString(" • ")
                }

                Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = incomeListState,
                    userScrollEnabled = incomeReorderState.draggingKey == null,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = if (showIncomeTotalBar) 172.dp else 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "monthly_budget_limits_card") {
                        val customExpenseCats = remember(prefs.customCategories) {
                            prefs.customCategories
                                .filter { it.kind.equals("EXPENSE", ignoreCase = true) }
                                .map { it.name }
                        }
                        com.example.ui.components.MonthlyBudgetLimitsCard(
                            transactions = transactions,
                            limitsMap = prefs.categoryBudgetLimits,
                            alertsEnabled = prefs.budgetAlertsEnabled,
                            customExpenseCategories = customExpenseCats,
                            timeZoneId = prefs.timeZoneId,
                            onSetLimit = { cat, limit ->
                                viewModel.setCategoryBudgetLimit(cat, limit)
                                viewModel.showMessage(
                                    if (limit == null) {
                                        if (isEn) "Budget limit removed." else "Bütçe limiti kaldırıldı."
                                    } else {
                                        if (isEn) "Budget limit saved." else "Bütçe limiti kaydedildi."
                                    }
                                )
                            },
                            onToggleAlertsEnabled = { enabled ->
                                viewModel.setBudgetAlertsEnabled(enabled)
                            }
                        )
                    }

                    item {
                        val incTypeOpts = listOf(0 to strings.allLabel, 1 to strings.regularLabel, 2 to strings.irregularLabel)
                        val catKeys = listOf<String?>(null) + availableIncomeCategories
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Type" else "Tür",
                                valueText = incTypeOpts.firstOrNull { it.first == incomeFilter }?.second ?: strings.allLabel,
                                options = incTypeOpts.map { (id, lbl) -> lbl to (incomeFilter == id) },
                                onSelectIndex = { i -> incTypeOpts.getOrNull(i)?.let { incomeFilter = it.first } },
                                isFiltered = incomeFilter != 0,
                                modifier = Modifier.weight(1f).testTag("income_type_dropdown")
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Category" else "Kategori",
                                valueText = incomeCategoryFilter?.let { localizedCategoryName(it, lang) } ?: strings.allLabel,
                                options = catKeys.map { k ->
                                    (k?.let { localizedCategoryName(it, lang) } ?: strings.allLabel) to (incomeCategoryFilter == k)
                                },
                                onSelectIndex = { i -> incomeCategoryFilter = catKeys.getOrNull(i) },
                                isFiltered = incomeCategoryFilter != null,
                                modifier = Modifier.weight(1.1f).testTag("income_category_dropdown")
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Date" else "Tarih",
                                valueText = monthOptions.firstOrNull { it.first == selectedMonthFilter }?.second ?: strings.allMonths,
                                options = monthOptions.map { (idx, lbl) -> lbl to (selectedMonthFilter == idx) },
                                onSelectIndex = { i -> monthOptions.getOrNull(i)?.let { selectedMonthFilter = it.first } },
                                isFiltered = selectedMonthFilter >= 0,
                                modifier = Modifier.weight(1.05f)
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Sort" else "Sırala",
                                valueText = incomeSortMode.localizedLabel(lang),
                                options = IncomeSortMode.entries.map { m -> m.localizedLabel(lang) to (incomeSortMode == m) },
                                onSelectIndex = { i -> IncomeSortMode.entries.getOrNull(i)?.let { incomeSortMode = it } },
                                isFiltered = incomeSortMode != IncomeSortMode.MANUAL_ORDER,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (filteredIncomeEntries.isEmpty()) {
                        item {
                            com.example.ui.components.ModernEmptyState(
                                icon = Icons.Rounded.AccountBalance,
                                title = if (isEn) "No income records found" else "Gelir kaydı bulunamadı",
                                subtitle = if (isEn) "Add regular salary or extra income entries and organize them by month." else "Düzenli maaş veya ek gelirlerinizi ekleyip aylara göre sıralayabilirsiniz."
                            )
                        }
                    }

                    itemsIndexed(filteredIncomeEntries, key = { _, item -> item.key }) { idx, entry ->
                        val isDragging = incomeReorderState.draggingKey == entry.key
                        val slotDisplacement by animateFloatAsState(
                            targetValue = incomeReorderState.displacementForIndex(idx),
                            label = "income_reorder_shift"
                        )
                        var pressingIcon by remember { mutableStateOf(false) }
                        if (entry is TxListEntry.RecurringGroup) {
                            val groupIds = remember(entry.items) { entry.items.map { it.id } }
                            val isGroupPinned = groupIds.isNotEmpty() && groupIds.all { it in prefs.pinnedTxIds }
                            val isGroupLocked = groupIds.isNotEmpty() && groupIds.all { it in prefs.lockedTxIds }
                            val isGroupHidden = groupIds.isNotEmpty() && entry.items.all { it.hidden }
                            val isGroupSelected = groupIds.isNotEmpty() && groupIds.all { it in selectedIncomeIds }
                            val groupSelOrder = if (isGroupSelected) selectedIncomeEntryKeys.indexOf(entry.key) else -1
                            val isSecondaryGroupDragged = incomeReorderState.isSecondaryDraggedItem(entry.key)
                            LaunchedEffect(isDragging, incomeReorderState.dragDeltaY) {
                                if ((isDragging || abs(incomeReorderState.dragDeltaY) > 1f) && actionMenuGroupKey == entry.groupKey) {
                                    actionMenuGroupKey = null
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 3f else if (isSecondaryGroupDragged) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (incomeReorderState.draggingKey != null) {
                                            if (isDragging || isSecondaryGroupDragged) incomeReorderState.translationYForItem(entry.key, idx) else slotDisplacement
                                        } else 0f
                                        scaleX = if (isDragging) 1.02f else if (isSecondaryGroupDragged) 0.96f else 1f
                                        scaleY = if (isDragging) 1.02f else if (isSecondaryGroupDragged) 0.96f else 1f
                                        alpha = if (isSecondaryGroupDragged) 0.92f else 1f
                                        shadowElevation = if (isDragging) 16f else if (isSecondaryGroupDragged) 8f else 0f
                                    }
                            ) {
                                RecurringGroupCard(
                                    group = entry,
                                    timeZoneId = prefs.timeZoneId,
                                    isDragging = isDragging,
                                    isHighlighted = false,
                                    isPinned = isGroupPinned,
                                    isLocked = isGroupLocked,
                                    isSelected = isGroupSelected,
                                    selectionOrder = groupSelOrder,
                                    menuExpanded = actionMenuGroupKey == entry.groupKey,
                                    modifier = Modifier.dragReorderHandle(
                                        itemKey = entry.key,
                                        index = idx,
                                        reorderState = incomeReorderState,
                                        selectedGroupKeys = selectedIncomeEntryKeys,
                                        onPressStateChange = { pressingIcon = it },
                                        onDismissMenu = {
                                            if (actionMenuGroupKey == entry.groupKey) actionMenuGroupKey = null
                                        },
                                        onLongPressMenu = {
                                            actionMenuGroupKey = entry.groupKey
                                        },
                                        onCommitMove = { from, to ->
                                            if (filteredIncomeEntries.size > 1 && from != to) {
                                                val reordered = reorderWithSelectionBlock(
                                                    items = filteredIncomeEntries,
                                                    keyOf = { it.key },
                                                    selectionOrder = selectedIncomeEntryKeys,
                                                    fromIndex = from,
                                                    toIndex = to
                                                )
                                                val flattened = RecurringGrouping.flattenForReorder(reordered)
                                                viewModel.reorderTransactions(flattened)
                                                val newPinnedInOrder = flattened.filter { it in prefs.pinnedTxIds }
                                                if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedTxIds.filter { it in newPinnedInOrder }) {
                                                    val restPinned = prefs.pinnedTxIds.filterNot { it in newPinnedInOrder }
                                                    viewModel.setTxPinnedBulk(newPinnedInOrder + restPinned, true)
                                                }
                                                incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                            }
                                        }
                                    ),
                                    onClick = {
                                        if (multiSelectIncomeMode) {
                                            selectedIncomeIds = if (isGroupSelected) {
                                                selectedIncomeIds.filterNot { it in groupIds }
                                            } else {
                                                selectedIncomeIds + groupIds.filterNot { it in selectedIncomeIds }
                                            }
                                            if (selectedIncomeIds.isEmpty()) multiSelectIncomeMode = false
                                        } else {
                                            selectedIncomeGroupKey = entry.groupKey
                                        }
                                    },
                                    onIconClick = {
                                        if (multiSelectIncomeMode) {
                                            selectedIncomeIds = if (isGroupSelected) {
                                                selectedIncomeIds.filterNot { it in groupIds }
                                            } else {
                                                selectedIncomeIds + groupIds.filterNot { it in selectedIncomeIds }
                                            }
                                            if (selectedIncomeIds.isEmpty()) multiSelectIncomeMode = false
                                        } else {
                                            selectedIncomeGroupKey = entry.groupKey
                                        }
                                    },
                                    onIconLongClick = {
                                        multiSelectIncomeMode = true
                                        val toAdd = groupIds.filterNot { it in selectedIncomeIds }
                                        if (toAdd.isNotEmpty()) selectedIncomeIds = selectedIncomeIds + toAdd
                                    },
                                    onTogglePin = { viewModel.setTxPinnedBulk(groupIds, !isGroupPinned) },
                                    onOpenMenu = { actionMenuGroupKey = entry.groupKey },
                                    onDismissMenu = { actionMenuGroupKey = null },
                                    menuContent = {
                                        DropdownMenuItem(
                                            text = { Text(if (isGroupPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                            onClick = { actionMenuGroupKey = null; viewModel.setTxPinnedBulk(groupIds, !isGroupPinned) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isGroupLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                            leadingIcon = { Icon(if (isGroupLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                            onClick = { actionMenuGroupKey = null; viewModel.setTxLockedBulk(groupIds, !isGroupLocked) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isGroupHidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                            leadingIcon = { Icon(if (isGroupHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                            onClick = { actionMenuGroupKey = null; viewModel.setTransactionsHiddenBulk(groupIds, !isGroupHidden) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                            onClick = {
                                                actionMenuGroupKey = null
                                                multiSelectIncomeMode = true
                                                val toAdd = groupIds.filterNot { it in selectedIncomeIds }
                                                if (toAdd.isNotEmpty()) selectedIncomeIds = selectedIncomeIds + toAdd
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "View Records & Charts" else "Kayıtları ve Grafikleri Gör") },
                                            leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null) },
                                            onClick = {
                                                actionMenuGroupKey = null
                                                selectedIncomeGroupKey = entry.groupKey
                                            }
                                        )
                                        if (idx > 0) {
                                            DropdownMenuItem(
                                                text = { Text(strings.moveUp) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                onClick = {
                                                    actionMenuGroupKey = null
                                                    val mutable = filteredIncomeEntries.toMutableList()
                                                    val moved = mutable.removeAt(idx)
                                                    mutable.add(idx - 1, moved)
                                                    viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(mutable))
                                                    incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                                }
                                            )
                                        }
                                        if (idx < filteredIncomeEntries.lastIndex) {
                                            DropdownMenuItem(
                                                text = { Text(strings.moveDown) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                onClick = {
                                                    actionMenuGroupKey = null
                                                    val mutable = filteredIncomeEntries.toMutableList()
                                                    val moved = mutable.removeAt(idx)
                                                    mutable.add(idx + 1, moved)
                                                    viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(mutable))
                                                    incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(strings.archive) },
                                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                            onClick = {
                                                actionMenuGroupKey = null
                                                groupIds.forEach { viewModel.archiveTransaction(it, true) }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                            onClick = {
                                                actionMenuGroupKey = null
                                                groupIds.forEach { viewModel.trashTransaction(it, true) }
                                            }
                                        )
                                    }
                                )
                                if (isDragging && incomeReorderState.draggedGroupKeys.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-6).dp, y = (-8).dp)
                                            .zIndex(4f)
                                    ) {
                                        Text(
                                            text = "+${incomeReorderState.draggedGroupKeys.size - 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            val tx = (entry as TxListEntry.Single).tx
                            val isSecondaryIncomeDragged = incomeReorderState.isSecondaryDraggedItem(tx.id)
                            val isCompactIncome = !tx.regular
                            LaunchedEffect(isDragging, incomeReorderState.dragDeltaY) {
                                if ((isDragging || abs(incomeReorderState.dragDeltaY) > 1f) && actionMenuTx?.id == tx.id) {
                                    actionMenuTx = null
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 3f else if (isSecondaryIncomeDragged) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (incomeReorderState.draggingKey != null) {
                                            if (isDragging || isSecondaryIncomeDragged) incomeReorderState.translationYForItem(tx.id, idx) else slotDisplacement
                                        } else 0f
                                        scaleX = if (isDragging) 1.02f else if (isSecondaryIncomeDragged) 0.96f else 1f
                                        scaleY = if (isDragging) 1.02f else if (isSecondaryIncomeDragged) 0.96f else 1f
                                        alpha = if (isSecondaryIncomeDragged) 0.92f else 1f
                                        shadowElevation = if (isDragging) 16f else if (isSecondaryIncomeDragged) 8f else 0f
                                    }
                            ) {
                                val isFamilyTagged = !tx.familyMember.isNullOrBlank()
                                val isPinned = tx.id in prefs.pinnedTxIds
                                val isLocked = tx.id in prefs.lockedTxIds
                                val isSelected = tx.id in selectedIncomeIds
                                val selOrder = selectedIncomeEntryKeys.indexOf(tx.id)
                                com.example.ui.components.FintechSurfaceCard(
                                    accentColor = if (isFamilyTagged) InfoBlue else if (tx.regular) MaterialTheme.colorScheme.primary else IncomeGreen,
                                    borderColor = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isDragging -> MaterialTheme.colorScheme.primary
                                        isFamilyTagged -> InfoBlue.copy(alpha = 0.48f)
                                        else -> IncomeGreen.copy(alpha = 0.34f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                                            else Modifier
                                        )
                                        .dragReorderHandle(
                                            itemKey = entry.key,
                                            index = idx,
                                            reorderState = incomeReorderState,
                                            selectedGroupKeys = selectedIncomeEntryKeys,
                                            onPressStateChange = { pressingIcon = it },
                                            onDismissMenu = {
                                                if (actionMenuTx?.id == tx.id) actionMenuTx = null
                                            },
                                            onLongPressMenu = {
                                                actionMenuTx = tx
                                            },
                                            onCommitMove = { from, to ->
                                                if (filteredIncomeEntries.size > 1 && from != to) {
                                                    val reordered = reorderWithSelectionBlock(
                                                        items = filteredIncomeEntries,
                                                        keyOf = { it.key },
                                                        selectionOrder = selectedIncomeEntryKeys,
                                                        fromIndex = from,
                                                        toIndex = to
                                                    )
                                                    val flattened = RecurringGrouping.flattenForReorder(reordered)
                                                    viewModel.reorderTransactions(flattened)
                                                    val newPinnedInOrder = flattened.filter { it in prefs.pinnedTxIds }
                                                    if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedTxIds.filter { it in newPinnedInOrder }) {
                                                        val restPinned = prefs.pinnedTxIds.filterNot { it in newPinnedInOrder }
                                                        viewModel.setTxPinnedBulk(newPinnedInOrder + restPinned, true)
                                                    }
                                                    incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                                }
                                            }
                                        )
                                        .clickable {
                                            if (multiSelectIncomeMode) {
                                                selectedIncomeIds = if (isSelected) selectedIncomeIds - tx.id else selectedIncomeIds + tx.id
                                                if (selectedIncomeIds.isEmpty()) multiSelectIncomeMode = false
                                            } else {
                                                detailIncome = tx
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = if (isCompactIncome) Modifier.padding(horizontal = 10.dp, vertical = 6.dp) else Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(if (isCompactIncome) 8.dp else 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .combinedClickable(
                                                    onClick = {
                                                        if (multiSelectIncomeMode) {
                                                            selectedIncomeIds = if (isSelected) selectedIncomeIds - tx.id else selectedIncomeIds + tx.id
                                                            if (selectedIncomeIds.isEmpty()) multiSelectIncomeMode = false
                                                        } else {
                                                            detailIncome = tx
                                                        }
                                                    },
                                                    onLongClick = {
                                                        multiSelectIncomeMode = true
                                                        if (tx.id !in selectedIncomeIds) {
                                                            selectedIncomeIds = selectedIncomeIds + tx.id
                                                        }
                                                    }
                                                )
                                        ) {
                                            CategoryIconBadge(
                                                category = tx.category,
                                                size = if (isCompactIncome) 30.dp else 38.dp
                                            )
                                            if (selOrder >= 0) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 4.dp, y = (-4).dp)
                                                        .size(18.dp)
                                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                ) {
                                                    Text(
                                                        text = "${selOrder + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isPinned) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(if (isCompactIncome) 12.dp else 14.dp)
                                                    )
                                                }
                                                if (isLocked) {
                                                    Icon(
                                                        Icons.Rounded.Lock,
                                                        contentDescription = if (isEn) "Locked" else "Kilitli",
                                                        tint = WarningAmber,
                                                        modifier = Modifier.size(if (isCompactIncome) 12.dp else 14.dp)
                                                    )
                                                }
                                                Text(
                                                    tx.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = if (isCompactIncome) 1 else 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Text(
                                                text = "${if (tx.regular) strings.regularLabel else strings.irregularLabel} • ${localizedCategoryName(tx.category, lang)}" +
                                                    (if (isCompactIncome) " • ${FinanceFormatters.formatDate(tx.paymentDateEpoch)}" else "") +
                                                    (tx.familyMember?.let { " • $it" } ?: ""),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!isCompactIncome) {
                                                Text(
                                                    FinanceFormatters.formatDate(tx.paymentDateEpoch),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = when {
                                                    tx.hidden -> strings.hiddenLabel
                                                    tx.isSalaryTransaction() && !salaryVisible -> "•••••• ₺"
                                                    else -> "+${FinanceFormatters.formatMoney(tx.amountTry)}"
                                                },
                                                style = if (isCompactIncome) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                                color = if (tx.isSalaryTransaction() && !salaryVisible) MaterialTheme.colorScheme.onSurfaceVariant else IncomeGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { viewModel.togglePinTx(tx.id) },
                                                    modifier = Modifier.testTag("income_pin_${tx.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = if (isPinned) (if (isEn) "Unpin row" else "Sabitlemeyi kaldır") else (if (isEn) "Pin row" else "Satırı sabitle"),
                                                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                        modifier = Modifier.size(if (isCompactIncome) 16.dp else 18.dp)
                                                    )
                                                }
                                                Box {
                                                    IconButton(onClick = { actionMenuTx = tx }) {
                                                        Icon(Icons.Rounded.MoreVert, contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri")
                                                    }
                                            DropdownMenu(
                                                expanded = actionMenuTx?.id == tx.id,
                                                onDismissRequest = { actionMenuTx = null }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(if (tx.id in prefs.pinnedTxIds) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Rounded.PushPin, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; viewModel.togglePinTx(tx.id) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (tx.id in prefs.lockedTxIds) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                                    leadingIcon = { Icon(if (tx.id in prefs.lockedTxIds) androidx.compose.material.icons.Icons.Rounded.LockOpen else androidx.compose.material.icons.Icons.Rounded.Lock, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; viewModel.toggleLockTx(tx.id) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (tx.hidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                                    leadingIcon = { Icon(if (tx.hidden) androidx.compose.material.icons.Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; viewModel.toggleHideTransaction(tx) { pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) } } }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Rounded.Checklist, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; multiSelectIncomeMode = true; if (tx.id !in selectedIncomeIds) selectedIncomeIds = selectedIncomeIds + tx.id }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(strings.editButton) },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; editingIncome = tx }
                                                )
                                                if (idx > 0) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.moveUp) },
                                                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                        onClick = {
                                                            actionMenuTx = null
                                                            val mutable = filteredIncomeEntries.toMutableList()
                                                            val moved = mutable.removeAt(idx)
                                                            mutable.add(idx - 1, moved)
                                                            viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(mutable))
                                                            incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                                        }
                                                    )
                                                }
                                                if (idx < filteredIncomeEntries.lastIndex) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.moveDown) },
                                                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                        onClick = {
                                                            actionMenuTx = null
                                                            val mutable = filteredIncomeEntries.toMutableList()
                                                            val moved = mutable.removeAt(idx)
                                                            mutable.add(idx + 1, moved)
                                                            viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(mutable))
                                                            incomeSortMode = IncomeSortMode.MANUAL_ORDER
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text(strings.archive) },
                                                    leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                                    onClick = { actionMenuTx = null; viewModel.archiveTransaction(tx.id, true) }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                                    onClick = { actionMenuTx = null; viewModel.trashTransaction(tx.id, true) }
                                                )
                                            }
                                        }
                                        }
                                        }
                                    }
                                }
                                if (isDragging && incomeReorderState.draggedGroupKeys.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-6).dp, y = (-8).dp)
                                            .zIndex(4f)
                                    ) {
                                        Text(
                                            text = "+${incomeReorderState.draggedGroupKeys.size - 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                com.example.ui.components.DynamicFilterTotalBar(
                    visible = showIncomeTotalBar,
                    filterLabel = incomeFilterLabel,
                    subtitle = buildString {
                        append(
                            if (isEn) "${visibleFilteredIncomes.size} records"
                            else "${visibleFilteredIncomes.size} kayıt"
                        )
                        if (hiddenIncomeCount > 0) {
                            append(
                                if (isEn) " ($hiddenIncomeCount hidden)"
                                else " ($hiddenIncomeCount gizli)"
                            )
                        }
                    },
                    totalLabel = if (isEn) "Total" else "Toplam",
                    totalAmountText = if (salaryVisible) FinanceFormatters.formatMoney(filteredIncomeTotalTry) else "••••••",
                    accentColor = IncomeGreen,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    barTestTag = "income_filter_total_bar",
                    amountTestTag = "income_filter_total_amount"
                )
                }
            }

            1 -> {
                val liveQuotes by viewModel.quotes.collectAsStateWithLifecycle()
                val totalCardDebt = activeAccounts.filter { it.accountType == "KREDI_KARTI" }.sumOf {
                    (-it.netCardBalance()).coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
                }
                val totalCardLimit = activeAccounts.filter { it.accountType == "KREDI_KARTI" }.sumOf {
                    it.creditLimit * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
                }
                val totalAccountBalance = activeAccounts.filter { it.accountType != "KREDI_KARTI" }.sumOf {
                    val base = if (it.accountType == "VADESIZ") it.netCheckingBalance() else it.balance
                    base * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
                } + activeAccounts.filter { it.accountType == "KREDI_KARTI" }.sumOf {
                    it.netCardBalance().coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
                }
                val totalFlexDebt = activeAccounts.filter { it.accountType == "VADESIZ" }.sumOf {
                    (-it.netCheckingBalance()).coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
                }
                val accountsListState = rememberLazyListState()
                val accountsReorderState = rememberLazyColumnReorderState(accountsListState)
                SideEffect {
                    accountsReorderState.updateKeys(activeAccounts.map { it.id })
                }

                LaunchedEffect(selectedSection, multiSelectAccountMode, selectedAccountIds, activeAccounts, prefs.pinnedAccountIds, prefs.lockedAccountIds) {
                    if (selectedSection == 1 && multiSelectAccountMode && selectedAccountIds.isNotEmpty()) {
                        val allPinned = selectedAccountIds.all { it in prefs.pinnedAccountIds }
                        val allLocked = selectedAccountIds.all { it in prefs.lockedAccountIds }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedAccountIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = false,
                                supportsHide = false,
                                onTogglePin = {
                                    viewModel.setAccountsPinnedBulk(selectedAccountIds, !allPinned)
                                    multiSelectAccountMode = false
                                    selectedAccountIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setAccountsLockedBulk(selectedAccountIds, !allLocked)
                                    multiSelectAccountMode = false
                                    selectedAccountIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {
                                    val ordered = activeAccounts.toMutableList()
                                    var moved = false
                                    for (i in 1 until ordered.size) {
                                        if (ordered[i].id in selectedAccountIds && ordered[i - 1].id !in selectedAccountIds) {
                                            val tmp = ordered[i - 1]
                                            ordered[i - 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val ids = ordered.map { it.id }
                                        viewModel.reorderAccounts(ids)
                                        val newPinnedInOrder = ids.filter { it in prefs.pinnedAccountIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedAccountIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedAccountIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setAccountsPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                    }
                                },
                                onMoveDown = {
                                    val ordered = activeAccounts.toMutableList()
                                    var moved = false
                                    for (i in ordered.lastIndex - 1 downTo 0) {
                                        if (ordered[i].id in selectedAccountIds && ordered[i + 1].id !in selectedAccountIds) {
                                            val tmp = ordered[i + 1]
                                            ordered[i + 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val ids = ordered.map { it.id }
                                        viewModel.reorderAccounts(ids)
                                        val newPinnedInOrder = ids.filter { it in prefs.pinnedAccountIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedAccountIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedAccountIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setAccountsPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                    }
                                },
                                onClose = {
                                    multiSelectAccountMode = false
                                    selectedAccountIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 1) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                LazyColumn(
                    state = accountsListState,
                    userScrollEnabled = accountsReorderState.draggingKey == null,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                    text = strings.cardsAndAccountsSummary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ExpenseRed.copy(alpha = 0.10f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(strings.totalCardDebt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(FinanceFormatters.formatMoney(totalCardDebt), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ExpenseRed)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(strings.totalCardLimit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(FinanceFormatters.formatMoney(totalCardLimit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = IncomeGreen.copy(alpha = 0.10f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(strings.totalAccountBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(FinanceFormatters.formatMoney(totalAccountBalance), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = IncomeGreen)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = WarningAmber.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(strings.totalKmhDebt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(FinanceFormatters.formatMoney(totalFlexDebt), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = WarningAmber)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { showAddAccountDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text(if (isEn) "Add Bank Account / Credit Card" else "Yeni Banka Hesabı / Kredi Kartı Ekle")
                        }
                    }

                    if (activeAccounts.isEmpty()) {
                        item {
                            com.example.ui.components.ModernEmptyState(
                                icon = Icons.Rounded.CreditCard,
                                title = if (isEn) "No accounts or cards saved" else "Kayıtlı hesap veya kart yok",
                                subtitle = if (isEn) "Add checking, term, overdraft, or credit card accounts to track branded cards and statements." else "Vadesiz, vadeli, esnek hesap ve kredi kartlarınızı ekleyerek kurumsal kart görünümü ve ekstre takibini başlatın."
                            )
                        }
                    }

                    if (activeAccounts.size > 1) {
                        item {
                            Text(
                                text = if (isEn) {
                                    "Tip: Hold a bank logo for multi-select, drag any card to reorder, or tap the pin icon."
                                } else {
                                    "İpucu: Çoklu seçim için banka logosuna basılı tutun, kartı sürükleyip sıralayın veya sabitle ikonuna dokunun."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    itemsIndexed(activeAccounts, key = { _, it -> it.id }) { idx, acc ->
                        val isCard = acc.accountType == "KREDI_KARTI"
                        val brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName)
                        val isDragging = accountsReorderState.draggingKey == acc.id
                        val isSecondaryAccDragged = accountsReorderState.isSecondaryDraggedItem(acc.id)
                        val isAccPinned = acc.id in prefs.pinnedAccountIds
                        val isAccUserLocked = acc.id in prefs.lockedAccountIds
                        val isAccSelected = acc.id in selectedAccountIds
                        val accSelOrder = selectedAccountIds.indexOf(acc.id)
                        val slotDisplacement by animateFloatAsState(
                            targetValue = accountsReorderState.displacementForIndex(idx),
                            label = "account_reorder_shift"
                        )
                        var pressingIcon by remember { mutableStateOf(false) }

                        LaunchedEffect(isDragging, accountsReorderState.dragDeltaY) {
                            if ((isDragging || abs(accountsReorderState.dragDeltaY) > 1f) && actionMenuAccountId == acc.id) {
                                actionMenuAccountId = null
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 3f else if (isSecondaryAccDragged) 2f else 0f)
                                .graphicsLayer {
                                    translationY = if (accountsReorderState.draggingKey != null) {
                                        if (isDragging || isSecondaryAccDragged) accountsReorderState.translationYForItem(acc.id, idx) else slotDisplacement
                                    } else 0f
                                    scaleX = if (isDragging) 1.02f else if (isSecondaryAccDragged) 0.96f else 1f
                                    scaleY = if (isDragging) 1.02f else if (isSecondaryAccDragged) 0.96f else 1f
                                    alpha = if (isSecondaryAccDragged) 0.92f else 1f
                                    shadowElevation = if (isDragging) 18f else if (isSecondaryAccDragged) 8f else 0f
                                }
                        ) {
                            val isAccountLocked = acc.requireAuthToView && acc.id !in unlockedAccountIds
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    if (isDragging || isAccSelected) 2.dp else 1.3.dp,
                                    when {
                                        isAccSelected -> MaterialTheme.colorScheme.primary
                                        acc.disabled -> MaterialTheme.colorScheme.outlineVariant
                                        isDragging -> brand.primaryColor
                                        else -> brand.primaryColor.copy(alpha = 0.55f)
                                    }
                                ),
                                shadowElevation = if (acc.disabled) 0.dp else if (isDragging) 6.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (acc.disabled) 0.56f else 1f)
                                    .animateContentSize(
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.85f,
                                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                        )
                                    )
                                    .dragReorderHandle(
                                        itemKey = acc.id,
                                        index = idx,
                                        reorderState = accountsReorderState,
                                        selectedGroupKeys = selectedAccountIds,
                                        onPressStateChange = { pressingIcon = it },
                                        onDismissMenu = {
                                            if (actionMenuAccountId == acc.id) actionMenuAccountId = null
                                        },
                                        onLongPressMenu = {
                                            actionMenuAccountId = acc.id
                                        },
                                        onCommitMove = { from, to ->
                                            if (activeAccounts.size > 1 && from != to) {
                                                val reordered = reorderWithSelectionBlock(
                                                    items = activeAccounts,
                                                    keyOf = { it.id },
                                                    selectionOrder = selectedAccountIds,
                                                    fromIndex = from,
                                                    toIndex = to
                                                )
                                                val ids = reordered.map { it.id }
                                                viewModel.reorderAccounts(ids)
                                                val newPinnedInOrder = ids.filter { it in prefs.pinnedAccountIds }
                                                if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedAccountIds.filter { it in newPinnedInOrder }) {
                                                    val restPinned = prefs.pinnedAccountIds.filterNot { it in newPinnedInOrder }
                                                    viewModel.setAccountsPinnedBulk(newPinnedInOrder + restPinned, true)
                                                }
                                            }
                                        }
                                    )
                                    .clickable {
                                        if (multiSelectAccountMode) {
                                            selectedAccountIds = if (isAccSelected) selectedAccountIds - acc.id else selectedAccountIds + acc.id
                                            if (selectedAccountIds.isEmpty()) multiSelectAccountMode = false
                                        } else if (!isDragging) {
                                            if (isAccountLocked) {
                                                pendingSecurityAction = {
                                                    unlockedAccountIds = unlockedAccountIds + acc.id
                                                    selectedAccountDetail = acc
                                                }
                                            } else {
                                                selectedAccountDetail = acc
                                            }
                                        }
                                    }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Corporate branded header strip with top-left bank logo (long-press for multi-select)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(brand.primaryColor, brand.secondaryColor)
                                                )
                                            )
                                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .combinedClickable(
                                                            onClick = {
                                                                if (multiSelectAccountMode) {
                                                                    selectedAccountIds = if (isAccSelected) selectedAccountIds - acc.id else selectedAccountIds + acc.id
                                                                    if (selectedAccountIds.isEmpty()) multiSelectAccountMode = false
                                                                } else if (isAccountLocked) {
                                                                    pendingSecurityAction = {
                                                                        unlockedAccountIds = unlockedAccountIds + acc.id
                                                                        selectedAccountDetail = acc
                                                                    }
                                                                } else {
                                                                    selectedAccountDetail = acc
                                                                }
                                                            },
                                                            onLongClick = {
                                                                multiSelectAccountMode = true
                                                                if (acc.id !in selectedAccountIds) {
                                                                    selectedAccountIds = selectedAccountIds + acc.id
                                                                }
                                                            }
                                                        )
                                                ) {
                                                    BankLogoBadge(brand = brand, size = 34.dp)
                                                    if (accSelOrder >= 0) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .offset(x = 4.dp, y = (-4).dp)
                                                                .size(18.dp)
                                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                        ) {
                                                            Text(
                                                                text = "${accSelOrder + 1}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (isAccPinned) {
                                                            Icon(
                                                                Icons.Rounded.PushPin,
                                                                contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        if (isAccUserLocked) {
                                                            Icon(
                                                                Icons.Rounded.Lock,
                                                                contentDescription = if (isEn) "Locked" else "Kilitli",
                                                                tint = WarningAmber,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = acc.bankName,
                                                            color = Color.White,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = listOfNotNull(
                                                            acc.accountName,
                                                            acc.last4Digits?.let { "•••• $it" },
                                                            if (acc.salaryAccount) (if (isEn) "★ Salary" else "★ Maaş") else null
                                                        ).joinToString(" • "),
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isAccountLocked) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Lock,
                                                            contentDescription = if (isEn) "Locked account" else "Kilitli hesap",
                                                            tint = Color.White.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    val displayBalance = when {
                                                        isCard -> acc.netCardBalance()
                                                        acc.accountType == "VADESIZ" -> acc.netCheckingBalance()
                                                        else -> acc.balance
                                                    }
                                                    Text(
                                                        text = when {
                                                            isCard && displayBalance > 0.009 -> if (isEn) "Positive Balance" else "Artı Bakiye"
                                                            isCard && displayBalance < -0.009 -> if (isEn) "Current Debt" else "Güncel Borç"
                                                            isCard -> if (isEn) "No Debt" else "Borç Yok"
                                                            acc.accountType == "VADESIZ" && displayBalance < -0.009 -> if (isEn) "Net (KMH Used)" else "Net (KMH Kullanıldı)"
                                                            acc.accountType == "VADESIZ" -> if (isEn) "Net Balance" else "Net Bakiye"
                                                            else -> acc.typeEnum.localizedLabel(lang).split(" ").first()
                                                        },
                                                        color = Color.White.copy(alpha = 0.78f),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                                val displayBalance = when {
                                                    isCard -> acc.netCardBalance()
                                                    acc.accountType == "VADESIZ" -> acc.netCheckingBalance()
                                                    else -> acc.balance
                                                }
                                                Text(
                                                    text = when {
                                                        isAccountLocked -> "•••••• ₺"
                                                        isCard || acc.accountType == "VADESIZ" -> FinanceFormatters.formatSignedMoney(displayBalance, acc.currency)
                                                        else -> FinanceFormatters.formatMoney(displayBalance, acc.currency)
                                                    },
                                                    color = when {
                                                        isAccountLocked -> Color.White
                                                        displayBalance < -0.009 -> Color(0xFFFFD4D4)
                                                        isCard && displayBalance > 0.009 -> Color(0xFFB9F6CA)
                                                        else -> Color.White
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.togglePinAccount(acc.id) },
                                                modifier = Modifier.testTag("account_pin_${acc.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = if (isAccPinned) (if (isEn) "Unpin card" else "Sabitlemeyi kaldır") else (if (isEn) "Pin card" else "Kartı sabitle"),
                                                    tint = if (isAccPinned) Color.White else Color.White.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(onClick = { actionMenuAccountId = acc.id }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = if (isEn) "Card options" else "Kart seçenekleri",
                                                        tint = Color.White
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = actionMenuAccountId == acc.id,
                                                    onDismissRequest = { actionMenuAccountId = null }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (isAccPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                                        onClick = { actionMenuAccountId = null; viewModel.togglePinAccount(acc.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isAccUserLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                                        leadingIcon = { Icon(if (isAccUserLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                                        onClick = { actionMenuAccountId = null; viewModel.toggleLockAccount(acc.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                                        onClick = {
                                                            actionMenuAccountId = null
                                                            multiSelectAccountMode = true
                                                            if (acc.id !in selectedAccountIds) {
                                                                selectedAccountIds = selectedAccountIds + acc.id
                                                            }
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isEn) "View Details" else "Detayları Gör") },
                                                        leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null) },
                                                        onClick = {
                                                            actionMenuAccountId = null
                                                            if (isAccountLocked) {
                                                                pendingSecurityAction = {
                                                                    unlockedAccountIds = unlockedAccountIds + acc.id
                                                                    selectedAccountDetail = acc
                                                                }
                                                            } else {
                                                                selectedAccountDetail = acc
                                                            }
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.editButton) },
                                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                        onClick = {
                                                            actionMenuAccountId = null
                                                            if (isAccountLocked) {
                                                                pendingSecurityAction = {
                                                                    unlockedAccountIds = unlockedAccountIds + acc.id
                                                                    editingAccount = acc
                                                                }
                                                            } else {
                                                                editingAccount = acc
                                                            }
                                                        }
                                                    )
                                                    if (idx > 0) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveUp) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                            onClick = {
                                                                actionMenuAccountId = null
                                                                val mutable = activeAccounts.toMutableList()
                                                                val moved = mutable.removeAt(idx)
                                                                mutable.add(idx - 1, moved)
                                                                val ids = mutable.map { it.id }
                                                                viewModel.reorderAccounts(ids)
                                                                val newPinnedInOrder = ids.filter { it in prefs.pinnedAccountIds }
                                                                if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedAccountIds.filter { it in newPinnedInOrder }) {
                                                                    val restPinned = prefs.pinnedAccountIds.filterNot { it in newPinnedInOrder }
                                                                    viewModel.setAccountsPinnedBulk(newPinnedInOrder + restPinned, true)
                                                                }
                                                            }
                                                        )
                                                    }
                                                    if (idx < activeAccounts.lastIndex) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveDown) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                            onClick = {
                                                                actionMenuAccountId = null
                                                                val mutable = activeAccounts.toMutableList()
                                                                val moved = mutable.removeAt(idx)
                                                                mutable.add(idx + 1, moved)
                                                                val ids = mutable.map { it.id }
                                                                viewModel.reorderAccounts(ids)
                                                                val newPinnedInOrder = ids.filter { it in prefs.pinnedAccountIds }
                                                                if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedAccountIds.filter { it in newPinnedInOrder }) {
                                                                    val restPinned = prefs.pinnedAccountIds.filterNot { it in newPinnedInOrder }
                                                                    viewModel.setAccountsPinnedBulk(newPinnedInOrder + restPinned, true)
                                                                }
                                                            }
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text(strings.archive) },
                                                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                                        onClick = { actionMenuAccountId = null; requestAccountClose(acc, "ARCHIVE") }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                                        onClick = { actionMenuAccountId = null; requestAccountClose(acc, "TRASH") }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                Column(
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isCard && acc.creditLimit > 0 && !isAccountLocked) {
                                        CardLimitBar(used = (-acc.netCardBalance()).coerceAtLeast(0.0), totalLimit = acc.creditLimit)
                                    }
                                    if (!isAccountLocked && acc.accountType == "VADESIZ" && (acc.flexLimit > 0 || acc.payableDebt() > 0)) {
                                        val availableWithKmh = (acc.netCheckingBalance() + acc.flexLimit).coerceAtLeast(0.0)
                                        com.example.ui.components.StatusPill(
                                            text = if (isEn) {
                                                "KMH Limit: ${FinanceFormatters.formatMoney(acc.flexLimit, acc.currency)} • Available: ${FinanceFormatters.formatMoney(availableWithKmh, acc.currency)} • Cutoff: ${acc.flexStatementDay ?: "-"}"
                                            } else {
                                                "KMH Limit: ${FinanceFormatters.formatMoney(acc.flexLimit, acc.currency)} • Kullanılabilir: ${FinanceFormatters.formatMoney(availableWithKmh, acc.currency)} • Kesim: ${acc.flexStatementDay ?: "-"}"
                                            },
                                            tint = if (acc.payableDebt() > 0.009) WarningAmber else brand.primaryColor
                                        )
                                    }
                                    if (acc.accountType == "VADELI") {
                                        com.example.ui.components.StatusPill(
                                            text = if (isEn) {
                                                "Interest ${acc.interestRate ?: 0.0}% • ${acc.termDays ?: 0} days • Maturity: ${acc.maturityDateEpoch?.let { FinanceFormatters.formatDate(it) } ?: "-"}"
                                            } else {
                                                "Faiz %${acc.interestRate ?: 0.0} • ${acc.termDays ?: 0} gün • Vade: ${acc.maturityDateEpoch?.let { FinanceFormatters.formatDate(it) } ?: "-"}"
                                            },
                                            tint = brand.primaryColor
                                        )
                                    }
                                    if (acc.disabled) {
                                        StatusPill(
                                            text = if (isEn) "Closed / Disabled" else "Kullanıma Kapatıldı",
                                            tint = ExpenseRed
                                        )
                                    }
                                    if (acc.currency != "TRY" && acc.entryRate != null) {
                                        val liveQuote = viewModel.quoteFor(acc.currency)
                                        val liveRate = liveQuote?.priceTry ?: viewModel.tryRateFor(acc.currency)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) "Entry: ${FinanceFormatters.formatCompactRate(acc.entryRate)}₺" else "Maliyet: ${FinanceFormatters.formatCompactRate(acc.entryRate)}₺",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            CompactSparklineChart(
                                                startRate = acc.entryRate,
                                                endRate = liveRate,
                                                series = liveQuote?.weeklySeries.orEmpty(),
                                                isFavorableWhenUp = true
                                            )
                                        }
                                    }
                                }
                            }
                            }
                            if (isDragging && accountsReorderState.draggedGroupKeys.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = (-8).dp)
                                        .zIndex(4f)
                                ) {
                                    Text(
                                        text = "+${accountsReorderState.draggedGroupKeys.size - 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val relationOptions = if (isEn) {
                    listOf("Me (Self)", "Spouse", "Child", "Mother", "Father", "Sibling", "Grandparent", "Relative / Other")
                } else {
                    listOf("Kendim", "Eş", "Çocuk", "Anne", "Baba", "Kardeş", "Büyükanne / Büyükbaba", "Akraba / Diğer")
                }
                var memberName by remember { mutableStateOf("") }
                var memberRelation by remember(lang) { mutableStateOf(relationOptions.first()) }
                var relationExpanded by remember { mutableStateOf(false) }
                val sortedFamilyMembers = remember(familyMembers, prefs.pinnedFamilyIds) {
                    familyMembers.sortedWith(
                        compareBy<FamilyMember> {
                            val pos = prefs.pinnedFamilyIds.indexOf(it.id)
                            if (pos >= 0) pos else Int.MAX_VALUE
                        }.thenBy { it.name.lowercase(locale) }
                    )
                }
                LaunchedEffect(selectedSection, multiSelectFamilyMode, selectedFamilyIds, prefs.pinnedFamilyIds, prefs.lockedFamilyIds) {
                    if (selectedSection == 2 && multiSelectFamilyMode && selectedFamilyIds.isNotEmpty()) {
                        val allPinned = selectedFamilyIds.all { it in prefs.pinnedFamilyIds }
                        val allLocked = selectedFamilyIds.all { it in prefs.lockedFamilyIds }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedFamilyIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = false,
                                supportsHide = false,
                                onTogglePin = {
                                    viewModel.setFamilyPinnedBulk(selectedFamilyIds, !allPinned)
                                    multiSelectFamilyMode = false
                                    selectedFamilyIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setFamilyLockedBulk(selectedFamilyIds, !allLocked)
                                    multiSelectFamilyMode = false
                                    selectedFamilyIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {},
                                onMoveDown = {},
                                onClose = {
                                    multiSelectFamilyMode = false
                                    selectedFamilyIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 2) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        com.example.ui.components.FintechSurfaceCard(
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (isEn) "Add Family Member" else "Aile Bireyi Ekle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memberName,
                                    onValueChange = { memberName = it },
                                    label = { Text(if (isEn) "Full Name" else "Ad Soyad") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ExposedDropdownMenuBox(
                                    expanded = relationExpanded,
                                    onExpandedChange = { relationExpanded = !relationExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = memberRelation,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(if (isEn) "Relationship Category" else "Yakınlık / Konum Kategorisi") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(relationExpanded) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = relationExpanded,
                                        onDismissRequest = { relationExpanded = false }
                                    ) {
                                        relationOptions.forEach { rel ->
                                            DropdownMenuItem(
                                                text = { Text(rel) },
                                                onClick = {
                                                    memberRelation = rel
                                                    relationExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (memberName.isNotBlank()) {
                                            viewModel.addFamilyMember(memberName, memberRelation)
                                            memberName = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (isEn) "Add to Family List" else "Aile Listesine Ekle")
                                }
                            }
                        }
                    }
                    items(sortedFamilyMembers, key = { it.id }) { m ->
                        val isFamPinned = m.id in prefs.pinnedFamilyIds
                        val isFamLocked = m.id in prefs.lockedFamilyIds
                        val isFamSelected = m.id in selectedFamilyIds
                        val famSelOrder = selectedFamilyIds.indexOf(m.id)
                        com.example.ui.components.FintechSurfaceCard(
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            borderColor = if (isFamSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.34f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isFamSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp)) else Modifier)
                                .combinedClickable(
                                    onClick = {
                                        if (multiSelectFamilyMode) {
                                            selectedFamilyIds = if (isFamSelected) selectedFamilyIds - m.id else selectedFamilyIds + m.id
                                            if (selectedFamilyIds.isEmpty()) multiSelectFamilyMode = false
                                        } else {
                                            selectedMemberDetail = m
                                        }
                                    },
                                    onLongClick = { actionMenuFamilyId = m.id }
                                )
                                .testTag("family_member_row_${m.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .combinedClickable(
                                            onClick = {
                                                if (multiSelectFamilyMode) {
                                                    selectedFamilyIds = if (isFamSelected) selectedFamilyIds - m.id else selectedFamilyIds + m.id
                                                    if (selectedFamilyIds.isEmpty()) multiSelectFamilyMode = false
                                                } else {
                                                    selectedMemberDetail = m
                                                }
                                            },
                                            onLongClick = {
                                                multiSelectFamilyMode = true
                                                if (m.id !in selectedFamilyIds) selectedFamilyIds = selectedFamilyIds + m.id
                                            }
                                        )
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    if (famSelOrder >= 0) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-6).dp)
                                                .size(18.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        ) {
                                            Text(
                                                text = "${famSelOrder + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (isFamPinned) {
                                            Icon(Icons.Rounded.PushPin, contentDescription = if (isEn) "Pinned" else "Sabitlendi", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                        }
                                        if (isFamLocked) {
                                            Icon(Icons.Rounded.Lock, contentDescription = if (isEn) "Locked" else "Kilitli", tint = WarningAmber, modifier = Modifier.size(13.dp))
                                        }
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        "${m.relation} • ${if (isEn) "Tap for statement" else "Ekstre & analiz için dokunun"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.togglePinFamily(m.id) },
                                    modifier = Modifier.testTag("family_pin_${m.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = if (isFamPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                                        tint = if (isFamPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { actionMenuFamilyId = m.id },
                                        modifier = Modifier.testTag("family_menu_${m.id}")
                                    ) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = if (isEn) "Options" else "Seçenekler")
                                    }
                                    DropdownMenu(
                                        expanded = actionMenuFamilyId == m.id,
                                        onDismissRequest = { actionMenuFamilyId = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (isFamPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                            onClick = { actionMenuFamilyId = null; viewModel.togglePinFamily(m.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isFamLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                            leadingIcon = { Icon(if (isFamLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                            onClick = { actionMenuFamilyId = null; viewModel.toggleLockFamily(m.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                            onClick = {
                                                actionMenuFamilyId = null
                                                multiSelectFamilyMode = true
                                                if (m.id !in selectedFamilyIds) selectedFamilyIds = selectedFamilyIds + m.id
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Statement & Analysis" else "Ekstre & Analiz") },
                                            leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null) },
                                            onClick = { actionMenuFamilyId = null; selectedMemberDetail = m }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.delete, color = ExpenseRed) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                            onClick = { actionMenuFamilyId = null; viewModel.deleteFamilyMember(m.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Family Spending, Income & Budget Charts (Pie/Donut, Bar, Line)
                    item {
                        val userProfileUi by viewModel.userProfileState.collectAsStateWithLifecycle()
                        val displayName = (userProfileUi as? UiState.Success)?.data?.displayName?.trim().orEmpty()
                        val personalLabel = if (displayName.isNotBlank()) {
                            if (isEn) "Personal ($displayName)" else "Kişisel ($displayName)"
                        } else {
                            if (isEn) "Personal" else "Kişisel"
                        }
                        val familyGroupLabel = if (isEn) "Family" else "Aile"

                        var famChartPeriod by remember { mutableIntStateOf(2) } // 0: Bu Ay, 1: Bu Yıl, 2: Tümü
                        var famChartMetric by remember { mutableIntStateOf(0) } // 0: Gider, 1: Gelir, 2: Net Bütçe

                        val filteredFamTxs = remember(transactions, famChartPeriod) {
                            val now = Calendar.getInstance()
                            val curY = now.get(Calendar.YEAR)
                            val curM = now.get(Calendar.MONTH)
                            transactions.filter { tx ->
                                if (tx.deleted || tx.archived || tx.hidden) return@filter false
                                val c = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
                                when (famChartPeriod) {
                                    0 -> c.get(Calendar.YEAR) == curY && c.get(Calendar.MONTH) == curM
                                    1 -> c.get(Calendar.YEAR) == curY
                                    else -> true
                                }
                            }
                        }

                        val entities = remember(familyMembers, filteredFamTxs, personalLabel, familyGroupLabel) {
                            val list = mutableListOf(personalLabel to "", familyGroupLabel to "Aile")
                            familyMembers.forEach { fm ->
                                if (fm.name.isNotBlank() && list.none { it.second.equals(fm.name, ignoreCase = true) }) {
                                    list += fm.name to fm.name
                                }
                            }
                            filteredFamTxs.mapNotNull { it.familyMember?.trim()?.takeIf { n -> n.isNotBlank() } }.forEach { n ->
                                if (list.none { it.second.equals(n, ignoreCase = true) }) {
                                    list += n to n
                                }
                            }
                            filteredFamTxs.flatMap { it.assignedLineItemMembers() }.forEach { n ->
                                if (!com.example.model.isPersonalAssignee(n) && list.none { it.second.equals(n, ignoreCase = true) }) {
                                    list += n to n
                                }
                            }
                            list
                        }

                        val entityMetrics = remember(entities, filteredFamTxs) {
                            entities.map { (label, key) ->
                                val inc = filteredFamTxs.filter { tx ->
                                    tx.kind == "INCOME" && if (key.isBlank()) tx.familyMember.isNullOrBlank()
                                    else tx.familyMember.equals(key, ignoreCase = true)
                                }.sumOf { it.amountTry }
                                val exp = filteredFamTxs.filter { it.kind == "EXPENSE" }
                                    .sumOf { it.familyMemberExpenseShareTry(key) }
                                Triple(label, inc, exp)
                            }
                        }

                        val pieSlices = remember(entityMetrics, famChartMetric) {
                            val palette = listOf(
                                Color(0xFF4F46E5),
                                Color(0xFF0D9488),
                                Color(0xFFEA580C),
                                Color(0xFF7C3AED),
                                Color(0xFF0284C7),
                                Color(0xFFDC2626),
                                Color(0xFFD97706),
                                Color(0xFF16A34A)
                            )
                            entityMetrics.mapIndexedNotNull { idx, (label, inc, exp) ->
                                val v = when (famChartMetric) {
                                    0 -> exp
                                    1 -> inc
                                    else -> (inc - exp).coerceAtLeast(0.0)
                                }
                                if (v > 0.0) ChartSlice(label = label, value = v, color = palette[idx % palette.size]) else null
                            }
                        }

                        val monthlyTrendPoints = remember(filteredFamTxs, famChartMetric, lang) {
                            val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
                            val fmt = SimpleDateFormat("MMM yy", locale)
                            val cal = Calendar.getInstance()
                            filteredFamTxs
                                .groupBy { tx ->
                                    cal.timeInMillis = tx.paymentDateEpoch
                                    cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.MONTH)
                                }
                                .toSortedMap()
                                .entries
                                .toList()
                                .takeLast(6)
                                .map { entry ->
                                    val list = entry.value
                                    val lbl = fmt.format(java.util.Date(list.first().paymentDateEpoch))
                                    val inc = list.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
                                    val exp = list.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
                                    val value = when (famChartMetric) {
                                        0 -> exp
                                        1 -> inc
                                        else -> inc - exp
                                    }
                                    lbl to value
                                }
                        }

                        Spacer(Modifier.height(4.dp))
                        com.example.ui.components.FintechSurfaceCard(
                            accentColor = Color(0xFF7C3AED),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isEn) "Family Spending & Budget Charts" else "Aile Harcama ve Bütçe Grafikleri",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) {
                                        "Includes salary in income totals (exact salary remains hidden)."
                                    } else {
                                        "Toplam gelirlere maaş dahildir (maaş tutarı ayrıca gizli tutulur)."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(selected = famChartPeriod == 0, onClick = { famChartPeriod = 0 }, label = { Text(if (isEn) "This Month" else "Bu Ay") })
                                    FilterChip(selected = famChartPeriod == 1, onClick = { famChartPeriod = 1 }, label = { Text(if (isEn) "This Year" else "Bu Yıl") })
                                    FilterChip(selected = famChartPeriod == 2, onClick = { famChartPeriod = 2 }, label = { Text(strings.allLabel) })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(selected = famChartMetric == 0, onClick = { famChartMetric = 0 }, label = { Text(if (isEn) "Expenses" else "Gider") })
                                    FilterChip(selected = famChartMetric == 1, onClick = { famChartMetric = 1 }, label = { Text(if (isEn) "Income" else "Gelir") })
                                    FilterChip(selected = famChartMetric == 2, onClick = { famChartMetric = 2 }, label = { Text(if (isEn) "Budget" else "Bütçe") })
                                }

                                // 1) Pie / Donut Chart
                                Text(
                                    text = if (isEn) "Distribution (Pie)" else "Dağılım (Pasta)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (pieSlices.isEmpty()) {
                                    Text(
                                        text = if (isEn) "No data for the selected period." else "Seçili dönem için veri bulunmuyor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    CategoryDonutChart(
                                        slices = pieSlices,
                                        centerTitle = when (famChartMetric) {
                                            0 -> if (isEn) "Expense" else "Gider"
                                            1 -> if (isEn) "Income" else "Gelir"
                                            else -> if (isEn) "Net" else "Bütçe"
                                        },
                                        centerValue = FinanceFormatters.formatMoney(pieSlices.sumOf { it.value })
                                    )
                                }

                                // 2) Bar Chart (Income vs Expense by Member)
                                Text(
                                    text = if (isEn) "Income vs Expense (Bar)" else "Gelir / Gider Karşılaştırması (Sütun)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val barItems = entityMetrics.filter { it.second > 0.0 || it.third > 0.0 }
                                if (barItems.isEmpty()) {
                                    Text(
                                        text = if (isEn) "No comparison records yet." else "Karşılaştırılacak kayıt henüz yok.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    DualBarComparisonChart(
                                        items = barItems,
                                        primaryLabel = if (isEn) "Income" else "Gelir",
                                        secondaryLabel = if (isEn) "Expense" else "Gider",
                                        primaryColor = IncomeGreen,
                                        secondaryColor = ExpenseRed
                                    )
                                }

                                // 3) Line Chart (Monthly Trend)
                                Text(
                                    text = if (isEn) "Monthly Trend (Line)" else "Aylık Eğilim (Çizgi)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (monthlyTrendPoints.isEmpty()) {
                                    Text(
                                        text = if (isEn) "Not enough history for trend chart." else "Eğilim grafiği için henüz yeterli veri yok.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LineSeriesChart(
                                        points = monthlyTrendPoints,
                                        lineColor = when (famChartMetric) {
                                            0 -> ExpenseRed
                                            1 -> IncomeGreen
                                            else -> InfoBlue
                                        },
                                        unitSuffix = "₺"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showAddAccountDialog || editingAccount != null) {
        BankAccountEditorDialog(
            existingAccount = editingAccount,
            onSave = { accountToSave ->
                viewModel.saveAccount(accountToSave) {
                    showAddAccountDialog = false
                    editingAccount = null
                }
            },
            onDismiss = {
                showAddAccountDialog = false
                editingAccount = null
            }
        )
    }

    val syncedSelectedAccount = selectedAccountDetail?.let { sel ->
        accounts.firstOrNull { it.id == sel.id && !it.deleted && !it.archived }
    }
    syncedSelectedAccount?.let { acc ->
        BankAccountStatementDialog(
            acc = acc,
            transactions = transactions,
            debts = debts,
            onEditAccount = {
                selectedAccountDetail = null
                editingAccount = acc
            },
            onToggleDisabled = { disabled ->
                if (disabled) requestAccountClose(acc, "DISABLE")
                else viewModel.setAccountDisabled(acc.id, false)
                selectedAccountDetail = null
            },
            onArchiveAccount = {
                requestAccountClose(acc, "ARCHIVE")
                selectedAccountDetail = null
            },
            onDeleteAccount = {
                requestAccountClose(acc, "TRASH")
                selectedAccountDetail = null
            },
            onSelectInstructionGroup = { group ->
                selectedAccountInstructionKind = group.kind
                selectedAccountInstructionGroupKey = group.groupKey
            },
            onSelectTransaction = { tx ->
                detailIncome = tx
            },
            onEditTransaction = { tx ->
                editingIncome = tx
            },
            onDeleteTransaction = { tx ->
                viewModel.trashTransaction(tx.id, true)
            },
            pinnedTxIds = prefs.pinnedTxIds,
            lockedTxIds = prefs.lockedTxIds,
            onTogglePinTx = { txId -> viewModel.togglePinTx(txId) },
            onToggleLockTx = { txId -> viewModel.toggleLockTx(txId) },
            onToggleHideTx = { tx ->
                viewModel.toggleHideTransaction(tx) { pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) } }
            },
            onArchiveTx = { tx -> viewModel.archiveTransaction(tx.id, true) },
            onLinkOrphanedSalaryTxs = { orphaned ->
                viewModel.linkTransactionsToAccount(orphaned, acc.id)
            },
            onSelectLoanDebt = { debt ->
                detailLoanDebt = debt
            },
            timeZoneId = prefs.timeZoneId,
            virtualCards = prefs.virtualCards,
            onSaveVirtualCard = { viewModel.saveVirtualCard(it) },
            onRemoveVirtualCard = { viewModel.removeVirtualCard(it) },
            onSyncDebtToCurrentCycle = {
                viewModel.recalculateCardDebtToCurrentCycle(acc.id)
            },
            allAccounts = activeAccounts,
            onPayDebt = { sourceAccountId, amount, payFull ->
                viewModel.payCardOrAccountDebt(
                    targetAccountId = acc.id,
                    sourceAccountId = sourceAccountId,
                    amountInTargetCurrency = amount,
                    payFull = payFull
                )
            },
            onDismiss = { selectedAccountDetail = null }
        )
    }

    val activeAccountInstructionGroup = remember(
        selectedAccountInstructionGroupKey,
        selectedAccountInstructionKind,
        activeExpenses,
        activeIncomes
    ) {
        selectedAccountInstructionGroupKey?.let { key ->
            val pool = if (selectedAccountInstructionKind == "INCOME") activeIncomes else activeExpenses
            val matching = pool.filter { RecurringGrouping.groupKeyFor(it) == key }
            if (matching.isNotEmpty()) {
                RecurringGrouping.groupTransactions(matching, selectedAccountInstructionKind)
                    .filterIsInstance<TxListEntry.RecurringGroup>()
                    .firstOrNull { it.groupKey == key }
            } else {
                null
            }
        }
    }
    activeAccountInstructionGroup?.let { group ->
        RecurringGroupDetailDialog(
            group = group,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onSelectTransaction = { tx -> detailIncome = tx },
            onEditTransaction = { tx -> editingIncome = tx },
            onUpdateInstruction = { accountId, autoPay, dueDay, contractNo, installationNo, tenantName, rentRaiseDay, rentRaiseMonth, applyToAll ->
                viewModel.updateGroupInstruction(
                    groupItems = group.items,
                    accountId = accountId,
                    autoPay = autoPay,
                    dueDay = dueDay,
                    contractNo = contractNo,
                    installationNo = installationNo,
                    tenantName = tenantName,
                    rentRaiseDay = rentRaiseDay,
                    rentRaiseMonth = rentRaiseMonth,
                    applyToAll = applyToAll
                )
            },
            onEndContract = {
                viewModel.endBillContract(group.items)
            },
            onDismiss = { selectedAccountInstructionGroupKey = null }
        )
    }

    pendingAccountCloseReassign?.let { (closingAcc, closeAction) ->
        val activeInstr = remember(closingAcc.id, transactions) {
            viewModel.activeInstructionsForAccount(closingAcc.id)
        }
        com.example.ui.components.ReassignAccountInstructionsDialog(
            closingAccount = closingAcc,
            activeInstructions = activeInstr,
            candidateAccounts = accounts,
            closeAction = closeAction,
            onConfirm = { newAccountId, endContracts ->
                viewModel.reassignInstructionsAndCloseAccount(
                    accountId = closingAcc.id,
                    closeAction = closeAction,
                    newAccountId = newAccountId,
                    endContracts = endContracts
                )
                pendingAccountCloseReassign = null
            },
            onDismiss = { pendingAccountCloseReassign = null }
        )
    }

    val syncedDetailLoanDebt = detailLoanDebt?.let { cur ->
        debts.firstOrNull { it.id == cur.id && !it.deleted && !it.archived }
    }
    syncedDetailLoanDebt?.let { debt ->
        DebtDetailDialog(
            debt = debt,
            liveQuote = viewModel.quoteFor(debt.currency),
            timeZoneId = prefs.timeZoneId,
            accounts = accounts,
            transactions = transactions,
            onDismiss = { detailLoanDebt = null },
            onEdit = {
                detailLoanDebt = null
                editingLoanDebt = debt
            },
            onArchive = {
                viewModel.archiveDebt(debt.id)
                detailLoanDebt = null
            },
            onTrash = {
                viewModel.trashDebt(debt.id)
                detailLoanDebt = null
            },
            onPayWithAccount = { sourceId, amount ->
                viewModel.payDebtWithAccount(debt, sourceId, amount)
                detailLoanDebt = null
            }
        )
    }

    editingLoanDebt?.let { debt ->
        DebtEditorDialog(
            debt = debt,
            accounts = accounts,
            familyMembers = familyMembers,
            onSave = { updated ->
                viewModel.saveDebt(updated) { editingLoanDebt = null }
            },
            onDismiss = { editingLoanDebt = null }
        )
    }

    selectedMemberDetail?.let { member ->
        MemberStatementDialog(
            member = member,
            transactions = transactions,
            debts = debts,
            rateLookup = { viewModel.tryRateFor(it) },
            onDismiss = { selectedMemberDetail = null }
        )
    }

    val activeIncomeGroup = remember(selectedIncomeGroupKey, activeIncomes) {
        selectedIncomeGroupKey?.let { key ->
            val matching = activeIncomes.filter { RecurringGrouping.groupKeyFor(it) == key }
            if (matching.isNotEmpty()) {
                RecurringGrouping.groupTransactions(matching, "INCOME")
                    .filterIsInstance<TxListEntry.RecurringGroup>()
                    .firstOrNull { it.groupKey == key }
            } else {
                null
            }
        }
    }
    activeIncomeGroup?.let { group ->
        RecurringGroupDetailDialog(
            group = group,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onDismiss = { selectedIncomeGroupKey = null },
            onSelectTransaction = { tx -> detailIncome = tx },
            onEditTransaction = { tx -> editingIncome = tx },
            onUpdateInstruction = { accountId, autoPay, dueDay, contractNo, installationNo, tenantName, rentRaiseDay, rentRaiseMonth, applyToAll ->
                viewModel.updateGroupInstruction(
                    groupItems = group.items,
                    accountId = accountId,
                    autoPay = autoPay,
                    dueDay = dueDay,
                    contractNo = contractNo,
                    installationNo = installationNo,
                    tenantName = tenantName,
                    rentRaiseDay = rentRaiseDay,
                    rentRaiseMonth = rentRaiseMonth,
                    applyToAll = applyToAll
                )
            }
        )
    }

    val syncedDetailIncome = detailIncome?.let { current ->
        transactions.firstOrNull { it.id == current.id && !it.deleted && !it.archived }
    }
    syncedDetailIncome?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onDismiss = { detailIncome = null },
            onEdit = {
                detailIncome = null
                editingIncome = tx
            },
            onArchive = {
                viewModel.archiveTransaction(tx.id, true)
                detailIncome = null
            },
            onTrash = {
                viewModel.trashTransaction(tx.id, true)
                detailIncome = null
            },
            onToggleHide = {
                viewModel.toggleHideTransaction(tx) {
                    pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) }
                }
            },
            familyMembers = familyMembers,
            onUpdateLineItems = { updatedItems ->
                viewModel.updateTransactionLineItems(tx, updatedItems)
            }
        )
    }

    editingIncome?.let { tx ->
        TransactionEditorDialog(
            tx = tx,
            accounts = accounts,
            familyMembers = familyMembers,
            customCategories = prefs.customCategories,
            onAddCustomCategory = { viewModel.addCustomCategory(it) },
            onSave = { updated ->
                viewModel.saveTransaction(updated) { editingIncome = null }
            },
            onCreateNewTx = { newTx ->
                viewModel.saveTransaction(newTx)
            },
            onDismiss = { editingIncome = null }
        )
    }

    pendingSecurityAction?.let { action ->
        SecurityVerifyDialog(
            hasPin = prefs.hasPin,
            biometricEnabled = prefs.biometricEnabled,
            verifyPin = { viewModel.verifyPin(it) },
            onVerified = {
                action()
                pendingSecurityAction = null
            },
            onDismiss = { pendingSecurityAction = null }
        )
    }
}
