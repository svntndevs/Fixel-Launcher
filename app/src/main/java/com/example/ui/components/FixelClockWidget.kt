package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockTextAccentColor
import com.example.model.TemperatureUnit
import com.example.model.WeatherForecastState
import com.example.model.WidgetAccentColor
import com.example.model.formatTemperature
import com.example.ui.theme.resolveClockWidgetFontOption
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SemifinalistClockPreset(
    val id: String,
    val indexNumber: String,
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    VERTICAL_STACKED(
        id = "VERTICAL_STACKED",
        indexNumber = "01",
        displayName = "Widget 01 · Vertical Stacked",
        shortLabel = "Stacked",
        description = "Tall condensed stacked hour & minute over compact date and weather"
    ),
    HORIZONTAL_CONDENSED(
        id = "HORIZONTAL_CONDENSED",
        indexNumber = "02",
        displayName = "Widget 02 · Horizontal Condensed",
        shortLabel = "Condensed",
        description = "Single-line tall condensed clock above a clean date & weather line"
    ),
    DATE_FIRST_HEADER(
        id = "DATE_FIRST_HEADER",
        indexNumber = "03",
        displayName = "Widget 03 · Date-First Header",
        shortLabel = "Date Header",
        description = "Bold uppercase date headline with compact time and weather subtext"
    ),
    DATE_HEADER_SLIM_BAR(
        id = "DATE_HEADER_SLIM_BAR",
        indexNumber = "04",
        displayName = "Widget 04 · Date Header + Slim Bar",
        shortLabel = "Date + Bar",
        description = "Wide uppercase date header above a slim frosted time & weather pill"
    ),
    CONDENSED_DATE_SLIM_BAR(
        id = "CONDENSED_DATE_SLIM_BAR",
        indexNumber = "05",
        displayName = "Widget 05 · Condensed Date + Slim Bar",
        shortLabel = "Quiet Hero",
        description = "Condensed tall date headline over a slim frosted time, weather & timer pill"
    );

    companion object {
        val DEFAULT = CONDENSED_DATE_SLIM_BAR

        fun fromRaw(raw: String?): SemifinalistClockPreset {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(clean, ignoreCase = true) ||
                    it.id.equals(clean, ignoreCase = true)
            } ?: DEFAULT
        }
    }
}

data class ClockWidgetConfig(
    val preset: SemifinalistClockPreset = SemifinalistClockPreset.DEFAULT,
    val fontId: String = "Big Shoulders",
    val textScale: Float = 1.0f,
    val headerColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    val subheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    val use24Hour: Boolean = false,
    val showTime: Boolean = true,
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val showSeconds: Boolean = false,
    val showStatusDot: Boolean = true,
    val showSlimBar: Boolean = true,
    val showTimer: Boolean = true,
    val timerDurationSeconds: Int = 300
) {
    fun toConfigJson(): String = JSONObject().apply {
        put("preset", preset.id)
        put("fontId", fontId)
        put("textScale", textScale.coerceIn(0.70f, 2.00f).toDouble())
        put("headerColor", headerColor.name)
        put("subheaderColor", subheaderColor.name)
        put("use24Hour", use24Hour)
        put("showTime", showTime)
        put("showDate", showDate)
        put("showWeather", showWeather)
        put("showSeconds", showSeconds)
        put("showStatusDot", showStatusDot)
        put("showSlimBar", showSlimBar)
        put("showTimer", showTimer)
        put("timerDurationSeconds", timerDurationSeconds)
    }.toString()

    companion object {
        fun fromConfigJson(rawJson: String): ClockWidgetConfig = runCatching {
            val obj = JSONObject(rawJson)
            ClockWidgetConfig(
                preset = SemifinalistClockPreset.fromRaw(obj.optString("preset", "")),
                fontId = com.example.ui.theme.normalizeClockWidgetFontId(
                    obj.optString("fontId", "Big Shoulders")
                ),
                textScale = obj.optDouble("textScale", 1.0).toFloat().coerceIn(0.70f, 2.00f),
                headerColor = ClockTextAccentColor.entries.find {
                    it.name == obj.optString("headerColor", ClockTextAccentColor.AUTO.name)
                } ?: ClockTextAccentColor.AUTO,
                subheaderColor = ClockTextAccentColor.entries.find {
                    it.name == obj.optString("subheaderColor", ClockTextAccentColor.AUTO.name)
                } ?: ClockTextAccentColor.AUTO,
                use24Hour = obj.optBoolean("use24Hour", false),
                showTime = obj.optBoolean("showTime", true),
                showDate = obj.optBoolean("showDate", true),
                showWeather = obj.optBoolean("showWeather", true),
                showSeconds = obj.optBoolean("showSeconds", false),
                showStatusDot = obj.optBoolean("showStatusDot", true),
                showSlimBar = obj.optBoolean("showSlimBar", true),
                showTimer = obj.optBoolean("showTimer", true),
                timerDurationSeconds = obj.optInt("timerDurationSeconds", 300).coerceIn(5, 43_200)
            )
        }.getOrDefault(ClockWidgetConfig())
    }
}

fun computeTimerRemainingSeconds(
    durationSec: Int,
    endEpochMs: Long,
    pausedRemainingSec: Int,
    nowMillis: Long = System.currentTimeMillis()
): Int {
    val safeDuration = durationSec.coerceIn(5, 43_200)
    return when {
        endEpochMs > 0L -> ((endEpochMs - nowMillis + 999L) / 1000L).toInt().coerceAtLeast(0)
        pausedRemainingSec >= 0 -> pausedRemainingSec.coerceIn(0, safeDuration)
        else -> safeDuration
    }
}

fun formatTimerMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@Composable
fun FixelClockWidget(
    preset: SemifinalistClockPreset = SemifinalistClockPreset.DEFAULT,
    clockFontFamilyId: String = "Big Shoulders",
    clockSizeScale: Float = 1.0f,
    clockSubheaderSizeScale: Float = 1.0f,
    clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    use24Hour: Boolean = false,
    showClock: Boolean = true,
    showDate: Boolean = true,
    showWeather: Boolean = true,
    showSeconds: Boolean = false,
    showStatusDot: Boolean = true,
    showSlimBar: Boolean = true,
    showTimer: Boolean = true,
    timerDurationSec: Int = 300,
    timerEndEpochMs: Long = 0L,
    timerPausedRemainingSec: Int = -1,
    isTimerRinging: Boolean = false,
    onToggleTimer: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    weather: WeatherForecastState,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    backgroundOpacity: Float = 0.0f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    cornerRadiusDp: Dp = 24.dp,
    preferDarkForegroundOnTransparent: Boolean = true,
    onWidgetClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val safeSizeScale = clockSizeScale.coerceIn(0.70f, 2.00f)
    val safeSubheaderScale = clockSubheaderSizeScale.coerceIn(0.70f, 2.00f)
    val companionSizeScale = (safeSizeScale.coerceIn(0.80f, 1.85f) * safeSubheaderScale).coerceIn(0.65f, 2.40f)
    val isTimerRunning = timerEndEpochMs > 0L
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(showSeconds, isTimerRunning) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val interval = if (showSeconds || isTimerRunning) 500L else 15_000L
            delay(interval)
        }
    }

    val fontOption = remember(clockFontFamilyId) {
        resolveClockWidgetFontOption(clockFontFamilyId)
    }

    val nowDate = remember(nowMillis / 1000L) { Date(nowMillis) }
    val timeText = remember(nowDate, use24Hour, showSeconds) {
        val pattern = when {
            use24Hour && showSeconds -> "HH:mm:ss"
            use24Hour -> "HH:mm"
            showSeconds -> "h:mm:ss a"
            else -> "h:mm a"
        }
        SimpleDateFormat(pattern, Locale.getDefault()).format(nowDate)
    }
    val timeCompact24or12 = remember(nowDate, use24Hour, showSeconds) {
        val pattern = when {
            use24Hour && showSeconds -> "HH:mm:ss"
            use24Hour -> "HH:mm"
            showSeconds -> "hh:mm:ss"
            else -> "hh:mm"
        }
        SimpleDateFormat(pattern, Locale.getDefault()).format(nowDate)
    }
    val stackedHour = remember(nowDate, use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH" else "hh", Locale.getDefault()).format(nowDate)
    }
    val stackedMinute = remember(nowDate) {
        SimpleDateFormat("mm", Locale.getDefault()).format(nowDate)
    }
    val upperShortDate = remember(nowDate) {
        SimpleDateFormat("EEE, MMM d", Locale.US).format(nowDate).uppercase(Locale.US)
    }
    val upperBulletDate = remember(nowDate) {
        SimpleDateFormat("EEE • MMM d", Locale.US).format(nowDate).uppercase(Locale.US)
    }
    val upperFullDate = remember(nowDate) {
        SimpleDateFormat("EEEE, MMM d", Locale.US).format(nowDate).uppercase(Locale.US)
    }
    val longSentenceDate = remember(nowDate) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(nowDate)
    }

    val remainingTimerSec = computeTimerRemainingSeconds(
        durationSec = timerDurationSec,
        endEpochMs = timerEndEpochMs,
        pausedRemainingSec = timerPausedRemainingSec,
        nowMillis = nowMillis
    )
    val timerLabel = if (isTimerRinging) {
        "00:00 · Stop"
    } else {
        "Timer ${formatTimerMmSs(remainingTimerSec)}"
    }

    val tempValue = weather.currentTempF
    val tempDisplay = tempValue?.let { formatTemperature(it, temperatureUnit, includeScaleLetter = true) }
    val shortTempDisplay = tempValue?.let { formatTemperature(it, temperatureUnit, includeScaleLetter = false) }
    val conditionText = weather.conditionLabel.ifBlank { "Clear" }

    val hasCardBackdrop = backgroundOpacity > 0.04f
    val useDarkInk = !hasCardBackdrop && preferDarkForegroundOnTransparent
    val defaultPrimaryTextColor = if (useDarkInk) Color(0xFF1F2329) else Color.White
    val defaultSecondaryTextColor = if (useDarkInk) Color(0xFF333942) else Color.White.copy(alpha = 0.88f)
    val primaryTextColor = when (clockHeaderColor) {
        ClockTextAccentColor.THEME_ICONS -> MaterialTheme.colorScheme.primary
        else -> clockHeaderColor.colorHex?.let(::Color) ?: defaultPrimaryTextColor
    }
    val secondaryTextColor = when (clockSubheaderColor) {
        ClockTextAccentColor.THEME_ICONS -> MaterialTheme.colorScheme.secondary
        else -> clockSubheaderColor.colorHex?.let(::Color) ?: defaultSecondaryTextColor
    }
    val textShadow = if (useDarkInk) {
        Shadow(
            color = Color.White.copy(alpha = 0.55f),
            offset = Offset(0f, 1f),
            blurRadius = 4f
        )
    } else {
        Shadow(
            color = Color.Black.copy(alpha = 0.35f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    val themeDotColor = MaterialTheme.colorScheme.primary
    val dotColor = when (accentColor) {
        WidgetAccentColor.THEME_ICONS -> themeDotColor
        WidgetAccentColor.FIXEL_DUO -> Color(0xFF22C55E)
        else -> Color(accentColor.secondaryHex)
    }
    val pillFill = when {
        accentColor == WidgetAccentColor.THEME_ICONS && useDarkInk ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        accentColor == WidgetAccentColor.THEME_ICONS ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
        useDarkInk -> Color.White.copy(alpha = 0.68f)
        else -> Color.White.copy(alpha = 0.16f)
    }
    val pillBorder = when {
        accentColor == WidgetAccentColor.THEME_ICONS ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        useDarkInk -> Color(0xFF2B313B).copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.30f)
    }

    val cardModifier = modifier
        .testTag("digital_clock_widget_${preset.name.lowercase()}")
        .then(
            if (onWidgetClick != null) {
                Modifier.clickable(onClick = onWidgetClick)
            } else {
                Modifier
            }
        )

    FixelWidgetBackdropBox(
        modifier = cardModifier,
        backgroundOpacity = backgroundOpacity,
        cornerRadiusDp = cornerRadiusDp,
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = if (safeSizeScale > 1.15f) 4.dp else 8.dp
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (preset) {
                SemifinalistClockPreset.VERTICAL_STACKED -> {
                    VerticalStackedClockContent(
                        stackedHour = stackedHour,
                        stackedMinute = stackedMinute,
                        dateText = upperBulletDate,
                        weatherTemp = shortTempDisplay,
                        weatherCondition = conditionText,
                        weatherCode = weather.currentWeatherCode,
                        showClock = showClock,
                        showDate = showDate,
                        showWeather = showWeather,
                        showStatusDot = showStatusDot,
                        showTimer = showTimer,
                        timerLabel = timerLabel,
                        isTimerRunning = isTimerRunning || isTimerRinging,
                        onToggleTimer = onToggleTimer,
                        displayFont = fontOption.timeFontFamily,
                        companionFont = fontOption.companionFontFamily,
                        sizeScale = safeSizeScale,
                        companionScale = companionSizeScale,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        textShadow = textShadow,
                        dotColor = dotColor,
                        pillFill = pillFill,
                        pillBorder = pillBorder
                    )
                }

                SemifinalistClockPreset.HORIZONTAL_CONDENSED -> {
                    HorizontalCondensedClockContent(
                        timeText = if (use24Hour) timeCompact24or12 else timeText,
                        dateText = longSentenceDate,
                        weatherTemp = shortTempDisplay,
                        weatherCondition = conditionText,
                        weatherCode = weather.currentWeatherCode,
                        showClock = showClock,
                        showDate = showDate,
                        showWeather = showWeather,
                        showStatusDot = showStatusDot,
                        showTimer = showTimer,
                        timerLabel = timerLabel,
                        isTimerRunning = isTimerRunning || isTimerRinging,
                        onToggleTimer = onToggleTimer,
                        displayFont = fontOption.timeFontFamily,
                        companionFont = fontOption.companionFontFamily,
                        sizeScale = safeSizeScale,
                        companionScale = companionSizeScale,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        textShadow = textShadow,
                        dotColor = dotColor,
                        pillFill = pillFill,
                        pillBorder = pillBorder
                    )
                }

                SemifinalistClockPreset.DATE_FIRST_HEADER -> {
                    DateFirstHeaderClockContent(
                        dateHeader = upperFullDate,
                        timeText = timeText,
                        weatherTemp = shortTempDisplay,
                        weatherCondition = conditionText,
                        showClock = showClock,
                        showDate = showDate,
                        showWeather = showWeather,
                        showStatusDot = showStatusDot,
                        showTimer = showTimer,
                        timerLabel = timerLabel,
                        isTimerRunning = isTimerRunning,
                        onToggleTimer = onToggleTimer,
                        displayFont = fontOption.timeFontFamily,
                        companionFont = fontOption.companionFontFamily,
                        sizeScale = safeSizeScale,
                        companionScale = companionSizeScale,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        textShadow = textShadow,
                        dotColor = dotColor
                    )
                }

                SemifinalistClockPreset.DATE_HEADER_SLIM_BAR -> {
                    DateHeaderSlimBarClockContent(
                        dateHeader = upperFullDate,
                        timeText = timeText,
                        weatherTemp = tempDisplay,
                        weatherCondition = conditionText,
                        weatherCode = weather.currentWeatherCode,
                        condensedHeader = false,
                        showClock = showClock,
                        showDate = showDate,
                        showWeather = showWeather,
                        showStatusDot = showStatusDot,
                        showSlimBar = showSlimBar,
                        showTimer = showTimer,
                        timerLabel = timerLabel,
                        isTimerRunning = isTimerRunning,
                        onToggleTimer = onToggleTimer,
                        onResetTimer = onResetTimer,
                        displayFont = fontOption.timeFontFamily,
                        companionFont = fontOption.companionFontFamily,
                        sizeScale = safeSizeScale,
                        companionScale = companionSizeScale,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        textShadow = textShadow,
                        dotColor = dotColor,
                        pillFill = pillFill,
                        pillBorder = pillBorder
                    )
                }

                SemifinalistClockPreset.CONDENSED_DATE_SLIM_BAR -> {
                    DateHeaderSlimBarClockContent(
                        dateHeader = upperShortDate,
                        timeText = timeText,
                        weatherTemp = tempDisplay,
                        weatherCondition = conditionText,
                        weatherCode = weather.currentWeatherCode,
                        condensedHeader = true,
                        showClock = showClock,
                        showDate = showDate,
                        showWeather = showWeather,
                        showStatusDot = showStatusDot,
                        showSlimBar = showSlimBar,
                        showTimer = showTimer,
                        timerLabel = timerLabel,
                        isTimerRunning = isTimerRunning,
                        onToggleTimer = onToggleTimer,
                        onResetTimer = onResetTimer,
                        displayFont = fontOption.timeFontFamily,
                        companionFont = fontOption.companionFontFamily,
                        sizeScale = safeSizeScale,
                        companionScale = companionSizeScale,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        textShadow = textShadow,
                        dotColor = dotColor,
                        pillFill = pillFill,
                        pillBorder = pillBorder
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalStackedClockContent(
    stackedHour: String,
    stackedMinute: String,
    dateText: String,
    weatherTemp: String?,
    weatherCondition: String,
    weatherCode: Int,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    showStatusDot: Boolean,
    showTimer: Boolean,
    timerLabel: String,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    displayFont: FontFamily,
    companionFont: FontFamily,
    sizeScale: Float,
    companionScale: Float,
    primaryColor: Color,
    secondaryColor: Color,
    textShadow: Shadow,
    dotColor: Color,
    pillFill: Color,
    pillBorder: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showClock) {
            Text(
                text = "$stackedHour\n$stackedMinute",
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (48f * sizeScale).sp,
                    lineHeight = (44f * sizeScale).sp,
                    letterSpacing = (-0.5).sp,
                    color = primaryColor,
                    shadow = textShadow,
                    textAlign = TextAlign.Center
                ),
                maxLines = 2
            )
        }
        if (showDate) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateText,
                style = TextStyle(
                    fontFamily = companionFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (12f * companionScale).sp,
                    letterSpacing = 1.1.sp,
                    color = secondaryColor,
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showWeather && weatherTemp != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showStatusDot) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                } else {
                    ClockWeatherGlyph(weatherCode = weatherCode, size = 12.dp)
                }
                Text(
                    text = "$weatherTemp $weatherCondition",
                    style = TextStyle(
                        fontFamily = companionFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = (11.5f * companionScale).sp,
                        color = secondaryColor,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showTimer) {
            Spacer(modifier = Modifier.height(4.dp))
            SlimTimerPillButton(
                label = timerLabel,
                isRunning = isTimerRunning,
                onClick = onToggleTimer,
                companionFont = companionFont,
                companionScale = companionScale,
                textColor = secondaryColor,
                fillColor = pillFill,
                borderColor = pillBorder
            )
        }
    }
}

@Composable
private fun HorizontalCondensedClockContent(
    timeText: String,
    dateText: String,
    weatherTemp: String?,
    weatherCondition: String,
    weatherCode: Int,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    showStatusDot: Boolean,
    showTimer: Boolean,
    timerLabel: String,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    displayFont: FontFamily,
    companionFont: FontFamily,
    sizeScale: Float,
    companionScale: Float,
    primaryColor: Color,
    secondaryColor: Color,
    textShadow: Shadow,
    dotColor: Color,
    pillFill: Color,
    pillBorder: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showClock) {
            Text(
                text = timeText,
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (52f * sizeScale).sp,
                    lineHeight = (52f * sizeScale).sp,
                    letterSpacing = 0.5.sp,
                    color = primaryColor,
                    shadow = textShadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showDate || (showWeather && weatherTemp != null)) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showDate) {
                    Text(
                        text = dateText,
                        style = TextStyle(
                            fontFamily = companionFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = (12f * companionScale).sp,
                            color = secondaryColor,
                            shadow = textShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showDate && showWeather && weatherTemp != null) {
                    if (showStatusDot) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    } else {
                        Text(
                            text = "•",
                            color = secondaryColor,
                            fontSize = (12f * companionScale).sp
                        )
                    }
                }
                if (showWeather && weatherTemp != null) {
                    ClockWeatherGlyph(weatherCode = weatherCode, size = 13.dp)
                    Text(
                        text = "$weatherTemp $weatherCondition",
                        style = TextStyle(
                            fontFamily = companionFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = (12f * companionScale).sp,
                            color = secondaryColor,
                            shadow = textShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (showTimer) {
            Spacer(modifier = Modifier.height(6.dp))
            SlimTimerPillButton(
                label = timerLabel,
                isRunning = isTimerRunning,
                onClick = onToggleTimer,
                companionFont = companionFont,
                companionScale = companionScale,
                textColor = secondaryColor,
                fillColor = pillFill,
                borderColor = pillBorder
            )
        }
    }
}

@Composable
private fun DateFirstHeaderClockContent(
    dateHeader: String,
    timeText: String,
    weatherTemp: String?,
    weatherCondition: String,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    showStatusDot: Boolean,
    showTimer: Boolean,
    timerLabel: String,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    displayFont: FontFamily,
    companionFont: FontFamily,
    sizeScale: Float,
    companionScale: Float,
    primaryColor: Color,
    secondaryColor: Color,
    textShadow: Shadow,
    dotColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showDate) {
            Text(
                text = dateHeader,
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (28f * sizeScale).sp,
                    lineHeight = (30f * sizeScale).sp,
                    letterSpacing = 0.6.sp,
                    color = primaryColor,
                    shadow = textShadow,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showClock) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontFamily = companionFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (13f * companionScale).sp,
                        color = secondaryColor,
                        shadow = textShadow
                    ),
                    maxLines = 1
                )
            }
            if (showClock && showWeather && weatherTemp != null) {
                if (showStatusDot) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                } else {
                    Text(text = "•", color = secondaryColor, fontSize = (12f * companionScale).sp)
                }
            }
            if (showWeather && weatherTemp != null) {
                Text(
                    text = "$weatherTemp $weatherCondition",
                    style = TextStyle(
                        fontFamily = companionFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = (13f * companionScale).sp,
                        color = secondaryColor,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showTimer) {
                Text(text = "•", color = secondaryColor, fontSize = (12f * companionScale).sp)
                Text(
                    text = timerLabel,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleTimer)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    style = TextStyle(
                        fontFamily = companionFont,
                        fontWeight = if (isTimerRunning) FontWeight.Bold else FontWeight.Medium,
                        fontSize = (13f * companionScale).sp,
                        color = if (isTimerRunning) dotColor else secondaryColor,
                        shadow = textShadow
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DateHeaderSlimBarClockContent(
    dateHeader: String,
    timeText: String,
    weatherTemp: String?,
    weatherCondition: String,
    weatherCode: Int,
    condensedHeader: Boolean,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    showStatusDot: Boolean,
    showSlimBar: Boolean,
    showTimer: Boolean,
    timerLabel: String,
    isTimerRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    displayFont: FontFamily,
    companionFont: FontFamily,
    sizeScale: Float,
    companionScale: Float,
    primaryColor: Color,
    secondaryColor: Color,
    textShadow: Shadow,
    dotColor: Color,
    pillFill: Color,
    pillBorder: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showDate) {
            val baseDateSize = if (condensedHeader) 42f else 28f
            val baseLineHeight = if (condensedHeader) 42f else 30f
            Text(
                text = dateHeader,
                style = TextStyle(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (baseDateSize * sizeScale).sp,
                    lineHeight = (baseLineHeight * sizeScale).sp,
                    letterSpacing = if (condensedHeader) 0.4.sp else 0.7.sp,
                    color = primaryColor,
                    shadow = textShadow,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        val barContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (showClock) {
                    Text(
                        text = timeText,
                        style = TextStyle(
                            fontFamily = companionFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = (12.5f * companionScale).sp,
                            color = secondaryColor
                        ),
                        maxLines = 1
                    )
                }

                if (showClock && showWeather && weatherTemp != null) {
                    if (showStatusDot && !condensedHeader) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    } else {
                        Text(
                            text = "•",
                            color = secondaryColor,
                            fontSize = (12f * companionScale).sp
                        )
                    }
                }

                if (showWeather && weatherTemp != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (condensedHeader) weatherTemp else "$weatherTemp $weatherCondition",
                            style = TextStyle(
                                fontFamily = companionFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = (12.5f * companionScale).sp,
                                color = secondaryColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (condensedHeader) {
                            ClockWeatherGlyph(weatherCode = weatherCode, size = 14.dp)
                        }
                    }
                }

                if (showTimer) {
                    Text(
                        text = "•",
                        color = secondaryColor,
                        fontSize = (12f * companionScale).sp
                    )
                    Row(
                        modifier = Modifier
                            .testTag("clock_widget_timer_toggle")
                            .clip(CircleShape)
                            .clickable(onClick = onToggleTimer)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isTimerRunning) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                        Text(
                            text = timerLabel,
                            style = TextStyle(
                                fontFamily = companionFont,
                                fontWeight = if (isTimerRunning) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = (12.5f * companionScale).sp,
                                color = secondaryColor
                            ),
                            maxLines = 1
                        )
                        if (isTimerRunning) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Pause timer",
                                tint = secondaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showSlimBar) {
            Surface(
                shape = CircleShape,
                color = pillFill,
                border = BorderStroke(1.dp, pillBorder),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp
            ) {
                barContent()
            }
        } else {
            barContent()
        }
    }
}

@Composable
private fun SlimTimerPillButton(
    label: String,
    isRunning: Boolean,
    onClick: () -> Unit,
    companionFont: FontFamily,
    companionScale: Float = 1.0f,
    textColor: Color,
    fillColor: Color,
    borderColor: Color
) {
    Surface(
        modifier = Modifier
            .testTag("clock_widget_timer_pill")
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = fillColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isRunning) "Pause timer" else "Start timer",
                tint = textColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = companionFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = (11.5f * companionScale).sp,
                    color = textColor
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun ClockWeatherGlyph(
    weatherCode: Int,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val (icon: ImageVector, tint: Color) = when (weatherCode) {
        0, 1 -> Icons.Rounded.WbSunny to Color(0xFFF59E0B)
        2 -> Icons.Rounded.WbTwilight to Color(0xFFFBBF24)
        3, 45, 48 -> Icons.Rounded.Cloud to Color(0xFF94A3B8)
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.Umbrella to Color(0xFF38BDF8)
        71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit to Color(0xFFBAE6FD)
        95, 96, 99 -> Icons.Rounded.Bolt to Color(0xFFFACC15)
        else -> Icons.Rounded.NightsStay to Color(0xFFCBD5E1)
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun ClockPresetPickerGalleryCard(
    selectedPreset: SemifinalistClockPreset,
    onSelectPreset: (SemifinalistClockPreset) -> Unit,
    clockFontFamilyId: String,
    clockSizeScale: Float = 1.0f,
    clockSubheaderSizeScale: Float = 1.0f,
    clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    use24Hour: Boolean,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    showSeconds: Boolean,
    showStatusDot: Boolean,
    showSlimBar: Boolean,
    showTimer: Boolean,
    timerDurationSec: Int,
    timerEndEpochMs: Long,
    timerPausedRemainingSec: Int,
    weather: WeatherForecastState,
    temperatureUnit: TemperatureUnit,
    accentColor: WidgetAccentColor,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live serene backdrop preview of selected preset
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF79B4D2),
                            Color(0xFFA7D8CE),
                            Color(0xFFD5E7DC)
                        )
                    )
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            FixelClockWidget(
                preset = selectedPreset,
                clockFontFamilyId = clockFontFamilyId,
                clockSizeScale = clockSizeScale,
                clockSubheaderSizeScale = clockSubheaderSizeScale,
                clockHeaderColor = clockHeaderColor,
                clockSubheaderColor = clockSubheaderColor,
                use24Hour = use24Hour,
                showClock = showClock,
                showDate = showDate,
                showWeather = showWeather,
                showSeconds = showSeconds,
                showStatusDot = showStatusDot,
                showSlimBar = showSlimBar,
                showTimer = showTimer,
                timerDurationSec = timerDurationSec,
                timerEndEpochMs = timerEndEpochMs,
                timerPausedRemainingSec = timerPausedRemainingSec,
                weather = weather,
                temperatureUnit = temperatureUnit,
                backgroundOpacity = 0.0f,
                accentColor = accentColor,
                preferDarkForegroundOnTransparent = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(SemifinalistClockPreset.entries, key = { it.id }) { preset ->
                val selected = preset == selectedPreset
                Surface(
                    modifier = Modifier
                        .testTag("clock_preset_chip_${preset.indexNumber}")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "${preset.indexNumber} · ${preset.shortLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}
