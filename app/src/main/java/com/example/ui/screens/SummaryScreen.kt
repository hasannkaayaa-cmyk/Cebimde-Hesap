package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.model.isSalaryTransaction
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPreferencesState
import com.example.data.SummaryBoxTimeSelection
import com.example.data.SummaryTimeFilter
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.PowerSavingMode
import com.example.ui.components.HeroBgTheme
import com.example.ui.components.HeroDynamicBackground
import com.example.ui.components.resolveHeroMood
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.ReminderItem
import com.example.model.computeDebtDueSummary
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CompactSparklineChart
import com.example.ui.components.DebtDetailDialog
import com.example.ui.components.LocalAutoGroupNumbers
import com.example.ui.components.MarketAssetIcon
import com.example.ui.components.MorphingCardPopup
import com.example.ui.sheets.PeriodReconciliationSheet
import com.example.ui.sheets.computePeriodReconciliation
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.SecurityVerifyDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.SummaryCardTimeFilterBar
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.formatGroupedNumberDisplay
import com.example.ui.components.summarySelectionFullLabel
import com.example.ui.components.summarySelectionRangeBounds
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.sheets.DebtEditorDialog
import com.example.ui.sheets.TransactionEditorDialog
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceViewModel

enum class SummaryBoxType(
    val key: String,
    val title: String,
    val titleEn: String,
    val targetTab: Int,
    val icon: ImageVector,
    val accent: Color
) {
    DEBTS("borc", "Toplam Borç", "Total Debt", 1, Icons.Rounded.MoneyOff, ExpenseRed),
    RECEIVABLES("alacak", "Toplam Alacak", "Receivables", 1, Icons.Rounded.Handshake, InfoBlue),
    INCOMES("gelir", "Gelirler", "Incomes", 2, Icons.Rounded.ArrowDownward, IncomeGreen),
    EXPENSES("gider", "Giderler", "Expenses", 1, Icons.Rounded.ArrowUpward, WarningAmber),
    REMINDERS("hatirlatici", "Ödeme Hatırlatıcıları", "Payment Reminders", 1, Icons.Rounded.NotificationsActive, Color(0xFF7C3AED)),
    INVESTMENTS("yatirim", "Yatırım / Varlıklar", "Investments / Assets", 2, Icons.Rounded.TrendingUp, GoldAccent);

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.EN) titleEn else title
}

private fun Long.isInSummaryRange(bounds: Pair<Long, Long>?): Boolean =
    bounds == null || (this >= bounds.first && this < bounds.second)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SummaryScreen(
    viewModel: FinanceViewModel,
    prefs: AppPreferencesState,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    reminders: List<ReminderItem>,
    hiddenBoxes: Set<String>,
    familyMembers: List<FamilyMember> = emptyList(),
    isSignedIn: Boolean = false,
    budgetAlerts: List<com.example.model.BudgetLimitAlert> = emptyList(),
    onNavigateTab: (Int) -> Unit,
    onOpenTrashArchive: (Int) -> Unit,
    onOpenTrashPage: () -> Unit = { onOpenTrashArchive(0) },
    onOpenArchivePage: () -> Unit = { onOpenTrashArchive(1) }
) {
    val lang = LocalAppLanguage.current
    val salaryVisible = LocalSalaryVisible.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val hostView = LocalView.current
    var activePopupBox by remember { mutableStateOf<SummaryBoxType?>(null) }
    var activePopupSourceBounds by remember { mutableStateOf(Rect.Zero) }
    val boxBoundsMap = remember { androidx.compose.runtime.mutableStateMapOf<SummaryBoxType, Rect>() }
    var pendingSecurityAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var detailTxTarget by remember { mutableStateOf<FinanceTransaction?>(null) }
    var detailDebtTarget by remember { mutableStateOf<DebtRecord?>(null) }
    var editTxTarget by remember { mutableStateOf<FinanceTransaction?>(null) }
    var editDebtTarget by remember { mutableStateOf<DebtRecord?>(null) }
    var previewTrashOrArchiveTab by remember { mutableStateOf<Int?>(null) }
    val heroWealthHidden = "HERO_WEALTH" in hiddenBoxes
    val hiddenSummaryBoxCount = remember(hiddenBoxes) { hiddenBoxes.count { it != "HERO_WEALTH" } }
    var pieKindExpense by remember { mutableStateOf(true) }
    var currencyDialogBox by remember { mutableStateOf<SummaryBoxType?>(null) }
    var settingsDialogBox by remember { mutableStateOf<SummaryBoxType?>(null) }
    var cardMenuBox by remember { mutableStateOf<SummaryBoxType?>(null) }
    var draggingCardType by remember { mutableStateOf<SummaryBoxType?>(null) }
    var draggingOffset by remember { mutableStateOf(Offset.Zero) }
    var draggingOriginOffset by remember { mutableStateOf(Offset.Zero) }
    var draggingOrder by remember { mutableStateOf<List<SummaryBoxType>?>(null) }
    var draggingTotalMove by remember { mutableStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val activeTx = transactions.filter { !it.deleted && !it.archived }
    val visibleTx = activeTx.filter { !it.hidden }
    val activeDebts = debts.filter { !it.deleted && !it.archived }
    val visibleDebts = activeDebts.filter { !it.hidden }
    val activeAcc = accounts.filter { !it.deleted && !it.archived }

    val liveQuotes by viewModel.quotes.collectAsStateWithLifecycle()
    val totalDebtTry = visibleDebts.filter { it.direction != "LENT" }.sumOf {
        it.remainingAmount * viewModel.tryRateFor(it.currency)
    } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf {
        (-it.netCardBalance()).coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
    }

    val totalReceivableTry = visibleDebts.filter { it.direction == "LENT" }.sumOf {
        it.remainingAmount * viewModel.tryRateFor(it.currency)
    }

    val totalIncomeTry = visibleTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
    val regularIncomeTry = visibleTx.filter { it.kind == "INCOME" && it.regular }.sumOf { it.amountTry }
    val irregularIncomeTry = totalIncomeTry - regularIncomeTry

    val totalExpenseTry = visibleTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
    val regularExpenseTry = visibleTx.filter { it.kind == "EXPENSE" && it.regular }.sumOf { it.amountTry }
    val irregularExpenseTry = totalExpenseTry - regularExpenseTry

    val upcomingReminders = reminders.filter { !it.resolved }
    val totalInvestmentsTry = activeAcc.filter {
        it.accountType == "YATIRIM" || it.accountType == "DOVIZ_EMTIA" || it.accountType == "VADELI"
    }.sumOf { it.balance * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency)) }
    val liquidBalanceTry = activeAcc.filter { it.accountType == "VADESIZ" }.sumOf {
        it.netCheckingBalance() * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
    } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf {
        it.netCardBalance().coerceAtLeast(0.0) * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
    }
    val netBalance = liquidBalanceTry + totalInvestmentsTry + totalReceivableTry - totalDebtTry

    val hiddenCount = activeTx.count { it.hidden } + activeDebts.count { it.hidden }
    val dueSummary = remember(visibleDebts) { computeDebtDueSummary(visibleDebts) }
    var showPeriodReconciliation by remember { mutableStateOf(false) }
    val lastMonthReconciliation = remember(visibleTx, prefs.timeZoneId) {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(prefs.timeZoneId)).apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            add(java.util.Calendar.MONTH, -1)
        }
        computePeriodReconciliation(
            transactions = visibleTx,
            year = cal.get(java.util.Calendar.YEAR),
            month = cal.get(java.util.Calendar.MONTH),
            timeZoneId = prefs.timeZoneId
        )
    }
    val visibleCardTypes = remember(prefs.hiddenSummaryCards, prefs.summaryCardOrder, prefs.pinnedSummaryCards) {
        val base = SummaryBoxType.entries.filter { it.key !in prefs.hiddenSummaryCards }
        val orderIdx = prefs.summaryCardOrder.withIndex().associate { (i, k) -> k to i }
        base.sortedWith(
            compareBy<SummaryBoxType> {
                val p = prefs.pinnedSummaryCards.indexOf(it.key)
                if (p >= 0) p else Int.MAX_VALUE
            }.thenBy { orderIdx[it.key] ?: Int.MAX_VALUE }
        )
    }
    val formatForCard: (Double, String) -> String = { amountTry, boxKey ->
        val targetCur = prefs.summaryCardCurrencies[boxKey] ?: prefs.displayCurrency
        FinanceFormatters.formatMoneyFromTry(amountTry, targetCur, viewModel.tryRateFor(targetCur))
    }
    val formatAppCurrency: (Double) -> String = { amountTry ->
        val targetCur = prefs.displayCurrency
        FinanceFormatters.formatMoneyFromTry(amountTry, targetCur, viewModel.tryRateFor(targetCur))
    }

    val boxSelections = remember(prefs.summaryBoxTimeFilters) {
        SummaryBoxType.entries.associateWith { prefs.summaryTimeSelectionFor(it.key) }
    }
    val boxBounds = remember(boxSelections, prefs.timeZoneId, prefs.firstDayOfWeek) {
        val now = System.currentTimeMillis()
        boxSelections.mapValues { (_, selection) ->
            summarySelectionRangeBounds(selection, prefs.timeZoneId, prefs.firstDayOfWeek, now)
        }
    }

    // Filtered datasets per summary box (INCOMES & EXPENSES strictly use invoice date first)
    val debtSelection = boxSelections[SummaryBoxType.DEBTS] ?: SummaryBoxTimeSelection()
    val debtBounds = boxBounds[SummaryBoxType.DEBTS]
    val filteredDebtEntries = activeDebts.filter {
        it.direction != "LENT" && it.borrowDateEpoch.isInSummaryRange(debtBounds)
    }
    val filteredVisibleDebtEntries = filteredDebtEntries.filter { !it.hidden }
    val filteredCardAccountsForDebt = if (debtSelection.filter == SummaryTimeFilter.ALL) {
        activeAcc.filter { it.accountType == "KREDI_KARTI" }
    } else emptyList()
    val boxDebtTotalTry = filteredVisibleDebtEntries.sumOf {
        it.remainingAmount * viewModel.tryRateFor(it.currency)
    } + filteredCardAccountsForDebt.sumOf { (-it.netCardBalance()).coerceAtLeast(0.0) }

    val recSelection = boxSelections[SummaryBoxType.RECEIVABLES] ?: SummaryBoxTimeSelection()
    val recBounds = boxBounds[SummaryBoxType.RECEIVABLES]
    val filteredReceivableEntries = activeDebts.filter {
        it.direction == "LENT" && it.borrowDateEpoch.isInSummaryRange(recBounds)
    }
    val filteredVisibleReceivables = filteredReceivableEntries.filter { !it.hidden }
    val boxReceivableTotalTry = filteredVisibleReceivables.sumOf {
        it.remainingAmount * viewModel.tryRateFor(it.currency)
    }

    val incBounds = boxBounds[SummaryBoxType.INCOMES]
    val filteredIncomeTx = activeTx.filter {
        it.kind == "INCOME" && it.effectiveBillingDateEpoch().isInSummaryRange(incBounds)
    }
    val filteredVisibleIncomes = filteredIncomeTx.filter { !it.hidden }
    val boxIncomeTotalTry = filteredVisibleIncomes.sumOf { it.amountTry }
    val boxRegularIncomeTry = filteredVisibleIncomes.filter { it.regular }.sumOf { it.amountTry }
    val boxIrregularIncomeTry = boxIncomeTotalTry - boxRegularIncomeTry

    val expBounds = boxBounds[SummaryBoxType.EXPENSES]
    val filteredExpenseTx = activeTx.filter {
        it.kind == "EXPENSE" && it.effectiveBillingDateEpoch().isInSummaryRange(expBounds)
    }
    val filteredVisibleExpenses = filteredExpenseTx.filter { !it.hidden }
    val boxExpenseTotalTry = filteredVisibleExpenses.sumOf { it.amountTry }
    val boxRegularExpenseTry = filteredVisibleExpenses.filter { it.regular }.sumOf { it.amountTry }
    val boxIrregularExpenseTry = boxExpenseTotalTry - boxRegularExpenseTry

    val remBounds = boxBounds[SummaryBoxType.REMINDERS]
    val filteredReminders = upcomingReminders.filter { it.dueDateEpoch.isInSummaryRange(remBounds) }

    val invSelection = boxSelections[SummaryBoxType.INVESTMENTS] ?: SummaryBoxTimeSelection()
    val invBounds = boxBounds[SummaryBoxType.INVESTMENTS]
    val allInvestmentAccounts = activeAcc.filter {
        it.accountType == "YATIRIM" || it.accountType == "DOVIZ_EMTIA" || it.accountType == "VADELI"
    }
    val filteredInvestmentAccounts = allInvestmentAccounts.filter { acc ->
        if (invSelection.filter == SummaryTimeFilter.ALL) {
            true
        } else {
            val ts = acc.maturityDateEpoch ?: acc.createdAt?.toDate()?.time
            ts != null && ts.isInSummaryRange(invBounds)
        }
    }
    val boxInvestmentsTotalTry = filteredInvestmentAccounts.sumOf {
        it.balance * it.effectiveTryRate(viewModel.tryRateOrNull(it.currency))
    }

    val boxDataEpochs = remember(activeDebts, activeTx, upcomingReminders, allInvestmentAccounts) {
        mapOf(
            SummaryBoxType.DEBTS to activeDebts.filter { it.direction != "LENT" }.map { it.borrowDateEpoch },
            SummaryBoxType.RECEIVABLES to activeDebts.filter { it.direction == "LENT" }.map { it.borrowDateEpoch },
            SummaryBoxType.INCOMES to activeTx.filter { it.kind == "INCOME" }.map { it.effectiveBillingDateEpoch() },
            SummaryBoxType.EXPENSES to activeTx.filter { it.kind == "EXPENSE" }.map { it.effectiveBillingDateEpoch() },
            SummaryBoxType.REMINDERS to upcomingReminders.map { it.dueDateEpoch },
            SummaryBoxType.INVESTMENTS to allInvestmentAccounts.mapNotNull { it.maturityDateEpoch ?: it.createdAt?.toDate()?.time }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = draggingCardType == null,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Executive Net Wealth Hero Card with live dynamic procedural background
        item {
            val heroTheme = remember(prefs.heroBgTheme) { HeroBgTheme.fromKey(prefs.heroBgTheme) }
            val heroMood = remember(netBalance, totalDebtTry) { resolveHeroMood(netBalance, totalDebtTry) }
            val heroAnimated = prefs.heroBgAnimated && prefs.powerSavingMode == PowerSavingMode.OFF
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    HeroDynamicBackground(
                        theme = heroTheme,
                        mood = heroMood,
                        dynamicByDebt = prefs.heroBgDynamicByDebt,
                        animated = heroAnimated,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (isEn) "Net Financial Wealth" else "Net Finansal Varlık",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!isSignedIn) {
                                    Surface(
                                        onClick = { onNavigateTab(4) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.18f),
                                        modifier = Modifier.testTag("hero_guest_mode_chip")
                                    ) {
                                        Text(
                                            text = strings.localModeStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (hiddenCount > 0) {
                                    Surface(
                                        onClick = {
                                            val revealAll = {
                                                activeTx.filter { it.hidden }.forEach { viewModel.forceUnhideTransaction(it.id) }
                                                activeDebts.filter { it.hidden }.forEach { viewModel.forceUnhideDebt(it.id) }
                                            }
                                            if (prefs.hasPin || prefs.biometricEnabled) {
                                                pendingSecurityAction = revealAll
                                            } else {
                                                revealAll()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "$hiddenCount ${strings.hiddenLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.toggleBoxVisibility("HERO_WEALTH") {
                                            pendingSecurityAction = { viewModel.revealBoxAfterAuth("HERO_WEALTH") }
                                        }
                                    },
                                    modifier = Modifier.testTag("hero_wealth_toggle_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (heroWealthHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (heroWealthHidden) (if (isEn) "Show wealth" else "Varlığı göster") else (if (isEn) "Hide wealth" else "Varlığı gizle"),
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (heroWealthHidden || hiddenSummaryBoxCount >= 4) "••••••" else formatAppCurrency(netBalance),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text(
                                        text = if (isEn) "Cash & Checking" else "Nakit & Vadesiz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (heroWealthHidden) "••••••" else formatAppCurrency(liquidBalanceTry),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.13f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text(
                                        text = if (isEn) "Regular Cashflow" else "Düzenli Akış",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (heroWealthHidden) "••••••" else formatAppCurrency(regularIncomeTry - regularExpenseTry),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (budgetAlerts.isNotEmpty()) {
            item(key = "summary_budget_alert_banner") {
                com.example.ui.components.SummaryBudgetAlertBanner(
                    alerts = budgetAlerts,
                    onClick = { onNavigateTab(2) }
                )
            }
        }

        // One-tap Period Reconciliation (Last Month Salary vs. Expenses Offset Summary)
        item {
            val isMasked = "INCOMES" in hiddenBoxes || "EXPENSES" in hiddenBoxes
            val net = lastMonthReconciliation.netBalance
            val badgeColor = if (net >= 0) IncomeGreen else ExpenseRed
            Surface(
                onClick = { showPeriodReconciliation = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("summary_period_reconciliation_card")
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
                            .background(InfoBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Balance,
                            contentDescription = null,
                            tint = InfoBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Period Reconciliation" else "Dönem Bazlı Mahsuplaştırma",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isEn) "Compare last month salary & expenses in 1 tap"
                            else "Geçmiş ay maaş ve harcamaları tek tuşla gör",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isMasked) "••••••" else {
                                val sign = if (net > 0) "+" else ""
                                "$sign${FinanceFormatters.formatCompactMoney(net)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Due / Overdue Quick Status Strip if applicable
        if (dueSummary.overdueCount > 0 || dueSummary.dueTodayCount > 0 || dueSummary.upcomingSoonCount > 0) {
            item {
                val badgeTint = when {
                    dueSummary.overdueCount > 0 -> ExpenseRed
                    dueSummary.dueTodayCount > 0 -> WarningAmber
                    else -> InfoBlue
                }
                StatusPill(
                    text = buildString {
                        if (dueSummary.overdueCount > 0) {
                            append(if (isEn) "${dueSummary.overdueCount} Overdue" else "${dueSummary.overdueCount} Gecikmiş")
                        }
                        if (dueSummary.dueTodayCount > 0) {
                            if (isNotEmpty()) append(" • ")
                            append(if (isEn) "${dueSummary.dueTodayCount} Due Today" else "${dueSummary.dueTodayCount} Bugün Son Gün")
                        }
                        if (dueSummary.upcomingSoonCount > 0) {
                            if (isNotEmpty()) append(" • ")
                            append(if (isEn) "${dueSummary.upcomingSoonCount} Upcoming" else "${dueSummary.upcomingSoonCount} Yaklaşan Vade")
                        }
                    },
                    tint = badgeTint
                )
            }
        }

        // 2-Column Grid of Visible Sleek Fintech Summary Cards
        // Single BoxWithConstraints with keyed children keeps pointerInput alive across row swaps.
        if (visibleCardTypes.isNotEmpty() || draggingOrder != null) {
        item(key = "summary_cards_reorder_grid") {
            val displayCardTypes = draggingOrder ?: visibleCardTypes
            val latestVisibleCards by rememberUpdatedState(visibleCardTypes)
            val gapDp = 8.dp
            val cardHeightDp = 132.dp
            val rowCount = ((displayCardTypes.size + 1) / 2).coerceAtLeast(1)
            val gridHeightDp = cardHeightDp * rowCount + gapDp * (rowCount - 1)
            val menuTapThresholdPx = with(density) { 10.dp.toPx() }

            val latestPinnedKeys by rememberUpdatedState(prefs.pinnedSummaryCards)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeightDp)
                    .pointerInput(Unit) {
                        val gapPxVal = with(density) { gapDp.toPx() }
                        val cardHeightPxVal = with(density) { cardHeightDp.toPx() }
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startPos ->
                                val curOrder = latestVisibleCards
                                val curWidthPx = ((size.width - gapPxVal) / 2f).coerceAtLeast(1f)
                                val sx = curWidthPx + gapPxVal
                                val sy = cardHeightPxVal + gapPxVal
                                val rCount = ((curOrder.size + 1) / 2).coerceAtLeast(1)
                                val col = (startPos.x / sx).toInt().coerceIn(0, 1)
                                val row = (startPos.y / sy).toInt().coerceIn(0, rCount - 1)
                                val hitIdx = row * 2 + col
                                val hitBox = curOrder.getOrNull(hitIdx) ?: return@detectDragGesturesAfterLongPress
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingCardType = hitBox
                                draggingOriginOffset = Offset(col * sx, row * sy)
                                draggingOffset = Offset.Zero
                                draggingTotalMove = 0f
                                draggingOrder = curOrder
                            },
                            onDrag = { change, dragAmount ->
                                val activeBox = draggingCardType ?: return@detectDragGesturesAfterLongPress
                                change.consume()
                                draggingOffset += dragAmount
                                draggingTotalMove += dragAmount.getDistance()
                                val curOrder = draggingOrder ?: latestVisibleCards
                                val curWidthPx = ((size.width - gapPxVal) / 2f).coerceAtLeast(1f)
                                val sx = curWidthPx + gapPxVal
                                val sy = cardHeightPxVal + gapPxVal
                                val rCount = ((curOrder.size + 1) / 2).coerceAtLeast(1)
                                val centerX = draggingOriginOffset.x + draggingOffset.x + curWidthPx / 2f
                                val centerY = draggingOriginOffset.y + draggingOffset.y + cardHeightPxVal / 2f
                                val targetCol = (centerX / sx).toInt().coerceIn(0, 1)
                                val targetRow = (centerY / sy).toInt().coerceIn(0, rCount - 1)
                                val targetIdx = (targetRow * 2 + targetCol).coerceIn(0, curOrder.lastIndex)
                                val fromIdx = curOrder.indexOf(activeBox)
                                if (fromIdx >= 0 && targetIdx != fromIdx) {
                                    val mutable = curOrder.toMutableList()
                                    mutable.add(targetIdx, mutable.removeAt(fromIdx))
                                    draggingOrder = mutable
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                val activeBox = draggingCardType
                                val moved = draggingTotalMove
                                val finalOrder = draggingOrder
                                val beforeOrder = latestVisibleCards
                                val pinned = latestPinnedKeys
                                draggingCardType = null
                                draggingOffset = Offset.Zero
                                draggingOriginOffset = Offset.Zero
                                draggingOrder = null
                                draggingTotalMove = 0f
                                if (activeBox != null) {
                                    if (moved < menuTapThresholdPx) {
                                        cardMenuBox = activeBox
                                    } else if (finalOrder != null && finalOrder != beforeOrder) {
                                        val isDraggedPinned = activeBox.key in pinned
                                        if (!isDraggedPinned && pinned.isNotEmpty() && finalOrder.indexOf(activeBox) < pinned.size) {
                                            viewModel.showMessage(
                                                if (isEn) "Pinned cards stay at the top." else "Sabitlenmiş kartlar en üstte kalır."
                                            )
                                        }
                                        viewModel.setSummaryCardOrder(finalOrder.map { it.key })
                                    }
                                }
                            },
                            onDragCancel = {
                                draggingCardType = null
                                draggingOffset = Offset.Zero
                                draggingOriginOffset = Offset.Zero
                                draggingOrder = null
                                draggingTotalMove = 0f
                            }
                        )
                    }
            ) {
                val gapPx = with(density) { gapDp.toPx() }
                val cardWidthDp = (maxWidth - gapDp) / 2f
                val cardWidthPx = with(density) { cardWidthDp.toPx() }
                val cardHeightPx = with(density) { cardHeightDp.toPx() }
                val strideX = cardWidthPx + gapPx
                val strideY = cardHeightPx + gapPx

                visibleCardTypes.forEach { boxType ->
                    key(boxType) {
                        val slotIndex = displayCardTypes.indexOf(boxType).coerceAtLeast(0)
                        val slotCol = slotIndex % 2
                        val slotRow = slotIndex / 2
                        val targetSlotOffset = IntOffset(
                            x = (slotCol * strideX).roundToInt(),
                            y = (slotRow * strideY).roundToInt()
                        )
                        val isDraggingThis = draggingCardType == boxType
                        val animatedSlotOffset by animateIntOffsetAsState(
                            targetValue = targetSlotOffset,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "summary_card_slot_${boxType.key}"
                        )

                        val isHidden = boxType.key in hiddenBoxes
                        val selection = boxSelections[boxType] ?: SummaryBoxTimeSelection()
                        val periodLabelFull = summarySelectionFullLabel(
                            selection = selection,
                            isEn = isEn,
                            timeZoneId = prefs.timeZoneId,
                            firstDayOfWeek = prefs.firstDayOfWeek
                        )

                        val isCardLocked = boxType.key in prefs.lockedSummaryCards
                        val isCardPinned = boxType.key in prefs.pinnedSummaryCards
                        val liveNumericValue = when (boxType) {
                            SummaryBoxType.DEBTS -> boxDebtTotalTry
                            SummaryBoxType.RECEIVABLES -> boxReceivableTotalTry
                            SummaryBoxType.INCOMES -> boxIncomeTotalTry
                            SummaryBoxType.EXPENSES -> boxExpenseTotalTry
                            SummaryBoxType.REMINDERS -> filteredReminders.size.toDouble()
                            SummaryBoxType.INVESTMENTS -> boxInvestmentsTotalTry
                        }
                        val displayNumericValue = if (isCardLocked) {
                            prefs.lockedSummarySnapshots[boxType.key] ?: liveNumericValue
                        } else {
                            liveNumericValue
                        }
                        val mainText = when (boxType) {
                            SummaryBoxType.REMINDERS -> if (isEn) "${displayNumericValue.toInt()} Pending" else "${displayNumericValue.toInt()} Bekleyen"
                            else -> formatForCard(displayNumericValue, boxType.key)
                        }
                        val subText = when (boxType) {
                            SummaryBoxType.DEBTS -> if (debtSelection.filter == SummaryTimeFilter.ALL) {
                                if (isEn) "${filteredVisibleDebtEntries.size} entries + cards" else "${filteredVisibleDebtEntries.size} kayıt + kartlar"
                            } else {
                                if (isEn) "${filteredVisibleDebtEntries.size} entries • $periodLabelFull" else "${filteredVisibleDebtEntries.size} kayıt • $periodLabelFull"
                            }
                            SummaryBoxType.RECEIVABLES -> if (recSelection.filter == SummaryTimeFilter.ALL) {
                                if (isEn) "${filteredVisibleReceivables.size} receivables" else "${filteredVisibleReceivables.size} alacak"
                            } else {
                                if (isEn) "${filteredVisibleReceivables.size} receivables • $periodLabelFull" else "${filteredVisibleReceivables.size} alacak • $periodLabelFull"
                            }
                            SummaryBoxType.INCOMES -> "${strings.regularLabel}: ${formatForCard(boxRegularIncomeTry, boxType.key)}\n${strings.irregularLabel}: ${formatForCard(boxIrregularIncomeTry, boxType.key)}"
                            SummaryBoxType.EXPENSES -> "${strings.regularLabel}: ${formatForCard(boxRegularExpenseTry, boxType.key)}\n${strings.irregularLabel}: ${formatForCard(boxIrregularExpenseTry, boxType.key)}"
                            SummaryBoxType.REMINDERS -> filteredReminders.firstOrNull()?.title ?: if (isEn) "No upcoming payments" else "Yaklaşan ödeme yok"
                            SummaryBoxType.INVESTMENTS -> if (invSelection.filter == SummaryTimeFilter.ALL) {
                                if (isEn) "${filteredInvestmentAccounts.size} accounts/assets" else "${filteredInvestmentAccounts.size} hesap/varlık"
                            } else {
                                if (isEn) "${filteredInvestmentAccounts.size} items • $periodLabelFull" else "${filteredInvestmentAccounts.size} hesap • $periodLabelFull"
                            }
                        }

                        val customAccent = prefs.summaryCardColors[boxType.key]?.takeIf { it != 0L }?.let { androidx.compose.ui.graphics.Color(it) } ?: boxType.accent
                        val customTitle = prefs.summaryCardTitles[boxType.key]?.takeIf { it.isNotBlank() } ?: boxType.localizedTitle(lang)

                        Box(
                            modifier = Modifier
                                .width(cardWidthDp)
                                .height(cardHeightDp)
                                .offset {
                                    if (isDraggingThis) {
                                        IntOffset(
                                            x = (draggingOriginOffset.x + draggingOffset.x).roundToInt(),
                                            y = (draggingOriginOffset.y + draggingOffset.y).roundToInt()
                                        )
                                    } else {
                                        animatedSlotOffset
                                    }
                                }
                                .zIndex(if (isDraggingThis) 10f else 0f)
                                .graphicsLayer {
                                    if (isDraggingThis) {
                                        scaleX = 1.05f
                                        scaleY = 1.05f
                                        shadowElevation = 20f
                                    }
                                }
                        ) {
                        com.example.ui.components.FintechSurfaceCard(
                            containerColor = if (isHidden) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            borderColor = when {
                                isDraggingThis -> customAccent
                                isCardLocked -> WarningAmber.copy(alpha = 0.7f)
                                isCardPinned -> customAccent.copy(alpha = 0.75f)
                                isHidden -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                else -> customAccent.copy(alpha = 0.30f)
                            },
                            accentColor = if (isHidden) null else customAccent,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    onClick = {
                                        if (!isHidden && draggingCardType == null) {
                                            activePopupSourceBounds = boxBoundsMap[boxType] ?: Rect.Zero
                                            activePopupBox = boxType
                                        }
                                    }
                                )
                                .onGloballyPositioned { coords ->
                                    val loc = IntArray(2)
                                    hostView.rootView.getLocationOnScreen(loc)
                                    boxBoundsMap[boxType] = coords.boundsInWindow().translate(
                                        loc[0].toFloat(),
                                        loc[1].toFloat()
                                    )
                                }
                                .testTag("summary_box_${boxType.key}")
                        ) {
                        val contentAlpha = if (isHidden) 0.52f else 1f
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 8.dp, end = 2.dp, top = 0.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top row: compact contextual time filter bar + Hide/Show eye icon on the right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SummaryCardTimeFilterBar(
                                        boxKey = boxType.key,
                                        selection = selection,
                                        dataEpochs = boxDataEpochs[boxType].orEmpty(),
                                        accentColor = customAccent,
                                        isHidden = isHidden,
                                        isEn = isEn,
                                        timeZoneId = prefs.timeZoneId,
                                        firstDayOfWeek = prefs.firstDayOfWeek,
                                        onSelect = { nextSelection ->
                                            viewModel.updateSummaryBoxTimeSelection(boxType.key, nextSelection)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.toggleBoxVisibility(boxType.key) {
                                            pendingSecurityAction = { viewModel.revealBoxAfterAuth(boxType.key) }
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_hide_${boxType.key}")
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isHidden) strings.showHiddenWidgets else strings.hideLabel,
                                        tint = if (isHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Middle row: Icon + single-line readable title across full card width
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 3.dp, end = 8.dp)
                                    .alpha(contentAlpha)
                            ) {
                                com.example.ui.components.IconMedallion(
                                    icon = boxType.icon,
                                    tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else customAccent,
                                    sizeDp = 24,
                                    iconSizeDp = 13
                                )
                                Text(
                                    text = customTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .padding(start = 3.dp, end = 8.dp)
                                    .alpha(contentAlpha),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = if (isHidden) "••••••" else mainText,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else customAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isHidden) {
                                        if (isEn) "Financial data hidden" else "Finansal içerik gizlendi"
                                    } else subText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        lineHeight = MaterialTheme.typography.labelSmall.fontSize * 1.18f
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = cardMenuBox == boxType,
                        onDismissRequest = { cardMenuBox = null }
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (isCardPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin First" else "Başa Sabitle")) },
                            onClick = { cardMenuBox = null; viewModel.togglePinSummaryCard(boxType.key) }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(
                                    if (isCardLocked) (if (isEn) "Unlock (Live Update)" else "Kilidi Aç (Canlı Güncelle)")
                                    else (if (isEn) "Lock Value (Freeze)" else "Değeri Kilitle (Dondur)")
                                )
                            },
                            onClick = {
                                cardMenuBox = null
                                viewModel.setSummaryCardLocked(boxType.key, !isCardLocked, liveNumericValue)
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (isHidden) (if (isEn) "Show Card" else "Göster") else (if (isEn) "Hide Card" else "Gizle")) },
                            onClick = {
                                cardMenuBox = null
                                viewModel.toggleBoxVisibility(boxType.key) {
                                    pendingSecurityAction = { viewModel.revealBoxAfterAuth(boxType.key) }
                                }
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (isEn) "Card Currency" else "Para Birimi Seç") },
                            onClick = { cardMenuBox = null; currencyDialogBox = boxType }
                        )
                        val curIdx = visibleCardTypes.indexOf(boxType)
                        if (curIdx > 0) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (isEn) "Move Earlier" else "Önceye Taşı") },
                                onClick = {
                                    cardMenuBox = null
                                    val nextOrder = visibleCardTypes.map { it.key }.toMutableList()
                                    nextOrder.add(curIdx - 1, nextOrder.removeAt(curIdx))
                                    viewModel.setSummaryCardOrder(nextOrder)
                                }
                            )
                        }
                        if (curIdx in 0 until visibleCardTypes.lastIndex) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (isEn) "Move Later" else "Sonraya Taşı") },
                                onClick = {
                                    cardMenuBox = null
                                    val nextOrder = visibleCardTypes.map { it.key }.toMutableList()
                                    nextOrder.add(curIdx + 1, nextOrder.removeAt(curIdx))
                                    viewModel.setSummaryCardOrder(nextOrder)
                                }
                            )
                        }
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (isEn) "Settings (Name & Color)" else "Ayarlar (Ad & Renk)") },
                            onClick = { cardMenuBox = null; settingsDialogBox = boxType }
                        )
                    }
                    }
                    }
                }
            }
        }
        }

        // Interactive Monthly Category Breakdown Pie Chart
        item {
            val nowCal = remember(prefs.timeZoneId) {
                java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(prefs.timeZoneId))
            }
            val curYear = nowCal.get(java.util.Calendar.YEAR)
            val curMonth = nowCal.get(java.util.Calendar.MONTH)
            val monthlySlices = remember(visibleTx, pieKindExpense, curYear, curMonth, lang, prefs.timeZoneId, salaryVisible) {
                val targetKind = if (pieKindExpense) "EXPENSE" else "INCOME"
                val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(prefs.timeZoneId))
                visibleTx
                    .filter { tx ->
                        if (tx.kind != targetKind) return@filter false
                        if (!pieKindExpense && !salaryVisible && tx.isSalaryTransaction()) return@filter false
                        c.timeInMillis = if (pieKindExpense) tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
                        c.get(java.util.Calendar.YEAR) == curYear && c.get(java.util.Calendar.MONTH) == curMonth
                    }
                    .groupBy { it.category.ifBlank { if (isEn) "Other" else "Diğer" } }
                    .map { (cat, list) ->
                        val spec = com.example.ui.components.CategoryIconCatalog.resolve(cat)
                        com.example.ui.components.PieSliceItem(
                            label = localizedCategoryName(cat, lang),
                            amount = list.sumOf { it.amountTry },
                            color = spec.color
                        )
                    }
            }
            var pieKindMenuExpanded by remember { mutableStateOf(false) }
            val pieAccent = if (pieKindExpense) ExpenseRed else IncomeGreen
            com.example.ui.components.FintechSurfaceCard(
                accentColor = pieAccent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    com.example.ui.components.InteractiveCategoryPieChart(
                        slices = monthlySlices,
                        currencyFormatter = formatAppCurrency,
                        title = if (isEn) {
                            if (pieKindExpense) "Monthly Expense Breakdown" else "Monthly Income Breakdown"
                        } else {
                            if (pieKindExpense) "Aylık Gider Dağılımı" else "Aylık Gelir Dağılımı"
                        },
                        emptyText = if (isEn) "No transactions for this month yet." else "Bu ay için henüz kayıt yok.",
                        centerSubtitle = if (isEn) "Total" else "Toplam",
                        bottomLeftControl = {
                            Box {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { pieKindMenuExpanded = true }
                                        .testTag("pie_kind_dropdown")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = pieAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, pieAccent.copy(alpha = 0.42f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(pieAccent)
                                            )
                                            Text(
                                                text = if (isEn) {
                                                    if (pieKindExpense) "Expenses" else "Incomes"
                                                } else {
                                                    if (pieKindExpense) "Giderler" else "Gelirler"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = pieAccent,
                                                maxLines = 1
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = if (isEn) "Select type" else "Tür seç",
                                                tint = pieAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                androidx.compose.material3.DropdownMenu(
                                    expanded = pieKindMenuExpanded,
                                    onDismissRequest = { pieKindMenuExpanded = false },
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(ExpenseRed)
                                                )
                                                Text(
                                                    text = if (isEn) "Expenses" else "Giderler",
                                                    fontWeight = if (pieKindExpense) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        },
                                        onClick = {
                                            pieKindExpense = true
                                            pieKindMenuExpanded = false
                                        },
                                        modifier = Modifier.testTag("pie_filter_expense")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(IncomeGreen)
                                                )
                                                Text(
                                                    text = if (isEn) "Incomes" else "Gelirler",
                                                    fontWeight = if (!pieKindExpense) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        },
                                        onClick = {
                                            pieKindExpense = false
                                            pieKindMenuExpanded = false
                                        },
                                        modifier = Modifier.testTag("pie_filter_income")
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }

        // Bottom Trash & Archive Pill Row (opens quick preview dialog with "Sayfaya Git" button)
        item {
            val trashCount = transactions.count { it.deleted } + debts.count { it.deleted } + accounts.count { it.deleted }
            val archiveCount = transactions.count { !it.deleted && it.archived } +
                debts.count { !it.deleted && it.archived } +
                accounts.count { !it.deleted && it.archived }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { previewTrashOrArchiveTab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, ExpenseRed, 0.06f),
                    border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("${strings.trashButtonLabel} ($trashCount)", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    onClick = { previewTrashOrArchiveTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary, 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("${strings.archiveButtonLabel} ($archiveCount)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showPeriodReconciliation) {
        PeriodReconciliationSheet(
            transactions = activeTx,
            accounts = activeAcc,
            timeZoneId = prefs.timeZoneId,
            hideIncomes = "INCOMES" in hiddenBoxes,
            hideExpenses = "EXPENSES" in hiddenBoxes,
            onDismiss = { showPeriodReconciliation = false }
        )
    }

    // Non-fullscreen morphing card detail overlay that expands from & collapses back into the summary tile
    activePopupBox?.let { box ->
        val boxSelection = boxSelections[box] ?: SummaryBoxTimeSelection()
        val boxPeriodLabel = summarySelectionFullLabel(
            selection = boxSelection,
            isEn = isEn,
            timeZoneId = prefs.timeZoneId,
            firstDayOfWeek = prefs.firstDayOfWeek
        )
        val headerSummary = when (box) {
            SummaryBoxType.DEBTS -> FinanceFormatters.formatMoney(boxDebtTotalTry)
            SummaryBoxType.RECEIVABLES -> FinanceFormatters.formatMoney(boxReceivableTotalTry)
            SummaryBoxType.INCOMES -> FinanceFormatters.formatMoney(boxIncomeTotalTry)
            SummaryBoxType.EXPENSES -> FinanceFormatters.formatMoney(boxExpenseTotalTry)
            SummaryBoxType.REMINDERS -> if (isEn) "${filteredReminders.size} Pending Reminders" else "${filteredReminders.size} Bekleyen Hatırlatıcı"
            SummaryBoxType.INVESTMENTS -> FinanceFormatters.formatMoney(boxInvestmentsTotalTry)
        }
        val subtitleWithPeriod = "$boxPeriodLabel • $headerSummary"
        MorphingCardPopup(
            sourceBounds = activePopupSourceBounds,
            title = box.localizedTitle(lang),
            subtitle = subtitleWithPeriod,
            accent = box.accent,
            icon = box.icon,
            onDismiss = { activePopupBox = null }
        ) { requestDismiss ->
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (box) {
                    SummaryBoxType.INCOMES, SummaryBoxType.EXPENSES -> {
                        val list = if (box == SummaryBoxType.INCOMES) {
                            filteredIncomeTx.sortedByDescending { it.effectiveBillingDateEpoch() }
                        } else {
                            filteredExpenseTx.sortedByDescending { it.effectiveBillingDateEpoch() }
                        }
                        if (list.isEmpty()) {
                            item {
                                Text(
                                    if (isEn) "No records found for $boxPeriodLabel." else "Seçili dönemde ($boxPeriodLabel) kayıt bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                        items(list, key = { it.id }) { tx ->
                            var showMenu by remember { mutableStateOf(false) }
                            val billingDateEpoch = tx.effectiveBillingDateEpoch()
                            val dateTag = if (tx.invoiceDateEpoch != null) {
                                if (isEn) "Inv: ${FinanceFormatters.formatDate(billingDateEpoch)}" else "Fatura: ${FinanceFormatters.formatDate(billingDateEpoch)}"
                            } else {
                                FinanceFormatters.formatDate(billingDateEpoch)
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, box.accent, 0.06f),
                                    border = BorderStroke(1.dp, box.accent.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { detailTxTarget = tx },
                                            onLongClick = { showMenu = true }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(tx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = when {
                                                    tx.hidden -> if (isEn) "Amount hidden (excluded from reports)" else "Tutar gizli (raporlardan düşüldü)"
                                                    tx.isSalaryTransaction() && !salaryVisible -> "${localizedCategoryName(tx.category, lang)} • $dateTag • •••••• ₺"
                                                    else -> "${localizedCategoryName(tx.category, lang)} • $dateTag • ${FinanceFormatters.formatMoney(tx.amountTry)}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        CategoryIconBadge(category = tx.category, size = 30.dp)
                                        IconButton(onClick = {
                                            viewModel.toggleHideTransaction(tx) {
                                                pendingSecurityAction = { viewModel.forceUnhideTransaction(tx.id) }
                                            }
                                        }) {
                                            Icon(
                                                if (tx.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (isEn) "Hide / Show entry" else "İşlemi Gizle/Göster",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(strings.editButton) },
                                        onClick = { showMenu = false; editTxTarget = tx }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.archive) },
                                        onClick = { showMenu = false; viewModel.archiveTransaction(tx.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.deleteToTrash) },
                                        onClick = { showMenu = false; viewModel.trashTransaction(tx.id) }
                                    )
                                }
                            }
                        }
                    }
                    SummaryBoxType.DEBTS, SummaryBoxType.RECEIVABLES -> {
                        val list = if (box == SummaryBoxType.RECEIVABLES) {
                            filteredReceivableEntries
                        } else {
                            filteredDebtEntries
                        }
                        if (list.isEmpty()) {
                            item {
                                Text(
                                    if (isEn) "No records found for $boxPeriodLabel." else "Seçili dönemde ($boxPeriodLabel) kayıt bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                        items(list, key = { it.id }) { debt ->
                            var showMenu by remember { mutableStateOf(false) }
                            val liveRate = viewModel.tryRateFor(debt.currency)
                            val quote = viewModel.quoteFor(debt.currency)
                            val autoGroup = LocalAutoGroupNumbers.current
                            val formattedAmount = if (debt.currency == "TRY") {
                                FinanceFormatters.formatMoney(debt.remainingAmount)
                            } else {
                                val qtyText = formatGroupedNumberDisplay(formatEditableDecimal(debt.remainingAmount), autoGroup)
                                "$qtyText ${FinanceFormatters.currencySymbol(debt.currency)} (${FinanceFormatters.formatMoney(debt.remainingAmount * liveRate)})"
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, box.accent, 0.06f),
                                    border = BorderStroke(1.dp, box.accent.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { detailDebtTarget = debt },
                                            onLongClick = { showMenu = true }
                                        )
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text("${debt.personOrBank} • ${debt.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = if (debt.hidden) strings.hiddenLabel else formattedAmount,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = box.accent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            IconButton(onClick = {
                                                viewModel.toggleHideDebt(debt) {
                                                    pendingSecurityAction = { viewModel.forceUnhideDebt(debt.id) }
                                                }
                                            }) {
                                                Icon(
                                                    if (debt.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (isEn) "Hide / Show" else "Gizle/Göster",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (debt.currency != "TRY" && !debt.hidden) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isEn) {
                                                        "Initial: ${FinanceFormatters.formatCompactRate(debt.rateAtBorrowDate)} → ${FinanceFormatters.formatCompactRate(liveRate)} ₺"
                                                    } else {
                                                        "Alış: ${FinanceFormatters.formatCompactRate(debt.rateAtBorrowDate)} → ${FinanceFormatters.formatCompactRate(liveRate)} ₺"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                CompactSparklineChart(
                                                    startRate = debt.rateAtBorrowDate,
                                                    endRate = liveRate,
                                                    series = quote?.weeklySeries.orEmpty(),
                                                    isFavorableWhenUp = debt.direction == "LENT"
                                                )
                                            }
                                        }
                                    }
                                }
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(strings.editButton) },
                                        onClick = { showMenu = false; editDebtTarget = debt }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.archive) },
                                        onClick = { showMenu = false; viewModel.archiveDebt(debt.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.deleteToTrash) },
                                        onClick = { showMenu = false; viewModel.trashDebt(debt.id) }
                                    )
                                }
                            }
                        }
                    }
                    SummaryBoxType.REMINDERS -> {
                        if (filteredReminders.isEmpty()) {
                            item {
                                Text(
                                    if (isEn) "No pending reminders for $boxPeriodLabel." else "Seçili dönemde ($boxPeriodLabel) bekleyen hatırlatıcı yok.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        items(filteredReminders, key = { it.id }) { rem ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, box.accent, 0.06f),
                                border = BorderStroke(1.dp, box.accent.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(FinanceFormatters.formatDateTime(rem.dueDateEpoch), style = MaterialTheme.typography.labelSmall, color = box.accent)
                                    }
                                    Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    SummaryBoxType.INVESTMENTS -> {
                        val inv = filteredInvestmentAccounts
                        if (inv.isEmpty()) {
                            item {
                                Text(
                                    if (isEn) "No investment accounts found for $boxPeriodLabel." else "Seçili dönemde ($boxPeriodLabel) yatırım/vadeli hesap bulunamadı.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        items(inv, key = { it.id }) { acc ->
                            val liveRate = viewModel.tryRateFor(acc.currency)
                            val quote = viewModel.quoteFor(acc.currency)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, box.accent, 0.06f),
                                border = BorderStroke(1.dp, box.accent.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${acc.bankName} - ${acc.accountName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(acc.typeEnum.localizedLabel(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(FinanceFormatters.formatMoney(acc.balance), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = box.accent)
                                    }
                                    if (acc.currency != "TRY" && (acc.entryRate ?: 0.0) > 0.0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) {
                                                    "Entry: ${FinanceFormatters.formatCompactRate(acc.entryRate ?: 1.0)} → ${FinanceFormatters.formatCompactRate(liveRate)} ₺"
                                                } else {
                                                    "Maliyet: ${FinanceFormatters.formatCompactRate(acc.entryRate ?: 1.0)} → ${FinanceFormatters.formatCompactRate(liveRate)} ₺"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            CompactSparklineChart(
                                                startRate = acc.entryRate ?: liveRate,
                                                endRate = liveRate,
                                                series = quote?.weeklySeries.orEmpty(),
                                                isFavorableWhenUp = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                text = if (isEn) "Tip: Swipe down or tap outside to return to summary." else "İpucu: Yukarıdan aşağı çekin veya dış boşluğa dokunarak özet kutusuna dönün.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = requestDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.close)
                }
                Button(
                    onClick = {
                        val tab = box.targetTab
                        requestDismiss()
                        onNavigateTab(tab)
                    },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text(strings.goToAllDetails)
                }
            }
        }
    }

    previewTrashOrArchiveTab?.let { tabIdx ->
        val isTrash = tabIdx == 0
        val pTx = if (isTrash) transactions.filter { it.deleted } else transactions.filter { !it.deleted && it.archived }
        val pDebts = if (isTrash) debts.filter { it.deleted } else debts.filter { !it.deleted && it.archived }
        val pAcc = if (isTrash) accounts.filter { it.deleted } else accounts.filter { !it.deleted && it.archived }
        val pTotal = pTx.size + pDebts.size + pAcc.size
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { previewTrashOrArchiveTab = null },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            PullDownSheetContainer(
                title = if (isTrash) strings.trashButtonLabel else strings.archiveButtonLabel,
                accentColor = if (isTrash) ExpenseRed else MaterialTheme.colorScheme.primary,
                onDismiss = { previewTrashOrArchiveTab = null }
            ) { requestDismiss ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (pTotal == 0) {
                            if (isTrash) (if (isEn) "Trash is currently empty." else "Çöp kutusu şu anda boş.")
                            else (if (isEn) "No archived records found." else "Arşivlenmiş kayıt bulunmuyor.")
                        } else {
                            if (isEn) "$pTotal items (${pTx.size} transactions, ${pDebts.size} debts, ${pAcc.size} accounts)"
                            else "Toplam $pTotal kayıt (${pTx.size} işlem, ${pDebts.size} borç, ${pAcc.size} hesap)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    pTx.take(3).forEach { tx ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tx.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(
                                    if (tx.isSalaryTransaction() && !salaryVisible) "•••••• ₺"
                                    else FinanceFormatters.formatMoney(tx.amountTry),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = requestDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.close)
                        }
                        Button(
                            onClick = {
                                previewTrashOrArchiveTab = null
                                if (isTrash) onOpenTrashPage() else onOpenArchivePage()
                            },
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(if (isEn) "Go to Page" else "Sayfaya Git")
                        }
                    }
                }
            }
        }
    }

    val syncedDetailTx = detailTxTarget?.let { current ->
        transactions.firstOrNull { it.id == current.id && !it.deleted && !it.archived }
    }
    syncedDetailTx?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            accounts = accounts,
            timeZoneId = prefs.timeZoneId,
            onDismiss = { detailTxTarget = null },
            onEdit = {
                detailTxTarget = null
                editTxTarget = tx
            },
            onArchive = {
                viewModel.archiveTransaction(tx.id)
                detailTxTarget = null
            },
            onTrash = {
                viewModel.trashTransaction(tx.id)
                detailTxTarget = null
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

    val syncedDetailDebt = detailDebtTarget?.let { current ->
        debts.firstOrNull { it.id == current.id && !it.deleted && !it.archived }
    }
    syncedDetailDebt?.let { d ->
        DebtDetailDialog(
            debt = d,
            liveQuote = viewModel.quoteFor(d.currency),
            timeZoneId = prefs.timeZoneId,
            accounts = accounts,
            transactions = transactions,
            onDismiss = { detailDebtTarget = null },
            onEdit = {
                detailDebtTarget = null
                editDebtTarget = d
            },
            onArchive = {
                viewModel.archiveDebt(d.id)
                detailDebtTarget = null
            },
            onTrash = {
                viewModel.trashDebt(d.id)
                detailDebtTarget = null
            },
            onPayWithAccount = { sourceId, amount ->
                viewModel.payDebtWithAccount(d, sourceId, amount)
                detailDebtTarget = null
            }
        )
    }

    currencyDialogBox?.let { box ->
        val options = listOf(
            null to (if (isEn) "App Default (${prefs.displayCurrency})" else "Genel Ayar (${prefs.displayCurrency})"),
            "TRY" to "TRY (₺)",
            "USD" to "USD ($)",
            "EUR" to "EUR (€)",
            "GBP" to "GBP (£)",
            "GRAM_ALTIN" to (if (isEn) "Gram Gold (gr)" else "Gram Altın (gr)")
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { currencyDialogBox = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(if (isEn) "${box.localizedTitle(lang)} Currency" else "${box.localizedTitle(lang)} Para Birimi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (code, label) ->
                        val iconCode = code ?: prefs.displayCurrency
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                viewModel.setSummaryCardCurrency(box.key, code)
                                currencyDialogBox = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MarketAssetIcon(
                                    code = iconCode,
                                    shortSymbol = FinanceFormatters.currencySymbol(iconCode),
                                    size = 20.dp
                                )
                                Text(label)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { currencyDialogBox = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    settingsDialogBox?.let { box ->
        val defaultTitle = box.localizedTitle(lang)
        var titleInput by remember(box.key) {
            mutableStateOf(prefs.summaryCardTitles[box.key].orEmpty())
        }
        var selectedColorHex by remember(box.key) {
            mutableStateOf(prefs.summaryCardColors[box.key] ?: 0L)
        }
        val palette = listOf(
            0L to box.accent,
            0xFF2563EB to androidx.compose.ui.graphics.Color(0xFF2563EB),
            0xFF0B6E4F to androidx.compose.ui.graphics.Color(0xFF0B6E4F),
            0xFF10B981 to androidx.compose.ui.graphics.Color(0xFF10B981),
            0xFFDC2626 to androidx.compose.ui.graphics.Color(0xFFDC2626),
            0xFFD97706 to androidx.compose.ui.graphics.Color(0xFFD97706),
            0xFF7C3AED to androidx.compose.ui.graphics.Color(0xFF7C3AED),
            0xFFDB2777 to androidx.compose.ui.graphics.Color(0xFFDB2777),
            0xFF0891B2 to androidx.compose.ui.graphics.Color(0xFF0891B2),
            0xFF475569 to androidx.compose.ui.graphics.Color(0xFF475569)
        )
        AlertDialog(
            onDismissRequest = { settingsDialogBox = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    if (isEn) "${defaultTitle} Settings" else "${defaultTitle} Ayarları",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(if (isEn) "Custom Box Name" else "Kutucuk Adı (Opsiyonel)") },
                        placeholder = { Text(defaultTitle) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("summary_box_custom_title_input")
                    )
                    Text(
                        text = if (isEn) "Box Color" else "Kutucuk Rengi",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.chunked(5).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                            ) {
                                rowItems.forEach { (hex, color) ->
                                    val isChosen = selectedColorHex == hex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (isChosen) 3.dp else 1.dp,
                                                color = if (isChosen) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColorHex = hex }
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = if (isEn) "Selected" else "Seçili",
                                                tint = androidx.compose.ui.graphics.Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            titleInput = ""
                            selectedColorHex = 0L
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (isEn) "Reset to Default" else "Varsayılana Sıfırla")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setSummaryCardCustomization(
                            cardKey = box.key,
                            customTitle = titleInput.trim().takeIf { it.isNotBlank() },
                            colorHex = selectedColorHex.takeIf { it != 0L }
                        )
                        settingsDialogBox = null
                    },
                    modifier = Modifier.testTag("summary_box_settings_save_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsDialogBox = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    editTxTarget?.let { tx ->
        TransactionEditorDialog(
            tx = tx,
            accounts = accounts,
            familyMembers = familyMembers,
            customCategories = prefs.customCategories,
            onAddCustomCategory = { viewModel.addCustomCategory(it) },
            onSave = { updated ->
                viewModel.saveTransaction(updated) { editTxTarget = null }
            },
            onCreateNewTx = { newTx ->
                viewModel.saveTransaction(newTx)
            },
            onDismiss = { editTxTarget = null }
        )
    }

    editDebtTarget?.let { d ->
        DebtEditorDialog(
            debt = d,
            accounts = accounts,
            familyMembers = familyMembers,
            onSave = { updated ->
                viewModel.saveDebt(updated) { editDebtTarget = null }
            },
            onDismiss = { editDebtTarget = null }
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
