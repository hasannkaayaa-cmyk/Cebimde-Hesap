package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CarRepair
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DebtDirection

data class CategoryIconSpec(
    val icon: ImageVector,
    val color: Color
)

object CategoryIconCatalog {
    val selectableIcons: List<Pair<String, CategoryIconSpec>> = listOf(
        "CATEGORY" to CategoryIconSpec(Icons.Rounded.Category, Color(0xFF6366F1)),
        "SHOPPING" to CategoryIconSpec(Icons.Rounded.ShoppingCart, Color(0xFF16A34A)),
        "FOOD" to CategoryIconSpec(Icons.Rounded.Restaurant, Color(0xFFF97316)),
        "HOME" to CategoryIconSpec(Icons.Rounded.Home, Color(0xFF0F766E)),
        "CAR" to CategoryIconSpec(Icons.Rounded.DirectionsCar, Color(0xFF0D9488)),
        "HEALTH" to CategoryIconSpec(Icons.Rounded.MedicalServices, Color(0xFFE11D48)),
        "SCHOOL" to CategoryIconSpec(Icons.Rounded.School, Color(0xFF4F46E5)),
        "WORK" to CategoryIconSpec(Icons.Rounded.Work, Color(0xFF2563EB)),
        "WALLET" to CategoryIconSpec(Icons.Rounded.AccountBalanceWallet, Color(0xFF059669)),
        "GIFT" to CategoryIconSpec(Icons.Rounded.CardGiftcard, Color(0xFFD97706)),
        "TRENDING" to CategoryIconSpec(Icons.Rounded.TrendingUp, Color(0xFF16A34A)),
        "SUBS" to CategoryIconSpec(Icons.Rounded.Subscriptions, Color(0xFF9333EA)),
        "BOLT" to CategoryIconSpec(Icons.Rounded.Bolt, Color(0xFFD97706)),
        "WATER" to CategoryIconSpec(Icons.Rounded.WaterDrop, Color(0xFF0284C7)),
        "WIFI" to CategoryIconSpec(Icons.Rounded.Wifi, Color(0xFF1D4ED8)),
        "PHONE" to CategoryIconSpec(Icons.Rounded.PhoneAndroid, Color(0xFF7C3AED)),
        "FAMILY" to CategoryIconSpec(Icons.Rounded.FamilyRestroom, Color(0xFF0284C7)),
        "REPAIR" to CategoryIconSpec(Icons.Rounded.HomeRepairService, Color(0xFFB45309)),
        "SELL" to CategoryIconSpec(Icons.Rounded.Sell, Color(0xFF7C3AED)),
        "SAVINGS" to CategoryIconSpec(Icons.Rounded.Savings, Color(0xFF0F766E)),
        "CLOTHES" to CategoryIconSpec(Icons.Rounded.Checkroom, Color(0xFFDB2777)),
        "GAVEL" to CategoryIconSpec(Icons.Rounded.Gavel, Color(0xFF7C2D12))
    )

    private var customIconByName: Map<String, String> = emptyMap()

    fun updateCustomIcons(entries: List<com.example.model.CustomCategory>) {
        customIconByName = entries.associate { it.name.trim().lowercase() to it.iconKey }
    }

    fun resolveByKey(iconKey: String?): CategoryIconSpec =
        selectableIcons.firstOrNull { it.first.equals(iconKey, ignoreCase = true) }?.second
            ?: CategoryIconSpec(Icons.Rounded.Category, Color(0xFF6366F1))

    fun resolve(category: String): CategoryIconSpec {
        val norm = category.trim().lowercase()
        customIconByName[norm]?.let { return resolveByKey(it) }
        return when {
            // Regular & Utility Expenses
            norm.contains("doğalgaz") || norm.contains("dogalgaz") || norm.contains("natural gas") ->
                CategoryIconSpec(Icons.Rounded.LocalFireDepartment, Color(0xFFEA580C))
            norm.contains("elektrik") || norm.contains("electric") ->
                CategoryIconSpec(Icons.Rounded.Bolt, Color(0xFFD97706))
            norm == "su" || norm == "water" ->
                CategoryIconSpec(Icons.Rounded.WaterDrop, Color(0xFF0284C7))
            norm.contains("internet") ->
                CategoryIconSpec(Icons.Rounded.Wifi, Color(0xFF1D4ED8))
            norm.contains("telefon") || norm.contains("phone") ->
                CategoryIconSpec(Icons.Rounded.PhoneAndroid, Color(0xFF7C3AED))
            norm == "kira" || norm == "rent" ->
                CategoryIconSpec(Icons.Rounded.Home, Color(0xFF0F766E))
            norm.contains("aidat") || norm.contains("hoa") || norm.contains("dues") ->
                CategoryIconSpec(Icons.Rounded.Apartment, Color(0xFF4338CA))
            norm.contains("aile gideri") || norm.contains("family expense") ->
                CategoryIconSpec(Icons.Rounded.FamilyRestroom, Color(0xFF0284C7))
            norm.contains("sigorta") || norm.contains("insurance") ->
                CategoryIconSpec(Icons.Rounded.HealthAndSafety, Color(0xFF059669))
            norm.contains("abonelik") || norm.contains("subscription") ->
                CategoryIconSpec(Icons.Rounded.Subscriptions, Color(0xFF9333EA))

            // Irregular Expenses (All explicit user categories)
            norm.contains("sağlık") || norm.contains("saglik") || norm.contains("health") ->
                CategoryIconSpec(Icons.Rounded.MedicalServices, Color(0xFFE11D48))
            norm.contains("market") || norm.contains("grocer") ->
                CategoryIconSpec(Icons.Rounded.ShoppingCart, Color(0xFF16A34A))
            norm.contains("hukuk") || norm.contains("legal") ->
                CategoryIconSpec(Icons.Rounded.Gavel, Color(0xFF7C2D12))
            norm.contains("eğitim") || norm.contains("egitim") || norm.contains("education") ->
                CategoryIconSpec(Icons.Rounded.School, Color(0xFF4F46E5))
            norm.contains("kıyafet") || norm.contains("kiyafet") || norm.contains("clothing") ->
                CategoryIconSpec(Icons.Rounded.Checkroom, Color(0xFFDB2777))
            norm.contains("yeme") || norm.contains("içme") || norm.contains("dining") ->
                CategoryIconSpec(Icons.Rounded.Restaurant, Color(0xFFF97316))
            norm.contains("ev tamir") || norm.contains("home repair") ->
                CategoryIconSpec(Icons.Rounded.HomeRepairService, Color(0xFFB45309))
            norm.contains("araç tamir") || norm.contains("arac tamir") || norm.contains("auto repair") ->
                CategoryIconSpec(Icons.Rounded.CarRepair, Color(0xFF1E40AF))
            norm.contains("otopark") || norm.contains("parking") ->
                CategoryIconSpec(Icons.Rounded.LocalParking, Color(0xFF2563EB))
            norm.contains("ulaşım") || norm.contains("ulasim") || norm.contains("transport") ->
                CategoryIconSpec(Icons.Rounded.DirectionsCar, Color(0xFF0D9488))
            norm.contains("nakit çekim") || norm.contains("cash withdrawal") ->
                CategoryIconSpec(Icons.Rounded.Payments, Color(0xFF047857))
            norm.contains("harçlık") || norm.contains("harclik") || norm.contains("allowance") ->
                CategoryIconSpec(Icons.Rounded.Wallet, Color(0xFFCA8A04))
            norm == "diğer" || norm == "diger" || norm == "other" ->
                CategoryIconSpec(Icons.Rounded.Category, Color(0xFF6366F1))

            // Income categories
            norm.contains("maaş") || norm.contains("maas") || norm.contains("salary") || norm.contains("emekli") || norm.contains("pension") ->
                CategoryIconSpec(Icons.Rounded.AccountBalanceWallet, Color(0xFF059669))
            norm.contains("kira geliri") || norm.contains("rental income") ->
                CategoryIconSpec(Icons.Rounded.Home, Color(0xFF0D9488))
            norm.contains("faiz") || norm.contains("temettü") || norm.contains("dividend") || norm.contains("interest") ->
                CategoryIconSpec(Icons.Rounded.TrendingUp, Color(0xFF16A34A))
            norm.contains("aile geliri") || norm.contains("family income") ->
                CategoryIconSpec(Icons.Rounded.FamilyRestroom, Color(0xFF0284C7))
            norm.contains("danışmanlık") || norm.contains("freelance") || norm.contains("consult") || norm.contains("ek iş") ->
                CategoryIconSpec(Icons.Rounded.Work, Color(0xFF2563EB))
            norm.contains("hediye") || norm.contains("gift") || norm.contains("prim") || norm.contains("bonus") ->
                CategoryIconSpec(Icons.Rounded.CardGiftcard, Color(0xFFD97706))
            norm.contains("satış") || norm.contains("sale") ->
                CategoryIconSpec(Icons.Rounded.Sell, Color(0xFF7C3AED))
            norm.contains("iade") || norm.contains("refund") ->
                CategoryIconSpec(Icons.Rounded.Savings, Color(0xFF0F766E))
            else ->
                CategoryIconSpec(Icons.Rounded.ReceiptLong, Color(0xFF64748B))
        }
    }
}

@Composable
fun CategoryIconBadge(
    category: String,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier
) {
    val spec = CategoryIconCatalog.resolve(category)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = spec.color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, spec.color.copy(alpha = 0.36f)),
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            spec.color.copy(alpha = 0.22f),
                            spec.color.copy(alpha = 0.08f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = category,
                tint = spec.color,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun DebtDirectionIconBadge(
    direction: DebtDirection,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val (icon, color, label) = when (direction) {
        DebtDirection.LOAN -> Triple(Icons.Rounded.AccountBalance, Color(0xFF2563EB), "Banka Kredisi")
        DebtDirection.LENT -> Triple(Icons.Rounded.Handshake, Color(0xFF059669), "Alacak")
        DebtDirection.BORROWED -> Triple(Icons.Rounded.MoneyOff, Color(0xFFD97706), "Borç")
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.36f)),
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            color.copy(alpha = 0.22f),
                            color.copy(alpha = 0.08f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}
