package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.testTag

/**
 * Sleek fintech container card with crisp 1.dp hairline border and subtle tonal lift.
 */
@Composable
fun FintechSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val resolvedBorder = if (accentColor != null) accentColor.copy(alpha = 0.34f) else borderColor
    val resolvedBg = if (accentColor != null) {
        androidx.compose.ui.graphics.lerp(containerColor, accentColor, 0.045f)
    } else {
        containerColor
    }
    val innerContent: @Composable ColumnScope.() -> Unit = {
        if (accentColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor.copy(alpha = 0.78f))
            )
        }
        content()
    }
    if (onClick != null) {
        val view = LocalView.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.982f else 1f,
            animationSpec = AppMotion.bouncyTapSpring(),
            label = "fintech_card_press_scale"
        )
        Card(
            onClick = {
                AppHaptics.tap(view)
                onClick()
            },
            interactionSource = interactionSource,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = resolvedBg),
            border = BorderStroke(1.dp, resolvedBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isPressed) 0.5.dp else 1.5.dp),
            modifier = modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            content = innerContent
        )
    } else {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = resolvedBg),
            border = BorderStroke(1.dp, resolvedBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            modifier = modifier,
            content = innerContent
        )
    }
}

/**
 * Pill-shaped segmented switcher replacing plain default TabRow for modern sub-navigation.
 */
@Composable
fun SegmentedSectionBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val safeCount = options.size.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val spacing = 4.dp
            val totalSpacing = spacing * (safeCount - 1)
            val segmentWidth = ((maxWidth - totalSpacing) / safeCount).coerceAtLeast(0.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (segmentWidth + spacing) * clampedIndex,
                animationSpec = AppMotion.snappySpring(),
                label = "seg_indicator_offset"
            )

            // Smooth sliding active pill behind the labels
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 2.5.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .height(48.dp)
            ) {}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                options.forEachIndexed { index, title ->
                    val selected = index == clampedIndex
                    val fg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = AppMotion.snappySpring(),
                        label = "seg_fg"
                    )
                    val labelScale by animateFloatAsState(
                        targetValue = if (selected) 1.0f else 0.96f,
                        animationSpec = AppMotion.bouncyTapSpring(),
                        label = "seg_label_scale"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (index != clampedIndex) {
                                    AppHaptics.tick(view)
                                }
                                onSelect(index)
                            }
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                scaleX = labelScale
                                scaleY = labelScale
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular tinted icon badge used in cards and headers.
 */
@Composable
fun IconMedallion(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    containerAlpha: Float = 0.14f,
    sizeDp: Int = 36,
    iconSizeDp: Int = 18
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = containerAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSizeDp.dp)
        )
    }
}

/**
 * Sleek pill badge for status labels, currency tags, VAT rates, and counts.
 */
@Composable
fun StatusPill(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.13f),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Friendly modern empty state card with icon medallion and guidance copy.
 */
@Composable
fun ModernEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    FintechSurfaceCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconMedallion(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                sizeDp = 52,
                iconSizeDp = 26
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Compact side-by-side filter pill with a polished tonal dropdown popup and checkmark highlight.
 * Keeps a full 48.dp interactive touch target while occupying minimal vertical height.
 */
@Composable
fun CompactFilterPillDropdown(
    label: String,
    valueText: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isFiltered: Boolean = false
) {
    val view = LocalView.current
    var expanded by remember { mutableStateOf(false) }
    val activeAccent = MaterialTheme.colorScheme.primary
    val bgColor = if (isFiltered) {
        activeAccent.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isFiltered) {
        activeAccent.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Box(modifier = modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    AppHaptics.tick(view)
                    expanded = true
                }
        ) {
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.80f),
                            color = if (isFiltered) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = MaterialTheme.typography.labelSmall.fontSize * 0.92f
                        )
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFiltered) activeAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = MaterialTheme.typography.labelMedium.fontSize * 1.05f
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = label,
                        tint = if (isFiltered) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(min = 160.dp, max = 260.dp)
        ) {
            options.forEachIndexed { idx, (optText, selected) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = if (selected) {
                        Modifier.background(activeAccent.copy(alpha = 0.08f))
                    } else Modifier,
                    onClick = {
                        AppHaptics.tick(view)
                        expanded = false
                        onSelectIndex(idx)
                    }
                )
            }
        }
    }
}

/**
 * Current normalized (xRatio, yRatio) position of the draggable floating hub button so sticky
 * bottom summary bars can smoothly yield space instead of rendering behind the button.
 */
val LocalFloatingHubPosition = androidx.compose.runtime.compositionLocalOf { 0.88f to 0.78f }

/**
 * Sticky, animated bottom summary bar displaying the live total of currently filtered financial records.
 */
@Composable
fun DynamicFilterTotalBar(
    visible: Boolean,
    filterLabel: String,
    subtitle: String,
    totalLabel: String,
    totalAmountText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    barTestTag: String = "filter_total_bar",
    amountTestTag: String = "filter_total_amount"
) {
    val (hubX, hubY) = LocalFloatingHubPosition.current
    val hubOverBottomZone = hubY >= 0.68f
    val targetStartPad = if (hubOverBottomZone && hubX <= 0.30f) 76.dp else 14.dp
    val targetEndPad = if (hubOverBottomZone && hubX >= 0.70f) 76.dp else 14.dp
    val startPad by androidx.compose.animation.core.animateDpAsState(targetValue = targetStartPad, label = "total_bar_start_pad")
    val endPad by androidx.compose.animation.core.animateDpAsState(targetValue = targetEndPad, label = "total_bar_end_pad")

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 10.dp)
            .fillMaxWidth()
            .testTag(barTestTag)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = filterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = totalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = totalAmountText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        maxLines = 1,
                        modifier = Modifier.testTag(amountTestTag)
                    )
                }
            }
        }
    }
}

