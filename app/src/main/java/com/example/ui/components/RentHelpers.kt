package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import java.util.Calendar

private val TurkishMonths = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
)

private val EnglishMonths = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

fun localizedMonthName(month1To12: Int, isEn: Boolean): String {
    val idx = (month1To12 - 1).coerceIn(0, 11)
    return if (isEn) EnglishMonths[idx] else TurkishMonths[idx]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthPickerDropdown(
    selectedMonth: Int,
    onMonthSelected: (Int) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val months = if (isEn) EnglishMonths else TurkishMonths
    var expanded by remember { mutableStateOf(false) }
    val safeMonth = selectedMonth.coerceIn(1, 12)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = months[safeMonth - 1],
            onValueChange = {},
            readOnly = true,
            label = label?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            months.forEachIndexed { idx, name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onMonthSelected(idx + 1)
                        expanded = false
                    }
                )
            }
        }
    }
}

enum class RentLifecycleAction {
    TENANT_LEFT,
    TENANT_CHANGED,
    MOVED_OWN_HOME,
    MOVED_NEW_RENTAL
}

private fun nextRaiseAppliedYearForNewRule(raiseMonth: Int, raiseDay: Int): Int? {
    val now = Calendar.getInstance()
    val cy = now.get(Calendar.YEAR)
    val cm = now.get(Calendar.MONTH) + 1
    val cd = now.get(Calendar.DAY_OF_MONTH)
    return if (cm > raiseMonth || (cm == raiseMonth && cd >= raiseDay)) cy else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentLifecycleDialog(
    action: RentLifecycleAction,
    currentTx: FinanceTransaction,
    accounts: List<BankAccount>,
    onConfirm: (updatedOldTx: FinanceTransaction, newTx: FinanceTransaction?) -> Unit,
    onDismiss: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val isStopOnly = action == RentLifecycleAction.TENANT_LEFT || action == RentLifecycleAction.MOVED_OWN_HOME
    val isIncomeFlow = action == RentLifecycleAction.TENANT_LEFT || action == RentLifecycleAction.TENANT_CHANGED
    val accent = if (isIncomeFlow) IncomeGreen else ExpenseRed

    var reasonNote by remember { mutableStateOf("") }
    var newTitle by remember {
        mutableStateOf(
            when (action) {
                RentLifecycleAction.TENANT_CHANGED -> currentTx.title.ifBlank { "Kira Geliri" }
                RentLifecycleAction.MOVED_NEW_RENTAL -> if (isEn) "New Rental Home" else "Yeni Kiralık Ev"
                else -> currentTx.title
            }
        )
    }
    var newPersonName by remember { mutableStateOf("") }
    var newContractNo by remember { mutableStateOf("") }
    var newAmountStr by remember { mutableStateOf(formatEditableDecimal(currentTx.amount)) }
    var newDueDayStr by remember { mutableStateOf((currentTx.dueDay ?: 1).toString()) }
    var newRaiseMonth by remember { mutableIntStateOf(currentTx.rentRaiseMonth ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) }
    var newRaiseDayStr by remember { mutableStateOf((currentTx.rentRaiseDay ?: 1).toString()) }
    var newAccountId by remember { mutableStateOf(currentTx.accountId) }
    var newAutoPay by remember { mutableStateOf(currentTx.autoPay) }
    var accExpanded by remember { mutableStateOf(false) }

    val dialogTitle = when (action) {
        RentLifecycleAction.TENANT_LEFT -> if (isEn) "Tenant Moved Out" else "Kiracı Evden Çıktı"
        RentLifecycleAction.TENANT_CHANGED -> if (isEn) "Tenant Changed" else "Kiracı Değişti"
        RentLifecycleAction.MOVED_OWN_HOME -> if (isEn) "Moved to Own Home / Stop Rent" else "Kendi Evime Geçtim"
        RentLifecycleAction.MOVED_NEW_RENTAL -> if (isEn) "Moved to Another Rental" else "Yeni Kiralık Eve Taşındım"
    }

    val dialogDesc = when (action) {
        RentLifecycleAction.TENANT_LEFT -> if (isEn) {
            "Past rent history stays safe. Future automatic rent income & reminders stop."
        } else {
            "Geçmiş kira kayıtlarınız korunur. Gelecek düzenli kira geliri ve hatırlatmalar durdurulur."
        }
        RentLifecycleAction.TENANT_CHANGED -> if (isEn) {
            "Previous tenant's recurring rule closes cleanly and a new active rental income starts."
        } else {
            "Eski kiracının düzenli kaydı geçmişiyle birlikte kapanır; yeni kiracı için aktif kira geliri başlatılır."
        }
        RentLifecycleAction.MOVED_OWN_HOME -> if (isEn) {
            "Past rent payments stay in reports. Future recurring rent expenses & reminders stop."
        } else {
            "Geçmiş kira ödemeleriniz raporlarda korunur. Düzenli kira gideri ve hatırlatmalar sonlandırılır."
        }
        RentLifecycleAction.MOVED_NEW_RENTAL -> if (isEn) {
            "Old rent expense closes with its history; a new recurring rent starts for your new home."
        } else {
            "Eski evin kira gideri geçmişiyle kapanır; yeni kiralık ev için düzenli kira gideri başlatılır."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = dialogDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!isStopOnly) {
                    OutlinedTextField(
                        value = newPersonName,
                        onValueChange = { newPersonName = it },
                        label = {
                            Text(
                                if (isIncomeFlow) (if (isEn) "New Tenant Name" else "Yeni Kiracı Adı Soyadı")
                                else (if (isEn) "New Landlord (Optional)" else "Yeni Ev Sahibi (Opsiyonel)")
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rent_lifecycle_person_input")
                    )

                    if (!isIncomeFlow) {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(if (isEn) "New Address / Label" else "Yeni Ev Adı / Adres") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("rent_lifecycle_title_input")
                        )
                        OutlinedTextField(
                            value = newContractNo,
                            onValueChange = { newContractNo = it },
                            label = { Text(if (isEn) "Contract No (Optional)" else "Yeni Kontrat No (Opsiyonel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newAmountStr,
                            onValueChange = { newAmountStr = sanitizeDecimalInput(it) },
                            label = { Text(if (isEn) "Monthly Rent" else "Yeni Kira Tutarı") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.3f).testTag("rent_lifecycle_amount_input")
                        )
                        OutlinedTextField(
                            value = newDueDayStr,
                            onValueChange = { newDueDayStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text(if (isEn) "Day (1-31)" else "Ödeme Günü") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonthPickerDropdown(
                            selectedMonth = newRaiseMonth,
                            onMonthSelected = { newRaiseMonth = it },
                            label = if (isEn) "Raise Month" else "Zam Ayı",
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = newRaiseDayStr,
                            onValueChange = { newRaiseDayStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text(if (isEn) "Day" else "Gün") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    val activeAccounts = accounts.filter { !it.deleted && !it.archived }
                    if (activeAccounts.isNotEmpty()) {
                        val chosenLabel = activeAccounts.firstOrNull { it.id == newAccountId }?.let {
                            "${it.bankName} • ${it.accountName}"
                        } ?: if (isEn) "None / Cash" else "Hesap Yok / Nakit"
                        ExposedDropdownMenuBox(
                            expanded = accExpanded,
                            onExpandedChange = { accExpanded = !accExpanded }
                        ) {
                            OutlinedTextField(
                                value = chosenLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = {
                                    Text(
                                        if (isIncomeFlow) (if (isEn) "Deposit Account" else "Yatırılan Hesap")
                                        else (if (isEn) "Payment Account" else "Ödeme Hesabı / Kart")
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = accExpanded,
                                onDismissRequest = { accExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isEn) "None / Cash" else "Hesap Yok / Nakit") },
                                    onClick = { newAccountId = null; accExpanded = false }
                                )
                                activeAccounts.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text("${acc.bankName} • ${acc.accountName}") },
                                        onClick = { newAccountId = acc.id; accExpanded = false }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (isIncomeFlow) (if (isEn) "Auto recurring record" else "Düzenli otomatik kayıt")
                            else (if (isEn) "Auto-payment" else "Otomatik ödeme talimatı"),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Switch(checked = newAutoPay, onCheckedChange = { newAutoPay = it })
                    }
                }

                OutlinedTextField(
                    value = reasonNote,
                    onValueChange = { reasonNote = it },
                    label = { Text(if (isEn) "Note / Reason (Optional)" else "Açıklama / Not (Opsiyonel)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                onClick = {
                    val today = System.currentTimeMillis()
                    val dateStr = FinanceFormatters.formatDate(today)
                    val suffix = when (action) {
                        RentLifecycleAction.TENANT_LEFT -> "[$dateStr] Kiracı evden çıktı — düzenli kira geliri durduruldu."
                        RentLifecycleAction.TENANT_CHANGED -> {
                            val oldName = currentTx.tenantName?.takeIf { it.isNotBlank() } ?: "-"
                            val newName = newPersonName.trim().ifBlank { "-" }
                            "[$dateStr] Kiracı değişti ($oldName → $newName)."
                        }
                        RentLifecycleAction.MOVED_OWN_HOME -> "[$dateStr] Kendi evime taşındım / kira gideri sonlandırıldı."
                        RentLifecycleAction.MOVED_NEW_RENTAL -> "[$dateStr] Başka kiralık eve taşınıldı — eski kira durduruldu."
                    }
                    val extra = reasonNote.trim().takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                    val mergedOldNotes = listOfNotNull(currentTx.notes?.takeIf { it.isNotBlank() }, "$suffix$extra")
                        .joinToString("\n")
                        .take(300)

                    val closedOldTx = currentTx.copy(
                        regular = false,
                        autoPay = false,
                        reminderEpoch = null,
                        notes = mergedOldNotes
                    )

                    val newTx = if (isStopOnly) null else {
                        val parsedAmount = parseLocalizedDouble(newAmountStr) ?: currentTx.amount
                        val parsedDueDay = newDueDayStr.toIntOrNull()?.coerceIn(1, 31) ?: (currentTx.dueDay ?: 1)
                        val parsedRaiseDay = newRaiseDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 1
                        val chosenAcc = accounts.firstOrNull { it.id == newAccountId }
                        val newTitleClean = if (isIncomeFlow) {
                            if (newPersonName.isNotBlank()) "Kira Geliri • ${newPersonName.trim()}"
                            else currentTx.title.ifBlank { "Kira Geliri" }
                        } else {
                            newTitle.trim().ifBlank { "Kira" }
                        }
                        FinanceTransaction(
                            kind = currentTx.kind,
                            regular = true,
                            title = newTitleClean.take(120),
                            category = currentTx.category,
                            amount = parsedAmount.coerceAtLeast(0.0),
                            currency = currentTx.currency,
                            amountTry = parsedAmount.coerceAtLeast(0.0),
                            vatRate = 0.0,
                            vatAmount = 0.0,
                            accountId = chosenAcc?.id,
                            cardLast4 = chosenAcc?.last4Digits,
                            tenantName = if (isIncomeFlow) newPersonName.trim().takeIf { it.isNotBlank() } else null,
                            recipient = if (!isIncomeFlow) newPersonName.trim().takeIf { it.isNotBlank() } else null,
                            contractNo = if (!isIncomeFlow) newContractNo.trim().takeIf { it.isNotBlank() } else null,
                            dueDay = parsedDueDay,
                            rentRaiseMonth = newRaiseMonth.coerceIn(1, 12),
                            rentRaiseDay = parsedRaiseDay,
                            lastRaiseAppliedYear = nextRaiseAppliedYearForNewRule(newRaiseMonth, parsedRaiseDay),
                            autoPay = newAutoPay,
                            isPaid = false,
                            recordDateEpoch = today,
                            invoiceDateEpoch = today,
                            paymentDateEpoch = today,
                            notes = reasonNote.trim().takeIf { it.isNotBlank() }?.take(300)
                        )
                    }
                    onConfirm(closedOldTx, newTx)
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("rent_lifecycle_confirm_button")
            ) {
                Text(
                    if (isStopOnly) (if (isEn) "Stop Rent" else "Kira Kaydını Durdur")
                    else (if (isEn) "Save Transition" else "Değişikliği Kaydet")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "İptal")
            }
        }
    )
}
