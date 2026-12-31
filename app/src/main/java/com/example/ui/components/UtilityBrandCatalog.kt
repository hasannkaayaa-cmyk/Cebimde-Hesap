package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class UtilityBrandSpec(
    val name: String,
    val shortCode: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val categoryHint: String,
    val defaultUnit: String,
    val icon: ImageVector
)

object UtilityBrandCatalog {
    val allBrands: List<UtilityBrandSpec> = listOf(
        // Doğalgaz
        UtilityBrandSpec("İGDAŞ", "İGD", Color(0xFF0284C7), Color(0xFF38BDF8), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("Başkentgaz", "BSK", Color(0xFFEA580C), Color(0xFFFB923C), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("İZGAZ", "İZG", Color(0xFF0369A1), Color(0xFF0EA5E9), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("İzmirgaz", "İZM", Color(0xFF0284C7), Color(0xFF60A5FA), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("Bursagaz", "BRS", Color(0xFF15803D), Color(0xFF4ADE80), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("Esgaz", "ESG", Color(0xFF1D4ED8), Color(0xFF60A5FA), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("Enerya", "ENR", Color(0xFFC2410C), Color(0xFFF97316), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),
        UtilityBrandSpec("Aksa Doğalgaz", "AKS", Color(0xFF0F766E), Color(0xFF2DD4BF), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment),

        // Elektrik
        UtilityBrandSpec("BEDAŞ", "BED", Color(0xFFD97706), Color(0xFFFBBF24), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("AYEDAŞ", "AYE", Color(0xFF0E7490), Color(0xFF22D3EE), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Enerjisa", "ESA", Color(0xFFB45309), Color(0xFFF59E0B), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("CK Boğaziçi", "CKB", Color(0xFF1E40AF), Color(0xFF3B82F6), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("GDZ Elektrik", "GDZ", Color(0xFF047857), Color(0xFF34D399), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Sepaş", "SEP", Color(0xFF7C3AED), Color(0xFFA78BFA), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Toroslar", "TOR", Color(0xFF0F766E), Color(0xFF2DD4BF), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Aydem", "AYD", Color(0xFF0369A1), Color(0xFF38BDF8), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("OEDAŞ", "OED", Color(0xFFC2410C), Color(0xFFFB923C), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Uludağ Elektrik", "UED", Color(0xFF1D4ED8), Color(0xFF60A5FA), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Meram Elektrik", "MEP", Color(0xFF15803D), Color(0xFF4ADE80), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Yeşilırmak", "YEP", Color(0xFF047857), Color(0xFF34D399), "Elektrik", "kWh", Icons.Rounded.Bolt),
        UtilityBrandSpec("Dicle Elektrik", "DED", Color(0xFFB45309), Color(0xFFFBBF24), "Elektrik", "kWh", Icons.Rounded.Bolt),

        // Su
        UtilityBrandSpec("İSKİ", "İSK", Color(0xFF0284C7), Color(0xFF7DD3FC), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("ASKİ", "ASK", Color(0xFF1D4ED8), Color(0xFF93C5FD), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("İZSU", "İZS", Color(0xFF0E7490), Color(0xFF67E8F9), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("BUSKİ", "BUS", Color(0xFF0369A1), Color(0xFF38BDF8), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("MESKİ", "MES", Color(0xFF0F766E), Color(0xFF5EEAD4), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("ASAT", "ASA", Color(0xFF0284C7), Color(0xFF38BDF8), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("SASKİ", "SAS", Color(0xFF1D4ED8), Color(0xFF60A5FA), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("KOSKİ", "KOS", Color(0xFF0369A1), Color(0xFF7DD3FC), "Su", "m³", Icons.Rounded.WaterDrop),
        UtilityBrandSpec("GASKİ", "GAS", Color(0xFF0E7490), Color(0xFF22D3EE), "Su", "m³", Icons.Rounded.WaterDrop),

        // İnternet, Telefon & TV/Abonelik
        UtilityBrandSpec("Turkcell", "TCELL", Color(0xFF1D4ED8), Color(0xFFFACC15), "Telefon", "GB", Icons.Rounded.PhoneAndroid),
        UtilityBrandSpec("Türk Telekom", "TT", Color(0xFF0369A1), Color(0xFF38BDF8), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("Vodafone", "VF", Color(0xFFDC2626), Color(0xFFF87171), "Telefon", "GB", Icons.Rounded.PhoneAndroid),
        UtilityBrandSpec("BİMcell", "BIM", Color(0xFF1D4ED8), Color(0xFF60A5FA), "Telefon", "GB", Icons.Rounded.PhoneAndroid),
        UtilityBrandSpec("PTTcell", "PTT", Color(0xFFB45309), Color(0xFFFACC15), "Telefon", "GB", Icons.Rounded.PhoneAndroid),
        UtilityBrandSpec("Superonline", "SOL", Color(0xFF1E3A8A), Color(0xFF3B82F6), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("TurkNet", "TNET", Color(0xFF4F46E5), Color(0xFF818CF8), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("Türksat Kablonet", "KBL", Color(0xFF0F172A), Color(0xFF38BDF8), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("Millenicom", "MLN", Color(0xFF0891B2), Color(0xFF67E8F9), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("Netspeed", "NSP", Color(0xFF0D9488), Color(0xFF5EEAD4), "İnternet", "GB", Icons.Rounded.Wifi),
        UtilityBrandSpec("Digiturk", "DT", Color(0xFF7E22CE), Color(0xFFC084FC), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("D-Smart", "DSM", Color(0xFFBE123C), Color(0xFFFB7185), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Tivibu", "TVB", Color(0xFF0369A1), Color(0xFF38BDF8), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Netflix", "NFLX", Color(0xFF991B1B), Color(0xFFEF4444), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Spotify", "SPOT", Color(0xFF15803D), Color(0xFF22C55E), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("YouTube Premium", "YT", Color(0xFFB91C1C), Color(0xFFF87171), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Amazon Prime", "PRME", Color(0xFF0369A1), Color(0xFF38BDF8), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Disney+", "DSN+", Color(0xFF1E3A8A), Color(0xFF60A5FA), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("Exxen", "EXXN", Color(0xFFCA8A04), Color(0xFFFACC15), "Abonelik", "Adet", Icons.Rounded.Tv),
        UtilityBrandSpec("BluTV", "BLUT", Color(0xFF1D4ED8), Color(0xFF38BDF8), "Abonelik", "Adet", Icons.Rounded.Tv)
    )

    data class DetectedUtilityInfo(
        val category: String,
        val provider: String?,
        val defaultUnit: String,
        val isRegular: Boolean = true
    )

    private data class ProviderAlias(
        val canonicalName: String,
        val category: String,
        val defaultUnit: String,
        val aliases: List<String>
    )

    private val providerAliases: List<ProviderAlias> = listOf(
        // Doğalgaz
        ProviderAlias("İGDAŞ", "Doğalgaz", "m³", listOf("igdaş", "igdas", "istanbul gaz")),
        ProviderAlias("Başkentgaz", "Doğalgaz", "m³", listOf("başkentgaz", "baskentgaz", "başkent doğalgaz")),
        ProviderAlias("İZGAZ", "Doğalgaz", "m³", listOf("izgaz", "izmit gaz")),
        ProviderAlias("İzmirgaz", "Doğalgaz", "m³", listOf("izmirgaz", "izmir doğalgaz")),
        ProviderAlias("Bursagaz", "Doğalgaz", "m³", listOf("bursagaz", "bursa gaz")),
        ProviderAlias("Esgaz", "Doğalgaz", "m³", listOf("esgaz", "eskişehir gaz")),
        ProviderAlias("Enerya", "Doğalgaz", "m³", listOf("enerya")),
        ProviderAlias("Aksa Doğalgaz", "Doğalgaz", "m³", listOf("aksa doğalgaz", "aksa dogalgaz")),
        ProviderAlias("Palgaz", "Doğalgaz", "m³", listOf("palgaz")),
        ProviderAlias("Samgaz", "Doğalgaz", "m³", listOf("samgaz")),
        ProviderAlias("Kayserigaz", "Doğalgaz", "m³", listOf("kayserigaz")),
        ProviderAlias("Agdaş", "Doğalgaz", "m³", listOf("agdaş", "agdas")),
        ProviderAlias("Armagaz", "Doğalgaz", "m³", listOf("armagaz")),
        ProviderAlias("Torosgaz", "Doğalgaz", "m³", listOf("torosgaz")),
        ProviderAlias("Kargaz", "Doğalgaz", "m³", listOf("kargaz")),

        // Elektrik
        ProviderAlias("Enerjisa", "Elektrik", "kWh", listOf("enerjisa", "enerji sa")),
        ProviderAlias("BEDAŞ", "Elektrik", "kWh", listOf("bedaş", "bedas", "boğaziçi elektrik", "bogazici elektrik")),
        ProviderAlias("AYEDAŞ", "Elektrik", "kWh", listOf("ayedaş", "ayedas", "anadolu yakası elektrik")),
        ProviderAlias("CK Boğaziçi", "Elektrik", "kWh", listOf("ck boğaziçi", "ck bogazici", "ck enerji", "ck akdeniz", "ck çamlıbel", "ck camlibel")),
        ProviderAlias("GDZ Elektrik", "Elektrik", "kWh", listOf("gdz elektrik", "gdz enerji", "gediz elektrik", "gdz")),
        ProviderAlias("Sepaş", "Elektrik", "kWh", listOf("sepaş", "sepas", "sakarya elektrik")),
        ProviderAlias("Toroslar", "Elektrik", "kWh", listOf("toroslar edaş", "toroslar elektrik", "toroslar")),
        ProviderAlias("Aydem", "Elektrik", "kWh", listOf("aydem")),
        ProviderAlias("OEDAŞ", "Elektrik", "kWh", listOf("oedaş", "oedas", "osmangazi elektrik", "oepaş", "oepas")),
        ProviderAlias("Uludağ Elektrik", "Elektrik", "kWh", listOf("uludağ elektrik", "uludag elektrik", "limak uludağ", "uedaş", "uedas")),
        ProviderAlias("Meram Elektrik", "Elektrik", "kWh", listOf("meram elektrik", "mepaş", "mepas", "medaş", "medas")),
        ProviderAlias("Yeşilırmak", "Elektrik", "kWh", listOf("yeşilırmak", "yesilirmak", "yepaş", "yepas", "yedaş", "yedas")),
        ProviderAlias("Dicle Elektrik", "Elektrik", "kWh", listOf("dicle elektrik", "dedaş", "dedas", "depsaş", "depsas")),
        ProviderAlias("Fırat EDAŞ", "Elektrik", "kWh", listOf("fırat edaş", "firat edas", "fırat aksa", "aksa elektrik")),
        ProviderAlias("TREPAŞ", "Elektrik", "kWh", listOf("trepaş", "trepas", "tredaş", "tredas", "trakya elektrik")),
        ProviderAlias("Çoruh Elektrik", "Elektrik", "kWh", listOf("çoruh", "coruh elektrik")),
        ProviderAlias("Aras Elektrik", "Elektrik", "kWh", listOf("aras elektrik", "aras edaş")),
        ProviderAlias("Vangölü Elektrik", "Elektrik", "kWh", listOf("vangölü", "vangolu elektrik", "vepsaş")),
        ProviderAlias("Aksa Elektrik", "Elektrik", "kWh", listOf("aksa elektrik")),
        ProviderAlias("TEDAŞ", "Elektrik", "kWh", listOf("tedaş", "tedas")),

        // Su
        ProviderAlias("İSKİ", "Su", "m³", listOf("iski", "istanbul su")),
        ProviderAlias("ASKİ", "Su", "m³", listOf("aski", "ankara su")),
        ProviderAlias("İZSU", "Su", "m³", listOf("izsu", "izmir su")),
        ProviderAlias("BUSKİ", "Su", "m³", listOf("buski", "bursa su")),
        ProviderAlias("MESKİ", "Su", "m³", listOf("meski", "mersin su")),
        ProviderAlias("ASAT", "Su", "m³", listOf("asat", "antalya su")),
        ProviderAlias("SASKİ", "Su", "m³", listOf("saski", "samsun su", "sakarya su")),
        ProviderAlias("KOSKİ", "Su", "m³", listOf("koski", "konya su")),
        ProviderAlias("GASKİ", "Su", "m³", listOf("gaski", "gaziantep su")),
        ProviderAlias("TESKİ", "Su", "m³", listOf("teski", "tekirdağ su")),
        ProviderAlias("DESKİ", "Su", "m³", listOf("deski", "denizli su")),
        ProviderAlias("MASKİ", "Su", "m³", listOf("maski", "manisa su", "malatya su")),
        ProviderAlias("ESKİ", "Su", "m³", listOf("eskişehir su")),
        ProviderAlias("İSU", "Su", "m³", listOf("kocaeli su", "isu genel")),
        ProviderAlias("KASKİ", "Su", "m³", listOf("kaski", "kayseri su")),
        ProviderAlias("HATSU", "Su", "m³", listOf("hatsu")),
        ProviderAlias("DİSKİ", "Su", "m³", listOf("diski", "diyarbakır su")),
        ProviderAlias("TİSKİ", "Su", "m³", listOf("tiski", "trabzon su")),
        ProviderAlias("MUSKİ", "Su", "m³", listOf("muski", "muğla su")),
        ProviderAlias("ŞUSKİ", "Su", "m³", listOf("şuski", "suski", "şanlıurfa su")),
        ProviderAlias("BASKİ", "Su", "m³", listOf("baski", "balıkesir su")),

        // İnternet
        ProviderAlias("Superonline", "İnternet", "GB", listOf("superonline", "turkcell superonline")),
        ProviderAlias("Türksat Kablonet", "İnternet", "GB", listOf("kablonet", "türksat", "turksat", "uydunet")),
        ProviderAlias("TurkNet", "İnternet", "GB", listOf("turknet", "turk net", "gigafiber")),
        ProviderAlias("Millenicom", "İnternet", "GB", listOf("millenicom")),
        ProviderAlias("Netspeed", "İnternet", "GB", listOf("netspeed")),
        ProviderAlias("Türk Telekom", "İnternet", "GB", listOf("ttnet", "türk telekom", "turk telekom", "ttnet a.ş")),

        // Telefon / Mobil
        ProviderAlias("Turkcell", "Telefon", "GB", listOf("turkcell", "tcell")),
        ProviderAlias("Vodafone", "Telefon", "GB", listOf("vodafone")),
        ProviderAlias("BİMcell", "Telefon", "GB", listOf("bimcell", "bim cell")),
        ProviderAlias("PTTcell", "Telefon", "GB", listOf("pttcell", "ptt cell")),
        ProviderAlias("Netgsm", "Telefon", "GB", listOf("netgsm")),

        // TV / Abonelik
        ProviderAlias("Digiturk", "Abonelik", "Adet", listOf("digiturk", "digitürk", "beın", "bein connect", "tod tv")),
        ProviderAlias("D-Smart", "Abonelik", "Adet", listOf("d-smart", "dsmart")),
        ProviderAlias("Tivibu", "Abonelik", "Adet", listOf("tivibu")),
        ProviderAlias("Netflix", "Abonelik", "Adet", listOf("netflix")),
        ProviderAlias("Spotify", "Abonelik", "Adet", listOf("spotify")),
        ProviderAlias("Exxen", "Abonelik", "Adet", listOf("exxen")),
        ProviderAlias("YouTube Premium", "Abonelik", "Adet", listOf("youtube premium", "youtube")),
        ProviderAlias("Amazon Prime", "Abonelik", "Adet", listOf("amazon prime", "prime video")),
        ProviderAlias("Disney+", "Abonelik", "Adet", listOf("disney+", "disney plus")),
        ProviderAlias("BluTV", "Abonelik", "Adet", listOf("blutv"))
    )

    private fun normalizeTr(input: String): String =
        input.trim()
            .lowercase(java.util.Locale("tr", "TR"))
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("\\s+"), " ")

    fun normalizeUtilityCategory(rawCategory: String?): String {
        val norm = normalizeTr(rawCategory.orEmpty())
        return when {
            norm.contains("dogalgaz") || norm.contains("dogal gaz") || norm.contains("natural gas") -> "Doğalgaz"
            norm.contains("elektrik") || norm.contains("electric") || norm.contains("enerji") -> "Elektrik"
            norm == "su" || norm.contains("su fatura") || norm == "water" || norm.contains("kanalizasyon") -> "Su"
            norm.contains("internet") || norm.contains("fiber") || norm.contains("broadband") || norm.contains("adsl") -> "İnternet"
            norm.contains("telefon") || norm.contains("mobil") || norm.contains("cep") || norm.contains("gsm") || norm.contains("phone") -> "Telefon"
            norm.contains("abonelik") || norm.contains("subscription") || norm.contains("tv") -> "Abonelik"
            norm.contains("kira") && !norm.contains("gelir") -> "Kira"
            norm.contains("aidat") -> "Aidat"
            norm.contains("sigorta") -> "Sigorta"
            else -> rawCategory?.trim().orEmpty()
        }
    }

    fun normalizeUnit(rawUnit: String?, category: String): String {
        val u = normalizeTr(rawUnit.orEmpty())
        return when {
            u in listOf("kwh", "kw/h", "kwsa", "kw") -> "kWh"
            u in listOf("m3", "m³", "sm3", "sm³", "metrekup", "ton") -> "m³"
            u in listOf("gb", "gigabyte") -> "GB"
            u in listOf("mb", "megabyte") -> "MB"
            u in listOf("dk", "dakika", "min") -> "dk"
            u in listOf("adet", "pcs") -> "Adet"
            !rawUnit.isNullOrBlank() -> rawUnit.trim().take(8)
            else -> defaultUnitForCategory(category)
        }
    }

    fun detectUtility(
        merchantOrTitle: String,
        categoryHint: String? = null,
        explicitProvider: String? = null,
        extraHint: String = ""
    ): DetectedUtilityInfo? {
        val normalizedCat = normalizeUtilityCategory(categoryHint)
        val primaryNorm = normalizeTr(listOfNotNull(explicitProvider, merchantOrTitle).joinToString(" "))
        val extraNorm = normalizeTr(extraHint)
        val combinedNorm = listOf(primaryNorm, extraNorm).filter { it.isNotBlank() }.joinToString(" ")

        fun matchesAlias(haystack: String, alias: String): Boolean {
            if (haystack.isBlank()) return false
            val nAlias = normalizeTr(alias)
            if (nAlias.isBlank()) return false
            return Regex("(^|[^a-z0-9])${Regex.escape(nAlias)}([^a-z0-9]|$)").containsMatchIn(haystack)
        }

        val waterDocHint = listOf(
            "su bedeli", "atik su", "insani su hakki", "su birim fiyat", "su kdv",
            "su ve kanalizasyon", "su idaresi", "su faturasi", "suprotokolu"
        ).any { combinedNorm.contains(it) }
        val gasDocHint = listOf(
            "dogalgaz", "dogal gaz", "gaz dagitim", "sm3", "kalorifik", "duzeltilmis hacim",
            "tuketim bedeli sm3", "dogalgaz tuketim"
        ).any { combinedNorm.contains(it) }
        val electricDocHint = listOf(
            "elektrik", "kwh", "aktif enerji", "perakende satis", "dagitim bedeli",
            "gunduz tuketim", "puant", "gece tuketim"
        ).any { combinedNorm.contains(it) }
        val internetHint = listOf("fiber", "ev internet", "evde internet", "adsl", "vdsl", "kablonet", "superonline", "turknet", "ttnet", "gigafiber", "genisbant")
            .any { combinedNorm.contains(it) }
        val mobileHint = listOf("mobil", "cep telefon", "gsm", "faturali hat", "tarife", "sms", "dakika")
            .any { combinedNorm.contains(it) }

        fun pickAlias(haystack: String, preferredCategory: String? = null): ProviderAlias? {
            if (haystack.isBlank()) return null
            val matches = providerAliases.filter { pa -> pa.aliases.any { matchesAlias(haystack, it) } }
            if (matches.isEmpty()) return null
            if (preferredCategory != null) {
                matches.firstOrNull { it.category == preferredCategory }?.let { return it }
            }
            return matches.first()
        }

        val docPreferredCategory = when {
            waterDocHint && !gasDocHint && !electricDocHint -> "Su"
            gasDocHint && !waterDocHint && !electricDocHint -> "Doğalgaz"
            electricDocHint && !waterDocHint && !gasDocHint -> "Elektrik"
            internetHint && !waterDocHint && !gasDocHint && !electricDocHint -> "İnternet"
            mobileHint && !waterDocHint && !gasDocHint && !electricDocHint -> "Telefon"
            else -> null
        }

        // Priority 1: explicit provider or merchant header text (avoids tax-office/address false matches)
        // Priority 2: full body text, disambiguated by consumption/billing keywords
        val matchedAlias = pickAlias(primaryNorm, docPreferredCategory)
            ?: pickAlias(extraNorm, docPreferredCategory)

        if (matchedAlias != null) {
            val resolvedCategory = when {
                matchedAlias.canonicalName in listOf("Türk Telekom", "Turkcell", "Vodafone") && internetHint -> "İnternet"
                matchedAlias.canonicalName in listOf("Türk Telekom", "Turkcell", "Vodafone") && mobileHint -> "Telefon"
                normalizedCat in listOf("İnternet", "Telefon") && matchedAlias.canonicalName in listOf("Türk Telekom", "Turkcell", "Vodafone") -> normalizedCat
                else -> matchedAlias.category
            }
            return DetectedUtilityInfo(
                category = resolvedCategory,
                provider = matchedAlias.canonicalName,
                defaultUnit = defaultUnitForCategory(resolvedCategory),
                isRegular = true
            )
        }

        // Keyword fallback when brand is regional/custom
        val keywordCat = when {
            waterDocHint -> "Su"
            gasDocHint -> "Doğalgaz"
            electricDocHint || combinedNorm.contains("enerji a.s") -> "Elektrik"
            internetHint -> "İnternet"
            mobileHint -> "Telefon"
            isUtilityCategory(normalizedCat) -> normalizedCat
            else -> null
        } ?: return null

        val cleanProvider = explicitProvider?.trim()?.takeIf { it.isNotBlank() }
            ?: merchantOrTitle.trim()
                .replace(Regex("(?i)\\s*(a\\.ş\\.?|a\\.s\\.?|ltd\\.?|şti\\.?|sti\\.?|san\\.?|tic\\.?|ve|perakende|satış|satis|dağıtım|dagitim|hizmetleri|faturası|faturasi|fatura).*$"), "")
                .trim()
                .take(40)
                .takeIf { it.isNotBlank() }

        return DetectedUtilityInfo(
            category = keywordCat,
            provider = cleanProvider,
            defaultUnit = defaultUnitForCategory(keywordCat),
            isRegular = true
        )
    }

    fun matchesProviderFilter(
        providerFilter: String,
        txProvider: String?,
        txTitle: String,
        txCategory: String
    ): Boolean {
        val targetNorm = normalizeTr(providerFilter)
        if (targetNorm.isBlank()) return true
        val txProvNorm = normalizeTr(txProvider.orEmpty())
        if (txProvNorm == targetNorm) return true
        if (txProvNorm.isNotBlank() && (txProvNorm.contains(targetNorm) || targetNorm.contains(txProvNorm))) return true
        val targetCanonical = detectUtility(providerFilter, txCategory, providerFilter)?.provider
        val txCanonical = detectUtility(txTitle, txCategory, txProvider)?.provider
        if (!targetCanonical.isNullOrBlank() && !txCanonical.isNullOrBlank() &&
            normalizeTr(targetCanonical) == normalizeTr(txCanonical)
        ) {
            return true
        }
        if (txProvNorm.isBlank() && normalizeTr(txTitle).contains(targetNorm)) return true
        return false
    }

    fun providersForCategory(category: String): List<UtilityBrandSpec> {
        val norm = normalizeTr(category)
        return when {
            norm.contains("gaz") -> allBrands.filter { it.categoryHint == "Doğalgaz" }
            norm.contains("elektrik") -> allBrands.filter { it.categoryHint == "Elektrik" }
            norm == "su" || norm.contains("water") -> allBrands.filter { it.categoryHint == "Su" }
            norm.contains("internet") -> allBrands.filter { it.categoryHint == "İnternet" || it.name in listOf("Turkcell", "Vodafone") }
            norm.contains("telefon") || norm.contains("phone") -> allBrands.filter { it.categoryHint == "Telefon" || it.name == "Türk Telekom" }
            norm.contains("abonelik") || norm.contains("sub") -> allBrands.filter { it.categoryHint == "Abonelik" }
            else -> emptyList()
        }
    }

    fun defaultUnitForCategory(category: String): String {
        val norm = normalizeTr(category)
        return when {
            norm.contains("elektrik") -> "kWh"
            norm.contains("gaz") || norm == "su" || norm.contains("water") -> "m³"
            norm.contains("internet") || norm.contains("telefon") || norm.contains("phone") -> "GB"
            norm.contains("abonelik") || norm.contains("sub") -> "Adet"
            else -> "Birim"
        }
    }

    fun isUtilityCategory(category: String): Boolean {
        val norm = normalizeTr(category)
        return norm.contains("dogalgaz") || norm.contains("dogal gaz") || norm.contains("natural gas") ||
            norm.contains("elektrik") || norm.contains("electric") ||
            norm == "su" || norm == "water" ||
            norm.contains("internet") || norm.contains("telefon") || norm.contains("phone") ||
            norm.contains("abonelik") || norm.contains("subscription") || norm.contains("fatura")
    }

    fun resolve(provider: String?, category: String): UtilityBrandSpec {
        val p = normalizeTr(provider.orEmpty())
        allBrands.firstOrNull {
            val bn = normalizeTr(it.name)
            bn == p || (p.isNotBlank() && (p.contains(bn) || bn.contains(p)))
        }?.let { return it }
        val cat = normalizeTr(category)
        return when {
            cat.contains("gaz") -> UtilityBrandSpec(provider ?: "Doğalgaz", "GAZ", Color(0xFFEA580C), Color(0xFFFB923C), "Doğalgaz", "m³", Icons.Rounded.LocalFireDepartment)
            cat.contains("elektrik") || cat.contains("electric") -> UtilityBrandSpec(provider ?: "Elektrik", "ELK", Color(0xFFD97706), Color(0xFFFBBF24), "Elektrik", "kWh", Icons.Rounded.Bolt)
            cat == "su" || cat == "water" -> UtilityBrandSpec(provider ?: "Su", "SU", Color(0xFF0284C7), Color(0xFF38BDF8), "Su", "m³", Icons.Rounded.WaterDrop)
            cat.contains("internet") -> UtilityBrandSpec(provider ?: "İnternet", "NET", Color(0xFF1D4ED8), Color(0xFF60A5FA), "İnternet", "GB", Icons.Rounded.Wifi)
            cat.contains("telefon") || cat.contains("phone") -> UtilityBrandSpec(provider ?: "Telefon", "TEL", Color(0xFF7C3AED), Color(0xFFA78BFA), "Telefon", "GB", Icons.Rounded.PhoneAndroid)
            else -> UtilityBrandSpec(provider ?: "Fatura", "FTR", Color(0xFF0F766E), Color(0xFF2DD4BF), "Fatura", "Birim", Icons.Rounded.Receipt)
        }
    }
}

@Composable
fun UtilityBrandBadge(
    provider: String?,
    category: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val spec = UtilityBrandCatalog.resolve(provider, category)
    UtilityBrandBadge(
        spec = spec,
        showCode = !provider.isNullOrBlank(),
        size = size,
        modifier = modifier
    )
}

@Composable
fun UtilityBrandBadge(
    spec: UtilityBrandSpec,
    showCode: Boolean = true,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val corner = (size * 0.28f).coerceIn(7.dp, 12.dp)
    val shape = RoundedCornerShape(corner)
    val compact = size <= 30.dp
    val fontSize = when {
        compact && spec.shortCode.length <= 3 -> 8.5.sp
        compact && spec.shortCode.length == 4 -> 7.sp
        compact -> 6.sp
        spec.shortCode.length <= 3 -> 11.sp
        spec.shortCode.length == 4 -> 9.sp
        else -> 7.5.sp
    }
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(spec.primaryColor, spec.secondaryColor.copy(alpha = 0.85f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showCode && spec.shortCode.length <= 5) {
                Text(
                    text = spec.shortCode,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fontSize,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.name,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UtilityProviderDropdownField(
    value: String,
    category: String,
    presets: List<UtilityBrandSpec>,
    onValueChange: (String) -> Unit,
    onPresetSelected: (UtilityBrandSpec) -> Unit,
    placeholderText: String = "",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val trimmed = value.trim()
    val isExactPreset = remember(trimmed, presets) {
        presets.any { it.name.equals(trimmed, ignoreCase = true) }
    }
    val displayedPresets = remember(trimmed, presets, isExactPreset) {
        if (trimmed.isBlank() || isExactPreset) {
            presets
        } else {
            val filtered = presets.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.shortCode.contains(trimmed, ignoreCase = true)
            }
            filtered.ifEmpty { presets }
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded && presets.isNotEmpty(),
        onExpandedChange = { if (presets.isNotEmpty()) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                if (presets.isNotEmpty()) expanded = true
            },
            placeholder = if (placeholderText.isNotBlank()) {
                { Text(placeholderText, maxLines = 1) }
            } else null,
            leadingIcon = {
                UtilityBrandBadge(
                    provider = value.ifBlank { null },
                    category = category,
                    size = 28.dp
                )
            },
            trailingIcon = if (presets.isNotEmpty()) {
                { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryEditable)
                .testTag("utility_provider_dropdown")
        )
        if (presets.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 300.dp)
            ) {
                displayedPresets.forEach { spec ->
                    val selected = value.equals(spec.name, ignoreCase = true)
                    DropdownMenuItem(
                        leadingIcon = {
                            UtilityBrandBadge(spec = spec, showCode = true, size = 28.dp)
                        },
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = spec.name,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                                if (spec.defaultUnit.isNotBlank()) {
                                    Text(
                                        text = spec.defaultUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onPresetSelected(spec)
                            expanded = false
                        },
                        modifier = Modifier.testTag("utility_provider_option_${spec.shortCode.lowercase()}")
                    )
                }
            }
        }
    }
}
