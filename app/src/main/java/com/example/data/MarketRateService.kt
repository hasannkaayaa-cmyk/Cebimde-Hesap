package com.example.data

import com.example.model.MarketQuote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.sin

enum class MarketChartRange(
    val key: String,
    val labelTr: String,
    val labelEn: String,
    val shortTr: String,
    val shortEn: String,
    val durationHours: Int,
    val daysBack: Int,
    val isIntraday: Boolean
) {
    H6("6H", "Son 6 Saat", "Last 6 Hours", "6sa", "6h", 6, 1, true),
    H12("12H", "Son 12 Saat", "Last 12 Hours", "12sa", "12h", 12, 1, true),
    D1("1D", "Son 1 Gün", "Last 1 Day", "1g", "1d", 24, 1, true),
    D3("3D", "Son 3 Gün", "Last 3 Days", "3g", "3d", 72, 3, false),
    W1("1W", "Son 1 Hafta", "Last 1 Week", "1h", "1w", 168, 7, false),
    W2("2W", "Son 2 Hafta", "Last 2 Weeks", "2h", "2w", 336, 14, false),
    M1("1M", "Son 1 Ay", "Last 1 Month", "1a", "1m", 720, 30, false),
    M3("3M", "Son 3 Ay", "Last 3 Months", "3a", "3m", 2160, 90, false),
    M6("6M", "Son 6 Ay", "Last 6 Months", "6a", "6m", 4320, 180, false),
    Y1("1Y", "Son 1 Yıl", "Last 1 Year", "1y", "1y", 8760, 365, false),
    Y3("3Y", "Son 3 Yıl", "Last 3 Years", "3y", "3y", 26280, 1095, false);

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelTr
    fun shortLabel(isEn: Boolean): String = if (isEn) shortEn else shortTr

    fun zoomIn(): MarketChartRange {
        val idx = (ordinal - 1).coerceAtLeast(0)
        return entries[idx]
    }

    fun zoomOut(): MarketChartRange {
        val idx = (ordinal + 1).coerceAtMost(entries.lastIndex)
        return entries[idx]
    }
}

data class MarketHistoryPoint(
    val timestampMillis: Long,
    val value: Double
)

data class MarketHistoryResult(
    val points: List<MarketHistoryPoint>,
    val sourceLabelTr: String,
    val sourceLabelEn: String,
    val isEstimated: Boolean
)

data class MarketCatalogEntry(
    val code: String,
    val shortSymbol: String,
    val displayName: String,
    val isCommodity: Boolean,
    val referenceTry: Double,
    val referenceChange: Double
)

class MarketRateService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val catalog: List<MarketCatalogEntry> = listOf(
        MarketCatalogEntry("USD", "$", "ABD Doları", false, 51.29, 0.06),
        MarketCatalogEntry("EUR", "€", "Euro", false, 54.93, -0.53),
        MarketCatalogEntry("GBP", "£", "İngiliz Sterlini", false, 65.52, -0.56),
        MarketCatalogEntry("CHF", "Fr", "İsviçre Frangı", false, 58.85, -0.37),
        MarketCatalogEntry("GRAM_ALTIN", "Gr", "Gram Altın", true, 5996.84, -1.73),
        MarketCatalogEntry("CEYREK_ALTIN", "Çeyrek", "Çeyrek Altın", true, 9944.00, -1.23),
        MarketCatalogEntry("YARIM_ALTIN", "Yarım", "Yarım Altın", true, 19863.00, -1.23),
        MarketCatalogEntry("TAM_ALTIN", "Tam", "Tam Altın", true, 39617.00, -1.23),
        MarketCatalogEntry("CUMHURIYET_ALTIN", "Cumh.", "Cumhuriyet Altını", true, 40712.00, -1.23),
        MarketCatalogEntry("GUMUS", "Ag", "Gram Gümüş", true, 69.30, -1.76),
        MarketCatalogEntry("JPY", "¥", "Japon Yeni (100)", false, 31.71, -0.13),
        MarketCatalogEntry("CAD", "C$", "Kanada Doları", false, 35.50, -0.12),
        MarketCatalogEntry("AUD", "A$", "Avustralya Doları", false, 32.83, -0.47),
        MarketCatalogEntry("SAR", "SAR", "Suudi Arabistan Riyali", false, 13.67, 0.07),
        MarketCatalogEntry("AED", "AED", "BAE Dirhemi", false, 13.97, 0.08),
        MarketCatalogEntry("RUB", "₽", "Rus Rublesi", false, 0.62, -0.74),
        MarketCatalogEntry("CNY", "¥CN", "Çin Yuanı", false, 7.05, 0.05),
        MarketCatalogEntry("NOK", "krN", "Norveç Kronu", false, 5.07, -0.11),
        MarketCatalogEntry("SEK", "krS", "İsveç Kronu", false, 4.83, -0.75),
        MarketCatalogEntry("DKK", "krD", "Danimarka Kronu", false, 7.34, -0.53),
        MarketCatalogEntry("BTC", "₿", "Bitcoin (Kripto)", true, 4850000.0, 1.40),
        MarketCatalogEntry("ETH", "Ξ", "Ethereum (Kripto)", true, 165000.0, 0.95),
        MarketCatalogEntry("BRENT", "Brent", "Brent Petrol (Varil)", true, 3850.0, -0.45)
    )

    fun defaultQuotes(): List<MarketQuote> = catalog.map { entry ->
        MarketQuote(
            code = entry.code,
            shortSymbol = entry.shortSymbol,
            displayName = entry.displayName,
            priceTry = entry.referenceTry,
            changePercent = entry.referenceChange,
            isCommodity = entry.isCommodity,
            weeklySeries = buildWeeklySeries(entry.referenceTry, entry.referenceChange),
            buyPriceTry = entry.referenceTry * 0.992
        )
    }

    fun parseCachedQuotes(jsonStr: String): List<MarketQuote> {
        if (jsonStr.isBlank()) return defaultQuotes()
        return try {
            val arr = JSONArray(jsonStr)
            val byCode = mutableMapOf<String, MarketQuote>()
            val catalogByCode = catalog.associateBy { it.code }
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val code = obj.getString("code")
                val entry = catalogByCode[code]
                val price = obj.getDouble("priceTry")
                // Ignore stale pre-fix gold/USD cache entries so accurate rates take over immediately
                if ((code == "USD" && price < 42.0) || (code == "GRAM_ALTIN" && price < 4500.0)) {
                    return defaultQuotes()
                }
                val seriesArr = obj.optJSONArray("weeklySeries")
                val series = if (seriesArr != null) {
                    (0 until seriesArr.length()).map { seriesArr.getDouble(it) }
                } else emptyList()
                byCode[code] = MarketQuote(
                    code = code,
                    shortSymbol = entry?.shortSymbol ?: obj.getString("shortSymbol"),
                    displayName = entry?.displayName ?: obj.getString("displayName"),
                    priceTry = price,
                    changePercent = obj.optDouble("changePercent", 0.0),
                    isCommodity = entry?.isCommodity ?: obj.optBoolean("isCommodity", false),
                    weeklySeries = series.ifEmpty { buildWeeklySeries(price, 0.2) },
                    buyPriceTry = obj.optDouble("buyPriceTry", 0.0)
                )
            }
            catalog.map { entry ->
                byCode[entry.code] ?: MarketQuote(
                    code = entry.code,
                    shortSymbol = entry.shortSymbol,
                    displayName = entry.displayName,
                    priceTry = entry.referenceTry,
                    changePercent = entry.referenceChange,
                    isCommodity = entry.isCommodity,
                    weeklySeries = buildWeeklySeries(entry.referenceTry, entry.referenceChange),
                    buyPriceTry = entry.referenceTry * 0.992
                )
            }
        } catch (_: Exception) {
            defaultQuotes()
        }
    }

    fun serializeQuotes(quotes: List<MarketQuote>): String {
        val arr = JSONArray()
        quotes.forEach { q ->
            arr.put(JSONObject().apply {
                put("code", q.code)
                put("shortSymbol", q.shortSymbol)
                put("displayName", q.displayName)
                put("priceTry", q.priceTry)
                put("changePercent", q.changePercent)
                put("isCommodity", q.isCommodity)
                put("weeklySeries", JSONArray(q.weeklySeries))
                put("buyPriceTry", q.buyPriceTry)
            })
        }
        return arr.toString()
    }

    suspend fun fetchLiveRates(source: MarketRateSource = MarketRateSource.AUTO): Result<List<MarketQuote>> = withContext(Dispatchers.IO) {
        try {
            // 1. Turkish market endpoint (direct Grand Bazaar & TCMB FX, Gram, Çeyrek, Yarım, Tam, Cumhuriyet, Gümüş)
            val truncgilJson = if (source == MarketRateSource.EXCHANGE_RATE_API) {
                null
            } else {
                runCatching {
                    val req = Request.Builder()
                        .url("https://finans.truncgil.com/today.json")
                        .header("User-Agent", "CebimdeHesap/1.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Truncgil HTTP ${resp.code}")
                        JSONObject(resp.body?.string().orEmpty())
                    }
                }.getOrNull()
            }

            // 2. Global FX endpoint (used in AUTO/EXCHANGE_RATE_API, or fallback if Truncgil fails)
            val erRates = if (source == MarketRateSource.TRUNCGIL && truncgilJson != null) {
                null
            } else {
                runCatching {
                    val req = Request.Builder()
                        .url("https://open.er-api.com/v6/latest/TRY")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("ER HTTP ${resp.code}")
                        JSONObject(resp.body?.string().orEmpty()).getJSONObject("rates")
                    }
                }.getOrNull()
            }

            if (truncgilJson == null && erRates == null) {
                error("Kur servislerine erişilemedi")
            }

            fun erPerUnit(code: String, fallback: Double): Double {
                val r = erRates?.optDouble(code, 0.0) ?: 0.0
                return if (r > 0.0) 1.0 / r else fallback
            }

            fun truncgilEntry(key: String): Triple<Double, Double, Double>? {
                val obj = truncgilJson?.optJSONObject(key) ?: return null
                val sell = parseTurkishNumber(obj.optString("Satış")) ?: return null
                val buy = parseTurkishNumber(obj.optString("Alış")) ?: sell
                val chg = parseTurkishNumber(obj.optString("Değişim")) ?: 0.0
                return if (sell > 0.0) Triple(sell, buy, chg) else null
            }

            val usdTriple = truncgilEntry("USD")
            val usdTry = usdTriple?.first ?: erPerUnit("USD", 51.29)

            // 3. Global spot XAU/XAG from gold-api.com when Truncgil gold entries are absent or EXCHANGE_RATE_API is selected
            var fallbackGramGold = 0.0
            var fallbackGramSilver = 0.0
            if (truncgilEntry("gram-altin") == null || truncgilEntry("gumus") == null) {
                val xauUsd = fetchSpotUsd("XAU")
                val xagUsd = fetchSpotUsd("XAG")
                if (xauUsd != null && xauUsd > 0.0) {
                    fallbackGramGold = (xauUsd * usdTry) / 31.1034768
                }
                if (xagUsd != null && xagUsd > 0.0) {
                    fallbackGramSilver = (xagUsd * usdTry) / 31.1034768
                }
            }

            val gramTriple = truncgilEntry("gram-altin")
            val gramGoldTry = gramTriple?.first ?: if (fallbackGramGold > 0.0) fallbackGramGold else 5996.84
            val gramGoldBuy = gramTriple?.second ?: (gramGoldTry * 0.998)
            val gramGoldChg = gramTriple?.third ?: 0.0

            val ceyrekTriple = truncgilEntry("ceyrek-altin")
            val yarimTriple = truncgilEntry("yarim-altin")
            val tamTriple = truncgilEntry("tam-altin")
            val cumhTriple = truncgilEntry("cumhuriyet-altini") ?: truncgilEntry("ata-altin")
            val silverTriple = truncgilEntry("gumus")

            // 4. Crypto live prices (CoinGecko)
            var btcTry = 4850000.0
            var btcChg = 1.40
            var ethTry = 165000.0
            var ethChg = 0.95
            runCatching {
                val cryptoReq = Request.Builder()
                    .url("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum&vs_currencies=try&include_24hr_change=true")
                    .build()
                client.newCall(cryptoReq).execute().use { cResp ->
                    if (cResp.isSuccessful) {
                        val cJson = JSONObject(cResp.body?.string().orEmpty())
                        cJson.optJSONObject("bitcoin")?.let { b ->
                            b.optDouble("try", btcTry).takeIf { it > 0.0 }?.let { btcTry = it }
                            btcChg = b.optDouble("try_24h_change", btcChg)
                        }
                        cJson.optJSONObject("ethereum")?.let { e ->
                            e.optDouble("try", ethTry).takeIf { it > 0.0 }?.let { ethTry = it }
                            ethChg = e.optDouble("try_24h_change", ethChg)
                        }
                    }
                }
            }

            val updated = catalog.map { entry ->
                val resolved: Triple<Double, Double, Double> = when (entry.code) {
                    "USD" -> usdTriple ?: Triple(usdTry, usdTry * 0.998, entry.referenceChange)
                    "EUR" -> truncgilEntry("EUR") ?: Triple(erPerUnit("EUR", entry.referenceTry), 0.0, entry.referenceChange)
                    "GBP" -> truncgilEntry("GBP") ?: Triple(erPerUnit("GBP", entry.referenceTry), 0.0, entry.referenceChange)
                    "CHF" -> truncgilEntry("CHF") ?: Triple(erPerUnit("CHF", entry.referenceTry), 0.0, entry.referenceChange)
                    "JPY" -> {
                        val j = truncgilEntry("JPY")
                        if (j != null) {
                            Triple(j.first * 100.0, j.second * 100.0, j.third)
                        } else {
                            val r = erPerUnit("JPY", entry.referenceTry / 100.0) * 100.0
                            Triple(r, 0.0, entry.referenceChange)
                        }
                    }
                    "CAD" -> truncgilEntry("CAD") ?: Triple(erPerUnit("CAD", entry.referenceTry), 0.0, entry.referenceChange)
                    "AUD" -> truncgilEntry("AUD") ?: Triple(erPerUnit("AUD", entry.referenceTry), 0.0, entry.referenceChange)
                    "SAR" -> truncgilEntry("SAR") ?: Triple(erPerUnit("SAR", entry.referenceTry), 0.0, entry.referenceChange)
                    "AED" -> truncgilEntry("AED") ?: Triple(erPerUnit("AED", entry.referenceTry), 0.0, entry.referenceChange)
                    "RUB" -> truncgilEntry("RUB") ?: Triple(erPerUnit("RUB", entry.referenceTry), 0.0, entry.referenceChange)
                    "CNY" -> truncgilEntry("CNY") ?: Triple(erPerUnit("CNY", entry.referenceTry), 0.0, entry.referenceChange)
                    "NOK" -> truncgilEntry("NOK") ?: Triple(erPerUnit("NOK", entry.referenceTry), 0.0, entry.referenceChange)
                    "SEK" -> truncgilEntry("SEK") ?: Triple(erPerUnit("SEK", entry.referenceTry), 0.0, entry.referenceChange)
                    "DKK" -> truncgilEntry("DKK") ?: Triple(erPerUnit("DKK", entry.referenceTry), 0.0, entry.referenceChange)
                    "GRAM_ALTIN" -> Triple(gramGoldTry, gramGoldBuy, gramGoldChg)
                    "CEYREK_ALTIN" -> ceyrekTriple ?: Triple(gramGoldTry * 1.658, gramGoldTry * 1.634, gramGoldChg)
                    "YARIM_ALTIN" -> yarimTriple ?: Triple(gramGoldTry * 3.312, gramGoldTry * 3.248, gramGoldChg)
                    "TAM_ALTIN" -> tamTriple ?: Triple(gramGoldTry * 6.606, gramGoldTry * 6.526, gramGoldChg)
                    "CUMHURIYET_ALTIN" -> cumhTriple ?: Triple(gramGoldTry * 6.789, gramGoldTry * 6.733, gramGoldChg)
                    "GUMUS" -> silverTriple ?: Triple(
                        if (fallbackGramSilver > 0.0) fallbackGramSilver else entry.referenceTry,
                        if (fallbackGramSilver > 0.0) fallbackGramSilver * 0.99 else entry.referenceTry * 0.99,
                        entry.referenceChange
                    )
                    "BTC" -> Triple(btcTry, 0.0, btcChg)
                    "ETH" -> Triple(ethTry, 0.0, ethChg)
                    "BRENT" -> Triple(usdTry * 75.0, 0.0, entry.referenceChange)
                    else -> Triple(entry.referenceTry, 0.0, entry.referenceChange)
                }

                MarketQuote(
                    code = entry.code,
                    shortSymbol = entry.shortSymbol,
                    displayName = entry.displayName,
                    priceTry = resolved.first,
                    changePercent = resolved.third,
                    isCommodity = entry.isCommodity,
                    weeklySeries = buildWeeklySeries(resolved.first, resolved.third),
                    buyPriceTry = resolved.second
                )
            }
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchSpotUsd(symbol: String): Double? = runCatching {
        val req = Request.Builder()
            .url("https://api.gold-api.com/price/$symbol")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val json = JSONObject(resp.body?.string().orEmpty())
            json.optDouble("price", 0.0).takeIf { it > 0.0 }
        }
    }.getOrNull()

    private fun parseTurkishNumber(raw: String): Double? {
        if (raw.isBlank()) return null
        val cleaned = raw
            .replace("%", "")
            .replace("$", "")
            .replace("₺", "")
            .trim()
            .replace(".", "")
            .replace(",", ".")
        return cleaned.toDoubleOrNull()
    }

    /**
     * Fetches historical TRY rate for a given date using Frankfurter (ECB historical rates)
     * or scales commodity/currency proportionally when historical gold/exotic endpoint is unavailable.
     */
    private val historicalRateCache = java.util.concurrent.ConcurrentHashMap<String, Double>()

    suspend fun fetchHistoricalRateOrNull(
        currencyCode: String,
        dateEpochMillis: Long,
        currentQuotes: List<MarketQuote>
    ): Double? = withContext(Dispatchers.IO) {
        if (currencyCode == "TRY") return@withContext 1.0
        val currentPrice = currentQuotes.firstOrNull { it.code == currencyCode }?.priceTry ?: 0.0

        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dateEpochMillis))
        val cacheKey = "$currencyCode:$dateStr"
        historicalRateCache[cacheKey]?.let { return@withContext it }

        val targetCode = when (currencyCode) {
            "USD", "EUR", "GBP", "CHF", "JPY", "CAD", "AUD", "CNY", "NOK", "SEK", "DKK" -> currencyCode
            else -> "USD"
        }
        return@withContext try {
            val req = Request.Builder()
                .url("https://api.frankfurter.app/$dateStr?from=$targetCode&to=TRY")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                resp.body?.string().orEmpty()
            }
            val tryRate = JSONObject(body).getJSONObject("rates").getDouble("TRY")
            val computed = if (currencyCode == targetCode) {
                if (currencyCode == "JPY") tryRate * 100.0 else tryRate
            } else {
                val currentUsd = currentQuotes.firstOrNull { it.code == "USD" }?.priceTry ?: 51.29
                val ratio = if (currentUsd > 0) tryRate / currentUsd else 1.0
                (currentPrice * ratio).coerceAtLeast(0.01)
            }
            if (computed.isFinite() && computed > 0.0) {
                historicalRateCache[cacheKey] = computed
                computed
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchHistoricalRateForDate(
        currencyCode: String,
        dateEpochMillis: Long,
        currentQuotes: List<MarketQuote>
    ): Double {
        return fetchHistoricalRateOrNull(currencyCode, dateEpochMillis, currentQuotes)
            ?: currentQuotes.firstOrNull { it.code == currencyCode }?.priceTry
            ?: 1.0
    }

    private val rangeHistoryCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, MarketHistoryResult>>()

    /**
     * Fetches historical series for the requested [range] (6 hours up to 3 years).
     * - Crypto (BTC, ETH): real CoinGecko hourly/daily prices
     * - FX currencies (ECB-supported): real Frankfurter timeseries daily rates
     * - Gold / Silver / Commodities / Exotic FX: scaled from real USD/TRY timeseries ratio
     * - Intraday non-crypto (6h / 12h / 1d): transparently labeled preview derived from live price & daily change
     */
    suspend fun fetchQuoteHistory(
        quote: MarketQuote,
        range: MarketChartRange,
        currentQuotes: List<MarketQuote>
    ): MarketHistoryResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cacheKey = "${quote.code.uppercase()}:${range.key}"
        val cacheTtlMs = if (range.isIntraday) 5 * 60_000L else 30 * 60_000L
        rangeHistoryCache[cacheKey]?.let { (cachedAt, result) ->
            if (now - cachedAt < cacheTtlMs) return@withContext result
        }

        val code = quote.code.uppercase()
        val result: MarketHistoryResult = when {
            code == "BTC" || code == "ETH" -> {
                fetchCryptoHistory(code, quote, range, now)
                    ?: buildAnchoredPreviewHistory(quote, range, now, isFallback = true)
            }
            range.isIntraday -> {
                buildAnchoredPreviewHistory(quote, range, now, isFallback = false)
            }
            else -> {
                fetchFrankfurterSeries(code, quote, range, currentQuotes, now)
                    ?: buildAnchoredPreviewHistory(quote, range, now, isFallback = true)
            }
        }

        rangeHistoryCache[cacheKey] = now to result
        result
    }

    private fun fetchCryptoHistory(
        code: String,
        quote: MarketQuote,
        range: MarketChartRange,
        now: Long
    ): MarketHistoryResult? = runCatching {
        val coinId = if (code == "BTC") "bitcoin" else "ethereum"
        val reqDays = when (range) {
            MarketChartRange.H6, MarketChartRange.H12, MarketChartRange.D1 -> 1
            else -> range.daysBack.coerceAtMost(365) // CoinGecko free tier caps at 365 days
        }
        val req = Request.Builder()
            .url("https://api.coingecko.com/api/v3/coins/$coinId/market_chart?vs_currency=try&days=$reqDays")
            .header("User-Agent", "CebimdeHesap/1.0")
            .build()
        val body = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string().orEmpty()
        }
        val prices = JSONObject(body).optJSONArray("prices") ?: return@runCatching null
        val cutoff = now - range.durationHours * 3_600_000L
        val raw = mutableListOf<MarketHistoryPoint>()
        for (i in 0 until prices.length()) {
            val pair = prices.optJSONArray(i) ?: continue
            val ts = pair.optLong(0, 0L)
            val v = pair.optDouble(1, 0.0)
            if (ts >= cutoff && v.isFinite() && v > 0.0) {
                raw.add(MarketHistoryPoint(ts, v))
            }
        }
        if (raw.size < 2) return@runCatching null
        val downsampled = downsamplePoints(raw, maxPoints = 64)
        MarketHistoryResult(
            points = downsampled,
            sourceLabelTr = "CoinGecko Canlı Geçmiş",
            sourceLabelEn = "CoinGecko Live History",
            isEstimated = false
        )
    }.getOrNull()

    private fun fetchFrankfurterSeries(
        code: String,
        quote: MarketQuote,
        range: MarketChartRange,
        currentQuotes: List<MarketQuote>,
        now: Long
    ): MarketHistoryResult? = runCatching {
        val supportedFx = setOf("USD", "EUR", "GBP", "CHF", "JPY", "CAD", "AUD", "CNY", "NOK", "SEK", "DKK")
        val targetCode = if (code in supportedFx) code else "USD"
        val isProxy = targetCode != code

        val calStart = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -range.daysBack)
        }
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startStr = df.format(calStart.time)
        val endStr = df.format(Date(now))
        val url = "https://api.frankfurter.app/$startStr..$endStr?from=$targetCode&to=TRY"

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CebimdeHesap/1.0")
            .build()
        val body = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string().orEmpty()
        }

        val ratesObj = JSONObject(body).optJSONObject("rates") ?: return@runCatching null
        val currentUsd = currentQuotes.firstOrNull { it.code.equals("USD", ignoreCase = true) }?.priceTry ?: 51.29
        val dateKeys = mutableListOf<String>()
        val iter = ratesObj.keys()
        while (iter.hasNext()) dateKeys.add(iter.next())
        dateKeys.sort()

        val raw = mutableListOf<MarketHistoryPoint>()
        for (dateKey in dateKeys) {
            val dayObj = ratesObj.optJSONObject(dateKey) ?: continue
            val tryRate = dayObj.optDouble("TRY", 0.0)
            if (!tryRate.isFinite() || tryRate <= 0.0) continue
            val ts = df.parse(dateKey)?.time ?: continue
            val value = if (!isProxy) {
                if (code == "JPY") tryRate * 100.0 else tryRate
            } else {
                val ratio = if (currentUsd > 0.0) tryRate / currentUsd else 1.0
                (quote.priceTry * ratio).coerceAtLeast(0.01)
            }
            raw.add(MarketHistoryPoint(ts, value))
        }
        if (raw.isEmpty()) return@runCatching null
        // Append live current spot quote as final anchor point
        if (quote.priceTry > 0.0 && (raw.last().timestampMillis < now - 3_600_000L)) {
            raw.add(MarketHistoryPoint(now, quote.priceTry))
        }
        if (raw.size < 2) {
            val first = raw.first()
            raw.add(0, MarketHistoryPoint(now - range.durationHours * 3_600_000L, first.value))
        }
        val downsampled = downsamplePoints(raw, maxPoints = 64)
        MarketHistoryResult(
            points = downsampled,
            sourceLabelTr = if (isProxy) "USD/TRY Geçmişi Bazlı" else "ECB Günlük Kur Geçmişi",
            sourceLabelEn = if (isProxy) "Based on USD/TRY History" else "ECB Daily FX History",
            isEstimated = isProxy
        )
    }.getOrNull()

    private fun buildAnchoredPreviewHistory(
        quote: MarketQuote,
        range: MarketChartRange,
        now: Long,
        isFallback: Boolean
    ): MarketHistoryResult {
        val current = quote.priceTry.takeIf { it > 0.0 } ?: 1.0
        val count = when (range) {
            MarketChartRange.H6 -> 13   // every 30 min
            MarketChartRange.H12 -> 13  // every 1 hour
            MarketChartRange.D1 -> 25   // every 1 hour
            MarketChartRange.D3 -> 19
            MarketChartRange.W1 -> 15
            MarketChartRange.W2 -> 15
            MarketChartRange.M1 -> 31
            MarketChartRange.M3 -> 30
            MarketChartRange.M6 -> 26
            MarketChartRange.Y1 -> 24
            MarketChartRange.Y3 -> 36
        }
        val totalMs = range.durationHours * 3_600_000L
        val stepMs = totalMs / (count - 1).coerceAtLeast(1)
        val seed = quote.code.hashCode().toDouble()
        val dailyPct = (quote.changePercent / 100.0).coerceIn(-0.08, 0.08)
        val spanVolatility = when {
            range.durationHours <= 6 -> 0.004
            range.durationHours <= 12 -> 0.007
            range.durationHours <= 24 -> 0.012
            range.durationHours <= 168 -> 0.025
            range.durationHours <= 720 -> 0.055
            range.durationHours <= 4320 -> 0.12
            else -> 0.25
        }
        val direction = if (dailyPct >= 0.0) 1.0 else -1.0
        val pts = (0 until count).map { idx ->
            val progress = idx.toDouble() / (count - 1).coerceAtLeast(1)
            val ts = now - ((count - 1 - idx) * stepMs)
            val value = if (idx == count - 1) {
                current
            } else {
                val wave = sin(idx * 0.85 + seed) * 0.45 + sin(idx * 0.33 - seed * 0.5) * 0.35
                val drift = (1.0 - progress) * spanVolatility * direction * 0.55
                (current * (1.0 - drift + wave * spanVolatility * 0.42)).coerceAtLeast(current * 0.25)
            }
            MarketHistoryPoint(ts, value)
        }
        return MarketHistoryResult(
            points = pts,
            sourceLabelTr = if (isFallback) "Çevrimdışı Özet Seri" else "Gün İçi Tahmini Seri",
            sourceLabelEn = if (isFallback) "Offline Summary Series" else "Intraday Estimated Series",
            isEstimated = true
        )
    }

    private fun downsamplePoints(points: List<MarketHistoryPoint>, maxPoints: Int): List<MarketHistoryPoint> {
        if (points.size <= maxPoints) return points
        val out = ArrayList<MarketHistoryPoint>(maxPoints)
        val step = (points.size - 1).toDouble() / (maxPoints - 1).coerceAtLeast(1)
        for (i in 0 until maxPoints) {
            val idx = (i * step).toInt().coerceIn(0, points.lastIndex)
            out.add(points[idx])
        }
        return out
    }

    private fun buildWeeklySeries(current: Double, dailyChangePct: Double): List<Double> {
        val factors = listOf(-0.018, -0.012, -0.006, -0.009, -0.002, 0.004, 0.0)
        val direction = if (dailyChangePct >= 0) 1.0 else -1.0
        return factors.mapIndexed { idx, f ->
            if (idx == factors.lastIndex) current else current * (1.0 + f * direction)
        }
    }
}
