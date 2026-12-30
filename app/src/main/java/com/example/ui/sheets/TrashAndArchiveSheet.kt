package com.example.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.isSalaryTransaction
import com.example.ui.components.AppHaptics
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.components.StatusPill
import com.example.ui.components.smoothSectionTransition
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalSalaryVisible
import com.example.ui.i18n.localizedCategoryName
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.viewmodel.FinanceViewModel

private data class TrashDetailPayload(
    val title: String,
    val lines: List<Pair<String, String>>,
    val onRestore: () -> Unit,
    val onDeleteForever: () -> Unit
)

private data class BulkDeleteConfirmState(
    val keys: Set<String>,
    val isAll: Boolean,
    val isTrash: Boolean
)

@Composable
fun TrashAndArchiveSheet(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    initialTab: Int = 0, // 0 = Çöp Kutusu, 1 = Arşiv
    expandOrigin: androidx.compose.ui.geometry.Offset = androidx.compose.ui.geometry.Offset(0.5f, 0.5f),
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = stringsFor(lang)
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var detailPayload by remember { mutableStateOf<TrashDetailPayload?>(null) }

    PullDownSheetContainer(
        title = strings.archiveAndTrash,
        expandOrigin = expandOrigin,
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val view = LocalView.current
            TabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = {
                        if (tab != 0) AppHaptics.tick(view)
                        tab = 0
                    },
                    text = { Text(strings.trashButtonLabel) }
                )
                Tab(
                    selected = tab == 1,
                    onClick = {
                        if (tab != 1) AppHaptics.tick(view)
                        tab = 1
                    },
                    text = { Text(strings.archiveButtonLabel) }
                )
            }

            AnimatedContent(
                targetState = tab,
                transitionSpec = { smoothSectionTransition(forward = targetState >= initialState) },
                label = "trash_archive_sheet_tab"
            ) { activeTab ->
                TrashArchiveTabBody(
                    activeTab = activeTab,
                    viewModel = viewModel,
                    transactions = transactions,
                    debts = debts,
                    accounts = accounts,
                    keyPrefix = "sh",
                    onShowDetail = { detailPayload = it }
                )
            }
        }
    }

    detailPayload?.let { payload ->
        TrashDetailDialog(
            payload = payload,
            isEn = lang == AppLanguage.EN,
            onDismiss = { detailPayload = null }
        )
    }
}

@Composable
fun TrashArchiveStandalonePage(
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    initialTab: Int = 0, // 0 = Çöp Kutusu, 1 = Arşiv
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var detailPayload by remember { mutableStateOf<TrashDetailPayload?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text(if (isEn) "← Back" else "← Geri")
            }
            Text(
                text = if (tab == 0) strings.trashButtonLabel else strings.archiveButtonLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(56.dp))
        }

        val pageView = LocalView.current
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = {
                    if (tab != 0) AppHaptics.tick(pageView)
                    tab = 0
                },
                text = { Text(strings.trashButtonLabel) }
            )
            Tab(
                selected = tab == 1,
                onClick = {
                    if (tab != 1) AppHaptics.tick(pageView)
                    tab = 1
                },
                text = { Text(strings.archiveButtonLabel) }
            )
        }

        AnimatedContent(
            targetState = tab,
            transitionSpec = { smoothSectionTransition(forward = targetState >= initialState) },
            label = "trash_archive_page_tab",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            TrashArchiveTabBody(
                activeTab = activeTab,
                viewModel = viewModel,
                transactions = transactions,
                debts = debts,
                accounts = accounts,
                keyPrefix = "st",
                modifier = Modifier.fillMaxWidth(),
                onShowDetail = { detailPayload = it }
            )
        }
    }

    detailPayload?.let { payload ->
        TrashDetailDialog(
            payload = payload,
            isEn = isEn,
            onDismiss = { detailPayload = null }
        )
    }
}

@Composable
private fun TrashArchiveTabBody(
    activeTab: Int,
    viewModel: FinanceViewModel,
    transactions: List<FinanceTransaction>,
    debts: List<DebtRecord>,
    accounts: List<BankAccount>,
    keyPrefix: String,
    modifier: Modifier = Modifier,
    onShowDetail: (TrashDetailPayload) -> Unit
) {
    val lang = LocalAppLanguage.current
    val salaryVisible = LocalSalaryVisible.current
    val isEn = lang == AppLanguage.EN
    val isTrash = activeTab == 0
    val view = LocalView.current

    val txList = remember(transactions, activeTab) {
        if (isTrash) transactions.filter { it.deleted } else transactions.filter { !it.deleted && it.archived }
    }
    val debtList = remember(debts, activeTab) {
        if (isTrash) debts.filter { it.deleted } else debts.filter { !it.deleted && it.archived }
    }
    val accList = remember(accounts, activeTab) {
        if (isTrash) accounts.filter { it.deleted } else accounts.filter { !it.deleted && it.archived }
    }

    val allKeys = remember(txList, debtList, accList) {
        buildSet {
            txList.forEach { add("tx_${it.id}") }
            debtList.forEach { add("debt_${it.id}") }
            accList.forEach { add("acc_${it.id}") }
        }
    }
    val totalCount = allKeys.size

    var selectedKeys by remember(activeTab) { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf<BulkDeleteConfirmState?>(null) }

    LaunchedEffect(allKeys) {
        val pruned = selectedKeys.intersect(allKeys)
        if (pruned.size != selectedKeys.size) {
            selectedKeys = pruned
        }
    }

    val toggleKey: (String) -> Unit = { key ->
        AppHaptics.tick(view)
        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
    }

    val datePrefix = if (isTrash) {
        if (isEn) "Deleted At: " else "Silinme Tarihi: "
    } else {
        if (isEn) "Archived At: " else "Arşivlenme Tarihi: "
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (totalCount == 0) {
            Text(
                text = if (isTrash) {
                    if (isEn) "Trash is empty." else "Çöp kutusu boş."
                } else {
                    if (isEn) "No archived records." else "Arşivlenmiş kayıt bulunmuyor."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            // Select-All row
            val allSelected = selectedKeys.size == totalCount && totalCount > 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                AppHaptics.tick(view)
                                selectedKeys = if (checked) allKeys else emptySet()
                            },
                            modifier = Modifier.testTag(
                                if (isTrash) "trash_select_all_checkbox" else "archive_select_all_checkbox"
                            )
                        )
                        Text(
                            text = if (selectedKeys.isNotEmpty()) {
                                if (isEn) "${selectedKeys.size}/$totalCount selected" else "${selectedKeys.size}/$totalCount seçili"
                            } else {
                                if (isEn) "Select all ($totalCount)" else "Tümünü Seç ($totalCount)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (selectedKeys.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                AppHaptics.tick(view)
                                selectedKeys = emptySet()
                            },
                            modifier = Modifier.testTag(
                                if (isTrash) "trash_clear_selection_button" else "archive_clear_selection_button"
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isEn) "Clear selection" else "Seçimi temizle",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Always-available Bulk All buttons: Restore All & Delete All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        AppHaptics.tap(view)
                        if (isTrash) viewModel.restoreAllTrash() else viewModel.restoreAllArchive()
                        selectedKeys = emptySet()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (isTrash) "trash_restore_all_button" else "archive_restore_all_button")
                ) {
                    Icon(
                        if (isTrash) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Unarchive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isEn) "Restore All" else "Tümünü Geri Yükle",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = {
                        AppHaptics.tap(view)
                        confirmDelete = BulkDeleteConfirmState(
                            keys = allKeys,
                            isAll = true,
                            isTrash = isTrash
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (isTrash) "trash_delete_all_button" else "archive_delete_all_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isEn) "Delete All" else "Tümünü Sil",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Dynamic Selected-Items action bar (appears smoothly when 1+ item is checked)
            AnimatedVisibility(
                visible = selectedKeys.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isTrash) "trash_selection_action_bar" else "archive_selection_action_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                AppHaptics.tap(view)
                                val toRestore = selectedKeys
                                selectedKeys = emptySet()
                                viewModel.restoreTrashArchiveItems(toRestore, fromTrash = isTrash)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (isTrash) "trash_restore_selected_button" else "archive_restore_selected_button")
                        ) {
                            Icon(
                                if (isTrash) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Unarchive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isEn) "Restore (${selectedKeys.size})" else "Seçilenleri Geri Yükle (${selectedKeys.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                AppHaptics.tap(view)
                                confirmDelete = BulkDeleteConfirmState(
                                    keys = selectedKeys,
                                    isAll = false,
                                    isTrash = isTrash
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ExpenseRed,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (isTrash) "trash_delete_selected_button" else "archive_delete_selected_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isEn) "Delete (${selectedKeys.size})" else "Seçilenleri Sil (${selectedKeys.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(txList, key = { "${keyPrefix}_tx_${it.id}" }) { tx ->
                    val itemKey = "tx_${tx.id}"
                    val isSelected = itemKey in selectedKeys
                    val dateEpoch = if (isTrash) (tx.deletedAtEpoch ?: tx.paymentDateEpoch) else (tx.archivedAtEpoch ?: tx.paymentDateEpoch)
                    val restoreAction = {
                        if (isTrash) viewModel.trashTransaction(tx.id, false)
                        else viewModel.archiveTransaction(tx.id, false)
                    }
                    val deleteAction = { viewModel.deleteTransactionPermanently(tx.id) }
                    val maskSalary = tx.isSalaryTransaction() && !salaryVisible
                    val displayAmount = if (maskSalary) "•••••• ₺" else FinanceFormatters.formatMoney(tx.amount, tx.currency)
                    val displayAmountTry = if (maskSalary) "•••••• ₺" else FinanceFormatters.formatMoney(tx.amountTry)

                    TrashArchiveItemCard(
                        title = tx.title,
                        subtitle = "${localizedCategoryName(tx.category, lang)} • $displayAmountTry",
                        dateLabel = datePrefix + FinanceFormatters.formatDateTime(dateEpoch),
                        isTrash = isTrash,
                        isEn = isEn,
                        isSelected = isSelected,
                        selectionMode = selectedKeys.isNotEmpty(),
                        onToggleSelect = { toggleKey(itemKey) },
                        onShowDetail = {
                            onShowDetail(
                                TrashDetailPayload(
                                    title = tx.title,
                                    lines = buildList {
                                        add((if (isEn) "Type" else "Tür") to tx.kindEnum.label)
                                        add((if (isEn) "Category" else "Kategori") to localizedCategoryName(tx.category, lang))
                                        add((if (isEn) "Amount" else "Tutar") to displayAmount)
                                        add((if (isEn) "TRY Total" else "TL Karşılığı") to displayAmountTry)
                                        add((if (isEn) "Payment Date" else "Ödeme Tarihi") to FinanceFormatters.formatDate(tx.paymentDateEpoch))
                                        if (!tx.notes.isNullOrBlank()) add((if (isEn) "Notes" else "Not") to tx.notes)
                                    },
                                    onRestore = restoreAction,
                                    onDeleteForever = deleteAction
                                )
                            )
                        },
                        onRestore = restoreAction,
                        onPermanentDelete = deleteAction
                    )
                }
                items(debtList, key = { "${keyPrefix}_debt_${it.id}" }) { d ->
                    val itemKey = "debt_${d.id}"
                    val isSelected = itemKey in selectedKeys
                    val dateEpoch = if (isTrash) (d.deletedAtEpoch ?: d.borrowDateEpoch) else (d.archivedAtEpoch ?: d.borrowDateEpoch)
                    val isClosed = d.isCompletedLoan()
                    val sub = if (d.isInstallmentLoan() && isClosed) {
                        "${d.personOrBank} • ${d.installmentCount}/${d.installmentCount} ${if (isEn) "paid" else "taksit ödendi"}"
                    } else {
                        "${d.personOrBank} • ${FinanceFormatters.formatMoney(d.remainingAmount, d.currency)}"
                    }
                    val restoreAction = {
                        if (isTrash) viewModel.trashDebt(d.id, false)
                        else viewModel.archiveDebt(d.id, false)
                    }
                    val deleteAction = { viewModel.deleteDebtPermanently(d.id) }

                    TrashArchiveItemCard(
                        title = d.title,
                        subtitle = sub,
                        dateLabel = datePrefix + FinanceFormatters.formatDateTime(dateEpoch),
                        isTrash = isTrash,
                        isEn = isEn,
                        isFrozenCompleted = isClosed && !isTrash,
                        isSelected = isSelected,
                        selectionMode = selectedKeys.isNotEmpty(),
                        onToggleSelect = { toggleKey(itemKey) },
                        onShowDetail = {
                            onShowDetail(
                                TrashDetailPayload(
                                    title = d.title,
                                    lines = buildList {
                                        add((if (isEn) "Direction" else "Yön") to d.directionEnum.label)
                                        add((if (isEn) "Party" else "Kişi / Banka") to d.personOrBank)
                                        add((if (isEn) "Original" else "İlk Tutar") to FinanceFormatters.formatMoney(d.originalAmount, d.currency))
                                        add((if (isEn) "Remaining" else "Kalan Tutar") to FinanceFormatters.formatMoney(d.remainingAmount, d.currency))
                                        if (d.isInstallmentLoan()) {
                                            add((if (isEn) "Installments" else "Taksit") to "${d.paidInstallments ?: 0}/${d.installmentCount ?: 0}")
                                        }
                                        if (!d.notes.isNullOrBlank()) add((if (isEn) "Notes" else "Not") to d.notes)
                                    },
                                    onRestore = restoreAction,
                                    onDeleteForever = deleteAction
                                )
                            )
                        },
                        onRestore = restoreAction,
                        onPermanentDelete = deleteAction
                    )
                }
                items(accList, key = { "${keyPrefix}_acc_${it.id}" }) { a ->
                    val itemKey = "acc_${a.id}"
                    val isSelected = itemKey in selectedKeys
                    val dateEpoch = if (isTrash) (a.deletedAtEpoch ?: System.currentTimeMillis()) else (a.archivedAtEpoch ?: System.currentTimeMillis())
                    val restoreAction = {
                        if (isTrash) viewModel.trashAccount(a.id, false)
                        else viewModel.archiveAccount(a.id, false)
                    }
                    val deleteAction = { viewModel.deleteAccountPermanently(a.id) }

                    TrashArchiveItemCard(
                        title = "${a.bankName} - ${a.accountName}",
                        subtitle = FinanceFormatters.formatMoney(a.balance),
                        dateLabel = datePrefix + FinanceFormatters.formatDateTime(dateEpoch),
                        isTrash = isTrash,
                        isEn = isEn,
                        isSelected = isSelected,
                        selectionMode = selectedKeys.isNotEmpty(),
                        onToggleSelect = { toggleKey(itemKey) },
                        onShowDetail = {
                            onShowDetail(
                                TrashDetailPayload(
                                    title = "${a.bankName} - ${a.accountName}",
                                    lines = listOf(
                                        (if (isEn) "Type" else "Hesap Tipi") to a.typeEnum.label,
                                        (if (isEn) "Balance" else "Bakiye") to FinanceFormatters.formatMoney(a.balance, a.currency),
                                        (if (isEn) "Debt" else "Güncel Borç") to FinanceFormatters.formatMoney(a.currentDebt, a.currency),
                                        (if (isEn) "Last 4" else "Son 4 Hane") to (a.last4Digits ?: "-")
                                    ),
                                    onRestore = restoreAction,
                                    onDeleteForever = deleteAction
                                )
                            )
                        },
                        onRestore = restoreAction,
                        onPermanentDelete = deleteAction
                    )
                }
            }
        }
    }

    confirmDelete?.let { req ->
        val count = req.keys.size
        val sectionName = if (req.isTrash) (if (isEn) "trash" else "çöp kutusu") else (if (isEn) "archive" else "arşiv")
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = {
                Text(
                    text = if (req.isAll) {
                        if (isEn) "Delete all items?" else "Tüm kayıtlar silinsin mi?"
                    } else {
                        if (isEn) "Delete $count selected item(s)?" else "Seçili $count kayıt silinsin mi?"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isEn) {
                        "$count record(s) from $sectionName will be permanently deleted. This action cannot be undone."
                    } else {
                        "$sectionName bölümündeki $count kayıt kalıcı olarak silinecek. Bu işlem geri alınamaz."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = null
                        selectedKeys = emptySet()
                        viewModel.deleteTrashArchiveItemsPermanently(req.keys)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_bulk_permanent_delete_button")
                ) {
                    Text(if (isEn) "Delete Permanently" else "Kalıcı Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text(if (isEn) "Cancel" else "Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun TrashDetailDialog(
    payload: TrashDetailPayload,
    isEn: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(payload.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                payload.lines.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                payload.onRestore()
                onDismiss()
            }) { Text(if (isEn) "Restore" else "Geri Yükle") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    payload.onDeleteForever()
                    onDismiss()
                }) { Text(if (isEn) "Delete" else "Kalıcı Sil", color = ExpenseRed) }
                TextButton(onClick = onDismiss) { Text(if (isEn) "Close" else "Kapat") }
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrashArchiveItemCard(
    title: String,
    subtitle: String,
    dateLabel: String,
    isTrash: Boolean,
    isEn: Boolean,
    isFrozenCompleted: Boolean = false,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onToggleSelect: () -> Unit,
    onShowDetail: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    isFrozenCompleted -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
            ),
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isFrozenCompleted && !isSelected) 0.65f else 1f)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = {
                        if (selectionMode) onToggleSelect() else onShowDetail()
                    },
                    onLongClick = onToggleSelect
                )
        ) {
            Column(Modifier.padding(start = 4.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() }
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isFrozenCompleted) {
                                StatusPill(
                                    text = if (isEn) "Paid / Closed" else "Kapatıldı",
                                    tint = IncomeGreen
                                )
                            }
                        }
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = if (isEn) "More actions" else "Daha fazla",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!selectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestore,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isTrash) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Unarchive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Restore" else "Geri Yükle", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPermanentDelete,
                            border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (isEn) "Delete" else "Sil", maxLines = 1)
                        }
                    }
                }
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isEn) "View Details" else "Detayları Gör") },
                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onShowDetail()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEn) "Restore" else "Geri Yükle") },
                leadingIcon = { Icon(if (isTrash) Icons.Rounded.RestoreFromTrash else Icons.Rounded.Unarchive, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onRestore()
                }
            )
            DropdownMenuItem(
                text = { Text(if (isEn) "Delete Permanently" else "Kalıcı Sil", color = ExpenseRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ExpenseRed) },
                onClick = {
                    menuOpen = false
                    onPermanentDelete()
                }
            )
        }
    }
}
