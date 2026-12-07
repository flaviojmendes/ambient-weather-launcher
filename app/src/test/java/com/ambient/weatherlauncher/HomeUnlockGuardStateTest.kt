package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.service.HomeUnlockGuardState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUnlockGuardStateTest {

    @Test
    fun restoresHomeWhenLockedOnHomeAndUnlockLandsOnSystemLauncher() {
        val guard = HomeUnlockGuardState()
        guard.onHomeResumed()
        guard.onHomePaused(nowMs = 1_000L, isScreenInteractive = false)
        guard.onScreenOff(nowMs = 1_040L)

        assertTrue(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = true))
        assertTrue(guard.shouldRestoreHomeAfterDelay(isDefaultHomeRoleHeld = true))
        // Flag is consumed so a second unlock signal without locking on Home won't re-trigger
        assertFalse(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = true))
    }

    @Test
    fun doesNotRestoreWhenHomeAlreadyResumedNormallyOnUnlock() {
        val guard = HomeUnlockGuardState()
        guard.onHomeResumed()
        guard.onHomePaused(nowMs = 2_000L, isScreenInteractive = false)
        guard.onScreenOff(nowMs = 2_050L)

        // Normal Android behavior: Home resumes immediately upon unlock
        guard.onHomeResumed()
        assertFalse(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = true))
        assertFalse(guard.shouldRestoreHomeAfterDelay(isDefaultHomeRoleHeld = true))
    }

    @Test
    fun doesNotInterruptOtherAppWhenLockedInsideThatApp() {
        val guard = HomeUnlockGuardState()
        guard.onHomeResumed()
        guard.onExternalAppLaunched(nowMs = 3_000L)
        guard.onHomePaused(nowMs = 3_080L, isScreenInteractive = true)
        guard.onScreenOff(nowMs = 3_500L)

        assertFalse(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = true))
    }

    @Test
    fun doesNotInterruptOtherAppEvenLongAfterOpeningIt() {
        val guard = HomeUnlockGuardState()
        guard.onHomeResumed()
        guard.onHomePaused(nowMs = 1_000L, isScreenInteractive = true)
        guard.onScreenOff(nowMs = 15_000L)

        assertFalse(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = true))
    }

    @Test
    fun doesNotRestoreWhenAppIsNotDefaultHomeLauncher() {
        val guard = HomeUnlockGuardState()
        guard.onHomeResumed()
        guard.onHomePaused(nowMs = 5_000L, isScreenInteractive = false)
        guard.onScreenOff(nowMs = 5_020L)

        assertFalse(guard.consumeShouldVerifyHomeOnUnlock(isDefaultHomeRoleHeld = false))
    }
}
