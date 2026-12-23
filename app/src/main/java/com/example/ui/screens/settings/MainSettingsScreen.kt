package com.example.ui.screens.settings

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.FixelPermissionsHelper
import com.example.model.DrawerLayout
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.IconPackInfo
import com.example.model.formatAnimationSpeedLabel
import com.example.model.iconPackDisplayName
import kotlin.math.roundToInt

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
    onMinimize: () -> Unit = onClose,
    onNavigateToRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionSnapshot by remember(context) {
        mutableStateOf(FixelPermissionsHelper.readStatusSnapshot(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = FixelPermissionsHelper.readStatusSnapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val activePackName = iconPackDisplayName(fixelSettings.activeIconPackId, availableIconPacks)

    val categories = listOf(
        FixelMainCategoryItem(
            route = FixelRoute.HOME_SCREEN,
            title = "Home screen",
            subtitle = "${fixelSettings.gridColumns}×${fixelSettings.gridRows} grid · Dock · Folders · Widgets",
            icon = Icons.Outlined.Home,
            testTag = "category_home_screen"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.ICON_SETTINGS,
            title = "Icon settings",
            subtitle = "${fixelSettings.iconShape.displayName} · $activePackName · ${fixelSettings.homeIconSizeDp.roundToInt()} dp",
            icon = Icons.Outlined.Category,
            testTag = "category_icon_settings"
        ),
        FixelMainCategoryItem(
            route = FixelRoute.APPEARANCE,
            title = "Appearance",
            subtitle = "${fixelSettings.themeMode.displayName} · ${fixelSettings.fontFamilyName} · ${formatAnimationSpeedLabel(fixelSettings.animationScale)}",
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
            subtitle = "Restore Fixel, Lawnchair, Smart & Nova · About",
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
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("minimize_fixel_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PictureInPictureAlt,
                        contentDescription = "Minimize Fixel Settings",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_fixel_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Fixel Settings",
                        tint = MaterialTheme.colorScheme.onBackground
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_fixel_logo_fg),
                            contentDescription = "Fixel Launcher",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fixel Settings",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Make your home yours.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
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
                item {
                    val missingCount = (permissionSnapshot.essentialTotalCount - permissionSnapshot.essentialReadyCount)
                        .coerceAtLeast(0)
                    FixelSettingsGroupCard {
                        FixelNavigationRow(
                            icon = Icons.Outlined.AdminPanelSettings,
                            title = "Permissions & system access",
                            subtitle = "Default home, notifications, battery, ColorOS app list & screen off",
                            badgeText = if (missingCount == 0) {
                                "Ready"
                            } else {
                                "${permissionSnapshot.essentialReadyCount}/${permissionSnapshot.essentialTotalCount}"
                            },
                            onClick = { onNavigateToRoute(FixelRoute.PERMISSIONS) },
                            testTag = "category_permissions"
                        )
                    }
                }
            }
        }
    }
}
