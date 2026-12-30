package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.FinanceTransaction
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed

/**
 * Prompts the user how active bill/recurring instructions should be paid when closing,
 * archiving, or deleting a credit card or bank account.
 * Past paid bills always stay preserved in the closed card/account's statement history.
 */
@Composable
fun ReassignAccountInstructionsDialog(
    closingAccount: BankAccount,
    activeInstructions: List<FinanceTransaction>,
    candidateAccounts: List<BankAccount>,
    closeAction: String, // "DISABLE", "ARCHIVE", "TRASH"
    onConfirm: (newAccountId: String?, endContracts: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val otherAccounts = remember(candidateAccounts, closingAccount.id) {
        candidateAccounts.filter { !it.deleted && !it.archived && !it.disabled && it.id != closingAccount.id }
    }
    // "__MANUAL__" = no linked card/account, "__END__" = end all contracts, else = accountId
    var selectedOption by remember(closingAccount.id, otherAccounts) {
        mutableStateOf(otherAccounts.firstOrNull()?.id ?: "__MANUAL__")
    }

    val actionLabel = when (closeAction) {
        "ARCHIVE" -> if (isEn) "Archive" else "Arşivle"
        "TRASH" -> if (isEn) "Delete" else "Çöpe Taşı"
        else -> if (isEn) "Close" else "Kapat"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEn) "Active Bill Instructions Found" else "Aktif Fatura Talimatları Var",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isEn) {
                        "${closingAccount.bankName} - ${closingAccount.accountName} has ${activeInstructions.size} active instruction(s). Past paid bills will stay in this account's statement history. Choose how future bills should be paid:"
                    } else {
                        "${closingAccount.bankName} - ${closingAccount.accountName} hesabında ${activeInstructions.size} aktif talimat bulunuyor. Bu tarihe kadar ödenen faturalar kapanan kart/hesabın ekstre geçmişinde kalacaktır. Yeni faturalar için ödeme yöntemini seçin:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeInstructions.forEach { tx ->
                            val contractSuffix = tx.contractNo?.takeIf { it.isNotBlank() }?.let { " • #$it" }.orEmpty()
                            Text(
                                text = "• ${tx.title}$contractSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider()

                otherAccounts.forEach { acc ->
                    val isSelected = selectedOption == acc.id
                    val last4 = acc.last4Digits?.takeIf { it.isNotBlank() }?.let { " *$it" }.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOption = acc.id }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = isSelected, onClick = { selectedOption = acc.id })
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${acc.bankName}$last4",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = acc.accountName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedOption == "__MANUAL__") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, if (selectedOption == "__MANUAL__") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedOption = "__MANUAL__" }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedOption == "__MANUAL__", onClick = { selectedOption = "__MANUAL__" })
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "Manual Payment (No Linked Card)" else "Kart / Hesap Seçmeden (Manuel Ödeme)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedOption == "__END__") ExpenseRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, if (selectedOption == "__END__") ExpenseRed else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedOption = "__END__" }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedOption == "__END__", onClick = { selectedOption = "__END__" })
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "End Contracts & Stop Reminders" else "Sözleşmeleri Bitir & Hatırlatmaları Durdur",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (selectedOption) {
                        "__END__" -> onConfirm(null, true)
                        "__MANUAL__" -> onConfirm(null, false)
                        else -> onConfirm(selectedOption, false)
                    }
                },
                colors = if (selectedOption == "__END__") ButtonDefaults.buttonColors(containerColor = ExpenseRed) else ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("reassign_instructions_confirm_button")
            ) {
                Text(if (isEn) "Apply & $actionLabel" else "Aktar ve $actionLabel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "İptal")
            }
        }
    )
}
