package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.IntOffset

/**
 * Shared motion specs and zero-permission light haptic helpers for cohesive
 * Jetpack Compose transitions and tactile feedback across the entire app.
 */
object AppMotion {
    val CrispEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val SECTION_ENTER_MS = 220
    const val SECTION_EXIT_MS = 160
    const val PAGE_ENTER_MS = 240
    const val PAGE_EXIT_MS = 180

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> bouncyTapSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium
    )

    fun slideOffsetSpec() = tween<IntOffset>(
        durationMillis = SECTION_ENTER_MS,
        easing = CrispEasing
    )
}

/**
 * Smooth directional section/tab ContentTransform combining subtle horizontal slide,
 * gentle scale settle, and crisp fade — stays fast and under 250ms.
 */
fun smoothSectionTransition(forward: Boolean): ContentTransform {
    val enterSlide = if (forward) { fullWidth: Int -> (fullWidth * 0.08f).toInt() }
    else { fullWidth: Int -> -(fullWidth * 0.08f).toInt() }
    val exitSlide = if (forward) { fullWidth: Int -> -(fullWidth * 0.06f).toInt() }
    else { fullWidth: Int -> (fullWidth * 0.06f).toInt() }

    return (fadeIn(tween(AppMotion.SECTION_ENTER_MS, easing = AppMotion.CrispEasing)) +
        slideInHorizontally(
            animationSpec = tween(AppMotion.SECTION_ENTER_MS, easing = AppMotion.CrispEasing),
            initialOffsetX = enterSlide
        ) +
        scaleIn(
            initialScale = 0.985f,
            animationSpec = tween(AppMotion.SECTION_ENTER_MS, easing = AppMotion.CrispEasing)
        )) togetherWith
        (fadeOut(tween(AppMotion.SECTION_EXIT_MS, easing = AppMotion.CrispEasing)) +
            slideOutHorizontally(
                animationSpec = tween(AppMotion.SECTION_EXIT_MS, easing = AppMotion.CrispEasing),
                targetOffsetX = exitSlide
            ) +
            scaleOut(
                targetScale = 0.988f,
                animationSpec = tween(AppMotion.SECTION_EXIT_MS, easing = AppMotion.CrispEasing)
            ))
}

/**
 * Smooth slide-and-fade transition for opening and closing standalone overlay pages
 * (such as Bug Notes or Trash/Archive).
 */
fun standalonePageTransition(enteringStandalone: Boolean): ContentTransform {
    return if (enteringStandalone) {
        (fadeIn(tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing)) +
            slideInHorizontally(
                animationSpec = tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing),
                initialOffsetX = { (it * 0.14f).toInt() }
            ) +
            scaleIn(
                initialScale = 0.975f,
                animationSpec = tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing)
            )) togetherWith
            (fadeOut(tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing)) +
                slideOutHorizontally(
                    animationSpec = tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing),
                    targetOffsetX = { -(it * 0.06f).toInt() }
                ) +
                scaleOut(
                    targetScale = 0.975f,
                    animationSpec = tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing)
                ))
    } else {
        (fadeIn(tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing)) +
            slideInHorizontally(
                animationSpec = tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing),
                initialOffsetX = { -(it * 0.06f).toInt() }
            ) +
            scaleIn(
                initialScale = 0.975f,
                animationSpec = tween(AppMotion.PAGE_ENTER_MS, easing = AppMotion.CrispEasing)
            )) togetherWith
            (fadeOut(tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing)) +
                slideOutHorizontally(
                    animationSpec = tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing),
                    targetOffsetX = { (it * 0.12f).toInt() }
                ) +
                scaleOut(
                    targetScale = 0.975f,
                    animationSpec = tween(AppMotion.PAGE_EXIT_MS, easing = AppMotion.CrispEasing)
                ))
    }
}

/**
 * Lightweight zero-permission haptic feedback helpers respecting system haptic settings.
 */
object AppHaptics {
    /** Ultra-light tick for tab switches, segmented pills, dropdown choices, and page settles. */
    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Crisp light tap for cards, buttons, and sheet triggers. */
    fun tap(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Subtle confirmation pulse for completed gestures or saves. */
    fun confirm(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Compose-only light tick fallback when no Android View is directly referenced. */
    fun tick(haptics: HapticFeedback) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
}
