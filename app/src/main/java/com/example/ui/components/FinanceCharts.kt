package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

internal data class NiceAxisScale(
    val min: Double,
    val max: Double,
    val ticks: List<Double> // Ordered from top (max) to bottom (min)
)

internal fun computeNiceScale(
    rawMin: Double,
    rawMax: Double,
    forceZeroMin: Boolean,
    intervals: Int = 3
): NiceAxisScale {
    val safeIntervals = intervals.coerceAtLeast(1)
    var minV = if (forceZeroMin) 0.0 else rawMin
    var maxV = rawMax

    if (!minV.isFinite()) minV = 0.0
    if (!maxV.isFinite()) maxV = 1.0

    if (abs(maxV - minV) < 1e-6) {
        if (forceZeroMin) {
            maxV = if (maxV > 0.0) maxV * 1.25 else 10.0
        } else {
            val pad = (abs(maxV) * 0.05).coerceAtLeast(0.5)
            minV = (minV - pad).coerceAtLeast(0.0)
            maxV += pad
        }
    }

    val span = (maxV - minV).coerceAtLeast(1e-6)
    val roughStep = span / safeIntervals
    val mag = 10.0.pow(floor(log10(roughStep)))
    val normalized = roughStep / mag
    val niceNormalized = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    val step = niceNormalized * mag

    val niceMin = if (forceZeroMin) 0.0 else (floor(minV / step) * step).coerceAtLeast(0.0)
    val niceMax = ceil(maxV / step) * step
    val finalMax = if (niceMax <= niceMin) niceMin + step * safeIntervals else niceMax
    val actualStep = (finalMax - niceMin) / safeIntervals
    val ticks = (safeIntervals downTo 0).map { i -> niceMin + i * actualStep }
    return NiceAxisScale(min = niceMin, max = finalMax, ticks = ticks)
}

private fun formatCompactAxisNumber(value: Double): String {
    val absV = abs(value)
    val tr = Locale("tr", "TR")
    return when {
        absV >= 1_000_000.0 -> "${String.format(tr, "%.1f", value / 1_000_000.0).removeSuffix(",0")}M"
        absV >= 100_000.0 -> "${String.format(tr, "%.0f", value / 1_000.0)}b"
        absV >= 10_000.0 -> "${String.format(tr, "%.1f", value / 1_000.0).removeSuffix(",0")}b"
        absV >= 1_000.0 -> String.format(tr, "%,.0f", value)
        absV >= 100.0 -> {
            val rounded = String.format(tr, "%.1f", value)
            if (rounded.endsWith(",0")) rounded.dropLast(2) else rounded
        }
        absV >= 10.0 -> {
            val rounded = String.format(tr, "%.1f", value)
            if (rounded.endsWith(",0")) rounded.dropLast(2) else rounded
        }
        absV == 0.0 -> "0"
        absV >= 1.0 -> {
            val rounded = String.format(tr, "%.1f", value)
            if (rounded.endsWith(",0")) rounded.dropLast(2) else rounded
        }
        else -> String.format(tr, "%.2f", value)
    }
}

private fun formatPointLabelNumber(value: Double): String {
    val absV = abs(value)
    val tr = Locale("tr", "TR")
    return when {
        absV >= 1_000_000.0 -> "${String.format(tr, "%.1f", value / 1_000_000.0).removeSuffix(",0")}M"
        absV >= 10_000.0 -> "${String.format(tr, "%.1f", value / 1_000.0).removeSuffix(",0")}b"
        absV >= 1_000.0 -> String.format(tr, "%,.0f", value)
        absV >= 100.0 -> String.format(tr, "%.0f", value)
        absV >= 1.0 -> {
            val r = String.format(tr, "%.1f", value)
            if (r.endsWith(",0")) r.dropLast(2) else r
        }
        absV == 0.0 -> "0"
        else -> String.format(tr, "%.2f", value)
    }
}

private fun formatChartValueWithUnit(value: Double, unitSuffix: String): String {
    val cleanUnit = unitSuffix.trim()
    return when {
        cleanUnit == "₺" || cleanUnit.equals("TL", ignoreCase = true) -> FinanceFormatters.formatMoney(value)
        cleanUnit.isNotEmpty() -> {
            val tr = Locale("tr", "TR")
            val formatted = if (abs(value) >= 1000.0) {
                String.format(tr, "%,.1f", value).removeSuffix(",0")
            } else {
                String.format(tr, "%.1f", value).removeSuffix(",0")
            }
            "$formatted $cleanUnit"
        }
        else -> {
            val tr = Locale("tr", "TR")
            if (abs(value) >= 100.0) String.format(tr, "%,.0f", value)
            else String.format(tr, "%.2f", value).removeSuffix(",00")
        }
    }
}

@Composable
internal fun ChartSelectionPill(
    label: String,
    valueText: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Text(
            text = "$label • $valueText",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ChartRangeHeaderRow(
    minLabel: String,
    maxLabel: String,
    selectedPill: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedPill != null) {
            selectedPill()
        } else {
            Text(
                text = "Min: $minLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Maks: $maxLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WeeklyLineChart(
    values: List<Double>,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    chartHeight: Dp = 92.dp,
    unitSuffix: String = "₺",
    expandable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeValues = if (values.size >= 2) values else listOf(values.firstOrNull() ?: 1.0, values.firstOrNull() ?: 1.0)
    val rawMin = safeValues.minOrNull() ?: 0.0
    val rawMax = safeValues.maxOrNull() ?: 1.0
    val axis = remember(rawMin, rawMax) { computeNiceScale(rawMin, rawMax, forceZeroMin = false, intervals = 2) }
    val range = (axis.max - axis.min).takeIf { it > 1e-6 } ?: 1.0
    var selectedIdx by remember(values) { mutableStateOf<Int?>(null) }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val isEn = LocalAppLanguage.current == AppLanguage.EN

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier)
    ) {
        val activeIdx = selectedIdx?.coerceIn(0, safeValues.lastIndex)
        if (expandable || activeIdx != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (activeIdx != null) {
                        ChartSelectionPill(
                            label = if (isEn) "Point ${activeIdx + 1}/${safeValues.size}" else "Nokta ${activeIdx + 1}/${safeValues.size}",
                            valueText = "${FinanceFormatters.formatCompactRate(safeValues[activeIdx])} $unitSuffix",
                            accent = lineColor
                        )
                    }
                }
                if (expandable) {
                    ChartExpandIconButton(onClick = { expanded = true }, tint = lineColor)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-axis labels (top / mid / bottom)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 38.dp)
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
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
                    .pointerInput(safeValues) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (safeValues.size - 1))
                                .let { kotlin.math.round(it).toInt() }
                                .coerceIn(0, safeValues.lastIndex)
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 6.dp.toPx()
                val bottomPad = 6.dp.toPx()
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

                val stepX = w / (safeValues.size - 1).coerceAtLeast(1)
                val points = safeValues.mapIndexed { idx, v ->
                    val x = idx * stepX
                    val normY = ((v - axis.min) / range).toFloat().coerceIn(0f, 1f)
                    val y = topPad + (1f - normY) * plotH
                    Offset(x, y)
                }

                val fillPath = Path().apply {
                    moveTo(points.first().x, h - bottomPad)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, h - bottomPad)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                points.forEachIndexed { idx, pt ->
                    val isSel = activeIdx == idx
                    if (isSel) {
                        drawLine(
                            color = lineColor.copy(alpha = 0.45f),
                            start = Offset(pt.x, topPad),
                            end = Offset(pt.x, h - bottomPad),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = dashEffect
                        )
                        drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = pt)
                    }
                    drawCircle(
                        color = lineColor,
                        radius = if (isSel) 4.dp.toPx() else 2.8.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${if (isEn) "Low" else "En Düşük"}: ${FinanceFormatters.formatCompactRate(rawMin)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${if (isEn) "High" else "En Yüksek"}: ${FinanceFormatters.formatCompactRate(rawMax)} $unitSuffix",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (expandable && expanded) {
        val avgVal = safeValues.average()
        val firstVal = safeValues.first()
        val lastVal = safeValues.last()
        val pctDelta = if (abs(firstVal) > 1e-6) ((lastVal - firstVal) / firstVal) * 100.0 else 0.0
        ExpandableChartModal(
            originBounds = chartBounds,
            title = if (isEn) "Trend Detail" else "Trend Grafiği Detayı",
            subtitle = if (isEn) "${safeValues.size} data points" else "${safeValues.size} veri noktası",
            accentColor = lineColor,
            onDismiss = { expanded = false },
            chartContent = {
                WeeklyLineChart(
                    values = values,
                    lineColor = lineColor,
                    chartHeight = 220.dp,
                    unitSuffix = unitSuffix,
                    expandable = false
                )
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Low" else "En Düşük",
                        value = "${FinanceFormatters.formatCompactRate(rawMin)} $unitSuffix",
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "High" else "En Yüksek",
                        value = "${FinanceFormatters.formatCompactRate(rawMax)} $unitSuffix",
                        accent = lineColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Average" else "Ortalama",
                        value = "${FinanceFormatters.formatCompactRate(avgVal)} $unitSuffix",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Change" else "Değişim",
                        value = "${if (pctDelta >= 0) "+" else ""}${"%.2f".format(pctDelta)}%",
                        accent = if (pctDelta >= 0) IncomeGreen else ExpenseRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        )
    }
}

data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun CategoryDonutChart(
    slices: List<ChartSlice>,
    centerTitle: String,
    centerValue: String,
    expandable: Boolean = true,
    donutSize: Dp = 136.dp,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val total = slices.sumOf { it.value }.coerceAtLeast(0.01)
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        GoldAccent,
        InfoBlue,
        ExpenseRed,
        WarningAmber,
        IncomeGreen,
        Color(0xFF7C3AED),
        Color(0xFF0D9488)
    )
    val coloredSlices = slices.mapIndexed { idx, s ->
        if (s.color == Color.Unspecified) s.copy(color = palette[idx % palette.size]) else s
    }
    val sweepAnim = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier)
    ) {
        if (expandable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartExpandIconButton(onClick = { expanded = true })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(donutSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(donutSize - 6.dp)) {
                    val strokeWidth = (donutSize * 0.16f).toPx()
                    var startAngle = -90f
                    val progress = sweepAnim.value.coerceIn(0f, 1f)
                    coloredSlices.forEach { slice ->
                        val sweep = ((slice.value / total) * 360.0).toFloat() * progress
                        if (sweep > 0.5f) {
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = centerTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = centerValue,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                coloredSlices.take(6).forEach { slice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "%${((slice.value / total) * 100).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (expandable && expanded) {
        val sortedSlices = coloredSlices.sortedByDescending { it.value }
        ExpandableChartModal(
            originBounds = chartBounds,
            title = centerTitle.ifBlank { if (isEn) "Distribution Detail" else "Dağılım Detayı" },
            subtitle = "$centerValue • ${sortedSlices.size} ${if (isEn) "categories" else "kategori"}",
            accentColor = sortedSlices.firstOrNull()?.color ?: MaterialTheme.colorScheme.primary,
            onDismiss = { expanded = false },
            chartContent = {
                CategoryDonutChart(
                    slices = slices,
                    centerTitle = centerTitle,
                    centerValue = centerValue,
                    expandable = false,
                    donutSize = 180.dp
                )
            },
            detailsContent = {
                val maxVal = sortedSlices.maxOfOrNull { it.value }?.coerceAtLeast(0.01) ?: 0.01
                sortedSlices.forEach { slice ->
                    val pct = (slice.value / total) * 100.0
                    ChartDetailProgressRow(
                        label = slice.label,
                        valueText = FinanceFormatters.formatMoney(slice.value),
                        secondaryText = "%${"%.1f".format(pct)}",
                        fraction = (slice.value / maxVal).toFloat(),
                        color = slice.color
                    )
                }
            }
        )
    }
}

@Composable
fun DualBarComparisonChart(
    items: List<Triple<String, Double, Double>>,
    primaryLabel: String,
    secondaryLabel: String,
    primaryColor: Color = IncomeGreen,
    secondaryColor: Color = ExpenseRed,
    unitSuffix: String = "₺",
    expandable: Boolean = true,
    chartHeight: Dp = 150.dp,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val rawMax = items.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(1.0) ?: 1.0
    val axis = remember(rawMax) { computeNiceScale(0.0, rawMax, forceZeroMin = true, intervals = 3) }
    val barAnim = remember(items) { Animatable(0f) }
    var selectedIdx by remember(items) { mutableStateOf<Int?>(null) }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(items) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val yAxisWidth = 42.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(primaryColor))
                    Text(primaryLabel, style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(secondaryColor))
                    Text(secondaryLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (expandable) {
                ChartExpandIconButton(onClick = { expanded = true })
            }
        }
        val activeIdx = selectedIdx?.coerceIn(0, items.lastIndex)
        if (activeIdx != null) {
            val (lbl, v1, v2) = items[activeIdx]
            Spacer(Modifier.height(6.dp))
            ChartSelectionPill(
                label = lbl,
                valueText = "${formatChartValueWithUnit(v1, unitSuffix)} / ${formatChartValueWithUnit(v2, unitSuffix)}",
                accent = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp, top = 8.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                axis.ticks.forEach { tick ->
                    Text(
                        text = formatCompactAxisNumber(tick),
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
                    .pointerInput(items) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * items.size)
                                .toInt()
                                .coerceIn(0, items.lastIndex)
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    }
            ) {
                val topPad = 12.dp.toPx()
                val bottomPad = 2.dp.toPx()
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baselineY = size.height - bottomPad
                val axisMax = axis.max.coerceAtLeast(1e-6)

                axis.ticks.forEachIndexed { idx, _ ->
                    val frac = idx.toFloat() / (axis.ticks.size - 1).coerceAtLeast(1)
                    val y = topPad + frac * plotH
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (idx == axis.ticks.lastIndex) null else dashEffect
                    )
                }

                val groupWidth = size.width / items.size.coerceAtLeast(1)
                val barW = (groupWidth * 0.28f).coerceAtMost(22.dp.toPx())
                val progress = barAnim.value.coerceIn(0f, 1f)

                items.forEachIndexed { idx, (_, v1, v2) ->
                    val centerX = idx * groupWidth + groupWidth / 2f
                    val h1 = (((v1 / axisMax) * plotH) * progress).toFloat().coerceAtLeast(3f)
                    val h2 = (((v2 / axisMax) * plotH) * progress).toFloat().coerceAtLeast(3f)
                    val alphaMul = if (activeIdx == null || activeIdx == idx) 1f else 0.45f

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(primaryColor.copy(alpha = alphaMul), primaryColor.copy(alpha = 0.70f * alphaMul))
                        ),
                        topLeft = Offset(centerX - barW - 2.dp.toPx(), baselineY - h1),
                        size = Size(barW, h1),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(secondaryColor.copy(alpha = alphaMul), secondaryColor.copy(alpha = 0.70f * alphaMul))
                        ),
                        topLeft = Offset(centerX + 2.dp.toPx(), baselineY - h2),
                        size = Size(barW, h2),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            items.forEach { (lbl, _, _) ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (expandable && expanded) {
        val totalPrimary = items.sumOf { it.second }
        val totalSecondary = items.sumOf { it.third }
        val netDiff = totalPrimary - totalSecondary
        ExpandableChartModal(
            originBounds = chartBounds,
            title = "$primaryLabel vs $secondaryLabel",
            subtitle = if (isEn) "${items.size} periods" else "${items.size} dönem karşılaştırması",
            accentColor = primaryColor,
            onDismiss = { expanded = false },
            chartContent = {
                DualBarComparisonChart(
                    items = items,
                    primaryLabel = primaryLabel,
                    secondaryLabel = secondaryLabel,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    unitSuffix = unitSuffix,
                    expandable = false,
                    chartHeight = 230.dp
                )
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = primaryLabel,
                        value = formatChartValueWithUnit(totalPrimary, unitSuffix),
                        accent = primaryColor,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = secondaryLabel,
                        value = formatChartValueWithUnit(totalSecondary, unitSuffix),
                        accent = secondaryColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                ChartStatMetricCard(
                    label = if (isEn) "Net Difference" else "Net Fark",
                    value = "${if (netDiff >= 0) "+" else ""}${formatChartValueWithUnit(netDiff, unitSuffix)}",
                    accent = if (netDiff >= 0) primaryColor else secondaryColor,
                    modifier = Modifier.fillMaxWidth()
                )
                items.forEach { (lbl, v1, v2) ->
                    val diff = v1 - v2
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lbl, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$primaryLabel: ${formatChartValueWithUnit(v1, unitSuffix)}  •  $secondaryLabel: ${formatChartValueWithUnit(v2, unitSuffix)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${if (isEn) "Net" else "Fark"}: ${if (diff >= 0) "+" else ""}${formatChartValueWithUnit(diff, unitSuffix)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diff >= 0) primaryColor else secondaryColor
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun CardLimitBar(
    used: Double,
    totalLimit: Double,
    modifier: Modifier = Modifier
) {
    val ratio = if (totalLimit > 0) (used / totalLimit).toFloat().coerceIn(0f, 1f) else 0f
    val barColor = when {
        ratio >= 0.85f -> ExpenseRed
        ratio >= 0.60f -> WarningAmber
        else -> MaterialTheme.colorScheme.primary
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(barColor)
            )
        }
        val isEn = LocalAppLanguage.current == AppLanguage.EN
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${if (isEn) "Used" else "Kullanılan"}: ${FinanceFormatters.formatMoney(used)}",
                style = MaterialTheme.typography.labelSmall,
                color = barColor
            )
            Text(
                text = "${if (isEn) "Available" else "Kalan"}: ${FinanceFormatters.formatMoney((totalLimit - used).coerceAtLeast(0.0))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DebtRateTrendChart(
    rateAtBorrow: Double,
    liveRate: Double,
    isLent: Boolean,
    weeklySeries: List<Double> = emptyList(),
    expandable: Boolean = true,
    chartHeight: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val safeStart = rateAtBorrow.coerceAtLeast(0.0001)
    val safeEnd = liveRate.coerceAtLeast(0.0001)
    val pctChange = ((safeEnd - safeStart) / safeStart) * 100.0
    val isRising = safeEnd > safeStart * 1.0005
    val isFalling = safeEnd < safeStart * 0.9995

    val trendColor = when {
        !isRising && !isFalling -> InfoBlue
        isLent -> if (isRising) IncomeGreen else ExpenseRed
        else -> if (isFalling) IncomeGreen else ExpenseRed
    }

    val series = if (weeklySeries.size >= 3) {
        listOf(safeStart) + weeklySeries.drop(1).dropLast(1).map {
            val ratio = (it / weeklySeries.last().coerceAtLeast(0.0001))
            safeEnd * ratio
        } + listOf(safeEnd)
    } else {
        val mid1 = safeStart + (safeEnd - safeStart) * 0.28
        val mid2 = safeStart + (safeEnd - safeStart) * 0.62
        listOf(safeStart, mid1, mid2, safeEnd)
    }

    val minV = series.minOrNull() ?: safeStart
    val maxV = series.maxOrNull() ?: safeEnd
    val axis = remember(minV, maxV) { computeNiceScale(minV, maxV, forceZeroMin = false, intervals = 2) }
    val range = (axis.max - axis.min).takeIf { it > 1e-6 } ?: (safeEnd * 0.05).coerceAtLeast(1.0)
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f) }

    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                Text(
                    text = if (isEn) {
                        "Initial: ${FinanceFormatters.formatCompactRate(safeStart)}₺ → Live: ${FinanceFormatters.formatCompactRate(safeEnd)}₺"
                    } else {
                        "Alış: ${FinanceFormatters.formatCompactRate(safeStart)}₺ → Güncel: ${FinanceFormatters.formatCompactRate(safeEnd)}₺"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = trendColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${if (pctChange >= 0) "+" else ""}${"%.2f".format(pctChange)}%",
                        color = trendColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (expandable) {
                ChartExpandIconButton(onClick = { expanded = true }, tint = trendColor)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 38.dp)
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = FinanceFormatters.formatCompactRate(axis.max),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = FinanceFormatters.formatCompactRate(axis.min),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(
                    color = gridColor,
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h / 2f),
                    end = Offset(w, h / 2f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                val stepX = w / (series.size - 1).coerceAtLeast(1)
                val pts = series.mapIndexed { idx, v ->
                    val x = idx * stepX
                    val ny = ((v - axis.min) / range).toFloat().coerceIn(0f, 1f)
                    val y = h - (ny * h)
                    Offset(x, y)
                }
                val fillPath = Path().apply {
                    moveTo(pts.first().x, h)
                    pts.forEach { lineTo(it.x, it.y) }
                    lineTo(pts.last().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(trendColor.copy(alpha = 0.25f), Color.Transparent))
                )
                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                }
                drawPath(
                    path = linePath,
                    color = trendColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(color = trendColor, radius = 3.dp.toPx(), center = pts.first())
                drawCircle(color = trendColor, radius = 4.dp.toPx(), center = pts.last())
            }
        }
    }

    if (expandable && expanded) {
        ExpandableChartModal(
            originBounds = chartBounds,
            title = if (isEn) "Exchange Rate Trend" else "Kur Değişim Trendi",
            subtitle = if (isLent) (if (isEn) "Receivable" else "Alacak") else (if (isEn) "Debt" else "Borç"),
            accentColor = trendColor,
            onDismiss = { expanded = false },
            chartContent = {
                DebtRateTrendChart(
                    rateAtBorrow = rateAtBorrow,
                    liveRate = liveRate,
                    isLent = isLent,
                    weeklySeries = weeklySeries,
                    expandable = false,
                    chartHeight = 190.dp
                )
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Initial Rate" else "Alış Kuru",
                        value = "${FinanceFormatters.formatCompactRate(safeStart)} ₺",
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Live Rate" else "Güncel Kur",
                        value = "${FinanceFormatters.formatCompactRate(safeEnd)} ₺",
                        accent = trendColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Range Low" else "En Düşük",
                        value = "${FinanceFormatters.formatCompactRate(minV)} ₺",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Change" else "Değişim",
                        value = "${if (pctChange >= 0) "+" else ""}${"%.2f".format(pctChange)}%",
                        accent = trendColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        )
    }
}

/**
 * Compact bottom-right mini sparkline badge for FX/Commodity debts & investments.
 * Green when rate move is in the user's favor, Red when against the user.
 */
@Composable
fun CompactSparklineChart(
    startRate: Double,
    endRate: Double,
    series: List<Double> = emptyList(),
    isFavorableWhenUp: Boolean,
    modifier: Modifier = Modifier
) {
    val safeStart = startRate.coerceAtLeast(0.0001)
    val safeEnd = endRate.coerceAtLeast(0.0001)
    val pctChange = ((safeEnd - safeStart) / safeStart) * 100.0
    val isRising = safeEnd > safeStart * 1.0005
    val isFalling = safeEnd < safeStart * 0.9995

    val trendColor = when {
        !isRising && !isFalling -> InfoBlue
        isFavorableWhenUp -> if (isRising) IncomeGreen else ExpenseRed
        else -> if (isFalling) IncomeGreen else ExpenseRed
    }

    val pointsData = remember(safeStart, safeEnd, series) {
        if (series.size >= 3) {
            val lastSer = series.last().coerceAtLeast(0.0001)
            listOf(safeStart) + series.drop(1).dropLast(1).map { safeEnd * (it / lastSer) } + listOf(safeEnd)
        } else {
            listOf(
                safeStart,
                safeStart + (safeEnd - safeStart) * 0.35,
                safeStart + (safeEnd - safeStart) * 0.65,
                safeEnd
            )
        }
    }
    val minV = pointsData.minOrNull() ?: safeStart
    val maxV = pointsData.maxOrNull() ?: safeEnd
    val range = (maxV - minV).takeIf { it > 1e-6 } ?: (safeEnd * 0.04).coerceAtLeast(0.5)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = trendColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = "${if (pctChange >= 0) "+" else ""}${"%.1f".format(pctChange)}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = trendColor,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Canvas(
            modifier = Modifier
                .width(56.dp)
                .height(20.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (pointsData.size - 1).coerceAtLeast(1)
            val pts = pointsData.mapIndexed { idx, v ->
                val x = idx * stepX
                val ny = ((v - minV) / range).toFloat().coerceIn(0f, 1f)
                val y = h - (ny * h * 0.72f) - h * 0.14f
                Offset(x, y)
            }
            val fillPath = Path().apply {
                moveTo(pts.first().x, h)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(trendColor.copy(alpha = 0.25f), Color.Transparent))
            )
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            }
            drawPath(
                path = linePath,
                color = trendColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(color = trendColor, radius = 2.6.dp.toPx(), center = pts.last())
        }
    }
}

@Composable
fun LineSeriesChart(
    points: List<Pair<String, Double>>,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    unitSuffix: String = "",
    expandable: Boolean = true,
    chartHeight: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val values = points.map { it.second }
    val isSingle = values.size == 1
    val rawMin = values.minOrNull() ?: 0.0
    val rawMax = values.maxOrNull() ?: 1.0
    val axis = remember(rawMin, rawMax, isSingle) {
        computeNiceScale(
            rawMin = if (isSingle) 0.0 else rawMin,
            rawMax = rawMax,
            forceZeroMin = isSingle || rawMin >= 0.0 && rawMin < rawMax * 0.35,
            intervals = 3
        )
    }
    val range = (axis.max - axis.min).takeIf { it > 1e-6 } ?: 1.0
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val textMeasurer = rememberTextMeasurer()
    val pointLabelStyle = remember(labelTextColor) {
        TextStyle(
            color = labelTextColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    val yAxisWidth = 44.dp
    val maxIdx = remember(values) { values.indices.maxByOrNull { values[it] } ?: 0 }
    val minIdx = remember(values) { values.indices.minByOrNull { values[it] } ?: 0 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier)
    ) {
        val activeIdx = selectedIdx?.coerceIn(0, points.lastIndex)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ChartRangeHeaderRow(
                    minLabel = formatChartValueWithUnit(rawMin, unitSuffix),
                    maxLabel = formatChartValueWithUnit(rawMax, unitSuffix),
                    selectedPill = activeIdx?.let { idx ->
                        {
                            ChartSelectionPill(
                                label = points[idx].first,
                                valueText = formatChartValueWithUnit(points[idx].second, unitSuffix),
                                accent = lineColor
                            )
                        }
                    }
                )
            }
            if (expandable) {
                ChartExpandIconButton(onClick = { expanded = true }, tint = lineColor)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            // Left Y-axis ticks
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp, top = 16.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                axis.ticks.forEach { tick ->
                    Text(
                        text = formatCompactAxisNumber(tick),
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
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (isSingle) {
                                selectedIdx = if (selectedIdx == 0) null else 0
                            } else {
                                val padX = 10.dp.toPx()
                                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                                val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                                val idx = kotlin.math.round(frac * (points.size - 1)).toInt()
                                    .coerceIn(0, points.lastIndex)
                                selectedIdx = if (selectedIdx == idx) null else idx
                            }
                        }
                    }
            ) {
                val padX = 10.dp.toPx()
                val topPad = 20.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val plotW = (size.width - padX * 2).coerceAtLeast(1f)
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baselineY = topPad + plotH

                // Horizontal grid lines matching Y-axis ticks
                axis.ticks.forEachIndexed { idx, _ ->
                    val frac = idx.toFloat() / (axis.ticks.size - 1).coerceAtLeast(1)
                    val y = topPad + frac * plotH
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (idx == axis.ticks.lastIndex) null else dashEffect
                    )
                }

                if (isSingle) {
                    val cx = size.width / 2f
                    val ny = ((values.first() - axis.min) / range).toFloat().coerceIn(0f, 1f)
                    val cy = baselineY - ny * plotH
                    drawCircle(color = lineColor.copy(alpha = 0.22f), radius = 12.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    val lblLayout = textMeasurer.measure(
                        text = formatChartValueWithUnit(values.first(), unitSuffix),
                        style = pointLabelStyle.copy(color = lineColor, fontSize = 10.sp)
                    )
                    drawText(
                        textLayoutResult = lblLayout,
                        topLeft = Offset(
                            (cx - lblLayout.size.width / 2f).coerceIn(0f, size.width - lblLayout.size.width),
                            (cy - lblLayout.size.height - 8.dp.toPx()).coerceAtLeast(0f)
                        )
                    )
                    return@Canvas
                }

                val stepX = plotW / (values.size - 1).coerceAtLeast(1)
                val pts = values.mapIndexed { idx, v ->
                    val x = padX + idx * stepX
                    val ny = ((v - axis.min) / range).toFloat().coerceIn(0f, 1f)
                    val y = baselineY - ny * plotH
                    Offset(x, y)
                }

                val fillPath = Path().apply {
                    moveTo(pts.first().x, baselineY)
                    pts.forEach { lineTo(it.x, it.y) }
                    lineTo(pts.last().x, baselineY)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.24f), Color.Transparent))
                )
                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active vertical guideline
                activeIdx?.let { sel ->
                    val sp = pts[sel]
                    drawLine(
                        color = lineColor.copy(alpha = 0.45f),
                        start = Offset(sp.x, topPad - 4.dp.toPx()),
                        end = Offset(sp.x, baselineY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                // Draw dots & smart non-overlapping point labels
                var lastLabelRight = Float.NEGATIVE_INFINITY
                val showAll = pts.size <= 7
                pts.forEachIndexed { idx, pt ->
                    val isSel = activeIdx == idx
                    val isKey = idx == maxIdx || idx == minIdx || idx == pts.lastIndex || isSel
                    drawCircle(
                        color = lineColor.copy(alpha = if (isSel) 0.34f else 0.20f),
                        radius = if (isSel) 9.dp.toPx() else 5.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isSel) 4.5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )

                    if (showAll || isKey) {
                        val txt = formatPointLabelNumber(values[idx])
                        val measured = textMeasurer.measure(
                            text = txt,
                            style = if (isSel) pointLabelStyle.copy(color = lineColor, fontWeight = FontWeight.Bold)
                            else pointLabelStyle
                        )
                        val idealLeft = (pt.x - measured.size.width / 2f)
                            .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                        if (isSel || idealLeft >= lastLabelRight + 4.dp.toPx()) {
                            val drawY = (pt.y - measured.size.height - 6.dp.toPx()).coerceAtLeast(0f)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(idealLeft, drawY)
                            )
                            lastLabelRight = idealLeft + measured.size.width
                        }
                    }
                }
            }
        }

        val sampledLabels = remember(points) {
            if (points.size <= 6) points
            else {
                val step = (points.size - 1).toFloat() / 5f
                (0..5).map { points[(it * step).toInt().coerceIn(0, points.lastIndex)] }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth, end = 6.dp),
            horizontalArrangement = if (isSingle) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            sampledLabels.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (expandable && expanded) {
        val avgVal = values.average()
        val sumVal = values.sum()
        val denom = rawMax.coerceAtLeast(0.01)
        ExpandableChartModal(
            originBounds = chartBounds,
            title = if (isEn) "Line Chart Detail" else "Çizgi Grafik Detayı",
            subtitle = if (isEn) "${points.size} points" else "${points.size} veri noktası",
            accentColor = lineColor,
            onDismiss = { expanded = false },
            chartContent = {
                LineSeriesChart(
                    points = points,
                    lineColor = lineColor,
                    unitSuffix = unitSuffix,
                    expandable = false,
                    chartHeight = 230.dp
                )
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Min" else "En Düşük",
                        value = formatChartValueWithUnit(rawMin, unitSuffix),
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Max" else "En Yüksek",
                        value = formatChartValueWithUnit(rawMax, unitSuffix),
                        accent = lineColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Average" else "Ortalama",
                        value = formatChartValueWithUnit(avgVal, unitSuffix),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Total" else "Toplam",
                        value = formatChartValueWithUnit(sumVal, unitSuffix),
                        accent = IncomeGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                points.forEachIndexed { idx, (lbl, v) ->
                    val prev = points.getOrNull(idx - 1)?.second
                    val deltaTxt = if (prev != null && abs(prev) > 1e-6) {
                        val pct = ((v - prev) / prev) * 100.0
                        "${if (pct >= 0) "+" else ""}${"%.1f".format(pct)}%"
                    } else null
                    ChartDetailProgressRow(
                        label = lbl,
                        valueText = formatChartValueWithUnit(v, unitSuffix),
                        secondaryText = deltaTxt,
                        fraction = (v / denom).toFloat(),
                        color = lineColor
                    )
                }
            }
        )
    }
}

@Composable
fun SimpleBarChart(
    bars: List<Pair<String, Double>>,
    barColor: Color = MaterialTheme.colorScheme.primary,
    unitSuffix: String = "",
    expandable: Boolean = true,
    chartHeight: Dp = 152.dp,
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) return
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val rawMin = bars.minOfOrNull { it.second } ?: 0.0
    val rawMax = bars.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    val axis = remember(rawMax) { computeNiceScale(0.0, rawMax, forceZeroMin = true, intervals = 3) }
    val anim = remember(bars) { Animatable(0f) }
    var selectedIdx by remember(bars) { mutableStateOf<Int?>(null) }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(bars) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val textMeasurer = rememberTextMeasurer()
    val barValueStyle = remember(labelTextColor) {
        TextStyle(
            color = labelTextColor,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    val yAxisWidth = 44.dp
    val maxIdx = remember(bars) { bars.indices.maxByOrNull { bars[it].second } ?: 0 }
    val minIdx = remember(bars) { bars.indices.minByOrNull { bars[it].second } ?: 0 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier)
    ) {
        val activeIdx = selectedIdx?.coerceIn(0, bars.lastIndex)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ChartRangeHeaderRow(
                    minLabel = formatChartValueWithUnit(rawMin, unitSuffix),
                    maxLabel = formatChartValueWithUnit(rawMax, unitSuffix),
                    selectedPill = activeIdx?.let { idx ->
                        {
                            ChartSelectionPill(
                                label = bars[idx].first,
                                valueText = formatChartValueWithUnit(bars[idx].second, unitSuffix),
                                accent = barColor
                            )
                        }
                    }
                )
            }
            if (expandable) {
                ChartExpandIconButton(onClick = { expanded = true }, tint = barColor)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            // Left Y-axis ticks (rounded, 0 baseline)
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp, top = 16.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                axis.ticks.forEach { tick ->
                    Text(
                        text = formatCompactAxisNumber(tick),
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
                    .pointerInput(bars) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * bars.size)
                                .toInt()
                                .coerceIn(0, bars.lastIndex)
                            selectedIdx = if (selectedIdx == idx) null else idx
                        }
                    }
            ) {
                val topPad = 20.dp.toPx()
                val bottomPad = 2.dp.toPx()
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baselineY = size.height - bottomPad
                val axisMax = axis.max.coerceAtLeast(1e-6)

                axis.ticks.forEachIndexed { idx, _ ->
                    val frac = idx.toFloat() / (axis.ticks.size - 1).coerceAtLeast(1)
                    val y = topPad + frac * plotH
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (idx == axis.ticks.lastIndex) null else dashEffect
                    )
                }

                val groupW = size.width / bars.size.coerceAtLeast(1)
                val barW = (groupW * 0.56f).coerceAtMost(32.dp.toPx())
                val progress = anim.value.coerceIn(0f, 1f)
                var lastLabelRight = Float.NEGATIVE_INFINITY

                bars.forEachIndexed { idx, (_, v) ->
                    val cx = idx * groupW + groupW / 2f
                    val h = (((v / axisMax) * plotH) * progress).toFloat().coerceAtLeast(4f)
                    val topY = baselineY - h
                    val isSel = activeIdx == idx
                    val alphaMul = if (activeIdx == null || isSel) 1f else 0.42f

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                barColor.copy(alpha = alphaMul),
                                barColor.copy(alpha = 0.72f * alphaMul)
                            )
                        ),
                        topLeft = Offset(cx - barW / 2f, topY),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    if (progress >= 0.85f) {
                        val txt = formatPointLabelNumber(v)
                        val measured = textMeasurer.measure(
                            text = txt,
                            style = if (isSel) {
                                barValueStyle.copy(color = barColor, fontWeight = FontWeight.Bold)
                            } else {
                                barValueStyle
                            }
                        )
                        val isKey = idx == maxIdx || idx == minIdx || isSel
                        val idealLeft = (cx - measured.size.width / 2f)
                            .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                        val fits = measured.size.width <= groupW * 1.15f && idealLeft >= lastLabelRight + 2.dp.toPx()
                        if (isSel || (fits && (bars.size <= 12 || isKey))) {
                            val drawY = (topY - measured.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(idealLeft, drawY)
                            )
                            lastLabelRight = idealLeft + measured.size.width
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        val sampledLabels = remember(bars) {
            if (bars.size <= 7) bars
            else {
                val step = (bars.size - 1).toFloat() / 6f
                (0..6).map { bars[(it * step).toInt().coerceIn(0, bars.lastIndex)] }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth),
            horizontalArrangement = if (bars.size == 1) Arrangement.Center else Arrangement.SpaceAround
        ) {
            sampledLabels.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (expandable && expanded) {
        val total = bars.sumOf { it.second }.coerceAtLeast(0.0)
        val avg = if (bars.isNotEmpty()) total / bars.size else 0.0
        val denom = rawMax.coerceAtLeast(0.01)
        ExpandableChartModal(
            originBounds = chartBounds,
            title = if (isEn) "Bar Chart Detail" else "Çubuk Grafik Detayı",
            subtitle = if (isEn) "${bars.size} bars" else "${bars.size} kalem",
            accentColor = barColor,
            onDismiss = { expanded = false },
            chartContent = {
                SimpleBarChart(
                    bars = bars,
                    barColor = barColor,
                    unitSuffix = unitSuffix,
                    expandable = false,
                    chartHeight = 230.dp
                )
            },
            detailsContent = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Total" else "Toplam",
                        value = formatChartValueWithUnit(total, unitSuffix),
                        accent = barColor,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Average" else "Ortalama",
                        value = formatChartValueWithUnit(avg, unitSuffix),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartStatMetricCard(
                        label = if (isEn) "Min" else "En Düşük",
                        value = formatChartValueWithUnit(rawMin, unitSuffix),
                        accent = InfoBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ChartStatMetricCard(
                        label = if (isEn) "Max" else "En Yüksek",
                        value = formatChartValueWithUnit(rawMax, unitSuffix),
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                bars.sortedByDescending { it.second }.forEach { (lbl, v) ->
                    val share = if (total > 0.0) (v / total) * 100.0 else 0.0
                    ChartDetailProgressRow(
                        label = lbl,
                        valueText = formatChartValueWithUnit(v, unitSuffix),
                        secondaryText = if (total > 0.0) "%${"%.1f".format(share)}" else null,
                        fraction = (v / denom).toFloat(),
                        color = barColor
                    )
                }
            }
        )
    }
}

data class PieSliceItem(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
fun InteractiveCategoryPieChart(
    slices: List<PieSliceItem>,
    currencyFormatter: (Double) -> String,
    title: String,
    emptyText: String,
    centerSubtitle: String,
    expandable: Boolean = true,
    expandedLayout: Boolean = false,
    bottomLeftControl: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val palette = listOf(
        Color(0xFF2563EB),
        Color(0xFF16A34A),
        Color(0xFFF97316),
        Color(0xFFE11D48),
        Color(0xFF7C3AED),
        Color(0xFF0D9488),
        Color(0xFFD97706),
        Color(0xFF0284C7),
        Color(0xFFDB2777),
        Color(0xFF4F46E5)
    )
    val positiveSlices = remember(slices) {
        slices.filter { it.amount > 0.0 }
            .sortedByDescending { it.amount }
            .mapIndexed { idx, s -> s.copy(color = if (s.color == Color.Unspecified) palette[idx % palette.size] else s.color) }
    }
    val total = remember(positiveSlices) { positiveSlices.sumOf { it.amount } }
    var selectedIdx by remember(positiveSlices) { mutableStateOf<Int?>(null) }
    var chartBounds by remember { mutableStateOf<Rect?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(positiveSlices) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    val angles = remember(positiveSlices, total) {
        if (total <= 0.0) emptyList()
        else {
            var start = -90f
            positiveSlices.map { s ->
                val sweep = ((s.amount / total) * 360.0).toFloat()
                val pair = start to sweep
                start += sweep
                pair
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandable) Modifier.trackChartBounds { chartBounds = it } else Modifier),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!expandedLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (expandable && positiveSlices.isNotEmpty()) {
                    ChartExpandIconButton(onClick = { expanded = true })
                }
            }
        }

        if (positiveSlices.isEmpty() || total <= 0.0) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            if (!expandedLayout && bottomLeftControl != null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    bottomLeftControl()
                }
            }
        } else if (expandedLayout) {
            // Centered large interactive pie inside expanded modal
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                contentAlignment = Alignment.Center
            ) {
                val activeSlice = selectedIdx?.let { positiveSlices.getOrNull(it) }
                Canvas(
                    modifier = Modifier
                        .size(204.dp)
                        .pointerInput(angles) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                val outer = minOf(size.width, size.height) / 2f
                                val inner = outer * 0.42f
                                if (dist in inner..outer) {
                                    var deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                    if (deg < -90f) deg += 360f
                                    val hit = angles.indexOfFirst { (st, sw) -> deg >= st && deg <= st + sw }
                                    selectedIdx = if (hit >= 0) (if (selectedIdx == hit) null else hit) else null
                                } else {
                                    selectedIdx = null
                                }
                            }
                        }
                ) {
                    val baseStroke = 34.dp.toPx()
                    val anim = sweepProgress.value
                    positiveSlices.forEachIndexed { idx, slice ->
                        val (st, sw) = angles[idx]
                        val isSel = selectedIdx == idx
                        val strokeWidth = if (isSel) baseStroke + 9.dp.toPx() else baseStroke
                        val inset = strokeWidth / 2f + 2.dp.toPx()
                        drawArc(
                            color = if (selectedIdx == null || isSel) slice.color else slice.color.copy(alpha = 0.35f),
                            startAngle = st,
                            sweepAngle = (sw * anim).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 116.dp)
                ) {
                    Text(
                        text = activeSlice?.label ?: centerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = currencyFormatter(activeSlice?.amount ?: total),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (activeSlice != null) {
                        Text(
                            text = "%${"%.1f".format((activeSlice.amount / total) * 100.0)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeSlice.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Compact side-by-side layout: donut chart (+ optional bottom-left control) on the left, zebra-striped legend list on the right
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val donutBoxSize = if (maxWidth >= 320.dp) 156.dp else 140.dp
                val canvasSize = donutBoxSize - 4.dp
                val strokeBase = if (maxWidth >= 320.dp) 24.dp else 21.dp
                val centerMaxW = if (maxWidth >= 320.dp) 92.dp else 82.dp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = if (bottomLeftControl != null) Alignment.Bottom else Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(donutBoxSize),
                            contentAlignment = Alignment.Center
                        ) {
                            val activeSlice = selectedIdx?.let { positiveSlices.getOrNull(it) }
                            Canvas(
                                modifier = Modifier
                                    .size(canvasSize)
                                    .pointerInput(angles) {
                                        detectTapGestures { offset ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val dx = offset.x - cx
                                            val dy = offset.y - cy
                                            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                            val outer = minOf(size.width, size.height) / 2f
                                            val inner = outer * 0.42f
                                            if (dist in inner..outer) {
                                                var deg = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                                if (deg < -90f) deg += 360f
                                                val hit = angles.indexOfFirst { (st, sw) -> deg >= st && deg <= st + sw }
                                                selectedIdx = if (hit >= 0) (if (selectedIdx == hit) null else hit) else null
                                            } else {
                                                selectedIdx = null
                                            }
                                        }
                                    }
                            ) {
                                val baseStroke = strokeBase.toPx()
                                val anim = sweepProgress.value
                                positiveSlices.forEachIndexed { idx, slice ->
                                    val (st, sw) = angles[idx]
                                    val isSel = selectedIdx == idx
                                    val strokeWidth = if (isSel) baseStroke + 6.dp.toPx() else baseStroke
                                    val inset = strokeWidth / 2f + 1.dp.toPx()
                                    drawArc(
                                        color = if (selectedIdx == null || isSel) slice.color else slice.color.copy(alpha = 0.35f),
                                        startAngle = st,
                                        sweepAngle = (sw * anim).coerceAtLeast(0.5f),
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.widthIn(max = centerMaxW)
                            ) {
                                Text(
                                    text = activeSlice?.label ?: centerSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = currencyFormatter(activeSlice?.amount ?: total),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 14.sp),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                if (activeSlice != null) {
                                    Text(
                                        text = "%${"%.0f".format((activeSlice.amount / total) * 100.0)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                        color = activeSlice.color,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (bottomLeftControl != null) {
                            bottomLeftControl()
                        }
                    }

                    // Alternating zebra-toned stacked legend list on the right
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .align(Alignment.CenterVertically),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        positiveSlices.take(7).forEachIndexed { idx, slice ->
                            val isSel = selectedIdx == idx
                            val pct = (slice.amount / total) * 100.0
                            val zebraBg = when {
                                isSel -> slice.color.copy(alpha = 0.18f)
                                idx % 2 == 0 -> MaterialTheme.colorScheme.surfaceContainerLow
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.80f)
                            }
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = zebraBg,
                                border = if (isSel) BorderStroke(1.dp, slice.color.copy(alpha = 0.55f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { selectedIdx = if (isSel) null else idx }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(slice.color)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = slice.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 12.sp),
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "%${"%.0f".format(pct)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = currencyFormatter(slice.amount),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) slice.color else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (positiveSlices.size > 7) {
                            Text(
                                text = if (isEn) "+${positiveSlices.size - 7} more (expand)" else "+${positiveSlices.size - 7} kategori daha (büyüt)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 4.dp, top = 2.dp)
                                    .clickable { expanded = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (expandable && expanded && positiveSlices.isNotEmpty()) {
        ExpandableChartModal(
            originBounds = chartBounds,
            title = title,
            subtitle = "$centerSubtitle: ${currencyFormatter(total)} • ${positiveSlices.size} ${if (isEn) "categories" else "kategori"}",
            accentColor = positiveSlices.first().color,
            onDismiss = { expanded = false },
            chartContent = {
                InteractiveCategoryPieChart(
                    slices = slices,
                    currencyFormatter = currencyFormatter,
                    title = title,
                    emptyText = emptyText,
                    centerSubtitle = centerSubtitle,
                    expandable = false,
                    expandedLayout = true
                )
            },
            detailsContent = {
                val maxAmt = positiveSlices.maxOfOrNull { it.amount }?.coerceAtLeast(0.01) ?: 0.01
                positiveSlices.forEach { slice ->
                    val pct = (slice.amount / total) * 100.0
                    ChartDetailProgressRow(
                        label = slice.label,
                        valueText = currencyFormatter(slice.amount),
                        secondaryText = "%${"%.1f".format(pct)}",
                        fraction = (slice.amount / maxAmt).toFloat(),
                        color = slice.color
                    )
                }
            }
        )
    }
}

