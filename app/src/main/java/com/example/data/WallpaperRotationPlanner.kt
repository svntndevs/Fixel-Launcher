package com.example.data

import kotlin.random.Random

/**
 * Pure, framework-free logic for wallpaper folder file filtering,
 * supported rotation intervals, and non-repeating random selection.
 */
object WallpaperRotationPlanner {

    val ALLOWED_INTERVAL_HOURS: List<Int> = listOf(1, 2, 3)

    private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif")
    private val SUPPORTED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/gif"
    )

    fun normalizeIntervalHours(hours: Int): Int {
        return when {
            hours <= 1 -> 1
            hours == 2 -> 2
            else -> 3
        }
    }

    fun isSupportedWallpaperDocument(displayName: String?, mimeType: String?): Boolean {
        val cleanName = displayName?.trim().orEmpty()
        if (cleanName.startsWith(".")) return false
        val cleanMime = mimeType?.trim()?.lowercase().orEmpty()
        if (cleanMime == "vnd.android.document/directory") return false
        if (cleanMime in SUPPORTED_MIME_TYPES) return true
        val ext = cleanName.substringAfterLast('.', "").trim().lowercase()
        return ext in SUPPORTED_EXTENSIONS
    }

    fun pickNextRandomWallpaperIndex(
        uris: List<String>,
        previousUri: String?,
        previousIndex: Int,
        random: Random = Random.Default
    ): Int {
        if (uris.isEmpty()) return -1
        if (uris.size == 1) return 0

        val candidates = uris.indices.filter { idx ->
            idx != previousIndex && uris[idx] != previousUri
        }
        val pool = if (candidates.isNotEmpty()) {
            candidates
        } else {
            uris.indices.filter { idx -> idx != previousIndex }.ifEmpty { uris.indices.toList() }
        }
        return pool[random.nextInt(pool.size)]
    }

    fun pickNextRandomWallpaper(
        uris: List<String>,
        previousUri: String?,
        previousIndex: Int,
        random: Random = Random.Default
    ): Pair<Int, String>? {
        val idx = pickNextRandomWallpaperIndex(
            uris = uris,
            previousUri = previousUri,
            previousIndex = previousIndex,
            random = random
        )
        if (idx !in uris.indices) return null
        return idx to uris[idx]
    }
}
