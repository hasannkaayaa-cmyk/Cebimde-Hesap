package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color

data class LauncherIconOption(
    val key: String,
    val aliasClassName: String,
    val labelTr: String,
    val labelEn: String,
    val swatchColor: Color
)

object LauncherIconManager {
    val options: List<LauncherIconOption> = listOf(
        LauncherIconOption("DEFAULT", ".LauncherDefault", "Klasik Lacivert", "Classic Navy", Color(0xFF153475)),
        LauncherIconOption("EMERALD", ".LauncherEmerald", "Zümrüt Yeşil", "Emerald Green", Color(0xFF065F46)),
        LauncherIconOption("GOLD", ".LauncherGold", "Altın Kehribar", "Amber Gold", Color(0xFF92400E)),
        LauncherIconOption("MIDNIGHT", ".LauncherMidnight", "Gece Siyahı", "Midnight Dark", Color(0xFF0F172A))
    )

    fun applyIcon(context: Context, key: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        val normalized = options.firstOrNull { it.key == key }?.key ?: "DEFAULT"
        options.forEach { opt ->
            val component = ComponentName(pkg, "com.example${opt.aliasClassName}")
            val newState = if (opt.key == normalized) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    component,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
