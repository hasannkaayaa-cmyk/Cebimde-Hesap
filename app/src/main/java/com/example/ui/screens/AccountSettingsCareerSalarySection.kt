package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.FinanceFormatters
import com.example.model.PayrollCalculator
import com.example.model.SalaryHistoryEntry
import com.example.model.UserProfile
import com.example.ui.components.BankBrandCatalog
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.ModernPillSwitch
import com.example.ui.components.formatEditableDecimal
import com.example.ui.components.parseLocalizedDouble
import com.example.ui.components.rememberTurkishNumberVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.SalaryImportUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CareerAndSalarySection(
    viewModel: FinanceViewModel,
    userProfile: UserProfile?,
    accounts: List<BankAccount>,
    salaryHistory: List<SalaryHistoryEntry>,
    userName: String,
    userEmail: String
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var workplace by remember(userProfile) { mutableStateOf(userProfile?.workplace.orEmpty()) }
    var jobTitle by remember(userProfile) { mutableStateOf(userProfile?.jobTitle.orEmpty()) }
    var hireDateEpoch by remember(userProfile) {
        mutableStateOf(userProfile?.hireDateEpoch)
    }
    var salaryInput by remember(userProfile) {
        mutableStateOf(userProfile?.currentSalary?.let { formatEditableDecimal(it) }.orEmpty())
    }
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    var payDayInput by remember(userProfile) {
        mutableStateOf((userProfile?.salaryPayDay ?: 5).toString())
    }
    var payHourInput by remember(userProfile) {
        mutableStateOf((userProfile?.salaryPayHour ?: 21).toString().padStart(2, '0'))
    }
    var payMinuteInput by remember(userProfile) {
        mutableStateOf((userProfile?.salaryPayMinute ?: 0).toString().padStart(2, '0'))
    }
    var paidNextMonth by remember(userProfile) {
        mutableStateOf(userProfile?.salaryPaidNextMonth ?: true)
    }
    var raiseMonthInput by remember(userProfile) {
        mutableStateOf((userProfile?.raiseMonth ?: 1).toString())
    }
    var raiseDayInput by remember(userProfile) {
        mutableStateOf((userProfile?.raiseDay ?: 1).toString())
    }
    var salaryAccountId by remember(userProfile) { mutableStateOf(userProfile?.salaryAccountId.orEmpty()) }
    var autoTransferTargetId by remember(userProfile) { mutableStateOf(userProfile?.autoTransferTargetId.orEmpty()) }
    var autoTransferAmount by remember(userProfile) {
        mutableStateOf(userProfile?.autoTransferAmount?.let { formatEditableDecimal(it) }.orEmpty())
    }
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    var isEditingCareer by remember(userProfile?.careerLocked) {
        mutableStateOf(!(userProfile?.careerLocked ?: false))
    }
    var showHireDatePicker by remember { mutableStateOf(false) }

    var showSalaryEntryDialog by remember { mutableStateOf(false) }
    var editingSalaryEntry by remember { mutableStateOf<SalaryHistoryEntry?>(null) }
    var showSalaryTableDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val salaryImportState by viewModel.salaryImportState.collectAsStateWithLifecycle()
    val salaryExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.scanSalaryHistoryUri(context, uri, isImage = false)
    }
    val salaryPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.scanSalaryHistoryUri(context, uri, isImage = false)
    }
    val salaryPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.scanSalaryHistoryUri(context, uri, isImage = true)
    }

    val activeAccounts = accounts.filter { !it.deleted && !it.archived }
    val payDayInt = (userProfile?.salaryPayDay ?: payDayInput.toIntOrNull() ?: 5).coerceIn(1, 31)
    val payHourInt = (userProfile?.salaryPayHour ?: payHourInput.toIntOrNull() ?: 21).coerceIn(0, 23)
    val payMinuteInt = (userProfile?.salaryPayMinute ?: payMinuteInput.toIntOrNull() ?: 0).coerceIn(0, 59)
    val paidNextMonthValue = userProfile?.salaryPaidNextMonth ?: paidNextMonth
    val payTimeText = "%02d:%02d".format(payHourInt, payMinuteInt)

    // 0) Global Salary Visibility Toggle (always visible here; controls rest of app)
    val salaryVisibleGlobally = prefs.showSalaryGlobally
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (salaryVisibleGlobally) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.setShowSalaryGlobally(!salaryVisibleGlobally) }
            .testTag("salary_global_visibility_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (salaryVisibleGlobally) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = if (salaryVisibleGlobally) {
                    if (isEn) "Salary visible" else "Maaş görünür"
                } else {
                    if (isEn) "Salary hidden" else "Maaş gizli"
                },
                tint = if (salaryVisibleGlobally) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEn) "Show Salary Across App" else "Maaşı Uygulamada Göster",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (salaryVisibleGlobally) {
                        if (isEn) "On — visible in all sections" else "Açık — tüm alanlarda görünür"
                    } else {
                        if (isEn) "Off — visible only under this section" else "Kapalı — yalnızca bu başlık altında görünür"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (salaryVisibleGlobally) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                    checked = salaryVisibleGlobally,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onCheckedChange = { viewModel.setShowSalaryGlobally(it) },
                    modifier = Modifier.testTag("salary_global_visibility_switch")
                )
            }
        }
    }

    // 1) Career Details Block (Freezes on Save, Bottom "Edit" Button Unlocks)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (!isEditingCareer) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (!isEditingCareer) {
                IncomeGreen.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Career & Payroll Details" else "Kariyer & Ödeme Bilgileri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!isEditingCareer) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = IncomeGreen.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = IncomeGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEn) "Saved" else "Kaydedildi",
                                style = MaterialTheme.typography.labelSmall,
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!isEditingCareer) {
                // Frozen read-only summary view
                val salaryAccName = activeAccounts.firstOrNull { it.id == salaryAccountId }
                    ?.let { "${it.bankName} - ${it.accountName}" } ?: (if (isEn) "Not Set" else "Belirlenmedi")
                val autoAccName = activeAccounts.firstOrNull { it.id == autoTransferTargetId }
                    ?.let { "${it.bankName} - ${it.accountName}" } ?: (if (isEn) "None" else "Yok")

                CareerInfoSummaryRow(if (isEn) "Company / Workplace" else "İş Yeri / Şirket", workplace.ifBlank { "-" })
                CareerInfoSummaryRow(if (isEn) "Role / Title" else "Görev / Ünvan", jobTitle.ifBlank { "-" })
                CareerInfoSummaryRow(
                    if (isEn) "Start Date" else "İşe Başlangıç",
                    hireDateEpoch?.let { FinanceFormatters.formatDate(it) } ?: (if (isEn) "Not specified" else "Belirtilmedi")
                )
                CareerInfoSummaryRow(
                    if (isEn) "Current Salary" else "Güncel Maaş",
                    parseLocalizedDouble(salaryInput)
                        ?.let { FinanceFormatters.formatMoney(it) } ?: "-"
                )
                CareerInfoSummaryRow(
                    if (isEn) "Salary Payday" else "Maaş Yatış Günü",
                    if (isEn) {
                        "Day $payDayInt of ${if (paidNextMonthValue) "next month" else "same month"} • $payTimeText"
                    } else {
                        "${if (paidNextMonthValue) "Sonraki ayın" else "Aynı ayın"} $payDayInt. günü • $payTimeText"
                    }
                )
                CareerInfoSummaryRow(if (isEn) "Salary Account" else "Maaş Hesabı", salaryAccName)
                CareerInfoSummaryRow(
                    if (isEn) "Auto Transfer" else "Otomatik Aktarım",
                    if (autoTransferTargetId.isNotBlank()) {
                        "$autoAccName • ${
                            parseLocalizedDouble(autoTransferAmount)
                                ?.let { FinanceFormatters.formatMoney(it) } ?: "0 ₺"
                        }"
                    } else {
                        if (isEn) "Off" else "Kapalı"
                    }
                )
                CareerInfoSummaryRow(
                    if (isEn) "Raise Schedule" else "Zam Dönemi",
                    "${raiseDayInput.ifBlank { "1" }}.${raiseMonthInput.ifBlank { "1" }} (${if (isEn) "DD/MM" else "Gün/Ay"})"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { isEditingCareer = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_career_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.editButton)
                    }
                    OutlinedButton(
                        onClick = { viewModel.triggerSalaryCheckReminder() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isEn) "Salary Paid?" else "Maaş Yattı mı?", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                OutlinedTextField(
                    value = workplace,
                    onValueChange = { workplace = it },
                    label = { Text(if (isEn) "Company / Workplace" else "İş Yeri / Şirket") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jobTitle,
                    onValueChange = { jobTitle = it },
                    label = { Text(if (isEn) "Role / Title" else "Görev / Ünvan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showHireDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = hireDateEpoch?.let {
                            if (isEn) "Start Date: ${FinanceFormatters.formatDate(it)}" else "İşe Başlangıç Tarihi: ${FinanceFormatters.formatDate(it)}"
                        } ?: (if (isEn) "Select Start Date (Optional)" else "İşe Başlangıç Tarihi Seç (İsteğe Bağlı)")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = salaryInput,
                        onValueChange = { salaryInput = sanitizeDecimalInput(it) },
                        label = { Text(if (isEn) "Current Salary (TRY)" else "Güncel Maaş (TL)") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = payDayInput,
                        onValueChange = { payDayInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isEn) "Payday (1-31)" else "Maaş Günü") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = payHourInput,
                        onValueChange = { payHourInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isEn) "Pay Hour (0-23)" else "Yatış Saati (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = payMinuteInput,
                        onValueChange = { payMinuteInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isEn) "Minute (0-59)" else "Dakika (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = paidNextMonth,
                        onClick = { paidNextMonth = true },
                        label = {
                            Text(
                                if (isEn) "Paid next month" else "Bir sonraki ay yatar",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                    FilterChip(
                        selected = !paidNextMonth,
                        onClick = { paidNextMonth = false },
                        label = {
                            Text(
                                if (isEn) "Paid same month" else "Aynı ay yatar",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }

                val previewDay = payDayInput.toIntOrNull()?.coerceIn(1, 31) ?: 5
                val previewHour = payHourInput.toIntOrNull()?.coerceIn(0, 23) ?: 21
                val previewMin = payMinuteInput.toIntOrNull()?.coerceIn(0, 59) ?: 0
                Text(
                    text = if (isEn) {
                        "Example: September salary is paid on day $previewDay of ${if (paidNextMonth) "October" else "September"} at ${"%02d:%02d".format(previewHour, previewMin)}."
                    } else {
                        "Örnek: Eylül ayı maaşı ${if (paidNextMonth) "Ekim" else "Eylül"} ayının $previewDay. günü saat ${"%02d:%02d".format(previewHour, previewMin)} itibarıyla yatar."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                CareerAccountDropdown(
                    label = if (isEn) "Salary Deposit Account" else "Maaşın Yattığı Hesap",
                    accounts = activeAccounts,
                    selectedAccountId = salaryAccountId,
                    onSelect = { salaryAccountId = it }
                )

                CareerAccountDropdown(
                    label = if (isEn) "Auto-Transfer Target Account" else "Otomatik Aktarım Hedef Hesap",
                    accounts = activeAccounts,
                    selectedAccountId = autoTransferTargetId,
                    onSelect = { autoTransferTargetId = it }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = autoTransferAmount,
                        onValueChange = { autoTransferAmount = sanitizeDecimalInput(it) },
                        label = { Text(if (isEn) "Transfer Amount (TRY)" else "Aktarım Tutarı (TL)") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = raiseMonthInput,
                        onValueChange = { raiseMonthInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isEn) "Raise Month" else "Zam Ayı") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = raiseDayInput,
                        onValueChange = { raiseDayInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(if (isEn) "Raise Day" else "Zam Günü") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val base = userProfile ?: UserProfile(
                                userId = viewModel.currentUserId,
                                displayName = userName,
                                email = userEmail
                            )
                            viewModel.saveProfile(
                                base.copy(
                                    workplace = workplace.trim().ifBlank { null },
                                    jobTitle = jobTitle.trim().ifBlank { null },
                                    hireDateEpoch = hireDateEpoch,
                                    currentSalary = parseLocalizedDouble(salaryInput),
                                    salaryCurrency = "TRY",
                                    salaryPayDay = payDayInput.toIntOrNull()?.coerceIn(1, 31) ?: 5,
                                    salaryPayHour = payHourInput.toIntOrNull()?.coerceIn(0, 23) ?: 21,
                                    salaryPayMinute = payMinuteInput.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                                    salaryPaidNextMonth = paidNextMonth,
                                    salaryAccountId = salaryAccountId.ifBlank { null },
                                    autoTransferTargetId = autoTransferTargetId.ifBlank { null },
                                    autoTransferAmount = parseLocalizedDouble(autoTransferAmount),
                                    raiseMonth = raiseMonthInput.toIntOrNull()?.coerceIn(1, 12),
                                    raiseDay = raiseDayInput.toIntOrNull()?.coerceIn(1, 31),
                                    careerLocked = true
                                )
                            )
                            isEditingCareer = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Save & Lock" else "Kaydet ve Kilitle")
                    }
                    OutlinedButton(
                        onClick = { viewModel.triggerSalaryCheckReminder() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isEn) "Salary Paid?" else "Maaş Yattı mı?", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // 2) Separate Salary & Raise History Section + Table + Cumulative Totals
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (isEn) "Salary & Raise Table" else "Maaş & Zam Tablosu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) "Starting salary and raises are calculated chronologically" else "İlk maaş ve tüm zamlar tarih sırasıyla hesaplanır",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = {
                        editingSalaryEntry = null
                        showSalaryEntryDialog = true
                    },
                    modifier = Modifier.testTag("add_salary_entry_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isEn) "Add Salary / Raise" else "Maaş / Zam Ekle")
                }
            }

            val isImportBusy = salaryImportState is SalaryImportUiState.Scanning || salaryImportState is SalaryImportUiState.Saving
            // Import from Excel / PDF / Photo (zero-permission system pickers)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    enabled = !isImportBusy,
                    onClick = {
                        salaryExcelLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "application/vnd.ms-excel.sheet.macroenabled.12",
                                "text/csv",
                                "text/comma-separated-values",
                                "application/csv",
                                "application/x-csv",
                                "text/plain",
                                "application/octet-stream"
                            )
                        )
                    },
                    modifier = Modifier.height(48.dp).testTag("import_salary_excel_button")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isEn) "Excel / CSV" else "Excel / CSV", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    enabled = !isImportBusy,
                    onClick = { salaryPdfLauncher.launch(arrayOf("application/pdf", "application/x-pdf")) },
                    modifier = Modifier.height(48.dp).testTag("import_salary_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    enabled = !isImportBusy,
                    onClick = {
                        salaryPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.height(48.dp).testTag("import_salary_photo_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (isEn) "Photo" else "Fotoğraf", style = MaterialTheme.typography.labelMedium)
                }
                if (salaryHistory.isNotEmpty()) {
                    OutlinedButton(
                        enabled = !isImportBusy,
                        onClick = {
                            viewModel.exportSalaryHistory(context, com.example.model.ExportFormat.PDF)
                        },
                        modifier = Modifier.height(48.dp).testTag("export_salary_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isEn) "Export PDF" else "PDF İndir", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        enabled = !isImportBusy,
                        onClick = {
                            viewModel.exportSalaryHistory(context, com.example.model.ExportFormat.EXCEL)
                        },
                        modifier = Modifier.height(48.dp).testTag("export_salary_excel_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isEn) "Export Excel" else "Excel İndir", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            when (val imp = salaryImportState) {
                is SalaryImportUiState.Scanning -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (isEn) "Analyzing salary table: ${imp.label}..." else "Maaş tablosu okunuyor: ${imp.label}...",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearSalaryImportScan() }) {
                                Text(strings.cancel)
                            }
                        }
                    }
                }
                is SalaryImportUiState.Saving -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = if (isEn) "Saving ${imp.count} salary rows and calculating historical USD rates..." else "${imp.count} maaş dönemi kaydediliyor ve geçmiş dolar kurları hesaplanıyor...",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                is SalaryImportUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ExpenseRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = imp.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ExpenseRed,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearSalaryImportScan() }) {
                                Text(strings.ok)
                            }
                        }
                    }
                }
                else -> Unit
            }

            if (salaryHistory.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) {
                            "Add your starting salary and each subsequent raise. The app calculates paychecks per tier, historical USD rate on payday, TRY/USD raise percentages, and cumulative earnings to date."
                        } else {
                            "Başlangıç maaşınızı ve sonraki zam tarihlerinizi ekleyin. Sistem her dönemden kaç maaş aldığınızı, o günkü dolar karşılığını, TL/USD zam yüzdesini ve bugüne kadar toplam kazancınızı otomatik hesaplar."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val now = remember(salaryHistory.size, payDayInt, payHourInt, payMinuteInt, paidNextMonthValue) {
                    System.currentTimeMillis()
                }
                val sorted = remember(salaryHistory) { salaryHistory.sortedBy { it.effectiveDateEpoch } }
                val salaryOnlySorted = remember(sorted) { sorted.filter { !it.isBonus() } }

                val baseTimeline = remember(sorted, payDayInt, payHourInt, payMinuteInt, paidNextMonthValue, prefs.timeZoneId, now) {
                    PayrollCalculator.buildMonthlySalaryTimeline(
                        entries = sorted,
                        payDay = payDayInt,
                        payHour = payHourInt,
                        payMinute = payMinuteInt,
                        paidNextMonth = paidNextMonthValue,
                        nowMillis = now,
                        timeZoneId = prefs.timeZoneId,
                        newestFirst = true
                    )
                }

                var historicalUsdRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
                var isLoadingHistoricalRates by remember { mutableStateOf(false) }

                val uniquePaydays = remember(baseTimeline, prefs.timeZoneId, now) {
                    baseTimeline.associate { item ->
                        val lookupEpoch = minOf(item.payDateEpoch, now)
                        PayrollCalculator.paydayRateKey(lookupEpoch, prefs.timeZoneId) to lookupEpoch
                    }
                }

                LaunchedEffect(uniquePaydays) {
                    val missing = uniquePaydays.entries.filter { it.key !in historicalUsdRates }
                    if (missing.isEmpty()) return@LaunchedEffect
                    isLoadingHistoricalRates = true
                    try {
                        missing.chunked(4).forEach { batch ->
                            val fetched = coroutineScope {
                                batch.map { (key, epoch) ->
                                    async {
                                        val rate = viewModel.lookupHistoricalRateOrNull("USD", epoch)
                                        if (rate != null && rate.isFinite() && rate > 0.01) key to rate else null
                                    }
                                }.awaitAll().filterNotNull()
                            }
                            if (fetched.isNotEmpty()) {
                                historicalUsdRates = historicalUsdRates + fetched.toMap()
                            }
                        }
                    } finally {
                        isLoadingHistoricalRates = false
                    }
                }

                val monthlyTimeline = remember(sorted, payDayInt, payHourInt, payMinuteInt, paidNextMonthValue, prefs.timeZoneId, now, historicalUsdRates) {
                    PayrollCalculator.buildMonthlySalaryTimeline(
                        entries = sorted,
                        payDay = payDayInt,
                        payHour = payHourInt,
                        payMinute = payMinuteInt,
                        paidNextMonth = paidNextMonthValue,
                        nowMillis = now,
                        timeZoneId = prefs.timeZoneId,
                        newestFirst = true,
                        historicalUsdRates = historicalUsdRates
                    )
                }

                val computedRows = remember(sorted, salaryOnlySorted, monthlyTimeline) {
                    val timelineByEntryId = monthlyTimeline.groupBy { it.sourceEntry.id }
                    sorted.map { entry ->
                        val tierOccurrences = timelineByEntryId[entry.id].orEmpty()
                        val salIdx = salaryOnlySorted.indexOfFirst { it.id == entry.id }
                        if (entry.isBonus()) {
                            val fallbackUsd = if (entry.usdRate > 0.01) entry.amountTry / entry.usdRate else entry.amountUsd
                            ComputedSalaryRow(
                                entry = entry,
                                paycheckCount = 1,
                                totalTryInTier = entry.amountTry,
                                totalUsdInTier = tierOccurrences.sumOf { it.amountUsd }.takeIf { tierOccurrences.isNotEmpty() } ?: fallbackUsd,
                                isFirstEntry = false,
                                firstPaydayEpoch = entry.effectiveDateEpoch
                            )
                        } else {
                            ComputedSalaryRow(
                                entry = entry,
                                paycheckCount = tierOccurrences.size,
                                totalTryInTier = tierOccurrences.sumOf { it.amountTry },
                                totalUsdInTier = tierOccurrences.sumOf { it.amountUsd },
                                isFirstEntry = salIdx == 0,
                                firstPaydayEpoch = tierOccurrences.minByOrNull { it.payDateEpoch }?.payDateEpoch
                            )
                        }
                    }
                }

                // Cumulative summary + quick preview + button to open full scrollable modal table
                val totalTryEarned = computedRows.sumOf { it.totalTryInTier }
                val totalUsdEarned = computedRows.sumOf { it.totalUsdInTier }
                val totalPaycheckCount = computedRows.filter { !it.entry.isBonus() }.sumOf { it.paycheckCount }
                val totalBonusCount = computedRows.count { it.entry.isBonus() }
                val firstDateStr = FinanceFormatters.formatDate(sorted.first().effectiveDateEpoch)
                val latestPreviewRows = remember(monthlyTimeline) { monthlyTimeline.take(3) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IncomeGreen.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = when {
                                    totalBonusCount > 0 && isEn ->
                                        "Total Earnings Since $firstDateStr ($totalPaycheckCount Paychecks + $totalBonusCount Bonus)"
                                    totalBonusCount > 0 ->
                                        "İlk Tarihten ($firstDateStr) Bugüne Toplam Kazanç ($totalPaycheckCount Maaş + $totalBonusCount İkramiye)"
                                    isEn ->
                                        "Total Earnings Since $firstDateStr ($totalPaycheckCount Paychecks)"
                                    else ->
                                        "İlk Tarihten ($firstDateStr) Bugüne Toplam Kazanç ($totalPaycheckCount Maaş)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = FinanceFormatters.formatMoney(totalTryEarned),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IncomeGreen
                                )
                                Text(
                                    text = "≈ ${"%,.0f".format(totalUsdEarned)} USD",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = if (isLoadingHistoricalRates) {
                                    if (isEn) "Updating historical USD rates for each payday..."
                                    else "Her maaşın yatış tarihindeki dolar kuru güncelleniyor..."
                                } else {
                                    if (isEn) "Calculated using the USD exchange rate on each paycheck's actual payday."
                                    else "Ara maaşlar dahil her ödeme kendi yatış tarihindeki dolar kuru üzerinden hesaplanmıştır."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (latestPreviewRows.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isEn) "Recent Months" else "Son Ödemeler",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                latestPreviewRows.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (item.isBonus) item.sourceEntry.periodLabel
                                            else formatSalaryMonthLabel(item.workYear, item.workMonth, isEn),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = FinanceFormatters.formatMoney(item.amountTry),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.isBonus) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${"%,.0f".format(item.amountUsd)} $",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { showSalaryTableDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_salary_table_dialog")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) {
                                    "Open Salary Table (${monthlyTimeline.size} Months)"
                                } else {
                                    "Geçmiş Maaş Tablosunu Aç (${monthlyTimeline.size} Ay)"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (showSalaryTableDialog) {
                    SalaryHistoryTableDialog(
                        isEn = isEn,
                        strings = strings,
                        monthlyTimeline = monthlyTimeline,
                        computedTierRows = computedRows,
                        pinnedSalaryIds = prefs.pinnedSalaryIds,
                        lockedSalaryIds = prefs.lockedSalaryIds,
                        totalTryEarned = totalTryEarned,
                        totalUsdEarned = totalUsdEarned,
                        totalPaycheckCount = totalPaycheckCount,
                        totalBonusCount = totalBonusCount,
                        firstDateStr = firstDateStr,
                        isLoadingHistoricalRates = isLoadingHistoricalRates,
                        onTogglePin = { viewModel.togglePinSalary(it) },
                        onToggleLock = { viewModel.toggleLockSalary(it) },
                        onEditEntry = { entry ->
                            editingSalaryEntry = entry
                            showSalaryEntryDialog = true
                        },
                        onDeleteEntry = { viewModel.deleteSalaryEntry(it) },
                        onDismiss = { showSalaryTableDialog = false }
                    )
                }
            }
        }
    }

    if (showHireDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = hireDateEpoch ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showHireDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    hireDateEpoch = state.selectedDateMillis ?: System.currentTimeMillis()
                    showHireDatePicker = false
                }) { Text(strings.select) }
            },
            dismissButton = {
                TextButton(onClick = { showHireDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showSalaryEntryDialog) {
        SalaryEntryEditorDialog(
            initialEntry = editingSalaryEntry,
            defaultSalary = parseLocalizedDouble(salaryInput) ?: userProfile?.currentSalary ?: 0.0,
            fallbackUsdRate = viewModel.tryRateFor("USD").coerceAtLeast(1.0),
            firstPaydayFor = { epoch -> viewModel.firstPaydayEpochForSalaryTier(epoch) },
            lookupUsdRate = { payoutEpoch ->
                viewModel.lookupHistoricalRate("USD", minOf(payoutEpoch, System.currentTimeMillis()))
            },
            onSave = { label, amt, effectiveEpoch, entryType ->
                val isBonusEntry = entryType.equals(com.example.model.SalaryEntryType.BONUS.name, ignoreCase = true)
                viewModel.recordSalaryEntry(
                    periodLabel = label,
                    newSalaryTry = amt,
                    effectiveDateEpoch = effectiveEpoch,
                    entryId = editingSalaryEntry?.id.orEmpty(),
                    entryType = entryType
                )
                if (!isBonusEntry) {
                    val salaryOnly = salaryHistory.filter { !it.isBonus() }
                    if (editingSalaryEntry == null || salaryOnly.maxByOrNull { it.effectiveDateEpoch }?.id == editingSalaryEntry?.id) {
                        salaryInput = formatEditableDecimal(amt)
                    }
                }
                showSalaryEntryDialog = false
                editingSalaryEntry = null
            },
            onDelete = editingSalaryEntry?.let { target ->
                {
                    viewModel.deleteSalaryEntry(target.id)
                    showSalaryEntryDialog = false
                    editingSalaryEntry = null
                }
            },
            onDismiss = {
                showSalaryEntryDialog = false
                editingSalaryEntry = null
            }
        )
    }

    (salaryImportState as? SalaryImportUiState.Success)?.let { successState ->
        var selectedIndices by remember(successState.entries) {
            mutableStateOf(successState.entries.indices.toSet())
        }
        AlertDialog(
            onDismissRequest = { viewModel.clearSalaryImportScan() },
            title = {
                Text(
                    text = if (isEn) "Confirm Salary History (${successState.entries.size})" else "Maaş Tablosunu Onayla (${successState.entries.size} Satır)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isEn) {
                            "Source: ${successState.sourceName}. Selected rows will be saved and synced to Regular Income (amount stays hidden outside this section)."
                        } else {
                            "Kaynak: ${successState.sourceName}. Seçili satırlar maaş tablosuna eklenir ve düzenli gelirlere (tutarı gizli olarak) işlenir."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val allSelected = selectedIndices.size == successState.entries.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "${selectedIndices.size}/${successState.entries.size} selected" else "${selectedIndices.size}/${successState.entries.size} seçili",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = {
                                selectedIndices = if (allSelected) emptySet() else successState.entries.indices.toSet()
                            }
                        ) {
                            Text(
                                if (allSelected) (if (isEn) "Clear All" else "Seçimi Temizle")
                                else (if (isEn) "Select All" else "Tümünü Seç")
                            )
                        }
                    }
                    successState.entries.forEachIndexed { idx, item ->
                        val checked = idx in selectedIndices
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIndices = if (checked) selectedIndices - idx else selectedIndices + idx
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selectedIndices = if (c) selectedIndices + idx else selectedIndices - idx
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(item.periodLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(item.effectiveDateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    FinanceFormatters.formatMoney(item.amountTry),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedIndices.isNotEmpty(),
                    onClick = {
                        val chosen = successState.entries.filterIndexed { i, _ -> i in selectedIndices }
                        viewModel.importSalaryEntriesBatch(chosen)
                    },
                    modifier = Modifier.testTag("confirm_salary_import_button")
                ) {
                    Text(if (isEn) "Import (${selectedIndices.size})" else "İçe Aktar (${selectedIndices.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearSalaryImportScan() }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SalaryEntryEditorDialog(
    initialEntry: SalaryHistoryEntry?,
    defaultSalary: Double,
    fallbackUsdRate: Double,
    firstPaydayFor: (Long) -> Long,
    lookupUsdRate: suspend (Long) -> Double,
    onSave: (String, Double, Long, String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var entryType by remember(initialEntry) {
        mutableStateOf(
            if (initialEntry?.isBonus() == true) com.example.model.SalaryEntryType.BONUS.name
            else com.example.model.SalaryEntryType.SALARY.name
        )
    }
    val isBonus = entryType == com.example.model.SalaryEntryType.BONUS.name
    val bonusAmber = Color(0xFFD97706)
    val accent = if (isBonus) bonusAmber else IncomeGreen
    var periodLabel by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.periodLabel ?: if (defaultSalary > 0) (if (isEn) "New Raise Period" else "Yeni Zam Dönemi") else (if (isEn) "Starting Salary" else "Başlangıç Maaşı")
        )
    }
    var salaryStr by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.amountTry?.let { formatEditableDecimal(it) }
                ?: formatEditableDecimal(defaultSalary)
        )
    }
    var pickedDateEpoch by remember(initialEntry) {
        mutableLongStateOf(initialEntry?.effectiveDateEpoch ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val numberTransformation = rememberTurkishNumberVisualTransformation()

    val previewFirstPayday = remember(pickedDateEpoch, isBonus) {
        if (isBonus) pickedDateEpoch else firstPaydayFor(pickedDateEpoch)
    }
    val previewUsdRate by produceState(initialValue = fallbackUsdRate, previewFirstPayday) {
        value = lookupUsdRate(previewFirstPayday).coerceAtLeast(1.0)
    }
    val previewAmt = parseLocalizedDouble(salaryStr) ?: 0.0

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        com.example.ui.components.PullDownSheetContainer(
            title = when {
                initialEntry == null && isBonus -> if (isEn) "Add Bonus Entry" else "İkramiye Kaydı Ekle"
                initialEntry == null -> if (isEn) "Add Salary / Raise Entry" else "Maaş / Zam Kaydı Ekle"
                isBonus -> if (isEn) "Edit Bonus Entry" else "İkramiye Kaydını Düzenle"
                else -> if (isEn) "Edit Salary Entry" else "Maaş Kaydını Düzenle"
            },
            accentColor = accent,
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
                    // Category selector: Salary / Raise vs Bonus (İkramiye)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isBonus,
                            onClick = {
                                if (isBonus) {
                                    entryType = com.example.model.SalaryEntryType.SALARY.name
                                    if (periodLabel.contains("İkramiye", ignoreCase = true) || periodLabel.contains("Prim", ignoreCase = true) || periodLabel.contains("Bonus", ignoreCase = true)) {
                                        periodLabel = if (isEn) "New Raise Period" else "Yeni Zam Dönemi"
                                    }
                                }
                            },
                            label = { Text(if (isEn) "Salary / Raise" else "Maaş / Zam") },
                            modifier = Modifier.weight(1f).testTag("salary_type_salary_chip")
                        )
                        FilterChip(
                            selected = isBonus,
                            onClick = {
                                if (!isBonus) {
                                    entryType = com.example.model.SalaryEntryType.BONUS.name
                                    if (periodLabel == "Yeni Zam Dönemi" || periodLabel == "Başlangıç Maaşı" || periodLabel == "New Raise Period" || periodLabel == "Starting Salary") {
                                        periodLabel = if (isEn) "New Year Bonus" else "Yılbaşı İkramiyesi"
                                    }
                                }
                            },
                            label = { Text(if (isEn) "Bonus" else "İkramiye") },
                            modifier = Modifier.weight(1f).testTag("salary_type_bonus_chip")
                        )
                    }

                    val presets = when {
                        isBonus && isEn -> listOf("New Year Bonus", "Holiday Bonus", "Performance Bonus", "Extra Bonus")
                        isBonus -> listOf("Yılbaşı İkramiyesi", "Bayram İkramiyesi", "Performans Primi", "Ek İkramiye")
                        isEn -> listOf("Starting Salary", "Mid-Year Raise", "New Year Raise", "July Raise")
                        else -> listOf("Başlangıç Maaşı", "Ara Zam", "Yılbaşı Zammı", "Temmuz Zammı")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = periodLabel == preset,
                                onClick = { periodLabel = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    com.example.ui.components.ModalLabeledField(
                        if (isBonus) {
                            if (isEn) "Bonus Name (e.g. New Year Bonus)" else "İkramiye Adı (ör. Yılbaşı İkramiyesi)"
                        } else {
                            if (isEn) "Period Name (e.g. Hire / 2025 Raise)" else "Dönem Adı (ör. İşe Giriş / 2025 Zammı)"
                        }
                    ) {
                        OutlinedTextField(
                            value = periodLabel,
                            onValueChange = { periodLabel = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (isBonus) {
                                if (isEn) "Bonus Date: ${FinanceFormatters.formatDate(pickedDateEpoch)}"
                                else "İkramiye Tarihi: ${FinanceFormatters.formatDate(pickedDateEpoch)}"
                            } else {
                                if (isEn) "Effective Date: ${FinanceFormatters.formatDate(pickedDateEpoch)}"
                                else "Geçerlilik Tarihi: ${FinanceFormatters.formatDate(pickedDateEpoch)}"
                            }
                        )
                    }

                    com.example.ui.components.ModalLabeledField(
                        if (isBonus) {
                            if (isEn) "Bonus Amount (TRY)" else "İkramiye Tutarı (TL)"
                        } else {
                            if (isEn) "Monthly Net Salary (TRY)" else "Aylık Net Maaş (TL)"
                        }
                    ) {
                        OutlinedTextField(
                            value = salaryStr,
                            onValueChange = { salaryStr = sanitizeDecimalInput(it) },
                            visualTransformation = numberTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isBonus) {
                                    if (isEn) "Bonus Payout Date: ${FinanceFormatters.formatDate(previewFirstPayday)}"
                                    else "İkramiye Yatış Tarihi: ${FinanceFormatters.formatDate(previewFirstPayday)}"
                                } else {
                                    if (isEn) "First Payday: ${FinanceFormatters.formatDate(previewFirstPayday)}"
                                    else "İlk Maaş Yatış Tarihi: ${FinanceFormatters.formatDate(previewFirstPayday)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isEn) {
                                    "Payday USD Rate: ${"%.2f".format(previewUsdRate)} ₺/$"
                                } else {
                                    "Yatış Günü Dolar Kuru: ${"%.2f".format(previewUsdRate)} ₺/$"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (previewAmt > 0) {
                                Text(
                                    text = if (isBonus) {
                                        if (isEn) "USD Equivalent: ${"%,.0f".format(previewAmt / previewUsdRate)} USD"
                                        else "Dolar Karşılığı: ${"%,.0f".format(previewAmt / previewUsdRate)} USD"
                                    } else {
                                        if (isEn) "USD Equivalent: ${"%,.0f".format(previewAmt / previewUsdRate)} USD / mo"
                                        else "Dolar Karşılığı: ${"%,.0f".format(previewAmt / previewUsdRate)} USD / ay"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Text(strings.delete)
                    }
                }

                com.example.ui.components.ModalActionFooter(
                    cancelText = strings.cancel,
                    saveText = if (initialEntry == null) strings.save else strings.update,
                    accentColor = accent,
                    onCancel = requestDismiss,
                    onSave = {
                        val amt = parseLocalizedDouble(salaryStr) ?: 0.0
                        if (periodLabel.isNotBlank() && amt > 0) {
                            onSave(periodLabel.trim(), amt, pickedDateEpoch, entryType)
                        }
                    }
                )
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = pickedDateEpoch)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickedDateEpoch = state.selectedDateMillis ?: pickedDateEpoch
                    showDatePicker = false
                }) { Text(strings.select) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun CareerInfoSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareerAccountDropdown(
    label: String,
    accounts: List<BankAccount>,
    selectedAccountId: String,
    onSelect: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    var expanded by remember { mutableStateOf(false) }
    val selectedAcc = accounts.firstOrNull { it.id == selectedAccountId }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedAcc?.let { "${it.bankName} - ${it.accountName}" } ?: (if (isEn) "Not selected" else "Seçilmedi"),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selectedAcc?.let { acc ->
                {
                    BankLogoBadge(
                        brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                        size = 24.dp
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(if (isEn) "Not selected" else "Seçilmedi") },
                onClick = { onSelect(""); expanded = false }
            )
            accounts.forEach { acc ->
                DropdownMenuItem(
                    leadingIcon = {
                        BankLogoBadge(
                            brand = BankBrandCatalog.resolve(acc.bankName, acc.accountName),
                            size = 24.dp
                        )
                    },
                    text = { Text("${acc.bankName} - ${acc.accountName} (${acc.typeEnum.localizedLabel(lang)})") },
                    onClick = { onSelect(acc.id); expanded = false }
                )
            }
        }
    }
}

