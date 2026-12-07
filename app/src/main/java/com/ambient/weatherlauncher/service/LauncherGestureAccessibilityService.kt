package com.ambient.weatherlauncher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal, privacy-safe Accessibility Service used exclusively for global launcher gestures:
 * expanding Android's notification shade via [GLOBAL_ACTION_NOTIFICATIONS] and locking the
 * screen on double-tap via [GLOBAL_ACTION_LOCK_SCREEN] (Android 9+ / API 28+).
 * It does not inspect window content or subscribe to accessibility events.
 */
class LauncherGestureAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: this service only performs global launcher gestures.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeInstance: LauncherGestureAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun expandSystemNotifications(): Boolean {
            val service = activeInstance ?: return false
            return runCatching {
                service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }.getOrDefault(false)
        }

        fun performLockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = activeInstance ?: return false
            return runCatching {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }.getOrDefault(false)
        }

        fun isServiceEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val expected = ComponentName(context, LauncherGestureAccessibilityService::class.java)
            return enabled.split(':').any { raw ->
                val component = ComponentName.unflattenFromString(raw)
                component == expected
            }
        }
    }
}
