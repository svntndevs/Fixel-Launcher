package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val RobotoFontFamily = FontFamily(
    Font(R.font.roboto, FontWeight.Normal),
    Font(R.font.roboto, FontWeight.Medium),
    Font(R.font.roboto, FontWeight.SemiBold),
    Font(R.font.roboto, FontWeight.Bold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold)
)

val RobotoMonoFontFamily = FontFamily(
    Font(R.font.roboto_mono, FontWeight.Normal),
    Font(R.font.roboto_mono, FontWeight.Medium),
    Font(R.font.roboto_mono, FontWeight.SemiBold),
    Font(R.font.roboto_mono, FontWeight.Bold)
)

val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Medium),
    Font(R.font.merriweather, FontWeight.SemiBold),
    Font(R.font.merriweather, FontWeight.Bold)
)

val BigShouldersFontFamily = FontFamily(
    Font(R.font.big_shoulders, FontWeight.Normal),
    Font(R.font.big_shoulders, FontWeight.Medium),
    Font(R.font.big_shoulders, FontWeight.SemiBold),
    Font(R.font.big_shoulders, FontWeight.Bold)
)

val SixCapsFontFamily = FontFamily(
    Font(R.font.six_caps, FontWeight.Normal),
    Font(R.font.six_caps, FontWeight.Bold)
)

val BagelFatOneFontFamily = FontFamily(
    Font(R.font.bagel_fat_one, FontWeight.Normal),
    Font(R.font.bagel_fat_one, FontWeight.Bold)
)

val SpecialGothicExpandedOneFontFamily = FontFamily(
    Font(R.font.special_gothic_expanded_one, FontWeight.Normal),
    Font(R.font.special_gothic_expanded_one, FontWeight.Bold)
)

val SpecialGothicFontFamily = FontFamily(
    Font(R.font.special_gothic, FontWeight.Normal),
    Font(R.font.special_gothic, FontWeight.Medium),
    Font(R.font.special_gothic, FontWeight.SemiBold),
    Font(R.font.special_gothic, FontWeight.Bold)
)

val BarlowCondensedFontFamily = FontFamily(
    Font(R.font.barlow_condensed, FontWeight.Normal),
    Font(R.font.barlow_condensed, FontWeight.Bold)
)

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald, FontWeight.Normal),
    Font(R.font.oswald, FontWeight.Bold)
)

val AntonFontFamily = FontFamily(
    Font(R.font.anton, FontWeight.Normal),
    Font(R.font.anton, FontWeight.Bold)
)

val BebasNeueFontFamily = FontFamily(
    Font(R.font.bebas_neue, FontWeight.Normal),
    Font(R.font.bebas_neue, FontWeight.Bold)
)

val TekoFontFamily = FontFamily(
    Font(R.font.teko, FontWeight.Normal),
    Font(R.font.teko, FontWeight.Bold)
)

val DisplayFontFamily = OutfitFontFamily
val BodyFontFamily = InterFontFamily

data class ClockWidgetFontOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val timeFontFamily: FontFamily,
    val companionFontFamily: FontFamily
)

val CLOCK_WIDGET_FONT_OPTIONS = listOf(
    ClockWidgetFontOption(
        id = "Big Shoulders",
        displayName = "Big Shoulders",
        subtitle = "Tall condensed display (Default)",
        timeFontFamily = BigShouldersFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    ),
    ClockWidgetFontOption(
        id = "Six Caps",
        displayName = "Six Caps",
        subtitle = "Ultra-tall editorial headline",
        timeFontFamily = SixCapsFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Bagel Fat One",
        displayName = "Bagel Fat One",
        subtitle = "Rounded playful sculptural type",
        timeFontFamily = BagelFatOneFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    ),
    ClockWidgetFontOption(
        id = "Special Gothic Expanded One",
        displayName = "Special Gothic Expanded One",
        subtitle = "Bold wide architectural grotesque",
        timeFontFamily = SpecialGothicExpandedOneFontFamily,
        companionFontFamily = SpecialGothicFontFamily
    ),
    ClockWidgetFontOption(
        id = "Stacked Pixel",
        displayName = "Stacked Pixel",
        subtitle = "Technical monospaced numerals",
        timeFontFamily = RobotoMonoFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Classic Bold",
        displayName = "Classic Bold",
        subtitle = "Balanced geometric poster style",
        timeFontFamily = MontserratFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Serif Display",
        displayName = "Serif Display",
        subtitle = "Editorial serif lettering",
        timeFontFamily = MerriweatherFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Minimalist",
        displayName = "Minimalist",
        subtitle = "Clean modern sans-serif",
        timeFontFamily = InterFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    ),
    ClockWidgetFontOption(
        id = "Barlow Condensed",
        displayName = "Barlow Condensed",
        subtitle = "Tall geometric condensed headline",
        timeFontFamily = BarlowCondensedFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    ),
    ClockWidgetFontOption(
        id = "Oswald",
        displayName = "Oswald",
        subtitle = "Bold reimagined gothic display",
        timeFontFamily = OswaldFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Anton",
        displayName = "Anton",
        subtitle = "Heavy ultra-black poster impact",
        timeFontFamily = AntonFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    ),
    ClockWidgetFontOption(
        id = "Bebas Neue",
        displayName = "Bebas Neue",
        subtitle = "Tall condensed uppercase classic",
        timeFontFamily = BebasNeueFontFamily,
        companionFontFamily = InterFontFamily
    ),
    ClockWidgetFontOption(
        id = "Teko",
        displayName = "Teko",
        subtitle = "Sharp square-proportioned condensed numerals",
        timeFontFamily = TekoFontFamily,
        companionFontFamily = PlusJakartaSansFontFamily
    )
)

fun normalizeClockWidgetFontId(rawId: String?): String {
    val trimmed = rawId?.trim().orEmpty()
    if (trimmed.isEmpty()) return CLOCK_WIDGET_FONT_OPTIONS.first().id
    val direct = CLOCK_WIDGET_FONT_OPTIONS.firstOrNull { it.id.equals(trimmed, ignoreCase = true) }
    if (direct != null) return direct.id
    return when (trimmed.lowercase()) {
        "roboto mono", "monospace" -> "Stacked Pixel"
        "montserrat" -> "Classic Bold"
        "merriweather", "serif" -> "Serif Display"
        "inter", "sans serif" -> "Minimalist"
        "barlow", "barlow_condensed" -> "Barlow Condensed"
        "bebas", "bebas_neue" -> "Bebas Neue"
        else -> CLOCK_WIDGET_FONT_OPTIONS.first().id
    }
}

fun resolveClockWidgetFontOption(rawId: String?): ClockWidgetFontOption {
    val normalized = normalizeClockWidgetFontId(rawId)
    return CLOCK_WIDGET_FONT_OPTIONS.firstOrNull { it.id == normalized }
        ?: CLOCK_WIDGET_FONT_OPTIONS.first()
}

data class FixelFontOption(
    val id: String,
    val displayName: String,
    val description: String,
    val fontFamily: FontFamily
)

val FIXEL_FONT_OPTIONS = listOf(
    FixelFontOption(
        id = "Inter",
        displayName = "Inter",
        description = "Crisp modern UI sans-serif (Default)",
        fontFamily = InterFontFamily
    ),
    FixelFontOption(
        id = "Roboto",
        displayName = "Roboto",
        description = "Clean Pixel system sans-serif",
        fontFamily = RobotoFontFamily
    ),
    FixelFontOption(
        id = "Plus Jakarta Sans",
        displayName = "Plus Jakarta Sans",
        description = "Warm humanist geometric sans",
        fontFamily = PlusJakartaSansFontFamily
    ),
    FixelFontOption(
        id = "Outfit Display",
        displayName = "Outfit Display",
        description = "Expressive display headings + Jakarta body",
        fontFamily = OutfitFontFamily
    ),
    FixelFontOption(
        id = "Montserrat",
        displayName = "Montserrat",
        description = "Balanced geometric poster style",
        fontFamily = MontserratFontFamily
    ),
    FixelFontOption(
        id = "Roboto Mono",
        displayName = "Roboto Mono",
        description = "Technical monospaced precision",
        fontFamily = RobotoMonoFontFamily
    ),
    FixelFontOption(
        id = "Merriweather",
        displayName = "Merriweather",
        description = "Classic editorial serif",
        fontFamily = MerriweatherFontFamily
    )
)

fun resolveFixelFontFamily(fontFamilyName: String): FontFamily = when (fontFamilyName) {
    "Inter" -> InterFontFamily
    "Roboto", "Sans Serif" -> RobotoFontFamily
    "Plus Jakarta Sans" -> PlusJakartaSansFontFamily
    "Outfit Display", "Outfit" -> OutfitFontFamily
    "Montserrat" -> MontserratFontFamily
    "Roboto Mono", "Monospace" -> RobotoMonoFontFamily
    "Merriweather", "Serif" -> MerriweatherFontFamily
    else -> InterFontFamily
}

fun resolveFixelFontRes(fontFamilyName: String): Int = when (fontFamilyName) {
    "Inter" -> R.font.inter
    "Roboto", "Sans Serif" -> R.font.roboto
    "Plus Jakarta Sans" -> R.font.plus_jakarta_sans
    "Outfit Display", "Outfit" -> R.font.outfit
    "Montserrat" -> R.font.montserrat
    "Roboto Mono", "Monospace" -> R.font.roboto_mono
    "Merriweather", "Serif" -> R.font.merriweather
    else -> R.font.inter
}

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 54.sp,
        lineHeight = 60.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)
