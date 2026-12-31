package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.ReminderItem
import com.example.model.SmartReminderSuggestion
import com.example.model.VirtualCardInfo
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure on-device, zero-quota, unlimited local analyzer for financial anomaly detection,
 * recurring reminder discovery, and runtime app health/UX diagnostics.
 * Runs completely offline without internet, API keys, or daily limits.
 */
object LocalFinanceAnalyzer {

    private val incomeKeywords = listOf("maaş", "maas", "prim", "ikramiye", "temettü", "kira geliri", "satış geliri", "iade")
    private val expenseKeywords = listOf("fatura", "kira ödeme", "vergi", "aidat", "elektrik", "doğalgaz", "dogalgaz", "su faturası", "internet", "abonelik")
    private val trLocale = java.util.Locale.forLanguageTag("tr-TR")
    private val recurringCategories = setOf(
        "Elektrik", "Doğalgaz", "Su", "İnternet", "Telefon", "Abonelik", "Kira", "Aidat", "Sigorta"
    )
    private val variableSpendCategories = setOf(
        "Market", "Yeme-İçme", "Kıyafet", "Ulaşım", "Sağlık",
        "Ev Tamir", "Araç Tamir", "Otopark", "Nakit Çekim", "Harçlık"
    )
    private val variableRetailKeywords = listOf(
        // Grocery & supermarkets
        "bim", "a101", "şok", "sok market", "migros", "carrefour", "macrocenter", "file market",
        "hakmar", "tarım kredi", "tarim kredi", "onur market", "çağrı market", "metro market",
        "gross", "süpermarket", "supermarket", "market", "bakkal", "manav", "kasap", "şarküteri",
        // Clothing, shoes & retail
        "lc waikiki", "lcw", "defacto", "koton", "zara", "h&m", "bershka", "pull&bear", "pull & bear",
        "stradivarius", "mavi", "colin's", "colins", "boyner", "flo", "nike", "adidas", "puma",
        "decathlon", "gratis", "watsons", "rossmann", "sephora", "mango", "massimo dutti", "beymen",
        "vakko", "ipekyol", "kiğılı", "kigili", "altınyıldız", "penti", "us polo", "u.s. polo",
        "tekstil", "giyim", "ayakkabı", "ayakkabi", "butik", "mağaza", "magaza",
        // Marketplaces & electronics/home retail
        "trendyol", "hepsiburada", "n11", "çicek sepeti", "ciceksepeti", "ikea", "koçtaş", "koctas",
        "tekzen", "bauhaus", "teknosa", "mediamarkt", "media markt", "vatan bilgisayar", "d&r",
        // Food, coffee & delivery
        "getir", "yemeksepeti", "starbucks", "kahve dünyası", "kahve dunyasi", "mcdonald",
        "burger king", "popeyes", "kfc", "domino", "restoran", "restaurant", "cafe", "kafe",
        "kahve", "fırın", "firin", "pastane", "lokanta", "kebap", "döner", "doner", "pizza", "bistro",
        // Fuel, pharmacy & ride-hailing
        "opet", "shell", "petrol ofisi", "totalenergies", "aytemiz", "lukoil", "türkpetrol",
        "akaryakıt", "akaryakit", "benzin", "motorin", "eczane", "uber", "bitaksi", "martı", "marti"
    )
    private val strongRecurringKeywords = listOf(
        "fatura", "abonelik", "kira", "aidat", "elektrik", "doğalgaz", "dogalgaz", "internet",
        "telefon", "enerjisa", "bedaş", "bedas", "ayedaş", "ayedas", "igdaş", "igdas", "iski",
        "aski", "izsu", "buski", "turkcell", "vodafone", "türk telekom", "turk telekom", "superonline",
        "turknet", "kablonet", "ttnet", "netflix", "spotify", "youtube", "icloud", "disney",
        "amazon prime", "xbox", "playstation", "chatgpt", "openai", "google one", "sigorta",
        "kasko", "dask", "okul", "kreş", "kres", "dershane", "spor salon", "gym", "macfit",
        "taksit", "kredi", "vergi", "bağkur", "bagkur", "sgk", "muhasebe", "hosting", "domain"
    )

    private fun containsWholeWordOrPhrase(text: String, keyword: String): Boolean {
        if (keyword.length <= 4 && !keyword.contains(' ')) {
            val escaped = Regex.escape(keyword)
            return Regex("""(?<![a-z0-9çğıöşü])$escaped(?![a-z0-9çğıöşü])""").containsMatchIn(text)
        }
        return keyword in text
    }

    /**
     * Returns true when a merchant/category combination clearly represents variable discretionary
     * shopping (grocery, clothing, cafe, fuel, marketplace, etc.) rather than a fixed recurring bill.
     */
    fun isVariableRetailMerchant(
        title: String,
        category: String,
        provider: String? = null,
        hasUtilityIdentifier: Boolean = false
    ): Boolean {
        if (hasUtilityIdentifier) return false
        val catTrim = category.trim()
        if (recurringCategories.any { it.equals(catTrim, ignoreCase = true) }) return false
        val combined = "$title ${provider.orEmpty()} $catTrim".lowercase(trLocale)
        if (strongRecurringKeywords.any { containsWholeWordOrPhrase(combined, it) }) return false
        if (variableSpendCategories.any { it.equals(catTrim, ignoreCase = true) }) return true
        val catLower = catTrim.lowercase(trLocale)
        if (listOf("market", "gıda", "gida", "kıyafet", "kiyafet", "giyim", "moda", "alışveriş", "alisveris", "kozmetik", "restoran", "kafe", "akaryakıt", "benzin", "eczane", "oyun", "hediye").any { it in catLower }) {
            return true
        }
        return variableRetailKeywords.any { containsWholeWordOrPhrase(combined, it) }
    }

    private fun hasRecurringCadenceAndAmount(list: List<FinanceTransaction>): Boolean {
        if (list.size < 2) return false
        val sorted = list.sortedBy { it.effectiveBillingDateEpoch() }
        val dayMs = 86_400_000.0
        val cal = Calendar.getInstance()

        // Require distinct calendar months (or strict weekly identical-amount subscription)
        val distinctMonths = sorted.map { tx ->
            cal.timeInMillis = tx.effectiveBillingDateEpoch()
            cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        }.distinct()

        val intervals = sorted.zipWithNext { a, b ->
            (b.effectiveBillingDateEpoch() - a.effectiveBillingDateEpoch()) / dayMs
        }
        val avgInterval = intervals.average()
        val amounts = sorted.map { it.amountTry }.filter { it > 0.0 }
        if (amounts.isEmpty()) return false
        val avgAmount = amounts.average()
        val relSpread = if (avgAmount > 0.0) (amounts.max() - amounts.min()) / avgAmount else 1.0

        // Weekly fixed subscription (e.g. exact 6-8 day spacing and nearly identical amount)
        val isWeeklyFixed = intervals.all { it in 5.5..8.5 } && relSpread <= 0.05 && sorted.size >= 3
        if (isWeeklyFixed) return true

        // Monthly recurring pattern: distinct months, ~23..38 day spacing, low day-of-month drift, stable amount
        if (distinctMonths.size < 2) return false
        if (avgInterval !in 22.0..39.0) return false
        if (intervals.any { it < 18.0 || it > 45.0 }) return false

        val doms = sorted.map { tx ->
            cal.timeInMillis = tx.effectiveBillingDateEpoch()
            cal.get(Calendar.DAY_OF_MONTH)
        }
        var maxCyclicDiff = 0
        for (i in doms.indices) {
            for (j in i + 1 until doms.size) {
                val rawDiff = abs(doms[i] - doms[j])
                val cyclic = minOf(rawDiff, 31 - rawDiff)
                if (cyclic > maxCyclicDiff) maxCyclicDiff = cyclic
            }
        }
        if (maxCyclicDiff > 6) return false

        return relSpread <= 0.15
    }

    /**
     * Safety net used on both online (Gemini) and offline recurring suggestions to ensure
     * repeat purchases from supermarkets/clothing/retail brands are never suggested as regular bills.
     */
    fun isAllowedSmartReminderSuggestion(
        suggestion: SmartReminderSuggestion,
        allTransactions: List<FinanceTransaction>
    ): Boolean {
        val matchedTxs = if (suggestion.matchingTxIds.isNotEmpty()) {
            allTransactions.filter { it.id in suggestion.matchingTxIds && !it.deleted && !it.archived }
        } else {
            emptyList()
        }
        val explicitlyRegular = matchedTxs.isNotEmpty() && matchedTxs.all { it.regular }
        if (explicitlyRegular) return true
        val hasUtilityId = !suggestion.contractNo.isNullOrBlank() ||
            !suggestion.installationNo.isNullOrBlank() ||
            matchedTxs.any { !it.contractNo.isNullOrBlank() || !it.installationNo.isNullOrBlank() }
        if (hasUtilityId) return true
        if (isVariableRetailMerchant(
                title = suggestion.title,
                category = suggestion.category,
                provider = suggestion.provider,
                hasUtilityIdentifier = false
            )
        ) {
            return false
        }
        val isStrictRecurringCat = recurringCategories.any { it.equals(suggestion.category.trim(), ignoreCase = true) }
        val combined = "${suggestion.title} ${suggestion.provider.orEmpty()}".lowercase(trLocale)
        val hasStrongKeyword = strongRecurringKeywords.any { containsWholeWordOrPhrase(combined, it) }
        if (!isStrictRecurringCat && !hasStrongKeyword && matchedTxs.size >= 2) {
            return hasRecurringCadenceAndAmount(matchedTxs)
        }
        return isStrictRecurringCat || hasStrongKeyword || matchedTxs.size >= 2
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    /**
     * Scans active transactions, debts, and accounts locally for common entry errors,
     * duplicates, outliers, and balance/debt inconsistencies.
     */
    /**
     * Produces a stable, comma-free signature for a transaction so dismissed anomalies stay suppressed
     * even if the record ID changes during restore/import.
     */
    fun anomalySignatureForTx(tx: FinanceTransaction): String {
        val normTitle = tx.title.trim().lowercase(trLocale).replace(Regex("[^a-z0-9çğıöşü]+"), "_").take(32)
        val normCat = tx.category.trim().lowercase(trLocale).replace(Regex("[^a-z0-9çğıöşü]+"), "_").take(20)
        val cents = kotlin.math.round(tx.amountTry * 100.0).toLong()
        val dayBucket = tx.paymentDateEpoch / 86_400_000L
        return "TXSIG:$normTitle|$normCat|$cents|$dayBucket"
    }

    /**
     * Produces a collision-resistant, comma-free signature for an anomaly finding.
     * Hashes the full normalized text before truncating so long merchant names with different amounts never collide.
     */
    fun anomalySignatureForFinding(finding: AiAnomalyFinding): String {
        val normalized = "${finding.title}|${finding.summaryLine}"
            .trim()
            .lowercase(trLocale)
            .replace(Regex("[^a-z0-9çğıöşü]+"), "_")
            .trim('_')
        val hash = normalized.hashCode().toUInt().toString(16)
        return "FSIG:${finding.targetType}|${normalized.take(48)}_$hash"
    }

    fun detectWrongEntryOffline(
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>
    ): AiAnomalyFinding? {
        val activeTxs = transactions.filter { !it.deleted && !it.archived && !it.aiFlagged }
        val activeDebts = debts.filter { !it.deleted && !it.archived }
        val activeAccs = accounts.filter { !it.deleted && !it.archived }

        // 1. Remaining debt exceeds original debt
        activeDebts.firstOrNull { it.originalAmount > 0.0 && it.remainingAmount > it.originalAmount * 1.01 }?.let { d ->
            return AiAnomalyFinding(
                transactionId = d.id,
                targetType = "DEBT",
                title = "Borç Tutarı Tutarsızlığı (Yerel)",
                summaryLine = "${d.title} • Kalan: ${FinanceFormatters.formatMoney(d.remainingAmount, d.currency)} / İlk: ${FinanceFormatters.formatMoney(d.originalAmount, d.currency)}",
                reason = "Kalan borç tutarı başlangıç tutarından yüksek görünüyor. Tutarı veya ödeme kayıtlarını kontrol edin."
            )
        }

        // 2. Zero or negative transaction amount
        activeTxs.firstOrNull { it.amountTry <= 0.0 }?.let { tx ->
            return AiAnomalyFinding(
                transactionId = tx.id,
                targetType = "TX",
                title = "Sıfır / Geçersiz Tutar (Yerel)",
                summaryLine = "${tx.title} • ${tx.category} • ${FinanceFormatters.formatMoney(tx.amountTry)}",
                reason = "Bu işlem 0 TL veya negatif tutarla kaydedilmiş. Hatalı bir giriş olabilir."
            )
        }

        // 3. KMH overdraft exceeding defined limit
        activeAccs.firstOrNull { it.accountType == "VADESIZ" && it.flexLimit > 0.0 && it.flexDebt > it.flexLimit * 1.01 }?.let { acc ->
            return AiAnomalyFinding(
                transactionId = acc.id,
                targetType = "ACCOUNT",
                title = "KMH Limit Aşımı (Yerel)",
                summaryLine = "${acc.bankName} • ${acc.accountName} • KMH: ${FinanceFormatters.formatMoney(acc.flexDebt, acc.currency)}",
                reason = "Esnek hesap borcu tanımlı limiti (${FinanceFormatters.formatMoney(acc.flexLimit, acc.currency)}) aşmış görünüyor."
            )
        }

        // 4. Credit card debt far exceeding defined limit
        activeAccs.firstOrNull { it.accountType == "KREDI_KARTI" && it.creditLimit > 0.0 && it.currentDebt > it.creditLimit * 1.05 }?.let { acc ->
            return AiAnomalyFinding(
                transactionId = acc.id,
                targetType = "ACCOUNT",
                title = "Kart Limiti Aşımı (Yerel)",
                summaryLine = "${acc.bankName} • ${acc.accountName} • Borç: ${FinanceFormatters.formatMoney(acc.currentDebt, acc.currency)}",
                reason = "Kart borcu tanımlı limitin (%${((acc.currentDebt / acc.creditLimit) * 100).roundToInt()}) üzerinde. Kart bilgisini kontrol edin."
            )
        }

        // 5. Likely kind mismatch (Income vs Expense)
        activeTxs.forEach { tx ->
            val lower = "${tx.title} ${tx.category}".lowercase()
            if (tx.kind == "EXPENSE" && incomeKeywords.any { it in lower } && !lower.contains("kira ödeme")) {
                return AiAnomalyFinding(
                    transactionId = tx.id,
                    targetType = "TX",
                    title = "Gelir / Gider Türü Kontrolü (Yerel)",
                    summaryLine = "${tx.title} • ${FinanceFormatters.formatMoney(tx.amountTry)} • Gider",
                    reason = "Başlık gelir ifadesi içeriyor ancak işlem 'Gider' olarak kaydedilmiş."
                )
            }
            if (tx.kind == "INCOME" && expenseKeywords.any { it in lower } && !lower.contains("geliri") && !lower.contains("iade")) {
                return AiAnomalyFinding(
                    transactionId = tx.id,
                    targetType = "TX",
                    title = "Gelir / Gider Türü Kontrolü (Yerel)",
                    summaryLine = "${tx.title} • ${FinanceFormatters.formatMoney(tx.amountTry)} • Gelir",
                    reason = "Başlık gider/fatura ifadesi içeriyor ancak işlem 'Gelir' olarak kaydedilmiş."
                )
            }
        }

        // 6. Possible duplicate transaction (same title + same amount + same billing/invoice date within 24 hours,
        // ignoring pairs with conflicting invoice numbers or different invoice dates such as monthly bills).
        val sortedByTime = activeTxs.sortedByDescending { it.effectiveBillingDateEpoch() }
        for (i in sortedByTime.indices) {
            val a = sortedByTime[i]
            val dateA = a.effectiveBillingDateEpoch()
            val titleA = a.title.trim().lowercase(trLocale)
            val invA = a.invoiceNo.orEmpty().trim().uppercase(trLocale).replace(Regex("[^A-Z0-9]"), "")
            if (titleA.length < 3) continue
            for (j in i + 1 until minOf(i + 15, sortedByTime.size)) {
                val b = sortedByTime[j]
                val dateB = b.effectiveBillingDateEpoch()
                if (abs(dateA - dateB) > 24L * 3600L * 1000L) break
                val invB = b.invoiceNo.orEmpty().trim().uppercase(trLocale).replace(Regex("[^A-Z0-9]"), "")
                val differentInvoices = invA.length >= 4 && invB.length >= 4 && invA != invB
                if (differentInvoices) continue
                if (a.kind == b.kind &&
                    titleA == b.title.trim().lowercase(trLocale) &&
                    abs(a.amountTry - b.amountTry) < 0.01
                ) {
                    return AiAnomalyFinding(
                        transactionId = a.id,
                        targetType = "TX",
                        title = "Olası Çift Kayıt (Yerel)",
                        summaryLine = "${a.title} • ${FinanceFormatters.formatMoney(a.amountTry)} • ${FinanceFormatters.formatDate(dateA)}",
                        reason = "Aynı fatura tarihi ve tutarda (24 saat içinde) birden fazla işlem bulundu."
                    )
                }
            }
        }

        // 7. Statistical outlier (> 4.5x category median with >= 3 records in category)
        val byCategory = activeTxs.filter { it.kind == "EXPENSE" && it.category.isNotBlank() }
            .groupBy { it.category }
        byCategory.forEach { (cat, list) ->
            if (list.size >= 3) {
                val sortedAmts = list.map { it.amountTry }.sorted()
                val median = sortedAmts[sortedAmts.size / 2]
                if (median > 50.0) {
                    val outlier = list.maxByOrNull { it.amountTry }
                    if (outlier != null && outlier.amountTry > median * 4.5) {
                        return AiAnomalyFinding(
                            transactionId = outlier.id,
                            targetType = "TX",
                            title = "Olağandışı Yüksek Tutar (Yerel)",
                            summaryLine = "${outlier.title} • $cat • ${FinanceFormatters.formatMoney(outlier.amountTry)}",
                            reason = "Bu tutar $cat kategorisi medyanının (${FinanceFormatters.formatMoney(median)}) 4,5 katından fazla."
                        )
                    }
                }
            }
        }

        return null
    }

    const val UNASSIGNED_ACCOUNT_REMINDER_PREFIX = "UNASSIGNED_TX:"

    data class UnassignedAccountAlert(
        val count: Int,
        val incomeCount: Int,
        val expenseCount: Int,
        val title: String,
        val message: String,
        val relatedId: String,
        val finding: AiAnomalyFinding
    )

    /**
     * Finds active INCOME and EXPENSE records that are not linked to any active bank account or card
     * (including records whose stored cardLast4 does not match any active card/virtual card).
     * Returns empty when the user has not registered any accounts yet.
     */
    fun detectUnassignedAccountTransactions(
        transactions: List<FinanceTransaction>,
        accounts: List<BankAccount>,
        virtualCards: List<VirtualCardInfo> = emptyList()
    ): List<FinanceTransaction> {
        val activeAccs = accounts.filter { !it.deleted && !it.archived }
        if (activeAccs.isEmpty()) return emptyList()

        val activeAccountIds = activeAccs.map { it.id }.filter { it.isNotBlank() }.toSet()
        val knownLast4s = buildSet {
            activeAccs.forEach { acc ->
                acc.last4Digits?.trim()?.takeIf { it.length == 4 }?.let(::add)
            }
            virtualCards.forEach { vc ->
                if (vc.parentAccountId in activeAccountIds) {
                    vc.last4Digits.trim().takeIf { it.length == 4 }?.let(::add)
                }
            }
        }

        return transactions
            .filter { tx ->
                !tx.deleted &&
                    !tx.archived &&
                    !tx.hidden &&
                    tx.amountTry > 0.0 &&
                    (tx.kind == "INCOME" || tx.kind == "EXPENSE") &&
                    (tx.accountId.isNullOrBlank() || tx.accountId !in activeAccountIds) &&
                    (tx.cardLast4.isNullOrBlank() || tx.cardLast4.trim() !in knownLast4s)
            }
            .sortedByDescending { it.paymentDateEpoch }
    }

    fun buildUnassignedAccountAlert(
        transactions: List<FinanceTransaction>,
        accounts: List<BankAccount>,
        virtualCards: List<VirtualCardInfo> = emptyList()
    ): UnassignedAccountAlert? {
        val unassigned = detectUnassignedAccountTransactions(transactions, accounts, virtualCards)
        if (unassigned.isEmpty()) return null

        val incomeCount = unassigned.count { it.kind == "INCOME" }
        val expenseCount = unassigned.count { it.kind == "EXPENSE" }
        val idsSig = unassigned.map { it.id }.sorted().joinToString(",").hashCode().toUInt().toString(16)
        val relatedId = "$UNASSIGNED_ACCOUNT_REMINDER_PREFIX${unassigned.size}_$idsSig"

        val first = unassigned.first()
        val title: String
        val message: String
        val summaryLine: String
        if (unassigned.size == 1) {
            val kindLabel = if (first.kind == "INCOME") "Gelir" else "Gider"
            title = "Hesapsız $kindLabel Tespit Edildi"
            summaryLine = "${first.title} • ${FinanceFormatters.formatMoney(first.amountTry)}"
            message = "$summaryLine herhangi bir karta veya hesaba atanmamış. İşlemi düzenleyip ilgili hesabı seçin."
        } else {
            val parts = buildList {
                if (incomeCount > 0) add("$incomeCount gelir")
                if (expenseCount > 0) add("$expenseCount gider")
            }.joinToString(" ve ")
            val samples = unassigned.take(2).joinToString(", ") { it.title.take(20) }
            val extra = if (unassigned.size > 2) " +${unassigned.size - 2}" else ""
            title = "${unassigned.size} İşlem Hesaba Atanmamış"
            summaryLine = "$parts ($samples$extra)"
            message = "$parts herhangi bir karta veya hesaba atanmamış ($samples$extra). Kayıtları kontrol edip hesap/kart seçin."
        }

        return UnassignedAccountAlert(
            count = unassigned.size,
            incomeCount = incomeCount,
            expenseCount = expenseCount,
            title = title,
            message = message,
            relatedId = relatedId,
            finding = AiAnomalyFinding(
                transactionId = first.id,
                targetType = "TX",
                title = title,
                summaryLine = summaryLine,
                reason = message
            )
        )
    }

    data class DebtFilterTotals(
        val debtRemainingTry: Double,
        val receivableRemainingTry: Double,
        val netTry: Double,
        val debtCount: Int,
        val receivableCount: Int
    )

    /**
     * Separates BORROWED/LOAN remaining balances from LENT receivables so the "Tümü" filter
     * never adds debts and receivables together into a misleading single figure.
     */
    fun computeDebtFilterTotals(
        debts: List<DebtRecord>,
        tryRateFor: (String) -> Double
    ): DebtFilterTotals {
        var debtSum = 0.0
        var recvSum = 0.0
        var debtCount = 0
        var recvCount = 0
        debts.forEach { d ->
            val amtTry = d.remainingAmount * tryRateFor(d.currency)
            if (d.direction == "LENT") {
                recvSum += amtTry
                recvCount += 1
            } else {
                debtSum += amtTry
                debtCount += 1
            }
        }
        return DebtFilterTotals(
            debtRemainingTry = debtSum,
            receivableRemainingTry = recvSum,
            netTry = recvSum - debtSum,
            debtCount = debtCount,
            receivableCount = recvCount
        )
    }

    /**
     * Detects recurring utility/subscription expenses that lack active reminders or auto-pay.
     */
    fun detectMissingRecurringRemindersOffline(
        transactions: List<FinanceTransaction>,
        accounts: List<BankAccount>,
        existingReminders: List<ReminderItem>
    ): List<SmartReminderSuggestion> {
        val activeExpenses = transactions.filter { !it.deleted && !it.archived && !it.hidden && it.kind == "EXPENSE" }
        if (activeExpenses.isEmpty()) return emptyList()

        val activeReminders = existingReminders.filter { !it.resolved }
        val activeAccounts = accounts.filter { !it.deleted && !it.archived }
        val grouped = activeExpenses.groupBy { tx ->
            val provider = tx.utilityProvider?.trim().orEmpty().lowercase()
            val keyTitle = provider.ifBlank { tx.title.trim().lowercase() }
            "${tx.category.trim().lowercase()}|$keyTitle"
        }

        val cal = Calendar.getInstance()
        val suggestions = mutableListOf<SmartReminderSuggestion>()

        for ((groupKey, list) in grouped) {
            if (suggestions.size >= 6) break
            val sample = list.maxByOrNull { it.effectiveBillingDateEpoch() } ?: continue
            val hasUtilityId = list.any { !it.contractNo.isNullOrBlank() || !it.installationNo.isNullOrBlank() }
            val isExplicitlyRegular = list.any { it.regular }
            val isStrictRecurringCat = recurringCategories.any { it.equals(sample.category.trim(), ignoreCase = true) }
            val sampleCombined = "${sample.title} ${sample.utilityProvider.orEmpty()}".lowercase(trLocale)
            val hasStrongKeyword = strongRecurringKeywords.any { containsWholeWordOrPhrase(sampleCombined, it) }

            // Never suggest repeat grocery, clothing, dining, fuel, or retail shopping as a regular expense
            if (!isExplicitlyRegular && !hasUtilityId && isVariableRetailMerchant(
                    title = sample.title,
                    category = sample.category,
                    provider = sample.utilityProvider,
                    hasUtilityIdentifier = false
                )
            ) {
                continue
            }

            val isKnownBillType = isExplicitlyRegular || isStrictRecurringCat || hasUtilityId || hasStrongKeyword
            if (isKnownBillType) {
                if (list.size < 1) continue
            } else {
                // For neutral categories (e.g., Diğer, Eğitim, Aile Gideri), require true monthly/weekly cadence & stable amount
                if (!hasRecurringCadenceAndAmount(list)) continue
            }
            if (list.all { it.autoPay }) continue

            val sampleTitleLower = (sample.utilityProvider ?: sample.title).trim().lowercase()
            val alreadyHasReminder = list.any { it.reminderEpoch != null } || activeReminders.any { r ->
                val rt = r.title.lowercase()
                (sampleTitleLower.length >= 3 && rt.contains(sampleTitleLower)) ||
                    (r.relatedId != null && list.any { it.id == r.relatedId })
            }
            if (alreadyHasReminder) continue

            val avg = list.map { it.amountTry }.average()
            val dueDays = list.map { tx ->
                tx.dueDay?.takeIf { it in 1..31 } ?: run {
                    cal.timeInMillis = tx.paymentDateEpoch
                    cal.get(Calendar.DAY_OF_MONTH)
                }
            }
            val suggestedDay = dueDays.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 15
            val matchedAcc = sample.accountId?.let { aid -> activeAccounts.firstOrNull { it.id == aid } }
                ?: sample.cardLast4?.let { l4 -> activeAccounts.firstOrNull { it.last4Digits == l4 } }
            val title = buildString {
                val label = sample.utilityProvider?.takeIf { it.isNotBlank() } ?: sample.title
                append(label.trim())
                if (sample.category.isNotBlank() && !label.contains(sample.category, ignoreCase = true)) {
                    append(" (${sample.category})")
                }
            }
            val safeId = "local_${groupKey.replace(Regex("[^a-z0-9_]+"), "_").take(40)}"
            suggestions += SmartReminderSuggestion(
                id = safeId,
                title = title,
                category = sample.category.ifBlank { "Diğer" },
                provider = sample.utilityProvider?.takeIf { it.isNotBlank() },
                contractNo = list.firstNotNullOfOrNull { it.contractNo?.takeIf(String::isNotBlank) },
                installationNo = list.firstNotNullOfOrNull { it.installationNo?.takeIf(String::isNotBlank) },
                accountId = matchedAcc?.id ?: sample.accountId,
                cardLast4 = matchedAcc?.last4Digits ?: sample.cardLast4,
                suggestedDueDay = suggestedDay.coerceIn(1, 31),
                averageAmount = if (avg.isFinite() && avg >= 0.0) avg else 0.0,
                autoPaySuggested = true,
                reason = "${list.size} kayıt tespit edildi (ort. ${FinanceFormatters.formatMoney(avg)}). Her ayın $suggestedDay. günü için hatırlatma/talimat tanımlı değil.",
                matchingTxIds = list.map { it.id }
            )
        }
        return suggestions
    }

    /**
     * Generates real, actionable design/feature improvement suggestions and genuine runtime
     * bug diagnostics directly on-device without needing internet or API quota.
     */
    fun auditAppHealthAndIdeasOffline(
        prefs: AppPreferencesState,
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>,
        reminders: List<ReminderItem>,
        lastCapturedError: String?
    ): List<AiAppAuditItem> {
        val activeTxs = transactions.filter { !it.deleted && !it.archived }
        val activeDebts = debts.filter { !it.deleted && !it.archived }
        val activeAccs = accounts.filter { !it.deleted && !it.archived }
        val activeRems = reminders.filter { !it.resolved }
        val now = System.currentTimeMillis()
        val findings = mutableListOf<AiAppAuditItem>()

        // 1. Captured real runtime error
        val errText = lastCapturedError?.trim().orEmpty()
        if (errText.isNotBlank()) {
            findings += AiAppAuditItem(
                category = "HATA",
                screenName = "Diğer",
                title = "Yakalanan Son Uygulama Hatası",
                detail = "Uygulama içinde son oturumda bir hata mesajı kaydedildi. Sorunun tekrarlanıp tekrarlanmadığını kontrol edin.",
                errorMessage = errText.take(400)
            )
        }

        // 2. High-utilization credit cards or KMH overdrafts
        val highCards = activeAccs.filter {
            it.accountType == "KREDI_KARTI" && it.creditLimit > 0.0 && (it.currentDebt / it.creditLimit) >= 0.85
        }
        if (highCards.isNotEmpty()) {
            val names = highCards.take(3).joinToString(", ") { "${it.bankName} ${it.accountName}" }
            findings += AiAppAuditItem(
                category = "HATA",
                screenName = "Banka & Kart",
                title = "Yüksek Kredi Kartı Limit Kullanımı",
                detail = "$names kartlarında kullanım oranı %85 üzerine çıkmış. Ödeme veya limit dağılımı kontrol edilmeli."
            )
        }

        // 3. Overdue reminders
        val overdueCount = activeRems.count { it.dueDateEpoch < now }
        if (overdueCount > 0) {
            findings += AiAppAuditItem(
                category = "HATA",
                screenName = "Bildirimler",
                title = "$overdueCount Gecikmiş Hatırlatma Bekliyor",
                detail = "Vadesi geçmiş $overdueCount aktif hatırlatma çözülmemiş. Bildirimler panelinden toplu erteleme veya ödeme işaretleme akışı kullanılabilir."
            )
        }

        // 4. Uncategorized / "Diğer" transactions ratio
        if (activeTxs.size >= 5) {
            val uncategorized = activeTxs.count { it.category.isBlank() || it.category.equals("Diğer", ignoreCase = true) }
            if (uncategorized >= 3 && uncategorized.toDouble() / activeTxs.size >= 0.2) {
                findings += AiAppAuditItem(
                    category = "ONERI",
                    screenName = "Gider / Borç",
                    title = "Kategorisiz İşlemleri Düzenleme",
                    detail = "$uncategorized işlem 'Diğer' veya kategorisiz görünüyor. Kategori bazlı bütçe grafiklerinin doğruluğu için kategori atama kolaylığı artırılabilir."
                )
            }
        }

        // 5. Missing monthly budget limits
        val activeBudgetLimits = prefs.categoryBudgetLimits.count { it.value > 0.0 }
        if (activeBudgetLimits == 0 && activeTxs.any { it.kind == "EXPENSE" }) {
            findings += AiAppAuditItem(
                category = "ONERI",
                screenName = "Gelir / Bütçe",
                title = "Kategori Bazlı Bütçe Limiti Tanımlayın",
                detail = "Henüz hiç aylık bütçe limiti tanımlı değil. Market, Fatura veya Yeme-İçme için limit eklemek aşım uyarılarını devreye alır."
            )
        }

        // 6. Transactions not linked to any bank account
        val unlinkedTxCount = activeTxs.count { it.accountId.isNullOrBlank() }
        if (activeAccs.isNotEmpty() && unlinkedTxCount >= 3) {
            findings += AiAppAuditItem(
                category = "ONERI",
                screenName = "Hızlı Ekle",
                title = "Hesapsız İşlemler İçin Varsayılan Seçim",
                detail = "$unlinkedTxCount işlem herhangi bir banka veya karta bağlı değil. Hızlı ekleme sırasında varsayılan hesap önerisi bakiye takibini iyileştirir."
            )
        }

        // 7. Security suggestion
        if (prefs.pinHash.isBlank() && !prefs.biometricEnabled && (activeAccs.size + activeDebts.size) >= 2) {
            findings += AiAppAuditItem(
                category = "ONERI",
                screenName = "Hesap & Ayarlar",
                title = "PIN / Biyometrik Kilit Önerisi",
                detail = "Finansal verilerinizin gizliliği için Hesap & Ayarlar bölümünden uygulama kilidini etkinleştirebilirsiniz."
            )
        }

        // 8. Stale FX rates
        if (prefs.lastRatesUpdateEpoch == 0L || now - prefs.lastRatesUpdateEpoch > 6L * 3600L * 1000L) {
            findings += AiAppAuditItem(
                category = "ONERI",
                screenName = "Döviz & Emtia",
                title = "Canlı Kur Güncelliği Uyarısı",
                detail = "Döviz ve altın kurları 6 saatten uzun süredir güncellenmemiş. İnternet bağlantınız geldiğinde üst çubuktan yenileme yapabilirsiniz."
            )
        }

        return findings.take(5)
    }

    /**
     * Generates a real, computed Turkish financial answer locally from the user's
     * actual transactions, debts, and accounts — works 100% offline with zero quota or limits.
     */
    fun buildOfflineChatReply(
        question: String,
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>
    ): String {
        val activeTx = transactions.filter { !it.deleted && !it.archived && !it.hidden }
        val activeDebts = debts.filter { !it.deleted && !it.archived && !it.hidden }
        val activeAcc = accounts.filter { !it.deleted && !it.archived }

        val totalIncome = activeTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
        val totalExpense = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
        val netCashFlow = totalIncome - totalExpense
        val totalVat = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.vatAmount }
        val totalBorrowed = activeDebts.filter { it.direction != "LENT" }.sumOf { it.remainingAmount * it.rateAtBorrowDate }
        val totalLent = activeDebts.filter { it.direction == "LENT" }.sumOf { it.remainingAmount * it.rateAtBorrowDate }
        val totalLiquid = activeAcc.filter { it.accountType != "KREDI_KARTI" }.sumOf { acc ->
            val base = if (acc.accountType == "VADESIZ") acc.netCheckingBalance() else acc.balance
            base * acc.effectiveTryRate(null)
        } + activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf { acc ->
            acc.netCardBalance().coerceAtLeast(0.0) * acc.effectiveTryRate(null)
        }
        val totalCardDebt = activeAcc.filter { it.accountType == "KREDI_KARTI" || it.accountType == "VADESIZ" }.sumOf { acc ->
            acc.payableDebt() * acc.effectiveTryRate(null)
        }

        val topCategories = activeTx.filter { it.kind == "EXPENSE" }
            .groupBy { it.category.ifBlank { "Diğer" } }
            .mapValues { (_, list) -> list.sumOf { it.amountTry } }
            .entries.sortedByDescending { it.value }
            .take(4)

        val lower = question.lowercase()
        val body = when {
            "kdv" in lower || "vergi" in lower || "vat" in lower -> {
                val vatPct = if (totalExpense > 0.0) (totalVat / totalExpense) * 100.0 else 0.0
                val topVatCats = activeTx.filter { it.kind == "EXPENSE" && it.vatAmount > 0.0 }
                    .groupBy { it.category.ifBlank { "Diğer" } }
                    .mapValues { (_, list) -> list.sumOf { it.vatAmount } }
                    .entries.sortedByDescending { it.value }
                    .take(3)
                buildString {
                    appendLine("Toplam giderleriniz (${FinanceFormatters.formatMoney(totalExpense)}) içinde kayıtlı KDV yükünüz ${FinanceFormatters.formatMoney(totalVat)} (%${"%.1f".format(vatPct)}).")
                    if (topVatCats.isNotEmpty()) {
                        appendLine("En yüksek KDV kalemleri:")
                        topVatCats.forEach { (cat, amt) -> appendLine("• $cat: ${FinanceFormatters.formatMoney(amt)}") }
                    }
                    append("Öneri: Fiş ve faturalarınızı tarayarak KDV oranlarını eksiksiz işlediğinizde yıllık vergi görünürlüğünüz artar.")
                }
            }
            "borç" in lower || "borc" in lower || "kredi" in lower || "debt" in lower -> {
                val largestDebt = activeDebts.filter { it.direction != "LENT" && it.remainingAmount > 0.0 }
                    .maxByOrNull { it.remainingAmount * it.rateAtBorrowDate }
                val smallestDebt = activeDebts.filter { it.direction != "LENT" && it.remainingAmount > 0.0 }
                    .minByOrNull { it.remainingAmount * it.rateAtBorrowDate }
                buildString {
                    appendLine("Toplam aktif borç/kredi bakiyeniz: ${FinanceFormatters.formatMoney(totalBorrowed)}.")
                    appendLine("Güncel kart ve KMH borcunuz: ${FinanceFormatters.formatMoney(totalCardDebt)}.")
                    if (totalLent > 0.0) appendLine("Toplam alacağınız: ${FinanceFormatters.formatMoney(totalLent)}.")
                    if (smallestDebt != null && largestDebt != null && smallestDebt.id != largestDebt.id) {
                        appendLine("• Kartopu yaklaşımı: Önce en küçük borcu (${smallestDebt.title} — ${FinanceFormatters.formatMoney(smallestDebt.remainingAmount, smallestDebt.currency)}) kapatarak aylık nakit akışını rahatlatabilirsiniz.")
                        append("• Yüksek faiz önceliği: Kredi kartı/KMH borcunu (${FinanceFormatters.formatMoney(totalCardDebt)}) geciktirmeden ödemek maliyetinizi düşürür.")
                    } else if (largestDebt != null) {
                        append("Öncelikli borç: ${largestDebt.title} (${FinanceFormatters.formatMoney(largestDebt.remainingAmount, largestDebt.currency)}).")
                    } else {
                        append("Kayıtlı aktif kredi/borç bulunmuyor.")
                    }
                }
            }
            "tasarruf" in lower || "birikim" in lower || "saving" in lower -> {
                val regularSum = activeTx.filter { it.kind == "EXPENSE" && it.regular }.sumOf { it.amountTry }
                buildString {
                    appendLine("Düzenli gider toplamınız: ${FinanceFormatters.formatMoney(regularSum)}.")
                    if (topCategories.isNotEmpty()) {
                        appendLine("En yüksek harcama yaptığınız alanlar:")
                        topCategories.forEach { (cat, amt) ->
                            val share = if (totalExpense > 0.0) (amt / totalExpense) * 100.0 else 0.0
                            appendLine("• $cat: ${FinanceFormatters.formatMoney(amt)} (%${"%.0f".format(share)})")
                        }
                        val first = topCategories.first()
                        val tenPct = first.value * 0.10
                        append("Öneri: '${first.key}' harcamanızda %10 azaltma yaklaşık ${FinanceFormatters.formatMoney(tenPct)} ek tasarruf sağlar.")
                    } else {
                        append("Tasarruf önerisi oluşturmak için önce birkaç gider kaydı ekleyin.")
                    }
                }
            }
            "bütçe" in lower || "butce" in lower || "analiz" in lower || "budget" in lower || "harcama" in lower -> {
                buildString {
                    appendLine("Toplam Gelir: ${FinanceFormatters.formatMoney(totalIncome)}")
                    appendLine("Toplam Gider: ${FinanceFormatters.formatMoney(totalExpense)}")
                    appendLine("Net Akış: ${FinanceFormatters.formatMoney(netCashFlow)}")
                    if (topCategories.isNotEmpty()) {
                        appendLine("Öne çıkan gider kategorileri:")
                        topCategories.forEach { (cat, amt) ->
                            appendLine("• $cat: ${FinanceFormatters.formatMoney(amt)}")
                        }
                    }
                    if (netCashFlow < 0.0) {
                        append("Uyarı: Giderleriniz gelirlerinizden ${FinanceFormatters.formatMoney(-netCashFlow)} fazla görünüyor.")
                    } else if (totalIncome > 0.0) {
                        val rate = (netCashFlow / totalIncome) * 100.0
                        append("Tasarruf oranınız yaklaşık %${"%.1f".format(rate)}.")
                    }
                }
            }
            else -> {
                buildString {
                    appendLine("Mevcut finansal özetiniz:")
                    appendLine("• Nakit ve Vadesiz Bakiye: ${FinanceFormatters.formatMoney(totalLiquid)}")
                    appendLine("• Kart ve KMH Borcu: ${FinanceFormatters.formatMoney(totalCardDebt)}")
                    appendLine("• Toplam Borç/Kredi: ${FinanceFormatters.formatMoney(totalBorrowed)}")
                    appendLine("• Gelir / Gider: ${FinanceFormatters.formatMoney(totalIncome)} / ${FinanceFormatters.formatMoney(totalExpense)}")
                    append("Bütçe analizi, borç kapatma, tasarruf fikirleri veya KDV yükü hakkında soru sorabilirsiniz.")
                }
            }
        }
        return "$body\n\n(Çevrimdışı Yerel Analiz • Limitsiz)"
    }
}
