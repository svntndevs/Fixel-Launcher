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
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.ZoomOutMap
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
import com.example.model.ANIMATION_SPEED_OPTIONS
import com.example.model.AppLaunchAnimation
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.HomePageTransition
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.ThemeMode
import com.example.model.animationSpeedDescription
import com.example.model.formatAnimationSpeedLabel
import com.example.model.iconPackDisplayName
import com.example.model.normalizeAnimationSpeed
import com.example.model.toLegacyShapeOption
import com.example.ui.components.iconShapeFor
import kotlin.math.roundToInt

private val APPEARANCE_ICON_SHAPES = listOf(
    IconShape.SYSTEM to "System",
    IconShape.CIRCLE to "Circle",
    IconShape.SQUIRCLE to "Squircle",
    IconShape.ROUNDED_SQUARE to "Rounded",
    IconShape.TEARDROP to "Teardrop",
    IconShape.HEXAGON to "Hexagon"
)

@Composable
fun AppearanceSettingsScreen(
    fixelSettings: FixelSettingsState,
    availableIconPacks: List<IconPackInfo> = emptyList(),
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val activeSpeed = normalizeAnimationSpeed(fixelSettings.animationScale)
    val activePackName = iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)
    val externalPackCount = remember(availableIconPacks) {
        availableIconPacks.count { it.builtIn == null && !it.packageName.isNullOrBlank() }
    }

    FixelSubScreenScaffold(
        title = "Appearance",
        subtitle = "Wallpaper & style, icons, text & motion",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.Wallpaper,
                    title = "Wallpaper & style",
                    subtitle = "Home wallpaper, auto-changer folder & clock style",
                    onClick = onOpenWallpapers,
                    testTag = "appearance_wallpaper_style"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Category,
                    title = "Icon settings",
                    subtitle = "${fixelSettings.iconShape.displayName} · ${fixelSettings.homeIconSizeDp.roundToInt()} dp · Adaptive & ThemeIcons",
                    onClick = { onNavigateToRoute(FixelRoute.ICON_SETTINGS) },
                    testTag = "appearance_icon_settings_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Layers,
                    title = "Icon packs & per-app icons",
                    subtitle = if (externalPackCount > 0) {
                        "$activePackName · $externalPackCount 3rd-party pack${if (externalPackCount == 1) "" else "s"} installed"
                    } else {
                        "$activePackName · 3rd-party packs & per-app overrides"
                    },
                    onClick = { onNavigateToRoute(FixelRoute.ICON_PACKS) },
                    testTag = "appearance_icon_packs_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.TextFields,
                    title = "Text",
                    subtitle = "${fixelSettings.fontFamilyName} · ${(fixelSettings.textScale * 100f).roundToInt()}% text size",
                    onClick = { onNavigateToRoute(FixelRoute.TEXT_SETTINGS) },
                    testTag = "appearance_text_settings_row"
                )
            }
        }

        item {
            FixelSectionHeader("Icons")
        }

        item {
            FixelSettingsGroupCard {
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
                        APPEARANCE_ICON_SHAPES.chunked(3).forEach { rowShapes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowShapes.forEach { (shape, label) ->
                                    val selected = fixelSettings.iconShape == shape
                                    val scale by animateFloatAsState(
                                        targetValue = if (selected) 1.03f else 1.0f,
                                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
                                        label = "iconShapeSpring_${shape.name}"
                                    )
                                    val cardBg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        label = "iconShapeBg_${shape.name}"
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
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Home screen icon size",
                    valueLabel = "${fixelSettings.homeIconSizeDp.roundToInt()} dp",
                    value = fixelSettings.homeIconSizeDp,
                    valueRange = 36f..68f,
                    steps = 15,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(homeIconSizeDp = next.roundToInt().toFloat()) }
                    },
                    testTag = "home_icon_size_slider"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.AutoMirrored.Outlined.Label,
                    title = "Icon labels on home screen",
                    subtitle = "Show or hide app labels below icons on desktop",
                    checked = fixelSettings.showHomeLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showHomeLabels = checked) }
                    },
                    testTag = "toggle_home_labels"
                )
            }
        }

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
                            AppearanceOptionPill(
                                label = label,
                                selected = selected,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                testTag = "theme_pill_${mode.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Palette,
                    title = "Material You dynamic colors",
                    subtitle = "Apply wallpaper palette to launcher, Fixel Settings & ThemeIcons",
                    checked = fixelSettings.dynamicColors,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dynamicColors = checked) }
                    },
                    testTag = "appearance_dynamic_colors_switch"
                )
            }
        }

        item {
            FixelSectionHeader("Animations")
        }

        item {
            FixelSettingsGroupCard(modifier = Modifier.testTag("appearance_animations_card")) {
                // 1. Home Page Transition
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Home Page Transition",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (fixelSettings.homePageTransition == HomePageTransition.PIXEL_GLIDE) {
                                "Pixel Glide (Default)"
                            } else {
                                fixelSettings.homePageTransition.displayName
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomePageTransition.entries.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { transition ->
                                    AppearanceOptionPill(
                                        label = transition.displayName,
                                        selected = fixelSettings.homePageTransition == transition,
                                        onClick = {
                                            onUpdateSettings { it.copy(homePageTransition = transition) }
                                        },
                                        testTag = "home_transition_pill_${transition.name.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                FixelRowDivider()

                // 2. App Open & Close
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Open & Close",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (fixelSettings.appLaunchAnimation == AppLaunchAnimation.ICON_MORPH) {
                                "Icon Morph (Default)"
                            } else {
                                fixelSettings.appLaunchAnimation.displayName
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLaunchAnimation.entries.forEach { anim ->
                            AppearanceOptionPill(
                                label = anim.displayName,
                                selected = fixelSettings.appLaunchAnimation == anim,
                                onClick = {
                                    onUpdateSettings { it.copy(appLaunchAnimation = anim) }
                                },
                                testTag = "app_launch_pill_${anim.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                FixelRowDivider()

                // 3. Animation Speed
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Animation Speed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = animationSpeedDescription(activeSpeed),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ANIMATION_SPEED_OPTIONS.chunked(3).forEach { speedRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                speedRow.forEach { speed ->
                                    val selected = if (speed <= 0.05f) {
                                        activeSpeed <= 0.05f
                                    } else {
                                        kotlin.math.abs(activeSpeed - speed) < 0.05f
                                    }
                                    val label = formatAnimationSpeedLabel(speed)
                                    AppearanceOptionPill(
                                        label = label,
                                        selected = selected,
                                        onClick = {
                                            onUpdateSettings { it.copy(animationScale = speed) }
                                        },
                                        testTag = "animation_pill_${label.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                FixelRowDivider()

                // 4. Wallpaper Zoom
                FixelSwitchRow(
                    icon = Icons.Outlined.ZoomOutMap,
                    title = "Wallpaper Zoom",
                    subtitle = "Subtle wallpaper zoom-out when opening the drawer, folders, or unlocking",
                    checked = fixelSettings.wallpaperZoomEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(wallpaperZoomEnabled = enabled) }
                    },
                    testTag = "wallpaper_zoom_switch"
                )
            }
        }
    }
}

@Composable
private fun AppearanceOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
