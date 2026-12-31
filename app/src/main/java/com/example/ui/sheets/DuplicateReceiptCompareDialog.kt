package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DuplicateMatchResult
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.ReceiptLineItem
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class ScannedCompareSnapshot(
    val merchant: String,
    val amount: Double,
    val currency: String,
    val vatRate: Double,
    val vatAmount: Double,
    val invoiceNo: String,
    val contractNo: String,
    val dateEpoch: Long?,
    val dateText: String,
    val accountLabel: String,
    val lineItems: List<ReceiptLineItem>
)

@Composable
fun DuplicateReceiptCompareDialog(
    scanned: ScannedCompareSnapshot,
    existingTx: FinanceTransaction?,
    match: DuplicateMatchResult,
    accounts: List<BankAccount>,
    timeZoneId: String,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    fun formatDate(epoch: Long?): String {
        if (epoch == null || epoch <= 0L) return "—"
        return SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }.format(Date(epoch))
    }

    val existingAccountLabel = existingTx?.let { tx ->
        val acc = tx.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: tx.cardLast4?.let { l4 -> accounts.firstOrNull { it.last4Digits == l4 } }
        when {
            acc != null -> "${acc.bankName}${acc.last4Digits?.let { " *$it" } ?: ""}"
            !tx.cardLast4.isNullOrBlank() -> "Kart *${tx.cardLast4}"
            else -> "—"
        }
    } ?: "—"

    val scannedDateStr = scanned.dateText.ifBlank { formatDate(scanned.dateEpoch) }
    val existingDateStr = formatDate(existingTx?.effectiveBillingDateEpoch() ?: match.matchedDateEpoch)

    val existingAmount = existingTx?.amount ?: match.matchedAmount
    val existingCurrency = existingTx?.currency ?: match.matchedCurrency
    val amountMatches = abs(scanned.amount - existingAmount) <= maxOf(0.05, existingAmount * 0.005)
    val invoiceMatches = scanned.invoiceNo.isNotBlank() &&
        !existingTx?.invoiceNo.isNullOrBlank() &&
        scanned.invoiceNo.equals(existingTx?.invoiceNo, ignoreCase = true)
    val contractMatches = scanned.contractNo.isNotBlank() &&
        !existingTx?.contractNo.isNullOrBlank() &&
        scanned.contractNo.replace(" ", "").equals(existingTx?.contractNo?.replace(" ", ""), ignoreCase = true)
    val dateMatches = scannedDateStr != "—" && scannedDateStr == existingDateStr

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (isEn) "Duplicate Receipt Comparison" else "Mükerrer Fatura / Fiş Karşılaştırması",
            accentColor = ExpenseRed,
            onDismiss = onDismiss
        ) { dismiss ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ExpenseRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, ExpenseRed.copy(alpha = 0.78f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ExpenseRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isEn) "Matching record found in app!" else "Uygulamada eşleşen kayıt bulundu!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                            Text(
                                text = if (isEn) match.reasonEn else match.reasonTr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Side-by-side header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ExpenseRed.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isEn) "Scanned Now" else "Yeni Taranan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isEn) "Existing Record" else "Kayıtlı Fiş/Fatura",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                CompareFieldRow(
                    label = if (isEn) "Merchant / Provider" else "Satıcı / Kurum",
                    left = scanned.merchant.ifBlank { "—" },
                    right = existingTx?.title ?: match.matchedTitle.ifBlank { "—" },
                    isMatch = scanned.merchant.trim().equals((existingTx?.title ?: match.matchedTitle).trim(), ignoreCase = true)
                )
                CompareFieldRow(
                    label = if (isEn) "Total Amount" else "Toplam Tutar",
                    left = FinanceFormatters.formatMoney(scanned.amount, scanned.currency),
                    right = FinanceFormatters.formatMoney(existingAmount, existingCurrency),
                    isMatch = amountMatches
                )
                CompareFieldRow(
                    label = if (isEn) "Issue Date" else "Fatura / Fiş Tarihi",
                    left = scannedDateStr,
                    right = existingDateStr,
                    isMatch = dateMatches
                )
                CompareFieldRow(
                    label = if (isEn) "VAT" else "KDV",
                    left = "${"%.2f".format(Locale("tr", "TR"), scanned.vatRate)}% (${FinanceFormatters.formatMoney(scanned.vatAmount, scanned.currency)})",
                    right = existingTx?.let {
                        "${"%.2f".format(Locale("tr", "TR"), it.vatRate)}% (${FinanceFormatters.formatMoney(it.vatAmount, it.currency)})"
                    } ?: "—",
                    isMatch = existingTx != null && abs(scanned.vatAmount - existingTx.vatAmount) <= 0.1
                )
                CompareFieldRow(
                    label = if (isEn) "Invoice / Receipt No" else "Fatura / Fiş No",
                    left = scanned.invoiceNo.ifBlank { "—" },
                    right = existingTx?.invoiceNo?.takeIf { it.isNotBlank() } ?: "—",
                    isMatch = invoiceMatches
                )
                CompareFieldRow(
                    label = if (isEn) "Contract No" else "Sözleşme No",
                    left = scanned.contractNo.ifBlank { "—" },
                    right = existingTx?.contractNo?.takeIf { it.isNotBlank() } ?: "—",
                    isMatch = contractMatches
                )
                CompareFieldRow(
                    label = if (isEn) "Card / Account" else "Kart / Hesap",
                    left = scanned.accountLabel.ifBlank { "—" },
                    right = existingAccountLabel,
                    isMatch = scanned.accountLabel.isNotBlank() && scanned.accountLabel == existingAccountLabel
                )

                val existingItems = existingTx?.parsedLineItems().orEmpty()
                if (scanned.lineItems.isNotEmpty() || existingItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isEn) {
                                        "Line Items (${scanned.lineItems.size} vs ${existingItems.size})"
                                    } else {
                                        "Fiş Kalemleri (${scanned.lineItems.size} / ${existingItems.size})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    scanned.lineItems.take(6).forEach { li ->
                                        Text(
                                            text = "• ${li.name} (${FinanceFormatters.formatMoney(li.totalPrice, scanned.currency)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (scanned.lineItems.size > 6) {
                                        Text(
                                            text = "+${scanned.lineItems.size - 6}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    existingItems.take(6).forEach { li ->
                                        Text(
                                            text = "• ${li.name} (${FinanceFormatters.formatMoney(li.totalPrice, existingCurrency)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (existingItems.size > 6) {
                                        Text(
                                            text = "+${existingItems.size - 6}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = dismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("duplicate_compare_close_button")
                ) {
                    Text(if (isEn) "Close Preview" else "Karşılaştırmayı Kapat")
                }
            }
        }
    }
}

@Composable
private fun CompareFieldRow(
    label: String,
    left: String,
    right: String,
    isMatch: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            if (isMatch) {
                Text(
                    text = "AYNI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ExpenseRed.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            } else if (left != "—" && right != "—") {
                Text(
                    text = "FARKLI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = IncomeGreen
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isMatch) ExpenseRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isMatch) ExpenseRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isMatch) ExpenseRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (isMatch) ExpenseRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = right,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    }
}
