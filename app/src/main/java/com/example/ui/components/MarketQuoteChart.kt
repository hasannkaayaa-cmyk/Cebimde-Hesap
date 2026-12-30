package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MarketChartRange
import com.example.data.MarketHistoryPoint
import com.example.data.MarketHistoryResult
import com.example.data.MarketRateService
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.model.MarketQuote
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizedQuoteName
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

private const val HOUR_MS = 3_600_000.0
private const val MIN_SPAN_HOURS = 6f
private const val MAX_SPAN_HOURS = 26_280f // 3 years

/**
 * Compact FX / Commodity line chart that expands into a fluid, 60fps continuous
 * pinch-to-zoom & pan interactive chart spanning seamlessly from 6 hours to 3 years.
 */
@Composable
fun MarketQuoteExpandableChart(
    quote: MarketQuote,
    allQuotes: List<MarketQuote>,
    lineColor: Color,
    timeZoneId: String,
    chartHeight: Dp = 54.dp,
    onFetchHistory: (suspend (MarketQuote, MarketChartRange) -> MarketHistoryResult)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val view = LocalView.current
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val fallbackService = remember { MarketRateService() }
    val safeValues = if (quote.weeklySeries.size >= 2) {
        quote.weeklySeries
    } else {
        listOf(quote.priceTry, quote.priceTry)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .trackChartBounds { chartBounds = it }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "7-day trend • Tap expand to zoom" else "7 günlük trend • Yakınlaştırmak için büyüt",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                ChartExpandIconButton(
                    onClick = { expanded = true },
                    tint = lineColor,
                    testTag = "market_chart_expand_${quote.code}"
                )
            }
            WeeklyLineChart(
                values = safeValues,
                lineColor = lineColor,
                chartHeight = chartHeight,
                unitSuffix = "₺",
                expandable = false
            )
        }
    }

    if (expanded) {
        val scope = rememberCoroutineScope()
        val nowMillis = remember(quote.code) { System.currentTimeMillis() }

        // Continuous zoom window (hours) — Animatable gives instant 60fps snapTo during pinch
        // and silky smooth tween when tapping timeframe pills!
        val visibleSpanAnim = remember(quote.code) { Animatable(MarketChartRange.W1.durationHours.toFloat()) }
        var visibleSpanHours by remember(quote.code) { mutableFloatStateOf(MarketChartRange.W1.durationHours.toFloat()) }
        // Optional pan offset back from "now" (hours >= 0) so 2-finger pan glides smoothly across history
        var panBackHours by remember(quote.code) { mutableFloatStateOf(0f) }
        var selectedTimestamp by remember(quote.code) { mutableStateOf<Long?>(null) }

        // Immediately seed an instant anchored multi-resolution baseline so zooming works with ZERO delay
        val initialBaseline = remember(quote.code, nowMillis) {
            buildInstantBaselineSeries(quote, nowMillis)
        }
        var longTermPoints by remember(quote.code) { mutableStateOf<List<MarketHistoryPoint>>(initialBaseline) }
        var intradayPoints by remember(quote.code) { mutableStateOf<List<MarketHistoryPoint>>(emptyList()) }
        var sourceLabel by remember(quote.code) { mutableStateOf<Pair<String, String>?>(null) }
        var sourceIsEstimated by remember(quote.code) { mutableStateOf(true) }
        var isLoading by remember(quote.code) { mutableStateOf(false) }
        var lastHapticRange by remember(quote.code) { mutableStateOf(MarketChartRange.W1) }

        val fetchHistoryFn: suspend (MarketChartRange) -> MarketHistoryResult = { range ->
            if (onFetchHistory != null) {
                onFetchHistory(quote, range)
            } else {
                fallbackService.fetchQuoteHistory(quote, range, allQuotes)
            }
        }

        // Preload long-term (3Y) and intraday (1D) real series once when modal opens
        // so subsequent pinch gestures NEVER stall or restart network calls!
        LaunchedEffect(quote.code) {
            isLoading = true
            val longRes = runCatching { fetchHistoryFn(MarketChartRange.Y3) }.getOrNull()
            if (longRes != null && longRes.points.size >= 2) {
                longTermPoints = mergeAndSortSeries(longRes.points, quote.priceTry, nowMillis)
                sourceLabel = longRes.sourceLabelTr to longRes.sourceLabelEn
                sourceIsEstimated = longRes.isEstimated
            }
            val intraRes = runCatching { fetchHistoryFn(MarketChartRange.D1) }.getOrNull()
            if (intraRes != null && intraRes.points.size >= 2) {
                intradayPoints = intraRes.points
            }
            isLoading = false
        }

        // Always keep visibleSpanHours mirrored if Animatable animates via pill clicks
        LaunchedEffect(visibleSpanAnim.value) {
            visibleSpanHours = visibleSpanAnim.value
        }

        val nearestRange = remember(visibleSpanHours) {
            closestRangeForHours(visibleSpanHours)
        }

        // Merge intraday detail with long-term daily data seamlessly based on zoom depth
        val masterPoints = remember(longTermPoints, intradayPoints, visibleSpanHours) {
            if (intradayPoints.size >= 2) {
                val oldestIntraTs = intradayPoints.first().timestampMillis
                val olderLong = longTermPoints.filter { it.timestampMillis < oldestIntraTs }
                (olderLong + intradayPoints).sortedBy { it.timestampMillis }
            } else {
                longTermPoints
            }
        }

        // Compute exact continuous time window [winStart, winEnd] with smooth boundary interpolation
        val totalHistorySpanHours = remember(masterPoints) {
            if (masterPoints.size >= 2) {
                ((masterPoints.last().timestampMillis - masterPoints.first().timestampMillis) / HOUR_MS)
                    .toFloat()
                    .coerceAtLeast(MIN_SPAN_HOURS)
            } else {
                MAX_SPAN_HOURS
            }
        }
        val effectiveSpanHours = visibleSpanHours.coerceIn(MIN_SPAN_HOURS, MAX_SPAN_HOURS)
        val maxPanBack = (totalHistorySpanHours - effectiveSpanHours).coerceAtLeast(0f)
        val effectivePanBack = panBackHours.coerceIn(0f, maxPanBack)

        val anchorEndMs = masterPoints.lastOrNull()?.timestampMillis ?: nowMillis
        val winEndMs = anchorEndMs - (effectivePanBack * HOUR_MS).toLong()
        val winStartMs = winEndMs - (effectiveSpanHours * HOUR_MS).toLong()

        val visiblePoints = remember(masterPoints, winStartMs, winEndMs, quote.priceTry) {
            sliceAndInterpolateWindow(masterPoints, winStartMs, winEndMs, quote.priceTry)
        }

        val values = remember(visiblePoints) { visiblePoints.map { it.value } }
        val rawMin = values.minOrNull() ?: quote.priceTry
        val rawMax = values.maxOrNull() ?: quote.priceTry
        val avgVal = if (values.isNotEmpty()) values.average() else quote.priceTry
        val firstVal = values.firstOrNull() ?: quote.priceTry
        val lastVal = values.lastOrNull() ?: quote.priceTry
        val pctDelta = if (abs(firstVal) > 1e-6) ((lastVal - firstVal) / firstVal) * 100.0 else 0.0

        val tz = remember(timeZoneId) { TimeZone.getTimeZone(timeZoneId) }
        val locale = remember(isEn) { if (isEn) Locale.ENGLISH else Locale("tr", "TR") }
        val spanDisplayLabel = remember(effectiveSpanHours, isEn) {
            formatContinuousSpan(effectiveSpanHours, isEn)
        }

        val labelFormatter = remember(effectiveSpanHours, tz, locale) {
            val pattern = when {
                effectiveSpanHours <= 26f -> "HH:mm"
                effectiveSpanHours <= 96f -> "dd MMM HH:mm"
                effectiveSpanHours <= 1080f -> "dd MMM"
                effectiveSpanHours <= 4800f -> "dd MMM"
                else -> "MMM yy"
            }
            SimpleDateFormat(pattern, locale).apply { timeZone = tz }
        }
        val detailDateFormatter = remember(effectiveSpanHours, tz, locale) {
            val pattern = if (effectiveSpanHours <= 96f) "dd.MM.yyyy HH:mm" else "dd MMM yyyy"
            SimpleDateFormat(pattern, locale).apply { timeZone = tz }
        }

        val qName = localizedQuoteName(quote.code, quote.displayName, lang)
        val activeSelectedPoint = remember(selectedTimestamp, visiblePoints) {
            val target = selectedTimestamp ?: return@remember null
            visiblePoints.minByOrNull { abs(it.timestampMillis - target) }
        }

        ExpandableChartModal(
            originBounds = chartBounds,
            title = "$qName (${quote.shortSymbol})",
            subtitle = "$spanDisplayLabel • ${FinanceFormatters.formatMoney(quote.priceTry)}",
            accentColor = lineColor,
            onDismiss = { expanded = false },
            chartContent = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Range & data source strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = lineColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = spanDisplayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = lineColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (effectivePanBack > 1f) {
                                Surface(
                                    onClick = {
                                        AppHaptics.tick(view)
                                        panBackHours = 0f
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (isEn) "Live" else "Bugün",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (isLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = lineColor
                                )
                                Text(
                                    text = if (isEn) "Syncing..." else "Güncelleniyor...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val badgeText = if (effectiveSpanHours <= 26f && quote.code !in setOf("BTC", "ETH")) {
                                if (isEn) "Intraday Preview" else "Gün İçi Tahmini"
                            } else {
                                sourceLabel?.let { if (isEn) it.second else it.first }
                                    ?: (if (isEn) "Live Summary" else "Canlı Özet")
                            }
                            val badgeColor = if (effectiveSpanHours <= 26f && quote.code !in setOf("BTC", "ETH") || sourceIsEstimated) {
                                WarningAmber
                            } else {
                                IncomeGreen
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = badgeColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Active point readout or subtle gesture hint
                    if (activeSelectedPoint != null) {
                        ChartSelectionPill(
                            label = detailDateFormatter.format(Date(activeSelectedPoint.timestampMillis)),
                            valueText = "${FinanceFormatters.formatCompactRate(activeSelectedPoint.value)} ₺",
                            accent = lineColor
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOutMap,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEn) {
                                    "Pinch to zoom smoothly (6h ↔ 3y) • Drag 2 fingers to pan"
                                } else {
                                    "İki parmakla akıcı yakınlaştır/kaydır (6sa ↔ 3y) • Dokun: detay"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }

                    // Continuous 60fps zoom & pan canvas (keyed ONLY on quote.code so gestures NEVER cancel!)
                    val axis = remember(rawMin, rawMax) {
                        computeNiceScale(rawMin, rawMax, forceZeroMin = false, intervals = 3)
                    }
                    val yRange = (axis.max - axis.min).takeIf { it > 1e-6 } ?: 1.0
                    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
                    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                            .pointerInput(quote.code) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount == 0) break
                                        if (pressedCount >= 2) {
                                            val zoom = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            val centroid = event.calculateCentroid(useCurrent = true)
                                            event.changes.forEach { it.consume() }

                                            val prevSpan = visibleSpanHours
                                            val nextSpan = (prevSpan / zoom.coerceIn(0.65f, 1.55f))
                                                .coerceIn(MIN_SPAN_HOURS, MAX_SPAN_HOURS)

                                            // Anchor zoom smoothly around the user's fingers centroid!
                                            val plotWidthPx = (size.width - 50.dp.toPx()).coerceAtLeast(1f)
                                            val fingerFrac = ((centroid.x - 50.dp.toPx()) / plotWidthPx).coerceIn(0f, 1f)
                                            val panDeltaHours = -(pan.x / plotWidthPx) * nextSpan
                                            val rightWeight = 1f - fingerFrac
                                            val zoomShiftHours = (prevSpan - nextSpan) * rightWeight

                                            visibleSpanHours = nextSpan
                                            scope.launch { visibleSpanAnim.snapTo(nextSpan) }

                                            // Smooth horizontal pan back/forward inside loaded history
                                            panBackHours = (panBackHours + panDeltaHours - zoomShiftHours)
                                                .coerceAtLeast(0f)

                                            // Gentle haptic click when crossing a major tier boundary
                                            val tier = closestRangeForHours(nextSpan)
                                            if (tier != lastHapticRange) {
                                                lastHapticRange = tier
                                                AppHaptics.tick(view)
                                            }
                                        }
                                    }
                                }
                            }
                            .testTag("market_chart_zoom_area"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = 44.dp)
                                .padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            axis.ticks.forEach { tick ->
                                Text(
                                    text = FinanceFormatters.formatCompactRate(tick),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.End
                                )
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(winStartMs, winEndMs) {
                                    detectTapGestures { offset ->
                                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val targetTs = winStartMs + (frac * (winEndMs - winStartMs)).toLong()
                                        selectedTimestamp = if (selectedTimestamp != null && abs(selectedTimestamp!! - targetTs) < (winEndMs - winStartMs) * 0.04) {
                                            null
                                        } else {
                                            targetTs
                                        }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val topPad = 8.dp.toPx()
                            val bottomPad = 8.dp.toPx()
                            val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                            axis.ticks.forEachIndexed { idx, _ ->
                                val frac = idx.toFloat() / (axis.ticks.size - 1).coerceAtLeast(1)
                                val y = topPad + frac * plotH
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }

                            val spanMs = (winEndMs - winStartMs).coerceAtLeast(1L).toDouble()
                            val coords = visiblePoints.map { pt ->
                                val xFrac = ((pt.timestampMillis - winStartMs) / spanMs).toFloat().coerceIn(0f, 1f)
                                val normY = ((pt.value - axis.min) / yRange).toFloat().coerceIn(0f, 1f)
                                Offset(xFrac * w, topPad + (1f - normY) * plotH)
                            }
                            if (coords.size < 2) return@Canvas

                            // Silky smooth cubic Bezier curve
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 0 until coords.lastIndex) {
                                    val p0 = coords[i]
                                    val p1 = coords[i + 1]
                                    val midX = (p0.x + p1.x) * 0.5f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, h - bottomPad)
                                lineTo(coords.first().x, h - bottomPad)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Selected point vertical crosshair & glow
                            activeSelectedPoint?.let { selPt ->
                                val sx = (((selPt.timestampMillis - winStartMs) / spanMs).toFloat().coerceIn(0f, 1f)) * w
                                val sy = topPad + (1f - ((selPt.value - axis.min) / yRange).toFloat().coerceIn(0f, 1f)) * plotH
                                drawLine(
                                    color = lineColor.copy(alpha = 0.5f),
                                    start = Offset(sx, topPad),
                                    end = Offset(sx, h - bottomPad),
                                    strokeWidth = 1.3.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                                drawCircle(color = lineColor.copy(alpha = 0.26f), radius = 8.dp.toPx(), center = Offset(sx, sy))
                                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(sx, sy))
                            }

                            // Crisp live endpoint dot
                            drawCircle(color = lineColor.copy(alpha = 0.24f), radius = 6.dp.toPx(), center = coords.last())
                            drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = coords.last())
                        }
                    }

                    // Dynamic X-axis time labels (start / mid / end)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 50.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val midMs = (winStartMs + winEndMs) / 2L
                        Text(labelFormatter.format(Date(winStartMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(labelFormatter.format(Date(midMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(labelFormatter.format(Date(winEndMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(Modifier.height(2.dp))

                    // Timeframe quick-select pills with smooth animated zooming!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarketChartRange.entries.forEach { rangeOption ->
                            val isSelected = rangeOption == nearestRange
                            Surface(
                                onClick = {
                                    AppHaptics.tick(view)
                                    lastHapticRange = rangeOption
                                    panBackHours = 0f
                                    scope.launch {
                                        visibleSpanAnim.animateTo(
                                            targetValue = rangeOption.durationHours.toFloat(),
                                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) lineColor else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) lineColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("market_range_${rangeOption.key}")
                            ) {
                                Text(
                                    text = rangeOption.shortLabel(isEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Window Low" else "Görünür En Düşük",
                        value = "${FinanceFormatters.formatCompactRate(rawMin)} ₺",
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Window High" else "Görünür En Yüksek",
                        value = "${FinanceFormatters.formatCompactRate(rawMax)} ₺",
                        accent = lineColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Average" else "Ortalama",
                        value = "${FinanceFormatters.formatCompactRate(avgVal)} ₺",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Period Change" else "Dönem Değişimi",
                        value = "${if (pctDelta >= 0) "+" else ""}${"%.2f".format(pctDelta)}%",
                        accent = if (pctDelta >= 0) IncomeGreen else ExpenseRed,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (quote.buyPriceTry > 0.0) {
                    val spreadPct = ((quote.priceTry - quote.buyPriceTry) / quote.buyPriceTry) * 100.0
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChartStatMetricCard(
                            label = if (isEn) "Live Buy" else "Anlık Alış",
                            value = FinanceFormatters.formatMoney(quote.buyPriceTry),
                            accent = IncomeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        ChartStatMetricCard(
                            label = if (isEn) "Spread" else "Alış/Satış Makası",
                            value = "${"%.2f".format(spreadPct)}%",
                            accent = WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        )
    }
}

private fun closestRangeForHours(hours: Float): MarketChartRange {
    val logH = ln(hours.coerceAtLeast(1f).toDouble())
    return MarketChartRange.entries.minByOrNull { abs(ln(it.durationHours.toDouble()) - logH) }
        ?: MarketChartRange.W1
}

private fun formatContinuousSpan(hours: Float, isEn: Boolean): String = when {
    hours < 23.5f -> {
        val h = hours.roundToInt().coerceAtLeast(1)
        if (isEn) "Last ${h}h" else "Son $h Saat"
    }
    hours < 336f -> { // up to 14 days
        val d = hours / 24f
        val text = if (abs(d - d.roundToInt()) < 0.15f) d.roundToInt().toString() else "%.1f".format(d)
        if (isEn) "Last $text Days" else "Son $text Gün"
    }
    hours < 1080f -> { // up to ~45 days
        val w = hours / (24f * 7f)
        val text = if (abs(w - w.roundToInt()) < 0.15f) w.roundToInt().toString() else "%.1f".format(w)
        if (isEn) "Last $text Weeks" else "Son $text Hafta"
    }
    hours < 8200f -> { // up to ~11.2 months
        val m = hours / (24f * 30.4f)
        val text = if (abs(m - m.roundToInt()) < 0.15f) m.roundToInt().toString() else "%.1f".format(m)
        if (isEn) "Last $text Months" else "Son $text Ay"
    }
    else -> {
        val y = hours / (24f * 365.25f)
        val text = if (abs(y - y.roundToInt()) < 0.15f) y.roundToInt().toString() else "%.1f".format(y)
        if (isEn) "Last $text Years" else "Son $text Yıl"
    }
}

private fun sliceAndInterpolateWindow(
    master: List<MarketHistoryPoint>,
    winStartMs: Long,
    winEndMs: Long,
    fallbackPrice: Double
): List<MarketHistoryPoint> {
    if (master.size < 2) {
        return listOf(
            MarketHistoryPoint(winStartMs, fallbackPrice),
            MarketHistoryPoint(winEndMs, fallbackPrice)
        )
    }

    fun valueAt(targetTs: Long): Double {
        if (targetTs <= master.first().timestampMillis) return master.first().value
        if (targetTs >= master.last().timestampMillis) return master.last().value
        var lo = 0
        var hi = master.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val mt = master[mid].timestampMillis
            when {
                mt < targetTs -> lo = mid + 1
                mt > targetTs -> hi = mid - 1
                else -> return master[mid].value
            }
        }
        val left = master[(lo - 1).coerceIn(0, master.lastIndex)]
        val right = master[lo.coerceIn(0, master.lastIndex)]
        val dt = (right.timestampMillis - left.timestampMillis).coerceAtLeast(1L).toDouble()
        val t = ((targetTs - left.timestampMillis) / dt).coerceIn(0.0, 1.0)
        return left.value + (right.value - left.value) * t
    }

    val inside = master.filter { it.timestampMillis in (winStartMs + 1) until winEndMs }
    val out = ArrayList<MarketHistoryPoint>(inside.size + 4)
    out.add(MarketHistoryPoint(winStartMs, valueAt(winStartMs)))
    out.addAll(inside)
    out.add(MarketHistoryPoint(winEndMs, valueAt(winEndMs)))

    // If deeply zoomed into sparse daily history, smoothly subdivide so the curve feels fluid
    if (out.size < 18) {
        val dense = ArrayList<MarketHistoryPoint>(22)
        val steps = 20
        val span = (winEndMs - winStartMs).coerceAtLeast(1L)
        for (i in 0..steps) {
            val ts = winStartMs + (span * i) / steps
            dense.add(MarketHistoryPoint(ts, valueAt(ts)))
        }
        return dense
    }

    return out
}

private fun mergeAndSortSeries(
    fetched: List<MarketHistoryPoint>,
    livePrice: Double,
    nowMillis: Long
): List<MarketHistoryPoint> {
    val clean = fetched.filter { it.value.isFinite() && it.value > 0.0 }.sortedBy { it.timestampMillis }.toMutableList()
    if (livePrice > 0.0 && (clean.isEmpty() || nowMillis - clean.last().timestampMillis > 180_000L)) {
        clean.add(MarketHistoryPoint(nowMillis, livePrice))
    }
    return clean
}

/**
 * Generates an instant anchored multi-resolution baseline so pinch-zoom starts smoothly
 * on frame 0 before network history finishes loading.
 */
private fun buildInstantBaselineSeries(quote: MarketQuote, nowMillis: Long): List<MarketHistoryPoint> {
    val live = quote.priceTry.takeIf { it > 0.0 } ?: 1.0
    val seed = quote.code.hashCode().toDouble()
    val dir = if (quote.changePercent >= 0.0) 1.0 else -1.0
    val out = ArrayList<MarketHistoryPoint>(90)

    // Coarse 3-year tail (monthly) -> 30-day mid -> 7-day weekly -> hourly tail
    val threeYearsMs = (MAX_SPAN_HOURS * HOUR_MS).toLong()
    val weekMs = (168f * HOUR_MS).toLong()
    val weeklySeries = quote.weeklySeries.takeIf { it.size >= 2 }

    // 1. 3 years down to 7 days
    val coarseCount = 48
    for (i in 0 until coarseCount) {
        val frac = i.toDouble() / coarseCount
        val ts = nowMillis - threeYearsMs + (frac * (threeYearsMs - weekMs)).toLong()
        val drift = (1.0 - frac) * 0.22 * dir
        val wave = sin(i * 0.55 + seed) * 0.045 + sin(i * 0.22 - seed * 0.4) * 0.03
        val v = (live * (1.0 - drift + wave)).coerceAtLeast(live * 0.35)
        out.add(MarketHistoryPoint(ts, v))
    }

    // 2. Last 7 days anchored directly to live weeklySeries if available
    if (weeklySeries != null) {
        val step = weekMs / (weeklySeries.size - 1).coerceAtLeast(1)
        weeklySeries.forEachIndexed { idx, v ->
            out.add(MarketHistoryPoint(nowMillis - weekMs + idx * step, v))
        }
    } else {
        out.add(MarketHistoryPoint(nowMillis, live))
    }

    return out.sortedBy { it.timestampMillis }
}
