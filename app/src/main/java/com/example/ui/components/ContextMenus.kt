package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppShortcutItem
import com.example.ui.ContextMenuTarget

@Composable
fun HomeEmptyLongPressMenu(
    onDismiss: () -> Unit,
    onWallpapers: () -> Unit,
    onWidgets: () -> Unit,
    onLawnchairSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(26.dp),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(min = 240.dp, max = 300.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("home_long_press_menu")
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                ContextMenuRow(
                    icon = Icons.Rounded.Wallpaper,
                    label = stringResource(R.string.wallpapers),
                    onClick = onWallpapers,
                    testTag = "menu_wallpapers"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.Widgets,
                    label = stringResource(R.string.widgets),
                    onClick = onWidgets,
                    testTag = "menu_widgets"
                )
                ContextMenuRow(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.lawnchair_settings),
                    onClick = onLawnchairSettings,
                    testTag = "menu_lawnchair_settings"
                )
            }
        }
    }
}

@Composable
fun AppContextMenuModal(
    target: ContextMenuTarget,
    shortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onShortcutClick: (AppShortcutItem) -> Unit,
    onPinToHome: () -> Unit,
    onPinToDock: () -> Unit,
    onAddToFolder: () -> Unit,
    onMoveOnHome: (() -> Unit)?,
    onChangeIcon: (() -> Unit)? = null,
    onRemoveFromLocation: (() -> Unit)?,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(min = 260.dp, max = 330.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("app_context_menu")
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Text(
                    text = target.app.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )

                if (shortcuts.isNotEmpty()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    shortcuts.forEach { shortcut ->
                        ContextMenuRow(
                            icon = Icons.Rounded.Bolt,
                            label = shortcut.shortLabel,
                            onClick = { onShortcutClick(shortcut) }
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                if (target.homeItemId == null && !target.isInDock && target.folderId == null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.AddToHomeScreen,
                        label = stringResource(R.string.pin_to_home),
                        onClick = onPinToHome,
                        testTag = "ctx_pin_home"
                    )
                }

                if (target.homeItemId == null && !target.isInDock) {
                    ContextMenuRow(
                        icon = Icons.Rounded.Dock,
                        label = stringResource(R.string.pin_to_dock),
                        onClick = onPinToDock,
                        testTag = "ctx_pin_dock"
                    )
                }

                if (target.homeItemId == null && target.folderId == null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = stringResource(R.string.create_folder),
                        onClick = onAddToFolder,
                        testTag = "ctx_add_folder"
                    )
                }

                if (onMoveOnHome != null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.DriveFileMove,
                        label = "Move to spot",
                        onClick = onMoveOnHome,
                        testTag = "ctx_move_spot"
                    )
                }

                if (onChangeIcon != null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.Image,
                        label = stringResource(R.string.change_icon),
                        onClick = onChangeIcon,
                        testTag = "ctx_change_icon"
                    )
                }

                if (onRemoveFromLocation != null) {
                    ContextMenuRow(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = stringResource(R.string.remove_from_home),
                        onClick = onRemoveFromLocation,
                        testTag = "ctx_remove_home"
                    )
                }

                ContextMenuRow(
                    icon = Icons.Rounded.Info,
                    label = stringResource(R.string.app_info),
                    onClick = onAppInfo,
                    testTag = "ctx_app_info"
                )

                if (target.homeItemId != null || !target.app.isSystemApp) {
                    ContextMenuRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.uninstall),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onUninstall,
                        testTag = "ctx_uninstall"
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .let { mod -> if (testTag != null) mod.testTag(testTag) else mod }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
