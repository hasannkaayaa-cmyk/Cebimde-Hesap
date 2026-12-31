package com.example.data

import android.graphics.Bitmap
import com.example.model.AccountType
import com.example.model.BankAccount
import com.example.model.FinanceCategories
import com.example.model.FinanceFormatters
import com.example.model.LearnedScanTemplate
import com.example.model.ParsedLoanInstallment
import com.example.model.ParsedLoanPlanResult
import com.example.model.ParsedReceiptResult
import com.example.model.ParsedSalaryImportEntry
import com.example.model.ParsedStatementResult
import com.example.model.ParsedStatementTx
import com.example.model.ReceiptLineItem
import com.example.ui.components.UtilityBrandCatalog
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Unlimited, 100% offline, zero-quota on-device OCR and Turkish document parser.
 * Supports receipts, e-Arşiv/e-Fatura HTML invoices, PDF/image bank statements,
 * loan payment plans, and salary history tables without internet or API keys.
 */
object LocalDocumentOcrParser {

    private val trLocale = Locale.forLanguageTag("tr-TR")

    private val knownBanks = listOf(
        "Garanti BBVA", "Garanti", "Yapı Kredi", "Yapi Kredi", "İş Bankası", "Is Bankasi",
        "Akbank", "Ziraat Bankası", "Ziraat", "Halkbank", "VakıfBank", "VakifBank",
        "QNB Finansbank", "QNB", "DenizBank", "TEB", "Enpara", "ING", "HSBC",
        "Kuveyt Türk", "Türkiye Finans", "Albaraka", "Vakıf Katılım", "Ziraat Katılım",
        "Fibabanka", "Burgan", "Anadolubank", "Şekerbank", "Papara", "Tosla"
    )

    private val trMonthMap = mapOf(
        "ocak" to 1, "oca" to 1, "jan" to 1, "january" to 1,
        "şubat" to 2, "subat" to 2, "şub" to 2, "sub" to 2, "feb" to 2, "february" to 2,
        "mart" to 3, "mar" to 3, "march" to 3,
        "nisan" to 4, "nis" to 4, "apr" to 4, "april" to 4,
        "mayıs" to 5, "mayis" to 5, "may" to 5,
        "haziran" to 6, "haz" to 6, "jun" to 6, "june" to 6,
        "temmuz" to 7, "tem" to 7, "jul" to 7, "july" to 7,
        "ağustos" to 8, "agustos" to 8, "ağu" to 8, "agu" to 8, "aug" to 8, "august" to 8,
        "eylül" to 9, "eylul" to 9, "eyl" to 9, "sep" to 9, "september" to 9,
        "ekim" to 10, "eki" to 10, "oct" to 10, "october" to 10,
        "kasım" to 11, "kasim" to 11, "kas" to 11, "nov" to 11, "november" to 11,
        "aralık" to 12, "aralik" to 12, "ara" to 12, "dec" to 12, "december" to 12
    )

    private val categoryKeywords: List<Pair<String, List<String>>> = listOf(
        "Market" to listOf("migros", "bim", "a101", "şok", "sok market", "carrefour", "macro", "file market", "hakmar", "tarım kredi", "market", "süpermarket", "supermarket", "bakkal", "manav", "kasap", "şarküteri", "gross"),
        "Yeme-İçme" to listOf("restoran", "restaurant", "cafe", "kafe", "kahve", "starbucks", "yemek", "burger", "pizza", "döner", "kebap", "lokanta", "fırın", "pastane", "bistro", "kahvaltı", "yemeksepeti", "getir yemek", "trendyol yemek"),
        "Elektrik" to listOf("elektrik", "enerjisa", "bedaş", "bedas", "ayedaş", "ayedas", "ck boğaziçi", "gediz", "adm elektrik", "uludağ elektrik", "toroslar", "kwh"),
        "Doğalgaz" to listOf("doğalgaz", "dogalgaz", "igdaş", "igdas", "başkentgaz", "baskentgaz", "izmirgaz", "bursagaz", "aksa gaz", "enerya", "sm3", "m³"),
        "Su" to listOf("iski", "aski", "izsu", "buski", "koski", "maski", "meski", "su ve kanalizasyon", "su idaresi", "su faturası"),
        "İnternet" to listOf("superonline", "turknet", "ttnet", "kablonet", "türksat", "millenicom", "netspeed", "fiber", "evde internet", "genişbant"),
        "Telefon" to listOf("turkcell", "vodafone", "türk telekom", "turk telekom", "gsm", "mobil hat", "faturalı hat"),
        "Ulaşım" to listOf("shell", "opet", "petrol ofisi", "bp ", "totalenergies", "aytemiz", "lukoil", "akaryakıt", "benzin", "motorin", "otopark", "ispark", "hgs", "ogs", "taksi", "martı", "uber", "bilet", "thy", "pegasus", "iett", "metro", "istanbulkart"),
        "Sağlık" to listOf("eczane", "hastane", "klinik", "sağlık", "tıp merkezi", "laboratuvar", "diş", "optik", "medikal", "muayene"),
        "Kıyafet" to listOf("lc waikiki", "lcw", "defacto", "koton", "mavi", "zara", "h&m", "bershka", "pull&bear", "boyner", "flo", "ayakkabı", "giyim", "tekstil"),
        "Abonelik" to listOf("netflix", "spotify", "youtube", "disney", "amazon prime", "apple", "google play", "icloud", "adobe", "exxen", "blutv", "gain", "abonelik"),
        "Sigorta" to listOf("sigorta", "kasko", "dask", "allianz", "axa", "anadolu sigorta", "aksigorta", "hdi"),
        "Eğitim" to listOf("okul", "üniversite", "kurs", "kırtasiye", "kitap", "eğitim", "dershane", "d&r"),
        "Kira" to listOf("kira", "konut kirası", "işyeri kirası"),
        "Aidat" to listOf("aidat", "site yönetimi", "apartman yönetimi"),
        "Ev Tamir" to listOf("koçtaş", "bauhaus", "tekzen", "ikea", "nalbur", "tesisatçı", "tamir", "bakım"),
        "Araç Tamir" to listOf("oto servis", "lastik", "sanayi", "oto yıkama", "araç bakım", "yedek parça")
    )

    private val trAmountRegex = Regex("""(?<!\d)(\d{1,3}(?:[.\s]\d{3})+,\d{2}|\d{1,3}(?:,\d{3})+\.\d{2}|\d+[.,]\d{2})(?!\d)""")
    private val currencyAmountRegex = Regex(
        """(?<!\d)(\d{1,3}(?:[.\s]\d{3})+|\d+)(?:[.,](\d{1,2}))?\s*(?:TL|TRY|₺)(?![A-Za-zÇĞİÖŞÜçğıöşü])""",
        RegexOption.IGNORE_CASE
    )
    private val dateRegex = Regex("""\b(\d{1,2})[./-](\d{1,2})[./-](\d{4})\b""")
    private val isoDateRegex = Regex("""\b(\d{4})[./-](\d{1,2})[./-](\d{1,2})\b""")
    private val timeRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
    private val cardLast4Regex = Regex("""(?i)(?:\*{2,}|x{2,}|×{2,}|•{2,}|·{2,}|\+{2,}|#{2,}|~{2,}|_{2,}|-{2,}|—{2,}|\.{3,})\s*(\d{4})(?!\d)""")
    private val maskedPanRegex = Regex("""(?i)(?<!\d)(?:#\s*)?(?:\d{4}[\s\-]*\d{2,4}|\d{6,8})[\s*xX×•·°+#~_\-—.:|]{2,12}(\d{4})(?!\d)""")
    private val satisAnchorRegex = Regex("""(?i)\b(?:sat[ıiİ1l][şsŞ5\$]|iade|pe[şsŞ]in\s*sat[ıiİ][şsŞ]|tek\s*pos)\b""")
    private val satisGapPanRegex = Regex("""(?<!\d)(?:#\s*)?\d{6,8}[\s*xX×•·°+#~_\-—.:|]{1,12}(\d{4})(?!\d)""")
    private val nonCardLineRegex = Regex(
        """(?i)\b(?:ref\s*no|onay\s*kod|i[şsŞ]yer[ıiİ]\s*id|terminal\s*id|batch\s*no|s[ıiİ]ra\s*no|mers[ıiİ]s|s[ıiİ]c[ıiİ]l|ek[üuÜ]\s*no|z\s*no|tckn|vkn|ettn|fatura\s*no|f[ıiİ][şsŞ]\s*no|tel\s*[:=]|kasa\s*:|kas[ıiİ]yer)\b"""
    )
    private val invoiceLabelRegex = Regex(
        """(?i)(?:fatura|fat\.?|e-?\s*ar[şsŞ]iv|e-?\s*fatura|f[iıİ][şsŞ]|f1[şsŞ]|fis|b[iıİ]lg[iıİ]\s*f[iıİ][şsŞ][iıİ]|belge|makbuz|ettn|m\.?f\.?)\s*(?:no|n0|numaras[ıiİ]|num|nr)?\s*[:#.\-=]\s*([A-Z0-9][A-Z0-9\-/]{1,35})"""
    )
    private val invoiceLabelKeywordOnlyRegex = Regex(
        """(?i)(?:fatura|fat\.?|e-?\s*ar[şsŞ]iv|e-?\s*fatura|f[iıİ][şsŞ]|f1[şsŞ]|fis|b[iıİ]lg[iıİ]\s*f[iıİ][şsŞ][iıİ]|belge|makbuz|ettn)\s*(?:no|n0|numaras[ıiİ])?\s*[:#.\-=]?\s*$"""
    )
    private val invoiceLabelSpaceRegex = Regex(
        """(?i)(?:fatura|fat\.?|e-?\s*ar[şsŞ]iv|e-?\s*fatura|f[iıİ][şsŞ]|f1[şsŞ]|fis|b[iıİ]lg[iıİ]\s*f[iıİ][şsŞ][iıİ]|belge|makbuz|ettn)\s+(?:no|n0|numaras[ıiİ])\s+([A-Z0-9][A-Z0-9\-/]{1,35})"""
    )
    private val gibInvoiceRegex = Regex("""\b([A-Z][A-Z0-9]{2}20[1-3]\d\d{9})\b""")
    private val uuidEttnRegex = Regex("""\b([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\b""")
    private val contractNoRegex = Regex(
        """(?i)(?:sözleşme|sozlesme|hesap)\s*(?:no|numarası|numarasi)\s*[:#.]?\s*([A-Z0-9/-]{4,24})"""
    )
    private val installationNoRegex = Regex(
        """(?i)(?:tesisat|abone|sayaç|sayac|hizmet)\s*(?:seri\s*)?(?:no|numarası|numarasi)\s*[:#.]?\s*([A-Z0-9/-]{4,24})"""
    )
    private val consumptionRegex = Regex(
        """(?i)(\d{1,6}(?:[.,]\d{1,3})?)\s*(kwh|sm3|sm³|m3|m³|gb|dk|dakika)\b"""
    )
    private val invertedConsumptionRegex = Regex(
        """(?i)(?:toplam|tüketim|tuketim|fatura)\s+(kwh|sm3|sm³|m3|m³)\s*[:#.]?\s*(\d{1,6}(?:[.,]\d{1,3})?)(?!\d)"""
    )
    private val readingDaysRegex = Regex(
        """(?i)(?:okuma\s*gün|dönem\s*gün|gün\s*sayısı|gun\s*sayisi|fatura\s*gün)\w*\s*[:#.]?\s*(\d{1,3})"""
    )

    suspend fun recognizeTextFromBitmaps(bitmaps: List<Bitmap>): String {
        if (bitmaps.isEmpty()) return ""
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val pages = mutableListOf<String>()
        try {
            for (bmp in bitmaps) {
                if (bmp.isRecycled) continue
                val safeBmp = if (bmp.config != Bitmap.Config.ARGB_8888) {
                    bmp.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    bmp
                }
                val text = recognizeSingleBitmap(recognizer, safeBmp)
                if (text.isNotBlank()) pages += text
            }
        } finally {
            runCatching { recognizer.close() }
        }
        return pages.joinToString("\n\n")
    }

    private suspend fun recognizeSingleBitmap(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        bitmap: Bitmap
    ): String = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(reconstructReadingOrder(result))
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume("")
            }
    }

    private fun reconstructReadingOrder(visionText: Text): String {
        data class LineBox(val text: String, val left: Int, val top: Int, val centerY: Int, val height: Int)
        val boxes = mutableListOf<LineBox>()
        visionText.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                val raw = line.text.trim()
                val rect = line.boundingBox
                if (raw.isNotBlank() && rect != null) {
                    boxes += LineBox(
                        text = raw,
                        left = rect.left,
                        top = rect.top,
                        centerY = rect.centerY(),
                        height = rect.height().coerceAtLeast(10)
                    )
                }
            }
        }
        if (boxes.isEmpty()) return visionText.text
        boxes.sortBy { it.centerY }
        val rows = mutableListOf<MutableList<LineBox>>()
        for (box in boxes) {
            val row = rows.lastOrNull()
            val ref = row?.firstOrNull()
            val tolerance = ((ref?.height ?: box.height) * 0.6f).toInt().coerceIn(8, 28)
            if (row != null && ref != null && abs(box.centerY - ref.centerY) <= tolerance) {
                row += box
            } else {
                rows += mutableListOf(box)
            }
        }
        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString("  ") { it.text }
        }
    }

    suspend fun parseReceiptFromBitmaps(
        bitmaps: List<Bitmap>,
        sourceHint: String = "",
        customCategories: List<String> = emptyList(),
        learnedTemplates: List<LearnedScanTemplate> = emptyList()
    ): Result<ParsedReceiptResult> {
        if (bitmaps.isEmpty()) return Result.failure(IllegalArgumentException("Görüntü çözümlenemedi."))
        return try {
            val ocrText = recognizeTextFromBitmaps(bitmaps)
            if (ocrText.isBlank()) {
                Result.failure(IllegalStateException("Görselden çevrimdışı metin okunamadı. Daha net ve aydınlık bir fotoğraf deneyin."))
            } else {
                parseReceiptFromText(
                    rawText = ocrText,
                    sourceHint = sourceHint,
                    customCategories = customCategories,
                    learnedTemplates = learnedTemplates
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Çevrimdışı OCR hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}", e))
        }
    }

    /**
     * Learns provider, category, billing unit, and label anchors from a successful
     * online Gemini scan paired with the on-device OCR text, so future offline scans
     * of the same biller/merchant become accurate without using online quota.
     */
    fun learnTemplateFromOnlineScan(
        rawOcrText: String,
        parsed: ParsedReceiptResult
    ): LearnedScanTemplate? {
        val baseKey = parsed.utilityProvider.trim().ifBlank { parsed.merchant.trim() }
        val normPattern = normalizeTemplateKey(baseKey)
        if (normPattern.length < 2) return null

        val lines = rawOcrText.replace("\r", "").lines().map { it.trim() }.filter { it.isNotBlank() }
        val totalAnchor = if (parsed.totalAmount > 0.0) findAnchorForAmount(lines, parsed.totalAmount) else ""
        val vatAnchor = if (parsed.vatAmount > 0.0) findAnchorForAmount(lines, parsed.vatAmount) else ""
        val invoiceAnchor = if (parsed.invoiceNo.length >= 4) findAnchorForToken(lines, parsed.invoiceNo) else ""
        val contractAnchor = if (parsed.contractNo.length >= 4) findAnchorForToken(lines, parsed.contractNo) else ""

        return LearnedScanTemplate(
            id = normPattern,
            merchantPattern = normPattern,
            displayMerchant = parsed.merchant.trim().take(60),
            provider = parsed.utilityProvider.trim().take(48),
            category = parsed.category.trim().take(48),
            isRegular = parsed.isRegular,
            consumptionUnit = parsed.consumptionUnit.trim().take(12),
            totalAnchor = totalAnchor,
            vatAnchor = vatAnchor,
            invoiceAnchor = invoiceAnchor,
            contractAnchor = contractAnchor,
            defaultCardLast4 = parsed.cardLast4.filter { it.isDigit() }.takeLast(4),
            hitCount = 1,
            updatedAtEpoch = System.currentTimeMillis()
        )
    }

    private fun normalizeTemplateKey(raw: String): String =
        raw.lowercase(trLocale)
            .replace("ı", "i").replace("ğ", "g").replace("ü", "u")
            .replace("ş", "s").replace("ö", "o").replace("ç", "c")
            .replace(Regex("\\b(su|elektrik|dogalgaz|internet|telefon|tv|fatura|abonelik|as|ltd|sti|tic|san)\\b"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .take(36)

    private fun findMatchingTemplate(
        rawMerchant: String,
        lowerAll: String,
        provider: String,
        templates: List<LearnedScanTemplate>
    ): LearnedScanTemplate? {
        if (templates.isEmpty()) return null
        val normProvider = normalizeTemplateKey(provider)
        val normMerchant = normalizeTemplateKey(rawMerchant)
        val normDoc = lowerAll.take(1500)
            .replace("ı", "i").replace("ğ", "g").replace("ü", "u")
            .replace("ş", "s").replace("ö", "o").replace("ç", "c")
        return templates.maxByOrNull { t ->
            val p = normalizeTemplateKey(t.provider.ifBlank { t.merchantPattern })
            if (p.length < 2) return@maxByOrNull -1
            when {
                normProvider.isNotBlank() && normProvider == p -> 100 + t.hitCount
                normMerchant.isNotBlank() && normMerchant == p -> 95 + t.hitCount
                normMerchant.isNotBlank() && (normMerchant.contains(p) || p.contains(normMerchant)) && normMerchant.length >= 3 -> 80 + t.hitCount
                Regex("""(?<![a-z0-9])${Regex.escape(p)}(?![a-z0-9])""").containsMatchIn(normDoc) -> 60 + t.hitCount
                else -> -1
            }
        }?.takeIf { t ->
            val p = normalizeTemplateKey(t.provider.ifBlank { t.merchantPattern })
            p.length >= 2 && (
                (normProvider.isNotBlank() && normProvider == p) ||
                    (normMerchant.isNotBlank() && (normMerchant == p || (normMerchant.length >= 3 && (normMerchant.contains(p) || p.contains(normMerchant))))) ||
                    Regex("""(?<![a-z0-9])${Regex.escape(p)}(?![a-z0-9])""").containsMatchIn(normDoc)
                )
        }
    }

    private fun findAnchorForAmount(lines: List<String>, targetAmount: Double): String {
        val tol = maxOf(0.05, targetAmount * 0.005)
        for (line in lines) {
            val numbers = findPositiveAmounts(line)
            if (numbers.any { abs(it - targetAmount) <= tol }) {
                val anchor = extractLabelPrefix(line)
                if (anchor.length in 3..42) return anchor
            }
        }
        return ""
    }

    private fun findAnchorForToken(lines: List<String>, token: String): String {
        val cleanTok = token.trim().uppercase(trLocale).replace(Regex("[^A-Z0-9]"), "")
        if (cleanTok.length < 4) return ""
        for (line in lines) {
            val normLine = line.uppercase(trLocale).replace(Regex("[^A-Z0-9]"), "")
            if (normLine.contains(cleanTok)) {
                val idx = line.lowercase(trLocale).indexOf(token.trim().lowercase(trLocale).take(4))
                val prefix = if (idx > 0) line.substring(0, idx) else line
                val anchor = extractLabelPrefix(prefix)
                if (anchor.length in 3..42) return anchor
            }
        }
        return ""
    }

    private fun extractLabelPrefix(raw: String): String =
        raw.lowercase(trLocale)
            .replace(Regex("""\d[\d.,]*"""), " ")
            .replace(Regex("""[:;*#=₺$€£%()/\[\]]+"""), " ")
            .replace(Regex("""\b(tl|try|usd|eur|gbp|adet|kdv)\b"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(40)

    private fun extractAmountByAnchor(lines: List<String>, anchor: String): Double {
        val a = anchor.trim().lowercase(trLocale)
        if (a.length < 3) return 0.0
        for (i in lines.indices) {
            val lower = lines[i].lowercase(trLocale)
            if (lower.contains(a)) {
                val sameLine = findPositiveAmounts(lines[i]).filter { it > 0.0 }
                if (sameLine.isNotEmpty()) return sameLine.last()
                val nextLine = lines.getOrNull(i + 1)?.let { findPositiveAmounts(it).filter { v -> v > 0.0 } }.orEmpty()
                if (nextLine.isNotEmpty()) return nextLine.first()
            }
        }
        return 0.0
    }

    private fun extractTokenByAnchor(lines: List<String>, anchor: String): String {
        val a = anchor.trim().lowercase(trLocale)
        if (a.length < 3) return ""
        val tokenRegex = Regex("""[A-Za-z0-9][A-Za-z0-9\-/]{3,28}""")
        for (i in lines.indices) {
            val lower = lines[i].lowercase(trLocale)
            val idx = lower.indexOf(a)
            if (idx >= 0) {
                val tail = lines[i].substring((idx + a.length).coerceAtMost(lines[i].length))
                tokenRegex.findAll(tail).map { it.value.trim() }.firstOrNull { it.any(Char::isDigit) }?.let { return it }
                val next = lines.getOrNull(i + 1).orEmpty()
                tokenRegex.findAll(next).map { it.value.trim() }.firstOrNull { it.any(Char::isDigit) }?.let { return it }
            }
        }
        return ""
    }

    fun parseReceiptFromText(
        rawText: String,
        sourceHint: String = "",
        customCategories: List<String> = emptyList(),
        learnedTemplates: List<LearnedScanTemplate> = emptyList()
    ): Result<ParsedReceiptResult> {
        val cleanedText = rawText.replace("\r", "").trim()
        if (cleanedText.isBlank()) {
            return Result.failure(IllegalStateException("Fiş veya fatura içeriği boş."))
        }
        val lines = cleanedText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val lowerAll = cleanedText.lowercase(trLocale)

        // 1. Utility brand & category detection (enriched by online-learned templates)
        val rawMerchant = extractMerchant(lines, sourceHint)
        val detectedUtility = UtilityBrandCatalog.detectUtility(
            merchantOrTitle = rawMerchant,
            extraHint = cleanedText.take(2500)
        )
        val matchedTemplate = findMatchingTemplate(
            rawMerchant = rawMerchant,
            lowerAll = lowerAll,
            provider = detectedUtility?.provider.orEmpty(),
            templates = learnedTemplates
        )
        val guessedCategory = detectedUtility?.category
            ?: matchedTemplate?.category?.takeIf { it.isNotBlank() }
            ?: guessCategory(lowerAll, customCategories)
        val isRegular = detectedUtility?.isRegular
            ?: matchedTemplate?.isRegular
            ?: (guessedCategory in FinanceCategories.regularExpenses && guessedCategory != "Aile Gideri")
        val provider = detectedUtility?.provider?.takeIf { it.isNotBlank() }
            ?: matchedTemplate?.provider.orEmpty()

        val cleanMerchant = when {
            detectedUtility != null && provider.isNotBlank() -> "$provider $guessedCategory"
            matchedTemplate != null && provider.isNotBlank() -> "$provider $guessedCategory"
            matchedTemplate != null && matchedTemplate.displayMerchant.isNotBlank() -> matchedTemplate.displayMerchant
            else -> rawMerchant.ifBlank { if (provider.isNotBlank()) "$provider $guessedCategory" else "Fiş / Fatura" }
        }

        // 2. Turkish VAT breakdown table summary (e.g., BİM e-Arşiv "%1. 595.80 *5.96 *601.76" + "%20 109.17 *21.83 *131.00")
        val vatTable = extractVatTableSummary(lines)

        // 3. Total amount extraction (prioritize learned-template anchor taught by online Gemini scan)
        val baseTotalAmount = extractTotalAmount(lines, vatTable)
        val anchoredTotal = matchedTemplate?.totalAnchor?.takeIf { it.isNotBlank() }
            ?.let { extractAmountByAnchor(lines, it) }
            ?.takeIf { it in 0.01..10_000_000.0 } ?: 0.0
        val totalAmount = when {
            anchoredTotal > 0.0 -> anchoredTotal
            baseTotalAmount > 0.0 -> baseTotalAmount
            else -> 0.0
        }

        // 4. VAT extraction (prioritize learned-template VAT anchor when plausible, else generic TOPKDV / table)
        val (baseVatRate, baseVatAmount) = extractVat(lines, totalAmount, vatTable)
        val anchoredVat = if (totalAmount > 0.0 && matchedTemplate?.vatAnchor?.isNotBlank() == true) {
            extractAmountByAnchor(lines, matchedTemplate.vatAnchor).takeIf { it > 0.0 && it < totalAmount } ?: 0.0
        } else 0.0
        val useAnchoredVat = anchoredVat > 0.0 && (baseVatAmount <= 0.0 || anchoredVat != baseVatAmount)
        val vatAmount = if (useAnchoredVat) anchoredVat else baseVatAmount
        val vatRate = when {
            useAnchoredVat && totalAmount > anchoredVat ->
                Math.round((anchoredVat / (totalAmount - anchoredVat)) * 10000.0) / 100.0
            else -> baseVatRate
        }

        // 4. Currency (Turkish-aware: prevents OCR misreads of ₺ as £ / $ / €)
        val currency = detectReceiptCurrency(cleanedText, lowerAll, rawMerchant)

        // 5. Invoice / Receipt number (supports 16-char GİB alphanumeric e-Arşiv IDs, ETTN UUID, and learned anchor)
        val invoiceNo = extractInvoiceNo(lines, cleanedText).ifBlank {
            matchedTemplate?.invoiceAnchor?.takeIf { it.isNotBlank() }?.let { extractTokenByAnchor(lines, it) }.orEmpty()
        }

        // 6. Card last 4 digits (prioritizes POS slip lines directly under "SATIŞ", "TEK POS", etc., then learned card)
        val cardLast4 = extractCardLast4(lines, cleanedText)
            .ifBlank { matchedTemplate?.defaultCardLast4.orEmpty() }

        // 7. Issue date (skipping "Son Ödeme Tarihi") and time
        val dateText = extractIssueDate(lines)
        val timeText = timeRegex.find(cleanedText)?.value.orEmpty()

        // 8. Utility metadata
        val consMatch = consumptionRegex.find(cleanedText)
        val invConsMatch = if (consMatch == null) invertedConsumptionRegex.find(cleanedText) else null
        val consAmount = when {
            consMatch != null -> consMatch.groupValues.getOrNull(1)?.let { parseFlexibleNumber(it) }?.takeIf { it > 0.0 }
            invConsMatch != null -> invConsMatch.groupValues.getOrNull(2)?.let { parseFlexibleNumber(it) }?.takeIf { it > 0.0 }
            else -> null
        }
        val consUnitRaw = consMatch?.groupValues?.getOrNull(2)
            ?: invConsMatch?.groupValues?.getOrNull(1)
            ?: matchedTemplate?.consumptionUnit.orEmpty()
        val isUtilityDoc = detectedUtility != null || UtilityBrandCatalog.isUtilityCategory(guessedCategory)
        val resolvedUnit = if (isUtilityDoc || consAmount != null) {
            UtilityBrandCatalog.normalizeUnit(
                consUnitRaw.ifBlank { detectedUtility?.defaultUnit ?: matchedTemplate?.consumptionUnit },
                guessedCategory
            )
        } else {
            ""
        }
        val readingDays = readingDaysRegex.find(cleanedText)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..366 }
        val contractNo = extractContractNo(lines, cleanedText).ifBlank {
            matchedTemplate?.contractAnchor?.takeIf { it.isNotBlank() }?.let { extractTokenByAnchor(lines, it) }.orEmpty()
        }
        val installationNo = extractInstallationNo(lines, cleanedText)

        // 9. Itemized receipt/utility line items
        val lineItems = extractLineItems(lines, totalAmount, isUtilityDoc = isUtilityDoc, category = guessedCategory)

        if (totalAmount <= 0.0 && invoiceNo.isBlank() && rawMerchant.isBlank()) {
            return Result.failure(IllegalStateException("Metinde tutar veya fiş bilgisi tespit edilemedi. Daha net bir belge deneyin."))
        }

        return Result.success(
            ParsedReceiptResult(
                merchant = cleanMerchant,
                category = guessedCategory,
                totalAmount = totalAmount,
                vatRate = vatRate,
                vatAmount = vatAmount,
                currency = currency,
                invoiceNo = invoiceNo,
                cardLast4 = cardLast4.filter { it.isDigit() }.takeLast(4),
                dateText = dateText,
                timeText = timeText,
                isRegular = isRegular,
                utilityProvider = provider,
                consumptionAmount = consAmount,
                consumptionUnit = resolvedUnit,
                readingDays = readingDays,
                contractNo = contractNo,
                installationNo = installationNo,
                lineItems = lineItems
            )
        )
    }

    suspend fun parseBankStatementOffline(
        rawText: String,
        bitmaps: List<Bitmap>,
        existingAccounts: List<BankAccount>,
        customCategories: List<String> = emptyList()
    ): Result<ParsedStatementResult> {
        val ocrText = if (bitmaps.isNotEmpty()) recognizeTextFromBitmaps(bitmaps) else ""
        val combined = listOf(rawText.trim(), ocrText.trim()).filter { it.isNotBlank() }.joinToString("\n")
        if (combined.isBlank()) {
            return Result.failure(IllegalStateException("Ekstre içeriği okunamadı."))
        }

        val lines = combined.lines().map { it.trim() }.filter { it.isNotBlank() }
        val lowerAll = combined.lowercase(trLocale)
        val bankName = detectBankName(lowerAll)
            ?: existingAccounts.firstOrNull { !it.deleted && lowerAll.contains(it.bankName.lowercase(trLocale)) }?.bankName
            ?: "Banka"
        val isCard = lowerAll.contains("kredi kartı") || lowerAll.contains("kredi karti") ||
            lowerAll.contains("ekstre") || lowerAll.contains("hesap özeti") || lowerAll.contains("hesap ozeti")
        val accountType = if (isCard && !lowerAll.contains("vadesiz hesap hareket")) AccountType.KREDI_KARTI.name else AccountType.VADESIZ.name
        val cardLast4 = extractCardLast4(lines, combined).takeIf { it.length == 4 }
            ?: existingAccounts.firstOrNull { !it.deleted && it.bankName.equals(bankName, ignoreCase = true) }?.last4Digits

        val cal = Calendar.getInstance()
        val (stmtMonth, stmtYear) = extractStatementMonthYear(combined, cal)

        val txs = mutableListOf<ParsedStatementTx>()
        val skipLineTerms = listOf(
            "devir", "önceki dönem", "onceki donem", "toplam borç", "toplam borc",
            "asgari ödeme", "asgari odeme", "son ödeme", "son odeme", "bakiye", "limit",
            "dönem borcu", "donem borcu", "hesap kesim"
        )
        for (line in lines) {
            val lowerLine = line.lowercase(trLocale)
            if (skipLineTerms.any { it in lowerLine }) continue
            val amountMatch = trAmountRegex.findAll(line).lastOrNull() ?: continue
            val rawAmt = amountMatch.value
            val amt = parseFlexibleNumber(rawAmt)
            if (amt <= 0.0 || amt > 5_000_000.0) continue

            val dMatch = dateRegex.find(line)
            val isoMatch = if (dMatch == null) isoDateRegex.find(line) else null
            if (dMatch == null && isoMatch == null && !line.contains("|")) continue

            val dayOfMonth = when {
                dMatch != null -> dMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 28) ?: 1
                isoMatch != null -> isoMatch.groupValues[3].toIntOrNull()?.coerceIn(1, 28) ?: 1
                else -> 1
            }

            val isIncome = lowerLine.contains("maaş") || lowerLine.contains("maas") ||
                lowerLine.contains("iade") || lowerLine.contains("gelen havale") ||
                lowerLine.contains("gelen eft") || lowerLine.contains("ödemeniz için teşekkür") ||
                Regex("""\+\s*${Regex.escape(rawAmt)}""").containsMatchIn(line)
            val isInstallment = lowerLine.contains("taksit") || Regex("""\b\d{1,2}\s*/\s*\d{1,2}\b""").containsMatchIn(line)

            var desc = line
                .replace(rawAmt, "")
                .replace(dMatch?.value.orEmpty(), "")
                .replace(isoMatch?.value.orEmpty(), "")
                .replace(Regex("""\b(TL|TRY|USD|EUR|GBP|₺)\b""", RegexOption.IGNORE_CASE), "")
                .replace("|", " ")
                .replace(Regex("""\s{2,}"""), " ")
                .trim(' ', '-', ':', '/', '.')
            if (desc.length < 2) desc = if (isIncome) "Ekstre Geliri" else "Ekstre Harcaması"

            val cat = if (isIncome) {
                if (lowerLine.contains("maaş") || lowerLine.contains("maas")) "Maaş" else "Diğer"
            } else {
                guessCategory(lowerLine, customCategories)
            }
            val currency = when {
                lowerLine.contains("usd") || line.contains("$") -> "USD"
                lowerLine.contains("eur") || line.contains("€") -> "EUR"
                else -> "TRY"
            }
            txs += ParsedStatementTx(
                title = desc.take(64),
                category = cat,
                amount = amt,
                currency = currency,
                kind = if (isIncome) "INCOME" else "EXPENSE",
                dayOfMonth = dayOfMonth,
                isInstallment = isInstallment
            )
        }

        if (txs.isEmpty()) {
            return Result.failure(IllegalStateException("Ekstre içinde çevrimdışı ayrıştırılabilir işlem satırı bulunamadı."))
        }

        val matchedAcc = existingAccounts.firstOrNull { !it.deleted && !cardLast4.isNullOrBlank() && it.last4Digits == cardLast4 }
            ?: existingAccounts.firstOrNull { !it.deleted && it.bankName.equals(bankName, ignoreCase = true) && it.accountType == accountType }

        return Result.success(
            ParsedStatementResult(
                bankName = matchedAcc?.bankName ?: bankName,
                accountName = matchedAcc?.accountName ?: if (accountType == AccountType.KREDI_KARTI.name) "$bankName Kredi Kartı" else "$bankName Vadesiz",
                accountType = accountType,
                cardLast4 = cardLast4,
                statementMonth = stmtMonth,
                statementYear = stmtYear,
                totalAmount = txs.filter { it.kind == "EXPENSE" }.sumOf { it.amount },
                transactions = txs.take(150)
            )
        )
    }

    suspend fun parseLoanPaymentPlanOffline(
        rawText: String,
        bitmaps: List<Bitmap>
    ): Result<ParsedLoanPlanResult> {
        val ocrText = if (bitmaps.isNotEmpty()) recognizeTextFromBitmaps(bitmaps) else ""
        val combined = listOf(rawText.trim(), ocrText.trim()).filter { it.isNotBlank() }.joinToString("\n")
        if (combined.isBlank()) {
            return Result.failure(IllegalStateException("Kredi ödeme planı içeriği boş."))
        }

        val lines = combined.lines().map { it.trim() }.filter { it.isNotBlank() }
        val lowerAll = combined.lowercase(trLocale)
        val bankName = detectBankName(lowerAll) ?: "Banka"
        val title = when {
            "konut" in lowerAll -> "Konut Kredisi"
            "taşıt" in lowerAll || "tasit" in lowerAll -> "Taşıt Kredisi"
            "ticari" in lowerAll -> "Ticari Kredi"
            else -> "İhtiyaç Kredisi"
        }
        val currency = when {
            "usd" in lowerAll -> "USD"
            "eur" in lowerAll -> "EUR"
            else -> "TRY"
        }

        val installments = mutableListOf<ParsedLoanInstallment>()
        val now = System.currentTimeMillis()
        for (line in lines) {
            val lower = line.lowercase(trLocale)
            if (lower.contains("toplam")) continue
            val dMatch = dateRegex.find(line) ?: continue
            val amounts = trAmountRegex.findAll(line).map { parseFlexibleNumber(it.value) }.filter { it > 0.0 }.toList()
            if (amounts.isEmpty()) continue
            val numMatch = Regex("""^\s*(\d{1,3})\b""").find(line)
            val instNo = numMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (instNo == 0) continue

            val dueText = dMatch.value.replace('.', '/').replace('-', '/')
            val epoch = FinanceFormatters.parseInvoiceDateTimeEpoch(dueText, "12:00", now)
            val instAmount = amounts.first()
            val principalPart = amounts.getOrNull(1) ?: 0.0
            val interestPart = amounts.getOrNull(2) ?: 0.0
            val kkdfPart = amounts.getOrNull(3) ?: 0.0
            val bsmvPart = amounts.getOrNull(4) ?: 0.0
            val isPaid = lower.contains("ödendi") || lower.contains("odendi") || lower.contains("tahsil edildi") || lower.contains("kapandı")
            val number = instNo ?: (installments.size + 1)

            if (installments.none { it.number == number }) {
                installments += ParsedLoanInstallment(
                    number = number,
                    dueDateText = dueText,
                    dueDateEpoch = epoch,
                    amount = instAmount,
                    principalPart = principalPart,
                    interestPart = interestPart,
                    kkdfPart = kkdfPart,
                    bsmvPart = bsmvPart,
                    isPaid = isPaid
                )
            }
        }

        val sorted = installments.sortedBy { it.number }
        val principal = extractLabeledAmount(lines, listOf("kredi tutarı", "kredi tutari", "anapara", "kullandırılan"))
            ?: sorted.sumOf { it.principalPart }.takeIf { it > 0.0 }
            ?: 0.0
        val totalRepayment = extractLabeledAmount(lines, listOf("geri ödenecek", "toplam geri ödeme", "toplam ödeme", "genel toplam"))
            ?: sorted.sumOf { it.amount }.takeIf { it > 0.0 }
            ?: principal
        val monthlyRate = extractRate(lines, listOf("aylık faiz", "aylik faiz", "faiz oranı"))
        val annualRate = extractRate(lines, listOf("yıllık faiz", "yillik faiz"))
        val effectiveRate = extractRate(lines, listOf("efektif", "yıllık maliyet", "yillik maliyet"))

        val instAmount = sorted.firstOrNull()?.amount
            ?: extractLabeledAmount(lines, listOf("taksit tutarı", "taksit tutari", "aylık taksit"))
            ?: 0.0
        val instCount = sorted.size.takeIf { it > 0 }
            ?: Regex("""(?i)(?:vade|taksit\s*sayısı|taksit\s*sayisi)\s*[:#.]?\s*(\d{1,3})""").find(combined)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: 0

        if (sorted.isEmpty() && instAmount <= 0.0 && principal <= 0.0) {
            return Result.failure(IllegalStateException("Belgede çevrimdışı ayrıştırılabilir kredi taksit tablosu bulunamadı."))
        }

        return Result.success(
            ParsedLoanPlanResult(
                bankName = bankName,
                title = title,
                currency = currency,
                principalAmount = if (principal > 0.0) principal else totalRepayment,
                totalRepayment = if (totalRepayment > 0.0) totalRepayment else (instAmount * instCount.coerceAtLeast(1)),
                interestRate = monthlyRate,
                annualInterestRate = annualRate,
                effectiveAnnualRate = effectiveRate,
                installmentCount = instCount.coerceAtLeast(1),
                installmentAmount = instAmount,
                startDateEpoch = sorted.firstOrNull()?.dueDateEpoch ?: now,
                endDateEpoch = sorted.lastOrNull()?.dueDateEpoch,
                installments = sorted
            )
        )
    }

    suspend fun parseSalaryHistoryOffline(
        rawText: String,
        bitmaps: List<Bitmap>
    ): Result<List<ParsedSalaryImportEntry>> {
        val ocrText = if (bitmaps.isNotEmpty()) recognizeTextFromBitmaps(bitmaps) else ""
        val combined = listOf(rawText.trim(), ocrText.trim()).filter { it.isNotBlank() }.joinToString("\n")
        if (combined.isBlank()) {
            return Result.failure(IllegalStateException("Maaş tablosu içeriği boş."))
        }

        val lines = combined.lines().map { it.trim() }.filter { it.isNotBlank() }
        val entries = mutableListOf<ParsedSalaryImportEntry>()
        val now = System.currentTimeMillis()
        val ymRegex = Regex("""\b(20\d{2})[/.-](0?[1-9]|1[0-2])\b""")
        val myRegex = Regex("""\b(0?[1-9]|1[0-2])[/.-](20\d{2})\b""")
        val trMonthYearRegex = Regex("""(?i)\b(${trMonthMap.keys.joinToString("|")})\s+(20\d{2})\b""")
        val yearMonthTrRegex = Regex("""(?i)\b(20\d{2})\s+(${trMonthMap.keys.joinToString("|")})\b""")

        for (line in lines) {
            val lower = line.lowercase(trLocale)
            if (lower.contains("toplam") || lower.contains("ortalama")) continue
            val amount = trAmountRegex.findAll(line)
                .map { parseFlexibleNumber(it.value) }
                .filter { it in 500.0..5_000_000.0 }
                .lastOrNull() ?: continue

            val (day, month, year) = when {
                dateRegex.containsMatchIn(line) -> {
                    val m = dateRegex.find(line)!!
                    Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
                }
                ymRegex.containsMatchIn(line) -> {
                    val m = ymRegex.find(line)!!
                    Triple(1, m.groupValues[2].toInt(), m.groupValues[1].toInt())
                }
                myRegex.containsMatchIn(line) -> {
                    val m = myRegex.find(line)!!
                    Triple(1, m.groupValues[1].toInt(), m.groupValues[2].toInt())
                }
                trMonthYearRegex.containsMatchIn(line) -> {
                    val m = trMonthYearRegex.find(line)!!
                    val mo = trMonthMap[m.groupValues[1].lowercase(trLocale)] ?: continue
                    Triple(1, mo, m.groupValues[2].toInt())
                }
                yearMonthTrRegex.containsMatchIn(line) -> {
                    val m = yearMonthTrRegex.find(line)!!
                    val mo = trMonthMap[m.groupValues[2].lowercase(trLocale)] ?: continue
                    Triple(1, mo, m.groupValues[1].toInt())
                }
                else -> continue
            }

            if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) continue
            val dateText = "%02d/%02d/%04d".format(day, month, year)
            val epoch = FinanceFormatters.parseInvoiceDateTimeEpoch(dateText, "12:00", now)
            val monthName = monthNameTr(month)
            val label = "$monthName $year"
            entries += ParsedSalaryImportEntry(
                periodLabel = label,
                amountTry = amount,
                effectiveDateText = dateText,
                effectiveDateEpoch = epoch
            )
        }

        val distinctSorted = entries.distinctBy { "${it.effectiveDateText}|${"%.2f".format(it.amountTry)}" }
            .sortedBy { it.effectiveDateEpoch }
        return if (distinctSorted.isEmpty()) {
            Result.failure(IllegalStateException("Belgede çevrimdışı ayrıştırılabilir maaş/zam satırı bulunamadı."))
        } else {
            Result.success(distinctSorted)
        }
    }

    private fun extractMerchant(lines: List<String>, sourceHint: String): String {
        val skipRegex = Regex(
            """(?i)(e-arşiv|e-arsiv|e-fatura|fatura|tarih|saat|vkn|tckn|vergi|mersis|fiş\s*no|fis\s*no|belge\s*no|ettn|toplam|kdv|nakit|kredi kartı|mah\.|cad\.|sok\.|no:|tel:)"""
        )
        for (line in lines.take(10)) {
            if (line.length < 3 || line.length > 60) continue
            if (skipRegex.containsMatchIn(line)) continue
            if (line.count { it.isLetter() } < 3) continue
            if (dateRegex.containsMatchIn(line) || trAmountRegex.containsMatchIn(line)) continue
            return line.trim()
        }
        return sourceHint
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .take(48)
            .ifBlank { "Fiş / Fatura" }
    }

    private fun guessCategory(lowerText: String, customCategories: List<String>): String {
        for (custom in customCategories) {
            if (custom.length >= 3 && lowerText.contains(custom.lowercase(trLocale))) return custom
        }
        for ((category, keywords) in categoryKeywords) {
            if (keywords.any { kw -> lowerText.contains(kw) }) return category
        }
        return "Market"
    }

    private data class VatTableSummary(
        val matrahSum: Double,
        val vatSum: Double,
        val totalWithVatSum: Double,
        val matrahValues: Set<Double>
    )

    private fun normalizeTrForMatch(raw: String): String {
        return raw.lowercase(trLocale)
            .replace('ö', 'o')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ç', 'c')
            .replace('ğ', 'g')
            .replace('ı', 'i')
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private val summaryVatLabelRegex = Regex(
        """(?<![a-z0-9])(?:t[o0]p[\s.:/\-]*k[\s.:/\-]*d[\s.:/\-]*[vywu]|t[o0]p[\s.:/\-]*k[\s.:/\-]*[o0][\s.:/\-]*[vywu]|t[o0]p[\s.:/\-]*k[\s.:/\-]*d(?![a-z])|op[\s.:/\-]*kdv|t[o0]plam[\s.:/\-]*kdv|kdv[\s.:/\-]*toplam|hesaplanan[\s.:/\-]*kdv|t\.[\s]*kdv)(?![a-z])"""
    )
    private val totalLabelRegex = Regex(
        """(?<![a-z0-9])(?:t[o0]p[l1i]am|t[o0]p:|total|odenecek)(?![a-z])"""
    )

    private fun isSummaryVatLabel(text: String): Boolean =
        summaryVatLabelRegex.containsMatchIn(normalizeTrForMatch(text))

    private fun isTotalLabel(text: String): Boolean =
        totalLabelRegex.containsMatchIn(normalizeTrForMatch(text))

    private fun isAmountOnlyLine(text: String): Boolean {
        val stripped = text
            .replace(Regex("""(?i)\b(?:tl|try)\b"""), "")
            .replace(Regex("""[₺*×xX•·+\s.,\d\-−:/]"""), "")
        return stripped.isEmpty() && findPositiveAmounts(text).isNotEmpty()
    }

    private fun normalizeSpacedDecimals(text: String): String {
        // Protect dd.mm.yyyy / dd/mm/yyyy dates from being collapsed
        val datePlaceholder = Regex("""\b\d{1,2}\s*[./-]\s*\d{1,2}\s*[./-]\s*\d{4}\b""")
        val protected = datePlaceholder.replace(text) { " " }
        // Collapse OCR spaces inside monetary decimals like "*9, 71" or "*9 ,71" or "*949 . 14"
        return protected.replace(Regex("""(\d)\s*([.,])\s*(\d{2})(?!\d|\s*[./-]\s*\d)"""), "$1$2$3")
    }

    private fun parseCurrencyNumber(intOrGrouped: String, fracPart: String): Double {
        val cleanedInt = intOrGrouped.replace(" ", "").trim()
        if (cleanedInt.isBlank()) return 0.0
        val normalized = when {
            fracPart.isNotBlank() -> "${cleanedInt.replace(".", "").replace(",", "")}.$fracPart"
            Regex("""^\d{1,3}(?:\.\d{3})+$""").matches(cleanedInt) -> cleanedInt.replace(".", "")
            Regex("""^\d{1,3}(?:,\d{3})+$""").matches(cleanedInt) -> cleanedInt.replace(",", "")
            else -> cleanedInt.replace(",", ".")
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    }

    /**
     * Extracts positive monetary amounts while explicitly ignoring negative discount values
     * such as "*-130,00" or "-130.00". Also supports explicit currency-tagged integer or
     * single-decimal utility bill values (e.g. "471 TL", "312.9 TL", "1.250 ₺") and OCR spaces.
     */
    private fun findPositiveAmounts(text: String): List<Double> {
        val normalized = normalizeSpacedDecimals(text)
        data class Found(val start: Int, val end: Int, val value: Double)
        val results = mutableListOf<Found>()

        fun isNegativeBefore(startIdx: Int): Boolean {
            var idx = startIdx - 1
            while (idx >= 0 && normalized[idx] == ' ') idx--
            return idx >= 0 && (normalized[idx] == '-' || normalized[idx] == '−')
        }

        trAmountRegex.findAll(normalized).forEach { m ->
            if (isNegativeBefore(m.range.first)) return@forEach
            val v = parseFlexibleNumber(m.value)
            if (v > 0.0) results += Found(m.range.first, m.range.last, v)
        }

        currencyAmountRegex.findAll(normalized).forEach { m ->
            val overlaps = results.any { m.range.first <= it.end && m.range.last >= it.start }
            if (overlaps || isNegativeBefore(m.range.first)) return@forEach
            val v = parseCurrencyNumber(m.groupValues[1], m.groupValues[2])
            if (v > 0.0) results += Found(m.range.first, m.range.last, v)
        }

        return results.sortedBy { it.start }.map { it.value }
    }

    /**
     * Parses Turkish multi-rate VAT breakdown tables printed on e-Arşiv / market receipts, e.g.:
     *   KDV   MATRAH    KDV TUTAR    KDV DAHIL
     *   %1.   595.80        *5.96      *601.76
     *   %20   109.17       *21.83      *131.00
     * Validates each row mathematically: abs((matrah + kdv) - dahil) <= 0.15.
     */
    private fun extractVatTableSummary(lines: List<String>): VatTableSummary? {
        val percentTokenRegex = Regex("""(?:%\s*(\d{1,2})\.?|(\d{1,2})\.?\s*%)""")
        val validRates = setOf(0, 1, 8, 10, 18, 20)
        val rowsByRate = linkedMapOf<Int, Triple<Double, Double, Double>>()

        var tableStartIdx = lines.indexOfFirst { line ->
            val n = normalizeTrForMatch(line)
            "matrah" in n && ("kdv" in n || "dahil" in n || "tutar" in n)
        }
        val searchRange = if (tableStartIdx >= 0) {
            (tableStartIdx + 1) until minOf(tableStartIdx + 10, lines.size)
        } else {
            lines.indices
        }

        for (i in searchRange) {
            val line = lines[i]
            val n = normalizeTrForMatch(line)
            if ("indirim" in n || "iskonto" in n || "odenecek" in n || "kredi kart" in n) continue
            val pctMatch = percentTokenRegex.find(line) ?: continue
            val rateInt = (pctMatch.groupValues[1].ifBlank { pctMatch.groupValues[2] }).toIntOrNull() ?: continue
            if (rateInt !in validRates) continue
            val cleaned = line.substring(pctMatch.range.last + 1)
            val amts = findPositiveAmounts(cleaned)
            if (amts.size >= 3) {
                val matrah = amts[amts.size - 3]
                val vat = amts[amts.size - 2]
                val dahil = amts[amts.size - 1]
                if (matrah > 0.0 && dahil >= matrah && abs((matrah + vat) - dahil) <= 0.15) {
                    val expectedVat = matrah * (rateInt / 100.0)
                    if (rateInt == 0 || abs(vat - expectedVat) <= maxOf(0.50, expectedVat * 0.15)) {
                        rowsByRate[rateInt] = Triple(matrah, vat, dahil)
                    }
                }
            } else if (amts.size == 2 && tableStartIdx >= 0) {
                // Two-column table variant: MATRAH and KDV TUTAR
                val a = amts[0]
                val b = amts[1]
                val expectedVat = a * (rateInt / 100.0)
                if (rateInt > 0 && abs(b - expectedVat) <= maxOf(0.50, expectedVat * 0.15)) {
                    rowsByRate[rateInt] = Triple(a, b, a + b)
                }
            }
        }

        if (rowsByRate.isEmpty()) return null
        val matrahSum = rowsByRate.values.sumOf { it.first }
        val vatSum = rowsByRate.values.sumOf { it.second }
        val dahilSum = rowsByRate.values.sumOf { it.third }
        return VatTableSummary(
            matrahSum = Math.round(matrahSum * 100.0) / 100.0,
            vatSum = Math.round(vatSum * 100.0) / 100.0,
            totalWithVatSum = Math.round(dahilSum * 100.0) / 100.0,
            matrahValues = rowsByRate.values.map { Math.round(it.first * 100.0) / 100.0 }.toSet()
        )
    }

    private fun isExcludedTotalLine(normalized: String): Boolean {
        return normalized.contains("ara toplam") ||
            summaryVatLabelRegex.containsMatchIn(normalized) ||
            normalized.contains("topkdv") ||
            normalized.contains("top kdv") ||
            normalized.contains("topkdy") ||
            normalized.contains("toplam kdv") ||
            normalized.contains("kdv toplam") ||
            normalized.contains("hesaplanan kdv") ||
            normalized.contains("su kdv") ||
            normalized.contains("atik su kdv") ||
            normalized.contains("kdv(%") ||
            normalized.contains("kdv (%") ||
            normalized.contains("indirim") ||
            normalized.contains("iskonto") ||
            normalized.contains("matrah") ||
            normalized.contains("para ustu") ||
            normalized.contains("nakit ustu") ||
            normalized.contains("gecmis donem") ||
            normalized.contains("teminat bedeli") ||
            normalized.contains("birim fiyat") ||
            normalized.contains("puan") ||
            normalized.contains("hediye") ||
            normalized.contains("kazanc") ||
            normalized.contains("kdv tutar")
    }

    private fun isLabelOnlySummaryLine(normalized: String): Boolean {
        return summaryVatLabelRegex.containsMatchIn(normalized) ||
            normalized.contains("topkdv") ||
            normalized.contains("top kdv") ||
            totalLabelRegex.containsMatchIn(normalized) ||
            normalized.contains("toplam") ||
            normalized.contains("odenecek")
    }

    private fun extractTotalAmount(lines: List<String>, vatTable: VatTableSummary?): Double {
        val payableKeys = listOf(
            "odenecek kdv dahil tutar",
            "odenecek kdv dahil",
            "kdv dahil odenecek",
            "toplam odenecek tutar",
            "toplam odenecek",
            "odenecek tutar",
            "odenecek toplam",
            "son odenecek",
            "genel toplam",
            "odenecek"
        )
        val periodTotalKeys = listOf(
            "kdv dahil toplam",
            "kdv dahil tutar",
            "fatura toplam tutari",
            "fatura tutari",
            "donem tutari",
            "toplam tutar",
            "satis toplami"
        )
        val exactTotalKeys = listOf("toplam", "t0plam", "topiam", "top1am", "top:", "total")
        val paymentConfirmKeys = listOf(
            "banka kredi kart", "kredi kart ent", "kredi karti", "kredi kart",
            "nakit odenen", "kart satis", "pos satis"
        )

        fun pickAmountNear(lineIdx: Int): Double? {
            // Handle tilted receipts where TOPKDV label is on the line immediately above TOPLAM
            val lineNorm = normalizeTrForMatch(lines[lineIdx])
            val isMultiColHeader = ("son odeme" in lineNorm || "tarih" in lineNorm) && "odenecek" in lineNorm
            val prevLine = lines.getOrNull(lineIdx - 1)
            val prevIsLabelOnlyVat = prevLine != null &&
                findPositiveAmounts(prevLine).isEmpty() &&
                isSummaryVatLabel(prevLine)
            val sameLineAmt = findPositiveAmounts(lines[lineIdx])
                .filter { it in 0.01..10_000_000.0 }
                .let { if (isMultiColHeader) it.firstOrNull() else it.lastOrNull() }
            if (sameLineAmt != null) {
                if (prevIsLabelOnlyVat) {
                    // Right-column shifted down: "TOPKDV" / "TOPLAM *14,32" / "*418,50"
                    val nextAmtOnly = lines.getOrNull(lineIdx + 1)
                        ?.takeIf(::isAmountOnlyLine)
                        ?.let(::findPositiveAmounts)
                        ?.filter { it in 0.01..10_000_000.0 }
                        ?.maxOrNull()
                    if (nextAmtOnly != null && nextAmtOnly > sameLineAmt) {
                        return nextAmtOnly
                    }
                }
                return sameLineAmt
            }
            for (offset in 1..2) {
                val nextIdx = lineIdx + offset
                val nextLine = lines.getOrNull(nextIdx) ?: break
                val nextNorm = normalizeTrForMatch(nextLine)
                if (isExcludedTotalLine(nextNorm) && findPositiveAmounts(nextLine).isEmpty()) continue
                val amts = findPositiveAmounts(nextLine).filter { it in 0.01..10_000_000.0 }
                if (amts.isNotEmpty()) {
                    if (prevIsLabelOnlyVat && offset == 1 && amts.size == 1 && lines.getOrNull(lineIdx + 2)?.let(::findPositiveAmounts)?.isNotEmpty() == true) {
                        // First amount belongs to the preceding label-only TOPKDV row; continue to TOPLAM's amount
                        continue
                    }
                    return when {
                        prevIsLabelOnlyVat -> amts.maxOrNull()
                        isMultiColHeader -> amts.firstOrNull()
                        else -> amts.lastOrNull()
                    }
                }
            }
            return null
        }

        fun searchByKeys(keys: List<String>, skipIfContainsMatrahOnly: Boolean = true): Double? {
            for (i in lines.indices.reversed()) {
                val n = normalizeTrForMatch(lines[i])
                if (skipIfContainsMatrahOnly && isExcludedTotalLine(n)) {
                    // Handle merged single-line "TOPKDV *9,71 TOPLAM *949,14" (or reversed)
                    if (summaryVatLabelRegex.containsMatchIn(n) && keys.any { it in n } && !("indirim" in n || "matrah" in n || "ara toplam" in n)) {
                        val afterTotal = Regex("""(?:t[o0]p[l1i]am|odenecek|total)\s*[:\-]?\s*([^a-z]{1,24})""").find(n)?.groupValues?.getOrNull(1)
                        val mergedAmt = afterTotal?.let(::findPositiveAmounts)?.filter { it in 0.01..10_000_000.0 }?.lastOrNull()
                            ?: findPositiveAmounts(lines[i]).filter { it in 0.01..10_000_000.0 }.maxOrNull()
                        if (mergedAmt != null) return mergedAmt
                    }
                    continue
                }
                if (keys.any { it in n }) {
                    // Avoid matching item line like "20 TL Uzerine Indirim"
                    if ("uzerine" in n || "x " in n || "adet" in n || "kg" in n) continue
                    val amt = pickAmountNear(i)
                    if (amt != null) return amt
                }
            }
            return null
        }

        // Cross-check payment confirmation amounts (e.g., "Banka Kredi Kartı (1) *732.76", "Kredi Kart Ent *949,14")
        val paymentAmounts = buildList {
            for (i in lines.indices) {
                val n = normalizeTrForMatch(lines[i])
                if (paymentConfirmKeys.any { it in n }) {
                    findPositiveAmounts(lines[i]).filter { it in 0.01..10_000_000.0 }.lastOrNull()?.let(::add)
                }
            }
        }

        val candidate = searchByKeys(payableKeys)
            ?: searchByKeys(periodTotalKeys)
            ?: searchByKeys(exactTotalKeys)
            ?: paymentAmounts.lastOrNull()
            ?: vatTable?.totalWithVatSum
            ?: searchByKeys(listOf("tutar"))

        if (candidate != null) {
            // Safeguard: never return a VAT-excluded MATRAH row value (like BİM's 595.80) when the VAT table proves a higher grand total (732.76)
            if (vatTable != null && vatTable.totalWithVatSum > 0.0) {
                val roundedCand = Math.round(candidate * 100.0) / 100.0
                val isMatrahTrap = vatTable.matrahValues.any { abs(it - roundedCand) <= 0.05 } ||
                    abs(vatTable.matrahSum - roundedCand) <= 0.05
                if (isMatrahTrap || candidate < vatTable.totalWithVatSum * 0.5) {
                    return vatTable.totalWithVatSum
                }
            }
            // Safeguard: if a confirmed card/cash payment matches the VAT table total, trust it
            if (paymentAmounts.isNotEmpty()) {
                val matchingPayment = paymentAmounts.firstOrNull { pay ->
                    vatTable != null && abs(pay - vatTable.totalWithVatSum) <= 0.05
                }
                if (matchingPayment != null && abs(candidate - matchingPayment) > 0.05) {
                    return matchingPayment
                }
            }
            return candidate
        }

        // Fallback: largest plausible monetary amount in non-metadata lines
        return lines.flatMap { line ->
            val l = normalizeTrForMatch(line)
            if (l.contains("vkn") || l.contains("tckn") || l.contains("tel") || l.contains("barkod") || l.contains("indirim") || l.contains("iskonto")) {
                emptyList()
            } else {
                findPositiveAmounts(line)
            }
        }.filter { it in 0.01..1_000_000.0 }.maxOrNull() ?: 0.0
    }

    data class ExplicitVatHint(
        val totalAmount: Double,
        val vatAmount: Double,
        val effectiveRate: Double,
        val lineItems: List<ReceiptLineItem> = emptyList(),
        val cardLast4: String = ""
    )

    /**
     * Runs fast on-device OCR to extract an explicit TOPKDV / TOPLAM KDV summary amount
     * (or validated VAT table total), line items, and masked card last 4 for cross-checking online scans.
     */
    suspend fun extractSummaryVatHintFromBitmaps(bitmaps: List<Bitmap>): ExplicitVatHint? {
        if (bitmaps.isEmpty()) return null
        val text = runCatching { recognizeTextFromBitmaps(bitmaps) }.getOrNull().orEmpty()
        if (text.isBlank()) return null
        return extractExplicitSummaryVatHint(text)
    }

    fun extractExplicitSummaryVatHint(rawText: String): ExplicitVatHint? {
        val lines = rawText.replace("\r", "").lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val vatTable = extractVatTableSummary(lines)
        val totalAmount = extractTotalAmount(lines, vatTable)
        val cardLast4 = extractCardLast4(lines, rawText)
        if (totalAmount <= 0.0) {
            return if (cardLast4.length == 4) ExplicitVatHint(
                totalAmount = 0.0,
                vatAmount = 0.0,
                effectiveRate = 0.0,
                cardLast4 = cardLast4
            ) else null
        }
        val result = extractVatDetailed(lines, totalAmount, vatTable)
        val items = extractLineItems(lines, totalAmount)
        if (!result.fromExplicitSummary || result.vatAmount <= 0.0 || result.vatAmount >= totalAmount) {
            return if (items.isNotEmpty() || cardLast4.length == 4) ExplicitVatHint(
                totalAmount = Math.round(totalAmount * 100.0) / 100.0,
                vatAmount = 0.0,
                effectiveRate = 0.0,
                lineItems = items,
                cardLast4 = cardLast4
            ) else null
        }
        return ExplicitVatHint(
            totalAmount = Math.round(totalAmount * 100.0) / 100.0,
            vatAmount = result.vatAmount,
            effectiveRate = result.vatRate,
            lineItems = items,
            cardLast4 = cardLast4
        )
    }

    /**
     * Extracts the last 4 digits of a masked payment card number from Turkish receipts / POS slips.
     * Priority 1: Directly on or within 1–3 lines below "SATIŞ" / "İADE" / "TEK POS" (Hakmar, ŞOK, Garanti BBVA, etc.).
     * Priority 2: Any masked PAN anywhere on the receipt (e.g., BİM's "I:... T:... 450634******1343").
     * Priority 3: Generic "KART NO ... 1234" fallback, skipping REF NO / ONAY KODU / TERMINAL ID / MERSIS lines.
     */
    fun extractCardLast4(lines: List<String>, fullText: String = ""): String {
        // 1. Check "SATIŞ" / "İADE" / "TEK POS" anchor lines and up to 3 lines immediately underneath
        for (i in lines.indices) {
            if (!satisAnchorRegex.containsMatchIn(lines[i])) continue
            val end = minOf(lines.lastIndex, i + 3)
            for (j in i..end) {
                val candidateLine = lines[j]
                if (j > i && nonCardLineRegex.containsMatchIn(candidateLine)) break
                val match = maskedPanRegex.find(candidateLine)
                    ?: cardLast4Regex.find(candidateLine)
                    ?: satisGapPanRegex.find(candidateLine)
                val digits = match?.groupValues?.getOrNull(1).orEmpty()
                if (digits.length == 4) return digits
            }
        }

        // 2. Scan all non-metadata lines for masked PAN (e.g., #479620******8217 or 45063480****1343)
        for (line in lines) {
            val isTekPos = line.contains("TEK POS", ignoreCase = true)
            if (!isTekPos && nonCardLineRegex.containsMatchIn(line)) continue
            val match = maskedPanRegex.find(line) ?: cardLast4Regex.find(line)
            val digits = match?.groupValues?.getOrNull(1).orEmpty()
            if (digits.length == 4) return digits
        }

        // 3. Fallback on full text only if masked format or explicit "kart no" label exists
        val source = fullText.ifBlank { lines.joinToString("\n") }
        maskedPanRegex.find(source)?.groupValues?.getOrNull(1)?.takeIf { it.length == 4 }?.let { return it }
        cardLast4Regex.find(source)?.groupValues?.getOrNull(1)?.takeIf { it.length == 4 }?.let { return it }
        for (line in lines) {
            if (nonCardLineRegex.containsMatchIn(line)) continue
            Regex("""(?i)kart\s*(?:no|numaras[ıiİ]|son\s*4)?[^0-9]{0,12}(\d{4})(?!\d)""")
                .find(line)?.groupValues?.getOrNull(1)
                ?.takeIf { it.length == 4 && it !in setOf("2024", "2025", "2026", "2027", "2028") }
                ?.let { return it }
        }
        return ""
    }

    suspend fun extractLineItemsFromBitmaps(bitmaps: List<Bitmap>, totalAmount: Double): List<ReceiptLineItem> {
        if (bitmaps.isEmpty()) return emptyList()
        val text = runCatching { recognizeTextFromBitmaps(bitmaps) }.getOrNull().orEmpty()
        if (text.isBlank()) return emptyList()
        return extractLineItemsFromText(text, totalAmount)
    }

    fun extractLineItemsFromText(rawText: String, totalAmount: Double): List<ReceiptLineItem> {
        val lines = rawText.replace("\r", "").lines().map { it.trim() }.filter { it.isNotBlank() }
        return extractLineItems(lines, totalAmount)
    }

    private fun extractUtilityLineItems(
        lines: List<String>,
        totalAmount: Double,
        category: String
    ): List<ReceiptLineItem> {
        val chargeKeywords = listOf(
            "su bedeli", "atik su bedeli", "ctv", "enerji tuketim", "dagitim bedeli",
            "dogalgaz tuketim", "tuketim bedeli", "aktif enerji", "sistem kullanim",
            "abonelik ucreti", "paket ucreti", "tarife ucreti", "hizmet bedeli",
            "belediye tuketim", "btv", "otv", "oiv", "trt payi", "enerji fonu",
            "insani su hakki", "devlet destegi", "hazine destegi", "on kusurat",
            "bakim bedeli", "ek hizmet", "modem kira", "cihaz taksit"
        )
        val skipKeywords = listOf(
            "birim fiyat", "gecmis donem", "teminat bedeli", "donem tutari",
            "odenecek tutar", "fatura tutari", "genel toplam", "su kdv",
            "atik su kdv", "kdv(%", "kdv (%", "kdv tutar", "hesaplanan kdv",
            "toplam kdv", "topkdv", "sayac", "ilk okuma", "son okuma"
        )
        val items = mutableListOf<ReceiptLineItem>()
        val seenKeys = mutableSetOf<String>()
        for (rawLine in lines) {
            val line = rawLine.trim()
            val norm = normalizeTrForMatch(line)
            if (skipKeywords.any { it in norm }) continue
            val matchedKw = chargeKeywords.firstOrNull { kw -> norm.contains(kw) } ?: continue
            val normLine = normalizeSpacedDecimals(line)
            val currMatch = currencyAmountRegex.find(normLine)
            val decMatch = if (currMatch == null) trAmountRegex.find(normLine) else null
            val matchRange = currMatch?.range ?: decMatch?.range
            val parsedAmt = when {
                currMatch != null -> {
                    var k = currMatch.range.first - 1
                    while (k >= 0 && normLine[k] == ' ') k--
                    val neg = k >= 0 && (normLine[k] == '-' || normLine[k] == '−')
                    val v = parseCurrencyNumber(currMatch.groupValues[1], currMatch.groupValues[2])
                    if (neg) -v else v
                }
                decMatch != null -> {
                    var k = decMatch.range.first - 1
                    while (k >= 0 && normLine[k] == ' ') k--
                    val neg = k >= 0 && (normLine[k] == '-' || normLine[k] == '−')
                    val v = parseFlexibleNumber(decMatch.value)
                    if (neg) -v else v
                }
                else -> continue
            }
            if (abs(parsedAmt) <= 0.001) continue
            if (totalAmount > 0.0 && abs(parsedAmt) > totalAmount * 1.5) continue

            val isDiscount = parsedAmt < 0.0 ||
                "ind." in norm || "indirim" in norm || "destegi" in norm || "iade" in norm
            val signedTotal = if (isDiscount && parsedAmt > 0.0) -parsedAmt else parsedAmt
            val rawLabel = (matchRange?.let { normLine.substring(0, it.first) } ?: line)
                .replace(Regex("""\s{2,}.*$"""), "")
                .replace(Regex("""[:\-–—•·\s]+$"""), "")
                .trim()
            val cleanName = rawLabel.ifBlank { matchedKw.replaceFirstChar { it.titlecase(trLocale) } }.take(80)
            val dedupKey = "${normalizeTrForMatch(cleanName)}|${Math.round(signedTotal * 100.0)}"
            if (!seenKeys.add(dedupKey)) continue

            val itemVatRate = when {
                category == "Su" && "atik su" in norm -> 10.0
                category == "Su" && "su bedeli" in norm -> 1.0
                "ctv" in norm || "on kusurat" in norm || isDiscount -> 0.0
                else -> 0.0
            }
            val itemVatAmt = if (itemVatRate > 0.0 && signedTotal > 0.0) {
                Math.round((signedTotal * itemVatRate / (100.0 + itemVatRate)) * 100.0) / 100.0
            } else 0.0

            items += ReceiptLineItem(
                id = "li_u_${items.size + 1}_${cleanName.hashCode().toUInt()}",
                name = cleanName,
                quantity = 1.0,
                unit = if (isDiscount) "İndirim" else "Kalem",
                unitPrice = Math.round(signedTotal * 100.0) / 100.0,
                totalPrice = Math.round(signedTotal * 100.0) / 100.0,
                vatRate = itemVatRate,
                vatAmount = itemVatAmt
            )
        }
        return items.take(30)
    }

    /**
     * Parses itemized Turkish market receipt & e-Arşiv product rows along with their individual VAT rates.
     * Supports Hakmar & BİM layouts where the "qty unit x unitPrice" multiplier row appears immediately ABOVE the product line,
     * and Turkish utility bills (İSKİ, İGDAŞ, BEDAŞ, Enerjisa, etc.).
     */
    private fun extractLineItems(
        lines: List<String>,
        totalAmount: Double,
        isUtilityDoc: Boolean = false,
        category: String = ""
    ): List<ReceiptLineItem> {
        if (lines.isEmpty()) return emptyList()
        if (isUtilityDoc) {
            val utilItems = extractUtilityLineItems(lines, totalAmount, category)
            if (utilItems.isNotEmpty()) return utilItems
        }
        val validVatRates = setOf(0, 1, 8, 10, 18, 20)
        val qtyLineRegex = Regex(
            """^\s*(\d+(?:[.,]\d{1,3})?)\s*(kg|ad\.?|adet|lt|l|gr|g|pkt|paket)\s*[x×*]\s*(\d+(?:[.,]\d{1,3})?)(?:\s*(?:tl|try)[/\s]*(?:kg|ad|adet|lt|l|gr|g|pkt|paket)?)?""",
            RegexOption.IGNORE_CASE
        )
        val signedAmtRegex = Regex("""(?<!\d)([\-−]?)\s*(\d{1,3}(?:[.\s]\d{3})+,\d{2}|\d{1,3}(?:,\d{3})+\.\d{2}|\d+[.,]\d{2})(?!\d)""")
        val vatPctRegex = Regex("""(?:[Pp][Ee]\s*)?%\s*(\d{1,2})\.?|\b(\d{1,2})\.?\s*%""")
        val headerSkipRegex = Regex(
            """(?i)\b(v\.?d\.?m?|vkn|tckn|mersis|ettn|s[iı]ra\s*no|fi[şs]\s*no|fatura\s*no|tarih|saat|t[uü]ketici|e-?ar[şs]iv|e-?fatura|mah\.|cad\.|sok\.|bulv\.|tel:|fax:|www\.|http|magazacilik|a\.?[şs]\.?|ltd\.?)\b"""
        )
        val taxLineSkipRegex = Regex(
            """(?i)(?:^|\s)(?:su\s*kdv|at[ıi]k\s*su\s*kdv|kdv\s*\(|kdv\s*tutar|kdv\s*oran|hesaplanan\s*kdv|ge[çc]mi[şs]\s*d[öo]nem|teminat\s*bedel|d[öo]nem\s*tutar|[öo]denecek\s*tutar|birim\s*fiyat)"""
        )
        val footerStopRegex = Regex(
            """(?i)\b(kredi\s*kart|banka\s*kredi|nakit|para\s*[uü]st[uü]|indirim\s*toplam|iskonto\s*toplam|garanti|akbank|yap[iı]\s*kredi|i[şs]\s*bank|ziraat|onay\s*kodu|ref\.?\s*no|ek[uü]\s*no|z\s*no|kasa:|kasiyer|terminal\s*id|batch\s*no|pos:)\b"""
        )

        var pendingQty: Double? = null
        var pendingUnit: String? = null
        var pendingUnitPrice: Double? = null
        val items = mutableListOf<ReceiptLineItem>()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.length < 3) continue
            val norm = normalizeTrForMatch(line)

            // Stop at receipt summary / payment / VAT breakdown table footer
            if (isSummaryVatLabel(line) ||
                "odenecek kdv" in norm ||
                "genel toplam" in norm ||
                (norm.startsWith("toplam") && "tl" !in norm) ||
                ("matrah" in norm && "kdv" in norm) ||
                footerStopRegex.containsMatchIn(line)
            ) {
                if (items.isNotEmpty()) break
                pendingQty = null
                pendingUnit = null
                pendingUnitPrice = null
                continue
            }

            if (taxLineSkipRegex.containsMatchIn(line)) continue

            // Capture quantity/weight multiplier row (e.g., "0.690 KG x 39,95 TL/KG" or "2 ad X 1.00")
            val qMatch = qtyLineRegex.find(line)
            if (qMatch != null && !vatPctRegex.containsMatchIn(line)) {
                val qVal = parseFlexibleNumber(qMatch.groupValues[1])
                val unitRaw = qMatch.groupValues[2].lowercase(trLocale)
                val upVal = parseFlexibleNumber(qMatch.groupValues[3])
                if (qVal > 0.0 && upVal > 0.0) {
                    pendingQty = qVal
                    pendingUnit = when (unitRaw.trimEnd('.')) {
                        "kg" -> "kg"
                        "lt", "l" -> "lt"
                        "gr", "g" -> "g"
                        "pkt", "paket" -> "Paket"
                        else -> "Adet"
                    }
                    pendingUnitPrice = upVal
                    continue
                }
            }

            // Skip header / metadata / barcode lines
            if (headerSkipRegex.containsMatchIn(line)) continue
            if (dateRegex.containsMatchIn(line) || isoDateRegex.containsMatchIn(line)) continue
            if (line.count { it.isLetter() } < 2) continue

            // Extract VAT % token (e.g. "%1", "%1.", "%20", "PE%1")
            val pctMatch = vatPctRegex.find(line)
            val parsedVatInt = pctMatch?.let { (it.groupValues[1].ifBlank { it.groupValues[2] }).toIntOrNull() }
                ?.takeIf { it in validVatRates }
            if (parsedVatInt == null) {
                // Only accept non-% lines if they clearly look like a priced product line with pendingQty
                if (pendingQty == null) continue
            }

            // Extract line amount (last monetary value; preserves minus sign for discounts like "*-130,00")
            val collapsed = normalizeSpacedDecimals(line)
            val amtMatches = signedAmtRegex.findAll(collapsed).toList()
            val amtMatch = amtMatches.lastOrNull() ?: continue
            val rawSign = amtMatch.groupValues[1]
            val absVal = parseFlexibleNumber(amtMatch.groupValues[2])
            if (absVal <= 0.0) continue
            val isNegative = rawSign == "-" || rawSign == "−"
            val lineTotal = if (isNegative) -absVal else absVal

            if (!isNegative && totalAmount > 0.0 && lineTotal > totalAmount * 1.05) continue
            if (isNegative && totalAmount > 0.0 && absVal > totalAmount * 2.0) continue

            // Clean product name: remove trailing amount, asterisk, and VAT token
            val cutEnd = minOf(
                pctMatch?.range?.first ?: collapsed.length,
                amtMatch.range.first
            ).coerceIn(0, collapsed.length)
            var name = collapsed.substring(0, cutEnd)
                .replace(Regex("""[*•·\s]+$"""), "")
                .replace(Regex("""\s+(?:PE|KDV)\s*$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
            if (name.length < 2 || name.count { it.isLetter() } < 2) continue

            val qty = if (isNegative) 1.0 else (pendingQty ?: 1.0)
            val unit = if (isNegative) "İndirim" else (pendingUnit ?: "Adet")
            val unitPrice = if (!isNegative && pendingUnitPrice != null && pendingQty != null) {
                pendingUnitPrice
            } else {
                Math.round((lineTotal / qty) * 100.0) / 100.0
            }
            val vatRate = (parsedVatInt ?: 0).toDouble()
            val vatAmount = if (vatRate > 0.0) {
                Math.round((lineTotal * vatRate / (100.0 + vatRate)) * 100.0) / 100.0
            } else 0.0

            items += ReceiptLineItem(
                id = "li_${items.size + 1}_${name.hashCode().toUInt()}",
                name = name.take(100),
                quantity = Math.round(qty * 1000.0) / 1000.0,
                unit = unit,
                unitPrice = unitPrice,
                totalPrice = Math.round(lineTotal * 100.0) / 100.0,
                vatRate = vatRate,
                vatAmount = vatAmount
            )
            pendingQty = null
            pendingUnit = null
            pendingUnitPrice = null
        }

        return items.take(80)
    }

    private data class VatExtractionResult(
        val vatRate: Double,
        val vatAmount: Double,
        val fromExplicitSummary: Boolean
    )

    private fun extractVat(
        lines: List<String>,
        totalAmount: Double,
        vatTable: VatTableSummary?
    ): Pair<Double, Double> {
        val detailed = extractVatDetailed(lines, totalAmount, vatTable)
        return detailed.vatRate to detailed.vatAmount
    }

    private fun extractVatDetailed(
        lines: List<String>,
        totalAmount: Double,
        vatTable: VatTableSummary?
    ): VatExtractionResult {
        val standardRates = listOf(0.0, 1.0, 8.0, 10.0, 18.0, 20.0)
        val percentTokenRegex = Regex("""(?:%\s*(\d{1,2})(?:[.,]\d{1,2})?|(\d{1,2})(?:[.,]\d{1,2})?\s*%)""")
        val vatKeywordRegex = Regex("""(?i)(?:k\.?\s*d\.?\s*v\.?|t[o0]p[\s.:/\-]*k[\s.:/\-]*d[\s.:/\-]*[vywu]|t[o0]p[\s.:/\-]*k[\s.:/\-]*[o0][\s.:/\-]*[vywu]|t[o0]plam[\s.:/\-]*kdv|hesaplanan[\s.:/\-]*kdv|kdv[\s.:/\-]*tutar|kdv[\s.:/\-]*oran|kdv[\s.:/\-]*toplam|t\.[\s]*kdv)""")

        val explicitRates = mutableListOf<Double>()
        val vatSummaryRates = mutableListOf<Double>()
        val perRateVatAmounts = linkedMapOf<Double, Double>()
        var summaryVatAmount = 0.0
        var otherVatAmount = 0.0
        var sawExplicitZeroVat = false
        var sawAnyVatLine = false

        fun parsePlausibleVatAmount(text: String, preferFirst: Boolean = false): Double? {
            // Strip percentage tokens so "%1,00" or "%10,00" is never mistaken for a monetary VAT amount.
            val cleaned = percentTokenRegex.replace(text, " ")
            // Turkish max legal VAT is 20%, which is 20/120 = 16.67% of a VAT-inclusive total.
            val maxAllowed = if (totalAmount > 0.0) maxOf(totalAmount * 0.20, 0.50) else 1_000_000.0
            val currencyCandidates = currencyAmountRegex.findAll(normalizeSpacedDecimals(cleaned))
                .map { parseCurrencyNumber(it.groupValues[1], it.groupValues[2]) }
                .filter { it > 0.0 && (totalAmount <= 0.0 || (it <= maxAllowed && it < totalAmount)) }
                .toList()
            val candidates = if (currencyCandidates.isNotEmpty()) {
                currencyCandidates
            } else {
                findPositiveAmounts(cleaned)
                    .filter { totalAmount <= 0.0 || (it <= maxAllowed && it < totalAmount) }
            }
            val hasZero = Regex("""(?<![\d-])0[.,]00(?!\d)""").containsMatchIn(cleaned)
            val picked = if (preferFirst) candidates.firstOrNull() else candidates.lastOrNull()
            return picked ?: if (hasZero) 0.0 else null
        }

        fun extractSummaryVatFromLine(line: String, normalized: String): Double? {
            // If both TOPKDV and TOPLAM merged onto one line, prefer the amount right after the TOPKDV token.
            if (isTotalLabel(normalized) && !normalized.contains("toplam kdv") && !normalized.contains("kdv toplam")) {
                val vatLabelMatch = summaryVatLabelRegex.find(normalized)
                if (vatLabelMatch != null) {
                    val afterVat = normalized.substring(vatLabelMatch.range.last + 1)
                    val cutBeforeTotal = totalLabelRegex.find(afterVat)?.let { afterVat.substring(0, it.range.first) } ?: afterVat
                    parsePlausibleVatAmount(cutBeforeTotal, preferFirst = true)?.let { return it }
                    parsePlausibleVatAmount(normalized, preferFirst = true)?.let { return it }
                }
            }
            return parsePlausibleVatAmount(line)
        }

        fun extractRatesFromLine(line: String, isVatLine: Boolean): List<Double> {
            val found = mutableListOf<Double>()
            percentTokenRegex.findAll(line).forEach { m ->
                val rawRate = (m.groupValues[1].ifBlank { m.groupValues[2] }).toDoubleOrNull() ?: return@forEach
                if (rawRate in standardRates) {
                    explicitRates += rawRate
                    if (isVatLine) vatSummaryRates += rawRate
                    found += rawRate
                }
            }
            if (isVatLine && found.isEmpty()) {
                Regex("""(?i)kdv\s*(?:oran[ıi]?|%)?\s*[:#]?\s*(0|1|8|10|18|20)\b""").find(line)
                    ?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let { r ->
                        if (r in standardRates) {
                            explicitRates += r
                            vatSummaryRates += r
                            found += r
                        }
                    }
            }
            return found
        }

        for (i in lines.indices) {
            val line = lines[i]
            val n = normalizeTrForMatch(line)
            val isSummaryVat = isSummaryVatLabel(line)
            val isVatLine = isSummaryVat || vatKeywordRegex.containsMatchIn(line)
            val isHeaderTableLine = "matrah" in n && "kdv" in n
            val isPayableLine = "odenecek" in n && "kdv dahil" in n
            val isDiscountLine = "indirim" in n || "iskonto" in n

            val lineRates = if (!isHeaderTableLine && !isDiscountLine) {
                extractRatesFromLine(line, isVatLine)
            } else emptyList()

            if (!isVatLine || isHeaderTableLine || isPayableLine || isDiscountLine) continue
            sawAnyVatLine = true
            if ("matrah" in n && !isSummaryVat) continue

            var amt = if (isSummaryVat) {
                extractSummaryVatFromLine(line, n)
            } else {
                parsePlausibleVatAmount(line)
            }
            if (amt == null && isSummaryVat) {
                // Handle tilted/split receipts where "TOPKDV" and "*9,71" land on separate rows.
                // 1. Forward search: i+1..i+3 (covers "TOPKDV / *9,71", "TOPKDV / TOPLAM *9,71 / *949,14",
                //    and "TOPKDV / TOPLAM / *9,71 / *949,14").
                for (offset in 1..3) {
                    val nextLine = lines.getOrNull(i + offset) ?: break
                    val nextNorm = normalizeTrForMatch(nextLine)
                    if ("nakit" in nextNorm || "kart" in nextNorm || "indirim" in nextNorm || "iskonto" in nextNorm || "poset" in nextNorm) break
                    if (findPositiveAmounts(nextLine).isEmpty()) continue
                    if (isTotalLabel(nextNorm)) {
                        // Right-column shifted down: "TOPKDV" followed by "TOPLAM *9,71"
                        parsePlausibleVatAmount(nextLine, preferFirst = true)?.let {
                            amt = it
                        }
                        if (amt != null) break
                    } else if (!isLabelOnlySummaryLine(nextNorm)) {
                        parsePlausibleVatAmount(nextLine, preferFirst = true)?.let {
                            amt = it
                        }
                        if (amt != null) break
                    }
                }
                // 2. Reverse-tilt fallback: ONLY inspect pure amount-only rows directly above TOPKDV
                //    (so product lines like "POŞET BASKILI ADET %20 *2,00" are never misread as TOPKDV).
                if (amt == null) {
                    val prevCandidates = (1..2).mapNotNull { offset ->
                        val prevLine = lines.getOrNull(i - offset) ?: return@mapNotNull null
                        if (!isAmountOnlyLine(prevLine)) return@mapNotNull null
                        parsePlausibleVatAmount(prevLine, preferFirst = true)
                    }
                    amt = prevCandidates.firstOrNull { it > 0.0 } ?: prevCandidates.firstOrNull()
                }
            }
            if (amt != null) {
                if (amt == 0.0) {
                    sawExplicitZeroVat = true
                } else if (isSummaryVat) {
                    summaryVatAmount = maxOf(summaryVatAmount, amt)
                } else {
                    otherVatAmount = maxOf(otherVatAmount, amt)
                    if (lineRates.size == 1) {
                        val r = lineRates.first()
                        perRateVatAmounts[r] = maxOf(perRateVatAmounts[r] ?: 0.0, amt)
                    }
                }
            }
        }

        // Cross-check with mathematically validated KDV MATRAH / KDV TUTAR / KDV DAHIL table (e.g., BİM: 5.96 + 21.83 = 27.79)
        val tableVatAmount = vatTable?.vatSum?.takeIf { it > 0.0 && (totalAmount <= 0.0 || it < totalAmount * 0.28) } ?: 0.0

        val summedPerRateVat = if (perRateVatAmounts.size >= 2) {
            val s = perRateVatAmounts.values.sum()
            if (totalAmount <= 0.0 || s <= maxOf(totalAmount * 0.20, 0.50)) s else 0.0
        } else {
            0.0
        }

        val resolvedVatAmount = when {
            tableVatAmount > 0.0 && (summaryVatAmount <= 0.0 || abs(summaryVatAmount - tableVatAmount) <= 0.05) -> tableVatAmount
            summaryVatAmount > 0.0 -> summaryVatAmount
            tableVatAmount > 0.0 -> tableVatAmount
            summedPerRateVat > 0.0 -> summedPerRateVat
            else -> otherVatAmount
        }
        val fromExplicitSummary = (summaryVatAmount > 0.0 || tableVatAmount > 0.0 || summedPerRateVat > 0.0)
        val distinctRates = (if (vatSummaryRates.isNotEmpty()) vatSummaryRates else explicitRates).distinct()

        // Always derive exact effective VAT rate from total VAT paid and receipt total: TOPKDV / (TOPLAM - TOPKDV) * 100
        // Only snap to a standard integer rate when it is virtually exact (single-rate receipt, diff <= 0.005).
        val effectiveRate: Double? = if (resolvedVatAmount > 0.0 && totalAmount > resolvedVatAmount) {
            val netBase = totalAmount - resolvedVatAmount
            val rawPct = (resolvedVatAmount / netBase) * 100.0
            if (rawPct in 0.05..28.0) {
                val exactSnap = standardRates.firstOrNull { r -> r > 0.0 && abs(rawPct - r) <= 0.005 }
                exactSnap ?: (Math.round(rawPct * 100.0) / 100.0)
            } else null
        } else null

        val resolvedVatRate = when {
            effectiveRate != null -> effectiveRate
            vatSummaryRates.isNotEmpty() -> vatSummaryRates.first()
            distinctRates.size == 1 -> distinctRates.first()
            distinctRates.isNotEmpty() -> distinctRates.maxOrNull() ?: 20.0
            sawExplicitZeroVat && resolvedVatAmount == 0.0 -> 0.0
            sawAnyVatLine && resolvedVatAmount == 0.0 -> 0.0
            else -> 20.0
        }

        val finalVatAmount = when {
            resolvedVatAmount > 0.0 -> Math.round(resolvedVatAmount * 100.0) / 100.0
            resolvedVatRate > 0.0 && totalAmount > 0.0 -> Math.round((totalAmount * resolvedVatRate / (100.0 + resolvedVatRate)) * 100.0) / 100.0
            else -> 0.0
        }
        return VatExtractionResult(
            vatRate = resolvedVatRate,
            vatAmount = finalVatAmount,
            fromExplicitSummary = fromExplicitSummary
        )
    }

    private fun extractInvoiceNo(lines: List<String>, cleanedText: String): String {
        val junkTokens = setOf(
            "TARIH", "TARİH", "SAAT", "TUTAR", "TOPLAM", "KDV", "VKN", "TCKN",
            "ADET", "TL", "TRY", "NO", "N0", "NAKIT", "NAKİT", "KART", "MERSIS", "ETTN"
        )
        fun isValidCode(raw: String): Boolean {
            val code = raw.trim().trim(':', '.', ',', ';', '-', '/')
            if (code.length < 2 || code.length > 36) return false
            if (code.uppercase(trLocale) in junkTokens) return false
            if (code.none { it.isDigit() }) return false
            // Reject dates like 26.12.2026 or 26/12/2026 and times like 14:32
            if (dateRegex.matches(code) || timeRegex.matches(code)) return false
            if (Regex("""^\d+[.,]\d{2}$""").matches(code)) return false
            return true
        }

        // 1. High-confidence 16-char Turkish GİB e-Arşiv / e-Fatura ID (e.g., T122026158976082, GIB2026000001234)
        gibInvoiceRegex.find(cleanedText.uppercase(Locale.ROOT))?.groupValues?.getOrNull(1)?.let { return it }

        // 2. Explicit labeled line (Fatura No:, Fiş No:, Belge No:, ETTN:, Fatura Numarası 3227283268, etc.)
        for (i in lines.indices) {
            val line = lines[i]
            invoiceLabelRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf(::isValidCode)?.let { return it.trim() }
            invoiceLabelSpaceRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf(::isValidCode)?.let { return it.trim() }
            Regex("""(?i)fatura\s+numaras[ıiİ]\s+([A-Z0-9][A-Z0-9\-/]{3,35})""")
                .find(line)?.groupValues?.getOrNull(1)?.takeIf(::isValidCode)?.let { return it.trim() }
            // Check next line if OCR split the label and value across rows (including multi-column "Sözleşme Numarası  Fatura Numarası")
            val normLine = normalizeTrForMatch(line)
            if (invoiceLabelKeywordOnlyRegex.containsMatchIn(line)) {
                val nextLine = lines.getOrNull(i + 1)?.trim().orEmpty()
                val hasPrecedingColumn = listOf("sozlesme", "abone", "tesisat", "hesap")
                    .any { kw ->
                        val kwIdx = normLine.indexOf(kw)
                        val fatIdx = normLine.indexOf("fatura")
                        kwIdx >= 0 && fatIdx > kwIdx
                    }
                val tokens = nextLine.split(Regex("""\s+""")).filter { it.isNotBlank() }
                val picked = if (hasPrecedingColumn && tokens.size >= 2) {
                    tokens.lastOrNull { it.length >= 6 && isValidCode(it) }
                        ?: tokens.lastOrNull(::isValidCode)
                } else {
                    tokens.firstOrNull(::isValidCode)
                }
                if (!picked.isNullOrBlank()) return picked.trim()
                gibInvoiceRegex.find(nextLine.uppercase(Locale.ROOT))?.groupValues?.getOrNull(1)?.let { return it }
            }
        }

        // 3. Fallback: ETTN UUID anywhere in document
        uuidEttnRegex.find(cleanedText)?.groupValues?.getOrNull(1)?.let { return it }
        return ""
    }

    private fun extractContractNo(lines: List<String>, cleanedText: String): String {
        contractNoRegex.find(cleanedText)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.any(Char::isDigit) }
            ?.let { return it }
        for (i in lines.indices) {
            val n = normalizeTrForMatch(lines[i])
            if ("sozlesme numaras" in n || "sozlesme no" in n) {
                val next = lines.getOrNull(i + 1)?.trim().orEmpty()
                if (next.isNotBlank()) {
                    // Handle formats like "AL 65186284 9  3227283268"
                    val multiColMatch = Regex("""^\s*([A-Z]{1,3}\s+\d{5,12}(?:\s+\d)?|\d{6,16})""").find(next)
                    if (multiColMatch != null) return multiColMatch.groupValues[1].trim()
                }
            }
        }
        return ""
    }

    private fun extractInstallationNo(lines: List<String>, cleanedText: String): String {
        installationNoRegex.find(cleanedText)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.any(Char::isDigit) }
            ?.let { return it }
        for (i in lines.indices) {
            val n = normalizeTrForMatch(lines[i])
            if ("sayac seri no" in n || "sayac no" in n) {
                // Next 1-2 lines: "İlk Okuma  07/11/2026  488 / 11  19846557  261320"
                for (offset in 1..2) {
                    val row = lines.getOrNull(i + offset) ?: break
                    val longDigits = Regex("""\b(\d{7,12})\b""").find(row)?.groupValues?.getOrNull(1)
                    if (!longDigits.isNullOrBlank()) return longDigits
                }
            }
        }
        return ""
    }

    private fun extractIssueDate(lines: List<String>): String {
        val preferred = listOf("fatura tarih", "düzenleme tarih", "duzenleme tarih", "belge tarih", "fiş tarih", "fis tarih", "tarih")
        for (key in preferred) {
            for (line in lines) {
                val lower = line.lowercase(trLocale)
                if ("son ödeme" in lower || "son odeme" in lower || "vade" in lower) continue
                if (key in lower) {
                    dateRegex.find(line)?.let { m ->
                        return "%02d.%02d.%04d".format(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
                    }
                    isoDateRegex.find(line)?.let { m ->
                        return "%02d.%02d.%04d".format(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
                    }
                }
            }
        }
        for (line in lines) {
            val lower = line.lowercase(trLocale)
            if ("son ödeme" in lower || "son odeme" in lower) continue
            dateRegex.find(line)?.let { m ->
                return "%02d.%02d.%04d".format(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }
        }
        return ""
    }

    private fun detectReceiptCurrency(cleanedText: String, lowerAll: String, merchant: String): String {
        val turkishIndicators = listOf(
            "kdv", "topkdv", "fatura", "fiş", "fis", "e-arşiv", "e-arsiv", "e-fatura",
            "vkn", "tckn", "mersis", "a.ş", "a.s.", "ltd.", "sti.", "şti.", "mağazalar",
            "magazalar", "birlesik", "birleşik", "bim", "hakmar", "migros", "a101", "şok", "sok market",
            "ödenecek", "odenecek", "toplam", "tutar", "nakit", "kredi kart", "türk", "turk",
            "tl", "try", "₺", "mah.", "cad.", "sok."
        )
        val lowerMerchant = merchant.lowercase(trLocale)
        val isLikelyTurkish = turkishIndicators.count { it in lowerAll || it in lowerMerchant } >= 2

        val hasExplicitTry = cleanedText.contains("₺") ||
            Regex("""(?i)\b(TRY|TL|TÜRK\s*LİRASI|TURK\s*LIRASI)\b""").containsMatchIn(cleanedText)
        val hasExplicitUsd = Regex("""(?i)\b(USD|DOLAR|US\$)\b""").containsMatchIn(cleanedText)
        val hasExplicitEur = Regex("""(?i)\b(EUR|EURO)\b""").containsMatchIn(cleanedText)
        val hasExplicitGbp = Regex("""(?i)\b(GBP|STERLİN|STERLIN|POUND)\b""").containsMatchIn(cleanedText)

        return when {
            hasExplicitTry && !hasExplicitUsd && !hasExplicitEur && !hasExplicitGbp -> "TRY"
            hasExplicitUsd -> "USD"
            hasExplicitEur -> "EUR"
            hasExplicitGbp -> "GBP"
            hasExplicitTry -> "TRY"
            // Only trust bare currency symbols when the document is NOT clearly a Turkish receipt,
            // because OCR frequently misreads the Turkish Lira symbol (₺) as £ or €.
            !isLikelyTurkish && cleanedText.contains("$") -> "USD"
            !isLikelyTurkish && cleanedText.contains("€") -> "EUR"
            !isLikelyTurkish && cleanedText.contains("£") -> "GBP"
            else -> "TRY"
        }
    }

    private fun detectBankName(lowerText: String): String? =
        knownBanks.firstOrNull { lowerText.contains(it.lowercase(trLocale)) }

    private fun extractStatementMonthYear(text: String, cal: Calendar): Pair<Int, Int> {
        val lower = text.lowercase(trLocale)
        for ((mName, mNum) in trMonthMap) {
            val match = Regex("""\b$mName\s+(20\d{2})\b""").find(lower)
            if (match != null) {
                return mNum to match.groupValues[1].toInt()
            }
        }
        dateRegex.find(text)?.let { m ->
            val mo = m.groupValues[2].toIntOrNull()
            val yr = m.groupValues[3].toIntOrNull()
            if (mo != null && mo in 1..12 && yr != null && yr in 2000..2100) return mo to yr
        }
        return (cal.get(Calendar.MONTH) + 1) to cal.get(Calendar.YEAR)
    }

    private fun extractLabeledAmount(lines: List<String>, labels: List<String>): Double? {
        for (line in lines) {
            val lower = line.lowercase(trLocale)
            if (labels.any { it in lower }) {
                val amt = trAmountRegex.findAll(line).map { parseFlexibleNumber(it.value) }.filter { it > 0.0 }.lastOrNull()
                if (amt != null) return amt
            }
        }
        return null
    }

    private fun extractRate(lines: List<String>, labels: List<String>): Double {
        val rateRegex = Regex("""%?\s*(\d{1,3}(?:[.,]\d{1,4})?)\s*%?""")
        for (line in lines) {
            val lower = line.lowercase(trLocale)
            if (labels.any { it in lower } && ("%" in line || "oran" in lower)) {
                val candidate = rateRegex.findAll(line)
                    .mapNotNull { it.groupValues[1].replace(',', '.').toDoubleOrNull() }
                    .firstOrNull { it in 0.01..300.0 }
                if (candidate != null) return candidate
            }
        }
        return 0.0
    }

    private fun parseFlexibleNumber(raw: String): Double {
        val clean = raw.replace(" ", "").trim()
        if (clean.isBlank()) return 0.0
        val normalized = when {
            clean.contains(',') && clean.contains('.') -> {
                if (clean.lastIndexOf(',') > clean.lastIndexOf('.')) {
                    clean.replace(".", "").replace(',', '.')
                } else {
                    clean.replace(",", "")
                }
            }
            clean.contains(',') -> clean.replace(',', '.')
            else -> clean
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    }

    private fun monthNameTr(month: Int): String = when (month) {
        1 -> "Ocak"
        2 -> "Şubat"
        3 -> "Mart"
        4 -> "Nisan"
        5 -> "Mayıs"
        6 -> "Haziran"
        7 -> "Temmuz"
        8 -> "Ağustos"
        9 -> "Eylül"
        10 -> "Ekim"
        11 -> "Kasım"
        12 -> "Aralık"
        else -> "Ay $month"
    }
}
