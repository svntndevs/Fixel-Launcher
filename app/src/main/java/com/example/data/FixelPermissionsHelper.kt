package com.example.data

import android.Manifest
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.receiver.FixelDeviceAdminReceiver
import com.example.service.FixelScreenLockAccessibilityService

data class FixelPermissionStatusSnapshot(
    val isDefaultLauncher: Boolean = false,
    val notificationsGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val installedAppsPermissionSupported: Boolean = false,
    val installedAppsGranted: Boolean = true,
    val accessibilityLockEnabled: Boolean = false,
    val deviceAdminEnabled: Boolean = false,
    val canWriteSystemSettings: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val isHyperOsDevice: Boolean = false,
    val calendarGranted: Boolean = false,
    val locationGranted: Boolean = false
) {
    val essentialReadyCount: Int
        get() = listOf(
            isDefaultLauncher,
            notificationsGranted,
            ignoringBatteryOptimizations,
            if (installedAppsPermissionSupported) installedAppsGranted else true
        ).count { it }

    val essentialTotalCount: Int = 4
}

object FixelPermissionsHelper {
    const val PERMISSION_GET_INSTALLED_APPS = "com.android.permission.GET_INSTALLED_APPS"
    private const val PREFS_SLEEP_RESTORE = "fixel_sleep_timeout_restore"
    private const val KEY_SAVED_TIMEOUT_MS = "saved_timeout_ms"

    fun readStatusSnapshot(context: Context): FixelPermissionStatusSnapshot {
        val appRepository = AppRepository(context)
        val isDefault = runCatching { appRepository.isDefaultLauncher() }.getOrDefault(false)

        val runtimeNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val notificationsEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true }
                .getOrDefault(false)
        } else {
            true
        }

        val installedAppsSupported = runCatching {
            context.packageManager.getPermissionInfo(PERMISSION_GET_INSTALLED_APPS, 0)
        }.isSuccess
        val installedAppsGranted = if (installedAppsSupported) {
            ContextCompat.checkSelfPermission(
                context,
                PERMISSION_GET_INSTALLED_APPS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val accessibilityEnabled = runCatching {
            FixelScreenLockAccessibilityService.isServiceEnabled(context)
        }.getOrDefault(false)

        val deviceAdminActive = isDeviceAdminEnabled(context)

        val writeSettingsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        } else {
            true
        }

        val usageGranted = hasUsageStatsPermission(context)
        val hyperOsDevice = isXiaomiOrHyperOs()

        val calendarGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        val locationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        return FixelPermissionStatusSnapshot(
            isDefaultLauncher = isDefault,
            notificationsGranted = runtimeNotificationsGranted && notificationsEnabled,
            ignoringBatteryOptimizations = batteryUnrestricted,
            installedAppsPermissionSupported = installedAppsSupported,
            installedAppsGranted = installedAppsGranted,
            accessibilityLockEnabled = accessibilityEnabled,
            deviceAdminEnabled = deviceAdminActive,
            canWriteSystemSettings = writeSettingsGranted,
            usageAccessGranted = usageGranted,
            isHyperOsDevice = hyperOsDevice,
            calendarGranted = calendarGranted,
            locationGranted = locationGranted
        )
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
        }.getOrDefault(AppOpsManager.MODE_ERRORED)
        if (mode == AppOpsManager.MODE_ALLOWED) return true
        if (mode != AppOpsManager.MODE_DEFAULT) return false
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@runCatching false
            val end = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 86_400_000L, end)
            !stats.isNullOrEmpty()
        }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context) {
        val targeted = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(targeted) }.isSuccess) return

        val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(general) }.isSuccess) return
        openAppDetailsSettings(context)
    }

    fun isXiaomiOrHyperOs(): Boolean {
        val brand = Build.BRAND.orEmpty().lowercase()
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        if (brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") ||
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco")
        ) {
            return true
        }
        return runCatching {
            val sysProps = Class.forName("android.os.SystemProperties")
            val getProp = sysProps.getMethod("get", String::class.java, String::class.java)
            val miuiVersion = (getProp.invoke(null, "ro.miui.ui.version.name", "") as? String).orEmpty()
            val hyperOsVersion = (getProp.invoke(null, "ro.mi.os.version.name", "") as? String).orEmpty()
            miuiVersion.isNotBlank() || hyperOsVersion.isNotBlank()
        }.getOrDefault(false)
    }

    fun openSystemNavigationSettings(context: Context) {
        val candidates = listOf(
            Intent().apply {
                setClassName(
                    "com.android.settings",
                    "com.android.settings.Settings\$NavigationBarSettingsActivity"
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent("com.miui.home.settings.ACTION_HOME_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openAppDetailsSettings(context)
    }

    fun isDeviceAdminEnabled(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return runCatching {
            dpm.isAdminActive(FixelDeviceAdminReceiver.componentName(context))
        }.getOrDefault(false)
    }

    fun lockScreenWithDeviceAdmin(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        val component = FixelDeviceAdminReceiver.componentName(context)
        return runCatching {
            if (dpm.isAdminActive(component)) {
                dpm.lockNow()
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun createAddDeviceAdminIntent(context: Context): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, FixelDeviceAdminReceiver.componentName(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows Fixel Launcher to turn off and lock your screen immediately when you double-tap an empty area on Home."
            )
        }
    }

    fun openDeviceAdminSettings(context: Context) {
        val securityIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(securityIntent) }.isSuccess) return
        openAppDetailsSettings(context)
    }

    fun createRequestIgnoreBatteryOptimizationsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val directIntent = createRequestIgnoreBatteryOptimizationsIntent(context).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(directIntent) }.isSuccess) return

            val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(listIntent) }.isSuccess) return
        }
        openAppDetailsSettings(context)
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
            .onFailure { openAppDetailsSettings(context) }
    }

    fun openWriteSettingsPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestDefaultHomeLauncher(
        context: Context,
        launchRoleChooser: ((Intent) -> Unit)? = null
    ) {
        val repo = AppRepository(context)
        val roleIntent = repo.createDefaultHomeRoleIntent()
        if (roleIntent != null && launchRoleChooser != null) {
            val launched = runCatching { launchRoleChooser(roleIntent) }.isSuccess
            if (launched) return
        }
        repo.openDefaultHomeSettings()
    }

    private const val SLEEP_TRIGGER_TIMEOUT_MS = 1000
    private val SLEEP_TRIGGER_FALLBACK_CANDIDATES_MS = intArrayOf(1000, 5_000, 10_000, 15_000)
    private const val SHORT_SLEEP_THRESHOLD_MS = 2_000

    fun triggerAutoSleepWithWriteSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(context)) {
            return false
        }
        return runCatching {
            val currentTimeout = runCatching {
                Settings.System.getInt(
                    context.contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT
                )
            }.getOrNull()
            val prefs = context.getSharedPreferences(PREFS_SLEEP_RESTORE, Context.MODE_PRIVATE)
            if (currentTimeout != null && currentTimeout > SHORT_SLEEP_THRESHOLD_MS) {
                val safeRestoreMs = FixelScreenLockAccessibilityService
                    .resolveOsScreenOffTimeoutMs(currentTimeout)
                    .toInt()
                prefs.edit().putInt(KEY_SAVED_TIMEOUT_MS, safeRestoreMs).apply()
            } else if (!prefs.contains(KEY_SAVED_TIMEOUT_MS)) {
                prefs.edit().putInt(KEY_SAVED_TIMEOUT_MS, 30_000).apply()
            }

            // Ensure PowerManagerService observes an actual Settings.System transition even
            // when a previous short sleep value hadn't cleared yet.
            if (currentTimeout == SLEEP_TRIGGER_TIMEOUT_MS) {
                val saved = prefs.getInt(KEY_SAVED_TIMEOUT_MS, 30_000)
                val safeRestoreMs = FixelScreenLockAccessibilityService
                    .resolveOsScreenOffTimeoutMs(saved)
                    .toInt()
                runCatching {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_OFF_TIMEOUT,
                        safeRestoreMs
                    )
                }
            }

            var applied = false
            for (candidate in SLEEP_TRIGGER_FALLBACK_CANDIDATES_MS) {
                val wrote = runCatching {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_OFF_TIMEOUT,
                        candidate
                    )
                }.getOrDefault(false)
                val readBack = runCatching {
                    Settings.System.getInt(
                        context.contentResolver,
                        Settings.System.SCREEN_OFF_TIMEOUT
                    )
                }.getOrNull()
                if (wrote && (readBack == null || readBack <= 15_000)) {
                    applied = true
                    break
                }
            }
            applied
        }.getOrDefault(false)
    }

    fun restorePendingScreenTimeoutIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_SLEEP_RESTORE, Context.MODE_PRIVATE)
        val hasSaved = prefs.contains(KEY_SAVED_TIMEOUT_MS)
        val canWrite = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        } else {
            true
        }
        val liveTimeout = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT
            )
        }.getOrNull()
        val stuckOnSleepTimeout = liveTimeout != null && liveTimeout <= SHORT_SLEEP_THRESHOLD_MS
        if (!hasSaved && !stuckOnSleepTimeout) return

        val savedTimeout = if (hasSaved) prefs.getInt(KEY_SAVED_TIMEOUT_MS, 30_000) else 30_000
        if (canWrite) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT,
                    FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(savedTimeout).toInt()
                )
            }
        }
        if (hasSaved) {
            prefs.edit().remove(KEY_SAVED_TIMEOUT_MS).apply()
        }
    }
}
