package com.example.data

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.LruCache
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppInfo
import com.example.model.ExternalWidgetGroup
import com.example.model.ExternalWidgetProviderInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

class ExternalWidgetHostManager(private val context: Context) {

    companion object {
        const val HOST_ID = 1024
        const val REQUEST_CONFIGURE_APPWIDGET = 4091
    }

    private val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(context.applicationContext)
    }.getOrNull()

    private val packageManager: PackageManager = context.packageManager
    private val previewCache = object : LruCache<String, ImageBitmap>(120) {}

    interface WidgetDragListener {
        fun onWidgetLongPressOnly(appWidgetId: Int)
        fun onWidgetDragStart(appWidgetId: Int, winX: Float, winY: Float)
        fun onWidgetDragMove(appWidgetId: Int, winX: Float, winY: Float)
        fun onWidgetDragEnd(appWidgetId: Int, winX: Float, winY: Float)
        fun onWidgetDragCancel(appWidgetId: Int)
    }

    @Volatile
    private var dragListener: WidgetDragListener? = null

    @Volatile
    var hapticsEnabled: Boolean = true

    private val appWidgetHost: LauncherAppWidgetHost = LauncherAppWidgetHost(
        context = context.applicationContext,
        hostId = HOST_ID,
        isHapticsEnabled = { hapticsEnabled },
        onWidgetLongPressOnly = { appWidgetId -> dragListener?.onWidgetLongPressOnly(appWidgetId) },
        onWidgetDragStart = { id, x, y -> dragListener?.onWidgetDragStart(id, x, y) },
        onWidgetDragMove = { id, x, y -> dragListener?.onWidgetDragMove(id, x, y) },
        onWidgetDragEnd = { id, x, y -> dragListener?.onWidgetDragEnd(id, x, y) },
        onWidgetDragCancel = { id -> dragListener?.onWidgetDragCancel(id) }
    )

    fun setWidgetDragListener(listener: WidgetDragListener?) {
        dragListener = listener
    }

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateAppWidgetId(): Int? {
        return runCatching { appWidgetHost.allocateAppWidgetId() }.getOrNull()
    }

    fun deleteAppWidgetId(appWidgetId: Int) {
        if (appWidgetId >= 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun buildWidgetSizeOptions(widthDp: Int, heightDp: Int): Bundle {
        return Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
    }

    fun tryBindDirectly(appWidgetId: Int, provider: ComponentName, options: Bundle): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, provider, options)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName, options: Bundle): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
        }
    }

    fun launchConfigureActivity(activity: Activity, appWidgetId: Int): Boolean {
        return runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                REQUEST_CONFIGURE_APPWIDGET,
                null
            )
            true
        }.getOrDefault(false)
    }

    fun getProviderInfo(providerPackage: String, providerClass: String): AppWidgetProviderInfo? {
        val manager = appWidgetManager ?: return null
        val providers = runCatching {
            manager.getInstalledProvidersForProfile(Process.myUserHandle())
        }.getOrNull() ?: return null
        return providers.firstOrNull {
            it.provider.packageName == providerPackage && it.provider.className == providerClass
        }
    }

    fun isWidgetBound(appWidgetId: Int): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching { manager.getAppWidgetInfo(appWidgetId) != null }.getOrDefault(false)
    }

    fun createHostView(
        viewContext: Context,
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        widthDp: Int,
        heightDp: Int
    ): AppWidgetHostView? {
        val manager = appWidgetManager ?: return null
        val info = runCatching { manager.getAppWidgetInfo(appWidgetId) }.getOrNull()
            ?: getProviderInfo(providerPackage, providerClass)
            ?: return null

        return runCatching {
            val hostView = appWidgetHost.createView(viewContext, appWidgetId, info)
            hostView.setAppWidget(appWidgetId, info)
            hostView.setPadding(0, 0, 0, 0)
            updateHostViewSize(hostView, widthDp, heightDp)
            hostView
        }.getOrNull()
    }

    fun updateHostViewSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        val w = widthDp.coerceAtLeast(32)
        val h = heightDp.coerceAtLeast(32)
        val options = buildWidgetSizeOptions(w, h)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    options,
                    listOf(SizeF(w.toFloat(), h.toFloat()))
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(options, w, h, w, h)
            }
        }
    }

    suspend fun loadInstalledWidgetGroups(
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int
    ): List<ExternalWidgetGroup> = withContext(Dispatchers.IO) {
        val manager = appWidgetManager ?: return@withContext emptyList()
        val providers = runCatching {
            manager.getInstalledProvidersForProfile(Process.myUserHandle())
        }.getOrElse { emptyList() }

        val appLabelByPackage = installedApps
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.first().label }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val selfPkg = context.packageName

        providers
            .asSequence()
            .filter { it.provider != null && it.provider.packageName != selfPkg }
            .map { info ->
                val pkg = info.provider.packageName
                val appLabel = appLabelByPackage[pkg] ?: resolveAppLabel(pkg)
                val widgetLabel = runCatching { info.loadLabel(packageManager) }.getOrNull()
                    ?.trim()?.ifEmpty { null } ?: info.provider.shortClassName.substringAfterLast('.')
                val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { info.loadDescription(context)?.toString()?.trim() }.getOrNull().orEmpty()
                } else {
                    ""
                }

                val minWidthDp = (info.minWidth / density).roundToInt().coerceAtLeast(40)
                val minHeightDp = (info.minHeight / density).roundToInt().coerceAtLeast(40)

                val (spanCols, spanRows) = computeGridSpans(
                    info = info,
                    minWidthDp = minWidthDp,
                    minHeightDp = minHeightDp,
                    gridCols = gridCols,
                    gridRows = gridRows
                )

                val optionalAndReconfigurable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0 &&
                    (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0

                val reconfigurable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0 &&
                    info.configure != null

                ExternalWidgetProviderInfo(
                    providerPackage = pkg,
                    providerClass = info.provider.className,
                    appLabel = appLabel,
                    widgetLabel = widgetLabel,
                    description = desc,
                    spanCols = spanCols,
                    spanRows = spanRows,
                    minWidthDp = minWidthDp,
                    minHeightDp = minHeightDp,
                    needsConfigure = info.configure != null && !optionalAndReconfigurable,
                    reconfigurable = reconfigurable
                )
            }
            .groupBy { it.providerPackage }
            .map { (pkg, widgets) ->
                val sortedWidgets = widgets.sortedBy { it.widgetLabel.lowercase() }
                ExternalWidgetGroup(
                    packageName = pkg,
                    appLabel = sortedWidgets.firstOrNull()?.appLabel ?: pkg,
                    widgets = sortedWidgets
                )
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    suspend fun loadWidgetPreview(
        providerPackage: String,
        providerClass: String,
        maxWidthPx: Int = 420,
        maxHeightPx: Int = 240
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "$providerPackage/$providerClass"
        previewCache.get(key)?.let { return@withContext it }

        val info = getProviderInfo(providerPackage, providerClass) ?: return@withContext null
        val drawable: Drawable? = runCatching {
            info.loadPreviewImage(context, DisplayMetrics.DENSITY_DEFAULT)
        }.getOrNull() ?: runCatching {
            info.loadIcon(context, DisplayMetrics.DENSITY_DEFAULT)
        }.getOrNull() ?: runCatching {
            packageManager.getApplicationIcon(providerPackage)
        }.getOrNull()

        drawable ?: return@withContext null

        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
        val scale = minOf(
            maxWidthPx.toFloat() / intrinsicW.toFloat(),
            maxHeightPx.toFloat() / intrinsicH.toFloat(),
            2.0f
        ).coerceAtLeast(0.25f)

        val targetW = (intrinsicW * scale).roundToInt().coerceIn(64, maxWidthPx)
        val targetH = (intrinsicH * scale).roundToInt().coerceIn(64, maxHeightPx)

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetW, targetH)
        drawable.draw(canvas)

        bitmap.asImageBitmap().also { previewCache.put(key, it) }
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName)
    }

    private fun computeGridSpans(
        info: AppWidgetProviderInfo,
        minWidthDp: Int,
        minHeightDp: Int,
        gridCols: Int,
        gridRows: Int
    ): Pair<Int, Int> {
        val safeCols = gridCols.coerceAtLeast(1)
        val safeRows = gridRows.coerceAtLeast(1)
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val screenWidthDp = (dm.widthPixels / density).coerceAtLeast(320f)
        val screenHeightDp = (dm.heightPixels / density).coerceAtLeast(560f)
        val usableWidthDp = (screenWidthDp - 28f).coerceAtLeast(240f)
        val usableHeightDp = (screenHeightDp - 240f).coerceAtLeast(360f)
        val cellWidthDp = usableWidthDp / safeCols
        val cellHeightDp = usableHeightDp / safeRows

        val fitCols = if (minWidthDp > 0) {
            kotlin.math.ceil(minWidthDp / cellWidthDp).toInt().coerceIn(1, safeCols)
        } else {
            1
        }
        val fitRows = if (minHeightDp > 0) {
            kotlin.math.ceil(minHeightDp / cellHeightDp).toInt().coerceIn(1, safeRows)
        } else {
            1
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            info.targetCellWidth > 0 &&
            info.targetCellHeight > 0
        ) {
            return maxOf(info.targetCellWidth, fitCols).coerceIn(1, safeCols) to
                maxOf(info.targetCellHeight, fitRows).coerceIn(1, safeRows)
        }
        return fitCols to fitRows
    }

    private class LauncherAppWidgetHost(
        context: Context,
        hostId: Int,
        private val isHapticsEnabled: () -> Boolean,
        private val onWidgetLongPressOnly: (Int) -> Unit,
        private val onWidgetDragStart: (Int, Float, Float) -> Unit,
        private val onWidgetDragMove: (Int, Float, Float) -> Unit,
        private val onWidgetDragEnd: (Int, Float, Float) -> Unit,
        private val onWidgetDragCancel: (Int) -> Unit
    ) : AppWidgetHost(context, hostId) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return LauncherAppWidgetHostView(
                context = context,
                widgetId = appWidgetId,
                isHapticsEnabled = isHapticsEnabled,
                onLongPressOnly = { onWidgetLongPressOnly(appWidgetId) },
                onDragStart = { x, y -> onWidgetDragStart(appWidgetId, x, y) },
                onDragMove = { x, y -> onWidgetDragMove(appWidgetId, x, y) },
                onDragEnd = { x, y -> onWidgetDragEnd(appWidgetId, x, y) },
                onDragCancel = { onWidgetDragCancel(appWidgetId) }
            )
        }
    }
}

private class LauncherAppWidgetHostView(
    context: Context,
    private val widgetId: Int,
    private val isHapticsEnabled: () -> Boolean,
    private val onLongPressOnly: () -> Unit,
    private val onDragStart: (Float, Float) -> Unit,
    private val onDragMove: (Float, Float) -> Unit,
    private val onDragEnd: (Float, Float) -> Unit,
    private val onDragCancel: () -> Unit
) : AppWidgetHostView(context) {

    private var hasPerformedLongPress = false
    private var hasOpenedHoldMenu = false
    private var hasDragged = false
    private var isTrackingTouch = false
    private var downRawX = 0f
    private var downRawY = 0f
    private val windowLocation = IntArray(2)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val dragStartSlop = maxOf(touchSlop, 8f * resources.displayMetrics.density)
    private val dragReadyTimeout = com.example.ui.components.FixelGestureTimings.WIDGET_HOLD_TO_DRAG_READY_MS
    private val optionMenuTimeout = com.example.ui.components.FixelGestureTimings.WIDGET_HOLD_TO_MENU_MS

    init {
        clipChildren = false
        clipToPadding = true
    }

    private fun toWindowCoords(ev: MotionEvent): Pair<Float, Float> {
        val root = rootView
        if (root != null) {
            root.getLocationOnScreen(windowLocation)
            return (ev.rawX - windowLocation[0]) to (ev.rawY - windowLocation[1])
        }
        getLocationInWindow(windowLocation)
        return (windowLocation[0] + ev.x) to (windowLocation[1] + ev.y)
    }

    private fun cancelChildTouches() {
        val now = SystemClock.uptimeMillis()
        val cancelEvent = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        super.dispatchTouchEvent(cancelEvent)
        cancelEvent.recycle()
    }

    private fun triggerWidgetHaptic() {
        if (com.example.ui.components.HapticPolicy.shouldTrigger(
                event = com.example.ui.components.FixelHapticEvent.LONG_PRESS_WIDGET,
                appHapticsEnabled = isHapticsEnabled(),
                systemTouchFeedbackEnabled = com.example.ui.components.isSystemTouchFeedbackEnabled(context)
            )
        ) {
            com.example.ui.components.performShortLongPressVibrate(context, this)
        }
    }

    private val longPressRunnable = Runnable {
        if (isTrackingTouch && !hasPerformedLongPress && parent != null) {
            hasPerformedLongPress = true
            hasDragged = false
            parent?.requestDisallowInterceptTouchEvent(true)
            cancelChildTouches()
        }
    }

    private val optionMenuRunnable = Runnable {
        if (isTrackingTouch && !hasDragged && !hasOpenedHoldMenu && parent != null) {
            if (!hasPerformedLongPress) {
                hasPerformedLongPress = true
                parent?.requestDisallowInterceptTouchEvent(true)
                cancelChildTouches()
            }
            hasOpenedHoldMenu = true
            isTrackingTouch = false
            triggerWidgetHaptic()
            onLongPressOnly()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                removeCallbacks(longPressRunnable)
                removeCallbacks(optionMenuRunnable)
                isTrackingTouch = true
                hasPerformedLongPress = false
                hasOpenedHoldMenu = false
                hasDragged = false
                downRawX = ev.rawX
                downRawY = ev.rawY
                postDelayed(longPressRunnable, dragReadyTimeout)
                postDelayed(optionMenuRunnable, optionMenuTimeout)
                return super.dispatchTouchEvent(ev)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (!hasPerformedLongPress && !hasOpenedHoldMenu) {
                    removeCallbacks(longPressRunnable)
                    removeCallbacks(optionMenuRunnable)
                    isTrackingTouch = false
                }
                return if (hasPerformedLongPress || hasOpenedHoldMenu) true else super.dispatchTouchEvent(ev)
            }
            MotionEvent.ACTION_MOVE -> {
                if (hasOpenedHoldMenu) {
                    return true
                }
                val dist = hypot(ev.rawX - downRawX, ev.rawY - downRawY)
                if (!hasPerformedLongPress) {
                    if (isTrackingTouch && dist > touchSlop) {
                        removeCallbacks(longPressRunnable)
                        removeCallbacks(optionMenuRunnable)
                        isTrackingTouch = false
                    }
                    return super.dispatchTouchEvent(ev)
                }
                val (winX, winY) = toWindowCoords(ev)
                if (!hasDragged && dist >= dragStartSlop) {
                    removeCallbacks(optionMenuRunnable)
                    hasDragged = true
                    triggerWidgetHaptic()
                    onDragStart(winX, winY)
                } else if (hasDragged) {
                    onDragMove(winX, winY)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                removeCallbacks(optionMenuRunnable)
                val wasLongPress = hasPerformedLongPress
                val wasOpenedMenu = hasOpenedHoldMenu
                val wasDragged = hasDragged
                isTrackingTouch = false
                hasPerformedLongPress = false
                hasOpenedHoldMenu = false
                hasDragged = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (wasLongPress || wasOpenedMenu) {
                    if (wasDragged && !wasOpenedMenu) {
                        val (winX, winY) = toWindowCoords(ev)
                        onDragEnd(winX, winY)
                    }
                    return true
                }
                return super.dispatchTouchEvent(ev)
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                removeCallbacks(optionMenuRunnable)
                val wasLongPress = hasPerformedLongPress
                val wasOpenedMenu = hasOpenedHoldMenu
                val wasDragged = hasDragged
                isTrackingTouch = false
                hasPerformedLongPress = false
                hasOpenedHoldMenu = false
                hasDragged = false
                parent?.requestDisallowInterceptTouchEvent(false)
                if (wasLongPress || wasOpenedMenu) {
                    if (wasDragged && !wasOpenedMenu && isAttachedToWindow) {
                        onDragCancel()
                    }
                    return true
                }
                return super.dispatchTouchEvent(ev)
            }
            else -> {
                return if (hasPerformedLongPress || hasOpenedHoldMenu) true else super.dispatchTouchEvent(ev)
            }
        }
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        if (!hasPerformedLongPress && !hasOpenedHoldMenu) {
            removeCallbacks(longPressRunnable)
            removeCallbacks(optionMenuRunnable)
            isTrackingTouch = false
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        removeCallbacks(optionMenuRunnable)
        isTrackingTouch = false
        hasPerformedLongPress = false
        hasOpenedHoldMenu = false
        hasDragged = false
        super.onDetachedFromWindow()
    }
}
