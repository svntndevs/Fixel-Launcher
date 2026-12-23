package com.example.data

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WallpaperRotationScheduler {

    const val UNIQUE_WORK_NAME = "fixel_wallpaper_auto_rotate"

    fun syncSchedule(
        context: Context,
        enabled: Boolean,
        intervalHours: Int,
        hasFolderImages: Boolean
    ) {
        syncSchedule(
            workManager = WorkManager.getInstance(context),
            enabled = enabled,
            intervalHours = intervalHours,
            hasFolderImages = hasFolderImages
        )
    }

    fun syncSchedule(
        workManager: WorkManager,
        enabled: Boolean,
        intervalHours: Int,
        hasFolderImages: Boolean
    ) {
        if (!enabled || !hasFolderImages) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val normalizedHours = WallpaperRotationPlanner.normalizeIntervalHours(intervalHours)
        val request = PeriodicWorkRequestBuilder<WallpaperRotationWorker>(
            normalizedHours.toLong(),
            TimeUnit.HOURS
        )
            .addTag(UNIQUE_WORK_NAME)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
