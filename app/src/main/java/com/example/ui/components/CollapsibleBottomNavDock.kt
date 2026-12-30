package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

data class BottomNavDockItem(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val lightColor: Color,
    val darkColor: Color
)

@Composable
fun CollapsibleBottomNavDock(
    items: List<BottomNavDockItem>,
    selectedIndex: Int,
    isDarkSurface: Boolean,
    isEn: Boolean,
    onSelectTab: (Int) -> Unit,
    onPinToBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val activeItem = items.firstOrNull { it.index == selectedIndex } ?: items.firstOrNull()
    val targetColor = activeItem?.let {
        if (isDarkSurface) it.darkColor else it.lightColor
    } ?: MaterialTheme.colorScheme.primary
    val activeColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 200),
        label = "dock_active_color"
    )

    // Dismiss scrim & back handler when expanded
    if (expanded) {
        BackHandler(enabled = true) { expanded = false }
        Box(
            modifier = modifier
                .fillMaxSize()
                .zIndex(39f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { expanded = false }
                )
        )
    }

    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = modifier
            .fillMaxSize()
            .zIndex(40f)
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                if (targetState) {
                    (expandHorizontally(
                        expandFrom = Alignment.Start,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(150))) togetherWith (fadeOut(tween(100)) + scaleOut(targetScale = 0.9f))
                } else {
                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.9f)) togetherWith
                        (shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(160)) + fadeOut(tween(120)))
                }
            },
            label = "bottom_nav_dock_state"
        ) { isExpanded ->
            if (!isExpanded) {
                Surface(
                    onClick = { expanded = true },
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.2.dp, activeColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("bottom_nav_dock_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(activeColor.copy(alpha = 0.20f))
                        ) {
                            if (activeItem != null) {
                                Icon(
                                    imageVector = activeItem.icon,
                                    contentDescription = if (isEn) "Open pages menu" else "Sayfalar menüsünü aç",
                                    tint = activeColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.2.dp, activeColor.copy(alpha = 0.48f)),
                    modifier = Modifier.testTag("bottom_nav_dock_expanded")
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items.forEach { item ->
                            val selected = item.index == selectedIndex
                            val itemColor = if (isDarkSurface) item.darkColor else item.lightColor
                            val iconTint = if (selected) {
                                if (itemColor.luminance() > 0.55f) Color(0xFF0A1428) else Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true),
                                        onClick = {
                                            onSelectTab(item.index)
                                            expanded = false
                                        }
                                    )
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                                    .testTag("dock_${item.tag}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) itemColor
                                            else Color.Transparent
                                        )
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) itemColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(30.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        )

                        IconButton(
                            onClick = {
                                expanded = false
                                onPinToBar()
                            },
                            modifier = Modifier.testTag("bottom_nav_dock_pin")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isEn) "Pin bottom bar" else "Alt çubuğu sabitle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
