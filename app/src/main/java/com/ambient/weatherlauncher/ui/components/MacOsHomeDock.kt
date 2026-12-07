package com.ambient.weatherlauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.DownloadFileKind
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.RecentDownloadsUiState
import com.ambient.weatherlauncher.data.model.formatFileSizeCompact
import com.ambient.weatherlauncher.data.model.selectRecentDockApps
import com.ambient.weatherlauncher.ui.drawer.AppBitmapIcon
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.formatRelativeTime
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerSheetScaffold
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MacOsHomeDock(
    dockConfig: HomeDockConfig,
    favoriteKeys: List<String>,
    apps: List<LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    recentDownloads: RecentDownloadsUiState,
    isCompactWidth: Boolean,
    onLaunchApp: (LaunchableApp) -> Unit,
    onToggleDockFavorite: (LaunchableApp) -> Unit,
    onOpenAppInfo: (LaunchableApp) -> Unit,
    onUninstallApp: (LaunchableApp) -> Unit,
    onUpdateDockConfig: ((HomeDockConfig) -> HomeDockConfig) -> Unit,
    onOpenDockSettings: () -> Unit,
    onOpenDownloadsStack: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    onDrawerDragStart: (() -> Unit)? = null,
    onDrawerDragDelta: ((Float) -> Unit)? = null,
    onDrawerDragEnd: ((Float) -> Unit)? = null
) {
    val strings = rememberAppStrings()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val themeSpec = AmbientColors.currentSpec

    val appsByKey = remember(apps) { apps.associateBy { it.stableKey } }
    val pinnedApps = remember(favoriteKeys, appsByKey) {
        favoriteKeys.mapNotNull { appsByKey[it] }
    }
    val pinnedKeySet = remember(favoriteKeys) { favoriteKeys.toSet() }
    val recentApps = remember(apps, pinnedKeySet, usageStats, dockConfig.showRecentApps, dockConfig.recentAppsCount) {
        if (!dockConfig.showRecentApps) {
            emptyList()
        } else {
            selectRecentDockApps(
                apps = apps,
                pinnedKeys = pinnedKeySet,
                usageStats = usageStats,
                maxCount = dockConfig.recentAppsCount
            )
        }
    }

    var liveIconSizeDp by remember { mutableFloatStateOf(dockConfig.iconSizeDp.toFloat()) }
    var isResizing by remember { mutableStateOf(false) }
    var lastHapticStep by remember { mutableIntStateOf(dockConfig.iconSizeDp / 4) }

    LaunchedEffect(dockConfig.iconSizeDp, isResizing) {
        if (!isResizing) {
            liveIconSizeDp = dockConfig.iconSizeDp.toFloat()
            lastHapticStep = dockConfig.iconSizeDp / 4
        }
    }

    val effectiveIconDp = liveIconSizeDp
        .roundToInt()
        .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP, HomeDockConfig.MAX_ICON_SIZE_DP)
    val iconCornerDp = ((themeSpec.iconCornerRadiusDp / 46f) * effectiveIconDp)
        .roundToInt()
        .coerceIn(6, (effectiveIconDp / 2).coerceAtLeast(8))
    val iconShape = RoundedCornerShape(iconCornerDp.dp)
    val dockCornerDp = (effectiveIconDp * 0.56f)
        .roundToInt()
        .coerceIn(14, themeSpec.cardCornerRadiusDp.coerceAtLeast(22))
    val dockShape = RoundedCornerShape(dockCornerDp.dp)
    val dockHeightDp = (effectiveIconDp + 18).dp
    val bitmapSizeDp = (effectiveIconDp * 0.80f).roundToInt().coerceIn(24, 52)

    var menuTargetApp by remember { mutableStateOf<Pair<String, LaunchableApp>?>(null) }

    val latestOnOpenAppDrawer by rememberUpdatedState(onOpenAppDrawer)
    val latestOnUpdateDockConfig by rememberUpdatedState(onUpdateDockConfig)
    val latestOnDrawerDragStart by rememberUpdatedState(onDrawerDragStart)
    val latestOnDrawerDragDelta by rememberUpdatedState(onDrawerDragDelta)
    val latestOnDrawerDragEnd by rememberUpdatedState(onDrawerDragEnd)

    Box(
        modifier = modifier.wrapContentWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = isResizing,
            enter = fadeIn(FlagshipMotion.subtleSettleSpring()) + scaleIn(
                initialScale = 0.90f,
                animationSpec = FlagshipMotion.subtleSettleSpring()
            ),
            exit = fadeOut(FlagshipMotion.subtleSettleSpring()) + scaleOut(
                targetScale = 0.90f,
                animationSpec = FlagshipMotion.subtleSettleSpring()
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-30).dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AmbientColors.DialogSurfaceElevated.copy(alpha = 0.94f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.5.dp)
            ) {
                Text(
                    text = "${effectiveIconDp}dp",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.TextPrimary
                )
            }
        }

        Row(
            modifier = Modifier
                .widthIn(min = 120.dp, max = if (isCompactWidth) 540.dp else 880.dp)
                .height(dockHeightDp)
                .liquidGlassSurface(
                    shape = dockShape,
                    tintColor = themeSpec.glassCardBg,
                    surfaceAlpha = 0.54f,
                    borderWidth = (themeSpec.borderStrokeDp * 0.8f).coerceAtMost(0.75f).dp,
                    highlightIntensity = if (themeSpec.usesLiquidGlassSpecular) 0.36f else 0.14f,
                    accentRim = null
                )
                .pointerInput(Unit) {
                    var dragY = 0f
                    var opened = false
                    var pullingInteractive = false
                    var prevNanos = 0L
                    var smoothedVelDp = 0f
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragY = 0f
                            opened = false
                            pullingInteractive = false
                            prevNanos = 0L
                            smoothedVelDp = 0f
                        },
                        onDragEnd = {
                            if (pullingInteractive) {
                                pullingInteractive = false
                                latestOnDrawerDragEnd?.invoke(smoothedVelDp)
                            }
                        },
                        onDragCancel = {
                            if (pullingInteractive) {
                                pullingInteractive = false
                                latestOnDrawerDragEnd?.invoke(0f)
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val deltaCb = latestOnDrawerDragDelta
                            if (deltaCb != null) {
                                if (!pullingInteractive && dragAmount < 0f) {
                                    pullingInteractive = true
                                    prevNanos = System.nanoTime()
                                    smoothedVelDp = 0f
                                    latestOnDrawerDragStart?.invoke()
                                }
                                if (pullingInteractive) {
                                    val now = System.nanoTime()
                                    if (prevNanos != 0L) {
                                        val dt = ((now - prevNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                                        val inst = with(density) { (dragAmount / dt).toDp().value }
                                        smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                                    }
                                    prevNanos = now
                                    deltaCb(dragAmount)
                                }
                            } else {
                                dragY += dragAmount
                                if (!opened && dragY < -34.dp.toPx()) {
                                    opened = true
                                    latestOnOpenAppDrawer()
                                }
                            }
                        }
                    )
                }
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 8.dp else 10.dp)
        ) {
            // ── Section 1: Pinned Favorite Apps ──
            if (pinnedApps.isEmpty() && recentApps.isEmpty() && !dockConfig.showRecentDownloads) {
                Text(
                    text = strings.homeDockEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = onOpenDockSettings,
                            onLongClick = onOpenDockSettings
                        )
                        .padding(horizontal = 6.dp)
                )
            } else {
                pinnedApps.forEach { app ->
                    val menuKey = "pinned_${app.stableKey}"
                    DockAppItemTile(
                        app = app,
                        iconSizeDp = effectiveIconDp,
                        bitmapSizeDp = bitmapSizeDp,
                        iconShape = iconShape,
                        showMenu = menuTargetApp?.first == menuKey,
                        isPinned = true,
                        onDismissMenu = { menuTargetApp = null },
                        onLaunch = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onLaunchApp(app)
                        },
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuTargetApp = menuKey to app
                        },
                        onTogglePin = { onToggleDockFavorite(app) },
                        onOpenInfo = { onOpenAppInfo(app) },
                        onUninstall = { onUninstallApp(app) },
                        onOpenDockSettings = onOpenDockSettings
                    )
                }
            }

            // ── Vertical Resizable Divider Handle ──
            if (pinnedApps.isNotEmpty() || (recentApps.isEmpty() && !dockConfig.showRecentDownloads)) {
                DockResizeDividerHandle(
                    iconSizeDp = effectiveIconDp,
                    isResizing = isResizing,
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenDockSettings()
                    },
                    onResizeStart = {
                        isResizing = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onResizeDeltaPx = { dyPx ->
                        val dyDp = with(density) { dyPx.toDp().value }
                        liveIconSizeDp = (liveIconSizeDp - dyDp)
                            .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP.toFloat(), HomeDockConfig.MAX_ICON_SIZE_DP.toFloat())
                        val step = liveIconSizeDp.roundToInt() / 4
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onResizeFinish = {
                        val committed = liveIconSizeDp
                            .roundToInt()
                            .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP, HomeDockConfig.MAX_ICON_SIZE_DP)
                        isResizing = false
                        latestOnUpdateDockConfig { it.copy(iconSizeDp = committed) }
                    }
                )
            }

            // ── Section 2: Recent Apps (configurable) ──
            if (recentApps.isNotEmpty()) {
                recentApps.forEach { app ->
                    val menuKey = "recent_${app.stableKey}"
                    DockAppItemTile(
                        app = app,
                        iconSizeDp = effectiveIconDp,
                        bitmapSizeDp = bitmapSizeDp,
                        iconShape = iconShape,
                        showMenu = menuTargetApp?.first == menuKey,
                        isPinned = false,
                        onDismissMenu = { menuTargetApp = null },
                        onLaunch = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onLaunchApp(app)
                        },
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuTargetApp = menuKey to app
                        },
                        onTogglePin = { onToggleDockFavorite(app) },
                        onOpenInfo = { onOpenAppInfo(app) },
                        onUninstall = { onUninstallApp(app) },
                        onOpenDockSettings = onOpenDockSettings
                    )
                }

                DockResizeDividerHandle(
                    iconSizeDp = effectiveIconDp,
                    isResizing = isResizing,
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenDockSettings()
                    },
                    onResizeStart = {
                        isResizing = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onResizeDeltaPx = { dyPx ->
                        val dyDp = with(density) { dyPx.toDp().value }
                        liveIconSizeDp = (liveIconSizeDp - dyDp)
                            .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP.toFloat(), HomeDockConfig.MAX_ICON_SIZE_DP.toFloat())
                        val step = liveIconSizeDp.roundToInt() / 4
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onResizeFinish = {
                        val committed = liveIconSizeDp
                            .roundToInt()
                            .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP, HomeDockConfig.MAX_ICON_SIZE_DP)
                        isResizing = false
                        latestOnUpdateDockConfig { it.copy(iconSizeDp = committed) }
                    }
                )
            }

            // ── Section 3: Stacks (Recent Downloads + Apps Drawer) ──
            if (dockConfig.showRecentDownloads) {
                DownloadsStackDockIcon(
                    recentDownloads = recentDownloads,
                    maxCount = dockConfig.recentDownloadsCount,
                    iconSizeDp = effectiveIconDp,
                    iconShape = iconShape,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onOpenDownloadsStack()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenDockSettings()
                    }
                )
                if (pinnedApps.isEmpty() && recentApps.isEmpty()) {
                    DockResizeDividerHandle(
                        iconSizeDp = effectiveIconDp,
                        isResizing = isResizing,
                        onTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenDockSettings()
                        },
                        onResizeStart = {
                            isResizing = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onResizeDeltaPx = { dyPx ->
                            val dyDp = with(density) { dyPx.toDp().value }
                            liveIconSizeDp = (liveIconSizeDp - dyDp)
                                .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP.toFloat(), HomeDockConfig.MAX_ICON_SIZE_DP.toFloat())
                            val step = liveIconSizeDp.roundToInt() / 4
                            if (step != lastHapticStep) {
                                lastHapticStep = step
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onResizeFinish = {
                            val committed = liveIconSizeDp
                                .roundToInt()
                                .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP, HomeDockConfig.MAX_ICON_SIZE_DP)
                            isResizing = false
                            latestOnUpdateDockConfig { it.copy(iconSizeDp = committed) }
                        }
                    )
                }
            }

            val drawerIconInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(effectiveIconDp.dp)
                    .tactilePressScale(
                        interactionSource = drawerIconInteraction,
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        pressedAlpha = 0.90f
                    )
                    .clip(iconShape)
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), iconShape)
                    .combinedClickable(
                        interactionSource = drawerIconInteraction,
                        indication = null,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenAppDrawer()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenDockSettings()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = strings.appsContentDesc,
                    tint = AmbientColors.TextPrimary.copy(alpha = 0.92f),
                    modifier = Modifier.size((effectiveIconDp * 0.48f).roundToInt().dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockAppItemTile(
    app: LaunchableApp,
    iconSizeDp: Int,
    bitmapSizeDp: Int,
    iconShape: RoundedCornerShape,
    showMenu: Boolean,
    isPinned: Boolean,
    onDismissMenu: () -> Unit,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit,
    onOpenDockSettings: () -> Unit
) {
    val strings = rememberAppStrings()
    val bitmap = rememberAppIconBitmap(app)
    val interactionSource = remember { MutableInteractionSource() }

    Box {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .tactilePressScale(
                    interactionSource = interactionSource,
                    pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                    pressedAlpha = 0.90f
                )
                .clip(iconShape)
                .background(Color.White.copy(alpha = 0.055f))
                .border(0.5.dp, Color.White.copy(alpha = 0.09f), iconShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onLaunch,
                    onLongClick = onLongPress
                ),
            contentAlignment = Alignment.Center
        ) {
            AppBitmapIcon(bitmap, app.label, bitmapSizeDp)
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = onDismissMenu,
            containerColor = AmbientColors.DialogSurface
        ) {
            if (app.canUninstall) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = AmbientColors.AccentDanger
                        )
                    },
                    text = {
                        Text(
                            text = strings.uninstallAppAction,
                            color = AmbientColors.AccentDanger,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    onClick = {
                        onDismissMenu()
                        onUninstall()
                    }
                )
            }
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = if (isPinned) AmbientColors.TextSecondary else AmbientColors.AccentSky
                    )
                },
                text = {
                    Text(
                        text = if (isPinned) strings.unpinFromDockAction else strings.pinToDockAction,
                        color = AmbientColors.TextPrimary
                    )
                },
                onClick = {
                    onDismissMenu()
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AmbientColors.TextSecondary
                    )
                },
                text = {
                    Text(
                        text = if (isPortuguese(currentComposeLocale())) "Info do Sistema" else "App Info",
                        color = AmbientColors.TextPrimary
                    )
                },
                onClick = {
                    onDismissMenu()
                    onOpenInfo()
                }
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AmbientColors.TextMuted
                    )
                },
                text = {
                    Text(strings.dockSettingsAction, color = AmbientColors.TextSecondary)
                },
                onClick = {
                    onDismissMenu()
                    onOpenDockSettings()
                }
            )
        }
    }
}

@Composable
private fun DockResizeDividerHandle(
    iconSizeDp: Int,
    isResizing: Boolean,
    onTap: () -> Unit,
    onResizeStart: () -> Unit,
    onResizeDeltaPx: (Float) -> Unit,
    onResizeFinish: () -> Unit
) {
    val lineHeightDp = (iconSizeDp * 0.56f).roundToInt().coerceIn(16, 38).dp
    val barWidth by animateDpAsState(
        targetValue = if (isResizing) 2.5.dp else 1.dp,
        animationSpec = FlagshipMotion.subtleSettleSpring(),
        label = "dockDividerWidth"
    )
    val barColor by animateColorAsState(
        targetValue = if (isResizing) AmbientColors.AccentSky else Color.White.copy(alpha = 0.22f),
        animationSpec = FlagshipMotion.subtleSettleSpring(),
        label = "dockDividerColor"
    )
    Box(
        modifier = Modifier
            .width(14.dp)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { onResizeStart() },
                    onDragEnd = { onResizeFinish() },
                    onDragCancel = { onResizeFinish() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onResizeDeltaPx(dragAmount)
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(lineHeightDp)
                .clip(CircleShape)
                .background(barColor)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadsStackDockIcon(
    recentDownloads: RecentDownloadsUiState,
    maxCount: Int,
    iconSizeDp: Int,
    iconShape: RoundedCornerShape,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val visibleItems = remember(recentDownloads.items, maxCount) {
        recentDownloads.items.take(maxCount)
    }
    val topItem = visibleItems.firstOrNull()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(iconSizeDp.dp)
            .tactilePressScale(
                interactionSource = interactionSource,
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                pressedAlpha = 0.90f
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle quiet stack card backing behind main stack icon
        Box(
            modifier = Modifier
                .fillMaxSize(0.86f)
                .offset(y = (-2).dp)
                .clip(iconShape)
                .background(Color.White.copy(alpha = 0.07f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(iconShape)
                .background(Color.White.copy(alpha = 0.10f))
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), iconShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            val imageModel = remember(topItem) {
                if (topItem?.kind == DownloadFileKind.IMAGE) {
                    val file = topItem.filePath.takeIf { it.isNotBlank() }?.let(::File)
                    when {
                        file != null && file.exists() -> file
                        topItem.contentUriString.isNotBlank() -> topItem.contentUriString
                        else -> null
                    }
                } else null
            }
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = topItem?.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                )
            }
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = "Downloads",
                tint = if (imageModel != null) Color.White else AmbientColors.TextPrimary.copy(alpha = 0.90f),
                modifier = Modifier.size((iconSizeDp * 0.46f).roundToInt().dp)
            )
        }
        if (visibleItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(CircleShape)
                    .background(AmbientColors.DialogSurfaceElevated.copy(alpha = 0.94f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 4.5.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = "${visibleItems.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

private fun DownloadFileKind.iconAndTint(): Pair<ImageVector, Color> = when (this) {
    DownloadFileKind.IMAGE -> Icons.Rounded.Image to Color(0xFF60CFFF)
    DownloadFileKind.PDF -> Icons.Rounded.PictureAsPdf to Color(0xFFFF6B6B)
    DownloadFileKind.VIDEO -> Icons.Rounded.Movie to Color(0xFFA78BFA)
    DownloadFileKind.AUDIO -> Icons.Rounded.MusicNote to Color(0xFFF472B6)
    DownloadFileKind.ARCHIVE -> Icons.Rounded.Archive to Color(0xFFFFB74D)
    DownloadFileKind.APK -> Icons.Rounded.Android to Color(0xFF4ADE80)
    DownloadFileKind.DOCUMENT -> Icons.Rounded.Description to Color(0xFF93C5FD)
    DownloadFileKind.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile to Color(0xFFCBD5E1)
}

@Composable
fun RecentDownloadsStackModal(
    recentDownloads: RecentDownloadsUiState,
    dockConfig: HomeDockConfig,
    nowMillis: Long,
    onOpenDownload: (RecentDownloadItem) -> Unit,
    onRefresh: () -> Unit,
    onOpenSystemDownloads: () -> Unit,
    onRequestDownloadsAccess: () -> Unit,
    onOpenDockSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val visibleItems = remember(recentDownloads.items, dockConfig.recentDownloadsCount) {
        recentDownloads.items.take(dockConfig.recentDownloadsCount)
    }

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { _ ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmbientColors.AccentSky.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = if (pt) "Downloads Recentes" else "Recent Downloads",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Exibindo até ${dockConfig.recentDownloadsCount} arquivos recentes"
                        } else {
                            "Showing up to ${dockConfig.recentDownloadsCount} recent files"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AmbientColors.TextMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AmbientColors.AccentSky)
                }
                IconButton(
                    onClick = {
                        onDismiss()
                        onOpenDockSettings()
                    }
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = strings.dockSettingsAction, tint = AmbientColors.TextSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeContentDesc, tint = AmbientColors.TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!recentDownloads.hasAccess) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmbientColors.AccentWarm.copy(alpha = 0.11f))
                    .border(0.5.dp, AmbientColors.AccentWarm.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Acesso completo à pasta Downloads" else "Full Downloads folder access",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmbientColors.AccentWarm
                    )
                    Text(
                        text = if (pt) {
                            "Conceda permissão de arquivos para ver PDFs, APKs e documentos baixados por outros apps."
                        } else {
                            "Grant file access to see PDFs, APKs & documents downloaded from any app."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextSecondary
                    )
                }
                Button(
                    onClick = onRequestDownloadsAccess,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentWarm,
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (pt) "Permitir" else "Allow")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (visibleItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (pt) "Nenhum download recente encontrado" else "No recent downloads found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(visibleItems, key = { it.id }) { item ->
                    val (badgeIcon, badgeTint) = item.kind.iconAndTint()
                    val rowShape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(
                                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false,
                                onClick = {
                                    onOpenDownload(item)
                                    onDismiss()
                                }
                            )
                            .clip(rowShape)
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.38f), rowShape)
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(badgeTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val imageModel = remember(item) {
                                if (item.kind == DownloadFileKind.IMAGE) {
                                    val file = item.filePath.takeIf { it.isNotBlank() }?.let(::File)
                                    when {
                                        file != null && file.exists() -> file
                                        item.contentUriString.isNotBlank() -> item.contentUriString
                                        else -> null
                                    }
                                } else null
                            }
                            if (imageModel != null) {
                                AsyncImage(
                                    model = imageModel,
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = badgeTint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = AmbientColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatFileSizeCompact(item.sizeBytes)} · ${formatRelativeTime(item.lastModifiedMillis, nowMillis, locale)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    onOpenSystemDownloads()
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = AmbientColors.AccentSky, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (pt) "Abrir Pasta Downloads" else "Open Downloads", color = AmbientColors.TextPrimary)
            }
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmbientColors.AccentSky,
                    contentColor = AmbientColors.DeepNightNavy
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.doneButton)
            }
        }
    }
}

@Composable
fun MacOsDockSettingsDialog(
    showHomeDock: Boolean,
    dockConfig: HomeDockConfig,
    hasDownloadsAccess: Boolean,
    onToggleShowHomeDock: (Boolean) -> Unit,
    onUpdateDockConfig: ((HomeDockConfig) -> HomeDockConfig) -> Unit,
    onManagePinnedApps: () -> Unit,
    onRequestDownloadsAccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val pt = isPortuguese(currentComposeLocale())
    val strings = rememberAppStrings()
    val view = LocalView.current
    var sliderSize by remember(dockConfig.iconSizeDp) { mutableFloatStateOf(dockConfig.iconSizeDp.toFloat()) }
    var lastSliderTick by remember(dockConfig.iconSizeDp) { mutableIntStateOf(dockConfig.iconSizeDp / 2) }

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { _ ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmbientColors.AccentSky.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = strings.dockSettingsAction,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Arraste o divisor vertical no Dock para redimensionar ao vivo"
                        } else {
                            "Drag the vertical divider on the Dock to resize anytime"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AmbientColors.TextMuted
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = strings.closeContentDesc, tint = AmbientColors.TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.42f))
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Exibir Dock na Home" else "Show Dock on Home",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Barra flutuante com apps fixos, recentes e downloads"
                        } else {
                            "Floating bar with pinned apps, recents & downloads"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                }
                Switch(
                    checked = showHomeDock,
                    onCheckedChange = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onToggleShowHomeDock(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmbientColors.DeepNightNavy,
                        checkedTrackColor = AmbientColors.AccentSky
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (pt) "Tamanho dos ícones: ${sliderSize.roundToInt()} dp" else "Dock icon size: ${sliderSize.roundToInt()} dp",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.TextPrimary
                )
                Slider(
                    value = sliderSize,
                    onValueChange = { next ->
                        sliderSize = next
                        val step = next.roundToInt() / 2
                        if (step != lastSliderTick) {
                            lastSliderTick = step
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    },
                    onValueChangeFinished = {
                        val sizeInt = sliderSize.roundToInt()
                            .coerceIn(HomeDockConfig.MIN_ICON_SIZE_DP, HomeDockConfig.MAX_ICON_SIZE_DP)
                        onUpdateDockConfig { it.copy(iconSizeDp = sizeInt) }
                    },
                    valueRange = HomeDockConfig.MIN_ICON_SIZE_DP.toFloat()..HomeDockConfig.MAX_ICON_SIZE_DP.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = AmbientColors.AccentSky,
                        activeTrackColor = AmbientColors.AccentSky,
                        inactiveTrackColor = AmbientColors.GlassBorder.copy(alpha = 0.45f)
                    )
                )
            }

            OutlinedButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onDismiss()
                    onManagePinnedApps()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = AmbientColors.AccentSky, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.homeDockPickerTitle, color = AmbientColors.TextPrimary)
            }

            HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.42f))

            // Recent Apps Section Config
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Apps Recentes no Dock" else "Recent Apps in Dock",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Mostra os últimos apps abertos (além dos fixos)"
                        } else {
                            "Shows your recently launched unpinned apps"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                }
                Switch(
                    checked = dockConfig.showRecentApps,
                    onCheckedChange = { enabled ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onUpdateDockConfig { it.copy(showRecentApps = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmbientColors.DeepNightNavy,
                        checkedTrackColor = AmbientColors.AccentSky
                    )
                )
            }

            if (dockConfig.showRecentApps) {
                DockCountStepperRow(
                    label = if (pt) "Quantidade de apps recentes" else "Number of recent apps",
                    count = dockConfig.recentAppsCount,
                    min = HomeDockConfig.MIN_RECENT_APPS,
                    max = HomeDockConfig.MAX_RECENT_APPS,
                    onChange = { nextCount ->
                        onUpdateDockConfig { it.copy(recentAppsCount = nextCount) }
                    }
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.42f))

            // Recent Downloads Stack Config
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Pilha de Downloads Recentes" else "Recent Downloads Stack",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Acesso rápido aos arquivos baixados direto no Dock"
                        } else {
                            "Quick access to recent downloads right on your Dock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                }
                Switch(
                    checked = dockConfig.showRecentDownloads,
                    onCheckedChange = { enabled ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onUpdateDockConfig { it.copy(showRecentDownloads = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmbientColors.DeepNightNavy,
                        checkedTrackColor = AmbientColors.AccentSky
                    )
                )
            }

            if (dockConfig.showRecentDownloads) {
                DockCountStepperRow(
                    label = if (pt) "Arquivos na pilha de Downloads" else "Files in Downloads stack",
                    count = dockConfig.recentDownloadsCount,
                    min = HomeDockConfig.MIN_RECENT_DOWNLOADS,
                    max = HomeDockConfig.MAX_RECENT_DOWNLOADS,
                    onChange = { nextCount ->
                        onUpdateDockConfig { it.copy(recentDownloadsCount = nextCount) }
                    }
                )

                if (!hasDownloadsAccess) {
                    OutlinedButton(
                        onClick = onRequestDownloadsAccess,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = AmbientColors.AccentWarm, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pt) "Permitir acesso à pasta Downloads" else "Grant Downloads Folder Access",
                            color = AmbientColors.AccentWarm
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmbientColors.AccentSky,
                    contentColor = AmbientColors.DeepNightNavy
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.doneButton)
            }
        }
    }
}

@Composable
private fun DockCountStepperRow(
    label: String,
    count: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.035f))
            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onChange((count - 1).coerceIn(min, max))
                },
                enabled = count > min,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = null,
                    tint = if (count > min) AmbientColors.AccentSky else AmbientColors.TextMuted.copy(alpha = 0.30f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AmbientColors.TextPrimary
            )
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onChange((count + 1).coerceIn(min, max))
                },
                enabled = count < max,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (count < max) AmbientColors.AccentSky else AmbientColors.TextMuted.copy(alpha = 0.30f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
