package com.example.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.CityLocationResult
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import com.example.model.GoogleAccountState
import com.example.model.TemperatureUnit
import com.example.model.WeatherForecastState
import com.example.model.formatTemperature
import com.example.model.normalizeAnimationSpeed
import com.example.ui.FeedUiState
import com.example.ui.LauncherUiState
import kotlin.math.roundToInt

enum class FeedWeatherAtmosphere {
    CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM
}

fun classifyWeatherAtmosphere(weatherCode: Int): FeedWeatherAtmosphere = when (weatherCode) {
    0, 1 -> FeedWeatherAtmosphere.CLEAR
    2 -> FeedWeatherAtmosphere.PARTLY_CLOUDY
    3 -> FeedWeatherAtmosphere.OVERCAST
    45, 48 -> FeedWeatherAtmosphere.FOG
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> FeedWeatherAtmosphere.RAIN
    71, 73, 75, 77, 85, 86 -> FeedWeatherAtmosphere.SNOW
    95, 96, 99 -> FeedWeatherAtmosphere.THUNDERSTORM
    else -> FeedWeatherAtmosphere.CLEAR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleFeedScreen(
    state: LauncherUiState,
    isPageActive: Boolean = true,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onUpdateGoogleAccountPhoto: (String?) -> Unit = {},
    onSyncGoogleAccountPhoto: () -> Unit = {},
    onEnsureFeedLoaded: () -> Unit,
    onRefreshFeed: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onAddCustomTopic: (String) -> Unit = {},
    onToggleCustomTopic: (String) -> Unit = {},
    onRemoveCustomTopic: (String) -> Unit = {},
    onToggleSaveArticle: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSearchWeatherCities: (String) -> Unit = {},
    onClearCitySearchResults: () -> Unit = {},
    onSelectCustomWeatherLocation: (CityLocationResult) -> Unit = {},
    onUseAutomaticWeatherLocation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAccountMenu by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }

    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                onGoogleAccountPicked(accountName)
            } else {
                onShowMessage("No Google account selected")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateGoogleAccountPhoto(uri.toString())
        }
    }

    LaunchedEffect(isPageActive, state.googleAccount.accountKey) {
        if (isPageActive) {
            onEnsureFeedLoaded()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxSize()
            .testTag("google_feed_page_0")
    ) {
        val statusPad = WindowInsets.statusBars.asPaddingValues()
        val navPad = WindowInsets.navigationBars.asPaddingValues()
        val animSpeed = normalizeAnimationSpeed(state.fixelSettings.animationScale)
        val atmosphere = remember(state.weatherState.currentWeatherCode) {
            classifyWeatherAtmosphere(state.weatherState.currentWeatherCode)
        }
        val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val usesLightHeaderInk = weatherAtmosphereUsesLightInk(atmosphere, isDarkSurface)
        val headerContentColor = if (usesLightHeaderInk) Color(0xFFF5F8FC) else MaterialTheme.colorScheme.onSurface
        val headerIconTint = if (usesLightHeaderInk) Color(0xFFE6EEF8) else MaterialTheme.colorScheme.onSurfaceVariant
        Box(modifier = Modifier.fillMaxSize()) {
            WeatherFeedAtmosphericBackground(
                weatherCode = state.weatherState.currentWeatherCode,
                animSpeed = animSpeed,
                isActive = isPageActive,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("google_feed_weather_bg")
            )
            PullToRefreshBox(
                isRefreshing = state.isFeedRefreshing,
                onRefresh = onRefreshFeed,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("google_feed_pull_to_refresh")
            ) {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusPad.calculateTopPadding() + 10.dp,
                    bottom = navPad.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("google_discover_list")
            ) {
                // Pixel Discover Header: Google Wordmark + Refresh + Google Account Avatar
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        FeedGreetingHeader(
                            account = state.googleAccount,
                            textColor = headerContentColor,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onRefreshFeed,
                                modifier = Modifier.testTag("feed_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Google Feed",
                                    tint = headerIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box {
                                GoogleAccountAvatarButton(
                                    account = state.googleAccount,
                                    onClick = {
                                        if (state.googleAccount.isConnected) {
                                            showAccountMenu = true
                                        } else {
                                            runCatching {
                                                accountPickerLauncher.launch(createAccountPickerIntent())
                                            }.onFailure {
                                                onShowMessage("Add a Google account in Android Settings first")
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("feed_connect_google_top")
                                )

                                DropdownMenu(
                                    expanded = showAccountMenu && state.googleAccount.isConnected,
                                    onDismissRequest = { showAccountMenu = false },
                                    modifier = Modifier.testTag("feed_account_menu")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        GoogleAccountAvatarCircle(
                                            account = state.googleAccount,
                                            size = 42.dp
                                        )
                                        Column {
                                            Text(
                                                text = state.googleAccount.displayName ?: "Google Account",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = state.googleAccount.email.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Sync Google photo") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            onSyncGoogleAccountPhoto()
                                        },
                                        modifier = Modifier.testTag("feed_account_sync_google_photo")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Change profile picture") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoCamera,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("feed_account_change_photo")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Switch Google account") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            runCatching {
                                                accountPickerLauncher.launch(createAccountPickerIntent())
                                            }.onFailure {
                                                onShowMessage("Add a Google account in Android Settings first")
                                            }
                                        },
                                        modifier = Modifier.testTag("feed_account_switch")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sign out") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Logout,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showAccountMenu = false
                                            onDisconnectGoogleAccount()
                                        },
                                        modifier = Modifier.testTag("feed_account_sign_out")
                                    )
                                }
                            }
                        }
                    }
                }

                // Google Weather 7-Day Forecast Card (replaces top search bar)
                item {
                    GoogleWeatherSevenDayCard(
                        weather = state.weatherState,
                        temperatureUnit = state.fixelSettings.temperatureUnit,
                        onRefresh = onRefreshFeed,
                        onEditLocation = {
                            onClearCitySearchResults()
                            showLocationPicker = true
                        }
                    )
                }

            // Topic Filter Chips + Custom Topics (e.g., Anime)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(FeedTopic.entries) { topic ->
                        val selected = topic in state.settings.feedTopics
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleTopic(topic) },
                            label = { Text(topic.displayName) },
                            modifier = Modifier.testTag("feed_topic_chip_${topic.name.lowercase()}")
                        )
                    }
                    items(
                        items = state.settings.customFeedTopics,
                        key = { "custom_$it" }
                    ) { customTopic ->
                        val selected = state.settings.selectedCustomFeedTopics.any {
                            it.equals(customTopic, ignoreCase = true)
                        }
                        InputChip(
                            selected = selected,
                            onClick = { onToggleCustomTopic(customTopic) },
                            label = { Text(customTopic) },
                            trailingIcon = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveCustomTopic(customTopic) }
                                        .testTag("feed_remove_custom_topic_${customTopic.lowercase().replace(' ', '_')}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove $customTopic topic",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier.testTag(
                                "feed_custom_topic_chip_${customTopic.lowercase().replace(' ', '_')}"
                            )
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showAddTopicDialog = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Add topic") },
                            modifier = Modifier.testTag("feed_add_custom_topic_chip")
                        )
                    }
                }
            }

            // Live Discover Feed Cards with Previews
            when (val feed = state.feedState) {
                FeedUiState.Idle, FeedUiState.Loading -> {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Loading Discover feed...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is FeedUiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Couldn't refresh Google Feed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = feed.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = onRefreshFeed) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                is FeedUiState.Loaded -> {
                    itemsIndexed(feed.articles, key = { _, item -> item.id }) { index, article ->
                        val isSaved = article.link in state.settings.savedArticleLinks
                        val isHeroCard = !state.fixelSettings.discoverCompactCards && (index == 0 || index % 4 == 0)
                        if (isHeroCard) {
                            DiscoverHeroPreviewCard(
                                article = article,
                                isSaved = isSaved,
                                onOpen = { onOpenArticle(article.link) },
                                onToggleSave = { onToggleSaveArticle(article.link) }
                            )
                        } else {
                            DiscoverCompactPreviewCard(
                                article = article,
                                isSaved = isSaved,
                                onOpen = { onOpenArticle(article.link) },
                                onToggleSave = { onToggleSaveArticle(article.link) }
                            )
                        }
                    }
                }
            }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
        }
    }

    if (showLocationPicker) {
        WeatherLocationPickerDialog(
            isUsingCustomLocation = state.fixelSettings.weatherUseCustomLocation,
            currentCityName = state.weatherState.locationName,
            searchResults = state.citySearchResults,
            isSearching = state.isSearchingCities,
            onSearchQueryChange = onSearchWeatherCities,
            onSelectCity = { city ->
                showLocationPicker = false
                onSelectCustomWeatherLocation(city)
            },
            onUseAutomatic = {
                showLocationPicker = false
                onUseAutomaticWeatherLocation()
            },
            onDismiss = {
                showLocationPicker = false
                onClearCitySearchResults()
            }
        )
    }

    if (showAddTopicDialog) {
        AddCustomFeedTopicDialog(
            existingTopics = state.settings.customFeedTopics,
            onAddTopic = { topic ->
                onAddCustomTopic(topic)
                showAddTopicDialog = false
            },
            onDismiss = { showAddTopicDialog = false }
        )
    }
}

@Composable
private fun AddCustomFeedTopicDialog(
    existingTopics: List<String>,
    onAddTopic: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var topicText by remember { mutableStateOf("") }
    val suggestions = listOf("Anime", "Gaming", "Movies", "Music", "Cars", "Cooking")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Discover topic",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feed_add_topic_dialog")
            ) {
                Text(
                    text = "Add any interest such as Anime, Gaming, NBA, Photography, or Cars.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = topicText,
                    onValueChange = { topicText = it },
                    singleLine = true,
                    placeholder = { Text("e.g., Anime") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_add_topic_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(suggestions) { suggestion ->
                        val alreadyAdded = existingTopics.any { it.equals(suggestion, ignoreCase = true) }
                        FilterChip(
                            selected = alreadyAdded,
                            onClick = { onAddTopic(suggestion) },
                            label = { Text(suggestion) },
                            modifier = Modifier.testTag("feed_topic_suggestion_${suggestion.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddTopic(topicText) },
                enabled = topicText.trim().isNotEmpty(),
                modifier = Modifier.testTag("feed_add_topic_confirm")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("feed_add_topic_cancel")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GoogleAccountAvatarButton(
    account: GoogleAccountState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        if (account.isConnected) {
            GoogleAccountAvatarCircle(
                account = account,
                size = 38.dp
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Sign in to Google",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleAccountAvatarCircle(
    account: GoogleAccountState,
    size: Dp
) {
    val googleRingBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFF4285F4),
                Color(0xFFEA4335),
                Color(0xFFFBBC05),
                Color(0xFF34A853),
                Color(0xFF4285F4)
            )
        )
    }
    val initial = (account.displayName ?: account.email ?: "G")
        .take(1)
        .uppercase()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(width = 2.dp, brush = googleRingBrush, shape = CircleShape)
            .padding(3.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        val photoUrl = account.photoUrl
        if (!photoUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val request = remember(photoUrl, context) {
                ImageRequest.Builder(context)
                    .data(photoUrl)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = account.displayName ?: "Google account profile picture",
                contentScale = ContentScale.Crop,
                loading = {
                    AvatarInitialText(initial = initial)
                },
                error = {
                    AvatarInitialText(initial = initial)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AvatarInitialText(initial = initial)
        }
    }
}

@Composable
private fun AvatarInitialText(initial: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun GoogleWeatherSevenDayCard(
    weather: WeatherForecastState,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    onRefresh: () -> Unit,
    onEditLocation: () -> Unit = {}
) {
    val isDarkCard = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDarkCard) 0.72f else 0.74f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            1.dp,
            if (isDarkCard) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.62f)
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onRefresh)
            .testTag("google_feed_weather_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditLocation)
                    ) {
                        Text(
                            text = weather.locationName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = onEditLocation,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .testTag("weather_location_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Change weather city",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val subtitle = buildString {
                        if (weather.conditionLabel.isNotBlank()) {
                            append(weather.conditionLabel)
                        } else {
                            append("Google Weather • 7-day forecast")
                        }
                        val today = weather.dailyForecasts.firstOrNull()
                        if (today != null) {
                            val hi = formatTemperature(today.tempMaxF, temperatureUnit, includeScaleLetter = false)
                            val lo = formatTemperature(today.tempMinF, temperatureUnit, includeScaleLetter = false)
                            append("  •  H:$hi L:$lo")
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val (weatherIcon, iconTint) = weatherIconAndTint(weather.currentWeatherCode)
                    Icon(
                        imageVector = weatherIcon,
                        contentDescription = weather.conditionLabel.ifBlank { "Weather" },
                        tint = iconTint,
                        modifier = Modifier.size(42.dp)
                    )
                    Text(
                        text = weather.currentTempF?.let { formatTemperature(it, temperatureUnit) }
                            ?: "--${temperatureUnit.symbol}",
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (weather.dailyForecasts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    weather.dailyForecasts.take(7).forEachIndexed { index, day ->
                        val (dayIcon, dayTint) = weatherIconAndTint(day.weatherCode)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weather_day_column_$index")
                        ) {
                            Text(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (index == 0) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = dayIcon,
                                contentDescription = day.conditionLabel,
                                tint = dayTint,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = formatTemperature(day.tempMaxF, temperatureUnit, includeScaleLetter = false),
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = formatTemperature(day.tempMinF, temperatureUnit, includeScaleLetter = false),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else if (weather.isLoading) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Loading 7-day forecast...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap to load 7-day forecast",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun WeatherLocationPickerDialog(
    isUsingCustomLocation: Boolean,
    currentCityName: String,
    searchResults: List<CityLocationResult>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCity: (CityLocationResult) -> Unit,
    onUseAutomatic: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Weather location",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_location_dialog")
            ) {
                Text(
                    text = if (isUsingCustomLocation) {
                        "Pinned city: $currentCityName"
                    } else {
                        "Using automatic location ($currentCityName)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = if (!isUsingCustomLocation) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onUseAutomatic() }
                        .testTag("weather_location_auto_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = if (!isUsingCustomLocation) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use automatic location",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (!isUsingCustomLocation) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "Detect city from device GPS / network",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (!isUsingCustomLocation) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { next ->
                        query = next
                        onSearchQueryChange(next)
                    },
                    singleLine = true,
                    placeholder = { Text("Search city (e.g., Tokyo, London, Manila)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    query = ""
                                    onSearchQueryChange("")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear city search"
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weather_city_search_input")
                )

                if (isSearching) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Searching cities...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (searchResults.isNotEmpty()) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        items(searchResults) { city ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectCity(city) }
                                    .testTag("weather_city_result_${city.name.lowercase().replace(' ', '_')}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = city.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(city.admin1, city.country)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (query.trim().length >= 2) {
                    Text(
                        text = "No matching cities found",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("weather_location_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun weatherIconAndTint(code: Int): Pair<ImageVector, Color> = when (code) {
    0, 1 -> Icons.Rounded.WbSunny to Color(0xFFF9AB00)
    2 -> Icons.Rounded.FilterDrama to Color(0xFFF9AB00)
    3 -> Icons.Rounded.Cloud to MaterialTheme.colorScheme.onSurfaceVariant
    45, 48 -> Icons.Rounded.Grain to MaterialTheme.colorScheme.onSurfaceVariant
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 ->
        Icons.Rounded.WaterDrop to Color(0xFF4285F4)
    71, 73, 75, 77, 85, 86 ->
        Icons.Rounded.AcUnit to Color(0xFF64B5F6)
    95, 96, 99 ->
        Icons.Rounded.Thunderstorm to Color(0xFF7E57C2)
    else -> Icons.Rounded.WbSunny to MaterialTheme.colorScheme.tertiary
}

@Composable
private fun FeedGreetingHeader(
    account: GoogleAccountState,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val accountName = remember(account.isConnected, account.displayName, account.email) {
        if (!account.isConnected) {
            null
        } else {
            account.displayName
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: account.email
                    ?.substringBefore('@')
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
        }
    }
    val greeting = if (accountName != null) "Hi, $accountName" else "Hi there"
    Text(
        text = greeting,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("feed_greeting_header")
    )
}

@Composable
private fun DiscoverHeroPreviewCard(
    article: FeedArticle,
    isSaved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onOpen)
            .testTag("discover_hero_card_${article.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 Rich Preview Image Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                var imageFailed by remember(article.id, article.imageUrl) { mutableStateOf(false) }
                val heroUrl = article.imageUrl
                if (!heroUrl.isNullOrBlank() && !imageFailed) {
                    val context = LocalContext.current
                    val referer = remember(article.link) {
                        runCatching {
                            val u = android.net.Uri.parse(article.link)
                            if (!u.scheme.isNullOrBlank() && !u.host.isNullOrBlank()) "${u.scheme}://${u.host}/" else null
                        }.getOrNull()
                    }
                    val heroRequest = remember(heroUrl, referer, context) {
                        ImageRequest.Builder(context)
                            .data(heroUrl)
                            .crossfade(true)
                            .allowHardware(false)
                            .apply {
                                if (!referer.isNullOrBlank()) {
                                    addHeader("Referer", referer)
                                }
                            }
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = heroRequest,
                        contentDescription = article.title,
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        loading = {
                            HeroBannerPlaceholder(article = article)
                        },
                        error = {
                            HeroBannerPlaceholder(article = article)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    HeroBannerPlaceholder(article = article)
                }

                // Bottom gradient scrim + Topic Pill overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.42f)
                                )
                            )
                        )
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = article.customTopicLabel ?: article.topic.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                PublisherBadgeRow(
                    source = article.source,
                    domain = article.sourceDomain,
                    publishedAt = article.publishedAt
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.snippet.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = article.snippet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(6.dp))
                DiscoverCardActionsRow(
                    topicLabel = article.customTopicLabel ?: article.sourceDomain ?: article.topic.displayName,
                    isSaved = isSaved,
                    onToggleSave = onToggleSave,
                    onOpen = onOpen
                )
            }
        }
    }
}

@Composable
private fun DiscoverCompactPreviewCard(
    article: FeedArticle,
    isSaved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("discover_compact_card_${article.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PublisherBadgeRow(
                        source = article.source,
                        domain = article.sourceDomain,
                        publishedAt = ""
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (article.snippet.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = article.snippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right-aligned crisp Discover preview thumbnail
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    var thumbFailed by remember(article.id, article.imageUrl) { mutableStateOf(false) }
                    val thumbUrl = article.imageUrl
                    if (!thumbUrl.isNullOrBlank() && !thumbFailed) {
                        val context = LocalContext.current
                        val referer = remember(article.link) {
                            runCatching {
                                val u = android.net.Uri.parse(article.link)
                                if (!u.scheme.isNullOrBlank() && !u.host.isNullOrBlank()) "${u.scheme}://${u.host}/" else null
                            }.getOrNull()
                        }
                        val thumbRequest = remember(thumbUrl, referer, context) {
                            ImageRequest.Builder(context)
                                .data(thumbUrl)
                                .crossfade(true)
                                .allowHardware(false)
                                .apply {
                                    if (!referer.isNullOrBlank()) {
                                        addHeader("Referer", referer)
                                    }
                                }
                                .build()
                        }
                        SubcomposeAsyncImage(
                            model = thumbRequest,
                            contentDescription = article.title,
                            contentScale = ContentScale.Crop,
                            onError = { thumbFailed = true },
                            loading = {
                                CompactThumbFallback(source = article.source)
                            },
                            error = {
                                CompactThumbFallback(source = article.source)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CompactThumbFallback(source = article.source)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            DiscoverCardActionsRow(
                topicLabel = listOfNotNull(
                    article.customTopicLabel ?: article.topic.displayName,
                    article.publishedAt.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                isSaved = isSaved,
                onToggleSave = onToggleSave,
                onOpen = onOpen
            )
        }
    }
}

@Composable
private fun HeroBannerPlaceholder(article: FeedArticle) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Newspaper,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = article.source,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactThumbFallback(source: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                    )
                )
            )
            .padding(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Newspaper,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = source.take(10),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PublisherBadgeRow(
    source: String,
    domain: String?,
    publishedAt: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            val faviconUrl = domain?.let { "https://www.google.com/s2/favicons?domain=$it&sz=64" }
            var faviconFailed by remember(faviconUrl) { mutableStateOf(false) }
            if (faviconUrl != null && !faviconFailed) {
                SubcomposeAsyncImage(
                    model = faviconUrl,
                    contentDescription = source,
                    contentScale = ContentScale.Crop,
                    onError = { faviconFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = source.take(1).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = source,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (publishedAt.isNotBlank()) {
            Text(
                text = " • $publishedAt",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiscoverCardActionsRow(
    topicLabel: String,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpen: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = topicLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove bookmark" else "Save story",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onOpen,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open article",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

