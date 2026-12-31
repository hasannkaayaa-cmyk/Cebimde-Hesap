package com.example.model

import com.example.ui.components.UtilityBrandCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val trLocale = Locale("tr", "TR")

data class LearnedScanTemplate(
    val id: String,
    val merchantPattern: String,
    val displayMerchant: String = "",
    val provider: String = "",
    val category: String = "",
    val isRegular: Boolean = false,
    val consumptionUnit: String = "",
    val totalAnchor: String = "",
    val vatAnchor: String = "",
    val invoiceAnchor: String = "",
    val contractAnchor: String = "",
    val defaultCardLast4: String = "",
    val defaultAccountId: String = "",
    val hitCount: Int = 1,
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

data class ScanHistoryEntry(
    val id: String,
    val timestampEpoch: Long = System.currentTimeMillis(),
    val merchant: String,
    val amount: Double,
    val currency: String = "TRY",
    val engine: String, // ONLINE, OFFLINE, FALLBACK, LEARNED
    val status: String, // OK, DUPLICATE, MATCHED_ORDER, LEARNED_RULE
    val detail: String = "",
    val invoiceNo: String = "",
    val contractNo: String = "",
    val matchedAccountLabel: String = ""
)

data class StandingOrderMatch(
    val accountId: String?,
    val cardLast4: String?,
    val accountLabel: String,
    val autoPay: Boolean,
    val regular: Boolean,
    val utilityProvider: String?,
    val category: String?,
    val familyMember: String?,
    val matchReasonTr: String,
    val matchReasonEn: String
)

object ScanLearningCodec {
    private const val MAX_TEMPLATES = 60
    private const val MAX_HISTORY = 40
    private const val MAX_CHAT_MESSAGES = 60

    fun encodeTemplates(items: List<LearnedScanTemplate>): String {
        val arr = JSONArray()
        items.sortedByDescending { it.updatedAtEpoch }.take(MAX_TEMPLATES).forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("merchantPattern", t.merchantPattern)
                    put("displayMerchant", t.displayMerchant)
                    put("provider", t.provider)
                    put("category", t.category)
                    put("isRegular", t.isRegular)
                    put("consumptionUnit", t.consumptionUnit)
                    put("totalAnchor", t.totalAnchor)
                    put("vatAnchor", t.vatAnchor)
                    put("invoiceAnchor", t.invoiceAnchor)
                    put("contractAnchor", t.contractAnchor)
                    put("defaultCardLast4", t.defaultCardLast4)
                    put("defaultAccountId", t.defaultAccountId)
                    put("hitCount", t.hitCount)
                    put("updatedAtEpoch", t.updatedAtEpoch)
                }
            )
        }
        return arr.toString()
    }

    fun decodeTemplates(raw: String?): List<LearnedScanTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pattern = o.optString("merchantPattern").trim()
                    if (pattern.isBlank()) continue
                    add(
                        LearnedScanTemplate(
                            id = o.optString("id").ifBlank { pattern },
                            merchantPattern = pattern,
                            displayMerchant = o.optString("displayMerchant"),
                            provider = o.optString("provider"),
                            category = o.optString("category"),
                            isRegular = o.optBoolean("isRegular", false),
                            consumptionUnit = o.optString("consumptionUnit"),
                            totalAnchor = o.optString("totalAnchor"),
                            vatAnchor = o.optString("vatAnchor"),
                            invoiceAnchor = o.optString("invoiceAnchor"),
                            contractAnchor = o.optString("contractAnchor"),
                            defaultCardLast4 = o.optString("defaultCardLast4"),
                            defaultAccountId = o.optString("defaultAccountId"),
                            hitCount = o.optInt("hitCount", 1).coerceAtLeast(1),
                            updatedAtEpoch = o.optLong("updatedAtEpoch", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun upsertTemplate(
        existing: List<LearnedScanTemplate>,
        incoming: LearnedScanTemplate
    ): List<LearnedScanTemplate> {
        val normKey = incoming.id.trim().lowercase(trLocale)
        val prior = existing.firstOrNull { it.id.trim().lowercase(trLocale) == normKey }
        val merged = if (prior != null) {
            prior.copy(
                displayMerchant = incoming.displayMerchant.ifBlank { prior.displayMerchant },
                provider = incoming.provider.ifBlank { prior.provider },
                category = incoming.category.ifBlank { prior.category },
                isRegular = incoming.isRegular || prior.isRegular,
                consumptionUnit = incoming.consumptionUnit.ifBlank { prior.consumptionUnit },
                totalAnchor = incoming.totalAnchor.ifBlank { prior.totalAnchor },
                vatAnchor = incoming.vatAnchor.ifBlank { prior.vatAnchor },
                invoiceAnchor = incoming.invoiceAnchor.ifBlank { prior.invoiceAnchor },
                contractAnchor = incoming.contractAnchor.ifBlank { prior.contractAnchor },
                defaultCardLast4 = incoming.defaultCardLast4.ifBlank { prior.defaultCardLast4 },
                defaultAccountId = incoming.defaultAccountId.ifBlank { prior.defaultAccountId },
                hitCount = prior.hitCount + 1,
                updatedAtEpoch = incoming.updatedAtEpoch
            )
        } else {
            incoming
        }
        return (listOf(merged) + existing.filterNot { it.id.trim().lowercase(trLocale) == normKey })
            .sortedByDescending { it.updatedAtEpoch }
            .take(MAX_TEMPLATES)
    }

    fun encodeHistory(items: List<ScanHistoryEntry>): String {
        val arr = JSONArray()
        items.sortedByDescending { it.timestampEpoch }.take(MAX_HISTORY).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("timestampEpoch", e.timestampEpoch)
                    put("merchant", e.merchant)
                    put("amount", e.amount)
                    put("currency", e.currency)
                    put("engine", e.engine)
                    put("status", e.status)
                    put("detail", e.detail)
                    put("invoiceNo", e.invoiceNo)
                    put("contractNo", e.contractNo)
                    put("matchedAccountLabel", e.matchedAccountLabel)
                }
            )
        }
        return arr.toString()
    }

    fun decodeHistory(raw: String?): List<ScanHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isBlank()) continue
                    add(
                        ScanHistoryEntry(
                            id = id,
                            timestampEpoch = o.optLong("timestampEpoch", 0L),
                            merchant = o.optString("merchant"),
                            amount = o.optDouble("amount", 0.0),
                            currency = o.optString("currency", "TRY").ifBlank { "TRY" },
                            engine = o.optString("engine", "OFFLINE"),
                            status = o.optString("status", "OK"),
                            detail = o.optString("detail"),
                            invoiceNo = o.optString("invoiceNo"),
                            contractNo = o.optString("contractNo"),
                            matchedAccountLabel = o.optString("matchedAccountLabel")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeChatMessages(messages: List<ChatMessage>): String {
        val arr = JSONArray()
        messages.takeLast(MAX_CHAT_MESSAGES).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("isUser", m.isUser)
                    put("text", m.text)
                    put("timestamp", m.timestamp)
                }
            )
        }
        return arr.toString()
    }

    fun decodeChatMessages(raw: String?): List<ChatMessage> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = o.optString("text")
                    if (text.isBlank()) continue
                    add(
                        ChatMessage(
                            id = o.optString("id").ifBlank { "msg_$i" },
                            isUser = o.optBoolean("isUser", false),
                            text = text,
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object StandingOrderAccountMatcher {

    fun normalizeId(raw: String?): String =
        raw.orEmpty()
            .uppercase(trLocale)
            .replace(Regex("[^A-Z0-9]"), "")

    fun matchForParsedReceipt(
        parsed: ParsedReceiptResult,
        existingTransactions: List<FinanceTransaction>,
        accounts: List<BankAccount>
    ): StandingOrderMatch? {
        val normContract = normalizeId(parsed.contractNo)
        val normInstall = normalizeId(parsed.installationNo)
        val normProvider = parsed.utilityProvider.trim().lowercase(trLocale).ifBlank {
            UtilityBrandCatalog.detectUtility(
                merchantOrTitle = parsed.merchant,
                categoryHint = parsed.category,
                explicitProvider = parsed.utilityProvider
            )?.provider?.lowercase(trLocale).orEmpty()
        }

        val candidates = existingTransactions
            .filter { !it.deleted && it.kind == "EXPENSE" && (!it.accountId.isNullOrBlank() || !it.cardLast4.isNullOrBlank()) }
            .sortedByDescending { it.effectiveBillingDateEpoch() }

        // 1. Exact contract number match (highest confidence)
        if (normContract.length >= 4) {
            val hit = candidates.firstOrNull { normalizeId(it.contractNo) == normContract }
            if (hit != null) {
                return buildMatch(
                    hit = hit,
                    accounts = accounts,
                    reasonTr = "Sözleşme no (${parsed.contractNo.trim()}) ile kayıtlı talimat kartı bulundu",
                    reasonEn = "Matched standing-order card by contract no (${parsed.contractNo.trim()})"
                )
            }
        }

        // 2. Exact installation / subscriber number match
        if (normInstall.length >= 4) {
            val hit = candidates.firstOrNull { normalizeId(it.installationNo) == normInstall }
            if (hit != null) {
                return buildMatch(
                    hit = hit,
                    accounts = accounts,
                    reasonTr = "Tesisat/abone no (${parsed.installationNo.trim()}) ile kayıtlı kart bulundu",
                    reasonEn = "Matched standing-order card by subscriber no (${parsed.installationNo.trim()})"
                )
            }
        }

        // 3. Same utility provider with an existing auto-pay / regular instruction
        if (normProvider.isNotBlank()) {
            val hit = candidates.firstOrNull { tx ->
                val txProv = tx.utilityProvider.orEmpty().trim().lowercase(trLocale)
                val matchesProv = txProv.isNotBlank() && (txProv == normProvider || txProv.contains(normProvider) || normProvider.contains(txProv))
                matchesProv && (tx.autoPay || tx.regular)
            }
            if (hit != null) {
                return buildMatch(
                    hit = hit,
                    accounts = accounts,
                    reasonTr = "${hit.utilityProvider ?: parsed.utilityProvider} düzenli talimat kartı eşleşti",
                    reasonEn = "Matched recurring order card for ${hit.utilityProvider ?: parsed.utilityProvider}"
                )
            }
        }

        return null
    }

    private fun buildMatch(
        hit: FinanceTransaction,
        accounts: List<BankAccount>,
        reasonTr: String,
        reasonEn: String
    ): StandingOrderMatch? {
        val acc = hit.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: hit.cardLast4?.let { l4 -> accounts.firstOrNull { it.last4Digits == l4 } }
        val resolvedLast4 = acc?.last4Digits?.takeIf { it.isNotBlank() } ?: hit.cardLast4?.takeIf { it.isNotBlank() }
        if (acc == null && resolvedLast4 == null) return null
        val label = acc?.let { "${it.bankName}${resolvedLast4?.let { d -> " *$d" } ?: ""}" }
            ?: "Kart *$resolvedLast4"
        return StandingOrderMatch(
            accountId = acc?.id ?: hit.accountId,
            cardLast4 = resolvedLast4,
            accountLabel = label,
            autoPay = hit.autoPay,
            regular = hit.regular,
            utilityProvider = hit.utilityProvider,
            category = hit.category.takeIf { it.isNotBlank() },
            familyMember = hit.familyMember?.takeIf { it.isNotBlank() },
            matchReasonTr = reasonTr,
            matchReasonEn = reasonEn
        )
    }
}
