package com.subtkr.collector.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SubStyleColors(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSurface: Color,
    val bgElevated: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val error: Color
)

@Immutable
data class SyncPillColors(
    val container: Color,
    val content: Color
)

val DarkSubStyleColors = SubStyleColors(
    isDark = true,
    bgPrimary = Color(0xFF0F1415),
    bgSurface = Color(0xFF182022),
    bgElevated = Color(0xFF222D30),
    accentPrimary = Color(0xFF00897B),
    accentSecondary = Color(0xFF4DB6AC),
    textPrimary = Color(0xFFEAF2F2),
    textSecondary = Color(0xFF96ACB0),
    borderSubtle = Color(0xFF2A373A),
    error = Color(0xFFEF5350)
)

val LightSubStyleColors = SubStyleColors(
    isDark = false,
    bgPrimary = Color(0xFFF4F7F7),
    bgSurface = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFE6EFEF),
    accentPrimary = Color(0xFF00695C),
    accentSecondary = Color(0xFF00897B),
    textPrimary = Color(0xFF101B1D),
    textSecondary = Color(0xFF516569),
    borderSubtle = Color(0xFFD4E1E2),
    error = Color(0xFFD32F2F)
)

/**
 * Exact 4-State Semantic Matrix for Top-Right Sync Pill Button.
 */
fun resolveSyncPillColors(
    isOnline: Boolean,
    pendingCount: Int,
    isDark: Boolean
): SyncPillColors {
    val hasPending = pendingCount > 0
    return when {
        isOnline && !hasPending -> SyncPillColors(
            container = Color(0xFFB9F6CA),
            content = Color(0xFF065F46)
        )
        isOnline && hasPending -> SyncPillColors(
            container = Color(0xFF6EE7B7),
            content = Color(0xFFFFFFFF)
        )
        !isOnline && !hasPending -> SyncPillColors(
            container = if (isDark) Color(0xFF2A3538) else Color(0xFFE2E8F0),
            content = Color(0xFF059669)
        )
        else -> SyncPillColors(
            container = if (isDark) Color(0xFF2A3538) else Color(0xFFE2E8F0),
            content = if (isDark) Color(0xFFFFFFFF) else Color(0xFF475569)
        )
    }
}

val LocalSubStyleColors = staticCompositionLocalOf { DarkSubStyleColors }
