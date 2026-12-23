package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.model.FixelSettingsState
import com.example.model.ThemeMode
import com.example.model.WallpaperPaletteSeed

val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private fun resolveFontFamily(fontFamilyName: String): FontFamily = when (fontFamilyName) {
    "Roboto", "Sans Serif" -> FontFamily.SansSerif
    "Serif" -> FontFamily.Serif
    "Monospace" -> FontFamily.Monospace
    "Outfit Display" -> DisplayFontFamily
    else -> FontFamily.SansSerif
}

private fun typographyFor(fontFamilyName: String): Typography {
    if (fontFamilyName == "Outfit Display") return Typography
    val ff = resolveFontFamily(fontFamilyName)
    return Typography(
        displayLarge = Typography.displayLarge.copy(fontFamily = ff),
        displayMedium = Typography.displayMedium.copy(fontFamily = ff),
        headlineLarge = Typography.headlineLarge.copy(fontFamily = ff),
        headlineMedium = Typography.headlineMedium.copy(fontFamily = ff),
        headlineSmall = Typography.headlineSmall.copy(fontFamily = ff),
        titleLarge = Typography.titleLarge.copy(fontFamily = ff),
        titleMedium = Typography.titleMedium.copy(fontFamily = ff),
        titleSmall = Typography.titleSmall.copy(fontFamily = ff),
        bodyLarge = Typography.bodyLarge.copy(fontFamily = ff),
        bodyMedium = Typography.bodyMedium.copy(fontFamily = ff),
        bodySmall = Typography.bodySmall.copy(fontFamily = ff),
        labelLarge = Typography.labelLarge.copy(fontFamily = ff),
        labelMedium = Typography.labelMedium.copy(fontFamily = ff),
        labelSmall = Typography.labelSmall.copy(fontFamily = ff)
    )
}

@Composable
fun PixelLauncherTheme(
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    paletteSeed: WallpaperPaletteSeed = WallpaperPaletteSeed.BLOOM_BLUE,
    darkThemeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = darkThemeOverride ?: when (fixelSettings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val baseScheme = if (darkTheme) {
        buildFixelDarkScheme(fixelSettings.accentHex)
    } else {
        buildFixelLightScheme(fixelSettings.accentHex)
    }

    val colorScheme = if (
        fixelSettings.dynamicColors &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        paletteSeed == WallpaperPaletteSeed.DYNAMIC_SYSTEM
    ) {
        val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseScheme.copy(
            primary = dyn.primary,
            onPrimary = dyn.onPrimary,
            primaryContainer = dyn.primaryContainer,
            onPrimaryContainer = dyn.onPrimaryContainer,
            secondary = dyn.secondary,
            onSecondary = dyn.onSecondary,
            secondaryContainer = dyn.secondaryContainer,
            onSecondaryContainer = dyn.onSecondaryContainer,
            tertiary = dyn.tertiary,
            onTertiary = dyn.onTertiary,
            tertiaryContainer = dyn.tertiaryContainer,
            onTertiaryContainer = dyn.onTertiaryContainer
        )
    } else if (
        fixelSettings.dynamicColors &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        // Blend subtle Material You tertiary tint while keeping Fixel's Warm Neutral + Android Green/Blue identity
        val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseScheme.copy(
            tertiary = dyn.tertiary,
            onTertiary = dyn.onTertiary,
            tertiaryContainer = dyn.tertiaryContainer,
            onTertiaryContainer = dyn.onTertiaryContainer
        )
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typographyFor(fixelSettings.fontFamilyName),
        shapes = PixelShapes,
        content = content
    )
}
