package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Coordinates precise row-by-row (and multi-selected stacked group) long-press drag reordering
 * inside a LazyColumn using real measured visible item offsets & heights.
 */
@Stable
class LazyColumnReorderState(
    val listState: LazyListState,
    private val haptics: HapticFeedback
) {
    var draggingKey by mutableStateOf<String?>(null)
        private set
    var dragStartIndex by mutableIntStateOf(-1)
        private set
    var dragTargetIndex by mutableIntStateOf(-1)
        private set
    var dragDeltaY by mutableFloatStateOf(0f)
        private set
    var draggedItemHeightPx by mutableFloatStateOf(0f)
        private set
    var draggedGroupKeys by mutableStateOf<List<String>>(emptyList())
        private set

    private var dragStartRootY by mutableFloatStateOf(0f)
    private var currentKeys: List<String> = emptyList()

    fun updateKeys(keys: List<String>) {
        currentKeys = keys
    }

    fun startDrag(
        key: String,
        startIndex: Int,
        pointerRootY: Float,
        selectedGroupKeys: List<String> = emptyList()
    ) {
        if (startIndex !in currentKeys.indices) return
        draggingKey = key
        dragStartIndex = startIndex
        dragTargetIndex = startIndex
        dragStartRootY = pointerRootY
        dragDeltaY = 0f
        draggedGroupKeys = if (selectedGroupKeys.size > 1 && key in selectedGroupKeys) {
            selectedGroupKeys.filter { it in currentKeys }
        } else {
            emptyList()
        }
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
        draggedItemHeightPx = info?.size?.toFloat()?.coerceAtLeast(72f) ?: 160f
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun isInDraggedGroup(itemKey: String): Boolean =
        draggingKey != null && itemKey in draggedGroupKeys

    fun isSecondaryDraggedItem(itemKey: String): Boolean =
        draggingKey != null && itemKey != draggingKey && itemKey in draggedGroupKeys

    fun updateDrag(pointerRootY: Float) {
        val activeKey = draggingKey ?: return
        val keys = currentKeys
        if (keys.isEmpty() || dragStartIndex !in keys.indices) return

        dragDeltaY = pointerRootY - dragStartRootY

        val layoutInfo = listState.layoutInfo
        val keyToIndex = HashMap<String, Int>(keys.size)
        keys.forEachIndexed { i, k -> keyToIndex[k] = i }

        val visibleDataItems = layoutInfo.visibleItemsInfo
            .mapNotNull { info ->
                val dataIdx = keyToIndex[info.key as? String] ?: return@mapNotNull null
                dataIdx to info
            }
            .sortedBy { it.first }

        val draggedInfo = visibleDataItems.firstOrNull { it.first == dragStartIndex }?.second
            ?: layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeKey }
            ?: return

        val draggedMidY = draggedInfo.offset + draggedInfo.size / 2f + dragDeltaY
        val spacing = layoutInfo.mainAxisItemSpacing.toFloat().coerceAtLeast(0f)
        val slotStride = (draggedItemHeightPx + spacing).coerceAtLeast(72f)

        val nextTarget = if (visibleDataItems.isNotEmpty()) {
            val firstVis = visibleDataItems.first()
            val lastVis = visibleDataItems.last()
            when {
                draggedMidY < firstVis.second.offset -> {
                    val extraUp = ((firstVis.second.offset - draggedMidY) / slotStride)
                        .roundToInt()
                        .coerceAtLeast(0)
                    (firstVis.first - extraUp).coerceIn(0, keys.lastIndex)
                }
                draggedMidY > (lastVis.second.offset + lastVis.second.size) -> {
                    val extraDown = ((draggedMidY - (lastVis.second.offset + lastVis.second.size)) / slotStride)
                        .roundToInt()
                        .coerceAtLeast(0)
                    (lastVis.first + extraDown).coerceIn(0, keys.lastIndex)
                }
                dragDeltaY > 0f -> {
                    var target = dragStartIndex
                    for ((vIdx, vInfo) in visibleDataItems) {
                        if (vIdx > dragStartIndex && draggedMidY >= (vInfo.offset + vInfo.size * 0.45f)) {
                            target = vIdx
                        }
                    }
                    target
                }
                dragDeltaY < 0f -> {
                    var target = dragStartIndex
                    for ((vIdx, vInfo) in visibleDataItems.asReversed()) {
                        if (vIdx < dragStartIndex && draggedMidY <= (vInfo.offset + vInfo.size * 0.55f)) {
                            target = vIdx
                        }
                    }
                    target
                }
                else -> dragStartIndex
            }
        } else {
            val steps = (dragDeltaY / slotStride).roundToInt()
            (dragStartIndex + steps).coerceIn(0, keys.lastIndex)
        }

        if (nextTarget != dragTargetIndex) {
            dragTargetIndex = nextTarget
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun endDrag(): Pair<Int, Int>? {
        val from = dragStartIndex
        val to = dragTargetIndex
        reset()
        return if (from >= 0 && to >= 0 && from != to) from to to else null
    }

    fun reset() {
        draggingKey = null
        dragStartIndex = -1
        dragTargetIndex = -1
        dragDeltaY = 0f
        draggedGroupKeys = emptyList()
    }

    /**
     * TranslationY for any row at [idx]:
     * - If primary dragged row: follows pointer ([dragDeltaY])
     * - If secondary row in multi-selected drag group: snaps/stacks visually behind primary row!
     * - Otherwise: displaces smoothly out of the way.
     */
    fun translationYForItem(itemKey: String, idx: Int): Float {
        val activeKey = draggingKey ?: return 0f
        if (itemKey == activeKey) return dragDeltaY
        if (isSecondaryDraggedItem(itemKey)) {
            val layoutInfo = listState.layoutInfo
            val primaryInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeKey }
            val myInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
            val stackOrder = draggedGroupKeys.filter { it != activeKey }.indexOf(itemKey).coerceAtLeast(0)
            val deckOffset = (stackOrder + 1).coerceAtMost(3) * 10f
            return if (primaryInfo != null && myInfo != null) {
                (primaryInfo.offset - myInfo.offset) + dragDeltaY + deckOffset
            } else {
                dragDeltaY + deckOffset
            }
        }
        return displacementForIndex(idx)
    }

    fun displacementForIndex(idx: Int): Float {
        if (draggingKey == null || dragStartIndex < 0 || dragTargetIndex < 0) return 0f
        if (idx == dragStartIndex) return 0f
        val spacing = listState.layoutInfo.mainAxisItemSpacing.toFloat().coerceAtLeast(0f)
        val stride = draggedItemHeightPx + spacing
        return when {
            dragStartIndex < dragTargetIndex && idx in (dragStartIndex + 1)..dragTargetIndex -> -stride
            dragStartIndex > dragTargetIndex && idx in dragTargetIndex until dragStartIndex -> stride
            else -> 0f
        }
    }
}

/**
 * Helper to move a selected group of items in [selectionOrder] together as a block
 * so that they land adjacent at [toIndex].
 */
fun <T> reorderWithSelectionBlock(
    items: List<T>,
    keyOf: (T) -> String,
    selectionOrder: List<String>,
    fromIndex: Int,
    toIndex: Int
): List<T> {
    if (items.size <= 1 || fromIndex == toIndex) return items
    val safeFrom = fromIndex.coerceIn(0, items.lastIndex)
    val safeTo = toIndex.coerceIn(0, items.lastIndex)
    val draggedKey = keyOf(items[safeFrom])
    if (selectionOrder.size > 1 && draggedKey in selectionOrder) {
        val selSet = selectionOrder.toSet()
        val orderedBlock = selectionOrder.mapNotNull { id -> items.firstOrNull { keyOf(it) == id } }
        val remaining = items.filterNot { keyOf(it) in selSet }.toMutableList()
        val anchorItem = items[safeTo]
        val insertIdx = if (keyOf(anchorItem) in selSet) {
            safeTo.coerceIn(0, remaining.size)
        } else {
            val anchorPos = remaining.indexOfFirst { keyOf(it) == keyOf(anchorItem) }
            if (anchorPos < 0) remaining.size
            else if (safeTo > safeFrom) (anchorPos + 1).coerceIn(0, remaining.size)
            else anchorPos.coerceIn(0, remaining.size)
        }
        remaining.addAll(insertIdx, orderedBlock)
        return remaining
    }
    val mutable = items.toMutableList()
    val moved = mutable.removeAt(safeFrom)
    mutable.add(safeTo, moved)
    return mutable
}

@Composable
fun rememberLazyColumnReorderState(listState: LazyListState): LazyColumnReorderState {
    val haptics = LocalHapticFeedback.current
    return remember(listState, haptics) {
        LazyColumnReorderState(listState = listState, haptics = haptics)
    }
}

/**
 * Unified long-press gesture handler that cleanly distinguishes:
 * - Short tap or scroll (passes through cleanly to `.clickable` and `LazyColumn`)
 * - Long-press WITHOUT dragging -> fires [onLongPressMenu] reliably (no arena fight with `combinedClickable`!)
 * - Long-press WITH dragging -> starts drag reordering (and stacks all items in [selectedGroupKeys] if dragging a selected row!)
 */
fun Modifier.dragReorderHandle(
    itemKey: String,
    index: Int,
    reorderState: LazyColumnReorderState,
    selectedGroupKeys: List<String> = emptyList(),
    onPressStateChange: (Boolean) -> Unit = {},
    onDismissMenu: () -> Unit = {},
    onLongPressMenu: (() -> Unit)? = null,
    onCommitMove: (fromIndex: Int, toIndex: Int) -> Unit
): Modifier = composed {
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestIdx by rememberUpdatedState(index)
    val latestGroup by rememberUpdatedState(selectedGroupKeys)
    val latestCommit by rememberUpdatedState(onCommitMove)
    val latestDismissMenu by rememberUpdatedState(onDismissMenu)
    val latestLongPressMenu by rememberUpdatedState(onLongPressMenu)
    val latestPressChange by rememberUpdatedState(onPressStateChange)
    val haptics = LocalHapticFeedback.current

    this
        .minimumInteractiveComponentSize()
        .onGloballyPositioned { handleCoords = it }
        .pointerInput(itemKey) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressMs = viewConfiguration.longPressTimeoutMillis
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                val downId = down.id
                val startLocal = down.position
                val startRootY = handleCoords?.localToRoot(startLocal)?.y ?: startLocal.y
                latestPressChange(true)

                // Wait for long press timeout without releasing or exceeding touchSlop
                var cancelledBeforeLongPress = false
                var totalDx = 0f
                var totalDy = 0f
                val longPressed = withTimeoutOrNull(longPressMs) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == downId } ?: run {
                            cancelledBeforeLongPress = true
                            return@withTimeoutOrNull false
                        }
                        if (change.changedToUp() || !change.pressed) {
                            cancelledBeforeLongPress = true
                            return@withTimeoutOrNull false
                        }
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        if (hypot(totalDx, totalDy) > touchSlop) {
                            cancelledBeforeLongPress = true
                            return@withTimeoutOrNull false
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    false
                } == null

                if (!longPressed || cancelledBeforeLongPress) {
                    latestPressChange(false)
                    return@awaitEachGesture
                }

                // Long press achieved! Wait briefly to see if user drags or lifts for context menu.
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                var draggingStarted = false
                var postDx = 0f
                var postDy = 0f
                var currentRootY = startRootY

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == downId } ?: break
                    val up = change.changedToUp() || !change.pressed
                    val localRootY = handleCoords?.localToRoot(change.position)?.y ?: currentRootY
                    if (abs(localRootY - currentRootY) < 400f) {
                        currentRootY = localRootY
                    }

                    if (!draggingStarted) {
                        if (up) {
                            change.consume()
                            latestPressChange(false)
                            latestLongPressMenu?.invoke()
                            return@awaitEachGesture
                        }
                        val step = change.positionChange()
                        postDx += step.x
                        postDy += step.y
                        val movedRootY = abs(currentRootY - startRootY)
                        if (hypot(postDx, postDy) > touchSlop * 0.9f || movedRootY > touchSlop * 0.9f) {
                            draggingStarted = true
                            latestDismissMenu()
                            change.consume()
                            reorderState.startDrag(itemKey, latestIdx, startRootY, latestGroup)
                            reorderState.updateDrag(currentRootY)
                        }
                    } else {
                        change.consume()
                        if (up) {
                            break
                        }
                        reorderState.updateDrag(currentRootY)
                    }
                }

                latestPressChange(false)
                if (draggingStarted) {
                    val move = reorderState.endDrag()
                    if (move != null) {
                        latestCommit(move.first, move.second)
                    }
                } else {
                    latestLongPressMenu?.invoke()
                }
            }
        }
}
