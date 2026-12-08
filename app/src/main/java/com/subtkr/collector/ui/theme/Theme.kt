package com.subtkr.collector.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalTextScale = staticCompositionLocalOf { 1.0f }

object SubStyleTheme {
    val colors: SubStyleColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSubStyleColors.current

    val textScale: Float
        @Composable
        @ReadOnlyComposable
        get() = LocalTextScale.current
}

/**
 * Burmese-Safe Box-Lock typography helper.
 * Locks lineHeight to 1.55x fontSize with font padding preserved so Burmese
 * diacritics (ယပင့်၊ ရရစ်၊ အောက်မြစ်) are never clipped.
 */
@Suppress("DEPRECATION")
@Composable
fun burmeseTextStyle(
    baseSizeSp: Float,
    color: Color = SubStyleTheme.colors.textPrimary,
    fontWeight: FontWeight = FontWeight.Normal,
    applyDynamicScale: Boolean = true
): TextStyle {
    val scale = if (applyDynamicScale) SubStyleTheme.textScale else 1.0f
    val computedSize = baseSizeSp * scale
    return TextStyle(
        fontSize = computedSize.sp,
        lineHeight = (computedSize * 1.55f).sp,
        fontWeight = fontWeight,
        color = color,
        platformStyle = PlatformTextStyle(includeFontPadding = true)
    )
}

@Composable
fun SubStyleAppTheme(
    darkTheme: Boolean = true,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val customColors = if (darkTheme) DarkSubStyleColors else LightSubStyleColors

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = customColors.accentPrimary,
            secondary = customColors.accentSecondary,
            background = customColors.bgPrimary,
            surface = customColors.bgSurface,
            surfaceVariant = customColors.bgElevated,
            onPrimary = Color.White,
            onSecondary = Color(0xFF082220),
            onBackground = customColors.textPrimary,
            onSurface = customColors.textPrimary,
            onSurfaceVariant = customColors.textSecondary,
            outline = customColors.borderSubtle,
            error = customColors.error
        )
    } else {
        lightColorScheme(
            primary = customColors.accentPrimary,
            secondary = customColors.accentSecondary,
            background = customColors.bgPrimary,
            surface = customColors.bgSurface,
            surfaceVariant = customColors.bgElevated,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = customColors.textPrimary,
            onSurface = customColors.textPrimary,
            onSurfaceVariant = customColors.textSecondary,
            outline = customColors.borderSubtle,
            error = customColors.error
        )
    }

    CompositionLocalProvider(
        LocalSubStyleColors provides customColors,
        LocalTextScale provides textScale.coerceIn(0.85f, 1.30f)
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
