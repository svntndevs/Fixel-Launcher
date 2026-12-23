package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BatteryStatus
import com.example.model.TemperatureUnit
import com.example.model.formatTemperature

@Composable
fun AtAGlanceWidget(
    formattedDate: String,
    formattedTime: String,
    formattedTimeWithSeconds: String = formattedTime,
    batteryStatus: BatteryStatus,
    textColor: Color,
    showWeather: Boolean = true,
    showDate: Boolean = true,
    showSeconds: Boolean = false,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    currentTempF: Int = 68,
    textScale: Float = 1.0f,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val clampedTextScale = textScale.coerceIn(0.85f, 2.00f)
    val displayTime = if (showSeconds) {
        formattedTimeWithSeconds.ifEmpty { formattedTime }
    } else {
        formattedTime
    }
    val tempLabel = formatTemperature(currentTempF, temperatureUnit)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded }
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag("at_a_glance_widget")
    ) {
        if (showDate) {
            Text(
                text = formattedDate.ifEmpty { "Sat, Dec 5" },
                color = textColor,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                    fontSize = (23f * clampedTextScale).sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.3).sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f
                    )
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
        } else if (showSeconds) {
            Text(
                text = displayTime,
                color = textColor,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                    fontSize = (23f * clampedTextScale).sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.3).sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f
                    )
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showWeather) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Weather status",
                    tint = Color(0xFFFFCA58),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tempLabel,
                    color = textColor.copy(alpha = 0.94f),
                    style = TextStyle(
                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                        fontSize = (14f * clampedTextScale).sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.4f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    )
                )
                Text(
                    text = "•",
                    color = textColor.copy(alpha = 0.7f),
                    fontSize = (13f * clampedTextScale).sp
                )
            }
            Icon(
                imageVector = if (batteryStatus.isCharging) {
                    Icons.Rounded.BatteryChargingFull
                } else {
                    Icons.Rounded.BatteryStd
                },
                contentDescription = "Battery",
                tint = textColor.copy(alpha = 0.92f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (batteryStatus.isCharging) {
                    "${batteryStatus.levelPercent}% Charging"
                } else {
                    "${batteryStatus.levelPercent}%"
                },
                color = textColor.copy(alpha = 0.92f),
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = (14f * clampedTextScale).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.4f),
                        offset = Offset(0f, 1f),
                        blurRadius = 3f
                    )
                )
            )
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "At a Glance • $displayTime",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                if (showWeather) append("Clear skies • ")
                                append("Battery ${batteryStatus.levelPercent}%")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { onOpenSettings() }
                    ) {
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
