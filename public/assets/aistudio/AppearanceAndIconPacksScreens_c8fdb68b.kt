package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.ThemeMode
import com.example.model.iconPackDisplayName
import com.example.model.toLegacyShapeOption
import com.example.ui.components.iconShapeFor
import com.example.ui.components.rememberFixelHaptics
import com.example.ui.theme.FIXEL_ACCENT_PRESETS

private val APPEARANCE_SHAPES = listOf(
    IconShape.SQUIRCLE to "Squircle",
    IconShape.CIRCLE to "Circle",
    IconShape.ROUNDED_SQUARE to "Rounded",
    IconShape.TEARDROP to "Teardrop"
)

@Composable
fun AppearanceSettingsScreen(
    fixelSettings: FixelSettingsState,
    availableIconPacks: List<IconPackInfo>,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onBack: () -> Unit
) {
    val haptics = rememberFixelHaptics(fixelSettings.hapticFeedback)
    val activePackName = iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)
    val externalCount = remember(availableIconPacks) {
        availableIconPacks.count { it.builtIn == null && !it.packageName.isNullOrBlank() }
    }

    FixelSubScreenScaffold(
        title = "Appearance",
        onBack = onBack
    ) {
        item {
            FixelSettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "THEME MODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark",
                            ThemeMode.SYSTEM to "System"
                        )
                        modes.forEach { (mode, label) ->
                            val selected = fixelSettings.themeMode == mode
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptics.tap()
                                        onUpdateSettings { it.copy(themeMode = mode) }
                                    }
                                    .testTag("theme_pill_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "ACCENT COLOR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FIXEL_ACCENT_PRESETS.take(4).forEach { preset ->
                            ColorSwatchCircle(
                                color = Color(preset.lightHex),
                                selected = fixelSettings.accentHex == preset.lightHex,
                                contentDescription = preset.name,
                                onClick = {
                                    onUpdateSettings { it.copy(accentHex = preset.lightHex) }
                                }
                            )
                        }
                    }
                }
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Material You dynamic colors",
                    subtitle = "Harmonize system surfaces with wallpaper palette",
                    checked = fixelSettings.dynamicColors,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dynamicColors = checked) }
                    },
                    testTag = "toggle_dynamic_colors"
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.Layers,
                    title = "Icon packs",
                    subtitle = if (externalCount > 0) {
                        "$activePackName · $externalCount 3rd-party pack${if (externalCount == 1) "" else "s"}"
                    } else {
                        "$activePackName · Built-in & 3rd-party packs"
                    },
                    onClick = { onNavigateToRoute(FixelRoute.ICON_PACKS) },
                    testTag = "nav_icon_packs"
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Icon shape (spring morph)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        APPEARANCE_SHAPES.forEach { (shape, label) ->
                            val selected = fixelSettings.iconShape == shape
                            val scale by animateFloatAsState(
                                targetValue = if (selected) 1.04f else 1.0f,
                                animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
                                label = "shapeSpring_${shape.name}"
                            )
                            val cardBg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                label = "shapeBg_${shape.name}"
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(scale)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptics.tick()
                                        onUpdateSettings { it.copy(iconShape = shape) }
                                    }
                                    .testTag("shape_tile_${shape.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    val glyphShape = remember(shape) { iconShapeFor(shape.toLegacyShapeOption()) }
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(glyphShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f)
                                                else Color.Transparent
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                shape = glyphShape
                                            )
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Monochrome themed icons",
                    subtitle = "Tint home & drawer icons with active accent",
                    checked = fixelSettings.monochromeThemedIcons,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(monochromeThemedIcons = checked) }
                    },
                    testTag = "toggle_monochrome_icons"
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "MOTION SPEED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.5f, 1.0f, 1.5f).forEach { scale ->
                            val selected = kotlin.math.abs(fixelSettings.animationScale - scale) < 0.08f
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        onUpdateSettings { it.copy(animationScale = scale) }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${scale}× motion",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Wallpaper,
                    title = "Wallpapers & style",
                    subtitle = "Switch home/lock wallpaper and clock overlay",
                    onClick = onOpenWallpapers
                )
            }
        }
    }
}

