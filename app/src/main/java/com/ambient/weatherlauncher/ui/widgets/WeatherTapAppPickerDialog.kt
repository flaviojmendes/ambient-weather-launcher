package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.EcosystemThemeStudioDialog
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import java.util.Locale
import kotlin.math.roundToInt

private val WEATHER_APP_KEYWORDS = listOf(
    "weather", "clima", "tempo", "meteo", "forecast", "windy", "breezy",
    "accuweather", "carrot", "rain", "chuva", "storm", "overdrop", "weawow",
    "todayweather", "yr.no", "1weather", "tomorrow", "ventusky", "flowx"
)

fun isWeatherAppCandidate(app: LaunchableApp): Boolean {
    val haystack = "${app.label} ${app.packageName}".lowercase(Locale.ROOT)
    return WEATHER_APP_KEYWORDS.any { keyword -> haystack.contains(keyword) }
}

fun supportsConfigurableTapApp(kind: WeatherWidgetKind): Boolean {
    if (kind == WeatherWidgetKind.GMAIL_INBOX) return false
    if (kind == WeatherWidgetKind.CALENDAR) return false
    if (kind == WeatherWidgetKind.ANDROID_STATUS_BAR) return false
    if (kind.isMiniSystemWidget) return false
    return true
}

fun resolveWeatherWidgetTapApp(
    config: WeatherWidgetConfig,
    installedApps: List<LaunchableApp>
): LaunchableApp? {
    val key = config.tapAppKey?.takeIf { it.isNotBlank() } ?: return null
    return installedApps.firstOrNull { it.stableKey == key }
        ?: installedApps.firstOrNull { it.packageName == key }
}

fun sortAppsWithWeatherFirst(
    apps: List<LaunchableApp>,
    query: String
): Pair<List<LaunchableApp>, List<LaunchableApp>> {
    val needle = query.trim().lowercase(Locale.ROOT)
    val filtered = if (needle.isEmpty()) {
        apps
    } else {
        apps.filter { app ->
            app.label.lowercase(Locale.ROOT).contains(needle) ||
                app.packageName.lowercase(Locale.ROOT).contains(needle)
        }
    }.sortedBy { it.label.lowercase(Locale.ROOT) }

    val weatherCandidates = filtered.filter(::isWeatherAppCandidate)
    val weatherKeys = weatherCandidates.mapTo(HashSet()) { it.stableKey }
    val others = filtered.filterNot { it.stableKey in weatherKeys }
    return weatherCandidates to others
}

@Composable
fun WeatherTapAppPickerDialog(
    widgetTitle: String,
    selectedAppKey: String?,
    installedApps: List<LaunchableApp>,
    onSelectAppKey: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val spec = AmbientColors.currentSpec
    var searchQuery by remember { mutableStateOf("") }

    val (suggestedWeatherApps, otherApps) = remember(installedApps, searchQuery) {
        sortAppsWithWeatherFirst(installedApps, searchQuery)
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
                        .liquidGlassSurface(
                            shape = CircleShape,
                            tintColor = spec.accentPrimary,
                            surfaceAlpha = 0.22f,
                            highlightIntensity = 0.45f,
                            accentRim = spec.accentPrimary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = spec.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (pt) "App ao tocar no widget" else "Weather Tap Action",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = spec.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pt) "Escolha o que abre ao clicar em $widgetTitle" else "Choose what opens when tapping $widgetTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeContentDesc,
                    tint = spec.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        WidgetPickerSearchBar(
            query = searchQuery,
            placeholder = if (pt) "Buscar app instalado..." else "Search installed apps...",
            clearContentDesc = strings.clearSearchContentDesc,
            onQueryChange = { searchQuery = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item(key = "builtin_default") {
                val isSelected = selectedAppKey.isNullOrBlank()
                val shape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 18).dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileClickable(
                            pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) {
                            onSelectAppKey(null)
                            onDismiss()
                        }
                        .clip(shape)
                        .background(
                            if (isSelected) spec.accentPrimary.copy(alpha = 0.18f)
                            else spec.glassCardBg
                        )
                        .border(
                            width = if (isSelected) 1.1.dp else 0.75.dp,
                            color = if (isSelected) spec.accentPrimary.copy(alpha = 0.65f) else spec.glassBorder,
                            shape = shape
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(spec.accentPrimary.copy(alpha = 0.20f))
                            .border(0.75.dp, spec.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (pt) "Previsão Integrada (Padrão)" else "Built-in Weather Forecast (Default)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = spec.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (pt) "Abre o painel detalhado do launcher" else "Opens the launcher's detailed weather dossier",
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (suggestedWeatherApps.isNotEmpty()) {
                item(key = "header_weather") {
                    Text(
                        text = if (pt) "APPS DE CLIMA" else "WEATHER APPS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = spec.accentPrimary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                    )
                }
                items(suggestedWeatherApps, key = { "w_${it.stableKey}" }) { app ->
                    TapAppRowItem(
                        app = app,
                        selected = selectedAppKey == app.stableKey || selectedAppKey == app.packageName,
                        onClick = {
                            onSelectAppKey(app.stableKey)
                            onDismiss()
                        }
                    )
                }
            }

            if (otherApps.isNotEmpty()) {
                item(key = "header_all") {
                    Text(
                        text = if (pt) "TODOS OS APPS" else "ALL INSTALLED APPS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = spec.textMuted,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                    )
                }
                items(otherApps, key = { "a_${it.stableKey}" }) { app ->
                    TapAppRowItem(
                        app = app,
                        selected = selectedAppKey == app.stableKey || selectedAppKey == app.packageName,
                        onClick = {
                            onSelectAppKey(app.stableKey)
                            onDismiss()
                        }
                    )
                }
            }

            if (suggestedWeatherApps.isEmpty() && otherApps.isEmpty()) {
                item(key = "empty_apps") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (pt) "Nenhum app encontrado" else "No matching apps found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = spec.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TapAppRowItem(
    app: LaunchableApp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val iconBitmap = rememberAppIconBitmap(app)
    val shape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 16).dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(shape)
            .background(
                if (selected) spec.accentPrimary.copy(alpha = 0.18f)
                else Color.White.copy(alpha = 0.04f)
            )
            .border(
                width = if (selected) 1.dp else 0.6.dp,
                color = if (selected) spec.accentPrimary.copy(alpha = 0.58f) else spec.glassBorder.copy(alpha = 0.7f),
                shape = shape
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = spec.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = spec.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = spec.accentPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun WidgetConfigStyleSheet(
    title: String,
    activeTheme: EcosystemTheme,
    frameStyle: WidgetFrameStyle,
    contentTint: WidgetContentTint,
    backgroundOpacity: Float,
    cornerRadiusDp: Int,
    contentScale: Float,
    stripInternalBackground: Boolean? = null,
    calendarVisualStyle: CalendarVisualStyle? = null,
    tapActionConfig: WeatherWidgetConfig? = null,
    installedApps: List<LaunchableApp> = emptyList(),
    onChangeFrameStyle: (WidgetFrameStyle) -> Unit,
    onChangeContentTint: (WidgetContentTint) -> Unit,
    onChangeOpacity: (Float) -> Unit,
    onChangeCornerRadius: (Int) -> Unit,
    onChangeContentScale: (Float) -> Unit,
    onToggleStripBackground: ((Boolean) -> Unit)? = null,
    onChangeCalendarVisualStyle: ((CalendarVisualStyle) -> Unit)? = null,
    onChangeTapAppKey: ((String?) -> Unit)? = null,
    onMatchCurrentTheme: () -> Unit,
    onSelectEcosystemTheme: (EcosystemTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val spec = AmbientColors.currentSpec

    var showThemeStudio by remember { mutableStateOf(false) }
    var showTapAppPicker by remember { mutableStateOf(false) }

    if (showThemeStudio) {
        EcosystemThemeStudioDialog(
            currentTheme = activeTheme,
            onSelectTheme = onSelectEcosystemTheme,
            onDismiss = { showThemeStudio = false }
        )
        return
    }

    if (showTapAppPicker && tapActionConfig != null && onChangeTapAppKey != null) {
        WeatherTapAppPickerDialog(
            widgetTitle = title,
            selectedAppKey = tapActionConfig.tapAppKey,
            installedApps = installedApps,
            onSelectAppKey = onChangeTapAppKey,
            onDismiss = { showTapAppPicker = false }
        )
        return
    }

    val cardShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 18).dp)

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
                        .liquidGlassSurface(
                            shape = CircleShape,
                            tintColor = spec.accentPrimary,
                            surfaceAlpha = 0.22f,
                            highlightIntensity = 0.45f,
                            accentRim = spec.accentPrimary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = spec.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = spec.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pt) "Tema: ${activeTheme.label(locale)}" else "Theme: ${activeTheme.label(locale)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeContentDesc,
                    tint = spec.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Weather Widget Tap Action Picker (when applicable)
            if (tapActionConfig != null && supportsConfigurableTapApp(tapActionConfig.kind) && onChangeTapAppKey != null) {
                val resolvedApp = remember(tapActionConfig.tapAppKey, installedApps) {
                    resolveWeatherWidgetTapApp(tapActionConfig, installedApps)
                }
                val resolvedIcon = rememberAppIconBitmap(resolvedApp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileClickable(
                            pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { showTapAppPicker = true }
                        .clip(cardShape)
                        .background(spec.accentPrimary.copy(alpha = 0.12f))
                        .border(0.85.dp, spec.accentPrimary.copy(alpha = 0.42f), cardShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (pt) "APP AO CLICAR NO WIDGET" else "APP ON WIDGET TAP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = spec.accentPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(spec.glassCardHighlight),
                            contentAlignment = Alignment.Center
                        ) {
                            if (resolvedIcon != null) {
                                Image(
                                    bitmap = resolvedIcon,
                                    contentDescription = resolvedApp?.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = spec.accentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedApp?.label
                                    ?: if (pt) "Previsão Integrada" else "Built-in Weather Forecast",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = spec.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (resolvedApp != null) {
                                    if (pt) "Toque para trocar ou restaurar padrão" else "Tap to change or restore built-in view"
                                } else {
                                    if (pt) "Toque para escolher qualquer app instalado" else "Tap to choose any installed app"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = spec.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Calendar Visual Style Picker (when Calendar widget)
            if (calendarVisualStyle != null && onChangeCalendarVisualStyle != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (pt) "MODO DO CALENDÁRIO" else "CALENDAR LAYOUT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = spec.textMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalendarVisualStyle.entries.forEach { style ->
                            val selected = style == calendarVisualStyle
                            StyleChoiceChip(
                                label = style.label(locale),
                                selected = selected,
                                onClick = { onChangeCalendarVisualStyle(style) }
                            )
                        }
                    }
                }
            }

            // 3. Android AppWidget Theme Integration Toggle
            if (stripInternalBackground != null && onToggleStripBackground != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(spec.glassCardBg)
                        .border(0.75.dp, spec.glassBorder, cardShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(spec.accentPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (pt) "Integrar fundo ao tema" else "Blend Widget Background",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = spec.textPrimary
                        )
                        Text(
                            text = if (pt) "Remove fundo original do app para usar a moldura do tema" else "Strips stock app background so the chosen theme frame shines through",
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textMuted
                        )
                    }
                    Switch(
                        checked = stripInternalBackground,
                        onCheckedChange = onToggleStripBackground,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = spec.deepBackdrop,
                            checkedTrackColor = spec.accentPrimary
                        )
                    )
                }
            }

            // 4. Frame Style
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (pt) "MOLDURA" else "FRAME STYLE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = spec.textMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetFrameStyle.entries.forEach { style ->
                        StyleChoiceChip(
                            label = style.label(locale),
                            selected = style == frameStyle,
                            onClick = { onChangeFrameStyle(style) }
                        )
                    }
                }
            }

            // 5. Content Tint
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (pt) "COR DO CONTEÚDO" else "CONTENT TINT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = spec.textMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetContentTint.entries.forEach { tint ->
                        val tintLabel = if (tint == WidgetContentTint.ORIGINAL) {
                            if (pt) "Tema" else "Theme"
                        } else {
                            tint.label(locale)
                        }
                        StyleChoiceChip(
                            label = tintLabel,
                            selected = tint == contentTint,
                            onClick = { onChangeContentTint(tint) }
                        )
                    }
                }
            }

            // 6. Sliders: Opacity, Corner Radius, Scale
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(spec.glassCardBg)
                    .border(0.75.dp, spec.glassBorder, cardShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WidgetStyleSliderRow(
                    label = if (pt) "Opacidade" else "Opacity",
                    valueText = "${(backgroundOpacity * 100).roundToInt()}%",
                    value = backgroundOpacity,
                    range = 0f..1f,
                    onValueChange = onChangeOpacity
                )
                WidgetStyleSliderRow(
                    label = if (pt) "Cantos" else "Corner Radius",
                    valueText = "${cornerRadiusDp}dp",
                    value = cornerRadiusDp.toFloat(),
                    range = 0f..36f,
                    onValueChange = { onChangeCornerRadius(it.roundToInt()) }
                )
                WidgetStyleSliderRow(
                    label = if (pt) "Escala" else "Content Scale",
                    valueText = "${(contentScale * 100).roundToInt()}%",
                    value = contentScale,
                    range = 0.75f..1.35f,
                    onValueChange = onChangeContentScale
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = spec.glassBorder.copy(alpha = 0.65f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetPickerFooterPill(
                icon = Icons.Rounded.Palette,
                label = if (pt) "Temas" else "Themes",
                accent = spec.accentPrimary,
                onClick = { showThemeStudio = true }
            )
            WidgetPickerFooterPill(
                icon = Icons.Rounded.Refresh,
                label = if (pt) "Usar tema" else "Sync theme",
                accent = spec.accentSecondary,
                onClick = onMatchCurrentTheme
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = spec.accentPrimary,
                    contentColor = spec.deepBackdrop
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
private fun StyleChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    Box(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(
                if (selected) spec.accentPrimary.copy(alpha = 0.20f)
                else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) spec.accentPrimary.copy(alpha = 0.65f) else spec.glassBorder,
                shape = CircleShape
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) spec.accentPrimary else spec.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetStyleSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val spec = AmbientColors.currentSpec
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = spec.textSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = spec.accentPrimary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = spec.accentPrimary,
                activeTrackColor = spec.accentPrimary,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}
