package com.example.ui.sheets

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DeviceBridge
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.ContactEntry
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceCategories
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.isSalaryTransaction
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CategoryIconCatalog
import com.example.ui.components.CurrencyDropdownField
import com.example.ui.components.ModalActionFooter
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.ReceiptLineItemsPreviewCard
import com.example.ui.components.UtilityBrandCatalog
import com.example.ui.components.UtilityProviderDropdownField
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import java.util.Calendar

import com.example.ui.components.MonthPickerDropdown
import com.example.ui.components.RentLifecycleAction
import com.example.ui.components.RentLifecycleDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorDialog(
    tx: FinanceTransaction,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember> = emptyList(),
    customCategories: List<com.example.model.CustomCategory> = emptyList(),
    onAddCustomCategory: ((com.example.model.CustomCategory) -> Unit)? = null,
    onSave: (FinanceTransaction) -> Unit,
    onCreateNewTx: ((FinanceTransaction) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var kind by remember(tx.id) { mutableStateOf(tx.kind) }
    var isRegular by remember(tx.id) { mutableStateOf(tx.regular) }
    val isExpense = kind == "EXPENSE"
    val baseCategories = if (isExpense) {
        if (isRegular) FinanceCategories.regularExpenses else FinanceCategories.irregularExpenses
    } else {
        if (isRegular) FinanceCategories.regularIncomes else FinanceCategories.irregularIncomes
    }
    val customCatNames = remember(customCategories, isExpense, isRegular) {
        val k = if (isExpense) "EXPENSE" else "INCOME"
        customCategories.filter { it.kind == k && it.regular == isRegular }.map { it.name }
    }
    val categories = remember(baseCategories, customCatNames) {
        (baseCategories + customCatNames).distinct()
    }

    var category by remember(tx.id) { mutableStateOf(tx.category.ifBlank { categories.first() }) }
    var catExpanded by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }

    var title by remember(tx.id) { mutableStateOf(tx.title) }
    var notes by remember(tx.id) { mutableStateOf(tx.notes.orEmpty()) }
    var amountStr by remember(tx.id) { mutableStateOf(formatEditableDecimal(tx.amount)) }
    var currency by remember(tx.id) { mutableStateOf(tx.currency) }
    var vatRateStr by remember(tx.id) { mutableStateOf(formatEditableDecimal(tx.vatRate).ifBlank { "0" }) }
    var editLineItems by remember(tx.id) { mutableStateOf(tx.parsedLineItems()) }
    val numberTransformation = rememberTurkishNumberVisualTransformation()
    var invoiceNo by remember(tx.id) { mutableStateOf(tx.invoiceNo.orEmpty()) }
    var contractNo by remember(tx.id) { mutableStateOf(tx.contractNo.orEmpty()) }
    var installationNo by remember(tx.id) { mutableStateOf(tx.installationNo.orEmpty()) }
    var selectedAccountId by remember(tx.id) { mutableStateOf(tx.accountId) }
    var selectedTargetAccountId by remember(tx.id) { mutableStateOf(tx.targetAccountId) }
    var selectedFamily by remember(tx.id) { mutableStateOf(tx.familyMember.orEmpty()) }
    var recipient by remember(tx.id) { mutableStateOf(tx.recipient.orEmpty()) }
    var autoPay by remember(tx.id) { mutableStateOf(tx.autoPay) }
    var isPaid by remember(tx.id) { mutableStateOf(tx.isPaid) }
    var variableBill by remember(tx.id) { mutableStateOf(tx.variableBill) }
    var dueDayStr by remember(tx.id) { mutableStateOf(tx.dueDay?.toString() ?: "15") }

    // Utility fields
    var utilityProvider by remember(tx.id) { mutableStateOf(tx.utilityProvider.orEmpty()) }
    var consumptionAmountStr by remember(tx.id) { mutableStateOf(tx.consumptionAmount?.let { formatEditableDecimal(it) }.orEmpty()) }
    var consumptionUnit by remember(tx.id) { mutableStateOf(tx.consumptionUnit ?: UtilityBrandCatalog.defaultUnitForCategory(category)) }
    var readingDaysStr by remember(tx.id) { mutableStateOf(tx.readingDays?.toString() ?: "30") }

    // Rent income fields
    var tenantName by remember(tx.id) { mutableStateOf(tx.tenantName.orEmpty()) }
    var rentRaiseMonthStr by remember(tx.id) { mutableStateOf(tx.rentRaiseMonth?.toString() ?: "1") }
    var rentRaiseDayStr by remember(tx.id) { mutableStateOf(tx.rentRaiseDay?.toString() ?: "1") }

    var recordDateEpoch by remember(tx.id) {
        mutableLongStateOf(tx.invoiceDateEpoch ?: tx.recordDateEpoch ?: tx.paymentDateEpoch)
    }
    var paymentDateEpoch by remember(tx.id) { mutableLongStateOf(tx.paymentDateEpoch) }

    val defaultTimeParts = remember(tx.id) {
        val raw = tx.invoiceTime
        if (!raw.isNullOrBlank() && ":" in raw) {
            val parts = raw.split(":")
            (parts.getOrNull(0)?.toIntOrNull() ?: 12) to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
        } else {
            val c = Calendar.getInstance().apply { timeInMillis = tx.paymentDateEpoch }
            c.get(Calendar.HOUR_OF_DAY) to c.get(Calendar.MINUTE)
        }
    }
    var invoiceHour by remember(tx.id) { mutableIntStateOf(defaultTimeParts.first) }
    var invoiceMinute by remember(tx.id) { mutableIntStateOf(defaultTimeParts.second) }

    var enableReminder by remember(tx.id) { mutableStateOf(tx.reminderEpoch != null) }
    val remCal = remember(tx.id) {
        Calendar.getInstance().apply { timeInMillis = tx.reminderEpoch ?: (System.currentTimeMillis() + 86_400_000L) }
    }
    var reminderHour by remember(tx.id) { mutableIntStateOf(if (tx.reminderEpoch != null) remCal.get(Calendar.HOUR_OF_DAY) else 9) }
    var reminderMinute by remember(tx.id) { mutableIntStateOf(if (tx.reminderEpoch != null) remCal.get(Calendar.MINUTE) else 0) }
    var enableReminderTime by remember(tx.id) {
        mutableStateOf(
            tx.reminderEpoch != null &&
                (remCal.get(Calendar.HOUR_OF_DAY) != 9 || remCal.get(Calendar.MINUTE) != 0)
        )
    }
    var reminderDateEpoch by remember(tx.id) { mutableLongStateOf(tx.reminderEpoch ?: (System.currentTimeMillis() + 86_400_000L)) }
    var activeLifecycleAction by remember { mutableStateOf<RentLifecycleAction?>(null) }

    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) }
    var activeTimePickerTarget by remember { mutableStateOf<String?>(null) }

    val isRentExpense = isExpense && category.contains("Kira", ignoreCase = true)
    val isSubscriptionExpense = isExpense && (
        category.contains("Abonelik", ignoreCase = true) ||
            category.contains("İnternet", ignoreCase = true) ||
            category.contains("Telefon", ignoreCase = true) ||
            category.contains("TV", ignoreCase = true)
        )
    val isUtility = isExpense && !isRentExpense && (UtilityBrandCatalog.isUtilityCategory(category) || utilityProvider.isNotBlank())
    val isEnergyUtility = isUtility && !isSubscriptionExpense
    val isTransfer = kind == "TRANSFER"
    val isRentIncome = !isExpense && !isTransfer && category.contains("Kira", ignoreCase = true)
    val accent = when {
        isExpense -> ExpenseRed
        isTransfer -> InfoBlue
        else -> IncomeGreen
    }

    val salaryVisible = LocalSalaryVisible.current
    val isSalaryLocked = remember(tx.id, tx.kind, tx.category, tx.title, tx.notes) { tx.isSalaryTransaction() }
    val handleSave: () -> Unit = {
        val amt = if (isSalaryLocked) tx.amount else (parseLocalizedDouble(amountStr) ?: tx.amount)
        val vat = if (isExpense) (parseLocalizedDouble(vatRateStr)?.coerceIn(0.0, 100.0) ?: 0.0) else 0.0
        val chosenAcc = accounts.firstOrNull { it.id == selectedAccountId }
        val remEpoch = if (enableReminder) {
            Calendar.getInstance().apply {
                timeInMillis = reminderDateEpoch
                set(Calendar.HOUR_OF_DAY, if (enableReminderTime) reminderHour else 9)
                set(Calendar.MINUTE, if (enableReminderTime) reminderMinute else 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else null

        val parsedDueDay = if (isRegular) dueDayStr.toIntOrNull()?.coerceIn(1, 31) else null
        val isBillInstruction = isExpense && isRegular && (variableBill || autoPay || isEnergyUtility || isRentExpense)
        val syncedPaymentEpoch = if (isBillInstruction && parsedDueDay != null) {
            Calendar.getInstance().apply {
                timeInMillis = paymentDateEpoch.takeIf { it > 0L } ?: recordDateEpoch
                set(Calendar.DAY_OF_MONTH, parsedDueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else paymentDateEpoch
        val effectiveRemHour = if (enableReminderTime) reminderHour else 9
        val effectiveRemMinute = if (enableReminderTime) reminderMinute else 0
        val effectiveRemEpoch = when {
            tx.contractEnded || !enableReminder -> null
            isRegular && parsedDueDay != null -> {
                val now = System.currentTimeMillis()
                Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.HOUR_OF_DAY, effectiveRemHour)
                    set(Calendar.MINUTE, effectiveRemMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    set(Calendar.DAY_OF_MONTH, parsedDueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                    if (timeInMillis <= now) {
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, 1)
                        set(Calendar.DAY_OF_MONTH, parsedDueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                    }
                }.timeInMillis
            }
            isBillInstruction -> Calendar.getInstance().apply {
                timeInMillis = syncedPaymentEpoch
                set(Calendar.HOUR_OF_DAY, effectiveRemHour)
                set(Calendar.MINUTE, effectiveRemMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            else -> remEpoch
        }

        onSave(
            tx.copy(
                kind = kind,
                regular = isRegular,
                title = title.ifBlank { category },
                category = category,
                notes = notes.trim().takeIf { it.isNotBlank() },
                amount = amt,
                currency = currency,
                vatRate = vat,
                vatAmount = if (isExpense && kotlin.math.abs(amt - tx.amount) < 0.005 && kotlin.math.abs(vat - tx.vatRate) < 0.01) {
                    tx.vatAmount
                } else 0.0,
                lineItemsJson = if (isExpense) com.example.model.ReceiptLineItemCodec.encode(editLineItems) else tx.lineItemsJson,
                accountId = selectedAccountId,
                targetAccountId = if (isTransfer) selectedTargetAccountId else null,
                cardLast4 = chosenAcc?.last4Digits,
                familyMember = selectedFamily.takeIf { it.isNotBlank() },
                recipient = recipient.trim().takeIf { it.isNotBlank() },
                invoiceNo = invoiceNo.trim().takeIf { it.isNotBlank() },
                invoiceTime = "%02d:%02d".format(invoiceHour, invoiceMinute),
                contractNo = if (isExpense && isRegular && (isEnergyUtility || isSubscriptionExpense || isRentExpense || autoPay || variableBill)) contractNo.trim().takeIf { it.isNotBlank() } else null,
                installationNo = if (isExpense && isRegular && (isEnergyUtility || isSubscriptionExpense)) installationNo.trim().takeIf { it.isNotBlank() } else null,
                utilityProvider = if (isUtility || isSubscriptionExpense) utilityProvider.trim().takeIf { it.isNotBlank() } else null,
                consumptionAmount = if (isUtility) parseLocalizedDouble(consumptionAmountStr) else null,
                consumptionUnit = if (isUtility) consumptionUnit.trim().takeIf { it.isNotBlank() } else null,
                readingDays = if (isUtility) readingDaysStr.toIntOrNull()?.coerceIn(1, 366) else null,
                tenantName = if (isRentIncome) tenantName.trim().takeIf { it.isNotBlank() } else null,
                rentRaiseMonth = if (isRentIncome || isRentExpense) rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) else null,
                rentRaiseDay = if (isRentIncome || isRentExpense) rentRaiseDayStr.toIntOrNull()?.coerceIn(1, 31) else null,
                lastRaiseAppliedYear = if (isRentIncome || isRentExpense) {
                    val rm = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12)
                    val rd = rentRaiseDayStr.toIntOrNull()?.coerceIn(1, 31)
                    if (rm != null && rd != null) {
                        val nowCal = Calendar.getInstance()
                        val cy = nowCal.get(Calendar.YEAR)
                        val cm = nowCal.get(Calendar.MONTH) + 1
                        val cd = nowCal.get(Calendar.DAY_OF_MONTH)
                        val changed = rm != tx.rentRaiseMonth || rd != tx.rentRaiseDay
                        if (changed && (cm > rm || (cm == rm && cd >= rd))) cy
                        else if (changed && (cm < rm || (cm == rm && cd < rd))) null
                        else tx.lastRaiseAppliedYear
                    } else null
                } else null,
                recordDateEpoch = tx.recordDateEpoch ?: recordDateEpoch,
                invoiceDateEpoch = recordDateEpoch,
                paymentDateEpoch = syncedPaymentEpoch,
                dueDay = parsedDueDay,
                autoPay = autoPay && !tx.contractEnded,
                isPaid = if (isTransfer) true else if (isExpense) isPaid else false,
                variableBill = variableBill,
                reminderEpoch = effectiveRemEpoch
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = when {
                isExpense -> if (isEn) "Edit Expense Details" else "Gider Detaylarını Düzenle"
                isTransfer -> if (isEn) "Edit Transfer Details" else "Aktarım Detaylarını Düzenle"
                else -> if (isEn) "Edit Income Details" else "Gelir Detaylarını Düzenle"
            },
            accentColor = accent,
            onDismiss = onDismiss,
            footer = {
                ModalActionFooter(
                    cancelText = strings.cancel,
                    saveText = strings.save,
                    accentColor = accent,
                    onCancel = onDismiss,
                    onSave = handleSave
                )
            }
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 490.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = kind == "EXPENSE", onClick = { kind = "EXPENSE" }, label = { Text(if (isEn) "Expense" else "Gider") })
                    FilterChip(selected = kind == "INCOME", onClick = { kind = "INCOME" }, label = { Text(if (isEn) "Income" else "Gelir") })
                    if (tx.kind == "TRANSFER" || isTransfer) {
                        FilterChip(selected = kind == "TRANSFER", onClick = { kind = "TRANSFER" }, label = { Text(if (isEn) "Transfer" else "Aktarım") })
                    }
                    FilterChip(selected = isRegular, onClick = { isRegular = !isRegular }, label = { Text(if (isRegular) strings.regularLabel else strings.irregularLabel) })
                }

                ModalLabeledField(if (isEn) "Category" else "Kategori") {
                    val catSpec = CategoryIconCatalog.resolve(category)
                    ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                        OutlinedTextField(
                            value = localizedCategoryName(category, lang),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = catSpec.icon,
                                    contentDescription = null,
                                    tint = catSpec.color,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            categories.forEach { cat ->
                                val spec = CategoryIconCatalog.resolve(cat)
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = null,
                                            tint = spec.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = { Text(localizedCategoryName(cat, lang)) },
                                    onClick = { category = cat; catExpanded = false }
                                )
                            }
                            if (onAddCustomCategory != null) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = if (isEn) "+ Add Category" else "+ Kategori Ekle",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        catExpanded = false
                                        showCustomCategoryDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
                if (showCustomCategoryDialog && onAddCustomCategory != null) {
                    com.example.ui.components.CustomCategoryDialog(
                        kind = if (isExpense) "EXPENSE" else "INCOME",
                        isRegular = isRegular,
                        onDismiss = { showCustomCategoryDialog = false },
                        onSave = { newCat ->
                            onAddCustomCategory(newCat)
                            category = newCat.name
                            showCustomCategoryDialog = false
                        }
                    )
                }

                ModalLabeledField(if (isEn) "Title" else "Başlık") {
                    OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                if (isRentIncome) {
                    ModalSectionCard(accentColor = IncomeGreen) {
                        ModalLabeledField(if (isEn) "Tenant Full Name (Optional)" else "Kiracı Adı Soyadı (Opsiyonel)") {
                            OutlinedTextField(value = tenantName, onValueChange = { tenantName = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Payment Day (1-31)" else "Ayın Kaçında Ödenir?", Modifier.weight(1.2f)) {
                                OutlinedTextField(value = dueDayStr, onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Raise Day" else "Zam Günü (Ops.)", Modifier.weight(0.9f)) {
                                OutlinedTextField(value = rentRaiseDayStr, onValueChange = { rentRaiseDayStr = it.filter { c -> c.isDigit() }.take(2) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        ModalLabeledField(if (isEn) "Annual Raise Month" else "Hangi Ayda Zamlanır?") {
                            MonthPickerDropdown(
                                selectedMonth = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) ?: 1,
                                onMonthSelected = { rentRaiseMonthStr = it.toString() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (isRegular) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { activeLifecycleAction = RentLifecycleAction.TENANT_LEFT },
                                    modifier = Modifier.weight(1f).testTag("rent_tenant_left_button")
                                ) {
                                    Text(if (isEn) "Tenant Left" else "Kiracı Çıktı", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { activeLifecycleAction = RentLifecycleAction.TENANT_CHANGED },
                                    modifier = Modifier.weight(1f).testTag("rent_tenant_changed_button")
                                ) {
                                    Text(if (isEn) "New Tenant" else "Kiracı Değişti", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (isRentExpense) {
                    ModalSectionCard(accentColor = ExpenseRed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Landlord (Optional)" else "Ev Sahibi (Ops.)", Modifier.weight(1.2f)) {
                                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Contract No" else "Kontrat No", Modifier.weight(1f)) {
                                OutlinedTextField(value = contractNo, onValueChange = { contractNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Payment Day (1-31)" else "Ayın Kaçında Ödenir?", Modifier.weight(1.2f)) {
                                OutlinedTextField(value = dueDayStr, onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Raise Day" else "Zam Günü (Ops.)", Modifier.weight(0.9f)) {
                                OutlinedTextField(value = rentRaiseDayStr, onValueChange = { rentRaiseDayStr = it.filter { c -> c.isDigit() }.take(2) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        ModalLabeledField(if (isEn) "Annual Raise Month" else "Hangi Ayda Zamlanır?") {
                            MonthPickerDropdown(
                                selectedMonth = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) ?: 1,
                                onMonthSelected = { rentRaiseMonthStr = it.toString() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (isRegular) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { activeLifecycleAction = RentLifecycleAction.MOVED_OWN_HOME },
                                    modifier = Modifier.weight(1f).testTag("rent_moved_own_button")
                                ) {
                                    Text(if (isEn) "Own Home" else "Kendi Evim", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { activeLifecycleAction = RentLifecycleAction.MOVED_NEW_RENTAL },
                                    modifier = Modifier.weight(1f).testTag("rent_moved_new_button")
                                ) {
                                    Text(if (isEn) "New Rental" else "Yeni Kira", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (isUtility) {
                    val presets = UtilityBrandCatalog.providersForCategory(category)
                    ModalSectionCard(accentColor = InfoBlue) {
                        ModalLabeledField(if (isEn) "Provider / Institution" else "Kurum / Sağlayıcı Adı") {
                            UtilityProviderDropdownField(
                                value = utilityProvider,
                                category = category,
                                presets = presets,
                                onValueChange = { utilityProvider = it },
                                onPresetSelected = { spec ->
                                    utilityProvider = spec.name
                                    consumptionUnit = spec.defaultUnit
                                    isRegular = true
                                },
                                placeholderText = if (isEn) "Select or type provider" else "Kurum seçin veya yazın",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Consumption" else "Tüketim", Modifier.weight(1.2f)) {
                                OutlinedTextField(
                                    value = consumptionAmountStr,
                                    onValueChange = { consumptionAmountStr = sanitizeDecimalInput(it) },
                                    visualTransformation = numberTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            ModalLabeledField(if (isEn) "Unit" else "Birim", Modifier.weight(0.75f)) {
                                OutlinedTextField(value = consumptionUnit, onValueChange = { consumptionUnit = it.take(8) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Days" else "Gün", Modifier.weight(0.75f)) {
                                OutlinedTextField(value = readingDaysStr, onValueChange = { readingDaysStr = it.filter { c -> c.isDigit() }.take(3) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalLabeledField(if (isEn) "Amount" else "Tutar", Modifier.weight(1.3f)) {
                        if (isSalaryLocked) {
                            OutlinedTextField(
                                value = if (salaryVisible) FinanceFormatters.formatMoney(tx.amount, tx.currency) else "•••••• ₺",
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                supportingText = {
                                    Text(if (isEn) "Edit in Work & Salary" else "İş & Maaş bölümünden düzenlenir")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = amountStr,
                                onValueChange = { amountStr = sanitizeDecimalInput(it) },
                                visualTransformation = numberTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ModalLabeledField(if (isEn) "Currency" else "Birim", Modifier.weight(1f)) {
                        CurrencyDropdownField(
                            selectedCurrency = currency,
                            options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN"),
                            isEn = isEn,
                            onSelectCurrency = { code -> currency = code },
                            compactDisplay = true,
                            testTag = "tx_editor_currency_dropdown"
                        )
                    }
                }

                if (accounts.isNotEmpty()) {
                    var accExp by remember { mutableStateOf(false) }
                    val chosen = accounts.firstOrNull { it.id == selectedAccountId }
                    ModalLabeledField(
                        when {
                            isTransfer -> if (isEn) "Source Account" else "Kaynak Hesap"
                            isExpense -> if (isEn) "Paid With Card / Account" else "Ödenen Kart / Hesap"
                            else -> if (isEn) "Deposited Account" else "Yatırılan Hesap"
                        }
                    ) {
                        ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = !accExp }) {
                            OutlinedTextField(
                                value = chosen?.let { "${it.bankName} • ${it.accountName}" + (it.last4Digits?.let { l4 -> " *$l4" } ?: "") }
                                    ?: if (isEn) "None" else "Kart / Hesap Seçilmedi",
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = chosen?.let { acc ->
                                    {
                                        BankLogoBadge(
                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                            size = 24.dp
                                        )
                                    }
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                                DropdownMenuItem(text = { Text(if (isEn) "None" else "Seçim Yok") }, onClick = { selectedAccountId = null; accExp = false })
                                accounts.filter { !it.deleted && !it.archived }.forEach { acc ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            BankLogoBadge(
                                                brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                                size = 24.dp
                                            )
                                        },
                                        text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                                        onClick = { selectedAccountId = acc.id; accExp = false }
                                    )
                                }
                            }
                        }
                    }
                    if (isTransfer) {
                        var targetAccExp by remember { mutableStateOf(false) }
                        val chosenTarget = accounts.firstOrNull { it.id == selectedTargetAccountId }
                        ModalLabeledField(if (isEn) "Target Account" else "Hedef Hesap") {
                            ExposedDropdownMenuBox(expanded = targetAccExp, onExpandedChange = { targetAccExp = !targetAccExp }) {
                                OutlinedTextField(
                                    value = chosenTarget?.let { "${it.bankName} • ${it.accountName}" + (it.last4Digits?.let { l4 -> " *$l4" } ?: "") }
                                        ?: if (isEn) "None" else "Hedef Hesap Seçilmedi",
                                    onValueChange = {},
                                    readOnly = true,
                                    leadingIcon = chosenTarget?.let { acc ->
                                        {
                                            BankLogoBadge(
                                                brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                                size = 24.dp
                                            )
                                        }
                                    },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(targetAccExp) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )
                                ExposedDropdownMenu(expanded = targetAccExp, onDismissRequest = { targetAccExp = false }) {
                                    DropdownMenuItem(text = { Text(if (isEn) "None" else "Seçim Yok") }, onClick = { selectedTargetAccountId = null; targetAccExp = false })
                                    accounts.filter { !it.deleted && !it.archived }.forEach { acc ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                BankLogoBadge(
                                                    brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                                    size = 24.dp
                                                )
                                            },
                                            text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                                            onClick = { selectedTargetAccountId = acc.id; targetAccExp = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isRentIncome && !isRentExpense) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (isExpense) {
                            OutlinedButton(onClick = { activeDatePickerTarget = "RECORD" }, modifier = Modifier.weight(1f)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (isEn) "Issue Date" else "Kesilme Tarihi", style = MaterialTheme.typography.labelSmall)
                                    Text(FinanceFormatters.formatDate(recordDateEpoch), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        OutlinedButton(onClick = { activeDatePickerTarget = "PAYMENT" }, modifier = Modifier.weight(1f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isEn) "Payment Date" else "Ödeme Tarihi", style = MaterialTheme.typography.labelSmall)
                                Text(FinanceFormatters.formatDate(paymentDateEpoch), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (isExpense) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "VAT (%)" else "KDV (%)", Modifier.weight(0.9f)) {
                            OutlinedTextField(value = vatRateStr, onValueChange = { vatRateStr = sanitizeDecimalInput(it) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        ModalLabeledField(if (isEn) "Invoice / Receipt No" else "Fatura / Fiş No", Modifier.weight(1.4f)) {
                            OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Mark as Paid" else "Ödendi Olarak İşaretle",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) {
                                    "Paid bills are excluded from current card debt."
                                } else {
                                    "Ödenmiş faturalar güncel kart borcuna yansıtılmaz."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPaid,
                            onCheckedChange = { isPaid = it },
                            modifier = Modifier.testTag("editor_is_paid_switch")
                        )
                    }
                    ReceiptLineItemsPreviewCard(
                        items = editLineItems,
                        currency = currency,
                        editable = true,
                        onUpdateItems = { editLineItems = it }
                    )
                }

                if (isRegular) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!isRentIncome) {
                            ModalLabeledField(if (isEn) "Due Day" else "Ödeme Günü", Modifier.weight(1f)) {
                                OutlinedTextField(value = dueDayStr, onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEn) "Auto-Pay" else "Otomatik Talimat", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (isExpense && isEnergyUtility) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isEn) "Variable Amount Bill" else "Değişken Tutarlı Fatura", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = variableBill, onCheckedChange = { variableBill = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Contract No (Opt.)" else "Sözleşme No (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = contractNo, onValueChange = { contractNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Meter / Sub. No (Opt.)" else "Tesisat / Abone No (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = installationNo, onValueChange = { installationNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    } else if (isExpense && isRentExpense) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Landlord (Opt.)" else "Ev Sahibi (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Contract No (Opt.)" else "Kontrat No (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = contractNo, onValueChange = { contractNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    } else if (isExpense && isSubscriptionExpense) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModalLabeledField(if (isEn) "Provider (Opt.)" else "Sağlayıcı (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = utilityProvider, onValueChange = { utilityProvider = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            ModalLabeledField(if (isEn) "Subscriber No (Opt.)" else "Abone No (Ops.)", Modifier.weight(1f)) {
                                OutlinedTextField(value = installationNo, onValueChange = { installationNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }

                run {
                    var famExp by remember { mutableStateOf(false) }
                    val familyChoiceLabel = when {
                        selectedFamily.isBlank() -> if (isEn) "Personal" else "Kişisel"
                        selectedFamily == "Aile" -> if (isEn) "Family" else "Aile"
                        else -> selectedFamily
                    }
                    ModalLabeledField(if (isEn) "Family / Member" else "Aile / Birey") {
                        ExposedDropdownMenuBox(expanded = famExp, onExpandedChange = { famExp = !famExp }) {
                            OutlinedTextField(
                                value = familyChoiceLabel,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(famExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = famExp, onDismissRequest = { famExp = false }) {
                                DropdownMenuItem(text = { Text(if (isEn) "Personal" else "Kişisel") }, onClick = { selectedFamily = ""; famExp = false })
                                DropdownMenuItem(text = { Text(if (isEn) "Family" else "Aile") }, onClick = { selectedFamily = "Aile"; famExp = false })
                                familyMembers.forEach { m ->
                                    DropdownMenuItem(text = { Text("${m.name} (${m.relation})") }, onClick = { selectedFamily = m.name; famExp = false })
                                }
                            }
                        }
                    }
                }

                ModalLabeledField(if (isEn) "Notes / Description" else "Açıklama / Not") {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }

                ModalSectionCard {
                    val selectedRecurringDay = dueDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 15
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = if (isRegular) {
                                        if (isEn) "Monthly Reminder" else "Aylık Tekrarlayan Hatırlatma"
                                    } else {
                                        if (isEn) "Reminder (Optional)" else "Hatırlatma (Opsiyonel)"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (enableReminder) {
                                        if (isRegular) {
                                            if (isEn) "Every month on day $selectedRecurringDay" else "Her ayın $selectedRecurringDay. günü"
                                        } else {
                                            FinanceFormatters.formatDate(reminderDateEpoch)
                                        }
                                    } else {
                                        if (isEn) "Off" else "Kapalı"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
                    }
                    if (enableReminder) {
                        if (isRegular) {
                            var recDayMenuOpen by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = recDayMenuOpen,
                                onExpandedChange = { recDayMenuOpen = !recDayMenuOpen }
                            ) {
                                OutlinedTextField(
                                    value = if (isEn) "Every month on day $selectedRecurringDay" else "Her ayın $selectedRecurringDay. günü",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(if (isEn) "Repeat Day" else "Hatırlatma Günü (Her Ay)") },
                                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(recDayMenuOpen) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor().testTag("editor_monthly_reminder_day")
                                )
                                ExposedDropdownMenu(
                                    expanded = recDayMenuOpen,
                                    onDismissRequest = { recDayMenuOpen = false }
                                ) {
                                    (1..31).forEach { day ->
                                        DropdownMenuItem(
                                            text = { Text(if (isEn) "Day $day of every month" else "Her ayın $day. günü") },
                                            onClick = {
                                                dueDayStr = day.toString()
                                                recDayMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = { activeDatePickerTarget = "REMINDER" }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(FinanceFormatters.formatDate(reminderDateEpoch))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isEn) "Set Time (Optional)" else "Saat Seç (Opsiyonel)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = enableReminderTime, onCheckedChange = { enableReminderTime = it })
                        }
                        if (enableReminderTime) {
                            OutlinedButton(onClick = { activeTimePickerTarget = "REMINDER" }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("%02d:%02d".format(reminderHour, reminderMinute))
                            }
                        }
                    }
                }
            }
        }
    }

    activeLifecycleAction?.let { action ->
        RentLifecycleDialog(
            action = action,
            currentTx = tx,
            accounts = accounts,
            onConfirm = { closedOld, newTx ->
                activeLifecycleAction = null
                onSave(closedOld)
                if (newTx != null) {
                    onCreateNewTx?.invoke(newTx)
                }
            },
            onDismiss = { activeLifecycleAction = null }
        )
    }

    activeDatePickerTarget?.let { target ->
        val initial = when (target) {
            "RECORD" -> recordDateEpoch
            "PAYMENT" -> paymentDateEpoch
            else -> reminderDateEpoch
        }
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        when (target) {
                            "RECORD" -> recordDateEpoch = millis
                            "PAYMENT" -> paymentDateEpoch = millis
                            else -> reminderDateEpoch = millis
                        }
                    }
                    activeDatePickerTarget = null
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { activeDatePickerTarget = null }) { Text(strings.cancel) } }
        ) { DatePicker(state = dpState) }
    }

    activeTimePickerTarget?.let { target ->
        val initH = if (target == "INVOICE") invoiceHour else reminderHour
        val initM = if (target == "INVOICE") invoiceMinute else reminderMinute
        val tpState = rememberTimePickerState(initialHour = initH, initialMinute = initM, is24Hour = true)
        AlertDialog(
            onDismissRequest = { activeTimePickerTarget = null },
            title = { Text(if (target == "INVOICE") (if (isEn) "Invoice / Entry Time" else "Fatura / İşlem Saati") else (if (isEn) "Reminder Time" else "Hatırlatma Saati")) },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    if (target == "INVOICE") { invoiceHour = tpState.hour; invoiceMinute = tpState.minute }
                    else { reminderHour = tpState.hour; reminderMinute = tpState.minute }
                    activeTimePickerTarget = null
                }) { Text(strings.ok) }
            },
            dismissButton = { TextButton(onClick = { activeTimePickerTarget = null }) { Text(strings.cancel) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtEditorDialog(
    debt: DebtRecord,
    accounts: List<BankAccount> = emptyList(),
    familyMembers: List<FamilyMember> = emptyList(),
    onSave: (DebtRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    var direction by remember(debt.id) { mutableStateOf(debt.directionEnum) }
    var isRegular by remember(debt.id) { mutableStateOf(debt.regular) }
    var editPerson by remember(debt.id) { mutableStateOf(debt.personOrBank) }
    var editPhone by remember(debt.id) { mutableStateOf(debt.contactPhone.orEmpty()) }
    var editTitle by remember(debt.id) { mutableStateOf(debt.title) }
    var editOriginal by remember(debt.id) { mutableStateOf(formatEditableDecimal(debt.originalAmount).ifBlank { "0" }) }
    var editRemaining by remember(debt.id) { mutableStateOf(formatEditableDecimal(debt.remainingAmount).ifBlank { "0" }) }
    var editCurrency by remember(debt.id) { mutableStateOf(debt.currency) }
    var editBorrowEpoch by remember(debt.id) { mutableLongStateOf(debt.borrowDateEpoch) }

    var hasDueDate by remember(debt.id) { mutableStateOf(debt.dueDateEpoch != null) }
    var editDueEpoch by remember(debt.id) { mutableLongStateOf(debt.dueDateEpoch ?: (System.currentTimeMillis() + 30 * 86_400_000L)) }
    val dueCal = remember(debt.id) {
        Calendar.getInstance().apply { timeInMillis = debt.dueDateEpoch ?: (System.currentTimeMillis() + 30 * 86_400_000L) }
    }
    var dueHour by remember(debt.id) { mutableIntStateOf(dueCal.get(Calendar.HOUR_OF_DAY)) }
    var dueMinute by remember(debt.id) { mutableIntStateOf(dueCal.get(Calendar.MINUTE)) }
    var reminderDaysBefore by remember(debt.id) { mutableIntStateOf(debt.reminderDaysBefore ?: 0) }
    var notificationEnabled by remember(debt.id) { mutableStateOf(debt.notificationEnabled) }
    var editFinalDueEpoch by remember(debt.id) { mutableStateOf(debt.finalDueDateEpoch) }

    var editInstallmentCount by remember(debt.id) { mutableStateOf(debt.installmentCount?.toString() ?: "") }
    var editPaidInstallments by remember(debt.id) { mutableStateOf(debt.paidInstallments?.toString() ?: "0") }
    var editInstallmentAmount by remember(debt.id) { mutableStateOf(debt.installmentAmount?.let { formatEditableDecimal(it) }.orEmpty()) }
    var editDeductionFee by remember(debt.id) { mutableStateOf(debt.deductionFee?.let { formatEditableDecimal(it) }.orEmpty()) }
    var editAutoPayAccountId by remember(debt.id) { mutableStateOf(debt.autoPayAccountId) }
    var editFamilyMember by remember(debt.id) { mutableStateOf(debt.familyMember.orEmpty()) }
    var editNotes by remember(debt.id) { mutableStateOf(debt.notes.orEmpty()) }

    var datePickerTarget by remember { mutableStateOf<String?>(null) } // BORROW | DUE | FINAL_DUE
    var showDueTimePicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var showContactsPicker by remember { mutableStateOf(false) }
    var contactsList by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }
    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactsList = DeviceBridge.readContacts(context)
        }
    }

    val isLoan = direction == DebtDirection.LOAN
    val hasInstallments = isLoan || direction == DebtDirection.LENT
    val accent = if (direction == DebtDirection.LENT) IncomeGreen else ExpenseRed
    val activeAccounts = accounts.filter { !it.deleted && !it.archived && !it.disabled }

    val handleSave: () -> Unit = {
        val orig = parseLocalizedDouble(editOriginal) ?: debt.originalAmount
        val rem = parseLocalizedDouble(editRemaining) ?: debt.remainingAmount
        val instCnt = editInstallmentCount.toIntOrNull()?.takeIf { it > 0 }
        val paidCnt = editPaidInstallments.toIntOrNull()?.takeIf { it >= 0 }
        val instAmt = parseLocalizedDouble(editInstallmentAmount)?.takeIf { it > 0.0 }
        val fee = parseLocalizedDouble(editDeductionFee)?.takeIf { it > 0.0 }
        val totalRepay = if (hasInstallments && instCnt != null && instAmt != null) instCnt * instAmt else null
        val effRate = if (isLoan && orig > 0 && instCnt != null && instAmt != null) {
            FinanceFormatters.calculateEffectiveMonthlyInterest(orig, fee ?: 0.0, instCnt, instAmt)
        } else debt.interestRate

        val nextDueEpoch = if (hasDueDate) {
            Calendar.getInstance().apply {
                timeInMillis = editDueEpoch
                set(Calendar.HOUR_OF_DAY, dueHour)
                set(Calendar.MINUTE, dueMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else null
        val computedLoanMaturity = if (hasInstallments && nextDueEpoch != null && (instCnt ?: 0) > 0) {
            val remInst = ((instCnt ?: 0) - (paidCnt ?: 0)).coerceAtLeast(1)
            Calendar.getInstance().apply {
                timeInMillis = nextDueEpoch
                add(Calendar.MONTH, remInst - 1)
            }.timeInMillis
        } else null
        val resolvedFinalDueEpoch = editFinalDueEpoch ?: computedLoanMaturity

        onSave(
            debt.copy(
                direction = direction.name,
                regular = isRegular,
                personOrBank = editPerson.ifBlank { debt.personOrBank },
                contactPhone = editPhone.trim().takeIf { it.isNotBlank() },
                title = editTitle.ifBlank { debt.title },
                currency = editCurrency,
                originalAmount = orig,
                remainingAmount = rem,
                borrowDateEpoch = editBorrowEpoch,
                dueDateEpoch = nextDueEpoch,
                finalDueDateEpoch = resolvedFinalDueEpoch,
                reminderDaysBefore = if (hasDueDate) reminderDaysBefore else null,
                notificationEnabled = hasDueDate && notificationEnabled,
                installmentCount = instCnt,
                paidInstallments = paidCnt,
                installmentAmount = instAmt,
                deductionFee = fee,
                totalRepayment = totalRepay,
                interestRate = effRate,
                autoPayAccountId = editAutoPayAccountId,
                familyMember = editFamilyMember.takeIf { it.isNotBlank() },
                savingsGoalTry = null,
                notes = editNotes.trim().takeIf { it.isNotBlank() }
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (isLoan) (if (isEn) "Edit Bank Loan" else "Kredi Bilgilerini Düzenle")
            else (if (isEn) "Edit Debt / Receivable" else "Borç / Alacak Düzenle"),
            accentColor = accent,
            onDismiss = onDismiss,
            footer = {
                ModalActionFooter(
                    cancelText = strings.cancel,
                    saveText = strings.save,
                    accentColor = accent,
                    onCancel = onDismiss,
                    onSave = handleSave
                )
            }
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 490.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DebtDirection.entries.forEach { d ->
                        FilterChip(
                            selected = direction == d,
                            onClick = { direction = d },
                            label = { Text(d.localizedLabel(lang)) }
                        )
                    }
                    FilterChip(
                        selected = isRegular,
                        onClick = { isRegular = !isRegular },
                        label = { Text(if (isRegular) strings.regularLabel else strings.irregularLabel) }
                    )
                }

                ModalLabeledField(if (isLoan) (if (isEn) "Bank Name" else "Banka Adı") else (if (isEn) "Person / Institution" else "Kişi / Kurum")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = editPerson, onValueChange = { editPerson = it }, singleLine = true, modifier = Modifier.weight(1f))
                        if (!isLoan) {
                            IconButton(onClick = {
                                contactsList = DeviceBridge.readContacts(context)
                                if (contactsList.isEmpty()) {
                                    contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                                showContactsPicker = true
                            }) {
                                Icon(Icons.Rounded.Contacts, contentDescription = if (isEn) "Pick from Contacts" else "Rehberden Kişi Seç")
                            }
                        }
                    }
                }
                if (!isLoan) {
                    ModalLabeledField(if (isEn) "Phone (Optional)" else "Telefon (Opsiyonel)") {
                        OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                ModalLabeledField(if (isEn) "Title" else "Başlık") {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModalLabeledField(if (isLoan) (if (isEn) "Principal" else "Çekilen Anapara") else (if (isEn) "Original" else "Başlangıç Tutarı"), Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = editOriginal,
                            onValueChange = { editOriginal = sanitizeDecimalInput(it) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ModalLabeledField(if (isEn) "Remaining ($editCurrency)" else "Kalan ($editCurrency)", Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = editRemaining,
                            onValueChange = { editRemaining = sanitizeDecimalInput(it) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                ModalLabeledField(if (isEn) "Currency" else "Birim") {
                    CurrencyDropdownField(
                        selectedCurrency = editCurrency,
                        options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN"),
                        isEn = isEn,
                        onSelectCurrency = { code -> editCurrency = code },
                        testTag = "debt_editor_currency_dropdown"
                    )
                }

                OutlinedButton(
                    onClick = { datePickerTarget = "BORROW" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${if (isEn) "Start Date" else "Başlangıç Tarihi"}: ${FinanceFormatters.formatDate(editBorrowEpoch)}")
                }

                if (hasInstallments) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "Total Installments" else "Toplam Taksit", Modifier.weight(1f)) {
                            OutlinedTextField(value = editInstallmentCount, onValueChange = { editInstallmentCount = it.filter { c -> c.isDigit() } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        ModalLabeledField(if (isEn) "Paid Installments" else "Ödenen Taksit", Modifier.weight(1f)) {
                            OutlinedTextField(value = editPaidInstallments, onValueChange = { editPaidInstallments = it.filter { c -> c.isDigit() } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(
                            if (isEn) "Monthly Installment ($editCurrency)" else "Taksit Tutarı ($editCurrency)",
                            Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = editInstallmentAmount,
                                onValueChange = { editInstallmentAmount = sanitizeDecimalInput(it) },
                                visualTransformation = numberTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (isLoan) {
                            ModalLabeledField(if (isEn) "Fees / Deductions" else "Kesinti / Masraf", Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = editDeductionFee,
                                    onValueChange = { editDeductionFee = sanitizeDecimalInput(it) },
                                    visualTransformation = numberTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    val previewInstCount = editInstallmentCount.toIntOrNull() ?: 0
                    val previewInstAmt = parseLocalizedDouble(editInstallmentAmount) ?: 0.0
                    if (previewInstCount > 0 && previewInstAmt > 0.0) {
                        val previewPaidCount = (editPaidInstallments.toIntOrNull() ?: 0).coerceIn(0, previewInstCount)
                        val totalPreview = previewInstCount * previewInstAmt
                        val remPreview = ((previewInstCount - previewPaidCount) * previewInstAmt).coerceAtLeast(0.0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Total: ${FinanceFormatters.formatMoney(totalPreview, editCurrency)}"
                                    else "Toplam: ${FinanceFormatters.formatMoney(totalPreview, editCurrency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isEn) "Remaining: ${FinanceFormatters.formatMoney(remPreview, editCurrency)}"
                                    else "Kalan: ${FinanceFormatters.formatMoney(remPreview, editCurrency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }
                }

                if (hasInstallments) {
                    val previewInst = editInstallmentCount.toIntOrNull()?.coerceAtLeast(1) ?: 0
                    val previewPaid = editPaidInstallments.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val autoFinalDue = if (hasDueDate && previewInst > 0) {
                        val remInst = (previewInst - previewPaid).coerceAtLeast(1)
                        Calendar.getInstance().apply {
                            timeInMillis = editDueEpoch
                            add(Calendar.MONTH, remInst - 1)
                        }.timeInMillis
                    } else null
                    val displayFinalDue = editFinalDueEpoch ?: autoFinalDue
                    OutlinedButton(
                        onClick = { datePickerTarget = "FINAL_DUE" },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${if (isLoan) (if (isEn) "Loan Final Due Date" else "Kredi Son Ödeme Tarihi") else (if (isEn) "Final Due Date" else "Son Taksit / Vade Tarihi")}: ${displayFinalDue?.let { FinanceFormatters.formatDate(it) } ?: "—"}" +
                                if (editFinalDueEpoch == null && autoFinalDue != null) (if (isEn) " (Auto)" else " (Oto)") else ""
                        )
                    }
                }

                ModalSectionCard(accentColor = InfoBlue) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (isLoan) (if (isEn) "Next Installment Date & Alert" else "Sıradaki Taksit Tarihi & Bildirim")
                            else (if (isEn) "Due Date & Reminder" else "Son Ödeme Tarihi & Hatırlatma"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Switch(checked = hasDueDate, onCheckedChange = { hasDueDate = it })
                    }
                    if (hasDueDate) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { datePickerTarget = "DUE" }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(FinanceFormatters.formatDate(editDueEpoch))
                            }
                            OutlinedButton(onClick = { showDueTimePicker = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Schedule, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("%02d:%02d".format(dueHour, dueMinute))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(16.dp), tint = InfoBlue)
                                Text(if (isEn) "Notify Before Due" else "Vade Bildirimi Gönder", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = notificationEnabled, onCheckedChange = { notificationEnabled = it })
                        }
                        if (notificationEnabled) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 1, 3, 7).forEach { days ->
                                    FilterChip(
                                        selected = reminderDaysBefore == days,
                                        onClick = { reminderDaysBefore = days },
                                        label = {
                                            Text(
                                                text = if (days == 0) (if (isEn) "Same day" else "Aynı gün")
                                                else (if (isEn) "${days}d" else "$days gün"),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeAccounts.isNotEmpty()) {
                    var accExp by remember { mutableStateOf(false) }
                    val checkingFirst = activeAccounts.sortedByDescending {
                        it.accountType == AccountType.VADESIZ.name || it.flexLimit > 0.0
                    }
                    val chosen = checkingFirst.firstOrNull { it.id == editAutoPayAccountId }
                    ModalLabeledField(
                        if (isLoan) (if (isEn) "Auto-Pay Checking / KMH Account" else "Taksit Talimat Hesabı (Vadesiz / KMH)")
                        else (if (isEn) "Linked Payment Account" else "Ödeme Hesabı")
                    ) {
                        ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = !accExp }) {
                            OutlinedTextField(
                                value = chosen?.let { "${it.bankName} • ${it.accountName}" } ?: (if (isEn) "None" else "Seçilmedi"),
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = chosen?.let { acc ->
                                    {
                                        BankLogoBadge(
                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                            size = 24.dp
                                        )
                                    }
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                                DropdownMenuItem(text = { Text(if (isEn) "None" else "Yok") }, onClick = { editAutoPayAccountId = null; accExp = false })
                                checkingFirst.forEach { acc ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            BankLogoBadge(
                                                brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                                size = 24.dp
                                            )
                                        },
                                        text = { Text("${acc.bankName} - ${acc.accountName} (${acc.typeEnum.localizedLabel(lang)})") },
                                        onClick = { editAutoPayAccountId = acc.id; accExp = false }
                                    )
                                }
                            }
                        }
                    }
                }

                run {
                    var famExp by remember { mutableStateOf(false) }
                    val familyChoiceLabel = when {
                        editFamilyMember.isBlank() -> if (isEn) "Personal" else "Kişisel"
                        editFamilyMember == "Aile" -> if (isEn) "Family" else "Aile"
                        else -> editFamilyMember
                    }
                    ModalLabeledField(if (isEn) "Family / Member" else "Aile / Birey") {
                        ExposedDropdownMenuBox(expanded = famExp, onExpandedChange = { famExp = !famExp }) {
                            OutlinedTextField(
                                value = familyChoiceLabel,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(famExp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = famExp, onDismissRequest = { famExp = false }) {
                                DropdownMenuItem(text = { Text(if (isEn) "Personal" else "Kişisel") }, onClick = { editFamilyMember = ""; famExp = false })
                                DropdownMenuItem(text = { Text(if (isEn) "Family" else "Aile") }, onClick = { editFamilyMember = "Aile"; famExp = false })
                                familyMembers.forEach { m ->
                                    DropdownMenuItem(text = { Text(m.name) }, onClick = { editFamilyMember = m.name; famExp = false })
                                }
                            }
                        }
                    }
                }

                ModalLabeledField(if (isEn) "Notes / Description" else "Açıklama / Not") {
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    datePickerTarget?.let { target ->
        val initialMillis = when (target) {
            "BORROW" -> editBorrowEpoch
            "FINAL_DUE" -> editFinalDueEpoch ?: editDueEpoch
            else -> editDueEpoch
        }
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        when (target) {
                            "BORROW" -> editBorrowEpoch = it
                            "FINAL_DUE" -> editFinalDueEpoch = it
                            else -> editDueEpoch = it
                        }
                    }
                    datePickerTarget = null
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { datePickerTarget = null }) { Text(strings.cancel) } }
        ) { DatePicker(state = dpState) }
    }

    if (showDueTimePicker) {
        val tpState = rememberTimePickerState(initialHour = dueHour, initialMinute = dueMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showDueTimePicker = false },
            title = { Text(if (isEn) "Reminder Time" else "Hatırlatma Saati") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    dueHour = tpState.hour; dueMinute = tpState.minute; showDueTimePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = { TextButton(onClick = { showDueTimePicker = false }) { Text(strings.cancel) } }
        )
    }

    if (showContactsPicker) {
        ContactsPickerDialog(
            contacts = contactsList,
            accentColor = accent,
            onRequestPermissionAndReload = {
                contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                contactsList = DeviceBridge.readContacts(context)
            },
            onSelect = { c ->
                editPerson = c.name
                editPhone = c.phone
                showContactsPicker = false
            },
            onDismiss = { showContactsPicker = false }
        )
    }
}
