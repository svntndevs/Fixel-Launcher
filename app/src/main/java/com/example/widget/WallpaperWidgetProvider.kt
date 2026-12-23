package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import android.widget.Toast
import com.example.MainActivity
import com.example.R
import com.example.data.LauncherPreferencesRepository
import com.example.data.WallpaperFolderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WallpaperWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllInstances(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SHUFFLE_WALLPAPER) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = LauncherPreferencesRepository(context.applicationContext)
                    val snapshot = repo.readCurrentSettingsSnapshot()
                    if (snapshot.wallpaperFolderTreeUri.isNullOrBlank() ||
                        snapshot.wallpaperFolderImageUris.isEmpty()
                    ) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.wallpaper_widget_setup_prompt),
                                Toast.LENGTH_SHORT
                            ).show()
                            openWallpaperSettings(context)
                        }
                    } else {
                        val outcome = repo.performRandomWallpaperRotation(rescanFolder = false)
                        updateAllInstances(context)
                        withContext(Dispatchers.Main) {
                            if (!outcome.success) {
                                Toast.makeText(
                                    context,
                                    outcome.errorMessage ?: "Select a wallpaper folder",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (!outcome.permissionValid) {
                                    openWallpaperSettings(context)
                                }
                            }
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_SHUFFLE_WALLPAPER = "com.example.widget.ACTION_SHUFFLE_WALLPAPER"
        const val EXTRA_OPEN_WALLPAPERS = "com.example.extra.OPEN_WALLPAPERS"

        fun requestWidgetUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, WallpaperWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateAllInstances(context, manager, ids)
            }
        }

        private suspend fun updateAllInstances(
            context: Context,
            manager: AppWidgetManager = AppWidgetManager.getInstance(context),
            ids: IntArray = manager.getAppWidgetIds(
                ComponentName(context, WallpaperWidgetProvider::class.java)
            )
        ) {
            if (ids.isEmpty()) return

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

            val tapIntent = Intent(context, WallpaperWidgetProvider::class.java).apply {
                action = ACTION_SHUFFLE_WALLPAPER
            }
            val tapPendingIntent = PendingIntent.getBroadcast(context, 401, tapIntent, flags)

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.wallpaper_appwidget).apply {
                    setImageViewResource(R.id.widget_wallpaper_action_icon, R.drawable.ic_wallpaper_changer_tile)
                    setOnClickPendingIntent(R.id.widget_wallpaper_root, tapPendingIntent)
                    setOnClickPendingIntent(R.id.widget_wallpaper_action_icon, tapPendingIntent)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun openWallpaperSettings(context: Context) {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_OPEN_WALLPAPERS, true)
            }
            context.startActivity(intent)
        }
    }
}
