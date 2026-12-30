package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Custom metallic bullion/coin & currency emblems for top ticker pills, filter list, and detail popups.
 */
@Composable
fun MarketAssetIcon(
    code: String,
    shortSymbol: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    val upper = code.uppercase()
    val isGold = upper in setOf(
        "GRAM_ALTIN", "CEYREK_ALTIN", "YARIM_ALTIN", "TAM_ALTIN", "CUMHURIYET_ALTIN"
    )
    val isSilver = upper == "GUMUS"
    val isOil = upper == "BRENT"
    val isCrypto = upper == "BTC" || upper == "ETH"

    val goldLight = Color(0xFFFFF3B0)
    val goldMid = Color(0xFFF59E0B)
    val goldDeep = Color(0xFFB45309)
    val goldRim = Color(0xFF78350F)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when {
            upper == "GRAM_ALTIN" -> {
                // Chamfered 24K Gold Bullion Bar
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val barPath = Path().apply {
                        moveTo(w * 0.16f, h * 0.20f)
                        lineTo(w * 0.84f, h * 0.20f)
                        lineTo(w * 0.94f, h * 0.80f)
                        lineTo(w * 0.06f, h * 0.80f)
                        close()
                    }
                    drawPath(
                        path = barPath,
                        brush = Brush.linearGradient(
                            colors = listOf(goldLight, goldMid, goldDeep),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                    drawPath(
                        path = barPath,
                        color = goldRim.copy(alpha = 0.7f),
                        style = Stroke(width = (w * 0.07f).coerceAtLeast(1.2f))
                    )
                    // Inner ingot bevel & diagonal sheen
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f),
                        start = Offset(w * 0.22f, h * 0.30f),
                        end = Offset(w * 0.52f, h * 0.30f),
                        strokeWidth = (w * 0.08f).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = "G",
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF451A03)
                )
            }

            isGold -> {
                // Distinct Gold Coins for Çeyrek / Yarım / Tam / Cumhuriyet
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val center = Offset(w / 2f, h / 2f)
                    val radius = (minOf(w, h) / 2f) * if (upper == "YARIM_ALTIN" || upper == "TAM_ALTIN" || upper == "CUMHURIYET_ALTIN") 0.86f else 0.90f

                    // Top coin loop (kulp) for Turkish ziynet/republic coins
                    if (upper != "GRAM_ALTIN") {
                        drawCircle(
                            color = goldDeep,
                            radius = radius * 0.19f,
                            center = Offset(w / 2f, h * 0.11f),
                            style = Stroke(width = (w * 0.08f).coerceAtLeast(1.2f))
                        )
                    }

                    // Main metallic coin body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(goldLight, goldMid, goldDeep),
                            center = Offset(w * 0.35f, h * 0.35f),
                            radius = radius * 1.4f
                        ),
                        radius = radius,
                        center = Offset(w / 2f, h * 0.54f)
                    )

                    // Outer serrated/double ring
                    drawCircle(
                        color = goldRim.copy(alpha = 0.75f),
                        radius = radius,
                        center = Offset(w / 2f, h * 0.54f),
                        style = Stroke(width = (w * 0.07f).coerceAtLeast(1.1f))
                    )
                    if (upper == "TAM_ALTIN" || upper == "CUMHURIYET_ALTIN") {
                        drawCircle(
                            color = goldLight.copy(alpha = 0.8f),
                            radius = radius * 0.76f,
                            center = Offset(w / 2f, h * 0.54f),
                            style = Stroke(width = (w * 0.055f).coerceAtLeast(1f))
                        )
                    }

                    // Quarter / Half visual segment accent
                    if (upper == "CEYREK_ALTIN") {
                        drawArc(
                            color = Color.White.copy(alpha = 0.55f),
                            startAngle = -90f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = Offset(w / 2f - radius * 0.72f, h * 0.54f - radius * 0.72f),
                            size = Size(radius * 1.44f, radius * 1.44f)
                        )
                    } else if (upper == "YARIM_ALTIN") {
                        drawArc(
                            color = Color.White.copy(alpha = 0.45f),
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(w / 2f - radius * 0.72f, h * 0.54f - radius * 0.72f),
                            size = Size(radius * 1.44f, radius * 1.44f)
                        )
                    }
                }
                val glyph = when (upper) {
                    "CEYREK_ALTIN" -> "Ç"
                    "YARIM_ALTIN" -> "Y"
                    "TAM_ALTIN" -> "T"
                    "CUMHURIYET_ALTIN" -> "C"
                    else -> "A"
                }
                Text(
                    text = glyph,
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF451A03)
                )
            }

            isSilver -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569))
                        ),
                        topLeft = Offset(w * 0.08f, h * 0.22f),
                        size = Size(w * 0.84f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                }
                Text(
                    text = "Ag",
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
            }

            isCrypto -> {
                val coinColor = if (upper == "BTC") Color(0xFFF7931A) else Color(0xFF627EEA)
                val glyphSp = (size.value * 0.54f).sp
                Canvas(modifier = Modifier.size(size)) {
                    drawCircle(color = coinColor.copy(alpha = 0.20f))
                    drawCircle(
                        color = coinColor,
                        style = Stroke(width = (this.size.width * 0.08f).coerceAtLeast(1.2f))
                    )
                }
                Text(
                    text = shortSymbol,
                    style = LocalTextStyle.current.copy(
                        fontSize = glyphSp,
                        lineHeight = glyphSp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    color = coinColor
                )
            }

            isOil -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val drop = Path().apply {
                        moveTo(w * 0.5f, h * 0.1f)
                        cubicTo(w * 0.86f, h * 0.52f, w * 0.82f, h * 0.90f, w * 0.5f, h * 0.90f)
                        cubicTo(w * 0.18f, h * 0.90f, w * 0.14f, h * 0.52f, w * 0.5f, h * 0.1f)
                        close()
                    }
                    drawPath(
                        path = drop,
                        brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A)))
                    )
                }
            }

            else -> {
                // Clean centered currency coin badge (₺, $, €, £, etc.)
                val (badgeBg, badgeBorder, badgeInk) = when (upper) {
                    "TRY", "TL" -> Triple(
                        Color(0xFFDC2626).copy(alpha = 0.16f),
                        Color(0xFFDC2626).copy(alpha = 0.45f),
                        Color(0xFFEF4444)
                    )
                    "USD" -> Triple(
                        Color(0xFF16A34A).copy(alpha = 0.16f),
                        Color(0xFF16A34A).copy(alpha = 0.45f),
                        Color(0xFF22C55E)
                    )
                    "EUR" -> Triple(
                        Color(0xFF2563EB).copy(alpha = 0.16f),
                        Color(0xFF2563EB).copy(alpha = 0.45f),
                        Color(0xFF3B82F6)
                    )
                    "GBP" -> Triple(
                        Color(0xFF7C3AED).copy(alpha = 0.16f),
                        Color(0xFF7C3AED).copy(alpha = 0.45f),
                        Color(0xFFA78BFA)
                    )
                    else -> Triple(
                        primaryColor.copy(alpha = 0.14f),
                        surfaceVariant.copy(alpha = 0.55f),
                        onSurface
                    )
                }
                Canvas(modifier = Modifier.size(size)) {
                    drawCircle(color = badgeBg)
                    drawCircle(
                        color = badgeBorder,
                        style = Stroke(width = (this.size.width * 0.07f).coerceAtLeast(1f))
                    )
                }
                val label = when {
                    upper == "TRY" || upper == "TL" -> "₺"
                    upper == "USD" -> "$"
                    upper == "EUR" -> "€"
                    upper == "GBP" -> "£"
                    shortSymbol.length <= 2 -> shortSymbol
                    else -> upper.take(2)
                }
                val glyphSp = (size.value * if (label.length == 1) 0.60f else 0.40f).sp
                Text(
                    text = label,
                    style = LocalTextStyle.current.copy(
                        fontSize = glyphSp,
                        lineHeight = glyphSp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    color = badgeInk
                )
            }
        }
    }
}
