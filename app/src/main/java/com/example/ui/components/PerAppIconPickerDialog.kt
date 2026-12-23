package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppIconCache
import com.example.data.IconPackDrawableOption
import com.example.model.AppInfo
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.encodeCustomDrawableOverride
import com.example.model.iconPackDisplayName
import com.example.model.parseCustomDrawableOverride
import com.example.model.resolveIconPackId

@Composable
fun PerAppIconPickerDialog(
    app: AppInfo,
    fixelSettings: FixelSettingsState,
    availableIconPacks: List<IconPackInfo>,
    appIconCache: AppIconCache,
    onRefreshIconPacks: () -> Unit,
    onSelectOverride: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val externalPacks = remember(availableIconPacks) {
        availableIconPacks.filter { it.builtIn == null && !it.packageName.isNullOrBlank() }
    }
    val currentOverride = fixelSettings.perAppIconPackOverrides[app.packageName]
    val currentCustomDrawable = remember(currentOverride) { parseCustomDrawableOverride(currentOverride) }

    var selectedPackPkg by remember(externalPacks, currentOverride) {
        val initialPkg = currentCustomDrawable?.first
            ?: externalPacks.firstOrNull { it.id == currentOverride || it.packageName == currentOverride }?.let {
                it.packageName ?: it.id
            }
            ?: externalPacks.firstOrNull()?.let { it.packageName ?: it.id }
        mutableStateOf(initialPkg)
    }

    var searchQuery by remember { mutableStateOf("") }
    var packDrawables by remember { mutableStateOf<List<IconPackDrawableOption>>(emptyList()) }
    var isLoadingDrawables by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshIconPacks()
    }

    LaunchedEffect(selectedPackPkg) {
        val pkg = selectedPackPkg
        if (pkg.isNullOrBlank()) {
            packDrawables = emptyList()
            isLoadingDrawables = false
        } else {
            isLoadingDrawables = true
            packDrawables = appIconCache.loadIconPackDrawables(pkg)
            isLoadingDrawables = false
        }
    }

    val filteredDrawables = remember(packDrawables, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) packDrawables
        else packDrawables.filter {
            it.label.contains(q, ignoreCase = true) || it.drawableName.contains(q, ignoreCase = true)
        }
    }

    val resolvedPackId = resolveIconPackId(app.packageName, fixelSettings)
    val currentPreviewBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        app.componentKey,
        resolvedPackId
    ) {
        value = appIconCache.loadAppIcon(
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            sizePx = 128,
            iconPackId = resolvedPackId,
            monochromeForThemed = fixelSettings.monochromeThemedIcons
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .testTag("per_app_icon_picker_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = currentPreviewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app.label,
                                modifier = Modifier.size(40.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Change icon · ${app.label}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (currentOverride != null) {
                                "Current: ${iconPackDisplayName(currentOverride, availableIconPacks)}"
                            } else {
                                "Using default (${iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onRefreshIconPacks) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan icon packs"
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close"
                        )
                    }
                }

                // Reset / System default row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            onSelectOverride(null)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("per_app_icon_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset default")
                    }
                    if (currentOverride != "system_default") {
                        FilledTonalButton(
                            onClick = {
                                onSelectOverride("system_default")
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("per_app_icon_system_button")
                        ) {
                            Text("System icon")
                        }
                    }
                }

                if (externalPacks.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("per_app_icon_no_packs_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No 3rd-party icon packs installed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Install any 3rd-party icon pack APK (Nova, Lawnchair, ADW, or Pixel compatible) and tap Rescan to customize ${app.label}'s icon.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // 3rd-Party Pack Selector Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(externalPacks, key = { it.id }) { pack ->
                            val pkg = pack.packageName ?: pack.id
                            val isSelected = selectedPackPkg == pkg
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPackPkg = pkg },
                                label = { Text(pack.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("per_app_pack_chip_$pkg")
                            )
                        }
                    }

                    val activePkg = selectedPackPkg
                    val activePackInfo = externalPacks.find { (it.packageName ?: it.id) == activePkg }
                    if (activePkg != null && activePackInfo != null) {
                        FilledTonalButton(
                            onClick = {
                                onSelectOverride(activePackInfo.id)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("per_app_icon_apply_whole_pack")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesomeMosaic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Auto-match from ${activePackInfo.label}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentOverride == activePackInfo.id) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search icons in ${activePackInfo.label}") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("per_app_icon_search_input")
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 160.dp, max = 280.dp)
                        ) {
                            when {
                                isLoadingDrawables -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                filteredDrawables.isEmpty() -> {
                                    Text(
                                        text = if (searchQuery.isBlank()) {
                                            "No individual icons indexed in this pack. Use Auto-match above."
                                        } else {
                                            "No icons matching \"$searchQuery\""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(16.dp)
                                    )
                                }
                                else -> {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 68.dp),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(
                                            items = filteredDrawables,
                                            key = { "${it.packPackage}:${it.drawableName}" }
                                        ) { option ->
                                            val encoded = encodeCustomDrawableOverride(
                                                packPackage = option.packPackage,
                                                drawableName = option.drawableName
                                            )
                                            val isSelected = currentOverride == encoded
                                            PackDrawableGridTile(
                                                option = option,
                                                isSelected = isSelected,
                                                appIconCache = appIconCache,
                                                onClick = {
                                                    onSelectOverride(encoded)
                                                    onDismiss()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun PackDrawableGridTile(
    option: IconPackDrawableOption,
    isSelected: Boolean,
    appIconCache: AppIconCache,
    onClick: () -> Unit
) {
    val bmp by produceState<ImageBitmap?>(
        initialValue = null,
        option.packPackage,
        option.drawableName
    ) {
        value = appIconCache.loadPackDrawablePreview(
            packPackage = option.packPackage,
            drawableName = option.drawableName,
            sizePx = 112
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .testTag("pack_drawable_${option.drawableName}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp)
        ) {
            val loaded = bmp
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = option.label,
                    modifier = Modifier.size(36.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Text(
            text = option.label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
