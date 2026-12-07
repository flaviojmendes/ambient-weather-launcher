package com.ambient.weatherlauncher

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.resolveEffectiveWallpaperCompanionMode
import com.ambient.weatherlauncher.service.DashboardNotificationListener
import com.ambient.weatherlauncher.service.LauncherGestureAccessibilityService
import com.ambient.weatherlauncher.service.LockWallpaperSyncOutcome
import com.ambient.weatherlauncher.ui.components.DashboardScreen
import com.ambient.weatherlauncher.ui.components.LiveWallpaperStudioScreen
import com.ambient.weatherlauncher.ui.components.SettingsDialog
import com.ambient.weatherlauncher.ui.drawer.StudioOrganizerActions
import com.ambient.weatherlauncher.ui.theme.AmbientWeatherLauncherTheme
import com.ambient.weatherlauncher.ui.theme.appStrings
import com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions
import com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager
import com.ambient.weatherlauncher.viewmodel.MainViewModel
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.ui.theme.LocalEcosystemTheme
import com.ambient.weatherlauncher.ui.theme.visualSpec
import com.ambient.weatherlauncher.ui.widgets.SystemWidgetPickerDialog
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.flow.MutableStateFlow

internal data class SystemBarImmersivePolicy(
    val hideStatusBar: Boolean,
    val hideNavigationBar: Boolean
)

internal fun resolveSystemBarImmersivePolicy(
    showStudioMode: Boolean,
    hasCustomStatusBarWidget: Boolean
): SystemBarImmersivePolicy = if (showStudioMode) {
    SystemBarImmersivePolicy(hideStatusBar = false, hideNavigationBar = false)
} else {
    SystemBarImmersivePolicy(
        hideStatusBar = hasCustomStatusBarWidget,
        hideNavigationBar = true
    )
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val widgetHostManager: WidgetHostManager
        get() = (application as WeatherLauncherApp).widgetHostManager

    private var pendingAppWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingDrawerPageId: String? = null
    private val showSystemWidgetPickerFlow = MutableStateFlow(false)
    private val homeTriggerFlow = MutableStateFlow(0)
    private val launchedFromHomeIntentFlow = MutableStateFlow(false)
    private val launchedFromWallpaperSettingsFlow = MutableStateFlow(false)
    private val resetLauncherOverrideSignalFlow = MutableStateFlow(0)
    private var currentSystemBarPolicy: SystemBarImmersivePolicy =
        SystemBarImmersivePolicy(hideStatusBar = false, hideNavigationBar = false)

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionStates()
    }

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionStates()
    }

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissionStates()
    }

    private val downloadsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshRecentDownloads()
    }

    private val allFilesAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshRecentDownloads()
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val fallbackId = pendingAppWidgetId
        val pickedId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            fallbackId
        ) ?: fallbackId

        if (result.resultCode != Activity.RESULT_OK || pickedId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            cleanupOrphanedWidget(pickedId)
            return@registerForActivityResult
        }

        val existingInfo = widgetHostManager.getAppWidgetInfo(pickedId)
        if (existingInfo != null) {
            handleBoundWidgetInfo(pickedId, existingInfo)
            return@registerForActivityResult
        }

        val provider: ComponentName? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            result.data?.getParcelableExtra(
                AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,
                ComponentName::class.java
            )
        } else {
            @Suppress("DEPRECATION")
            result.data?.getParcelableExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER)
        }

        if (provider == null) {
            cleanupOrphanedWidget(pickedId)
            return@registerForActivityResult
        }

        val boundImmediately = runCatching {
            widgetHostManager.appWidgetManager.bindAppWidgetIdIfAllowed(pickedId, provider)
        }.getOrDefault(false)

        if (boundImmediately) {
            val boundInfo = widgetHostManager.getAppWidgetInfo(pickedId)
            if (boundInfo != null) {
                handleBoundWidgetInfo(pickedId, boundInfo)
            } else {
                cleanupOrphanedWidget(pickedId)
            }
        } else {
            pendingAppWidgetId = pickedId
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pickedId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
            }
            runCatching {
                bindWidgetLauncher.launch(bindIntent)
            }.onFailure {
                cleanupOrphanedWidget(pickedId)
            }
        }
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val fallbackId = pendingAppWidgetId
        val boundId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            fallbackId
        ) ?: fallbackId

        if (result.resultCode != Activity.RESULT_OK || boundId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            cleanupOrphanedWidget(boundId)
            return@registerForActivityResult
        }

        val info = widgetHostManager.getAppWidgetInfo(boundId)
        if (info != null) {
            handleBoundWidgetInfo(boundId, info)
        } else {
            cleanupOrphanedWidget(boundId)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingAppWidgetId = savedInstanceState?.getInt(
            KEY_PENDING_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        pendingDrawerPageId = savedInstanceState?.getString(KEY_PENDING_DRAWER_PAGE_ID)
        updateLaunchIntentFlags(intent, fromNewIntent = false)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        configureEdgeToEdgeWindow()
        applySystemBarPolicy(currentSystemBarPolicy)

        setContent {
            AmbientWeatherLauncherTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val showSystemWidgetPicker by showSystemWidgetPickerFlow.collectAsStateWithLifecycle()
                val homePressedSignal by homeTriggerFlow.collectAsStateWithLifecycle()
                val launchedFromHomeIntent by launchedFromHomeIntentFlow.collectAsStateWithLifecycle()
                val launchedFromWallpaperSettings by launchedFromWallpaperSettingsFlow.collectAsStateWithLifecycle()
                val resetLauncherOverrideSignal by resetLauncherOverrideSignalFlow.collectAsStateWithLifecycle()
                var sessionOpenLauncherOverride by rememberSaveable { mutableStateOf(false) }
                var showAppDrawer by rememberSaveable { mutableStateOf(false) }
                var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
                var showWidgetCatalog by rememberSaveable { mutableStateOf(false) }
                var hasPromptedHomeRole by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(resetLauncherOverrideSignal) {
                    if (resetLauncherOverrideSignal > 0) {
                        sessionOpenLauncherOverride = false
                    }
                }

                val localConfig = LocalConfiguration.current
                val smallestWidthDp = localConfig.smallestScreenWidthDp
                val isDesktopOrDexMode = remember(localConfig.uiMode, isInMultiWindowMode) {
                    val deskUiMode = (localConfig.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
                        Configuration.UI_MODE_TYPE_DESK
                    val samsungNewDex = runCatching {
                        Settings.System.getInt(contentResolver, "new_dex", 0) == 1 ||
                            Settings.Global.getInt(contentResolver, "desktop_mode", 0) == 1
                    }.getOrDefault(false)
                    deskUiMode || isInMultiWindowMode || samsungNewDex
                }
                val effectiveWallpaperCompanionMode = remember(
                    uiState.settings.appExperienceMode,
                    smallestWidthDp,
                    uiState.isDefaultHomeLauncher,
                    launchedFromHomeIntent,
                    launchedFromWallpaperSettings,
                    isDesktopOrDexMode
                ) {
                    resolveEffectiveWallpaperCompanionMode(
                        mode = uiState.settings.appExperienceMode,
                        smallestWidthDp = smallestWidthDp,
                        isDefaultHomeLauncher = uiState.isDefaultHomeLauncher,
                        launchedFromHomeIntent = launchedFromHomeIntent,
                        launchedFromWallpaperSettings = launchedFromWallpaperSettings,
                        isDesktopOrDexMode = isDesktopOrDexMode
                    )
                }
                val showStudioMode = effectiveWallpaperCompanionMode && !sessionOpenLauncherOverride
                val hasCustomStatusBarWidget = uiState.weatherWidgets.any {
                    it.kind == WeatherWidgetKind.ANDROID_STATUS_BAR && it.enabled
                }

                LaunchedEffect(showStudioMode, hasCustomStatusBarWidget) {
                    val policy = resolveSystemBarImmersivePolicy(
                        showStudioMode = showStudioMode,
                        hasCustomStatusBarWidget = hasCustomStatusBarWidget
                    )
                    currentSystemBarPolicy = policy
                    applySystemBarPolicy(policy)
                }

                LaunchedEffect(Unit) {
                    if (!(application as WeatherLauncherApp).locationRepository.hasLocationPermission()) {
                        requestLocationPermissions()
                    }
                }

                LaunchedEffect(uiState.isDefaultHomeLauncher, uiState.hasLocationPermission, showStudioMode) {
                    if (!showStudioMode &&
                        uiState.hasLocationPermission &&
                        !uiState.isDefaultHomeLauncher &&
                        !hasPromptedHomeRole
                    ) {
                        hasPromptedHomeRole = true
                        requestDefaultHomeLauncherRole(fallbackToSettings = false)
                    }
                }

                LaunchedEffect(homePressedSignal) {
                    if (homePressedSignal > 0) {
                        showAppDrawer = false
                        showSettingsDialog = false
                        showWidgetCatalog = false
                        viewModel.setWidgetEditMode(false)
                    }
                }

                if (showStudioMode) {
                    BackHandler(enabled = showSettingsDialog) {
                        showSettingsDialog = false
                    }

                    LiveWallpaperStudioScreen(
                        uiState = uiState,
                        onApplyLiveWallpaper = ::openLiveWallpaperChooser,
                        onOpenSettings = { showSettingsDialog = true },
                        onRefreshWeather = viewModel::refreshWeatherNow,
                        onRequestLocationPermission = ::requestLocationPermissions,
                        onSelectAiVisualStyle = viewModel::selectAiVisualStyle,
                        onRegenerateAiBackdrop = viewModel::regenerateAiBackdropNow,
                        onUpdateLiveWallpaperSettings = viewModel::updateLiveWallpaperSettings,
                        onSelectAppExperienceMode = { mode ->
                            viewModel.setAppExperienceMode(mode)
                            if (mode == AppExperienceMode.LAUNCHER) {
                                sessionOpenLauncherOverride = true
                            }
                        },
                        onOpenFullLauncherForSession = {
                            sessionOpenLauncherOverride = true
                        }
                    )

                    if (showSettingsDialog) {
                        SettingsDialog(
                            currentSettings = uiState.settings,
                            hasLocationPermission = uiState.hasLocationPermission,
                            isNotificationAccessEnabled = uiState.isNotificationAccessEnabled,
                            isDefaultHomeLauncher = uiState.isDefaultHomeLauncher,
                            isLiveWallpaperActiveOnLockScreen = uiState.isLiveWallpaperActiveOnLockScreen,
                            aiDailyUsageCount = uiState.aiDailyUsageCount,
                            aiDailyAutoLimit = uiState.aiDailyAutoLimit,
                            onSaveSettings = viewModel::saveSettings,
                            onRequestLocationPermission = ::requestLocationPermissions,
                            onOpenNotificationListenerSettings = ::openNotificationListenerSettings,
                            onOpenAccessibilitySettings = ::openAccessibilitySettings,
                            onOpenDefaultHomeSettings = {
                                requestDefaultHomeLauncherRole(fallbackToSettings = true)
                            },
                            onSetLiveLockWallpaper = ::openLiveWallpaperChooser,
                            onSyncLockScreenNow = { updatedSettings ->
                                viewModel.syncLockScreenWallpaperNow(overrideSettings = updatedSettings) { outcome ->
                                    val s = appStrings()
                                    val msg = when (outcome) {
                                        LockWallpaperSyncOutcome.UPDATED,
                                        LockWallpaperSyncOutcome.SKIPPED_ALREADY_UP_TO_DATE -> s.lockScreenSyncedToast
                                        LockWallpaperSyncOutcome.SKIPPED_LIVE_WALLPAPER_ACTIVE -> s.lockScreenLiveAlreadyToast
                                        LockWallpaperSyncOutcome.SKIPPED_NO_SOURCE -> s.lockScreenNeedAiOrWeatherToast
                                        LockWallpaperSyncOutcome.FAILED -> s.lockScreenSyncFailedToast
                                    }
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRefreshWeatherNow = viewModel::refreshWeatherNow,
                            onSaveAndRegenerateAiBackdrop = viewModel::saveSettingsAndRegenerateAi,
                            onDismiss = { showSettingsDialog = false }
                        )
                    }
                    return@AmbientWeatherLauncherTheme
                }

                // Consume system Back on Home Launcher unless closing an open modal or exiting widget edit mode
                BackHandler(enabled = true) {
                    when {
                        showSystemWidgetPicker -> {
                            showSystemWidgetPickerFlow.value = false
                            pendingDrawerPageId = null
                        }
                        showSettingsDialog -> showSettingsDialog = false
                        showAppDrawer -> showAppDrawer = false
                        showWidgetCatalog -> showWidgetCatalog = false
                        uiState.isWidgetEditMode -> viewModel.setWidgetEditMode(false)
                    }
                }

                val gmailActions = remember(viewModel) {
                    GmailWidgetActions(
                        onSelectFilter = viewModel::selectGmailFilter,
                        onSelectAccount = viewModel::selectGmailAccount,
                        onRefresh = viewModel::refreshGmailNow,
                        onToggleRead = viewModel::toggleGmailRead,
                        onMarkAllRead = viewModel::markAllGmailRead,
                        onToggleStar = viewModel::toggleGmailStar,
                        onArchive = viewModel::archiveGmailMessage,
                        onLoadFullBody = viewModel::loadGmailFullBody,
                        onOpenInGmailApp = { item -> viewModel.openGmailInApp(item) },
                        onComposeEmail = { to, subject -> viewModel.composeGmailEmail(to, subject) },
                        onConnectImap = viewModel::connectImapGmailAccount,
                        onConnectOAuthToken = viewModel::connectOAuthTokenAccount,
                        onStartOAuthPkce = viewModel::startOAuthPkceSignIn,
                        onCancelOAuthPkce = viewModel::cancelOAuthPkceSignIn,
                        onRemoveAccount = viewModel::removeGmailAccount,
                        onSetIncludeNotifications = viewModel::setIncludeGmailNotifications,
                        onClearNotificationArchive = viewModel::clearGmailNotificationArchive,
                        onOpenNotificationSettings = ::openNotificationListenerSettings
                    )
                }

                val calendarActions = remember(viewModel) {
                    CalendarWidgetActions(
                        onRequestPermission = {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        onRefresh = viewModel::refreshCalendarEvents,
                        onToggleCalendarVisibility = viewModel::toggleCalendarAccountVisibility,
                        onOpenCalendarApp = { epochMs -> viewModel.openCalendarApp(epochMs) },
                        onOpenEvent = { eventId -> viewModel.openCalendarEvent(eventId) },
                        onInsertEvent = { startMs -> viewModel.insertCalendarEvent(startMs) }
                    )
                }

                val studioActions = remember(viewModel) {
                    StudioOrganizerActions(
                        onRefreshAvailability = viewModel::refreshStudioAiAvailability,
                        onDownloadNanoModel = viewModel::downloadGeminiNanoForStudio,
                        onGeneratePlan = viewModel::generateStudioOrganizePlan,
                        onApplyPlan = viewModel::applyPendingStudioPlan,
                        onTidyPage = viewModel::tidyDrawerPage,
                        onUndoLastOrganize = viewModel::undoLastStudioOrganize,
                        onClearPlan = viewModel::clearStudioOrganizePlan
                    )
                }

                DashboardScreen(
                    uiState = uiState,
                    widgetHostManager = widgetHostManager,
                    gmailActions = gmailActions,
                    calendarActions = calendarActions,
                    studioActions = studioActions,
                    showAppDrawer = showAppDrawer,
                    showSettingsDialog = showSettingsDialog,
                    showWidgetCatalog = showWidgetCatalog,
                    homePressedSignal = homePressedSignal,
                    onOpenAppDrawer = {
                        viewModel.loadInstalledApps()
                        showAppDrawer = true
                    },
                    onCloseAppDrawer = { showAppDrawer = false },
                    onOpenSettings = { showSettingsDialog = true },
                    onCloseSettings = { showSettingsDialog = false },
                    onOpenWidgetCatalog = { showWidgetCatalog = true },
                    onCloseWidgetCatalog = { showWidgetCatalog = false },
                    onSaveSettings = viewModel::saveSettings,
                    onRefreshWeather = viewModel::refreshWeatherNow,
                    onSelectAiVisualStyle = viewModel::selectAiVisualStyle,
                    onRegenerateAiBackdrop = viewModel::regenerateAiBackdropNow,
                    onSaveAndRegenerateAiBackdrop = viewModel::saveSettingsAndRegenerateAi,
                    onRequestLocationPermission = ::requestLocationPermissions,
                    onOpenNotificationSettings = ::openNotificationListenerSettings,
                    onExpandSystemNotifications = LauncherGestureAccessibilityService::expandSystemNotifications,
                    onLockScreen = LauncherGestureAccessibilityService::performLockScreen,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onOpenDefaultHomeSettings = {
                        requestDefaultHomeLauncherRole(fallbackToSettings = true)
                    },
                    onSetLiveLockWallpaper = ::openLiveWallpaperChooser,
                    onSyncLockScreenNow = { updatedSettings ->
                        viewModel.syncLockScreenWallpaperNow(overrideSettings = updatedSettings) { outcome ->
                            val s = appStrings()
                            val msg = when (outcome) {
                                LockWallpaperSyncOutcome.UPDATED,
                                LockWallpaperSyncOutcome.SKIPPED_ALREADY_UP_TO_DATE -> s.lockScreenSyncedToast
                                LockWallpaperSyncOutcome.SKIPPED_LIVE_WALLPAPER_ACTIVE -> s.lockScreenLiveAlreadyToast
                                LockWallpaperSyncOutcome.SKIPPED_NO_SOURCE -> s.lockScreenNeedAiOrWeatherToast
                                LockWallpaperSyncOutcome.FAILED -> s.lockScreenSyncFailedToast
                            }
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onClickNotification = { notification ->
                        val launched = viewModel.openNotification(notification)
                        if (!launched) {
                            Toast.makeText(
                                this@MainActivity,
                                appStrings().notificationOpenFailedToast,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onDismissNotification = viewModel::dismissNotification,
                    onPickAndroidWidget = { launchWidgetPicker(drawerPageId = null) },
                    onToggleWidgetEditMode = viewModel::toggleWidgetEditMode,
                    onSetWidgetEditMode = viewModel::setWidgetEditMode,
                    onUpdateWeatherWidget = viewModel::updateWeatherWidget,
                    onToggleWeatherWidget = viewModel::toggleWeatherWidget,
                    onApplyWeatherWidgetPreset = viewModel::setWeatherWidgetsEnabledPreset,
                    onResetWeatherWidgetsLayout = viewModel::resetWeatherWidgetsLayout,
                    onApplyGlobalWidgetStyle = viewModel::applyGlobalWidgetStyle,
                    onResetAllWidgetStyles = viewModel::resetAllWidgetStyles,
                    onRestoreWidgetStylesSnapshot = viewModel::restoreWidgetStylesSnapshot,
                    onSelectEcosystemTheme = viewModel::applyEcosystemTheme,
                    onPlaceAppOnHomeFromDrawer = viewModel::placeAppOnHomeFromDrawer,
                    onPinAppToDock = viewModel::pinAppToDock,
                    onUpdateWidget = viewModel::updateWidgetConfig,
                    onRemoveWidget = viewModel::removeWidget,
                    onToggleHomeShortcut = viewModel::toggleHomeShortcut,
                    onSetShowHomeDock = viewModel::setShowHomeDock,
                    onToggleDockFavorite = viewModel::toggleDockFavoriteApp,
                    onRemoveHomeShortcut = viewModel::removeHomeShortcut,
                    onUpdateHomeShortcutPosition = viewModel::updateHomeShortcutPosition,
                    onUpdateHomeShortcutMobilePosition = viewModel::updateHomeShortcutMobilePosition,
                    onUpdateHomeShortcutPagedPosition = viewModel::updateHomeShortcutPagedPosition,
                    onSaveHomeFolder = viewModel::saveHomeFolder,
                    onRemoveHomeFolder = viewModel::removeHomeFolder,
                    onUpdateHomeFolderPosition = viewModel::updateHomeFolderPosition,
                    onUpdateHomeFolderMobilePosition = viewModel::updateHomeFolderMobilePosition,
                    onUpdateHomeFolderPagedPosition = viewModel::updateHomeFolderPagedPosition,
                    onMergeShortcutsIntoHomeFolder = viewModel::mergeShortcutsIntoHomeFolder,
                    onMoveShortcutIntoHomeFolder = viewModel::moveShortcutIntoHomeFolder,
                    onLaunchApp = viewModel::launchApp,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onUninstallApp = viewModel::uninstallApp,
                    onReloadApps = viewModel::loadInstalledApps,
                    onUpdateDrawerWorkspace = viewModel::updateDrawerWorkspace,
                    onDeleteDrawerPage = viewModel::deleteDrawerPage,
                    onRemoveDrawerAndroidWidget = viewModel::removeDrawerAndroidWidget,
                    onPickAndroidWidgetForDrawerPage = { pageId ->
                        launchWidgetPicker(drawerPageId = pageId)
                    },
                    onResetDrawerWorkspace = viewModel::resetDrawerWorkspace,
                    onSelectHomeScreen = viewModel::selectHomeScreen,
                    onSetHomeLayoutMode = viewModel::setHomeLayoutMode,
                    onAddHomeScreen = viewModel::addHomeScreen,
                    onUpdateHomeScreenMeta = viewModel::updateHomeScreenMeta,
                    onReorderHomeScreen = viewModel::reorderHomeScreen,
                    onDeleteHomeScreen = viewModel::deleteHomeScreen,
                    onUpdateDockConfig = viewModel::updateDockConfig,
                    onRefreshRecentDownloads = viewModel::refreshRecentDownloads,
                    onOpenRecentDownload = { item -> viewModel.openRecentDownload(item) },
                    onOpenSystemDownloads = { viewModel.openSystemDownloadsFolder() },
                    onRequestDownloadsAccess = ::requestDownloadsAccess
                )

                if (showSystemWidgetPicker) {
                    CompositionLocalProvider(
                        LocalEcosystemTheme provides uiState.settings.ecosystemTheme.visualSpec()
                    ) {
                        SystemWidgetPickerDialog(
                            onSelectWidget = { providerInfo ->
                                showSystemWidgetPickerFlow.value = false
                                bindSelectedSystemWidget(providerInfo)
                            },
                            onDismiss = {
                                showSystemWidgetPickerFlow.value = false
                                pendingDrawerPageId = null
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.setForegroundActive(true)
        widgetHostManager.startListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateLaunchIntentFlags(intent, fromNewIntent = true)
        val isHomeOrMain = intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN
        if (isHomeOrMain) {
            homeTriggerFlow.value = homeTriggerFlow.value + 1
        }
    }

    override fun onResume() {
        super.onResume()
        (application as WeatherLauncherApp).homeUnlockGuard.onHomeResumed()
        applySystemBarPolicy(currentSystemBarPolicy)
        viewModel.refreshPermissionStates()
        ensureNotificationListenerBound()
    }

    override fun onPause() {
        (application as WeatherLauncherApp).homeUnlockGuard.onHomePaused()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        viewModel.setForegroundActive(false)
        widgetHostManager.stopListening()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarPolicy(currentSystemBarPolicy)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING_WIDGET_ID, pendingAppWidgetId)
        outState.putString(KEY_PENDING_DRAWER_PAGE_ID, pendingDrawerPageId)
    }

    @Suppress("DEPRECATION")
    @Deprecated("Required by AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetHostManager.REQUEST_CONFIGURE_WIDGET) {
            val fallbackId = pendingAppWidgetId
            val configuredId = data?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                fallbackId
            ) ?: fallbackId

            if (resultCode == Activity.RESULT_OK && configuredId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val label = widgetHostManager.getAppWidgetInfo(configuredId)
                    ?.let { widgetHostManager.resolveWidgetLabel(it) }
                    ?: "Widget"
                dispatchBoundWidget(configuredId, label)
            } else {
                cleanupOrphanedWidget(configuredId)
            }
        }
    }

    private fun handleBoundWidgetInfo(appWidgetId: Int, info: AppWidgetProviderInfo) {
        if (info.configure != null) {
            pendingAppWidgetId = appWidgetId
            val launched = widgetHostManager.launchConfigureActivity(
                activity = this,
                appWidgetId = appWidgetId,
                requestCode = WidgetHostManager.REQUEST_CONFIGURE_WIDGET
            )
            if (!launched) {
                cleanupOrphanedWidget(appWidgetId)
                Toast.makeText(
                    this,
                    appStrings().widgetConfigOpenErrorToast,
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            val label = widgetHostManager.resolveWidgetLabel(info)
            dispatchBoundWidget(appWidgetId, label)
        }
    }

    private fun dispatchBoundWidget(appWidgetId: Int, label: String) {
        val (initW, initH) = widgetHostManager.getAppWidgetInfo(appWidgetId)
            ?.let { widgetHostManager.resolveInitialWidgetSizeDp(it) }
            ?: (BoundWidgetConfig.DEFAULT_WIDTH_DP to BoundWidgetConfig.DEFAULT_HEIGHT_DP)
        val targetDrawerPageId = pendingDrawerPageId
        if (targetDrawerPageId != null) {
            viewModel.onDrawerAndroidWidgetBound(
                pageId = targetDrawerPageId,
                appWidgetId = appWidgetId,
                label = label,
                initialWidthDp = initW,
                initialHeightDp = initH
            )
        } else {
            viewModel.onWidgetBound(
                appWidgetId = appWidgetId,
                label = label,
                initialWidthDp = initW,
                initialHeightDp = initH
            )
        }
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingDrawerPageId = null
    }

    private fun launchWidgetPicker(drawerPageId: String? = null) {
        if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            cleanupOrphanedWidget(pendingAppWidgetId)
        }
        pendingDrawerPageId = drawerPageId
        showSystemWidgetPickerFlow.value = true
    }

    private fun bindSelectedSystemWidget(info: AppWidgetProviderInfo) {
        if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManager.deleteAppWidgetId(pendingAppWidgetId)
            pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
        val allocatedId = widgetHostManager.allocateAppWidgetId()
        pendingAppWidgetId = allocatedId

        val boundImmediately = runCatching {
            widgetHostManager.appWidgetManager.bindAppWidgetIdIfAllowed(allocatedId, info.provider)
        }.getOrDefault(false)

        if (boundImmediately) {
            val boundInfo = widgetHostManager.getAppWidgetInfo(allocatedId) ?: info
            handleBoundWidgetInfo(allocatedId, boundInfo)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, allocatedId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            runCatching {
                bindWidgetLauncher.launch(bindIntent)
            }.onFailure {
                cleanupOrphanedWidget(allocatedId)
                Toast.makeText(
                    this,
                    appStrings().widgetPickerUnavailableToast,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun cleanupOrphanedWidget(appWidgetId: Int) {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManager.deleteAppWidgetId(appWidgetId)
        }
        if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID &&
            pendingAppWidgetId != appWidgetId
        ) {
            widgetHostManager.deleteAppWidgetId(pendingAppWidgetId)
        }
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingDrawerPageId = null
    }

    private fun requestLocationPermissions() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    private fun requestDownloadsAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = viewModel.buildGrantDownloadsAccessIntent()
            if (intent != null) {
                runCatching { allFilesAccessLauncher.launch(intent) }
                return
            }
        } else {
            downloadsPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(
                this,
                appStrings().notificationSettingsUnavailableToast,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(
                this,
                appStrings().notificationSettingsUnavailableToast,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun requestDefaultHomeLauncherRole(fallbackToSettings: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                runCatching {
                    homeRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            }
        }
        if (fallbackToSettings) {
            openDefaultHomeSettings()
        }
    }

    private fun openDefaultHomeSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun openLiveWallpaperChooser() {
        val intent = viewModel.buildLiveWallpaperChooserIntent()
        runCatching {
            startActivity(intent)
        }.onFailure {
            Toast.makeText(
                this,
                appStrings().lockScreenUnsupportedToast,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun ensureNotificationListenerBound() {
        if (DashboardNotificationListener.isNotificationAccessEnabled(this) &&
            !DashboardNotificationListener.isServiceConnected.value
        ) {
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(this, DashboardNotificationListener::class.java)
                )
            }
        }
    }

    private fun updateLaunchIntentFlags(launchIntent: Intent?, fromNewIntent: Boolean) {
        val isHomeIntent = launchIntent?.hasCategory(Intent.CATEGORY_HOME) == true
        val isWallpaperSettings = launchIntent?.component?.className?.endsWith("WallpaperSettingsActivity") == true
        launchedFromHomeIntentFlow.value = isHomeIntent
        launchedFromWallpaperSettingsFlow.value = isWallpaperSettings
        if (fromNewIntent && (isWallpaperSettings || (!isHomeIntent && launchIntent?.action == Intent.ACTION_MAIN))) {
            resetLauncherOverrideSignalFlow.value = resetLauncherOverrideSignalFlow.value + 1
        }
    }

    private fun configureEdgeToEdgeWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.attributes = lp
        }
    }

    private fun applySystemBarPolicy(policy: SystemBarImmersivePolicy) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (policy.hideStatusBar || policy.hideNavigationBar) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        if (policy.hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
        if (policy.hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    companion object {
        private const val KEY_PENDING_WIDGET_ID = "pending_app_widget_id"
        private const val KEY_PENDING_DRAWER_PAGE_ID = "pending_drawer_page_id"
    }
}
