package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExportManager
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.ExportFormat
import com.example.model.ExportScope
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.ui.components.LocalAutoGroupNumbers
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.formatGroupedNumberDisplay
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.ParliamentBlueBright
import com.example.ui.theme.ParliamentBluePrimary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchSheet(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    searchHistory: List<String>,
    favorites: List<String>,
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    onQuickNavigateTab: (Int) -> Unit,
    onOpenTransactionDetail: (String) -> Unit = {},
    onOpenDebtDetail: (String) -> Unit = {},
    onOpenAccountEdit: (String) -> Unit = {},
    onOpenTrashArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var query by remember { mutableStateOf("") }

    val activeTx = transactions.filter { !it.deleted && !it.archived }
    val activeDebts = debts.filter { !it.deleted && !it.archived }
    val activeAcc = accounts.filter { !it.deleted && !it.archived }

    val trLocale = remember { java.util.Locale("tr", "TR") }
    val q = query.trim().lowercase(trLocale)
    val matchedTx = if (q.isBlank()) emptyList() else activeTx.filter {
        it.title.lowercase(trLocale).contains(q) ||
            it.category.lowercase(trLocale).contains(q) ||
            localizedCategoryName(it.category, lang).lowercase(trLocale).contains(q)
    }
    val matchedDebts = if (q.isBlank()) emptyList() else activeDebts.filter {
        it.title.lowercase(trLocale).contains(q) || it.personOrBank.lowercase(trLocale).contains(q)
    }
    val matchedAcc = if (q.isBlank()) emptyList() else activeAcc.filter {
        it.bankName.lowercase(trLocale).contains(q) || it.accountName.lowercase(trLocale).contains(q)
    }

    PullDownSheetContainer(
        title = if (isEn) "Smart Search & Quick Access" else "Akıllı Arama & Hızlı Erişim",
        expandOrigin = expandOrigin,
        accentColor = InfoBlue,
        onDismiss = onDismiss
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isEn) "Search transactions, debts, cards, category..." else "İşlem, borç, kart, kategori veya kişi ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        val isFav = favorites.any { it.equals(query.trim(), ignoreCase = true) }
                        IconButton(onClick = { viewModel.toggleFavoriteQuery(query) }) {
                            Icon(
                                if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = if (isEn) "Add to Favorites" else "Sık Kullanılanlara Ekle"
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (q.isBlank()) {
                ModalSectionCard(accentColor = InfoBlue) {
                    Text(if (isEn) "Quick Jump Sections" else "Hızlı Erişim Bölümleri", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = { onQuickNavigateTab(0); requestDismiss() }, label = { Text(strings.tabSummary) })
                        AssistChip(onClick = { onQuickNavigateTab(1); requestDismiss() }, label = { Text(if (isEn) "Expenses & VAT" else "Gider & KDV") })
                        AssistChip(onClick = { onQuickNavigateTab(1); requestDismiss() }, label = { Text(if (isEn) "Debt & Loans" else "Borç & Kredi") })
                        AssistChip(onClick = { onQuickNavigateTab(2); requestDismiss() }, label = { Text(if (isEn) "Banks & Cards" else "Banka & Kartlar") })
                        AssistChip(onClick = { onQuickNavigateTab(3); requestDismiss() }, label = { Text(if (isEn) "Annual Report" else "Yıllık Rapor") })
                        AssistChip(onClick = { onOpenTrashArchive(); requestDismiss() }, label = { Text(strings.archiveAndTrash) })
                    }
                }

                ModalSectionCard(accentColor = GoldAccent) {
                    Text(if (isEn) "Favorites" else "Sık Kullanılanlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        favorites.forEach { fav ->
                            AssistChip(
                                onClick = { query = fav; viewModel.addSearchHistory(fav) },
                                leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, Modifier.size(16.dp)) },
                                label = { Text(fav) }
                            )
                        }
                    }
                }

                ModalSectionCard(accentColor = ParliamentBluePrimary) {
                    Text(if (isEn) "Top Highlights" else "Öne Çıkanlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val highlights = activeTx.sortedByDescending { it.amountTry }.take(3)
                    highlights.forEach { tx ->
                        Surface(
                            onClick = {
                                onOpenTransactionDetail(tx.id)
                                requestDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${tx.title} (${localizedCategoryName(tx.category, lang)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(FinanceFormatters.formatMoney(tx.amountTry), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (searchHistory.isNotEmpty()) {
                    ModalSectionCard(accentColor = InfoBlue) {
                        Text(if (isEn) "Search History" else "Arama Geçmişi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            searchHistory.take(6).forEach { h ->
                                AssistChip(
                                    onClick = { query = h },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, Modifier.size(16.dp)) },
                                    label = { Text(h) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matchedTx) { tx ->
                        Card(
                            onClick = {
                                viewModel.addSearchHistory(query)
                                onOpenTransactionDetail(tx.id)
                                requestDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${tx.kindEnum.localizedLabel(lang)} • ${localizedCategoryName(tx.category, lang)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(FinanceFormatters.formatMoney(tx.amountTry), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    items(matchedDebts) { d ->
                        Card(
                            onClick = {
                                viewModel.addSearchHistory(query)
                                onOpenDebtDetail(d.id)
                                requestDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${d.directionEnum.localizedLabel(lang)} • ${d.personOrBank}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${d.remainingAmount} ${d.currency}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    items(matchedAcc) { a ->
                        Card(
                            onClick = {
                                viewModel.addSearchHistory(query)
                                onOpenAccountEdit(a.id)
                                requestDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${a.bankName} - ${a.accountName}", style = MaterialTheme.typography.titleSmall)
                                    Text(a.typeEnum.localizedLabel(lang), style = MaterialTheme.typography.bodySmall)
                                }
                                Text(FinanceFormatters.formatMoney(a.balance), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    if (matchedTx.isEmpty() && matchedDebts.isEmpty() && matchedAcc.isEmpty()) {
                        item {
                            Text(
                                if (isEn) "No matching records found for '$query'." else "'$query' için eşleşen kayıt bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class CalcMode(val title: String, val titleEn: String, val icon: ImageVector, val tag: String) {
    STANDARD("Hesaplayıcı", "Calculator", Icons.Rounded.Calculate, "calc_tab_standard"),
    LOAN("Kredi / Taksit", "Loan / EMI", Icons.Rounded.CreditScore, "calc_tab_loan"),
    VAT_PROFIT("KDV & Kâr", "VAT & Margin", Icons.Rounded.Percent, "calc_tab_vat");

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.EN) titleEn else title
}

private data class CalcHistoryItem(
    val expression: String,
    val resultRaw: String,
    val resultFormatted: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorSheet(
    usdRate: Double,
    eurRate: Double,
    gramGoldRate: Double,
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val autoGroup = LocalAutoGroupNumbers.current
    val context = LocalContext.current
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    var activeMode by remember { mutableStateOf(CalcMode.STANDARD) }
    var copiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1_800L)
            copiedNotice = false
        }
    }

    val calcTeal = Color(0xFF0D9488)
    PullDownSheetContainer(
        title = if (isEn) "Financial Calculator Pro" else "Gelişmiş Finansal Hesap Makinesi",
        expandOrigin = expandOrigin,
        accentColor = calcTeal,
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Segmented Calculator Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalcMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    Surface(
                        onClick = { activeMode = mode },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) calcTeal else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) calcTeal else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(mode.tag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = mode.localizedTitle(lang),
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mode.localizedTitle(lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (activeMode) {
                CalcMode.STANDARD -> StandardFinancialCalculatorTab(
                    usdRate = usdRate,
                    eurRate = eurRate,
                    gramGoldRate = gramGoldRate,
                    autoGroup = autoGroup,
                    calcTeal = calcTeal,
                    copiedNotice = copiedNotice,
                    onCopyValue = { formatted ->
                        copyPlainTextToClipboard(context, "Hesap Makinesi", formatted)
                        copiedNotice = true
                    }
                )
                CalcMode.LOAN -> LoanAmortizationCalculatorTab(
                    autoGroup = autoGroup,
                    numberTransformation = numberTransformation,
                    calcTeal = calcTeal
                )
                CalcMode.VAT_PROFIT -> VatAndMarginCalculatorTab(
                    autoGroup = autoGroup,
                    numberTransformation = numberTransformation,
                    calcTeal = calcTeal
                )
            }
        }
    }
}

@Composable
private fun StandardFinancialCalculatorTab(
    usdRate: Double,
    eurRate: Double,
    gramGoldRate: Double,
    autoGroup: Boolean,
    calcTeal: Color,
    copiedNotice: Boolean,
    onCopyValue: (String) -> Unit
) {
    var displayRaw by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<Char?>(null) }
    var leftVal by remember { mutableDoubleStateOf(0.0) }
    var memoryVal by remember { mutableDoubleStateOf(0.0) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<CalcHistoryItem>() }

    fun currentVal(): Double = parseLocalizedDouble(displayRaw) ?: 0.0

    fun formatResultRaw(value: Double): String {
        val plain = formatEditableDecimal(value, maxDecimals = 2)
        return plain.ifBlank { "0" }
    }

    fun recordHistory(expr: String, resRaw: String) {
        val formatted = formatGroupedNumberDisplay(resRaw, autoGroup)
        history.add(0, CalcHistoryItem(expr, resRaw, formatted))
        if (history.size > 8) history.removeAt(history.lastIndex)
    }

    fun applyPending(recordToHistory: Boolean = false) {
        val right = currentVal()
        val op = pendingOp
        val res = when (op) {
            '+' -> leftVal + right
            '-' -> leftVal - right
            '×' -> leftVal * right
            '÷' -> if (right != 0.0) leftVal / right else 0.0
            else -> right
        }
        val resRaw = formatResultRaw(res)
        if (recordToHistory && op != null) {
            val lStr = formatGroupedNumberDisplay(formatResultRaw(leftVal), autoGroup)
            val rStr = formatGroupedNumberDisplay(formatResultRaw(right), autoGroup)
            recordHistory("$lStr $op $rStr", resRaw)
        }
        leftVal = res
        displayRaw = resRaw
    }

    fun pressDigit(d: String) {
        if (resetOnNextDigit || displayRaw == "0") {
            displayRaw = when (d) {
                "," -> "0,"
                "000" -> "0"
                else -> d
            }
            resetOnNextDigit = false
        } else {
            if (d == "," && displayRaw.contains(",")) return
            if (displayRaw.length >= 16) return
            displayRaw += d
        }
    }

    fun pressOp(op: Char) {
        if (pendingOp != null && !resetOnNextDigit) {
            applyPending(recordToHistory = false)
        } else {
            leftVal = currentVal()
        }
        pendingOp = op
        resetOnNextDigit = true
    }

    fun applyPercent() {
        val cur = currentVal()
        val res = if (pendingOp != null) leftVal * (cur / 100.0) else cur / 100.0
        displayRaw = formatResultRaw(res)
    }

    val formattedDisplay = formatGroupedNumberDisplay(displayRaw, autoGroup)
    val numericVal = currentVal()

    // Elevated Display Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, calcTeal.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        ParliamentBluePrimary.copy(alpha = 0.18f),
                        calcTeal.copy(alpha = 0.16f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    history.forEach { h ->
                        Surface(
                            onClick = {
                                displayRaw = h.resultRaw
                                resetOnNextDigit = true
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, calcTeal.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "${h.expression} = ${h.resultFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (memoryVal != 0.0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldAccent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "M: ${formatGroupedNumberDisplay(formatResultRaw(memoryVal), autoGroup)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = pendingOp?.let {
                            "${formatGroupedNumberDisplay(formatResultRaw(leftVal), autoGroup)} $it"
                        } ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isEn = LocalAppLanguage.current == AppLanguage.EN
                    if (copiedNotice) {
                        Text(
                            text = if (isEn) "Copied" else "Kopyalandı",
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { onCopyValue(formattedDisplay) }) {
                        Icon(
                            imageVector = if (copiedNotice) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = if (isEn) "Copy Result" else "Sonucu Kopyala",
                            tint = if (copiedNotice) IncomeGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = formattedDisplay,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = when {
                        formattedDisplay.length > 16 -> 24.sp
                        formattedDisplay.length > 12 -> 28.sp
                        else -> 34.sp
                    },
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "≈ ${"%,.2f".format(numericVal / usdRate.coerceAtLeast(1.0))} $  •  ${"%,.2f".format(numericVal / eurRate.coerceAtLeast(1.0))} €  •  ${"%,.2f".format(numericVal / gramGoldRate.coerceAtLeast(1.0))} gr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Memory & Quick VAT Strip
    val isEnStrip = LocalAppLanguage.current == AppLanguage.EN
    val vatSuffix = if (isEnStrip) "VAT" else "KDV"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val quickChips = listOf(
            "MC" to { memoryVal = 0.0 },
            "MR" to {
                displayRaw = formatResultRaw(memoryVal)
                resetOnNextDigit = true
            },
            "M+" to {
                memoryVal += currentVal()
                resetOnNextDigit = true
            },
            "M-" to {
                memoryVal -= currentVal()
                resetOnNextDigit = true
            },
            "+1% $vatSuffix" to {
                val res = currentVal() * 1.01
                val resRaw = formatResultRaw(res)
                recordHistory("${formattedDisplay} +%1", resRaw)
                displayRaw = resRaw
                resetOnNextDigit = true
            },
            "+10% $vatSuffix" to {
                val res = currentVal() * 1.10
                val resRaw = formatResultRaw(res)
                recordHistory("${formattedDisplay} +%10", resRaw)
                displayRaw = resRaw
                resetOnNextDigit = true
            },
            "+20% $vatSuffix" to {
                val res = currentVal() * 1.20
                val resRaw = formatResultRaw(res)
                recordHistory("${formattedDisplay} +%20", resRaw)
                displayRaw = resRaw
                resetOnNextDigit = true
            },
            (if (isEnStrip) "Split VAT" else "KDV Ayır") to {
                val res = currentVal() / 1.20
                val resRaw = formatResultRaw(res)
                recordHistory("${formattedDisplay} ÷1,20", resRaw)
                displayRaw = resRaw
                resetOnNextDigit = true
            }
        )
        quickChips.forEach { (label, action) ->
            AssistChip(onClick = action, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
        }
    }

    // Color-coded modern keypad
    val keypadRows = listOf(
        listOf("AC", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("000", "0", ",", "=")
    )
    keypadRows.forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row.forEach { key ->
                val containerColor = when (key) {
                    "AC" -> ExpenseRed.copy(alpha = 0.88f)
                    "⌫" -> WarningAmber.copy(alpha = 0.88f)
                    "%" -> calcTeal.copy(alpha = 0.22f)
                    "÷", "×", "-", "+" -> ParliamentBlueBright
                    "=" -> calcTeal
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val contentColor = when (key) {
                    "AC", "⌫", "÷", "×", "-", "+", "=" -> Color.White
                    "%" -> calcTeal
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Button(
                    onClick = {
                        when (key) {
                            "AC" -> {
                                displayRaw = "0"
                                leftVal = 0.0
                                pendingOp = null
                                resetOnNextDigit = false
                            }
                            "⌫" -> {
                                displayRaw = if (displayRaw.length > 1) displayRaw.dropLast(1) else "0"
                            }
                            "%" -> applyPercent()
                            "÷", "×", "-", "+" -> pressOp(key[0])
                            "=" -> {
                                applyPending(recordToHistory = true)
                                pendingOp = null
                                resetOnNextDigit = true
                            }
                            else -> pressDigit(key)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = containerColor,
                        contentColor = contentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (key == "⌫") {
                        Icon(Icons.Rounded.Backspace, contentDescription = "Sil", modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = key,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (key in listOf("÷", "×", "-", "+", "=", "AC", "%")) FontWeight.Bold else FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanAmortizationCalculatorTab(
    autoGroup: Boolean,
    numberTransformation: androidx.compose.ui.text.input.VisualTransformation,
    calcTeal: Color
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var principalStr by remember { mutableStateOf("100000") }
    var monthsStr by remember { mutableStateOf("12") }
    var monthlyRateStr by remember { mutableStateOf("3,89") }
    var includeTaxBsmvKkdf by remember { mutableStateOf(true) }

    val principal = parseLocalizedDouble(principalStr) ?: 0.0
    val months = (monthsStr.toIntOrNull() ?: 12).coerceIn(1, 360)
    val baseRate = (parseLocalizedDouble(monthlyRateStr) ?: 0.0).coerceAtLeast(0.0)
    val effectiveMonthlyRatePct = if (includeTaxBsmvKkdf) baseRate * 1.30 else baseRate
    val r = effectiveMonthlyRatePct / 100.0

    val monthlyInstallment = if (principal <= 0.0) {
        0.0
    } else if (r == 0.0) {
        principal / months
    } else {
        val factor = (1.0 + r).pow(months)
        principal * (r * factor) / (factor - 1.0)
    }
    val totalPayment = monthlyInstallment * months
    val totalInterest = (totalPayment - principal).coerceAtLeast(0.0)
    val principalRatio = if (totalPayment > 0.0) (principal / totalPayment).toFloat().coerceIn(0f, 1f) else 1f

    OutlinedTextField(
        value = principalStr,
        onValueChange = { principalStr = sanitizeDecimalInput(it) },
        label = { Text(if (isEn) "Loan Amount / Principal (TRY)" else "Kredi Tutarı / Anapara (TL)") },
        visualTransformation = numberTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(3, 6, 12, 24, 36).forEach { m ->
            FilterChip(
                selected = monthsStr == m.toString(),
                onClick = { monthsStr = m.toString() },
                label = { Text("$m ${if (isEn) "mo" else "Ay"}") }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = monthsStr,
            onValueChange = { monthsStr = it.filter { c -> c.isDigit() }.take(3) },
            label = { Text(if (isEn) "Term (Months)" else "Vade (Ay)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = monthlyRateStr,
            onValueChange = { monthlyRateStr = sanitizeDecimalInput(it) },
            label = { Text(if (isEn) "Monthly Rate (%)" else "Aylık Faiz (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (isEn) "Include KKDF + BSMV Taxes (+30%)" else "KKDF + BSMV Vergisi Dahil (%30)", style = MaterialTheme.typography.bodySmall)
        Switch(checked = includeTaxBsmvKkdf, onCheckedChange = { includeTaxBsmvKkdf = it })
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = calcTeal.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, calcTeal.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isEn) "Monthly Installment" else "Aylık Taksit", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = FinanceFormatters.formatMoney(monthlyInstallment),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = calcTeal
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isEn) "Total Repayment" else "Toplam Geri Ödeme", style = MaterialTheme.typography.bodyMedium)
                Text(FinanceFormatters.formatMoney(totalPayment), fontWeight = FontWeight.SemiBold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isEn) "Total Interest & Tax" else "Toplam Faiz & Vergi", style = MaterialTheme.typography.bodyMedium)
                Text(FinanceFormatters.formatMoney(totalInterest), color = ExpenseRed, fontWeight = FontWeight.SemiBold)
            }
            if (includeTaxBsmvKkdf) {
                Text(
                    text = "${if (isEn) "Effective monthly cost rate" else "Etkin aylık maliyet oranı"}: ${formatGroupedNumberDisplay(formatEditableDecimal(effectiveMonthlyRatePct, 2), autoGroup)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Visual Principal vs Interest Split Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ExpenseRed.copy(alpha = 0.78f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(principalRatio)
                        .fillMaxHeight()
                        .background(IncomeGreen)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${if (isEn) "Principal" else "Anapara"} (${(principalRatio * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                Text("${if (isEn) "Interest" else "Faiz"} (${(100 - (principalRatio * 100).toInt()).coerceAtLeast(0)}%)", style = MaterialTheme.typography.labelSmall, color = ExpenseRed)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VatAndMarginCalculatorTab(
    autoGroup: Boolean,
    numberTransformation: androidx.compose.ui.text.input.VisualTransformation,
    calcTeal: Color
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var baseStr by remember { mutableStateOf("10000") }
    var vatStr by remember { mutableStateOf("20") }
    var isVatIncluded by remember { mutableStateOf(false) }
    var discountOrProfitStr by remember { mutableStateOf("0") }
    var isProfitMode by remember { mutableStateOf(false) }

    val inputVal = parseLocalizedDouble(baseStr) ?: 0.0
    val vatPct = (parseLocalizedDouble(vatStr) ?: 0.0).coerceIn(0.0, 100.0)
    val modPct = (parseLocalizedDouble(discountOrProfitStr) ?: 0.0).coerceIn(0.0, 500.0)

    val netAmount = if (isVatIncluded) inputVal / (1.0 + vatPct / 100.0) else inputVal
    val vatAmount = netAmount * (vatPct / 100.0)
    val grossAmount = netAmount + vatAmount
    val adjustedGross = if (isProfitMode) {
        grossAmount * (1.0 + modPct / 100.0)
    } else {
        grossAmount * (1.0 - modPct.coerceAtMost(100.0) / 100.0)
    }

    OutlinedTextField(
        value = baseStr,
        onValueChange = { baseStr = sanitizeDecimalInput(it) },
        label = {
            Text(
                if (isVatIncluded) (if (isEn) "Amount Incl. VAT (TRY)" else "KDV Dahil Tutar (TL)")
                else (if (isEn) "Amount Excl. VAT (TRY)" else "KDV Hariç Tutar (TL)")
            )
        },
        visualTransformation = numberTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isVatIncluded,
            onClick = { isVatIncluded = false },
            label = { Text(if (isEn) "Excl. → Incl. VAT" else "KDV Hariç → Dahil") }
        )
        FilterChip(
            selected = isVatIncluded,
            onClick = { isVatIncluded = true },
            label = { Text(if (isEn) "Incl. → Excl. VAT" else "KDV Dahil → Hariç") }
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("1", "10", "20").forEach { r ->
            FilterChip(
                selected = vatStr == r,
                onClick = { vatStr = r },
                label = { Text("$r% ${if (isEn) "VAT" else "KDV"}") }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = vatStr,
            onValueChange = { vatStr = sanitizeDecimalInput(it) },
            label = { Text(if (isEn) "VAT Rate (%)" else "KDV Oranı (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = discountOrProfitStr,
            onValueChange = { discountOrProfitStr = sanitizeDecimalInput(it) },
            label = {
                Text(
                    if (isProfitMode) (if (isEn) "Profit Margin (%)" else "Kâr Marjı (%)")
                    else (if (isEn) "Discount (%)" else "İndirim (%)")
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isProfitMode,
            onClick = { isProfitMode = false },
            label = { Text(if (isEn) "Apply Discount" else "İndirim Hesapla") }
        )
        FilterChip(
            selected = isProfitMode,
            onClick = { isProfitMode = true },
            label = { Text(if (isEn) "Add Profit Margin" else "Kâr Marjı Ekle") }
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, calcTeal.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isEn) "Base Amount (Excl. VAT)" else "Matrah (KDV Hariç)", style = MaterialTheme.typography.bodyMedium)
                Text(FinanceFormatters.formatMoney(netAmount), fontWeight = FontWeight.SemiBold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${if (isEn) "VAT Amount" else "KDV Tutarı"} (${formatGroupedNumberDisplay(formatEditableDecimal(vatPct), autoGroup)}%)", style = MaterialTheme.typography.bodyMedium)
                Text(FinanceFormatters.formatMoney(vatAmount), color = WarningAmber, fontWeight = FontWeight.SemiBold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isEn) "Grand Total (Incl. VAT)" else "Genel Toplam (KDV Dahil)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(FinanceFormatters.formatMoney(grossAmount), color = calcTeal, fontWeight = FontWeight.Bold)
            }
            if (modPct > 0.0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (isProfitMode) {
                            "${if (isEn) "Price with Profit" else "Kârlı Satış Fiyatı"} (+${modPct.toInt()}%)"
                        } else {
                            "${if (isEn) "Discounted Price" else "İndirimli Fiyat"} (-${modPct.toInt()}%)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FinanceFormatters.formatMoney(adjustedGross),
                        color = if (isProfitMode) IncomeGreen else InfoBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportSheet(
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    storageTreeUri: String = "",
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedScope by remember { mutableStateOf(ExportScope.ALL) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }

    PullDownSheetContainer(
        title = if (isEn) "Export Reports & Data" else "Rapor & Veri Dışa Aktar",
        expandOrigin = expandOrigin,
        accentColor = GoldAccent,
        onDismiss = onDismiss
    ) { requestDismiss ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ModalSectionCard(accentColor = GoldAccent) {
                ModalLabeledField(if (isEn) "Content Scope" else "Dışa Aktarılacak İçerik") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportScope.entries.forEach { sc ->
                            FilterChip(
                                selected = selectedScope == sc,
                                onClick = { selectedScope = sc },
                                label = { Text(sc.localizedLabel(lang)) }
                            )
                        }
                    }
                }

                ModalLabeledField(if (isEn) "File Format" else "Dosya Formatı") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = selectedFormat == fmt,
                                onClick = { selectedFormat = fmt },
                                label = { Text(fmt.localizedLabel(lang)) }
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldAccent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (selectedFormat == ExportFormat.PDF) {
                        if (isEn) "PDF output includes summary metrics, color comparison charts, and all transaction tables."
                        else "PDF çıktısı özet metrikleri, renkli karşılaştırma grafiğini ve tüm kayıt tablosunu içerir."
                    } else {
                        if (isEn) "Excel (.xls) output generates structured rows and columns ready for spreadsheet apps."
                        else "Excel (.xls) çıktısı tüm satırları düzenli sütunlar halinde tablo uygulamalarında açılmaya hazır oluşturur."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Button(
                enabled = !isExporting,
                onClick = {
                    isExporting = true
                    scope.launch {
                        val res = ExportManager.generateAndShare(
                            context = context,
                            scope = selectedScope,
                            format = selectedFormat,
                            transactions = transactions,
                            debts = debts,
                            accounts = accounts,
                            storageTreeUri = storageTreeUri
                        )
                        isExporting = false
                        res.onSuccess { uri ->
                            ExportManager.launchShareIntent(context, uri, selectedFormat, selectedScope)
                            requestDismiss()
                        }.onFailure { err ->
                            onMessage("${if (isEn) "Export error" else "Dışa aktarma hatası"}: ${err.localizedMessage}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (isEn) "Generate & Share / Save" else "Oluştur ve Paylaş / Kaydet")
                }
            }
        }
    }
}
