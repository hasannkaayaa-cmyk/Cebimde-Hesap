package com.example.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.BugNoteEntry
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.isSalaryTransaction
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Copies plain text using the modern Android ClipboardManager + ClipData API.
 */
fun copyPlainTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun formatBugNotesForShare(bugNotes: List<BugNoteEntry>): String =
    bugNotes.mapIndexed { idx, entry ->
        val status = when {
            entry.archived -> "ARŞİVDE"
            entry.resolved -> "ÇÖZÜLDÜ"
            else -> "BEKLEYEN"
        }
        val screenPart = entry.screenName.takeIf { it.isNotBlank() }?.let { " | Ekran: $it" } ?: ""
        val errPart = entry.errorMessage.takeIf { it.isNotBlank() }?.let { "\n   Hata: $it" } ?: ""
        "${idx + 1}. [${entry.category}] [$status] [${FinanceFormatters.formatDate(entry.createdAtEpoch)}$screenPart] ${entry.text}$errPart"
    }.joinToString("\n")

@Composable
fun BugNotesSheet(
    bugNotes: List<BugNoteEntry>,
    expandOrigin: Offset = Offset(0.5f, 0.5f),
    onAddNote: (text: String, screenName: String) -> Unit,
    onRemoveNote: (String) -> Unit,
    onToggleArchiveNote: (String, Boolean) -> Unit = { _, _ -> },
    onClearNotes: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val accentOrange = Color(0xFFEA580C)
    var newBugText by remember { mutableStateOf("") }
    var newScreenName by remember { mutableStateOf("") }
    var screenDropdownOpen by remember { mutableStateOf(false) }
    val sectionOptions = if (isEn) {
        listOf("Summary", "Expense / Debt", "Income / Budget", "Bank & Cards", "Family", "Report / AI", "Account & Settings", "Notifications", "Quick Add", "Receipt Scanner", "Other")
    } else {
        listOf("Özet", "Gider / Borç", "Gelir / Bütçe", "Banka & Kart", "Aile", "Rapor / YZ", "Hesap & Ayarlar", "Bildirimler", "Hızlı Ekle", "Fiş Tarama", "Diğer")
    }
    val visibleNotes = remember(bugNotes) { bugNotes.filter { !it.archived } }

    PullDownSheetContainer(
        title = if (isEn) "Bug & Note List" else "Hata & Not Listesi",
        expandOrigin = expandOrigin,
        accentColor = accentOrange,
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentOrange.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accentOrange.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = accentOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isEn) {
                            "Save bugs or improvement ideas anytime without leaving your screen."
                        } else {
                            "Karşılaştığınız hataları veya geliştirme notlarını ekrandan çıkmadan anında kaydedin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = newScreenName,
                    onValueChange = { newScreenName = it },
                    label = { Text(if (isEn) "Screen / Section (Optional)" else "Ekran / Bölüm (Opsiyonel)") },
                    placeholder = { Text(if (isEn) "Select or type..." else "Seçin veya yazın...") },
                    trailingIcon = {
                        IconButton(onClick = { screenDropdownOpen = true }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = if (isEn) "Select section" else "Bölüm seç")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quick_bug_screen_input")
                )
                DropdownMenu(
                    expanded = screenDropdownOpen,
                    onDismissRequest = { screenDropdownOpen = false }
                ) {
                    sectionOptions.forEach { sec ->
                        DropdownMenuItem(
                            text = { Text(sec) },
                            onClick = {
                                newScreenName = sec
                                screenDropdownOpen = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = newBugText,
                onValueChange = { newBugText = it },
                label = { Text(if (isEn) "Describe bug or note" else "Hata veya not yazın") },
                placeholder = {
                    Text(
                        if (isEn) "e.g., Card detail screen & what happened..."
                        else "Örn: Kart detayında şu oldu..."
                    )
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_bug_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = newBugText.isNotBlank(),
                    onClick = {
                        onAddNote(newBugText, newScreenName)
                        newBugText = ""
                        newScreenName = ""
                        onShowMessage(if (isEn) "Saved to list." else "Listeye eklendi.")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_bug_note_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isEn) "Add to List" else "Listeye Ekle")
                }

                if (bugNotes.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            copyPlainTextToClipboard(
                                context = context,
                                label = "Cebimde Hesap Hata Listesi",
                                text = formatBugNotesForShare(bugNotes)
                            )
                            onShowMessage(if (isEn) "All notes copied." else "Tüm hata notları kopyalandı.")
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_bug_note_copy_button")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = if (isEn) "Copy all" else "Tümünü kopyala",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Cebimde Hesap - Hata Listesi")
                                putExtra(Intent.EXTRA_TEXT, formatBugNotesForShare(bugNotes))
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        sendIntent,
                                        if (isEn) "Share bug list" else "Hata listesini paylaş"
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_bug_note_share_button")
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = if (isEn) "Share" else "Paylaş",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (bugNotes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) "No saved bugs or notes yet." else "Henüz kayıtlı hata veya not yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "${bugNotes.size} saved note(s)" else "${bugNotes.size} kayıtlı not/hata",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = onClearNotes) {
                        Text(if (isEn) "Clear List" else "Listeyi Temizle", color = ExpenseRed)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleNotes.forEach { entry ->
                        val tint = if (entry.resolved) IncomeGreen else WarningAmber
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.50f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = entry.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            entry.screenName.takeIf { it.isNotBlank() },
                                            FinanceFormatters.formatDate(entry.createdAtEpoch)
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleArchiveNote(entry.id, true) }) {
                                    Icon(
                                        Icons.Rounded.Archive,
                                        contentDescription = if (isEn) "Archive" else "Arşivle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onRemoveNote(entry.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isEn) "Delete note" else "Notu sil",
                                        tint = ExpenseRed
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

private data class ReconciliationPeriod(
    val offsetMonths: Int,
    val year: Int,
    val month: Int,
    val label: String,
    val shortLabel: String
)

private fun buildRecentPeriods(isEn: Boolean, timeZoneId: String, count: Int = 6): List<ReconciliationPeriod> {
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = TimeZone.getTimeZone(timeZoneId)
    val fullFmt = SimpleDateFormat("MMMM yyyy", locale).apply { timeZone = tz }
    val shortFmt = SimpleDateFormat("MMM yy", locale).apply { timeZone = tz }
    return (0 until count).map { offset ->
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -offset)
        }
        ReconciliationPeriod(
            offsetMonths = offset,
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH),
            label = fullFmt.format(cal.time).replaceFirstChar { it.titlecase(locale) },
            shortLabel = shortFmt.format(cal.time).replaceFirstChar { it.titlecase(locale) }
        )
    }
}

data class PeriodReconciliationSnapshot(
    val totalIncome: Double,
    val salaryIncome: Double,
    val otherIncome: Double,
    val totalExpense: Double,
    val paidExpense: Double,
    val pendingExpense: Double,
    val netBalance: Double,
    val incomeCount: Int,
    val expenseCount: Int
)

fun computePeriodReconciliation(
    transactions: List<FinanceTransaction>,
    year: Int,
    month: Int,
    timeZoneId: String
): PeriodReconciliationSnapshot {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz)
    val periodTx = transactions.filter { tx ->
        !tx.deleted && !tx.archived && (tx.kind == "INCOME" || tx.kind == "EXPENSE") && run {
            cal.timeInMillis = if (tx.kind == "EXPENSE") tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
        }
    }
    val incomes = periodTx.filter { it.kind == "INCOME" }
    val expenses = periodTx.filter { it.kind == "EXPENSE" }
    val salaryIncome = incomes.filter { it.isSalaryTransaction() }.sumOf { it.amountTry }
    val totalIncome = incomes.sumOf { it.amountTry }
    val totalExpense = expenses.sumOf { it.amountTry }
    val paidExpense = expenses.filter { it.isPaid }.sumOf { it.amountTry }
    return PeriodReconciliationSnapshot(
        totalIncome = totalIncome,
        salaryIncome = salaryIncome,
        otherIncome = (totalIncome - salaryIncome).coerceAtLeast(0.0),
        totalExpense = totalExpense,
        paidExpense = paidExpense,
        pendingExpense = (totalExpense - paidExpense).coerceAtLeast(0.0),
        netBalance = totalIncome - totalExpense,
        incomeCount = incomes.size,
        expenseCount = expenses.size
    )
}

@Composable
fun PeriodReconciliationSheet(
    transactions: List<FinanceTransaction>,
    accounts: List<BankAccount>,
    timeZoneId: String,
    hideIncomes: Boolean = false,
    hideExpenses: Boolean = false,
    expandOrigin: Offset = Offset(0.5f, 0.35f),
    onDismiss: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val periods = remember(isEn, timeZoneId) { buildRecentPeriods(isEn, timeZoneId, count = 6) }
    // Default to previous month (offset = 1) for immediate past-month salary vs. expense reconciliation
    var selectedOffset by remember { mutableIntStateOf(1) }
    val activePeriod = periods.firstOrNull { it.offsetMonths == selectedOffset } ?: periods.first()

    val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
    val periodTx = remember(transactions, activePeriod, tz) {
        val cal = Calendar.getInstance(tz)
        transactions.filter { tx ->
            !tx.deleted && !tx.archived && (tx.kind == "INCOME" || tx.kind == "EXPENSE") && run {
                cal.timeInMillis = if (tx.kind == "EXPENSE") tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
                cal.get(Calendar.YEAR) == activePeriod.year && cal.get(Calendar.MONTH) == activePeriod.month
            }
        }.sortedByDescending { if (it.kind == "EXPENSE") it.effectiveBillingDateEpoch() else it.paymentDateEpoch }
    }

    val snapshot = remember(transactions, activePeriod, timeZoneId) {
        computePeriodReconciliation(transactions, activePeriod.year, activePeriod.month, timeZoneId)
    }

    val categoryBreakdown = remember(periodTx) {
        periodTx.filter { it.kind == "EXPENSE" }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { (_, list) -> list.sumOf { it.amountTry } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val accountBreakdown = remember(periodTx, accounts) {
        val map = mutableMapOf<String, Pair<Double, Double>>() // label -> (income, expense)
        periodTx.forEach { tx ->
            val acc = tx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
                ?: tx.cardLast4?.takeIf { it.length == 4 }?.let { l4 -> accounts.firstOrNull { it.last4Digits == l4 } }
            val label = acc?.let { "${it.bankName} • ${it.accountName}" }
                ?: if (isEn) "Unassigned / Cash" else "Atanmamış / Nakit"
            val prev = map[label] ?: (0.0 to 0.0)
            map[label] = if (tx.kind == "INCOME") (prev.first + tx.amountTry) to prev.second
            else prev.first to (prev.second + tx.amountTry)
        }
        map.entries.sortedByDescending { it.value.first + it.value.second }
    }

    val salaryVisible = LocalSalaryVisible.current
    val isMasked = hideIncomes || hideExpenses
    val isSalaryHiddenHere = !salaryVisible && snapshot.salaryIncome > 0.0
    val netColor = if (snapshot.netBalance >= 0) IncomeGreen else ExpenseRed
    val expenseRatio = if (snapshot.totalIncome > 0.0) {
        (snapshot.totalExpense / snapshot.totalIncome).toFloat().coerceIn(0f, 1f)
    } else if (snapshot.totalExpense > 0.0) 1f else 0f

    PullDownSheetContainer(
        title = if (isEn) "Period Reconciliation" else "Dönem Bazlı Mahsuplaştırma",
        expandOrigin = expandOrigin,
        accentColor = InfoBlue,
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick month selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                periods.forEach { p ->
                    val selected = p.offsetMonths == selectedOffset
                    FilterChip(
                        selected = selected,
                        onClick = { selectedOffset = p.offsetMonths },
                        label = { Text(p.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InfoBlue.copy(alpha = 0.16f),
                            selectedLabelColor = InfoBlue
                        ),
                        modifier = Modifier.testTag("reconciliation_period_chip_${p.offsetMonths}")
                    )
                }
            }

            // Net Reconciliation Hero Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = netColor.copy(alpha = 0.10f),
                border = BorderStroke(1.2.dp, netColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(netColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Balance,
                                    contentDescription = null,
                                    tint = netColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = activePeriod.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (snapshot.netBalance >= 0) {
                                        if (isEn) "Period Surplus" else "Dönem Artısı (Fazla)"
                                    } else {
                                        if (isEn) "Period Deficit" else "Dönem Açığı (Eksik)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = netColor
                                )
                            }
                        }
                        Text(
                            text = if (isMasked) "•••••• ₺" else {
                                val prefix = if (snapshot.netBalance > 0) "+" else ""
                                "$prefix${FinanceFormatters.formatMoney(snapshot.netBalance)}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = netColor
                        )
                    }

                    if (!isMasked && (snapshot.totalIncome > 0 || snapshot.totalExpense > 0)) {
                        val ratioPct = if (snapshot.totalIncome > 0) {
                            ((snapshot.totalExpense / snapshot.totalIncome) * 100).toInt()
                        } else 100
                        LinearProgressIndicator(
                            progress = { expenseRatio },
                            color = if (ratioPct > 100) ExpenseRed else if (ratioPct > 80) WarningAmber else IncomeGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = if (isEn) {
                                "Expenses used $ratioPct% of period income"
                            } else {
                                "Harcamalar dönem gelirinin %$ratioPct kadarını kullandı"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2-Column Income vs Expense Breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IncomeGreen.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isEn) "Income (${snapshot.incomeCount})" else "Gelir (${snapshot.incomeCount})",
                                style = MaterialTheme.typography.labelMedium,
                                color = IncomeGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (hideIncomes) "•••••• ₺" else FinanceFormatters.formatMoney(snapshot.totalIncome),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hideIncomes || isSalaryHiddenHere) {
                                if (isEn) "Salary: ••••••" else "Maaş: ••••••"
                            } else {
                                if (isEn) "Salary: ${FinanceFormatters.formatCompactMoney(snapshot.salaryIncome)}"
                                else "Maaş: ${FinanceFormatters.formatCompactMoney(snapshot.salaryIncome)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (hideIncomes) "••••••" else {
                                if (isEn) "Other: ${FinanceFormatters.formatCompactMoney(snapshot.otherIncome)}"
                                else "Diğer: ${FinanceFormatters.formatCompactMoney(snapshot.otherIncome)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ExpenseRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isEn) "Expense (${snapshot.expenseCount})" else "Gider (${snapshot.expenseCount})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ExpenseRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (hideExpenses) "•••••• ₺" else FinanceFormatters.formatMoney(snapshot.totalExpense),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (hideExpenses) "••••••" else {
                                if (isEn) "Paid: ${FinanceFormatters.formatCompactMoney(snapshot.paidExpense)}"
                                else "Ödenen: ${FinanceFormatters.formatCompactMoney(snapshot.paidExpense)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (hideExpenses) "••••••" else {
                                if (isEn) "Open: ${FinanceFormatters.formatCompactMoney(snapshot.pendingExpense)}"
                                else "Açık: ${FinanceFormatters.formatCompactMoney(snapshot.pendingExpense)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Account / Card Reconciliation Summary
            if (accountBreakdown.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = InfoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isEn) "By Account / Card" else "Hesap & Kart Bazlı Mahsup",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        accountBreakdown.forEach { (label, pair) ->
                            val accNet = pair.first - pair.second
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (isMasked) "••••••" else {
                                        val p = if (accNet > 0) "+" else ""
                                        "$p${FinanceFormatters.formatMoney(accNet)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (accNet >= 0) IncomeGreen else ExpenseRed
                                )
                            }
                        }
                    }
                }
            }

            // Top Expense Categories
            if (categoryBreakdown.isNotEmpty() && !hideExpenses) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEn) "Top Expense Categories" else "En Yüksek Gider Kategorileri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        categoryBreakdown.forEach { (cat, total) ->
                            val pct = if (snapshot.totalExpense > 0) (total / snapshot.totalExpense).toFloat().coerceIn(0f, 1f) else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(
                                        "${FinanceFormatters.formatMoney(total)} (%${(pct * 100).toInt()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = ExpenseRed.copy(alpha = 0.85f),
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Empty state notice
            if (periodTx.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) "No income or expense records in this period."
                        else "Bu dönem için kayıtlı gelir veya gider bulunmuyor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
