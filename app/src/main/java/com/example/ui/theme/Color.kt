package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Fixel Launcher — Light Warm Neutral + Android Green & Android Blue Tokens
val FixelLightPrimary = Color(0xFF16A34A)
val FixelLightOnPrimary = Color(0xFFFFFFFF)
val FixelLightPrimaryContainer = Color(0xFFDCFCE7)
val FixelLightOnPrimaryContainer = Color(0xFF052E16)

val FixelLightSecondary = Color(0xFF2563EB)
val FixelLightOnSecondary = Color(0xFFFFFFFF)
val FixelLightSecondaryContainer = Color(0xFFDBEAFE)
val FixelLightOnSecondaryContainer = Color(0xFF172554)

val FixelLightBackground = Color(0xFFF6F7F5)
val FixelLightSurface = Color(0xFFFFFFFF)
val FixelLightSurfaceVariant = Color(0xFFECEFE9)
val FixelLightOutlineVariant = Color(0xFFDFE3DC)

// Fixel Launcher — Dark Warm Neutral (#111512 / #191E1A) + Android Green & Android Blue Tokens
val FixelDarkPrimary = Color(0xFF4ADE80)
val FixelDarkOnPrimary = Color(0xFF052E16)
val FixelDarkPrimaryContainer = Color(0xFF14532D)
val FixelDarkOnPrimaryContainer = Color(0xFFDCFCE7)

val FixelDarkSecondary = Color(0xFF60A5FA)
val FixelDarkOnSecondary = Color(0xFF0F172A)
val FixelDarkSecondaryContainer = Color(0xFF1E3A8A)
val FixelDarkOnSecondaryContainer = Color(0xFFDBEAFE)

val FixelDarkBackground = Color(0xFF111512)
val FixelDarkSurface = Color(0xFF191E1A)
val FixelDarkSurfaceVariant = Color(0xFF222923)
val FixelDarkOutlineVariant = Color(0xFF2D362F)

data class FixelAccentPreset(
    val name: String,
    val lightHex: Long,
    val darkPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
)

val FIXEL_ACCENT_PRESETS = listOf(
    FixelAccentPreset(
        name = "Android Green",
        lightHex = 0xFF16A34AL,
        darkPrimary = FixelDarkPrimary,
        lightContainer = FixelLightPrimaryContainer,
        lightOnContainer = FixelLightOnPrimaryContainer,
        darkContainer = FixelDarkPrimaryContainer,
        darkOnContainer = FixelDarkOnPrimaryContainer
    ),
    FixelAccentPreset(
        name = "Android Blue",
        lightHex = 0xFF2563EBL,
        darkPrimary = FixelDarkSecondary,
        lightContainer = FixelLightSecondaryContainer,
        lightOnContainer = FixelLightOnSecondaryContainer,
        darkContainer = FixelDarkSecondaryContainer,
        darkOnContainer = FixelDarkOnSecondaryContainer
    ),
    FixelAccentPreset(
        name = "Emerald Teal",
        lightHex = 0xFF0D9488L,
        darkPrimary = Color(0xFF2DD4BF),
        lightContainer = Color(0xFFCCFBF1),
        lightOnContainer = Color(0xFF042F2E),
        darkContainer = Color(0xFF134E4A),
        darkOnContainer = Color(0xFFCCFBF1)
    ),
    FixelAccentPreset(
        name = "Warm Amber",
        lightHex = 0xFFD97706L,
        darkPrimary = Color(0xFFFBBF24),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF451A03),
        darkContainer = Color(0xFF78350F),
        darkOnContainer = Color(0xFFFEF3C7)
    ),
    FixelAccentPreset(
        name = "Pixel Rose",
        lightHex = 0xFFE11D48L,
        darkPrimary = Color(0xFFFB7185),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF4C0519),
        darkContainer = Color(0xFF881337),
        darkOnContainer = Color(0xFFFFE4E6)
    ),
    FixelAccentPreset(
        name = "Deep Indigo",
        lightHex = 0xFF4F46E5L,
        darkPrimary = Color(0xFF818CF8),
        lightContainer = Color(0xFFE0E7FF),
        lightOnContainer = Color(0xFF1E1B4B),
        darkContainer = Color(0xFF312E81),
        darkOnContainer = Color(0xFFE0E7FF)
    )
)

fun buildFixelLightScheme(accentHex: Long = 0xFF16A34AL): ColorScheme {
    val preset = FIXEL_ACCENT_PRESETS.find { it.lightHex == accentHex }
    val primary = preset?.let { Color(it.lightHex) } ?: Color(accentHex)
    val primaryContainer = preset?.lightContainer ?: FixelLightPrimaryContainer
    val onPrimaryContainer = preset?.lightOnContainer ?: FixelLightOnPrimaryContainer
    return lightColorScheme(
        primary = primary,
        onPrimary = FixelLightOnPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = FixelLightSecondary,
        onSecondary = FixelLightOnSecondary,
        secondaryContainer = FixelLightSecondaryContainer,
        onSecondaryContainer = FixelLightOnSecondaryContainer,
        tertiary = Color(0xFF0D9488),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF042F2E),
        background = FixelLightBackground,
        onBackground = Color(0xFF171A17),
        surface = FixelLightSurface,
        onSurface = Color(0xFF171A17),
        surfaceVariant = FixelLightSurfaceVariant,
        onSurfaceVariant = Color(0xFF4E544E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F5F1),
        surfaceContainer = Color(0xFFF2EFEA),
        surfaceContainerHigh = FixelLightSurfaceVariant,
        surfaceContainerHighest = Color(0xFFE8E4DC),
        outline = Color(0xFF7D7B74),
        outlineVariant = FixelLightOutlineVariant
    )
}

fun buildFixelDarkScheme(accentHex: Long = 0xFF16A34AL): ColorScheme {
    val preset = FIXEL_ACCENT_PRESETS.find { it.lightHex == accentHex }
    val primary = preset?.darkPrimary ?: FixelDarkPrimary
    val primaryContainer = preset?.darkContainer ?: FixelDarkPrimaryContainer
    val onPrimaryContainer = preset?.darkOnContainer ?: FixelDarkOnPrimaryContainer
    return darkColorScheme(
        primary = primary,
        onPrimary = FixelDarkOnPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = FixelDarkSecondary,
        onSecondary = FixelDarkOnSecondary,
        secondaryContainer = FixelDarkSecondaryContainer,
        onSecondaryContainer = FixelDarkOnSecondaryContainer,
        tertiary = Color(0xFF5EEAD4),
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF134E4A),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = FixelDarkBackground,
        onBackground = Color(0xFFEAF0EB),
        surface = FixelDarkSurface,
        onSurface = Color(0xFFEAF0EB),
        surfaceVariant = FixelDarkSurfaceVariant,
        onSurfaceVariant = Color(0xFFB3BEB5),
        surfaceContainerLowest = Color(0xFF0C100D),
        surfaceContainerLow = Color(0xFF151A16),
        surfaceContainer = Color(0xFF191E1A),
        surfaceContainerHigh = FixelDarkSurfaceVariant,
        surfaceContainerHighest = Color(0xFF2B332C),
        outline = Color(0xFF7D8A7F),
        outlineVariant = FixelDarkOutlineVariant
    )
}

// Legacy wallpaper-derived Material You palettes (kept for compatibility when dynamic palette seeds are active)
val BloomLightScheme = buildFixelLightScheme(0xFF2563EBL)
val BloomDarkScheme = buildFixelDarkScheme(0xFF2563EBL)
val MineralLightScheme = buildFixelLightScheme(0xFF16A34AL)
val MineralDarkScheme = buildFixelDarkScheme(0xFF16A34AL)
val EclipseDarkScheme = buildFixelDarkScheme(0xFF4F46E5L)
val EclipseLightScheme = buildFixelLightScheme(0xFF4F46E5L)

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color {
    val normalizedHue = ((hue % 360f) + 360f) % 360f
    return Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(
                normalizedHue,
                saturation.coerceIn(0f, 1f),
                value.coerceIn(0f, 1f)
            )
        )
    )
}

fun buildWallpaperMaterialYouScheme(
    seedArgb: Int,
    darkTheme: Boolean
): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedArgb, hsv)
    val baseHue = hsv[0]
    val seedSat = hsv[1].coerceIn(0.28f, 0.88f)
    val secondaryHue = (baseHue + 28f) % 360f
    val tertiaryHue = (baseHue + 312f) % 360f

    return if (darkTheme) {
        val neutralSat = (seedSat * 0.20f).coerceIn(0.06f, 0.14f)
        darkColorScheme(
            primary = hsvColor(baseHue, (seedSat * 0.62f).coerceIn(0.32f, 0.56f), 0.94f),
            onPrimary = hsvColor(baseHue, (seedSat * 0.85f).coerceIn(0.45f, 0.82f), 0.22f),
            primaryContainer = hsvColor(baseHue, (seedSat * 0.78f).coerceIn(0.40f, 0.72f), 0.36f),
            onPrimaryContainer = hsvColor(baseHue, (seedSat * 0.34f).coerceIn(0.16f, 0.32f), 0.96f),
            secondary = hsvColor(secondaryHue, (seedSat * 0.50f).coerceIn(0.24f, 0.48f), 0.88f),
            onSecondary = hsvColor(secondaryHue, (seedSat * 0.75f).coerceIn(0.36f, 0.72f), 0.20f),
            secondaryContainer = hsvColor(secondaryHue, (seedSat * 0.58f).coerceIn(0.28f, 0.54f), 0.32f),
            onSecondaryContainer = hsvColor(secondaryHue, (seedSat * 0.28f).coerceIn(0.14f, 0.28f), 0.94f),
            tertiary = hsvColor(tertiaryHue, (seedSat * 0.54f).coerceIn(0.28f, 0.52f), 0.90f),
            onTertiary = hsvColor(tertiaryHue, (seedSat * 0.78f).coerceIn(0.40f, 0.76f), 0.22f),
            tertiaryContainer = hsvColor(tertiaryHue, (seedSat * 0.64f).coerceIn(0.32f, 0.60f), 0.34f),
            onTertiaryContainer = hsvColor(tertiaryHue, (seedSat * 0.30f).coerceIn(0.14f, 0.28f), 0.95f),
            background = hsvColor(baseHue, neutralSat, 0.08f),
            onBackground = hsvColor(baseHue, 0.05f, 0.93f),
            surface = hsvColor(baseHue, neutralSat, 0.11f),
            onSurface = hsvColor(baseHue, 0.05f, 0.93f),
            surfaceVariant = hsvColor(baseHue, (neutralSat * 1.25f).coerceAtMost(0.18f), 0.17f),
            onSurfaceVariant = hsvColor(baseHue, 0.10f, 0.78f),
            surfaceContainerLowest = hsvColor(baseHue, neutralSat, 0.06f),
            surfaceContainerLow = hsvColor(baseHue, neutralSat, 0.10f),
            surfaceContainer = hsvColor(baseHue, neutralSat * 1.05f, 0.13f),
            surfaceContainerHigh = hsvColor(baseHue, neutralSat * 1.15f, 0.16f),
            surfaceContainerHighest = hsvColor(baseHue, neutralSat * 1.25f, 0.20f),
            outline = hsvColor(baseHue, neutralSat * 1.4f, 0.55f),
            outlineVariant = hsvColor(baseHue, neutralSat * 1.3f, 0.25f),
            inverseSurface = hsvColor(baseHue, 0.06f, 0.90f),
            inverseOnSurface = hsvColor(baseHue, 0.08f, 0.14f)
        )
    } else {
        val neutralSat = (seedSat * 0.12f).coerceIn(0.03f, 0.08f)
        lightColorScheme(
            primary = hsvColor(baseHue, (seedSat * 0.88f).coerceIn(0.48f, 0.82f), 0.56f),
            onPrimary = Color.White,
            primaryContainer = hsvColor(baseHue, (seedSat * 0.36f).coerceIn(0.16f, 0.34f), 0.94f),
            onPrimaryContainer = hsvColor(baseHue, (seedSat * 0.86f).coerceIn(0.48f, 0.82f), 0.22f),
            secondary = hsvColor(secondaryHue, (seedSat * 0.68f).coerceIn(0.32f, 0.64f), 0.52f),
            onSecondary = Color.White,
            secondaryContainer = hsvColor(secondaryHue, (seedSat * 0.30f).coerceIn(0.14f, 0.28f), 0.93f),
            onSecondaryContainer = hsvColor(secondaryHue, (seedSat * 0.72f).coerceIn(0.38f, 0.70f), 0.20f),
            tertiary = hsvColor(tertiaryHue, (seedSat * 0.72f).coerceIn(0.36f, 0.68f), 0.54f),
            onTertiary = Color.White,
            tertiaryContainer = hsvColor(tertiaryHue, (seedSat * 0.30f).coerceIn(0.14f, 0.28f), 0.94f),
            onTertiaryContainer = hsvColor(tertiaryHue, (seedSat * 0.78f).coerceIn(0.40f, 0.76f), 0.22f),
            background = hsvColor(baseHue, neutralSat, 0.97f),
            onBackground = hsvColor(baseHue, 0.14f, 0.12f),
            surface = hsvColor(baseHue, neutralSat * 0.75f, 0.99f),
            onSurface = hsvColor(baseHue, 0.14f, 0.12f),
            surfaceVariant = hsvColor(baseHue, neutralSat * 1.45f, 0.91f),
            onSurfaceVariant = hsvColor(baseHue, 0.15f, 0.34f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hsvColor(baseHue, neutralSat * 0.85f, 0.96f),
            surfaceContainer = hsvColor(baseHue, neutralSat * 1.15f, 0.94f),
            surfaceContainerHigh = hsvColor(baseHue, neutralSat * 1.35f, 0.91f),
            surfaceContainerHighest = hsvColor(baseHue, neutralSat * 1.55f, 0.88f),
            outline = hsvColor(baseHue, neutralSat * 1.8f, 0.52f),
            outlineVariant = hsvColor(baseHue, neutralSat * 1.5f, 0.82f),
            inverseSurface = hsvColor(baseHue, 0.12f, 0.18f),
            inverseOnSurface = hsvColor(baseHue, 0.04f, 0.95f)
        )
    }
}
