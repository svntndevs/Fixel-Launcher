package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import com.example.model.BuiltInIconPack
import com.example.model.IconShapeOption
import com.example.model.parseCustomDrawableOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

data class IconPackDrawableOption(
    val packPackage: String,
    val drawableName: String,
    val label: String
)

private data class ParsedIconPack(
    val componentDrawableMap: Map<String, String>,
    val packageFallbackMap: Map<String, String>,
    val calendarPrefixMap: Map<String, String>,
    val iconBackNames: List<String>,
    val iconMaskNames: List<String>,
    val iconUponNames: List<String>,
    val scaleFactor: Float
)

private val BUILT_IN_ICON_PACK_IDS = setOf(
    "system_default",
    "fixel_adaptive",
    "lawnicons",
    "delta_minimal",
    "borealis",
    "pix_material",
    "builtin:system",
    "builtin:pixel_classic",
    "builtin:monochrome_ink",
    "builtin:pastel_pillow",
    "builtin:obsidian_glass"
)

class AppIconCache(private val context: Context) {
    private val packageManager: PackageManager = context.packageManager
    private val cache = object : LruCache<String, ImageBitmap>(360) {}
    private val packFilterCache = mutableMapOf<String, ParsedIconPack>()

    fun clearPackCache(packPackage: String? = null) {
        synchronized(packFilterCache) {
            if (packPackage == null) {
                packFilterCache.clear()
            } else {
                packFilterCache.remove(packPackage)
            }
        }
        cache.evictAll()
    }

    private fun buildAppIconCacheKey(
        componentKey: String,
        sizePx: Int,
        iconPackId: String,
        monochromeForThemed: Boolean,
        iconShape: IconShapeOption
    ): Pair<String, Boolean> {
        val customDrawableOverride = parseCustomDrawableOverride(iconPackId)
        val isBuiltInPack = customDrawableOverride == null &&
            (iconPackId.startsWith("builtin:") || iconPackId in BUILT_IN_ICON_PACK_IDS)
        val normalizedPackId = if (isBuiltInPack) "system" else iconPackId
        return "$componentKey|$sizePx|$normalizedPackId|$monochromeForThemed|${iconShape.name}" to isBuiltInPack
    }

    fun getCachedAppIcon(
        componentKey: String,
        sizePx: Int = 160,
        iconPackId: String = BuiltInIconPack.SYSTEM.id,
        monochromeForThemed: Boolean = false,
        iconShape: IconShapeOption = IconShapeOption.CIRCLE
    ): ImageBitmap? {
        val (key, _) = buildAppIconCacheKey(
            componentKey = componentKey,
            sizePx = sizePx,
            iconPackId = iconPackId,
            monochromeForThemed = monochromeForThemed,
            iconShape = iconShape
        )
        return cache.get(key)
    }

    suspend fun loadAppIcon(
        componentKey: String,
        packageName: String,
        activityName: String,
        sizePx: Int = 160,
        iconPackId: String = BuiltInIconPack.SYSTEM.id,
        monochromeForThemed: Boolean = false,
        iconShape: IconShapeOption = IconShapeOption.CIRCLE
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val customDrawableOverride = parseCustomDrawableOverride(iconPackId)
        val (key, isBuiltInPack) = buildAppIconCacheKey(
            componentKey = componentKey,
            sizePx = sizePx,
            iconPackId = iconPackId,
            monochromeForThemed = monochromeForThemed,
            iconShape = iconShape
        )
        val useSystemMask = iconShape == IconShapeOption.SYSTEM
        cache.get(key)?.let { return@withContext it }

        val customSingleDrawable: Drawable? = customDrawableOverride?.let { (packPkg, drawableName) ->
            val res = runCatching { packageManager.getResourcesForApplication(packPkg) }.getOrNull()
            if (res != null) loadPackDrawableByName(res, packPkg, drawableName) else null
        }

        val externalResult = if (!isBuiltInPack && customSingleDrawable == null && customDrawableOverride == null) {
            loadFromExternalIconPack(
                packPackage = iconPackId,
                packageName = packageName,
                activityName = activityName
            )
        } else {
            null
        }

        val customPackDrawable = customSingleDrawable ?: externalResult?.first
        val packStyleFallback = externalResult?.second

        val baseDrawable: Drawable = customPackDrawable ?: runCatching {
            packageManager.getActivityIcon(ComponentName(packageName, activityName))
        }.getOrElse {
            runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
        }

        val bitmap = when {
            monochromeForThemed -> renderPixelMonochromeBitmap(baseDrawable, sizePx)
            customPackDrawable != null -> renderStandardBitmap(
                drawable = baseDrawable,
                sizePx = sizePx,
                isCustomPack = true,
                useSystemMask = useSystemMask
            )
            packStyleFallback != null -> renderPackMaskedFallback(
                appDrawable = baseDrawable,
                sizePx = sizePx,
                packPackage = iconPackId,
                pack = packStyleFallback,
                seedKey = packageName
            )
            else -> renderStandardBitmap(
                drawable = baseDrawable,
                sizePx = sizePx,
                isCustomPack = false,
                useSystemMask = useSystemMask
            )
        }

        bitmap.asImageBitmap().also { cache.put(key, it) }
    }

    suspend fun loadPackageIcon(
        packageName: String,
        sizePx: Int = 112
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "pkg|$packageName|$sizePx"
        cache.get(key)?.let { return@withContext it }

        val drawable: Drawable = runCatching {
            packageManager.getApplicationIcon(packageName)
        }.getOrNull() ?: return@withContext null

        val bitmap = renderStandardBitmap(drawable, sizePx, isCustomPack = false)
        bitmap.asImageBitmap().also { cache.put(key, it) }
    }

    suspend fun loadPackDrawablePreview(
        packPackage: String,
        drawableName: String,
        sizePx: Int = 112
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "packdraw|$packPackage|$drawableName|$sizePx"
        cache.get(key)?.let { return@withContext it }

        val res = runCatching { packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return@withContext null
        val drawable = loadPackDrawableByName(res, packPackage, drawableName) ?: return@withContext null
        val bitmap = renderStandardBitmap(drawable, sizePx, isCustomPack = true)
        bitmap.asImageBitmap().also { cache.put(key, it) }
    }

    suspend fun loadIconPackDrawables(packPackage: String): List<IconPackDrawableOption> = withContext(Dispatchers.IO) {
        val res = runCatching { packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return@withContext emptyList()
        val pack = synchronized(packFilterCache) {
            packFilterCache.getOrPut(packPackage) { parseAppFilter(packPackage, res) }
        }
        val collectedNames = linkedSetOf<String>()

        // 1. Collect from drawable.xml if provided by the icon pack
        val drawableXmlId = res.getIdentifier("drawable", "xml", packPackage)
        if (drawableXmlId != 0) {
            runCatching { collectDrawableXmlNames(res.getXml(drawableXmlId), collectedNames) }
        }
        if (collectedNames.isEmpty()) {
            runCatching {
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                res.assets.open("drawable.xml").use { stream ->
                    parser.setInput(stream, "UTF-8")
                    collectDrawableXmlNames(parser, collectedNames)
                }
            }
        }

        // 2. Also include mapped appfilter drawables
        pack.componentDrawableMap.values.forEach { raw ->
            val clean = raw.trim().substringAfterLast('/').substringBeforeLast('.')
            if (clean.isNotBlank()) collectedNames.add(clean)
        }

        collectedNames
            .filter { it.isNotBlank() }
            .distinct()
            .sortedBy { it.lowercase() }
            .take(360)
            .map { name ->
                val readableLabel = name
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
                IconPackDrawableOption(
                    packPackage = packPackage,
                    drawableName = name,
                    label = readableLabel.ifBlank { name }
                )
            }
    }

    private fun collectDrawableXmlNames(parser: XmlPullParser, out: MutableSet<String>) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                val drawable = parser.getAttributeValue(null, "drawable")?.trim()
                if (!drawable.isNullOrBlank()) {
                    val clean = drawable.substringAfterLast('/').substringBeforeLast('.')
                    if (clean.isNotBlank()) out.add(clean)
                }
            }
            eventType = parser.next()
        }
    }

    private fun renderStandardBitmap(
        drawable: Drawable,
        sizePx: Int,
        isCustomPack: Boolean,
        useSystemMask: Boolean = true
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (!isCustomPack && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            if (useSystemMask) {
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
            } else {
                // Draw AdaptiveIconDrawable layers unclipped using the 108dp/72dp safe-zone keyline
                // so custom icon shapes clip full-bleed corners cleanly without OEM corner cutouts.
                val inset = (-sizePx * 0.22f).toInt()
                val bg = drawable.background
                val fg = drawable.foreground
                if (bg != null || fg != null) {
                    bg?.let {
                        it.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                        it.draw(canvas)
                    }
                    fg?.let {
                        it.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                        it.draw(canvas)
                    }
                } else {
                    drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                    drawable.draw(canvas)
                }
            }
        } else {
            val iw = drawable.intrinsicWidth
            val ih = drawable.intrinsicHeight
            if (iw > 0 && ih > 0 && iw != ih) {
                val scale = minOf(sizePx.toFloat() / iw.toFloat(), sizePx.toFloat() / ih.toFloat())
                val drawW = (iw * scale).roundToInt().coerceIn(1, sizePx)
                val drawH = (ih * scale).roundToInt().coerceIn(1, sizePx)
                val left = ((sizePx - drawW) / 2f).roundToInt()
                val top = ((sizePx - drawH) / 2f).roundToInt()
                drawable.setBounds(left, top, left + drawW, top + drawH)
            } else {
                drawable.setBounds(0, 0, sizePx, sizePx)
            }
            drawable.draw(canvas)
        }
        return bitmap
    }

    private fun renderPackMaskedFallback(
        appDrawable: Drawable,
        sizePx: Int,
        packPackage: String,
        pack: ParsedIconPack,
        seedKey: String
    ): Bitmap {
        val res = runCatching { packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return renderStandardBitmap(appDrawable, sizePx, isCustomPack = false)

        val hash = abs(seedKey.hashCode())
        val backDrawable = pack.iconBackNames.takeIf { it.isNotEmpty() }?.let { list ->
            loadPackDrawableByName(res, packPackage, list[hash % list.size])
        }
        val maskDrawable = pack.iconMaskNames.takeIf { it.isNotEmpty() }?.let { list ->
            loadPackDrawableByName(res, packPackage, list[hash % list.size])
        }
        val uponDrawable = pack.iconUponNames.takeIf { it.isNotEmpty() }?.let { list ->
            loadPackDrawableByName(res, packPackage, list[hash % list.size])
        }

        if (backDrawable == null && maskDrawable == null && uponDrawable == null) {
            return renderStandardBitmap(appDrawable, sizePx, isCustomPack = false)
        }

        val scale = pack.scaleFactor.coerceIn(0.45f, 1.0f)
        val result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(result)

        // Render scaled app icon layer
        val fgLayer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgLayer)
        val scaledPadding = ((1f - scale) * sizePx / 2f).roundToInt()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appDrawable is AdaptiveIconDrawable) {
            val extra = (-sizePx * 0.08f * scale).roundToInt()
            val inset = scaledPadding + extra
            appDrawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        } else {
            appDrawable.setBounds(scaledPadding, scaledPadding, sizePx - scaledPadding, sizePx - scaledPadding)
        }
        appDrawable.draw(fgCanvas)

        // Apply iconmask if provided by the icon pack
        if (maskDrawable != null) {
            val maskBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val maskCanvas = Canvas(maskBitmap)
            maskDrawable.setBounds(0, 0, sizePx, sizePx)
            maskDrawable.draw(maskCanvas)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            fgCanvas.drawBitmap(maskBitmap, 0f, 0f, maskPaint)
            maskBitmap.recycle()
        }

        backDrawable?.let {
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(resultCanvas)
        }
        resultCanvas.drawBitmap(fgLayer, 0f, 0f, null)
        fgLayer.recycle()

        uponDrawable?.let {
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(resultCanvas)
        }
        return result
    }

    internal fun renderPixelMonochromeBitmap(
        drawable: Drawable,
        sizePx: Int
    ): Bitmap {
        val targetBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val targetCanvas = Canvas(targetBitmap)

        // 1. Prefer native Android 13+ monochrome adaptive layer when app provides a valid glyph
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val inset = (-sizePx * 0.12f).toInt()
                mono.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                mono.draw(targetCanvas)
                if (tryNormalizeOrCarveGlyphLayer(targetBitmap)) {
                    return targetBitmap
                }
                targetBitmap.eraseColor(Color.TRANSPARENT)
            }
        }

        // 2. Inspect AdaptiveIconDrawable foreground layer, avoiding turning solid circle/square badges opaque
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val fg = drawable.foreground
            if (fg != null) {
                val inset = (-sizePx * 0.12f).toInt()
                fg.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                fg.draw(targetCanvas)
                if (tryNormalizeOrCarveGlyphLayer(targetBitmap)) {
                    return targetBitmap
                }
                targetBitmap.eraseColor(Color.TRANSPARENT)
            }
        }

        // 3. Extract silhouette from full icon (aspect-fit centered) with smart badge & edge carving
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val inset = (-sizePx * 0.22f).toInt()
            val bg = drawable.background
            val fg = drawable.foreground
            if (bg != null || fg != null) {
                bg?.let {
                    it.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                    it.draw(targetCanvas)
                }
                fg?.let {
                    it.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                    it.draw(targetCanvas)
                }
            } else {
                drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                drawable.draw(targetCanvas)
            }
        } else {
            val iw = drawable.intrinsicWidth
            val ih = drawable.intrinsicHeight
            if (iw > 0 && ih > 0 && iw != ih) {
                val scale = minOf(sizePx.toFloat() / iw.toFloat(), sizePx.toFloat() / ih.toFloat())
                val drawW = (iw * scale).roundToInt().coerceIn(1, sizePx)
                val drawH = (ih * scale).roundToInt().coerceIn(1, sizePx)
                val left = ((sizePx - drawW) / 2f).roundToInt()
                val top = ((sizePx - drawH) / 2f).roundToInt()
                drawable.setBounds(left, top, left + drawW, top + drawH)
            } else {
                drawable.setBounds(0, 0, sizePx, sizePx)
            }
            drawable.draw(targetCanvas)
        }
        extractSmartContrastMaskInPlace(targetBitmap)
        return targetBitmap
    }

    private fun tryNormalizeOrCarveGlyphLayer(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val total = pixels.size.coerceAtLeast(1)

        var transparentCount = 0
        var visibleCount = 0
        for (p in pixels) {
            val a = Color.alpha(p)
            if (a < 24) transparentCount++ else if (a >= 64) visibleCount++
        }
        val visibleFraction = visibleCount.toFloat() / total
        // Empty or nearly invisible layer -> reject so fallback runs
        if (visibleFraction < 0.025f) return false

        val centerOpaque = measureCenterOpaqueFraction(pixels, w, h)
        val hasTransparency = transparentCount > total * 0.16f
        // True floating glyph (not a solid circle/square badge covering the whole safe zone)
        if (hasTransparency && visibleFraction <= 0.64f && centerOpaque < 0.86f) {
            normalizeToWhiteMask(bitmap, invertBrightToTransparent = false)
            return true
        }

        // Layer has a solid circle/square badge or full-bleed fill -> try carving inner glyph by contrast
        if (hasInnerColorOrLumaContrast(pixels, w, h)) {
            extractSmartContrastMaskInPlace(bitmap)
            val carved = IntArray(w * h)
            bitmap.getPixels(carved, 0, w, 0, 0, w, h)
            val carvedVisible = carved.count { Color.alpha(it) >= 64 }.toFloat() / total
            val carvedCenterOpaque = measureCenterOpaqueFraction(carved, w, h)
            if (carvedVisible in 0.03f..0.68f && carvedCenterOpaque < 0.88f) {
                return true
            }
        }
        return false
    }

    private fun measureCenterOpaqueFraction(pixels: IntArray, w: Int, h: Int): Float {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = minOf(w, h) * 0.22f
        val maxRSq = maxR * maxR
        var totalCenter = 0
        var opaqueCenter = 0
        val y0 = (cy - maxR).toInt().coerceIn(0, h - 1)
        val y1 = (cy + maxR).toInt().coerceIn(0, h - 1)
        val x0 = (cx - maxR).toInt().coerceIn(0, w - 1)
        val x1 = (cx + maxR).toInt().coerceIn(0, w - 1)
        for (y in y0..y1) {
            val dy = y - cy
            for (x in x0..x1) {
                val dx = x - cx
                if (dx * dx + dy * dy <= maxRSq) {
                    totalCenter++
                    if (Color.alpha(pixels[y * w + x]) >= 190) opaqueCenter++
                }
            }
        }
        return if (totalCenter == 0) 0f else opaqueCenter.toFloat() / totalCenter
    }

    private fun hasInnerColorOrLumaContrast(pixels: IntArray, w: Int, h: Int): Boolean {
        var minLuma = 255f
        var maxLuma = 0f
        var minR = 255
        var maxR = 0
        var minG = 255
        var maxG = 0
        var minB = 255
        var maxB = 0
        var opaqueSamples = 0
        for (i in pixels.indices step 3) {
            val c = pixels[i]
            if (Color.alpha(c) >= 180) {
                opaqueSamples++
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val luma = r * 0.299f + g * 0.587f + b * 0.114f
                if (luma < minLuma) minLuma = luma
                if (luma > maxLuma) maxLuma = luma
                if (r < minR) minR = r
                if (r > maxR) maxR = r
                if (g < minG) minG = g
                if (g > maxG) maxG = g
                if (b < minB) minB = b
                if (b > maxB) maxB = b
            }
        }
        if (opaqueSamples < 12) return false
        val lumaSpan = maxLuma - minLuma
        val rgbSpan = (maxR - minR) + (maxG - minG) + (maxB - minB)
        return lumaSpan >= 34f || rgbSpan >= 85
    }

    private fun normalizeToWhiteMask(bitmap: Bitmap, invertBrightToTransparent: Boolean) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a < 16) {
                pixels[i] = Color.TRANSPARENT
            } else {
                val outAlpha = if (invertBrightToTransparent) {
                    val lum = (Color.red(c) * 0.299f + Color.green(c) * 0.587f + Color.blue(c) * 0.114f) / 255f
                    (a * (1f - lum * 0.45f)).roundToInt().coerceIn(0, 255)
                } else {
                    a
                }
                pixels[i] = Color.argb(outAlpha, 255, 255, 255)
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun extractSmartContrastMaskInPlace(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val total = (w * h).coerceAtLeast(1)
        val source = IntArray(w * h)
        bitmap.getPixels(source, 0, w, 0, 0, w, h)

        val bgSample = sampleDominantBadgeRingColor(source, w, h)
        if (bgSample == Color.TRANSPARENT) {
            // Pure transparent/alpha icon -> preserve silhouette cleanly
            val out = IntArray(source.size) { i ->
                val a = Color.alpha(source[i])
                if (a < 20) Color.TRANSPARENT else Color.argb(a, 255, 255, 255)
            }
            bitmap.setPixels(out, 0, w, 0, 0, w, h)
            return
        }

        val bgR = Color.red(bgSample)
        val bgG = Color.green(bgSample)
        val bgB = Color.blue(bgSample)
        val bgLuma = bgR * 0.299f + bgG * 0.587f + bgB * 0.114f

        val scores = FloatArray(source.size)
        var maxScore = 0f
        for (i in source.indices) {
            val p = source[i]
            if (Color.alpha(p) < 20) continue
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            val colorDist = (abs(r - bgR) + abs(g - bgG) + abs(b - bgB)).toFloat()
            val lumaDist = abs((r * 0.299f + g * 0.587f + b * 0.114f) - bgLuma)
            val s = maxOf(colorDist, lumaDist * 2.3f)
            scores[i] = s
            if (s > maxScore) maxScore = s
        }

        val effectiveHigh = if (maxScore >= 18f) minOf(108f, (maxScore * 0.85f).coerceAtLeast(34f)) else 108f
        val effectiveLow = if (maxScore >= 18f) minOf(42f, effectiveHigh * 0.42f) else 42f
        val out = IntArray(source.size)
        var visibleCount = applyScoreThreshold(source, scores, low = effectiveLow, high = effectiveHigh, out = out)
        var visibleRatio = visibleCount.toFloat() / total
        var centerOpaque = measureCenterOpaqueFraction(out, w, h)

        // If too sparse (would appear blank), lower contrast threshold dynamically
        if (visibleRatio < 0.035f && maxScore >= 14f) {
            val low = (maxScore * 0.28f).coerceAtLeast(10f)
            val high = (maxScore * 0.70f).coerceAtLeast(low + 16f)
            visibleCount = applyScoreThreshold(source, scores, low = low, high = high, out = out)
            visibleRatio = visibleCount.toFloat() / total
            centerOpaque = measureCenterOpaqueFraction(out, w, h)
        }

        // If still a solid filled circle/square (e.g. gradient backdrop), tighten distance then fall back to edge+highlight carving
        if (visibleRatio > 0.66f || (visibleRatio > 0.36f && centerOpaque >= 0.88f)) {
            val tightOut = IntArray(source.size)
            val tightCount = applyScoreThreshold(source, scores, low = 102f, high = 190f, out = tightOut)
            val tightRatio = tightCount.toFloat() / total
            val tightCenter = measureCenterOpaqueFraction(tightOut, w, h)
            if (tightRatio in 0.04f..0.64f && tightCenter < 0.88f) {
                bitmap.setPixels(tightOut, 0, w, 0, 0, w, h)
                return
            }

            val edgeOut = extractInteriorEdgeAndHighlightMask(source, w, h, bgLuma)
            val edgeCount = edgeOut.count { Color.alpha(it) >= 64 }
            if (edgeCount >= total * 0.03f && edgeCount <= total * 0.72f) {
                bitmap.setPixels(edgeOut, 0, w, 0, 0, w, h)
                return
            }
        }

        // Final anti-blank safety net: if still < 3% visible, carve interior edges & luminance contrast
        if (visibleRatio < 0.03f) {
            val rescueOut = extractInteriorEdgeAndHighlightMask(source, w, h, bgLuma)
            val rescueCount = rescueOut.count { Color.alpha(it) >= 64 }
            if (rescueCount >= total * 0.025f) {
                bitmap.setPixels(rescueOut, 0, w, 0, 0, w, h)
                return
            }
            // Fallback to raw alpha silhouette so an icon is never completely invisible
            for (i in source.indices) {
                val a = Color.alpha(source[i])
                out[i] = if (a < 20) Color.TRANSPARENT else Color.argb(a, 255, 255, 255)
            }
        }

        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }

    private fun applyScoreThreshold(
        source: IntArray,
        scores: FloatArray,
        low: Float,
        high: Float,
        out: IntArray
    ): Int {
        var visibleCount = 0
        val span = (high - low).coerceAtLeast(1f)
        for (i in source.indices) {
            val a = Color.alpha(source[i])
            if (a < 20) {
                out[i] = Color.TRANSPARENT
                continue
            }
            val s = scores[i]
            val maskAlpha = when {
                s <= low -> 0
                s >= high -> a
                else -> (((s - low) / span) * a).roundToInt().coerceIn(0, a)
            }
            if (maskAlpha >= 64) visibleCount++
            out[i] = if (maskAlpha < 12) Color.TRANSPARENT else Color.argb(maskAlpha, 255, 255, 255)
        }
        return visibleCount
    }

    private fun sampleDominantBadgeRingColor(pixels: IntArray, w: Int, h: Int): Int {
        var minX = w
        var maxX = -1
        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (Color.alpha(pixels[y * w + x]) >= 140) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return Color.TRANSPARENT

        val bw = (maxX - minX).toFloat()
        val bh = (maxY - minY).toFloat()
        // Sample along a ring ~12% inside the opaque icon bounds (hits solid square/circle badge color cleanly)
        val fracPoints = listOf(
            0.12f to 0.50f, 0.88f to 0.50f, 0.50f to 0.12f, 0.50f to 0.88f,
            0.22f to 0.22f, 0.78f to 0.22f, 0.22f to 0.78f, 0.78f to 0.78f,
            0.30f to 0.14f, 0.70f to 0.14f, 0.30f to 0.86f, 0.70f to 0.86f
        )
        val samples = mutableListOf<Int>()
        for ((fx, fy) in fracPoints) {
            val sx = (minX + bw * fx).roundToInt().coerceIn(0, w - 1)
            val sy = (minY + bh * fy).roundToInt().coerceIn(0, h - 1)
            val c = pixels[sy * w + sx]
            if (Color.alpha(c) >= 160) samples.add(c)
        }
        if (samples.isEmpty()) return Color.TRANSPARENT

        // Pick medoid sample (most representative perimeter color, resistant to one stray corner)
        var bestSample = samples.first()
        var bestDistSum = Int.MAX_VALUE
        for (cand in samples) {
            val cr = Color.red(cand)
            val cg = Color.green(cand)
            val cb = Color.blue(cand)
            var sum = 0
            for (other in samples) {
                sum += abs(cr - Color.red(other)) +
                    abs(cg - Color.green(other)) +
                    abs(cb - Color.blue(other))
            }
            if (sum < bestDistSum) {
                bestDistSum = sum
                bestSample = cand
            }
        }
        return bestSample
    }

    private fun extractInteriorEdgeAndHighlightMask(
        source: IntArray,
        w: Int,
        h: Int,
        bgLuma: Float
    ): IntArray {
        val out = IntArray(source.size) { Color.TRANSPARENT }
        val luma = FloatArray(source.size)
        for (i in source.indices) {
            val p = source[i]
            luma[i] = Color.red(p) * 0.299f + Color.green(p) * 0.587f + Color.blue(p) * 0.114f
        }

        for (y in 2 until (h - 2)) {
            for (x in 2 until (w - 2)) {
                val idx = y * w + x
                val p = source[idx]
                val a = Color.alpha(p)
                if (a < 140) continue

                // Skip outer 2px badge silhouette border so we don't just trace a blank outer circle/square
                if (Color.alpha(source[(y - 2) * w + x]) < 140 ||
                    Color.alpha(source[(y + 2) * w + x]) < 140 ||
                    Color.alpha(source[y * w + (x - 2)]) < 140 ||
                    Color.alpha(source[y * w + (x + 2)]) < 140
                ) {
                    continue
                }

                val gx = (
                    -luma[(y - 1) * w + (x - 1)] + luma[(y - 1) * w + (x + 1)] -
                        2f * luma[y * w + (x - 1)] + 2f * luma[y * w + (x + 1)] -
                        luma[(y + 1) * w + (x - 1)] + luma[(y + 1) * w + (x + 1)]
                    )
                val gy = (
                    -luma[(y - 1) * w + (x - 1)] - 2f * luma[(y - 1) * w + x] - luma[(y - 1) * w + (x + 1)] +
                        luma[(y + 1) * w + (x - 1)] + 2f * luma[(y + 1) * w + x] + luma[(y + 1) * w + (x + 1)]
                    )
                val edgeMag = kotlin.math.sqrt(gx * gx + gy * gy)
                val lumaContrast = abs(luma[idx] - bgLuma)

                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                val maxCh = maxOf(r, g, b)
                val minCh = minOf(r, g, b)
                val isBrightWhiteGlyph = luma[idx] > 210f && (maxCh - minCh) < 38

                val combinedAlpha = when {
                    isBrightWhiteGlyph && bgLuma < 185f -> a
                    edgeMag > 65f -> ((edgeMag - 40f) * 2.2f).roundToInt().coerceIn(0, a)
                    lumaContrast > 46f -> ((lumaContrast - 34f) * 2.8f).roundToInt().coerceIn(0, a)
                    else -> 0
                }
                if (combinedAlpha >= 24) {
                    out[idx] = Color.argb(combinedAlpha, 255, 255, 255)
                }
            }
        }
        return out
    }

    private fun loadFromExternalIconPack(
        packPackage: String,
        packageName: String,
        activityName: String
    ): Pair<Drawable?, ParsedIconPack?> {
        val res = runCatching { packageManager.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return null to null
        val pack = synchronized(packFilterCache) {
            packFilterCache.getOrPut(packPackage) { parseAppFilter(packPackage, res) }
        }
        val normalizedComp = normalizeComponentKey(packageName, activityName)
        val pkgLower = packageName.lowercase()

        // 1. Dynamic calendar icons (<calendar component="..." prefix="..." />)
        val calPrefix = pack.calendarPrefixMap[normalizedComp] ?: pack.calendarPrefixMap[pkgLower]
        if (calPrefix != null) {
            val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val dayDrawable = loadPackDrawableByName(res, packPackage, "$calPrefix$day")
                ?: loadPackDrawableByName(res, packPackage, "${calPrefix}_${day}")
            if (dayDrawable != null) {
                return dayDrawable to pack
            }
        }

        // 2. Exact ComponentInfo match (case-insensitive & shorthand-expanded) or package fallback
        val drawableName = pack.componentDrawableMap[normalizedComp]
            ?: pack.packageFallbackMap[pkgLower]
        if (drawableName != null) {
            val loaded = loadPackDrawableByName(res, packPackage, drawableName)
            if (loaded != null) {
                return loaded to pack
            }
        }

        // 3. Return ParsedIconPack so iconback/iconmask/iconupon fallback applies to unthemed apps
        return null to pack
    }

    private fun loadPackDrawableByName(
        res: Resources,
        packPackage: String,
        rawName: String
    ): Drawable? {
        val cleanName = rawName.trim()
            .substringAfterLast('/')
            .substringBeforeLast('.')
        if (cleanName.isBlank()) return null
        val resId = res.getIdentifier(cleanName, "drawable", packPackage)
            .takeIf { it != 0 }
            ?: res.getIdentifier(cleanName.lowercase(), "drawable", packPackage)
            .takeIf { it != 0 }
            ?: res.getIdentifier(cleanName, "mipmap", packPackage)
        if (resId == 0) return null
        return runCatching { ResourcesCompat.getDrawable(res, resId, null) }
            .getOrNull()
            ?: runCatching {
                @Suppress("DEPRECATION")
                res.getDrawable(resId)
            }.getOrNull()
    }

    private fun parseAppFilter(packPackage: String, res: Resources): ParsedIconPack {
        val componentMap = mutableMapOf<String, String>()
        val packageMap = mutableMapOf<String, String>()
        val calendarMap = mutableMapOf<String, String>()
        val iconBacks = mutableListOf<String>()
        val iconMasks = mutableListOf<String>()
        val iconUpons = mutableListOf<String>()
        var scaleFactor = 0.78f

        fun readParser(parser: XmlPullParser) {
            scaleFactor = readAppFilterParser(
                parser = parser,
                componentMap = componentMap,
                packageMap = packageMap,
                calendarMap = calendarMap,
                iconBacks = iconBacks,
                iconMasks = iconMasks,
                iconUpons = iconUpons,
                initialScale = scaleFactor
            )
        }

        val xmlResId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            runCatching { readParser(res.getXml(xmlResId)) }
        }
        if (componentMap.isEmpty()) {
            val rawResId = res.getIdentifier("appfilter", "raw", packPackage)
            if (rawResId != 0) {
                runCatching {
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    res.openRawResource(rawResId).use { stream ->
                        parser.setInput(stream, "UTF-8")
                        readParser(parser)
                    }
                }
            }
        }
        if (componentMap.isEmpty()) {
            runCatching {
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                res.assets.open("appfilter.xml").use { stream ->
                    parser.setInput(stream, "UTF-8")
                    readParser(parser)
                }
            }
        }

        return ParsedIconPack(
            componentDrawableMap = componentMap,
            packageFallbackMap = packageMap,
            calendarPrefixMap = calendarMap,
            iconBackNames = iconBacks,
            iconMaskNames = iconMasks,
            iconUponNames = iconUpons,
            scaleFactor = scaleFactor
        )
    }

    private fun readAppFilterParser(
        parser: XmlPullParser,
        componentMap: MutableMap<String, String>,
        packageMap: MutableMap<String, String>,
        calendarMap: MutableMap<String, String>,
        iconBacks: MutableList<String>,
        iconMasks: MutableList<String>,
        iconUpons: MutableList<String>,
        initialScale: Float
    ): Float {
        var scale = initialScale
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name?.lowercase()) {
                    "item" -> {
                        val component = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            registerComponentMapping(component, drawable, componentMap, packageMap)
                        }
                    }
                    "calendar" -> {
                        val component = parser.getAttributeValue(null, "component")
                        val prefix = parser.getAttributeValue(null, "prefix")
                        if (!component.isNullOrBlank() && !prefix.isNullOrBlank()) {
                            registerComponentMapping(component, prefix, calendarMap, calendarMap)
                        }
                    }
                    "iconback" -> collectImageAttributes(parser, iconBacks)
                    "iconmask" -> collectImageAttributes(parser, iconMasks)
                    "iconupon" -> collectImageAttributes(parser, iconUpons)
                    "scale" -> {
                        parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let { f ->
                            if (f in 0.35f..1.25f) scale = f
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return scale
    }

    private fun collectImageAttributes(parser: XmlPullParser, out: MutableList<String>) {
        for (i in 0 until parser.attributeCount) {
            val value = parser.getAttributeValue(i)?.trim().orEmpty()
            if (value.isNotEmpty() && !value.equals("none", ignoreCase = true)) {
                out.add(value)
            }
        }
    }

    private fun registerComponentMapping(
        rawComponent: String,
        value: String,
        componentMap: MutableMap<String, String>,
        packageMap: MutableMap<String, String>
    ) {
        val inner = rawComponent.trim()
            .removePrefix("ComponentInfo{")
            .removeSuffix("}")
            .trim()
        val slashIdx = inner.indexOf('/')
        if (slashIdx > 0 && slashIdx < inner.lastIndex) {
            val pkg = inner.substring(0, slashIdx).trim()
            val cls = inner.substring(slashIdx + 1).trim()
            val normKey = normalizeComponentKey(pkg, cls)
            componentMap[normKey] = value
            packageMap.putIfAbsent(pkg.lowercase(), value)
        } else if (inner.isNotBlank()) {
            componentMap[inner.lowercase()] = value
        }
    }

    private fun normalizeComponentKey(packageName: String, activityName: String): String {
        val pkg = packageName.trim()
        val cls = activityName.trim()
        val fullCls = when {
            cls.startsWith(".") -> "$pkg$cls"
            !cls.contains('.') -> "$pkg.$cls"
            else -> cls
        }
        return "${pkg.lowercase()}/${fullCls.lowercase()}"
    }
}
