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

val FixelLightBackground = Color(0xFFF8F7F4)
val FixelLightSurface = Color(0xFFFFFFFF)
val FixelLightSurfaceVariant = Color(0xFFEFECE6)
val FixelLightOutlineVariant = Color(0xFFE2DDD5)

// Fixel Launcher — Dark Warm Neutral + Android Green & Android Blue Tokens
val FixelDarkPrimary = Color(0xFF4ADE80)
val FixelDarkOnPrimary = Color(0xFF052E16)
val FixelDarkPrimaryContainer = Color(0xFF14532D)
val FixelDarkOnPrimaryContainer = Color(0xFFDCFCE7)

val FixelDarkSecondary = Color(0xFF60A5FA)
val FixelDarkOnSecondary = Color(0xFF0F172A)
val FixelDarkSecondaryContainer = Color(0xFF1E3A8A)
val FixelDarkOnSecondaryContainer = Color(0xFFDBEAFE)

val FixelDarkBackground = Color(0xFF121412)
val FixelDarkSurface = Color(0xFF191C19)
val FixelDarkSurfaceVariant = Color(0xFF232723)
val FixelDarkOutlineVariant = Color(0xFF2F352F)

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
        onBackground = Color(0xFFECEFE9),
        surface = FixelDarkSurface,
        onSurface = Color(0xFFECEFE9),
        surfaceVariant = FixelDarkSurfaceVariant,
        onSurfaceVariant = Color(0xFFA9B1A8),
        surfaceContainerLowest = Color(0xFF0E100E),
        surfaceContainerLow = Color(0xFF171A17),
        surfaceContainer = Color(0xFF1D201D),
        surfaceContainerHigh = FixelDarkSurfaceVariant,
        surfaceContainerHighest = Color(0xFF2B302B),
        outline = Color(0xFF6B736B),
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
