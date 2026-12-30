package com.example.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Compact non-fullscreen morphing overlay card that animates directly out of [sourceBounds]
 * (in screen coordinates) on open and shrinks back into that exact summary tile on outside tap
 * or downward drag anywhere.
 */
@Composable
fun MorphingCardPopup(
    sourceBounds: Rect,
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    fun collapseToOrigin() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            coroutineScope {
                launch {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 210)
                    )
                }
                launch {
                    dragOffsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 210)
                    )
                }
            }
            onDismiss()
        }
    }

    fun springBackDragOffset() {
        scope.launch {
            dragOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val pullNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = dragOffsetY.value
                if (cur > 0f && available.y < 0f && source == NestedScrollSource.UserInput && !isDismissing) {
                    val consumed = available.y.coerceAtLeast(-cur)
                    scope.launch { dragOffsetY.snapTo((cur + consumed).coerceAtLeast(0f)) }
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
                    scope.launch { dragOffsetY.snapTo((dragOffsetY.value + available.y).coerceAtLeast(0f)) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val cur = dragOffsetY.value
                if (cur > 120f || (cur > 40f && available.y > 550f)) {
                    collapseToOrigin()
                    return available
                }
                if (cur > 0f) springBackDragOffset()
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetY.value > 120f) collapseToOrigin() else if (dragOffsetY.value > 0f) springBackDragOffset()
                return Velocity.Zero
            }
        }
    }

    Dialog(
        onDismissRequest = { collapseToOrigin() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        var containerScreenOriginX by remember { mutableFloatStateOf(0f) }
        var containerScreenOriginY by remember { mutableFloatStateOf(0f) }

        SideEffect {
            dialogWindow?.let { w ->
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val lp = w.attributes
                    val desiredCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    if (lp.layoutInDisplayCutoutMode != desiredCutout) {
                        lp.layoutInDisplayCutoutMode = desiredCutout
                        w.attributes = lp
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val rootLoc = IntArray(2)
                    dialogView.rootView.getLocationOnScreen(rootLoc)
                    val posInWin = coords.positionInWindow()
                    containerScreenOriginX = rootLoc[0].toFloat() + posInWin.x
                    containerScreenOriginY = rootLoc[1].toFloat() + posInWin.y
                }
                .background(Color.Black.copy(alpha = 0.54f * progress.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { collapseToOrigin() }
        ) {
            val density = LocalDensity.current
            val screenW = with(density) { maxWidth.toPx() }
            val screenH = with(density) { maxHeight.toPx() }
            val horizMargin = with(density) { 18.dp.toPx() }
            val topMargin = with(density) { 104.dp.toPx() }
            val bottomMargin = with(density) { 96.dp.toPx() }
            val maxCardH = with(density) { 490.dp.toPx() }

            val targetLeft = horizMargin
            val targetW = (screenW - horizMargin * 2f).coerceAtLeast(240f)
            val targetH = (screenH - topMargin - bottomMargin).coerceIn(280f, maxCardH)
            val targetTop = ((screenH - targetH) / 2f).coerceAtLeast(topMargin)

            val safeSrc = if (sourceBounds.width > 10f && sourceBounds.height > 10f) {
                sourceBounds.translate(-containerScreenOriginX, -containerScreenOriginY)
            } else {
                Rect(screenW * 0.2f, screenH * 0.35f, screenW * 0.8f, screenH * 0.55f)
            }

            val currentDragY = dragOffsetY.value
            val dragFactor = (currentDragY / 420f).coerceIn(0f, 0.7f)
            val p = (progress.value * (1f - dragFactor * 0.45f)).coerceIn(0f, 1f)

            val curLeft = lerp(safeSrc.left, targetLeft, p)
            val curTop = lerp(safeSrc.top, targetTop, p) + currentDragY * 0.48f
            val curW = lerp(safeSrc.width, targetW, p)
            val curH = lerp(safeSrc.height, targetH, p)

            val widthDp = with(density) { curW.toDp() }
            val heightDp = with(density) { curH.toDp() }

            Surface(
                shape = RoundedCornerShape(lerp(22f, 26f, p).dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.25.dp, accent.copy(alpha = 0.48f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                    .size(width = widthDp, height = heightDp)
                    .nestedScroll(pullNestedScroll)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                if (!isDismissing) {
                                    val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    scope.launch { dragOffsetY.snapTo(next) }
                                }
                            },
                            onDragEnd = {
                                if (dragOffsetY.value > 120f) collapseToOrigin() else springBackDragOffset()
                            },
                            onDragCancel = { springBackDragOffset() }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click inside card */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(((progress.value - 0.1f) * 1.15f).coerceIn(0f, 1f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent.copy(alpha = 0.12f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconMedallion(icon = icon, tint = accent, sizeDp = 36, iconSizeDp = 19)
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = { collapseToOrigin() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        content { collapseToOrigin() }
                    }
                }
            }
        }
    }
}
