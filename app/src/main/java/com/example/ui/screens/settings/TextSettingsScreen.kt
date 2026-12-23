package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.FixelSettingsState
import com.example.ui.components.AppIconItem
import com.example.ui.components.toHomeIconVisualStyle
import com.example.ui.theme.FIXEL_FONT_OPTIONS
import com.example.ui.theme.resolveFixelFontFamily
import kotlin.math.roundToInt

private val TEXT_SCALE_PRESETS = listOf(
    0.85f to "Small",
    1.00f to "Default",
    1.15f to "Large",
    1.30f to "Extra",
    1.50f to "Huge",
    2.00f to "Max"
)

@Composable
fun TextSettingsScreen(
    fixelSettings: FixelSettingsState,
    installedApps: List<AppInfo>,
    appIconCache: AppIconCache,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val previewApps = remember(installedApps) { installedApps.take(4) }
    val activeFontFamily = remember(fixelSettings.fontFamilyName) {
        resolveFixelFontFamily(fixelSettings.fontFamilyName)
    }
    val sizePercent = (fixelSettings.textScale * 100f).roundToInt()

    FixelSubScreenScaffold(
        title = "Text",
        subtitle = "${fixelSettings.fontFamilyName} · $sizePercent% text size",
        onBack = onBack,
        onMinimize = onMinimize,
        actions = {
            IconButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            fontFamilyName = "Inter",
                            textScale = 1.0f
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("text_settings_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = "Reset text settings"
                )
            }
        }
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_settings_preview_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PREVIEW · ${fixelSettings.fontFamilyName.uppercase()} · $sizePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "At a Glance · Sat, Dec 5",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = activeFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Adjust text size and typeface across Fixel home labels, folders, widgets, and settings.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = activeFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (previewApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top
                        ) {
                            previewApps.forEach { app ->
                                AppIconItem(
                                    app = app,
                                    appIconCache = appIconCache,
                                    iconSize = 46.dp,
                                    showLabel = true,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    hasTextShadow = false,
                                    visualStyle = fixelSettings.toHomeIconVisualStyle(
                                        packageName = app.packageName,
                                        labelTextScale = fixelSettings.textScale
                                    ),
                                    onClick = {},
                                    onLongClick = {},
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            FixelSectionHeader(title = "Text size")
        }

        item {
            FixelSettingsGroupCard {
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Text size",
                    subtitle = "Scales app labels, widget captions & UI typography",
                    valueLabel = "$sizePercent%",
                    value = fixelSettings.textScale,
                    valueRange = 0.85f..2.00f,
                    steps = 22,
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.85f, 2.00f)
                        onUpdateSettings { it.copy(textScale = snapped) }
                    },
                    testTag = "text_scale_slider"
                )
                FixelRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TEXT_SCALE_PRESETS.forEach { (presetScale, label) ->
                        val selected = kotlin.math.abs(fixelSettings.textScale - presetScale) < 0.03f
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateSettings { it.copy(textScale = presetScale) } },
                            label = { Text("$label (${(presetScale * 100).roundToInt()}%)") },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("text_scale_preset_${label.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            FixelSectionHeader(title = "Font type")
        }

        item {
            FixelSettingsGroupCard {
                FIXEL_FONT_OPTIONS.forEachIndexed { index, option ->
                    val selected = fixelSettings.fontFamilyName == option.id ||
                        (option.id == "Roboto" && fixelSettings.fontFamilyName == "Sans Serif") ||
                        (option.id == "Roboto Mono" && fixelSettings.fontFamilyName == "Monospace") ||
                        (option.id == "Merriweather" && fixelSettings.fontFamilyName == "Serif")
                    val safeTag = option.id.lowercase().replace(' ', '_')

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings { it.copy(fontFamilyName = option.id) }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("font_option_$safeTag"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                onUpdateSettings { it.copy(fontFamilyName = option.id) }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = option.fontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = option.fontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "AaBb",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = option.fontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (index < FIXEL_FONT_OPTIONS.lastIndex) {
                        FixelRowDivider()
                    }
                }
            }
        }
    }
}
