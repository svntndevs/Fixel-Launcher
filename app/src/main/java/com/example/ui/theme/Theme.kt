package com.example.ui.theme

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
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

private fun TextStyle.withFontAndScale(
    overrideFont: FontFamily?,
    scale: Float
): TextStyle = copy(
    fontFamily = overrideFont ?: fontFamily,
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight
)

private fun typographyFor(fontFamilyName: String, textScale: Float): Typography {
    val scale = textScale.coerceIn(0.85f, 2.00f)
    val ff = if (fontFamilyName == "Outfit Display") null else resolveFixelFontFamily(fontFamilyName)
    return Typography(
        displayLarge = Typography.displayLarge.withFontAndScale(ff, scale),
        displayMedium = Typography.displayMedium.withFontAndScale(ff, scale),
        headlineLarge = Typography.headlineLarge.withFontAndScale(ff, scale),
        headlineMedium = Typography.headlineMedium.withFontAndScale(ff, scale),
        headlineSmall = Typography.headlineSmall.withFontAndScale(ff, scale),
        titleLarge = Typography.titleLarge.withFontAndScale(ff, scale),
        titleMedium = Typography.titleMedium.withFontAndScale(ff, scale),
        titleSmall = Typography.titleSmall.withFontAndScale(ff, scale),
        bodyLarge = Typography.bodyLarge.withFontAndScale(ff, scale),
        bodyMedium = Typography.bodyMedium.withFontAndScale(ff, scale),
        bodySmall = Typography.bodySmall.withFontAndScale(ff, scale),
        labelLarge = Typography.labelLarge.withFontAndScale(ff, scale),
        labelMedium = Typography.labelMedium.withFontAndScale(ff, scale),
        labelSmall = Typography.labelSmall.withFontAndScale(ff, scale)
    )
}

@Composable
fun PixelLauncherTheme(
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    paletteSeed: WallpaperPaletteSeed = WallpaperPaletteSeed.BLOOM_BLUE,
    customWallpaperUri: String? = null,
    @DrawableRes wallpaperDrawableRes: Int? = null,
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

    val extractedWallpaperSeed = rememberWallpaperSeedColor(
        wallpaperUri = customWallpaperUri,
        drawableRes = wallpaperDrawableRes,
        paletteSeed = paletteSeed,
        enabled = fixelSettings.dynamicColors
    )

    val colorScheme = remember(
        fixelSettings.dynamicColors,
        fixelSettings.accentHex,
        paletteSeed,
        customWallpaperUri,
        wallpaperDrawableRes,
        extractedWallpaperSeed,
        darkTheme
    ) {
        when {
            fixelSettings.dynamicColors &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                paletteSeed == WallpaperPaletteSeed.DYNAMIC_SYSTEM &&
                customWallpaperUri.isNullOrBlank() -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            fixelSettings.dynamicColors -> {
                buildWallpaperMaterialYouScheme(
                    seedArgb = extractedWallpaperSeed,
                    darkTheme = darkTheme
                )
            }
            darkTheme -> buildFixelDarkScheme(fixelSettings.accentHex)
            else -> buildFixelLightScheme(fixelSettings.accentHex)
        }
    }

    val typography = remember(fixelSettings.fontFamilyName, fixelSettings.textScale) {
        typographyFor(fixelSettings.fontFamilyName, fixelSettings.textScale)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = PixelShapes,
        content = content
    )
}
