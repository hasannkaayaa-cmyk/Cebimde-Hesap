package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.ReminderItem
import com.example.model.ReminderType
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingNotificationBanner(
    activeBanner: ReminderItem?,
    debts: List<DebtRecord> = emptyList(),
    timeZoneId: String,
    use24h: Boolean,
    defaultSnoozeHours: Int,
    onRefreshRates: () -> Unit,
    onConfirmSalary: (ReminderItem) -> Unit,
    onConfirmAutoTransfer: (ReminderItem) -> Unit,
    onMarkPaymentPaid: (ReminderItem) -> Unit,
    onPayOneInstallment: (ReminderItem, DebtRecord) -> Unit = { _, _ -> },
    onPayMoreInstallments: (ReminderItem, DebtRecord) -> Unit = { _, _ -> },
    onSnoozeWithHours: (ReminderItem, Int) -> Unit,
    onSwipeUpToBell: (ReminderItem) -> Unit,
    onEditReminder: ((ReminderItem) -> Unit)? = null,
    onResolveReminder: (ReminderItem) -> Unit = {},
    onOpenBudgetLimits: () -> Unit = {},
    onOpenRateAlerts: (String?) -> Unit = {},
    onOpenBugNotes: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenDetail: ((ReminderItem) -> Unit)? = null,
    onEnterVariableBill: ((ReminderItem) -> Unit)? = null,
    onPayVariableBill: ((ReminderItem, Double) -> Unit)? = null,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val scope = rememberCoroutineScope()
    var dragOffsetY by remember(activeBanner?.id) { mutableFloatStateOf(0f) }
    var shrinkingToBell by remember(activeBanner?.id) { mutableStateOf(false) }
    var showSnoozeMenu by remember(activeBanner?.id) { mutableStateOf(false) }

    val animProgress by animateFloatAsState(
        targetValue = if (shrinkingToBell) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "bell_shrink"
    )
    val animatedScale = 1f - animProgress * 0.85f
    val animatedAlpha = 1f - animProgress

    AnimatedVisibility(
        visible = activeBanner != null,
        enter = slideInVertically { -it } + fadeIn() + scaleIn(
            initialScale = 0.85f,
            transformOrigin = TransformOrigin(0.92f, 0.0f)
        ),
        exit = slideOutVertically { -it / 2 } + fadeOut() + scaleOut(
            targetScale = 0.15f,
            transformOrigin = TransformOrigin(0.92f, 0.0f)
        )
    ) {
        activeBanner?.let { banner ->
            val linkedDebt = banner.relatedId?.let { rid ->
                debts.firstOrNull { it.id == rid && !it.deleted && !it.archived && !it.isCompletedLoan() }
            }
            val actionKind = resolveNotificationActionKind(banner, linkedDebt)
            val dragFraction = (-dragOffsetY / 160f).coerceIn(0f, 0.7f)
            val effectiveScale = (animatedScale - dragFraction * 0.35f).coerceIn(0.15f, 1f)
            val effectiveAlpha = (animatedAlpha - dragFraction * 0.4f).coerceIn(0.1f, 1f)
            val accentColor = when (actionKind) {
                NotificationActionKind.SALARY_CHECK,
                NotificationActionKind.RAISE_CHECK -> IncomeGreen
                NotificationActionKind.AUTO_TRANSFER,
                NotificationActionKind.MATURITY,
                NotificationActionKind.AI_IDEA_NOTE,
                NotificationActionKind.AI_SECURITY -> InfoBlue
                NotificationActionKind.RATE_UPDATE,
                NotificationActionKind.RATE_ALERT,
                NotificationActionKind.AI_BUDGET_LIMIT -> WarningAmber
                NotificationActionKind.AI_CARD_LIMIT -> ExpenseRed
                NotificationActionKind.AI_BUG_NOTE -> Color(0xFFEA580C)
                else -> Color(0xFF7C3AED)
            }
            val headerIcon = when (actionKind) {
                NotificationActionKind.RATE_UPDATE -> Icons.Rounded.Refresh
                NotificationActionKind.RATE_ALERT -> Icons.Rounded.NotificationsActive
                NotificationActionKind.SALARY_CHECK,
                NotificationActionKind.RAISE_CHECK -> Icons.AutoMirrored.Rounded.TrendingUp
                NotificationActionKind.AUTO_TRANSFER -> Icons.Rounded.SwapHoriz
                NotificationActionKind.MATURITY -> Icons.Rounded.AccountBalance
                NotificationActionKind.CARD_DUE,
                NotificationActionKind.AI_CARD_LIMIT -> Icons.Rounded.CreditCard
                NotificationActionKind.AI_BUDGET_LIMIT -> Icons.Rounded.Tune
                NotificationActionKind.AI_UNASSIGNED_ACCOUNT -> Icons.Rounded.AccountBalanceWallet
                NotificationActionKind.AI_SECURITY -> Icons.Rounded.Security
                NotificationActionKind.AI_BUG_NOTE -> Icons.Rounded.BugReport
                NotificationActionKind.AI_IDEA_NOTE -> Icons.Rounded.TipsAndUpdates
                else -> Icons.Rounded.NotificationsActive
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                border = BorderStroke(1.6.dp, accentColor.copy(alpha = 0.78f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.92f, 0.0f)
                        translationY = dragOffsetY * 0.65f - animProgress * 120f
                        translationX = (-dragOffsetY * 0.35f).coerceAtLeast(0f) + animProgress * 160f
                        scaleX = effectiveScale
                        scaleY = effectiveScale
                        alpha = effectiveAlpha
                    }
                    .pointerInput(banner.id) {
                        detectVerticalDragGestures(
                            onDragStart = { onPauseTimer() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtMost(12f)
                            },
                            onDragEnd = {
                                if (dragOffsetY < -55f) {
                                    shrinkingToBell = true
                                    scope.launch {
                                        delay(230)
                                        onSwipeUpToBell(banner)
                                    }
                                } else {
                                    dragOffsetY = 0f
                                    onResumeTimer()
                                }
                            },
                            onDragCancel = {
                                dragOffsetY = 0f
                                onResumeTimer()
                            }
                        )
                    }
                    .testTag("floating_notification_banner")
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.18f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Subtle drag bar + reminder time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.22f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        headerIcon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = FinanceFormatters.formatDateTime(banner.dueDateEpoch, timeZoneId, use24h),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColor.copy(alpha = 0.55f))
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = if (isEn) "Close Notification" else "Bildirimi Kapat", modifier = Modifier.size(18.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (onOpenDetail != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onDismiss()
                                            onOpenDetail(banner)
                                        }
                                        .testTag("banner_detail_click_area")
                                } else Modifier
                            )
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = banner.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = banner.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (actionKind) {
                            NotificationActionKind.RATE_UPDATE -> {
                                Button(
                                    onClick = {
                                        onRefreshRates()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_refresh_rates_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Update Now" else "Şimdi Güncelle")
                                }
                            }
                            NotificationActionKind.RATE_ALERT -> {
                                Button(
                                    onClick = {
                                        onOpenRateAlerts(banner.relatedId)
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_open_rate_alerts_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "View Alerts" else "Alarmları Gör")
                                }
                            }
                            NotificationActionKind.SALARY_CHECK -> {
                                Button(
                                    onClick = {
                                        onConfirmSalary(banner)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                    modifier = Modifier.testTag("banner_salary_paid_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Salary Paid" else "Maaş Yattı")
                                }
                                if (onEditReminder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        modifier = Modifier.testTag("banner_salary_settings_button")
                                    ) {
                                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Settings" else "Ayarlar")
                                    }
                                }
                            }
                            NotificationActionKind.AUTO_TRANSFER -> {
                                Button(
                                    onClick = {
                                        onConfirmAutoTransfer(banner)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = InfoBlue),
                                    modifier = Modifier.testTag("banner_confirm_transfer_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Confirm Transfer" else "Aktarımı Onayla")
                                }
                                if (onEditReminder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        modifier = Modifier.testTag("banner_open_account_button")
                                    ) {
                                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Account" else "Hesaba Git")
                                    }
                                }
                            }
                            NotificationActionKind.MATURITY -> {
                                if (onEditReminder != null) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        modifier = Modifier.testTag("banner_view_maturity_button")
                                    ) {
                                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "View Account" else "Hesabı Gör")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.RAISE_CHECK -> {
                                if (onEditReminder != null) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                        modifier = Modifier.testTag("banner_review_raise_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Review Raise" else "Zammı İncele")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.CARD_DUE -> {
                                Button(
                                    onClick = { onMarkPaymentPaid(banner) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                    modifier = Modifier.testTag("banner_paid_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Paid" else "Ödedim")
                                }
                                if (onEditReminder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        modifier = Modifier.testTag("banner_open_card_button")
                                    ) {
                                        Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Open Card" else "Karta Git")
                                    }
                                }
                            }
                            NotificationActionKind.INSTALLMENT_PAYMENT -> {
                                if (linkedDebt != null) {
                                    Button(
                                        onClick = { onPayOneInstallment(banner, linkedDebt) },
                                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                        modifier = Modifier.testTag("banner_pay_one_inst_button")
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Paid 1 Inst." else "1 Taksit Ödedim")
                                    }
                                    if (linkedDebt.remainingInstallmentsCount() > 1) {
                                        OutlinedButton(
                                            onClick = {
                                                onDismiss()
                                                onPayMoreInstallments(banner, linkedDebt)
                                            },
                                            modifier = Modifier.testTag("banner_pay_more_inst_button")
                                        ) {
                                            Text(if (isEn) "More Inst." else "Daha Fazla")
                                        }
                                    }
                                }
                                if (onEditReminder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        modifier = Modifier.testTag("banner_edit_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Edit" else "Düzelt")
                                    }
                                }
                            }
                            NotificationActionKind.VARIABLE_BILL -> {
                                var inlineBillAmount by remember(banner.id) {
                                    mutableStateOf(
                                        banner.amount?.takeIf { it > 0.0 }
                                            ?.let { "%.2f".format(java.util.Locale.US, it).replace('.', ',') }
                                            .orEmpty()
                                    )
                                }
                                val numVisual = rememberTurkishNumberVisualTransformation()
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = inlineBillAmount,
                                        onValueChange = {
                                            onPauseTimer()
                                            inlineBillAmount = sanitizeDecimalInput(it)
                                        },
                                        label = { Text(if (isEn) "Bill Amount (TRY)" else "Fatura Tutarı (TL)") },
                                        visualTransformation = numVisual,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("banner_variable_bill_amount_input")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val parsedAmt = parseLocalizedDouble(inlineBillAmount) ?: 0.0
                                        Button(
                                            enabled = parsedAmt > 0.0,
                                            onClick = {
                                                if (parsedAmt > 0.0) {
                                                    if (onPayVariableBill != null) {
                                                        onPayVariableBill(banner, parsedAmt)
                                                        onDismiss()
                                                    } else if (onEnterVariableBill != null) {
                                                        onDismiss()
                                                        onEnterVariableBill(banner)
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                            modifier = Modifier.testTag("banner_paid_button")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isEn) "Paid" else "Ödedim")
                                        }
                                    }
                                }
                            }
                            NotificationActionKind.PAYMENT -> {
                                Button(
                                    onClick = { onMarkPaymentPaid(banner) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                    modifier = Modifier.testTag("banner_paid_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Paid" else "Ödedim")
                                }
                                if (onEditReminder != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        modifier = Modifier.testTag("banner_edit_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Edit" else "Düzelt")
                                    }
                                }
                            }
                            NotificationActionKind.AI_UNASSIGNED_ACCOUNT -> {
                                if (onEditReminder != null) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        modifier = Modifier.testTag("banner_assign_account_button")
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Assign Account" else "Hesap Ata")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.AI_BUDGET_LIMIT -> {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenBudgetLimits()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_set_budget_limit_button")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Set Limit" else "Limit Tanımla")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.AI_SECURITY -> {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenSettings()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_open_security_button")
                                ) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Open Settings" else "Ayarlara Git")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.AI_CARD_LIMIT -> {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenBudgetLimits()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_view_cards_button")
                                ) {
                                    Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "View Cards" else "Kartları Gör")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.AI_BUG_NOTE,
                            NotificationActionKind.AI_IDEA_NOTE -> {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenBugNotes()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.testTag("banner_open_bug_notes_button")
                                ) {
                                    Icon(
                                        if (actionKind == NotificationActionKind.AI_BUG_NOTE) Icons.Rounded.BugReport else Icons.Rounded.TipsAndUpdates,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Open Notes" else "Hata & Öneri'ye Git")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                            NotificationActionKind.AI_GENERAL -> {
                                if (onEditReminder != null) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onEditReminder(banner)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        modifier = Modifier.testTag("banner_review_button")
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isEn) "Review" else "Kaydı İncele")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onResolveReminder(banner)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("banner_got_it_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Got It" else "Anladım")
                                }
                            }
                        }

                        Box {
                            OutlinedButton(
                                onClick = {
                                    onPauseTimer()
                                    showSnoozeMenu = true
                                },
                                modifier = Modifier.testTag("banner_snooze_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "Remind Later" else "Sonra Hatırlat")
                            }
                            DropdownMenu(
                                expanded = showSnoozeMenu,
                                onDismissRequest = {
                                    showSnoozeMenu = false
                                    onResumeTimer()
                                }
                            ) {
                                listOf(1, 3, 6, 12, defaultSnoozeHours, 48).distinct().sorted().forEach { h ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (isEn) {
                                                    if (h >= 24 && h % 24 == 0) "In ${h / 24}d ($h hrs)" else "In $h hours"
                                                } else {
                                                    if (h >= 24 && h % 24 == 0) "${h / 24} Gün ($h Saat) Sonra" else "$h Saat Sonra"
                                                }
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
                                        onClick = {
                                            showSnoozeMenu = false
                                            onSnoozeWithHours(banner, h)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isEn) {
                            "Swipe up to minimize into bell and remind again in $defaultSnoozeHours hours"
                        } else {
                            "Yukarı kaydırırsanız zile küçülür ve $defaultSnoozeHours saat sonra tekrar hatırlatılır"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alpha(0.85f)
                    )
                }
            }
        }
    }
}
