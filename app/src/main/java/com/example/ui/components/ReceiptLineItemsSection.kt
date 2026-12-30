package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAddAlt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.FamilyMember
import com.example.model.FinanceFormatters
import com.example.model.ReceiptItemAssignment
import com.example.model.ReceiptLineItem
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.WarningAmber
import java.util.UUID
import kotlin.math.abs

/**
 * Displays saved itemized receipt/invoice rows inside TransactionDetailDialog:
 * - Product name, quantity/unit, unit price, line total, and individual VAT % pill
 * - Family member assignment chips (supports full or partial quantity per member)
 * - Manual "+ Ürün Ekle" affordance so users can also add missing lines
 */
@Composable
fun ReceiptLineItemsSection(
    items: List<ReceiptLineItem>,
    currency: String,
    parentAmount: Double,
    familyMembers: List<FamilyMember>,
    onUpdateLineItems: (List<ReceiptLineItem>) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    var assignTarget by remember { mutableStateOf<ReceiptLineItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalAssigned = remember(items) { items.sumOf { it.totalAssignedAmount() } }
    val memberTotals = remember(items) {
        items.flatMap { it.assignments }
            .filter { it.memberName.isNotBlank() && it.amount > 0.0 }
            .groupBy { it.memberName.trim() }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    ModalSectionCard(accentColor = InfoBlue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = InfoBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isEn) {
                        "Receipt Items (${items.size})"
                    } else {
                        "Fiş / Fatura Ürünleri (${items.size})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("receipt_add_line_item_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text(if (isEn) "Add Item" else "Ürün Ekle", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (items.isEmpty()) {
            Text(
                text = if (isEn) {
                    "No itemized lines were saved for this transaction. Tap 'Add Item' to record products and assign them to family members."
                } else {
                    "Bu işleme ait kayıtlı ürün satırı bulunmuyor. 'Ürün Ekle' ile ürünleri girip KDV oranlarını görebilir ve aile üyelerine atayabilirsiniz."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            items.forEachIndexed { index, item ->
                val isDiscount = item.isDiscount
                val vatTint = when {
                    isDiscount -> IncomeGreen
                    item.vatRate >= 18.0 -> ExpenseRed
                    item.vatRate >= 8.0 -> WarningAmber
                    item.vatRate > 0.0 -> InfoBlue
                    else -> MaterialTheme.colorScheme.outline
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDiscount) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val qtyText = formatReceiptQty(item.quantity, item.unit)
                                Text(
                                    text = if (isDiscount) {
                                        if (isEn) "Discount" else "İndirim"
                                    } else if (abs(item.quantity - 1.0) > 0.001 || item.unit != "Adet") {
                                        "$qtyText × ${FinanceFormatters.formatMoney(abs(item.unitPrice), currency)}"
                                    } else {
                                        qtyText
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(
                                    text = "${if (isEn) "VAT" else "KDV"} %${formatVatRateCompact(item.vatRate)}",
                                    tint = vatTint
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FinanceFormatters.formatMoney(item.totalPrice, currency),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDiscount) IncomeGreen else MaterialTheme.colorScheme.onSurface
                            )
                            if (item.vatAmount != 0.0) {
                                Text(
                                    text = "${if (isEn) "VAT" else "KDV"} ${FinanceFormatters.formatMoney(abs(item.vatAmount), currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Existing family member assignment chips + assign action
                    if (!isDiscount) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item.assignments.forEach { share ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = InfoBlue.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.35f)),
                                    onClick = { assignTarget = item }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val displayAssignee = assigneeDisplayLabel(share.memberName, isEn)
                                        Text(
                                            text = "$displayAssignee: ${formatReceiptQty(share.quantity, item.unit)} (${FinanceFormatters.formatMoney(share.amount, currency)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InfoBlue,
                                            maxLines = 1
                                        )
                                        IconButton(
                                            onClick = {
                                                val updated = items.map { existing ->
                                                    if (existing.id == item.id) {
                                                        existing.copy(
                                                            assignments = existing.assignments.filterNot {
                                                                it.memberName.equals(share.memberName, ignoreCase = true)
                                                            }
                                                        )
                                                    } else existing
                                                }
                                                onUpdateLineItems(updated)
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = if (isEn) "Remove assignment" else "Atamayı kaldır",
                                                tint = InfoBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (item.remainingQuantity() > 0.001) {
                                OutlinedButton(
                                    onClick = { assignTarget = item },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("receipt_assign_item_${index}")
                                ) {
                                    Icon(Icons.Rounded.PersonAddAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (item.assignments.isEmpty()) {
                                            if (isEn) "Assign to Family" else "Aileye Ata"
                                        } else {
                                            if (isEn) "Assign More" else "Kalanı Ata"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }

            if (memberTotals.isNotEmpty()) {
                HorizontalDivider(color = InfoBlue.copy(alpha = 0.25f))
                val householdRemainder = (parentAmount - totalAssigned).coerceAtLeast(0.0)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isEn) "Family Allocation Summary" else "Aile Dağılım Özeti",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = InfoBlue
                    )
                    memberTotals.forEach { (memberName, sum) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(assigneeDisplayLabel(memberName, isEn), style = MaterialTheme.typography.labelSmall)
                            Text(
                                FinanceFormatters.formatMoney(sum, currency),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InfoBlue
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            if (isEn) "Unassigned Remainder" else "Atanmamış Kalan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            FinanceFormatters.formatMoney(householdRemainder, currency),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    assignTarget?.let { target ->
        AssignLineItemDialog(
            item = target,
            currency = currency,
            familyMembers = familyMembers,
            onDismiss = { assignTarget = null },
            onSave = { updatedItem ->
                val updated = items.map { if (it.id == updatedItem.id) updatedItem else it }
                onUpdateLineItems(updated)
                assignTarget = null
            }
        )
    }

    if (showAddDialog) {
        ReceiptLineItemEditorDialog(
            currency = currency,
            existingItem = null,
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                onUpdateLineItems(items + newItem)
                showAddDialog = false
            }
        )
    }
}

/**
 * Compact receipt/invoice line-item card used in scan summaries, scan adjustment forms,
 * batch receipt editors, and the transaction edit dialog.
 */
@Composable
fun ReceiptLineItemsPreviewCard(
    items: List<ReceiptLineItem>,
    currency: String,
    editable: Boolean = false,
    modifier: Modifier = Modifier,
    onUpdateItems: ((List<ReceiptLineItem>) -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ReceiptLineItem?>(null) }

    val canEdit = editable && onUpdateItems != null
    val lineSum = remember(items) { items.sumOf { it.totalPrice } }
    val vatSum = remember(items) { items.sumOf { it.vatAmount } }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = InfoBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isEn) "Receipt Items (${items.size})" else "Fiş Kalemleri (${items.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfoBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (canEdit) {
                    TextButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("preview_add_line_item_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(if (isEn) "Add" else "Ürün Ekle", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = if (isEn) {
                        "No line items detected yet. Tap 'Add' to enter products manually."
                    } else {
                        "Henüz fiş kalemi bulunmuyor. 'Ürün Ekle' ile manuel ekleyebilirsiniz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEachIndexed { index, item ->
                    val isDiscount = item.isDiscount
                    val vatTint = when {
                        isDiscount -> IncomeGreen
                        item.vatRate >= 18.0 -> ExpenseRed
                        item.vatRate >= 8.0 -> WarningAmber
                        item.vatRate > 0.0 -> InfoBlue
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (canEdit) Modifier.clickable { editingItem = item } else Modifier
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDiscount) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isDiscount) {
                                        if (isEn) "Discount" else "İndirim"
                                    } else {
                                        val qtyLabel = formatReceiptQty(item.quantity, item.unit)
                                        if (item.unitPrice > 0.0 && abs(item.quantity - 1.0) > 0.001) {
                                            "$qtyLabel × ${FinanceFormatters.formatMoney(item.unitPrice, currency)}"
                                        } else {
                                            qtyLabel
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = vatTint.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${if (isEn) "VAT" else "KDV"} %${formatVatRateCompact(item.vatRate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = vatTint,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FinanceFormatters.formatMoney(item.totalPrice, currency),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDiscount) IncomeGreen else MaterialTheme.colorScheme.onSurface
                            )
                            if (item.vatAmount != 0.0) {
                                Text(
                                    text = "${if (isEn) "VAT" else "KDV"} ${FinanceFormatters.formatMoney(abs(item.vatAmount), currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (canEdit) {
                            IconButton(
                                onClick = { editingItem = item },
                                modifier = Modifier.testTag("preview_edit_item_$index")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = if (isEn) "Edit item" else "Ürünü düzenle",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onUpdateItems?.invoke(items.filterNot { it.id == item.id }) },
                                modifier = Modifier.testTag("preview_delete_item_$index")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = if (isEn) "Remove item" else "Ürünü sil",
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }

                HorizontalDivider(color = InfoBlue.copy(alpha = 0.25f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) {
                            "Items Total • VAT ${FinanceFormatters.formatMoney(abs(vatSum), currency)}"
                        } else {
                            "Kalem Toplamı • KDV ${FinanceFormatters.formatMoney(abs(vatSum), currency)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FinanceFormatters.formatMoney(lineSum, currency),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfoBlue
                    )
                }
            }
        }
    }

    if (showAddDialog && onUpdateItems != null) {
        ReceiptLineItemEditorDialog(
            currency = currency,
            existingItem = null,
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                onUpdateItems(items + newItem)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { current ->
        if (onUpdateItems != null) {
            ReceiptLineItemEditorDialog(
                currency = currency,
                existingItem = current,
                onDismiss = { editingItem = null },
                onSave = { updatedItem ->
                    onUpdateItems(items.map { if (it.id == updatedItem.id) updatedItem else it })
                    editingItem = null
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssignLineItemDialog(
    item: ReceiptLineItem,
    currency: String,
    familyMembers: List<FamilyMember>,
    onDismiss: () -> Unit,
    onSave: (ReceiptLineItem) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    val candidateOptions = remember(familyMembers, item, isEn) {
        buildList<Pair<String, String>> {
            add("Kendim" to (if (isEn) "Self" else "Kendim"))
            add("Aile" to (if (isEn) "Family" else "Aile"))
            familyMembers.forEach { fm ->
                val clean = fm.name.trim()
                if (clean.isNotEmpty() && none { it.first.equals(clean, ignoreCase = true) }) {
                    add(clean to clean)
                }
            }
            item.assignments.forEach { share ->
                val clean = share.memberName.trim()
                if (clean.isNotEmpty() && none { it.first.equals(clean, ignoreCase = true) }) {
                    add(clean to assigneeDisplayLabel(clean, isEn))
                }
            }
        }
    }

    var selectedMember by remember {
        mutableStateOf(
            item.assignments.firstOrNull()?.memberName?.trim()?.takeIf { it.isNotEmpty() }
                ?: candidateOptions.first().first
        )
    }
    val selectedDisplayLabel = candidateOptions.firstOrNull {
        it.first.equals(selectedMember, ignoreCase = true)
    }?.second ?: assigneeDisplayLabel(selectedMember, isEn)
    val existingForSelected = item.assignments.firstOrNull { it.memberName.equals(selectedMember, ignoreCase = true) }
    val maxAvailableQty = remember(item, selectedMember) {
        val otherAssigned = item.assignments
            .filterNot { it.memberName.equals(selectedMember, ignoreCase = true) }
            .sumOf { it.quantity }
        (item.quantity - otherAssigned).coerceAtLeast(0.0)
    }

    var qtyText by remember(selectedMember) {
        val initial = existingForSelected?.quantity?.takeIf { it > 0.0 } ?: maxAvailableQty
        mutableStateOf(formatEditableQty(initial))
    }

    val isWeightUnit = item.unit.lowercase() in setOf("kg", "lt", "l", "g")
    val step = if (isWeightUnit) 0.25 else 1.0
    val parsedQty = parseFlexibleQty(qtyText).coerceIn(0.0, maxAvailableQty)
    val computedAmount = if (item.quantity > 0.0) {
        Math.round((item.totalPrice * (parsedQty / item.quantity)) * 100.0) / 100.0
    } else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = if (isEn) "Assign Item" else "Ürünü Ata",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${item.name} • ${formatReceiptQty(item.quantity, item.unit)} (${FinanceFormatters.formatMoney(item.totalPrice, currency)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isEn) "Who Is This For?" else "Kimin İçin Alındı?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    candidateOptions.forEach { (key, label) ->
                        val chipIcon = when {
                            key.equals("Kendim", ignoreCase = true) -> Icons.Rounded.Person
                            key.equals("Aile", ignoreCase = true) -> Icons.Rounded.Groups
                            else -> null
                        }
                        FilterChip(
                            selected = selectedMember.equals(key, ignoreCase = true),
                            onClick = { selectedMember = key },
                            leadingIcon = chipIcon?.let { icon ->
                                { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("assign_chip_${key.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                if (familyMembers.isEmpty()) {
                    Text(
                        text = if (isEn) {
                            "Tip: You can add family members in the Income/Budget → Family tab."
                        } else {
                            "İpucu: Özel aile üyelerini Gelir/Bütçe → Aile sekmesinden ekleyebilirsiniz."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber
                    )
                }

                Text(
                    text = if (isEn) {
                        "Quantity (${item.unit}) — max ${formatEditableQty(maxAvailableQty)}"
                    } else {
                        "Miktar (${item.unit}) — en fazla ${formatEditableQty(maxAvailableQty)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (parsedQty - step).coerceAtLeast(0.0)
                            qtyText = formatEditableQty(next)
                        },
                        modifier = Modifier.testTag("assign_qty_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = if (isEn) "Decrease" else "Azalt")
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { raw ->
                            qtyText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("assign_qty_input")
                    )
                    IconButton(
                        onClick = {
                            val next = (parsedQty + step).coerceAtMost(maxAvailableQty)
                            qtyText = formatEditableQty(next)
                        },
                        modifier = Modifier.testTag("assign_qty_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = if (isEn) "Increase" else "Artır")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = abs(parsedQty - maxAvailableQty) <= 0.001,
                        onClick = { qtyText = formatEditableQty(maxAvailableQty) },
                        label = { Text(if (isEn) "All" else "Tümü") }
                    )
                    if (maxAvailableQty > 0.0) {
                        val half = Math.round((maxAvailableQty / 2.0) * 1000.0) / 1000.0
                        FilterChip(
                            selected = abs(parsedQty - half) <= 0.001,
                            onClick = { qtyText = formatEditableQty(half) },
                            label = { Text(if (isEn) "Half" else "Yarısı") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfoBlue.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "$selectedDisplayLabel Charge" else "$selectedDisplayLabel Harcamasına",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = FinanceFormatters.formatMoney(computedAmount, currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfoBlue
                        )
                    }
                }
                if (existingForSelected != null) {
                    TextButton(
                        onClick = {
                            val remaining = item.assignments.filterNot { it.memberName.equals(selectedMember, ignoreCase = true) }
                            onSave(item.copy(assignments = remaining))
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Remove $selectedDisplayLabel" else "$selectedDisplayLabel Atamasını Kaldır")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "Vazgeç")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val others = item.assignments.filterNot { it.memberName.equals(selectedMember, ignoreCase = true) }
                    val updatedShares = if (parsedQty > 0.0 && computedAmount > 0.0) {
                        others + ReceiptItemAssignment(
                            memberName = selectedMember,
                            quantity = Math.round(parsedQty * 1000.0) / 1000.0,
                            amount = computedAmount
                        )
                    } else others
                    onSave(item.copy(assignments = updatedShares))
                },
                enabled = maxAvailableQty > 0.0,
                modifier = Modifier.testTag("assign_save_button")
            ) {
                Text(if (isEn) "Save" else "Kaydet")
            }
        }
    )
}

val RECEIPT_UNIT_OPTIONS = listOf(
    "Adet",
    "kg",
    "g",
    "L",
    "ml",
    "Paket",
    "Kutu",
    "Şişe",
    "Demet",
    "Porsiyon"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptLineItemEditorDialog(
    currency: String,
    existingItem: ReceiptLineItem? = null,
    onDismiss: () -> Unit,
    onSave: (ReceiptLineItem) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN

    val isEditing = existingItem != null
    var name by remember(existingItem?.id) { mutableStateOf(existingItem?.name.orEmpty()) }
    var qtyStr by remember(existingItem?.id) { mutableStateOf(existingItem?.let { formatEditableQty(it.quantity) } ?: "1") }
    var unit by remember(existingItem?.id) { mutableStateOf(normalizeReceiptUnit(existingItem?.unit)) }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var totalStr by remember(existingItem?.id) {
        mutableStateOf(
            existingItem?.let {
                formatEditableQty(abs(it.totalPrice))
            }.orEmpty()
        )
    }
    var vatStr by remember(existingItem?.id) {
        mutableStateOf(existingItem?.let { formatVatRateCompact(it.vatRate) } ?: "1")
    }

    val unitChoices = remember(unit) {
        if (RECEIPT_UNIT_OPTIONS.any { it.equals(unit, ignoreCase = true) }) RECEIPT_UNIT_OPTIONS
        else listOf(unit) + RECEIPT_UNIT_OPTIONS
    }

    val parsedQty = parseFlexibleQty(qtyStr).coerceAtLeast(0.001)
    val parsedTotal = parseFlexibleQty(totalStr)
    val parsedVat = parseFlexibleQty(vatStr).coerceIn(0.0, 100.0)
    val isDiscount = existingItem?.isDiscount == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = when {
                    isEditing && isEn -> "Edit Receipt Item"
                    isEditing -> "Fiş Ürününü Düzenle"
                    isEn -> "Add Receipt Item"
                    else -> "Fiş Ürünü Ekle"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Product Name" else "Ürün Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text(if (isEn) "Qty" else "Miktar") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ExposedDropdownMenuBox(
                        expanded = unitMenuExpanded,
                        onExpandedChange = { unitMenuExpanded = !unitMenuExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = unit,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isEn) "Unit" else "Birim") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("receipt_item_unit_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = unitMenuExpanded,
                            onDismissRequest = { unitMenuExpanded = false }
                        ) {
                            unitChoices.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        unit = option
                                        unitMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalStr,
                        onValueChange = { totalStr = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text(if (isEn) "Total ($currency)" else "Tutar ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = vatStr,
                        onValueChange = { vatStr = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text(if (isEn) "VAT %" else "KDV %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("0", "1", "10", "20").forEach { rate ->
                        FilterChip(
                            selected = vatStr == rate,
                            onClick = { vatStr = rate },
                            label = { Text("%$rate") }
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "Vazgeç") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val signedTotal = if (isDiscount) -parsedTotal else parsedTotal
                    val roundedTotal = Math.round(signedTotal * 100.0) / 100.0
                    val unitPrice = Math.round((roundedTotal / parsedQty) * 100.0) / 100.0
                    val vatAmt = if (parsedVat > 0.0) {
                        Math.round((roundedTotal * parsedVat / (100.0 + parsedVat)) * 100.0) / 100.0
                    } else 0.0
                    onSave(
                        ReceiptLineItem(
                            id = existingItem?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            quantity = parsedQty,
                            unit = unit.trim().ifBlank { "Adet" },
                            unitPrice = unitPrice,
                            totalPrice = roundedTotal,
                            vatRate = parsedVat,
                            vatAmount = vatAmt,
                            assignments = existingItem?.assignments ?: emptyList()
                        )
                    )
                },
                enabled = name.trim().length >= 2 && parsedTotal > 0.0
            ) {
                Text(
                    when {
                        isEditing && isEn -> "Save"
                        isEditing -> "Kaydet"
                        isEn -> "Add"
                        else -> "Ekle"
                    }
                )
            }
        }
    )
}

private fun normalizeReceiptUnit(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return "Adet"
    return when (clean.lowercase()) {
        "ad", "adet", "pcs", "pc", "ea" -> "Adet"
        "kg", "kilo", "kilogram" -> "kg"
        "g", "gr", "gram" -> "g"
        "l", "lt", "litre", "liter" -> "L"
        "ml" -> "ml"
        "pk", "pkt", "paket", "pack" -> "Paket"
        "kutu", "box" -> "Kutu"
        "şişe", "sise", "bottle" -> "Şişe"
        "demet" -> "Demet"
        "porsiyon" -> "Porsiyon"
        else -> clean
    }
}

internal fun formatReceiptQty(qty: Double, unit: String): String {
    val cleanQty = if (abs(qty - qty.toInt()) < 0.001) qty.toInt().toString()
    else "%.3f".format(qty).trimEnd('0').trimEnd(',').trimEnd('.')
    return "$cleanQty ${unit.ifBlank { "Adet" }}"
}

private fun formatEditableQty(qty: Double): String =
    if (abs(qty - qty.toInt()) < 0.001) qty.toInt().toString()
    else "%.3f".format(qty).trimEnd('0').trimEnd('.').trimEnd(',')

private fun formatVatRateCompact(rate: Double): String {
    val rounded = Math.round(rate * 100.0) / 100.0
    return if (abs(rounded - rounded.toInt()) < 0.005) rounded.toInt().toString()
    else "%.2f".format(rounded).trimEnd('0').trimEnd('.')
}

private fun assigneeDisplayLabel(raw: String, isEn: Boolean): String = when {
    raw.equals("Kendim", ignoreCase = true) || raw.equals("Kişisel", ignoreCase = true) || raw.equals("Personal", ignoreCase = true) ->
        if (isEn) "Self" else "Kendim"
    raw.equals("Aile", ignoreCase = true) || raw.equals("Family", ignoreCase = true) ->
        if (isEn) "Family" else "Aile"
    else -> raw
}

private fun parseFlexibleQty(raw: String): Double =
    raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
