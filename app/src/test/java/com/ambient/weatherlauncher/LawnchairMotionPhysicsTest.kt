package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AppCategory
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LawnchairMotionPhysics
import com.ambient.weatherlauncher.data.model.NiagaraDrawerRow
import com.ambient.weatherlauncher.data.model.buildNiagaraDrawerRows
import com.ambient.weatherlauncher.data.model.computeAdditionalNotchTopPaddingDp
import com.ambient.weatherlauncher.data.model.computeAlphabetWaveOffsetDp
import com.ambient.weatherlauncher.data.model.computeNormalizedWorkspaceParallax
import com.ambient.weatherlauncher.data.model.computeWorkspaceDepthState
import com.ambient.weatherlauncher.data.model.mapScreenToSpringLoadedWorkspaceCoord
import com.ambient.weatherlauncher.data.model.resolveDrawerSettleTarget
import com.ambient.weatherlauncher.data.model.resolveEffectiveWallpaperCompanionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LawnchairMotionPhysicsTest {

    @Test
    fun normalizedParallax_singlePageOrDisabled_staysCentered() {
        assertEquals(0.5f, computeNormalizedWorkspaceParallax(0, 0f, 1, enableParallax = true), 0.0001f)
        assertEquals(0.5f, computeNormalizedWorkspaceParallax(0, 0.4f, 1, enableParallax = true), 0.0001f)
        assertEquals(0.5f, computeNormalizedWorkspaceParallax(1, 0.3f, 4, enableParallax = false), 0.0001f)
    }

    @Test
    fun normalizedParallax_multiPage_tracksContinuousPagerOffset() {
        assertEquals(0f, computeNormalizedWorkspaceParallax(0, 0f, 3), 0.0001f)
        assertEquals(0.25f, computeNormalizedWorkspaceParallax(0, 0.5f, 3), 0.0001f)
        assertEquals(0.5f, computeNormalizedWorkspaceParallax(1, 0f, 3), 0.0001f)
        assertEquals(0.75f, computeNormalizedWorkspaceParallax(1, 0.5f, 3), 0.0001f)
        assertEquals(1f, computeNormalizedWorkspaceParallax(2, 0f, 3), 0.0001f)
        // Clamps rubberband overscroll cleanly within 0..1
        assertEquals(0f, computeNormalizedWorkspaceParallax(0, -0.35f, 3), 0.0001f)
        assertEquals(1f, computeNormalizedWorkspaceParallax(2, 0.35f, 3), 0.0001f)
    }

    @Test
    fun depthState_interpolatesWallpaperBlurWorkspaceScaleAndDrawerReveal() {
        val resting = computeWorkspaceDepthState(drawerProgress = 0f, springLoadedProgress = 0f)
        assertEquals(1f, resting.workspaceScale, 0.0001f)
        assertEquals(1f, resting.workspaceAlpha, 0.0001f)
        assertEquals(0f, resting.wallpaperBlurDp, 0.0001f)
        assertEquals(1f, resting.drawerTranslationFraction, 0.0001f)
        assertEquals(0f, resting.drawerContentAlpha, 0.0001f)
        assertEquals(1f, resting.springLoadedPageScale, 0.0001f)

        val midDrawer = computeWorkspaceDepthState(drawerProgress = 0.5f, springLoadedProgress = 0f)
        assertTrue(midDrawer.wallpaperZoom > 0.35f)
        assertEquals(8f, midDrawer.wallpaperBlurDp, 0.01f)
        assertTrue(midDrawer.workspaceScale in 0.92f..0.98f)
        assertTrue(midDrawer.drawerContentAlpha in 0.4f..0.9f)
        assertEquals(0.5f, midDrawer.drawerTranslationFraction, 0.0001f)

        val fullDrawer = computeWorkspaceDepthState(drawerProgress = 1f, springLoadedProgress = 0f)
        assertEquals(0f, fullDrawer.drawerTranslationFraction, 0.0001f)
        assertEquals(1f, fullDrawer.drawerContentAlpha, 0.0001f)
        assertEquals(16f, fullDrawer.wallpaperBlurDp, 0.01f)
        assertEquals(0f, fullDrawer.dockAlpha, 0.0001f)
    }

    @Test
    fun depthState_dragOutFromDrawer_clearsBlurAndRevealsHomeAndDockTargets() {
        val inDrawer = computeWorkspaceDepthState(drawerProgress = 1f, dragOutToHomeProgress = 0f)
        val draggingOut = computeWorkspaceDepthState(
            drawerProgress = 1f,
            springLoadedProgress = 1f,
            dragOutToHomeProgress = 1f
        )

        assertTrue(draggingOut.wallpaperBlurDp < inDrawer.wallpaperBlurDp * 0.25f)
        assertTrue(draggingOut.workspaceAlpha > 0.85f)
        assertTrue(draggingOut.dockAlpha > 0.85f)
        assertTrue(draggingOut.drawerScrimAlpha < 0.2f)
        assertEquals(
            LawnchairMotionPhysics.SPRING_LOADED_PAGE_SCALE,
            draggingOut.springLoadedPageScale,
            0.0001f
        )
    }

    @Test
    fun drawerSettleTarget_respectsFlingVelocityAndAsymmetricThresholds() {
        // Upward fling opens drawer even from tiny drag progress
        assertTrue(resolveDrawerSettleTarget(currentProgress = 0.08f, velocityYDpsPerSec = -620f, isCurrentlyOpen = false))
        // Downward fling closes drawer even near top
        assertFalse(resolveDrawerSettleTarget(currentProgress = 0.88f, velocityYDpsPerSec = 540f, isCurrentlyOpen = true))

        // Slow release from closed opens once >= 28%
        assertFalse(resolveDrawerSettleTarget(currentProgress = 0.20f, velocityYDpsPerSec = -40f, isCurrentlyOpen = false))
        assertTrue(resolveDrawerSettleTarget(currentProgress = 0.34f, velocityYDpsPerSec = 0f, isCurrentlyOpen = false))

        // Slow release from open dismisses once pulled below 72%
        assertTrue(resolveDrawerSettleTarget(currentProgress = 0.80f, velocityYDpsPerSec = 30f, isCurrentlyOpen = true))
        assertFalse(resolveDrawerSettleTarget(currentProgress = 0.65f, velocityYDpsPerSec = 10f, isCurrentlyOpen = true))
    }

    @Test
    fun screenToSpringLoadedWorkspaceCoord_invertsCenterScaleAccurately() {
        // Center stays invariant
        assertEquals(180f, mapScreenToSpringLoadedWorkspaceCoord(180f, 180f, 0.91f), 0.001f)
        // At 0.91 scale, a point offset +91dp from center maps to +100dp local offset
        assertEquals(280f, mapScreenToSpringLoadedWorkspaceCoord(271f, 180f, 0.91f), 0.01f)
        // Identity when scale is 1f
        assertEquals(42f, mapScreenToSpringLoadedWorkspaceCoord(42f, 180f, 1f), 0.001f)
    }

    @Test
    fun additionalNotchTopPadding_clearsCameraCutoutWithoutDoublePadding() {
        // Immersive mode hides status bar, Compose reports 36dp cutout, bounding rect reaches 42dp -> needs 12dp extra for 6dp breathing gap
        assertEquals(
            12f,
            computeAdditionalNotchTopPaddingDp(composeUnionTopInsetDp = 36f, cutoutBoundingBottomDp = 42f, breathingGapDp = 6f),
            0.001f
        )
        // Exact match with Compose cutout still adds subtle 6dp breathing margin below notch edge
        assertEquals(
            6f,
            computeAdditionalNotchTopPaddingDp(composeUnionTopInsetDp = 44f, cutoutBoundingBottomDp = 44f, breathingGapDp = 6f),
            0.001f
        )
        // Tall visible status bar already >= notch + breathing margin -> zero extra padding
        assertEquals(
            0f,
            computeAdditionalNotchTopPaddingDp(composeUnionTopInsetDp = 56f, cutoutBoundingBottomDp = 38f, breathingGapDp = 6f),
            0.001f
        )
        // Non-notched screen returns 0dp extra
        assertEquals(
            0f,
            computeAdditionalNotchTopPaddingDp(composeUnionTopInsetDp = 24f, cutoutBoundingBottomDp = 0f, breathingGapDp = 6f),
            0.001f
        )
    }

    @Test
    fun niagaraDrawerRows_groupsFavoritesAndAlphabetSectionsAccurately() {
        fun fakeApp(label: String, pkg: String) = LaunchableApp(
            packageName = pkg,
            activityName = ".Main",
            label = label,
            category = AppCategory.UTILITIES,
            icon = null
        )

        val apps = listOf(
            fakeApp("1Password", "com.onepass"),
            fakeApp("Air France", "com.airfrance"),
            fakeApp("AllTrails", "com.alltrails"),
            fakeApp("BoursoBank", "com.bourso"),
            fakeApp("Chrome", "com.chrome")
        )
        val pinned = setOf("com.chrome/.Main")
        val (rows, sectionMap) = buildNiagaraDrawerRows(apps = apps, pinnedKeys = pinned)

        assertTrue(rows.first() is NiagaraDrawerRow.Header)
        assertEquals("★", (rows[0] as NiagaraDrawerRow.Header).title)
        assertEquals("Chrome", (rows[1] as NiagaraDrawerRow.AppItem).app.label)
        assertEquals("#", (rows[2] as NiagaraDrawerRow.Header).title)
        assertEquals("A", (rows[4] as NiagaraDrawerRow.Header).title)
        assertEquals("B", (rows[7] as NiagaraDrawerRow.Header).title)
        assertEquals("C", (rows[9] as NiagaraDrawerRow.Header).title)

        assertEquals(0, sectionMap["★"])
        assertEquals(2, sectionMap["#"])
        assertEquals(4, sectionMap["A"])
        assertEquals(7, sectionMap["B"])
        assertEquals(9, sectionMap["C"])
    }

    @Test
    fun alphabetWaveOffset_curvesSmoothlyAroundTouchAndZeroesWhenIdle() {
        assertEquals(0f, computeAlphabetWaveOffsetDp(slotIndex = 5, touchSlotFloat = 5f, isTouching = false), 0.0001f)
        val peak = computeAlphabetWaveOffsetDp(slotIndex = 5, touchSlotFloat = 5f, isTouching = true, maxAmplitudeDp = 38f)
        val neighbor = computeAlphabetWaveOffsetDp(slotIndex = 6, touchSlotFloat = 5f, isTouching = true, maxAmplitudeDp = 38f)
        val far = computeAlphabetWaveOffsetDp(slotIndex = 12, touchSlotFloat = 5f, isTouching = true, maxAmplitudeDp = 38f)

        assertEquals(-38f, peak, 0.01f)
        assertTrue(neighbor < -20f && neighbor > peak)
        assertEquals(0f, far, 0.0001f)
    }

    @Test
    fun dexDesktopMode_keepsLauncherActiveAndDockEnabledByDefault() {
        assertTrue(LauncherSettings().showHomeDock)
        val studioInAutoDex = resolveEffectiveWallpaperCompanionMode(
            mode = AppExperienceMode.AUTO,
            smallestWidthDp = 420,
            isDefaultHomeLauncher = false,
            launchedFromHomeIntent = false,
            launchedFromWallpaperSettings = false,
            isDesktopOrDexMode = true
        )
        assertFalse(studioInAutoDex)
    }
}
