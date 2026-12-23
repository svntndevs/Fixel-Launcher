package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DrawerLayout
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.iconPackDisplayName
import com.example.ui.components.rememberFixelHaptics
import com.example.ui.theme.FIXEL_ACCENT_PRESETS

private data class FixelMainCategoryItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun FixelMainSettingsScreen(
    fixelSettings: FixelSettingsState,
    availableIconPacks: List<IconPackInfo>,
    onClose: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val haptics = rememberFixelHaptics(fixelSettings.hapticFeedback)
    val activePackName = iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)
    val accentName = FIXEL_ACCENT_PRESETS.find { it.lightHex == fixelSettings.accentHex }?.name ?: "Custom accent"

    val categories = listOf(
        FixelMainCategoryItem(
            route = FixelRoute.HOME_SCREEN,
            title = "Home screen",
            subtitle = "${fixelSettings.gridColumns}×${fixelSettings.gridRows} grid · ${fixelSettings.dockIconCount} dock icons · ${if (fixelSettings.showHomeLabels) "Labels on" else "Labels off"}",
            icon = Icons.Outlined.Home,
            testTag = "category_home_screen"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.APPEARANCE,
            title = "Appearance",
            subtitle = "$activePackName · ${fixelSettings.iconShape.displayName} · $accentName",
            icon = Icons.Outlined.Palette,
            testTag = "category_appearance"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.APP_DRAWER,
            title = "App drawer",
            subtitle = "${if (fixelSettings.drawerLayout == DrawerLayout.VERTICAL) "Vertical list" else "Paged grid"} · ${fixelSettings.hiddenPackages.size} hidden apps",
            icon = Icons.Outlined.Apps,
            testTag = "category_app_drawer"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.GESTURES,
            title = "Gestures",
            subtitle = "Double tap: ${fixelSettings.doubleTapAction} · Swipe: ${fixelSettings.swipeDownAction}",
            icon = Icons.Outlined.TouchApp,
            testTag = "category_gestures"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.SEARCH,
            title = "Search & feed",
            subtitle = "${fixelSettings.searchProvider.displayName} · Discover ${if (fixelSettings.discoverEnabled) "on" else "off"}",
            icon = Icons.Outlined.Search,
            testTag = "category_search"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.BACKUP_RESTORE,
            title = "System & backup",
            subtitle = "Auto backup ${if (fixelSettings.autoBackupEnabled) "on" else "off"} · v1.6 Pixel-Lawn",
            icon = Icons.Outlined.VerifiedUser,
            testTag = "category_backup_restore"
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fixel Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Make your home yours · Pixel & Lawnchair style",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Fixel Launcher",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        haptics.tap()
                        onClose()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_fixel_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Fixel Settings"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FixelSettingsGroupCard {
                        categories.forEachIndexed { index, category ->
                            FixelNavigationRow(
                                icon = category.icon,
                                title = category.title,
                                subtitle = category.subtitle,
                                onClick = { onNavigateToRoute(category.route) },
                                testTag = category.testTag
                            )
                            if (index < categories.lastIndex) {
                                FixelRowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
