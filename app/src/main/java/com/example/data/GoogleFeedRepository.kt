package com.example.data

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.util.Base64
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

sealed interface FeedLoadResult {
    data class Success(val articles: List<FeedArticle>) : FeedLoadResult
    data class Error(val message: String) : FeedLoadResult
}

sealed interface GoogleProfilePhotoResult {
    data class Resolved(
        val photoUrl: String?,
        val displayName: String? = null
    ) : GoogleProfilePhotoResult

    data class NeedsConsent(val consentIntent: Intent) : GoogleProfilePhotoResult
    data class Failed(val reason: String) : GoogleProfilePhotoResult
}

class GoogleFeedRepository {

    companion object {
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }

    fun createGoogleAccountChooserIntent(): Intent {
        return AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )
    }

    suspend fun resolveGoogleProfilePhotoResult(
        context: Context,
        email: String
    ): GoogleProfilePhotoResult = withContext(Dispatchers.IO) {
        val trimmed = email.trim()
        if (trimmed.isEmpty() || !trimmed.contains('@')) {
            return@withContext GoogleProfilePhotoResult.Failed("Invalid email")
        }

        val account = Account(trimmed, "com.google")
        val tokenOutcome = runCatching {
            val future = AccountManager.get(context).getAuthToken(
                account,
                "oauth2:https://www.googleapis.com/auth/userinfo.profile",
                Bundle(),
                false,
                null,
                null
            )
            val bundle = future.result
            val consentIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle?.getParcelable(AccountManager.KEY_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                bundle?.getParcelable<Intent>(AccountManager.KEY_INTENT)
            }
            if (consentIntent != null) {
                consentIntent.flags = consentIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
                return@withContext GoogleProfilePhotoResult.NeedsConsent(consentIntent)
            }
            bundle?.getString(AccountManager.KEY_AUTHTOKEN)
        }

        val token = tokenOutcome.getOrNull()
        if (!token.isNullOrBlank()) {
            val userInfoResult = runCatching {
                val conn = (URL("https://www.googleapis.com/oauth2/v3/userinfo").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                }
                val code = conn.responseCode
                val body = if (code in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    ""
                }
                conn.disconnect()
                if (code == 401) {
                    AccountManager.get(context).invalidateAuthToken("com.google", token)
                }
                if (body.isNotBlank()) {
                    val json = JSONObject(body)
                    val rawPicture = json.optString("picture").trim().takeIf { it.startsWith("http") }
                    val highResPicture = rawPicture?.let { upgradeGoogleAvatarResolution(it) }
                    val name = json.optString("name").trim().takeIf { it.isNotBlank() }
                    GoogleProfilePhotoResult.Resolved(photoUrl = highResPicture, displayName = name)
                } else {
                    null
                }
            }.getOrNull()
            if (userInfoResult != null && !userInfoResult.photoUrl.isNullOrBlank()) {
                return@withContext userInfoResult
            }
        }

        val gravatar = resolveGoogleProfilePhotoUrl(trimmed)
        if (!gravatar.isNullOrBlank()) {
            GoogleProfilePhotoResult.Resolved(photoUrl = gravatar, displayName = null)
        } else {
            val err = tokenOutcome.exceptionOrNull()?.localizedMessage
            GoogleProfilePhotoResult.Failed(err ?: "Google profile photo unavailable")
        }
    }

    private fun upgradeGoogleAvatarResolution(url: String): String {
        return url.replace(Regex("=s\\d+(-c)?$"), "=s256-c")
    }

    suspend fun resolveGoogleProfilePhotoUrl(email: String): String? = withContext(Dispatchers.IO) {
        val normalized = email.trim().lowercase()
        if (normalized.isEmpty() || !normalized.contains('@')) return@withContext null
        runCatching {
            val md5Bytes = MessageDigest.getInstance("MD5").digest(normalized.toByteArray(Charsets.UTF_8))
            val hash = md5Bytes.joinToString("") { "%02x".format(it) }
            val candidateUrl = "https://www.gravatar.com/avatar/$hash?s=160&d=404"
            val conn = (URL(candidateUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                instanceFollowRedirects = true
                requestMethod = "HEAD"
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) candidateUrl else null
        }.getOrNull()
    }

    suspend fun fetchPersonalizedFeed(
        topics: Set<FeedTopic>,
        accountEmail: String?,
        refreshGeneration: Int = 0,
        previouslySeenUrls: Set<String> = emptySet(),
        customTopics: Set<String> = emptySet(),
        priorityTopic: FeedTopic? = null,
        priorityCustomTopic: String? = null
    ): FeedLoadResult = withContext(Dispatchers.IO) {
        val cleanedCustomTopics = customTopics.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        val activeTopics = if (topics.isEmpty() && cleanedCustomTopics.isEmpty()) {
            setOf(FeedTopic.TOP_STORIES)
        } else {
            topics
        }
        val collected = mutableListOf<FeedArticle>()
        var lastError: String? = null

        val topicBatch = activeTopics.toList().let { list ->
            val ordered = if (priorityTopic != null && priorityTopic in list) {
                listOf(priorityTopic) + list.filterNot { it == priorityTopic }
            } else {
                list
            }
            ordered.take(6)
        }
        val customBatch = cleanedCustomTopics.let { list ->
            if (!priorityCustomTopic.isNullOrBlank()) {
                val match = list.firstOrNull { it.equals(priorityCustomTopic, ignoreCase = true) }
                if (match != null) listOf(match) + list.filterNot { it.equals(match, ignoreCase = true) } else list
            } else {
                list
            }
        }.take(6)

        val (perTopicResults, customResults) = coroutineScope {
            val topicDeferred = topicBatch.map { topic ->
                async { fetchArticlesForTopic(topic, refreshGeneration) }
            }
            val customDeferred = customBatch.map { topicLabel ->
                async { fetchArticlesForCustomTopic(topicLabel, refreshGeneration) }
            }
            topicDeferred.awaitAll() to customDeferred.awaitAll()
        }

        // Collect custom topics BEFORE general built-in topics so matching custom articles
        // claim dedup slots and keep their customTopicLabel if shared across sources.
        customResults.forEach { (articles, err) ->
            collected.addAll(articles)
            if (err != null) lastError = err
        }
        perTopicResults.forEach { (articles, err) ->
            collected.addAll(articles)
            if (err != null && lastError == null) lastError = err
        }

        val deduped = collected
            .filter { it.link.startsWith("https://") || it.link.startsWith("http://") }
            .distinctBy { normalizeDedupKey(it.link) }

        if (deduped.isNotEmpty()) {
            val ordered = selectRotatedFeedBatch(
                articles = deduped,
                previouslySeenUrls = previouslySeenUrls,
                refreshGeneration = refreshGeneration,
                accountEmail = accountEmail,
                priorityTopic = priorityTopic,
                priorityCustomTopic = priorityCustomTopic
            )

            // Enrich top stories concurrently with direct publisher URLs + OpenGraph preview images
            val topToEnrich = ordered.take(14)
            val rest = ordered.drop(14)
            val enrichedTop = coroutineScope {
                topToEnrich.map { article ->
                    async { enrichArticlePreview(article) }
                }.awaitAll()
            }
            val allEnriched = enrichedTop + rest
            val directCountByBucket = allEnriched.groupBy { bucketKeyFor(it) }
                .mapValues { (_, list) ->
                    list.count { !it.link.contains("news.google.com/rss/articles", ignoreCase = true) }
                }
            val filteredArticles = allEnriched
                .filter { article ->
                    val isWrapper = article.link.contains("news.google.com/rss/articles", ignoreCase = true)
                    !isWrapper || (directCountByBucket[bucketKeyFor(article)] ?: 0) < 4
                }
                .ifEmpty { allEnriched }

            // Ensure the hero (index 0) card always leads with a story that has a preview photo
            val finalArticles = if (filteredArticles.firstOrNull()?.imageUrl.isNullOrBlank()) {
                val heroIdx = filteredArticles.indexOfFirst { !it.imageUrl.isNullOrBlank() }
                if (heroIdx > 0) {
                    val hero = filteredArticles[heroIdx]
                    buildList(filteredArticles.size) {
                        add(hero)
                        filteredArticles.forEachIndexed { idx, item ->
                            if (idx != heroIdx) add(item)
                        }
                    }
                } else {
                    filteredArticles
                }
            } else {
                filteredArticles
            }

            FeedLoadResult.Success(finalArticles)
        } else {
            FeedLoadResult.Error(lastError ?: "No articles available right now")
        }
    }

    private fun bucketKeyFor(article: FeedArticle): String {
        val custom = article.customTopicLabel?.trim()?.takeIf { it.isNotEmpty() }
        return if (custom != null) "custom:${custom.lowercase()}" else "topic:${article.topic.name}"
    }

    internal fun selectRotatedFeedBatch(
        articles: List<FeedArticle>,
        previouslySeenUrls: Set<String>,
        refreshGeneration: Int,
        accountEmail: String?,
        priorityTopic: FeedTopic? = null,
        priorityCustomTopic: String? = null
    ): List<FeedArticle> {
        if (articles.isEmpty()) return emptyList()
        val normalizedSeen = previouslySeenUrls.mapTo(HashSet()) { normalizeDedupKey(it) }
        val unseen = mutableListOf<FeedArticle>()
        val seen = mutableListOf<FeedArticle>()
        articles.forEach { article ->
            if (normalizeDedupKey(article.link) in normalizedSeen) {
                seen.add(article)
            } else {
                unseen.add(article)
            }
        }

        val seed = (accountEmail?.hashCode() ?: 0) xor (refreshGeneration * 1315423911)
        fun rankScore(article: FeedArticle, index: Int): Int {
            return if (refreshGeneration == 0 && accountEmail.isNullOrBlank()) {
                index
            } else {
                (article.title.hashCode() xor article.source.hashCode() xor seed)
            }
        }

        fun orderAndInterleave(list: List<FeedArticle>): List<FeedArticle> {
            if (list.isEmpty()) return emptyList()
            val buckets = linkedMapOf<String, MutableList<FeedArticle>>()
            list.forEach { article ->
                buckets.getOrPut(bucketKeyFor(article)) { mutableListOf() }.add(article)
            }
            if (buckets.size == 1) {
                return if (refreshGeneration == 0 && accountEmail.isNullOrBlank()) {
                    list
                } else {
                    list.mapIndexed { idx, article -> article to rankScore(article, idx) }
                        .sortedBy { it.second }
                        .map { it.first }
                }
            }

            // Sort items within each topic bucket
            val sortedQueues = buckets.mapValues { (_, items) ->
                val ordered = if (refreshGeneration == 0 && accountEmail.isNullOrBlank()) {
                    items
                } else {
                    items.mapIndexed { idx, article -> article to rankScore(article, idx) }
                        .sortedBy { it.second }
                        .map { it.first }
                }
                ArrayDeque(ordered)
            }

            val priorityCustomKey = priorityCustomTopic?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { "custom:${it.lowercase()}" }
            val priorityTopicKey = priorityTopic?.let { "topic:${it.name}" }

            val customKeys = buckets.keys.filter { it.startsWith("custom:") }
            val builtinKeys = buckets.keys.filter { it.startsWith("topic:") }

            val cycleOrder = buildList {
                if (priorityCustomKey != null && priorityCustomKey in sortedQueues) {
                    add(priorityCustomKey)
                }
                customKeys.forEach { if (it !in this) add(it) }
                if (priorityTopicKey != null && priorityTopicKey in sortedQueues && priorityTopicKey !in this) {
                    add(priorityTopicKey)
                }
                builtinKeys.forEach { if (it !in this) add(it) }
            }

            val interleaved = mutableListOf<FeedArticle>()
            while (interleaved.size < 24) {
                var addedInRound = false
                for (key in cycleOrder) {
                    val queue = sortedQueues[key] ?: continue
                    if (queue.isNotEmpty()) {
                        interleaved.add(queue.removeFirst())
                        addedInRound = true
                        if (interleaved.size >= 24) break
                    }
                }
                if (!addedInRound) break
            }
            return interleaved
        }

        val orderedUnseen = orderAndInterleave(unseen)
        val orderedSeen = if (seen.isEmpty()) {
            emptyList()
        } else {
            val base = orderAndInterleave(seen)
            val shift = if (refreshGeneration > 0) (refreshGeneration * 3) % base.size else 0
            base.drop(shift) + base.take(shift)
        }

        return (orderedUnseen + orderedSeen).take(24)
    }

    private fun fetchArticlesForTopic(
        topic: FeedTopic,
        refreshGeneration: Int
    ): Pair<List<FeedArticle>, String?> {
        val results = mutableListOf<FeedArticle>()
        var lastError: String? = null

        // 1. Bing News RSS rotating search variants per refresh generation
        val bingQueries = when (topic) {
            FeedTopic.TOP_STORIES -> listOf(
                "top world technology news",
                "breaking headlines trending news",
                "global news innovations today"
            )
            FeedTopic.TECHNOLOGY -> listOf(
                "technology AI Android software",
                "gadgets smartphones cybersecurity",
                "cloud developer hardware news"
            )
            FeedTopic.SCIENCE -> listOf(
                "science space physics",
                "astronomy biology climate discoveries",
                "medical research earth science"
            )
            FeedTopic.BUSINESS -> listOf(
                "business finance markets",
                "economy startups global trade",
                "investing tech stocks market"
            )
            FeedTopic.ENTERTAINMENT -> listOf(
                "movies music entertainment",
                "streaming television gaming releases",
                "film festivals culture arts"
            )
            FeedTopic.SPORTS -> listOf(
                "sports highlights",
                "basketball football soccer scores",
                "tennis formula1 athletics news"
            )
        }
        val bingQuery = bingQueries[refreshGeneration.coerceAtLeast(0) % bingQueries.size]
        val bingUrl = "https://www.bing.com/news/search?q=${URLEncoder.encode(bingQuery, "UTF-8")}&format=rss&mkt=en-US"
        fetchRssFromUrl(bingUrl, topic).fold(
            onSuccess = { results.addAll(it.take(10)) },
            onFailure = { lastError = it }
        )

        // 2. Direct reputable publisher RSS feeds (rotate primary vs secondary pools on refresh)
        val publisherFeeds = when (topic) {
            FeedTopic.TOP_STORIES -> listOf(
                "https://feeds.npr.org/1001/rss.xml",
                "https://feeds.bbci.co.uk/news/world/rss.xml",
                "https://www.theguardian.com/world/rss"
            )
            FeedTopic.TECHNOLOGY -> listOf(
                "https://feeds.arstechnica.com/arstechnica/index",
                "https://www.theverge.com/rss/index.xml",
                "https://www.wired.com/feed/rss"
            )
            FeedTopic.SCIENCE -> listOf(
                "https://www.nasa.gov/rss/dyn/breaking_news.rss",
                "https://www.sciencedaily.com/rss/top/science.xml",
                "https://www.space.com/feeds/all"
            )
            FeedTopic.BUSINESS -> listOf(
                "https://feeds.bbci.co.uk/news/business/rss.xml",
                "https://search.cnbc.com/rs/search/combinedcms/view.xml?partnerId=wrss01&id=100003114",
                "https://feeds.content.dowjones.io/public/rss/mw_topstories"
            )
            FeedTopic.ENTERTAINMENT -> listOf(
                "https://feeds.bbci.co.uk/news/entertainment_and_arts/rss.xml",
                "https://variety.com/feed/",
                "https://www.polygon.com/rss/index.xml"
            )
            FeedTopic.SPORTS -> listOf(
                "https://www.espn.com/espn/rss/news",
                "https://feeds.bbci.co.uk/sport/rss.xml",
                "https://sports.yahoo.com/rss/"
            )
        }
        val feedIdx = refreshGeneration.coerceAtLeast(0) % publisherFeeds.size
        val rotatedFeeds = listOf(
            publisherFeeds[feedIdx],
            publisherFeeds[(feedIdx + 1) % publisherFeeds.size]
        )
        rotatedFeeds.forEach { feedUrl ->
            fetchRssFromUrl(feedUrl, topic).fold(
                onSuccess = { results.addAll(it.take(8)) },
                onFailure = { if (lastError == null) lastError = it }
            )
        }

        // 3. Google News RSS (only keep items whose link successfully decodes/resolves to a direct publisher URL)
        if (results.size < 8) {
            val googleUrl = if (topic.rssTopicCode == null) {
                "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en"
            } else {
                "https://news.google.com/rss/headlines/section/topic/${topic.rssTopicCode}?hl=en-US&gl=US&ceid=US:en"
            }
            fetchRssFromUrl(googleUrl, topic).fold(
                onSuccess = { items ->
                    items.take(8).forEach { article ->
                        val decoded = decodeGoogleNewsTokenUrl(article.link)
                        if (decoded != null) {
                            results.add(
                                article.copy(
                                    id = Uri.encode(decoded),
                                    link = decoded,
                                    sourceDomain = extractDomain(decoded) ?: article.sourceDomain
                                )
                            )
                        }
                    }
                },
                onFailure = { if (lastError == null) lastError = it }
            )
        }

        return results to lastError
    }

    private fun matchCuratedRssFeedsForTopic(customTopic: String): List<String> {
        val q = customTopic.trim().lowercase()
        return when {
            q.contains("anime") || q.contains("manga") || q.contains("otaku") -> listOf(
                "https://www.animenewsnetwork.com/all/rss.xml",
                "https://myanimelist.net/rss/news.xml"
            )
            q.contains("gaming") || q.contains("game") || q.contains("esport") -> listOf(
                "https://www.polygon.com/rss/index.xml",
                "https://feeds.ign.com/ign/all"
            )
            q.contains("movie") || q.contains("film") || q.contains("cinema") -> listOf(
                "https://variety.com/feed/"
            )
            q.contains("music") || q.contains("k-pop") || q.contains("kpop") -> listOf(
                "https://pitchfork.com/feed/feed-news/rss"
            )
            q.contains("car") || q.contains("auto") || q.contains("motor") -> listOf(
                "https://www.autoblog.com/rss.xml"
            )
            q.contains("cook") || q.contains("food") || q.contains("recipe") -> listOf(
                "https://www.seriouseats.com/feeds/all"
            )
            else -> emptyList()
        }
    }

    private fun fetchArticlesForCustomTopic(
        customTopic: String,
        refreshGeneration: Int
    ): Pair<List<FeedArticle>, String?> {
        val results = mutableListOf<FeedArticle>()
        var lastError: String? = null

        // 1. Direct curated RSS feeds when matching well-known interests (e.g., Anime, Gaming, Movies)
        matchCuratedRssFeedsForTopic(customTopic).forEach { feedUrl ->
            fetchRssFromUrl(feedUrl, FeedTopic.ENTERTAINMENT).fold(
                onSuccess = { items ->
                    results.addAll(items.take(8).map { it.copy(customTopicLabel = customTopic) })
                },
                onFailure = { if (lastError == null) lastError = it }
            )
        }

        // 2. Bing News RSS search for any custom topic query (rotates phrasings per refresh)
        val queryVariants = listOf(
            "$customTopic news",
            customTopic,
            "latest $customTopic updates"
        )
        val chosenQuery = queryVariants[refreshGeneration.coerceAtLeast(0) % queryVariants.size]
        val encodedQuery = URLEncoder.encode(chosenQuery, "UTF-8")
        val bingUrl = "https://www.bing.com/news/search?q=$encodedQuery&format=rss&mkt=en-US"
        fetchRssFromUrl(bingUrl, FeedTopic.TOP_STORIES).fold(
            onSuccess = { items ->
                results.addAll(items.take(10).map { it.copy(customTopicLabel = customTopic) })
            },
            onFailure = { if (lastError == null) lastError = it }
        )

        // 3. Google News RSS search fallback (retains decoded direct links or raw articles if needed)
        if (results.size < 8 || refreshGeneration % 2 == 1) {
            val googleQuery = URLEncoder.encode(customTopic, "UTF-8")
            val googleUrl = "https://news.google.com/rss/search?q=$googleQuery&hl=en-US&gl=US&ceid=US:en"
            fetchRssFromUrl(googleUrl, FeedTopic.TOP_STORIES).fold(
                onSuccess = { items ->
                    items.take(10).forEach { article ->
                        val decoded = decodeGoogleNewsTokenUrl(article.link)
                        if (decoded != null) {
                            results.add(
                                article.copy(
                                    id = Uri.encode(decoded),
                                    link = decoded,
                                    sourceDomain = extractDomain(decoded) ?: article.sourceDomain,
                                    customTopicLabel = customTopic
                                )
                            )
                        } else {
                            results.add(article.copy(customTopicLabel = customTopic))
                        }
                    }
                },
                onFailure = { if (lastError == null) lastError = it }
            )
        }
        return results to lastError
    }

    private sealed interface FetchRssOutcome {
        data class Ok(val items: List<FeedArticle>) : FetchRssOutcome
        data class Err(val message: String) : FetchRssOutcome
    }

    private inline fun FetchRssOutcome.fold(
        onSuccess: (List<FeedArticle>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        when (this) {
            is FetchRssOutcome.Ok -> onSuccess(items)
            is FetchRssOutcome.Err -> onFailure(message)
        }
    }

    private fun fetchRssFromUrl(urlStr: String, topic: FeedTopic): FetchRssOutcome {
        return try {
            val url = URL(urlStr)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7_500
                readTimeout = 7_500
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val items = conn.inputStream.use { stream ->
                    parseRss(stream, topic)
                }
                conn.disconnect()
                FetchRssOutcome.Ok(items)
            } else {
                conn.disconnect()
                FetchRssOutcome.Err("Feed service returned HTTP $code")
            }
        } catch (e: Exception) {
            FetchRssOutcome.Err(e.localizedMessage ?: "Unable to reach news feed")
        }
    }

    private fun parseRss(stream: InputStream, topic: FeedTopic): List<FeedArticle> {
        val articles = mutableListOf<FeedArticle>()
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(stream, "UTF-8")

        var insideItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var source = ""
        var sourceUrl: String? = null
        var descriptionHtml = ""
        var mediaImageUrl: String? = null
        var mediaImageWidth = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tagName = parser.name?.lowercase() ?: ""
                    when (tagName) {
                        "item", "entry" -> {
                            insideItem = true
                            title = ""
                            link = ""
                            pubDate = ""
                            source = ""
                            sourceUrl = null
                            descriptionHtml = ""
                            mediaImageUrl = null
                            mediaImageWidth = 0
                        }
                        "title" -> if (insideItem) title = safeNextText(parser)
                        "link" -> if (insideItem) {
                            val href = parser.getAttributeValue(null, "href")?.trim()
                            val text = safeNextText(parser)
                            val chosen = href?.takeIf { it.isNotBlank() } ?: text
                            if (chosen.isNotBlank()) link = chosen
                        }
                        "pubdate", "published", "updated" -> if (insideItem) pubDate = safeNextText(parser)
                        "description", "summary", "content:encoded" -> if (insideItem) {
                            val txt = safeNextText(parser)
                            if (descriptionHtml.isBlank() || txt.length > descriptionHtml.length) {
                                descriptionHtml = txt
                            }
                        }
                        "source", "news:source", "dc:creator" -> if (insideItem) {
                            val attrUrl = parser.getAttributeValue(null, "url")?.trim()
                            if (!attrUrl.isNullOrBlank()) sourceUrl = attrUrl
                            val srcText = safeNextText(parser)
                            if (srcText.isNotBlank() && source.isBlank()) {
                                source = srcText
                            }
                        }
                        "news:image" -> if (insideItem) {
                            val candidate = normalizeImageUrl(safeNextText(parser), link)
                            if (candidate != null && !isLikelyUnusableImageUrl(candidate)) {
                                mediaImageUrl = candidate
                                mediaImageWidth = maxOf(mediaImageWidth, 600)
                            }
                        }
                        "media:content", "media:thumbnail", "enclosure" -> if (insideItem) {
                            val candidate = normalizeImageUrl(
                                parser.getAttributeValue(null, "url")?.trim(),
                                link
                            )
                            val mimeType = parser.getAttributeValue(null, "type")?.lowercase().orEmpty()
                            val medium = parser.getAttributeValue(null, "medium")?.lowercase().orEmpty()
                            val width = parser.getAttributeValue(null, "width")?.toIntOrNull() ?: 0
                            val height = parser.getAttributeValue(null, "height")?.toIntOrNull() ?: 0
                            val isImage = (mimeType.isEmpty() || mimeType.startsWith("image/")) &&
                                (medium.isEmpty() || medium == "image")
                            val isTiny = (width in 1..119) || (height in 1..89)
                            if (candidate != null && isImage && !isTiny && !isLikelyUnusableImageUrl(candidate)) {
                                if (mediaImageUrl == null || width > mediaImageWidth) {
                                    mediaImageUrl = candidate
                                    mediaImageWidth = width
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endName = parser.name?.lowercase() ?: ""
                    if ((endName == "item" || endName == "entry") && insideItem) {
                        insideItem = false
                        val resolvedLink = unwrapFeedRedirectUrl(link)
                        if (title.isNotBlank() && resolvedLink.isNotBlank()) {
                            val plainTitle = decodeEntities(title).trim()
                            val cleanTitle = plainTitle.substringBeforeLast(" - ").trim().ifEmpty { plainTitle }
                            val cleanSource = source.ifBlank {
                                plainTitle.substringAfterLast(" - ", "").trim()
                            }.ifBlank {
                                extractDomain(resolvedLink) ?: "Discover"
                            }
                            val shortDate = formatShortDate(pubDate)
                            val imgFromDesc = normalizeImageUrl(extractFirstImgSrc(descriptionHtml), resolvedLink)
                            val cleanSnippet = extractCleanSnippet(descriptionHtml, cleanTitle, cleanSource)
                            val domain = sourceUrl?.let { extractDomain(it) } ?: extractDomain(resolvedLink)

                            articles.add(
                                FeedArticle(
                                    id = Uri.encode(resolvedLink),
                                    title = cleanTitle,
                                    source = cleanSource,
                                    publishedAt = shortDate,
                                    link = resolvedLink,
                                    topic = topic,
                                    snippet = cleanSnippet,
                                    imageUrl = mediaImageUrl ?: imgFromDesc,
                                    sourceDomain = domain
                                )
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return articles
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return runCatching { parser.nextText().trim() }.getOrDefault("")
    }

    private fun unwrapFeedRedirectUrl(rawLink: String): String {
        val trimmed = decodeEntities(rawLink).trim()
        if (trimmed.isBlank()) return ""
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return upgradeToHttps(trimmed)

        // Bing News RSS wraps direct publisher URLs in ?url=...
        if (parsed.host?.contains("bing.com", ignoreCase = true) == true) {
            val targetUrl = parsed.getQueryParameter("url")?.trim()
            if (!targetUrl.isNullOrBlank() &&
                (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
            ) {
                return upgradeToHttps(targetUrl)
            }
        }

        // Google News /url?url=... or legacy CBMi... token
        if (parsed.host?.contains("google.com", ignoreCase = true) == true) {
            val directParam = parsed.getQueryParameter("url") ?: parsed.getQueryParameter("q")
            if (!directParam.isNullOrBlank() &&
                (directParam.startsWith("http://") || directParam.startsWith("https://"))
            ) {
                return upgradeToHttps(directParam)
            }
            decodeGoogleNewsTokenUrl(trimmed)?.let { return it }
        }

        return upgradeToHttps(trimmed)
    }

    private fun decodeGoogleNewsTokenUrl(url: String): String? {
        if (!url.contains("news.google.com/rss/articles/", ignoreCase = true)) {
            return if (url.startsWith("http")) upgradeToHttps(url) else null
        }
        return runCatching {
            val token = url.substringAfter("articles/").substringBefore("?").trim()
            val padded = token.replace('-', '+').replace('_', '/')
            val decodedBytes = Base64.decode(padded, Base64.DEFAULT)
            val text = String(decodedBytes, Charsets.UTF_8)
            val match = Regex("""https?://[^\s\u0000-\u001F"'<>\\]+""").find(text)
            match?.value?.let { upgradeToHttps(it) }
        }.getOrNull()
    }

    private fun enrichArticlePreview(article: FeedArticle): FeedArticle {
        val needsImage = article.imageUrl.isNullOrBlank()
        val needsSnippet = article.snippet.length < 35
        val isWrapperUrl = article.link.contains("news.google.com", ignoreCase = true)
        if (!needsImage && !needsSnippet && !isWrapperUrl) {
            return article
        }

        return runCatching {
            val conn = (URL(article.link).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3_800
                readTimeout = 3_800
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            }
            val code = conn.responseCode
            val resolvedUrl = upgradeToHttps(conn.url?.toString() ?: article.link)
            if (code in 200..299) {
                val htmlChunk = conn.inputStream.bufferedReader().use { reader ->
                    val sb = StringBuilder()
                    val buf = CharArray(8_192)
                    while (sb.length < 131_072) {
                        val read = reader.read(buf)
                        if (read <= 0) break
                        sb.append(buf, 0, read)
                        if (sb.contains("</head>", ignoreCase = true)) break
                    }
                    sb.toString()
                }
                conn.disconnect()

                val rawMetaImage = extractMetaContent(htmlChunk, "og:image")
                    ?: extractMetaContent(htmlChunk, "og:image:secure_url")
                    ?: extractMetaContent(htmlChunk, "twitter:image")
                    ?: extractMetaContent(htmlChunk, "twitter:image:src")
                val ogDesc = extractMetaContent(htmlChunk, "og:description")
                    ?: extractMetaContent(htmlChunk, "description")
                    ?: extractMetaContent(htmlChunk, "twitter:description")

                val validImage = normalizeImageUrl(rawMetaImage, resolvedUrl)
                    ?.takeIf { !isLikelyUnusableImageUrl(it) }

                val cleanDesc = ogDesc
                    ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString() }
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?.takeIf { it.length > 20 && !it.equals(article.title, ignoreCase = true) }

                val finalLink = if (!resolvedUrl.contains("news.google.com", ignoreCase = true)) {
                    resolvedUrl
                } else {
                    article.link
                }
                val domain = extractDomain(finalLink) ?: article.sourceDomain
                article.copy(
                    id = Uri.encode(finalLink),
                    link = finalLink,
                    imageUrl = article.imageUrl ?: validImage,
                    snippet = if (article.snippet.length >= 25) article.snippet else (cleanDesc ?: article.snippet),
                    sourceDomain = domain
                )
            } else {
                conn.disconnect()
                article
            }
        }.getOrDefault(article)
    }

    private fun extractMetaContent(html: String, propertyName: String): String? {
        val escaped = Regex.escape(propertyName)
        val patterns = listOf(
            Regex("""<meta[^>]+(?:property|name)\s*=\s*["']$escaped["'][^>]+content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+(?:property|name)\s*=\s*["']$escaped["']""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val match = regex.find(html)
            if (match != null) {
                return match.groupValues.getOrNull(1)
            }
        }
        return null
    }

    private fun extractFirstImgSrc(html: String): String? {
        if (html.isBlank()) return null
        val match = Regex("""<img[^>]+src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)
    }

    private fun normalizeImageUrl(raw: String?, baseUrl: String): String? {
        val cleaned = raw?.let { decodeEntities(it) }?.trim()?.takeIf { it.isNotBlank() } ?: return null
        if (cleaned.startsWith("data:", ignoreCase = true)) return null
        val absolute = when {
            cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.startsWith("http://", ignoreCase = true) -> upgradeToHttps(cleaned)
            cleaned.startsWith("//") -> "https:$cleaned"
            cleaned.startsWith("/") -> {
                val baseUri = runCatching { Uri.parse(baseUrl) }.getOrNull()
                val scheme = baseUri?.scheme?.takeIf { it == "https" || it == "http" } ?: "https"
                val authority = baseUri?.encodedAuthority ?: return null
                upgradeToHttps("$scheme://$authority$cleaned")
            }
            else -> return null
        }
        return absolute
    }

    private fun isLikelyUnusableImageUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("googleusercontent.com/s2/favicons") ||
            lower.endsWith(".svg") ||
            lower.endsWith(".ico") ||
            lower.contains("1x1") ||
            lower.contains("pixel.") ||
            lower.contains("/favicon")
    }

    private fun upgradeToHttps(url: String): String {
        return if (url.startsWith("http://", ignoreCase = true)) {
            "https://" + url.substring(7)
        } else {
            url
        }
    }

    private fun decodeEntities(text: String): String {
        if (!text.contains('&')) return text
        return Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun extractCleanSnippet(html: String, title: String, source: String): String {
        if (html.isBlank()) return ""
        val plain = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
        if (plain.isBlank() || plain.startsWith(title, ignoreCase = true)) {
            return ""
        }
        return plain.removeSuffix(source).trim().take(160)
    }

    private fun formatShortDate(pubDate: String): String {
        if (pubDate.isBlank()) return ""
        return pubDate.substringBeforeLast(":").take(16).trim()
    }

    private fun normalizeDedupKey(url: String): String {
        return url.substringBefore("?").substringBefore("#").lowercase().trimEnd('/')
    }

    private fun extractDomain(urlString: String): String? {
        return runCatching {
            Uri.parse(urlString).host?.removePrefix("www.")
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
