package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.model.AppLanguage
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.MarketQuote
import com.example.model.ReminderItem
import com.example.model.BudgetLimitAlert
import com.example.model.ReminderType
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.localizedQuoteName
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt

private fun quoteThemeColor(code: String): Color = when (code.uppercase()) {
    "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN", "CUMHURIYET_ALTIN" -> Color(0xFFF59E0B)
    "GUMUS" -> Color(0xFF94A3B8)
    "USD", "CAD", "AUD" -> Color(0xFF10B981)
    "EUR" -> Color(0xFF3B82F6)
    "GBP" -> Color(0xFF8B5CF6)
    "CHF" -> Color(0xFFEF4444)
    "JPY", "CNY" -> Color(0xFFF43F5E)
    "SAR", "AED" -> Color(0xFF14B8A6)
    "NOK", "SEK", "DKK" -> Color(0xFF6366F1)
    "RUB" -> Color(0xFFEA580C)
    "BTC" -> Color(0xFFF7931A)
    "ETH" -> Color(0xFF627EEA)
    "BRENT" -> Color(0xFF64748B)
    else -> Color(0xFF2563EB)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopMarketTickerBar(
    quotes: List<MarketQuote>,
    selectedCodes: List<String>,
    lastUpdateEpoch: Long,
    isRefreshing: Boolean,
    timeZoneId: String,
    use24h: Boolean,
    debts: List<DebtRecord>,
    reminders: List<ReminderItem>,
    activeBanner: ReminderItem?,
    defaultSnoozeHours: Int = 24,
    onRefreshClick: () -> Unit,
    onSaveSelectedCodes: (List<String>) -> Unit,
    onResolveReminder: (ReminderItem) -> Unit,
    onConfirmSalary: (ReminderItem) -> Unit,
    onConfirmAutoTransfer: (ReminderItem) -> Unit,
    onUpdateVariableBill: (ReminderItem, Double) -> Unit,
    onPayVariableBill: (ReminderItem, Double) -> Unit = onUpdateVariableBill,
    onMarkPaymentPaid: (ReminderItem) -> Unit = {},
    onPayOneInstallment: (ReminderItem, DebtRecord) -> Unit = { _, _ -> },
    onPayMoreInstallments: (ReminderItem, DebtRecord) -> Unit = { _, _ -> },
    onSnoozeReminder: (ReminderItem, Int) -> Unit = { _, _ -> },
    onDismissToHistory: (ReminderItem) -> Unit = {},
    onEditReminder: (ReminderItem) -> Unit = {},
    onOpenReminderDetail: (ReminderItem) -> Unit = onEditReminder,
    onRestoreFromHistory: (ReminderItem) -> Unit = {},
    onPauseBannerTimer: () -> Unit = {},
    onResumeBannerTimer: () -> Unit = {},
    aiAnomalies: List<com.example.data.AiAnomalyFinding> = emptyList(),
    onOpenAiAnomaly: (com.example.data.AiAnomalyFinding) -> Unit = {},
    onApproveAiAnomaly: (com.example.data.AiAnomalyFinding) -> Unit = {},
    budgetAlerts: List<BudgetLimitAlert> = emptyList(),
    onOpenBudgetAlerts: () -> Unit = {},
    onOpenRateAlerts: (String?) -> Unit = {},
    onOpenBugNotes: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onBarHeightPxChanged: (Int) -> Unit = {},
    onFetchQuoteHistory: (suspend (MarketQuote, com.example.data.MarketChartRange) -> com.example.data.MarketHistoryResult)? = null,
    onDismissBanner: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var selectedQuoteForPopup by remember { mutableStateOf<MarketQuote?>(null) }
    var selectedSlotIndex by remember { mutableStateOf(1) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showNotificationsPopup by remember { mutableStateOf(false) }
    var variableBillTarget by remember { mutableStateOf<ReminderItem?>(null) }
    var rootLeftPx by remember { mutableFloatStateOf(0f) }
    var rootTopPx by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    val pillCentersX = remember { mutableStateMapOf<Int, Float>() }
    val pillBottomsY = remember { mutableStateMapOf<Int, Float>() }
    var bellCenterXInRoot by remember { mutableFloatStateOf(0f) }
    var bellBottomInRoot by remember { mutableFloatStateOf(0f) }
    var filterCenterXInRoot by remember { mutableFloatStateOf(0f) }
    var filterBottomInRoot by remember { mutableFloatStateOf(0f) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeQuotes = selectedCodes.take(5).mapNotNull { code -> quotes.firstOrNull { it.code == code } }
        .ifEmpty { quotes.take(3) }

    val pendingReminders = reminders.filter { !it.resolved && !it.read && it.dueDateEpoch <= nowMillis }
    val staleNoticeNeeded = lastUpdateEpoch == 0L || (nowMillis - lastUpdateEpoch > 4 * 3600 * 1000L)
    val badgeCount = pendingReminders.size + budgetAlerts.size + if (staleNoticeNeeded) 1 else 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                rootLeftPx = b.left
                rootTopPx = b.top
                barWidthPx = coords.size.width.toFloat()
                onBarHeightPxChanged(coords.size.height)
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.primary,
                                0.10f
                            ),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .statusBarsPadding()
        ) {
        // Compact 3-currency/commodity ticker bar with tight left refresh+time stack
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Leftmost: compact clickable stack combining refresh icon & timestamp tightly
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isRefreshing, onClick = onRefreshClick)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                    .testTag("ticker_refresh_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (isEn) "Refresh Rates" else "Kurları Güncelle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = if (lastUpdateEpoch > 0L) {
                        FinanceFormatters.formatTime(lastUpdateEpoch, timeZoneId, use24h)
                    } else "--:--",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Center: 3 currency/commodity pills visible at a time, swipe right for up to 5
            BoxWithConstraints(
                modifier = Modifier.weight(1f)
            ) {
                val itemWidth = ((maxWidth - 8.dp) / 3f).coerceAtLeast(72.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                activeQuotes.forEachIndexed { idx, quote ->
                    val trendColor = if (quote.changePercent >= 0) IncomeGreen else ExpenseRed
                    val pillAccent = quoteThemeColor(quote.code)
                    val isSelectedQuote = selectedQuoteForPopup?.code == quote.code
                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedSlotIndex = idx
                                selectedQuoteForPopup = if (isSelectedQuote) null else quote
                            }
                            .testTag("ticker_item_${quote.code}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = lerp(
                                MaterialTheme.colorScheme.surfaceContainer,
                                pillAccent,
                                if (isSelectedQuote) 0.24f else 0.12f
                            ),
                            border = BorderStroke(
                                if (isSelectedQuote) 1.5.dp else 1.dp,
                                pillAccent.copy(alpha = if (isSelectedQuote) 0.90f else 0.50f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .onGloballyPositioned { coords ->
                                    val b = coords.boundsInRoot()
                                    pillCentersX[idx] = b.center.x
                                    pillBottomsY[idx] = b.bottom
                                }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    MarketAssetIcon(
                                        code = quote.code,
                                        shortSymbol = quote.shortSymbol,
                                        size = 16.dp
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "${FinanceFormatters.formatTickerRate(quote.priceTry)}₺",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 14.sp,
                                            letterSpacing = (-0.4).sp,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                                // Subtle corner trend dot without stealing horizontal text space
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 3.dp, end = 3.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(trendColor)
                                )
                            }
                        }
                    }
                }
                }
            }

            // Rightmost: Filter & Notification Bell tightly grouped so pills get maximum width
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-14).dp)
            ) {
                IconButton(
                    onClick = { showFilterDialog = true },
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            filterCenterXInRoot = b.center.x
                            filterBottomInRoot = b.bottom
                        }
                        .testTag("ticker_filter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = if (isEn) "Filter Currencies & Commodities" else "Döviz ve Emtia Filtrele",
                        tint = if (showFilterDialog) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { showNotificationsPopup = !showNotificationsPopup },
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            bellCenterXInRoot = b.center.x
                            bellBottomInRoot = b.bottom
                        }
                        .testTag("top_notification_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (showNotificationsPopup) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                            .then(
                                if (showNotificationsPopup) {
                                    Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                                } else Modifier
                            )
                    ) {
                        BadgedBox(
                            badge = {
                                if (badgeCount > 0) {
                                    Badge(
                                        containerColor = ExpenseRed,
                                        contentColor = Color.White
                                    ) {
                                        Text(badgeCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (showNotificationsPopup) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = if (showNotificationsPopup) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    }

    // Currency/Commodity Detail Popup: compact width, color-matched to asset, clear pointer below chip
    selectedQuoteForPopup?.let { quote ->
        val matchingDebts = debts.filter {
            !it.deleted && !it.archived && !it.hidden &&
                it.direction != "LENT" && it.currency == quote.code
        }
        val density = LocalDensity.current
        val assetColor = quoteThemeColor(quote.code)
        val surfaceBase = MaterialTheme.colorScheme.surface
        val cardBg = lerp(surfaceBase, assetColor, 0.10f)
        val headerBg = lerp(surfaceBase, assetColor, 0.20f)
        val borderColor = assetColor.copy(alpha = 0.72f)

        val maxW = with(density) { 292.dp.toPx() }
        val minW = with(density) { 220.dp.toPx() }
        val safeBarW = barWidthPx.coerceAtLeast(maxW)
        val popupWidthPx = (safeBarW * 0.74f).coerceIn(minW, maxW)
        val popupWidthDp = with(density) { popupWidthPx.toDp() }
        val marginPx = with(density) { 10.dp.toPx() }
        val arrowHalfPx = with(density) { 10.dp.toPx() }

        val chipCenterRelX = (pillCentersX[selectedSlotIndex] ?: (rootLeftPx + safeBarW * 0.5f)) - rootLeftPx
        val popupLeftPx = (chipCenterRelX - popupWidthPx / 2f)
            .coerceIn(marginPx, (safeBarW - popupWidthPx - marginPx).coerceAtLeast(marginPx))
        val fallbackBottom = rootTopPx + with(density) { 96.dp.toPx() }
        val chipBottomRelY = (pillBottomsY[selectedSlotIndex] ?: fallbackBottom) - rootTopPx
        val popupTopPx = (chipBottomRelY + with(density) { 5.dp.toPx() }).roundToInt()

        val arrowOffsetPx = (chipCenterRelX - popupLeftPx - arrowHalfPx)
            .coerceIn(with(density) { 18.dp.toPx() }, (popupWidthPx - with(density) { 38.dp.toPx() }).coerceAtLeast(20f))
            .roundToInt()

        androidx.activity.compose.BackHandler(enabled = true) {
            selectedQuoteForPopup = null
        }

        // Transparent tap-outside area below the ticker bar so tapping anywhere else dismisses the popup,
        // while tapping another ticker chip immediately switches the popup in a single tap.
        val rootView = androidx.compose.ui.platform.LocalView.current.rootView
        val catchWidthPx = rootView.width.takeIf { it > 0 } ?: safeBarW.roundToInt()
        val chipBottomInRootPx = (pillBottomsY[selectedSlotIndex] ?: fallbackBottom).roundToInt()
        val catchHeightPx = (rootView.height - chipBottomInRootPx).coerceAtLeast(1)
        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(0, chipBottomRelY.roundToInt()),
            properties = PopupProperties(focusable = false, clippingEnabled = true)
        ) {
            Box(
                modifier = Modifier
                    .width(with(density) { catchWidthPx.toDp() })
                    .height(with(density) { catchHeightPx.toDp() })
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { selectedQuoteForPopup = null }
            )
        }

        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(popupLeftPx.roundToInt(), popupTopPx),
            onDismissRequest = { selectedQuoteForPopup = null },
            properties = PopupProperties(focusable = false, dismissOnClickOutside = false)
        ) {
            Box(modifier = Modifier.width(popupWidthDp)) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp)
                        .border(1.3.dp, borderColor, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(listOf(headerBg, cardBg)))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                MarketAssetIcon(
                                    code = quote.code,
                                    shortSymbol = quote.shortSymbol,
                                    size = 28.dp
                                )
                                Column {
                                    Text(
                                        text = "${localizedQuoteName(quote.code, quote.displayName, lang)} (${quote.shortSymbol})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${if (isEn) "Sell" else "Satış"}: ${FinanceFormatters.formatMoney(quote.priceTry)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = assetColor
                                        )
                                        if (quote.buyPriceTry > 0.0) {
                                            Text(
                                                text = "${if (isEn) "Buy" else "Alış"}: ${FinanceFormatters.formatMoney(quote.buyPriceTry)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = (if (quote.changePercent >= 0) IncomeGreen else ExpenseRed).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${if (quote.changePercent >= 0) "+" else ""}${"%.2f".format(quote.changePercent)}%",
                                    color = if (quote.changePercent >= 0) IncomeGreen else ExpenseRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        MarketQuoteExpandableChart(
                            quote = quote,
                            allQuotes = quotes,
                            lineColor = assetColor,
                            timeZoneId = timeZoneId,
                            chartHeight = 56.dp,
                            onFetchHistory = onFetchQuoteHistory
                        )

                        HorizontalDivider(color = assetColor.copy(alpha = 0.28f))
                        if (matchingDebts.isNotEmpty()) {
                            Text(
                                text = if (isEn) "Debts in This Asset (${matchingDebts.size})" else "Bu Cinsten Borçlarım (${matchingDebts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(matchingDebts, key = { it.id }) { d ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${d.personOrBank} • ${d.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${d.remainingAmount} ${quote.shortSymbol} (${FinanceFormatters.formatMoney(d.remainingAmount * quote.priceTry)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        } else {
                            val localizedQName = localizedQuoteName(quote.code, quote.displayName, lang)
                            Text(
                                text = if (isEn) "No active debt in $localizedQName." else "$localizedQName cinsinden aktif borcunuz bulunmuyor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val code = quote.code
                                selectedQuoteForPopup = null
                                onOpenRateAlerts(code)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ticker_quote_set_alert_${quote.code}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Set Rate Alert (${quote.shortSymbol})" else "Kur Alarmı Kur (${quote.shortSymbol})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Seamless upward pointer arrow right below the clicked ticker chip
                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(arrowOffsetPx, 0) }
                        .size(width = 20.dp, height = 11.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, color = headerBg)
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(0f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width, size.height - 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                }
            }
        }
    }

    // Notifications Dropdown Popup: bell pointer arrow, swipe-up to close, Edit + History Restore
    if (showNotificationsPopup) {
        val currentNow = System.currentTimeMillis()
        val activeNotifications = reminders.filter { !it.read && !it.resolved && it.dueDateEpoch <= currentNow }.sortedByDescending { it.dueDateEpoch }
        val scheduledNotifications = reminders.filter { !it.read && !it.resolved && it.dueDateEpoch > currentNow }.sortedBy { it.dueDateEpoch }
        val historyNotifications = reminders.filter { it.read || it.resolved }.sortedByDescending { it.dueDateEpoch }
        var showScheduledSection by remember(showNotificationsPopup) {
            mutableStateOf(false)
        }
        var showAiSection by remember(showNotificationsPopup) {
            mutableStateOf(false)
        }
        var showBudgetAlertsSection by remember(showNotificationsPopup, budgetAlerts) {
            mutableStateOf(budgetAlerts.any { it.isExceeded })
        }
        var showHistorySection by remember(showNotificationsPopup) {
            mutableStateOf(false)
        }
        var popupDragY by remember(showNotificationsPopup) { mutableFloatStateOf(0f) }

        val density = LocalDensity.current
        val maxW = with(density) { 380.dp.toPx() }
        val minW = with(density) { 260.dp.toPx() }
        val safeBarW = barWidthPx.coerceAtLeast(maxW)
        val popupWidthPx = (safeBarW * 0.92f).coerceIn(minW, maxW)
        val popupWidthDp = with(density) { popupWidthPx.toDp() }
        val marginPx = with(density) { 10.dp.toPx() }
        val popupLeftPx = (safeBarW - popupWidthPx - marginPx).coerceAtLeast(marginPx)
        val fallbackBellBottom = rootTopPx + with(density) { 96.dp.toPx() }
        val bellBottomRelY = (if (bellBottomInRoot > 0f) bellBottomInRoot else fallbackBellBottom) - rootTopPx
        val popupTopPx = (bellBottomRelY + with(density) { 2.dp.toPx() }).roundToInt()

        val arrowHalfPx = with(density) { 11.dp.toPx() }
        val bellCenterRelX = (if (bellCenterXInRoot > 0f) bellCenterXInRoot else (rootLeftPx + safeBarW - with(density) { 28.dp.toPx() })) - rootLeftPx
        val arrowOffsetPx = (bellCenterRelX - popupLeftPx - arrowHalfPx)
            .coerceIn(with(density) { 20.dp.toPx() }, (popupWidthPx - with(density) { 38.dp.toPx() }).coerceAtLeast(24f))
            .roundToInt()

        val cardSurface = MaterialTheme.colorScheme.surfaceContainerHigh
        val headerTint = lerp(cardSurface, MaterialTheme.colorScheme.primary, 0.10f)
        val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)

        val swipeUpNestedScroll = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // If sheet is already pulled up slightly and user drags down, return sheet to 0 first
                    if (popupDragY < 0f && available.y > 0f && source == NestedScrollSource.UserInput) {
                        val next = (popupDragY + available.y).coerceAtMost(0f)
                        val consumedY = next - popupDragY
                        popupDragY = next
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (available.y < 0f && source == NestedScrollSource.UserInput) {
                        popupDragY = (popupDragY + available.y).coerceAtMost(0f)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (popupDragY < -44f || (popupDragY < -8f && available.y < -550f)) {
                        showNotificationsPopup = false
                        popupDragY = 0f
                        return available
                    }
                    if (popupDragY < 0f) {
                        popupDragY = 0f
                    }
                    return Velocity.Zero
                }
            }
        }

        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(popupLeftPx.roundToInt(), popupTopPx),
            onDismissRequest = { showNotificationsPopup = false },
            properties = PopupProperties(focusable = true)
        ) {
            Box(
                modifier = Modifier
                    .width(popupWidthDp)
                    .graphicsLayer {
                        translationY = popupDragY * 0.85f
                        alpha = (1f + popupDragY / 260f).coerceIn(0.32f, 1f)
                    }
            ) {
                val rootViewHeightDp = with(density) { androidx.compose.ui.platform.LocalView.current.rootView.height.toDp() }
                val bellBottomDp = with(density) { bellBottomInRoot.toDp() }
                val maxPopupHeight = if (rootViewHeightDp > 0.dp) {
                    (rootViewHeightDp - bellBottomDp - 24.dp).coerceIn(200.dp, 490.dp)
                } else {
                    490.dp
                }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .heightIn(max = maxPopupHeight)
                        .border(1.3.dp, borderColor, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nestedScroll(swipeUpNestedScroll)
                    ) {
                        // Draggable Header directly anchored under bell icon
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(headerTint, cardSurface)))
                                .pointerInput(showNotificationsPopup) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            popupDragY = (popupDragY + dragAmount).coerceAtMost(0f)
                                        },
                                        onDragEnd = {
                                            if (popupDragY < -44f) {
                                                showNotificationsPopup = false
                                            }
                                            popupDragY = 0f
                                        },
                                        onDragCancel = { popupDragY = 0f }
                                    )
                                }
                                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            strings.notificationsTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Swipe sideways: History • Push up: Close"
                                            } else {
                                                "Sağa/sola kaydır: Geçmiş • Yukarı itekle: Kapat"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { showNotificationsPopup = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            if (staleNoticeNeeded) {
                                item(key = "stale_rates_notice") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    if (isEn) "Market Rates Stale" else "Döviz & Emtia Kurları Eski",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    if (isEn) "Last rate update appears outdated." else "Son güncelleme saati eski görünüyor.",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Button(onClick = {
                                                onRefreshClick()
                                                showNotificationsPopup = false
                                            }) {
                                                Text(strings.update)
                                            }
                                        }
                                    }
                                }
                            }

                            if (budgetAlerts.isNotEmpty()) {
                                val hasExceeded = budgetAlerts.any { it.isExceeded }
                                val budgetAccent = if (hasExceeded) ExpenseRed else WarningAmber
                                item(key = "budget_alerts_toggle_header") {
                                    Surface(
                                        onClick = { showBudgetAlertsSection = !showBudgetAlertsSection },
                                        shape = RoundedCornerShape(12.dp),
                                        color = budgetAccent.copy(alpha = 0.13f),
                                        border = BorderStroke(1.dp, budgetAccent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("notifications_budget_section_header")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = budgetAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isEn) {
                                                        "Budget Limit Alerts (${budgetAlerts.size})"
                                                    } else {
                                                        "Bütçe Aşım Uyarıları (${budgetAlerts.size})"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = budgetAccent
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showBudgetAlertsSection) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = budgetAccent
                                            )
                                        }
                                    }
                                }
                                if (showBudgetAlertsSection) {
                                    items(budgetAlerts, key = { "budget_alert_${it.category}" }) { alert ->
                                        val rowAccent = if (alert.isExceeded) ExpenseRed else WarningAmber
                                        val pct = (alert.ratio * 100.0).roundToInt()
                                        val overTry = (alert.spentTry - alert.limitTry).coerceAtLeast(0.0)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = rowAccent.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.40f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(11.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = localizedCategoryName(alert.category, lang),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = rowAccent,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = rowAccent.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = if (alert.isExceeded) {
                                                                if (isEn) "Exceeded %$pct" else "Aşıldı %$pct"
                                                            } else {
                                                                if (isEn) "Near %$pct" else "Yaklaştı %$pct"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = rowAccent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = buildString {
                                                        append("${FinanceFormatters.formatMoney(alert.spentTry, "TRY")} / ${FinanceFormatters.formatMoney(alert.limitTry, "TRY")}")
                                                        if (alert.isExceeded && overTry > 0.0) {
                                                            append(if (isEn) " (+${FinanceFormatters.formatMoney(overTry, "TRY")} over)" else " (+${FinanceFormatters.formatMoney(overTry, "TRY")} aşım)")
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                LinearProgressIndicator(
                                                    progress = { alert.ratio.toFloat().coerceIn(0f, 1f) },
                                                    color = rowAccent,
                                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(99.dp))
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            showNotificationsPopup = false
                                                            onOpenBudgetAlerts()
                                                        },
                                                        modifier = Modifier.testTag("notification_budget_open_${alert.category}")
                                                    ) {
                                                        Text(if (isEn) "Open Budget" else "Bütçeye Git")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeNotifications.isEmpty() && !staleNoticeNeeded && budgetAlerts.isEmpty()) {
                                item(key = "no_active_notifications") {
                                    Text(
                                        text = strings.noNotifications,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }

                            items(activeNotifications, key = { "active_${it.id}" }) { item ->
                                val linkedDebtForColor = item.relatedId?.let { rid -> debts.firstOrNull { it.id == rid && !it.deleted && !it.archived && !it.isCompletedLoan() } }
                                val actionKind = resolveNotificationActionKind(item, linkedDebtForColor)
                                val accent = when (actionKind) {
                                    NotificationActionKind.AI_BUG_NOTE -> Color(0xFFEA580C)
                                    NotificationActionKind.AI_IDEA_NOTE,
                                    NotificationActionKind.AI_SECURITY,
                                    NotificationActionKind.AUTO_TRANSFER,
                                    NotificationActionKind.MATURITY -> InfoBlue
                                    NotificationActionKind.SALARY_CHECK,
                                    NotificationActionKind.RAISE_CHECK -> IncomeGreen
                                    NotificationActionKind.RATE_UPDATE,
                                    NotificationActionKind.RATE_ALERT,
                                    NotificationActionKind.AI_BUDGET_LIMIT -> WarningAmber
                                    NotificationActionKind.AI_CARD_LIMIT -> ExpenseRed
                                    else -> Color(0xFF7C3AED)
                                }
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                                            onDismissToHistory(item)
                                            true
                                        } else false
                                    }
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    modifier = Modifier.animateItem(),
                                    backgroundContent = {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            val moveText = if (isEn) "Move to History" else "Geçmişe Taşı"
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(moveText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                                Text(moveText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                            }
                                        }
                                    }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                showNotificationsPopup = false
                                                onOpenReminderDetail(item)
                                            }
                                            .testTag("notification_card_${item.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    item.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    FinanceFormatters.formatDateTime(item.dueDateEpoch, timeZoneId, use24h),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            val linkedDebt = item.relatedId?.let { rid -> debts.firstOrNull { it.id == rid && !it.deleted && !it.archived && !it.isCompletedLoan() } }
                                            val isInstallmentLoanRem = linkedDebt?.isInstallmentLoan() == true
                                            val displayMessage = if (isInstallmentLoanRem && linkedDebt != null) {
                                                val instAmtStr = FinanceFormatters.formatMoney(linkedDebt.duePaymentAmount(), linkedDebt.currency)
                                                val remInst = linkedDebt.remainingInstallmentsCount()
                                                if (isEn) {
                                                    "Installment due: $instAmtStr • Remaining: $remInst installment(s)"
                                                } else {
                                                    "Taksit tutarı: $instAmtStr • Kalan: $remInst taksit"
                                                }
                                            } else {
                                                item.message
                                            }
                                            var showItemSnoozeMenu by remember(item.id) { mutableStateOf(false) }

                                            Text(displayMessage, style = MaterialTheme.typography.bodySmall)
                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                when (actionKind) {
                                                    NotificationActionKind.RATE_UPDATE -> {
                                                        Button(
                                                            onClick = {
                                                                onRefreshClick()
                                                                onResolveReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                                                        ) {
                                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Update Now" else "Şimdi Güncelle")
                                                        }
                                                    }
                                                    NotificationActionKind.RATE_ALERT -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onOpenRateAlerts(item.relatedId)
                                                                onResolveReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_open_rate_alerts_${item.id}")
                                                        ) {
                                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "View Alerts" else "Alarmları Gör")
                                                        }
                                                    }
                                                    NotificationActionKind.SALARY_CHECK -> {
                                                        Button(
                                                            onClick = { onConfirmSalary(item) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                                                        ) {
                                                            Text(if (isEn) "Salary Paid, Add" else "Maaş Yattı, Ekle")
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            modifier = Modifier.testTag("notification_edit_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Settings" else "Ayarlar")
                                                        }
                                                    }
                                                    NotificationActionKind.AUTO_TRANSFER -> {
                                                        Button(
                                                            onClick = { onConfirmAutoTransfer(item) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = InfoBlue)
                                                        ) {
                                                            Text(if (isEn) "Confirm Transfer" else "Aktarımı Onayla")
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            modifier = Modifier.testTag("notification_edit_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Account" else "Hesaba Git")
                                                        }
                                                    }
                                                    NotificationActionKind.MATURITY -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                                                        ) {
                                                            Text(if (isEn) "View Account" else "Hesabı Gör")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.RAISE_CHECK -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                                                        ) {
                                                            Text(if (isEn) "Review Raise" else "Zammı İncele")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.CARD_DUE -> {
                                                        Button(
                                                            onClick = { onMarkPaymentPaid(item) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                                                        ) {
                                                            Text(if (isEn) "Paid" else "Ödedim")
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            modifier = Modifier.testTag("notification_edit_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Open Card" else "Karta Git")
                                                        }
                                                    }
                                                    NotificationActionKind.INSTALLMENT_PAYMENT -> {
                                                        if (linkedDebt != null) {
                                                            Button(
                                                                onClick = { onPayOneInstallment(item, linkedDebt) },
                                                                colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                                                modifier = Modifier.testTag("notification_pay_one_inst_${item.id}")
                                                            ) {
                                                                Text(if (isEn) "Paid 1 Installment" else "1 Taksit Ödedim")
                                                            }
                                                            if (linkedDebt.remainingInstallmentsCount() > 1) {
                                                                FilledTonalButton(
                                                                    onClick = {
                                                                        showNotificationsPopup = false
                                                                        onPayMoreInstallments(item, linkedDebt)
                                                                    },
                                                                    modifier = Modifier.testTag("notification_pay_more_inst_${item.id}")
                                                                ) {
                                                                    Text(if (isEn) "More Installments" else "Daha Fazla Taksit")
                                                                }
                                                            }
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            modifier = Modifier.testTag("notification_edit_${item.id}")
                                                        ) {
                                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Edit" else "Düzelt")
                                                        }
                                                    }
                                                    NotificationActionKind.VARIABLE_BILL -> {
                                                        var inlineAmt by remember(item.id) {
                                                            mutableStateOf(
                                                                item.amount?.takeIf { it > 0.0 }
                                                                    ?.let { "%.2f".format(java.util.Locale.US, it).replace('.', ',') }
                                                                    .orEmpty()
                                                            )
                                                        }
                                                        val numVisual = rememberTurkishNumberVisualTransformation()
                                                        val parsedAmt = parseLocalizedDouble(inlineAmt) ?: 0.0
                                                        Column(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            OutlinedTextField(
                                                                value = inlineAmt,
                                                                onValueChange = { inlineAmt = sanitizeDecimalInput(it) },
                                                                label = { Text(if (isEn) "Bill Amount (TRY)" else "Fatura Tutarı (TL)") },
                                                                visualTransformation = numVisual,
                                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                                singleLine = true,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .testTag("notification_variable_bill_input_${item.id}")
                                                            )
                                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                Button(
                                                                    enabled = parsedAmt > 0.0,
                                                                    onClick = {
                                                                        if (parsedAmt > 0.0) {
                                                                            onPayVariableBill(item, parsedAmt)
                                                                        }
                                                                    },
                                                                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                                                                    modifier = Modifier.testTag("notification_paid_${item.id}")
                                                                ) {
                                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.size(4.dp))
                                                                    Text(if (isEn) "Paid" else "Ödedim")
                                                                }
                                                            }
                                                        }
                                                    }
                                                    NotificationActionKind.PAYMENT -> {
                                                        Button(
                                                            onClick = { onMarkPaymentPaid(item) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                                                        ) {
                                                            Text(if (isEn) "Paid" else "Ödedim")
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            modifier = Modifier.testTag("notification_edit_${item.id}")
                                                        ) {
                                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Edit" else "Düzelt")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_UNASSIGNED_ACCOUNT -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_assign_account_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Assign Account" else "Hesap Ata")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_BUDGET_LIMIT -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onOpenBudgetAlerts()
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_set_budget_limit_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Set Limit" else "Limit Tanımla")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_SECURITY -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onOpenSettings()
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_open_settings_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Open Settings" else "Ayarlara Git")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_CARD_LIMIT -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onOpenBudgetAlerts()
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_view_cards_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "View Cards" else "Kartları Gör")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_BUG_NOTE,
                                                    NotificationActionKind.AI_IDEA_NOTE -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onOpenBugNotes()
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_open_bug_notes_${item.id}")
                                                        ) {
                                                            Icon(
                                                                if (actionKind == NotificationActionKind.AI_BUG_NOTE) Icons.Rounded.BugReport else Icons.Rounded.TipsAndUpdates,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Open Bugs & Ideas" else "Hata & Öneri'ye Git")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                    NotificationActionKind.AI_GENERAL -> {
                                                        Button(
                                                            onClick = {
                                                                showNotificationsPopup = false
                                                                onEditReminder(item)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                                                            modifier = Modifier.testTag("notification_review_${item.id}")
                                                        ) {
                                                            Text(if (isEn) "Review" else "Kaydı İncele")
                                                        }
                                                        OutlinedButton(onClick = { onResolveReminder(item) }) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.size(4.dp))
                                                            Text(if (isEn) "Got It" else "Anladım")
                                                        }
                                                    }
                                                }
                                                Box {
                                                    OutlinedButton(
                                                        onClick = { showItemSnoozeMenu = true },
                                                        modifier = Modifier.testTag("notification_snooze_${item.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text(if (isEn) "Remind Later" else "Sonra Hatırlat")
                                                    }
                                                    DropdownMenu(
                                                        expanded = showItemSnoozeMenu,
                                                        onDismissRequest = { showItemSnoozeMenu = false }
                                                    ) {
                                                        listOf(1, 3, 24, 72).forEach { hrs ->
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        if (isEn) {
                                                                            if (hrs >= 24) "In ${hrs / 24}d" else "In $hrs h"
                                                                        } else {
                                                                            if (hrs >= 24) "${hrs / 24} Gün Sonra" else "$hrs Saat Sonra"
                                                                        }
                                                                    )
                                                                },
                                                                leadingIcon = { Icon(Icons.Rounded.Alarm, contentDescription = null) },
                                                                onClick = {
                                                                    showItemSnoozeMenu = false
                                                                    onSnoozeReminder(item, hrs)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (aiAnomalies.isNotEmpty()) {
                                val aiAccent = Color(0xFF7C3AED)
                                item(key = "ai_notifications_toggle_header") {
                                    Surface(
                                        onClick = { showAiSection = !showAiSection },
                                        shape = RoundedCornerShape(12.dp),
                                        color = aiAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, aiAccent.copy(alpha = 0.38f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("notifications_ai_section_header")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = aiAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (isEn) "AI Notifications (${aiAnomalies.size})" else "Yapay Zeka Bildirimleri (${aiAnomalies.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = aiAccent
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showAiSection) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = aiAccent
                                            )
                                        }
                                    }
                                }
                                if (showAiSection) {
                                    items(aiAnomalies, key = { "ai_anom_${it.transactionId}" }) { finding ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, aiAccent.copy(alpha = 0.32f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    showNotificationsPopup = false
                                                    onOpenAiAnomaly(finding)
                                                }
                                        ) {
                                            Column(
                                                Modifier.padding(11.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = finding.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = aiAccent,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = aiAccent.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = finding.targetType,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = aiAccent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${finding.summaryLine} — ${finding.reason}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = {
                                                            showNotificationsPopup = false
                                                            onOpenAiAnomaly(finding)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = aiAccent)
                                                    ) {
                                                        Text(if (isEn) "Inspect" else "Detay")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onApproveAiAnomaly(finding) }
                                                    ) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text(if (isEn) "Valid" else "Doğru")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (scheduledNotifications.isNotEmpty()) {
                                item(key = "scheduled_toggle_header") {
                                    Surface(
                                        onClick = { showScheduledSection = !showScheduledSection },
                                        shape = RoundedCornerShape(12.dp),
                                        color = InfoBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = InfoBlue, modifier = Modifier.size(18.dp))
                                                Text(
                                                    text = if (isEn) "Scheduled / Upcoming (${scheduledNotifications.size})" else "Planlı Hatırlatıcılar (${scheduledNotifications.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = InfoBlue
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showScheduledSection) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = InfoBlue
                                            )
                                        }
                                    }
                                }
                                if (showScheduledSection) {
                                    items(scheduledNotifications, key = { "sched_${it.id}" }) { sItem ->
                                        val sDebt = sItem.relatedId?.let { rid -> debts.firstOrNull { it.id == rid } }
                                        val sMsg = if (sDebt?.isInstallmentLoan() == true) {
                                            val instStr = FinanceFormatters.formatMoney(sDebt.duePaymentAmount(), sDebt.currency)
                                            val remI = sDebt.remainingInstallmentsCount()
                                            if (isEn) "Upcoming installment: $instStr • Remaining: $remI" else "Planlı taksit: $instStr • Kalan: $remI taksit"
                                        } else sItem.message
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.28f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    showNotificationsPopup = false
                                                    onOpenReminderDetail(sItem)
                                                }
                                                .testTag("scheduled_notification_card_${sItem.id}")
                                        ) {
                                            Column(
                                                Modifier.padding(11.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(sItem.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        FinanceFormatters.formatDateTime(sItem.dueDateEpoch, timeZoneId, use24h),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = InfoBlue,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(sMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            showNotificationsPopup = false
                                                            onEditReminder(sItem)
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, null, Modifier.size(15.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (isEn) "Edit" else "Düzelt")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (historyNotifications.isNotEmpty()) {
                                item(key = "history_toggle_header") {
                                    Surface(
                                        onClick = { showHistorySection = !showHistorySection },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text(
                                                    "${strings.notificationHistory} (${historyNotifications.size})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Icon(
                                                imageVector = if (showHistorySection) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null
                                            )
                                        }
                                    }
                                }
                                if (showHistorySection) {
                                    items(historyNotifications, key = { "hist_${it.id}" }) { hItem ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    showNotificationsPopup = false
                                                    onOpenReminderDetail(hItem)
                                                }
                                                .testTag("history_notification_card_${hItem.id}")
                                        ) {
                                            Column(
                                                Modifier.padding(11.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        hItem.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        FinanceFormatters.formatDateTime(hItem.dueDateEpoch, timeZoneId, use24h),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    hItem.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { onRestoreFromHistory(hItem) },
                                                        modifier = Modifier.testTag("history_restore_${hItem.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text(if (isEn) "Restore" else "Geri Yükle")
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            showNotificationsPopup = false
                                                            onEditReminder(hItem)
                                                        }
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text(if (isEn) "Edit" else "Düzelt")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom swipe-up handle bar so pushing up from bottom edge closes reliably
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(showNotificationsPopup) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            popupDragY = (popupDragY + dragAmount).coerceAtMost(0f)
                                        },
                                        onDragEnd = {
                                            if (popupDragY < -40f) {
                                                showNotificationsPopup = false
                                            }
                                            popupDragY = 0f
                                        },
                                        onDragCancel = { popupDragY = 0f }
                                    )
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            )
                        }
                    }
                }

                // Pointer arrow clearly connecting Notifications Popup to top-right Notification Bell icon
                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(arrowOffsetPx, 0) }
                        .size(width = 22.dp, height = 12.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, color = headerTint)
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(0f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width, size.height - 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                }
            }
        }
    }

    // Variable bill amount prompt dialog (e.g. Doğalgaz fatura tutarı girişi)
    variableBillTarget?.let { target ->
        var amountStr by remember { mutableStateOf("") }
        val numberTransformation = rememberTurkishNumberVisualTransformation()
        AlertDialog(
            onDismissRequest = { variableBillTarget = null },
            title = { Text(target.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isEn) "Enter the bill amount for this period:" else "Bu döneme ait fatura tutarını girin:")
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = sanitizeDecimalInput(it) },
                        label = { Text(if (isEn) "Amount (TRY)" else "Tutar (TL)") },
                        visualTransformation = numberTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = parseLocalizedDouble(amountStr) ?: 0.0
                    if (v > 0) {
                        onUpdateVariableBill(target, v)
                        variableBillTarget = null
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { variableBillTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    // Top-right anchored Filter Popup (compact size, max 5 items, swipe up to dismiss)
    if (showFilterDialog) {
        val tempSelection = remember(selectedCodes, showFilterDialog) {
            mutableStateListOf<String>().apply { addAll(selectedCodes.distinct().take(5)) }
        }
        var filterDragY by remember(showFilterDialog) { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val maxW = with(density) { 256.dp.toPx() }
        val minW = with(density) { 200.dp.toPx() }
        val safeBarW = barWidthPx.coerceAtLeast(maxW)
        val popupWidthPx = (safeBarW * 0.65f).coerceIn(minW, maxW)
        val popupWidthDp = with(density) { popupWidthPx.toDp() }
        val marginPx = with(density) { 10.dp.toPx() }
        val popupLeftPx = (safeBarW - popupWidthPx - marginPx).coerceAtLeast(marginPx)
        val fallbackFilterBottom = rootTopPx + with(density) { 96.dp.toPx() }
        val filterBottomRelY = (if (filterBottomInRoot > 0f) filterBottomInRoot else fallbackFilterBottom) - rootTopPx
        val popupTopPx = (filterBottomRelY + with(density) { 2.dp.toPx() }).roundToInt()

        val arrowHalfPx = with(density) { 10.dp.toPx() }
        val filterCenterRelX = (if (filterCenterXInRoot > 0f) filterCenterXInRoot else (rootLeftPx + safeBarW - with(density) { 64.dp.toPx() })) - rootLeftPx
        val arrowOffsetPx = (filterCenterRelX - popupLeftPx - arrowHalfPx)
            .coerceIn(with(density) { 18.dp.toPx() }, (popupWidthPx - with(density) { 34.dp.toPx() }).coerceAtLeast(22f))
            .roundToInt()

        val filterSwipeUp = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (filterDragY < 0f && available.y > 0f && source == NestedScrollSource.UserInput) {
                        val next = (filterDragY + available.y).coerceAtMost(0f)
                        val consumedY = next - filterDragY
                        filterDragY = next
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < 0f && source == NestedScrollSource.UserInput) {
                        filterDragY = (filterDragY + available.y).coerceAtMost(0f)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (filterDragY < -36f || (filterDragY < -8f && available.y < -480f)) {
                        showFilterDialog = false
                        filterDragY = 0f
                        return available
                    }
                    filterDragY = 0f
                    return Velocity.Zero
                }
            }
        }

        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(popupLeftPx.roundToInt(), popupTopPx),
            onDismissRequest = { showFilterDialog = false },
            properties = PopupProperties(focusable = true)
        ) {
            Box(
                modifier = Modifier
                    .width(popupWidthDp)
                    .graphicsLayer {
                        translationY = filterDragY * 0.85f
                        alpha = (1f + filterDragY / 220f).coerceIn(0.32f, 1f)
                    }
            ) {
                val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
                val borderColor = MaterialTheme.colorScheme.outline

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp)
                        .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
                        .nestedScroll(filterSwipeUp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(showFilterDialog) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            filterDragY = (filterDragY + dragAmount).coerceAtMost(0f)
                                        },
                                        onDragEnd = {
                                            if (filterDragY < -36f) showFilterDialog = false
                                            filterDragY = 0f
                                        },
                                        onDragCancel = { filterDragY = 0f }
                                    )
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isEn) "FX & Commodities" else "Döviz & Emtia",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isEn) "Pick up to 5 • Push up to close" else "En fazla 5 seç • Yukarı it: kapat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (tempSelection.isNotEmpty()) {
                                    IncomeGreen.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = "${tempSelection.size}/5",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tempSelection.isNotEmpty()) IncomeGreen else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider()

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 228.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(quotes) { quote ->
                                val checked = quote.code in tempSelection
                                val trendColor = if (quote.changePercent >= 0) IncomeGreen else ExpenseRed
                                Surface(
                                    onClick = {
                                        if (checked) {
                                            if (tempSelection.size > 1) tempSelection.remove(quote.code)
                                        } else {
                                            if (tempSelection.size >= 5) tempSelection.removeAt(0)
                                            tempSelection.add(quote.code)
                                        }
                                    },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (checked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (checked) 1.4.dp else 0.8.dp,
                                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        MarketAssetIcon(
                                            code = quote.code,
                                            shortSymbol = quote.shortSymbol,
                                            size = 22.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${localizedQuoteName(quote.code, quote.displayName, lang)} (${quote.shortSymbol})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                FinanceFormatters.formatMoney(quote.priceTry),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${if (quote.changePercent >= 0) "+" else ""}${"%.1f".format(quote.changePercent)}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = trendColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                showFilterDialog = false
                                onOpenRateAlerts(null)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ticker_filter_open_rate_alerts_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "FX & Commodity Rate Alerts" else "Döviz & Emtia Kur Alarmları",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showFilterDialog = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.close, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                enabled = tempSelection.size in 1..5,
                                onClick = {
                                    onSaveSelectedCodes(tempSelection.toList())
                                    showFilterDialog = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("${strings.apply} (${tempSelection.size}/5)", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(arrowOffsetPx, 0) }
                        .size(width = 22.dp, height = 12.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, color = surfaceColor)
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(0f, size.height - 1.dp.toPx()),
                        strokeWidth = 1.3.dp.toPx()
                    )
                    drawLine(
                        color = borderColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width, size.height - 1.dp.toPx()),
                        strokeWidth = 1.3.dp.toPx()
                    )
                }
            }
        }
    }
    }
}
