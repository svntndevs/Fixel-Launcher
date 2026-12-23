package com.example.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.widget.WallpaperWidgetProvider

class WallpaperRotationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = LauncherPreferencesRepository(applicationContext)
        val outcome = repo.performRandomWallpaperRotation(rescanFolder = true)
        if (!outcome.permissionValid) {
            WallpaperRotationScheduler.cancel(applicationContext)
        }
        WallpaperWidgetProvider.requestWidgetUpdate(applicationContext)
        return Result.success()
    }
}
