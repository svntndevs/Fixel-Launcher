package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterBAndW
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.FIXEL_BUILTIN_ICON_PACKS
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.iconPackDisplayName
import com.example.model.resolveIconPackId
import com.example.model.toLegacyShapeOption
import com.example.ui.components.iconShapeFor
import com.example.ui.components.rememberFixelHaptics

private val PACK_BADGES = mapOf(
    "fixel_adaptive" to "Featured",
    "lawnicons" to "Minimal",
    "borealis" to "Vibrant",
    "pix_material" to "Dynamic",
    "delta_minimal" to "Clean",
    "system_default" to "System"
)

@Composable
fun IconPacksSettingsScreen(
    fixelSettings: FixelSettingsState,
    installedApps: List<AppInfo>,
    availableIconPacks: List<IconPackInfo>,
    appIconCache: AppIconCache,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onSetPerAppOverride: (packageName: String, packId: String?) -> Unit,
    onRefreshIconPacks: () -> Unit = {},
    onBack: () -> Unit
) {
    val haptics = rememberFixelHaptics(fixelSettings.hapticFeedback)
    var appSearch by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }

    LaunchedEffect(Unit) {
        onRefreshIconPacks()
    }

    val previewApps = remember(installedApps) { installedApps.take(3) }
    val previewApp = previewApps.firstOrNull()
    val filteredApps = remember(installedApps, appSearch) {
        val q = appSearch.trim()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }
    val externalPacks = remember(availableIconPacks) {
        availableIconPacks.filter { it.builtIn == null && !it.packageName.isNullOrBlank() }
    }
    val builtInPackIds = remember {
        FIXEL_BUILTIN_ICON_PACKS.map { it.id }
    }
    val allPackIds = remember(builtInPackIds, externalPacks) {
        (externalPacks.map { it.id } + builtInPackIds).distinct()
    }

    FixelSubScreenScaffold(
        title = "Icon packs",
        subtitle = if (externalPacks.isNotEmpty()) {
            "${externalPacks.size} 3rd-party pack${if (externalPacks.size == 1) "" else "s"} installed"
        } else {
            "Built-in & 3rd-party icon packs"
        },
        onBack = onBack,
        actions = {
            IconButton(
                onClick = {
                    haptics.tap()
                    onRefreshIconPacks()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_icon_packs_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Scan for 3rd-party icon packs"
                )
            }
        }
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.Contrast,
                    title = "Adaptive icons",
                    subtitle = "Uniform squircle/circle masking and tonal framing",
                    checked = fixelSettings.adaptiveIcons,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(adaptiveIcons = checked) }
                    },
                    testTag = "toggle_adaptive_icons"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.FilterBAndW,
                    title = "Monochrome themed icons",
                    subtitle = "Tint icon silhouettes with Material You colors",
                    checked = fixelSettings.monochromeThemedIcons,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(monochromeThemedIcons = checked) }
                    },
                    testTag = "toggle_monochrome_icons"
                )
            }
        }

        // Dedicated 3rd-Party Icon Packs section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixelSectionHeader("3rd-Party Icon Packs (${externalPacks.size})")
                TextButton(
                    onClick = {
                        haptics.tap()
                        onRefreshIconPacks()
                    }
                ) {
                    Text("Rescan")
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                if (externalPacks.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("external_icon_packs_empty_card"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FixelTonalIconBadge(
                            icon = Icons.Outlined.Extension,
                            contentDescription = "3rd-party icon packs"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No 3rd-party icon packs installed",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Install any icon pack APK (Nova, ADW, Lawnchair, or Pixel compatible) and tap Rescan to apply it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    externalPacks.forEachIndexed { idx, extPack ->
                        val isSelected = fixelSettings.activeIconPackId == extPack.id
                        ExternalIconPackRow(
                            pack = extPack,
                            previewApps = previewApps,
                            shape = fixelSettings.iconShape,
                            monochrome = fixelSettings.monochromeThemedIcons,
                            isSelected = isSelected,
                            appIconCache = appIconCache,
                            onSelect = {
                                haptics.confirm()
                                onUpdateSettings { it.copy(activeIconPackId = extPack.id) }
                            }
                        )
                        if (idx < externalPacks.lastIndex) {
                            FixelRowDivider()
                        }
                    }
                }
            }
        }

        item {
            FixelSectionHeader("Fixel Built-in Styles")
        }

        item {
            FixelSettingsGroupCard {
                builtInPackIds.forEachIndexed { idx, packId ->
                    val meta = FIXEL_BUILTIN_ICON_PACKS.find { it.id == packId }
                    val title = meta?.title ?: packId
                    val subtitle = meta?.subtitle ?: "Built-in icon style"
                    val badge = PACK_BADGES[packId]
                    val isSelected = fixelSettings.activeIconPackId == packId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.confirm()
                                onUpdateSettings { it.copy(activeIconPackId = packId) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("icon_pack_card_$packId"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (previewApp != null) {
                            IconPackMiniPreview(
                                app = previewApp,
                                packId = packId,
                                shape = fixelSettings.iconShape,
                                monochrome = fixelSettings.monochromeThemedIcons || packId == "lawnicons",
                                appIconCache = appIconCache
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (badge != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Active pack",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (idx < builtInPackIds.lastIndex) {
                        FixelRowDivider()
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixelSectionHeader("Per-app Overrides")
                if (fixelSettings.perAppIconPackOverrides.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            onUpdateSettings { it.copy(perAppIconPackOverrides = emptyMap()) }
                        }
                    ) {
                        Text("Clear (${fixelSettings.perAppIconPackOverrides.size})")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = appSearch,
                onValueChange = { appSearch = it },
                placeholder = { Text("Search apps to override icon pack") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredApps.take(36), key = { it.componentKey }) { app ->
            val resolvedPack = resolveIconPackId(app.packageName, fixelSettings)
            val hasOverride = fixelSettings.perAppIconPackOverrides.containsKey(app.packageName)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.tap()
                        editingApp = app
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconPackMiniPreview(
                        app = app,
                        packId = resolvedPack,
                        shape = fixelSettings.iconShape,
                        monochrome = fixelSettings.monochromeThemedIcons || resolvedPack == "lawnicons",
                        appIconCache = appIconCache
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasOverride) {
                                "Override: ${iconPackDisplayName(resolvedPack, availableIconPacks)}"
                            } else {
                                "Default (${iconPackDisplayName(resolvedPack, availableIconPacks)})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasOverride) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    val targetApp = editingApp
    if (targetApp != null) {
        val currentOverride = fixelSettings.perAppIconPackOverrides[targetApp.packageName]
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text("Icon pack for ${targetApp.label}", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.tap()
                                onSetPerAppOverride(targetApp.packageName, null)
                                editingApp = null
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentOverride == null,
                            onClick = {
                                haptics.tap()
                                onSetPerAppOverride(targetApp.packageName, null)
                                editingApp = null
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use default (${iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)})")
                    }
                    allPackIds.forEach { packId ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tap()
                                    onSetPerAppOverride(targetApp.packageName, packId)
                                    editingApp = null
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentOverride == packId,
                                onClick = {
                                    haptics.tap()
                                    onSetPerAppOverride(targetApp.packageName, packId)
                                    editingApp = null
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(iconPackDisplayName(packId, availableIconPacks))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingApp = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun ExternalIconPackRow(
    pack: IconPackInfo,
    previewApps: List<AppInfo>,
    shape: IconShape,
    monochrome: Boolean,
    isSelected: Boolean,
    appIconCache: AppIconCache,
    onSelect: () -> Unit
) {
    val pkgName = pack.packageName ?: pack.id
    val packIcon by produceState<ImageBitmap?>(initialValue = null, pkgName) {
        value = appIconCache.loadPackageIcon(pkgName, sizePx = 112)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("icon_pack_card_${pack.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val loaded = packIcon
                if (loaded != null) {
                    Image(
                        bitmap = loaded,
                        contentDescription = pack.label,
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = pack.label,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pack.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "3rd-Party",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = pkgName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Active pack",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (previewApps.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewApps.forEach { app ->
                    IconPackMiniPreview(
                        app = app,
                        packId = pack.id,
                        shape = shape,
                        monochrome = monochrome,
                        appIconCache = appIconCache
                    )
                }
            }
        }
    }
}

@Composable
internal fun IconPackMiniPreview(
    app: AppInfo,
    packId: String,
    shape: IconShape,
    monochrome: Boolean,
    appIconCache: AppIconCache
) {
    val bmp by produceState<ImageBitmap?>(
        initialValue = null,
        app.componentKey,
        packId,
        monochrome
    ) {
        value = appIconCache.loadAppIcon(
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            sizePx = 96,
            iconPackId = packId,
            monochromeForThemed = monochrome
        )
    }
    val isExternalPack = !packId.startsWith("builtin:") && packId !in setOf(
        "system_default",
        "fixel_adaptive",
        "lawnicons",
        "delta_minimal",
        "borealis",
        "pix_material"
    )
    val clipShape = remember(shape, isExternalPack, monochrome) {
        if (isExternalPack && !monochrome) RoundedCornerShape(0.dp)
        else iconShapeFor(shape.toLegacyShapeOption())
    }
    val bgColor = when {
        monochrome -> MaterialTheme.colorScheme.primaryContainer
        isExternalPack -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        packId == "delta_minimal" -> MaterialTheme.colorScheme.secondaryContainer
        packId == "borealis" -> MaterialTheme.colorScheme.inverseSurface
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .let { if (isExternalPack && !monochrome) it else it.clip(clipShape) }
            .background(bgColor, if (isExternalPack && !monochrome) RoundedCornerShape(10.dp) else clipShape)
            .then(
                if (isExternalPack && !monochrome) Modifier
                else Modifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, clipShape)
            ),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = app.label,
                colorFilter = if (monochrome) ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer) else null,
                modifier = Modifier.size(if (monochrome) 24.dp else 34.dp),
                contentScale = if (monochrome || isExternalPack) ContentScale.Fit else ContentScale.Crop
            )
        }
    }
}
