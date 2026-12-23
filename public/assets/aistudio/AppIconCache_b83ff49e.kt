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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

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

    suspend fun loadAppIcon(
        componentKey: String,
        packageName: String,
        activityName: String,
        sizePx: Int = 160,
        iconPackId: String = BuiltInIconPack.SYSTEM.id,
        monochromeForThemed: Boolean = false
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val isBuiltInPack = iconPackId.startsWith("builtin:") || iconPackId in BUILT_IN_ICON_PACK_IDS
        val normalizedPackId = if (isBuiltInPack) "system" else iconPackId
        val key = "$componentKey|$sizePx|$normalizedPackId|$monochromeForThemed"
        cache.get(key)?.let { return@withContext it }

        val externalResult = if (!isBuiltInPack) {
            loadFromExternalIconPack(
                packPackage = iconPackId,
                packageName = packageName,
                activityName = activityName
            )
        } else {
            null
        }

        val customPackDrawable = externalResult?.first
        val packStyleFallback = externalResult?.second

        val baseDrawable: Drawable = customPackDrawable ?: runCatching {
            packageManager.getActivityIcon(ComponentName(packageName, activityName))
        }.getOrElse {
            runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
        }

        val bitmap = when {
            monochromeForThemed -> renderPixelMonochromeBitmap(baseDrawable, sizePx)
            customPackDrawable != null -> renderStandardBitmap(baseDrawable, sizePx, isCustomPack = true)
            packStyleFallback != null -> renderPackMaskedFallback(
                appDrawable = baseDrawable,
                sizePx = sizePx,
                packPackage = iconPackId,
                pack = packStyleFallback,
                seedKey = packageName
            )
            else -> renderStandardBitmap(baseDrawable, sizePx, isCustomPack = false)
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

    private fun renderStandardBitmap(
        drawable: Drawable,
        sizePx: Int,
        isCustomPack: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (!isCustomPack && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val inset = (-sizePx * 0.14f).toInt()
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        } else {
            drawable.setBounds(0, 0, sizePx, sizePx)
        }
        drawable.draw(canvas)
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

    private fun renderPixelMonochromeBitmap(
        drawable: Drawable,
        sizePx: Int
    ): Bitmap {
        val targetBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val targetCanvas = Canvas(targetBitmap)

        // 1. Prefer native Android 13+ monochrome adaptive layer when app provides it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val inset = (-sizePx * 0.12f).toInt()
                mono.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                mono.draw(targetCanvas)
                normalizeToWhiteMask(targetBitmap, invertBrightToTransparent = false)
                return targetBitmap
            }
        }

        // 2. Fall back to AdaptiveIconDrawable foreground layer (clean transparent edges)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val fg = drawable.foreground
            if (fg != null) {
                val inset = (-sizePx * 0.12f).toInt()
                fg.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                fg.draw(targetCanvas)
                if (hasMeaningfulTransparency(targetBitmap)) {
                    normalizeToWhiteMask(targetBitmap, invertBrightToTransparent = false)
                    return targetBitmap
                }
                targetBitmap.eraseColor(Color.TRANSPARENT)
            }
        }

        // 3. Extract silhouette from full icon via dominant-edge-color distance
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(targetCanvas)
        extractContrastMaskInPlace(targetBitmap)
        return targetBitmap
    }

    private fun hasMeaningfulTransparency(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var transparentCount = 0
        var opaqueCount = 0
        for (p in pixels) {
            val a = Color.alpha(p)
            if (a < 24) transparentCount++ else if (a > 200) opaqueCount++
        }
        val total = pixels.size.coerceAtLeast(1)
        return transparentCount > total * 0.18f && opaqueCount > total * 0.04f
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

    private fun extractContrastMaskInPlace(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val bgSample = sampleDominantCenterEdgeColor(pixels, w, h)
        val bgR = Color.red(bgSample)
        val bgG = Color.green(bgSample)
        val bgB = Color.blue(bgSample)
        val bgAlpha = Color.alpha(bgSample)

        val transparentBackground = bgAlpha < 32
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = Color.alpha(p)
            if (a < 20) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            if (transparentBackground) {
                pixels[i] = Color.argb(a, 255, 255, 255)
            } else {
                val dist = abs(Color.red(p) - bgR) + abs(Color.green(p) - bgG) + abs(Color.blue(p) - bgB)
                val maskAlpha = when {
                    dist < 42 -> 0
                    dist < 110 -> ((dist - 42) * 255 / 68).coerceIn(0, 255)
                    else -> a
                }
                pixels[i] = Color.argb(maskAlpha, 255, 255, 255)
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun sampleDominantCenterEdgeColor(pixels: IntArray, w: Int, h: Int): Int {
        val coords = listOf(
            (w * 0.15f).toInt() to (h * 0.15f).toInt(),
            (w * 0.85f).toInt() to (h * 0.15f).toInt(),
            (w * 0.15f).toInt() to (h * 0.85f).toInt(),
            (w * 0.85f).toInt() to (h * 0.85f).toInt(),
            (w * 0.50f).toInt() to (h * 0.14f).toInt()
        )
        for ((x, y) in coords) {
            val idx = (y.coerceIn(0, h - 1)) * w + x.coerceIn(0, w - 1)
            val c = pixels[idx]
            if (Color.alpha(c) > 200) return c
        }
        return Color.TRANSPARENT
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
