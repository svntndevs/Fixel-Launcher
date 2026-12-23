package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.iconPackDisplayName
import com.example.model.toLegacyShapeOption
import com.example.ui.components.AppIconItem
import com.example.ui.components.iconShapeFor
import com.example.ui.components.toHomeIconVisualStyle
import kotlin.math.roundToInt

private val DEDICATED_ICON_SHAPES = listOf(
    IconShape.SYSTEM to "System",
    IconShape.CIRCLE to "Circle",
    IconShape.SQUIRCLE to "Squircle",
    IconShape.ROUNDED_SQUARE to "Rounded",
    IconShape.TEARDROP to "Teardrop",
    IconShape.HEXAGON to "Hexagon"
)

@Composable
fun IconSettingsScreen(
    fixelSettings: FixelSettingsState,
    installedApps: List<AppInfo>,
    availableIconPacks: List<IconPackInfo>,
    appIconCache: AppIconCache,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val previewApps = remember(installedApps) { installedApps.take(4) }
    val activePackName = iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)
    val externalPackCount = remember(availableIconPacks) {
        availableIconPacks.count { it.builtIn == null && !it.packageName.isNullOrBlank() }
    }
    val textPercent = (fixelSettings.textScale * 100f).roundToInt()

    FixelSubScreenScaffold(
        title = "Icon settings",
        subtitle = "${fixelSettings.iconShape.displayName} · $activePackName · ${fixelSettings.homeIconSizeDp.roundToInt()} dp",
        onBack = onBack,
        onMinimize = onMinimize,
        actions = {
            IconButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            iconShape = IconShape.CIRCLE,
                            activeIconPackId = "fixel_adaptive",
                            homeIconSizeDp = 56f,
                            drawerIconSizeDp = 54f,
                            showHomeLabels = true,
                            showDrawerLabels = true,
                            adaptiveIcons = true,
                            monochromeThemedIcons = false,
                            textScale = 1.0f
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("icon_settings_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = "Reset icon settings"
                )
            }
        }
    ) {
        if (previewApps.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("icon_settings_preview_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "LIVE ICON PREVIEW · ${fixelSettings.iconShape.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top
                        ) {
                            previewApps.forEach { app ->
                                AppIconItem(
                                    app = app,
                                    appIconCache = appIconCache,
                                    iconSize = fixelSettings.homeIconSizeDp.dp.coerceIn(36.dp, 68.dp),
                                    showLabel = fixelSettings.showHomeLabels,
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
            FixelSectionHeader("Icon pack & shape")
        }

        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.Layers,
                    title = "Icon packs & per-app icons",
                    subtitle = if (externalPackCount > 0) {
                        "$activePackName · $externalPackCount 3rd-party pack${if (externalPackCount == 1) "" else "s"} installed"
                    } else {
                        "$activePackName · Built-in & per-app overrides"
                    },
                    onClick = { onNavigateToRoute(FixelRoute.ICON_PACKS) },
                    testTag = "icon_settings_packs_row"
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FixelTonalIconBadge(
                            icon = Icons.Outlined.RoundedCorner,
                            contentDescription = "Icon shape"
                        )
                        Column {
                            Text(
                                text = "Icon shape",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = fixelSettings.iconShape.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DEDICATED_ICON_SHAPES.chunked(3).forEach { rowShapes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowShapes.forEach { (shape, label) ->
                                    val selected = fixelSettings.iconShape == shape
                                    val scale by animateFloatAsState(
                                        targetValue = if (selected) 1.03f else 1.0f,
                                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
                                        label = "iconSettingsShapeSpring_${shape.name}"
                                    )
                                    val cardBg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        label = "iconSettingsShapeBg_${shape.name}"
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = cardBg,
                                        border = if (selected) null else BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                        ),
                                        shadowElevation = if (selected) 2.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .scale(scale)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onUpdateSettings { it.copy(iconShape = shape) }
                                            }
                                            .testTag("icon_settings_shape_${shape.name.lowercase()}")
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
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FixelSectionHeader("Sizes & labels")
        }

        item {
            FixelSettingsGroupCard {
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Home icon size",
                    valueLabel = "${fixelSettings.homeIconSizeDp.roundToInt()} dp",
                    value = fixelSettings.homeIconSizeDp,
                    valueRange = 36f..68f,
                    steps = 15,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(homeIconSizeDp = next.roundToInt().toFloat()) }
                    },
                    testTag = "icon_settings_home_size_slider"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Apps,
                    title = "App drawer icon size",
                    valueLabel = "${fixelSettings.drawerIconSizeDp.roundToInt()} dp",
                    value = fixelSettings.drawerIconSizeDp,
                    valueRange = 36f..68f,
                    steps = 15,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(drawerIconSizeDp = next.roundToInt().toFloat()) }
                    },
                    testTag = "icon_settings_drawer_size_slider"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.TextFields,
                    title = "Icon label & text size",
                    subtitle = "Scale labels & typography up to 200%",
                    valueLabel = "$textPercent%",
                    value = fixelSettings.textScale,
                    valueRange = 0.85f..2.00f,
                    steps = 22,
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.85f, 2.00f)
                        onUpdateSettings { it.copy(textScale = snapped) }
                    },
                    testTag = "icon_settings_label_scale_slider"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.AutoMirrored.Outlined.Label,
                    title = "Home screen icon labels",
                    subtitle = "Display app titles under desktop icons",
                    checked = fixelSettings.showHomeLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showHomeLabels = checked) }
                    },
                    testTag = "icon_settings_home_labels_switch"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.AutoMirrored.Outlined.Label,
                    title = "App drawer icon labels",
                    subtitle = "Display app titles in All Apps list",
                    checked = fixelSettings.showDrawerLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showDrawerLabels = checked) }
                    },
                    testTag = "icon_settings_drawer_labels_switch"
                )
            }
        }

        item {
            FixelSectionHeader("Icon styling")
        }

        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Adaptive icon framing",
                    subtitle = "Uniformly frame all launcher and drawer icons",
                    checked = fixelSettings.adaptiveIcons,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(adaptiveIcons = checked) }
                    },
                    testTag = "icon_settings_adaptive_switch"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Palette,
                    title = "ThemeIcons",
                    subtitle = "Match app icons to your wallpaper colors (Material You)",
                    checked = fixelSettings.monochromeThemedIcons,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(monochromeThemedIcons = checked) }
                    },
                    testTag = "icon_settings_monochrome_switch"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Palette,
                    title = "Material You dynamic colors",
                    subtitle = "Theme launcher, settings & ThemeIcons from active wallpaper",
                    checked = fixelSettings.dynamicColors,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dynamicColors = checked) }
                    },
                    testTag = "icon_settings_dynamic_colors_switch"
                )
            }
        }
    }
}
