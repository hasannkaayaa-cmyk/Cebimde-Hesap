package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.util.Calendar

enum class ThemeMode(val key: String, val label: String) {
    LIGHT("LIGHT", "Açık Tema"),
    DARK("DARK", "Koyu Tema"),
    AUTO_SYSTEM("AUTO_SYSTEM", "Otomatik (Cihaza Göre)"),
    AUTO_SCHEDULED("AUTO_SCHEDULED", "Otomatik (Zaman Ayarlı)");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: AUTO_SYSTEM
    }
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun isWithinDarkSchedule(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int): Boolean {
    val cal = Calendar.getInstance()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val startMinutes = startHour * 60 + startMinute
    val endMinutes = endHour * 60 + endMinute
    return if (startMinutes <= endMinutes) {
        nowMinutes in startMinutes until endMinutes
    } else {
        nowMinutes >= startMinutes || nowMinutes < endMinutes
    }
}

@Composable
fun CebimdeHesapTheme(
    themeMode: ThemeMode = ThemeMode.AUTO_SYSTEM,
    accentPreset: AccentColorPreset = AccentColorPreset.PARLIAMENT_BLUE,
    darkScheduleStartHour: Int = 20,
    darkScheduleStartMinute: Int = 0,
    darkScheduleEndHour: Int = 7,
    darkScheduleEndMinute: Int = 0,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO_SYSTEM -> systemDark
        ThemeMode.AUTO_SCHEDULED -> isWithinDarkSchedule(
            darkScheduleStartHour,
            darkScheduleStartMinute,
            darkScheduleEndHour,
            darkScheduleEndMinute
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color(0xFF061538),
            primaryContainer = Color(0xFF162C5E),
            onPrimaryContainer = Color(0xFFDCE8FF),
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF173262),
            onSecondaryContainer = Color(0xFFE0ECFF),
            tertiary = TealLight,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            surfaceContainer = Color(0xFF121D36),
            surfaceContainerHigh = Color(0xFF172544),
            surfaceContainerHighest = Color(0xFF1E3056),
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceMuted,
            outline = DarkOutline,
            outlineVariant = Color(0xFF283D68),
            error = ExpenseRedDark
        )
    } else {
        lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCE6FA),
            onPrimaryContainer = Color(0xFF0E2354),
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE3ECFD),
            onSecondaryContainer = Color(0xFF102554),
            tertiary = TealPrimary,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            surfaceContainer = Color(0xFFF6F9FF),
            surfaceContainerHigh = Color(0xFFEDF3FC),
            surfaceContainerHighest = Color(0xFFE3ECFA),
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceMuted,
            outline = LightOutline,
            outlineVariant = Color(0xFFC5D4EC),
            error = ExpenseRed
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
