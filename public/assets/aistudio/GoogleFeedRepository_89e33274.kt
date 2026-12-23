package com.example.data

import android.accounts.AccountManager
import android.content.Intent
import android.net.Uri
import android.text.Html
import android.util.Base64
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

sealed interface FeedLoadResult {
    data class Success(val articles: List<FeedArticle>) : FeedLoadResult
    data class Error(val message: String) : FeedLoadResult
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

    suspend fun fetchPersonalizedFeed(
        topics: Set<FeedTopic>,
        accountEmail: String?
    ): FeedLoadResult = withContext(Dispatchers.IO) {
        val activeTopics = topics.ifEmpty { setOf(FeedTopic.TOP_STORIES) }
        val collected = mutableListOf<FeedArticle>()
        var lastError: String? = null

        val topicBatch = activeTopics.take(3)
        val perTopicResults = coroutineScope {
            topicBatch.map { topic ->
                async { fetchArticlesForTopic(topic) }
            }.awaitAll()
        }

        perTopicResults.forEach { (articles, err) ->
            collected.addAll(articles)
            if (err != null) lastError = err
        }

        val deduped = collected
            .filter { it.link.startsWith("https://") || it.link.startsWith("http://") }
            .distinctBy { normalizeDedupKey(it.link) }

        if (deduped.isNotEmpty()) {
            val ordered = if (!accountEmail.isNullOrBlank()) {
                val seed = accountEmail.hashCode()
                deduped.sortedBy { (it.title.hashCode() xor seed) % 7 }
            } else {
                deduped
            }

            // Enrich top stories concurrently with direct publisher URLs + OpenGraph preview images
            val topToEnrich = ordered.take(14)
            val rest = ordered.drop(14)
            val enrichedTop = coroutineScope {
                topToEnrich.map { article ->
                    async { enrichArticlePreview(article) }
                }.awaitAll()
            }
            val finalArticles = (enrichedTop + rest)
                .filter { !it.link.contains("news.google.com/rss/articles", ignoreCase = true) }
                .ifEmpty { enrichedTop + rest }

            FeedLoadResult.Success(finalArticles)
        } else {
            FeedLoadResult.Error(lastError ?: "No articles available right now")
        }
    }

    private fun fetchArticlesForTopic(topic: FeedTopic): Pair<List<FeedArticle>, String?> {
        val results = mutableListOf<FeedArticle>()
        var lastError: String? = null

        // 1. Bing News RSS returns direct publisher URLs (via `url=` query param) + <News:Image> thumbnails
        val bingQuery = when (topic) {
            FeedTopic.TOP_STORIES -> "top world technology news"
            FeedTopic.TECHNOLOGY -> "technology AI Android software"
            FeedTopic.SCIENCE -> "science space physics"
            FeedTopic.BUSINESS -> "business finance markets"
            FeedTopic.ENTERTAINMENT -> "movies music entertainment"
            FeedTopic.SPORTS -> "sports highlights"
        }
        val bingUrl = "https://www.bing.com/news/search?q=${URLEncoder.encode(bingQuery, "UTF-8")}&format=rss&mkt=en-US"
        fetchRssFromUrl(bingUrl, topic).fold(
            onSuccess = { results.addAll(it.take(8)) },
            onFailure = { lastError = it }
        )

        // 2. Direct reputable publisher RSS feed per topic (always direct URLs + rich images, works cleanly in Brave)
        val directFeedUrl = when (topic) {
            FeedTopic.TOP_STORIES -> "https://feeds.npr.org/1001/rss.xml"
            FeedTopic.TECHNOLOGY -> "https://feeds.arstechnica.com/arstechnica/index"
            FeedTopic.SCIENCE -> "https://www.nasa.gov/rss/dyn/breaking_news.rss"
            FeedTopic.BUSINESS -> "https://feeds.bbci.co.uk/news/business/rss.xml"
            FeedTopic.ENTERTAINMENT -> "https://feeds.bbci.co.uk/news/entertainment_and_arts/rss.xml"
            FeedTopic.SPORTS -> "https://www.espn.com/espn/rss/news"
        }
        fetchRssFromUrl(directFeedUrl, topic).fold(
            onSuccess = { results.addAll(it.take(6)) },
            onFailure = { if (lastError == null) lastError = it }
        )

        // 3. Google News RSS (only keep items whose link successfully decodes/resolves to a direct publisher URL)
        if (results.size < 6) {
            val googleUrl = if (topic.rssTopicCode == null) {
                "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en"
            } else {
                "https://news.google.com/rss/headlines/section/topic/${topic.rssTopicCode}?hl=en-US&gl=US&ceid=US:en"
            }
            fetchRssFromUrl(googleUrl, topic).fold(
                onSuccess = { items ->
                    items.take(6).forEach { article ->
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
                            if (candidate != null) {
                                mediaImageUrl = candidate
                            }
                        }
                        "media:content", "media:thumbnail", "enclosure" -> if (insideItem) {
                            val candidate = normalizeImageUrl(
                                parser.getAttributeValue(null, "url")?.trim(),
                                link
                            )
                            val mimeType = parser.getAttributeValue(null, "type")?.lowercase().orEmpty()
                            val isImage = mimeType.isEmpty() || mimeType.startsWith("image/")
                            if (candidate != null && isImage && mediaImageUrl == null) {
                                mediaImageUrl = candidate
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
                    val buf = CharArray(32_768)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) else ""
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
                    ?.takeIf { !it.contains("googleusercontent.com/s2/favicons", ignoreCase = true) }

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
