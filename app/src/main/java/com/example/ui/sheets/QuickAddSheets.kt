package com.example.ui.sheets

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.model.MarketQuote
import com.example.model.shouldDateAffectAccountBalance
import com.example.ui.components.AccountTypeDropdownField
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.BankBrandDropdownField
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.CategoryIconCatalog
import com.example.ui.components.CurrencyDropdownField
import com.example.ui.components.ModalActionFooter
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.MonthPickerDropdown
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.StatusPill
import com.example.ui.components.UtilityBrandBadge
import com.example.ui.components.UtilityBrandCatalog
import com.example.ui.components.UtilityProviderDropdownField
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.components.AppHaptics
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.ReceiptBatchKind
import com.example.ui.viewmodel.ReceiptScanUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class QuickAddMode(val title: String, val titleEn: String) {
    MENU("Hızlı Ekle", "Quick Add"),
    BORROWED("Borç Aldım", "Borrowed"),
    LENT("Borç Verdim", "Lent Money"),
    LOAN("Banka Kredisi Ekle", "Add Bank Loan"),
    INVESTMENT("Yatırım / Varlık Ekle", "Add Investment / Asset"),
    EXPENSE("Gider Ekle", "Add Expense"),
    INCOME("Gelir Ekle", "Add Income"),
    SCAN_RECEIPT("Fiş / Fatura Tara", "Scan Receipt / Invoice"),
    STATEMENT_SCAN("Ekstre Tarama (PDF / Excel)", "Scan Statement (PDF / Excel)"),
    LOAN_PLAN_IMPORT("Kredi Ödeme Planı Ekle", "Add Loan Payment Plan"),
    PAY_DEBT("Borç Öde", "Pay Debt");

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.TR) title else titleEn
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    initialMode: QuickAddMode = QuickAddMode.MENU,
    viewModel: FinanceViewModel,
    accounts: List<BankAccount>,
    debts: List<DebtRecord> = emptyList(),
    familyMembers: List<FamilyMember>,
    quotes: List<MarketQuote>,
    receiptScanState: ReceiptScanUiState,
    bugNoteCount: Int = 0,
    onOpenBugNotes: () -> Unit = {},
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    val accent = when (mode) {
        QuickAddMode.INCOME, QuickAddMode.PAY_DEBT -> IncomeGreen
        QuickAddMode.BORROWED, QuickAddMode.EXPENSE, QuickAddMode.LOAN -> ExpenseRed
        QuickAddMode.LENT, QuickAddMode.INVESTMENT -> InfoBlue
        QuickAddMode.STATEMENT_SCAN -> WarningAmber
        QuickAddMode.LOAN_PLAN_IMPORT -> InfoBlue
        else -> MaterialTheme.colorScheme.primary
    }

    PullDownSheetContainer(
        title = mode.localizedTitle(lang),
        expandOrigin = expandOrigin,
        accentColor = accent,
        onBack = if (mode != QuickAddMode.MENU) {
            {
                viewModel.clearReceiptScan()
                viewModel.clearLoanPlanScan()
                mode = QuickAddMode.MENU
            }
        } else null,
        onDismiss = {
            viewModel.clearReceiptScan()
            viewModel.clearLoanPlanScan()
            onDismiss()
        }
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mode == QuickAddMode.MENU) {
                val menuItems = listOf(
                    Triple(QuickAddMode.BORROWED, if (isEn) "Borrowed" else "Borç Aldım", Icons.Rounded.MoneyOff),
                    Triple(QuickAddMode.LENT, if (isEn) "Lent Money" else "Borç Verdim", Icons.Rounded.Handshake),
                    Triple(QuickAddMode.LOAN, if (isEn) "Bank Loan" else "Kredi Borcu", Icons.Rounded.AccountBalance),
                    Triple(QuickAddMode.INVESTMENT, if (isEn) "Investment / Asset" else "Yatırım / Varlık", Icons.Rounded.TrendingUp),
                    Triple(QuickAddMode.EXPENSE, if (isEn) "Add Expense" else "Gider Ekle", Icons.Rounded.Description),
                    Triple(QuickAddMode.INCOME, if (isEn) "Add Income" else "Gelir Ekle", Icons.Rounded.AttachMoney),
                    Triple(QuickAddMode.SCAN_RECEIPT, if (isEn) "Scan Receipt" else "Fiş / Fatura Tara", Icons.Rounded.CameraAlt),
                    Triple(QuickAddMode.STATEMENT_SCAN, if (isEn) "Scan Statement" else "Ekstre Tarama", Icons.Rounded.TableView)
                )
                FlowRow(
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    menuItems.forEach { (targetMode, label, icon) ->
                        Card(
                            onClick = { mode = targetMode },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(0.47f)
                                .testTag("quick_add_${targetMode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
                                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Card(
                    onClick = { mode = QuickAddMode.PAY_DEBT },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.60f)),
                    colors = CardDefaults.cardColors(
                        containerColor = IncomeGreen.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_pay_debt")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Payments,
                            contentDescription = if (isEn) "Pay Debt" else "Borç Öde",
                            tint = IncomeGreen
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Pay Debt" else "Borç Öde",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isEn) {
                                    "Credit card, KMH overdraft, loan or personal debt"
                                } else {
                                    "Kredi kartı, esnek hesap (KMH), kredi veya kişisel borç öde"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Card(
                    onClick = { mode = QuickAddMode.LOAN_PLAN_IMPORT },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_loan_plan_import")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = if (isEn) "Add Loan Payment Plan" else "Kredi Ödeme Planı Ekle",
                            tint = InfoBlue
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Add Loan Payment Plan" else "Kredi Ödeme Planı Ekle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isEn) {
                                    "PDF, image, HTML or Excel • auto installment reminders"
                                } else {
                                    "PDF, görsel, HTML veya Excel • otomatik taksit ve hatırlatıcı"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                val bugOrange = androidx.compose.ui.graphics.Color(0xFFEA580C)
                Card(
                    onClick = onOpenBugNotes,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, bugOrange.copy(alpha = 0.50f)),
                    colors = CardDefaults.cardColors(
                        containerColor = bugOrange.copy(alpha = 0.09f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_bug_notes")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = if (isEn) "Bug & Note List" else "Hata & Not Listesi",
                            tint = bugOrange
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (bugNoteCount > 0) {
                                    if (isEn) "Bug & Note List ($bugNoteCount)" else "Hata & Not Listesi ($bugNoteCount)"
                                } else {
                                    if (isEn) "Bug & Note List" else "Hata & Not Listesi"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isEn) {
                                    "Log bugs or notes instantly without leaving this screen"
                                } else {
                                    "Ekrandan çıkmadan hata veya notu hemen kaydet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                when (mode) {
                    QuickAddMode.EXPENSE, QuickAddMode.INCOME -> TransactionFormContent(
                        isExpense = mode == QuickAddMode.EXPENSE,
                        accounts = accounts,
                        familyMembers = familyMembers,
                        viewModel = viewModel,
                        onCancel = requestDismiss,
                        onSaved = requestDismiss
                    )
                    QuickAddMode.BORROWED, QuickAddMode.LENT, QuickAddMode.LOAN -> DebtFormContent(
                        direction = when (mode) {
                            QuickAddMode.LENT -> DebtDirection.LENT
                            QuickAddMode.LOAN -> DebtDirection.LOAN
                            else -> DebtDirection.BORROWED
                        },
                        accounts = accounts,
                        familyMembers = familyMembers,
                        viewModel = viewModel,
                        onCancel = requestDismiss,
                        onSaved = requestDismiss
                    )
                    QuickAddMode.INVESTMENT -> InvestmentFormContent(
                        viewModel = viewModel,
                        onCancel = requestDismiss,
                        onSaved = requestDismiss
                    )
                    QuickAddMode.SCAN_RECEIPT -> ReceiptScannerContent(
                        viewModel = viewModel,
                        accounts = accounts,
                        familyMembers = familyMembers,
                        receiptScanState = receiptScanState,
                        onSaved = requestDismiss
                    )
                    QuickAddMode.STATEMENT_SCAN -> StatementScannerContent(
                        viewModel = viewModel,
                        onCancel = requestDismiss,
                        onSaved = requestDismiss
                    )
                    QuickAddMode.LOAN_PLAN_IMPORT -> Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LoanPlanImportSection(
                            viewModel = viewModel,
                            accounts = accounts,
                            familyMembers = familyMembers,
                            onSaved = requestDismiss
                        )
                        ModalActionFooter(
                            cancelText = if (isEn) "Back" else "Geri",
                            saveText = if (isEn) "Manual Loan Entry" else "Elle Kredi Gir",
                            accentColor = InfoBlue,
                            onCancel = {
                                viewModel.clearLoanPlanScan()
                                mode = QuickAddMode.MENU
                            },
                            onSave = {
                                viewModel.clearLoanPlanScan()
                                mode = QuickAddMode.LOAN
                            }
                        )
                    }
                    QuickAddMode.PAY_DEBT -> PayDebtQuickContent(
                        viewModel = viewModel,
                        accounts = accounts,
                        debts = debts,
                        onCancel = { mode = QuickAddMode.MENU },
                        onSaved = requestDismiss
                    )
                    QuickAddMode.MENU -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionFormContent(
    isExpense: Boolean,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    viewModel: FinanceViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    var isRegular by remember { mutableStateOf(false) }
    val customCatsForType = remember(prefs.customCategories, isExpense, isRegular) {
        val k = if (isExpense) "EXPENSE" else "INCOME"
        prefs.customCategories.filter { it.kind == k && it.regular == isRegular }.map { it.name }
    }
    val baseCategories = if (isExpense) {
        if (isRegular) FinanceCategories.regularExpenses else FinanceCategories.irregularExpenses
    } else {
        if (isRegular) FinanceCategories.regularIncomes else FinanceCategories.irregularIncomes
    }
    val categories = remember(baseCategories, customCatsForType) {
        (baseCategories + customCatsForType).distinct()
    }
    var category by remember(isRegular, isExpense) { mutableStateOf(categories.first()) }
    var catExpanded by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("TRY") }
    var vatRateStr by remember { mutableStateOf(if (isExpense) "20" else "0") }
    val numberTransformation = rememberTurkishNumberVisualTransformation()
    var invoiceNo by remember { mutableStateOf("") }
    var contractNo by remember { mutableStateOf("") }
    var installationNo by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var selectedFamily by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var variableBill by remember { mutableStateOf(false) }
    var autoPay by remember { mutableStateOf(false) }
    var isPaid by remember { mutableStateOf(false) }
    var dueDayStr by remember { mutableStateOf("15") }

    // Utility-specific fields
    var utilityProvider by remember { mutableStateOf("") }
    var consumptionAmountStr by remember { mutableStateOf("") }
    var consumptionUnit by remember(category) { mutableStateOf(UtilityBrandCatalog.defaultUnitForCategory(category)) }
    var readingDaysStr by remember { mutableStateOf("30") }

    // Kira Geliri specific fields
    var tenantName by remember { mutableStateOf("") }
    var rentRaiseMonthStr by remember { mutableStateOf("1") }
    var rentRaiseDayStr by remember { mutableStateOf("1") }

    var recordDateEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var paymentDateEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val initCal = remember { Calendar.getInstance() }
    var invoiceHour by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
    var invoiceMinute by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }
    var activeDateTarget by remember { mutableStateOf<String?>(null) }
    var activeTimeTarget by remember { mutableStateOf<String?>(null) }
    var enableReminder by remember { mutableStateOf(false) }
    var enableReminderTime by remember { mutableStateOf(false) }
    var reminderDateEpoch by remember { mutableLongStateOf(System.currentTimeMillis() + 86_400_000L) }
    var reminderHour by remember { mutableIntStateOf(9) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var addToCalendar by remember { mutableStateOf(false) }

    val detectedFromTitle = remember(title, category, isExpense) {
        if (isExpense) UtilityBrandCatalog.detectUtility(title, category, utilityProvider.ifBlank { null }) else null
    }
    val isRentExpense = isExpense && category.contains("Kira", ignoreCase = true)
    val isSubscriptionExpense = isExpense && (
        category.contains("Abonelik", ignoreCase = true) ||
            category.contains("İnternet", ignoreCase = true) ||
            category.contains("Telefon", ignoreCase = true) ||
            category.contains("GSM", ignoreCase = true) ||
            category.contains("TV", ignoreCase = true)
        )
    val isCardPaymentExpense = isExpense && category.contains("Kredi Kart", ignoreCase = true)
    val isUtility = isExpense && !isRentExpense && !isCardPaymentExpense &&
        (UtilityBrandCatalog.isUtilityCategory(category) || detectedFromTitle != null)
    val isEnergyUtility = isUtility && !isSubscriptionExpense
    val isRentIncome = !isExpense && category.contains("Kira", ignoreCase = true)
    val activeAccounts = accounts.filter { !it.deleted && !it.archived && !it.disabled }
    var targetCardAccountId by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(category, isExpense) {
        if (isExpense && (category.contains("Kira", ignoreCase = true) || category.contains("Kredi Kart", ignoreCase = true))) {
            vatRateStr = "0"
        } else if (isExpense && vatRateStr == "0" && isUtility) {
            vatRateStr = "20"
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isRegular,
            onClick = { isRegular = false },
            label = {
                Text(
                    if (isExpense) (if (isEn) "Irregular Expense" else "Düzensiz Gider")
                    else (if (isEn) "Irregular Income" else "Düzensiz Gelir")
                )
            }
        )
        FilterChip(
            selected = isRegular,
            onClick = { isRegular = true },
            label = {
                Text(
                    if (isExpense) (if (isEn) "Regular Expense" else "Düzenli Gider")
                    else (if (isEn) "Regular Income" else "Düzenli Gelir")
                )
            }
        )
    }

    ModalLabeledField(if (isEn) "Category" else "Kategori") {
        val selectedCatSpec = CategoryIconCatalog.resolve(category)
        ExposedDropdownMenuBox(
            expanded = catExpanded,
            onExpandedChange = { catExpanded = !catExpanded }
        ) {
            OutlinedTextField(
                value = localizedCategoryName(category, lang),
                onValueChange = {},
                readOnly = true,
                leadingIcon = {
                    Icon(
                        imageVector = selectedCatSpec.icon,
                        contentDescription = null,
                        tint = selectedCatSpec.color,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                categories.forEach { cat ->
                    val catLabel = localizedCategoryName(cat, lang)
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
                        text = { Text(catLabel) },
                        onClick = {
                            category = cat
                            if (title.isBlank()) title = catLabel
                            catExpanded = false
                        }
                    )
                }
                androidx.compose.material3.HorizontalDivider()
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
                    },
                    modifier = Modifier.testTag("dropdown_add_custom_category")
                )
            }
        }
    }

    if (showCustomCategoryDialog) {
        com.example.ui.components.CustomCategoryDialog(
            kind = if (isExpense) "EXPENSE" else "INCOME",
            isRegular = isRegular,
            onDismiss = { showCustomCategoryDialog = false },
            onSave = { newCat ->
                viewModel.addCustomCategory(newCat)
                category = newCat.name
                if (title.isBlank()) title = newCat.name
                showCustomCategoryDialog = false
            }
        )
    }

    ModalLabeledField(if (isEn) "Title" else "İşlem Başlığı") {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text(localizedCategoryName(category, lang)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // Rent Income Specific Card
    if (isRentIncome) {
        ModalSectionCard(accentColor = IncomeGreen) {
            Text(
                if (isEn) "Rental Income Details (Optional)" else "Kira Geliri & Zam Bilgileri (Opsiyonel)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = IncomeGreen
            )
            ModalLabeledField(if (isEn) "Tenant Name (Optional)" else "Kiracı Adı Soyadı (Opsiyonel)") {
                OutlinedTextField(
                    value = tenantName,
                    onValueChange = { tenantName = it },
                    placeholder = { Text(if (isEn) "e.g., Ahmet Yılmaz" else "Örn: Ahmet Yılmaz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Payment Day (1-31)" else "Ayın Kaçında Ödenir?", Modifier.weight(1.2f)) {
                    OutlinedTextField(
                        value = dueDayStr,
                        onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = { Text("1-31") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Raise Day" else "Zam Günü (Ops.)", Modifier.weight(0.9f)) {
                    OutlinedTextField(
                        value = rentRaiseDayStr,
                        onValueChange = { rentRaiseDayStr = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = { Text("1") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            ModalLabeledField(if (isEn) "Annual Raise Month" else "Hangi Ayda Zamlanır?") {
                MonthPickerDropdown(
                    selectedMonth = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) ?: 1,
                    onMonthSelected = { rentRaiseMonthStr = it.toString() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Rent Expense Specific Card (optional landlord / payment day / raise month / contract info)
    if (isRentExpense) {
        ModalSectionCard(accentColor = ExpenseRed) {
            Text(
                if (isEn) "Rent Expense Details (Optional)" else "Kira Gideri Bilgileri (Opsiyonel)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ExpenseRed
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Landlord Name" else "Ev Sahibi Adı", Modifier.weight(1.2f)) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        placeholder = { Text(if (isEn) "Optional" else "Opsiyonel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Contract No" else "Kontrat No", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = contractNo,
                        onValueChange = { contractNo = it },
                        placeholder = { Text(if (isEn) "Optional" else "Opsiyonel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Payment Day (1-31)" else "Ayın Kaçında Ödenir?", Modifier.weight(1.2f)) {
                    OutlinedTextField(
                        value = dueDayStr,
                        onValueChange = { dueDayStr = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = { Text("1-31") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Raise Day" else "Zam Günü (Ops.)", Modifier.weight(0.9f)) {
                    OutlinedTextField(
                        value = rentRaiseDayStr,
                        onValueChange = { rentRaiseDayStr = it.filter { c -> c.isDigit() }.take(2) },
                        placeholder = { Text("1") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            ModalLabeledField(if (isEn) "Annual Raise Month" else "Hangi Ayda Zamlanır?") {
                MonthPickerDropdown(
                    selectedMonth = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) ?: 1,
                    onMonthSelected = { rentRaiseMonthStr = it.toString() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Utility Specific Card
    if (isUtility) {
        val presets = UtilityBrandCatalog.providersForCategory(category)
        ModalSectionCard(accentColor = InfoBlue) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UtilityBrandBadge(provider = utilityProvider.ifBlank { null }, category = category, size = 32.dp)
                Text(
                    if (isEn) "Utility Provider & Meter Consumption" else "Fatura Kurumu & Tüketim Bilgileri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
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
                        if (title.isBlank()) title = "${spec.name} $category"
                    },
                    placeholderText = if (isEn) "e.g., İGDAŞ, BEDAŞ, İSKİ" else "Örn: İGDAŞ, BEDAŞ, İSKİ, Turkcell",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Consumption ($consumptionUnit)" else "Tüketim ($consumptionUnit)", Modifier.weight(1.2f)) {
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
                    OutlinedTextField(
                        value = consumptionUnit,
                        onValueChange = { consumptionUnit = it.take(8) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Days" else "Gün Sayısı", Modifier.weight(0.8f)) {
                    OutlinedTextField(
                        value = readingDaysStr,
                        onValueChange = { readingDaysStr = it.filter { c -> c.isDigit() }.take(3) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (isExpense && isRegular && !isRentExpense && !isCardPaymentExpense) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (isEn) "Variable Amount Bill" else "Değişken Tutarlı Fatura (Doğalgaz vb.)", style = MaterialTheme.typography.titleSmall)
                Text(if (isEn) "Enter exact bill when reminder triggers." else "Ödeme günü geldiğinde bildirimle tutarı girebilirsiniz.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = variableBill, onCheckedChange = { variableBill = it })
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModalLabeledField(
            label = if (variableBill) (if (isEn) "Estimated Amount" else "Tahmini / Güncel Tutar") else (if (isEn) "Amount" else "Tutar"),
            modifier = Modifier.weight(1.4f)
        ) {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = sanitizeDecimalInput(it) },
                visualTransformation = numberTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        val curOptions = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN")
        ModalLabeledField(if (isEn) "Currency" else "Birim", Modifier.weight(1f)) {
            CurrencyDropdownField(
                selectedCurrency = currency,
                options = curOptions,
                isEn = isEn,
                onSelectCurrency = { code -> currency = code },
                compactDisplay = true,
                testTag = "quick_add_currency_dropdown"
            )
        }
    }

    if (activeAccounts.isNotEmpty()) {
        var accExpanded by remember { mutableStateOf(false) }
        val selectedAcc = activeAccounts.firstOrNull { it.id == selectedAccountId }
        ModalLabeledField(
            if (isExpense) (if (isEn) "Paid With Card / Account" else "Ödeme Yapılan Kart / Hesap")
            else (if (isEn) "Deposit Account" else "Yatırılan Hesap")
        ) {
            ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = !accExpanded }) {
                OutlinedTextField(
                    value = selectedAcc?.let { "${it.bankName} - ${it.accountName}" } ?: (if (isEn) "Select Account / Card" else "Hesap / Kart Seçin"),
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = selectedAcc?.let { acc ->
                        {
                            BankLogoBadge(
                                brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                size = 24.dp
                            )
                        }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isEn) "None / Cash" else "Seçim Yok / Nakit") },
                        onClick = { selectedAccountId = null; accExpanded = false }
                    )
                    activeAccounts.forEach { acc ->
                        DropdownMenuItem(
                            leadingIcon = {
                                BankLogoBadge(
                                    brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                    size = 24.dp
                                )
                            },
                            text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                            onClick = { selectedAccountId = acc.id; accExpanded = false }
                        )
                    }
                }
            }
        }
        val creditCards = activeAccounts.filter { it.accountType == "KREDI_KARTI" && it.id != selectedAccountId }
        if (isCardPaymentExpense && creditCards.isNotEmpty()) {
            var cardTargetExpanded by remember { mutableStateOf(false) }
            val chosenCard = creditCards.firstOrNull { it.id == targetCardAccountId }
            ModalLabeledField(if (isEn) "Paid Credit Card (Optional)" else "Borcu Ödenen Kredi Kartı (Opsiyonel)") {
                ExposedDropdownMenuBox(
                    expanded = cardTargetExpanded,
                    onExpandedChange = { cardTargetExpanded = !cardTargetExpanded }
                ) {
                    OutlinedTextField(
                        value = chosenCard?.let { "${it.bankName} - ${it.accountName}" } ?: (if (isEn) "Select credit card" else "Kredi kartı seçin"),
                        onValueChange = {},
                        readOnly = true,
                        leadingIcon = chosenCard?.let { card ->
                            {
                                BankLogoBadge(
                                    brand = BankBrandCatalog.resolve(card.bankName, card.accountName),
                                    size = 24.dp
                                )
                            }
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cardTargetExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = cardTargetExpanded, onDismissRequest = { cardTargetExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isEn) "None" else "Seçim Yok") },
                            onClick = { targetCardAccountId = null; cardTargetExpanded = false }
                        )
                        creditCards.forEach { card ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    BankLogoBadge(
                                        brand = BankBrandCatalog.resolve(card.bankName, card.accountName),
                                        size = 24.dp
                                    )
                                },
                                text = { Text("${card.bankName} • ${card.accountName} ${card.last4Digits?.let { "*$it" } ?: ""}") },
                                onClick = { targetCardAccountId = card.id; cardTargetExpanded = false }
                            )
                        }
                    }
                }
            }
        }
    }

    // Record date is always captured automatically in the background; only ask relevant payment/issue date
    if (!isRentIncome && !isRentExpense) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (isExpense) {
                OutlinedButton(onClick = { activeDateTarget = "RECORD" }, modifier = Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (isEn) "Issue Date" else "Kesilme Tarihi", style = MaterialTheme.typography.labelSmall)
                        Text(FinanceFormatters.formatDate(recordDateEpoch), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            OutlinedButton(onClick = { activeDateTarget = "PAYMENT" }, modifier = Modifier.weight(1f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isEn) "Payment Date" else "Ödeme Tarihi", style = MaterialTheme.typography.labelSmall)
                    Text(FinanceFormatters.formatDate(paymentDateEpoch), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (isExpense && !isRentExpense && !isCardPaymentExpense) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModalLabeledField(if (isEn) "VAT (%)" else "KDV (%)", Modifier.weight(0.9f)) {
                OutlinedTextField(
                    value = vatRateStr,
                    onValueChange = { vatRateStr = sanitizeDecimalInput(it) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            ModalLabeledField(if (isEn) "Invoice / Receipt No (Opt.)" else "Fatura / Fiş No (Ops.)", Modifier.weight(1.5f)) {
                OutlinedTextField(
                    value = invoiceNo,
                    onValueChange = { invoiceNo = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (category == "Harçlık" && isExpense) {
        ModalLabeledField(if (isEn) "Allowance Recipient" else "Harçlık Kimin İçin Verildi?") {
            OutlinedTextField(
                value = recipient,
                onValueChange = { recipient = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (isRegular) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!isRentIncome) {
                ModalLabeledField(if (isEn) "Payment Day (Opt.)" else "Ödeme Günü (Ops.)", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = dueDayStr,
                        onValueChange = { dueDayStr = it.filter { ch -> ch.isDigit() }.take(2) },
                        placeholder = { Text("1-31") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                Spacer(Modifier.size(6.dp))
                Text(
                    if (isRentIncome) {
                        if (isEn) "Auto Record" else "Düzenli Otomatik Kayıt"
                    } else {
                        if (isEn) "Auto-Pay" else "Otomatik Talimat"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (isEnergyUtility) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Contract No (Opt.)" else "Sözleşme No (Ops.)", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = contractNo,
                        onValueChange = { contractNo = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Meter / Sub. No (Opt.)" else "Tesisat / Abone No (Ops.)", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = installationNo,
                        onValueChange = { installationNo = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (isSubscriptionExpense) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalLabeledField(if (isEn) "Provider (Opt.)" else "Sağlayıcı (Ops.)", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = utilityProvider,
                        onValueChange = { utilityProvider = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ModalLabeledField(if (isEn) "Subscriber No (Opt.)" else "Abone No (Ops.)", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = installationNo,
                        onValueChange = { installationNo = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    run {
        var famExpanded by remember { mutableStateOf(false) }
        val familyChoiceLabel = when {
            selectedFamily.isBlank() -> if (isEn) "Personal (Optional)" else "Kişisel (Opsiyonel)"
            selectedFamily == "Aile" -> if (isEn) "Family" else "Aile"
            else -> selectedFamily
        }
        ModalLabeledField(if (isEn) "Family / Member" else "Aile / Birey") {
            ExposedDropdownMenuBox(expanded = famExpanded, onExpandedChange = { famExpanded = !famExpanded }) {
                OutlinedTextField(
                    value = familyChoiceLabel,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(famExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = famExpanded, onDismissRequest = { famExpanded = false }) {
                    DropdownMenuItem(text = { Text(if (isEn) "Personal" else "Kişisel") }, onClick = { selectedFamily = ""; famExpanded = false })
                    DropdownMenuItem(text = { Text(if (isEn) "Family" else "Aile") }, onClick = { selectedFamily = "Aile"; famExpanded = false })
                    familyMembers.forEach { m ->
                        DropdownMenuItem(
                            text = { Text("${m.name} (${m.relation})") },
                            onClick = { selectedFamily = m.name; famExpanded = false }
                        )
                    }
                }
            }
        }
    }

    ModalLabeledField(if (isEn) "Notes / Description (Optional)" else "Açıklama / Not (Opsiyonel)") {
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }

    ModalSectionCard {
        val selectedRecurringDay = dueDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 15
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        if (isRegular) {
                            if (isEn) "Monthly Reminder" else "Aylık Tekrarlayan Hatırlatma"
                        } else {
                            if (isEn) "Reminder (Optional)" else "Hatırlatma (Opsiyonel)"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (enableReminder) {
                            val base = if (isRegular) {
                                if (isEn) "Every month on day $selectedRecurringDay" else "Her ayın $selectedRecurringDay. günü"
                            } else {
                                FinanceFormatters.formatDate(reminderDateEpoch)
                            }
                            if (enableReminderTime) "$base • %02d:%02d".format(reminderHour, reminderMinute) else base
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
                        modifier = Modifier.fillMaxWidth().menuAnchor().testTag("quick_add_monthly_reminder_day")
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
                OutlinedButton(onClick = { activeDateTarget = "REMINDER" }, modifier = Modifier.fillMaxWidth()) {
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
                OutlinedButton(onClick = { activeTimeTarget = "REMINDER" }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("%02d:%02d".format(reminderHour, reminderMinute))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (isEn) "Also Add to Device Calendar" else "Telefon Takvimine de Ekle", style = MaterialTheme.typography.bodySmall)
                Switch(checked = addToCalendar, onCheckedChange = { addToCalendar = it })
            }
        }
    }

    val selectedAccountForBalance = remember(selectedAccountId, accounts) {
        accounts.firstOrNull { it.id == selectedAccountId }
    }
    val balanceTargetEpoch = if (isExpense) recordDateEpoch else paymentDateEpoch
    val isInCurrentCycle = remember(selectedAccountForBalance, balanceTargetEpoch, prefs.timeZoneId) {
        selectedAccountForBalance?.let {
            shouldDateAffectAccountBalance(
                txEpoch = balanceTargetEpoch,
                account = it,
                timeZoneId = prefs.timeZoneId
            )
        } ?: true
    }
    var applyToAccountBalanceOverride by remember(selectedAccountId, balanceTargetEpoch, isPaid) {
        mutableStateOf<Boolean?>(null)
    }
    val effectiveApplyToBalance = if (isPaid) {
        false
    } else {
        applyToAccountBalanceOverride ?: isInCurrentCycle
    }

    if (isExpense) {
        ModalSectionCard(
            accentColor = if (isPaid) IncomeGreen else MaterialTheme.colorScheme.outlineVariant
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (isEn) "Already Paid Bill" else "Ödenmiş Fatura",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (isPaid) {
                            if (isEn) "Excluded from current card debt / balance."
                            else "Ödenmiş olarak işaretlendi: Güncel kart borcuna eklenmez."
                        } else {
                            if (isEn) "Turn on for bills already paid to keep debt accurate."
                            else "Zaten ödenmiş faturaları borca eklememek için açabilirsiniz."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaid) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isPaid,
                    onCheckedChange = { isPaid = it },
                    modifier = Modifier.testTag("tx_is_paid_switch")
                )
            }
        }
    }

    if (selectedAccountForBalance != null) {
        ModalSectionCard(
            accentColor = if (!effectiveApplyToBalance && (!isInCurrentCycle || isPaid)) WarningAmber else MaterialTheme.colorScheme.primary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = if (!effectiveApplyToBalance && (!isInCurrentCycle || isPaid)) WarningAmber else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (selectedAccountForBalance.accountType == "KREDI_KARTI") {
                                if (isEn) "Reflect on current card debt" else "Güncel kart borcuna yansıt"
                            } else {
                                if (isEn) "Reflect on account balance" else "Hesap bakiyesine yansıt"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = when {
                                isPaid ->
                                    if (isEn) "Paid bill: will not be added to current card debt."
                                    else "Ödenmiş fatura: Güncel kart borcuna/bakiyeye yansıtılmaz."
                                !isInCurrentCycle && !effectiveApplyToBalance ->
                                    if (isEn) "Past-period entry: saved to history & charts only."
                                    else "Geçmiş dönem kaydı: Sadece geçmişe ve grafiklere işlenir."
                                !isInCurrentCycle && effectiveApplyToBalance ->
                                    if (isEn) "Past-period date, but will update current balance."
                                    else "Tarih geçmiş dönem olsa da güncel borca/bakiyeye yansıyacak."
                                else ->
                                    if (isEn) "Current period entry updates balance automatically."
                                    else "Güncel dönem kaydı kart borcunu/bakiyeyi günceller."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!effectiveApplyToBalance && (!isInCurrentCycle || isPaid)) WarningAmber
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = effectiveApplyToBalance,
                    enabled = !isPaid,
                    onCheckedChange = { applyToAccountBalanceOverride = it },
                    modifier = Modifier.testTag("tx_apply_balance_switch")
                )
            }
        }
    }

    activeDateTarget?.let { target ->
        val initial = when (target) {
            "RECORD" -> recordDateEpoch
            "PAYMENT" -> paymentDateEpoch
            else -> reminderDateEpoch
        }
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        when (target) {
                            "RECORD" -> recordDateEpoch = millis
                            "PAYMENT" -> paymentDateEpoch = millis
                            else -> reminderDateEpoch = millis
                        }
                    }
                    activeDateTarget = null
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { activeDateTarget = null }) { Text(strings.cancel) } }
        ) {
            DatePicker(state = dpState)
        }
    }

    activeTimeTarget?.let { target ->
        val initH = if (target == "INVOICE") invoiceHour else reminderHour
        val initM = if (target == "INVOICE") invoiceMinute else reminderMinute
        val tpState = rememberTimePickerState(initialHour = initH, initialMinute = initM, is24Hour = true)
        AlertDialog(
            onDismissRequest = { activeTimeTarget = null },
            title = {
                Text(
                    if (target == "INVOICE") (if (isEn) "Invoice / Entry Time" else "Fatura / İşlem Saati")
                    else (if (isEn) "Select Reminder Time" else "Hatırlatma Saati Seçin")
                )
            },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    if (target == "INVOICE") {
                        invoiceHour = tpState.hour
                        invoiceMinute = tpState.minute
                    } else {
                        reminderHour = tpState.hour
                        reminderMinute = tpState.minute
                    }
                    activeTimeTarget = null
                }) { Text(strings.ok) }
            },
            dismissButton = { TextButton(onClick = { activeTimeTarget = null }) { Text(strings.cancel) } }
        )
    }

    var pendingDuplicateSave by remember {
        mutableStateOf<Pair<com.example.model.DuplicateMatchResult, () -> Unit>?>(null)
    }

    pendingDuplicateSave?.let { (dupMatch, proceedSave) ->
        AlertDialog(
            onDismissRequest = { pendingDuplicateSave = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber) },
            title = {
                Text(
                    text = if (isEn) "Possible Duplicate Receipt" else "Olası Tekrar Fiş / Gider",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isEn) dupMatch.reasonEn else dupMatch.reasonTr,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildString {
                            append(dupMatch.matchedTitle)
                            append(" • ")
                            append(FinanceFormatters.formatMoney(dupMatch.matchedAmount, dupMatch.matchedCurrency))
                            dupMatch.matchedDateEpoch?.let {
                                append(" • ")
                                append(FinanceFormatters.formatDate(it))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isEn) "Do you still want to save this entry?" else "Bu kaydı yine de eklemek istiyor musunuz?",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDuplicateSave = null }) {
                    Text(if (isEn) "Cancel" else "Vazgeç")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDuplicateSave = null
                        proceedSave()
                    },
                    modifier = Modifier.testTag("manual_duplicate_save_anyway_btn")
                ) {
                    Text(if (isEn) "Save Anyway" else "Yine de Kaydet")
                }
            }
        )
    }

    ModalActionFooter(
        cancelText = strings.cancel,
        saveText = strings.save,
        accentColor = if (isExpense) ExpenseRed else IncomeGreen,
        onCancel = onCancel,
        onSave = {
            val amount = parseLocalizedDouble(amountStr) ?: 0.0
            val vat = if (isExpense) (parseLocalizedDouble(vatRateStr) ?: 0.0) else 0.0
            val dueDay = dueDayStr.toIntOrNull()?.coerceIn(1, 31)
            val txTitle = title.ifBlank { localizedCategoryName(category, lang) }
            val finalReminderEpoch = if (enableReminder) {
                combineDateAndTimeEpoch(
                    reminderDateEpoch,
                    if (enableReminderTime) reminderHour else 9,
                    if (enableReminderTime) reminderMinute else 0
                )
            } else null

            if (addToCalendar && finalReminderEpoch != null) {
                DeviceBridge.addCalendarReminder(context, txTitle, "${localizedCategoryName(category, lang)} ($amount $currency)", finalReminderEpoch)
            }
            val autoUtility = if (isUtility) {
                UtilityBrandCatalog.detectUtility(txTitle, category, utilityProvider.ifBlank { null })
            } else null
            val resolvedCat = autoUtility?.category ?: category
            val resolvedProvider = if (isUtility) {
                utilityProvider.trim().takeIf { it.isNotBlank() } ?: autoUtility?.provider
            } else null
            val resolvedRegular = isRegular || (autoUtility != null)
            val resolvedCons = if (isUtility) parseLocalizedDouble(consumptionAmountStr) else null
            val resolvedUnit = if (isUtility) {
                consumptionUnit.trim().takeIf { it.isNotBlank() } ?: autoUtility?.defaultUnit
            } else null
            val nowSaveEpoch = System.currentTimeMillis()
            val txKind = when {
                isCardPaymentExpense && !targetCardAccountId.isNullOrBlank() && !selectedAccountId.isNullOrBlank() -> "TRANSFER"
                isExpense -> "EXPENSE"
                else -> "INCOME"
            }
            val isBillInstruction = isExpense && resolvedRegular && (variableBill || autoPay || isEnergyUtility || isRentExpense)
            val syncedBillDueEpoch = if (isBillInstruction && dueDay != null) {
                val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone(prefs.timeZoneId)).apply {
                    timeInMillis = paymentDateEpoch.takeIf { it > 0L } ?: recordDateEpoch
                    val maxD = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, maxD))
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            } else paymentDateEpoch
            val effectiveRemHour = if (enableReminderTime) reminderHour else 9
            val effectiveRemMinute = if (enableReminderTime) reminderMinute else 0
            val effectiveBillReminderEpoch = when {
                resolvedRegular && dueDay != null && (enableReminder || (isBillInstruction && variableBill)) -> {
                    val tz = java.util.TimeZone.getTimeZone(prefs.timeZoneId)
                    Calendar.getInstance(tz).apply {
                        timeInMillis = nowSaveEpoch
                        set(Calendar.HOUR_OF_DAY, effectiveRemHour)
                        set(Calendar.MINUTE, effectiveRemMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                        if (timeInMillis <= nowSaveEpoch || isPaid) {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, 1)
                            set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
                        }
                    }.timeInMillis
                }
                isBillInstruction && (enableReminder || variableBill) -> combineDateAndTimeEpoch(
                    syncedBillDueEpoch,
                    effectiveRemHour,
                    effectiveRemMinute
                )
                else -> finalReminderEpoch
            }
            val effectiveContractNo = if (isExpense && resolvedRegular && (isEnergyUtility || isRentExpense || autoPay || variableBill)) {
                contractNo.trim().takeIf { it.isNotBlank() }
            } else null
            val performSave: () -> Unit = {
                viewModel.saveTransaction(
                    FinanceTransaction(
                        kind = txKind,
                        regular = resolvedRegular,
                        title = txTitle,
                        category = resolvedCat,
                        notes = notes.trim().takeIf { it.isNotBlank() },
                        amount = amount,
                        currency = currency,
                        vatRate = vat,
                        accountId = selectedAccountId,
                        targetAccountId = if (txKind == "TRANSFER") targetCardAccountId else null,
                        cardLast4 = activeAccounts.firstOrNull { it.id == selectedAccountId }?.last4Digits,
                        familyMember = selectedFamily.takeIf { it.isNotBlank() },
                        recipient = recipient.trim().takeIf { it.isNotBlank() },
                        invoiceNo = invoiceNo.trim().takeIf { it.isNotBlank() },
                        invoiceTime = "%02d:%02d".format(invoiceHour, invoiceMinute),
                        contractNo = effectiveContractNo,
                        installationNo = if (isExpense && resolvedRegular && (isEnergyUtility || isSubscriptionExpense)) installationNo.trim().takeIf { it.isNotBlank() } else null,
                        utilityProvider = if (isUtility || isSubscriptionExpense) resolvedProvider ?: utilityProvider.trim().takeIf { it.isNotBlank() } else null,
                        consumptionAmount = resolvedCons,
                        consumptionUnit = resolvedUnit,
                        readingDays = if (isEnergyUtility) readingDaysStr.toIntOrNull()?.coerceIn(1, 366) else null,
                        tenantName = if (isRentIncome) tenantName.trim().takeIf { it.isNotBlank() } else null,
                        rentRaiseMonth = if (isRentIncome || isRentExpense) rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12) else null,
                        rentRaiseDay = if (isRentIncome || isRentExpense) rentRaiseDayStr.toIntOrNull()?.coerceIn(1, 31) else null,
                        lastRaiseAppliedYear = if (isRentIncome || isRentExpense) {
                            val rm = rentRaiseMonthStr.toIntOrNull()?.coerceIn(1, 12)
                            val rd = rentRaiseDayStr.toIntOrNull()?.coerceIn(1, 31)
                            if (rm != null && rd != null) {
                                val nowCal = Calendar.getInstance(java.util.TimeZone.getTimeZone(prefs.timeZoneId))
                                val cy = nowCal.get(Calendar.YEAR)
                                val cm = nowCal.get(Calendar.MONTH) + 1
                                val cd = nowCal.get(Calendar.DAY_OF_MONTH)
                                if (cm > rm || (cm == rm && cd >= rd)) cy else null
                            } else null
                        } else null,
                        recordDateEpoch = nowSaveEpoch,
                        invoiceDateEpoch = recordDateEpoch,
                        dueDay = if (resolvedRegular) dueDay else null,
                        reminderEpoch = effectiveBillReminderEpoch,
                        variableBill = variableBill,
                        autoPay = autoPay,
                        isPaid = if (isExpense && txKind == "EXPENSE") isPaid else false,
                        paymentDateEpoch = syncedBillDueEpoch
                    ),
                    updateAccountBalance = if (selectedAccountId != null) {
                        if (isExpense && txKind == "EXPENSE" && isPaid) false else effectiveApplyToBalance
                    } else null,
                    onDone = onSaved
                )
            }
            if (txKind == "EXPENSE" && amount > 0.0) {
                val dupMatch = viewModel.findDuplicateReceipt(
                    com.example.model.ReceiptCandidate(
                        merchant = txTitle,
                        totalAmount = amount,
                        currency = currency,
                        invoiceNo = invoiceNo.trim(),
                        dateEpoch = recordDateEpoch,
                        timeText = "%02d:%02d".format(invoiceHour, invoiceMinute)
                    )
                )
                if (dupMatch != null) {
                    pendingDuplicateSave = dupMatch to performSave
                    return@ModalActionFooter
                }
            }
            performSave()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DebtFormContent(
    direction: DebtDirection,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    viewModel: FinanceViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var isRegular by remember { mutableStateOf(direction == DebtDirection.LOAN) }
    var title by remember { mutableStateOf("") }
    var personOrBank by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("TRY") }
    var amountStr by remember { mutableStateOf("") }
    var borrowEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showBorrowDatePicker by remember { mutableStateOf(false) }
    var historicalRate by remember { mutableStateOf(1.0) }
    var hasDueDateReminder by remember { mutableStateOf(direction == DebtDirection.LOAN) }
    var dueDateEpoch by remember { mutableLongStateOf(System.currentTimeMillis() + 30 * 86_400_000L) }
    var dueHour by remember { mutableIntStateOf(10) }
    var dueMinute by remember { mutableIntStateOf(0) }
    var reminderDaysBefore by remember { mutableIntStateOf(0) }
    var notificationEnabled by remember { mutableStateOf(true) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showDueTimePicker by remember { mutableStateOf(false) }
    var manualFinalDueDateEpoch by remember { mutableStateOf<Long?>(null) }
    var showFinalDueDatePicker by remember { mutableStateOf(false) }
    var selectedFamily by remember { mutableStateOf("") }
    var notesStr by remember { mutableStateOf("") }

    var installmentCountStr by remember { mutableStateOf("12") }
    var paidInstallmentsStr by remember { mutableStateOf("0") }
    var installmentAmountStr by remember { mutableStateOf("") }
    var deductionFeeStr by remember { mutableStateOf("0") }
    var selectedAutoPayId by remember { mutableStateOf<String?>(null) }

    var showContactsPicker by remember { mutableStateOf(false) }
    var contactsList by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactsList = DeviceBridge.readContacts(context)
        }
    }

    val numberTransformation = rememberTurkishNumberVisualTransformation()
    LaunchedEffect(currency, borrowEpoch) {
        historicalRate = if (currency == "TRY") 1.0 else {
            viewModel.lookupHistoricalRate(currency, borrowEpoch)
        }
    }

    val principal = parseLocalizedDouble(amountStr) ?: 0.0
    val deduction = parseLocalizedDouble(deductionFeeStr) ?: 0.0
    val instCount = installmentCountStr.toIntOrNull() ?: 0
    val instAmount = parseLocalizedDouble(installmentAmountStr) ?: 0.0
    val effectiveMonthlyRate = remember(principal, deduction, instCount, instAmount) {
        FinanceFormatters.calculateEffectiveMonthlyInterest(principal, deduction, instCount, instAmount)
    }

    val activeAccounts = accounts.filter { !it.deleted && !it.archived && !it.disabled }

    if (direction == DebtDirection.LOAN) {
        LoanPlanImportSection(
            viewModel = viewModel,
            accounts = accounts,
            familyMembers = familyMembers,
            onSaved = onSaved
        )
    }

    if (direction != DebtDirection.LOAN) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !isRegular, onClick = { isRegular = false }, label = { Text(strings.irregularLabel) })
            FilterChip(selected = isRegular, onClick = { isRegular = true }, label = { Text(if (isEn) "Regular / Installment" else "Düzenli / Taksitli") })
        }
    }

    ModalLabeledField(
        if (direction == DebtDirection.LOAN) (if (isEn) "Bank Name" else "Banka Adı")
        else (if (isEn) "Person / Institution" else "Kişi / Kurum")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = personOrBank,
                onValueChange = { personOrBank = it },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (direction != DebtDirection.LOAN) {
                IconButton(
                    onClick = {
                        contactsList = DeviceBridge.readContacts(context)
                        if (contactsList.isEmpty()) {
                            contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                        showContactsPicker = true
                    },
                    modifier = Modifier.testTag("pick_contact_button")
                ) {
                    Icon(Icons.Rounded.Contacts, contentDescription = if (isEn) "Pick from Contacts" else "Rehberden Kişi Seç")
                }
            }
        }
    }

    if (direction != DebtDirection.LOAN) {
        ModalLabeledField(if (isEn) "Phone (Optional)" else "Telefon (Opsiyonel)") {
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    ModalLabeledField(
        if (direction == DebtDirection.LOAN) (if (isEn) "Loan Title (e.g., Personal Loan)" else "Kredi Başlığı (Örn: İhtiyaç Kredisi)")
        else (if (isEn) "Title" else "Borç / Alacak Başlığı")
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModalLabeledField(
            label = if (direction == DebtDirection.LOAN) (if (isEn) "Loan Principal" else "Çekilen Anapara") else (if (isEn) "Amount" else "Miktar"),
            modifier = Modifier.weight(1.3f)
        ) {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = sanitizeDecimalInput(it) },
                visualTransformation = numberTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        val currencyOptions = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN")
        ModalLabeledField(if (isEn) "Currency" else "Birim", Modifier.weight(1f)) {
            CurrencyDropdownField(
                selectedCurrency = currency,
                options = currencyOptions,
                isEn = isEn,
                onSelectCurrency = { code -> currency = code },
                compactDisplay = true,
                testTag = "debt_add_currency_dropdown"
            )
        }
    }

    OutlinedButton(
        onClick = { showBorrowDatePicker = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = when (direction) {
                DebtDirection.LENT -> if (isEn) "Lent Date: ${FinanceFormatters.formatDate(borrowEpoch)}" else "Verildiği Tarih: ${FinanceFormatters.formatDate(borrowEpoch)}"
                DebtDirection.LOAN -> if (isEn) "Loan Date: ${FinanceFormatters.formatDate(borrowEpoch)}" else "Kredi Çekim Tarihi: ${FinanceFormatters.formatDate(borrowEpoch)}"
                DebtDirection.BORROWED -> if (isEn) "Borrowed Date: ${FinanceFormatters.formatDate(borrowEpoch)}" else "Alındığı Tarih: ${FinanceFormatters.formatDate(borrowEpoch)}"
            }
        )
    }

    if (currency != "TRY") {
        val currentRate = viewModel.tryRateFor(currency)
        val pctDiff = if (historicalRate > 0.01) ((currentRate - historicalRate) / historicalRate) * 100.0 else 0.0
        val favorable = if (direction == DebtDirection.LENT) pctDiff >= 0 else pctDiff <= 0
        ModalSectionCard(accentColor = if (favorable) IncomeGreen else ExpenseRed) {
            Text(
                text = if (isEn) {
                    "Rate on Date: ${FinanceFormatters.formatCompactRate(historicalRate)} ₺  →  Live: ${FinanceFormatters.formatCompactRate(currentRate)} ₺"
                } else {
                    "Tarihteki Kur: ${FinanceFormatters.formatCompactRate(historicalRate)} ₺  →  Güncel: ${FinanceFormatters.formatCompactRate(currentRate)} ₺"
                },
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = if (isEn) {
                    "Diff: ${if (pctDiff >= 0) "+" else ""}${"%.2f".format(pctDiff)}% • Live TRY: ${FinanceFormatters.formatMoney(principal * currentRate)}"
                } else {
                    "Değişim: ${if (pctDiff >= 0) "+" else ""}${"%.2f".format(pctDiff)}% • Güncel TL Karşılığı: ${FinanceFormatters.formatMoney(principal * currentRate)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (favorable) IncomeGreen else ExpenseRed,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (direction == DebtDirection.LOAN || direction == DebtDirection.LENT) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModalLabeledField(if (isEn) "Total Installments" else "Toplam Taksit", Modifier.weight(1f)) {
                OutlinedTextField(
                    value = installmentCountStr,
                    onValueChange = { installmentCountStr = it.filter { c -> c.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("debt_installment_count_input")
                )
            }
            ModalLabeledField(if (isEn) "Paid Installments" else "Ödenen Taksit", Modifier.weight(1f)) {
                OutlinedTextField(
                    value = paidInstallmentsStr,
                    onValueChange = { paidInstallmentsStr = it.filter { c -> c.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModalLabeledField(
                if (direction == DebtDirection.LENT) (if (isEn) "Installment Receivable" else "Taksit Tutarı")
                else (if (isEn) "Monthly Installment" else "Aylık Taksit (TL)"),
                Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = installmentAmountStr,
                    onValueChange = { installmentAmountStr = sanitizeDecimalInput(it) },
                    visualTransformation = numberTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (direction == DebtDirection.LOAN) {
                ModalLabeledField(if (isEn) "Deductions / Fees" else "Kesinti / Masraf", Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = deductionFeeStr,
                        onValueChange = { deductionFeeStr = sanitizeDecimalInput(it) },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        if (instCount > 0 && instAmount > 0) {
            ModalSectionCard(accentColor = MaterialTheme.colorScheme.primary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (direction == DebtDirection.LENT) (if (isEn) "Total Receivable" else "Toplam Taksitli Alacak")
                        else (if (isEn) "Total Loan Repayment" else "Kredinin Toplam Geri Ödemesi"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(FinanceFormatters.formatMoney(instCount * instAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
                if (direction == DebtDirection.LOAN && effectiveMonthlyRate > 0) {
                    Text(
                        text = if (isEn) "Effective Monthly Interest: %${"%.2f".format(effectiveMonthlyRate)}" else "Etkin Aylık Maliyet Oranı: %${"%.2f".format(effectiveMonthlyRate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (direction == DebtDirection.LOAN || direction == DebtDirection.LENT) {
        val paidPreview = paidInstallmentsStr.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val autoFinalDue = if (hasDueDateReminder && instCount > 0) {
            val remInst = (instCount - paidPreview).coerceAtLeast(1)
            Calendar.getInstance().apply {
                timeInMillis = dueDateEpoch
                add(Calendar.MONTH, remInst - 1)
            }.timeInMillis
        } else null
        val displayFinalDue = manualFinalDueDateEpoch ?: autoFinalDue
        OutlinedButton(
            onClick = { showFinalDueDatePicker = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${if (direction == DebtDirection.LENT) (if (isEn) "Final Collection Date" else "Son Tahsilat Tarihi") else (if (isEn) "Loan Final Due Date" else "Kredi Son Ödeme Tarihi")}: ${displayFinalDue?.let { FinanceFormatters.formatDate(it) } ?: "—"}" +
                    if (manualFinalDueDateEpoch == null && autoFinalDue != null) (if (isEn) " (Auto)" else " (Oto)") else ""
            )
        }
    }

    // Due Date + Notification Timing Card (Always available for LOAN, BORROWED, LENT)
    ModalSectionCard(accentColor = InfoBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (direction == DebtDirection.LOAN) (if (isEn) "Next Installment Date & Alert" else "Sıradaki Taksit Tarihi & Bildirim")
                    else (if (isEn) "Due Date & Reminder" else "Son Ödeme Tarihi & Hatırlatma"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (hasDueDateReminder) {
                        "${FinanceFormatters.formatDate(dueDateEpoch)} • %02d:%02d".format(dueHour, dueMinute)
                    } else {
                        if (isEn) "Turn on to track due dates & alerts" else "Vade takibi ve bildirim için açın"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = hasDueDateReminder, onCheckedChange = { hasDueDateReminder = it })
        }
        if (hasDueDateReminder) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { showDueDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(FinanceFormatters.formatDate(dueDateEpoch))
                }
                OutlinedButton(onClick = { showDueTimePicker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("%02d:%02d".format(dueHour, dueMinute))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                                    else (if (isEn) "${days}d before" else "$days gün önce"),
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
        val checkingAccounts = activeAccounts.filter { it.accountType == AccountType.VADESIZ.name || it.flexLimit > 0.0 }
        val displayAccs = if (direction == DebtDirection.LOAN && checkingAccounts.isNotEmpty()) checkingAccounts + (activeAccounts - checkingAccounts.toSet()) else activeAccounts
        var accExp by remember { mutableStateOf(false) }
        val pickedAcc = displayAccs.firstOrNull { it.id == selectedAutoPayId }
        ModalLabeledField(
            if (direction == DebtDirection.LOAN) (if (isEn) "Auto-Pay Checking / KMH Account" else "Taksit Talimat Hesabı (Vadesiz / KMH)")
            else (if (isEn) "Linked Payment Account (Optional)" else "Ödeme Hesabı / Talimat (Opsiyonel)")
        ) {
            ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = !accExp }) {
                OutlinedTextField(
                    value = pickedAcc?.let { "${it.bankName} • ${it.accountName} (${it.typeEnum.localizedLabel(lang)})" }
                        ?: (if (isEn) "Select Account" else "Hesap Seçin"),
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = pickedAcc?.let { acc ->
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
                    DropdownMenuItem(text = { Text(if (isEn) "None" else "Yok") }, onClick = { selectedAutoPayId = null; accExp = false })
                    displayAccs.forEach { acc ->
                        DropdownMenuItem(
                            leadingIcon = {
                                BankLogoBadge(
                                    brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                    size = 24.dp
                                )
                            },
                            text = { Text("${acc.bankName} - ${acc.accountName} (${acc.typeEnum.localizedLabel(lang)})") },
                            onClick = { selectedAutoPayId = acc.id; accExp = false }
                        )
                    }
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
        ModalLabeledField(if (isEn) "Family / Member (Optional)" else "Aile / Birey (Opsiyonel)") {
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
                        DropdownMenuItem(text = { Text(m.name) }, onClick = { selectedFamily = m.name; famExp = false })
                    }
                }
            }
        }
    }

    ModalLabeledField(if (isEn) "Notes / Description (Optional)" else "Açıklama / Not (Opsiyonel)") {
        OutlinedTextField(
            value = notesStr,
            onValueChange = { notesStr = it },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showBorrowDatePicker) {
        val borrowPickerState = rememberDatePickerState(initialSelectedDateMillis = borrowEpoch)
        DatePickerDialog(
            onDismissRequest = { showBorrowDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    borrowPickerState.selectedDateMillis?.let { borrowEpoch = it }
                    showBorrowDatePicker = false
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { showBorrowDatePicker = false }) { Text(strings.cancel) } }
        ) {
            DatePicker(state = borrowPickerState)
        }
    }

    if (showDueDatePicker) {
        val duePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateEpoch)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    duePickerState.selectedDateMillis?.let { dueDateEpoch = it }
                    showDueDatePicker = false
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { showDueDatePicker = false }) { Text(strings.cancel) } }
        ) {
            DatePicker(state = duePickerState)
        }
    }

    if (showDueTimePicker) {
        val dueTpState = rememberTimePickerState(initialHour = dueHour, initialMinute = dueMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showDueTimePicker = false },
            title = { Text(if (isEn) "Select Reminder Time" else "Hatırlatma Saati Seçin") },
            text = { TimePicker(state = dueTpState) },
            confirmButton = {
                TextButton(onClick = {
                    dueHour = dueTpState.hour
                    dueMinute = dueTpState.minute
                    showDueTimePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = { TextButton(onClick = { showDueTimePicker = false }) { Text(strings.cancel) } }
        )
    }

    if (showFinalDueDatePicker) {
        val paidPreview = paidInstallmentsStr.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val remInst = (instCount - paidPreview).coerceAtLeast(1)
        val defaultFinal = Calendar.getInstance().apply {
            timeInMillis = dueDateEpoch
            add(Calendar.MONTH, remInst - 1)
        }.timeInMillis
        val finalPickerState = rememberDatePickerState(initialSelectedDateMillis = manualFinalDueDateEpoch ?: defaultFinal)
        DatePickerDialog(
            onDismissRequest = { showFinalDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    finalPickerState.selectedDateMillis?.let { manualFinalDueDateEpoch = it }
                    showFinalDueDatePicker = false
                }) { Text(strings.select) }
            },
            dismissButton = { TextButton(onClick = { showFinalDueDatePicker = false }) { Text(strings.cancel) } }
        ) {
            DatePicker(state = finalPickerState)
        }
    }

    ModalActionFooter(
        cancelText = strings.cancel,
        saveText = if (isEn) "Save Debt / Loan" else "Borcu / Krediyi Kaydet",
        accentColor = if (direction == DebtDirection.LENT) IncomeGreen else ExpenseRed,
        onCancel = onCancel,
        onSave = {
            val nextDueEpoch = if (hasDueDateReminder) {
                combineDateAndTimeEpoch(dueDateEpoch, dueHour, dueMinute)
            } else null
            val paidCount = paidInstallmentsStr.toIntOrNull() ?: 0
            val remaining = if ((direction == DebtDirection.LOAN || direction == DebtDirection.LENT) && instCount > 0 && instAmount > 0) {
                ((instCount - paidCount).coerceAtLeast(0)) * instAmount
            } else principal
            val computedFinalDue = if ((direction == DebtDirection.LOAN || direction == DebtDirection.LENT) && nextDueEpoch != null && instCount > 0) {
                val remInst = (instCount - paidCount).coerceAtLeast(1)
                Calendar.getInstance().apply {
                    timeInMillis = nextDueEpoch
                    add(Calendar.MONTH, remInst - 1)
                }.timeInMillis
            } else null
            val resolvedFinalDue = manualFinalDueDateEpoch ?: computedFinalDue

            viewModel.saveDebt(
                DebtRecord(
                    direction = direction.name,
                    regular = isRegular,
                    title = title.ifBlank { direction.localizedLabel(lang) },
                    personOrBank = personOrBank.ifBlank { if (isEn) "Person/Bank" else "Kişi/Banka" },
                    contactPhone = contactPhone.takeIf { it.isNotBlank() },
                    currency = currency,
                    originalAmount = principal,
                    remainingAmount = remaining,
                    rateAtBorrowDate = historicalRate.coerceAtLeast(0.01),
                    borrowDateEpoch = borrowEpoch,
                    dueDateEpoch = nextDueEpoch,
                    finalDueDateEpoch = resolvedFinalDue,
                    reminderDaysBefore = if (hasDueDateReminder) reminderDaysBefore else null,
                    notificationEnabled = hasDueDateReminder && notificationEnabled,
                    interestRate = if (effectiveMonthlyRate > 0) effectiveMonthlyRate else null,
                    deductionFee = deduction.takeIf { it > 0 },
                    totalRepayment = if (instCount > 0 && instAmount > 0) instCount * instAmount else null,
                    installmentCount = instCount.takeIf { it > 0 },
                    paidInstallments = paidCount.takeIf { it > 0 },
                    installmentAmount = instAmount.takeIf { it > 0 },
                    autoPayAccountId = selectedAutoPayId,
                    familyMember = selectedFamily.takeIf { it.isNotBlank() },
                    notes = notesStr.trim().takeIf { it.isNotBlank() }
                ),
                onDone = onSaved
            )
        }
    )

    if (showContactsPicker) {
        ContactsPickerDialog(
            contacts = contactsList,
            accentColor = if (direction == DebtDirection.LENT) IncomeGreen else ExpenseRed,
            onRequestPermissionAndReload = {
                contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                contactsList = DeviceBridge.readContacts(context)
            },
            onSelect = { c ->
                personOrBank = c.name
                contactPhone = c.phone
                showContactsPicker = false
            },
            onDismiss = { showContactsPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestmentFormContent(
    viewModel: FinanceViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var bankOrInstitution by remember { mutableStateOf("") }
    var assetName by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("GRAM_ALTIN") }
    var amountStr by remember { mutableStateOf("") }
    var entryRateStr by remember(currency) {
        mutableStateOf(
            if (currency == "TRY") "" else formatEditableDecimal(viewModel.tryRateFor(currency), maxDecimals = 2)
        )
    }
    var accountType by remember { mutableStateOf(AccountType.YATIRIM) }
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ModalLabeledField(
            label = if (isEn) "Bank" else "Banka",
            modifier = Modifier.weight(1f)
        ) {
            BankBrandDropdownField(
                selectedBankName = bankOrInstitution,
                isEn = isEn,
                onSelectBank = { bName -> bankOrInstitution = bName },
                onSelectOther = {
                    if (BankBrandCatalog.presetBanks.any { it.equals(bankOrInstitution.trim(), ignoreCase = true) }) {
                        bankOrInstitution = ""
                    }
                },
                testTag = "investment_bank_dropdown"
            )
        }
        ModalLabeledField(
            label = if (isEn) "Account Type" else "Hesap Türü",
            modifier = Modifier.weight(1f)
        ) {
            AccountTypeDropdownField(
                selectedType = accountType,
                lang = lang,
                types = listOf(AccountType.YATIRIM, AccountType.DOVIZ_EMTIA),
                onSelectType = { t -> accountType = t },
                testTag = "investment_type_dropdown"
            )
        }
    }
    ModalLabeledField(if (isEn) "Institution / Bank / Vault (Custom)" else "Kurum / Banka / Kasa") {
        OutlinedTextField(
            value = bankOrInstitution,
            onValueChange = { bankOrInstitution = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
    ModalLabeledField(if (isEn) "Asset Name (e.g., Gold Savings, Stock)" else "Varlık Adı (Örn: Altın Birikim, Döviz)") {
        OutlinedTextField(
            value = assetName,
            onValueChange = { assetName = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ModalLabeledField(if (isEn) "Quantity" else "Miktar", Modifier.weight(1.1f)) {
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = sanitizeDecimalInput(it) },
                visualTransformation = numberTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        ModalLabeledField(if (isEn) "Unit" else "Birim", Modifier.weight(1.1f)) {
            CurrencyDropdownField(
                selectedCurrency = currency,
                options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN", "GUMUS", "BTC", "ETH"),
                isEn = isEn,
                onSelectCurrency = { code -> currency = code },
                testTag = "investment_currency_dropdown"
            )
        }
    }

    if (currency != "TRY") {
        ModalLabeledField(if (isEn) "Purchase / Entry Rate (TRY per unit)" else "Alış Kuru (1 Birim TL Fiyatı)") {
            OutlinedTextField(
                value = entryRateStr,
                onValueChange = { entryRateStr = sanitizeDecimalInput(it) },
                visualTransformation = numberTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    ModalActionFooter(
        cancelText = strings.cancel,
        saveText = if (isEn) "Save Investment / Asset" else "Yatırım / Varlığı Kaydet",
        accentColor = InfoBlue,
        onCancel = onCancel,
        onSave = {
            val qty = parseLocalizedDouble(amountStr) ?: 0.0
            val liveRate = viewModel.tryRateFor(currency)
            val tryValue = if (currency == "TRY") qty else qty * liveRate
            val entryRate = if (currency == "TRY") null else (parseLocalizedDouble(entryRateStr) ?: liveRate)
            viewModel.saveAccount(
                BankAccount(
                    bankName = bankOrInstitution.ifBlank { if (isEn) "Investment" else "Yatırım" },
                    accountName = assetName.ifBlank { currency },
                    accountType = accountType.name,
                    currency = currency,
                    balance = tryValue,
                    entryRate = entryRate
                ),
                onDone = onSaved
            )
        }
    )
}

@Composable
private fun StatementScannerContent(
    viewModel: FinanceViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val isScanning by viewModel.statementScanBusy.collectAsStateWithLifecycle()
    var lastStatus by remember { mutableStateOf<String?>(null) }

    val statementLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lastStatus = null
            viewModel.importScannedStatement(context, uri) { resultMsg ->
                lastStatus = resultMsg
            }
        }
    }

    ModalSectionCard(accentColor = WarningAmber) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = WarningAmber)
            Column(Modifier.weight(1f)) {
                Text(
                    if (isEn) "PDF & Excel Bank Statement Import" else "PDF ve Excel Ekstre Tarama",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEn) {
                        "Select a PDF, .xlsx, .xls, or .csv statement. If the card or bank is not registered yet, it will be added automatically along with that month's transactions."
                    } else {
                        "PDF, Excel (.xlsx/.xls) veya CSV ekstrenizi seçin. Kart veya banka sistemde kayıtlıysa doğrudan o aya eklenir; kayıtlı değilse otomatik hesap oluşturularak eklenir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            enabled = !isScanning,
            onClick = {
                statementLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel",
                        "text/csv",
                        "text/comma-separated-values"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (isScanning) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Analyzing Statement..." else "Ekstre Taranıyor & İşleniyor...")
            } else {
                Icon(Icons.Rounded.TableView, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Select PDF or Excel Statement" else "PDF veya Excel Ekstre Seç")
            }
        }
    }

    lastStatus?.let { status ->
        ModalSectionCard(accentColor = IncomeGreen) {
            Text(status, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
        Button(onClick = onSaved, modifier = Modifier.fillMaxWidth()) {
            Text(strings.ok)
        }
    } ?: run {
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text(strings.close)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReceiptScannerContent(
    viewModel: FinanceViewModel,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    receiptScanState: ReceiptScanUiState,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val preferOfflineScan by viewModel.preferOfflineScan.collectAsStateWithLifecycle()
    val lastReceiptScanEngine by viewModel.lastReceiptScanEngine.collectAsStateWithLifecycle()
    val lastStandingOrderMatch by viewModel.lastStandingOrderMatch.collectAsStateWithLifecycle()
    var scanHistoryExpanded by remember { mutableStateOf(false) }
    val view = LocalView.current
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        viewModel.endExternalActivity()
        if (uris.isNotEmpty()) {
            viewModel.scanReceiptBatchUris(context, uris, ReceiptBatchKind.IMAGE)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.endExternalActivity()
        val uri = pendingCameraUriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        pendingCameraUriStr = null
        if (success && uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { DeviceBridge.decodeScaledBitmap(context, uri) }
                if (bmp != null) {
                    viewModel.scanReceiptBitmaps(listOf(bmp))
                } else {
                    viewModel.showMessage(
                        if (isEn) "Captured photo could not be read. Please retry or pick from gallery."
                        else "Çekilen fotoğraf okunamadı. Lütfen tekrar çekin veya galeriden seçin."
                    )
                }
            }
        } else if (success && uri == null) {
            viewModel.showMessage(
                if (isEn) "Photo path was lost. Please try taking the photo again."
                else "Fotoğraf dosyası bulunamadı. Lütfen tekrar deneyin."
            )
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.endExternalActivity()
        if (uris.isNotEmpty()) {
            viewModel.scanReceiptBatchUris(context, uris, ReceiptBatchKind.PDF)
        }
    }

    val htmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.endExternalActivity()
        if (uris.isNotEmpty()) {
            viewModel.scanReceiptBatchUris(context, uris, ReceiptBatchKind.HTML)
        }
    }

    Text(
        text = if (isEn) {
            "Upload unlimited receipts or invoices (image, PDF, or HTML). Works both online (Gemini) and offline (on-device OCR) with zero daily limit."
        } else {
            "Sınırsız sayıda fiş veya faturanızı (görsel, PDF veya HTML) ekleyin. Günlük limit olmadan hem çevrimiçi (Gemini) hem çevrimdışı (cihaz içi OCR) çalışır."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilterChip(
            selected = !preferOfflineScan,
            onClick = {
                AppHaptics.tick(view)
                viewModel.setPreferOfflineScan(false)
            },
            label = {
                Text(
                    if (isEn) "Auto (Online/Off)" else "Otomatik (Online/Off)",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier.testTag("receipt_mode_auto_chip")
        )
        FilterChip(
            selected = preferOfflineScan,
            onClick = {
                AppHaptics.tick(view)
                viewModel.setPreferOfflineScan(true)
            },
            label = {
                Text(
                    if (isEn) "Offline (Unlimited)" else "Çevrimdışı (Limitsiz)",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            modifier = Modifier.testTag("receipt_mode_offline_chip")
        )
    }

    if (!lastReceiptScanEngine.isNullOrBlank()) {
        val rawEngine = lastReceiptScanEngine.orEmpty()
        val isLocal = rawEngine.contains("Yerel", ignoreCase = true) ||
            rawEngine.contains("Çevrimdışı", ignoreCase = true)
        val badgeColor = if (isLocal) Color(0xFF2DD4BF) else InfoBlue
        val cleanEngine = if (rawEngine.contains("Limitsiz", ignoreCase = true)) {
            rawEngine
        } else {
            if (isEn) "$rawEngine • Unlimited" else "$rawEngine • Limitsiz"
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = badgeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("receipt_scan_engine_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    if (isLocal) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isEn) "Last scan: $cleanEngine" else "Son tarama: $cleanEngine",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }

    lastStandingOrderMatch?.let { orderMatch ->
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = IncomeGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("receipt_standing_order_match_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    Icons.Rounded.CreditCard,
                    contentDescription = null,
                    tint = IncomeGreen,
                    modifier = Modifier.size(16.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Standing order matched: ${orderMatch.accountLabel}" else "Talimat kartı eşleşti: ${orderMatch.accountLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen
                    )
                    Text(
                        text = if (isEn) orderMatch.matchReasonEn else orderMatch.matchReasonTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (prefs.scanHistory.isNotEmpty() || prefs.learnedScanTemplates.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { scanHistoryExpanded = !scanHistoryExpanded }
                        .testTag("receipt_scan_history_header"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) {
                                "Scan History (${prefs.scanHistory.size})"
                            } else {
                                "Tarama Geçmişi (${prefs.scanHistory.size})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isEn) {
                                "${prefs.learnedScanTemplates.size} offline rule(s) learned from online scans"
                            } else {
                                "Çevrimiçi taramadan öğrenilen ${prefs.learnedScanTemplates.size} kural"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (scanHistoryExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (scanHistoryExpanded) (if (isEn) "Collapse" else "Daralt") else (if (isEn) "Expand" else "Genişlet"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (scanHistoryExpanded) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    if (prefs.learnedScanTemplates.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = InfoBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = prefs.learnedScanTemplates.take(5).joinToString(", ") {
                                    it.provider.ifBlank { it.displayMerchant.ifBlank { it.merchantPattern } }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InfoBlue,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearLearnedScanTemplates() },
                                modifier = Modifier.testTag("receipt_clear_learned_rules_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = if (isEn) "Reset learned rules" else "Öğrenilen kuralları sıfırla",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    prefs.scanHistory.take(8).forEach { entry ->
                        val statusColor = when (entry.status) {
                            "DUPLICATE" -> WarningAmber
                            "MATCHED_ORDER" -> IncomeGreen
                            "LEARNED_RULE" -> InfoBlue
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val statusLabel = when (entry.status) {
                            "DUPLICATE" -> if (isEn) "Duplicate" else "Tekrar"
                            "MATCHED_ORDER" -> if (isEn) "Card Matched" else "Talimat Eşleşti"
                            "LEARNED_RULE" -> if (isEn) "Rule Learned" else "Kural Öğrenildi"
                            else -> if (isEn) "Verified" else "Doğrulandı"
                        }
                        val engineLabel = when (entry.engine) {
                            "ONLINE" -> if (isEn) "Online" else "Çevrimiçi"
                            "FALLBACK" -> if (isEn) "Fallback" else "Yedek OCR"
                            else -> if (isEn) "Offline" else "Yerel OCR"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.merchant} • ${FinanceFormatters.formatMoney(entry.amount, entry.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(engineLabel)
                                        append(" • ")
                                        append(FinanceFormatters.formatDate(entry.timestampEpoch))
                                        if (entry.matchedAccountLabel.isNotBlank()) append(" • ${entry.matchedAccountLabel}")
                                        if (entry.invoiceNo.isNotBlank()) append(" • #${entry.invoiceNo}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (prefs.scanHistory.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { viewModel.clearScanHistory() },
                                modifier = Modifier.testTag("receipt_clear_scan_history_button")
                            ) {
                                Text(
                                    text = if (isEn) "Clear History" else "Geçmişi Temizle",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    viewModel.beginExternalActivity()
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "From Gallery" else "Galeriden Ekle", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    runCatching { DeviceBridge.createCameraOutputUri(context) }
                        .onSuccess { outUri ->
                            pendingCameraUriStr = outUri.toString()
                            viewModel.beginExternalActivity()
                            runCatching { cameraLauncher.launch(outUri) }
                                .onFailure {
                                    viewModel.endExternalActivity()
                                    pendingCameraUriStr = null
                                    viewModel.showMessage(
                                        if (isEn) "Camera could not be opened." else "Kamera açılamadı."
                                    )
                                }
                        }
                        .onFailure {
                            viewModel.showMessage(
                                if (isEn) "Temporary photo file could not be created."
                                else "Geçici fotoğraf dosyası oluşturulamadı."
                            )
                        }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_camera_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Camera" else "Kameradan Tara", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    viewModel.beginExternalActivity()
                    pdfLauncher.launch(arrayOf("application/pdf"))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Add PDF" else "PDF Ekle", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    viewModel.beginExternalActivity()
                    htmlLauncher.launch(arrayOf("text/html", "application/xhtml+xml"))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("receipt_html_button")
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isEn) "Add HTML" else "HTML Ekle", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }

    when (receiptScanState) {
        ReceiptScanUiState.Idle -> Unit
        is ReceiptScanUiState.Scanning -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = if (receiptScanState.total > 1) {
                            if (isEn) "Scanning ${receiptScanState.current} / ${receiptScanState.total}..."
                            else "${receiptScanState.current} / ${receiptScanState.total} dosya taranıyor..."
                        } else {
                            if (isEn) "AI is analyzing your receipt..." else "Yapay Zeka fişi analiz ediyor..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (receiptScanState.total > 1) {
                    LinearProgressIndicator(
                        progress = {
                            (receiptScanState.current.toFloat() / receiptScanState.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (receiptScanState.currentLabel.isNotBlank()) {
                    Text(
                        text = receiptScanState.currentLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        is ReceiptScanUiState.BatchSuccess -> {
            val items = receiptScanState.items
            val selectedItems = items.filter { it.selected }
            val allSelected = items.isNotEmpty() && items.all { it.selected }
            val selectedTotalTry = selectedItems.sumOf { item ->
                val p = item.result
                if (p.currency == "TRY") p.totalAmount else p.totalAmount * viewModel.tryRateFor(p.currency)
            }
            var sharedAccountId by remember { mutableStateOf<String?>(null) }
            var sharedAccExpanded by remember { mutableStateOf(false) }
            var sharedFamilyMember by remember { mutableStateOf("") } // "" = Kişisel, "Aile" = Aile, or member name
            var sharedFamilyExpanded by remember { mutableStateOf(false) }
            var editingBatchItem by remember { mutableStateOf<com.example.ui.viewmodel.BatchReceiptItem?>(null) }
            val chosenSharedAcc = accounts.firstOrNull { it.id == sharedAccountId }
            val familyOptions = remember(familyMembers, isEn) {
                buildList {
                    add("" to (if (isEn) "Personal" else "Kişisel"))
                    add("Aile" to (if (isEn) "Family" else "Aile"))
                    familyMembers.forEach { m -> add(m.name to m.name) }
                }
            }
            val sharedFamilyDisplay = familyOptions.firstOrNull { it.first == sharedFamilyMember }?.second
                ?: sharedFamilyMember.ifBlank { if (isEn) "Personal" else "Kişisel" }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) {
                                "${items.size} scanned (${selectedItems.size} selected)"
                            } else {
                                "${items.size} dosya tarandı (${selectedItems.size} seçili)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { viewModel.setAllBatchReceiptsSelected(!allSelected) }
                        ) {
                            Text(
                                if (allSelected) (if (isEn) "Clear All" else "Temizle")
                                else (if (isEn) "Select All" else "Tümünü Seç"),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Text(
                        text = if (isEn) {
                            "Selected Total: ${FinanceFormatters.formatMoney(selectedTotalTry)}"
                        } else {
                            "Seçili Toplam: ${FinanceFormatters.formatMoney(selectedTotalTry)}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (receiptScanState.failedCount > 0) {
                        Text(
                            text = if (isEn) {
                                "${receiptScanState.failedCount} file(s) could not be read or parsed."
                            } else {
                                "${receiptScanState.failedCount} dosya okunamadı veya taranamadı."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                ModalLabeledField(if (isEn) "Apply Card / Account to Selected" else "Seçilenler için Kart / Hesap (Toplu)") {
                    ExposedDropdownMenuBox(
                        expanded = sharedAccExpanded,
                        onExpandedChange = { sharedAccExpanded = !sharedAccExpanded }
                    ) {
                        OutlinedTextField(
                            value = chosenSharedAcc?.let { "${it.bankName} - ${it.accountName}" }
                                ?: (if (isEn) "Auto-match card last 4 / Cash" else "Otomatik eşleştir (Son 4 hane) / Nakit"),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = chosenSharedAcc?.let { acc ->
                                {
                                    BankLogoBadge(
                                        brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                        size = 24.dp
                                    )
                                }
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(sharedAccExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = sharedAccExpanded, onDismissRequest = { sharedAccExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Auto-match card last 4 / Cash" else "Otomatik eşleştir / Nakit") },
                                onClick = {
                                    sharedAccountId = null
                                    viewModel.applyAccountToSelectedBatchReceipts(null)
                                    sharedAccExpanded = false
                                }
                            )
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        BankLogoBadge(
                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                            size = 24.dp
                                        )
                                    },
                                    text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                                    onClick = {
                                        sharedAccountId = acc.id
                                        viewModel.applyAccountToSelectedBatchReceipts(acc.id)
                                        sharedAccExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            ModalLabeledField(if (isEn) "Apply Person / Family to Selected" else "Seçilenler için Kim İçin? / Aile (Toplu)") {
                ExposedDropdownMenuBox(
                    expanded = sharedFamilyExpanded,
                    onExpandedChange = { sharedFamilyExpanded = !sharedFamilyExpanded }
                ) {
                    OutlinedTextField(
                        value = sharedFamilyDisplay,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(sharedFamilyExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = sharedFamilyExpanded, onDismissRequest = { sharedFamilyExpanded = false }) {
                        familyOptions.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    sharedFamilyMember = key
                                    viewModel.applyFamilyToSelectedBatchReceipts(key)
                                    sharedFamilyExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    val parsed = item.result
                    val catSpec = CategoryIconCatalog.resolve(parsed.category)
                    var rowAccMenu by remember(item.id) { mutableStateOf(false) }
                    var rowFamilyMenu by remember(item.id) { mutableStateOf(false) }
                    var rowItemsExpanded by remember(item.id) { mutableStateOf(false) }
                    val matchedByLast4 = accounts.firstOrNull {
                        parsed.cardLast4.isNotBlank() && it.last4Digits == parsed.cardLast4
                    }
                    val resolvedRowAcc = accounts.firstOrNull { it.id == (item.assignedAccountId ?: sharedAccountId) }
                        ?: matchedByLast4
                    val rowAccLabel = resolvedRowAcc?.let {
                        val suffix = it.last4Digits?.let { d -> " *$d" } ?: ""
                        "${it.bankName}$suffix"
                    } ?: (if (isEn) "Auto / Cash" else "Oto / Nakit")
                    val resolvedRowFamilyKey = item.assignedFamilyMember ?: sharedFamilyMember
                    val rowFamilyLabel = familyOptions.firstOrNull { it.first == resolvedRowFamilyKey }?.second
                        ?: resolvedRowFamilyKey.ifBlank { if (isEn) "Personal" else "Kişisel" }

                    var showBatchCompareDialog by remember(item.id) { mutableStateOf(false) }
                    val batchDupMatch = remember(item.id, parsed) {
                        if (parsed.isDuplicate) viewModel.findDuplicateForParsed(parsed) else null
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                parsed.isDuplicate -> ExpenseRed.copy(alpha = 0.10f)
                                item.selected -> MaterialTheme.colorScheme.surface
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                        ),
                        border = BorderStroke(
                            width = if (parsed.isDuplicate) 1.5.dp else 1.dp,
                            color = if (parsed.isDuplicate) ExpenseRed.copy(alpha = 0.85f)
                            else if (item.selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    modifier = Modifier.padding(start = 4.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { viewModel.toggleBatchReceiptSelection(item.id) }
                                )
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (UtilityBrandCatalog.isUtilityCategory(parsed.category) || parsed.utilityProvider.isNotBlank()) {
                                            UtilityBrandBadge(
                                                provider = parsed.utilityProvider.ifBlank { null },
                                                category = parsed.category,
                                                size = 24.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = catSpec.icon,
                                                contentDescription = null,
                                                tint = catSpec.color,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = parsed.merchant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (parsed.isRegular) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = InfoBlue.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (isEn) "Regular" else "Düzenli",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InfoBlue,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        val rowIssueEpoch = remember(parsed.dateText, parsed.timeText) {
                                            viewModel.parseInvoiceDateEpoch(parsed.dateText, parsed.timeText, System.currentTimeMillis())
                                        }
                                        val isRowPastCycle = remember(rowIssueEpoch, resolvedRowAcc, prefs.timeZoneId) {
                                            resolvedRowAcc != null && !shouldDateAffectAccountBalance(
                                                txEpoch = rowIssueEpoch,
                                                account = resolvedRowAcc,
                                                timeZoneId = prefs.timeZoneId
                                            )
                                        }
                                        if (isRowPastCycle) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = WarningAmber.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (isEn) "Past Cycle" else "Geçmiş Dönem",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = WarningAmber,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (parsed.isDuplicate) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ExpenseRed
                                            ) {
                                                Text(
                                                    text = if (isEn) "DUPLICATE" else "MÜKERRER",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(FinanceFormatters.formatMoney(parsed.totalAmount, parsed.currency))
                                            append(" • ${localizedCategoryName(parsed.category, lang)}")
                                            if (parsed.utilityProvider.isNotBlank()) append(" (${parsed.utilityProvider})")
                                            append(" • ${if (isEn) "VAT" else "KDV"} %${formatVatPercentLabel(parsed.vatRate)}")
                                            if (parsed.vatAmount > 0.0) {
                                                append(" (${FinanceFormatters.formatMoney(parsed.vatAmount, parsed.currency)})")
                                            }
                                            if (parsed.lineItems.isNotEmpty()) {
                                                append(" • ${parsed.lineItems.size} ${if (isEn) "items" else "ürün"}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val cons = parsed.consumptionAmount
                                    if (cons != null && cons > 0.0) {
                                        Text(
                                            text = buildString {
                                                append(if (isEn) "Usage: " else "Tüketim: ")
                                                append("${"%.1f".format(cons)} ${parsed.consumptionUnit.ifBlank { UtilityBrandCatalog.defaultUnitForCategory(parsed.category) }}")
                                                parsed.readingDays?.let { append(" • $it ${if (isEn) "days" else "gün"}") }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfoBlue,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (parsed.isDuplicate) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ExpenseRed.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.65f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (isEn) {
                                                        parsed.duplicateReasonEn.ifBlank { parsed.duplicateReason.ifBlank { "Matching record already exists." } }
                                                    } else {
                                                        parsed.duplicateReason.ifBlank { "Bu fatura zaten işlendi!" }
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ExpenseRed,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (batchDupMatch != null) {
                                                    OutlinedButton(
                                                        onClick = { showBatchCompareDialog = true },
                                                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.8f)),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("batch_dup_compare_${item.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (isEn) "Compare" else "Karşılaştır", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        if (showBatchCompareDialog && batchDupMatch != null) {
                                            val matchedExisting = remember(batchDupMatch.matchedId) {
                                                viewModel.findTransactionById(batchDupMatch.matchedId)
                                            }
                                            DuplicateReceiptCompareDialog(
                                                scanned = ScannedCompareSnapshot(
                                                    merchant = parsed.merchant,
                                                    amount = parsed.totalAmount,
                                                    currency = parsed.currency,
                                                    vatRate = parsed.vatRate,
                                                    vatAmount = parsed.vatAmount,
                                                    invoiceNo = parsed.invoiceNo,
                                                    contractNo = parsed.contractNo,
                                                    dateEpoch = viewModel.parseInvoiceDateEpoch(parsed.dateText, parsed.timeText, System.currentTimeMillis()),
                                                    dateText = parsed.dateText,
                                                    accountLabel = rowAccLabel,
                                                    lineItems = parsed.lineItems
                                                ),
                                                existingTx = matchedExisting,
                                                match = batchDupMatch,
                                                accounts = accounts,
                                                timeZoneId = prefs.timeZoneId,
                                                onDismiss = { showBatchCompareDialog = false }
                                            )
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            if (parsed.dateText.isNotBlank()) {
                                                append(if (isEn) "Issue: ${parsed.dateText}" else "Kesilme: ${parsed.dateText}")
                                                append(" • ")
                                            }
                                            append(item.sourceName)
                                            if (parsed.invoiceNo.isNotBlank()) append(" • #${parsed.invoiceNo}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { editingBatchItem = item },
                                    modifier = Modifier.testTag("batch_receipt_edit_${idx + 1}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = strings.editButton,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeBatchReceiptItem(item.id) }
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = ExpenseRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Inline per-row Card / Account and Person / Family quick pills
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (accounts.isNotEmpty()) {
                                    androidx.compose.foundation.layout.Box {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                            onClick = { rowAccMenu = true },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CreditCard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = rowAccLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        DropdownMenu(expanded = rowAccMenu, onDismissRequest = { rowAccMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text(if (isEn) "Auto-match / Cash" else "Otomatik / Nakit") },
                                                onClick = {
                                                    viewModel.updateBatchReceiptAccount(item.id, null)
                                                    rowAccMenu = false
                                                }
                                            )
                                            accounts.forEach { acc ->
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        BankLogoBadge(
                                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                                            size = 24.dp
                                                        )
                                                    },
                                                    text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                                                    onClick = {
                                                        viewModel.updateBatchReceiptAccount(item.id, acc.id)
                                                        rowAccMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                androidx.compose.foundation.layout.Box {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                        onClick = { rowFamilyMenu = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = rowFamilyLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    DropdownMenu(expanded = rowFamilyMenu, onDismissRequest = { rowFamilyMenu = false }) {
                                        familyOptions.forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    viewModel.updateBatchReceiptFamily(item.id, key)
                                                    rowFamilyMenu = false
                                                }
                                            )
                                        }
                                    }
                                }

                                if (parsed.lineItems.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InfoBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.32f)),
                                        onClick = { rowItemsExpanded = !rowItemsExpanded },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("batch_receipt_items_toggle_${idx + 1}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.ReceiptLong,
                                                contentDescription = null,
                                                tint = InfoBlue,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (rowItemsExpanded) {
                                                    if (isEn) "Hide (${parsed.lineItems.size})" else "Gizle (${parsed.lineItems.size})"
                                                } else {
                                                    if (isEn) "${parsed.lineItems.size} items" else "${parsed.lineItems.size} kalem"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = InfoBlue,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowItemsExpanded && parsed.lineItems.isNotEmpty()) {
                                com.example.ui.components.ReceiptLineItemsPreviewCard(
                                    items = parsed.lineItems,
                                    currency = parsed.currency,
                                    editable = false
                                )
                            }
                        }
                    }
                }
            }

            editingBatchItem?.let { editTarget ->
                BatchReceiptRowEditorDialog(
                    item = editTarget,
                    accounts = accounts,
                    familyOptions = familyOptions,
                    defaultAccountId = sharedAccountId,
                    defaultFamilyKey = sharedFamilyMember,
                    onSave = { updatedResult, chosenAccId, chosenFam ->
                        viewModel.updateBatchReceiptItem(
                            itemId = editTarget.id,
                            updatedResult = updatedResult,
                            accountId = chosenAccId,
                            familyMember = chosenFam
                        )
                        editingBatchItem = null
                    },
                    onDismiss = { editingBatchItem = null }
                )
            }

            var batchOnlyCurrentCycle by remember(items.size) { mutableStateOf(true) }
            val batchPastCycleCount = remember(selectedItems, accounts, sharedAccountId, prefs.timeZoneId) {
                val now = System.currentTimeMillis()
                selectedItems.count { item ->
                    val parsed = item.result
                    val matchedByLast4 = accounts.firstOrNull {
                        parsed.cardLast4.isNotBlank() && it.last4Digits == parsed.cardLast4
                    }
                    val targetAcc = accounts.firstOrNull { it.id == (item.assignedAccountId ?: sharedAccountId) }
                        ?: matchedByLast4
                    if (targetAcc == null) false
                    else {
                        val issueEpoch = viewModel.parseInvoiceDateEpoch(parsed.dateText, parsed.timeText, now)
                        !shouldDateAffectAccountBalance(issueEpoch, targetAcc, now, prefs.timeZoneId)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (batchPastCycleCount > 0) WarningAmber.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (batchPastCycleCount > 0) WarningAmber.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isEn) "Update debt for current period only"
                            else "Sadece güncel dönemi borca yansıt",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                !batchOnlyCurrentCycle ->
                                    if (isEn) "All selected bills will be saved as history only (no debt change)."
                                    else "Tüm seçili faturalar sadece geçmişe kaydedilir (kart borcu değişmez)."
                                batchPastCycleCount > 0 ->
                                    if (isEn) "$batchPastCycleCount past-period bill(s) will not affect current card debt."
                                    else "$batchPastCycleCount geçmiş dönem fatura güncel kart borcuna eklenmeyecek."
                                else ->
                                    if (isEn) "Past-period bills are excluded from current card debt automatically."
                                    else "Geçmiş dönem faturalar otomatik olarak güncel borçtan hariç tutulur."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (batchPastCycleCount > 0 && batchOnlyCurrentCycle) WarningAmber
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = batchOnlyCurrentCycle,
                        onCheckedChange = { batchOnlyCurrentCycle = it },
                        modifier = Modifier.testTag("batch_current_cycle_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearReceiptScan() },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (isEn) "Clear" else "Temizle")
                }
                Button(
                    enabled = selectedItems.isNotEmpty(),
                    onClick = {
                        val nowEpoch = System.currentTimeMillis()
                        val txs = selectedItems.map { item ->
                            val parsed = item.result
                            val matchedByLast4 = accounts.firstOrNull {
                                parsed.cardLast4.isNotBlank() && it.last4Digits == parsed.cardLast4
                            }
                            val targetAcc = accounts.firstOrNull { it.id == (item.assignedAccountId ?: sharedAccountId) }
                                ?: matchedByLast4
                            val targetFamily = (item.assignedFamilyMember ?: sharedFamilyMember).takeIf { it.isNotBlank() }
                            val issueEpoch = viewModel.parseInvoiceDateEpoch(parsed.dateText, parsed.timeText, nowEpoch)
                            val detectedUtil = UtilityBrandCatalog.detectUtility(
                                merchantOrTitle = parsed.merchant,
                                categoryHint = parsed.category,
                                explicitProvider = parsed.utilityProvider.ifBlank { null }
                            )
                            val finalCategory = parsed.category.ifBlank { detectedUtil?.category ?: "Diğer" }
                            val finalRegular = parsed.isRegular || (detectedUtil != null)
                            val finalProvider = parsed.utilityProvider.takeIf { it.isNotBlank() } ?: detectedUtil?.provider
                            val finalUnit = parsed.consumptionUnit.takeIf { it.isNotBlank() }
                                ?: detectedUtil?.defaultUnit
                                ?: if (parsed.consumptionAmount != null) UtilityBrandCatalog.defaultUnitForCategory(finalCategory) else null
                            FinanceTransaction(
                                kind = "EXPENSE",
                                regular = finalRegular,
                                title = parsed.merchant,
                                category = finalCategory,
                                amount = parsed.totalAmount,
                                currency = parsed.currency,
                                vatRate = parsed.vatRate,
                                vatAmount = parsed.vatAmount,
                                accountId = targetAcc?.id,
                                cardLast4 = targetAcc?.last4Digits ?: parsed.cardLast4.takeIf { it.isNotBlank() },
                                familyMember = targetFamily,
                                invoiceNo = parsed.invoiceNo.trim().takeIf { it.isNotBlank() },
                                invoiceTime = parsed.timeText.trim().takeIf { it.isNotBlank() },
                                contractNo = parsed.contractNo.trim().takeIf { it.isNotBlank() },
                                installationNo = parsed.installationNo.trim().takeIf { it.isNotBlank() },
                                utilityProvider = finalProvider,
                                consumptionAmount = parsed.consumptionAmount,
                                consumptionUnit = finalUnit,
                                readingDays = parsed.readingDays,
                                recordDateEpoch = nowEpoch,
                                invoiceDateEpoch = issueEpoch,
                                receiptHash = viewModel.buildReceiptHash(parsed),
                                paymentDateEpoch = issueEpoch,
                                lineItemsJson = com.example.model.ReceiptLineItemCodec.encode(parsed.lineItems)
                            )
                        }
                        viewModel.saveTransactionsBatch(
                            txs = txs,
                            updateAccountBalance = if (batchOnlyCurrentCycle) null else false
                        ) {
                            viewModel.clearReceiptScan()
                            onSaved()
                        }
                    },
                    modifier = Modifier.weight(1.5f).height(48.dp).testTag("receipt_batch_save_button")
                ) {
                    Text(
                        if (isEn) "Save Selected (${selectedItems.size})"
                        else "Seçilenleri Kaydet (${selectedItems.size})"
                    )
                }
            }
        }
        is ReceiptScanUiState.Error -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = receiptScanState.message,
                    color = ExpenseRed,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        is ReceiptScanUiState.Success -> {
            val parsed = receiptScanState.result
            val matchedInitial = remember(parsed, accounts) {
                accounts.firstOrNull {
                    parsed.cardLast4.isNotBlank() && it.last4Digits == parsed.cardLast4
                }
            }
            val initialUtility = remember(parsed) {
                UtilityBrandCatalog.detectUtility(
                    merchantOrTitle = parsed.merchant,
                    categoryHint = parsed.category,
                    explicitProvider = parsed.utilityProvider.ifBlank { null }
                )
            }
            var isEditing by remember(parsed) { mutableStateOf(false) }
            var editMerchant by remember(parsed) { mutableStateOf(parsed.merchant) }
            var editCategory by remember(parsed) { mutableStateOf(initialUtility?.category ?: parsed.category) }
            var editRegular by remember(parsed) { mutableStateOf(parsed.isRegular || initialUtility != null) }
            var editProvider by remember(parsed) { mutableStateOf(parsed.utilityProvider.ifBlank { initialUtility?.provider.orEmpty() }) }
            var editConsumptionStr by remember(parsed) {
                mutableStateOf(parsed.consumptionAmount?.let { formatEditableDecimal(it) }.orEmpty())
            }
            var editUnit by remember(parsed) {
                mutableStateOf(parsed.consumptionUnit.ifBlank { initialUtility?.defaultUnit ?: UtilityBrandCatalog.defaultUnitForCategory(parsed.category) })
            }
            var editReadingDaysStr by remember(parsed) { mutableStateOf(parsed.readingDays?.toString().orEmpty()) }
            var editContractNo by remember(parsed) { mutableStateOf(parsed.contractNo) }
            var editInstallationNo by remember(parsed) { mutableStateOf(parsed.installationNo) }
            var editIssueDateEpoch by remember(parsed) {
                mutableLongStateOf(viewModel.parseInvoiceDateEpoch(parsed.dateText, parsed.timeText, System.currentTimeMillis()))
            }
            var showIssueDatePicker by remember { mutableStateOf(false) }
            var editAmountStr by remember(parsed) { mutableStateOf(formatEditableDecimal(parsed.totalAmount)) }
            var editCurrency by remember(parsed) { mutableStateOf(parsed.currency.ifBlank { "TRY" }) }
            var editVatRateStr by remember(parsed) { mutableStateOf(formatEditableDecimal(parsed.vatRate).ifBlank { "0" }) }
            var editVatAmountStr by remember(parsed) { mutableStateOf(if (parsed.vatAmount > 0.0) formatEditableDecimal(parsed.vatAmount) else "") }
            val numberTransformation = rememberTurkishNumberVisualTransformation()
            var editInvoiceNo by remember(parsed) { mutableStateOf(parsed.invoiceNo) }
            var editTimeText by remember(parsed) { mutableStateOf(parsed.timeText) }
            var editNotes by remember(parsed) { mutableStateOf("") }
            var editLineItems by remember(parsed) { mutableStateOf(parsed.lineItems) }
            var selectedAccountId by remember(parsed, matchedInitial) { mutableStateOf(matchedInitial?.id) }
            var cardMenuExpanded by remember { mutableStateOf(false) }
            var catMenuExpanded by remember { mutableStateOf(false) }

            val isEditUtility = UtilityBrandCatalog.isUtilityCategory(editCategory) || editProvider.isNotBlank()
            val chosenCard = accounts.firstOrNull { it.id == selectedAccountId }

            if (showIssueDatePicker) {
                val dpState = rememberDatePickerState(initialSelectedDateMillis = editIssueDateEpoch)
                DatePickerDialog(
                    onDismissRequest = { showIssueDatePicker = false },
                    confirmButton = {
                        TextButton(onClick = {
                            dpState.selectedDateMillis?.let { editIssueDateEpoch = it }
                            showIssueDatePicker = false
                        }) { Text(strings.ok) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showIssueDatePicker = false }) { Text(strings.cancel) }
                    }
                ) {
                    DatePicker(state = dpState)
                }
            }

            var showSingleDupCompare by remember(parsed) { mutableStateOf(false) }
            val liveDupMatch = remember(
                parsed,
                editMerchant,
                editAmountStr,
                editCurrency,
                editInvoiceNo,
                editContractNo,
                editRegular,
                editIssueDateEpoch,
                editTimeText,
                editLineItems
            ) {
                val liveAmt = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount
                viewModel.findDuplicateForParsed(
                    parsed = parsed.copy(
                        merchant = editMerchant.ifBlank { parsed.merchant },
                        totalAmount = liveAmt,
                        currency = editCurrency,
                        invoiceNo = editInvoiceNo.trim(),
                        contractNo = editContractNo.trim(),
                        isRegular = editRegular,
                        timeText = editTimeText.trim(),
                        lineItems = editLineItems
                    ),
                    overrideDateEpoch = editIssueDateEpoch
                )
            }
            val effectiveIsDuplicate = liveDupMatch != null
            val effectiveDupReason = if (liveDupMatch != null) {
                if (isEn) liveDupMatch.reasonEn else liveDupMatch.reasonTr
            } else ""

            if (effectiveIsDuplicate && liveDupMatch != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ExpenseRed.copy(alpha = 0.16f)),
                    border = BorderStroke(1.5.dp, ExpenseRed.copy(alpha = 0.88f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_dup_warning_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = if (isEn) "Duplicate Warning" else "Mükerrer Uyarısı",
                                tint = ExpenseRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ExpenseRed
                                ) {
                                    Text(
                                        text = if (isEn) "DUPLICATE MATCH DETECTED" else "MÜKERRER EŞLEŞME BULUNDU",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = if (isEn) {
                                        "This bill is already recorded! (${editMerchant.ifBlank { parsed.merchant }} - ${FinanceFormatters.formatMoney(parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount, editCurrency)})"
                                    } else {
                                        "Bu fatura zaten işlendi! (${editMerchant.ifBlank { parsed.merchant }} - ${FinanceFormatters.formatMoney(parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount, editCurrency)})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.Bold
                                )
                                if (effectiveDupReason.isNotBlank()) {
                                    Text(
                                        text = effectiveDupReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { showSingleDupCompare = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("single_dup_compare_button")
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Compare With Existing Record" else "Bulunan Fiş / Fatura ile Karşılaştır",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (showSingleDupCompare) {
                    val matchedExisting = remember(liveDupMatch.matchedId) {
                        viewModel.findTransactionById(liveDupMatch.matchedId)
                    }
                    val chosenAccLabel = selectedAccountId?.let { id ->
                        accounts.firstOrNull { it.id == id }?.let { "${it.bankName}${it.last4Digits?.let { d -> " *$d" } ?: ""}" }
                    } ?: ""
                    DuplicateReceiptCompareDialog(
                        scanned = ScannedCompareSnapshot(
                            merchant = editMerchant.ifBlank { parsed.merchant },
                            amount = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount,
                            currency = editCurrency,
                            vatRate = parseLocalizedDouble(editVatRateStr) ?: parsed.vatRate,
                            vatAmount = parseLocalizedDouble(editVatAmountStr)?.takeIf { it >= 0.0 } ?: parsed.vatAmount,
                            invoiceNo = editInvoiceNo.trim(),
                            contractNo = editContractNo.trim(),
                            dateEpoch = editIssueDateEpoch,
                            dateText = parsed.dateText,
                            accountLabel = chosenAccLabel,
                            lineItems = editLineItems
                        ),
                        existingTx = matchedExisting,
                        match = liveDupMatch,
                        accounts = accounts,
                        timeZoneId = prefs.timeZoneId,
                        onDismiss = { showSingleDupCompare = false }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isEditUtility) {
                                UtilityBrandBadge(provider = editProvider.ifBlank { null }, category = editCategory, size = 32.dp)
                            }
                            Text(
                                text = if (isEn) "Scan Summary" else "Tarama Özeti",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (editRegular) {
                            StatusPill(text = if (isEn) "Regular Expense" else "Düzenli Gider", tint = InfoBlue)
                        }
                    }
                    Text(
                        if (isEn) "Merchant / Vendor: $editMerchant" else "Satıcı / Kurum: $editMerchant",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        buildString {
                            append(if (isEn) "Category: ${localizedCategoryName(editCategory, lang)}" else "Kategori: ${localizedCategoryName(editCategory, lang)}")
                            if (editProvider.isNotBlank()) append(" • $editProvider")
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    val displayAmt = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount
                    val displayVatAmt = parseLocalizedDouble(editVatAmountStr)?.takeIf { it >= 0.0 } ?: parsed.vatAmount
                    val displayVatRate = parseLocalizedDouble(editVatRateStr) ?: parsed.vatRate
                    val vatAmtSuffix = if (displayVatAmt > 0.0) " (${FinanceFormatters.formatMoney(displayVatAmt, editCurrency)})" else ""
                    val itemsSuffix = if (editLineItems.isNotEmpty()) {
                        " • ${editLineItems.size} ${if (isEn) "items" else "ürün"}"
                    } else ""
                    Text(
                        if (isEn) {
                            "Amount: ${FinanceFormatters.formatMoney(displayAmt, editCurrency)} • VAT ${formatVatPercentLabel(displayVatRate)}%$vatAmtSuffix$itemsSuffix"
                        } else {
                            "Tutar: ${FinanceFormatters.formatMoney(displayAmt, editCurrency)} • KDV %${formatVatPercentLabel(displayVatRate)}$vatAmtSuffix$itemsSuffix"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val displayCons = parseLocalizedDouble(editConsumptionStr) ?: parsed.consumptionAmount
                    if (isEditUtility && displayCons != null && displayCons > 0.0) {
                        Text(
                            buildString {
                                append(if (isEn) "Consumption: " else "Tüketim: ")
                                append("${"%.1f".format(displayCons)} ${editUnit.ifBlank { UtilityBrandCatalog.defaultUnitForCategory(editCategory) }}")
                                val daysVal = editReadingDaysStr.toIntOrNull() ?: parsed.readingDays
                                if (daysVal != null && daysVal > 0) append(" • $daysVal ${if (isEn) "days" else "gün"}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InfoBlue
                        )
                    }
                    Text(
                        text = (if (isEn) "Issue Date: " else "Kesilme Tarihi: ") +
                            FinanceFormatters.formatDate(editIssueDateEpoch) +
                            (editTimeText.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    if (editInvoiceNo.isNotBlank()) {
                        Text(if (isEn) "Invoice No: $editInvoiceNo" else "Fatura No: $editInvoiceNo", style = MaterialTheme.typography.bodySmall)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chosenCard?.let {
                                if (isEn) "Target Card / Account: ${it.bankName} • ${it.accountName}" + (it.last4Digits?.let { l4 -> " (*$l4)" } ?: "")
                                else "Eklenecek Kart / Hesap: ${it.bankName} • ${it.accountName}" + (it.last4Digits?.let { l4 -> " (*$l4)" } ?: "")
                            } ?: if (parsed.cardLast4.isNotBlank()) {
                                if (isEn) "Card Last 4 (*${parsed.cardLast4}) detected — Choose card below"
                                else "Kart Son 4 (*${parsed.cardLast4}) bulundu — Aşağıdan kart seçebilirsiniz"
                            } else {
                                if (isEn) "Target Account: Cash / General Expense (Optional below)"
                                else "Eklenecek Kart / Hesap: Nakit / Genel Gider (İsterseniz seçin)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (!isEditing && editLineItems.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        com.example.ui.components.ReceiptLineItemsPreviewCard(
                            items = editLineItems,
                            currency = editCurrency,
                            editable = false
                        )
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                ModalLabeledField(if (isEn) "Post to Card / Account" else "Hangi Karta / Hesaba İşlensin?") {
                    ExposedDropdownMenuBox(
                        expanded = cardMenuExpanded,
                        onExpandedChange = { cardMenuExpanded = !cardMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = chosenCard?.let { "${it.bankName} - ${it.accountName}" }
                                ?: (if (isEn) "Cash / No Card Selected" else "Nakit / Kart Seçilmedi"),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = chosenCard?.let { acc ->
                                {
                                    BankLogoBadge(
                                        brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                        size = 24.dp
                                    )
                                }
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cardMenuExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = cardMenuExpanded, onDismissRequest = { cardMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Cash / General Expense" else "Nakit / Genel Gider") },
                                onClick = { selectedAccountId = null; cardMenuExpanded = false }
                            )
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        BankLogoBadge(
                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                            size = 24.dp
                                        )
                                    },
                                    text = { Text("${acc.bankName} • ${acc.accountName} ${acc.last4Digits?.let { "*$it" } ?: ""}") },
                                    onClick = { selectedAccountId = acc.id; cardMenuExpanded = false }
                                )
                            }
                        }
                    }
                }
            }

            if (isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !editRegular,
                            onClick = { editRegular = false },
                            label = { Text(if (isEn) "Irregular" else "Düzensiz Gider") }
                        )
                        FilterChip(
                            selected = editRegular,
                            onClick = { editRegular = true },
                            label = { Text(if (isEn) "Regular" else "Düzenli Gider") }
                        )
                        OutlinedButton(
                            onClick = { showIssueDatePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(FinanceFormatters.formatDate(editIssueDateEpoch), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    ModalLabeledField(if (isEn) "Merchant / Title" else "Satıcı / Başlık") {
                        OutlinedTextField(value = editMerchant, onValueChange = { editMerchant = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    ModalLabeledField(if (isEn) "Category" else "Kategori") {
                        val editCatSpec = CategoryIconCatalog.resolve(editCategory)
                        ExposedDropdownMenuBox(expanded = catMenuExpanded, onExpandedChange = { catMenuExpanded = !catMenuExpanded }) {
                            OutlinedTextField(
                                value = localizedCategoryName(editCategory, lang),
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = editCatSpec.icon,
                                        contentDescription = null,
                                        tint = editCatSpec.color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = catMenuExpanded, onDismissRequest = { catMenuExpanded = false }) {
                                (FinanceCategories.regularExpenses + FinanceCategories.irregularExpenses).distinct().forEach { cat ->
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
                                        onClick = {
                                            editCategory = cat
                                            if (UtilityBrandCatalog.isUtilityCategory(cat)) {
                                                editRegular = true
                                                editUnit = UtilityBrandCatalog.defaultUnitForCategory(cat)
                                            }
                                            catMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (isEditUtility) {
                        val presets = UtilityBrandCatalog.providersForCategory(editCategory)
                        ModalSectionCard(accentColor = InfoBlue) {
                            ModalLabeledField(if (isEn) "Provider / Institution" else "Kurum / Sağlayıcı") {
                                UtilityProviderDropdownField(
                                    value = editProvider,
                                    category = editCategory,
                                    presets = presets,
                                    onValueChange = { editProvider = it },
                                    onPresetSelected = { spec ->
                                        editProvider = spec.name
                                        editUnit = spec.defaultUnit
                                        editRegular = true
                                    },
                                    placeholderText = if (isEn) "Select or type provider" else "Kurum seçin veya yazın",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModalLabeledField(if (isEn) "Usage" else "Tüketim", Modifier.weight(1.2f)) {
                                    OutlinedTextField(
                                        value = editConsumptionStr,
                                        onValueChange = { editConsumptionStr = sanitizeDecimalInput(it) },
                                        visualTransformation = numberTransformation,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                ModalLabeledField(if (isEn) "Unit" else "Birim", Modifier.weight(0.75f)) {
                                    OutlinedTextField(value = editUnit, onValueChange = { editUnit = it.take(8) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                }
                                ModalLabeledField(if (isEn) "Days" else "Gün", Modifier.weight(0.75f)) {
                                    OutlinedTextField(
                                        value = editReadingDaysStr,
                                        onValueChange = { editReadingDaysStr = it.filter { c -> c.isDigit() }.take(3) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "Amount" else "Tutar", Modifier.weight(1.25f)) {
                            OutlinedTextField(
                                value = editAmountStr,
                                onValueChange = { raw ->
                                    val cleaned = sanitizeDecimalInput(raw)
                                    editAmountStr = cleaned
                                    val totalVal = parseLocalizedDouble(cleaned)
                                    val vatVal = parseLocalizedDouble(editVatAmountStr)
                                    if (totalVal != null && vatVal != null && vatVal > 0.0 && totalVal > vatVal) {
                                        val effRate = Math.round((vatVal / (totalVal - vatVal)) * 10000.0) / 100.0
                                        editVatRateStr = formatEditableDecimal(effRate).ifBlank { "0" }
                                    }
                                },
                                visualTransformation = numberTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ModalLabeledField(if (isEn) "Currency" else "Para Birimi", Modifier.weight(1.0f)) {
                            CurrencyDropdownField(
                                selectedCurrency = editCurrency,
                                options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN"),
                                isEn = isEn,
                                onSelectCurrency = { code -> editCurrency = code },
                                compactDisplay = true,
                                testTag = "receipt_edit_currency_dropdown"
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "Total VAT Amt" else "Toplam KDV Tutarı", Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = editVatAmountStr,
                                onValueChange = { raw ->
                                    val cleaned = sanitizeDecimalInput(raw)
                                    editVatAmountStr = cleaned
                                    val vatVal = parseLocalizedDouble(cleaned)
                                    val totalVal = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount
                                    if (vatVal != null && vatVal >= 0.0 && totalVal > vatVal) {
                                        val effRate = if (vatVal == 0.0) 0.0 else Math.round((vatVal / (totalVal - vatVal)) * 10000.0) / 100.0
                                        editVatRateStr = formatEditableDecimal(effRate).ifBlank { "0" }
                                    }
                                },
                                visualTransformation = numberTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("receipt_edit_vat_amount_input")
                            )
                        }
                        ModalLabeledField(if (isEn) "Effective VAT (%)" else "Efektif KDV (%)", Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = editVatRateStr,
                                onValueChange = { raw ->
                                    val cleaned = sanitizeDecimalInput(raw)
                                    editVatRateStr = cleaned
                                    val rateVal = parseLocalizedDouble(cleaned)?.coerceIn(0.0, 100.0)
                                    val totalVal = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount
                                    if (rateVal != null && totalVal > 0.0) {
                                        val computed = if (rateVal == 0.0) 0.0 else Math.round((totalVal * rateVal / (100.0 + rateVal)) * 100.0) / 100.0
                                        editVatAmountStr = if (computed > 0.0) formatEditableDecimal(computed) else "0"
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("receipt_edit_vat_rate_input")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "Invoice No" else "Fatura No", Modifier.weight(1.2f)) {
                            OutlinedTextField(value = editInvoiceNo, onValueChange = { editInvoiceNo = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        ModalLabeledField(if (isEn) "Invoice Time" else "Fatura Saati", Modifier.weight(0.8f)) {
                            OutlinedTextField(value = editTimeText, onValueChange = { editTimeText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    ModalLabeledField(if (isEn) "Notes / Description" else "Açıklama / Not") {
                        OutlinedTextField(value = editNotes, onValueChange = { editNotes = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    com.example.ui.components.ReceiptLineItemsPreviewCard(
                        items = editLineItems,
                        currency = editCurrency,
                        editable = true,
                        onUpdateItems = { editLineItems = it }
                    )
                }
            }

            val singleScanIsCurrentCycle = remember(chosenCard, editIssueDateEpoch, prefs.timeZoneId) {
                chosenCard?.let {
                    shouldDateAffectAccountBalance(
                        txEpoch = editIssueDateEpoch,
                        account = it,
                        timeZoneId = prefs.timeZoneId
                    )
                } ?: true
            }
            var singleScanApplyBalanceOverride by remember(chosenCard?.id, editIssueDateEpoch) {
                mutableStateOf<Boolean?>(null)
            }
            val singleScanEffectiveApply = singleScanApplyBalanceOverride ?: singleScanIsCurrentCycle

            if (chosenCard != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!singleScanIsCurrentCycle && !singleScanEffectiveApply) {
                        WarningAmber.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (!singleScanIsCurrentCycle && !singleScanEffectiveApply) WarningAmber.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (chosenCard.accountType == "KREDI_KARTI") {
                                    if (isEn) "Reflect on current card debt" else "Güncel kart borcuna yansıt"
                                } else {
                                    if (isEn) "Reflect on account balance" else "Hesap bakiyesine yansıt"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (!singleScanIsCurrentCycle && !singleScanEffectiveApply) {
                                    if (isEn) "Past-period bill: saved as history only."
                                    else "Geçmiş dönem faturası: Sadece geçmişe işlenir."
                                } else {
                                    if (isEn) "Toggle off to keep past bills out of current debt."
                                    else "Geçmiş faturaları güncel borca eklememek için kapatabilirsiniz."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!singleScanIsCurrentCycle && !singleScanEffectiveApply) WarningAmber
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = singleScanEffectiveApply,
                            onCheckedChange = { singleScanApplyBalanceOverride = it },
                            modifier = Modifier.testTag("single_scan_apply_balance_switch")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { isEditing = !isEditing },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("receipt_edit_toggle_button")
                ) {
                    Text(if (isEditing) (if (isEn) "Summary" else "Özeti Gör") else strings.adjustButton)
                }
                Button(
                    onClick = {
                        val finalAmount = parseLocalizedDouble(editAmountStr) ?: parsed.totalAmount
                        val editedVatAmt = parseLocalizedDouble(editVatAmountStr)?.takeIf { it >= 0.0 && it < finalAmount }
                        val editedVatRate = parseLocalizedDouble(editVatRateStr)?.coerceIn(0.0, 100.0)
                        val finalVatAmount = when {
                            editedVatAmt != null -> editedVatAmt
                            editedVatRate != null && editedVatRate > 0.0 -> finalAmount * (editedVatRate / (100.0 + editedVatRate))
                            editedVatRate == 0.0 -> 0.0
                            parsed.vatAmount > 0.0 && finalAmount == parsed.totalAmount -> parsed.vatAmount
                            else -> 0.0
                        }
                        val finalVatRate = when {
                            editedVatAmt != null && editedVatAmt > 0.0 && finalAmount > editedVatAmt ->
                                Math.round((editedVatAmt / (finalAmount - editedVatAmt)) * 10000.0) / 100.0
                            editedVatRate != null -> editedVatRate
                            else -> parsed.vatRate
                        }
                        val nowEpoch = System.currentTimeMillis()
                        val finalCat = editCategory.ifBlank { parsed.category }
                        val detectedSave = UtilityBrandCatalog.detectUtility(
                            merchantOrTitle = editMerchant.ifBlank { parsed.merchant },
                            categoryHint = finalCat,
                            explicitProvider = editProvider.ifBlank { null }
                        )
                        val resolvedRegular = editRegular || (detectedSave != null)
                        val resolvedProvider = if (isEditUtility || detectedSave != null) {
                            editProvider.trim().takeIf { it.isNotBlank() } ?: detectedSave?.provider
                        } else null
                        val resolvedCons = if (isEditUtility || detectedSave != null) parseLocalizedDouble(editConsumptionStr) else null
                        val resolvedUnit = if (isEditUtility || detectedSave != null) {
                            editUnit.trim().takeIf { it.isNotBlank() } ?: detectedSave?.defaultUnit
                        } else null
                        viewModel.saveTransaction(
                            FinanceTransaction(
                                kind = "EXPENSE",
                                regular = resolvedRegular,
                                title = editMerchant.ifBlank { parsed.merchant },
                                category = detectedSave?.category ?: finalCat,
                                notes = editNotes.trim().takeIf { it.isNotBlank() },
                                amount = finalAmount,
                                currency = editCurrency,
                                vatRate = finalVatRate,
                                vatAmount = finalVatAmount,
                                accountId = chosenCard?.id,
                                cardLast4 = chosenCard?.last4Digits ?: parsed.cardLast4.takeIf { it.isNotBlank() },
                                invoiceNo = editInvoiceNo.trim().takeIf { it.isNotBlank() },
                                invoiceTime = editTimeText.trim().takeIf { it.isNotBlank() },
                                contractNo = editContractNo.trim().takeIf { it.isNotBlank() },
                                installationNo = editInstallationNo.trim().takeIf { it.isNotBlank() },
                                utilityProvider = resolvedProvider,
                                consumptionAmount = resolvedCons,
                                consumptionUnit = resolvedUnit,
                                readingDays = if (isEditUtility || detectedSave != null) editReadingDaysStr.toIntOrNull()?.coerceIn(1, 366) else null,
                                lineItemsJson = com.example.model.ReceiptLineItemCodec.encode(editLineItems),
                                recordDateEpoch = nowEpoch,
                                invoiceDateEpoch = editIssueDateEpoch,
                                receiptHash = viewModel.buildReceiptHash(parsed),
                                paymentDateEpoch = editIssueDateEpoch
                            ),
                            updateAccountBalance = if (chosenCard != null) singleScanEffectiveApply else null,
                            onDone = {
                                viewModel.clearReceiptScan()
                                onSaved()
                            }
                        )
                    },
                    modifier = Modifier.weight(1.4f).height(48.dp).testTag("receipt_confirm_save_button")
                ) {
                    Text(if (effectiveIsDuplicate) (if (isEn) "Save Anyway" else "Yine de Kaydet") else strings.approveAndSave)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchReceiptRowEditorDialog(
    item: com.example.ui.viewmodel.BatchReceiptItem,
    accounts: List<BankAccount>,
    familyOptions: List<Pair<String, String>>,
    defaultAccountId: String?,
    defaultFamilyKey: String,
    onSave: (com.example.model.ParsedReceiptResult, String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val parsed = item.result

    var merchant by remember(item.id) { mutableStateOf(parsed.merchant) }
    var category by remember(item.id) { mutableStateOf(parsed.category.ifBlank { "Diğer" }) }
    var catExpanded by remember { mutableStateOf(false) }
    var amountStr by remember(item.id) { mutableStateOf(formatEditableDecimal(parsed.totalAmount)) }
    var currency by remember(item.id) { mutableStateOf(parsed.currency.ifBlank { "TRY" }) }
    var vatAmountStr by remember(item.id) { mutableStateOf(if (parsed.vatAmount > 0.0) formatEditableDecimal(parsed.vatAmount) else "") }
    var vatRateStr by remember(item.id) { mutableStateOf(formatEditableDecimal(parsed.vatRate).ifBlank { "0" }) }
    var isRegular by remember(item.id) { mutableStateOf(parsed.isRegular) }
    var utilityProvider by remember(item.id) { mutableStateOf(parsed.utilityProvider) }
    var editLineItems by remember(item.id) { mutableStateOf(parsed.lineItems) }
    var selectedAccountId by remember(item.id) { mutableStateOf(item.assignedAccountId ?: defaultAccountId) }
    var accExpanded by remember { mutableStateOf(false) }
    var selectedFamilyKey by remember(item.id) { mutableStateOf(item.assignedFamilyMember ?: defaultFamilyKey) }
    var famExpanded by remember { mutableStateOf(false) }

    val allCategories = remember {
        (FinanceCategories.regularExpenses + FinanceCategories.irregularExpenses).distinct()
    }
    val chosenAcc = accounts.firstOrNull { it.id == selectedAccountId }
    val chosenFamLabel = familyOptions.firstOrNull { it.first == selectedFamilyKey }?.second
        ?: selectedFamilyKey.ifBlank { if (isEn) "Personal" else "Kişisel" }
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEn) "Edit Scanned Item" else "Taranan Fişi Düzenle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text(if (isEn) "Merchant / Title" else "Firma / Başlık") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = sanitizeDecimalInput(it) },
                        label = { Text(if (isEn) "Amount" else "Tutar") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    CurrencyDropdownField(
                        selectedCurrency = currency,
                        options = listOf("TRY", "USD", "EUR", "GBP", "GRAM_ALTIN"),
                        isEn = isEn,
                        onSelectCurrency = { code -> currency = code },
                        compactDisplay = true,
                        modifier = Modifier.weight(0.95f),
                        testTag = "batch_receipt_edit_currency_dropdown"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = vatAmountStr,
                        onValueChange = { raw ->
                            val cleaned = sanitizeDecimalInput(raw)
                            vatAmountStr = cleaned
                            val v = parseLocalizedDouble(cleaned)
                            val total = parseLocalizedDouble(amountStr) ?: parsed.totalAmount
                            if (v != null && v >= 0.0 && total > v) {
                                val eff = if (v == 0.0) 0.0 else Math.round((v / (total - v)) * 10000.0) / 100.0
                                vatRateStr = formatEditableDecimal(eff).ifBlank { "0" }
                            }
                        },
                        label = { Text(if (isEn) "Total VAT" else "KDV Tutarı") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("batch_receipt_edit_vat_amount")
                    )
                    OutlinedTextField(
                        value = vatRateStr,
                        onValueChange = { raw ->
                            val cleaned = sanitizeDecimalInput(raw)
                            vatRateStr = cleaned
                            val r = parseLocalizedDouble(cleaned)?.coerceIn(0.0, 100.0)
                            val total = parseLocalizedDouble(amountStr) ?: parsed.totalAmount
                            if (r != null && total > 0.0) {
                                val amt = if (r == 0.0) 0.0 else Math.round((total * r / (100.0 + r)) * 100.0) / 100.0
                                vatAmountStr = if (amt > 0.0) formatEditableDecimal(amt) else "0"
                            }
                        },
                        label = { Text(if (isEn) "VAT (%)" else "KDV (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("batch_receipt_edit_vat_rate")
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = localizedCategoryName(category, lang),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isEn) "Category" else "Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        allCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(localizedCategoryName(cat, lang)) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                if (accounts.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = accExpanded,
                        onExpandedChange = { accExpanded = !accExpanded }
                    ) {
                        OutlinedTextField(
                            value = chosenAcc?.let { "${it.bankName} • ${it.accountName}${it.last4Digits?.let { d -> " *$d" } ?: ""}" }
                                ?: (if (isEn) "Auto-match / Cash" else "Otomatik / Nakit"),
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = chosenAcc?.let { acc ->
                                {
                                    BankLogoBadge(
                                        brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                        size = 24.dp
                                    )
                                }
                            },
                            label = { Text(if (isEn) "Card / Account" else "Kart / Hesap") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isEn) "Auto-match / Cash" else "Otomatik / Nakit") },
                                onClick = { selectedAccountId = null; accExpanded = false }
                            )
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        BankLogoBadge(
                                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                                            size = 24.dp
                                        )
                                    },
                                    text = { Text("${acc.bankName} • ${acc.accountName}${acc.last4Digits?.let { d -> " *$d" } ?: ""}") },
                                    onClick = { selectedAccountId = acc.id; accExpanded = false }
                                )
                            }
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = famExpanded,
                    onExpandedChange = { famExpanded = !famExpanded }
                ) {
                    OutlinedTextField(
                        value = chosenFamLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isEn) "Who For? / Family" else "Kim İçin? / Aile") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(famExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = famExpanded, onDismissRequest = { famExpanded = false }) {
                        familyOptions.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { selectedFamilyKey = key; famExpanded = false }
                            )
                        }
                    }
                }
                if (UtilityBrandCatalog.isUtilityCategory(category) || utilityProvider.isNotBlank()) {
                    OutlinedTextField(
                        value = utilityProvider,
                        onValueChange = { utilityProvider = it },
                        label = { Text(if (isEn) "Utility Provider" else "Fatura Kurumu / Firma") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Regular Monthly Expense" else "Düzenli Aylık Gider",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Switch(checked = isRegular, onCheckedChange = { isRegular = it })
                }
                com.example.ui.components.ReceiptLineItemsPreviewCard(
                    items = editLineItems,
                    currency = currency,
                    editable = true,
                    onUpdateItems = { editLineItems = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newAmt = parseLocalizedDouble(amountStr)?.takeIf { it > 0.0 } ?: parsed.totalAmount
                    val editedVatAmt = parseLocalizedDouble(vatAmountStr)?.takeIf { it >= 0.0 && it < newAmt }
                    val editedVatRate = parseLocalizedDouble(vatRateStr)?.coerceIn(0.0, 100.0)
                    val updatedVat = when {
                        editedVatAmt != null -> editedVatAmt
                        editedVatRate != null && editedVatRate > 0.0 -> newAmt * editedVatRate / (100.0 + editedVatRate)
                        editedVatRate == 0.0 -> 0.0
                        parsed.vatRate > 0.0 -> newAmt - (newAmt / (1.0 + parsed.vatRate / 100.0))
                        else -> parsed.vatAmount
                    }
                    val updatedVatRate = when {
                        editedVatAmt != null && editedVatAmt > 0.0 && newAmt > editedVatAmt ->
                            Math.round((editedVatAmt / (newAmt - editedVatAmt)) * 10000.0) / 100.0
                        editedVatRate != null -> editedVatRate
                        else -> parsed.vatRate
                    }
                    onSave(
                        parsed.copy(
                            merchant = merchant.trim().ifBlank { parsed.merchant },
                            category = category,
                            totalAmount = newAmt,
                            currency = currency,
                            vatRate = updatedVatRate,
                            vatAmount = updatedVat,
                            isRegular = isRegular,
                            utilityProvider = utilityProvider.trim(),
                            lineItems = editLineItems
                        ),
                        selectedAccountId,
                        selectedFamilyKey
                    )
                }
            ) {
                Text(if (isEn) "Save" else "Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "Vazgeç")
            }
        }
    )
}

private fun combineDateAndTimeEpoch(dateEpoch: Long, hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = dateEpoch
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private enum class PayDebtCategory(val tr: String, val en: String) {
    CREDIT_CARD("Kredi Kartı", "Credit Card"),
    KMH("Esnek Hesap (KMH)", "Overdraft (KMH)"),
    LOAN("Düzenli Borç / Kredi", "Loan / Regular Debt"),
    IRREGULAR("Düzensiz Borç", "Personal Debt")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayDebtQuickContent(
    viewModel: FinanceViewModel,
    accounts: List<BankAccount>,
    debts: List<DebtRecord>,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    val activeAccounts = remember(accounts) { accounts.filter { !it.deleted && !it.archived && !it.disabled } }
    val activeDebts = remember(debts) { debts.filter { !it.deleted && !it.archived && it.direction != "LENT" && it.remainingAmount > 0.009 } }

    val creditCards = remember(activeAccounts) { activeAccounts.filter { it.accountType == "KREDI_KARTI" && it.currentDebt > 0.009 } }
    val kmhAccounts = remember(activeAccounts) { activeAccounts.filter { it.accountType == "VADESIZ" && it.flexDebt > 0.009 } }
    val loanDebts = remember(activeDebts) { activeDebts.filter { it.direction == "LOAN" || it.isInstallmentLoan() } }
    val irregularDebts = remember(activeDebts) { activeDebts.filter { it.direction != "LOAN" && !it.isInstallmentLoan() } }

    var selectedCategory by remember {
        mutableStateOf(
            when {
                creditCards.isNotEmpty() -> PayDebtCategory.CREDIT_CARD
                kmhAccounts.isNotEmpty() -> PayDebtCategory.KMH
                loanDebts.isNotEmpty() -> PayDebtCategory.LOAN
                else -> PayDebtCategory.IRREGULAR
            }
        )
    }

    var selectedTargetAccountId by remember(selectedCategory) { mutableStateOf<String?>(null) }
    var selectedTargetDebtId by remember(selectedCategory) { mutableStateOf<String?>(null) }
    var payFull by remember(selectedCategory, selectedTargetAccountId, selectedTargetDebtId) { mutableStateOf(true) }
    var customAmountStr by remember(selectedCategory, selectedTargetAccountId, selectedTargetDebtId) { mutableStateOf("") }
    var sourceAccountId by remember { mutableStateOf<String?>(activeAccounts.firstOrNull { it.accountType == "VADESIZ" }?.id) }

    val selectedAccountTarget = when (selectedCategory) {
        PayDebtCategory.CREDIT_CARD -> creditCards.firstOrNull { it.id == selectedTargetAccountId } ?: creditCards.firstOrNull()
        PayDebtCategory.KMH -> kmhAccounts.firstOrNull { it.id == selectedTargetAccountId } ?: kmhAccounts.firstOrNull()
        else -> null
    }
    val selectedDebtTarget = when (selectedCategory) {
        PayDebtCategory.LOAN -> loanDebts.firstOrNull { it.id == selectedTargetDebtId } ?: loanDebts.firstOrNull()
        PayDebtCategory.IRREGULAR -> irregularDebts.firstOrNull { it.id == selectedTargetDebtId } ?: irregularDebts.firstOrNull()
        else -> null
    }

    val currentDebtAmount = when {
        selectedAccountTarget != null -> selectedAccountTarget.payableDebt()
        selectedDebtTarget != null -> selectedDebtTarget.remainingAmount
        else -> 0.0
    }
    val currentCurrency = selectedAccountTarget?.currency ?: selectedDebtTarget?.currency ?: "TRY"
    val sourceCandidates = remember(activeAccounts, selectedAccountTarget) {
        activeAccounts.filter { it.accountType == "VADESIZ" && it.id != selectedAccountTarget?.id }
    }
    val effectiveSourceId = sourceAccountId?.takeIf { sid -> sourceCandidates.any { it.id == sid } }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEn) "1. Choose debt type" else "1. Ödenecek borç türünü seçin",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PayDebtCategory.entries.forEach { cat ->
                val count = when (cat) {
                    PayDebtCategory.CREDIT_CARD -> creditCards.size
                    PayDebtCategory.KMH -> kmhAccounts.size
                    PayDebtCategory.LOAN -> loanDebts.size
                    PayDebtCategory.IRREGULAR -> irregularDebts.size
                }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text("${if (isEn) cat.en else cat.tr} ($count)") },
                    modifier = Modifier.testTag("pay_debt_cat_${cat.name.lowercase()}")
                )
            }
        }

        HorizontalDivider()

        Text(
            text = if (isEn) "2. Select item" else "2. Borç / kart seçin",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )

        val isEmpty = when (selectedCategory) {
            PayDebtCategory.CREDIT_CARD -> creditCards.isEmpty()
            PayDebtCategory.KMH -> kmhAccounts.isEmpty()
            PayDebtCategory.LOAN -> loanDebts.isEmpty()
            PayDebtCategory.IRREGULAR -> irregularDebts.isEmpty()
        }

        if (isEmpty) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEn) "No unpaid balance found in this category."
                    else "Bu kategoride ödenmemiş borç bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            when (selectedCategory) {
                PayDebtCategory.CREDIT_CARD, PayDebtCategory.KMH -> {
                    val list = if (selectedCategory == PayDebtCategory.CREDIT_CARD) creditCards else kmhAccounts
                    list.forEach { acc ->
                        val selected = selectedAccountTarget?.id == acc.id
                        val debtVal = acc.payableDebt()
                        Surface(
                            onClick = { selectedTargetAccountId = acc.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) IncomeGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) IncomeGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(acc.bankName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(acc.accountName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    FinanceFormatters.formatMoney(debtVal, acc.currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }
                PayDebtCategory.LOAN, PayDebtCategory.IRREGULAR -> {
                    val list = if (selectedCategory == PayDebtCategory.LOAN) loanDebts else irregularDebts
                    list.forEach { debt ->
                        val selected = selectedDebtTarget?.id == debt.id
                        Surface(
                            onClick = { selectedTargetDebtId = debt.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) IncomeGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) IncomeGreen else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(debt.personOrBank.ifBlank { debt.title }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (debt.title.isNotBlank() && debt.title != debt.personOrBank) {
                                        Text(debt.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    FinanceFormatters.formatMoney(debt.remainingAmount, debt.currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }
            }

            // Step 3: Amount choice (Full vs Custom)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ExpenseRed.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Current Debt" else "Güncel Borç", style = MaterialTheme.typography.labelMedium)
                    Text(
                        FinanceFormatters.formatMoney(currentDebtAmount, currentCurrency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = payFull,
                    onClick = { payFull = true },
                    label = { Text(if (isEn) "Full Debt" else "Tüm Borcu Öde") },
                    modifier = Modifier.weight(1f).testTag("pay_debt_full_chip")
                )
                FilterChip(
                    selected = !payFull,
                    onClick = { payFull = false },
                    label = { Text(if (isEn) "Custom Amount" else "Özel Tutar") },
                    modifier = Modifier.weight(1f).testTag("pay_debt_custom_chip")
                )
            }

            if (!payFull) {
                OutlinedTextField(
                    value = customAmountStr,
                    onValueChange = { customAmountStr = sanitizeDecimalInput(it) },
                    label = { Text(if (isEn) "Payment Amount ($currentCurrency)" else "Ödeme Tutarı ($currentCurrency)") },
                    visualTransformation = numberTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pay_debt_amount_input")
                )
                val customVal = parseLocalizedDouble(customAmountStr) ?: 0.0
                if (selectedAccountTarget != null && customVal > currentDebtAmount + 0.009) {
                    val overCredit = customVal - currentDebtAmount
                    Text(
                        text = if (isEn) {
                            "Overpayment: balance becomes ${FinanceFormatters.formatSignedMoney(overCredit, currentCurrency)}"
                        } else {
                            "Fazla ödeme: kalan bakiye ${FinanceFormatters.formatSignedMoney(overCredit, currentCurrency)} olarak görünecek"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = IncomeGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Step 4: Source Account
            Text(
                text = if (isEn) "3. Pay from account" else "3. Ödeme yapılacak hesap",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sourceCandidates.forEach { src ->
                    val netBal = src.netCheckingBalance()
                    val selected = effectiveSourceId == src.id
                    Surface(
                        onClick = { sourceAccountId = src.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(src.bankName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(src.accountName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                FinanceFormatters.formatSignedMoney(netBal, src.currency),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (netBal < -0.009) ExpenseRed else IncomeGreen
                            )
                        }
                    }
                }
                val externalSelected = effectiveSourceId == null
                Surface(
                    onClick = { sourceAccountId = null },
                    shape = RoundedCornerShape(12.dp),
                    color = if (externalSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (externalSelected) 1.5.dp else 1.dp,
                        if (externalSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (isEn) "External / Cash Payment" else "Dış Kaynak / Nakit Ödeme",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        ModalActionFooter(
            cancelText = if (isEn) "Back" else "Geri",
            saveText = if (isEn) "Confirm Payment" else "Ödemeyi Onayla",
            accentColor = IncomeGreen,
            onCancel = onCancel,
            onSave = {
                val amount = if (payFull) currentDebtAmount else (parseLocalizedDouble(customAmountStr) ?: 0.0)
                if (amount <= 0.0) {
                    viewModel.showMessage(if (isEn) "Please enter a valid payment amount." else "Lütfen geçerli bir ödeme tutarı girin.")
                    return@ModalActionFooter
                }
                when {
                    selectedAccountTarget != null -> {
                        viewModel.payCardOrAccountDebt(
                            targetAccountId = selectedAccountTarget.id,
                            sourceAccountId = effectiveSourceId,
                            amountInTargetCurrency = amount,
                            payFull = payFull
                        )
                        onSaved()
                    }
                    selectedDebtTarget != null -> {
                        viewModel.payDebtWithAccount(
                            debt = selectedDebtTarget,
                            sourceAccountId = effectiveSourceId,
                            paymentAmountInDebtCurrency = amount
                        )
                        onSaved()
                    }
                    else -> {
                        viewModel.showMessage(if (isEn) "Select a debt to pay." else "Ödenecek bir borç seçin.")
                    }
                }
            }
        )
    }
}

private fun formatVatPercentLabel(rate: Double): String {
    val safe = rate.coerceIn(0.0, 100.0)
    val tr = java.util.Locale.forLanguageTag("tr-TR")
    return when {
        kotlin.math.abs(safe - Math.rint(safe)) < 0.02 -> Math.rint(safe).toInt().toString()
        kotlin.math.abs(safe * 10.0 - Math.rint(safe * 10.0)) < 0.05 -> String.format(tr, "%.1f", safe)
        else -> String.format(tr, "%.2f", safe)
    }
}
