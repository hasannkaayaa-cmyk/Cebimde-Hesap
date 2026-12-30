package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.LineSeriesChart
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MemberStatementDialog(
    member: FamilyMember,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    rateLookup: (String) -> Double,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")

    var periodFilter by remember { mutableIntStateOf(2) } // 0: Bu Ay, 1: Son 6 Ay, 2: Tümü
    var typeFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Gelir, 2: Gider/Fatura, 3: Borç

    val scopedTxs = remember(transactions, periodFilter) {
        val now = Calendar.getInstance()
        val curY = now.get(Calendar.YEAR)
        val curM = now.get(Calendar.MONTH)
        val sixMonthsAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -6) }.timeInMillis

        transactions.filter { tx ->
            !tx.deleted && !tx.archived && !tx.hidden
        }.filter { tx ->
            when (periodFilter) {
                0 -> {
                    val c = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
                    c.get(Calendar.YEAR) == curY && c.get(Calendar.MONTH) == curM
                }
                1 -> tx.paymentDateEpoch >= sixMonthsAgo
                else -> true
            }
        }.sortedByDescending { it.paymentDateEpoch }
    }

    val memberTxs = remember(scopedTxs, member.name) {
        scopedTxs.filter { tx ->
            if (tx.kind == "INCOME") tx.familyMember.equals(member.name, ignoreCase = true)
            else tx.familyMemberExpenseShareTry(member.name) > 0.0
        }
    }

    val memberDebts = remember(debts, member.name) {
        debts.filter { d ->
            !d.deleted && !d.archived && !d.hidden &&
                (d.familyMember.equals(member.name, ignoreCase = true) ||
                    d.personOrBank.equals(member.name, ignoreCase = true))
        }
    }

    val totalIncome = remember(memberTxs) { memberTxs.filter { it.kind == "INCOME" }.sumOf { it.amountTry } }
    val totalExpense = remember(memberTxs, member.name) {
        memberTxs.filter { it.kind == "EXPENSE" }.sumOf { it.familyMemberExpenseShareTry(member.name) }
    }
    val totalDebt = remember(memberDebts) {
        memberDebts.filter { it.direction != "LENT" }.sumOf { it.remainingAmount * rateLookup(it.currency) }
    }

    val categorySlices = remember(memberTxs, member.name, lang) {
        memberTxs.filter { it.kind == "EXPENSE" }
            .map { tx -> tx.category.ifBlank { if (isEn) "Other" else "Diğer" } to tx.familyMemberExpenseShareTry(member.name) }
            .filter { it.second > 0.0 }
            .groupBy { it.first }
            .entries
            .sortedByDescending { (_, list) -> list.sumOf { it.second } }
            .map { (cat, list) ->
                ChartSlice(
                    label = localizedCategoryName(cat, lang),
                    value = list.sumOf { it.second },
                    color = Color.Unspecified
                )
            }
    }

    val monthFormat = remember(lang) { SimpleDateFormat("MMM yy", locale) }
    val monthlyRows = remember(memberTxs, member.name, lang) {
        memberTxs.groupBy { tx ->
            val c = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
            c.get(Calendar.YEAR) * 100 + c.get(Calendar.MONTH)
        }.toSortedMap().entries.map { (_, list) ->
            val label = monthFormat.format(list.first().paymentDateEpoch)
            val inc = list.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
            val exp = list.filter { it.kind == "EXPENSE" }.sumOf { it.familyMemberExpenseShareTry(member.name) }
            Triple(label, inc, exp)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = "${member.name} • ${member.relation}",
            accentColor = InfoBlue,
            onDismiss = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 570.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Summary
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InfoBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = InfoBlue, modifier = Modifier.size(28.dp))
                        Column(Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(member.relation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            text = "${memberTxs.size + memberDebts.size} ${if (isEn) "records" else "kayıt"}",
                            tint = InfoBlue
                        )
                    }
                }

                // KPI Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MemberKpiBox(
                        title = if (isEn) "Income" else "Gelir",
                        value = FinanceFormatters.formatMoney(totalIncome),
                        color = IncomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MemberKpiBox(
                        title = if (isEn) "Expense" else "Gider",
                        value = FinanceFormatters.formatMoney(totalExpense),
                        color = ExpenseRed,
                        modifier = Modifier.weight(1f)
                    )
                    MemberKpiBox(
                        title = if (isEn) "Debt" else "Borç",
                        value = FinanceFormatters.formatMoney(totalDebt),
                        color = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Filters
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = periodFilter == 0, onClick = { periodFilter = 0 }, label = { Text(if (isEn) "This Month" else "Bu Ay") })
                    FilterChip(selected = periodFilter == 1, onClick = { periodFilter = 1 }, label = { Text(if (isEn) "Last 6 Mo" else "Son 6 Ay") })
                    FilterChip(selected = periodFilter == 2, onClick = { periodFilter = 2 }, label = { Text(if (isEn) "All" else "Tümü") })
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = typeFilter == 0, onClick = { typeFilter = 0 }, label = { Text(if (isEn) "All" else "Tümü") })
                    FilterChip(selected = typeFilter == 1, onClick = { typeFilter = 1 }, label = { Text(if (isEn) "Incomes" else "Gelirler") })
                    FilterChip(selected = typeFilter == 2, onClick = { typeFilter = 2 }, label = { Text(if (isEn) "Expenses & Bills" else "Gider & Fatura") })
                    FilterChip(selected = typeFilter == 3, onClick = { typeFilter = 3 }, label = { Text(if (isEn) "Debts" else "Borçlar") })
                }

                // Category Donut Chart
                if (categorySlices.isNotEmpty() && typeFilter in listOf(0, 2)) {
                    ModalSectionCard(accentColor = InfoBlue) {
                        Text(
                            if (isEn) "Spending Category Breakdown" else "Kategori Bazlı Harcama Dağılımı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        CategoryDonutChart(
                            slices = categorySlices,
                            centerTitle = if (isEn) "Spend" else "Harcama",
                            centerValue = FinanceFormatters.formatMoney(totalExpense)
                        )
                    }
                }

                // Monthly Trend Chart + Table
                if (monthlyRows.isNotEmpty()) {
                    ModalSectionCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Text(
                            if (isEn) "Monthly Spending Trend" else "Aylık Harcama Trendi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LineSeriesChart(
                            points = monthlyRows.map { it.first to it.third },
                            lineColor = ExpenseRed,
                            unitSuffix = "₺"
                        )
                        HorizontalDivider()
                        monthlyRows.reversed().forEach { (lbl, inc, exp) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "+${FinanceFormatters.formatMoney(inc)}  /  -${FinanceFormatters.formatMoney(exp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Statement Records
                ModalSectionCard(accentColor = InfoBlue) {
                    Text(
                        if (isEn) "Member Statement Activity" else "Birey Ekstre Hareketleri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val shownTxs = when (typeFilter) {
                        1 -> memberTxs.filter { it.kind == "INCOME" }
                        2 -> memberTxs.filter { it.kind == "EXPENSE" }
                        3 -> emptyList()
                        else -> memberTxs
                    }
                    val shownDebts = if (typeFilter in listOf(0, 3)) memberDebts else emptyList()

                    if (shownTxs.isEmpty() && shownDebts.isEmpty()) {
                        Text(
                            if (isEn) "No transactions or debts tagged for ${member.name}." else "${member.name} adına atanmış hareket veya borç bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        shownTxs.forEach { tx ->
                            val isDirect = tx.familyMember.equals(member.name, ignoreCase = true)
                            val lineSharesForMember = if (tx.kind == "EXPENSE" && !tx.lineItemsJson.isNullOrBlank()) {
                                val scale = if (tx.amount > 0.0) tx.amountTry / tx.amount else 1.0
                                tx.parsedLineItems().flatMap { item ->
                                    item.assignments
                                        .filter { it.memberName.equals(member.name, ignoreCase = true) && it.amount > 0.0 }
                                        .map { share ->
                                            Triple(
                                                "${item.name} (${com.example.ui.components.formatReceiptQty(share.quantity, item.unit)})",
                                                item.vatRate,
                                                share.amount * scale
                                            )
                                        }
                                }
                            } else emptyList()

                            if (tx.kind == "EXPENSE" && !isDirect && lineSharesForMember.isNotEmpty()) {
                                lineSharesForMember.forEach { (itemDesc, vatRt, shareTry) ->
                                    val vatLabel = if (vatRt % 1.0 == 0.0) vatRt.toInt().toString() else "%.2f".format(vatRt).trimEnd('0').trimEnd('.')
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(itemDesc, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${tx.title} ${if (isEn) "receipt" else "fişinden"} • KDV %$vatLabel • ${FinanceFormatters.formatDate(tx.paymentDateEpoch)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfoBlue
                                            )
                                        }
                                        Text(
                                            text = "-${FinanceFormatters.formatMoney(shareTry)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ExpenseRed
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                }
                            } else {
                                val shownAmount = if (tx.kind == "INCOME") tx.amountTry else tx.familyMemberExpenseShareTry(member.name)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${localizedCategoryName(tx.category, lang)} • ${FinanceFormatters.formatDate(tx.paymentDateEpoch)}" +
                                                if (tx.kind == "EXPENSE" && shownAmount < tx.amountTry - 0.01) {
                                                    if (isEn) " • partial share" else " • kısmi pay"
                                                } else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = (if (tx.kind == "INCOME") "+" else "-") + FinanceFormatters.formatMoney(shownAmount),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.kind == "INCOME") IncomeGreen else ExpenseRed
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                        shownDebts.forEach { d ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${d.personOrBank} • ${d.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${d.directionEnum.localizedLabel(lang)} • ${FinanceFormatters.formatDate(d.borrowDateEpoch)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${d.remainingAmount} ${d.currency}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberKpiBox(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
