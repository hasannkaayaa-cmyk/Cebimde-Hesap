package com.example.ui.components

import com.example.model.FinanceTransaction
import java.util.Locale

sealed interface TxListEntry {
    val key: String
    val sortOrder: Long
    val latestEpoch: Long
    val displayTitle: String
    val totalAmountTry: Double
    val allTransactions: List<FinanceTransaction>

    fun containsTxId(id: String?): Boolean =
        !id.isNullOrBlank() && allTransactions.any { it.id == id }

    data class Single(
        val tx: FinanceTransaction
    ) : TxListEntry {
        override val key: String = tx.id
        override val sortOrder: Long = tx.sortOrder
        override val latestEpoch: Long =
            if (tx.kind == "EXPENSE") tx.effectiveBillingDateEpoch() else tx.paymentDateEpoch
        override val displayTitle: String = tx.title
        override val totalAmountTry: Double = tx.amountTry
        override val allTransactions: List<FinanceTransaction> = listOf(tx)
    }

    data class RecurringGroup(
        val groupKey: String,
        val kind: String,
        val category: String,
        val provider: String?,
        val title: String,
        val items: List<FinanceTransaction>
    ) : TxListEntry {
        override val key: String = groupKey
        override val sortOrder: Long = items.maxOfOrNull { it.sortOrder } ?: 0L
        override val latestEpoch: Long = items.maxOfOrNull {
            if (kind == "EXPENSE") it.effectiveBillingDateEpoch() else it.paymentDateEpoch
        } ?: 0L
        override val displayTitle: String = title
        override val totalAmountTry: Double = items.sumOf { it.amountTry }
        override val allTransactions: List<FinanceTransaction> = items

        val isExpense: Boolean get() = kind == "EXPENSE"
        val isUtility: Boolean
            get() = isExpense && (UtilityBrandCatalog.isUtilityCategory(category) || !provider.isNullOrBlank())
        val totalConsumption: Double get() = items.sumOf { it.consumptionAmount ?: 0.0 }
        val primaryUnit: String
            get() = items.firstOrNull { !it.consumptionUnit.isNullOrBlank() }?.consumptionUnit?.let {
                UtilityBrandCatalog.normalizeUnit(it, category)
            } ?: UtilityBrandCatalog.defaultUnitForCategory(category)
        val hasHidden: Boolean get() = items.any { it.hidden }
        val allHidden: Boolean get() = items.isNotEmpty() && items.all { it.hidden }
        val hasVariableBill: Boolean get() = items.any { it.variableBill }
        val hasAutoPay: Boolean get() = items.any { it.autoPay }
        val avgAmountTry: Double get() = if (items.isNotEmpty()) totalAmountTry / items.size else 0.0
    }
}

object RecurringGrouping {
    private val trLocale = Locale("tr", "TR")

    private fun norm(raw: String?): String =
        raw.orEmpty().trim().lowercase(trLocale)
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("\\s+"), " ")

    fun groupKeyFor(tx: FinanceTransaction): String? {
        if (!tx.regular) return null
        if (tx.kind == "EXPENSE") {
            val detected = UtilityBrandCatalog.detectUtility(tx.title, tx.category, tx.utilityProvider)
            val normCat = detected?.category ?: UtilityBrandCatalog.normalizeUtilityCategory(tx.category).ifBlank { tx.category }
            val isUtil = UtilityBrandCatalog.isUtilityCategory(normCat) || !tx.utilityProvider.isNullOrBlank() || detected != null
            return if (isUtil) {
                val canonicalProvider = detected?.provider
                    ?: tx.utilityProvider?.trim()?.takeIf { it.isNotBlank() }
                    ?: tx.title.trim()
                "REG_EXP|${norm(normCat)}|${norm(canonicalProvider)}"
            } else {
                "REG_EXP|${norm(normCat)}|${norm(tx.title)}"
            }
        }
        if (tx.kind == "INCOME") {
            val normCat = norm(tx.category)
            return when {
                normCat == "maas" || normCat == "emekli maasi" -> "REG_INC|$normCat"
                normCat == "kira geliri" && !tx.tenantName.isNullOrBlank() -> "REG_INC|kira geliri|${norm(tx.tenantName)}"
                else -> "REG_INC|$normCat|${norm(tx.title)}"
            }
        }
        return null
    }

    fun groupTransactions(
        txs: List<FinanceTransaction>,
        kind: String
    ): List<TxListEntry> {
        val singles = mutableListOf<TxListEntry.Single>()
        val buckets = linkedMapOf<String, MutableList<FinanceTransaction>>()

        txs.forEach { tx ->
            val gk = groupKeyFor(tx)
            if (gk == null) {
                singles += TxListEntry.Single(tx)
            } else {
                buckets.getOrPut(gk) { mutableListOf() }.add(tx)
            }
        }

        val groups = buckets.entries.map { (gk, list) ->
            val latest = list.maxByOrNull {
                if (kind == "EXPENSE") it.effectiveBillingDateEpoch() else it.paymentDateEpoch
            } ?: list.first()
            val detected = if (kind == "EXPENSE") {
                UtilityBrandCatalog.detectUtility(latest.title, latest.category, latest.utilityProvider)
            } else null
            val normCat = if (kind == "EXPENSE") {
                detected?.category ?: UtilityBrandCatalog.normalizeUtilityCategory(latest.category).ifBlank { latest.category }
            } else {
                latest.category
            }
            val provider = if (kind == "EXPENSE") {
                list.firstNotNullOfOrNull { it.utilityProvider?.takeIf { p -> p.isNotBlank() } }
                    ?: detected?.provider
            } else null

            val title = when {
                kind == "EXPENSE" && !provider.isNullOrBlank() -> provider
                kind == "INCOME" && norm(latest.category) == "maas" -> "Maaş"
                kind == "INCOME" && norm(latest.category) == "kira geliri" && !latest.tenantName.isNullOrBlank() ->
                    "Kira • ${latest.tenantName}"
                else -> latest.title.ifBlank { normCat }
            }

            TxListEntry.RecurringGroup(
                groupKey = gk,
                kind = kind,
                category = normCat,
                provider = provider,
                title = title,
                items = list.sortedByDescending {
                    if (kind == "EXPENSE") it.effectiveBillingDateEpoch() else it.paymentDateEpoch
                }
            )
        }

        return singles + groups
    }

    fun flattenForReorder(entries: List<TxListEntry>): List<String> =
        entries.flatMap { entry -> entry.allTransactions.map { it.id } }
}
