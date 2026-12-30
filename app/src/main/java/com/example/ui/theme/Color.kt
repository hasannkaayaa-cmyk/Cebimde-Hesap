package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Parlament Mavisi (Parliament Blue) Primary & Modern Multi-Tone Palette
val ParliamentBluePrimary = Color(0xFF163A8A)
val ParliamentBlueBright = Color(0xFF2554C7)
val ParliamentBlueDeep = Color(0xFF0E2561)
val ParliamentBlueDark = Color(0xFF081229)
val ParliamentBlueLight = Color(0xFF7CA9FF)
val SkyCyanAccent = Color(0xFF0EA5E9)

val MidnightBlackPrimary = Color(0xFF1E222B)
val MidnightBlackDeep = Color(0xFF050608)
val LightGrayAccent = Color(0xFFD6DAE2)
val SlateGrayPrimary = Color(0xFF39414E)

val EmeraldPrimary = Color(0xFF0A6B4D)
val EmeraldDark = Color(0xFF053D2C)
val EmeraldDeep = Color(0xFF04291E)
val EmeraldLight = Color(0xFF42D392)
val EmeraldContainerLight = Color(0xFFD7F5E8)
val EmeraldContainerDark = Color(0xFF0E372A)

val GoldAccent = Color(0xFFD4A017)
val GoldLight = Color(0xFFF6D97E)
val GoldContainerLight = Color(0xFFFFF4D1)
val GoldContainerDark = Color(0xFF382C09)

val SapphirePrimary = Color(0xFF1D4ED8)
val SapphireLight = Color(0xFF60A5FA)
val CoralPrimary = Color(0xFFD94848)
val CoralLight = Color(0xFFFCA5A5)
val IndigoPrimary = Color(0xFF5B21B6)
val IndigoLight = Color(0xFFA78BFA)
val TealPrimary = Color(0xFF0D9488)
val TealLight = Color(0xFF2DD4BF)

// Surface & Neutrals - Sleek Ice-Slate (Light) & Deep Royal Navy (Dark) instead of flat black/gray
val LightBackground = Color(0xFFF0F4FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE1E9F6)
val LightOutline = Color(0xFFB3C3DF)
val LightOnSurface = Color(0xFF0D172A)
val LightOnSurfaceMuted = Color(0xFF475569)

val DarkBackground = Color(0xFF070D1A)
val DarkSurface = Color(0xFF0F182C)
val DarkSurfaceVariant = Color(0xFF182542)
val DarkOutline = Color(0xFF324670)
val DarkOnSurface = Color(0xFFF1F5FF)
val DarkOnSurfaceMuted = Color(0xFFA8B8D8)

// Semantic Finance Colors
val IncomeGreen = Color(0xFF16A34A)
val IncomeGreenDark = Color(0xFF4ADE80)
val ExpenseRed = Color(0xFFDC2626)
val ExpenseRedDark = Color(0xFFF87171)
val WarningAmber = Color(0xFFD97706)
val WarningAmberDark = Color(0xFFFBBF24)
val InfoBlue = Color(0xFF2563EB)
val InfoBlueDark = Color(0xFF60A5FA)

enum class AccentColorPreset(
    val key: String,
    val label: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val secondary: Color
) {
    PARLIAMENT_BLUE("PARLIAMENT_BLUE", "Parlament Mavisi", ParliamentBluePrimary, ParliamentBlueLight, SkyCyanAccent),
    SAPPHIRE("SAPPHIRE", "Safir Mavisi", SapphirePrimary, SapphireLight, GoldAccent),
    EMERALD("EMERALD", "Zümrüt Yeşili", EmeraldPrimary, EmeraldLight, GoldAccent),
    INDIGO("INDIGO", "Asil Mor", IndigoPrimary, IndigoLight, TealLight),
    GOLD("GOLD", "Kehribar Altın", Color(0xFFB47B00), GoldLight, ParliamentBluePrimary),
    CORAL("CORAL", "Mercan Kırmızısı", CoralPrimary, CoralLight, ParliamentBluePrimary),
    MIDNIGHT_GRAY("MIDNIGHT_GRAY", "Gece Siyahı & Açık Gri", SlateGrayPrimary, LightGrayAccent, Color(0xFF6B7280));

    companion object {
        fun fromKey(key: String?): AccentColorPreset =
            entries.firstOrNull { it.key == key } ?: PARLIAMENT_BLUE
    }
}
