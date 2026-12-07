package com.ambient.weatherlauncher.service

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import com.ambient.weatherlauncher.MainActivity

/**
 * Pure state machine deciding whether unlocking the screen should restore Ambient Weather
 * Launcher (specifically guarding against Samsung One UI tablets dropping the user onto
 * One UI Home after unlock until they swipe up).
 */
internal class HomeUnlockGuardState(
    private val pauseGraceWindowMs: Long = 1_500L,
    private val externalLaunchSuppressMs: Long = 2_000L
) {
    var isHomeResumed: Boolean = false
        private set
    var lockedWhileOnHome: Boolean = false
        private set

    private var lastHomePausedAtMs: Long = Long.MIN_VALUE
    private var lastExternalAppLaunchAtMs: Long = Long.MIN_VALUE

    fun onHomeResumed() {
        isHomeResumed = true
        lockedWhileOnHome = false
    }

    fun onHomePaused(nowMs: Long, isScreenInteractive: Boolean) {
        isHomeResumed = false
        lastHomePausedAtMs = nowMs
        if (!isScreenInteractive && !wasRecentExternalLaunch(nowMs)) {
            lockedWhileOnHome = true
        }
    }

    fun onExternalAppLaunched(nowMs: Long) {
        lastExternalAppLaunchAtMs = nowMs
        lockedWhileOnHome = false
    }

    fun onScreenOff(nowMs: Long) {
        if (wasRecentExternalLaunch(nowMs)) {
            lockedWhileOnHome = false
            return
        }
        val recentlyPaused = lastHomePausedAtMs != Long.MIN_VALUE &&
            (nowMs - lastHomePausedAtMs) in 0L..pauseGraceWindowMs
        if (isHomeResumed || recentlyPaused) {
            lockedWhileOnHome = true
        }
    }

    /**
     * Returns true if a post-unlock check should be scheduled to restore Home.
     * Consumes the [lockedWhileOnHome] flag so it never triggers repeatedly.
     */
    fun consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld: Boolean): Boolean {
        val shouldRestore = lockedWhileOnHome && isDefaultHomeRoleHeld && !isHomeResumed
        lockedWhileOnHome = false
        return shouldRestore
    }

    fun shouldRestoreHomeAfterDelay(isDefaultHomeRoleHeld: Boolean): Boolean {
        return isDefaultHomeRoleHeld && !isHomeResumed
    }

    private fun wasRecentExternalLaunch(nowMs: Long): Boolean {
        return lastExternalAppLaunchAtMs != Long.MIN_VALUE &&
            (nowMs - lastExternalAppLaunchAtMs) in 0L..externalLaunchSuppressMs
    }
}

/**
 * Listens for screen lock (`ACTION_SCREEN_OFF`) and unlock (`ACTION_USER_PRESENT`) broadcasts
 * to recover from Samsung One UI falling back to `com.sec.android.app.launcher` after unlock
 * even when Ambient Weather Launcher is the default Home app.
 *
 * Only restores Home when the user actually locked the device while on Ambient Weather
 * Launcher, so locking inside another app (e.g. Chrome or YouTube) always stays in that app.
 */
class HomeUnlockGuard(private val appContext: Context) {

    private val state = HomeUnlockGuardState()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingRestoreRunnable: Runnable? = null
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    cancelPendingRestore()
                    state.onScreenOff(SystemClock.elapsedRealtime())
                }

                Intent.ACTION_USER_PRESENT -> {
                    if (state.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld())) {
                        scheduleRestoreCheck()
                    }
                }
            }
        }
    }

    fun register() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(receiver, filter)
        }
        registered = true
    }

    fun onHomeResumed() {
        cancelPendingRestore()
        state.onHomeResumed()
    }

    fun onHomePaused() {
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val interactive = powerManager?.isInteractive ?: true
        state.onHomePaused(
            nowMs = SystemClock.elapsedRealtime(),
            isScreenInteractive = interactive
        )
    }

    fun onExternalAppLaunched() {
        cancelPendingRestore()
        state.onExternalAppLaunched(SystemClock.elapsedRealtime())
    }

    private fun scheduleRestoreCheck() {
        cancelPendingRestore()
        val runnable = Runnable {
            pendingRestoreRunnable = null
            if (state.shouldRestoreHomeAfterDelay(isDefaultHomeRoleHeld())) {
                launchAmbientHome()
            }
        }
        pendingRestoreRunnable = runnable
        mainHandler.postDelayed(runnable, POST_UNLOCK_SETTLE_DELAY_MS)
    }

    private fun cancelPendingRestore() {
        pendingRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRestoreRunnable = null
    }

    private fun isDefaultHomeRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = appContext.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = appContext.packageManager.resolveActivity(homeIntent, 0)
        return resolved?.activityInfo?.packageName == appContext.packageName
    }

    private fun launchAmbientHome() {
        val homeIntent = Intent(appContext, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
        }
        runCatching {
            appContext.startActivity(homeIntent)
        }
    }

    companion object {
        private const val POST_UNLOCK_SETTLE_DELAY_MS = 180L
    }
}
