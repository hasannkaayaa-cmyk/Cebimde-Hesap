package com.example.model

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class DuplicateMatchKind {
    INVOICE_NO,
    EXACT_HASH,
    ITEMS_AND_TOTAL,
    AMOUNT_MERCHANT_DATE
}

data class ReceiptCandidate(
    val id: String = "",
    val merchant: String = "",
    val totalAmount: Double = 0.0,
    val currency: String = "TRY",
    val invoiceNo: String = "",
    val receiptHash: String = "",
    val dateEpoch: Long? = null,
    val timeText: String = "",
    val lineItems: List<ReceiptLineItem> = emptyList(),
    val contractNo: String = "",
    val isRecurring: Boolean = false
)

data class DuplicateMatchResult(
    val kind: DuplicateMatchKind,
    val matchedId: String,
    val matchedTitle: String,
    val matchedAmount: Double,
    val matchedCurrency: String,
    val matchedDateEpoch: Long?,
    val matchedItemCount: Int = 0,
    val totalComparedItems: Int = 0,
    val reasonTr: String,
    val reasonEn: String
)

/**
 * Pure-Kotlin duplicate detector for receipts and expenses.
 * Works even when receipt/invoice numbers are missing or OCR slightly misreads names/dates
 * by comparing total amounts alongside one-to-one product & price similarity.
 */
object ReceiptDuplicateMatcher {

    private val CORPORATE_STOP_WORDS = setOf(
        "as", "a", "s", "ltd", "sti", "tic", "san", "ve", "magazacilik", "magazalari",
        "magaza", "gida", "tur", "hay", "ins", "market", "supermarket", "hipermarket",
        "perakende", "hizmetleri", "ticaret", "sanayi", "turizm", "sube", "subesi",
        "ist", "istanbul", "ankara", "izmir", "e", "arsiv", "fatura", "fis", "fisi"
    )

    private val ITEM_STOP_WORDS = setOf(
        "kg", "ad", "adet", "gr", "g", "lt", "l", "ml", "fiy", "fiyat", "fiyati", "tl",
        "kdv", "x", "pk", "pkt", "paket"
    )

    private val UTILITY_PROVIDER_TOKENS = setOf(
        "iski", "aski", "izsu", "buski", "meski", "asat", "saski", "koski", "gaski",
        "teski", "deski", "maski", "kaski", "hatsu", "diski", "tiski", "muski", "suski", "baski",
        "igdas", "baskentgaz", "izgaz", "izmirgaz", "bursagaz", "esgaz", "enerya", "palgaz", "samgaz",
        "enerjisa", "bedas", "ayedas", "gdz", "gediz", "sepas", "toroslar", "aydem", "oedas",
        "uedas", "medas", "yedas", "dedas", "tredas", "coruh", "tedas",
        "superonline", "kablonet", "turksat", "turknet", "millenicom", "netspeed",
        "turkcell", "vodafone", "bimcell", "pttcell", "netgsm", "ttnet"
    )

    private fun isUtilityPair(merchantA: String, merchantB: String): Boolean {
        val tokA = normalizeMerchantTokens(merchantA).toSet()
        val tokB = normalizeMerchantTokens(merchantB).toSet()
        return tokA.any { it in UTILITY_PROVIDER_TOKENS && it in tokB }
    }

    fun findDuplicate(
        candidate: ReceiptCandidate,
        existing: List<ReceiptCandidate>,
        timeZoneId: String? = null
    ): DuplicateMatchResult? {
        if (candidate.totalAmount <= 0.0 && candidate.invoiceNo.isBlank() && candidate.lineItems.isEmpty()) {
            return null
        }
        var best: DuplicateMatchResult? = null
        var bestPriority = Int.MAX_VALUE
        for (target in existing) {
            if (candidate.id.isNotBlank() && candidate.id == target.id) continue
            val match = matchPair(candidate, target, timeZoneId) ?: continue
            val priority = match.kind.ordinal
            if (priority < bestPriority) {
                best = match
                bestPriority = priority
                if (priority == 0) break // Exact invoice match cannot be beaten
            }
        }
        return best
    }

    fun matchPair(
        candidate: ReceiptCandidate,
        target: ReceiptCandidate,
        timeZoneId: String? = null
    ): DuplicateMatchResult? {
        val candInv = normalizeInvoiceNo(candidate.invoiceNo)
        val targInv = normalizeInvoiceNo(target.invoiceNo)
        val sameCurrency = normalizeCurrency(candidate.currency) == normalizeCurrency(target.currency)
        val amountMatches = candidate.totalAmount > 0.0 && target.totalAmount > 0.0 &&
            sameCurrency &&
            abs(candidate.totalAmount - target.totalAmount) <= max(0.05, target.totalAmount * 0.002)
        val merchantMatches = merchantsMatch(candidate.merchant, target.merchant)
        val sameDay = areSameCalendarDay(candidate.dateEpoch, target.dateEpoch, timeZoneId)
        val bothHaveDates = candidate.dateEpoch != null && target.dateEpoch != null
        val isUtilityOrRecurring = isUtilityPair(candidate.merchant, target.merchant) ||
            candidate.isRecurring || target.isRecurring
        val utilityCloseDate = isUtilityOrRecurring &&
            areWithinDays(candidate.dateEpoch, target.dateEpoch, maxDays = 14)
        val sameBillingWindow = !bothHaveDates || sameDay || utilityCloseDate
        val retailItemsCloseDate = !bothHaveDates || sameDay ||
            areWithinDays(candidate.dateEpoch, target.dateEpoch, maxDays = 2)
        val conflictingInvoices = candInv.length >= 4 && targInv.length >= 4 && candInv != targInv

        // 1. Exact invoice / receipt number match (guarded for short daily-resetting FİŞ NOs like "0175")
        if (candInv.length >= 4 && candInv == targInv) {
            val strongEnough = candInv.length >= 8 || amountMatches || (merchantMatches && sameDay)
            if (strongEnough) {
                val label = candidate.invoiceNo.trim().ifBlank { candInv }
                return DuplicateMatchResult(
                    kind = DuplicateMatchKind.INVOICE_NO,
                    matchedId = target.id,
                    matchedTitle = target.merchant,
                    matchedAmount = target.totalAmount,
                    matchedCurrency = normalizeCurrency(target.currency),
                    matchedDateEpoch = target.dateEpoch,
                    reasonTr = "Bu fatura zaten işlendi — aynı fiş/fatura no (#$label).",
                    reasonEn = "This bill is already recorded — same receipt/invoice no (#$label)."
                )
            }
        }

        // 2. Product lines & prices + total amount comparison (works even without invoice number or with OCR typos)
        val candItems = candidate.lineItems.filter { abs(it.totalPrice) > 0.001 }
        val targItems = target.lineItems.filter { abs(it.totalPrice) > 0.001 }
        val bothHaveItems = candItems.isNotEmpty() && targItems.isNotEmpty()

        // Guard: fixed-amount recurring/utility bills (e.g., Internet/Phone/TV/Water) often share
        // identical contractNo, amount, and line items across months. When invoice numbers are
        // missing and dates clearly belong to different billing cycles, NEVER flag as duplicate.
        if (bothHaveDates && isUtilityOrRecurring && !sameBillingWindow) {
            return null
        }

        if (amountMatches && bothHaveItems) {
            val itemStats = compareLineItems(candItems, targItems)
            val maxCount = max(candItems.size, targItems.size)
            val sizeDiff = abs(candItems.size - targItems.size)
            val itemsDateOk = if (isUtilityOrRecurring) sameBillingWindow else retailItemsCloseDate

            val isItemDuplicate = itemsDateOk && when {
                maxCount == 1 -> itemStats.matchedCount == 1 &&
                    itemStats.avgNameSim >= 0.60 &&
                    !conflictingInvoices
                maxCount == 2 -> itemStats.matchedCount == 2 &&
                    (!conflictingInvoices || itemStats.avgNameSim >= 0.85)
                else -> (itemStats.matchRatio >= 0.65 && itemStats.valueMatchRatio >= 0.70) ||
                    (itemStats.priceOnlyRatio >= 0.85 && sizeDiff <= 1 && !conflictingInvoices)
            }

            if (isItemDuplicate) {
                val pct = (itemStats.matchRatio.coerceAtLeast(itemStats.priceOnlyRatio) * 100.0).toInt().coerceIn(1, 100)
                val shownMatched = max(itemStats.matchedCount, itemStats.priceOnlyMatchedCount)
                return DuplicateMatchResult(
                    kind = DuplicateMatchKind.ITEMS_AND_TOTAL,
                    matchedId = target.id,
                    matchedTitle = target.merchant,
                    matchedAmount = target.totalAmount,
                    matchedCurrency = normalizeCurrency(target.currency),
                    matchedDateEpoch = target.dateEpoch,
                    matchedItemCount = shownMatched,
                    totalComparedItems = maxCount,
                    reasonTr = "Bu fatura zaten işlendi — aynı tutar ve $shownMatched/$maxCount ürün eşleşti (%$pct).",
                    reasonEn = "This bill is already recorded — same total and $shownMatched/$maxCount items matched ($pct%)."
                )
            }

            // For utility bills, Gemini vs offline OCR may summarize charge lines differently.
            // Fall through when both represent the same utility provider & amount within 14 days.
            if (!isUtilityOrRecurring) {
                return null
            }
        }

        // 3. Exact hash match (only when invoices do not conflict and dates match/are absent)
        if (!conflictingInvoices &&
            (!bothHaveDates || sameDay) &&
            candidate.receiptHash.isNotBlank() &&
            target.receiptHash.isNotBlank() &&
            candidate.receiptHash == target.receiptHash
        ) {
            return DuplicateMatchResult(
                kind = DuplicateMatchKind.EXACT_HASH,
                matchedId = target.id,
                matchedTitle = target.merchant,
                matchedAmount = target.totalAmount,
                matchedCurrency = normalizeCurrency(target.currency),
                matchedDateEpoch = target.dateEpoch,
                reasonTr = "Bu fatura zaten işlendi — aynı fiş özeti (firma, tutar ve tarih) kayıtlı.",
                reasonEn = "This bill is already recorded — same fingerprint (merchant, amount, date)."
            )
        }

        // 4. Fallback when invoice numbers or line items are missing:
        // same total + same merchant + same calendar day (or within 14 days for utility issue vs payment dates).
        if (!conflictingInvoices && amountMatches && merchantMatches && (sameDay || utilityCloseDate)) {
            val sameTime = timesClose(candidate.timeText, target.timeText)
            return DuplicateMatchResult(
                kind = DuplicateMatchKind.AMOUNT_MERCHANT_DATE,
                matchedId = target.id,
                matchedTitle = target.merchant,
                matchedAmount = target.totalAmount,
                matchedCurrency = normalizeCurrency(target.currency),
                matchedDateEpoch = target.dateEpoch,
                reasonTr = when {
                    sameTime -> "Bu fatura zaten işlendi — aynı firma, tutar, tarih ve saatle kayıtlı."
                    sameDay -> "Bu fatura zaten işlendi — aynı firma, tutar ve tarihte kayıtlı."
                    else -> "Bu fatura zaten işlendi — aynı kurum ve tutarda yakın tarihli kayıt mevcut."
                },
                reasonEn = when {
                    sameTime -> "This bill is already recorded — same merchant, total, date, and time."
                    sameDay -> "This bill is already recorded — same merchant, total amount, and date."
                    else -> "This bill is already recorded — same provider and amount around this date."
                }
            )
        }

        // 5. Fallback for OCR merchant misreads: exact same calendar day + exact total amount
        // (only when invoice numbers do not conflict and line items did not already mismatch).
        if (!conflictingInvoices && !bothHaveItems && amountMatches && sameDay && candidate.totalAmount >= 50.0) {
            return DuplicateMatchResult(
                kind = DuplicateMatchKind.AMOUNT_MERCHANT_DATE,
                matchedId = target.id,
                matchedTitle = target.merchant,
                matchedAmount = target.totalAmount,
                matchedCurrency = normalizeCurrency(target.currency),
                matchedDateEpoch = target.dateEpoch,
                reasonTr = "Bu fatura işlenmiş olabilir — aynı tarih ve tutarda kayıt bulundu (${target.merchant}).",
                reasonEn = "This bill may already be recorded — matching date and amount found (${target.merchant})."
            )
        }

        return null
    }

    private data class ItemComparisonStats(
        val matchedCount: Int,
        val matchRatio: Double,
        val valueMatchRatio: Double,
        val avgNameSim: Double,
        val priceOnlyMatchedCount: Int,
        val priceOnlyRatio: Double
    )

    private fun compareLineItems(
        candItems: List<ReceiptLineItem>,
        targItems: List<ReceiptLineItem>
    ): ItemComparisonStats {
        val usedTarg = BooleanArray(targItems.size)
        var matchedCount = 0
        var matchedValueSum = 0.0
        var nameSimSum = 0.0

        val sortedCand = candItems.sortedByDescending { abs(it.totalPrice) }
        for (c in sortedCand) {
            val cNorm = normalizeItemName(c.name)
            var bestIdx = -1
            var bestSim = -1.0
            for (j in targItems.indices) {
                if (usedTarg[j]) continue
                val t = targItems[j]
                if (!itemPriceMatches(c, t)) continue
                val tNorm = normalizeItemName(t.name)
                val sim = itemNameSimilarity(cNorm, tNorm)
                if (sim >= 0.45 && sim > bestSim) {
                    bestSim = sim
                    bestIdx = j
                }
            }
            if (bestIdx >= 0) {
                usedTarg[bestIdx] = true
                matchedCount++
                matchedValueSum += abs(c.totalPrice)
                nameSimSum += bestSim
            }
        }

        // Price-only multiset overlap helps when OCR heavily garbled product letters
        val usedPriceTarg = BooleanArray(targItems.size)
        var priceOnlyMatched = 0
        for (c in candItems) {
            for (j in targItems.indices) {
                if (usedPriceTarg[j]) continue
                if (abs(c.totalPrice - targItems[j].totalPrice) <= max(0.05, abs(targItems[j].totalPrice) * 0.005)) {
                    usedPriceTarg[j] = true
                    priceOnlyMatched++
                    break
                }
            }
        }

        val maxSize = max(candItems.size, targItems.size).coerceAtLeast(1)
        val totalAbsValue = max(
            candItems.sumOf { abs(it.totalPrice) },
            targItems.sumOf { abs(it.totalPrice) }
        ).coerceAtLeast(0.01)

        return ItemComparisonStats(
            matchedCount = matchedCount,
            matchRatio = matchedCount.toDouble() / maxSize.toDouble(),
            valueMatchRatio = matchedValueSum / totalAbsValue,
            avgNameSim = if (matchedCount > 0) nameSimSum / matchedCount.toDouble() else 0.0,
            priceOnlyMatchedCount = priceOnlyMatched,
            priceOnlyRatio = priceOnlyMatched.toDouble() / maxSize.toDouble()
        )
    }

    private fun itemPriceMatches(a: ReceiptLineItem, b: ReceiptLineItem): Boolean {
        val tolTotal = max(0.05, abs(b.totalPrice) * 0.015)
        if ((a.totalPrice < 0) != (b.totalPrice < 0)) return false
        if (abs(a.totalPrice - b.totalPrice) <= tolTotal) return true
        // Fallback: unit price & quantity close
        if (a.unitPrice > 0.0 && b.unitPrice > 0.0 && a.quantity > 0.0 && b.quantity > 0.0) {
            val unitTol = max(0.05, b.unitPrice * 0.02)
            val qtyTol = max(0.02, b.quantity * 0.03)
            return abs(a.unitPrice - b.unitPrice) <= unitTol && abs(a.quantity - b.quantity) <= qtyTol
        }
        return false
    }

    private fun itemNameSimilarity(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val minLen = min(a.length, b.length)
        if (minLen >= 4 && (a.contains(b) || b.contains(a))) return 0.88
        val tokensA = a.split(' ').filter { it.length >= 2 }.toSet()
        val tokensB = b.split(' ').filter { it.length >= 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return if (a.take(5) == b.take(5) && minLen >= 5) 0.7 else 0.0
        }
        val inter = tokensA.count { ta ->
            tokensB.any { tb -> ta == tb || (min(ta.length, tb.length) >= 4 && (ta.startsWith(tb) || tb.startsWith(ta))) }
        }
        val union = (tokensA.size + tokensB.size - inter).coerceAtLeast(1)
        val jaccard = inter.toDouble() / union.toDouble()
        val overlap = inter.toDouble() / min(tokensA.size, tokensB.size).coerceAtLeast(1).toDouble()
        return max(jaccard, overlap * 0.8)
    }

    private fun merchantsMatch(a: String, b: String): Boolean {
        val tokensA = normalizeMerchantTokens(a)
        val tokensB = normalizeMerchantTokens(b)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false
        val joinedA = tokensA.joinToString(" ")
        val joinedB = tokensB.joinToString(" ")
        if (joinedA == joinedB) return true
        if (min(joinedA.length, joinedB.length) >= 3 && (joinedA.contains(joinedB) || joinedB.contains(joinedA))) {
            return true
        }
        val common = tokensA.count { ta ->
            tokensB.any { tb -> ta == tb || (min(ta.length, tb.length) >= 4 && (ta.startsWith(tb) || tb.startsWith(ta))) }
        }
        return common > 0 && common.toDouble() / min(tokensA.size, tokensB.size).toDouble() >= 0.5
    }

    private fun normalizeMerchantTokens(raw: String): List<String> =
        foldTurkish(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it !in CORPORATE_STOP_WORDS }

    private fun normalizeItemName(raw: String): String =
        foldTurkish(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in ITEM_STOP_WORDS }
            .joinToString(" ")

    private fun normalizeInvoiceNo(raw: String): String =
        foldTurkish(raw)
            .replace(Regex("[^a-z0-9]"), "")
            .trim()

    private fun normalizeCurrency(raw: String): String =
        raw.trim().uppercase().ifBlank { "TRY" }

    private fun foldTurkish(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            append(
                when (ch) {
                    'İ', 'I', 'ı', 'i' -> 'i'
                    'Ş', 'ş' -> 's'
                    'Ğ', 'ğ' -> 'g'
                    'Ü', 'ü' -> 'u'
                    'Ö', 'ö' -> 'o'
                    'Ç', 'ç' -> 'c'
                    else -> ch.lowercaseChar()
                }
            )
        }
    }

    private fun areSameCalendarDay(epochA: Long?, epochB: Long?, timeZoneId: String?): Boolean {
        if (epochA == null || epochB == null || epochA <= 0L || epochB <= 0L) return false
        val tz = runCatching {
            if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        }.getOrDefault(TimeZone.getDefault())
        val calA = Calendar.getInstance(tz).apply { timeInMillis = epochA }
        val calB = Calendar.getInstance(tz).apply { timeInMillis = epochB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    private fun areWithinDays(epochA: Long?, epochB: Long?, maxDays: Int): Boolean {
        if (epochA == null || epochB == null || epochA <= 0L || epochB <= 0L) return false
        val diff = abs(epochA - epochB)
        return diff <= maxDays.toLong() * 86_400_000L
    }

    private fun timesClose(a: String, b: String): Boolean {
        val pa = parseMinutes(a) ?: return false
        val pb = parseMinutes(b) ?: return false
        return abs(pa - pb) <= 15
    }

    private fun parseMinutes(raw: String): Int? {
        val m = Regex("(\\d{1,2}):(\\d{2})").find(raw.trim()) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return h * 60 + min
    }
}
