package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class HeroBgTheme(
    val key: String,
    val labelTr: String,
    val labelEn: String,
    val descTr: String,
    val descEn: String
) {
    OCEAN_WAVES(
        "OCEAN_WAVES",
        "Deniz Dalgası",
        "Ocean Waves",
        "Katmanlı hareketli deniz dalgaları ve ışık yansımaları",
        "Layered rolling ocean waves with subtle crest shimmer"
    ),
    FOREST(
        "FOREST",
        "Orman",
        "Forest",
        "Sisli tepeler, salınan çam ağaçları ve ateşböcekleri",
        "Misty hills, swaying pines, and drifting fireflies"
    ),
    AURORA(
        "AURORA",
        "Kuzey Işıkları",
        "Aurora",
        "Gece göğünde süzülen parlak ışık şeritleri",
        "Flowing luminous aurora ribbons across a night sky"
    ),
    STARRY_NIGHT(
        "STARRY_NIGHT",
        "Yıldızlı Gece",
        "Starry Night",
        "Göz kırpan yıldızlar, nebula bulutları ve kayan ışık",
        "Twinkling stars, soft nebula clouds, and subtle shooting glow"
    ),
    GEOMETRIC_FLOW(
        "GEOMETRIC_FLOW",
        "Akışkan Dalga",
        "Fluid Flow",
        "Yumuşak şeritler ve süzülen cam küreler",
        "Silky curved ribbons and calmly drifting translucent orbs"
    ),
    CLASSIC(
        "CLASSIC",
        "Klasik Gradyan",
        "Classic Gradient",
        "Sade ve sabit derin gradyan görünümü",
        "Clean static deep gradient look"
    );

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelTr
    fun desc(isEn: Boolean): String = if (isEn) descEn else descTr

    companion object {
        fun fromKey(key: String?): HeroBgTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OCEAN_WAVES
    }
}

enum class HeroFinancialMood {
    /** Total debt is effectively zero */
    DEBT_FREE_GRAY,
    /** Net balance is negative (in debt overall) */
    DEBT,
    /** Has debt but assets exceed debt (net positive) */
    HEALTHY_POSITIVE
}

fun resolveHeroMood(netBalance: Double, totalDebtTry: Double): HeroFinancialMood = when {
    totalDebtTry <= 0.01 -> HeroFinancialMood.DEBT_FREE_GRAY
    netBalance < 0.0 -> HeroFinancialMood.DEBT
    else -> HeroFinancialMood.HEALTHY_POSITIVE
}

private data class HeroPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val layer1: Color,
    val layer2: Color,
    val layer3: Color,
    val accent: Color
)

private fun resolvePalette(
    theme: HeroBgTheme,
    mood: HeroFinancialMood,
    dynamicByDebt: Boolean
): HeroPalette {
    if (dynamicByDebt) {
        return when (mood) {
            HeroFinancialMood.DEBT -> HeroPalette(
                top = Color(0xFF3A0C18),
                mid = Color(0xFF6B1426),
                bottom = Color(0xFF8F1D32),
                layer1 = Color(0xFFEF4444).copy(alpha = 0.24f),
                layer2 = Color(0xFFF97316).copy(alpha = 0.18f),
                layer3 = Color(0xFFFB7185).copy(alpha = 0.22f),
                accent = Color(0xFFFECACA)
            )
            HeroFinancialMood.HEALTHY_POSITIVE -> HeroPalette(
                top = Color(0xFF062C22),
                mid = Color(0xFF0B513E),
                bottom = Color(0xFF0F7659),
                layer1 = Color(0xFF10B981).copy(alpha = 0.26f),
                layer2 = Color(0xFF34D399).copy(alpha = 0.18f),
                layer3 = Color(0xFF2DD4BF).copy(alpha = 0.20f),
                accent = Color(0xFFA7F3D0)
            )
            HeroFinancialMood.DEBT_FREE_GRAY -> HeroPalette(
                top = Color(0xFF1E242E),
                mid = Color(0xFF333D4D),
                bottom = Color(0xFF475569),
                layer1 = Color(0xFF94A3B8).copy(alpha = 0.24f),
                layer2 = Color(0xFFCBD5E1).copy(alpha = 0.16f),
                layer3 = Color(0xFF64748B).copy(alpha = 0.26f),
                accent = Color(0xFFE2E8F0)
            )
        }
    }

    return when (theme) {
        HeroBgTheme.OCEAN_WAVES -> HeroPalette(
            top = Color(0xFF08203E),
            mid = Color(0xFF0E3E6E),
            bottom = Color(0xFF136099),
            layer1 = Color(0xFF38BDF8).copy(alpha = 0.24f),
            layer2 = Color(0xFF0EA5E9).copy(alpha = 0.19f),
            layer3 = Color(0xFF7DD3FC).copy(alpha = 0.16f),
            accent = Color(0xFFE0F2FE)
        )
        HeroBgTheme.FOREST -> HeroPalette(
            top = Color(0xFF082018),
            mid = Color(0xFF113C2E),
            bottom = Color(0xFF1B5A42),
            layer1 = Color(0xFF10B981).copy(alpha = 0.24f),
            layer2 = Color(0xFF059669).copy(alpha = 0.30f),
            layer3 = Color(0xFF064E3B).copy(alpha = 0.55f),
            accent = Color(0xFFFEF08A)
        )
        HeroBgTheme.AURORA -> HeroPalette(
            top = Color(0xFF09132B),
            mid = Color(0xFF13264D),
            bottom = Color(0xFF1C355E),
            layer1 = Color(0xFF2DD4BF).copy(alpha = 0.28f),
            layer2 = Color(0xFF818CF8).copy(alpha = 0.22f),
            layer3 = Color(0xFF34D399).copy(alpha = 0.20f),
            accent = Color(0xFFCCFBF1)
        )
        HeroBgTheme.STARRY_NIGHT -> HeroPalette(
            top = Color(0xFF090D24),
            mid = Color(0xFF181F4A),
            bottom = Color(0xFF282B6B),
            layer1 = Color(0xFF818CF8).copy(alpha = 0.22f),
            layer2 = Color(0xFFC084FC).copy(alpha = 0.18f),
            layer3 = Color(0xFF38BDF8).copy(alpha = 0.14f),
            accent = Color(0xFFFFFFFF)
        )
        HeroBgTheme.GEOMETRIC_FLOW -> HeroPalette(
            top = Color(0xFF0A1D4A),
            mid = Color(0xFF183685),
            bottom = Color(0xFF2B4FC2),
            layer1 = Color(0xFF60A5FA).copy(alpha = 0.22f),
            layer2 = Color(0xFFA78BFA).copy(alpha = 0.18f),
            layer3 = Color(0xFF93C5FD).copy(alpha = 0.16f),
            accent = Color(0xFFDBEAFE)
        )
        HeroBgTheme.CLASSIC -> HeroPalette(
            top = Color(0xFF0A1D4A),
            mid = Color(0xFF153685),
            bottom = Color(0xFF1E49AD),
            layer1 = Color(0xFF7CA9FF).copy(alpha = 0.20f),
            layer2 = Color(0xFF38BDF8).copy(alpha = 0.14f),
            layer3 = Color(0xFF60A5FA).copy(alpha = 0.12f),
            accent = Color(0xFFFFFFFF)
        )
    }
}

/**
 * Live procedural animated background for the Net Financial Wealth hero card.
 * Smoothly shifts palette based on debt/net worth mood when [dynamicByDebt] is enabled,
 * and gracefully halts motion when [animated] is false or [theme] is [HeroBgTheme.CLASSIC].
 */
@Composable
fun HeroDynamicBackground(
    theme: HeroBgTheme,
    mood: HeroFinancialMood,
    dynamicByDebt: Boolean,
    animated: Boolean,
    modifier: Modifier = Modifier
) {
    val target = remember(theme, mood, dynamicByDebt) { resolvePalette(theme, mood, dynamicByDebt) }
    val cTop by animateColorAsState(target.top, tween(650), label = "hero_top")
    val cMid by animateColorAsState(target.mid, tween(650), label = "hero_mid")
    val cBot by animateColorAsState(target.bottom, tween(650), label = "hero_bot")
    val cL1 by animateColorAsState(target.layer1, tween(650), label = "hero_l1")
    val cL2 by animateColorAsState(target.layer2, tween(650), label = "hero_l2")
    val cL3 by animateColorAsState(target.layer3, tween(650), label = "hero_l3")
    val cAcc by animateColorAsState(target.accent, tween(650), label = "hero_acc")

    val shouldAnimate = animated && theme != HeroBgTheme.CLASSIC
    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "hero_bg_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_phase"
        )
        p
    } else {
        0.8f
    }

    val slowPulse = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "hero_pulse_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_pulse"
        )
        p
    } else {
        0.5f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(colors = listOf(cTop, cMid, cBot))
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (theme) {
                HeroBgTheme.OCEAN_WAVES -> drawOceanWaves(phase, cL1, cL2, cL3, cAcc)
                HeroBgTheme.FOREST -> drawForestScene(phase, slowPulse, cL1, cL2, cL3, cAcc)
                HeroBgTheme.AURORA -> drawAuroraScene(phase, slowPulse, cL1, cL2, cL3, cAcc)
                HeroBgTheme.STARRY_NIGHT -> drawStarryNight(phase, slowPulse, cL1, cL2, cL3, cAcc)
                HeroBgTheme.GEOMETRIC_FLOW -> drawGeometricFlow(phase, slowPulse, cL1, cL2, cL3, cAcc)
                HeroBgTheme.CLASSIC -> drawClassicOrbs(cL1, cL2)
            }
            // Subtle contrast scrim behind the hero wealth headline so text stays razor sharp
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.24f),
                        Color.Black.copy(alpha = 0.08f),
                        Color.Black.copy(alpha = 0.16f)
                    )
                )
            )
        }
    }
}

private fun DrawScope.drawOceanWaves(
    phase: Float,
    l1: Color,
    l2: Color,
    l3: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    // Top-right soft ambient glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(w * 0.88f, h * 0.14f),
            radius = h * 0.72f
        ),
        radius = h * 0.72f,
        center = Offset(w * 0.88f, h * 0.14f)
    )

    fun wavePath(baseY: Float, amp: Float, freq: Float, shift: Float): Path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, baseY)
        val steps = 40
        for (i in 0..steps) {
            val x = (w * i) / steps
            val t = (x / w) * freq * 2f * PI.toFloat() + shift
            val y = baseY + sin(t) * amp + cos(t * 0.5f - shift * 0.6f) * (amp * 0.35f)
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }

    val p1 = wavePath(h * 0.56f, h * 0.09f, 1.3f, phase)
    val p2 = wavePath(h * 0.68f, h * 0.075f, 1.7f, -phase * 1.2f + 1.4f)
    val p3 = wavePath(h * 0.80f, h * 0.06f, 2.1f, phase * 1.5f + 2.8f)

    drawPath(p1, color = l1)
    drawPath(p2, color = l2)
    drawPath(p3, color = l3)

    // Delicate glowing crest shimmer lines
    val crest1 = Path().apply {
        val steps = 36
        for (i in 0..steps) {
            val x = (w * i) / steps
            val t = (x / w) * 1.3f * 2f * PI.toFloat() + phase
            val y = h * 0.56f + sin(t) * (h * 0.09f) + cos(t * 0.5f - phase * 0.6f) * (h * 0.0315f)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(crest1, color = accent.copy(alpha = 0.25f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawForestScene(
    phase: Float,
    pulse: Float,
    l1: Color,
    l2: Color,
    l3: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    // Soft moon/sun mist behind the distant ridges
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.14f + 0.06f * pulse), Color.Transparent),
            center = Offset(w * 0.82f, h * 0.22f),
            radius = h * 0.65f
        ),
        radius = h * 0.65f,
        center = Offset(w * 0.82f, h * 0.22f)
    )

    // Distant rolling ridge
    val ridge1 = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.60f)
        val steps = 28
        for (i in 0..steps) {
            val x = (w * i) / steps
            val y = h * 0.58f + sin((x / w) * 4.5f + 0.5f) * (h * 0.09f)
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(ridge1, color = l1)

    // Mid misty hill
    val ridge2 = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.72f)
        val steps = 28
        for (i in 0..steps) {
            val x = (w * i) / steps
            val y = h * 0.71f + cos((x / w) * 5.2f + 1.2f) * (h * 0.07f)
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(ridge2, color = l2)

    // Swaying pine silhouettes across the bottom horizon
    val treePositions = floatArrayOf(0.06f, 0.13f, 0.22f, 0.34f, 0.48f, 0.63f, 0.74f, 0.83f, 0.92f)
    val treeHeights = floatArrayOf(0.28f, 0.22f, 0.32f, 0.20f, 0.26f, 0.34f, 0.23f, 0.30f, 0.25f)
    treePositions.forEachIndexed { idx, xFrac ->
        val cx = w * xFrac
        val treeH = h * treeHeights[idx]
        val halfBase = treeH * 0.32f
        val sway = sin(phase + idx * 0.9f) * (w * 0.008f)
        val baseY = h + 2.dp.toPx()
        val tipY = h - treeH
        val pine = Path().apply {
            moveTo(cx + sway, tipY)
            lineTo(cx - halfBase, baseY)
            lineTo(cx + halfBase, baseY)
            close()
        }
        drawPath(pine, color = l3)
    }

    // Gentle drifting fireflies / golden leaf motes
    val motes = 9
    for (i in 0 until motes) {
        val fx = ((i * 0.118f + 0.05f + sin(phase * 0.7f + i * 1.4f) * 0.03f).coerceIn(0.04f, 0.96f)) * w
        val fy = ((0.22f + (i % 4) * 0.14f + cos(phase + i * 1.1f) * 0.04f).coerceIn(0.12f, 0.86f)) * h
        val alpha = (0.28f + 0.42f * absSin(phase * 1.3f + i * 0.8f)).coerceIn(0.1f, 0.75f)
        drawCircle(color = accent.copy(alpha = alpha * 0.32f), radius = 7.dp.toPx(), center = Offset(fx, fy))
        drawCircle(color = accent.copy(alpha = alpha), radius = 2.dp.toPx(), center = Offset(fx, fy))
    }
}

private fun DrawScope.drawAuroraScene(
    phase: Float,
    pulse: Float,
    l1: Color,
    l2: Color,
    l3: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    fun ribbon(baseYFrac: Float, bandH: Float, shift: Float, color: Color) {
        val path = Path().apply {
            val steps = 32
            for (i in 0..steps) {
                val x = (w * i) / steps
                val t = (x / w) * 2.2f * PI.toFloat() + shift
                val y = h * baseYFrac + sin(t) * (h * 0.14f)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val x = (w * i) / steps
                val t = (x / w) * 2.2f * PI.toFloat() + shift + 0.4f
                val y = h * baseYFrac + bandH + sin(t) * (h * 0.10f)
                lineTo(x, y)
            }
            close()
        }
        drawPath(path, color = color)
    }

    ribbon(0.24f, h * 0.30f, phase, l1)
    ribbon(0.38f, h * 0.28f, -phase * 0.85f + 1.8f, l2)
    ribbon(0.52f, h * 0.24f, phase * 1.15f + 3.2f, l3)

    // High-altitude faint stars
    val starCount = 14
    for (i in 0 until starCount) {
        val sx = ((i * 0.073f + 0.03f) % 0.94f + 0.03f) * w
        val sy = ((i * 0.137f) % 0.45f + 0.06f) * h
        val twinkle = 0.25f + 0.55f * absSin(phase + i * 1.2f + pulse * 1.5f)
        drawCircle(color = accent.copy(alpha = twinkle), radius = (1.1f + (i % 3) * 0.4f).dp.toPx(), center = Offset(sx, sy))
    }
}

private fun DrawScope.drawStarryNight(
    phase: Float,
    pulse: Float,
    l1: Color,
    l2: Color,
    l3: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    // Soft drifting nebula clouds
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(l1, Color.Transparent),
            center = Offset(w * (0.25f + sin(phase) * 0.06f), h * 0.30f),
            radius = h * 0.82f
        ),
        radius = h * 0.82f,
        center = Offset(w * (0.25f + sin(phase) * 0.06f), h * 0.30f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(l2, Color.Transparent),
            center = Offset(w * (0.78f + cos(phase) * 0.06f), h * 0.65f),
            radius = h * 0.86f
        ),
        radius = h * 0.86f,
        center = Offset(w * (0.78f + cos(phase) * 0.06f), h * 0.65f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(l3, Color.Transparent),
            center = Offset(w * 0.52f, h * 0.16f),
            radius = h * 0.58f
        ),
        radius = h * 0.58f,
        center = Offset(w * 0.52f, h * 0.16f)
    )

    // Multi-size twinkling stars
    val starCount = 26
    for (i in 0 until starCount) {
        val sx = (((i * 37) % 97) / 100f + 0.02f) * w
        val sy = (((i * 53) % 91) / 100f + 0.04f) * h
        val alpha = 0.22f + 0.72f * absSin(phase * 1.4f + i * 0.73f)
        val radius = (if (i % 6 == 0) 2.2f else if (i % 3 == 0) 1.5f else 1.0f).dp.toPx()
        drawCircle(color = accent.copy(alpha = alpha), radius = radius, center = Offset(sx, sy))
    }

    // Subtle periodic shooting star glint across the top right
    val streakProgress = ((phase / (2f * PI.toFloat())) * 1.6f) % 1.0f
    if (streakProgress < 0.35f) {
        val t = streakProgress / 0.35f
        val headX = w * (0.48f + 0.44f * t)
        val headY = h * (0.10f + 0.24f * t)
        val tailX = headX - w * 0.12f
        val tailY = headY - h * 0.07f
        val alpha = sin(t * PI.toFloat()) * 0.58f
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = alpha)),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY)
            ),
            start = Offset(tailX, tailY),
            end = Offset(headX, headY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Keep pulse referenced softly so compiler doesn't flag unused
    if (pulse > 0.99f) {
        drawCircle(color = accent.copy(alpha = 0.04f), radius = 1.dp.toPx(), center = Offset(w * 0.5f, h * 0.5f))
    }
}

private fun DrawScope.drawGeometricFlow(
    phase: Float,
    pulse: Float,
    l1: Color,
    l2: Color,
    l3: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height

    // Orbiting translucent glass spheres
    val orb1 = Offset(w * (0.86f + sin(phase) * 0.05f), h * (0.20f + cos(phase) * 0.06f))
    val orb2 = Offset(w * (0.14f + cos(phase * 0.8f) * 0.05f), h * (0.84f + sin(phase * 0.9f) * 0.06f))
    val orb3 = Offset(w * (0.58f + sin(phase * 0.6f) * 0.08f), h * (0.95f - pulse * 0.18f))

    drawCircle(color = l1, radius = h * 0.56f, center = orb1)
    drawCircle(color = l2, radius = h * 0.44f, center = orb2)
    drawCircle(color = l3, radius = h * 0.36f, center = orb3)

    // Smooth curved diagonal sheen ribbons
    val ribbon = Path().apply {
        moveTo(-w * 0.1f, h * (0.72f + sin(phase) * 0.05f))
        cubicTo(
            w * 0.25f, h * (0.35f + cos(phase) * 0.08f),
            w * 0.68f, h * (0.95f + sin(phase) * 0.05f),
            w * 1.1f, h * (0.42f + cos(phase) * 0.06f)
        )
    }
    drawPath(
        path = ribbon,
        color = accent.copy(alpha = 0.20f),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawClassicOrbs(l1: Color, l2: Color) {
    drawCircle(
        color = l1,
        radius = size.minDimension * 0.56f,
        center = Offset(size.width * 0.92f, size.height * 0.12f)
    )
    drawCircle(
        color = l2,
        radius = size.minDimension * 0.44f,
        center = Offset(size.width * 0.10f, size.height * 0.95f)
    )
}

private fun absSin(x: Float): Float = kotlin.math.abs(sin(x))
