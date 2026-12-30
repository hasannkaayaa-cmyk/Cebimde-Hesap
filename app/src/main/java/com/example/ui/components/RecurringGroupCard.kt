package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.FinanceFormatters
import com.example.model.isSalaryTransaction
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecurringGroupCard(
    group: TxListEntry.RecurringGroup,
    timeZoneId: String,
    isDragging: Boolean,
    isHighlighted: Boolean,
    isPinned: Boolean = false,
    isLocked: Boolean = false,
    isSelected: Boolean = false,
    selectionOrder: Int = -1,
    menuExpanded: Boolean = false,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onIconClick: (() -> Unit)? = null,
    onIconLongClick: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onOpenMenu: (() -> Unit)? = null,
    onDismissMenu: (() -> Unit)? = null,
    menuContent: (@Composable ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val isExpense = group.isExpense
    val isUtility = group.isUtility
    val isSalaryGroup = remember(group.items) {
        group.items.isNotEmpty() && group.items.all { it.isSalaryTransaction() }
    } && !LocalSalaryVisible.current
    val brand = remember(group.provider, group.category) {
        UtilityBrandCatalog.resolve(provider = group.provider, category = group.category)
    }
    val accentColor = when {
        isUtility -> brand.primaryColor
        isExpense -> CategoryIconCatalog.resolve(group.category).color
        else -> IncomeGreen
    }
    val sparkSeries = remember(group.items) {
        if (group.items.size >= 2) {
            group.items
                .sortedBy { if (isExpense) it.effectiveBillingDateEpoch() else it.paymentDateEpoch }
                .takeLast(8)
                .map { it.amountTry }
        } else emptyList()
    }
    val countLabel = if (isExpense) {
        if (isEn) "${group.items.size} bills" else "${group.items.size} fatura"
    } else {
        if (isEn) "${group.items.size} entries" else "${group.items.size} kayıt"
    }
    val latestDateText = FinanceFormatters.formatDate(group.latestEpoch, timeZoneId)

    val clickMod = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }

    FintechSurfaceCard(
        accentColor = accentColor,
        borderColor = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isDragging -> MaterialTheme.colorScheme.primary
            isHighlighted -> MaterialTheme.colorScheme.secondary
            else -> accentColor.copy(alpha = 0.42f)
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                when {
                    isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                    isHighlighted -> Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(22.dp))
                    else -> Modifier
                }
            )
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val iconClickMod = if (onIconClick != null || onIconLongClick != null) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .combinedClickable(
                                onClick = { onIconClick?.invoke() ?: onClick() },
                                onLongClick = { onIconLongClick?.invoke() }
                            )
                    } else Modifier
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = iconModifier.then(iconClickMod)
                    ) {
                        if (isUtility) {
                            UtilityBrandBadge(
                                provider = group.provider,
                                category = group.category,
                                size = 40.dp
                            )
                        } else {
                            CategoryIconBadge(
                                category = group.category,
                                size = 40.dp
                            )
                        }
                        if (selectionOrder >= 0) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .size(18.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            ) {
                                Text(
                                    text = "${selectionOrder + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isPinned) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (isEn) "Pinned" else "Sabitlendi",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (isLocked) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = if (isEn) "Locked" else "Kilitli",
                                    tint = WarningAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StatusPill(text = countLabel, tint = accentColor)
                        }
                        Text(
                            text = buildString {
                                append(if (isEn) "Regular" else "Düzenli")
                                append(" • ${localizedCategoryName(group.category, lang)}")
                                if (group.hasAutoPay) append(if (isEn) " • Auto" else " • Oto")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (group.allHidden || isSalaryGroup) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.VisibilityOff,
                                contentDescription = if (isEn) "Hidden" else "Gizli",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isSalaryGroup) {
                                Text(
                                    text = "•••••• ₺",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Text(
                            text = (if (isExpense) "" else "+") + FinanceFormatters.formatMoney(
                                group.items.filterNot { it.hidden }.sumOf { it.amountTry }
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpense) ExpenseRed else IncomeGreen,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        if (group.items.size >= 2) {
                            Text(
                                text = "${if (isEn) "Avg" else "Ort"}: ${FinanceFormatters.formatMoney(group.avgAmountTry)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isExpense) {
                        "${if (isEn) "Last Issue" else "Son Kesilme"}: $latestDateText"
                    } else {
                        "${if (isEn) "Last Entry" else "Son Kayıt"}: $latestDateText"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUtility && group.totalConsumption > 0.0 && !group.allHidden) {
                        StatusPill(
                            text = "${"%.1f".format(group.totalConsumption)} ${group.primaryUnit}",
                            tint = InfoBlue
                        )
                    }
                    if (sparkSeries.size >= 2 && !group.allHidden && !isSalaryGroup) {
                        CompactSparklineChart(
                            startRate = sparkSeries.first(),
                            endRate = sparkSeries.last(),
                            series = sparkSeries,
                            isFavorableWhenUp = !isExpense,
                            modifier = Modifier.size(width = 50.dp, height = 20.dp)
                        )
                    }
                    if (onTogglePin != null) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.testTag("group_pin_${group.groupKey}")
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) (if (isEn) "Unpin" else "Sabitlemeyi kaldır") else (if (isEn) "Pin to Top" else "En başa sabitle"),
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onOpenMenu != null && menuContent != null) {
                        Box {
                            IconButton(
                                onClick = onOpenMenu,
                                modifier = Modifier.testTag("group_menu_${group.groupKey}")
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (isEn) "Group actions" else "İşlem seçenekleri"
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { onDismissMenu?.invoke() },
                                content = menuContent
                            )
                        }
                    }
                }
            }
        }
    }
}
