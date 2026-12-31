package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.BankAccount
import com.example.model.DebtRecord
import com.example.model.FinanceFormatters
import com.example.model.FinanceTransaction
import com.example.model.ParsedLoanInstallment
import com.example.model.ParsedLoanPlanResult
import com.example.model.ParsedReceiptResult
import com.example.model.ParsedSalaryImportEntry
import com.example.model.ReminderItem
import com.example.model.SmartReminderSuggestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.security.MessageDigest

private const val TAG = "AiFinanceRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiAnomalyFinding(
    val transactionId: String,
    val targetType: String = "TX",
    val title: String,
    val summaryLine: String = "",
    val reason: String
)

data class AiAppAuditItem(
    val category: String,
    val screenName: String,
    val title: String,
    val detail: String,
    val errorMessage: String = ""
)

data class AiAppAuditSummary(
    val addedIdeas: Int,
    val addedBugs: Int,
    val skippedDuplicates: Int,
    val highlights: List<String> = emptyList(),
    val scannedAtEpoch: Long = System.currentTimeMillis()
)

class AiFinanceRepository {

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "merchant" to Schema.string(description = "Satıcı veya kurum adı"),
            "category" to Schema.string(description = "En uygun Türkçe kategori: Market, Yeme-İçme, Doğalgaz, Elektrik, Su, İnternet, Telefon, Abonelik, Kira, Aidat, Sigorta, Sağlık, Eğitim, Hukuk, Kıyafet, Ulaşım, Ev Tamir, Araç Tamir, Diğer"),
            "isRegular" to Schema.boolean(description = "Düzenli aylık gider/fatura ise true (Elektrik, Doğalgaz, Su, İnternet, Telefon, Abonelik, Kira, Aidat, Sigorta)"),
            "utilityProvider" to Schema.string(description = "Fatura kurumu/markası (ör. Enerjisa, BEDAŞ, AYEDAŞ, CK Boğaziçi, İGDAŞ, Başkentgaz, İSKİ, ASKİ, Turkcell, Vodafone, Türk Telekom, Superonline, TurkNet, Türksat Kablonet), yoksa boş string"),
            "consumptionAmount" to Schema.double(description = "Faturadaki toplam tüketim miktarı (Elektrik: kWh, Doğalgaz/Su: m3, İnternet/Telefon: GB), yoksa 0.0"),
            "consumptionUnit" to Schema.string(description = "Tüketim birimi (kWh, m³, GB, dk, Adet), yoksa boş string"),
            "readingDays" to Schema.integer(description = "Fatura okuma/dönem gün sayısı (ilk ve son okuma farkı), yoksa 0"),
            "contractNo" to Schema.string(description = "Varsa sözleşme/hesap numarası, yoksa boş string"),
            "installationNo" to Schema.string(description = "Varsa tesisat/abone/sayaç numarası, yoksa boş string"),
            "totalAmount" to Schema.double(description = "Fiş/faturaya ÖDENEN KDV dahil genel toplam tutar. 'Ödenecek KDV Dahil Tutar', 'TOPLAM', 'GENEL TOPLAM' veya kart slip tutarını al. 'İNDİRİM TOPLAMI', 'KDV MATRAH' veya negatif satır indirimlerini ASLA toplam tutar sanma."),
            "vatRate" to Schema.double(description = "Fişe yansıtılan efektif KDV oranı yüzde olarak. Karma KDV'li fişlerde (ör. gıda %1 + poşet %20) tek bir ürün satırının oranını (1, 10 veya 20) ASLA körü körüne yazma! Önce fiş altındaki 'TOPKDV' / 'TOPLAM KDV' tutarını birebir oku, sonra TOPKDV / (TOPLAM - TOPKDV) * 100 formülüyle iki ondalıklı efektif oranı hesapla. Örnekteki sayıları ASLA kopyalama, sadece mevcut belgedeki gerçek rakamları kullan; yoksa 0."),
            "vatAmount" to Schema.double(description = "Fiş/faturadaki TOPLAM KDV tutarı. Hakmar vb. Türk market fişlerinde bitişik 'TOPKDV' (ör. 'TOPKDV *9,71' -> 9.71) veya 'TOPLAM KDV' satırındaki tutardır; tablo varsa 'KDV TUTAR' satırlarının toplamıdır. Örnek sayıları kopyalama, mevcut görseldeki gerçek TOPKDV değerini birebir oku; yoksa 0."),
            "currency" to Schema.string(description = "Para birimi kodu: TRY, USD, EUR veya GBP. Türk fiş/faturalarında (KDV, A.Ş., TL, ₺, BİM, Hakmar, Migros vb.) ₺ sembolünü £/GBP sanma; açıkça USD/EUR/GBP yazmadıkça TRY döndür."),
            "invoiceNo" to Schema.string(description = "Fatura veya fiş numarası, yoksa boş string"),
            "cardLast4" to Schema.string(description = "Ödeme yapılan kartın son 4 hanesi, yoksa boş string"),
            "dateText" to Schema.string(description = "Fatura KESİLME / düzenleme tarihi (son ödeme tarihi DEĞİL) dd.MM.yyyy formatında"),
            "timeText" to Schema.string(description = "Fiş veya fatura saati HH:mm formatında, yoksa boş string"),
            "lineItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Ürün veya hizmet adı (indirim satırıysa kısa açıklama)"),
                        "quantity" to Schema.double(description = "Miktar veya ağırlık (ör. 1, 2, 0.69). Yoksa 1."),
                        "unit" to Schema.string(description = "Birim: Adet, kg, lt, g, Paket veya İndirim"),
                        "unitPrice" to Schema.double(description = "Birim fiyat (yoksa satır tutarı / miktar)"),
                        "totalPrice" to Schema.double(description = "Satır toplam tutarı (KDV dahil, indirim satırında negatif ör. -130.0)"),
                        "vatRate" to Schema.double(description = "Bu ürün satırının KDV oranı yüzde olarak (ör. 0, 1, 10, 20)")
                    ),
                    optionalProperties = listOf("unit", "unitPrice")
                ),
                description = "Fiş/faturadaki tüm ürün/hizmet ve indirim satırları; her biri ayrı KDV oranıyla."
            )
        ),
        optionalProperties = listOf(
            "isRegular", "utilityProvider", "consumptionAmount", "consumptionUnit",
            "readingDays", "contractNo", "installationNo", "invoiceNo", "cardLast4", "dateText", "timeText", "lineItems"
        )
    )

    private val anomalySchema = Schema.obj(
        properties = mapOf(
            "hasAnomaly" to Schema.boolean(description = "Yanlış işlenmiş veya şüpheli kayıt varsa true"),
            "targetType" to Schema.string(description = "Kayıt tipi: TX, DEBT veya ACCOUNT"),
            "targetId" to Schema.string(description = "Şüpheli kaydın ID değeri"),
            "title" to Schema.string(description = "Kaydın kısa başlığı"),
            "summaryLine" to Schema.string(description = "Şüpheli kaydı tek satırda özetleyen metin (ör. Migros Market • 3.420 ₺ • 12.04)"),
            "reason" to Schema.string(description = "Neden yanlış işlenmiş olabileceğine dair kısa Türkçe açıklama")
        ),
        optionalProperties = listOf("targetType", "targetId", "title", "summaryLine", "reason")
    )

    private val appAuditSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(description = "Sadece 'ONERI' (tasarım/özellik/UX iyileştirmesi) veya 'HATA' (gerçek çalışma zamanı hatası, yapılandırma veya veri/UX tutarsızlığı)"),
                        "screenName" to Schema.string(description = "Şu listeden en uygun ekran adı: Özet, Gider / Borç, Gelir / Bütçe, Banka & Kart, Aile, Rapor / YZ, Hesap & Ayarlar, Bildirimler, Döviz & Emtia, Hızlı Ekle, Fiş Tarama, Yüzen Buton, Diğer"),
                        "title" to Schema.string(description = "Kısa ve net Türkçe başlık (en fazla 60 karakter)"),
                        "detail" to Schema.string(description = "Uygulanabilir, somut Türkçe açıklama ve neden faydalı olacağı"),
                        "errorMessage" to Schema.string(description = "Yalnızca yakalanmış gerçek bir hata mesajı varsa kopyala; yoksa boş string")
                    ),
                    optionalProperties = listOf("errorMessage")
                ),
                description = "1 ila 5 arası, yüksek değerli ve mevcut kayıtlarla çakışmayan tasarım/özellik önerisi veya hata kaydı"
            )
        )
    )

    private val salaryHistorySchema = Schema.obj(
        properties = mapOf(
            "entries" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "periodLabel" to Schema.string(description = "Dönem başlığı (ör. 2024 Ocak, Başlangıç Maaşı, Temmuz 2025 Zam)"),
                        "amountText" to Schema.string(description = "Maaş tutarı belgede yazıldığı gibi aynen STRING olarak kopyala (ör. '45.000,00')"),
                        "effectiveDateText" to Schema.string(description = "Geçerlilik başlangıç tarihi GÜN/AY/YIL formatında (ör. '01/01/2025')")
                    )
                )
            )
        )
    )

    private val smartReminderSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Hatırlatma / talimat başlığı (ör. Enerjisa Elektrik Faturası)"),
                        "category" to Schema.string(description = "Kategori (ör. Elektrik, Doğalgaz, Su, İnternet, Telefon, Abonelik, Kira, Aidat)"),
                        "provider" to Schema.string(description = "Kurum / marka adı (yoksa boş string)"),
                        "contractNo" to Schema.string(description = "Sözleşme / hesap numarası (önceki faturalardan, yoksa boş string)"),
                        "installationNo" to Schema.string(description = "Tesisat / abone numarası (önceki faturalardan, yoksa boş string)"),
                        "accountId" to Schema.string(description = "Ödeme yapılan kart/hesap ID (yoksa boş string)"),
                        "cardLast4" to Schema.string(description = "Varsa kartın son 4 hanesi (yoksa boş string)"),
                        "suggestedDueDay" to Schema.integer(description = "Önceki faturalara göre aylık son ödeme günü (1-31)"),
                        "averageAmount" to Schema.double(description = "Ortalama aylık tutar (TL)"),
                        "autoPaySuggested" to Schema.boolean(description = "Otomatik fatura talimatı hatırlatması öneriliyorsa true"),
                        "reason" to Schema.string(description = "Neden bu hatırlatma/talimatın önerildiğine dair kısa Türkçe açıklama"),
                        "matchingTxIds" to Schema.array(items = Schema.string(description = "İlgili işlem ID'leri"))
                    ),
                    optionalProperties = listOf("provider", "contractNo", "installationNo", "accountId", "cardLast4", "matchingTxIds")
                )
            )
        )
    )

    private val statementSchema = Schema.obj(
        properties = mapOf(
            "bankName" to Schema.string(description = "Banka adı (ör. Yapı Kredi, Garanti BBVA, İş Bankası, Akbank, QNB)"),
            "accountName" to Schema.string(description = "Kart veya hesap adı (ör. World Kredi Kartı, Vadesiz Hesap)"),
            "accountType" to Schema.string(description = "KREDI_KARTI veya VADESIZ"),
            "cardLast4" to Schema.string(description = "Varsa kartın son 4 hanesi"),
            "statementMonth" to Schema.integer(description = "Ekstrenin ait olduğu ay (1-12)"),
            "statementYear" to Schema.integer(description = "Ekstrenin ait olduğu yıl (ör. 2026)"),
            "totalAmount" to Schema.double(description = "Ekstre dönem toplam tutarı"),
            "transactions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "İşlem/üye işyeri adı"),
                        "category" to Schema.string(description = "Türkçe kategori: Market, Yeme-İçme, Doğalgaz, Elektrik, Su, İnternet, Telefon, Sağlık, Eğitim, Giyim, Ulaşım, Abonelik, Maaş, Diğer"),
                        "amount" to Schema.double(description = "Pozitif işlem tutarı"),
                        "currency" to Schema.string(description = "TRY, USD, EUR"),
                        "kind" to Schema.string(description = "EXPENSE veya INCOME"),
                        "dayOfMonth" to Schema.integer(description = "İşlemin ay içindeki günü (1-31)"),
                        "isInstallment" to Schema.boolean(description = "Taksitli işlemse true")
                    )
                )
            )
        ),
        optionalProperties = listOf("cardLast4", "totalAmount")
    )

    private val loanPlanSchema = Schema.obj(
        properties = mapOf(
            "bankName" to Schema.string(description = "Banka adı (ör. Enpara Bank, Ziraat Bankası, Garanti BBVA, İş Bankası, Yapı Kredi, Akbank, QNB)"),
            "title" to Schema.string(description = "Kredi türü/başlığı (ör. İhtiyaç Kredisi, Konut Kredisi, Taşıt Kredisi)"),
            "referenceNo" to Schema.string(description = "Varsa kredi referans numarası / sözleşme no, yoksa boş string"),
            "currency" to Schema.string(description = "Para birimi: TRY, USD, EUR"),
            "principalAmountText" to Schema.string(description = "Kredi tutarı / anapara — belgede yazıldığı gibi aynen kopyala (ör. '100.000,00')"),
            "totalRepaymentText" to Schema.string(description = "Geri ödenecek toplam tutar — belgede yazıldığı gibi aynen kopyala (ör. '149.238,19')"),
            "deductionFeeText" to Schema.string(description = "Sigorta prim tutarı + dosya/tahsis masrafı — yoksa '' (ör. '-' ise '')"),
            "monthlyInterestRateText" to Schema.string(description = "Aylık faiz oranı — Yıllık veya gecikme oranı DEĞİL, belgede yazıldığı gibi (ör. '%5,09')"),
            "annualInterestRateText" to Schema.string(description = "Yıllık faiz oranı — varsa belgede yazıldığı gibi (ör. '%61,08'), yoksa ''"),
            "effectiveAnnualRateText" to Schema.string(description = "Efektif yıllık faiz oranı / yıllık maliyet oranı — varsa (ör. '%115,6008'), yoksa ''"),
            "installmentCount" to Schema.integer(description = "Toplam taksit sayısı (sıra no 0 HARİÇ, ör. 12)"),
            "installmentAmountText" to Schema.string(description = "Aylık standart taksit tutarı — belgede yazıldığı gibi aynen kopyala (ör. '12.436,52')"),
            "startDateText" to Schema.string(description = "Kredi başlangıç / kullanım tarihi GÜN.AY.YIL veya GÜN/AY/YIL formatında (ör. '05/05/2026')"),
            "endDateText" to Schema.string(description = "Kredi bitiş / son taksit tarihi GÜN.AY.YIL veya GÜN/AY/YIL formatında (ör. '08/05/2027')"),
            "installments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer(description = "Taksit sıra numarası (1..N). Sıra no 0 ve Toplam satırını ASLA ekleme."),
                        "dueDateText" to Schema.string(description = "Taksit vade/ödeme tarihi GÜN/AY/YIL (ör. '08/01/2027' = 8 Ocak 2027)"),
                        "amountText" to Schema.string(description = "Bu satırın taksit tutarı — belgede yazıldığı gibi (ör. '12.436,52')"),
                        "principalPartText" to Schema.string(description = "Bu satırdaki Anapara tutarı — belgede yazıldığı gibi, yoksa ''"),
                        "interestPartText" to Schema.string(description = "Bu satırdaki Faiz tutarı (KKDF/BSMV hariç sadece Faiz sütunu varsa onu yaz), yoksa ''"),
                        "kkdfPartText" to Schema.string(description = "Bu satırdaki KKDF tutarı, yoksa ''"),
                        "bsmvPartText" to Schema.string(description = "Bu satırdaki BSMV tutarı, yoksa ''"),
                        "isPaid" to Schema.boolean(description = "Belgede açıkça 'Ödendi', 'Tahsil Edildi', 'Kapandı' yazıyorsa true, aksi halde false")
                    ),
                    optionalProperties = listOf("principalPartText", "interestPartText", "kkdfPartText", "bsmvPartText", "isPaid")
                ),
                description = "Ödeme planındaki 1..N arası tüm gerçek taksit satırları (0 nolu kullanım satırı ve Toplam satırı HARİÇ)"
            )
        ),
        optionalProperties = listOf(
            "referenceNo", "deductionFeeText", "monthlyInterestRateText",
            "annualInterestRateText", "effectiveAnnualRateText", "startDateText", "endDateText"
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "Sen Cebimde Hesap uygulamasının Türkçe kişisel finans, bütçe, borç, KDV ve yatırım danışmanısın. " +
                        "Kullanıcının gerçek verilerine dayanarak net, pratik, uygulanabilir tavsiyeler ver. " +
                        "Asla uydurma rakamlar verme; kullanıcının paylaştığı hesap özetini kullan."
                )
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryReceiptModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, receiptSchema)
    }

    private val fallbackReceiptModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, receiptSchema)
    }

    private val plainJsonReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val plainTextReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryAnomalyModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, anomalySchema)
    }

    private val fallbackAnomalyModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, anomalySchema)
    }

    private val primaryAppAuditModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, appAuditSchema, maxTokens = 4096)
    }

    private val fallbackAppAuditModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, appAuditSchema, maxTokens = 4096)
    }

    private val primaryStatementModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, statementSchema)
    }

    private val fallbackStatementModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, statementSchema)
    }

    private val primaryLoanPlanModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, loanPlanSchema, maxTokens = 8192)
    }

    private val fallbackLoanPlanModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, loanPlanSchema, maxTokens = 8192)
    }

    private val primarySalaryHistoryModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, salaryHistorySchema, maxTokens = 8192)
    }

    private val fallbackSalaryHistoryModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, salaryHistorySchema, maxTokens = 8192)
    }

    private val primarySmartReminderModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, smartReminderSchema, maxTokens = 8192)
    }

    private val fallbackSmartReminderModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, smartReminderSchema, maxTokens = 8192)
    }

    private val plainJsonWideModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private data class AiCacheEntry<T>(
        val value: T,
        val expiresAtEpoch: Long
    )

    private val cacheLock = Any()
    private val rateLimitMutex = Mutex()
    private val recentCallTimestamps = ArrayDeque<Long>()
    private var lastCloudCallEpoch: Long = 0L

    private val maxCacheSize = 40
    private val chatCacheTtlMs = 10L * 60_000L
    private val anomalyCacheTtlMs = 15L * 60_000L
    private val appAuditCacheTtlMs = 30L * 60_000L
    private val smartReminderCacheTtlMs = 20L * 60_000L
    private val minSpacingBetweenCallsMs = 2_500L
    private val rollingWindowMs = 60_000L
    private val maxCallsPerRollingMinute = 8

    private val chatCache = object : LinkedHashMap<String, AiCacheEntry<String>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AiCacheEntry<String>>?): Boolean = size > maxCacheSize
    }
    private val anomalyCache = object : LinkedHashMap<String, AiCacheEntry<AiAnomalyFinding?>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AiCacheEntry<AiAnomalyFinding?>>?): Boolean = size > maxCacheSize
    }
    private val appAuditCache = object : LinkedHashMap<String, AiCacheEntry<List<AiAppAuditItem>>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AiCacheEntry<List<AiAppAuditItem>>>?): Boolean = size > maxCacheSize
    }
    private val smartReminderCache = object : LinkedHashMap<String, AiCacheEntry<List<SmartReminderSuggestion>>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AiCacheEntry<List<SmartReminderSuggestion>>>?): Boolean = size > maxCacheSize
    }

    private val _lastResponseFromCache = MutableStateFlow(false)
    val lastResponseFromCache: StateFlow<Boolean> = _lastResponseFromCache.asStateFlow()

    @Volatile
    private var quotaCooldownUntilEpoch: Long = 0L

    fun isInQuotaCooldown(): Boolean = System.currentTimeMillis() < quotaCooldownUntilEpoch

    private fun recordQuotaCooldown(durationMs: Long = 60_000L) {
        quotaCooldownUntilEpoch = maxOf(quotaCooldownUntilEpoch, System.currentTimeMillis() + durationMs)
    }

    private fun cacheKeyOf(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun <T> readCache(map: LinkedHashMap<String, AiCacheEntry<T>>, key: String): Pair<Boolean, T?> {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val entry = map[key] ?: return false to null
            if (entry.expiresAtEpoch <= now) {
                map.remove(key)
                return false to null
            }
            return true to entry.value
        }
    }

    private fun <T> writeCache(map: LinkedHashMap<String, AiCacheEntry<T>>, key: String, value: T, ttlMs: Long) {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            map[key] = AiCacheEntry(value = value, expiresAtEpoch = now + ttlMs)
        }
    }

    /**
     * Smart client-side sliding-window rate limiter. Never applies a daily scan limit;
     * it only paces rapid burst requests so regional per-minute limits are respected.
     */
    private suspend fun acquireRateLimitSlot() {
        rateLimitMutex.withLock {
            var now = System.currentTimeMillis()
            val sinceLast = now - lastCloudCallEpoch
            if (lastCloudCallEpoch > 0L && sinceLast < minSpacingBetweenCallsMs) {
                delay(minSpacingBetweenCallsMs - sinceLast)
                now = System.currentTimeMillis()
            }
            while (recentCallTimestamps.isNotEmpty() && now - recentCallTimestamps.first() >= rollingWindowMs) {
                recentCallTimestamps.removeFirst()
            }
            if (recentCallTimestamps.size >= maxCallsPerRollingMinute) {
                val waitMs = (rollingWindowMs - (now - recentCallTimestamps.first())).coerceIn(500L, 15_000L)
                delay(waitMs)
                now = System.currentTimeMillis()
                while (recentCallTimestamps.isNotEmpty() && now - recentCallTimestamps.first() >= rollingWindowMs) {
                    recentCallTimestamps.removeFirst()
                }
            }
            lastCloudCallEpoch = now
            recentCallTimestamps.addLast(now)
        }
    }

    private fun isQuotaOrRateLimitFailure(e: Exception): Boolean {
        if (e is QuotaExceededException) return true
        val message = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return "429" in message ||
            "quota" in message ||
            "rate limit" in message ||
            "too many requests" in message ||
            "resource_exhausted" in message ||
            "resource exhausted" in message ||
            "request limit per minute" in message
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val message = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return e.javaClass.simpleName.contains("Unknown", ignoreCase = true) ||
            "something unexpected happened" in message ||
            TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
    }

    private fun extractReadableError(e: Exception, label: String = "Fiş/fatura taranamadı"): String {
        val messages = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { t -> t.message?.trim()?.takeIf { it.isNotBlank() } }
            .distinct()
            .toList()
        val combined = messages.joinToString(" | ")
        val lower = combined.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "Güvenlik doğrulaması (App Check) başarısız oldu. Lütfen internete bağlı olduğunuzdan emin olun. ($combined)"
            "429" in lower || "quota" in lower || "rate limit" in lower || "resource_exhausted" in lower || "resource exhausted" in lower || "request limit per minute" in lower ->
                "Yapay zekâ sunucu dakikalık kotası geçici olarak doldu (uygulamada günlük tarama sınırı yoktur). Lütfen kısa bir süre bekleyip tekrar deneyin."
            "timeout" in lower || "timed out" in lower ->
                "Analiz zaman aşımına uğradı. Lütfen tekrar deneyin."
            "something unexpected happened" in lower ->
                "Belge işlenirken yapay zekâ servisinde beklenmedik bir hata oluştu. Lütfen tekrar deneyin."
            messages.isNotEmpty() ->
                "$label: $combined"
            else ->
                "$label (${e.javaClass.simpleName})."
        }
    }

    private suspend fun collectModelText(model: GenerativeModel, prompt: Content): String {
        val sb = StringBuilder()
        var streamFailed = false
        try {
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (streamErr: Exception) {
            if (isQuotaOrRateLimitFailure(streamErr)) {
                recordQuotaCooldown()
                throw streamErr
            }
            streamFailed = true
            Log.w(TAG, "Stream failed, falling back to single response: ${streamErr.message}")
        }
        if (!streamFailed && sb.isNotBlank()) return sb.toString()
        return model.generateContent(prompt).text.orEmpty()
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val stripped = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        val jsonSlice = if (start >= 0 && end > start) stripped.substring(start, end + 1) else stripped
        return JSONObject(jsonSlice)
    }

    private fun JSONObject.safeDouble(key: String, fallback: Double = 0.0): Double {
        if (!has(key) || isNull(key)) return fallback
        val v = optDouble(key, fallback)
        return if (v.isFinite()) v else fallback
    }

    private fun isRegionalQuotaExhausted(e: Exception): Boolean {
        val message = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return "request limit per minute" in message && "region" in message
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        var hitQuota = false
        acquireRateLimitSlot()
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            quotaCooldownUntilEpoch = 0L
            return result
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out, falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            if (isQuotaOrRateLimitFailure(e)) {
                hitQuota = true
                recordQuotaCooldown()
                if (isRegionalQuotaExhausted(e)) {
                    Log.w(TAG, "Regional RPM quota exhausted; skipping immediate fallback call to avoid compounding limit", e)
                    throw e
                }
            }
            Log.w(TAG, "Primary model transient failure, falling back: ${e.message}", e)
        }
        if (hitQuota) {
            delay(1_500L)
        }
        return try {
            val result = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
            quotaCooldownUntilEpoch = 0L
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isQuotaOrRateLimitFailure(e)) {
                recordQuotaCooldown()
            }
            throw e
        }
    }

    fun buildFinancialContextPrompt(
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord>,
        accounts: List<BankAccount>
    ): String {
        val activeTx = transactions.filter { !it.deleted && !it.archived && !it.hidden }
        val activeDebts = debts.filter { !it.deleted && !it.archived && !it.hidden }
        val activeAcc = accounts.filter { !it.deleted && !it.archived }

        val totalIncome = activeTx.filter { it.kind == "INCOME" }.sumOf { it.amountTry }
        val totalExpense = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.amountTry }
        val totalVat = activeTx.filter { it.kind == "EXPENSE" }.sumOf { it.vatAmount }
        val totalBorrowed = activeDebts.filter { it.direction != "LENT" }.sumOf { it.remainingAmount * it.rateAtBorrowDate }
        val totalLent = activeDebts.filter { it.direction == "LENT" }.sumOf { it.remainingAmount * it.rateAtBorrowDate }
        val totalLiquid = activeAcc.filter { it.accountType != "KREDI_KARTI" }.sumOf { it.balance }
        val totalCardDebt = activeAcc.filter { it.accountType == "KREDI_KARTI" }.sumOf { it.currentDebt } +
            activeAcc.filter { it.accountType == "VADESIZ" }.sumOf { it.flexDebt }

        val recentSummary = activeTx.take(15).joinToString("; ") {
            "${it.kind}:${it.title}(${it.category})=${FinanceFormatters.formatMoney(it.amountTry)} KDV:%${it.vatRate}"
        }

        return """
            Kullanıcı Finans Özeti:
            - Toplam Aktif Gelir: ${FinanceFormatters.formatMoney(totalIncome)}
            - Toplam Aktif Gider: ${FinanceFormatters.formatMoney(totalExpense)} (KDV: ${FinanceFormatters.formatMoney(totalVat)})
            - Toplam Borç/Kredi: ${FinanceFormatters.formatMoney(totalBorrowed)}
            - Toplam Alacak: ${FinanceFormatters.formatMoney(totalLent)}
            - Hesap Bakiyeleri: ${FinanceFormatters.formatMoney(totalLiquid)}
            - Kart ve KMH Güncel Borç: ${FinanceFormatters.formatMoney(totalCardDebt)}
            - Son İşlemler: $recentSummary
        """.trimIndent()
    }

    fun streamFinancialChat(
        history: List<Content>,
        userMessage: String,
        financialContext: String
    ): Flow<String> = flow {
        val historyDigest = history.takeLast(4).joinToString("|") { c ->
            "${c.role}:${c.parts.joinToString("") { p -> p.toString().take(80) }}"
        }
        val cacheKey = cacheKeyOf("chat|$financialContext|$historyDigest|${userMessage.trim().lowercase()}")
        val (hit, cachedReply) = readCache(chatCache, cacheKey)
        if (hit && !cachedReply.isNullOrBlank()) {
            _lastResponseFromCache.value = true
            emit(cachedReply)
            return@flow
        }
        _lastResponseFromCache.value = false
        val enrichedPrompt = "$financialContext\n\nKullanıcı Sorusu: $userMessage"
        val accumulated = StringBuilder()
        runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            accumulated.clear()
            val chat = model.startChat(history = history)
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        val finalReply = accumulated.toString()
        if (finalReply.isBlank()) {
            throw IllegalStateException("Yapay zeka boş yanıt döndürdü.")
        }
        writeCache(chatCache, cacheKey, finalReply, chatCacheTtlMs)
    }

    suspend fun scanReceiptBitmaps(
        bitmaps: List<Bitmap>,
        customCategories: List<String> = emptyList()
    ): Result<ParsedReceiptResult> {
        if (bitmaps.isEmpty()) return Result.failure(IllegalArgumentException("Görüntü çözümlenemedi."))
        return try {
            val safeBitmaps = bitmaps.take(2).map { bmp ->
                val maxSide = maxOf(bmp.width, bmp.height)
                val minSide = minOf(bmp.width, bmp.height).coerceAtLeast(1)
                val isTallReceipt = (maxSide.toFloat() / minSide.toFloat()) >= 1.7f
                val targetMax = if (isTallReceipt) 2048 else 1440
                val scaled = if (maxSide > targetMax) {
                    val ratio = targetMax.toFloat() / maxSide.toFloat()
                    Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * ratio).toInt().coerceAtLeast(1),
                        (bmp.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    bmp
                }
                if (scaled.config != Bitmap.Config.ARGB_8888) {
                    scaled.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    scaled
                }
            }
            val customCatHint = customCategories.filter { it.isNotBlank() }.distinct().take(20)
                .takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { ", $it" }.orEmpty()
            val prompt = content {
                safeBitmaps.forEach { image(it) }
                text(
                    "Bu fiş veya faturayı analiz et. Satıcı/kurum adını, en uygun Türkçe gider kategorisini " +
                        "(Market, Yeme-İçme, Doğalgaz, Elektrik, Su, İnternet, Telefon, Abonelik, Kira, Aidat, Sigorta, Sağlık, Eğitim, Hukuk, Kıyafet, Ulaşım, Ev Tamir, Araç Tamir, Otopark, Nakit Çekim, Harçlık, Aile Gideri, Diğer$customCatHint), " +
                        "düzenli fatura olup olmadığını (isRegular: elektrik/su/doğalgaz/internet/telefon/abonelik/kira/aidat/sigorta için true), " +
                        "fatura firmasını/kurumunu (utilityProvider: Enerjisa, BEDAŞ, AYEDAŞ, CK Boğaziçi, İGDAŞ, Başkentgaz, İSKİ, ASKİ, Turkcell, Vodafone, Türk Telekom, Superonline, TurkNet, Kablonet vb.), " +
                        "tüketim miktarını (consumptionAmount: elektrik için kWh, doğalgaz ve su için m³, internet/telefon için GB; ondalık için nokta kullan), " +
                        "tüketim birimini (consumptionUnit: kWh, m³, GB, dk, Adet), dönem gün sayısını (readingDays: ilk okuma-son okuma arası gün sayısı veya fatura gün sayısı), " +
                        "varsa sözleşme no (contractNo) ve tesisat/abone no (installationNo), " +
                        "toplam tutarı, ödenen TOPLAM KDV tutarını (TOPKDV) ve efektif KDV oranını (%) — ürünlerin KDV oranları farklıysa (ör. gıda %1, poşet %20) tek bir ürün oranını DEĞİL TOPKDV / (TOPLAM - TOPKDV) * 100 formülüyle hesaplanan iki ondalıklı efektif oranı döndür —, para birimini (TRY, USD, EUR, GBP — Türk fiş/faturalarında ₺ sembolünü £/GBP ile karıştırma, açıkça yabancı para birimi yazmıyorsa TRY kullan), varsa fatura numarasını, " +
                        "ödeme yapılan kartın son 4 hanesini, FATURA KESİLME/DÜZENLEME tarihini (son ödeme tarihi DEĞİL, dd.MM.yyyy) ve varsa saati (HH:mm) JSON olarak döndür.\n" +
                        "TÜRK MARKET FİŞİ / E-ARŞİV FATURA OKUMA KURALLARI:\n" +
                        "- ASLA 'İNDİRİM TOPLAMI', '*-130,00' gibi indirim satırlarını veya 'KDV MATRAH' tablosundaki KDV hariç matrahı toplam tutar olarak alma.\n" +
                        "- Öncelik: 'Ödenecek KDV Dahil Tutar' > 'TOPLAM' / 'GENEL TOPLAM' > 'Banka Kredi Kartı' / 'Kredi Kart Ent' ödeme tutarı > 'KDV DAHIL' sütun toplamı.\n" +
                        "- KDV tutarı (vatAmount) için fişin alt kısmındaki bitişik 'TOPKDV', 'TOP KDV', 'TOPLAM KDV' satırındaki tutarı birebir oku; varsa 'KDV TUTAR' tablosundaki satırların toplamıyla doğrula.\n" +
                        "- Hakmar vb. fişlerde 'TOPKDV' bitişik yazılır ve hemen yanında '*<tutar>' bulunur; tek tek satırlardaki %1, %10 veya %20 oranlarını vatRate olarak yazma! Her zaman gerçek TOPKDV ve TOPLAM üzerinden vatRate = round((TOPKDV / (TOPLAM - TOPKDV)) * 100, 2) hesapla.\n" +
                        "- DİKKAT: Aşağıdaki biçim örneklerindeki sayıları ASLA cevabına kopyalama; yalnızca yüklenen görseldeki gerçek rakamları oku.\n" +
                        "  Biçim 1 (Hakmar tarzı): 'TOPKDV *X,XX' ve 'TOPLAM *Y,YY' -> vatAmount=X.XX, totalAmount=Y.YY, vatRate=round(X.XX/(Y.YY-X.XX)*100, 2), currency='TRY'.\n" +
                        "  Biçim 2 (BİM e-Arşiv tarzı): 'TOPLAM KDV *X,XX' ve 'Ödenecek KDV Dahil Tutar *Y,YY' (KDV TUTAR satırları toplamı = X.XX) -> vatAmount=X.XX, totalAmount=Y.YY, vatRate=round(X.XX/(Y.YY-X.XX)*100, 2), currency='TRY'.\n" +
                        "- KART NUMARASI (cardLast4): Hakmar, ŞOK ve BİM fişlerindeki banka POS slip bölümünde 'SATIŞ' başlığının HEMEN ALTINDAKİ satırda veya 'TEK POS' / 'I:... T:...' yanında maskeli kart numarası yer alır (örnek biçim: 'XXXXXXXX****YYYY', 'XXXXXX******YYYY' veya '#XXXXXX******YYYY' -> cardLast4='YYYY'). ASLA ilk 4-6 haneyi veya REF NO / ONAY KODU / İŞYERİ ID / TERMINAL ID / BATCH NO / MERSİS NO rakamlarını alma; yalnızca yıldızlı/maskeli kart numarasının EN SON 4 hanesini döndür.\n" +
                        "- ÜRÜN SATIRLARI (lineItems): Fişteki tüm ürün/hizmet satırlarını sırayla döndür (name, quantity, unit, unitPrice, totalPrice, vatRate). Miktar/ağırlık satırı ('0.690 KG x 39,95' veya '2 ad X 1.00') çoğu Türk fişinde hemen ALTINDAKİ ürüne aittir. Her ürünün kendi KDV oranını (%1, %10, %20) birebir yaz. İndirim satırlarını negatif totalPrice ile (unit='İndirim') ekle."
                )
            }
            executeReceiptPrompt(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt scan failed", e)
            Result.failure(IllegalStateException(extractReadableError(e), e))
        }
    }

    suspend fun scanReceiptHtmlText(
        htmlText: String,
        customCategories: List<String> = emptyList()
    ): Result<ParsedReceiptResult> {
        val trimmed = htmlText.trim()
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("HTML fatura içeriği boş."))
        return try {
            val customCatHint = customCategories.filter { it.isNotBlank() }.distinct().take(20)
                .takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { ", $it" }.orEmpty()
            val prompt = content {
                text(
                    "Aşağıdaki HTML e-Arşiv / e-Fatura veya fiş metnini analiz et. Satıcı/üretici ünvanını, en uygun Türkçe gider kategorisini " +
                        "(Market, Yeme-İçme, Doğalgaz, Elektrik, Su, İnternet, Telefon, Abonelik, Kira, Aidat, Sigorta, Sağlık, Eğitim, Hukuk, Kıyafet, Ulaşım, Ev Tamir, Araç Tamir, Otopark, Nakit Çekim, Harçlık, Aile Gideri, Diğer$customCatHint), " +
                        "düzenli fatura olup olmadığını (isRegular: elektrik/su/doğalgaz/internet/telefon/abonelik/kira/aidat/sigorta için true), " +
                        "fatura firmasını/kurumunu (utilityProvider: Enerjisa, BEDAŞ, AYEDAŞ, CK Boğaziçi, İGDAŞ, Başkentgaz, İSKİ, ASKİ, Turkcell, Vodafone, Türk Telekom, Superonline, TurkNet, Kablonet vb.), " +
                        "tüketim miktarını (consumptionAmount: elektrikte toplam kWh, doğalgaz/suda m³ veya Sm³, internet/telefonda GB; ondalık için nokta kullan, yoksa 0), " +
                        "tüketim birimini (consumptionUnit: kWh, m³, GB, dk, Adet), dönem/okuma gün sayısını (readingDays: yoksa 0), " +
                        "varsa sözleşme/hesap no (contractNo) ve tesisat/abone/sayaç no (installationNo), " +
                        "ödenecek genel toplam tutarı, hesaplanan TOPLAM KDV tutarını (TOPKDV) ve efektif KDV oranını (%) — kalemlerin KDV oranları farklıysa TOPKDV / (TOPLAM - TOPKDV) * 100 ile hesaplanan efektif oranı döndür; 'İNDİRİM TOPLAMI' veya 'KDV MATRAH' değerini ASLA toplam tutar olarak alma, 'Ödenecek KDV Dahil Tutar' veya 'KDV DAHIL' toplamını al —, para birimini (TRY, USD, EUR, GBP — Türk e-Faturalarında açıkça yabancı para birimi yazmıyorsa TRY kullan), " +
                        "varsa fatura numarasını (Fatura No / ETTN), varsa ödeme yapılan kartın son 4 hanesini ('SATIŞ' satırının hemen altındaki veya 'TEK POS' yanındaki maskeli kart numarasının en son 4 hanesi; REF NO/ONAY KODU/TERMINAL ID alma), " +
                        "FATURA KESİLME / DÜZENLEME tarihini (son ödeme tarihi DEĞİL, dd.MM.yyyy) ve varsa düzenleme saatini (HH:mm), ayrıca tüm ürün/hizmet satırlarını (lineItems: name, quantity, unit, unitPrice, totalPrice, vatRate — her satırın kendi KDV oranıyla) JSON olarak döndür.\n\n" +
                        "Fatura metni:\n$trimmed"
                )
            }
            executeReceiptPrompt(prompt, rawHint = trimmed.take(2000))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "HTML invoice scan failed", e)
            Result.failure(IllegalStateException(extractReadableError(e), e))
        }
    }

    private suspend fun executeReceiptPrompt(
        prompt: com.google.firebase.ai.type.Content,
        rawHint: String = ""
    ): Result<ParsedReceiptResult> {
        var rawJson = ""
        try {
            rawJson = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
                collectModelText(model, prompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Structured receipt scan failed, trying plain JSON model: ${e.message}", e)
            if (!isTransientAiFailure(e)) throw e
            rawJson = runCatching {
                withTimeout(FALLBACK_TIMEOUT_MS) { collectModelText(plainJsonReceiptModel, prompt) }
            }.getOrElse { plainErr ->
                if (plainErr is CancellationException) throw plainErr
                withTimeout(FALLBACK_TIMEOUT_MS) { collectModelText(plainTextReceiptModel, prompt) }
            }
        }

        if (rawJson.isBlank()) {
            return Result.failure(IllegalStateException("Fiş/fatura tarama sonucu boş döndü."))
        }
        val obj = extractJsonObject(rawJson)
        val rawMerchant = obj.optString("merchant", "Fiş / Fatura").ifBlank { "Fiş / Fatura" }
        val rawCategory = obj.optString("category", "Market").ifBlank { "Market" }
        val rawProvider = obj.optString("utilityProvider", "").trim()
        val totalAmt = obj.safeDouble("totalAmount", 0.0).coerceAtLeast(0.0)
        val rawVatRate = if (obj.has("vatRate") && !obj.isNull("vatRate")) obj.safeDouble("vatRate", -1.0) else -1.0
        val rawVatAmt = obj.safeDouble("vatAmount", 0.0).coerceAtLeast(0.0)
        val (vatRt, computedVat) = reconcileReceiptVat(totalAmt, rawVatRate, rawVatAmt)

        val detected = com.example.ui.components.UtilityBrandCatalog.detectUtility(
            merchantOrTitle = rawMerchant,
            categoryHint = rawCategory,
            explicitProvider = rawProvider.takeIf { it.isNotBlank() },
            extraHint = rawHint
        )
        val normalizedCat = detected?.category
            ?: com.example.ui.components.UtilityBrandCatalog.normalizeUtilityCategory(rawCategory).ifBlank { rawCategory }
        val isRegular = detected?.isRegular
            ?: (obj.optBoolean("isRegular", false)
                || (normalizedCat in com.example.model.FinanceCategories.regularExpenses && normalizedCat != "Aile Gideri"))
        val resolvedProvider = detected?.provider ?: rawProvider

        val rawCons = obj.safeDouble("consumptionAmount", 0.0).coerceAtLeast(0.0)
        val parsedCons = rawCons.takeIf { it > 0.0 }
        val rawUnit = obj.optString("consumptionUnit", "").trim()
        val resolvedUnit = if (detected != null || parsedCons != null || com.example.ui.components.UtilityBrandCatalog.isUtilityCategory(normalizedCat)) {
            com.example.ui.components.UtilityBrandCatalog.normalizeUnit(rawUnit.ifBlank { detected?.defaultUnit }, normalizedCat)
        } else {
            ""
        }
        val rawDays = obj.optInt("readingDays", 0).takeIf { it in 1..366 }

        val cleanMerchant = if (detected != null && !resolvedProvider.isNullOrBlank()) {
            // Keep recognizable short merchant/title while preserving brand match
            val normM = rawMerchant.lowercase()
            val normP = resolvedProvider.lowercase()
            if (normM.length > 42 || normM.contains("perakende") || normM.contains("a.ş")) {
                "$resolvedProvider $normalizedCat"
            } else {
                rawMerchant
            }
        } else {
            rawMerchant
        }

        val parsedLineItems = buildList {
            val itemsArr = obj.optJSONArray("lineItems")
            if (itemsArr != null) {
                for (i in 0 until minOf(itemsArr.length(), 80)) {
                    val itemObj = itemsArr.optJSONObject(i) ?: continue
                    val itemName = itemObj.optString("name", "").trim().take(100)
                    if (itemName.length < 2) continue
                    val totalPrice = itemObj.safeDouble("totalPrice", 0.0)
                    if (totalPrice == 0.0 || !totalPrice.isFinite()) continue
                    val qtyRaw = itemObj.safeDouble("quantity", 1.0)
                    val qty = if (qtyRaw > 0.0 && qtyRaw.isFinite()) qtyRaw else 1.0
                    val unitRaw = itemObj.optString("unit", "").trim().ifBlank { if (totalPrice < 0.0) "İndirim" else "Adet" }
                    val upRaw = itemObj.safeDouble("unitPrice", 0.0)
                    val unitPrice = if (upRaw != 0.0 && upRaw.isFinite()) upRaw else (Math.round((totalPrice / qty) * 100.0) / 100.0)
                    val vr = itemObj.safeDouble("vatRate", 0.0).coerceIn(0.0, 100.0)
                    val va = if (vr > 0.0) Math.round((totalPrice * vr / (100.0 + vr)) * 100.0) / 100.0 else 0.0
                    add(
                        com.example.model.ReceiptLineItem(
                            id = "ai_${i + 1}_${itemName.hashCode().toUInt()}",
                            name = itemName,
                            quantity = Math.round(qty * 1000.0) / 1000.0,
                            unit = unitRaw.take(16),
                            unitPrice = Math.round(unitPrice * 100.0) / 100.0,
                            totalPrice = Math.round(totalPrice * 100.0) / 100.0,
                            vatRate = Math.round(vr * 100.0) / 100.0,
                            vatAmount = va
                        )
                    )
                }
            }
        }

        return Result.success(
            ParsedReceiptResult(
                merchant = cleanMerchant,
                category = normalizedCat,
                totalAmount = totalAmt,
                vatRate = vatRt,
                vatAmount = computedVat,
                currency = normalizeReceiptCurrency(
                    rawCurrency = obj.optString("currency", "TRY"),
                    merchant = cleanMerchant,
                    rawHint = rawHint
                ),
                invoiceNo = obj.optString("invoiceNo", ""),
                cardLast4 = obj.optString("cardLast4", "").filter { it.isDigit() }.takeLast(4),
                dateText = obj.optString("dateText", ""),
                timeText = obj.optString("timeText", ""),
                isRegular = isRegular,
                utilityProvider = resolvedProvider,
                consumptionAmount = parsedCons,
                consumptionUnit = resolvedUnit,
                readingDays = rawDays,
                contractNo = obj.optString("contractNo", "").trim(),
                installationNo = obj.optString("installationNo", "").trim(),
                lineItems = parsedLineItems
            )
        )
    }

    private fun normalizeReceiptCurrency(rawCurrency: String, merchant: String, rawHint: String): String {
        val upper = rawCurrency.trim().uppercase().let { if (it == "TL" || it == "₺") "TRY" else it }
        if (upper !in setOf("TRY", "USD", "EUR", "GBP")) return "TRY"
        if (upper == "GBP") {
            val combined = "$merchant $rawHint".lowercase()
            val explicitGbp = Regex("""\b(gbp|pound|sterlin|sterling)\b""").containsMatchIn(combined)
            val looksTurkish = listOf("a.ş", "a.s.", "ltd", "kdv", "topkdv", "fatura", "fiş", "bim", "hakmar", "migros", "a101", "şok", "mağaza", "magaza", "türk", "turk")
                .any { it in combined }
            if (looksTurkish && !explicitGbp) return "TRY"
        }
        return upper
    }

    private fun reconcileReceiptVat(totalAmount: Double, rawVatRate: Double, rawVatAmount: Double): Pair<Double, Double> {
        val standardRates = listOf(0.0, 1.0, 8.0, 10.0, 18.0, 20.0)
        val boundedRate = if (rawVatRate >= 0.0) rawVatRate.coerceIn(0.0, 100.0) else -1.0
        if (rawVatAmount > 0.0 && totalAmount > rawVatAmount) {
            val net = totalAmount - rawVatAmount
            val implied = (rawVatAmount / net) * 100.0
            if (implied in 0.05..28.0) {
                val exactSnap = standardRates.firstOrNull { it > 0.0 && kotlin.math.abs(implied - it) <= 0.005 }
                val effective = exactSnap ?: (Math.round(implied * 100.0) / 100.0)
                return effective to rawVatAmount
            }
            return (if (boundedRate >= 0.0) boundedRate else 0.0) to rawVatAmount
        }
        val finalRate = if (boundedRate >= 0.0) boundedRate else 20.0
        val finalAmt = if (rawVatAmount > 0.0) rawVatAmount else if (totalAmount > 0.0 && finalRate > 0.0) totalAmount * finalRate / (100.0 + finalRate) else 0.0
        return finalRate to finalAmt
    }

    suspend fun detectWrongEntry(
        transactions: List<FinanceTransaction>,
        debts: List<DebtRecord> = emptyList(),
        accounts: List<BankAccount> = emptyList(),
        maxChunks: Int = Int.MAX_VALUE
    ): Result<AiAnomalyFinding?> {
        val activeTxs = transactions.filter { !it.deleted && !it.archived && !it.aiFlagged }
        val activeDebts = debts.filter { !it.deleted && !it.archived }
        val activeAccs = accounts.filter { !it.deleted && !it.archived }
        if (activeTxs.isEmpty() && activeDebts.isEmpty() && activeAccs.isEmpty()) {
            return Result.success(null)
        }
        return try {
            val allLines = mutableListOf<String>()
            val validTargetIds = mutableMapOf<String, String>() // id -> type

            val activeAccountIds = activeAccs.map { it.id }.filter { it.isNotBlank() }.toSet()
            activeTxs.forEach { tx ->
                validTargetIds[tx.id] = "TX"
                val isUnassigned = (tx.kind == "INCOME" || tx.kind == "EXPENSE") &&
                    (tx.accountId.isNullOrBlank() || tx.accountId !in activeAccountIds) &&
                    tx.cardLast4.isNullOrBlank()
                val assignFlag = if (isUnassigned) "ATANMAMIŞ" else "ATANMIŞ"
                val invDateStr = FinanceFormatters.formatDate(tx.effectiveBillingDateEpoch())
                val payDateStr = FinanceFormatters.formatDate(tx.paymentDateEpoch)
                val invNoStr = tx.invoiceNo?.takeIf { it.isNotBlank() } ?: "-"
                val contractStr = tx.contractNo?.takeIf { it.isNotBlank() } ?: "-"
                val regFlag = if (tx.regular || tx.autoPay) "EVET" else "HAYIR"
                allLines += "TYPE=TX | ID=${tx.id} | Tür=${tx.kind} | Başlık=${tx.title} | Kategori=${tx.category} | Tutar=${tx.amountTry} TRY | KDV=${tx.vatRate}% | Hesap=$assignFlag | Düzenli=$regFlag | FaturaNo=$invNoStr | SözleşmeNo=$contractStr | FaturaTarihi=$invDateStr | ÖdemeTarihi=$payDateStr"
            }
            activeDebts.forEach { d ->
                validTargetIds[d.id] = "DEBT"
                allLines += "TYPE=DEBT | ID=${d.id} | Yön=${d.direction} | Başlık=${d.title} | Kişi/Kurum=${d.personOrBank} | Kalan=${d.remainingAmount} ${d.currency} | İlk=${d.originalAmount}"
            }
            activeAccs.forEach { a ->
                validTargetIds[a.id] = "ACCOUNT"
                allLines += "TYPE=ACCOUNT | ID=${a.id} | Banka=${a.bankName} | Ad=${a.accountName} | Tip=${a.accountType} | Bakiye=${a.balance} | KartBorç=${a.currentDebt} | KMH=${a.flexDebt}"
            }

            // Scan across records in chunks of 60 (unlimited for manual scans; capped only for silent background scans)
            val chunks = allLines.chunked(60).take(maxChunks)
            val cacheKey = cacheKeyOf("anomaly|$maxChunks|${chunks.joinToString("\n")}")
            val (hit, cachedFinding) = readCache(anomalyCache, cacheKey)
            if (hit) {
                _lastResponseFromCache.value = true
                return Result.success(cachedFinding)
            }
            _lastResponseFromCache.value = false
            for (chunk in chunks) {
                val prompt = content {
                    text(
                        """
                        Aşağıdaki tüm finansal kayıtları incele (İşlemler, Borç/Krediler ve Banka Hesapları).
                        Kategori ile tutar/başlık uyumsuzluğu, gelir-gider tersliği, aşırı yüksek/sıfır hatalı tutar,
                        herhangi bir karta veya hesaba atanmamış gelir/gider (Hesap=ATANMAMIŞ),
                        kalan borcun ilk tutardan büyük olması veya bariz yanlış işleme varsa bildir.
                        ÖNEMLİ MÜKERRER/ÇİFT KAYIT KURALI: FaturaNo veya SözleşmeNo eksikse, yalnızca hem toplam tutar hem de FaturaTarihi aynıysa çift kayıt şüphesi bildir. Sabit tutarlı düzenli faturalarda (ör. İnternet, Telefon, TV, Abonelik, Kira) SözleşmeNo ve tutar aynı olsa bile FaturaTarihi farklıysa (ör. farklı aylar/dönemler) bunları KESİNLİKLE çift kayıt/hata olarak bildirme.
                        Her şey normal görünüyorsa hasAnomaly=false döndür.
                        Kayıtlar:
                        ${chunk.joinToString("\n")}
                        """.trimIndent()
                    )
                }

                val jsonStr = runWithFallback(primaryAnomalyModel, fallbackAnomalyModel) { model ->
                    collectModelText(model, prompt)
                }
                if (jsonStr.isBlank()) continue
                val obj = extractJsonObject(jsonStr)
                if (!obj.optBoolean("hasAnomaly", false)) continue
                val targetId = obj.optString("targetId", "")
                val resolvedType = validTargetIds[targetId] ?: continue
                val title = obj.optString("title", "Kayıt Kontrolü").ifBlank { "Kayıt Kontrolü" }
                val summaryLine = obj.optString("summaryLine", "").ifBlank {
                    when (resolvedType) {
                        "TX" -> activeTxs.firstOrNull { it.id == targetId }?.let {
                            "${it.title} • ${it.category} • ${FinanceFormatters.formatMoney(it.amountTry)}"
                        } ?: title
                        "DEBT" -> activeDebts.firstOrNull { it.id == targetId }?.let {
                            "${it.title} • ${FinanceFormatters.formatMoney(it.remainingAmount, it.currency)}"
                        } ?: title
                        else -> activeAccs.firstOrNull { it.id == targetId }?.let {
                            "${it.bankName} • ${it.accountName}"
                        } ?: title
                    }
                }
                val finding = AiAnomalyFinding(
                    transactionId = targetId,
                    targetType = resolvedType,
                    title = title,
                    summaryLine = summaryLine,
                    reason = obj.optString("reason", "Bu kayıtta olağandışı bir değer tespit edildi.")
                )
                writeCache(anomalyCache, cacheKey, finding, anomalyCacheTtlMs)
                return Result.success(finding)
            }
            writeCache(anomalyCache, cacheKey, null, anomalyCacheTtlMs)
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Anomaly detection failed", e)
            Result.failure(IllegalStateException(extractReadableError(e, "Veri taraması başarısız"), e))
        }
    }

    suspend fun auditAppDesignAndFeatures(
        runtimeSnapshot: String
    ): Result<List<AiAppAuditItem>> {
        if (runtimeSnapshot.isBlank()) {
            return Result.success(emptyList())
        }
        val cacheKey = cacheKeyOf("audit|${runtimeSnapshot.trim()}")
        val (hit, cachedItems) = readCache(appAuditCache, cacheKey)
        if (hit && cachedItems != null) {
            _lastResponseFromCache.value = true
            return Result.success(cachedItems)
        }
        _lastResponseFromCache.value = false
        return try {
            val prompt = content {
                text(
                    """
                    Sen Cebimde Hesap adlı Android kişisel finans uygulamasının ürün tasarımcısı, UX uzmanı ve kalite denetçisisin.
                    Aşağıda uygulamanın GERÇEK çalışma zamanı özeti (ekranlar, aktif özellikler, kullanıcı ayarları, veri yoğunluğu, yakalanan son hata mesajı ve açık Hata/Öneri kayıtları) verilmiştir.

                    Görevin:
                    1. Kullanıcının deneyimini somut biçimde iyileştirecek tasarım, erişilebilirlik, görsel hiyerarşi veya yeni özellik ihtiyaçlarını belirleyip category='ONERI' olarak raporla.
                    2. Eğer özette yakalanmış gerçek bir çalışma zamanı hatası, eksik/riskli ayar yapılandırması, aşırı dengesiz veri/hatırlatma durumu veya belirgin bir UX/kod riski göstergesi varsa category='HATA' olarak raporla.
                    3. Kaynak kodu dosyalarını doğrudan okuyormuş gibi ASLA uydurma satır numarası, sınıf adı veya sahte hata mesajı üretme. 'errorMessage' alanını sadece özette gerçekten var olan bir hata metni varsa doldur; yoksa boş bırak.
                    4. 'Mevcut Açık Hata ve Öneriler' bölümünde zaten yer alan konuları TEKRARLAMA.
                    5. Toplamda 1 ila 5 adet en yüksek değerli, tekrar etmeyen, kısa ve net Türkçe bulgu döndür.
                    6. 'screenName' değerini şu listeden seç: Özet, Gider / Borç, Gelir / Bütçe, Banka & Kart, Aile, Rapor / YZ, Hesap & Ayarlar, Bildirimler, Döviz & Emtia, Hızlı Ekle, Fiş Tarama, Yüzen Buton, Diğer.

                    Uygulama Çalışma Zamanı Özeti:
                    $runtimeSnapshot
                    """.trimIndent()
                )
            }
            val jsonStr = runWithFallback(primaryAppAuditModel, fallbackAppAuditModel) { model ->
                collectModelText(model, prompt)
            }
            if (jsonStr.isBlank()) {
                return Result.success(emptyList())
            }
            val obj = extractJsonObject(jsonStr)
            val arr = obj.optJSONArray("items") ?: return Result.success(emptyList())
            val allowedScreens = setOf(
                "Özet", "Gider / Borç", "Gelir / Bütçe", "Banka & Kart", "Aile",
                "Rapor / YZ", "Hesap & Ayarlar", "Bildirimler", "Döviz & Emtia",
                "Hızlı Ekle", "Fiş Tarama", "Yüzen Buton", "Diğer"
            )
            val out = mutableListOf<AiAppAuditItem>()
            for (i in 0 until arr.length()) {
                val itemObj = arr.optJSONObject(i) ?: continue
                val rawCat = itemObj.optString("category", "ONERI").trim().uppercase()
                val category = when {
                    rawCat.contains("HATA") || rawCat.contains("BUG") || rawCat.contains("ERROR") -> "HATA"
                    else -> "ONERI"
                }
                val rawScreen = itemObj.optString("screenName", "Diğer").trim()
                val screenName = allowedScreens.firstOrNull { it.equals(rawScreen, ignoreCase = true) } ?: "Diğer"
                val title = itemObj.optString("title", "").trim().take(80)
                val detail = itemObj.optString("detail", "").trim().take(600)
                val errorMessage = itemObj.optString("errorMessage", "").trim().take(400)
                if (title.isBlank() && detail.isBlank()) continue
                out += AiAppAuditItem(
                    category = category,
                    screenName = screenName,
                    title = title.ifBlank { if (category == "HATA") "YZ Hata Tespiti" else "YZ İyileştirme Önerisi" },
                    detail = detail.ifBlank { title },
                    errorMessage = if (category == "HATA") errorMessage else ""
                )
                if (out.size >= 5) break
            }
            writeCache(appAuditCache, cacheKey, out, appAuditCacheTtlMs)
            Result.success(out)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "App design & feature audit failed", e)
            Result.failure(IllegalStateException(extractReadableError(e, "YZ uygulama incelemesi başarısız"), e))
        }
    }

    suspend fun parseBankStatement(
        rawText: String,
        bitmaps: List<Bitmap>,
        existingAccounts: List<BankAccount>,
        customCategories: List<String> = emptyList()
    ): Result<com.example.model.ParsedStatementResult> {
        if (rawText.isBlank() && bitmaps.isEmpty()) {
            return Result.failure(IllegalArgumentException("Ekstre içeriği boş."))
        }
        return try {
            val safeBitmaps = bitmaps.take(4).map { bmp ->
                if (bmp.config != Bitmap.Config.ARGB_8888) bmp.copy(Bitmap.Config.ARGB_8888, false) else bmp
            }
            val knownAccountsSummary = existingAccounts.filter { !it.deleted }.joinToString("; ") {
                "${it.bankName} - ${it.accountName} (${it.accountType}, Son4:${it.last4Digits ?: "yok"})"
            }
            val customCatHint = customCategories.filter { it.isNotBlank() }.distinct().take(20)
                .takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { ", $it" }.orEmpty()
            val prompt = content {
                safeBitmaps.forEach { image(it) }
                text(
                    """
                    Bu banka / kredi kartı ekstresini (PDF veya Excel satırlarını) analiz et.
                    1) Hangi bankaya ve hangi karta/hesaba ait olduğunu çıkar (bankName, accountName, accountType: KREDI_KARTI veya VADESIZ, varsa son 4 hane cardLast4).
                    2) Mevcut tanımlı kartlar: [$knownAccountsSummary]. Ekstre bunlardan birine aitse banka/kart adını ve son 4 hanesini eşleştir.
                    3) Ekstrenin ait olduğu ay (statementMonth 1-12) ve yılı (statementYear) bul.
                    4) Tüm ekstre kalemlerini transactions dizisine çıkar (title, category, pozitif amount, currency, kind=EXPENSE veya INCOME, dayOfMonth 1-31, isInstallment).
                    5) category alanı için en uygun bütçe kategorisini seç: [Market, Yeme-İçme, Doğalgaz, Elektrik, Su, İnternet, Telefon, Abonelik, Kira, Aidat, Sigorta, Sağlık, Eğitim, Hukuk, Kıyafet, Ulaşım, Ev Tamir, Araç Tamir, Otopark, Nakit Çekim, Harçlık, Aile Gideri, Diğer$customCatHint].
                    Ham içerik:
                    $rawText
                    """.trimIndent()
                )
            }
            val jsonStr = runWithFallback(primaryStatementModel, fallbackStatementModel) { model ->
                collectModelText(model, prompt)
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Ekstre analizi boş sonuç döndürdü."))
            }
            val obj = extractJsonObject(jsonStr)
            val cal = java.util.Calendar.getInstance()
            val txArr = obj.optJSONArray("transactions") ?: org.json.JSONArray()
            val parsedTxs = mutableListOf<com.example.model.ParsedStatementTx>()
            for (i in 0 until txArr.length()) {
                val item = txArr.optJSONObject(i) ?: continue
                val amt = item.safeDouble("amount", 0.0).coerceAtLeast(0.0)
                if (amt <= 0.0) continue
                parsedTxs += com.example.model.ParsedStatementTx(
                    title = item.optString("title", "Ekstre Harcaması").ifBlank { "Ekstre Harcaması" },
                    category = item.optString("category", "Diğer").ifBlank { "Diğer" },
                    amount = amt,
                    currency = item.optString("currency", "TRY").ifBlank { "TRY" },
                    kind = if (item.optString("kind", "EXPENSE") == "INCOME") "INCOME" else "EXPENSE",
                    dayOfMonth = item.optInt("dayOfMonth", 1).coerceIn(1, 28),
                    isInstallment = item.optBoolean("isInstallment", false)
                )
            }
            val totalAmt = obj.safeDouble("totalAmount", parsedTxs.filter { it.kind == "EXPENSE" }.sumOf { it.amount })
            Result.success(
                com.example.model.ParsedStatementResult(
                    bankName = obj.optString("bankName", "Banka").ifBlank { "Banka" },
                    accountName = obj.optString("accountName", "Ekstre Hesabı").ifBlank { "Ekstre Hesabı" },
                    accountType = if (obj.optString("accountType") == "VADESIZ") "VADESIZ" else "KREDI_KARTI",
                    cardLast4 = obj.optString("cardLast4", "").filter { it.isDigit() }.takeLast(4).takeIf { it.length == 4 },
                    statementMonth = obj.optInt("statementMonth", cal.get(java.util.Calendar.MONTH) + 1).coerceIn(1, 12),
                    statementYear = obj.optInt("statementYear", cal.get(java.util.Calendar.YEAR)).coerceIn(2000, 2100),
                    totalAmount = totalAmt,
                    transactions = parsedTxs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Statement scan failed", e)
            Result.failure(IllegalStateException(extractReadableError(e), e))
        }
    }

    private fun parseTurkishLoanNumber(raw: String?): Double {
        val cleaned = raw?.trim().orEmpty()
            .replace("TL", "", ignoreCase = true)
            .replace("TRY", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace("EUR", "", ignoreCase = true)
            .replace("GBP", "", ignoreCase = true)
            .replace("₺", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace("%", "")
            .replace(":", "")
            .replace(" ", "")
            .replace("\u00A0", "")
            .trim()
        if (cleaned.isBlank() || cleaned == "-" || cleaned.equals("yok", ignoreCase = true)) return 0.0
        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')
        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastComma > lastDot) {
                    // Turkish format: 100.000,00 -> 100000.00
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    // US format: 100,000.00 -> 100000.00
                    cleaned.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                // Only comma: 12436,52 or 5,09 or 100,000
                val afterComma = cleaned.length - lastComma - 1
                if (afterComma == 3 && cleaned.count { it == ',' } >= 1) {
                    // Could be thousands separator like 100,000
                    val parts = cleaned.split(',')
                    if (parts.all { it.all(Char::isDigit) } && parts.first().length in 1..3 && parts.drop(1).all { it.length == 3 }) {
                        cleaned.replace(",", "")
                    } else {
                        cleaned.replace(",", ".")
                    }
                } else {
                    cleaned.replace(",", ".")
                }
            }
            lastDot >= 0 -> {
                val dotCount = cleaned.count { it == '.' }
                if (dotCount > 1) {
                    // 1.250.000 -> 1250000
                    cleaned.replace(".", "")
                } else {
                    val afterDot = cleaned.length - lastDot - 1
                    val beforeDot = cleaned.substring(0, lastDot)
                    // 100.000 -> likely thousands separator if 3 digits after dot and 1..3 before dot
                    if (afterDot == 3 && beforeDot.length in 1..3 && beforeDot.all(Char::isDigit) && cleaned.substring(lastDot + 1).all(Char::isDigit) && beforeDot != "0") {
                        cleaned.replace(".", "")
                    } else {
                        cleaned
                    }
                }
            }
            else -> cleaned
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }

    suspend fun parseLoanPaymentPlan(
        rawText: String,
        bitmaps: List<Bitmap>,
        pdfBytes: ByteArray? = null
    ): Result<ParsedLoanPlanResult> {
        val hasPdf = pdfBytes != null && pdfBytes.isNotEmpty()
        if (rawText.isBlank() && bitmaps.isEmpty() && !hasPdf) {
            return Result.failure(IllegalArgumentException("Ödeme planı içeriği boş."))
        }
        return try {
            val safeBitmaps = if (hasPdf) {
                emptyList()
            } else {
                bitmaps.take(6).map { bmp ->
                    val scaled = if (bmp.width > 1800 || bmp.height > 1800) {
                        val ratio = 1800f / maxOf(bmp.width, bmp.height).toFloat()
                        Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * ratio).toInt().coerceAtLeast(1),
                            (bmp.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        bmp
                    }
                    if (scaled.config != Bitmap.Config.ARGB_8888) {
                        scaled.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        scaled
                    }
                }
            }

            val instructionText = """
                Bu banka kredi ödeme planını (Türk bankası PDF, görsel, HTML veya Excel/CSV tablosu) çok dikkatli analiz et.

                KRİTİK KURALLAR:
                1) TÜM TUTAR VE ORANLARI belgede yazıldığı gibi AYNEN STRING olarak kopyala! Nokta/virgül dönüşümü YAPMA. Örnek: "100.000,00 TL" -> "100.000,00", "12.436,52 TL" -> "12.436,52", "149.238,19 TL" -> "149.238,19", "%5,09" -> "%5,09", ":-" veya "-" ise "".
                2) TÜM TARİHLER TÜRKİYE FORMATINDADIR (GÜN/AY/YIL). Örneğin "08/01/2027" = 8 Ocak 2027, "08/05/2027" = 8 Mayıs 2027, "05/05/2026" = 5 Mayıs 2026. ASLA ay/gün/yıl olarak değiştirme! Belgede yazıldığı gibi kopyala.
                3) "bankName": Logodan, üst başlıktan veya alt bilgiden (ör. "Enpara.com" / "Enpara Bank A.Ş.") banka adını çıkar.
                4) "title": Kredi türünü çıkar (ör. "İhtiyaç Kredisi", "Konut Kredisi", "Taşıt Kredisi"). "Ödeme Planı" kelimesini ekleme.
                5) "referenceNo": Varsa "Kredi referans numarası" / sözleşme numarasını aynen yaz.
                6) FAİZ ORANLARINI KARIŞTIRMA:
                   - "monthlyInterestRateText": Sadece "Aylık faiz oranı" (ör. "%5,09"). ASLA "Aylık gecikme faiz oranı" veya yıllık oranı buraya yazma!
                   - "annualInterestRateText": "Yıllık faiz oranı" (ör. "%61,08").
                   - "effectiveAnnualRateText": "Efektif yıllık faiz oranı" / "Yıllık maliyet oranı" (ör. "%115,6008").
                7) "deductionFeeText": Sigorta prim tutarı veya tahsis/dosya masrafı varsa yaz; "-" veya "0,00" ise "".
                8) TABLO SATIRLARI (installments):
                   - Taksit sırası 0 olan (kredi kullanım / hesaba yatış / taksit tutarı 0,00 TL) satırı ASLA ekleme!
                   - En alttaki "Toplam" / "Genel Toplam" özet satırını ASLA ekleme!
                   - 1'den N'e kadar olan HER BİR taksit satırını sırasıyla eksiksiz ekle.
                   - "Kalan anapara" sütununu "principalPartText" ile karıştırma! "principalPartText" = Taksit detayı altındaki "Anapara" payıdır.
                   - "Faiz", "KKDF" ve "BSMV" ayrı sütunlarsa her birini kendi alanına (interestPartText, kkdfPartText, bsmvPartText) ayrı ayrı yaz.
                   - "isPaid": Belgede açıkça "Ödendi", "Tahsil Edildi", "Kapandı" yazmıyorsa false döndür.
                ${if (rawText.isNotBlank()) "\nEk dosya bilgisi:\n$rawText" else ""}
            """.trimIndent()

            fun buildPrompt(usePdfBytes: Boolean): Content = content {
                val bytes = pdfBytes
                if (usePdfBytes && hasPdf && bytes != null) {
                    inlineData(bytes, "application/pdf")
                } else {
                    safeBitmaps.forEach { image(it) }
                }
                text(instructionText)
            }

            val jsonStr = try {
                runWithFallback(primaryLoanPlanModel, fallbackLoanPlanModel) { model ->
                    collectModelText(model, buildPrompt(usePdfBytes = hasPdf))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (pdfErr: Exception) {
                if (hasPdf && bitmaps.isNotEmpty()) {
                    Log.w(TAG, "Native PDF inlineData failed, retrying with rendered page bitmaps: ${pdfErr.message}")
                    val fallbackBmps = bitmaps.take(6).map { bmp ->
                        val scaled = if (bmp.width > 1800 || bmp.height > 1800) {
                            val ratio = 1800f / maxOf(bmp.width, bmp.height).toFloat()
                            Bitmap.createScaledBitmap(
                                bmp,
                                (bmp.width * ratio).toInt().coerceAtLeast(1),
                                (bmp.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                        } else bmp
                        if (scaled.config != Bitmap.Config.ARGB_8888) scaled.copy(Bitmap.Config.ARGB_8888, false) else scaled
                    }
                    val imgPrompt = content {
                        fallbackBmps.forEach { image(it) }
                        text(instructionText)
                    }
                    runWithFallback(primaryLoanPlanModel, fallbackLoanPlanModel) { model ->
                        collectModelText(model, imgPrompt)
                    }
                } else {
                    throw pdfErr
                }
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Ödeme planı analizi boş sonuç döndürdü."))
            }
            val obj = extractJsonObject(jsonStr)
            val now = System.currentTimeMillis()
            val arr = obj.optJSONArray("installments") ?: org.json.JSONArray()
            val seenNumbers = mutableSetOf<Int>()
            val parsedInstallments = mutableListOf<ParsedLoanInstallment>()
            for (i in 0 until arr.length()) {
                val row = arr.optJSONObject(i) ?: continue
                val num = row.optInt("number", -1)
                // Strictly ignore disbursement row (0) and any invalid row
                if (num <= 0) continue
                if (!seenNumbers.add(num)) continue
                val amt = parseTurkishLoanNumber(row.optString("amountText", ""))
                    .takeIf { it > 0.0 }
                    ?: row.safeDouble("amount", 0.0).coerceAtLeast(0.0)
                if (amt <= 0.0) continue

                val dateTextRaw = row.optString("dueDateText", "").trim()
                val fallbackDate = java.util.Calendar.getInstance().apply {
                    timeInMillis = now
                    add(java.util.Calendar.MONTH, num)
                }.timeInMillis
                val dueEpoch = FinanceFormatters.parseInvoiceDateTimeEpoch(
                    dateText = dateTextRaw,
                    timeText = "10:00",
                    fallbackEpoch = fallbackDate
                )
                val formattedDate = FinanceFormatters.formatDate(dueEpoch)
                val princPart = parseTurkishLoanNumber(row.optString("principalPartText", ""))
                val intPart = parseTurkishLoanNumber(row.optString("interestPartText", ""))
                val kkdfPart = parseTurkishLoanNumber(row.optString("kkdfPartText", ""))
                val bsmvPart = parseTurkishLoanNumber(row.optString("bsmvPartText", ""))

                parsedInstallments += ParsedLoanInstallment(
                    number = num,
                    dueDateText = formattedDate,
                    dueDateEpoch = dueEpoch,
                    amount = amt,
                    principalPart = princPart,
                    interestPart = intPart,
                    kkdfPart = kkdfPart,
                    bsmvPart = bsmvPart,
                    isPaid = row.optBoolean("isPaid", false)
                )
            }
            val sortedInstallments = parsedInstallments.sortedWith(
                compareBy<ParsedLoanInstallment> { it.number }.thenBy { it.dueDateEpoch }
            )
            val rawInstCount = obj.optInt("installmentCount", 0)
            val instCount = if (sortedInstallments.isNotEmpty()) {
                sortedInstallments.size.coerceAtLeast(rawInstCount.coerceAtMost(sortedInstallments.size + 1))
            } else {
                rawInstCount.coerceAtLeast(1)
            }
            val headerInstAmount = parseTurkishLoanNumber(obj.optString("installmentAmountText", ""))
            // Prefer header standard installment; fallback to modal (most frequent) row amount
            val modalRowAmount = sortedInstallments
                .groupingBy { kotlin.math.round(it.amount * 100.0) / 100.0 }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: 0.0
            val instAmount = when {
                headerInstAmount > 0.0 -> headerInstAmount
                modalRowAmount > 0.0 -> modalRowAmount
                else -> sortedInstallments.firstOrNull()?.amount ?: 0.0
            }

            val sumRows = sortedInstallments.sumOf { it.amount }
            val headerTotalRepay = parseTurkishLoanNumber(obj.optString("totalRepaymentText", ""))
            val totalRepayment = when {
                headerTotalRepay > 0.0 && (sumRows <= 0.0 || kotlin.math.abs(headerTotalRepay - sumRows) <= maxOf(5.0, sumRows * 0.05)) -> headerTotalRepay
                sumRows > 0.0 -> sumRows
                headerTotalRepay > 0.0 -> headerTotalRepay
                instAmount > 0.0 -> instAmount * instCount
                else -> 0.0
            }

            val sumPrincipalRows = sortedInstallments.sumOf { it.principalPart }
            val headerPrincipal = parseTurkishLoanNumber(obj.optString("principalAmountText", ""))
            val principalAmount = when {
                headerPrincipal > 0.0 && (sumPrincipalRows <= 0.0 || kotlin.math.abs(headerPrincipal - sumPrincipalRows) <= maxOf(5.0, sumPrincipalRows * 0.05)) -> headerPrincipal
                sumPrincipalRows > 0.0 -> sumPrincipalRows
                headerPrincipal > 0.0 -> headerPrincipal
                else -> totalRepayment
            }

            val deductionFee = parseTurkishLoanNumber(obj.optString("deductionFeeText", ""))
            val monthlyRate = parseTurkishLoanNumber(obj.optString("monthlyInterestRateText", ""))
            val annualRate = parseTurkishLoanNumber(obj.optString("annualInterestRateText", ""))
            val effectiveAnnualRate = parseTurkishLoanNumber(obj.optString("effectiveAnnualRateText", ""))
            val resolvedMonthlyRate = when {
                monthlyRate > 0.0 -> monthlyRate
                else -> FinanceFormatters.calculateEffectiveMonthlyInterest(
                    principal = principalAmount,
                    deductionFee = deductionFee,
                    installments = instCount,
                    monthlyPayment = instAmount
                )
            }

            val startDateRaw = obj.optString("startDateText", "").trim()
            val startFallback = sortedInstallments.firstOrNull()?.dueDateEpoch?.let {
                java.util.Calendar.getInstance().apply {
                    timeInMillis = it
                    add(java.util.Calendar.MONTH, -1)
                }.timeInMillis
            } ?: now
            val startEpoch = FinanceFormatters.parseInvoiceDateTimeEpoch(
                dateText = startDateRaw,
                timeText = "10:00",
                fallbackEpoch = startFallback
            )

            val endDateRaw = obj.optString("endDateText", "").trim()
            val endDateEpoch = if (endDateRaw.isNotBlank()) {
                FinanceFormatters.parseInvoiceDateTimeEpoch(
                    dateText = endDateRaw,
                    timeText = "10:00",
                    fallbackEpoch = sortedInstallments.lastOrNull()?.dueDateEpoch ?: startEpoch
                )
            } else {
                sortedInstallments.lastOrNull()?.dueDateEpoch
            }

            val currencyRaw = obj.optString("currency", "TRY").uppercase().ifBlank { "TRY" }
            val currency = if (currencyRaw == "TL") "TRY" else currencyRaw
            val refNo = obj.optString("referenceNo", "").trim()

            if (sortedInstallments.isEmpty() && instAmount <= 0.0 && principalAmount <= 0.0) {
                return Result.failure(IllegalStateException("Belgede kredi taksit bilgileri tespit edilemedi."))
            }

            val rawBank = obj.optString("bankName", "Banka").trim().ifBlank { "Banka" }
            val cleanBank = rawBank
                .replace(Regex("(?i)\\b(A\\.Ş\\.|T\\.A\\.Ş\\.|T\\.A\\.O\\.)\\b"), "")
                .trim()
                .ifBlank { rawBank }
            val rawTitle = obj.optString("title", "Banka Kredisi").trim().ifBlank { "Banka Kredisi" }
            val cleanTitle = rawTitle
                .replace(Regex("(?i)\\s*ödeme\\s+planı\\s*"), "")
                .trim()
                .ifBlank { rawTitle }

            Result.success(
                ParsedLoanPlanResult(
                    bankName = cleanBank,
                    title = cleanTitle,
                    currency = currency,
                    principalAmount = principalAmount,
                    totalRepayment = totalRepayment,
                    deductionFee = deductionFee,
                    interestRate = resolvedMonthlyRate,
                    annualInterestRate = annualRate,
                    effectiveAnnualRate = effectiveAnnualRate,
                    referenceNo = refNo,
                    installmentCount = instCount,
                    installmentAmount = instAmount,
                    startDateEpoch = startEpoch,
                    endDateEpoch = endDateEpoch,
                    installments = sortedInstallments
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Loan plan scan failed", e)
            Result.failure(IllegalStateException(extractReadableError(e), e))
        }
    }

    suspend fun parseSalaryHistoryDocument(
        rawText: String,
        bitmaps: List<Bitmap>,
        pdfBytes: ByteArray? = null
    ): Result<List<ParsedSalaryImportEntry>> {
        val hasPdf = pdfBytes != null && pdfBytes.isNotEmpty()
        if (rawText.isBlank() && bitmaps.isEmpty() && !hasPdf) {
            return Result.failure(IllegalArgumentException("Maaş tablosu içeriği boş."))
        }
        return try {
            val safeBitmaps = if (hasPdf) {
                emptyList()
            } else {
                bitmaps.take(6).map { bmp ->
                    val scaled = if (bmp.width > 1800 || bmp.height > 1800) {
                        val ratio = 1800f / maxOf(bmp.width, bmp.height).toFloat()
                        Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * ratio).toInt().coerceAtLeast(1),
                            (bmp.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else bmp
                    if (scaled.config != Bitmap.Config.ARGB_8888) scaled.copy(Bitmap.Config.ARGB_8888, false) else scaled
                }
            }

            val instructionText = """
                Bu maaş ve zam geçmişi tablosunu (Excel/CSV metni, PDF veya fotoğraf) dikkatlice analiz et.
                KURALLAR:
                1) Tablodaki HER BİR veri satırını (ör. 2020/10, 2021/01 ... 2026/01 gibi tüm satırları eksiksiz) bir maaş/zam dönemi olarak "entries" dizisine ekle. Sadece başlık (ör. "Yıl", "Net Maaşlar") ve Toplam/Özet/Ortalama satırlarını EKLEME.
                2) "amountText": Net/aylık maaş tutarını belgede yazıldığı gibi AYNEN STRING olarak kopyala (ör. "3.420,73", "45.000,00" veya "83.000,00"). Nokta/virgül dönüşümü YAPMA. Hem net hem brüt varsa net maaşı tercih et.
                3) "effectiveDateText": Geçerlilik / zam başlangıç tarihini Türkiye formatında (GÜN/AY/YIL, ör. "01/10/2020") yaz.
                   - "2020/10" veya "2020-10" biçimindeyse -> "01/10/2020".
                   - "Ocak 2025" biçimindeyse -> "01/01/2025".
                   - Sadece yıl varsa -> "01/01/YYYY".
                4) "periodLabel": Kısa Türkçe dönem etiketi yaz (ör. "Ekim 2020", "Ocak 2024", "Ocak 2026").
                ${if (rawText.isNotBlank()) "\nTablo içeriği:\n$rawText" else ""}
            """.trimIndent()

            fun parseEntriesFromJson(jsonStr: String): List<ParsedSalaryImportEntry> {
                if (jsonStr.isBlank()) return emptyList()
                val obj = extractJsonObject(jsonStr)
                val arr = obj.optJSONArray("entries") ?: return emptyList()
                val parsed = mutableListOf<ParsedSalaryImportEntry>()
                val now = System.currentTimeMillis()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val amt = parseTurkishLoanNumber(item.optString("amountText", ""))
                    if (amt <= 0.0) continue
                    val dateRaw = item.optString("effectiveDateText", "").trim()
                    val epoch = FinanceFormatters.parseInvoiceDateTimeEpoch(
                        dateText = dateRaw,
                        timeText = "12:00",
                        fallbackEpoch = now
                    )
                    val formattedDate = if (dateRaw.isNotBlank()) dateRaw else FinanceFormatters.formatDate(epoch)
                    val label = item.optString("periodLabel", "").trim().ifBlank { formattedDate }
                    parsed += ParsedSalaryImportEntry(
                        periodLabel = label,
                        amountTry = amt,
                        effectiveDateText = FinanceFormatters.formatDate(epoch),
                        effectiveDateEpoch = epoch
                    )
                }
                return parsed.sortedBy { it.effectiveDateEpoch }
            }

            fun scaleBitmaps(source: List<Bitmap>): List<Bitmap> =
                source.take(8).filterNot { it.isRecycled }.map { bmp ->
                    val scaled = if (bmp.width > 1800 || bmp.height > 1800) {
                        val ratio = 1800f / maxOf(bmp.width, bmp.height).toFloat()
                        Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * ratio).toInt().coerceAtLeast(1),
                            (bmp.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else bmp
                    if (scaled.config != Bitmap.Config.ARGB_8888) scaled.copy(Bitmap.Config.ARGB_8888, false) else scaled
                }

            suspend fun runSalaryPrompt(prompt: Content): List<ParsedSalaryImportEntry> {
                val attempts = listOf(
                    primarySalaryHistoryModel to PRIMARY_TIMEOUT_MS,
                    fallbackSalaryHistoryModel to FALLBACK_TIMEOUT_MS,
                    plainJsonWideModel to FALLBACK_TIMEOUT_MS
                )
                var lastErr: Exception? = null
                for ((idx, pair) in attempts.withIndex()) {
                    val (model, timeoutMs) = pair
                    try {
                        val effectivePrompt = if (idx == 2) {
                            content {
                                text(
                                    instructionText +
                                        "\nSADECE geçerli JSON döndür: {\"entries\":[{\"periodLabel\":\"Ekim 2020\",\"amountText\":\"3.420,73\",\"effectiveDateText\":\"01/10/2020\"}]}"
                                )
                            }
                        } else {
                            prompt
                        }
                        val jsonStr = withTimeout(timeoutMs) {
                            if (idx == 0) collectModelText(model, effectivePrompt)
                            else model.generateContent(effectivePrompt).text.orEmpty()
                        }
                        val rows = parseEntriesFromJson(jsonStr)
                        if (rows.isNotEmpty()) return rows
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastErr = e
                        Log.w(TAG, "Salary import attempt #$idx failed: ${e.message}")
                        if (isQuotaOrRateLimitFailure(e)) {
                            recordQuotaCooldown()
                            break
                        }
                    }
                }
                if (lastErr != null) throw lastErr
                return emptyList()
            }

            val parsed = if (hasPdf && pdfBytes != null) {
                val pdfAttempt = try {
                    val pdfPrompt = content {
                        inlineData(pdfBytes, "application/pdf")
                        text(instructionText)
                    }
                    runSalaryPrompt(pdfPrompt)
                } catch (e: CancellationException) {
                    throw e
                } catch (pdfErr: Exception) {
                    Log.w(TAG, "Native PDF salary import failed, will retry with rendered images: ${pdfErr.message}")
                    if (bitmaps.isEmpty()) throw pdfErr
                    emptyList()
                }

                if (pdfAttempt.isNotEmpty()) {
                    pdfAttempt
                } else if (bitmaps.isNotEmpty()) {
                    val fallbackBmps = scaleBitmaps(bitmaps)
                    val imgPrompt = content {
                        fallbackBmps.forEach { image(it) }
                        text(instructionText)
                    }
                    runSalaryPrompt(imgPrompt)
                } else {
                    emptyList()
                }
            } else {
                val imgPrompt = content {
                    safeBitmaps.forEach { image(it) }
                    text(instructionText)
                }
                runSalaryPrompt(imgPrompt)
            }

            if (parsed.isEmpty()) {
                return Result.failure(IllegalStateException("Dosyada geçerli maaş veya zam satırı bulunamadı."))
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Salary history import failed", e)
            Result.failure(IllegalStateException(extractReadableError(e, "Maaş tablosu okunamadı"), e))
        }
    }

    suspend fun detectMissingRecurringReminders(
        transactions: List<FinanceTransaction>,
        accounts: List<BankAccount>,
        existingReminders: List<ReminderItem>
    ): Result<List<SmartReminderSuggestion>> {
        val activeExpenses = transactions.filter { !it.deleted && !it.archived && !it.hidden && it.kind == "EXPENSE" }
        if (activeExpenses.isEmpty()) return Result.success(emptyList())

        val txDigest = activeExpenses
            .sortedByDescending { it.effectiveBillingDateEpoch() }
            .take(80)
            .joinToString("\n") { tx ->
                val dateStr = FinanceFormatters.formatDate(tx.effectiveBillingDateEpoch())
                val payStr = FinanceFormatters.formatDate(tx.paymentDateEpoch)
                "ID=${tx.id} | Başlık=${tx.title} | Kategori=${tx.category} | Kurum=${tx.utilityProvider.orEmpty()} | " +
                    "Tutar=${"%.2f".format(tx.amountTry)} | Düzenli=${tx.regular} | OtoTalimat=${tx.autoPay} | " +
                    "Kesilme=$dateStr | Ödeme=$payStr | ÖdemeGünü=${tx.dueDay ?: 0} | " +
                    "Sözleşme=${tx.contractNo.orEmpty()} | Tesisat=${tx.installationNo.orEmpty()} | " +
                    "HesapID=${tx.accountId.orEmpty()} | KartSon4=${tx.cardLast4.orEmpty()} | HatırlatmaVar=${tx.reminderEpoch != null}"
            }

        val accDigest = accounts.filter { !it.deleted && !it.archived }.joinToString("\n") { acc ->
            "ID=${acc.id} | ${acc.bankName} - ${acc.accountName} | Tip=${acc.accountType} | Son4=${acc.last4Digits.orEmpty()}"
        }

        val remDigest = existingReminders.filter { !it.resolved }.joinToString("\n") { r ->
            "Başlık=${r.title} | Tip=${r.reminderType} | RelatedID=${r.relatedId.orEmpty()} | Tarih=${FinanceFormatters.formatDate(r.dueDateEpoch)}"
        }

        val promptText = """
            Kullanıcının gider işlemlerini, kart/hesaplarını ve mevcut aktif hatırlatmalarını incele.
            Düzenli tekrarlayan ama henüz OTOMATİK FATURA TALİMATI veya HATIRLATMA kurulmamış işlemleri tespit et.

            ÖNEMLİ KURALLAR:
            1) Aynı kurum/abonelik/sözleşme/tesisat numarasına ait birden fazla fatura varsa (veya tek bir elektrik/doğalgaz/su/internet/telefon/abonelik/kira/aidat/sigorta faturası olup henüz autoPay=true ve hatırlatması yoksa) bunu bir öneri olarak döndür.
            2) KESİNLİKLE ÖNERME: Market/süpermarket alışverişlerini (BİM, A101, ŞOK, Migros, CarrefourSA vb.), kıyafet/giyim/ayakkabı markalarını (LC Waikiki, DeFacto, Zara, H&M, Mavi, Boyner vb.), yeme-içme/kafe/restoran harcamalarını (Starbucks, Yemeksepeti, Getir vb.), akaryakıt istasyonlarını, e-ticaret alışverişlerini (Trendyol, Hepsiburada, n11 vb.) veya değişken tutarlı perakende harcamalarını — aynı firmadan birden fazla kayıt olsa bile — ASLA düzenli gider olarak önerme!
            3) Nötr kategorilerdeki (ör. Diğer, Eğitim, Aile Gideri) bir firma ancak Düzenli=true ise VEYA farklı aylarda düzenli aylık aralıklarla (~25-35 günde bir) ve birbirine çok yakın tutarlarda (en fazla ±%15 fark) tekrarlanıyorsa düzenli gider olarak önerilebilir.
            4) Önceki faturalardaki sözleşme no (contractNo), tesisat/abone no (installationNo), kullanılan kart/hesap (accountId, cardLast4) bilgilerini koru ve öneriye aynen aktar.
            5) "suggestedDueDay": Önceki faturaların ödeme/kesilme günlerine bakarak her ay hangi gün (1-31) için hatırlatma/talimat kurulması gerektiğini hesapla.
            6) "matchingTxIds": Bu öneriye karşılık gelen TÜM işlem ID'lerini eksiksiz listele.
            7) Zaten aktif bir hatırlatması olan veya tüm faturaları autoPay=true olan işlemleri tekrar önerme.
            8) "reason": Türkçe, kısa ve net açıklama yaz (ör. "3 adet Enerjisa elektrik faturası bulundu, sözleşme #... için talimat ve hatırlatma tanımlı değil.").
            9) Maksimum 6 en önemli öneri döndür. Eksik hatırlatma yoksa boş array döndür.

            HESAPLAR:
            $accDigest

            MEVCUT HATIRLATMALAR:
            ${remDigest.ifBlank { "Yok" }}

            İŞLEMLER:
            $txDigest
        """.trimIndent()

        val reminderCacheKey = cacheKeyOf("smart_rem|$txDigest|$accDigest|$remDigest")
        val (remHit, cachedReminders) = readCache(smartReminderCache, reminderCacheKey)
        if (remHit && cachedReminders != null) {
            _lastResponseFromCache.value = true
            return Result.success(cachedReminders)
        }
        _lastResponseFromCache.value = false

        return try {
            acquireRateLimitSlot()
            val basePrompt = content { text(promptText) }
            val plainPrompt = content {
                text(
                    promptText +
                        "\n\nSADECE geçerli JSON döndür: {\"suggestions\":[{\"title\":\"...\",\"category\":\"...\",\"provider\":\"\",\"contractNo\":\"\",\"installationNo\":\"\",\"accountId\":\"\",\"cardLast4\":\"\",\"suggestedDueDay\":15,\"averageAmount\":0,\"autoPaySuggested\":true,\"reason\":\"...\",\"matchingTxIds\":[]}]}"
                )
            }
            val attempts = listOf(
                Triple(primarySmartReminderModel, basePrompt, PRIMARY_TIMEOUT_MS),
                Triple(fallbackSmartReminderModel, basePrompt, FALLBACK_TIMEOUT_MS),
                Triple(plainJsonWideModel, plainPrompt, FALLBACK_TIMEOUT_MS)
            )
            var parsedObj: org.json.JSONObject? = null
            var lastErr: Exception? = null
            for ((idx, triple) in attempts.withIndex()) {
                val (model, prompt, timeoutMs) = triple
                try {
                    val jsonStr = withTimeout(timeoutMs) {
                        if (idx == 0) collectModelText(model, prompt)
                        else model.generateContent(prompt).text.orEmpty()
                    }
                    if (jsonStr.isNotBlank()) {
                        parsedObj = extractJsonObject(jsonStr)
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastErr = e
                    Log.w(TAG, "Smart reminder attempt #$idx failed: ${e.message}")
                    if (isQuotaOrRateLimitFailure(e)) {
                        recordQuotaCooldown()
                        break
                    }
                }
            }
            if (parsedObj == null) {
                if (lastErr != null) throw lastErr
                return Result.success(emptyList())
            }
            val obj = parsedObj
            val arr = obj.optJSONArray("suggestions") ?: return Result.success(emptyList())
            val results = mutableListOf<SmartReminderSuggestion>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val title = item.optString("title", "").trim()
                val category = item.optString("category", "Diğer").trim()
                if (title.isBlank()) continue
                val idsArr = item.optJSONArray("matchingTxIds")
                val ids = mutableListOf<String>()
                if (idsArr != null) {
                    for (j in 0 until idsArr.length()) {
                        val tid = idsArr.optString(j, "").trim()
                        if (tid.isNotBlank()) ids += tid
                    }
                }
                val idSeed = "${title}_${category}_${item.optString("contractNo", "")}_${item.optString("installationNo", "")}"
                results += SmartReminderSuggestion(
                    id = idSeed.lowercase().replace(Regex("[^a-z0-9_]+"), "_").take(48) + "_$i",
                    title = title,
                    category = category,
                    provider = item.optString("provider", "").trim().takeIf { it.isNotBlank() },
                    contractNo = item.optString("contractNo", "").trim().takeIf { it.isNotBlank() },
                    installationNo = item.optString("installationNo", "").trim().takeIf { it.isNotBlank() },
                    accountId = item.optString("accountId", "").trim().takeIf { it.isNotBlank() },
                    cardLast4 = item.optString("cardLast4", "").trim().takeIf { it.isNotBlank() },
                    suggestedDueDay = item.optInt("suggestedDueDay", 15).coerceIn(1, 31),
                    averageAmount = item.optDouble("averageAmount", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                    autoPaySuggested = item.optBoolean("autoPaySuggested", true),
                    reason = item.optString("reason", "").trim(),
                    matchingTxIds = ids
                )
            }
            val filteredResults = results.filter {
                LocalFinanceAnalyzer.isAllowedSmartReminderSuggestion(it, activeExpenses)
            }
            writeCache(smartReminderCache, reminderCacheKey, filteredResults, smartReminderCacheTtlMs)
            Result.success(filteredResults)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart reminder detection failed", e)
            Result.failure(IllegalStateException(extractReadableError(e, "Akıllı hatırlatma taraması başarısız"), e))
        }
    }
}

