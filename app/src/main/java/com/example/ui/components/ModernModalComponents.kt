package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtDueStatus
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.isSalaryTransaction
import com.example.model.MarketQuote
import com.example.model.ReminderItem
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber

/**
 * Exterior label wrapper placed ABOVE form fields for clean, modern readability.
 */
@Composable
fun ModalLabeledField(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
fun ModalSectionCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Frozen read-only Transaction Detail Modal shown when tapping any Expense or Income row.
 * Displays full non-editable details and provides Edit, Delete, Archive, Hide/Show, and
 * utility/bill actions at the bottom.
 */
@Composable
fun TransactionDetailDialog(
    tx: FinanceTransaction,
    accounts: List<BankAccount>,
    timeZoneId: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    onToggleHide: () -> Unit,
    onOpenUtilityHistory: (() -> Unit)? = null,
    onEnterVariableBill: (() -> Unit)? = null,
    onEndContract: (() -> Unit)? = null,
    familyMembers: List<com.example.model.FamilyMember> = emptyList(),
    onUpdateLineItems: ((List<com.example.model.ReceiptLineItem>) -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val isExpense = tx.kind == "EXPENSE"
    val isIncome = tx.kind == "INCOME"
    val isTransfer = tx.kind == "TRANSFER"
    val isSalary = tx.isSalaryTransaction() && !LocalSalaryVisible.current
    val accent = when {
        isExpense -> ExpenseRed
        isIncome -> IncomeGreen
        else -> InfoBlue
    }
    val isUtility = isExpense && tx.regular && (
        UtilityBrandCatalog.isUtilityCategory(tx.category) || !tx.utilityProvider.isNullOrBlank()
        )
    val linkedAcc = tx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        ?: tx.cardLast4?.let { l4 -> accounts.firstOrNull { it.last4Digits == l4 } }
    val targetAcc = tx.targetAccountId?.let { id -> accounts.firstOrNull { it.id == id } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = tx.title.ifBlank { localizedCategoryName(tx.category, lang) },
            accentColor = accent,
            onDismiss = onDismiss
        ) { requestDismiss ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Frozen Amount & Category Header
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.36f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isUtility && !tx.utilityProvider.isNullOrBlank()) {
                                UtilityBrandBadge(
                                    provider = tx.utilityProvider,
                                    category = tx.category,
                                    size = 40.dp
                                )
                            } else {
                                CategoryIconBadge(category = tx.category, size = 40.dp)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = localizedCategoryName(tx.category, lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = when {
                                            isExpense -> if (isEn) "Expense" else "Gider"
                                            isTransfer -> if (isEn) "Transfer" else "Aktarım"
                                            else -> if (isEn) "Income" else "Gelir"
                                        },
                                        tint = accent
                                    )
                                    StatusPill(
                                        text = if (tx.regular) strings.regularLabel else strings.irregularLabel,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    if (tx.autoPay) {
                                        StatusPill(
                                            text = if (isEn) "Auto-Pay" else "Otomatik",
                                            tint = InfoBlue
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = when {
                                tx.hidden -> strings.hiddenLabel
                                isSalary -> if (isEn) "•••••• ₺ (Salary Protected)" else "•••••• ₺ (Maaş bölümünde gizli)"
                                else -> {
                                    val sign = if (isIncome) "+" else ""
                                    "$sign${FinanceFormatters.formatMoney(tx.amountTry)}"
                                }
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )

                        if (!tx.hidden && !isSalary && (tx.currency != "TRY" || (isExpense && tx.vatRate > 0.0))) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (tx.currency != "TRY") {
                                    Text(
                                        text = "${tx.amount} ${tx.currency}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Spacer(Modifier.width(1.dp))
                                }
                                if (isExpense && tx.vatRate > 0.0) {
                                    Text(
                                        text = "${if (isEn) "VAT" else "KDV"} %${FinanceFormatters.formatVatRate(tx.vatRate)} (${FinanceFormatters.formatMoney(tx.vatAmount)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2 Date Tiles (Record Date & Payment Date)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (isExpense) (if (isEn) "Issue Date" else "Kesilme Tarihi")
                                    else (if (isEn) "Record Date" else "Kayıt Tarihi"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = FinanceFormatters.formatDate(tx.effectiveBillingDateEpoch(), timeZoneId),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(14.dp), tint = accent)
                                Text(if (isEn) "Payment Date" else "Ödeme Tarihi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = FinanceFormatters.formatDate(tx.paymentDateEpoch, timeZoneId) +
                                    (tx.invoiceTime?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }

                // Read-Only Structured Details Card
                val detailRows = buildList<Pair<String, String>> {
                    if (linkedAcc != null) {
                        val label = when {
                            isTransfer -> if (isEn) "Source Account" else "Kaynak Hesap"
                            isExpense -> if (isEn) "Paid Account / Card" else "Ödenen Hesap / Kart"
                            else -> if (isEn) "Deposit Account" else "Yatırılan Hesap"
                        }
                        add(label to ("${linkedAcc.bankName} • ${linkedAcc.accountName}" + (linkedAcc.last4Digits?.let { " *$it" } ?: "")))
                    } else if (!tx.cardLast4.isNullOrBlank()) {
                        add((if (isEn) "Card" else "Kart") to "*${tx.cardLast4}")
                    }
                    if (isTransfer && targetAcc != null) {
                        add((if (isEn) "Target Account" else "Hedef Hesap") to ("${targetAcc.bankName} • ${targetAcc.accountName}" + (targetAcc.last4Digits?.let { " *$it" } ?: "")))
                    }
                    if (tx.regular && tx.dueDay != null) {
                        add((if (isEn) "Monthly Day" else "Aylık Ödeme Günü") to (if (isEn) "Day ${tx.dueDay}" else "Her ayın ${tx.dueDay}. günü"))
                    }
                    tx.utilityProvider?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Provider" else "Kurum") to it)
                    }
                    tx.consumptionAmount?.takeIf { it > 0.0 }?.let { cons ->
                        add((if (isEn) "Consumption" else "Tüketim") to "${"%.1f".format(cons)} ${tx.consumptionUnit.orEmpty()}".trim())
                    }
                    tx.readingDays?.takeIf { it > 0 }?.let { days ->
                        add((if (isEn) "Billing Days" else "Okuma Süresi") to (if (isEn) "$days days" else "$days gün"))
                    }
                    tx.invoiceNo?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Invoice / Receipt No" else "Fatura / Fiş No") to it)
                    }
                    tx.contractNo?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Contract No" else "Sözleşme No") to it)
                    }
                    tx.installationNo?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Meter / Sub No" else "Tesisat / Abone No") to it)
                    }
                    tx.tenantName?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Tenant" else "Kiracı") to it)
                    }
                    if (tx.rentRaiseMonth != null && tx.rentRaiseDay != null) {
                        add((if (isEn) "Rent Raise Date" else "Kira Artış Tarihi") to "${tx.rentRaiseDay}.${tx.rentRaiseMonth}")
                    }
                    tx.recipient?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Recipient" else "Alıcı / Kişi") to it)
                    }
                    tx.familyMember?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Family Member" else "Aile Bireyi") to it)
                    }
                    tx.reminderEpoch?.let {
                        add((if (isEn) "Reminder" else "Hatırlatma") to FinanceFormatters.formatDateTime(it, timeZoneId))
                    }
                    tx.notes?.takeIf { it.isNotBlank() }?.let {
                        add((if (isEn) "Notes" else "Açıklama / Not") to it)
                    }
                }

                if (detailRows.isNotEmpty()) {
                    ModalSectionCard(accentColor = accent) {
                        detailRows.forEachIndexed { idx, (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.44f)
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(0.56f)
                                )
                            }
                            if (idx < detailRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }

                if (isUtility && onOpenUtilityHistory != null) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onOpenUtilityHistory()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "View Consumption & Bill Chart" else "Fatura & Tüketim Geçmişini Gör")
                    }
                }

                if (tx.variableBill && !tx.contractEnded && onEnterVariableBill != null) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onEnterVariableBill()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Enter This Month's Bill Amount" else "Bu Ayki Fatura Tutarını Gir")
                    }
                }

                if (tx.contractEnded) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ExpenseRed.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) "Contract ended — reminders and auto-pay stopped. Past bills remain in statement." else "Sözleşme sonlandı — hatırlatmalar ve otomatik ödeme durduruldu. Geçmiş faturalar ekstrede saklıdır.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRed,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else if (isExpense && onEndContract != null && (tx.autoPay || tx.variableBill || !tx.contractNo.isNullOrBlank())) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onEndContract()
                        },
                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tx_detail_end_contract_button")
                    ) {
                        Text(
                            text = if (isEn) "Contract Ended (Stop Reminders)" else "Sözleşme Bitti (Hatırlatmayı Durdur)",
                            color = ExpenseRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isExpense && !tx.hidden && (onUpdateLineItems != null || !tx.lineItemsJson.isNullOrBlank())) {
                    val savedItems = remember(tx.lineItemsJson) { tx.parsedLineItems() }
                    ReceiptLineItemsSection(
                        items = savedItems,
                        currency = tx.currency,
                        parentAmount = tx.amount,
                        familyMembers = familyMembers,
                        onUpdateLineItems = { updated -> onUpdateLineItems?.invoke(updated) }
                    )
                }

                // Bottom Frozen Action Buttons: Sil | Arşivle | Gizle/Göster | Düzenle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onTrash()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.delete, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onArchive()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.archive, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onToggleHide()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(
                            if (tx.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (tx.hidden) (if (isEn) "Show" else "Göster") else strings.hideLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            requestDismiss()
                            onEdit()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.editButton, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ModalActionFooter(
    cancelText: String,
    saveText: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    saveEnabled: Boolean = true,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp)
        ) {
            Text(cancelText, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onSave,
            enabled = saveEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            modifier = Modifier.weight(1.3f).height(48.dp)
        ) {
            Text(saveText, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Centered Debt Detail Modal shown when tapping any debt/loan/receivable row.
 * Includes hero remaining amount + due status badge, dates, FX comparison card, installment progress,
 * and Sil / Arşivle / Düzenle / Öde actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailDialog(
    debt: DebtRecord,
    liveQuote: MarketQuote?,
    timeZoneId: String,
    accounts: List<BankAccount>,
    transactions: List<FinanceTransaction> = emptyList(),
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    onPayWithAccount: (sourceAccountId: String?, amount: Double) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)

    val isLent = debt.direction == "LENT"
    val accent = if (isLent) IncomeGreen else ExpenseRed
    val unitRate = if (debt.currency == "TRY") 1.0 else (liveQuote?.priceTry ?: debt.rateAtBorrowDate)
    val currentTryVal = debt.remainingAmount * unitRate
    val initialTryVal = if (debt.currency != "TRY" && debt.rateAtBorrowDate > 0.0) {
        debt.remainingAmount * debt.rateAtBorrowDate
    } else null
    val fxDiffTry = initialTryVal?.let { currentTryVal - it }

    val dueStatus = debt.resolveDueStatus()
    val daysLeft = debt.daysUntilDue()
    val statusColor = when (dueStatus) {
        DebtDueStatus.OVERDUE -> ExpenseRed
        DebtDueStatus.DUE_TODAY -> WarningAmber
        DebtDueStatus.UPCOMING_SOON -> InfoBlue
        DebtDueStatus.SCHEDULED -> MaterialTheme.colorScheme.primary
        DebtDueStatus.NO_DUE_DATE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusLabel = when (dueStatus) {
        DebtDueStatus.OVERDUE -> if (isEn) "Overdue (${kotlin.math.abs(daysLeft ?: 0)}d)" else "Gecikmiş (${kotlin.math.abs(daysLeft ?: 0)} gün)"
        DebtDueStatus.DUE_TODAY -> if (isEn) "Due Today" else "Bugün Son Gün"
        DebtDueStatus.UPCOMING_SOON -> if (isEn) "Due in ${daysLeft ?: 0}d" else "${daysLeft ?: 0} Gün Kaldı"
        DebtDueStatus.SCHEDULED -> if (isEn) "In ${daysLeft ?: 0}d" else "${daysLeft ?: 0} Gün Sonra"
        DebtDueStatus.NO_DUE_DATE -> if (isEn) "No Due Date" else "Vadesiz"
    }

    var showPaySheet by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = "${debt.personOrBank} • ${debt.title}",
            accentColor = accent,
            onDismiss = onDismiss
        ) { requestDismiss ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Status & Remaining Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (isLent) (if (isEn) "Receivable" else "Alacak") else (if (debt.direction == "LOAN") (if (isEn) "Bank Loan" else "Banka Kredisi") else (if (isEn) "Debt" else "Borç")),
                                tint = accent
                            )
                            StatusPill(text = statusLabel, tint = statusColor)
                        }
                        Text(
                            text = if (debt.currency == "TRY") {
                                FinanceFormatters.formatMoney(debt.remainingAmount)
                            } else {
                                "${debt.remainingAmount} ${debt.currency}  (≈ ${FinanceFormatters.formatMoney(currentTryVal)})"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (isEn) "Original" else "Başlangıç"}: ${debt.originalAmount} ${debt.currency}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (debt.notificationEnabled) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = InfoBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isEn) "${debt.reminderDaysBefore ?: 1}d before" else "${debt.reminderDaysBefore ?: 1} gün önce",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfoBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2 Date Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(if (isEn) "Start Date" else "Başlangıç", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                FinanceFormatters.formatDate(debt.borrowDateEpoch, timeZoneId),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(14.dp), tint = statusColor)
                                Text(
                                    if (debt.isInstallmentLoan()) (if (isEn) "Next Installment" else "Sıradaki Taksit")
                                    else (if (isEn) "Due Date" else "Son Vade"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = debt.dueDateEpoch?.let { FinanceFormatters.formatDate(it, timeZoneId) } ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (debt.dueDateEpoch != null) statusColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                debt.effectiveFinalDueDateEpoch()?.let { finalDue ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (isEn) "Loan Final Due Date" else "Kredi Son Ödeme Tarihi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = FinanceFormatters.formatDate(finalDue, timeZoneId),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // FX / Commodity Comparison Card & Rate Chart
                if (debt.currency != "TRY" && initialTryVal != null && fxDiffTry != null) {
                    val favorable = if (isLent) fxDiffTry >= 0 else fxDiffTry <= 0
                    val diffColor = if (favorable) IncomeGreen else ExpenseRed
                    ModalSectionCard(accentColor = diffColor) {
                        Text(
                            text = if (isEn) "Exchange Rate Impact" else "Kur / Emtia Etkisi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(if (isEn) "Initial Value" else "İlk Değer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(FinanceFormatters.formatMoney(initialTryVal), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isEn) "Live Value" else "Güncel Değer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(FinanceFormatters.formatMoney(currentTryVal), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (isEn) "Diff" else "Fark", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${if (fxDiffTry >= 0) "+" else ""}${FinanceFormatters.formatMoney(fxDiffTry)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = diffColor
                                )
                            }
                        }
                        DebtRateTrendChart(
                            rateAtBorrow = debt.rateAtBorrowDate,
                            liveRate = unitRate,
                            isLent = isLent,
                            weeklySeries = liveQuote?.weeklySeries.orEmpty()
                        )
                    }
                }

                // Installment Progress if installments exist
                if ((debt.installmentCount ?: 0) > 0) {
                    val totalInst = debt.installmentCount ?: 1
                    val paidInst = (debt.paidInstallments ?: 0).coerceIn(0, totalInst)
                    val progress = (paidInst.toFloat() / totalInst.toFloat()).coerceIn(0f, 1f)
                    ModalSectionCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isEn) "Installment Progress" else "Taksit Durumu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$paidInst / $totalInst", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        debt.installmentAmount?.let { instAmt ->
                            Text(
                                text = "${if (isEn) "Installment Amount" else "Taksit Tutarı"}: ${FinanceFormatters.formatMoney(instAmt, debt.currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Payment Movements / Installment History
                val linkedPayments = remember(transactions, debt.id, debt.title) {
                    transactions.filter { tx ->
                        !tx.deleted && (
                            tx.notes?.contains("debt_id:${debt.id}") == true ||
                                (tx.category in listOf("Borç Ödemesi", "Kredi Taksidi") &&
                                    debt.title.isNotBlank() &&
                                    tx.title.contains(debt.title, ignoreCase = true))
                            )
                    }.sortedByDescending { it.paymentDateEpoch }
                }
                val recordedPaidCount = (debt.paidInstallments ?: 0).coerceAtLeast(0)
                val synthesizedMissingCount = (recordedPaidCount - linkedPayments.size).coerceAtLeast(0)
                val estimatedInstAmt = debt.installmentAmount?.takeIf { it > 0.0 }
                    ?: if ((debt.installmentCount ?: 0) > 0) debt.originalAmount / (debt.installmentCount ?: 1) else 0.0
                val totalMovements = linkedPayments.size + synthesizedMissingCount

                ModalSectionCard(accentColor = if (totalMovements > 0) IncomeGreen else MaterialTheme.colorScheme.outline) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Payment Movements" else "İşlem Hareketleri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "$totalMovements",
                            tint = if (totalMovements > 0) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (totalMovements == 0) {
                        Text(
                            text = if (isEn) "No payment or installment movements recorded yet."
                            else "Henüz kaydedilmiş ödeme veya taksit hareketi yok.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            linkedPayments.forEach { tx ->
                                val accLabel = tx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }?.let { "${it.bankName} - ${it.accountName}" }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = IncomeGreen.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = if (isEn) "Paid" else "Ödendi",
                                            tint = IncomeGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = tx.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(FinanceFormatters.formatDate(tx.paymentDateEpoch, timeZoneId))
                                                    if (!accLabel.isNullOrBlank()) append(" • $accLabel")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = FinanceFormatters.formatMoney(tx.amount, tx.currency),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen
                                        )
                                    }
                                }
                            }
                            for (i in 1..synthesizedMissingCount) {
                                val estDateEpoch = remember(debt.borrowDateEpoch, i) {
                                    java.util.Calendar.getInstance().apply {
                                        timeInMillis = debt.borrowDateEpoch
                                        add(java.util.Calendar.MONTH, i)
                                    }.timeInMillis
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = if (isEn) "Paid Installment" else "Ödenen Taksit",
                                            tint = IncomeGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (isEn) "Installment #$i • Paid" else "$i. Taksit • Ödendi",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${FinanceFormatters.formatDate(estDateEpoch, timeZoneId)} • ${if (isEn) "Recorded" else "Kayıtlı Taksit"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (estimatedInstAmt > 0.0) {
                                            Text(
                                                text = FinanceFormatters.formatMoney(estimatedInstAmt, debt.currency),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = IncomeGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Auto-Pay Account & Notes
                val autoAcc = debt.autoPayAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
                if (autoAcc != null || !debt.notes.isNullOrBlank() || !debt.familyMember.isNullOrBlank() || !debt.contactPhone.isNullOrBlank()) {
                    ModalSectionCard {
                        autoAcc?.let { acc ->
                            Text(
                                "${if (isEn) "Auto-Pay Account" else "Otomatik Ödeme Hesabı"}: ${acc.bankName} • ${acc.accountName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        debt.contactPhone?.takeIf { it.isNotBlank() }?.let { ph ->
                            Text("${if (isEn) "Phone" else "Telefon"}: $ph", style = MaterialTheme.typography.bodySmall)
                        }
                        debt.familyMember?.takeIf { it.isNotBlank() }?.let { fm ->
                            Text("${if (isEn) "Family Member" else "Aile Üyesi"}: $fm", style = MaterialTheme.typography.bodySmall)
                        }
                        debt.notes?.takeIf { it.isNotBlank() }?.let { n ->
                            Text(n, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // 4 Bottom Actions: Sil | Arşivle | Düzenle | Öde
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onTrash()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.delete, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onArchive()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Archive, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.archive, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            requestDismiss()
                            onEdit()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.editButton, maxLines = 1)
                    }
                    Button(
                        onClick = { showPaySheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Pay" else "Öde", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPaySheet) {
        var selectedAccountId by remember { mutableStateOf(debt.autoPayAccountId ?: accounts.firstOrNull { !it.deleted && !it.archived && !it.disabled }?.id) }
        val defaultAmt = if (debt.direction == "LOAN" && (debt.installmentAmount ?: 0.0) > 0.0) {
            minOf(debt.installmentAmount ?: debt.remainingAmount, debt.remainingAmount)
        } else {
            debt.remainingAmount
        }
        var payAmountStr by remember { mutableStateOf(formatEditableDecimal(defaultAmt)) }
        val numberTf = rememberTurkishNumberVisualTransformation()
        val eligibleAccounts = accounts.filter { !it.deleted && !it.archived && !it.disabled && it.typeEnum != AccountType.YATIRIM }

        AlertDialog(
            onDismissRequest = { showPaySheet = false },
            title = { Text(if (isEn) "Pay ${debt.title}" else "${debt.title} Ödemesi") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModalLabeledField(if (isEn) "Payment Amount (${debt.currency})" else "Ödeme Tutarı (${debt.currency})") {
                        OutlinedTextField(
                            value = payAmountStr,
                            onValueChange = { payAmountStr = sanitizeDecimalInput(it) },
                            visualTransformation = numberTf,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { payAmountStr = formatEditableDecimal(debt.remainingAmount) }) {
                            Text(if (isEn) "Full" else "Tamamı")
                        }
                        if ((debt.installmentAmount ?: 0.0) > 0.0) {
                            OutlinedButton(onClick = { payAmountStr = formatEditableDecimal(debt.installmentAmount ?: 0.0) }) {
                                Text(if (isEn) "1 Installment" else "1 Taksit")
                            }
                        }
                    }
                    Text(
                        if (isEn) "Select Source Account (optional):" else "Ödeme Yapılacak Hesap (isteğe bağlı):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    eligibleAccounts.forEach { acc ->
                        val selected = selectedAccountId == acc.id
                        Surface(
                            onClick = { selectedAccountId = if (selected) null else acc.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.AccountBalance, null, Modifier.size(18.dp))
                                    Column {
                                        Text("${acc.bankName} • ${acc.accountName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${acc.typeEnum.localizedLabel(lang)} • ${FinanceFormatters.formatMoney(acc.balance)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = parseLocalizedDouble(payAmountStr) ?: 0.0
                    if (amt > 0.0) {
                        showPaySheet = false
                        onDismiss()
                        onPayWithAccount(selectedAccountId, amt)
                    }
                }) { Text(if (isEn) "Confirm Payment" else "Ödemeyi Onayla") }
            },
            dismissButton = {
                TextButton(onClick = { showPaySheet = false }) { Text(strings.cancel) }
            }
        )
    }
}

/**
 * Dialog triggered when user clicks "Ödedim" on a debt/card/KMH/bill notification reminder.
 * Lets user select which account paid the debt AND payment amount (Tamamı, Asgari %20 for credit cards, or Özel Tutar).
 */
@Composable
fun ReminderPaymentDialog(
    reminder: ReminderItem,
    accounts: List<BankAccount>,
    debts: List<DebtRecord>,
    onDismiss: () -> Unit,
    onConfirmPay: (sourceAccountId: String?, paidAmount: Double) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val relatedDebt = debts.firstOrNull { it.id == reminder.relatedId }
    val relatedAccount = accounts.firstOrNull { it.id == reminder.relatedId }
    val isCreditCard = relatedAccount?.typeEnum == AccountType.KREDI_KARTI ||
        reminder.title.contains("Kart", ignoreCase = true)

    val fullAmount = reminder.amount?.takeIf { it > 0.0 }
        ?: relatedDebt?.let {
            if (it.direction == "LOAN" && (it.installmentAmount ?: 0.0) > 0.0) it.installmentAmount else it.remainingAmount
        }
        ?: relatedAccount?.let { if (it.currentDebt > 0.0) it.currentDebt else it.flexDebt.takeIf { d -> d > 0.0 } }
        ?: 0.0

    var selectedAccountId by remember {
        mutableStateOf(
            relatedDebt?.autoPayAccountId
                ?: accounts.firstOrNull {
                    !it.deleted && !it.archived && !it.disabled &&
                        it.id != reminder.relatedId &&
                        (it.typeEnum == AccountType.VADESIZ || it.flexLimit > 0.0)
                }?.id
        )
    }
    var amountStr by remember { mutableStateOf(formatEditableDecimal(fullAmount)) }
    val numberTf = rememberTurkishNumberVisualTransformation()
    val eligibleAccounts = accounts.filter {
        !it.deleted && !it.archived && !it.disabled && it.id != reminder.relatedId &&
            it.typeEnum != AccountType.YATIRIM
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEn) "Confirm Payment" else "Ödeme Hesabı & Tutarı") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                ModalLabeledField(if (isEn) "Amount Paid (TRY)" else "Ödenen Tutar (TL)") {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = sanitizeDecimalInput(it) },
                        visualTransformation = numberTf,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (fullAmount > 0.0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { amountStr = formatEditableDecimal(fullAmount) }) {
                            Text(if (isEn) "Full" else "Tamamı")
                        }
                        if (isCreditCard) {
                            OutlinedButton(onClick = { amountStr = formatEditableDecimal(fullAmount * 0.20) }) {
                                Text(if (isEn) "Minimum (20%)" else "Asgari (%20)")
                            }
                        }
                    }
                }
                Text(
                    text = if (isEn) "Paid From Account:" else "Hangi Hesaptan Ödendi?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                eligibleAccounts.forEach { acc ->
                    val selected = selectedAccountId == acc.id
                    Surface(
                        onClick = { selectedAccountId = if (selected) null else acc.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${acc.bankName} • ${acc.accountName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${acc.typeEnum.localizedLabel(lang)} • ${FinanceFormatters.formatMoney(acc.balance)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                StatusPill(if (isEn) "Selected" else "Seçili", MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val paid = (parseLocalizedDouble(amountStr) ?: fullAmount).coerceAtLeast(0.0)
                if (paid > 0.0) onConfirmPay(selectedAccountId, paid)
            }) {
                Text(if (isEn) "Confirm Paid" else "Ödemeyi İşle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

/**
 * Compact installment picker shown when user taps "Daha Fazla Taksit" on a loan reminder.
 * Never prompts for a manual amount; auto-calculates total from installmentCount × installmentAmount.
 */
@Composable
fun LoanInstallmentPickerDialog(
    debt: DebtRecord,
    accounts: List<BankAccount>,
    onDismiss: () -> Unit,
    onConfirm: (installmentsToPay: Int, sourceAccountId: String?) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val remainingInst = debt.remainingInstallmentsCount().coerceAtLeast(1)
    val instAmt = (debt.installmentAmount ?: 0.0).coerceAtLeast(0.0)
    var selectedCount by remember(debt.id) { mutableIntStateOf(minOf(2, remainingInst)) }
    var selectedAccountId by remember(debt.id) {
        mutableStateOf(
            debt.autoPayAccountId ?: accounts.firstOrNull {
                !it.deleted && !it.archived && !it.disabled &&
                    (it.typeEnum == AccountType.VADESIZ || it.flexLimit > 0.0)
            }?.id
        )
    }
    val eligibleAccounts = accounts.filter {
        !it.deleted && !it.archived && !it.disabled && it.typeEnum != AccountType.YATIRIM
    }
    val computedTotal = if (selectedCount >= remainingInst || instAmt <= 0.0) {
        debt.remainingAmount
    } else {
        (instAmt * selectedCount).coerceAtMost(debt.remainingAmount)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEn) "Pay Multiple Installments" else "Birden Fazla Taksit Öde") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${debt.personOrBank} • ${debt.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isEn) "Remaining: $remainingInst installments" else "Kalan: $remainingInst taksit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickChoices = (1..remainingInst).filter { it <= 6 || it == remainingInst }.distinct()
                    quickChoices.forEach { n ->
                        val isAll = n == remainingInst && remainingInst > 1
                        FilterChip(
                            selected = selectedCount == n,
                            onClick = { selectedCount = n },
                            label = {
                                Text(
                                    when {
                                        isAll -> if (isEn) "Pay All ($n)" else "Kalanı Kapat ($n)"
                                        else -> if (isEn) "$n inst." else "$n Taksit"
                                    }
                                )
                            }
                        )
                    }
                }
                if (remainingInst > 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (selectedCount > 1) selectedCount-- },
                            enabled = selectedCount > 1,
                            modifier = Modifier.height(48.dp)
                        ) { Text("-") }
                        Text(
                            text = if (isEn) "$selectedCount Installment(s)" else "$selectedCount Taksit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { if (selectedCount < remainingInst) selectedCount++ },
                            enabled = selectedCount < remainingInst,
                            modifier = Modifier.height(48.dp)
                        ) { Text("+") }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IncomeGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isEn) "Calculated Total" else "Otomatik Hesaplanan Tutar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FinanceFormatters.formatMoney(computedTotal, debt.currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = IncomeGreen
                        )
                        if (selectedCount >= remainingInst) {
                            Text(
                                text = if (isEn) "Loan will be closed and archived automatically." else "Kredi tamamlanacak, donuklaşıp arşive taşınacak.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (eligibleAccounts.isNotEmpty()) {
                    Text(
                        text = if (isEn) "Paid From Account (optional):" else "Ödeme Hesabı (opsiyonel):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    eligibleAccounts.forEach { acc ->
                        val selected = selectedAccountId == acc.id
                        Surface(
                            onClick = { selectedAccountId = if (selected) null else acc.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${acc.bankName} • ${acc.accountName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${acc.typeEnum.localizedLabel(lang)} • ${FinanceFormatters.formatMoney(acc.balance)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    StatusPill(if (isEn) "Selected" else "Seçili", MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCount, selectedAccountId) },
                colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
            ) {
                Text(if (isEn) "Pay $selectedCount" else "$selectedCount Taksit Ödedim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

/**
 * Yearly rent raise prompt modal shown when a Kira Geliri transaction reaches its annual raise month/day.
 */
@Composable
fun RentRaisePromptDialog(
    tx: FinanceTransaction,
    onDismiss: () -> Unit,
    onApply: (Double) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var amountStr by remember(tx.id) {
        mutableStateOf(formatEditableDecimal(tx.amount * 1.25))
    }
    val numberTf = rememberTurkishNumberVisualTransformation()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = IncomeGreen) },
        title = { Text(if (isEn) "Annual Rent Increase Time" else "Yıllık Kira Artış Zamanı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isEn) {
                        "It is time to update the rent for ${tx.tenantName ?: tx.title}. Current rent: ${FinanceFormatters.formatMoney(tx.amount)}."
                    } else {
                        "${tx.tenantName ?: tx.title} için yıllık kira zammı dönemi geldi. Mevcut kira: ${FinanceFormatters.formatMoney(tx.amount)}."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                ModalLabeledField(if (isEn) "New Rent Amount (TRY)" else "Yeni Kira Tutarı (TL)") {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = sanitizeDecimalInput(it) },
                        visualTransformation = numberTf,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 40).forEach { pct ->
                        OutlinedButton(onClick = {
                            amountStr = formatEditableDecimal(tx.amount * (1.0 + pct / 100.0))
                        }) {
                            Text("%$pct")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val newAmt = parseLocalizedDouble(amountStr) ?: 0.0
                if (newAmt > 0.0) onApply(newAmt)
            }) {
                Text(if (isEn) "Update Rent" else "Kirayı Güncelle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
