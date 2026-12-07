package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable

internal enum class WidgetCatalogCategory {
    DAILY,
    WEATHER,
    SENSORS
}

private enum class CatalogFilterTab {
    ALL,
    DAILY,
    WEATHER,
    SENSORS,
    ACTIVE
}

private val WIDGET_CATALOG_ORDER: List<WeatherWidgetKind> = listOf(
    WeatherWidgetKind.CLOCK_DATE,
    WeatherWidgetKind.CURRENT_WEATHER,
    WeatherWidgetKind.HOURLY_FORECAST,
    WeatherWidgetKind.CALENDAR,
    WeatherWidgetKind.GMAIL_INBOX,
    WeatherWidgetKind.ANDROID_STATUS_BAR,
    WeatherWidgetKind.DAILY_FORECAST,
    WeatherWidgetKind.RAIN_PER_MINUTE,
    WeatherWidgetKind.WIND_COMPASS,
    WeatherWidgetKind.AIR_QUALITY_POLLEN,
    WeatherWidgetKind.ATMOSPHERE_PRESSURE,
    WeatherWidgetKind.SUN_MOON_UV,
    WeatherWidgetKind.SNOW_FROST,
    WeatherWidgetKind.STORM_INSTABILITY,
    WeatherWidgetKind.MINI_BATTERY,
    WeatherWidgetKind.MINI_NETWORK_SIGNAL,
    WeatherWidgetKind.MINI_STORAGE,
    WeatherWidgetKind.MINI_MEMORY_RAM,
    WeatherWidgetKind.MINI_MEDIA_AUDIO,
    WeatherWidgetKind.MINI_ALTITUDE_FREEZE,
    WeatherWidgetKind.MINI_BARO_PRESSURE,
    WeatherWidgetKind.MINI_COMPASS_WIND,
    WeatherWidgetKind.MINI_LUX_SOLAR,
    WeatherWidgetKind.MINI_THERMAL_COMFORT,
    WeatherWidgetKind.MINI_AIR_DENSITY,
    WeatherWidgetKind.MINI_INCLINOMETER,
    WeatherWidgetKind.MINI_MAGNETOMETER,
    WeatherWidgetKind.MINI_MOTION_GFORCE
)

internal fun WeatherWidgetKind.catalogCategory(): WidgetCatalogCategory = when {
    isMiniSystemWidget -> WidgetCatalogCategory.SENSORS
    this == WeatherWidgetKind.CLOCK_DATE ||
        this == WeatherWidgetKind.CALENDAR ||
        this == WeatherWidgetKind.GMAIL_INBOX ||
        this == WeatherWidgetKind.ANDROID_STATUS_BAR -> WidgetCatalogCategory.DAILY
    else -> WidgetCatalogCategory.WEATHER
}

internal fun WeatherWidgetKind.catalogSortIndex(): Int {
    val idx = WIDGET_CATALOG_ORDER.indexOf(this)
    return if (idx >= 0) idx else Int.MAX_VALUE
}

@Composable
fun WidgetCatalogDialog(
    weatherWidgets: List<WeatherWidgetConfig>,
    showHomeDock: Boolean = false,
    onToggleHomeDock: (Boolean) -> Unit = {},
    onToggleWeatherWidget: (WeatherWidgetKind, Boolean) -> Unit,
    onSelectCalendarVisualStyle: (CalendarVisualStyle) -> Unit = {},
    onApplyPreset: (Set<WeatherWidgetKind>) -> Unit,
    onResetLayout: () -> Unit,
    onOpenGlobalStyle: () -> Unit = {},
    onPickAndroidWidget: () -> Unit,
    onPickHomeShortcuts: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(CatalogFilterTab.ALL) }
    var showPresetsMenu by remember { mutableStateOf(false) }

    val sortedWidgets = remember(weatherWidgets) {
        weatherWidgets.sortedBy { it.kind.catalogSortIndex() }
    }
    val enabledCount = remember(sortedWidgets) { sortedWidgets.count { it.enabled } }
    val fusionMiniWidgets = remember(sortedWidgets) { sortedWidgets.filter { it.kind.isMiniSensorFusionWidget } }
    val deviceMiniWidgets = remember(sortedWidgets) { sortedWidgets.filter { it.kind.isMiniDeviceInfoWidget } }
    val allFusionMiniEnabled = remember(fusionMiniWidgets) {
        fusionMiniWidgets.isNotEmpty() && fusionMiniWidgets.all { it.enabled }
    }
    val allDeviceMiniEnabled = remember(deviceMiniWidgets) {
        deviceMiniWidgets.isNotEmpty() && deviceMiniWidgets.all { it.enabled }
    }

    val filteredWidgets = remember(sortedWidgets, selectedTab, searchQuery, locale) {
        val q = searchQuery.trim()
        sortedWidgets.filter { config ->
            val matchesTab = when (selectedTab) {
                CatalogFilterTab.ALL -> true
                CatalogFilterTab.DAILY -> config.kind.catalogCategory() == WidgetCatalogCategory.DAILY
                CatalogFilterTab.WEATHER -> config.kind.catalogCategory() == WidgetCatalogCategory.WEATHER
                CatalogFilterTab.SENSORS -> config.kind.catalogCategory() == WidgetCatalogCategory.SENSORS
                CatalogFilterTab.ACTIVE -> config.enabled
            }
            if (!matchesTab) return@filter false
            if (q.isEmpty()) return@filter true
            config.kind.title(locale).contains(q, ignoreCase = true) ||
                config.kind.description(locale).contains(q, ignoreCase = true)
        }
    }
    val enabledCalendarInView = remember(filteredWidgets) {
        filteredWidgets.firstOrNull { it.kind == WeatherWidgetKind.CALENDAR && it.enabled }
    }

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { isCompactWidth ->
        // Compact Header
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
                        .clip(CircleShape)
                        .background(AmbientColors.AccentSky.copy(alpha = 0.14f))
                        .border(0.6.dp, AmbientColors.AccentSky.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column {
                    Text(
                        text = if (pt) "Adicionar Widgets" else "Add Widgets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pt) "$enabledCount ativos na tela inicial" else "$enabledCount active on home",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) { showPresetsMenu = true }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.65.dp, AmbientColors.GlassBorder, CircleShape)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = if (pt) "Predefinições" else "Presets",
                            tint = AmbientColors.AccentSky,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (pt) "Kits" else "Presets",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmbientColors.TextPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showPresetsMenu,
                        onDismissRequest = { showPresetsMenu = false },
                        containerColor = AmbientColors.DialogSurface
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = AmbientColors.AccentWarm)
                            },
                            text = { Text(strings.classicTrioPreset, color = AmbientColors.TextPrimary) },
                            onClick = {
                                showPresetsMenu = false
                                onApplyPreset(
                                    setOf(
                                        WeatherWidgetKind.CLOCK_DATE,
                                        WeatherWidgetKind.CURRENT_WEATHER,
                                        WeatherWidgetKind.HOURLY_FORECAST
                                    )
                                )
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = AmbientColors.AccentSky)
                            },
                            text = { Text(strings.enableAllPreset, color = AmbientColors.TextPrimary) },
                            onClick = {
                                showPresetsMenu = false
                                onApplyPreset(WeatherWidgetKind.entries.toSet())
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = AmbientColors.TextSecondary)
                            },
                            text = { Text(strings.hideAllPreset, color = AmbientColors.TextPrimary) },
                            onClick = {
                                showPresetsMenu = false
                                onApplyPreset(emptySet())
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AmbientColors.TextPrimary)
                            },
                            text = { Text(strings.resetLayoutPreset, color = AmbientColors.TextPrimary) },
                            onClick = {
                                showPresetsMenu = false
                                onResetLayout()
                            }
                        )
                        HorizontalDivider(color = AmbientColors.GlassBorder)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = AmbientColors.AccentWarm)
                            },
                            text = { Text(strings.styleAllWidgetsAction, color = AmbientColors.TextPrimary) },
                            onClick = {
                                showPresetsMenu = false
                                onOpenGlobalStyle()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ViewCarousel,
                                    contentDescription = null,
                                    tint = if (showHomeDock) AmbientColors.AccentWarm else AmbientColors.AccentSky
                                )
                            },
                            text = {
                                Text(
                                    if (showHomeDock) strings.removeHomeDockAction else strings.addHomeDockAction,
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showPresetsMenu = false
                                onToggleHomeDock(!showHomeDock)
                            }
                        )
                        HorizontalDivider(color = AmbientColors.GlassBorder)
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Terrain, contentDescription = null, tint = Color(0xFF7DD3FC))
                            },
                            text = {
                                Text(
                                    if (pt) {
                                        if (allFusionMiniEnabled) "Ocultar Fusão Sensores" else "Kit Sensores + Clima"
                                    } else {
                                        if (allFusionMiniEnabled) "Hide Sensor Fusion" else "Add Sensor Fusion Kit"
                                    },
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showPresetsMenu = false
                                val targetEnabled = !allFusionMiniEnabled
                                fusionMiniWidgets.forEach { onToggleWeatherWidget(it.kind, targetEnabled) }
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = AmbientColors.AccentWarm)
                            },
                            text = {
                                Text(
                                    if (pt) {
                                        if (allDeviceMiniEnabled) "Ocultar Mini Sistema" else "Kit Mini Sistema"
                                    } else {
                                        if (allDeviceMiniEnabled) "Hide Device Minis" else "Add Device Mini Kit"
                                    },
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showPresetsMenu = false
                                val targetEnabled = !allDeviceMiniEnabled
                                deviceMiniWidgets.forEach { onToggleWeatherWidget(it.kind, targetEnabled) }
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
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
                        contentDescription = strings.closeContentDesc,
                        tint = AmbientColors.TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        WidgetPickerSearchBar(
            query = searchQuery,
            placeholder = if (pt) "Buscar widgets…" else "Search widgets…",
            clearContentDesc = strings.clearSearchContentDesc,
            onQueryChange = { searchQuery = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        val tabs = remember(pt, enabledCount) {
            listOf(
                CatalogFilterTab.ALL to if (pt) "Todos" else "All",
                CatalogFilterTab.DAILY to if (pt) "Dia a Dia" else "Daily",
                CatalogFilterTab.WEATHER to if (pt) "Clima" else "Weather",
                CatalogFilterTab.SENSORS to if (pt) "Sensores" else "Sensors",
                CatalogFilterTab.ACTIVE to if (pt) "Ativos ($enabledCount)" else "Active ($enabledCount)"
            )
        }
        WidgetPickerFilterRow(
            tabs = tabs,
            selectedTab = selectedTab,
            keyOf = { it.name },
            onSelectTab = { selectedTab = it }
        )

        if (enabledCalendarInView != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (pt) "Calendário:" else "Calendar:",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextMuted
                )
                CalendarVisualStyle.entries.forEach { variation ->
                    val selected = enabledCalendarInView.calendarVisualStyle == variation
                    Box(
                        modifier = Modifier
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) { onSelectCalendarVisualStyle(variation) }
                            .clip(CircleShape)
                            .background(
                                if (selected) AmbientColors.AccentSky.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = 0.045f)
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (selected) AmbientColors.AccentSky.copy(alpha = 0.52f) else AmbientColors.GlassBorder,
                                shape = CircleShape
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = variation.label(locale),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredWidgets.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedTab == CatalogFilterTab.ACTIVE && searchQuery.isBlank()) {
                        if (pt) "Nenhum widget ativo no momento" else "No widgets active right now"
                    } else {
                        if (pt) "Nenhum widget encontrado" else "No matching widgets found"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isCompactWidth) 2 else 3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(filteredWidgets, key = { it.kind.name }) { widget ->
                    WidgetCatalogPreviewTile(
                        title = widget.kind.title(locale),
                        isActive = widget.enabled,
                        onClick = { onToggleWeatherWidget(widget.kind, !widget.enabled) }
                    ) {
                        WeatherWidgetMiniaturePreview(config = widget)
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.65f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetPickerFooterPill(
                icon = Icons.Rounded.Widgets,
                label = if (pt) "Sistema" else "Android",
                accent = AmbientColors.AccentSky,
                onClick = {
                    onDismiss()
                    onPickAndroidWidget()
                }
            )
            WidgetPickerFooterPill(
                icon = Icons.Rounded.Apps,
                label = if (pt) "Atalho App" else "App",
                accent = AmbientColors.AccentWarm,
                onClick = {
                    onDismiss()
                    onPickHomeShortcuts()
                }
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmbientColors.AccentSky,
                    contentColor = AmbientColors.DeepNightNavy
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(strings.doneButton, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
internal fun WidgetPickerSheetScaffold(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(isCompactWidth: Boolean) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .zIndex(135f)
            .fillMaxSize()
            .background(Color(0xA8040916))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val isCompactWidth = maxWidth < 680.dp
        val dialogShape = if (isCompactWidth) {
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        } else {
            RoundedCornerShape(28.dp)
        }

        Column(
            modifier = Modifier
                .then(
                    if (isCompactWidth) {
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    } else {
                        Modifier
                            .displayCutoutPadding()
                            .padding(20.dp)
                            .widthIn(max = 820.dp)
                            .heightIn(max = 700.dp)
                            .fillMaxWidth()
                    }
                )
                .imePadding()
                .flagshipSheetSurface(dialogShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            if (isCompactWidth) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 10.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                )
            }
            content(isCompactWidth)
        }
    }
}

@Composable
internal fun WidgetPickerSearchBar(
    query: String,
    placeholder: String,
    clearContentDesc: String,
    onQueryChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.65.dp, AmbientColors.GlassBorder, CircleShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = AmbientColors.TextMuted,
            modifier = Modifier.size(17.dp)
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = AmbientColors.TextPrimary,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(AmbientColors.AccentSky),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false
                    ) {
                        onQueryChange("")
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = clearContentDesc,
                    tint = AmbientColors.TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
internal fun <T> WidgetPickerFilterRow(
    tabs: List<Pair<T, String>>,
    selectedTab: T,
    keyOf: (T) -> String,
    onSelectTab: (T) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(tabs, key = { keyOf(it.first) }) { (tab, label) ->
            val selected = selectedTab == tab
            Box(
                modifier = Modifier
                    .tactileClickable(
                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false
                    ) { onSelectTab(tab) }
                    .clip(CircleShape)
                    .background(
                        if (selected) AmbientColors.AccentSky.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.045f)
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (selected) AmbientColors.AccentSky.copy(alpha = 0.48f) else AmbientColors.GlassBorder,
                        shape = CircleShape
                    )
                    .padding(horizontal = 13.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) AmbientColors.AccentSky else AmbientColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun WidgetPickerFooterPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.10f))
            .border(0.75.dp, accent.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            maxLines = 1
        )
    }
}
