package com.example.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import com.example.ui.FeedUiState
import com.example.ui.LauncherUiState
import com.example.ui.components.PixelSearchGlyph

@Composable
fun GoogleFeedScreen(
    state: LauncherUiState,
    isPageActive: Boolean = true,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onEnsureFeedLoaded: () -> Unit,
    onRefreshFeed: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onToggleSaveArticle: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onSearchTap: () -> Unit,
    onVoiceTap: () -> Unit = {},
    onLensTap: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoogleWordmark()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = "Weather",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "68°F",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onRefreshFeed,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("feed_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh Google Feed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    runCatching {
                                        accountPickerLauncher.launch(createAccountPickerIntent())
                                    }.onFailure {
                                        onShowMessage("Add a Google account in Android Settings first")
                                    }
                                }
                                .testTag("feed_connect_google_top")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.googleAccount.isConnected) {
                                    val initial = (state.googleAccount.displayName ?: state.googleAccount.email ?: "G")
                                        .take(1)
                                        .uppercase()
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Connect Google account",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pixel Discover Pill Search Bar (Search, Voice, Lens)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(50),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSearchTap)
                        .testTag("google_feed_search_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp)
                    ) {
                        PixelSearchGlyph(
                            monochromeTint = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Search",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.fixelSettings.voiceSearchEnabled) {
                            IconButton(
                                onClick = onVoiceTap,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        if (state.fixelSettings.lensShortcutEnabled) {
                            IconButton(
                                onClick = onLensTap,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = "Google Lens",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Account status / Personalization chip row
            item {
                if (!state.googleAccount.isConnected) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Personalize Discover",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Link your Google account for tailored stories",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            TextButton(
                                onClick = {
                                    runCatching {
                                        accountPickerLauncher.launch(createAccountPickerIntent())
                                    }.onFailure {
                                        onShowMessage("Add a Google account in Android Settings first")
                                    }
                                },
                                modifier = Modifier.testTag("connect_google_account_button")
                            ) {
                                Text("Sign in")
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.googleAccount.displayName ?: "Google Account",
                                    style = MaterialTheme.typography.labelLarge,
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
                            IconButton(
                                onClick = onDisconnectGoogleAccount,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Logout,
                                    contentDescription = "Disconnect Google account",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Topic Filter Chips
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
                            label = { Text(topic.displayName) }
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

@Composable
private fun GoogleWordmark() {
    val word = buildAnnotatedString {
        withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("G") }
        withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("o") }
        withStyle(SpanStyle(color = Color(0xFFFBBC05))) { append("o") }
        withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("g") }
        withStyle(SpanStyle(color = Color(0xFF34A853))) { append("l") }
        withStyle(SpanStyle(color = Color(0xFFEA4335))) { append("e") }
    }
    Text(
        text = word,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(26.dp),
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
                var imageFailed by remember(article.imageUrl) { mutableStateOf(false) }
                val heroUrl = article.imageUrl
                if (!heroUrl.isNullOrBlank() && !imageFailed) {
                    val context = LocalContext.current
                    val heroRequest = remember(heroUrl, context) {
                        ImageRequest.Builder(context)
                            .data(heroUrl)
                            .crossfade(true)
                            .addHeader(
                                "User-Agent",
                                "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                            )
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
                        text = article.topic.displayName,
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
                    topicLabel = article.sourceDomain ?: article.topic.displayName,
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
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
                    var thumbFailed by remember(article.imageUrl) { mutableStateOf(false) }
                    val thumbUrl = article.imageUrl
                    if (!thumbUrl.isNullOrBlank() && !thumbFailed) {
                        val context = LocalContext.current
                        val thumbRequest = remember(thumbUrl, context) {
                            ImageRequest.Builder(context)
                                .data(thumbUrl)
                                .crossfade(true)
                                .addHeader(
                                    "User-Agent",
                                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36"
                                )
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
                    article.topic.displayName,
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
