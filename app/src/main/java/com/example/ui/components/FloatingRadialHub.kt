package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyLira
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.data.FloatingButtonPref
import com.example.model.AppLanguage
import com.example.model.FloatingActionId
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedTitle
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

fun resolveButtonIcon(iconKey: String): ImageVector = when (iconKey) {
    "ADD" -> Icons.Rounded.Add
    "WALLET" -> Icons.Rounded.Wallet
    "AI" -> Icons.Rounded.AutoAwesome
    "ROBOT" -> Icons.Rounded.SmartToy
    "SEARCH" -> Icons.Rounded.Search
    "SCAN" -> Icons.Rounded.QrCodeScanner
    "CALC" -> Icons.Rounded.Calculate
    "EXPORT" -> Icons.AutoMirrored.Rounded.OpenInNew
    "STAR" -> Icons.Rounded.Star
    "LIRA" -> Icons.Rounded.CurrencyLira
    "BOLT" -> Icons.Rounded.Bolt
    "WIDGETS" -> Icons.Rounded.Widgets
    "BANK_WALLET" -> Icons.Rounded.AccountBalanceWallet
    "BANK" -> Icons.Rounded.AccountBalance
    "SAVINGS" -> Icons.Rounded.Savings
    "CREDIT_CARD" -> Icons.Rounded.CreditCard
    "RECEIPT" -> Icons.Rounded.ReceiptLong
    "CHART" -> Icons.Rounded.BarChart
    "TRENDING" -> Icons.Rounded.TrendingUp
    "HOME" -> Icons.Rounded.Home
    "BELL" -> Icons.Rounded.NotificationsActive
    "BUG" -> Icons.Rounded.BugReport
    else -> Icons.Rounded.Add
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun FloatingRadialHub(
    xRatio: Float,
    yRatio: Float,
    masterIconKey: String = "LIRA",
    masterColorHex: Long = 0L,
    buttonOrder: List<FloatingActionId> = FloatingActionId.entries,
    buttonPrefs: Map<FloatingActionId, FloatingButtonPref>,
    powerSavingEnabled: Boolean,
    onSavePosition: (Float, Float) -> Unit,
    onActionClicked: (FloatingActionId, Offset) -> Unit,
    onUpdateButtonPref: (FloatingActionId, FloatingButtonPref) -> Unit,
    onUpdateMasterHub: (iconKey: String, colorHex: Long) -> Unit = { _, _ -> },
    onUpdateButtonOrder: (List<FloatingActionId>) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var targetAlpha by remember { mutableFloatStateOf(1f) }
    var customizingTarget by remember { mutableStateOf<FloatingButtonPref?>(null) }
    var masterMounted by remember { mutableStateOf(false) }
    var isClosingMaster by remember { mutableStateOf(false) }
    val masterOpenProgress = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var hubCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var sheetCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    val buttonOrigins = remember { mutableStateMapOf<FloatingActionId, Offset>() }

    fun openMasterCustomizer() {
        if (masterMounted && !isClosingMaster) return
        isClosingMaster = false
        masterMounted = true
        coroutineScope.launch {
            masterOpenProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = 400f
                )
            )
        }
    }

    fun closeMasterCustomizer() {
        if (!masterMounted || isClosingMaster) return
        isClosingMaster = true
        coroutineScope.launch {
            masterOpenProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 230,
                    easing = FastOutSlowInEasing
                )
            )
            masterMounted = false
            isClosingMaster = false
        }
    }

    fun settleMasterAfterDrag(downwardVelocity: Float = 0f) {
        if (!masterMounted || isClosingMaster) return
        if (masterOpenProgress.value < 0.80f || downwardVelocity > 700f) {
            closeMasterCustomizer()
        } else {
            coroutineScope.launch {
                masterOpenProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = 460f
                    )
                )
            }
        }
    }

    LaunchedEffect(interactionTick, expanded, isDragging) {
        targetAlpha = 1f
        if (!expanded && !isDragging) {
            delay(10_000L)
            targetAlpha = if (powerSavingEnabled) 0.86f else 0.90f
        }
    }

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        label = "hub_fade"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBounds = it.boundsInRoot() }
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val hubSizePx = with(density) { 48.dp.toPx() }
        val topExpandThresholdPx = with(density) { 380.dp.toPx() }

        var offsetX by remember {
            mutableFloatStateOf((xRatio * maxW - hubSizePx).coerceIn(12f, (maxW - hubSizePx - 12f).coerceAtLeast(12f)))
        }
        var offsetY by remember {
            mutableFloatStateOf((yRatio * maxH - hubSizePx).coerceIn(120f, (maxH - hubSizePx - 140f).coerceAtLeast(120f)))
        }
        LaunchedEffect(xRatio, yRatio, maxW, maxH) {
            if (!isDragging && maxW > 0f && maxH > 0f) {
                offsetX = (xRatio * maxW - hubSizePx).coerceIn(12f, (maxW - hubSizePx - 12f).coerceAtLeast(12f))
                offsetY = (yRatio * maxH - hubSizePx).coerceIn(120f, (maxH - hubSizePx - 140f).coerceAtLeast(120f))
            }
        }

        val expandUpward = offsetY > topExpandThresholdPx

        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { expanded = false }
                    )
                    .testTag("floating_hub_outside_scrim")
            )
        }

        val normalizedOrder = (buttonOrder.distinct() + FloatingActionId.entries).distinct()
        val orderedStack = (if (expandUpward) normalizedOrder.reversed() else normalizedOrder)
            .mapNotNull { id -> buttonPrefs[id]?.takeIf { it.visible } }

        val stackHeightDp = (orderedStack.size * 48 + (orderedStack.size - 1).coerceAtLeast(0) * 10 + 12).dp
        val stackOffsetY = if (expandUpward) -stackHeightDp else 58.dp

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .alpha(if (isDragging) 1f else animatedAlpha)
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(spring()) + scaleIn(spring()),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier.offset(x = 0.dp, y = stackOffsetY)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(48.dp)
                ) {
                    orderedStack.forEach { pref ->
                        val btnColor = Color(pref.colorHex)
                        Surface(
                            shape = CircleShape,
                            color = btnColor,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.6.dp, Color.White.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .size(48.dp)
                                .onGloballyPositioned { coords ->
                                    if (rootBounds.width > 0f && rootBounds.height > 0f) {
                                        val c = coords.boundsInRoot().center
                                        buttonOrigins[pref.id] = Offset(
                                            ((c.x - rootBounds.left) / rootBounds.width).coerceIn(0.05f, 0.95f),
                                            ((c.y - rootBounds.top) / rootBounds.height).coerceIn(0.05f, 0.95f)
                                        )
                                    }
                                }
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        interactionTick++
                                        val fallback = Offset(
                                            ((offsetX + hubSizePx / 2f) / maxW.coerceAtLeast(1f)).coerceIn(0.05f, 0.95f),
                                            ((offsetY + hubSizePx / 2f) / maxH.coerceAtLeast(1f)).coerceIn(0.05f, 0.95f)
                                        )
                                        val origin = buttonOrigins[pref.id] ?: fallback
                                        expanded = false
                                        onActionClicked(pref.id, origin)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        interactionTick++
                                        customizingTarget = pref
                                    }
                                )
                                .testTag("fab_${pref.id.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = resolveButtonIcon(pref.iconKey),
                                    contentDescription = pref.id.localizedTitle(lang),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Master floating hub: zero-lag drag tracking finger + stationary long-press opens customization
            val hubStartColor = if (masterColorHex != 0L) Color(masterColorHex) else MaterialTheme.colorScheme.primary
            val hubEndColor = if (masterColorHex != 0L) Color(masterColorHex).copy(alpha = 0.82f) else MaterialTheme.colorScheme.secondary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .onGloballyPositioned { coords ->
                        hubCenterInRoot = coords.boundsInRoot().center
                    }
                    .shadow(if (isDragging) 16.dp else 10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = if (expanded) {
                                listOf(Color(0xFFDC2626), Color(0xFFB91C1C))
                            } else {
                                listOf(hubStartColor, hubEndColor)
                            }
                        )
                    )
                    .border(1.8.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                interactionTick++
                                expanded = !expanded
                            },
                            onLongPress = {
                                if (!isDragging) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    interactionTick++
                                    expanded = false
                                    openMasterCustomizer()
                                }
                            }
                        )
                    }
                    .pointerInput(maxW, maxH) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                interactionTick++
                            },
                            onDragCancel = {
                                isDragging = false
                                interactionTick++
                            },
                            onDragEnd = {
                                isDragging = false
                                interactionTick++
                                onSavePosition((offsetX + hubSizePx) / maxW.coerceAtLeast(1f), (offsetY + hubSizePx) / maxH.coerceAtLeast(1f))
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(12f, (maxW - hubSizePx - 12f).coerceAtLeast(12f))
                                offsetY = (offsetY + dragAmount.y).coerceIn(120f, (maxH - hubSizePx - 140f).coerceAtLeast(120f))
                            }
                        )
                    }
                    .testTag("floating_master_hub")
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.Close else resolveButtonIcon(masterIconKey),
                    contentDescription = if (isEn) "Quick Tools Menu" else "Hızlı Araçlar Menüsü",
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

            // Origin-anchored Master Customizer with a single continuous Animatable
            // from the exact FAB center to screen center (and smoothly back into the FAB).
            if (masterMounted) {
                BackHandler(enabled = !isClosingMaster) {
                    closeMasterCustomizer()
                }
                var chosenIcon by remember(masterIconKey) { mutableStateOf(masterIconKey) }
                var chosenColor by remember(masterColorHex) { mutableStateOf(masterColorHex) }
                var workingOrder by remember(buttonOrder) {
                    mutableStateOf((buttonOrder.distinct() + FloatingActionId.entries).distinct())
                }
                val iconChoices = listOf(
                    "LIRA", "BANK_WALLET", "WALLET", "BANK",
                    "SAVINGS", "CREDIT_CARD", "RECEIPT", "CHART",
                    "TRENDING", "BOLT", "WIDGETS", "AI",
                    "CALC", "SCAN", "HOME", "BELL",
                    "STAR", "ADD", "BUG"
                )
                val colorChoices = listOf(0L, 0xFF0B6E4F, 0xFF1D4ED8, 0xFFD4A017, 0xFF5B21B6, 0xFFDC2626, 0xFF0F766E, 0xFFEA580C)
                val dragRangePx = with(density) { 420.dp.toPx() }.coerceAtLeast(280f)
                val closeNestedScroll = remember(dragRangePx) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            // If the sheet is already pulled down partially, pulling back up restores it first.
                            if (available.y < 0f && source == NestedScrollSource.UserInput && masterOpenProgress.value < 0.999f && !isClosingMaster) {
                                val next = (masterOpenProgress.value - available.y / dragRangePx).coerceIn(0.18f, 1f)
                                coroutineScope.launch { masterOpenProgress.snapTo(next) }
                                return Offset(0f, available.y)
                            }
                            return Offset.Zero
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset {
                            if (available.y > 0f && source == NestedScrollSource.UserInput && !isClosingMaster) {
                                val next = (masterOpenProgress.value - available.y / dragRangePx).coerceIn(0.18f, 1f)
                                coroutineScope.launch { masterOpenProgress.snapTo(next) }
                                return Offset(0f, available.y)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (masterOpenProgress.value < 0.999f && !isClosingMaster) {
                                settleMasterAfterDrag(downwardVelocity = available.y)
                                return available
                            }
                            return Velocity.Zero
                        }
                    }
                }

                val p = masterOpenProgress.value.coerceIn(0f, 1f)
                val dxToFab = if (hubCenterInRoot != Offset.Zero && sheetCenterInRoot != Offset.Zero) {
                    hubCenterInRoot.x - sheetCenterInRoot.x
                } else 0f
                val dyToFab = if (hubCenterInRoot != Offset.Zero && sheetCenterInRoot != Offset.Zero) {
                    hubCenterInRoot.y - sheetCenterInRoot.y
                } else 0f

                // Full-screen scrim fades smoothly in place (never shrinks into a box).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f * p))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { closeMasterCustomizer() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Untransformed anchor wrapper measures the true resting sheet center once.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp)
                            .onGloballyPositioned { coords ->
                                sheetCenterInRoot = coords.boundsInRoot().center
                            }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shadowElevation = 18.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val pLayer = masterOpenProgress.value.coerceIn(0f, 1f)
                                    val sc = 0.12f + 0.88f * pLayer
                                    transformOrigin = TransformOrigin.Center
                                    scaleX = sc
                                    scaleY = sc
                                    translationX = dxToFab * (1f - pLayer)
                                    translationY = dyToFab * (1f - pLayer)
                                    alpha = (pLayer * 1.45f).coerceIn(0f, 1f)
                                }
                                .nestedScroll(closeNestedScroll)
                                .pointerInput(dragRangePx) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, dragAmount ->
                                            if (!isClosingMaster && (dragAmount > 0f || masterOpenProgress.value < 0.999f)) {
                                                change.consume()
                                                val next = (masterOpenProgress.value - dragAmount / dragRangePx).coerceIn(0.18f, 1f)
                                                coroutineScope.launch { masterOpenProgress.snapTo(next) }
                                            }
                                        },
                                        onDragEnd = { settleMasterAfterDrag() },
                                        onDragCancel = { settleMasterAfterDrag() }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                                .testTag("fab_master_customizer_sheet")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Drag handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (isEn) "Customize Floating Hub" else "Yüzen Ana Butonu Özelleştir",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { closeMasterCustomizer() }) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 390.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                    Text(if (isEn) "Hub Icon" else "Ana Simge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconChoices.forEach { key ->
                            Surface(
                                onClick = { chosenIcon = key },
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosenIcon == key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(resolveButtonIcon(key), contentDescription = key)
                                }
                            }
                        }
                    }

                    Text(if (isEn) "Hub Color" else "Simge Rengi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colorChoices.forEach { hex ->
                            val swatch = if (hex == 0L) MaterialTheme.colorScheme.primary else Color(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (chosenColor == hex) 3.dp else 1.dp,
                                        color = if (chosenColor == hex) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable { chosenColor = hex }
                            )
                        }
                    }

                    HorizontalDivider()
                    Text(
                        if (isEn) "Buttons (Order & Show/Hide)" else "Alt Butonlar (Sıra ve Ekle/Çıkar)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    workingOrder.forEachIndexed { idx, id ->
                        val pref = buttonPrefs[id] ?: return@forEachIndexed
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(resolveButtonIcon(pref.iconKey), contentDescription = null, tint = Color(pref.colorHex))
                                    Text(id.localizedTitle(lang), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            if (idx > 0) {
                                                val next = workingOrder.toMutableList()
                                                val tmp = next[idx - 1]
                                                next[idx - 1] = next[idx]
                                                next[idx] = tmp
                                                workingOrder = next
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = if (isEn) "Move up" else "Yukarı taşı")
                                    }
                                    IconButton(
                                        enabled = idx < workingOrder.lastIndex,
                                        onClick = {
                                            if (idx < workingOrder.lastIndex) {
                                                val next = workingOrder.toMutableList()
                                                val tmp = next[idx + 1]
                                                next[idx + 1] = next[idx]
                                                next[idx] = tmp
                                                workingOrder = next
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = if (isEn) "Move down" else "Aşağı taşı")
                                    }
                                    IconButton(
                                        onClick = {
                                            onUpdateButtonPref(id, pref.copy(visible = !pref.visible))
                                        }
                                    ) {
                                        Icon(
                                            if (pref.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (pref.visible) "Gizle" else "Göster",
                                            tint = if (pref.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { closeMasterCustomizer() }) { Text(strings.cancel) }
                                Button(onClick = {
                                    onUpdateMasterHub(chosenIcon, chosenColor)
                                    onUpdateButtonOrder(workingOrder)
                                    closeMasterCustomizer()
                                }) { Text(strings.save) }
                            }
                            Text(
                                text = if (isEn) "Swipe down anywhere to close back to the button." else "Kapatmak için pencerenin herhangi bir yerinden aşağı çekin.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            }
                        }
                    }
                }
            }
        }

    customizingTarget?.let { target ->
        var chosenIcon by remember { mutableStateOf(target.iconKey) }
        var chosenColor by remember { mutableStateOf(target.colorHex) }
        val iconChoices = listOf("ADD", "WALLET", "AI", "ROBOT", "SEARCH", "SCAN", "CALC", "EXPORT", "STAR")
        val colorChoices = listOf(0xFF0B6E4F, 0xFFD4A017, 0xFF1D4ED8, 0xFF5B21B6, 0xFFDC2626, 0xFF0F766E)

        AlertDialog(
            onDismissRequest = { customizingTarget = null },
            title = { Text("${target.id.localizedTitle(lang)} ${if (isEn) "Settings" else "Ayarları"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (isEn) "Choose Icon" else "Simge Seçin", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconChoices.forEach { key ->
                            Surface(
                                onClick = { chosenIcon = key },
                                shape = RoundedCornerShape(10.dp),
                                color = if (chosenIcon == key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(resolveButtonIcon(key), contentDescription = key)
                                }
                            }
                        }
                    }
                    Text(if (isEn) "Icon Color" else "Simge Rengi", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (chosenColor == hex) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable { chosenColor = hex }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateButtonPref(target.id, target.copy(visible = false))
                            customizingTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Hide / Remove Button (Re-enable in Settings)" else "Butonu Gizle / Sil (Ayarlardan Geri Açılabilir)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateButtonPref(target.id, target.copy(iconKey = chosenIcon, colorHex = chosenColor))
                    customizingTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { customizingTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}
