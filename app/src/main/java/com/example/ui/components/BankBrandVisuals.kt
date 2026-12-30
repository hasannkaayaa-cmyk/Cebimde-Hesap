package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

data class BankBrandSpec(
    val id: String,
    val displayName: String,
    val shortCode: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val cardSeriesName: String? = null
)

object BankBrandCatalog {
    val presetBanks = listOf(
        "Garanti BBVA",
        "Yapı Kredi",
        "İş Bankası",
        "Akbank",
        "Ziraat Bankası",
        "QNB Finansbank",
        "VakıfBank",
        "Halkbank",
        "Enpara",
        "DenizBank",
        "TEB",
        "Kuveyt Türk",
        "ING",
        "Papara"
    )

    fun resolve(bankName: String, accountName: String = ""): BankBrandSpec {
        val hay = "$bankName $accountName".lowercase(Locale("tr", "TR"))
        return when {
            hay.contains("garanti") || hay.contains("bonus") || hay.contains("flexi") || hay.contains("shop&fly") ->
                BankBrandSpec(
                    id = "garanti",
                    displayName = "Garanti BBVA",
                    shortCode = "GB",
                    primaryColor = Color(0xFF006D38),
                    secondaryColor = Color(0xFF004826),
                    accentColor = Color(0xFF65D072),
                    cardSeriesName = if (hay.contains("bonus")) "Bonus" else null
                )
            hay.contains("yapı kredi") || hay.contains("yapi kredi") || hay.contains("world") || hay.contains("adios") ->
                BankBrandSpec(
                    id = "yapikredi",
                    displayName = "Yapı Kredi",
                    shortCode = "YK",
                    primaryColor = Color(0xFF003B7E),
                    secondaryColor = Color(0xFF001F4D),
                    accentColor = Color(0xFF56A8FF),
                    cardSeriesName = if (hay.contains("world")) "World" else null
                )
            hay.contains("iş bank") || hay.contains("is bank") || hay.contains("maximum") || hay.contains("maxima") ->
                BankBrandSpec(
                    id = "isbank",
                    displayName = "İş Bankası",
                    shortCode = "İŞ",
                    primaryColor = Color(0xFF0D2E6E),
                    secondaryColor = Color(0xFF071A42),
                    accentColor = Color(0xFFF59E0B),
                    cardSeriesName = if (hay.contains("maximum")) "Maximum" else null
                )
            hay.contains("akbank") || hay.contains("axess") || hay.contains("wings") ->
                BankBrandSpec(
                    id = "akbank",
                    displayName = "Akbank",
                    shortCode = "AK",
                    primaryColor = Color(0xFFD90429),
                    secondaryColor = Color(0xFF7D0216),
                    accentColor = Color(0xFFFFB703),
                    cardSeriesName = when {
                        hay.contains("wings") -> "Wings"
                        hay.contains("axess") -> "Axess"
                        else -> null
                    }
                )
            hay.contains("ziraat") || hay.contains("bankkart") ->
                BankBrandSpec(
                    id = "ziraat",
                    displayName = "Ziraat Bankası",
                    shortCode = "ZB",
                    primaryColor = Color(0xFFCC1228),
                    secondaryColor = Color(0xFF7B0B17),
                    accentColor = Color(0xFFFBBF24),
                    cardSeriesName = if (hay.contains("bankkart")) "Bankkart" else null
                )
            hay.contains("qnb") || hay.contains("finans") ->
                BankBrandSpec(
                    id = "qnb",
                    displayName = "QNB",
                    shortCode = "QNB",
                    primaryColor = Color(0xFF6B0F4C),
                    secondaryColor = Color(0xFF3A0629),
                    accentColor = Color(0xFFE879F9),
                    cardSeriesName = if (hay.contains("cardfinans")) "CardFinans" else null
                )
            hay.contains("vakıf") || hay.contains("vakif") ->
                BankBrandSpec(
                    id = "vakif",
                    displayName = "VakıfBank",
                    shortCode = "VB",
                    primaryColor = Color(0xFF9A6700),
                    secondaryColor = Color(0xFF3E2D05),
                    accentColor = Color(0xFFFACC15),
                    cardSeriesName = if (hay.contains("world")) "Vakıf World" else null
                )
            hay.contains("halk") || hay.contains("paraf") ->
                BankBrandSpec(
                    id = "halkbank",
                    displayName = "Halkbank",
                    shortCode = "HB",
                    primaryColor = Color(0xFF005B9F),
                    secondaryColor = Color(0xFF00325A),
                    accentColor = Color(0xFF38BDF8),
                    cardSeriesName = if (hay.contains("paraf")) "Paraf" else null
                )
            hay.contains("enpara") ->
                BankBrandSpec(
                    id = "enpara",
                    displayName = "Enpara",
                    shortCode = "EN",
                    primaryColor = Color(0xFF6D28D9),
                    secondaryColor = Color(0xFF3B0764),
                    accentColor = Color(0xFFC4B5FD)
                )
            hay.contains("deniz") ->
                BankBrandSpec(
                    id = "deniz",
                    displayName = "DenizBank",
                    shortCode = "DB",
                    primaryColor = Color(0xFF004F8B),
                    secondaryColor = Color(0xFF00284D),
                    accentColor = Color(0xFFEF4444)
                )
            hay.contains("teb") || hay.contains("cepteteb") ->
                BankBrandSpec(
                    id = "teb",
                    displayName = "TEB",
                    shortCode = "TEB",
                    primaryColor = Color(0xFF007B4E),
                    secondaryColor = Color(0xFF004129),
                    accentColor = Color(0xFF34D399)
                )
            hay.contains("kuveyt") || hay.contains("sağlam") || hay.contains("saglam") ->
                BankBrandSpec(
                    id = "kuveyt",
                    displayName = "Kuveyt Türk",
                    shortCode = "KT",
                    primaryColor = Color(0xFF046A50),
                    secondaryColor = Color(0xFF02382A),
                    accentColor = Color(0xFFD97706)
                )
            hay.contains("ing") ->
                BankBrandSpec(
                    id = "ing",
                    displayName = "ING",
                    shortCode = "ING",
                    primaryColor = Color(0xFFD95B00),
                    secondaryColor = Color(0xFF7C2D12),
                    accentColor = Color(0xFFFDBA74)
                )
            hay.contains("papara") ->
                BankBrandSpec(
                    id = "papara",
                    displayName = "Papara",
                    shortCode = "PP",
                    primaryColor = Color(0xFF1F2430),
                    secondaryColor = Color(0xFF0B0E14),
                    accentColor = Color(0xFFA78BFA)
                )
            else ->
                BankBrandSpec(
                    id = "generic",
                    displayName = bankName.ifBlank { "Banka" },
                    shortCode = bankName.trim().take(2).uppercase(Locale("tr", "TR")).ifBlank { "BK" },
                    primaryColor = Color(0xFF2B3548),
                    secondaryColor = Color(0xFF171C26),
                    accentColor = Color(0xFF93C5FD)
                )
        }
    }
}

@Composable
fun BankLogoBadge(
    brand: BankBrandSpec,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = brand.primaryColor,
        shadowElevation = 2.dp,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                when (brand.id) {
                    "garanti" -> {
                        // Clover-style dual arc motif
                        drawCircle(
                            color = brand.accentColor.copy(alpha = 0.25f),
                            radius = w * 0.34f,
                            center = Offset(w * 0.5f, h * 0.5f)
                        )
                        drawCircle(
                            color = brand.accentColor,
                            radius = w * 0.28f,
                            center = Offset(w * 0.5f, h * 0.5f),
                            style = Stroke(width = w * 0.08f)
                        )
                    }
                    "ziraat" -> {
                        val diamond = Path().apply {
                            moveTo(w * 0.5f, h * 0.14f)
                            lineTo(w * 0.86f, h * 0.5f)
                            lineTo(w * 0.5f, h * 0.86f)
                            lineTo(w * 0.14f, h * 0.5f)
                            close()
                        }
                        drawPath(diamond, color = brand.accentColor.copy(alpha = 0.28f))
                    }
                    "akbank", "yapikredi" -> {
                        drawRoundRect(
                            color = brand.accentColor.copy(alpha = 0.28f),
                            topLeft = Offset(w * 0.14f, h * 0.14f),
                            size = Size(w * 0.72f, h * 0.72f),
                            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                            style = Stroke(width = w * 0.07f)
                        )
                    }
                    else -> {
                        drawArc(
                            color = brand.accentColor.copy(alpha = 0.35f),
                            startAngle = -35f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(w * 0.12f, h * 0.12f),
                            size = Size(w * 0.76f, h * 0.76f),
                            style = Stroke(width = w * 0.07f)
                        )
                    }
                }
            }
            Text(
                text = brand.shortCode,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.33f).sp,
                letterSpacing = (-0.5).sp
            )
        }
    }
}
