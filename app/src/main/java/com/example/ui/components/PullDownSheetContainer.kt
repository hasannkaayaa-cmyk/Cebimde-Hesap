package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Origin-anchored floating sheet container that expands smoothly from the clicked floating button
 * and collapses back into that exact button on dismiss, back press, or downward drag from ANYWHERE
 * inside the sheet (both non-scrollable regions and scrollable lists at their top edge).
 */
@Composable
fun PullDownSheetContainer(
    title: String,
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onBack: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    val dragOffsetY = remember { Animatable(0f) }
    var crossedDismissThreshold by remember { mutableStateOf(false) }

    val updateDragOffset: (Float) -> Unit = { next ->
        val clamped = next.coerceAtLeast(0f)
        val crossed = clamped > 120f
        if (crossed != crossedDismissThreshold) {
            crossedDismissThreshold = crossed
            AppHaptics.tick(view)
        }
        scope.launch { dragOffsetY.snapTo(clamped) }
    }

    val reboundDrag: () -> Unit = {
        crossedDismissThreshold = false
        if (dragOffsetY.value > 0f) {
            scope.launch { dragOffsetY.animateTo(0f, AppMotion.snappySpring()) }
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = AppMotion.snappySpring()
        )
    }

    val triggerDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            AppHaptics.tick(view)
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 190, easing = AppMotion.CrispEasing)
                )
                onDismiss()
            }
        }
    }

    val pullNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (dragOffsetY.value > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val consumed = available.y.coerceAtLeast(-dragOffsetY.value)
                    updateDragOffset(dragOffsetY.value + consumed)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput && !isDismissing) {
                    updateDragOffset(dragOffsetY.value + available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY.value > 120f || (dragOffsetY.value > 40f && available.y > 550f)) {
                    triggerDismiss()
                    return available
                }
                reboundDrag()
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value > 120f) {
                    triggerDismiss()
                } else {
                    reboundDrag()
                }
                return Velocity.Zero
            }
        }
    }

    BackHandler(onBack = onBack ?: triggerDismiss)

    val safeOriginX = expandOrigin.x.coerceIn(0.05f, 0.95f)
    val safeOriginY = expandOrigin.y.coerceIn(0.05f, 0.95f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * progress.value.coerceIn(0f, 1f)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = triggerDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(safeOriginX, safeOriginY)
                    val s = 0.05f + 0.95f * progress.value
                    scaleX = s
                    scaleY = s
                    alpha = progress.value.coerceIn(0f, 1f)
                }
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.38f)),
                tonalElevation = 8.dp,
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .offset { IntOffset(0, dragOffsetY.value.roundToInt().coerceAtLeast(0)) }
                    .nestedScroll(pullNestedScroll)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY.value > 120f) triggerDismiss() else reboundDrag()
                            },
                            onDragCancel = { reboundDrag() },
                            onVerticalDrag = { _, dragAmount ->
                                if (!isDismissing) {
                                    updateDragOffset(dragOffsetY.value + dragAmount)
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accentColor.copy(alpha = 0.16f),
                                        accentColor.copy(alpha = 0.03f)
                                    )
                                )
                            )
                            .padding(top = 10.dp, start = 14.dp, end = 10.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accentColor.copy(alpha = 0.55f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onBack != null) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Geri"
                                    )
                                }
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = if (onBack == null) 6.dp else 2.dp)
                            )
                            IconButton(onClick = triggerDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                    }
                    HorizontalDivider(color = accentColor.copy(alpha = 0.22f))
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        content(triggerDismiss)
                    }
                    if (footer != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            footer()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight pull-down dismiss wrapper for centered dialogs & custom cards.
 * Supports pulling down from ANYWHERE inside the card (including scrollable lists at top).
 */
@Composable
fun PullDownSheetContainer(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (requestDismiss: () -> Unit) -> Unit
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    val dragOffsetY = remember { Animatable(0f) }
    var crossedDismissThreshold by remember { mutableStateOf(false) }

    val updateDragOffset: (Float) -> Unit = { next ->
        val clamped = next.coerceAtLeast(0f)
        val crossed = clamped > 120f
        if (crossed != crossedDismissThreshold) {
            crossedDismissThreshold = crossed
            AppHaptics.tick(view)
        }
        scope.launch { dragOffsetY.snapTo(clamped) }
    }

    val reboundDrag: () -> Unit = {
        crossedDismissThreshold = false
        if (dragOffsetY.value > 0f) {
            scope.launch { dragOffsetY.animateTo(0f, AppMotion.snappySpring()) }
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, AppMotion.snappySpring())
    }

    val triggerDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            AppHaptics.tick(view)
            scope.launch {
                progress.animateTo(0f, tween(durationMillis = 180, easing = AppMotion.CrispEasing))
                onDismiss()
            }
        }
    }

    val pullNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (dragOffsetY.value > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val consumed = available.y.coerceAtLeast(-dragOffsetY.value)
                    updateDragOffset(dragOffsetY.value + consumed)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput && !isDismissing) {
                    updateDragOffset(dragOffsetY.value + available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY.value > 120f || (dragOffsetY.value > 40f && available.y > 550f)) {
                    triggerDismiss()
                    return available
                }
                reboundDrag()
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value > 120f) triggerDismiss() else reboundDrag()
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = 0.92f + 0.08f * progress.value
                scaleX = s
                scaleY = s
                alpha = progress.value.coerceIn(0f, 1f)
            }
            .offset { IntOffset(0, dragOffsetY.value.roundToInt().coerceAtLeast(0)) }
            .nestedScroll(pullNestedScroll)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY.value > 120f) triggerDismiss() else reboundDrag()
                    },
                    onDragCancel = { reboundDrag() },
                    onVerticalDrag = { _, dragAmount ->
                        if (!isDismissing) {
                            updateDragOffset(dragOffsetY.value + dragAmount)
                        }
                    }
                )
            }
    ) {
        content(triggerDismiss)
    }
}
