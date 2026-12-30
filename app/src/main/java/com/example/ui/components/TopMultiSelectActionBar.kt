package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppLanguage

/**
 * Shared contextual action state displayed in the top bar slot (replacing the market ticker bar)
 * whenever the user is in multi-select mode on any screen.
 */
data class TopMultiSelectState(
    val selectedCount: Int,
    val allPinned: Boolean,
    val allLocked: Boolean,
    val allHidden: Boolean,
    val supportsHide: Boolean = true,
    val onTogglePin: () -> Unit,
    val onToggleLock: () -> Unit,
    val onToggleHide: () -> Unit = {},
    val onMoveUp: () -> Unit,
    val onMoveDown: () -> Unit,
    val onClose: () -> Unit
)

@Composable
fun TopMultiSelectActionBar(
    state: TopMultiSelectState,
    modifier: Modifier = Modifier
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val hasSelection = state.selectedCount > 0

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_multi_select_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = state.onClose,
                    modifier = Modifier.testTag("multi_select_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isEn) "Close selection" else "Seçimi kapat",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = if (isEn) "${state.selectedCount} selected" else "${state.selectedCount} seçili",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    enabled = hasSelection,
                    onClick = state.onTogglePin,
                    modifier = Modifier.testTag("multi_select_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (state.allPinned) {
                            if (isEn) "Unpin selected" else "Sabitlemeyi kaldır"
                        } else {
                            if (isEn) "Pin selected in order" else "Seçim sırasıyla sabitle"
                        },
                        tint = if (state.allPinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    enabled = hasSelection,
                    onClick = state.onToggleLock,
                    modifier = Modifier.testTag("multi_select_lock_button")
                ) {
                    Icon(
                        imageVector = if (state.allLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = if (state.allLocked) {
                            if (isEn) "Unlock selected" else "Kilidi aç"
                        } else {
                            if (isEn) "Lock selected" else "Seçilenleri kilitle"
                        },
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (state.supportsHide) {
                    IconButton(
                        enabled = hasSelection,
                        onClick = state.onToggleHide,
                        modifier = Modifier.testTag("multi_select_hide_button")
                    ) {
                        Icon(
                            imageVector = if (state.allHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (state.allHidden) {
                                if (isEn) "Show selected" else "Seçilenleri göster"
                            } else {
                                if (isEn) "Hide selected" else "Seçilenleri gizle"
                            },
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    enabled = hasSelection,
                    onClick = state.onMoveUp,
                    modifier = Modifier.testTag("multi_select_move_up_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = if (isEn) "Move selected up" else "Seçilenleri yukarı taşı",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    enabled = hasSelection,
                    onClick = state.onMoveDown,
                    modifier = Modifier.testTag("multi_select_move_down_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = if (isEn) "Move selected down" else "Seçilenleri aşağı taşı",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = state.onClose,
                    modifier = Modifier.testTag("multi_select_done_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = if (isEn) "Done" else "Bitti",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
