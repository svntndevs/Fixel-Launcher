package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.example.model.WallpaperPaletteSeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import android.graphics.Color as AndroidColor

object WallpaperColorExtractor {
    private val seedCache = LruCache<String, Int>(24)

    fun seedColorForPaletteSeed(seed: WallpaperPaletteSeed): Int = when (seed) {
        WallpaperPaletteSeed.BLOOM_BLUE -> 0xFF2563EB.toInt()
        WallpaperPaletteSeed.MINERAL_SAGE -> 0xFF16A34A.toInt()
        WallpaperPaletteSeed.ECLIPSE_VIOLET -> 0xFF7C3AED.toInt()
        WallpaperPaletteSeed.DYNAMIC_SYSTEM -> 0xFF16A34A.toInt()
    }

    fun getCachedSeedColor(
        wallpaperUri: String?,
        @DrawableRes drawableRes: Int?
    ): Int? {
        val key = cacheKey(wallpaperUri, drawableRes) ?: return null
        return seedCache.get(key)
    }

    fun extractSeedFromSource(
        context: Context,
        wallpaperUri: String?,
        @DrawableRes drawableRes: Int?,
        fallbackSeed: WallpaperPaletteSeed
    ): Int {
        val fallback = seedColorForPaletteSeed(fallbackSeed)
        val key = cacheKey(wallpaperUri, drawableRes)
        if (key != null) {
            seedCache.get(key)?.let { return it }
        }

        val bitmap = decodeSampledWallpaper(context, wallpaperUri, drawableRes)
        val extracted = if (bitmap != null) {
            try {
                extractDominantSeedColor(bitmap, fallback)
            } finally {
                bitmap.recycle()
            }
        } else {
            fallback
        }

        if (key != null) {
            seedCache.put(key, extracted)
        }
        return extracted
    }

    fun extractDominantSeedColor(bitmap: Bitmap, fallbackArgb: Int): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return fallbackArgb

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val bucketScores = FloatArray(36)
        val bucketWeightedHue = FloatArray(36)
        val bucketWeightedSat = FloatArray(36)
        val bucketWeightedVal = FloatArray(36)
        val hsv = FloatArray(3)

        var totalSamples = 0
        var totalRed = 0f
        var totalGreen = 0f
        var totalBlue = 0f

        for (argb in pixels) {
            if (AndroidColor.alpha(argb) < 128) continue
            val r = AndroidColor.red(argb)
            val g = AndroidColor.green(argb)
            val b = AndroidColor.blue(argb)
            totalRed += r
            totalGreen += g
            totalBlue += b
            totalSamples++

            AndroidColor.RGBToHSV(r, g, b, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (value < 0.08f || value > 0.98f && sat < 0.08f) continue
            if (sat < 0.10f) continue

            val bucket = ((hue / 10f).toInt()).coerceIn(0, 35)
            // Favor rich mid-luminance, chromatic colors just like Material You Monet quantization
            val valueWeight = 1f - kotlin.math.abs(value - 0.56f) * 0.7f
            val weight = (sat * sat * 2.4f + 0.15f) * valueWeight.coerceAtLeast(0.2f)
            bucketScores[bucket] += weight
            bucketWeightedHue[bucket] += hue * weight
            bucketWeightedSat[bucket] += sat * weight
            bucketWeightedVal[bucket] += value * weight
        }

        var bestBucket = -1
        var bestScore = 0f
        for (i in bucketScores.indices) {
            if (bucketScores[i] > bestScore) {
                bestScore = bucketScores[i]
                bestBucket = i
            }
        }

        if (bestBucket >= 0 && bestScore > 0.01f) {
            val w = bucketScores[bestBucket]
            val hue = (bucketWeightedHue[bestBucket] / w).coerceIn(0f, 360f)
            val sat = (bucketWeightedSat[bestBucket] / w).coerceIn(0.32f, 0.85f)
            val value = (bucketWeightedVal[bestBucket] / w).coerceIn(0.45f, 0.85f)
            return AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        }

        if (totalSamples > 0) {
            val avgR = (totalRed / totalSamples).toInt().coerceIn(0, 255)
            val avgG = (totalGreen / totalSamples).toInt().coerceIn(0, 255)
            val avgB = (totalBlue / totalSamples).toInt().coerceIn(0, 255)
            AndroidColor.RGBToHSV(avgR, avgG, avgB, hsv)
            if (hsv[1] >= 0.08f) {
                hsv[1] = hsv[1].coerceIn(0.28f, 0.75f)
                hsv[2] = hsv[2].coerceIn(0.42f, 0.82f)
                return AndroidColor.HSVToColor(hsv)
            }
        }

        return fallbackArgb
    }

    private fun cacheKey(wallpaperUri: String?, @DrawableRes drawableRes: Int?): String? = when {
        !wallpaperUri.isNullOrBlank() -> "uri:$wallpaperUri"
        drawableRes != null && drawableRes != 0 -> "res:$drawableRes"
        else -> null
    }

    private fun decodeSampledWallpaper(
        context: Context,
        wallpaperUri: String?,
        @DrawableRes drawableRes: Int?
    ): Bitmap? {
        val targetSize = 64
        if (!wallpaperUri.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(wallpaperUri) }.getOrNull()
            if (uri != null) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, boundsOpts)
                    }
                }
                val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, targetSize)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    }
                }.getOrNull()
                if (bmp != null) return bmp
            }
        }

        if (drawableRes != null && drawableRes != 0) {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
            }
            val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, targetSize)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return runCatching {
                BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
            }.getOrNull()
        }

        return null
    }

    private fun computeInSampleSize(outWidth: Int, outHeight: Int, targetSize: Int): Int {
        if (outWidth <= 0 || outHeight <= 0) return 4
        var inSampleSize = 1
        while ((outWidth / inSampleSize) > targetSize * 2 && (outHeight / inSampleSize) > targetSize * 2) {
            inSampleSize *= 2
        }
        return max(1, inSampleSize)
    }
}

@Composable
fun rememberWallpaperSeedColor(
    wallpaperUri: String?,
    @DrawableRes drawableRes: Int?,
    paletteSeed: WallpaperPaletteSeed,
    enabled: Boolean
): Int {
    val context = LocalContext.current
    val fallback = WallpaperColorExtractor.seedColorForPaletteSeed(paletteSeed)
    val cached = if (enabled) {
        WallpaperColorExtractor.getCachedSeedColor(wallpaperUri, drawableRes)
    } else {
        null
    }
    val seedState by produceState(
        initialValue = cached ?: fallback,
        wallpaperUri,
        drawableRes,
        paletteSeed,
        enabled
    ) {
        value = if (!enabled) {
            fallback
        } else {
            withContext(Dispatchers.IO) {
                WallpaperColorExtractor.extractSeedFromSource(
                    context = context,
                    wallpaperUri = wallpaperUri,
                    drawableRes = drawableRes,
                    fallbackSeed = paletteSeed
                )
            }
        }
    }
    return seedState
}
