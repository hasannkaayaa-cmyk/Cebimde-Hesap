package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.example.ui.components.smoothSectionTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtDirection
import com.example.model.DebtDueStatus
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.ui.components.CardLimitBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CompactSparklineChart
import com.example.ui.components.CurrencyDropdownField
import com.example.ui.components.DebtDetailDialog
import com.example.ui.components.DebtDirectionIconBadge
import com.example.ui.components.RecurringGroupCard
import com.example.ui.components.RecurringGrouping
import com.example.ui.components.SecurityVerifyDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TopMultiSelectState
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.TxListEntry
import com.example.ui.components.UtilityBrandBadge
import com.example.ui.components.UtilityBrandCatalog
import com.example.ui.components.dragReorderHandle
import com.example.ui.components.rememberLazyColumnReorderState
import com.example.ui.components.reorderWithSelectionBlock
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.sheets.DebtEditorDialog
import com.example.ui.sheets.QuickAddMode
import com.example.ui.sheets.RecurringGroupDetailDialog
import com.example.ui.sheets.TransactionEditorDialog
import com.example.ui.sheets.UtilityConsumptionDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ListSortMode(val labelTr: String, val labelEn: String) {
    DATE_DESC("Yeni → Eski", "Newest"),
    DATE_ASC("Eski → Yeni", "Oldest"),
    NAME_ASC("Ada Göre (A → Z)", "Name (A → Z)"),
    AMOUNT_DESC("Tutar (Yüksek → Düşük)", "Amount (High → Low)"),
    MANUAL_ORDER("Özel Sıram", "Custom Order");

    fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else labelTr
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDebtScreen(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember> = emptyList(),
    highlightedTxId: String?,
    onClearHighlight: () -> Unit,
    onOpenQuickAdd: (QuickAddMode) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")

    var selectedSection by remember { mutableIntStateOf(0) } // 0: Giderler, 1: Borç & Krediler, 2: KDV Vergi
    var expenseSubFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Düzenli, 2: Düzensiz, 3: Otomatik Talimat
    var autoPaySectionExpanded by remember { mutableStateOf(true) }
    var expenseCategoryFilter by remember { mutableStateOf<String?>(null) }
    var expenseDateFilterKey by remember { mutableStateOf("ALL") } // ALL, TODAY, YESTERDAY, THIS_WEEK, LAST_WEEK, LAST_7_DAYS, CUSTOM_DAY, CUSTOM_WEEK, MONTH_0..MONTH_11
    var expenseCustomDateEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showExpenseCustomDayPicker by remember { mutableStateOf(false) }
    var showExpenseCustomWeekPicker by remember { mutableStateOf(false) }
    var expenseSortMode by remember { mutableStateOf(ListSortMode.DATE_DESC) }
    var selectedExpenseIds by remember { mutableStateOf(listOf<String>()) }
    var multiSelectExpenseMode by remember { mutableStateOf(false) }

    var debtSubFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Düzenli/Kredi, 2: Düzensiz Borç, 3: Alacaklar
    var debtMonthFilter by remember { mutableIntStateOf(-1) }
    var debtSortMode by remember { mutableStateOf(ListSortMode.DATE_DESC) }
    var selectedDebtIds by remember { mutableStateOf(listOf<String>()) }
    var multiSelectDebtMode by remember { mutableStateOf(false) }
    var unpaidLentReminderTarget by remember { mutableStateOf<DebtRecord?>(null) }

    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val liveQuotes by viewModel.quotes.collectAsStateWithLifecycle()
    var variableBillTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var detailTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var editingDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var detailDebt by remember { mutableStateOf<DebtRecord?>(null) }
    var utilityDialogTarget by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var pendingSecurityAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var expenseSortInitialized by remember { mutableStateOf(false) }
    var debtSortInitialized by remember { mutableStateOf(false) }

    val monthFormat = remember(lang) { SimpleDateFormat("MMMM yyyy", locale) }
    val shortDayFormat = remember(lang) { SimpleDateFormat("dd MMM", locale) }
    val fullDayFormat = remember(lang) { SimpleDateFormat("dd.MM.yyyy", locale) }
    val expenseDateOptions = remember(lang, strings.allDates, expenseCustomDateEpoch, expenseDateFilterKey) {
        val customWeekRangeLabel = if (expenseDateFilterKey == "CUSTOM_WEEK") {
            val calStart = Calendar.getInstance().apply {
                timeInMillis = expenseCustomDateEpoch
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            val calEnd = Calendar.getInstance().apply {
                timeInMillis = calStart.timeInMillis
                add(Calendar.DAY_OF_YEAR, 6)
            }
            "${shortDayFormat.format(calStart.time)}–${shortDayFormat.format(calEnd.time)}"
        } else null
        buildList {
            add("ALL" to strings.allDates)
            add("TODAY" to (if (isEn) "Today" else "Bugün"))
            add("YESTERDAY" to (if (isEn) "Yesterday" else "Dün"))
            add("THIS_WEEK" to (if (isEn) "This Week" else "Bu Hafta"))
            add("LAST_WEEK" to (if (isEn) "Last Week" else "Geçen Hafta"))
            add("LAST_7_DAYS" to (if (isEn) "Last 7 Days" else "Son 7 Gün"))
            add(
                "CUSTOM_DAY" to if (expenseDateFilterKey == "CUSTOM_DAY") {
                    "${if (isEn) "Day" else "Gün"}: ${fullDayFormat.format(Date(expenseCustomDateEpoch))}"
                } else {
                    if (isEn) "Pick a Day…" else "Gün Seç…"
                }
            )
            add(
                "CUSTOM_WEEK" to if (customWeekRangeLabel != null) {
                    "${if (isEn) "Week" else "Hafta"}: $customWeekRangeLabel"
                } else {
                    if (isEn) "Pick a Week…" else "Hafta Seç…"
                }
            )
            for (offset in 0..11) {
                val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
                add("MONTH_$offset" to monthFormat.format(cal.time))
            }
        }
    }
    val monthOptions = remember(lang, strings.allDates) {
        listOf(-1 to strings.allDates) + (0..11).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
            offset to monthFormat.format(cal.time)
        }
    }

    if (showExpenseCustomDayPicker || showExpenseCustomWeekPicker) {
        val isWeekPick = showExpenseCustomWeekPicker
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = expenseCustomDateEpoch)
        DatePickerDialog(
            onDismissRequest = {
                showExpenseCustomDayPicker = false
                showExpenseCustomWeekPicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { chosen ->
                            expenseCustomDateEpoch = chosen
                            expenseDateFilterKey = if (isWeekPick) "CUSTOM_WEEK" else "CUSTOM_DAY"
                        }
                        showExpenseCustomDayPicker = false
                        showExpenseCustomWeekPicker = false
                    }
                ) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExpenseCustomDayPicker = false
                        showExpenseCustomWeekPicker = false
                    }
                ) { Text(strings.cancel) }
            }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        text = if (isWeekPick) {
                            if (isEn) "Select any day in the week" else "Haftadan bir gün seçin"
                        } else {
                            if (isEn) "Select day" else "Gün seçin"
                        },
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                }
            )
        }
    }

    val activeExpenses = transactions.filter { !it.deleted && !it.archived && it.kind == "EXPENSE" }
    val activeDebts = debts.filter { !it.deleted && !it.archived }
    val activeCards = accounts.filter { !it.deleted && !it.archived && it.accountType == "KREDI_KARTI" }

    LaunchedEffect(activeExpenses) {
        if (!expenseSortInitialized && activeExpenses.isNotEmpty()) {
            expenseSortInitialized = true
            if (activeExpenses.any { it.sortOrder > 0L }) {
                expenseSortMode = ListSortMode.MANUAL_ORDER
            }
        }
    }
    LaunchedEffect(activeDebts) {
        if (!debtSortInitialized && activeDebts.isNotEmpty()) {
            debtSortInitialized = true
            if (activeDebts.any { it.sortOrder > 0L }) {
                debtSortMode = ListSortMode.MANUAL_ORDER
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.setTopMultiSelectState(null) }
    }
    LaunchedEffect(selectedSection) {
        if (selectedSection == 0 && !multiSelectExpenseMode) {
            viewModel.setTopMultiSelectState(null)
        } else if (selectedSection == 1 && !multiSelectDebtMode) {
            viewModel.setTopMultiSelectState(null)
        } else if (selectedSection == 2 && !multiSelectExpenseMode) {
            viewModel.setTopMultiSelectState(null)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.SegmentedSectionBar(
            options = if (isEn) listOf("Expenses", "Debt & Loans", "VAT Area") else listOf("Giderler", "Borç & Kredi", "KDV Alanı"),
            selectedIndex = selectedSection,
            onSelect = { selectedSection = it }
        )

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = { smoothSectionTransition(forward = targetState >= initialState) },
            label = "expense_debt_section",
            modifier = Modifier.weight(1f)
        ) { sectionIdx ->
        when (sectionIdx) {
            0 -> {
                val availableExpenseCategories = remember(activeExpenses) {
                    activeExpenses.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                }
                val baseFiltered = remember(activeExpenses, expenseSubFilter, expenseDateFilterKey, expenseCustomDateEpoch, expenseCategoryFilter) {
                    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
                        timeInMillis = millis
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
                        timeInMillis = millis
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    fun weekBounds(anchorMillis: Long, weekOffset: Int = 0): Pair<Long, Long> {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = anchorMillis
                            firstDayOfWeek = Calendar.MONDAY
                            if (weekOffset != 0) add(Calendar.WEEK_OF_YEAR, weekOffset)
                            val dow = get(Calendar.DAY_OF_WEEK)
                            val daysFromMonday = (dow + 5) % 7
                            add(Calendar.DAY_OF_YEAR, -daysFromMonday)
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val start = cal.timeInMillis
                        cal.add(Calendar.DAY_OF_YEAR, 6)
                        cal.set(Calendar.HOUR_OF_DAY, 23)
                        cal.set(Calendar.MINUTE, 59)
                        cal.set(Calendar.SECOND, 59)
                        cal.set(Calendar.MILLISECOND, 999)
                        return start to cal.timeInMillis
                    }
                    val now = System.currentTimeMillis()
                    val dateBounds: Pair<Long, Long>? = when (expenseDateFilterKey) {
                        "TODAY" -> startOfDay(now) to endOfDay(now)
                        "YESTERDAY" -> {
                            val y = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.timeInMillis
                            startOfDay(y) to endOfDay(y)
                        }
                        "THIS_WEEK" -> weekBounds(now, 0)
                        "LAST_WEEK" -> weekBounds(now, -1)
                        "LAST_7_DAYS" -> {
                            val s = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
                            startOfDay(s) to endOfDay(now)
                        }
                        "CUSTOM_DAY" -> startOfDay(expenseCustomDateEpoch) to endOfDay(expenseCustomDateEpoch)
                        "CUSTOM_WEEK" -> weekBounds(expenseCustomDateEpoch, 0)
                        else -> null
                    }
                    val monthOffset = expenseDateFilterKey.removePrefix("MONTH_").takeIf { expenseDateFilterKey.startsWith("MONTH_") }?.toIntOrNull()
                    val targetMonth = monthOffset?.let { Calendar.getInstance().apply { add(Calendar.MONTH, -it) } }
                    val targetY = targetMonth?.get(Calendar.YEAR)
                    val targetM = targetMonth?.get(Calendar.MONTH)
                    val c = Calendar.getInstance()
                    activeExpenses.filter { tx ->
                        val kindOk = when (expenseSubFilter) {
                            1 -> tx.regular
                            2 -> !tx.regular
                            3 -> tx.autoPay && !tx.contractEnded
                            else -> true
                        }
                        val catOk = expenseCategoryFilter == null || tx.category == expenseCategoryFilter
                        val epoch = tx.effectiveBillingDateEpoch()
                        val dateOk = when {
                            dateBounds != null -> epoch in dateBounds.first..dateBounds.second
                            targetMonth != null -> {
                                c.timeInMillis = epoch
                                c.get(Calendar.YEAR) == targetY && c.get(Calendar.MONTH) == targetM
                            }
                            else -> true
                        }
                        kindOk && catOk && dateOk
                    }
                }
                val filteredEntries = remember(baseFiltered, expenseSortMode, prefs.pinnedTxIds, expenseSubFilter) {
                    val mainListSource = if (expenseSubFilter != 2) {
                        baseFiltered.filterNot { it.autoPay && !it.contractEnded }
                    } else {
                        baseFiltered
                    }
                    val grouped = RecurringGrouping.groupTransactions(mainListSource, "EXPENSE")
                    val sorted = when (expenseSortMode) {
                        ListSortMode.DATE_DESC -> grouped.sortedByDescending { it.latestEpoch }
                        ListSortMode.DATE_ASC -> grouped.sortedBy { it.latestEpoch }
                        ListSortMode.NAME_ASC -> grouped.sortedBy { it.displayTitle.lowercase(Locale("tr", "TR")) }
                        ListSortMode.AMOUNT_DESC -> grouped.sortedByDescending { it.totalAmountTry }
                        ListSortMode.MANUAL_ORDER -> grouped.sortedWith(
                            compareByDescending<TxListEntry> { it.sortOrder }.thenByDescending { it.latestEpoch }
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
                val expenseListState = rememberLazyListState()
                val expenseReorderState = rememberLazyColumnReorderState(expenseListState)
                SideEffect { expenseReorderState.updateKeys(filteredEntries.map { it.key }) }

                LaunchedEffect(selectedSection, multiSelectExpenseMode, selectedExpenseIds, filteredEntries, prefs.pinnedTxIds, prefs.lockedTxIds, activeExpenses) {
                    if (selectedSection == 0 && multiSelectExpenseMode && selectedExpenseIds.isNotEmpty()) {
                        val allPinned = selectedExpenseIds.all { it in prefs.pinnedTxIds }
                        val allLocked = selectedExpenseIds.all { it in prefs.lockedTxIds }
                        val allHidden = activeExpenses.filter { it.id in selectedExpenseIds }.all { it.hidden }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedExpenseIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = allHidden,
                                supportsHide = true,
                                onTogglePin = {
                                    viewModel.setTxPinnedBulk(selectedExpenseIds, !allPinned)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setTxLockedBulk(selectedExpenseIds, !allLocked)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleHide = {
                                    viewModel.setTransactionsHiddenBulk(selectedExpenseIds, !allHidden)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {
                                    val ordered = filteredEntries.toMutableList()
                                    val isEntrySelected: (TxListEntry) -> Boolean = { e ->
                                        when (e) {
                                            is TxListEntry.Single -> e.tx.id in selectedExpenseIds
                                            is TxListEntry.RecurringGroup -> e.items.isNotEmpty() && e.items.all { it.id in selectedExpenseIds }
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
                                        expenseSortMode = ListSortMode.MANUAL_ORDER
                                    }
                                },
                                onMoveDown = {
                                    val ordered = filteredEntries.toMutableList()
                                    val isEntrySelected: (TxListEntry) -> Boolean = { e ->
                                        when (e) {
                                            is TxListEntry.Single -> e.tx.id in selectedExpenseIds
                                            is TxListEntry.RecurringGroup -> e.items.isNotEmpty() && e.items.all { it.id in selectedExpenseIds }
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
                                        expenseSortMode = ListSortMode.MANUAL_ORDER
                                    }
                                },
                                onClose = {
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 0) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                val hasActiveExpenseFilter = expenseSubFilter != 0 || expenseCategoryFilter != null || expenseDateFilterKey != "ALL"
                val showExpenseTotalBar = baseFiltered.isNotEmpty() || hasActiveExpenseFilter
                val visibleFilteredExpenses = remember(baseFiltered) { baseFiltered.filter { !it.hidden } }
                val filteredTotalTry = remember(visibleFilteredExpenses) { visibleFilteredExpenses.sumOf { it.amountTry } }
                val filteredVatTry = remember(visibleFilteredExpenses) { visibleFilteredExpenses.sumOf { it.vatAmount } }
                val hiddenCountInFilter = remember(baseFiltered, visibleFilteredExpenses) {
                    (baseFiltered.size - visibleFilteredExpenses.size).coerceAtLeast(0)
                }
                val activeFilterLabel = remember(expenseSubFilter, expenseCategoryFilter, expenseDateFilterKey, expenseDateOptions, lang) {
                    val parts = mutableListOf<String>()
                    parts += when (expenseSubFilter) {
                        1 -> if (isEn) "Regular" else "Düzenli"
                        2 -> if (isEn) "Irregular" else "Düzensiz"
                        3 -> if (isEn) "Auto-Pay Orders" else "Otomatik Talimatlar"
                        else -> if (isEn) "All Expenses" else "Tüm Giderler"
                    }
                    expenseCategoryFilter?.let { parts += localizedCategoryName(it, lang) }
                    if (expenseDateFilterKey != "ALL") {
                        expenseDateOptions.firstOrNull { it.first == expenseDateFilterKey }?.second?.let { parts += it }
                    }
                    parts.joinToString(" • ")
                }

                val autoPayGroups = remember(activeExpenses) {
                    val autoPayTxs = activeExpenses.filter { it.autoPay && !it.contractEnded }
                    RecurringGrouping.groupTransactions(autoPayTxs, "EXPENSE")
                }
                val totalAutoPayMonthly = remember(autoPayGroups) {
                    autoPayGroups.sumOf { entry ->
                        when (entry) {
                            is TxListEntry.RecurringGroup -> {
                                entry.items.maxByOrNull { it.effectiveBillingDateEpoch() }?.amountTry ?: 0.0
                            }
                            is TxListEntry.Single -> entry.tx.amountTry
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = expenseListState,
                    userScrollEnabled = expenseReorderState.draggingKey == null,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = if (showExpenseTotalBar) 172.dp else 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        val typeOpts = listOf(
                            0 to strings.allLabel,
                            1 to strings.regularLabel,
                            2 to strings.irregularLabel,
                            3 to (if (isEn) "Auto-Pay" else "Otomatik")
                        )
                        val catKeys = listOf<String?>(null) + availableExpenseCategories
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Type" else "Tür",
                                valueText = typeOpts.firstOrNull { it.first == expenseSubFilter }?.second ?: strings.allLabel,
                                options = typeOpts.map { (id, lbl) -> lbl to (expenseSubFilter == id) },
                                onSelectIndex = { i -> typeOpts.getOrNull(i)?.let { expenseSubFilter = it.first } },
                                isFiltered = expenseSubFilter != 0,
                                modifier = Modifier.weight(1f).testTag("expense_type_dropdown")
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Category" else "Kategori",
                                valueText = expenseCategoryFilter?.let { localizedCategoryName(it, lang) } ?: strings.allLabel,
                                options = catKeys.map { k ->
                                    (k?.let { localizedCategoryName(it, lang) } ?: strings.allLabel) to (expenseCategoryFilter == k)
                                },
                                onSelectIndex = { i -> expenseCategoryFilter = catKeys.getOrNull(i) },
                                isFiltered = expenseCategoryFilter != null,
                                modifier = Modifier.weight(1.1f).testTag("expense_category_dropdown")
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Date" else "Tarih",
                                valueText = expenseDateOptions.firstOrNull { it.first == expenseDateFilterKey }?.second ?: strings.allDates,
                                options = expenseDateOptions.map { (key, lbl) -> lbl to (expenseDateFilterKey == key) },
                                onSelectIndex = { i ->
                                    expenseDateOptions.getOrNull(i)?.let { (key, _) ->
                                        when (key) {
                                            "CUSTOM_DAY" -> showExpenseCustomDayPicker = true
                                            "CUSTOM_WEEK" -> showExpenseCustomWeekPicker = true
                                            else -> expenseDateFilterKey = key
                                        }
                                    }
                                },
                                isFiltered = expenseDateFilterKey != "ALL",
                                modifier = Modifier.weight(1.05f).testTag("expense_date_dropdown")
                            )
                            com.example.ui.components.CompactFilterPillDropdown(
                                label = if (isEn) "Sort" else "Sırala",
                                valueText = expenseSortMode.localizedLabel(lang),
                                options = ListSortMode.entries.map { mode -> mode.localizedLabel(lang) to (expenseSortMode == mode) },
                                onSelectIndex = { i -> ListSortMode.entries.getOrNull(i)?.let { expenseSortMode = it } },
                                isFiltered = expenseSortMode != ListSortMode.MANUAL_ORDER,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (activeCards.isNotEmpty()) {
                        item {
                            com.example.ui.components.FintechSurfaceCard(
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (isEn) "Credit Card Statement & Limit Status" else "Kredi Kartı Ekstre & Limit Durumu",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    activeCards.forEach { card ->
                                        Text("${card.bankName} *${card.last4Digits ?: "----"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        CardLimitBar(used = card.currentDebt, totalLimit = card.creditLimit)
                                    }
                                }
                            }
                        }
                    }

                    if (autoPayGroups.isNotEmpty() && expenseSubFilter != 2) {
                        item(key = "auto_pay_orders_section") {
                            com.example.ui.components.FintechSurfaceCard(
                                accentColor = InfoBlue,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { autoPaySectionExpanded = !autoPaySectionExpanded }
                                            .testTag("expense_auto_pay_section_header"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = InfoBlue.copy(alpha = 0.14f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Autorenew,
                                                    contentDescription = null,
                                                    tint = InfoBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (isEn) "Automatic Orders (${autoPayGroups.size})" else "Otomatik Talimatlar (${autoPayGroups.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isEn) {
                                                    "Latest total: ${FinanceFormatters.formatMoney(totalAutoPayMonthly)}"
                                                } else {
                                                    "Son dönem toplamı: ${FinanceFormatters.formatMoney(totalAutoPayMonthly)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfoBlue,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = if (autoPaySectionExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (autoPaySectionExpanded) {
                                                if (isEn) "Collapse" else "Daralt"
                                            } else {
                                                if (isEn) "Expand" else "Genişlet"
                                            },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (autoPaySectionExpanded) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                        autoPayGroups.forEach { apEntry ->
                                            val latestTx = when (apEntry) {
                                                is TxListEntry.RecurringGroup -> apEntry.items.maxByOrNull { it.effectiveBillingDateEpoch() }
                                                is TxListEntry.Single -> apEntry.tx
                                            } ?: return@forEach
                                            val matchedAcc = latestTx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
                                                ?: latestTx.cardLast4?.let { l4 -> accounts.firstOrNull { it.last4Digits == l4 } }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        when (apEntry) {
                                                            is TxListEntry.RecurringGroup -> selectedGroupKey = apEntry.groupKey
                                                            is TxListEntry.Single -> detailTx = apEntry.tx
                                                        }
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                                    .testTag("expense_auto_pay_row_${apEntry.key}"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (UtilityBrandCatalog.isUtilityCategory(latestTx.category) || !latestTx.utilityProvider.isNullOrBlank()) {
                                                    UtilityBrandBadge(
                                                        provider = latestTx.utilityProvider,
                                                        category = latestTx.category,
                                                        size = 28.dp
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Receipt,
                                                        contentDescription = null,
                                                        tint = InfoBlue,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = apEntry.displayTitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(matchedAcc?.let { "${it.bankName}${it.last4Digits?.let { d -> " *$d" } ?: ""}" }
                                                                ?: latestTx.cardLast4?.let { "Kart *$it" }
                                                                ?: localizedCategoryName(latestTx.category, lang))
                                                            latestTx.dueDay?.let { append(" • ${if (isEn) "Day $it" else "Her ayın $it."}") }
                                                            if (latestTx.isPaid) append(" • ${if (isEn) "Paid" else "Ödendi"}")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = FinanceFormatters.formatMoney(latestTx.amountTry),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ExpenseRed
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val showingAutoPaySection = autoPayGroups.isNotEmpty() && expenseSubFilter != 2
                    if (filteredEntries.isEmpty() && !showingAutoPaySection) {
                        item {
                            com.example.ui.components.ModernEmptyState(
                                icon = Icons.Rounded.Receipt,
                                title = if (isEn) "No expense records found" else "Gider kaydı bulunamadı",
                                subtitle = if (isEn) "Use Quick Add to enter manual expenses or scan a receipt/invoice." else "Hızlı Ekle ile manuel gider veya fiş/fatura taraması ekleyebilirsiniz."
                            )
                        }
                    }

                    itemsIndexed(filteredEntries, key = { _, it -> it.key }) { idx, entry ->
                        val isHighlighted = entry.containsTxId(highlightedTxId)
                        val isDragging = expenseReorderState.draggingKey == entry.key
                        val slotDisplacement by animateFloatAsState(
                            targetValue = expenseReorderState.displacementForIndex(idx),
                            label = "expense_reorder_shift"
                        )
                        var menuOpen by remember { mutableStateOf(false) }
                        var pressingIcon by remember { mutableStateOf(false) }
                        LaunchedEffect(isDragging, expenseReorderState.dragDeltaY) {
                            if (isDragging || abs(expenseReorderState.dragDeltaY) > 1f) {
                                menuOpen = false
                            }
                        }
                        if (entry is TxListEntry.RecurringGroup) {
                            val groupIds = remember(entry.items) { entry.items.map { it.id } }
                            val isGroupPinned = groupIds.isNotEmpty() && groupIds.any { it in prefs.pinnedTxIds }
                            val isGroupLocked = groupIds.isNotEmpty() && groupIds.all { it in prefs.lockedTxIds }
                            val isGroupSelected = groupIds.isNotEmpty() && groupIds.all { it in selectedExpenseIds }
                            val groupSelOrder = groupIds.map { selectedExpenseIds.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: -1
                            val isSecondaryGroupDragged = groupIds.isNotEmpty() && groupIds.all { expenseReorderState.isSecondaryDraggedItem(it) || expenseReorderState.isSecondaryDraggedItem(entry.key) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 3f else if (isSecondaryGroupDragged) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (expenseReorderState.draggingKey != null) {
                                            if (isDragging || isSecondaryGroupDragged) expenseReorderState.translationYForItem(entry.key, idx) else slotDisplacement
                                        } else 0f
                                        scaleX = if (isDragging) 1.02f else if (isSecondaryGroupDragged) 0.96f else 1f
                                        scaleY = if (isDragging) 1.02f else if (isSecondaryGroupDragged) 0.96f else 1f
                                        shadowElevation = if (isDragging) 16f else 0f
                                    }
                            ) {
                                RecurringGroupCard(
                                    group = entry,
                                    timeZoneId = prefs.timeZoneId,
                                    isDragging = isDragging,
                                    isHighlighted = isHighlighted,
                                    isPinned = isGroupPinned,
                                    isLocked = isGroupLocked,
                                    isSelected = isGroupSelected,
                                    selectionOrder = groupSelOrder,
                                    menuExpanded = menuOpen,
                                    modifier = Modifier.dragReorderHandle(
                                        itemKey = entry.key,
                                        index = idx,
                                        reorderState = expenseReorderState,
                                        selectedGroupKeys = selectedExpenseIds,
                                        onPressStateChange = { pressingIcon = it },
                                        onDismissMenu = { menuOpen = false },
                                        onLongPressMenu = { menuOpen = true },
                                        onCommitMove = { from, to ->
                                            if (filteredEntries.size > 1 && from != to) {
                                                val reordered = reorderWithSelectionBlock(
                                                    items = filteredEntries,
                                                    keyOf = { it.key },
                                                    selectionOrder = selectedExpenseIds,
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
                                                expenseSortMode = ListSortMode.MANUAL_ORDER
                                            }
                                        }
                                    ),
                                    onClick = {
                                        if (multiSelectExpenseMode) {
                                            selectedExpenseIds = if (isGroupSelected) {
                                                selectedExpenseIds.filterNot { it in groupIds }
                                            } else {
                                                selectedExpenseIds + groupIds.filterNot { it in selectedExpenseIds }
                                            }
                                            if (selectedExpenseIds.isEmpty()) multiSelectExpenseMode = false
                                        } else {
                                            if (isHighlighted) onClearHighlight()
                                            selectedGroupKey = entry.groupKey
                                        }
                                    },
                                    onIconClick = {
                                        if (multiSelectExpenseMode) {
                                            selectedExpenseIds = if (isGroupSelected) {
                                                selectedExpenseIds.filterNot { it in groupIds }
                                            } else {
                                                selectedExpenseIds + groupIds.filterNot { it in selectedExpenseIds }
                                            }
                                            if (selectedExpenseIds.isEmpty()) multiSelectExpenseMode = false
                                        } else {
                                            if (isHighlighted) onClearHighlight()
                                            selectedGroupKey = entry.groupKey
                                        }
                                    },
                                    onIconLongClick = {
                                        multiSelectExpenseMode = true
                                        selectedExpenseIds = selectedExpenseIds + groupIds.filterNot { it in selectedExpenseIds }
                                    },
                                    onTogglePin = { viewModel.setTxPinnedBulk(groupIds, !isGroupPinned) },
                                    onOpenMenu = { menuOpen = true },
                                    onDismissMenu = { menuOpen = false },
                                    menuContent = {
                                        DropdownMenuItem(
                                            text = { Text(if (isGroupPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                            onClick = { menuOpen = false; viewModel.setTxPinnedBulk(groupIds, !isGroupPinned) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isGroupLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                            leadingIcon = { Icon(if (isGroupLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                            onClick = { menuOpen = false; viewModel.setTxLockedBulk(groupIds, !isGroupLocked) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (entry.allHidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                            leadingIcon = { Icon(if (entry.allHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                            onClick = { menuOpen = false; viewModel.setTransactionsHiddenBulk(groupIds, !entry.allHidden) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                multiSelectExpenseMode = true
                                                selectedExpenseIds = selectedExpenseIds + groupIds.filterNot { it in selectedExpenseIds }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "View Bills & Charts" else "Faturaları ve Grafikleri Gör") },
                                            leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null) },
                                            onClick = { menuOpen = false; selectedGroupKey = entry.groupKey }
                                        )
                                        if (idx > 0) {
                                            DropdownMenuItem(
                                                text = { Text(strings.moveUp) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                onClick = {
                                                    menuOpen = false
                                                    val m = filteredEntries.toMutableList()
                                                    m.add(idx - 1, m.removeAt(idx))
                                                    viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(m))
                                                    expenseSortMode = ListSortMode.MANUAL_ORDER
                                                }
                                            )
                                        }
                                        if (idx < filteredEntries.lastIndex) {
                                            DropdownMenuItem(
                                                text = { Text(strings.moveDown) },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                onClick = {
                                                    menuOpen = false
                                                    val m = filteredEntries.toMutableList()
                                                    m.add(idx + 1, m.removeAt(idx))
                                                    viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(m))
                                                    expenseSortMode = ListSortMode.MANUAL_ORDER
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(strings.archive) },
                                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                            onClick = { menuOpen = false; groupIds.forEach { viewModel.archiveTransaction(it) } }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                            onClick = { menuOpen = false; groupIds.forEach { viewModel.trashTransaction(it) } }
                                        )
                                    }
                                )
                            }
                        } else {
                        val tx = (entry as TxListEntry.Single).tx
                        val isUtility = UtilityBrandCatalog.isUtilityCategory(tx.category) ||
                            !tx.utilityProvider.isNullOrBlank() ||
                            UtilityBrandCatalog.detectUtility(tx.title, tx.category) != null
                        val hasFamily = !tx.familyMember.isNullOrBlank()
                        val isSecondaryDragged = expenseReorderState.isSecondaryDraggedItem(tx.id)
                        val isCompact = !tx.regular
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 3f else if (isSecondaryDragged) 2f else 0f)
                                .graphicsLayer {
                                    translationY = if (expenseReorderState.draggingKey != null) {
                                        if (isDragging || isSecondaryDragged) expenseReorderState.translationYForItem(tx.id, idx) else slotDisplacement
                                    } else 0f
                                    scaleX = if (isDragging) 1.02f else if (isSecondaryDragged) 0.96f else 1f
                                    scaleY = if (isDragging) 1.02f else if (isSecondaryDragged) 0.96f else 1f
                                    alpha = if (isSecondaryDragged) 0.92f else 1f
                                    shadowElevation = if (isDragging) 16f else if (isSecondaryDragged) 8f else 0f
                                }
                        ) {
                            val txAccent = when {
                                hasFamily -> InfoBlue
                                tx.regular -> MaterialTheme.colorScheme.primary
                                else -> ExpenseRed
                            }
                            val isPinned = tx.id in prefs.pinnedTxIds
                            val isLocked = tx.id in prefs.lockedTxIds
                            val isSelected = tx.id in selectedExpenseIds
                            com.example.ui.components.FintechSurfaceCard(
                                accentColor = txAccent,
                                borderColor = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isDragging -> MaterialTheme.colorScheme.primary
                                    isHighlighted -> MaterialTheme.colorScheme.secondary
                                    hasFamily -> InfoBlue.copy(alpha = 0.52f)
                                    else -> txAccent.copy(alpha = 0.32f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isHighlighted || isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                                        else Modifier
                                    )
                                    .dragReorderHandle(
                                        itemKey = tx.id,
                                        index = idx,
                                        reorderState = expenseReorderState,
                                        selectedGroupKeys = selectedExpenseIds,
                                        onPressStateChange = { pressingIcon = it },
                                        onDismissMenu = { menuOpen = false },
                                        onLongPressMenu = { menuOpen = true },
                                        onCommitMove = { from, to ->
                                            if (filteredEntries.size > 1 && from != to) {
                                                val reordered = reorderWithSelectionBlock(
                                                    items = filteredEntries,
                                                    keyOf = { it.key },
                                                    selectionOrder = selectedExpenseIds,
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
                                                expenseSortMode = ListSortMode.MANUAL_ORDER
                                            }
                                        }
                                    )
                                    .clickable(
                                        onClick = {
                                            if (multiSelectExpenseMode) {
                                                selectedExpenseIds = if (isSelected) selectedExpenseIds - tx.id else selectedExpenseIds + tx.id
                                                if (selectedExpenseIds.isEmpty()) multiSelectExpenseMode = false
                                            } else {
                                                if (isHighlighted) onClearHighlight()
                                                detailTx = tx
                                            }
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = if (isCompact) Modifier.padding(horizontal = 10.dp, vertical = 6.dp) else Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                                        ) {
                                            val expenseSelOrder = selectedExpenseIds.indexOf(tx.id)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (multiSelectExpenseMode) {
                                                                selectedExpenseIds = if (isSelected) selectedExpenseIds - tx.id else selectedExpenseIds + tx.id
                                                                if (selectedExpenseIds.isEmpty()) multiSelectExpenseMode = false
                                                            } else {
                                                                if (isHighlighted) onClearHighlight()
                                                                detailTx = tx
                                                            }
                                                        },
                                                        onLongClick = {
                                                            multiSelectExpenseMode = true
                                                            if (tx.id !in selectedExpenseIds) {
                                                                selectedExpenseIds = selectedExpenseIds + tx.id
                                                            }
                                                        }
                                                    )
                                            ) {
                                                if (isUtility && !tx.utilityProvider.isNullOrBlank()) {
                                                    UtilityBrandBadge(
                                                        provider = tx.utilityProvider,
                                                        category = tx.category,
                                                        size = if (isCompact) 30.dp else 38.dp
                                                    )
                                                } else {
                                                    CategoryIconBadge(
                                                        category = tx.category,
                                                        size = if (isCompact) 30.dp else 38.dp
                                                    )
                                                }
                                                if (expenseSelOrder >= 0) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 4.dp, y = (-4).dp)
                                                            .size(18.dp)
                                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                    ) {
                                                        Text(
                                                            text = "${expenseSelOrder + 1}",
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
                                                            modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                                                        )
                                                    }
                                                    if (isLocked) {
                                                        Icon(
                                                            Icons.Rounded.Lock,
                                                            contentDescription = if (isEn) "Locked" else "Kilitli",
                                                            tint = WarningAmber,
                                                            modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        tx.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = if (isCompact) 1 else 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                }
                                                val rowLineItems = remember(tx.lineItemsJson) { tx.parsedLineItems() }
                                                val rowLineMembers = remember(rowLineItems) {
                                                    rowLineItems.flatMap { it.assignments }
                                                        .filter { it.memberName.isNotBlank() && it.amount > 0.0 }
                                                        .map { it.memberName.trim() }
                                                        .distinctBy { it.lowercase() }
                                                }
                                                Text(
                                                    text = buildString {
                                                        append(if (tx.regular) strings.regularLabel else strings.irregularLabel)
                                                        append(" • ${localizedCategoryName(tx.category, lang)}")
                                                        tx.utilityProvider?.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
                                                        tx.familyMember?.let { append(" • $it") }
                                                        if (tx.familyMember.isNullOrBlank() && rowLineMembers.isNotEmpty()) {
                                                            append(" • ${rowLineMembers.joinToString(", ")}")
                                                        }
                                                        if (rowLineItems.isNotEmpty()) {
                                                            append(" • ${rowLineItems.size} ${if (isEn) "items" else "ürün"}")
                                                        }
                                                        tx.recipient?.let { append(if (isEn) " (To: $it)" else " (Kime: $it)") }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = if (isCompact) 1 else 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (tx.hidden) {
                                                Icon(Icons.Rounded.VisibilityOff, contentDescription = strings.hiddenLabel, Modifier.size(18.dp))
                                            } else {
                                                Text(
                                                    text = FinanceFormatters.formatMoney(tx.amountTry),
                                                    style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                                    color = ExpenseRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = (if (isUtility) {
                                                "${if (isEn) "Issue" else "Kesilme"}: ${FinanceFormatters.formatDate(tx.effectiveBillingDateEpoch())}"
                                            } else {
                                                "${if (isEn) "Paid" else "Ödeme"}: ${FinanceFormatters.formatDate(tx.paymentDateEpoch)}"
                                            }) +
                                                (tx.invoiceTime?.let { " $it" } ?: "") +
                                                (tx.invoiceNo?.let { " • ${if (isEn) "Inv" else "Fatura"}: $it" } ?: "") +
                                                (tx.cardLast4?.let { " • ${if (isEn) "Card" else "Kart"} *$it" } ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            tx.consumptionAmount?.takeIf { it > 0.0 }?.let { cons ->
                                                StatusPill(
                                                    text = "${"%.1f".format(cons)} ${tx.consumptionUnit ?: ""}".trim(),
                                                    tint = InfoBlue
                                                )
                                            }
                                            if (!isCompact || tx.vatRate > 0.0) {
                                                StatusPill(
                                                    text = "${if (isEn) "VAT" else "KDV"} %${FinanceFormatters.formatVatRate(tx.vatRate)}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.togglePinTx(tx.id) },
                                                modifier = Modifier.testTag("expense_pin_${tx.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PushPin,
                                                    contentDescription = if (isPinned) (if (isEn) "Unpin row" else "Sabitlemeyi kaldır") else (if (isEn) "Pin row" else "Satırı sabitle"),
                                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { menuOpen = true },
                                                    modifier = Modifier.testTag("expense_menu_${tx.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.MoreVert,
                                                        contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri",
                                                        modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                                                    )
                                                }
                                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (tx.id in prefs.pinnedTxIds) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.togglePinTx(tx.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (tx.id in prefs.lockedTxIds) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                                        leadingIcon = { Icon(if (tx.id in prefs.lockedTxIds) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.toggleLockTx(tx.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (tx.hidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                                        leadingIcon = { Icon(if (tx.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.toggleHideTransaction(tx) { pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) } } }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                                        onClick = { menuOpen = false; multiSelectExpenseMode = true; if (tx.id !in selectedExpenseIds) selectedExpenseIds = selectedExpenseIds + tx.id }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.editButton) },
                                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                        onClick = { menuOpen = false; editingTx = tx }
                                                    )
                                                    if (idx > 0) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveUp) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                            onClick = {
                                                                menuOpen = false
                                                                val m = filteredEntries.toMutableList()
                                                                m.add(idx - 1, m.removeAt(idx))
                                                                viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(m))
                                                                expenseSortMode = ListSortMode.MANUAL_ORDER
                                                            }
                                                        )
                                                    }
                                                    if (idx < filteredEntries.lastIndex) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveDown) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                            onClick = {
                                                                menuOpen = false
                                                                val m = filteredEntries.toMutableList()
                                                                m.add(idx + 1, m.removeAt(idx))
                                                                viewModel.reorderTransactions(RecurringGrouping.flattenForReorder(m))
                                                                expenseSortMode = ListSortMode.MANUAL_ORDER
                                                            }
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text(strings.archive) },
                                                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.archiveTransaction(tx.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                                        onClick = { menuOpen = false; viewModel.trashTransaction(tx.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (!tx.notes.isNullOrBlank()) {
                                        Text(
                                            text = tx.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!tx.contractNo.isNullOrBlank() || !tx.installationNo.isNullOrBlank() || tx.autoPay) {
                                        Text(
                                            text = listOfNotNull(
                                                if (tx.autoPay) (if (isEn) "Auto-Pay" else "Otomatik Talimat") else null,
                                                tx.contractNo?.let { "${if (isEn) "Contract" else "Sözleşme"}: $it" },
                                                tx.installationNo?.let { "${if (isEn) "Meter/Inst" else "Tesisat"}: $it" }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (tx.variableBill) {
                                        OutlinedButton(onClick = { variableBillTx = tx }) {
                                            Text(if (isEn) "Enter / Update This Month's Bill" else "Bu Ayki Fatura Tutarını Gir / Güncelle")
                                        }
                                    }
                                }
                            }
                            if (isDragging && expenseReorderState.draggedGroupKeys.size > 1) {
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = (-8).dp)
                                        .zIndex(4f)
                                ) {
                                    Text(
                                        text = "+${expenseReorderState.draggedGroupKeys.size - 1}",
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
                    visible = showExpenseTotalBar,
                    filterLabel = activeFilterLabel,
                    subtitle = buildString {
                        append(
                            if (isEn) "${visibleFilteredExpenses.size} items"
                            else "${visibleFilteredExpenses.size} kayıt"
                        )
                        if (hiddenCountInFilter > 0) {
                            append(
                                if (isEn) " ($hiddenCountInFilter hidden)"
                                else " ($hiddenCountInFilter gizli)"
                            )
                        }
                        if (filteredVatTry > 0.0) {
                            append(" • ${if (isEn) "VAT" else "KDV"}: ${FinanceFormatters.formatMoney(filteredVatTry)}")
                        }
                    },
                    totalLabel = if (isEn) "Total" else "Toplam",
                    totalAmountText = FinanceFormatters.formatMoney(filteredTotalTry),
                    accentColor = ExpenseRed,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    barTestTag = "irregular_filter_total_bar",
                    amountTestTag = "irregular_filter_total_amount"
                )
                }
            }

            1 -> {
                val baseDebts = remember(activeDebts, debtSubFilter, debtMonthFilter) {
                    val target = if (debtMonthFilter >= 0) Calendar.getInstance().apply { add(Calendar.MONTH, -debtMonthFilter) } else null
                    val targetY = target?.get(Calendar.YEAR)
                    val targetM = target?.get(Calendar.MONTH)
                    val c = Calendar.getInstance()
                    activeDebts.filter { debt ->
                        val kindOk = when (debtSubFilter) {
                            0 -> true
                            1 -> debt.direction == DebtDirection.LOAN.name || (debt.direction == DebtDirection.BORROWED.name && debt.regular)
                            2 -> debt.direction == DebtDirection.BORROWED.name && !debt.regular
                            else -> debt.direction == DebtDirection.LENT.name
                        }
                        val monthOk = if (target == null) true else {
                            c.timeInMillis = debt.borrowDateEpoch
                            c.get(Calendar.YEAR) == targetY && c.get(Calendar.MONTH) == targetM
                        }
                        kindOk && monthOk
                    }
                }
                val filteredDebts = remember(baseDebts, debtSortMode, prefs.pinnedDebtIds, liveQuotes) {
                    val sorted = when (debtSortMode) {
                        ListSortMode.DATE_DESC -> baseDebts.sortedByDescending { it.borrowDateEpoch }
                        ListSortMode.DATE_ASC -> baseDebts.sortedBy { it.borrowDateEpoch }
                        ListSortMode.NAME_ASC -> baseDebts.sortedBy { it.personOrBank.lowercase(Locale("tr", "TR")) }
                        ListSortMode.AMOUNT_DESC -> baseDebts.sortedByDescending { it.remainingAmount * viewModel.tryRateFor(it.currency) }
                        ListSortMode.MANUAL_ORDER -> baseDebts.sortedWith(
                            compareByDescending<DebtRecord> { it.sortOrder }.thenByDescending { it.borrowDateEpoch }
                        )
                    }
                    val pinnedDebtOrder = prefs.pinnedDebtIds.toList()
                    sorted.sortedWith(
                        compareBy { debt ->
                            val pos = pinnedDebtOrder.indexOf(debt.id)
                            if (pos >= 0) pos else Int.MAX_VALUE
                        }
                    )
                }
                val debtListState = rememberLazyListState()
                val debtReorderState = rememberLazyColumnReorderState(debtListState)
                SideEffect { debtReorderState.updateKeys(filteredDebts.map { it.id }) }

                LaunchedEffect(selectedSection, multiSelectDebtMode, selectedDebtIds, filteredDebts, prefs.pinnedDebtIds, prefs.lockedDebtIds, activeDebts) {
                    if (selectedSection == 1 && multiSelectDebtMode && selectedDebtIds.isNotEmpty()) {
                        val allPinned = selectedDebtIds.all { it in prefs.pinnedDebtIds }
                        val allLocked = selectedDebtIds.all { it in prefs.lockedDebtIds }
                        val allHidden = activeDebts.filter { it.id in selectedDebtIds }.all { it.hidden }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedDebtIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = allHidden,
                                supportsHide = true,
                                onTogglePin = {
                                    viewModel.setDebtPinnedBulk(selectedDebtIds, !allPinned)
                                    multiSelectDebtMode = false
                                    selectedDebtIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setDebtLockedBulk(selectedDebtIds, !allLocked)
                                    multiSelectDebtMode = false
                                    selectedDebtIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleHide = {
                                    viewModel.setDebtsHiddenBulk(selectedDebtIds, !allHidden)
                                    multiSelectDebtMode = false
                                    selectedDebtIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {
                                    val ordered = filteredDebts.toMutableList()
                                    var moved = false
                                    for (i in 1 until ordered.size) {
                                        if (ordered[i].id in selectedDebtIds && ordered[i - 1].id !in selectedDebtIds) {
                                            val tmp = ordered[i - 1]
                                            ordered[i - 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val ids = ordered.map { it.id }
                                        viewModel.reorderDebts(ids)
                                        val newPinnedInOrder = ids.filter { it in prefs.pinnedDebtIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedDebtIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedDebtIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setDebtPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                        debtSortMode = ListSortMode.MANUAL_ORDER
                                    }
                                },
                                onMoveDown = {
                                    val ordered = filteredDebts.toMutableList()
                                    var moved = false
                                    for (i in ordered.lastIndex - 1 downTo 0) {
                                        if (ordered[i].id in selectedDebtIds && ordered[i + 1].id !in selectedDebtIds) {
                                            val tmp = ordered[i + 1]
                                            ordered[i + 1] = ordered[i]
                                            ordered[i] = tmp
                                            moved = true
                                        }
                                    }
                                    if (moved) {
                                        val ids = ordered.map { it.id }
                                        viewModel.reorderDebts(ids)
                                        val newPinnedInOrder = ids.filter { it in prefs.pinnedDebtIds }
                                        if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedDebtIds.filter { it in newPinnedInOrder }) {
                                            val restPinned = prefs.pinnedDebtIds.filterNot { it in newPinnedInOrder }
                                            viewModel.setDebtPinnedBulk(newPinnedInOrder + restPinned, true)
                                        }
                                        debtSortMode = ListSortMode.MANUAL_ORDER
                                    }
                                },
                                onClose = {
                                    multiSelectDebtMode = false
                                    selectedDebtIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 1) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                val visibleFilteredDebts = remember(filteredDebts) { filteredDebts.filter { !it.hidden } }
                val hiddenDebtCount = (filteredDebts.size - visibleFilteredDebts.size).coerceAtLeast(0)
                val debtTotals = remember(visibleFilteredDebts, liveQuotes) {
                    com.example.data.LocalFinanceAnalyzer.computeDebtFilterTotals(
                        debts = visibleFilteredDebts,
                        tryRateFor = viewModel::tryRateFor
                    )
                }
                val showDebtTotalBar = filteredDebts.isNotEmpty() || debtSubFilter != 0 || debtMonthFilter >= 0
                val debtFilterLabel = remember(debtSubFilter, debtMonthFilter, monthOptions, lang) {
                    val base = when (debtSubFilter) {
                        0 -> if (isEn) "All" else "Tümü"
                        1 -> if (isEn) "Regular / Loan" else "Düzenli / Kredi"
                        2 -> if (isEn) "Irregular Debt" else "Düzensiz Borç"
                        else -> if (isEn) "Receivables" else "Alacaklar"
                    }
                    if (debtMonthFilter >= 0) {
                        val mLabel = monthOptions.firstOrNull { it.first == debtMonthFilter }?.second
                        if (!mLabel.isNullOrBlank()) "$base • $mLabel" else base
                    } else base
                }

                Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = debtListState,
                    userScrollEnabled = debtReorderState.draggingKey == null,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = if (showDebtTotalBar) 172.dp else 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    item {
                        val debtTypeOpts = listOf(
                            0 to strings.allLabel,
                            1 to (if (isEn) "Regular / Loan" else "Düzenli / Kredi"),
                            2 to (if (isEn) "Irregular Debt" else "Düzensiz Borç"),
                            3 to (if (isEn) "Receivable" else "Alacak")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.ui.components.CompactFilterPillDropdown(
                                    label = if (isEn) "Type" else "Tür",
                                    valueText = debtTypeOpts.firstOrNull { it.first == debtSubFilter }?.second ?: debtTypeOpts.first().second,
                                    options = debtTypeOpts.map { (id, lbl) -> lbl to (debtSubFilter == id) },
                                    onSelectIndex = { i -> debtTypeOpts.getOrNull(i)?.let { debtSubFilter = it.first } },
                                    isFiltered = debtSubFilter != 0,
                                    modifier = Modifier.weight(1f).testTag("debt_type_dropdown")
                                )
                                com.example.ui.components.CompactFilterPillDropdown(
                                    label = if (isEn) "Date" else "Tarih",
                                    valueText = monthOptions.firstOrNull { it.first == debtMonthFilter }?.second ?: strings.allDates,
                                    options = monthOptions.map { (idx, lbl) -> lbl to (debtMonthFilter == idx) },
                                    onSelectIndex = { i -> monthOptions.getOrNull(i)?.let { debtMonthFilter = it.first } },
                                    isFiltered = debtMonthFilter >= 0,
                                    modifier = Modifier.weight(0.95f)
                                )
                                com.example.ui.components.CompactFilterPillDropdown(
                                    label = if (isEn) "Sort" else "Sırala",
                                    valueText = debtSortMode.localizedLabel(lang),
                                    options = ListSortMode.entries.map { mode -> mode.localizedLabel(lang) to (debtSortMode == mode) },
                                    onSelectIndex = { i -> ListSortMode.entries.getOrNull(i)?.let { debtSortMode = it } },
                                    isFiltered = debtSortMode != ListSortMode.MANUAL_ORDER,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenQuickAdd(QuickAddMode.BORROWED) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isEn) "+ Borrowed" else "+ Borç Aldım", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenQuickAdd(QuickAddMode.LOAN) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isEn) "+ Bank Loan" else "+ Banka Kredisi", maxLines = 1)
                                }
                            }
                        }
                    }

                    if (filteredDebts.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isEn) "No records in this category." else "Bu kategoride kayıt bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(filteredDebts, key = { _, it -> it.id }) { idx, debt ->
                        val liveRate = viewModel.tryRateFor(debt.currency)
                        val liveTry = debt.remainingAmount * liveRate
                        val borrowTry = debt.remainingAmount * debt.rateAtBorrowDate
                        val quote = viewModel.quoteFor(debt.currency)
                        val isDragging = debtReorderState.draggingKey == debt.id
                        val slotDisplacement by animateFloatAsState(
                            targetValue = debtReorderState.displacementForIndex(idx),
                            label = "debt_reorder_shift"
                        )
                        var menuOpen by remember { mutableStateOf(false) }
                        var pressingIcon by remember { mutableStateOf(false) }
                        LaunchedEffect(isDragging, debtReorderState.dragDeltaY) {
                            if (isDragging || abs(debtReorderState.dragDeltaY) > 1f) {
                                menuOpen = false
                            }
                        }

                        val hasFamily = !debt.familyMember.isNullOrBlank()
                        val dueStatus = remember(debt.dueDateEpoch) { debt.resolveDueStatus() }
                        val daysLeft = remember(debt.dueDateEpoch) { debt.daysUntilDue() }

                        val isCompletedLoan = debt.isCompletedLoan()
                        val isSecondaryDebtDragged = debtReorderState.isSecondaryDraggedItem(debt.id)
                        val isCompactDebt = !debt.regular && debt.direction != DebtDirection.LOAN.name
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 3f else if (isSecondaryDebtDragged) 2f else 0f)
                                .graphicsLayer {
                                    translationY = if (debtReorderState.draggingKey != null) {
                                        if (isDragging || isSecondaryDebtDragged) debtReorderState.translationYForItem(debt.id, idx) else slotDisplacement
                                    } else 0f
                                    scaleX = if (isDragging) 1.02f else if (isSecondaryDebtDragged) 0.96f else 1f
                                    scaleY = if (isDragging) 1.02f else if (isSecondaryDebtDragged) 0.96f else 1f
                                    alpha = when {
                                        isSecondaryDebtDragged -> 0.92f
                                        isCompletedLoan -> 0.58f
                                        else -> 1f
                                    }
                                    shadowElevation = if (isDragging) 16f else if (isSecondaryDebtDragged) 8f else 0f
                                }
                        ) {
                            val debtAccent = when {
                                isCompletedLoan -> MaterialTheme.colorScheme.outline
                                hasFamily -> InfoBlue
                                debt.direction == DebtDirection.LENT.name -> InfoBlue
                                debt.direction == DebtDirection.LOAN.name -> MaterialTheme.colorScheme.primary
                                else -> WarningAmber
                            }
                            val isDebtSelected = debt.id in selectedDebtIds
                            com.example.ui.components.FintechSurfaceCard(
                                accentColor = debtAccent,
                                borderColor = when {
                                    isDebtSelected -> MaterialTheme.colorScheme.primary
                                    isDragging -> MaterialTheme.colorScheme.primary
                                    hasFamily -> InfoBlue.copy(alpha = 0.55f)
                                    else -> debtAccent.copy(alpha = 0.34f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isDebtSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                                        else Modifier
                                    )
                                    .dragReorderHandle(
                                        itemKey = debt.id,
                                        index = idx,
                                        reorderState = debtReorderState,
                                        selectedGroupKeys = selectedDebtIds,
                                        onPressStateChange = { pressingIcon = it },
                                        onDismissMenu = { menuOpen = false },
                                        onLongPressMenu = { menuOpen = true },
                                        onCommitMove = { from, to ->
                                            if (filteredDebts.size > 1 && from != to) {
                                                val reordered = reorderWithSelectionBlock(
                                                    items = filteredDebts,
                                                    keyOf = { it.id },
                                                    selectionOrder = selectedDebtIds,
                                                    fromIndex = from,
                                                    toIndex = to
                                                )
                                                val ids = reordered.map { it.id }
                                                viewModel.reorderDebts(ids)
                                                val newPinnedInOrder = ids.filter { it in prefs.pinnedDebtIds }
                                                if (newPinnedInOrder.size > 1 && newPinnedInOrder != prefs.pinnedDebtIds.filter { it in newPinnedInOrder }) {
                                                    val restPinned = prefs.pinnedDebtIds.filterNot { it in newPinnedInOrder }
                                                    viewModel.setDebtPinnedBulk(newPinnedInOrder + restPinned, true)
                                                }
                                                debtSortMode = ListSortMode.MANUAL_ORDER
                                            }
                                        }
                                    )
                                    .clickable(
                                        onClick = {
                                            if (multiSelectDebtMode) {
                                                selectedDebtIds = if (isDebtSelected) selectedDebtIds - debt.id else selectedDebtIds + debt.id
                                                if (selectedDebtIds.isEmpty()) multiSelectDebtMode = false
                                            } else {
                                                detailDebt = debt
                                            }
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = if (isCompactDebt) Modifier.padding(horizontal = 10.dp, vertical = 6.dp) else Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactDebt) 2.dp else 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(if (isCompactDebt) 8.dp else 10.dp)
                                        ) {
                                            val isDebtPinned = debt.id in prefs.pinnedDebtIds
                                            val isDebtLocked = debt.id in prefs.lockedDebtIds
                                            val debtSelOrder = selectedDebtIds.indexOf(debt.id)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (multiSelectDebtMode) {
                                                                selectedDebtIds = if (isDebtSelected) selectedDebtIds - debt.id else selectedDebtIds + debt.id
                                                                if (selectedDebtIds.isEmpty()) multiSelectDebtMode = false
                                                            } else {
                                                                detailDebt = debt
                                                            }
                                                        },
                                                        onLongClick = {
                                                            multiSelectDebtMode = true
                                                            if (debt.id !in selectedDebtIds) {
                                                                selectedDebtIds = selectedDebtIds + debt.id
                                                            }
                                                        }
                                                    )
                                            ) {
                                                if (debt.direction == DebtDirection.LOAN.name) {
                                                    com.example.ui.components.BankLogoBadge(
                                                        brand = com.example.ui.components.BankBrandCatalog.resolve(debt.personOrBank, debt.title),
                                                        size = 38.dp
                                                    )
                                                } else {
                                                    DebtDirectionIconBadge(
                                                        direction = debt.directionEnum,
                                                        size = if (isCompactDebt) 30.dp else 38.dp
                                                    )
                                                }
                                                if (debtSelOrder >= 0) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 4.dp, y = (-4).dp)
                                                            .size(18.dp)
                                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                                    ) {
                                                        Text(
                                                            text = "${debtSelOrder + 1}",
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
                                                    if (isDebtPinned) {
                                                        Icon(
                                                            Icons.Rounded.PushPin,
                                                            contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(if (isCompactDebt) 12.dp else 14.dp)
                                                        )
                                                    }
                                                    if (isDebtLocked) {
                                                        Icon(
                                                            Icons.Rounded.Lock,
                                                            contentDescription = if (isEn) "Locked" else "Kilitli",
                                                            tint = WarningAmber,
                                                            modifier = Modifier.size(if (isCompactDebt) 12.dp else 14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        "${debt.personOrBank} • ${debt.title}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = if (isCompactDebt) 1 else 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                }
                                                Text(
                                                    text = "${debt.directionEnum.localizedLabel(lang)} • ${if (isEn) "Date" else "Tarih"}: ${FinanceFormatters.formatDate(debt.borrowDateEpoch)}" +
                                                        (debt.familyMember?.let { " • $it" } ?: ""),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (debt.hidden) strings.hiddenLabel else FinanceFormatters.formatMoney(liveTry),
                                            style = if (isCompactDebt) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                            color = if (debt.direction == "LENT") InfoBlue else ExpenseRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (debt.currency != "TRY") {
                                        Text(
                                            text = "${if (isEn) "Amount" else "Miktar"}: ${debt.remainingAmount} ${debt.currency} • ${if (isEn) "Initial TRY" else "İlk TL Değeri"}: ${FinanceFormatters.formatMoney(borrowTry)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (debt.direction == DebtDirection.LOAN.name) {
                                        Text(
                                            text = if (isEn) {
                                                "Installment: ${debt.paidInstallments ?: 0}/${debt.installmentCount ?: 0} • Rate: ${"%.2f".format(debt.interestRate ?: 0.0)}% • Monthly: ${FinanceFormatters.formatMoney(debt.installmentAmount ?: 0.0)}"
                                            } else {
                                                "Taksit: ${debt.paidInstallments ?: 0}/${debt.installmentCount ?: 0} • Etkin Faiz: %${"%.2f".format(debt.interestRate ?: 0.0)} • Taksit Tutarı: ${FinanceFormatters.formatMoney(debt.installmentAmount ?: 0.0)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    debt.savingsGoalTry?.takeIf { it > 0.0 && debt.direction != DebtDirection.LOAN.name }?.let { goalTry ->
                                        val paidTry = ((debt.originalAmount - debt.remainingAmount).coerceAtLeast(0.0)) * liveRate
                                        val progress = (paidTry / goalTry).toFloat().coerceIn(0f, 1f)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${strings.savingsGoalTitle}: ${FinanceFormatters.formatMoney(goalTry)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = IncomeGreen
                                                )
                                                Text(
                                                    text = "${(progress * 100).toInt()}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = IncomeGreen
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                color = IncomeGreen,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.fillMaxWidth().height(7.dp)
                                            )
                                        }
                                    }

                                    if (!debt.notes.isNullOrBlank()) {
                                        Text(
                                            text = debt.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (isCompletedLoan) {
                                                    StatusPill(
                                                        text = if (isEn) "Paid / Closed" else "Ödendi / Kapatıldı",
                                                        tint = MaterialTheme.colorScheme.outline
                                                    )
                                                } else if (debt.dueDateEpoch != null) {
                                                    val badgeColor = when (dueStatus) {
                                                        DebtDueStatus.OVERDUE -> ExpenseRed
                                                        DebtDueStatus.DUE_TODAY -> WarningAmber
                                                        DebtDueStatus.UPCOMING_SOON -> InfoBlue
                                                        else -> MaterialTheme.colorScheme.primary
                                                    }
                                                    val badgeText = when (dueStatus) {
                                                        DebtDueStatus.OVERDUE -> if (isEn) "Overdue ${abs(daysLeft ?: 0)}d" else "Gecikmiş ${abs(daysLeft ?: 0)}g"
                                                        DebtDueStatus.DUE_TODAY -> if (isEn) "Today" else "Bugün"
                                                        DebtDueStatus.UPCOMING_SOON -> if (isEn) "${daysLeft ?: 0}d left" else "${daysLeft ?: 0} gün"
                                                        else -> if (debt.isInstallmentLoan()) {
                                                            if (isEn) "Next: ${FinanceFormatters.formatDate(debt.dueDateEpoch)}" else "Taksit: ${FinanceFormatters.formatDate(debt.dueDateEpoch)}"
                                                        } else FinanceFormatters.formatDate(debt.dueDateEpoch)
                                                    }
                                                    StatusPill(text = badgeText, tint = badgeColor)
                                                } else {
                                                    Text(
                                                        text = if (isEn) "No due date" else "Vadesiz",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            debt.effectiveFinalDueDateEpoch()?.let { finalDue ->
                                                Text(
                                                    text = if (isEn) "Final Due: ${FinanceFormatters.formatDate(finalDue)}" else "Son Ödeme: ${FinanceFormatters.formatDate(finalDue)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        val isDebtPinnedEnd = debt.id in prefs.pinnedDebtIds
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (debt.currency != "TRY" && !debt.hidden) {
                                                CompactSparklineChart(
                                                    startRate = debt.rateAtBorrowDate,
                                                    endRate = liveRate,
                                                    series = quote?.weeklySeries.orEmpty(),
                                                    isFavorableWhenUp = debt.direction == DebtDirection.LENT.name
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.togglePinDebt(debt.id) },
                                                modifier = Modifier.testTag("debt_pin_${debt.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PushPin,
                                                    contentDescription = if (isDebtPinnedEnd) (if (isEn) "Unpin row" else "Sabitlemeyi kaldır") else (if (isEn) "Pin row" else "Satırı sabitle"),
                                                    tint = if (isDebtPinnedEnd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(if (isCompactDebt) 16.dp else 18.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { menuOpen = true },
                                                    modifier = Modifier.testTag("debt_menu_${debt.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.MoreVert,
                                                        contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri",
                                                        modifier = Modifier.size(if (isCompactDebt) 18.dp else 20.dp)
                                                    )
                                                }
                                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (debt.id in prefs.pinnedDebtIds) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.togglePinDebt(debt.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (debt.id in prefs.lockedDebtIds) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                                        leadingIcon = { Icon(if (debt.id in prefs.lockedDebtIds) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.toggleLockDebt(debt.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (debt.hidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                                        leadingIcon = { Icon(if (debt.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.toggleHideDebt(debt) { pendingSecurityAction = { viewModel.forceUnhideDebt(debt.id) } } }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                                        onClick = { menuOpen = false; multiSelectDebtMode = true; if (debt.id !in selectedDebtIds) selectedDebtIds = selectedDebtIds + debt.id }
                                                    )
                                                    if (debt.direction == DebtDirection.LENT.name) {
                                                        DropdownMenuItem(
                                                            text = { Text(if (isEn) "Mark Unpaid + Remind" else "Ödenmedi İşaretle & Hatırlat") },
                                                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = WarningAmber) },
                                                            onClick = { menuOpen = false; unpaidLentReminderTarget = debt }
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text(strings.editButton) },
                                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                        onClick = { menuOpen = false; editingDebt = debt }
                                                    )
                                                    if (idx > 0) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveUp) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                            onClick = {
                                                                menuOpen = false
                                                                val m = filteredDebts.toMutableList()
                                                                m.add(idx - 1, m.removeAt(idx))
                                                                viewModel.reorderDebts(m.map { it.id })
                                                                debtSortMode = ListSortMode.MANUAL_ORDER
                                                            }
                                                        )
                                                    }
                                                    if (idx < filteredDebts.lastIndex) {
                                                        DropdownMenuItem(
                                                            text = { Text(strings.moveDown) },
                                                            leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                            onClick = {
                                                                menuOpen = false
                                                                val m = filteredDebts.toMutableList()
                                                                m.add(idx + 1, m.removeAt(idx))
                                                                viewModel.reorderDebts(m.map { it.id })
                                                                debtSortMode = ListSortMode.MANUAL_ORDER
                                                            }
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text(strings.archive) },
                                                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                                        onClick = { menuOpen = false; viewModel.archiveDebt(debt.id) }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                                        onClick = { menuOpen = false; viewModel.trashDebt(debt.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (isDragging && debtReorderState.draggedGroupKeys.size > 1) {
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-6).dp, y = (-8).dp)
                                        .zIndex(4f)
                                ) {
                                    Text(
                                        text = "+${debtReorderState.draggedGroupKeys.size - 1}",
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

                val (debtBarLabel, debtBarAmount, debtBarAccent) = when {
                    debtSubFilter == 3 -> Triple(
                        if (isEn) "Remaining Receivable" else "Kalan Alacak",
                        FinanceFormatters.formatMoney(debtTotals.receivableRemainingTry),
                        IncomeGreen
                    )
                    debtSubFilter == 0 && debtTotals.debtCount > 0 && debtTotals.receivableCount > 0 -> {
                        if (debtTotals.netTry >= 0.0) {
                            Triple(
                                if (isEn) "Net Receivable" else "Net Alacak",
                                FinanceFormatters.formatMoney(debtTotals.netTry),
                                IncomeGreen
                            )
                        } else {
                            Triple(
                                if (isEn) "Net Debt" else "Net Borç",
                                FinanceFormatters.formatMoney(-debtTotals.netTry),
                                ExpenseRed
                            )
                        }
                    }
                    debtSubFilter == 0 && debtTotals.receivableCount > 0 && debtTotals.debtCount == 0 -> Triple(
                        if (isEn) "Remaining Receivable" else "Kalan Alacak",
                        FinanceFormatters.formatMoney(debtTotals.receivableRemainingTry),
                        IncomeGreen
                    )
                    else -> Triple(
                        if (isEn) "Remaining Debt" else "Kalan Borç",
                        FinanceFormatters.formatMoney(debtTotals.debtRemainingTry),
                        ExpenseRed
                    )
                }

                com.example.ui.components.DynamicFilterTotalBar(
                    visible = showDebtTotalBar,
                    filterLabel = debtFilterLabel,
                    subtitle = buildString {
                        append(
                            if (isEn) "${visibleFilteredDebts.size} records"
                            else "${visibleFilteredDebts.size} kayıt"
                        )
                        if (hiddenDebtCount > 0) {
                            append(
                                if (isEn) " ($hiddenDebtCount hidden)"
                                else " ($hiddenDebtCount gizli)"
                            )
                        }
                        if (debtSubFilter == 0 && debtTotals.debtCount > 0 && debtTotals.receivableCount > 0) {
                            append(
                                if (isEn) " • D: ${FinanceFormatters.formatMoney(debtTotals.debtRemainingTry)} / R: ${FinanceFormatters.formatMoney(debtTotals.receivableRemainingTry)}"
                                else " • B: ${FinanceFormatters.formatMoney(debtTotals.debtRemainingTry)} / A: ${FinanceFormatters.formatMoney(debtTotals.receivableRemainingTry)}"
                            )
                        }
                    },
                    totalLabel = debtBarLabel,
                    totalAmountText = debtBarAmount,
                    accentColor = debtBarAccent,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    barTestTag = "debt_filter_total_bar",
                    amountTestTag = "debt_filter_total_amount"
                )
                }
            }

            2 -> {
                val calNow = Calendar.getInstance()
                val curMonth = calNow.get(Calendar.MONTH)
                val curYear = calNow.get(Calendar.YEAR)

                LaunchedEffect(selectedSection, multiSelectExpenseMode, selectedExpenseIds, prefs.pinnedTxIds, prefs.lockedTxIds, activeExpenses) {
                    if (selectedSection == 2 && multiSelectExpenseMode && selectedExpenseIds.isNotEmpty()) {
                        val allPinned = selectedExpenseIds.all { it in prefs.pinnedTxIds }
                        val allLocked = selectedExpenseIds.all { it in prefs.lockedTxIds }
                        val allHidden = activeExpenses.filter { it.id in selectedExpenseIds }.all { it.hidden }
                        viewModel.setTopMultiSelectState(
                            TopMultiSelectState(
                                selectedCount = selectedExpenseIds.size,
                                allPinned = allPinned,
                                allLocked = allLocked,
                                allHidden = allHidden,
                                supportsHide = true,
                                onTogglePin = {
                                    viewModel.setTxPinnedBulk(selectedExpenseIds, !allPinned)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleLock = {
                                    viewModel.setTxLockedBulk(selectedExpenseIds, !allLocked)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onToggleHide = {
                                    viewModel.setTransactionsHiddenBulk(selectedExpenseIds, !allHidden)
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                },
                                onMoveUp = {},
                                onMoveDown = {},
                                onClose = {
                                    multiSelectExpenseMode = false
                                    selectedExpenseIds = emptyList()
                                    viewModel.setTopMultiSelectState(null)
                                }
                            )
                        )
                    } else if (selectedSection == 2) {
                        viewModel.setTopMultiSelectState(null)
                    }
                }

                val visibleExpenses = activeExpenses.filter { !it.hidden }
                var vatTimeFilter by remember { mutableIntStateOf(4) } // 0: Bu Ay, 1: Geçen Ay, 2: Son 3 Ay, 3: Son 6 Ay, 4: Bu Yıl, 5: Tümü
                var vatTimeExpanded by remember { mutableStateOf(false) }
                var vatCategoryFilter by remember { mutableStateOf("") } // "" = Tümü
                var vatCategoryExpanded by remember { mutableStateOf(false) }

                val vatTimeOptions = listOf(
                    6 to (if (isEn) "Today" else "Bugün"),
                    7 to (if (isEn) "This Week" else "Bu Hafta"),
                    8 to (if (isEn) "Last Week" else "Geçen Hafta"),
                    0 to (if (isEn) "This Month" else "Bu Ay"),
                    1 to (if (isEn) "Last Month" else "Geçen Ay"),
                    2 to (if (isEn) "Last 3 Months" else "Son 3 Ay"),
                    3 to (if (isEn) "Last 6 Months" else "Son 6 Ay"),
                    4 to (if (isEn) "This Year ($curYear)" else "Bu Yıl ($curYear)"),
                    5 to (if (isEn) "All Time" else "Tümü")
                )
                val vatCategories = remember(visibleExpenses) {
                    visibleExpenses.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                }
                val filteredVatExpenses = remember(visibleExpenses, vatTimeFilter, vatCategoryFilter, curYear, curMonth) {
                    val nowMillis = System.currentTimeMillis()
                    val todayStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val todayEnd = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    val thisWeekStart = Calendar.getInstance().apply {
                        firstDayOfWeek = Calendar.MONDAY
                        val d = (get(Calendar.DAY_OF_WEEK) + 5) % 7
                        add(Calendar.DAY_OF_YEAR, -d)
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val thisWeekEnd = Calendar.getInstance().apply {
                        timeInMillis = thisWeekStart; add(Calendar.DAY_OF_YEAR, 6)
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    val lastWeekStart = Calendar.getInstance().apply {
                        timeInMillis = thisWeekStart; add(Calendar.WEEK_OF_YEAR, -1)
                    }.timeInMillis
                    val lastWeekEnd = Calendar.getInstance().apply {
                        timeInMillis = lastWeekStart; add(Calendar.DAY_OF_YEAR, 6)
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    val lastMonthCal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
                    val threeMonthsAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -3) }.timeInMillis
                    val sixMonthsAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -6) }.timeInMillis
                    visibleExpenses.filter { tx ->
                        val catOk = vatCategoryFilter.isBlank() || tx.category == vatCategoryFilter
                        if (!catOk) return@filter false
                        val c = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
                        when (vatTimeFilter) {
                            6 -> tx.paymentDateEpoch in todayStart..todayEnd
                            7 -> tx.paymentDateEpoch in thisWeekStart..thisWeekEnd
                            8 -> tx.paymentDateEpoch in lastWeekStart..lastWeekEnd
                            0 -> c.get(Calendar.YEAR) == curYear && c.get(Calendar.MONTH) == curMonth
                            1 -> c.get(Calendar.YEAR) == lastMonthCal.get(Calendar.YEAR) && c.get(Calendar.MONTH) == lastMonthCal.get(Calendar.MONTH)
                            2 -> tx.paymentDateEpoch in threeMonthsAgo..nowMillis
                            3 -> tx.paymentDateEpoch in sixMonthsAgo..nowMillis
                            4 -> c.get(Calendar.YEAR) == curYear
                            else -> true
                        }
                    }
                }
                val monthlyExpenses = visibleExpenses.filter {
                    val c = Calendar.getInstance().apply { timeInMillis = it.paymentDateEpoch }
                    val catOk = vatCategoryFilter.isBlank() || it.category == vatCategoryFilter
                    catOk && c.get(Calendar.YEAR) == curYear && c.get(Calendar.MONTH) == curMonth
                }

                val monthlyVat = monthlyExpenses.sumOf { it.vatAmount }
                val periodVat = filteredVatExpenses.sumOf { it.vatAmount }
                val totalSpendPeriod = filteredVatExpenses.sumOf { it.amountTry }.coerceAtLeast(1.0)
                val vatBearingExpenses = filteredVatExpenses.filter { it.vatRate > 0.0 }
                val avgVatRate = if (vatBearingExpenses.isEmpty()) 0.0 else vatBearingExpenses.map { it.vatRate }.average()
                val vatToSpendRatio = (periodVat / totalSpendPeriod) * 100.0
                val selectedTimeLabel = vatTimeOptions.firstOrNull { it.first == vatTimeFilter }?.second ?: ""
                val selectedCatLabel = if (vatCategoryFilter.isBlank()) (if (isEn) "All Categories" else "Tüm Kategoriler") else localizedCategoryName(vatCategoryFilter, lang)

                val showVatTotalBar = filteredVatExpenses.isNotEmpty() || vatCategoryFilter.isNotBlank() || vatTimeFilter != 5
                val vatFilterLabel = remember(selectedTimeLabel, vatCategoryFilter, lang) {
                    buildString {
                        append(if (isEn) "VAT" else "KDV")
                        if (selectedTimeLabel.isNotBlank()) append(" • $selectedTimeLabel")
                        if (vatCategoryFilter.isNotBlank()) append(" • ${localizedCategoryName(vatCategoryFilter, lang)}")
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = if (showVatTotalBar) 172.dp else 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = vatTimeExpanded,
                                onExpandedChange = { vatTimeExpanded = !vatTimeExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = selectedTimeLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text(if (isEn) "Period" else "Zaman") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(vatTimeExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor().testTag("vat_time_filter_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = vatTimeExpanded,
                                    onDismissRequest = { vatTimeExpanded = false }
                                ) {
                                    vatTimeOptions.forEach { (idx, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                vatTimeFilter = idx
                                                vatTimeExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            ExposedDropdownMenuBox(
                                expanded = vatCategoryExpanded,
                                onExpandedChange = { vatCategoryExpanded = !vatCategoryExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = selectedCatLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text(if (isEn) "Category" else "Kategori") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(vatCategoryExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor().testTag("vat_category_filter_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = vatCategoryExpanded,
                                    onDismissRequest = { vatCategoryExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isEn) "All Categories" else "Tüm Kategoriler") },
                                        onClick = {
                                            vatCategoryFilter = ""
                                            vatCategoryExpanded = false
                                        }
                                    )
                                    vatCategories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(localizedCategoryName(cat, lang)) },
                                            onClick = {
                                                vatCategoryFilter = cat
                                                vatCategoryExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Percent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(if (isEn) "VAT Tax Summary" else "KDV Vergi Özeti", style = MaterialTheme.typography.titleLarge)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(if (isEn) "This Month VAT Paid" else "Bu Ay Ödenen KDV", style = MaterialTheme.typography.bodySmall)
                                        Text(FinanceFormatters.formatMoney(monthlyVat), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(if (isEn) "Selected Period VAT" else "Seçili Dönem KDV", style = MaterialTheme.typography.bodySmall)
                                        Text(FinanceFormatters.formatMoney(periodVat), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                                HorizontalDivider()
                                Text(
                                    text = if (isEn) {
                                        "Avg VAT Rate: ${"%.1f".format(avgVatRate)}% • Share of Spend: ${"%.2f".format(vatToSpendRatio)}%"
                                    } else {
                                        "Ortalama KDV Oranı: %${"%.1f".format(avgVatRate)} • Harcamalara Oranı: %${"%.2f".format(vatToSpendRatio)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    val vatRows = filteredVatExpenses
                        .filter { it.vatAmount > 0 }
                        .sortedWith(
                            compareBy<FinanceTransaction> {
                                val p = prefs.pinnedTxIds.indexOf(it.id)
                                if (p >= 0) p else Int.MAX_VALUE
                            }.thenByDescending { it.vatAmount }
                        )
                    items(vatRows, key = { "vat_${it.id}" }) { tx ->
                        val isVatPinned = tx.id in prefs.pinnedTxIds
                        val isVatLocked = tx.id in prefs.lockedTxIds
                        val isVatSelected = tx.id in selectedExpenseIds
                        var vatMenuOpen by remember { mutableStateOf(false) }
                        com.example.ui.components.FintechSurfaceCard(
                            accentColor = MaterialTheme.colorScheme.primary,
                            borderColor = if (isVatSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isVatSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp)) else Modifier)
                                .combinedClickable(
                                    onClick = {
                                        if (multiSelectExpenseMode) {
                                            selectedExpenseIds = if (isVatSelected) selectedExpenseIds - tx.id else selectedExpenseIds + tx.id
                                            if (selectedExpenseIds.isEmpty()) multiSelectExpenseMode = false
                                        } else {
                                            detailTx = tx
                                        }
                                    },
                                    onLongClick = { vatMenuOpen = true }
                                )
                                .testTag("vat_tx_row_${tx.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (isVatPinned) Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                        if (isVatLocked) Icon(Icons.Rounded.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(12.dp))
                                        Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        "${localizedCategoryName(tx.category, lang)} • ${FinanceFormatters.formatDate(tx.paymentDateEpoch)} • ${if (isEn) "Total" else "Toplam"}: ${FinanceFormatters.formatMoney(tx.amountTry)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 2.dp)) {
                                    Text(if (tx.hidden) strings.hiddenLabel else FinanceFormatters.formatMoney(tx.vatAmount), style = MaterialTheme.typography.titleSmall, color = WarningAmber, fontWeight = FontWeight.Bold)
                                    Text("${FinanceFormatters.formatVatRate(tx.vatRate)}% ${if (isEn) "VAT" else "KDV"}", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = { viewModel.togglePinTx(tx.id) },
                                    modifier = Modifier.testTag("vat_pin_${tx.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = if (isVatPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                                        tint = if (isVatPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { vatMenuOpen = true },
                                        modifier = Modifier.testTag("vat_menu_${tx.id}")
                                    ) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri", modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(expanded = vatMenuOpen, onDismissRequest = { vatMenuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text(if (isVatPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; viewModel.togglePinTx(tx.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isVatLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                            leadingIcon = { Icon(if (isVatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; viewModel.toggleLockTx(tx.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (tx.hidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                            leadingIcon = { Icon(if (tx.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; viewModel.toggleHideTransaction(tx) { pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) } } }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Multi-Select" else "Çoklu Seçim") },
                                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; multiSelectExpenseMode = true; if (tx.id !in selectedExpenseIds) selectedExpenseIds = selectedExpenseIds + tx.id }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.editButton) },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; editingTx = tx }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.archive) },
                                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                            onClick = { vatMenuOpen = false; viewModel.archiveTransaction(tx.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                            onClick = { vatMenuOpen = false; viewModel.trashTransaction(tx.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                com.example.ui.components.DynamicFilterTotalBar(
                    visible = showVatTotalBar,
                    filterLabel = vatFilterLabel,
                    subtitle = buildString {
                        append(
                            if (isEn) "${filteredVatExpenses.size} receipts"
                            else "${filteredVatExpenses.size} kayıt"
                        )
                        if (filteredVatExpenses.isNotEmpty()) {
                            append(
                                " • ${if (isEn) "Spend" else "Harcama"}: ${FinanceFormatters.formatMoney(filteredVatExpenses.sumOf { it.amountTry })}"
                            )
                        }
                    },
                    totalLabel = if (isEn) "Total VAT" else "Toplam KDV",
                    totalAmountText = FinanceFormatters.formatMoney(periodVat),
                    accentColor = WarningAmber,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    barTestTag = "vat_filter_total_bar",
                    amountTestTag = "vat_filter_total_amount"
                )
                }
            }
        }
        }
    }

    variableBillTx?.let { tx ->
        var amtStr by remember(tx.id) { mutableStateOf(formatEditableDecimal(tx.amount)) }
        var billCurrency by remember(tx.id) { mutableStateOf(tx.currency.ifBlank { "TRY" }) }
        val numberTransformation = rememberTurkishNumberVisualTransformation()
        AlertDialog(
            onDismissRequest = { variableBillTx = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isEn) "${tx.title} Amount" else "${tx.title} Tutarı") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amtStr,
                        onValueChange = { amtStr = sanitizeDecimalInput(it) },
                        label = { Text(if (isEn) "Bill Amount" else "Fatura Tutarı") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    CurrencyDropdownField(
                        selectedCurrency = billCurrency,
                        options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN"),
                        isEn = isEn,
                        onSelectCurrency = { billCurrency = it },
                        compactDisplay = true,
                        modifier = Modifier.weight(0.95f),
                        testTag = "variable_bill_currency_dropdown"
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = parseLocalizedDouble(amtStr) ?: 0.0
                    if (v > 0) {
                        viewModel.saveTransaction(tx.copy(amount = v, currency = billCurrency)) {
                            variableBillTx = null
                        }
                    }
                }) { Text(strings.update) }
            },
            dismissButton = { TextButton(onClick = { variableBillTx = null }) { Text(strings.cancel) } }
        )
    }

    val syncedDetailTx = detailTx?.let { current ->
        transactions.firstOrNull { it.id == current.id && !it.deleted && !it.archived }
    }
    syncedDetailTx?.let { tx ->
        val detectedUtil = UtilityBrandCatalog.detectUtility(tx.title, tx.category, tx.utilityProvider)
        val isUtility = UtilityBrandCatalog.isUtilityCategory(tx.category) ||
            !tx.utilityProvider.isNullOrBlank() ||
            detectedUtil != null
        TransactionDetailDialog(
            tx = tx,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onDismiss = { detailTx = null },
            onEdit = {
                detailTx = null
                editingTx = tx
            },
            onArchive = {
                viewModel.archiveTransaction(tx.id)
                detailTx = null
            },
            onTrash = {
                viewModel.trashTransaction(tx.id)
                detailTx = null
            },
            onToggleHide = {
                viewModel.toggleHideTransaction(tx) {
                    pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) }
                }
            },
            onOpenUtilityHistory = if (isUtility) {
                {
                    detailTx = null
                    utilityDialogTarget = (detectedUtil?.category ?: tx.category) to (tx.utilityProvider ?: detectedUtil?.provider)
                }
            } else null,
            onEnterVariableBill = if (tx.variableBill) {
                {
                    detailTx = null
                    variableBillTx = tx
                }
            } else null,
            onEndContract = if (!tx.contractEnded && (tx.autoPay || tx.variableBill || !tx.contractNo.isNullOrBlank())) {
                { viewModel.endBillContract(listOf(tx)) }
            } else null,
            familyMembers = familyMembers,
            onUpdateLineItems = { updatedItems ->
                viewModel.updateTransactionLineItems(tx, updatedItems)
            }
        )
    }

    unpaidLentReminderTarget?.let { targetDebt ->
        val dayChoices = listOf(1 to (if (isEn) "Tomorrow" else "Yarın"), 3 to (if (isEn) "In 3 Days" else "3 Gün Sonra"), 7 to (if (isEn) "In 1 Week" else "1 Hafta Sonra"), 30 to (if (isEn) "In 1 Month" else "1 Ay Sonra"))
        AlertDialog(
            onDismissRequest = { unpaidLentReminderTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isEn) "Unpaid Installment Reminder" else "Ödenmeyen Taksit Hatırlatması") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isEn) "Select when to remind you about ${targetDebt.personOrBank}'s unpaid installment."
                        else "${targetDebt.personOrBank} ödenmeyen taksiti için hatırlatma tarihini seçin.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    dayChoices.forEach { (days, lbl) ->
                        OutlinedButton(
                            onClick = {
                                val nextEpoch = System.currentTimeMillis() + days * 86_400_000L
                                viewModel.markLentInstallmentUnpaidWithReminder(targetDebt, nextEpoch)
                                unpaidLentReminderTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(lbl) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { unpaidLentReminderTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    editingTx?.let { tx ->
        TransactionEditorDialog(
            tx = tx,
            accounts = accounts,
            familyMembers = familyMembers,
            customCategories = prefs.customCategories,
            onAddCustomCategory = { viewModel.addCustomCategory(it) },
            onSave = { updated ->
                viewModel.saveTransaction(updated) { editingTx = null }
            },
            onCreateNewTx = { newTx ->
                viewModel.saveTransaction(newTx)
            },
            onDismiss = { editingTx = null }
        )
    }

    editingDebt?.let { debt ->
        DebtEditorDialog(
            debt = debt,
            accounts = accounts,
            familyMembers = familyMembers,
            onSave = { updated ->
                viewModel.saveDebt(updated) { editingDebt = null }
            },
            onDismiss = { editingDebt = null }
        )
    }

    detailDebt?.let { debt ->
        DebtDetailDialog(
            debt = debt,
            liveQuote = viewModel.quoteFor(debt.currency),
            timeZoneId = prefs.timeZoneId,
            accounts = accounts,
            transactions = transactions,
            onDismiss = { detailDebt = null },
            onEdit = {
                detailDebt = null
                editingDebt = debt
            },
            onArchive = {
                viewModel.archiveDebt(debt.id)
                detailDebt = null
            },
            onTrash = {
                viewModel.trashDebt(debt.id)
                detailDebt = null
            },
            onPayWithAccount = { sourceId, amount ->
                viewModel.payDebtWithAccount(debt, sourceId, amount)
                detailDebt = null
            }
        )
    }

    val activeExpenseGroup = selectedGroupKey?.let { key ->
        RecurringGrouping.groupTransactions(activeExpenses, "EXPENSE")
            .filterIsInstance<TxListEntry.RecurringGroup>()
            .firstOrNull { it.groupKey == key }
    }
    activeExpenseGroup?.let { group ->
        RecurringGroupDetailDialog(
            group = group,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onSelectTransaction = { tx ->
                detailTx = tx
            },
            onEditTransaction = { tx ->
                editingTx = tx
            },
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
            onDismiss = { selectedGroupKey = null }
        )
    }

    utilityDialogTarget?.let { (cat, provider) ->
        UtilityConsumptionDialog(
            category = cat,
            providerFilter = provider,
            transactions = transactions,
            timeZoneId = prefs.timeZoneId,
            onDismiss = { utilityDialogTarget = null }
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
