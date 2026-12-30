package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.BillPaymentStatus
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.InstructionStatusFilter
import com.example.model.calculateCurrentCardCycleDebt
import com.example.model.computeNextDueDateEpoch
import com.example.model.countExcludedPastOrPaidCardBills
import com.example.model.currentCycleStartEpoch
import com.example.model.isSalaryTransaction
import com.example.model.matchesInstructionFilter
import com.example.model.resolveBillStatus
import com.example.model.startOfTodayEpoch
import com.example.ui.components.AccountTypeDropdownField
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.BankBrandDropdownField
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CurrencyDropdownField
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.DualBarComparisonChart
import com.example.ui.components.ModalActionFooter
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.ModernPillSwitch
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.RecurringGrouping
import com.example.ui.components.StatusPill
import com.example.ui.components.TxListEntry
import com.example.ui.components.UtilityBrandBadge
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
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankAccountEditorDialog(
    existingAccount: BankAccount? = null,
    onSave: (BankAccount) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)

    var accType by remember(existingAccount) {
        mutableStateOf(existingAccount?.typeEnum ?: AccountType.VADESIZ)
    }
    var bankName by remember(existingAccount) { mutableStateOf(existingAccount?.bankName ?: "") }
    var accountName by remember(existingAccount) { mutableStateOf(existingAccount?.accountName ?: "") }
    var currency by remember(existingAccount) { mutableStateOf(existingAccount?.currency ?: "TRY") }
    var entryRateStr by remember(existingAccount) {
        mutableStateOf(existingAccount?.entryRate?.let { formatEditableDecimal(it) } ?: "")
    }
    val initialNormalized = remember(existingAccount) { existingAccount?.normalizedBalances() }
    var balanceStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.balance?.let { formatEditableDecimal(it) }?.ifBlank { "0" } ?: "0")
    }
    var hasFlexAccount by remember(initialNormalized) {
        mutableStateOf(
            (initialNormalized?.flexLimit ?: 0.0) > 0.009 ||
                (initialNormalized?.flexDebt ?: 0.0) > 0.009
        )
    }
    var flexLimitStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.flexLimit?.let { formatEditableDecimal(it) }?.ifBlank { "0" } ?: "0")
    }
    var flexDebtStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.flexDebt?.let { formatEditableDecimal(it) }?.ifBlank { "0" } ?: "0")
    }
    var flexStatementDayStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.flexStatementDay?.toString() ?: "10")
    }
    var creditLimitStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.creditLimit?.let { formatEditableDecimal(it) }?.ifBlank { "0" } ?: "0")
    }
    var currentDebtStr by remember(initialNormalized) {
        mutableStateOf(initialNormalized?.currentDebt?.let { formatEditableDecimal(it) }?.ifBlank { "0" } ?: "0")
    }
    var last4 by remember(existingAccount) { mutableStateOf(existingAccount?.last4Digits ?: "") }
    var statementDayStr by remember(existingAccount) {
        mutableStateOf(existingAccount?.statementDay?.toString() ?: "10")
    }
    var dueDayStr by remember(existingAccount) {
        mutableStateOf(existingAccount?.dueDay?.toString() ?: "20")
    }
    var interestStr by remember(existingAccount) {
        mutableStateOf(existingAccount?.interestRate?.let { formatEditableDecimal(it) }?.ifBlank { "45" } ?: "45")
    }
    var termDaysStr by remember(existingAccount) {
        mutableStateOf(existingAccount?.termDays?.toString() ?: "32")
    }
    var isSalaryAccount by remember(existingAccount) {
        mutableStateOf(existingAccount?.salaryAccount ?: false)
    }
    var isDisabled by remember(existingAccount) {
        mutableStateOf(existingAccount?.disabled ?: false)
    }
    var requireAuthToView by remember(existingAccount) {
        mutableStateOf(existingAccount?.requireAuthToView ?: false)
    }

    val numberTransformation = rememberTurkishNumberVisualTransformation()
    val previewBrand = BankBrandCatalog.resolve(bankName.ifBlank { if (isEn) "Bank" else "Banka" }, accountName)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            title = if (existingAccount == null) {
                if (isEn) "Add Bank / Card" else "Banka / Kart Ekle"
            } else {
                if (isEn) "Edit Account / Card" else "Hesap / Kartı Düzenle"
            },
            accentColor = previewBrand.primaryColor,
            onDismiss = onDismiss
        ) { requestDismiss ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live Corporate Card Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(previewBrand.primaryColor, previewBrand.secondaryColor)
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BankLogoBadge(brand = previewBrand, size = 34.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = bankName.ifBlank { previewBrand.displayName },
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = listOfNotNull(
                                        accountName.ifBlank { accType.localizedLabel(lang) },
                                        previewBrand.cardSeriesName
                                    ).joinToString(" • "),
                                    color = Color.White.copy(alpha = 0.84f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (isDisabled) {
                                Surface(
                                    color = ExpenseRed.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "Disabled" else "Kapalı",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (last4.isNotBlank()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "•••• $last4",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Side-by-side Bank (with logos) & Account Type (with icons) Dropdowns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModalLabeledField(
                            label = if (isEn) "Bank" else "Banka",
                            modifier = Modifier.weight(1f)
                        ) {
                            BankBrandDropdownField(
                                selectedBankName = bankName,
                                isEn = isEn,
                                onSelectBank = { bName -> bankName = bName },
                                onSelectOther = {
                                    if (BankBrandCatalog.presetBanks.any { it.equals(bankName.trim(), ignoreCase = true) }) {
                                        bankName = ""
                                    }
                                },
                                testTag = "account_bank_dropdown"
                            )
                        }
                        ModalLabeledField(
                            label = if (isEn) "Account Type" else "Hesap Türü",
                            modifier = Modifier.weight(1f)
                        ) {
                            AccountTypeDropdownField(
                                selectedType = accType,
                                lang = lang,
                                onSelectType = { t ->
                                    accType = t
                                    if ((t == AccountType.DOVIZ_EMTIA || t == AccountType.YATIRIM) && currency == "TRY") {
                                        currency = "USD"
                                    }
                                },
                                testTag = "account_type_dropdown"
                            )
                        }
                    }

                    ModalSectionCard(accentColor = previewBrand.primaryColor) {
                        ModalLabeledField(if (isEn) "Bank Name" else "Banka Adı") {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                placeholder = { Text(if (isEn) "e.g. Garanti BBVA" else "Örn: Garanti BBVA") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ModalLabeledField(if (isEn) "Account / Card Name" else "Hesap / Kart Adı") {
                            OutlinedTextField(
                                value = accountName,
                                onValueChange = { accountName = it },
                                placeholder = { Text(if (isEn) "Bonus, World, Gold Account..." else "Bonus, World, Altın Hesabı...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ModalLabeledField(if (isEn) "Last 4 Digits (Receipt Matching)" else "Son 4 Hane (Fiş Eşleştirme)") {
                            OutlinedTextField(
                                value = last4,
                                onValueChange = { last4 = it.filter { c -> c.isDigit() }.take(4) },
                                placeholder = { Text("1234") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (accType == AccountType.DOVIZ_EMTIA || accType == AccountType.YATIRIM || accType == AccountType.VADESIZ) {
                        ModalLabeledField(if (isEn) "Currency / Asset Unit" else "Para Birimi / Varlık Türü") {
                            CurrencyDropdownField(
                                selectedCurrency = currency,
                                options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN", "GUMUS"),
                                isEn = isEn,
                                onSelectCurrency = { code -> currency = code },
                                testTag = "account_currency_dropdown"
                            )
                        }
                    }

                    if (accType == AccountType.KREDI_KARTI) {
                        ModalSectionCard(accentColor = previewBrand.primaryColor) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModalLabeledField(
                                    label = if (isEn) "Limit (TRY)" else "Limit (TL)",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = creditLimitStr,
                                        onValueChange = { creditLimitStr = sanitizeDecimalInput(it) },
                                        visualTransformation = numberTransformation,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                ModalLabeledField(
                                    label = if (isEn) "Current Debt (TRY)" else "Dönem Borcu (TL)",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = currentDebtStr,
                                        onValueChange = { currentDebtStr = sanitizeDecimalInput(it) },
                                        visualTransformation = numberTransformation,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            ModalLabeledField(
                                label = if (isEn) "Positive Balance / Overpayment (TRY)" else "Artı Bakiye / Fazla Ödeme (TL)"
                            ) {
                                OutlinedTextField(
                                    value = balanceStr,
                                    onValueChange = { balanceStr = sanitizeDecimalInput(it) },
                                    placeholder = { Text("0") },
                                    visualTransformation = numberTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            run {
                                val cardDebtVal = (parseLocalizedDouble(currentDebtStr) ?: 0.0).coerceAtLeast(0.0)
                                val cardCreditVal = (parseLocalizedDouble(balanceStr) ?: 0.0).coerceAtLeast(0.0)
                                if (cardDebtVal > 0.009 && cardCreditVal > 0.009) {
                                    val netVal = cardCreditVal - cardDebtVal
                                    Text(
                                        text = when {
                                            netVal > 0.009 -> if (isEn) "Will net on save: ${FinanceFormatters.formatSignedMoney(netVal, "TRY")} (debt cleared)" else "Kaydedince netleşecek: ${FinanceFormatters.formatSignedMoney(netVal, "TRY")} (borç sıfırlanır)"
                                            netVal < -0.009 -> if (isEn) "Will net on save: ${FinanceFormatters.formatSignedMoney(netVal, "TRY")} (remaining debt)" else "Kaydedince netleşecek: ${FinanceFormatters.formatSignedMoney(netVal, "TRY")} (kalan borç)"
                                            else -> if (isEn) "Will net on save: 0,00 ₺ (debt fully cleared)" else "Kaydedince netleşecek: 0,00 ₺ (borç sıfırlanır)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (netVal >= -0.009) IncomeGreen else ExpenseRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModalLabeledField(
                                    label = if (isEn) "Statement Day" else "Ekstre Günü",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = statementDayStr,
                                        onValueChange = { statementDayStr = it.filter { c -> c.isDigit() }.take(2) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                ModalLabeledField(
                                    label = if (isEn) "Due Day" else "Son Ödeme",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = dueDayStr,
                                        onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        ModalSectionCard(accentColor = previewBrand.primaryColor) {
                            ModalLabeledField(
                                if (isEn) "Balance ($currency)" else "Bakiye ($currency)"
                            ) {
                                OutlinedTextField(
                                    value = balanceStr,
                                    onValueChange = { balanceStr = sanitizeDecimalInput(it) },
                                    visualTransformation = numberTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (currency != "TRY" || accType == AccountType.DOVIZ_EMTIA || accType == AccountType.YATIRIM) {
                                ModalLabeledField(
                                    if (isEn) "Purchase / Entry Rate (TRY)" else "Alış Kuru / Maliyet (TL)"
                                ) {
                                    OutlinedTextField(
                                        value = entryRateStr,
                                        onValueChange = { entryRateStr = sanitizeDecimalInput(it) },
                                        placeholder = { Text("Örn: 34,50") },
                                        visualTransformation = numberTransformation,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (accType == AccountType.VADESIZ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(
                                            role = Role.Switch,
                                            onClick = { hasFlexAccount = !hasFlexAccount }
                                        )
                                        .testTag("account_flex_toggle_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = if (isEn) "Overdraft / KMH" else "Esnek Hesap / KMH",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (hasFlexAccount) {
                                                if (isEn) "Enabled" else "Var (Limit ve borç aktif)"
                                            } else {
                                                if (isEn) "Disabled" else "Yok"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasFlexAccount) previewBrand.primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(26.dp)
                                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                        )
                                        ModernPillSwitch(
                                            checked = hasFlexAccount,
                                            activeColor = MaterialTheme.colorScheme.primary,
                                            onCheckedChange = { hasFlexAccount = it },
                                            modifier = Modifier.testTag("account_flex_toggle_switch")
                                        )
                                    }
                                }
                                AnimatedVisibility(
                                    visible = hasFlexAccount,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isEn) {
                                                "Checking balance & KMH overdraft are shown as one unified balance (positive cash or negative overdraft used)."
                                            } else {
                                                "Vadesiz bakiye ve KMH borcu tek net bakiye olarak gösterilir (+ nakit veya - kullanılan eksi bakiye)."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        ModalLabeledField(if (isEn) "Overdraft / KMH Limit (TRY)" else "Esnek Hesap / KMH Limiti (TL)") {
                                            OutlinedTextField(
                                                value = flexLimitStr,
                                                onValueChange = { flexLimitStr = sanitizeDecimalInput(it) },
                                                visualTransformation = numberTransformation,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ModalLabeledField(
                                                label = if (isEn) "Overdraft Debt" else "KMH Borcu (TL)",
                                                modifier = Modifier.weight(1.2f)
                                            ) {
                                                OutlinedTextField(
                                                    value = flexDebtStr,
                                                    onValueChange = { flexDebtStr = sanitizeDecimalInput(it) },
                                                    visualTransformation = numberTransformation,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            ModalLabeledField(
                                                label = if (isEn) "Cutoff Day" else "KMH Kesim Günü",
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                OutlinedTextField(
                                                    value = flexStatementDayStr,
                                                    onValueChange = { flexStatementDayStr = it.filter { c -> c.isDigit() }.take(2) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                        run {
                                            val balVal = parseLocalizedDouble(balanceStr) ?: 0.0
                                            val kmhVal = (parseLocalizedDouble(flexDebtStr) ?: 0.0).coerceAtLeast(0.0)
                                            if (balVal > 0.009 && kmhVal > 0.009) {
                                                val netVal = balVal - kmhVal
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = (if (netVal >= -0.009) IncomeGreen else WarningAmber).copy(alpha = 0.12f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = when {
                                                            netVal > 0.009 -> if (isEn) {
                                                                "On save: KMH debt cleared, checking balance becomes ${FinanceFormatters.formatSignedMoney(netVal, currency)}."
                                                            } else {
                                                                "Kaydedince: KMH borcu sıfırlanır, vadesiz bakiye ${FinanceFormatters.formatSignedMoney(netVal, currency)} olur."
                                                            }
                                                            netVal < -0.009 -> if (isEn) {
                                                                "On save: Positive balance offsets KMH debt. Remaining KMH debt: ${FinanceFormatters.formatMoney(-netVal, currency)}."
                                                            } else {
                                                                "Kaydedince: Girilen bakiye KMH borcundan düşülür. Kalan KMH borcu: ${FinanceFormatters.formatMoney(-netVal, currency)}."
                                                            }
                                                            else -> if (isEn) {
                                                                "On save: Checking balance and KMH debt fully cancel out (0,00)."
                                                            } else {
                                                                "Kaydedince: Bakiye ve KMH borcu birbirini sıfırlar (0,00)."
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (netVal >= -0.009) IncomeGreen else WarningAmber,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (isEn) "Mark as My Salary Account" else "Maaş Hesabım Olarak İşaretle",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Switch(checked = isSalaryAccount, onCheckedChange = { isSalaryAccount = it })
                                }
                            } else if (accType == AccountType.VADELI) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ModalLabeledField(
                                        label = if (isEn) "Interest (%)" else "Faiz (%)",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = interestStr,
                                            onValueChange = { interestStr = sanitizeDecimalInput(it) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    ModalLabeledField(
                                        label = if (isEn) "Term (Days)" else "Vade (Gün)",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = termDaysStr,
                                            onValueChange = { termDaysStr = it.filter { c -> c.isDigit() } },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ModalSectionCard(accentColor = if (isDisabled) ExpenseRed else MaterialTheme.colorScheme.outlineVariant) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isEn) "Closed / Disabled" else "Kullanıma Kapatıldı",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (isEn) "Dims the card visually without deleting history" else "Geçmişi silmeden kart/hesap görünümünü donuk yapar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = isDisabled, onCheckedChange = { isDisabled = it })
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (isEn) "Lock with Fingerprint / PIN" else "Parmak İzi / Şifre ile Gizle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (isEn) "Masks balance and requires authentication to view statement" else "Bakiye ve ekstre detaylarını görüntülemek için doğrulama ister",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = requireAuthToView,
                                onCheckedChange = { requireAuthToView = it },
                                modifier = Modifier.testTag("account_require_auth_switch")
                            )
                        }
                    }
                }

                ModalActionFooter(
                    cancelText = strings.cancel,
                    saveText = strings.save,
                    accentColor = previewBrand.primaryColor,
                    onCancel = requestDismiss,
                    onSave = {
                        val termDays = termDaysStr.toIntOrNull() ?: 32
                        val maturityEpoch = if (accType == AccountType.VADELI) {
                            existingAccount?.maturityDateEpoch ?: (System.currentTimeMillis() + termDays * 86_400_000L)
                        } else null
                        val rawAccount = (existingAccount ?: BankAccount()).copy(
                            bankName = bankName.ifBlank { if (isEn) "Bank" else "Banka" },
                            accountName = accountName.ifBlank { accType.label },
                            accountType = accType.name,
                            currency = if (accType == AccountType.KREDI_KARTI || accType == AccountType.VADELI) "TRY" else currency,
                            balance = parseLocalizedDouble(balanceStr) ?: 0.0,
                            flexLimit = if (accType == AccountType.VADESIZ && hasFlexAccount) {
                                (parseLocalizedDouble(flexLimitStr) ?: 0.0).coerceAtLeast(0.0)
                            } else 0.0,
                            flexDebt = if (accType == AccountType.VADESIZ && hasFlexAccount) {
                                (parseLocalizedDouble(flexDebtStr) ?: 0.0).coerceAtLeast(0.0)
                            } else 0.0,
                            flexStatementDay = if (accType == AccountType.VADESIZ && hasFlexAccount) {
                                flexStatementDayStr.toIntOrNull()?.coerceIn(1, 31)
                            } else null,
                            creditLimit = parseLocalizedDouble(creditLimitStr) ?: 0.0,
                            currentDebt = if (accType == AccountType.KREDI_KARTI) {
                                (parseLocalizedDouble(currentDebtStr) ?: 0.0).coerceAtLeast(0.0)
                            } else 0.0,
                            last4Digits = last4.takeIf { it.isNotBlank() },
                            statementDay = statementDayStr.toIntOrNull(),
                            dueDay = dueDayStr.toIntOrNull(),
                            interestRate = parseLocalizedDouble(interestStr),
                            termDays = if (accType == AccountType.VADELI) termDays else null,
                            maturityDateEpoch = maturityEpoch,
                            entryRate = parseLocalizedDouble(entryRateStr)?.takeIf { it > 0.0 },
                            salaryAccount = isSalaryAccount,
                            requireAuthToView = requireAuthToView,
                            disabled = isDisabled
                        )
                        onSave(rawAccount.normalizedBalances())
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun BankAccountStatementDialog(
    acc: BankAccount,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord> = emptyList(),
    onEditAccount: () -> Unit,
    onToggleDisabled: (Boolean) -> Unit = {},
    onArchiveAccount: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSelectInstructionGroup: ((TxListEntry.RecurringGroup) -> Unit)? = null,
    onSelectTransaction: ((FinanceTransaction) -> Unit)? = null,
    onEditTransaction: ((FinanceTransaction) -> Unit)? = null,
    onDeleteTransaction: ((FinanceTransaction) -> Unit)? = null,
    pinnedTxIds: List<String> = emptyList(),
    lockedTxIds: Set<String> = emptySet(),
    onTogglePinTx: ((String) -> Unit)? = null,
    onToggleLockTx: ((String) -> Unit)? = null,
    onToggleHideTx: ((FinanceTransaction) -> Unit)? = null,
    onArchiveTx: ((FinanceTransaction) -> Unit)? = null,
    onLinkOrphanedSalaryTxs: ((List<FinanceTransaction>) -> Unit)? = null,
    onSelectLoanDebt: ((DebtRecord) -> Unit)? = null,
    timeZoneId: String = "Europe/Istanbul",
    virtualCards: List<com.example.model.VirtualCardInfo> = emptyList(),
    onSaveVirtualCard: ((com.example.model.VirtualCardInfo) -> Unit)? = null,
    onRemoveVirtualCard: ((String) -> Unit)? = null,
    onSyncDebtToCurrentCycle: (() -> Unit)? = null,
    allAccounts: List<BankAccount> = emptyList(),
    onPayDebt: ((sourceAccountId: String?, amount: Double, payFull: Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val salaryVisible = LocalSalaryVisible.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val locale = if (isEn) Locale.ENGLISH else Locale("tr", "TR")
    val tz = remember(timeZoneId) { java.util.TimeZone.getTimeZone(timeZoneId) }
    val brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName)
    var periodFilter by remember { mutableIntStateOf(1) } // 0: Günlük, 1: Ekstre Ayı, 2: Yıllık, 3: Tümü
    var selectedMonthsAgo by remember { mutableIntStateOf(0) }
    var monthDropdownExpanded by remember { mutableStateOf(false) }
    var expandedInstructionKeys by remember { mutableStateOf(setOf<String>()) }
    var instructionStatusFilter by remember { mutableStateOf(InstructionStatusFilter.ALL) }
    var instructionDateRangeFilter by remember { mutableIntStateOf(0) } // 0: Tümü, 1: Son 30 Gün, 2: Son 6 Ay, 3: Bu Yıl, 4: Gelecek
    var selectedStatementCategory by remember(acc.id) { mutableStateOf<String?>(null) }
    var statementDateQuickFilter by remember(acc.id) { mutableIntStateOf(0) } // 0: Tümü, 1: Bugün, 2: Son 7 Gün, 3: Son 30 Gün, 4: Bu Ay, 5: Geçen Ay
    var pendingDeleteTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showPayDebtDialog by remember { mutableStateOf(false) }

    val monthFormat = remember(lang, timeZoneId) {
        SimpleDateFormat("MMMM yyyy", locale).apply { timeZone = tz }
    }
    val monthOptions = remember(lang, timeZoneId) {
        (0..11).map { offset ->
            val cal = Calendar.getInstance(tz).apply { add(Calendar.MONTH, -offset) }
            val label = when (offset) {
                0 -> "${if (isEn) "This Month" else "Bu Ay"} (${monthFormat.format(cal.time)})"
                1 -> "${if (isEn) "Last Month" else "Geçen Ay"} (${monthFormat.format(cal.time)})"
                else -> monthFormat.format(cal.time)
            }
            Triple(offset, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)) to label
        }
    }

    val nowCal = Calendar.getInstance(tz)
    val targetMonthMeta = monthOptions[selectedMonthsAgo].first
    val trimmedLast4 = acc.last4Digits?.trim().orEmpty()
    val attachedVirtualCards = remember(virtualCards, acc.id) {
        virtualCards.filter { it.parentAccountId == acc.id }
    }
    val virtualLast4Set = remember(attachedVirtualCards) {
        attachedVirtualCards.map { it.last4Digits.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val matchesAccount: (FinanceTransaction) -> Boolean = remember(acc.id, trimmedLast4, virtualLast4Set) {
        { tx ->
            val txL4 = tx.cardLast4?.trim().orEmpty()
            (!tx.accountId.isNullOrBlank() && tx.accountId == acc.id) ||
                (!tx.targetAccountId.isNullOrBlank() && tx.targetAccountId == acc.id) ||
                (trimmedLast4.isNotEmpty() && txL4 == trimmedLast4) ||
                (txL4.isNotEmpty() && txL4 in virtualLast4Set)
        }
    }
    val activeAllTxs = remember(transactions) {
        transactions.filter { !it.deleted && !it.archived }
    }
    val accTxs = remember(activeAllTxs, matchesAccount) {
        activeAllTxs.filter(matchesAccount)
    }
    val orphanedSalaryTxs = remember(activeAllTxs, acc.id, acc.salaryAccount) {
        if (!acc.salaryAccount) emptyList()
        else activeAllTxs.filter { tx ->
            tx.accountId.isNullOrBlank() && tx.targetAccountId != acc.id && (
                tx.isSalaryTransaction() ||
                    (tx.kind == "TRANSFER" && tx.category.equals("Otomatik Aktarım", ignoreCase = true))
                )
        }
    }
    val nowMillis = System.currentTimeMillis()
    val todayStartEpoch = startOfTodayEpoch(nowMillis, timeZoneId)
    val periodScopedTxs = accTxs.filter { tx ->
        val c = Calendar.getInstance(tz).apply { timeInMillis = tx.paymentDateEpoch }
        when (periodFilter) {
            0 -> c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
            1 -> c.get(Calendar.YEAR) == targetMonthMeta.second && c.get(Calendar.MONTH) == targetMonthMeta.third
            2 -> c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
            else -> true
        }
    }
    val dateFilteredTxs = periodScopedTxs.filter { tx ->
        val tEpoch = tx.paymentDateEpoch
        when (statementDateQuickFilter) {
            1 -> tEpoch >= todayStartEpoch && tEpoch < todayStartEpoch + 86_400_000L
            2 -> tEpoch >= todayStartEpoch - 6L * 86_400_000L && tEpoch <= nowMillis + 86_400_000L
            3 -> tEpoch >= todayStartEpoch - 29L * 86_400_000L && tEpoch <= nowMillis + 86_400_000L
            4 -> {
                val c = Calendar.getInstance(tz).apply { timeInMillis = tEpoch }
                c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) && c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
            }
            5 -> {
                val prevCal = (nowCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                val c = Calendar.getInstance(tz).apply { timeInMillis = tEpoch }
                c.get(Calendar.YEAR) == prevCal.get(Calendar.YEAR) && c.get(Calendar.MONTH) == prevCal.get(Calendar.MONTH)
            }
            else -> true
        }
    }
    val statementCategoryOptions: List<Pair<String, Int>> = remember(accTxs, dateFilteredTxs, selectedStatementCategory, isEn) {
        val fallbackCat = if (isEn) "Other" else "Diğer"
        val source = if (dateFilteredTxs.isNotEmpty()) dateFilteredTxs else accTxs
        val counts = source
            .groupingBy { it.category.trim().ifBlank { fallbackCat } }
            .eachCount()
            .toMutableMap()
        if (selectedStatementCategory != null && !counts.containsKey(selectedStatementCategory)) {
            counts[selectedStatementCategory.orEmpty()] = 0
        }
        counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase(locale) })
            .map { it.key to it.value }
    }
    val filteredTxs = dateFilteredTxs.filter { tx ->
        val sel = selectedStatementCategory ?: return@filter true
        val fallbackCat = if (isEn) "Other" else "Diğer"
        tx.category.trim().ifBlank { fallbackCat }.equals(sel, ignoreCase = true)
    }.sortedWith(
        compareBy<FinanceTransaction> {
            val pos = pinnedTxIds.indexOf(it.id)
            if (pos >= 0) pos else Int.MAX_VALUE
        }.thenByDescending { it.paymentDateEpoch }
    )
    val hasActiveStatementQuickFilter = statementDateQuickFilter != 0 || selectedStatementCategory != null

    // Canonical recurring-group instruction matching across ALL active transactions:
    // - Uses latestAutoPayAssigned so a single manual bill paid on another card never hides an active auto-pay instruction
    // - Captures every bill in a recurring group (fixes partial autoPay flag showing 1/6 bills)
    // - Captures recurring expense groups whose latest assigned card/account is this card
    //   even if autoPay was not toggled on every single bill (fixes missing instructions)
    // - Also includes standalone (non-recurring) transactions with autoPay == true on this card
    val groupedInstructions: List<TxListEntry> = remember(activeAllTxs, acc.id, trimmedLast4, matchesAccount) {
        val expenseEntries = RecurringGrouping.groupTransactions(
            activeAllTxs.filter { it.kind == "EXPENSE" },
            "EXPENSE"
        )
        val incomeEntries = RecurringGrouping.groupTransactions(
            activeAllTxs.filter { it.kind == "INCOME" },
            "INCOME"
        )
        val matched = mutableListOf<TxListEntry>()
        (expenseEntries + incomeEntries).forEach { entry ->
            when (entry) {
                is TxListEntry.RecurringGroup -> {
                    val hasAnyMatch = entry.items.any(matchesAccount)
                    if (!hasAnyMatch) return@forEach
                    val dateOfItem: (FinanceTransaction) -> Long = {
                        if (entry.isExpense) it.effectiveBillingDateEpoch() else it.paymentDateEpoch
                    }
                    val latestAssigned = entry.items
                        .sortedByDescending(dateOfItem)
                        .firstOrNull { !it.accountId.isNullOrBlank() || !it.cardLast4.isNullOrBlank() }
                    val latestAutoPayAssigned = entry.items
                        .filter { it.autoPay && (!it.accountId.isNullOrBlank() || !it.cardLast4.isNullOrBlank()) }
                        .maxByOrNull(dateOfItem)
                    val latestAssignedIsThisCard = latestAssigned != null && matchesAccount(latestAssigned)
                    val autoPayOwnedByThisCard = when {
                        latestAutoPayAssigned != null -> matchesAccount(latestAutoPayAssigned)
                        entry.hasAutoPay -> latestAssignedIsThisCard
                        else -> false
                    }
                    if (autoPayOwnedByThisCard || (entry.isExpense && latestAssignedIsThisCard)) {
                        matched += entry
                    }
                }
                is TxListEntry.Single -> {
                    if (entry.tx.autoPay && matchesAccount(entry.tx)) {
                        matched += entry
                    }
                }
            }
        }
        matched.sortedWith(
            compareByDescending<TxListEntry> {
                when (it) {
                    is TxListEntry.RecurringGroup -> it.hasAutoPay
                    is TxListEntry.Single -> it.tx.autoPay
                }
            }.thenBy {
                val tx = when (it) {
                    is TxListEntry.RecurringGroup -> it.items.firstOrNull()
                    is TxListEntry.Single -> it.tx
                }
                tx?.dueDay ?: 32
            }.thenBy { it.displayTitle.lowercase(locale) }
        )
    }
    val linkedLoanDebts = remember(debts, acc.id) {
        debts.filter {
            !it.deleted && !it.archived && !it.isCompletedLoan() && it.autoPayAccountId == acc.id
        }.sortedBy { it.dueDateEpoch ?: Long.MAX_VALUE }
    }

    val expenseCategorySlices = remember(filteredTxs, lang) {
        filteredTxs.filter { it.kind == "EXPENSE" && it.amountTry > 0.0 }
            .groupBy { it.category.ifBlank { if (isEn) "Other" else "Diğer" } }
            .entries
            .sortedByDescending { (_, list) -> list.sumOf { it.amountTry } }
            .map { (cat, list) ->
                ChartSlice(
                    label = localizedCategoryName(cat, lang),
                    value = list.sumOf { it.amountTry },
                    color = Color.Unspecified
                )
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PullDownSheetContainer(
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp)
        ) { requestDismiss ->
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.3.dp, brand.primaryColor.copy(alpha = 0.55f)),
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Corporate branded header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(listOf(brand.primaryColor, brand.secondaryColor))
                            )
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BankLogoBadge(brand = brand, size = 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(acc.bankName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(acc.accountName, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                                val heroBalance = when (acc.accountType) {
                                    "KREDI_KARTI" -> acc.netCardBalance()
                                    "VADESIZ" -> acc.netCheckingBalance()
                                    else -> acc.balance
                                }
                                val heroLabel = when {
                                    acc.accountType == "KREDI_KARTI" && heroBalance > 0.009 -> if (isEn) "Positive Balance" else "Artı Bakiye"
                                    acc.accountType == "KREDI_KARTI" && heroBalance < -0.009 -> if (isEn) "Debt" else "Güncel Borç"
                                    acc.accountType == "KREDI_KARTI" -> if (isEn) "No Debt" else "Borç Yok"
                                    acc.accountType == "VADESIZ" && heroBalance < -0.009 -> if (isEn) "Net (KMH Used)" else "Net (KMH Kullanıldı)"
                                    acc.accountType == "VADESIZ" -> if (isEn) "Net Balance" else "Net Bakiye"
                                    else -> if (isEn) "Balance" else "Bakiye"
                                }
                                val heroText = if (acc.accountType == "KREDI_KARTI" || acc.accountType == "VADESIZ") {
                                    FinanceFormatters.formatSignedMoney(heroBalance, acc.currency)
                                } else {
                                    FinanceFormatters.formatMoney(heroBalance, acc.currency)
                                }
                                Text(
                                    text = "$heroLabel: $heroText",
                                    color = when {
                                        heroBalance < -0.009 -> Color(0xFFFFD4D4)
                                        acc.accountType == "KREDI_KARTI" && heroBalance > 0.009 -> Color(0xFFB9F6CA)
                                        else -> Color.White
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = onEditAccount) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editButton, tint = Color.White)
                            }
                            IconButton(onClick = requestDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (acc.disabled) {
                            StatusPill(
                                text = if (isEn) "Account / Card Closed (Disabled)" else "Kullanıma Kapatıldı (Pasif)",
                                tint = ExpenseRed
                            )
                        }
                        if (acc.accountType == "VADESIZ" && (acc.flexLimit > 0 || acc.flexDebt > 0)) {
                            val availableWithKmh = (acc.netCheckingBalance() + acc.flexLimit).coerceAtLeast(0.0)
                            StatusPill(
                                text = if (isEn) {
                                    "KMH Limit: ${FinanceFormatters.formatMoney(acc.flexLimit, acc.currency)} • Available: ${FinanceFormatters.formatMoney(availableWithKmh, acc.currency)} • Cutoff: ${acc.flexStatementDay ?: "-"}"
                                } else {
                                    "KMH Limit: ${FinanceFormatters.formatMoney(acc.flexLimit, acc.currency)} • Kullanılabilir: ${FinanceFormatters.formatMoney(availableWithKmh, acc.currency)} • Kesim: ${acc.flexStatementDay ?: "-"}"
                                },
                                tint = if (acc.flexDebt > 0) WarningAmber else brand.primaryColor
                            )
                        }
                        if (onPayDebt != null && acc.payableDebt() > 0.009) {
                            Button(
                                onClick = { showPayDebtDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IncomeGreen,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("statement_pay_debt_button")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (acc.accountType == "KREDI_KARTI") {
                                        if (isEn) "Pay Card Debt (${FinanceFormatters.formatMoney(acc.payableDebt(), acc.currency)})"
                                        else "Borç Öde (${FinanceFormatters.formatMoney(acc.payableDebt(), acc.currency)})"
                                    } else {
                                        if (isEn) "Pay Overdraft (${FinanceFormatters.formatMoney(acc.payableDebt(), acc.currency)})"
                                        else "KMH Borç Öde (${FinanceFormatters.formatMoney(acc.payableDebt(), acc.currency)})"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (acc.accountType == "KREDI_KARTI") {
                            val cycleStartEpoch = remember(acc.statementDay, timeZoneId) {
                                currentCycleStartEpoch(acc.statementDay, timeZoneId = timeZoneId)
                            }
                            val cycleSpend = remember(acc, accTxs, timeZoneId, virtualLast4Set) {
                                calculateCurrentCardCycleDebt(
                                    account = acc,
                                    transactions = accTxs,
                                    timeZoneId = timeZoneId,
                                    extraLast4s = virtualLast4Set
                                )
                            }
                            val excludedBillCount = remember(acc, accTxs, timeZoneId, virtualLast4Set) {
                                countExcludedPastOrPaidCardBills(
                                    account = acc,
                                    transactions = accTxs,
                                    timeZoneId = timeZoneId,
                                    extraLast4s = virtualLast4Set
                                )
                            }
                            val debtDiffers = abs(acc.currentDebt - cycleSpend) > 0.01
                            val inflatedLikely = acc.currentDebt > cycleSpend + 0.01
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (inflatedLikely) WarningAmber.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (inflatedLikely) WarningAmber.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) "Current Debt & Cycle Sync" else "Güncel Borç & Dönem Eşitleme",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Since ${FinanceFormatters.formatDate(cycleStartEpoch, timeZoneId)}"
                                            } else {
                                                "${FinanceFormatters.formatDate(cycleStartEpoch, timeZoneId)} sonrası"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (isEn) "Recorded Debt" else "Kayıtlı Güncel Borç",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = FinanceFormatters.formatMoney(acc.currentDebt, acc.currency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (inflatedLikely) WarningAmber else ExpenseRed
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (isEn) "Unpaid Cycle Debt" else "Ödenmemiş Dönem Borcu",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = FinanceFormatters.formatMoney(cycleSpend, acc.currency),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (excludedBillCount > 0) {
                                        Text(
                                            text = if (isEn) {
                                                "$excludedBillCount past-dated or paid bill(s) excluded from debt."
                                            } else {
                                                "$excludedBillCount geçmiş tarihli veya ödenmiş fatura borçtan hariç tutuldu."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IncomeGreen
                                        )
                                    }
                                    if (inflatedLikely) {
                                        Text(
                                            text = if (isEn) {
                                                "Past-period or paid bills may be included in the recorded debt. Sync to recalculate using only unpaid bills in this cycle."
                                            } else {
                                                "Geçmiş tarihli veya ödenmiş faturalar güncel borca yansımış olabilir. Tek dokunuşla sadece bu dönemin ödenmemiş borçlarına eşitleyebilirsiniz."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (debtDiffers && onSyncDebtToCurrentCycle != null) {
                                        OutlinedButton(
                                            onClick = onSyncDebtToCurrentCycle,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (isEn) "Sync Debt to Current Cycle" else "Borcu Güncel Döneme Eşitle"
                                            )
                                        }
                                    }
                                }
                            }

                            // Virtual Credit Card Management Section
                            if (onSaveVirtualCard != null) {
                                var showAddVirtualDialog by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CreditCard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isEn) "Virtual Cards (${attachedVirtualCards.size})" else "Sanal Kredi Kartları (${attachedVirtualCards.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            TextButton(
                                                onClick = { showAddVirtualDialog = true },
                                                modifier = Modifier.testTag("add_virtual_card_button")
                                            ) {
                                                Text(if (isEn) "+ Add" else "+ Ekle")
                                            }
                                        }
                                        if (attachedVirtualCards.isEmpty()) {
                                            Text(
                                                text = if (isEn) {
                                                    "Attach a virtual card (last 4 digits) so its online/NFC charges reflect on this card's statement and limit."
                                                } else {
                                                    "Online/NFC harcamalarınızın bu fiziksel kartın ekstresine ve limitine yansıması için sanal kart (son 4 hane) tanımlayın."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            attachedVirtualCards.forEach { vc ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(Modifier.weight(1f)) {
                                                            Text(
                                                                text = "${vc.name} (**** ${vc.last4Digits})",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                text = if (vc.zeroLimitEnabled) {
                                                                    if (isEn) "Limit: 0 (Protected)" else "Limit: 0 TL (Korumalı)"
                                                                } else {
                                                                    if (isEn) "Active Limit (Shared)" else "Aktif Limit (Ana Kartla Ortak)"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (vc.zeroLimitEnabled) IncomeGreen else WarningAmber
                                                            )
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            androidx.compose.material3.Switch(
                                                                checked = vc.zeroLimitEnabled,
                                                                onCheckedChange = { onSaveVirtualCard(vc.copy(zeroLimitEnabled = it)) },
                                                                modifier = Modifier.testTag("virtual_card_zero_limit_${vc.id}")
                                                            )
                                                            if (onRemoveVirtualCard != null) {
                                                                IconButton(onClick = { onRemoveVirtualCard(vc.id) }) {
                                                                    Icon(
                                                                        Icons.Rounded.DeleteOutline,
                                                                        contentDescription = if (isEn) "Delete virtual card" else "Sanal kartı sil",
                                                                        tint = ExpenseRed,
                                                                        modifier = Modifier.size(18.dp)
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
                                if (showAddVirtualDialog) {
                                    var vcName by remember { mutableStateOf("") }
                                    var vcLast4 by remember { mutableStateOf("") }
                                    var vcZero by remember { mutableStateOf(true) }
                                    AlertDialog(
                                        onDismissRequest = { showAddVirtualDialog = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        title = { Text(if (isEn) "Attach Virtual Card" else "Sanal Kredi Kartı Tanımla") },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = vcName,
                                                    onValueChange = { vcName = it },
                                                    label = { Text(if (isEn) "Virtual Card Name" else "Sanal Kart Adı") },
                                                    placeholder = { Text(if (isEn) "e.g. Online Shopping" else "Örn: İnternet Alışveriş") },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                OutlinedTextField(
                                                    value = vcLast4,
                                                    onValueChange = { vcLast4 = it.filter(Char::isDigit).take(4) },
                                                    label = { Text(if (isEn) "Last 4 Digits" else "Son 4 Hane") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth().testTag("virtual_card_last4_input")
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isEn) "Instant 0 Limit Protection" else "Anlık 0 Limit (Korumalı)",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    androidx.compose.material3.Switch(
                                                        checked = vcZero,
                                                        onCheckedChange = { vcZero = it }
                                                    )
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            Button(
                                                onClick = {
                                                    if (vcLast4.length == 4) {
                                                        onSaveVirtualCard(
                                                            com.example.model.VirtualCardInfo(
                                                                id = java.util.UUID.randomUUID().toString(),
                                                                parentAccountId = acc.id,
                                                                name = vcName.trim().ifBlank { if (isEn) "Virtual Card" else "Sanal Kart" },
                                                                last4Digits = vcLast4,
                                                                zeroLimitEnabled = vcZero
                                                            )
                                                        )
                                                        showAddVirtualDialog = false
                                                    }
                                                },
                                                modifier = Modifier.testTag("virtual_card_save_button")
                                            ) { Text(strings.save) }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showAddVirtualDialog = false }) { Text(strings.cancel) }
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(selected = periodFilter == 0, onClick = { periodFilter = 0; statementDateQuickFilter = 0 }, label = { Text(if (isEn) "Daily" else "Günlük") })
                            FilterChip(selected = periodFilter == 1, onClick = { periodFilter = 1; statementDateQuickFilter = 0 }, label = { Text(if (isEn) "Monthly Statement" else "Aylık Ekstre") })
                            FilterChip(selected = periodFilter == 2, onClick = { periodFilter = 2; statementDateQuickFilter = 0 }, label = { Text(if (isEn) "Yearly" else "Yıllık") })
                            FilterChip(selected = periodFilter == 3, onClick = { periodFilter = 3; statementDateQuickFilter = 0 }, label = { Text(strings.allLabel) })
                        }

                        if (periodFilter == 1) {
                            ExposedDropdownMenuBox(
                                expanded = monthDropdownExpanded,
                                onExpandedChange = { monthDropdownExpanded = !monthDropdownExpanded }
                            ) {
                                OutlinedTextField(
                                    value = monthOptions[selectedMonthsAgo].second,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(if (isEn) "Statement Period (Past Months)" else "Ekstre Dönemi (Önceki Aylar)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(monthDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = monthDropdownExpanded,
                                    onDismissRequest = { monthDropdownExpanded = false }
                                ) {
                                    monthOptions.forEach { (meta, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                selectedMonthsAgo = meta.first
                                                statementDateQuickFilter = 0
                                                monthDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        val nowEpochForInstructions = remember { System.currentTimeMillis() }
                        val todayStartForInstructions = remember(nowEpochForInstructions, timeZoneId) {
                            startOfTodayEpoch(nowEpochForInstructions, timeZoneId)
                        }
                        val cycleStartForInstructions = remember(acc.statementDay, nowEpochForInstructions, timeZoneId) {
                            currentCycleStartEpoch(acc.statementDay, nowEpochForInstructions, timeZoneId)
                        }

                        val entryMatchesStatus: (TxListEntry, InstructionStatusFilter) -> Boolean = { entry, filter ->
                            if (filter == InstructionStatusFilter.ALL) true
                            else {
                                val items = when (entry) {
                                    is TxListEntry.RecurringGroup -> entry.items
                                    is TxListEntry.Single -> listOf(entry.tx)
                                }
                                val dueDays = items.mapNotNull { it.dueDay }.distinct()
                                val statuses = items.map { it.resolveBillStatus(acc.statementDay, nowEpochForInstructions, timeZoneId) }
                                val hasPaidThisCycle = items.any {
                                    it.isPaid && it.effectiveBillingDateEpoch() >= cycleStartForInstructions
                                }
                                when (filter) {
                                    InstructionStatusFilter.ALL -> true
                                    InstructionStatusFilter.UPCOMING ->
                                        statuses.any { it == BillPaymentStatus.UPCOMING } ||
                                            (dueDays.isNotEmpty() && !hasPaidThisCycle)
                                    InstructionStatusFilter.PAST ->
                                        statuses.any { it == BillPaymentStatus.PAST }
                                    InstructionStatusFilter.PAID ->
                                        statuses.any { it == BillPaymentStatus.PAID }
                                    InstructionStatusFilter.UNPAID ->
                                        statuses.any { it == BillPaymentStatus.CURRENT_UNPAID || it == BillPaymentStatus.UPCOMING }
                                }
                            }
                        }

                        val loanMatchesStatus: (DebtRecord, InstructionStatusFilter) -> Boolean = { debt, filter ->
                            val isLoanPaid = debt.isCompletedLoan()
                            val due = debt.dueDateEpoch ?: 0L
                            when (filter) {
                                InstructionStatusFilter.ALL -> true
                                InstructionStatusFilter.UPCOMING -> !isLoanPaid && (due <= 0L || due >= todayStartForInstructions)
                                InstructionStatusFilter.PAST -> !isLoanPaid && due in 1 until todayStartForInstructions
                                InstructionStatusFilter.PAID -> isLoanPaid
                                InstructionStatusFilter.UNPAID -> !isLoanPaid
                            }
                        }

                        val matchesHistoricalDateRange: (FinanceTransaction) -> Boolean = remember(instructionDateRangeFilter, nowEpochForInstructions, todayStartForInstructions, timeZoneId) {
                            val thirtyDaysAgo = nowEpochForInstructions - 30L * 86_400_000L
                            val sixMonthsAgo = nowEpochForInstructions - 183L * 86_400_000L
                            val tz = java.util.TimeZone.getTimeZone(timeZoneId)
                            val curYear = Calendar.getInstance(tz).get(Calendar.YEAR)
                            val matcher: (FinanceTransaction) -> Boolean = { tx ->
                                val d = tx.effectiveBillingDateEpoch()
                                when (instructionDateRangeFilter) {
                                    1 -> d in thirtyDaysAgo..nowEpochForInstructions
                                    2 -> d in sixMonthsAgo..nowEpochForInstructions
                                    3 -> Calendar.getInstance(tz).apply { timeInMillis = d }.get(Calendar.YEAR) == curYear
                                    4 -> d >= todayStartForInstructions
                                    else -> true
                                }
                            }
                            matcher
                        }

                        val filteredInstructions = remember(groupedInstructions, instructionStatusFilter, instructionDateRangeFilter, acc.statementDay, timeZoneId) {
                            groupedInstructions.filter { entry ->
                                if (!entryMatchesStatus(entry, instructionStatusFilter)) return@filter false
                                if (instructionDateRangeFilter == 0) return@filter true
                                val entryItems = when (entry) {
                                    is TxListEntry.RecurringGroup -> entry.items
                                    is TxListEntry.Single -> listOf(entry.tx)
                                }
                                entryItems.any(matchesHistoricalDateRange) || (
                                    instructionDateRangeFilter == 4 && entryItems.any { (it.dueDay ?: 0) > 0 }
                                    )
                            }
                        }
                        val filteredLoanDebts = remember(linkedLoanDebts, instructionStatusFilter, instructionDateRangeFilter, todayStartForInstructions) {
                            linkedLoanDebts.filter { debt ->
                                if (!loanMatchesStatus(debt, instructionStatusFilter)) return@filter false
                                val due = debt.dueDateEpoch ?: 0L
                                when (instructionDateRangeFilter) {
                                    1 -> due in (nowEpochForInstructions - 30L * 86_400_000L)..nowEpochForInstructions
                                    2 -> due in (nowEpochForInstructions - 183L * 86_400_000L)..nowEpochForInstructions
                                    3 -> due > 0L && Calendar.getInstance(java.util.TimeZone.getTimeZone(timeZoneId)).apply { timeInMillis = due }.get(Calendar.YEAR) ==
                                        Calendar.getInstance(java.util.TimeZone.getTimeZone(timeZoneId)).get(Calendar.YEAR)
                                    4 -> due <= 0L || due >= todayStartForInstructions
                                    else -> true
                                }
                            }
                        }

                        val totalInstructionCount = groupedInstructions.size + linkedLoanDebts.size
                        val autoPayCount = groupedInstructions.count {
                            when (it) {
                                is TxListEntry.RecurringGroup -> it.hasAutoPay
                                is TxListEntry.Single -> it.tx.autoPay
                            }
                        }
                        val recurringOnlyCount = groupedInstructions.size - autoPayCount
                        val latestCycleTotal = groupedInstructions.sumOf { entry ->
                            val latestTx = when (entry) {
                                is TxListEntry.RecurringGroup -> entry.items.maxByOrNull { it.paymentDateEpoch }
                                is TxListEntry.Single -> entry.tx
                            }
                            if (latestTx != null && latestTx.kind == "EXPENSE" && !latestTx.isSalaryTransaction()) latestTx.amountTry else 0.0
                        } + linkedLoanDebts.sumOf { it.duePaymentAmount() }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Autorenew,
                                            contentDescription = null,
                                            tint = InfoBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Auto-Pay & Recurring ($totalInstructionCount)"
                                            } else {
                                                "Talimatlar & Düzenli ($totalInstructionCount)"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (totalInstructionCount > 0 && latestCycleTotal > 0.0) {
                                        StatusPill(
                                            text = FinanceFormatters.formatMoney(latestCycleTotal),
                                            tint = InfoBlue
                                        )
                                    }
                                }
                                if (totalInstructionCount > 0) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (autoPayCount > 0) {
                                            StatusPill(
                                                text = if (isEn) "$autoPayCount Auto-Pay" else "$autoPayCount Otomatik",
                                                tint = InfoBlue
                                            )
                                        }
                                        if (recurringOnlyCount > 0) {
                                            StatusPill(
                                                text = if (isEn) "$recurringOnlyCount Recurring" else "$recurringOnlyCount Düzenli",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (linkedLoanDebts.isNotEmpty()) {
                                            StatusPill(
                                                text = if (isEn) "${linkedLoanDebts.size} Loan" else "${linkedLoanDebts.size} Kredi",
                                                tint = WarningAmber
                                            )
                                        }
                                    }
                                    // Status filter chips for past / upcoming / paid / unpaid instructions & bills
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val filterOptions = listOf(
                                            InstructionStatusFilter.ALL to (if (isEn) "All" else "Tümü"),
                                            InstructionStatusFilter.UPCOMING to (if (isEn) "Upcoming" else "Gelecek"),
                                            InstructionStatusFilter.PAST to (if (isEn) "Past" else "Geçmiş"),
                                            InstructionStatusFilter.PAID to (if (isEn) "Paid" else "Ödendi"),
                                            InstructionStatusFilter.UNPAID to (if (isEn) "Unpaid" else "Ödenmedi")
                                        )
                                        filterOptions.forEach { (filter, label) ->
                                            val count = groupedInstructions.count { entryMatchesStatus(it, filter) } +
                                                linkedLoanDebts.count { loanMatchesStatus(it, filter) }
                                            FilterChip(
                                                selected = instructionStatusFilter == filter,
                                                onClick = { instructionStatusFilter = filter },
                                                label = { Text("$label ($count)") },
                                                modifier = Modifier.testTag("instruction_filter_${filter.name.lowercase()}")
                                            )
                                        }
                                    }
                                    // Historical date range filters for past vs future bills & auto-pay schedules
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val dateOptions = listOf(
                                            0 to (if (isEn) "All Dates" else "Tüm Tarihler"),
                                            1 to (if (isEn) "Last 30d" else "Son 30 Gün"),
                                            2 to (if (isEn) "Last 6m" else "Son 6 Ay"),
                                            3 to (if (isEn) "This Year" else "Bu Yıl"),
                                            4 to (if (isEn) "Future" else "Gelecek")
                                        )
                                        dateOptions.forEach { (idx, label) ->
                                            FilterChip(
                                                selected = instructionDateRangeFilter == idx,
                                                onClick = { instructionDateRangeFilter = idx },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("instruction_date_filter_$idx")
                                            )
                                        }
                                    }
                                }
                                if (totalInstructionCount == 0) {
                                    Text(
                                        text = if (isEn) {
                                            "No auto-pay, recurring bill, or loan instructions linked to this card/account."
                                        } else {
                                            "Bu karta/hesaba tanımlı otomatik ödeme, düzenli fatura veya kredi talimatı bulunmuyor."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (filteredInstructions.isEmpty() && filteredLoanDebts.isEmpty()) {
                                    Text(
                                        text = if (isEn) {
                                            "No instructions match the selected status filter."
                                        } else {
                                            "Seçili durum filtresine uyan talimat veya fatura bulunamadı."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    if (onSelectInstructionGroup != null || onSelectTransaction != null) {
                                        Text(
                                            text = if (isEn) "Tap a row to view or edit instruction details."
                                            else "Detayları görmek veya kart/talimat değiştirmek için satıra dokunun.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    filteredInstructions.forEach { entry ->
                                        val key = entry.key
                                        val allItems = when (entry) {
                                            is TxListEntry.RecurringGroup -> entry.items.sortedByDescending { it.paymentDateEpoch }
                                            is TxListEntry.Single -> listOf(entry.tx)
                                        }
                                        val items = remember(allItems, instructionStatusFilter, instructionDateRangeFilter, acc.statementDay, timeZoneId) {
                                            allItems.filter { tx ->
                                                val okStatus = instructionStatusFilter == InstructionStatusFilter.ALL ||
                                                    tx.matchesInstructionFilter(
                                                        instructionStatusFilter,
                                                        acc.statementDay,
                                                        nowEpochForInstructions,
                                                        timeZoneId
                                                    )
                                                val okDate = instructionDateRangeFilter == 0 || matchesHistoricalDateRange(tx)
                                                okStatus && okDate
                                            }
                                        }
                                        val rep = allItems.first()
                                        val repStatus = rep.resolveBillStatus(acc.statementDay, nowEpochForInstructions, timeZoneId)
                                        val isAutoPay = when (entry) {
                                            is TxListEntry.RecurringGroup -> entry.hasAutoPay
                                            is TxListEntry.Single -> entry.tx.autoPay
                                        }
                                        val dueDays = allItems.mapNotNull { it.dueDay }.distinct().sorted()
                                        val nextDueEpoch = dueDays.minOfOrNull {
                                            computeNextDueDateEpoch(it, nowEpochForInstructions, timeZoneId)
                                        }
                                        val contractNos = allItems.mapNotNull { it.contractNo?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
                                        val installNos = allItems.mapNotNull { it.installationNo?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
                                        val totalGroupAmount = allItems.filterNot { it.isSalaryTransaction() && !salaryVisible }.sumOf { it.amountTry }
                                        val hasSalary = !salaryVisible && allItems.any { it.isSalaryTransaction() }
                                        val isExpanded = key in expandedInstructionKeys
                                        val displayTitle = when (entry) {
                                            is TxListEntry.RecurringGroup -> {
                                                if (!entry.provider.isNullOrBlank()) entry.provider
                                                else entry.title
                                            }
                                            is TxListEntry.Single -> entry.tx.utilityProvider?.takeIf { it.isNotBlank() }?.let { prov ->
                                                if (entry.tx.title.contains(prov, ignoreCase = true)) entry.tx.title
                                                else "$prov • ${localizedCategoryName(entry.tx.category, lang)}"
                                            } ?: entry.tx.title
                                        }
                                        val badgeProvider = when (entry) {
                                            is TxListEntry.RecurringGroup -> entry.provider ?: entry.title
                                            is TxListEntry.Single -> entry.tx.utilityProvider ?: entry.tx.title
                                        }
                                        val badgeCategory = when (entry) {
                                            is TxListEntry.RecurringGroup -> entry.category
                                            is TxListEntry.Single -> entry.tx.category
                                        }
                                        val rowClickable = when (entry) {
                                            is TxListEntry.RecurringGroup -> onSelectInstructionGroup != null
                                            is TxListEntry.Single -> onSelectTransaction != null
                                        }
                                        val statusLabelAndTint = when {
                                            instructionStatusFilter == InstructionStatusFilter.UPCOMING && nextDueEpoch != null ->
                                                (if (isEn) "Upcoming" else "Gelecek") to InfoBlue
                                            repStatus == BillPaymentStatus.UPCOMING ->
                                                (if (isEn) "Upcoming" else "Gelecek") to InfoBlue
                                            repStatus == BillPaymentStatus.PAID ->
                                                (if (isEn) "Paid" else "Ödendi") to IncomeGreen
                                            repStatus == BillPaymentStatus.PAST ->
                                                (if (isEn) "Past" else "Geçmiş") to MaterialTheme.colorScheme.onSurfaceVariant
                                            else ->
                                                (if (isEn) "Unpaid" else "Güncel") to WarningAmber
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isExpanded -> InfoBlue.copy(alpha = 0.55f)
                                                    isAutoPay -> InfoBlue.copy(alpha = 0.25f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                }
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .animateContentSize(
                                                        animationSpec = spring(
                                                            dampingRatio = 0.85f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 52.dp)
                                                        .then(
                                                            if (rowClickable) {
                                                                Modifier.clickable {
                                                                    when (entry) {
                                                                        is TxListEntry.RecurringGroup -> onSelectInstructionGroup?.invoke(entry)
                                                                        is TxListEntry.Single -> onSelectTransaction?.invoke(entry.tx)
                                                                    }
                                                                }
                                                            } else Modifier
                                                        )
                                                        .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    UtilityBrandBadge(
                                                        provider = badgeProvider,
                                                        category = badgeCategory,
                                                        size = 36.dp
                                                    )
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = displayTitle,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f, fill = false)
                                                            )
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = if (isAutoPay) InfoBlue.copy(alpha = 0.16f)
                                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                            ) {
                                                                Text(
                                                                    text = if (isAutoPay) (if (isEn) "Auto" else "Oto")
                                                                    else (if (isEn) "Reg." else "Düzenli"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (isAutoPay) InfoBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = statusLabelAndTint.second.copy(alpha = 0.15f)
                                                            ) {
                                                                Text(
                                                                    text = statusLabelAndTint.first,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = statusLabelAndTint.second,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = buildString {
                                                                if (isEn) {
                                                                    if (dueDays.isNotEmpty()) append("Day ${dueDays.joinToString("/")} monthly")
                                                                    nextDueEpoch?.let {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Next: ${FinanceFormatters.formatDate(it, timeZoneId)}")
                                                                    }
                                                                    if (contractNos.isNotEmpty()) {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Contract: ${contractNos.joinToString(", ")}")
                                                                    }
                                                                    if (installNos.isNotEmpty()) {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Meter: ${installNos.joinToString(", ")}")
                                                                    }
                                                                    if (isEmpty()) append(localizedCategoryName(badgeCategory, lang))
                                                                } else {
                                                                    if (dueDays.isNotEmpty()) append("Her ay ${dueDays.joinToString("/")}. gün")
                                                                    nextDueEpoch?.let {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Sonraki: ${FinanceFormatters.formatDate(it, timeZoneId)}")
                                                                    }
                                                                    if (contractNos.isNotEmpty()) {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Sözleşme: ${contractNos.joinToString(", ")}")
                                                                    }
                                                                    if (installNos.isNotEmpty()) {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("Tesisat: ${installNos.joinToString(", ")}")
                                                                    }
                                                                    if (isEmpty()) append(localizedCategoryName(badgeCategory, lang))
                                                                }
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = buildString {
                                                                if (isEn) {
                                                                    append("${allItems.size} payments • Last: ${FinanceFormatters.formatDate(rep.paymentDateEpoch, timeZoneId)}")
                                                                    if (!hasSalary && allItems.size > 1) {
                                                                        append(" • Total: ${FinanceFormatters.formatMoney(totalGroupAmount)}")
                                                                    }
                                                                } else {
                                                                    append("${allItems.size} ödeme • Son: ${FinanceFormatters.formatDate(rep.paymentDateEpoch, timeZoneId)}")
                                                                    if (!hasSalary && allItems.size > 1) {
                                                                        append(" • Toplam: ${FinanceFormatters.formatMoney(totalGroupAmount)}")
                                                                    }
                                                                }
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isAutoPay) InfoBlue else MaterialTheme.colorScheme.primary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            text = if (rep.isSalaryTransaction() && !salaryVisible) "•••••• ₺" else FinanceFormatters.formatMoney(rep.amountTry),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (rep.kind == "INCOME") IncomeGreen else ExpenseRed
                                                        )
                                                        if (!hasSalary && allItems.size > 1) {
                                                            Text(
                                                                text = if (isEn) "avg ${FinanceFormatters.formatMoney(totalGroupAmount / allItems.size)}"
                                                                else "ort ${FinanceFormatters.formatMoney(totalGroupAmount / allItems.size)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            expandedInstructionKeys = if (isExpanded) {
                                                                expandedInstructionKeys - key
                                                            } else {
                                                                expandedInstructionKeys + key
                                                            }
                                                        }
                                                    ) {
                                                        val chevronRotation by animateFloatAsState(
                                                            targetValue = if (isExpanded) 180f else 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.8f,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            ),
                                                            label = "instruction_chevron"
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Rounded.ExpandMore,
                                                            contentDescription = if (isExpanded) {
                                                                if (isEn) "Collapse payment dates" else "Ödeme tarihlerini gizle"
                                                            } else {
                                                                if (isEn) "Show payment dates" else "Ödeme tarihlerini göster"
                                                            },
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(20.dp).rotate(chevronRotation)
                                                        )
                                                    }
                                                }
                                                AnimatedVisibility(
                                                    visible = isExpanded,
                                                    enter = expandVertically(
                                                        animationSpec = spring(
                                                            dampingRatio = 0.85f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    ) + fadeIn(),
                                                    exit = shrinkVertically(
                                                        animationSpec = spring(
                                                            dampingRatio = 0.85f,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    ) + fadeOut()
                                                ) {
                                                    Column(Modifier.fillMaxWidth()) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = if (instructionStatusFilter == InstructionStatusFilter.ALL) {
                                                                if (isEn) "All payment dates (${items.size})" else "Tüm ödeme tarihleri (${items.size})"
                                                            } else {
                                                                if (isEn) "Filtered bills (${items.size}/${allItems.size})" else "Filtrelenen faturalar (${items.size}/${allItems.size})"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (items.isEmpty() && nextDueEpoch != null) {
                                                            Text(
                                                                text = if (isEn) {
                                                                    "Next estimated due date: ${FinanceFormatters.formatDate(nextDueEpoch, timeZoneId)}"
                                                                } else {
                                                                    "Sonraki tahmini ödeme tarihi: ${FinanceFormatters.formatDate(nextDueEpoch, timeZoneId)}"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = InfoBlue,
                                                                modifier = Modifier.padding(vertical = 6.dp)
                                                            )
                                                        }
                                                        items.forEach { entryTx ->
                                                            val entryStatus = entryTx.resolveBillStatus(acc.statementDay, nowEpochForInstructions, timeZoneId)
                                                            val (entryBadge, entryTint) = when (entryStatus) {
                                                                BillPaymentStatus.UPCOMING -> (if (isEn) "Upcoming" else "Gelecek") to InfoBlue
                                                                BillPaymentStatus.PAID -> (if (isEn) "Paid" else "Ödendi") to IncomeGreen
                                                                BillPaymentStatus.PAST -> (if (isEn) "Past" else "Geçmiş") to MaterialTheme.colorScheme.onSurfaceVariant
                                                                BillPaymentStatus.CURRENT_UNPAID -> (if (isEn) "Current" else "Güncel") to WarningAmber
                                                            }
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(min = 48.dp)
                                                                    .then(
                                                                        if (onSelectTransaction != null) {
                                                                            Modifier.clickable { onSelectTransaction(entryTx) }
                                                                        } else Modifier
                                                                    )
                                                                    .padding(vertical = 4.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(Modifier.weight(1f)) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = buildString {
                                                                                append(FinanceFormatters.formatDate(entryTx.effectiveBillingDateEpoch(), timeZoneId))
                                                                                entryTx.invoiceNo?.takeIf { it.isNotBlank() }?.let { append(" • #$it") }
                                                                            },
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            fontWeight = FontWeight.Medium,
                                                                            color = MaterialTheme.colorScheme.onSurface
                                                                        )
                                                                        Surface(
                                                                            shape = RoundedCornerShape(5.dp),
                                                                            color = entryTint.copy(alpha = 0.15f)
                                                                        ) {
                                                                            Text(
                                                                                text = entryBadge,
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                color = entryTint,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                    entryTx.contractNo?.takeIf { it.isNotBlank() }?.let { cNo ->
                                                                        Text(
                                                                            text = if (isEn) "Contract: $cNo" else "Sözleşme: $cNo",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = if (entryTx.isSalaryTransaction() && !salaryVisible) "•••••• ₺" else FinanceFormatters.formatMoney(entryTx.amountTry),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            }
                                                        }
                                                    }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    filteredLoanDebts.forEach { debt ->
                                        val loanBrand = BankBrandCatalog.resolve(debt.personOrBank, debt.title)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, loanBrand.primaryColor.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (onSelectLoanDebt != null) {
                                                        Modifier.clickable { onSelectLoanDebt(debt) }
                                                    } else Modifier
                                                )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                BankLogoBadge(brand = loanBrand, size = 34.dp)
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = debt.title.ifBlank { debt.personOrBank },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(debt.personOrBank)
                                                            debt.dueDateEpoch?.takeIf { it > 0L }?.let {
                                                                append(" • ")
                                                                append(if (isEn) "Next: " else "Sonraki: ")
                                                                append(FinanceFormatters.formatDate(it))
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (debt.isInstallmentLoan()) {
                                                        Text(
                                                            text = if (isEn) {
                                                                "Remaining: ${debt.remainingInstallmentsCount()} / ${debt.installmentCount ?: 0} installments"
                                                            } else {
                                                                "Kalan: ${debt.remainingInstallmentsCount()} / ${debt.installmentCount ?: 0} taksit"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = WarningAmber,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = FinanceFormatters.formatMoney(debt.duePaymentAmount()),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ExpenseRed
                                                    )
                                                    StatusPill(
                                                        text = if (isEn) "Loan" else "Kredi",
                                                        tint = WarningAmber
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (orphanedSalaryTxs.isNotEmpty() && onLinkOrphanedSalaryTxs != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarningAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isEn) {
                                            "${orphanedSalaryTxs.size} salary / auto-transfer record(s) are not linked to an account yet."
                                        } else {
                                            "${orphanedSalaryTxs.size} adet maaş / otomatik aktarım kaydı henüz bir hesaba bağlı değil."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedButton(
                                        onClick = { onLinkOrphanedSalaryTxs(orphanedSalaryTxs) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("statement_link_orphaned_salary_button")
                                    ) {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEn) "Link to This Account" else "Bu Hesaba Bağla")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isEn) "Statement Activity (${filteredTxs.size})" else "Ekstre İşlemleri (${filteredTxs.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (hasActiveStatementQuickFilter) {
                                TextButton(
                                    onClick = {
                                        statementDateQuickFilter = 0
                                        selectedStatementCategory = null
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("statement_clear_filters_button")
                                ) {
                                    Text(
                                        if (isEn) "Clear" else "Temizle",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        if (accTxs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isEn) "Date" else "Tarih",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val dateChipItems = listOf(
                                    0 to (if (isEn) "All" else "Tümü"),
                                    1 to (if (isEn) "Today" else "Bugün"),
                                    2 to (if (isEn) "Last 7d" else "Son 7 Gün"),
                                    3 to (if (isEn) "Last 30d" else "Son 30 Gün"),
                                    4 to (if (isEn) "This Month" else "Bu Ay"),
                                    5 to (if (isEn) "Last Month" else "Geçen Ay")
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    dateChipItems.forEach { (id, label) ->
                                        FilterChip(
                                            selected = statementDateQuickFilter == id,
                                            onClick = {
                                                statementDateQuickFilter = id
                                                when (id) {
                                                    1 -> periodFilter = 0
                                                    2, 3 -> periodFilter = 3
                                                    4 -> {
                                                        periodFilter = 1
                                                        selectedMonthsAgo = 0
                                                    }
                                                    5 -> {
                                                        periodFilter = 1
                                                        selectedMonthsAgo = 1
                                                    }
                                                }
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("statement_date_chip_$id")
                                        )
                                    }
                                }

                                if (statementCategoryOptions.isNotEmpty()) {
                                    Text(
                                        text = if (isEn) "Category" else "Kategori",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = selectedStatementCategory == null,
                                            onClick = { selectedStatementCategory = null },
                                            label = { Text(strings.allLabel, maxLines = 1) },
                                            modifier = Modifier.testTag("statement_category_chip_all")
                                        )
                                        statementCategoryOptions.forEach { (cat, count) ->
                                            val displayCat = localizedCategoryName(cat, lang)
                                            val chipLabel = if (count > 1) "$displayCat ($count)" else displayCat
                                            FilterChip(
                                                selected = selectedStatementCategory.equals(cat, ignoreCase = true),
                                                onClick = {
                                                    selectedStatementCategory = if (selectedStatementCategory.equals(cat, ignoreCase = true)) null else cat
                                                },
                                                label = { Text(chipLabel, maxLines = 1) },
                                                modifier = Modifier.testTag("statement_category_chip_${cat.lowercase(Locale.ROOT).replace(' ', '_')}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredTxs.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    when {
                                        hasActiveStatementQuickFilter && accTxs.isNotEmpty() ->
                                            if (isEn) "No transactions match the selected date/category filter."
                                            else "Seçili tarih/kategori filtresine uygun işlem bulunamadı."
                                        accTxs.isNotEmpty() && periodFilter != 3 ->
                                            if (isEn) "No transactions in this period, but ${accTxs.size} record(s) exist in other periods."
                                            else "Seçili dönem için hareket yok, ancak diğer dönemlerde ${accTxs.size} kayıt bulunuyor."
                                        else ->
                                            if (isEn) "No card/account transactions for the selected period."
                                            else "Seçili dönem için kart/hesap hareketi yok."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (hasActiveStatementQuickFilter && accTxs.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            statementDateQuickFilter = 0
                                            selectedStatementCategory = null
                                            periodFilter = 3
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("statement_reset_all_filters_button")
                                    ) {
                                        Text(if (isEn) "Clear Filters & Show All (${accTxs.size})" else "Filtreleri Temizle ve Tümünü Göster (${accTxs.size})")
                                    }
                                } else if (accTxs.isNotEmpty() && periodFilter != 3) {
                                    TextButton(
                                        onClick = { periodFilter = 3 },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("statement_show_all_button")
                                    ) {
                                        Text(if (isEn) "Show All (${accTxs.size})" else "Tümünü Göster (${accTxs.size})")
                                    }
                                }
                            }
                        } else {
                            filteredTxs.forEach { t ->
                                val isTxPinned = t.id in pinnedTxIds
                                val isTxLocked = t.id in lockedTxIds
                                var txMenuOpen by remember(t.id) { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isTxPinned) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            else Modifier
                                        )
                                        .combinedClickable(
                                            onClick = { onSelectTransaction?.invoke(t) },
                                            onLongClick = { txMenuOpen = true }
                                        )
                                        .testTag("statement_tx_row_${t.id}")
                                ) {
                                    val isTransfer = t.kind == "TRANSFER"
                                    val isIncomingTransfer = isTransfer && t.targetAccountId == acc.id && t.accountId != acc.id
                                    val isPositive = t.kind == "INCOME" || isIncomingTransfer
                                    val isSalary = t.isSalaryTransaction() && !salaryVisible
                                    val amountColor = when {
                                        isSalary -> MaterialTheme.colorScheme.onSurfaceVariant
                                        isPositive -> IncomeGreen
                                        isTransfer -> InfoBlue
                                        else -> ExpenseRed
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isTxPinned) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                if (isTxLocked) {
                                                    Icon(
                                                        Icons.Rounded.Lock,
                                                        contentDescription = if (isEn) "Locked" else "Kilitli",
                                                        tint = WarningAmber,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                Text(
                                                    t.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            val subtitleKind = when {
                                                isIncomingTransfer -> if (isEn) "Incoming Transfer" else "Gelen Transfer"
                                                isTransfer -> if (isEn) "Outgoing Transfer" else "Giden Transfer"
                                                else -> localizedCategoryName(t.category, lang)
                                            }
                                            Text(
                                                "$subtitleKind • ${FinanceFormatters.formatDate(t.paymentDateEpoch, timeZoneId)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = when {
                                                t.hidden -> strings.hiddenLabel
                                                isSalary -> "•••••• ₺"
                                                else -> (if (isPositive) "+" else "-") + FinanceFormatters.formatMoney(t.amountTry)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = amountColor
                                        )
                                        if (onTogglePinTx != null) {
                                            IconButton(
                                                onClick = { onTogglePinTx(t.id) },
                                                modifier = Modifier.testTag("statement_tx_pin_${t.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PushPin,
                                                    contentDescription = if (isTxPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                                                    tint = if (isTxPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { txMenuOpen = true },
                                                modifier = Modifier.testTag("statement_tx_menu_${t.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MoreVert,
                                                    contentDescription = if (isEn) "Entry Actions" else "İşlem Seçenekleri",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = txMenuOpen,
                                                onDismissRequest = { txMenuOpen = false }
                                            ) {
                                                if (onTogglePinTx != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (isTxPinned) (if (isEn) "Unpin" else "Sabitlemeyi Kaldır") else (if (isEn) "Pin to Top" else "En Başa Sabitle")) },
                                                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                                        onClick = { txMenuOpen = false; onTogglePinTx(t.id) }
                                                    )
                                                }
                                                if (onToggleLockTx != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (isTxLocked) (if (isEn) "Unlock" else "Kilidi Kaldır") else (if (isEn) "Lock" else "Kilitle")) },
                                                        leadingIcon = { Icon(if (isTxLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                                        onClick = { txMenuOpen = false; onToggleLockTx(t.id) }
                                                    )
                                                }
                                                if (onToggleHideTx != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(if (t.hidden) (if (isEn) "Show" else "Göster") else (if (isEn) "Hide" else "Gizle")) },
                                                        leadingIcon = { Icon(if (t.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = null) },
                                                        onClick = { txMenuOpen = false; onToggleHideTx(t) }
                                                    )
                                                }
                                                if (onEditTransaction != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.editButton) },
                                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                        onClick = { txMenuOpen = false; onEditTransaction(t) }
                                                    )
                                                }
                                                if (onArchiveTx != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.archive) },
                                                        leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                                        onClick = { txMenuOpen = false; onArchiveTx(t) }
                                                    )
                                                }
                                                if (onDeleteTransaction != null) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.deleteToTrash, color = ExpenseRed) },
                                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed) },
                                                        onClick = { txMenuOpen = false; pendingDeleteTx = t }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(if (isEn) "Spending & Debt Chart" else "Harcama & Borçlanma Grafiği", style = MaterialTheme.typography.titleSmall)
                        val totalSpend = filteredTxs.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
                        DualBarComparisonChart(
                            items = listOf(
                                Triple(if (isEn) "Period" else "Dönem", totalSpend, acc.currentDebt + acc.flexDebt),
                                Triple("Limit", acc.creditLimit.takeIf { it > 0 } ?: acc.balance.coerceAtLeast(0.0), acc.flexLimit)
                            ),
                            primaryLabel = if (isEn) "Spend / Balance" else "Harcama / Bakiye",
                            secondaryLabel = if (isEn) "Debt / Overdraft" else "Borç / Esnek Limit"
                        )

                        if (expenseCategorySlices.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                if (isEn) "Category Spending Breakdown" else "Kategori Bazlı Harcama Dağılımı",
                                style = MaterialTheme.typography.titleSmall
                            )
                            CategoryDonutChart(
                                slices = expenseCategorySlices,
                                centerTitle = if (isEn) "Spend" else "Harcama",
                                centerValue = FinanceFormatters.formatMoney(totalSpend)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onToggleDisabled(!acc.disabled) },
                            modifier = Modifier.weight(1.15f)
                        ) {
                            Icon(
                                if (acc.disabled) Icons.Rounded.CheckCircleOutline else Icons.Rounded.Block,
                                contentDescription = null,
                                tint = if (acc.disabled) IncomeGreen else WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (acc.disabled) (if (isEn) "Reopen" else "Aç") else (if (isEn) "Close" else "Kapat"),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(onClick = onArchiveAccount, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.archive, maxLines = 1)
                        }
                        OutlinedButton(onClick = onDeleteAccount, modifier = Modifier.weight(0.9f)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.delete, color = ExpenseRed, maxLines = 1)
                        }
                    }
                    Text(
                        text = if (isEn) "Tip: Swipe down to close this window." else "İpucu: Aşağı doğru kaydırarak pencereyi kapatabilirsiniz.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pendingDeleteTx?.let { txToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text(if (isEn) "Delete Transaction?" else "İşlem Silinsin mi?") },
            text = {
                Text(
                    if (isEn) {
                        "\"${txToDelete.title}\" will be moved to Trash and its balance impact will be reversed."
                    } else {
                        "\"${txToDelete.title}\" çöp kutusuna taşınacak ve hesap bakiyesine etkisi geri alınacaktır."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction?.invoke(txToDelete)
                        pendingDeleteTx = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed),
                    modifier = Modifier.testTag("statement_confirm_delete_tx_button")
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showPayDebtDialog && onPayDebt != null && acc.payableDebt() > 0.009) {
        val currentDebt = acc.payableDebt()
        val numberTransformation = rememberTurkishNumberVisualTransformation()
        var payFull by remember { mutableStateOf(true) }
        var customAmountStr by remember { mutableStateOf("") }
        val sourceCandidates = remember(allAccounts, acc.id) {
            allAccounts.filter { !it.deleted && !it.archived && !it.disabled && it.accountType == "VADESIZ" && it.id != acc.id }
        }
        var selectedSourceId by remember { mutableStateOf<String?>(sourceCandidates.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showPayDebtDialog = false },
            title = {
                Text(
                    if (acc.accountType == "KREDI_KARTI") {
                        if (isEn) "Pay Card Debt" else "Kart Borcu Öde"
                    } else {
                        if (isEn) "Pay KMH Overdraft" else "KMH Borcu Öde"
                    }
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ExpenseRed.copy(alpha = 0.09f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isEn) "Current Debt" else "Güncel Borç", style = MaterialTheme.typography.labelMedium)
                            Text(
                                FinanceFormatters.formatMoney(currentDebt, acc.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = payFull,
                            onClick = { payFull = true },
                            label = { Text(if (isEn) "Full" else "Tamamı") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !payFull,
                            onClick = { payFull = false },
                            label = { Text(if (isEn) "Custom" else "Özel Tutar") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!payFull) {
                        OutlinedTextField(
                            value = customAmountStr,
                            onValueChange = { customAmountStr = sanitizeDecimalInput(it) },
                            label = { Text(if (isEn) "Amount (${acc.currency})" else "Tutar (${acc.currency})") },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val customVal = parseLocalizedDouble(customAmountStr) ?: 0.0
                        if (customVal > currentDebt + 0.009) {
                            val overCredit = customVal - currentDebt
                            Text(
                                text = if (isEn) {
                                    "Overpayment: balance becomes ${FinanceFormatters.formatSignedMoney(overCredit, acc.currency)}"
                                } else {
                                    "Fazla ödeme: kalan bakiye ${FinanceFormatters.formatSignedMoney(overCredit, acc.currency)} olarak görünecek"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = IncomeGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        if (isEn) "Pay from account:" else "Ödeme yapılacak hesap:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    sourceCandidates.forEach { src ->
                        val netBal = src.netCheckingBalance()
                        val selected = selectedSourceId == src.id
                        Surface(
                            onClick = { selectedSourceId = src.id },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) IncomeGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) IncomeGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BankLogoBadge(
                                    brand = BankBrandCatalog.resolve(src.bankName, src.accountName),
                                    size = 28.dp
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(src.bankName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(src.accountName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    FinanceFormatters.formatMoney(netBal, src.currency),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (netBal < 0) ExpenseRed else IncomeGreen
                                )
                            }
                        }
                    }
                    val extSelected = selectedSourceId == null
                    Surface(
                        onClick = { selectedSourceId = null },
                        shape = RoundedCornerShape(10.dp),
                        color = if (extSelected) IncomeGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (extSelected) IncomeGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) "External / Cash Payment" else "Dış Kaynak / Nakit Ödeme",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = if (payFull) currentDebt else (parseLocalizedDouble(customAmountStr) ?: 0.0)
                        if (amt > 0.0) {
                            onPayDebt(selectedSourceId, amt, payFull)
                            showPayDebtDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                    modifier = Modifier.testTag("statement_confirm_pay_debt_button")
                ) {
                    Text(if (isEn) "Confirm Payment" else "Ödemeyi Onayla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDebtDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

