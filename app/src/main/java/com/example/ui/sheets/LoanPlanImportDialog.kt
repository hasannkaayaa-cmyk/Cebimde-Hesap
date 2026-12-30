package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AccountType
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtDirection
import com.example.model.DebtRecord
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.ParsedLoanPlanResult
import com.example.ui.components.ModalLabeledField
import com.example.ui.components.ModalSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.LoanPlanScanUiState
import java.util.Calendar

@Composable
fun LoanPlanImportSection(
    viewModel: FinanceViewModel,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loanPlanScanState by viewModel.loanPlanScanState.collectAsStateWithLifecycle()

    val loanPlanPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.scanLoanPaymentPlanUri(context, it, isImage = false) }
    }
    val loanPlanImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.scanLoanPaymentPlanUri(context, it, isImage = true) }
    }
    val loanPlanDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.scanLoanPaymentPlanUri(context, it, isImage = false) }
    }

    LoanPlanUploadBanner(
        scanState = loanPlanScanState,
        onPickPdf = {
            loanPlanPdfLauncher.launch(arrayOf("application/pdf"))
        },
        onPickImage = {
            loanPlanImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onPickDocOrExcel = {
            loanPlanDocLauncher.launch(
                arrayOf(
                    "text/html",
                    "application/xhtml+xml",
                    "text/csv",
                    "text/comma-separated-values",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/xml",
                    "text/xml"
                )
            )
        },
        onClearError = { viewModel.clearLoanPlanScan() },
        modifier = modifier
    )

    val loanPlanSuccess = loanPlanScanState as? LoanPlanScanUiState.Success
    if (loanPlanSuccess != null) {
        LoanPlanPreviewDialog(
            plan = loanPlanSuccess.plan,
            sourceName = loanPlanSuccess.sourceName,
            accounts = accounts,
            familyMembers = familyMembers,
            onConfirmSave = { record ->
                viewModel.saveDebt(
                    debt = record,
                    onDone = {
                        viewModel.clearLoanPlanScan()
                        onSaved()
                    }
                )
            },
            onDismiss = { viewModel.clearLoanPlanScan() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanPlanUploadBanner(
    scanState: LoanPlanScanUiState,
    onPickPdf: () -> Unit,
    onPickImage: () -> Unit,
    onPickDocOrExcel: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val isScanning = scanState is LoanPlanScanUiState.Scanning
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
            InfoBlue.copy(alpha = 0.14f)
        )
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Import Loan Payment Plan" else "Ödeme Planından Otomatik Kur",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEn) {
                            "Upload PDF, image, HTML or Excel to extract installments and reminders."
                        } else {
                            "PDF, görsel, HTML veya Excel yükleyin; taksitler ve hatırlatıcılar otomatik kurulsun."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isScanning) {
                val label = (scanState as LoanPlanScanUiState.Scanning).label
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Analyzing payment plan..." else "Ödeme planı analiz ediliyor...",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (label.isNotBlank()) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPdf,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("loan_plan_upload_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onPickImage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("loan_plan_upload_image_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Image" else "Görsel", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onPickDocOrExcel,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("loan_plan_upload_doc_button")
                    ) {
                        Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("HTML / Excel", maxLines = 1, softWrap = false)
                    }
                }
            }

            AnimatedVisibility(visible = scanState is LoanPlanScanUiState.Error) {
                val errMsg = (scanState as? LoanPlanScanUiState.Error)?.message.orEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearError) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = if (isEn) "Dismiss error" else "Hatayı kapat",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoanPlanPreviewDialog(
    plan: ParsedLoanPlanResult,
    sourceName: String,
    accounts: List<BankAccount>,
    familyMembers: List<FamilyMember>,
    onConfirmSave: (DebtRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var bankName by remember(plan) { mutableStateOf(plan.bankName) }
    var loanTitle by remember(plan) { mutableStateOf(plan.title) }
    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val anyExplicitlyPaid = remember(plan) { plan.installments.any { it.isPaid } }
    var paidFlags by remember(plan) {
        mutableStateOf(
            if (anyExplicitlyPaid) plan.installments.map { it.isPaid }
            else plan.installments.map { it.dueDateEpoch < startOfToday }
        )
    }
    var reminderEnabled by remember { mutableStateOf(true) }
    var reminderDaysBefore by remember { mutableIntStateOf(0) }
    var reminderHour by remember { mutableIntStateOf(10) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var showTimePicker by remember { mutableStateOf(false) }
    var selectedAutoPayId by remember { mutableStateOf<String?>(null) }
    var selectedFamily by remember { mutableStateOf("") }

    val hasSchedule = plan.installments.isNotEmpty()
    val totalCount = if (hasSchedule) maxOf(plan.installmentCount, plan.installments.size) else plan.installmentCount.coerceAtLeast(1)
    val paidCount = if (hasSchedule) paidFlags.count { it } else 0
    val remainingCount = (totalCount - paidCount).coerceAtLeast(0)
    val nextUnpaidIdx = if (hasSchedule) paidFlags.indexOfFirst { !it } else -1
    val nextUnpaidItem = if (nextUnpaidIdx >= 0) plan.installments.getOrNull(nextUnpaidIdx) else null
    val finalInstallmentItem = plan.installments.lastOrNull()

    val remainingAmount = remember(plan, paidFlags) {
        if (hasSchedule) {
            plan.installments.indices.filter { !paidFlags.getOrElse(it) { false } }
                .sumOf { plan.installments[it].amount }
        } else {
            plan.totalRepayment.takeIf { it > 0.0 } ?: (plan.installmentAmount * totalCount)
        }
    }

    val standardInstallment = remember(plan, remainingAmount, remainingCount) {
        when {
            plan.installmentAmount > 0.0 -> plan.installmentAmount
            nextUnpaidItem != null && nextUnpaidItem.amount > 0.0 -> nextUnpaidItem.amount
            remainingCount > 0 -> remainingAmount / remainingCount
            else -> 0.0
        }
    }

    val computedNextDueEpoch = remember(nextUnpaidItem, plan.startDateEpoch, reminderHour, reminderMinute) {
        val base = nextUnpaidItem?.dueDateEpoch ?: Calendar.getInstance().apply {
            timeInMillis = plan.startDateEpoch
            add(Calendar.MONTH, 1)
        }.timeInMillis
        Calendar.getInstance().apply {
            timeInMillis = base
            set(Calendar.HOUR_OF_DAY, reminderHour)
            set(Calendar.MINUTE, reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val computedTriggerEpoch = remember(computedNextDueEpoch, reminderDaysBefore) {
        Calendar.getInstance().apply {
            timeInMillis = computedNextDueEpoch
            add(Calendar.DAY_OF_YEAR, -reminderDaysBefore)
        }.timeInMillis
    }

    val computedFinalDueEpoch = remember(plan.endDateEpoch, finalInstallmentItem, computedNextDueEpoch, remainingCount) {
        plan.endDateEpoch ?: finalInstallmentItem?.dueDateEpoch ?: Calendar.getInstance().apply {
            timeInMillis = computedNextDueEpoch
            add(Calendar.MONTH, (remainingCount - 1).coerceAtLeast(0))
        }.timeInMillis
    }

    val activeAccounts = accounts.filter { !it.deleted && !it.archived && !it.disabled }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = IncomeGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Loan Plan Detected" else "Kredi Ödeme Planı Tanındı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sourceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Close" else "Kapat")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModalLabeledField(if (isEn) "Bank" else "Banka", Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ModalLabeledField(if (isEn) "Loan Title" else "Kredi Adı", Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = loanTitle,
                                onValueChange = { loanTitle = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Live Summary Card
                    ModalSectionCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LoanSummaryMetric(
                                label = if (isEn) "Principal" else "Anapara",
                                value = FinanceFormatters.formatMoney(plan.principalAmount, plan.currency),
                                modifier = Modifier.weight(1f)
                            )
                            LoanSummaryMetric(
                                label = if (isEn) "Total Repayment" else "Toplam Geri Ödeme",
                                value = FinanceFormatters.formatMoney(plan.totalRepayment, plan.currency),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LoanSummaryMetric(
                                label = if (isEn) "Monthly Installment" else "Aylık Taksit",
                                value = FinanceFormatters.formatMoney(standardInstallment, plan.currency),
                                modifier = Modifier.weight(1f)
                            )
                            LoanSummaryMetric(
                                label = if (isEn) "Remaining Debt" else "Kalan Borç",
                                value = FinanceFormatters.formatMoney(remainingAmount, plan.currency),
                                valueColor = if (remainingAmount <= 0.01) IncomeGreen else ExpenseRed,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LoanSummaryMetric(
                                label = if (isEn) "Installments" else "Taksit Sayısı",
                                value = "$paidCount / $totalCount ${if (isEn) "paid" else "ödendi"} ($remainingCount ${if (isEn) "left" else "kalan"})",
                                modifier = Modifier.weight(1f)
                            )
                            LoanSummaryMetric(
                                label = if (isEn) "Start Date" else "Başlangıç Tarihi",
                                value = FinanceFormatters.formatDate(plan.startDateEpoch),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LoanSummaryMetric(
                                label = if (isEn) "Next Due" else "Sıradaki Vade",
                                value = if (remainingCount > 0) FinanceFormatters.formatDate(computedNextDueEpoch) else (if (isEn) "Done" else "Tamamlandı"),
                                valueColor = InfoBlue,
                                modifier = Modifier.weight(1f)
                            )
                            LoanSummaryMetric(
                                label = if (isEn) "Final Due" else "Son Ödeme Tarihi",
                                value = FinanceFormatters.formatDate(computedFinalDueEpoch),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (plan.interestRate > 0.0 || plan.deductionFee > 0.0 || plan.referenceNo.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (plan.interestRate > 0.0) {
                                    Text(
                                        text = if (isEn) "Monthly Interest: %${"%.2f".format(plan.interestRate)}" else "Aylık Faiz: %${"%.2f".format(plan.interestRate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (plan.effectiveAnnualRate > 0.0) {
                                    Text(
                                        text = if (isEn) "Eff. Annual: %${"%.2f".format(plan.effectiveAnnualRate)}" else "Efektif Yıllık: %${"%.2f".format(plan.effectiveAnnualRate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (plan.deductionFee > 0.0) {
                                    Text(
                                        text = if (isEn) "Fees: ${FinanceFormatters.formatMoney(plan.deductionFee, plan.currency)}" else "Kesinti/Sigorta: ${FinanceFormatters.formatMoney(plan.deductionFee, plan.currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (plan.referenceNo.isNotBlank()) {
                                Text(
                                    text = "${if (isEn) "Ref" else "Referans No"}: ${plan.referenceNo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!anyExplicitlyPaid && paidCount > 0) {
                            Text(
                                text = if (isEn) {
                                    "$paidCount past installment(s) auto-marked as paid. You can change them below."
                                } else {
                                    "Bugünden önceki $paidCount taksit otomatik ödendi işaretlendi. Aşağıdan değiştirebilirsiniz."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InfoBlue
                            )
                        }
                    }

                    // Reminder Setup Card
                    ModalSectionCard(accentColor = InfoBlue) {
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
                                Icon(Icons.Rounded.NotificationsActive, null, tint = InfoBlue, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isEn) "Auto Installment Reminders" else "Taksit Hatırlatıcılarını Kur",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (reminderEnabled && remainingCount > 0) {
                                            val firstAlert = "${FinanceFormatters.formatDate(computedTriggerEpoch)} %02d:%02d".format(reminderHour, reminderMinute)
                                            if (isEn) "Next alert: $firstAlert" else "İlk bildirim: $firstAlert"
                                        } else if (remainingCount == 0) {
                                            if (isEn) "All installments paid" else "Tüm taksitler ödendi"
                                        } else {
                                            if (isEn) "Notifications off" else "Bildirimler kapalı"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reminderEnabled && remainingCount > 0) InfoBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                        }

                        if (reminderEnabled) {
                            OutlinedButton(
                                onClick = { showTimePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isEn) "Reminder Time: %02d:%02d".format(reminderHour, reminderMinute)
                                    else "Hatırlatma Saati: %02d:%02d".format(reminderHour, reminderMinute)
                                )
                            }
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

                    // Auto-pay Account & Family Member
                    if (activeAccounts.isNotEmpty()) {
                        var accExp by remember { mutableStateOf(false) }
                        val checkingFirst = activeAccounts.filter { it.accountType == AccountType.VADESIZ.name || it.flexLimit > 0.0 }
                        val displayAccs = if (checkingFirst.isNotEmpty()) checkingFirst + (activeAccounts - checkingFirst.toSet()) else activeAccounts
                        val pickedAcc = displayAccs.firstOrNull { it.id == selectedAutoPayId }
                        ModalLabeledField(if (isEn) "Auto-Pay Account (Optional)" else "Taksit Talimat Hesabı (Opsiyonel)") {
                            ExposedDropdownMenuBox(expanded = accExp, onExpandedChange = { accExp = !accExp }) {
                                OutlinedTextField(
                                    value = pickedAcc?.let { "${it.bankName} • ${it.accountName}" }
                                        ?: (if (isEn) "None" else "Seçilmedi"),
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExp) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )
                                ExposedDropdownMenu(expanded = accExp, onDismissRequest = { accExp = false }) {
                                    DropdownMenuItem(text = { Text(if (isEn) "None" else "Yok") }, onClick = { selectedAutoPayId = null; accExp = false })
                                    displayAccs.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text("${acc.bankName} - ${acc.accountName} (${acc.typeEnum.localizedLabel(LocalAppLanguage.current)})") },
                                            onClick = { selectedAutoPayId = acc.id; accExp = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    run {
                        var famExp by remember { mutableStateOf(false) }
                        val famLabel = when {
                            selectedFamily.isBlank() -> if (isEn) "Personal" else "Kişisel"
                            selectedFamily == "Aile" -> if (isEn) "Family" else "Aile"
                            else -> selectedFamily
                        }
                        ModalLabeledField(if (isEn) "Family / Member" else "Aile / Birey") {
                            ExposedDropdownMenuBox(expanded = famExp, onExpandedChange = { famExp = !famExp }) {
                                OutlinedTextField(
                                    value = famLabel,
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

                    // Installment Schedule Rows
                    if (hasSchedule) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isEn) "Installment Schedule (${plan.installments.size})" else "Taksit Takvimi (${plan.installments.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) "Tap to mark paid" else "Ödenenleri işaretleyin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        paidFlags = plan.installments.map { it.dueDateEpoch < startOfToday }
                                    },
                                    label = {
                                        Text(
                                            text = if (isEn) "Mark past as paid" else "Geçmişleri ödendi yap",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        paidFlags = List(plan.installments.size) { false }
                                    },
                                    label = {
                                        Text(
                                            text = if (isEn) "Mark all unpaid" else "Tümünü bekliyor yap",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    plan.installments.forEachIndexed { idx, row ->
                                        val isPaid = paidFlags.getOrElse(idx) { false }
                                        val isNext = idx == nextUnpaidIdx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    paidFlags = paidFlags.toMutableList().also { list ->
                                                        if (idx in list.indices) list[idx] = !list[idx]
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                .alpha(if (isPaid) 0.6f else 1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = isPaid,
                                                onCheckedChange = { checked ->
                                                    paidFlags = paidFlags.toMutableList().also { list ->
                                                        if (idx in list.indices) list[idx] = checked
                                                    }
                                                }
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "#${row.number} • ${row.dueDateText}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (isPaid) TextDecoration.LineThrough else TextDecoration.None
                                                    )
                                                    if (isNext) {
                                                        StatusPill(
                                                            text = if (isEn) "Next" else "Sıradaki",
                                                            tint = InfoBlue
                                                        )
                                                    } else if (isPaid) {
                                                        StatusPill(
                                                            text = if (isEn) "Paid" else "Ödendi",
                                                            tint = IncomeGreen
                                                        )
                                                    }
                                                }
                                                val taxTotal = row.kkdfPart + row.bsmvPart
                                                if (row.principalPart > 0.0 || row.interestPart > 0.0 || taxTotal > 0.0) {
                                                    Text(
                                                        text = buildString {
                                                            if (row.principalPart > 0.0) {
                                                                append(if (isEn) "P: " else "Anapara: ")
                                                                append(FinanceFormatters.formatMoney(row.principalPart, plan.currency))
                                                            }
                                                            if (row.interestPart > 0.0) {
                                                                if (isNotEmpty()) append(" • ")
                                                                append(if (isEn) "I: " else "Faiz: ")
                                                                append(FinanceFormatters.formatMoney(row.interestPart, plan.currency))
                                                            }
                                                            if (taxTotal > 0.0) {
                                                                if (isNotEmpty()) append(" • ")
                                                                append(if (isEn) "Tax: " else "KKDF+BSMV: ")
                                                                append(FinanceFormatters.formatMoney(taxTotal, plan.currency))
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = FinanceFormatters.formatMoney(row.amount, plan.currency),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPaid) IncomeGreen else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (idx < plan.installments.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.8f).height(48.dp)
                    ) {
                        Text(if (isEn) "Cancel" else "İptal", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val notesBuilder = buildString {
                                if (plan.referenceNo.isNotBlank()) {
                                    append("Ref: ")
                                    append(plan.referenceNo.take(40))
                                    append(" | ")
                                }
                                append("Plan: ")
                                append(sourceName.take(36))
                                if (hasSchedule) {
                                    val unpaidPreview = plan.installments
                                        .filterIndexed { i, _ -> !paidFlags.getOrElse(i) { false } }
                                        .take(5)
                                        .joinToString(", ") { "#${it.number}:${it.dueDateText}" }
                                    if (unpaidPreview.isNotBlank()) {
                                        append(" | Kalan: ")
                                        append(unpaidPreview)
                                    }
                                }
                            }.take(300)

                            val record = DebtRecord(
                                direction = DebtDirection.LOAN.name,
                                regular = true,
                                title = loanTitle.trim().ifBlank { "Banka Kredisi" }.take(120),
                                personOrBank = bankName.trim().ifBlank { "Banka" }.take(100),
                                currency = plan.currency,
                                originalAmount = plan.principalAmount.coerceAtLeast(0.0),
                                remainingAmount = remainingAmount.coerceAtLeast(0.0),
                                rateAtBorrowDate = 1.0,
                                borrowDateEpoch = plan.startDateEpoch,
                                dueDateEpoch = if (remainingCount > 0) computedNextDueEpoch else null,
                                finalDueDateEpoch = computedFinalDueEpoch,
                                reminderDaysBefore = reminderDaysBefore,
                                notificationEnabled = reminderEnabled && remainingCount > 0,
                                interestRate = plan.interestRate.takeIf { it > 0.0 },
                                deductionFee = plan.deductionFee.takeIf { it > 0.0 },
                                totalRepayment = plan.totalRepayment.takeIf { it > 0.0 },
                                installmentCount = totalCount.coerceIn(1, 1200),
                                paidInstallments = paidCount.coerceIn(0, totalCount.coerceIn(1, 1200)),
                                installmentAmount = standardInstallment.takeIf { it > 0.0 },
                                autoPayAccountId = selectedAutoPayId,
                                familyMember = selectedFamily.takeIf { it.isNotBlank() },
                                notes = notesBuilder.takeIf { it.isNotBlank() }
                            )
                            onConfirmSave(record)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("confirm_loan_plan_import_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEn) "Save & Set Reminders" else "Krediyi ve Hatırlatıcıyı Kur",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val tpState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(if (isEn) "Select Reminder Time" else "Hatırlatma Saati Seçin") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderHour = tpState.hour
                    reminderMinute = tpState.minute
                    showTimePicker = false
                }) { Text(if (isEn) "OK" else "Tamam") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(if (isEn) "Cancel" else "İptal") }
            }
        )
    }
}

@Composable
private fun LoanSummaryMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
