package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Minimal, privacy-preserving AccessibilityService used exclusively to perform
 * GLOBAL_ACTION_LOCK_SCREEN when the user chooses Double-Tap -> Turn Off Display.
 */
class FixelScreenLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = WeakReference(this)
        connectedState.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        connectedState.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        connectedState.value = false
        super.onDestroy()
    }

    companion object {
        private const val DEFAULT_OS_SCREEN_OFF_TIMEOUT_MS = 30_000L
        private const val MIN_OS_SCREEN_OFF_TIMEOUT_MS = 5_000L
        private const val MAX_OS_SCREEN_OFF_TIMEOUT_MS = 600_000L

        @Volatile
        private var activeInstance: WeakReference<FixelScreenLockAccessibilityService>? = null

        private val connectedState = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = connectedState.asStateFlow()

        fun lockScreenNow(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = activeInstance?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }

        fun performBack(): Boolean {
            val service = activeInstance?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_BACK)
        }

        fun performHome(): Boolean {
            val service = activeInstance?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_HOME)
        }

        fun performRecents(): Boolean {
            val service = activeInstance?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_RECENTS)
        }

        fun isServiceEnabled(context: Context): Boolean {
            if (connectedState.value && activeInstance?.get() != null) return true
            val enabledFlag = runCatching {
                Settings.Secure.getInt(
                    context.contentResolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    0
                )
            }.getOrDefault(0)
            if (enabledFlag != 1) return false
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            }.getOrNull()
            return isAccessibilityComponentEnabled(
                enabledServicesRaw = enabledServices,
                packageName = context.packageName,
                serviceClassName = FixelScreenLockAccessibilityService::class.java.name
            )
        }

        fun isAccessibilityComponentEnabled(
            enabledServicesRaw: String?,
            packageName: String,
            serviceClassName: String = FixelScreenLockAccessibilityService::class.java.name
        ): Boolean {
            if (enabledServicesRaw.isNullOrBlank() || packageName.isBlank() || serviceClassName.isBlank()) {
                return false
            }
            val expectedFull = "$packageName/$serviceClassName"
            val shortClass = if (serviceClassName.startsWith("$packageName.")) {
                serviceClassName.removePrefix(packageName)
            } else {
                ".${serviceClassName.substringAfterLast('.')}"
            }
            val expectedShort = "$packageName/$shortClass"

            return enabledServicesRaw
                .split(':')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .any { entry ->
                    val parsed = runCatching { ComponentName.unflattenFromString(entry) }.getOrNull()
                    if (parsed != null) {
                        parsed.packageName.equals(packageName, ignoreCase = true) &&
                            (
                                parsed.className.equals(serviceClassName, ignoreCase = true) ||
                                    parsed.className.equals(shortClass, ignoreCase = true) ||
                                    parsed.className.endsWith(".${serviceClassName.substringAfterLast('.')}", ignoreCase = true)
                                )
                    } else {
                        entry.equals(expectedFull, ignoreCase = true) ||
                            entry.equals(expectedShort, ignoreCase = true)
                    }
                }
        }

        fun resolveOsScreenOffTimeoutMs(rawTimeoutMs: Int?): Long {
            val raw = rawTimeoutMs?.toLong() ?: return DEFAULT_OS_SCREEN_OFF_TIMEOUT_MS
            if (raw <= 0L) return DEFAULT_OS_SCREEN_OFF_TIMEOUT_MS
            return raw.coerceIn(MIN_OS_SCREEN_OFF_TIMEOUT_MS, MAX_OS_SCREEN_OFF_TIMEOUT_MS)
        }

        fun openAccessibilitySettings(context: Context) {
            val accessibilityIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(accessibilityIntent)
            }.onFailure {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(fallback) }
            }
        }
    }
}
