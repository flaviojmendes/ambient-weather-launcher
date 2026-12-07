package com.ambient.weatherlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.BuildConfig
import com.ambient.weatherlauncher.data.model.AiVisualStyle
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LocationMode
import com.ambient.weatherlauncher.data.model.OtaUpdateState
import com.ambient.weatherlauncher.data.update.OTA_GITHUB_REPO_SLUG
import com.ambient.weatherlauncher.data.update.OtaUpdateManager
import com.ambient.weatherlauncher.service.LauncherGestureAccessibilityService
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    currentSettings: LauncherSettings,
    hasLocationPermission: Boolean,
    isNotificationAccessEnabled: Boolean,
    isDefaultHomeLauncher: Boolean = false,
    isLiveWallpaperActiveOnLockScreen: Boolean = false,
    aiDailyUsageCount: Int = 0,
    aiDailyAutoLimit: Int = 30,
    onSaveSettings: (LauncherSettings) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenDefaultHomeSettings: () -> Unit,
    onSetLiveLockWallpaper: () -> Unit = {},
    onSyncLockScreenNow: (LauncherSettings) -> Unit = {},
    onRefreshWeatherNow: () -> Unit,
    onSaveAndRegenerateAiBackdrop: (LauncherSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember(currentSettings) { mutableStateOf(currentSettings.customApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var openAiApiKey by remember(currentSettings) { mutableStateOf(currentSettings.customOpenAiApiKey) }
    var showOpenAiKey by remember { mutableStateOf(false) }
    var enableAiBackdrop by remember(currentSettings) { mutableStateOf(currentSettings.enableAiBackdrop) }
    var aiVisualStyle by remember(currentSettings) { mutableStateOf(currentSettings.aiVisualStyle) }
    var autoSyncLockScreenWallpaper by remember(currentSettings) {
        mutableStateOf(currentSettings.autoSyncLockScreenWallpaper)
    }
    var lockScreenShowWeatherOverlay by remember(currentSettings) {
        mutableStateOf(currentSettings.lockScreenShowWeatherOverlay)
    }
    var use24HourClock by remember(currentSettings) { mutableStateOf(currentSettings.use24HourClock) }
    var autoNightDimming by remember(currentSettings) { mutableStateOf(currentSettings.autoNightDimming) }
    var homeLayoutMode by remember(currentSettings) { mutableStateOf(currentSettings.homeLayoutMode) }
    var appExperienceMode by remember(currentSettings) { mutableStateOf(currentSettings.appExperienceMode) }
    var allowAllApps by remember(currentSettings) { mutableStateOf(currentSettings.allowAllNotificationApps) }
    var allowedPackages by remember(currentSettings) { mutableStateOf(currentSettings.allowedNotificationPackages) }
    var locationMode by remember(currentSettings) { mutableStateOf(currentSettings.locationMode) }
    var manualCity by remember(currentSettings) { mutableStateOf(currentSettings.manualCity) }
    var manualLatText by remember(currentSettings) {
        mutableStateOf(currentSettings.manualLat?.toString().orEmpty())
    }
    var manualLonText by remember(currentSettings) {
        mutableStateOf(currentSettings.manualLon?.toString().orEmpty())
    }

    val hasBuildConfigKey = BuildConfig.OPENWEATHER_API_KEY.isNotBlank()
    val hasBuildConfigOpenAiKey = BuildConfig.OPENAI_API_KEY.isNotBlank()
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()

    fun buildUpdatedSettings(): LauncherSettings {
        val parsedLat = manualLatText.replace(',', '.').toDoubleOrNull()
        val parsedLon = manualLonText.replace(',', '.').toDoubleOrNull()
        return currentSettings.copy(
            customApiKey = apiKey.trim(),
            customOpenAiApiKey = openAiApiKey.trim(),
            enableAiBackdrop = enableAiBackdrop,
            aiVisualStyle = aiVisualStyle,
            autoSyncLockScreenWallpaper = autoSyncLockScreenWallpaper,
            lockScreenShowWeatherOverlay = lockScreenShowWeatherOverlay,
            use24HourClock = use24HourClock,
            autoNightDimming = autoNightDimming,
            homeLayoutMode = homeLayoutMode,
            appExperienceMode = appExperienceMode,
            allowAllNotificationApps = allowAllApps,
            allowedNotificationPackages = allowedPackages,
            locationMode = locationMode,
            manualCity = manualCity.trim(),
            manualLat = parsedLat,
            manualLon = parsedLon
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA8040814))
            .displayCutoutPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .heightIn(max = 680.dp)
                .fillMaxWidth()
                .flagshipSheetSurface(RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AmbientColors.TextPrimary
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            showRipple = false,
                            onClick = onDismiss
                        )
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeSettingsContentDesc,
                        tint = AmbientColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. OpenWeather API Key
                SettingsSectionHeader(title = strings.sectionOpenWeatherApi)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(strings.openWeatherKeyLabel) },
                    placeholder = {
                        Text(
                            if (hasBuildConfigKey) {
                                strings.openWeatherKeyLocalPlaceholder
                            } else {
                                strings.openWeatherKeyManualPlaceholder
                            }
                        )
                    },
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showApiKey) strings.hideKeyContentDesc else strings.showKeyContentDesc,
                                tint = AmbientColors.TextMuted
                            )
                        }
                    },
                    singleLine = true,
                    colors = settingsTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))

                // 2. OpenAI Contextual Scenic Backdrop
                SettingsSectionHeader(title = strings.sectionAiBackdrop)
                SettingsToggleRow(
                    title = strings.enableAiBackdropTitle,
                    subtitle = strings.enableAiBackdropSubtitle,
                    checked = enableAiBackdrop,
                    onCheckedChange = { enableAiBackdrop = it }
                )

                OutlinedTextField(
                    value = openAiApiKey,
                    onValueChange = { openAiApiKey = it },
                    label = { Text(strings.openAiKeyLabel) },
                    placeholder = {
                        Text(
                            if (hasBuildConfigOpenAiKey) {
                                strings.openAiKeyLocalPlaceholder
                            } else {
                                strings.openAiKeyManualPlaceholder
                            }
                        )
                    },
                    visualTransformation = if (showOpenAiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showOpenAiKey = !showOpenAiKey }) {
                            Icon(
                                imageVector = if (showOpenAiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showOpenAiKey) strings.hideKeyContentDesc else strings.showKeyContentDesc,
                                tint = AmbientColors.TextMuted
                            )
                        }
                    },
                    singleLine = true,
                    colors = settingsTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = strings.sceneArtStyleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary
                )
                AiVisualStyleSelectorGrid(
                    selectedStyle = aiVisualStyle,
                    onSelectStyle = { aiVisualStyle = it },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        onSaveAndRegenerateAiBackdrop(buildUpdatedSettings())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmbientColors.AccentWarm
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.generateNewAiSceneButton, color = AmbientColors.TextPrimary)
                }

                Text(
                    text = strings.aiDailyUsageSummaryFmt(aiDailyUsageCount, aiDailyAutoLimit),
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextMuted
                )

                HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))

                // 3. Lock Screen Wallpaper & Live Scene Sync
                SettingsSectionHeader(title = strings.sectionLockScreen)
                if (isLiveWallpaperActiveOnLockScreen || autoSyncLockScreenWallpaper) {
                    Text(
                        text = if (isLiveWallpaperActiveOnLockScreen) {
                            strings.lockScreenLiveActiveBadge
                        } else {
                            strings.lockScreenStaticSyncBadge
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLiveWallpaperActiveOnLockScreen) {
                            AmbientColors.WhatsAppBadge
                        } else {
                            AmbientColors.TextSecondary
                        }
                    )
                }
                SettingsToggleRow(
                    title = strings.autoSyncLockScreenTitle,
                    subtitle = strings.autoSyncLockScreenSubtitle,
                    checked = autoSyncLockScreenWallpaper,
                    onCheckedChange = { autoSyncLockScreenWallpaper = it }
                )
                SettingsToggleRow(
                    title = strings.lockScreenShowWeatherTitle,
                    subtitle = strings.lockScreenShowWeatherSubtitle,
                    checked = lockScreenShowWeatherOverlay,
                    onCheckedChange = { lockScreenShowWeatherOverlay = it }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveSettings(buildUpdatedSettings())
                            onSetLiveLockWallpaper()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = if (isLiveWallpaperActiveOnLockScreen) {
                                AmbientColors.WhatsAppBadge
                            } else {
                                AmbientColors.AccentSky
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLiveWallpaperActiveOnLockScreen) {
                                strings.liveWallpaperActiveButton
                            } else {
                                strings.setLiveLockWallpaperButton
                            },
                            color = AmbientColors.TextPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = { onSyncLockScreenNow(buildUpdatedSettings()) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = AmbientColors.AccentWarm
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.syncLockScreenNowButton, color = AmbientColors.TextPrimary)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val pt = isPortuguese(locale)
                    Text(
                        text = if (pt) "Modo de Abertura do App" else "App Startup Experience",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "No modo Auto, o celular abre como Papel de Parede Vivo (preservando o Pixel Launcher) e tablets abrem o Launcher completo."
                        } else {
                            "In Auto mode, phones open as the Live Wallpaper Studio (keeping Pixel Launcher) while tablets open the full Launcher."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppExperienceMode.entries.forEach { mode ->
                            LocationModeOption(
                                selected = appExperienceMode == mode,
                                label = mode.label(locale),
                                onClick = { appExperienceMode = mode }
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))

                // 4. Location configuration
                SettingsSectionHeader(title = strings.sectionWeatherLocation)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LocationModeOption(
                        selected = locationMode == LocationMode.AUTO_GPS,
                        label = strings.autoGpsOption,
                        onClick = { locationMode = LocationMode.AUTO_GPS }
                    )
                    LocationModeOption(
                        selected = locationMode == LocationMode.MANUAL_CITY,
                        label = strings.manualCityOption,
                        onClick = { locationMode = LocationMode.MANUAL_CITY }
                    )
                    LocationModeOption(
                        selected = locationMode == LocationMode.MANUAL_COORDINATES,
                        label = strings.manualCoordinatesOption,
                        onClick = { locationMode = LocationMode.MANUAL_COORDINATES }
                    )
                }

                when (locationMode) {
                    LocationMode.AUTO_GPS -> {
                        if (!hasLocationPermission) {
                            OutlinedButton(
                                onClick = onRequestLocationPermission,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentSky
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.requestLocationPermissionButton, color = AmbientColors.AccentSky)
                            }
                        } else {
                            Text(
                                text = strings.locationPermissionActiveLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.WhatsAppBadge
                            )
                        }
                    }

                    LocationMode.MANUAL_CITY -> {
                        OutlinedTextField(
                            value = manualCity,
                            onValueChange = { manualCity = it },
                            label = { Text(strings.cityNameLabel) },
                            placeholder = { Text(strings.cityNamePlaceholder) },
                            singleLine = true,
                            colors = settingsTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    LocationMode.MANUAL_COORDINATES -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = manualLatText,
                                onValueChange = { manualLatText = it },
                                label = { Text(strings.latitudeLabel) },
                                placeholder = { Text("53.3498") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = settingsTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualLonText,
                                onValueChange = { manualLonText = it },
                                label = { Text(strings.longitudeLabel) },
                                placeholder = { Text("-6.2603") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = settingsTextFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))

                // 4. Clock and Display behavior
                SettingsSectionHeader(title = strings.sectionScreenAndClock)
                SettingsToggleRow(
                    title = strings.use24HourClockTitle,
                    subtitle = strings.use24HourClockSubtitle,
                    checked = use24HourClock,
                    onCheckedChange = { use24HourClock = it }
                )
                SettingsToggleRow(
                    title = strings.autoNightDimmingTitle,
                    subtitle = strings.autoNightDimmingSubtitle,
                    checked = autoNightDimming,
                    onCheckedChange = { autoNightDimming = it }
                )

                val context = androidx.compose.ui.platform.LocalContext.current
                val pt = isPortuguese(locale)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (pt) "Navegação da Home (Celular)" else "Home Navigation Mode (Phone)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Alterne entre rolagem vertical e páginas horizontais preservando os dois layouts"
                        } else {
                            "Switch between vertical scrolling and horizontal pages while keeping both layouts"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeLayoutMode.entries.forEach { mode ->
                            val selected = homeLayoutMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { homeLayoutMode = mode },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (mode == HomeLayoutMode.VERTICAL_SCROLL) {
                                            Icons.Rounded.ViewStream
                                        } else {
                                            Icons.Rounded.ViewCarousel
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = mode.label(locale),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.22f),
                                    selectedLabelColor = AmbientColors.AccentSky,
                                    selectedLeadingIconColor = AmbientColors.AccentSky
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                val isSwipeGestureEnabled = remember(context) {
                    LauncherGestureAccessibilityService.isConnected.value ||
                        LauncherGestureAccessibilityService.isServiceEnabled(context)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = if (isSwipeGestureEnabled) AmbientColors.AccentSky else AmbientColors.AccentWarm
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSwipeGestureEnabled) {
                                if (pt) "Deslizar para Notificações (Ativo)" else "Swipe-Down Notifications (Active)"
                            } else {
                                if (pt) "Ativar Deslizar para Notificações" else "Enable Swipe-Down Notifications"
                            },
                            color = AmbientColors.TextPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenDefaultHomeSettings,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = if (isDefaultHomeLauncher) AmbientColors.AccentSky else AmbientColors.AccentWarm
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDefaultHomeLauncher) {
                                strings.defaultLauncherActiveButton
                            } else {
                                strings.setAsDefaultLauncherButton
                            },
                            color = AmbientColors.TextPrimary
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.65f))

                OtaUpdatesSettingsSection(pt = pt)
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRefreshWeatherNow,
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.refreshWeatherNowButton, color = AmbientColors.TextPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancelButton, color = AmbientColors.TextSecondary)
                    }
                    Button(
                        onClick = {
                            onSaveSettings(buildUpdatedSettings())
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmbientColors.AccentSky,
                            contentColor = AmbientColors.DeepNightNavy
                        ),
                        shape = CircleShape
                    ) {
                        Text(strings.saveButton, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun OtaUpdatesSettingsSection(pt: Boolean) {
    val context = LocalContext.current
    val otaState by OtaUpdateManager.state.collectAsState()

    LaunchedEffect(Unit) {
        if (otaState is OtaUpdateState.Idle) {
            OtaUpdateManager.checkForUpdates()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionHeader(if (pt) "Atualizações OTA" else "App Updates (OTA)")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(0.6.dp, AmbientColors.GlassBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) {
                            "Versão atual: v${BuildConfig.VERSION_NAME}"
                        } else {
                            "Current version: v${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = "github.com/$OTA_GITHUB_REPO_SLUG",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val isBusy = otaState is OtaUpdateState.Checking || otaState is OtaUpdateState.Downloading
                OutlinedButton(
                    onClick = { OtaUpdateManager.checkForUpdates() },
                    enabled = !isBusy,
                    shape = CircleShape
                ) {
                    if (otaState is OtaUpdateState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = AmbientColors.AccentSky
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = AmbientColors.AccentSky,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pt) "Verificar" else "Check",
                        color = AmbientColors.TextPrimary
                    )
                }
            }

            when (val state = otaState) {
                OtaUpdateState.Idle,
                OtaUpdateState.Checking -> {
                    if (state is OtaUpdateState.Checking) {
                        Text(
                            text = if (pt) "Verificando GitHub Releases…" else "Checking GitHub Releases…",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextSecondary
                        )
                    }
                }

                is OtaUpdateState.UpToDate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = AmbientColors.AccentSky,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (pt) {
                                "Você já está na versão mais recente (v${state.currentVersion})."
                            } else {
                                "You are on the latest version (v${state.currentVersion})."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextSecondary
                        )
                    }
                }

                is OtaUpdateState.UpdateAvailable -> {
                    val rel = state.release
                    val sizeMb = if (rel.apkSizeBytes > 0L) {
                        String.format("%.1f MB", rel.apkSizeBytes / (1024.0 * 1024.0))
                    } else {
                        ""
                    }
                    Text(
                        text = if (pt) {
                            "Nova versão disponível: ${rel.releaseTitle}" + if (sizeMb.isNotEmpty()) " ($sizeMb)" else ""
                        } else {
                            "Update available: ${rel.releaseTitle}" + if (sizeMb.isNotEmpty()) " ($sizeMb)" else ""
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.AccentSky
                    )
                    if (rel.releaseNotes.isNotBlank()) {
                        Text(
                            text = rel.releaseNotes.take(260),
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { OtaUpdateManager.downloadAndPromptInstall(context, rel) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmbientColors.AccentSky,
                            contentColor = AmbientColors.DeepNightNavy
                        ),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pt) "Baixar e Instalar" else "Download & Install",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is OtaUpdateState.Downloading -> {
                    val pct = (state.progressFraction * 100f).toInt().coerceIn(0, 100)
                    val dlMb = state.downloadedBytes / (1024.0 * 1024.0)
                    val totalMb = state.totalBytes / (1024.0 * 1024.0)
                    Text(
                        text = if (state.totalBytes > 0L) {
                            if (pt) {
                                "Baixando ${state.release.releaseTitle}… $pct% (${String.format("%.1f", dlMb)} / ${String.format("%.1f", totalMb)} MB)"
                            } else {
                                "Downloading ${state.release.releaseTitle}… $pct% (${String.format("%.1f", dlMb)} / ${String.format("%.1f", totalMb)} MB)"
                            }
                        } else {
                            if (pt) "Baixando atualização…" else "Downloading update…"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextSecondary
                    )
                    if (state.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { state.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = AmbientColors.AccentSky,
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = AmbientColors.AccentSky,
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }

                is OtaUpdateState.ReadyToInstall -> {
                    Text(
                        text = if (state.waitingForInstallPermission) {
                            if (pt) {
                                "Autorize 'Instalar apps desconhecidos' nas configurações do Android e toque abaixo para instalar."
                            } else {
                                "Allow 'Install unknown apps' in Android settings, then tap below to install."
                            }
                        } else {
                            if (pt) {
                                "Atualização ${state.release.releaseTitle} pronta para instalar."
                            } else {
                                "Update ${state.release.releaseTitle} downloaded and ready to install."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.waitingForInstallPermission) AmbientColors.AccentWarm else AmbientColors.AccentSky
                    )
                    Button(
                        onClick = {
                            OtaUpdateManager.installDownloadedApk(context, state.release, state.apkPath)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmbientColors.AccentSky,
                            contentColor = AmbientColors.DeepNightNavy
                        ),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pt) "Instalar Atualização" else "Install Update",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is OtaUpdateState.Error -> {
                    Text(
                        text = if (pt) {
                            "Erro ao verificar/baixar: ${state.message}"
                        } else {
                            "Update error: ${state.message}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.AccentWarm
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 0.75.sp,
            fontSize = 11.sp
        ),
        color = AmbientColors.AccentSky.copy(alpha = 0.88f)
    )
}

@Composable
private fun LocationModeOption(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White.copy(alpha = 0.05f) else Color.Transparent)
            .padding(vertical = 4.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = AmbientColors.AccentSky,
                unselectedColor = AmbientColors.TextMuted
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AmbientColors.TextPrimary
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = AmbientColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AmbientColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmbientColors.DeepNightNavy,
                checkedTrackColor = AmbientColors.AccentSky
            )
        )
    }
}

@Composable
private fun settingsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AmbientColors.AccentSky.copy(alpha = 0.85f),
    unfocusedBorderColor = AmbientColors.GlassBorder,
    focusedTextColor = AmbientColors.TextPrimary,
    unfocusedTextColor = AmbientColors.TextPrimary,
    focusedLabelColor = AmbientColors.AccentSky,
    unfocusedLabelColor = AmbientColors.TextMuted,
    focusedContainerColor = Color.White.copy(alpha = 0.04f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.03f)
)

@Composable
fun AiVisualStyleSelectorGrid(
    selectedStyle: AiVisualStyle,
    onSelectStyle: (AiVisualStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    BoxWithConstraints(modifier = modifier) {
        val cols = if (maxWidth < 460.dp) 1 else 2
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiVisualStyle.entries.chunked(cols).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { style ->
                        val selected = selectedStyle == style
                        val swatchColor = Color(style.swatchHex)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { onSelectStyle(style) }
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) swatchColor.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.035f)
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.6.dp,
                                    color = if (selected) swatchColor.copy(alpha = 0.72f) else AmbientColors.GlassBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label(locale),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = AmbientColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = style.tagline(locale),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                    color = if (selected) swatchColor else AmbientColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = swatchColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (cols == 2 && pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
