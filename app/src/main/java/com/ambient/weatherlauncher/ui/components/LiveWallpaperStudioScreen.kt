package com.ambient.weatherlauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.AiGenerationStatus
import com.ambient.weatherlauncher.data.model.AiVisualStyle
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LiveWallpaperOverlayMode
import com.ambient.weatherlauncher.data.model.LocationMode
import com.ambient.weatherlauncher.ui.canvas.SkyPhase
import com.ambient.weatherlauncher.ui.canvas.WeatherAtmosphereCanvas
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import com.ambient.weatherlauncher.viewmodel.WeatherSyncStatus
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveWallpaperStudioScreen(
    uiState: DashboardUiState,
    onApplyLiveWallpaper: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onSelectAiVisualStyle: (AiVisualStyle) -> Unit,
    onRegenerateAiBackdrop: () -> Unit,
    onUpdateLiveWallpaperSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSelectAppExperienceMode: (AppExperienceMode) -> Unit,
    onOpenFullLauncherForSession: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val settings = uiState.settings
    val weather = uiState.weather
    val isActiveHome = uiState.isLiveWallpaperActiveOnHomeScreen
    val isActiveLock = uiState.isLiveWallpaperActiveOnLockScreen
    val isActiveAnywhere = isActiveHome || isActiveLock

    var cleanPreviewMode by remember { mutableStateOf(false) }

    val skyPhase = remember(weather) {
        WeatherSkyPalettes.compute(weather, System.currentTimeMillis() / 1000L).phase
    }
    val phaseLabel = when (skyPhase) {
        SkyPhase.DAWN -> if (pt) "Amanhecer" else "Dawn"
        SkyPhase.DAY -> if (pt) "Dia" else "Day"
        SkyPhase.SUNSET -> if (pt) "Entardecer" else "Sunset"
        SkyPhase.NIGHT -> if (pt) "Noite" else "Night"
    }

    val statusText = when {
        isActiveHome && isActiveLock -> if (pt) "Ativo: Início e Bloqueio" else "Active: Home & Lock"
        isActiveHome -> if (pt) "Ativo no Pixel Home" else "Active on Home"
        isActiveLock -> if (pt) "Ativo no Bloqueio" else "Active on Lock Screen"
        else -> if (pt) "Não aplicado" else "Not applied yet"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WeatherAtmosphereCanvas(
            weather = weather,
            aiBackdropPath = uiState.aiBackdrop?.filePath,
            enableAiBackdrop = settings.enableAiBackdrop,
            modifier = Modifier.fillMaxSize()
        )

        if (settings.liveWallpaperIconContrastScrim > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040814).copy(alpha = settings.liveWallpaperIconContrastScrim.coerceIn(0f, 0.45f)))
            )
        }

        AnimatedVisibility(
            visible = !cleanPreviewMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .displayCutoutPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (pt) "Estúdio Papel Vivo" else "Weather Live Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = AmbientColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActiveAnywhere) AmbientColors.WhatsAppBadge
                                        else AmbientColors.AccentWarm
                                    )
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActiveAnywhere) AmbientColors.WhatsAppBadge else AmbientColors.AccentWarm
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { cleanPreviewMode = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AmbientColors.GlassPanelBg.copy(alpha = 0.78f))
                                .border(1.dp, AmbientColors.GlassBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = if (pt) "Visualizar tela cheia" else "Preview full screen",
                                tint = AmbientColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AmbientColors.GlassPanelBg.copy(alpha = 0.78f))
                                .border(1.dp, AmbientColors.GlassBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsContentDesc,
                                tint = AmbientColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Live Weather + Apply CTA Card
                StudioGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = weather?.let { "${it.tempCelsius.roundToInt()}° • ${it.cityName}" }
                                    ?: strings.locationPending,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AmbientColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (weather != null) {
                                    "${weather.weatherDescription.replaceFirstChar { it.titlecase(locale) }} • $phaseLabel"
                                } else {
                                    phaseLabel
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = onRefreshWeather) {
                            if (uiState.syncStatus is WeatherSyncStatus.Syncing) {
                                CircularProgressIndicator(
                                    color = AmbientColors.AccentSky,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = strings.refreshWeatherContentDesc,
                                    tint = AmbientColors.AccentSky
                                )
                            }
                        }
                    }

                    if (!uiState.hasLocationPermission && settings.locationMode == LocationMode.AUTO_GPS) {
                        OutlinedButton(
                            onClick = onRequestLocationPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = AmbientColors.AccentSky
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.requestLocationPermissionButton, color = AmbientColors.AccentSky)
                        }
                    }

                    Button(
                        onClick = onApplyLiveWallpaper,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmbientColors.AccentSky,
                            contentColor = AmbientColors.DeepNightNavy
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isActiveAnywhere) {
                                if (pt) "Ajustar / Reaplicar Papel Vivo" else "Adjust / Reapply Live Wallpaper"
                            } else {
                                if (pt) "Aplicar como Papel de Parede Vivo" else "Apply Live Wallpaper"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = if (pt) {
                            "Mantenha o Pixel Launcher ativo e atualize o clima e as cenas automaticamente em segundo plano."
                        } else {
                            "Keep using Pixel Launcher as Home while weather effects, parallax, and AI skies update automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                }

                // AI Backdrop Studio Card
                StudioGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pt) "Cenário Vivo com IA" else "AI Atmospheric Backdrop",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AmbientColors.TextPrimary
                            )
                            Text(
                                text = strings.aiDailyUsageSummaryFmt(uiState.aiDailyUsageCount, uiState.aiDailyAutoLimit),
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextMuted
                            )
                        }
                        Switch(
                            checked = settings.enableAiBackdrop,
                            onCheckedChange = { enabled ->
                                onUpdateLiveWallpaperSettings { it.copy(enableAiBackdrop = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AmbientColors.AccentSky
                            )
                        )
                    }

                    if (settings.enableAiBackdrop) {
                        AiVisualStyleSelectorGrid(
                            selectedStyle = settings.aiVisualStyle,
                            onSelectStyle = onSelectAiVisualStyle,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val isGenerating = uiState.aiStatus is AiGenerationStatus.Generating
                        OutlinedButton(
                            onClick = {
                                if (uiState.hasEffectiveOpenAiKey) {
                                    onRegenerateAiBackdrop()
                                } else {
                                    onOpenSettings()
                                }
                            },
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    color = AmbientColors.AccentWarm,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.generatingAiScene, color = AmbientColors.AccentWarm)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentWarm
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.hasEffectiveOpenAiKey) {
                                        strings.generateNewAiSceneButton
                                    } else {
                                        if (pt) "Configurar Chave OpenAI para Gerar" else "Configure OpenAI Key to Generate"
                                    },
                                    color = AmbientColors.TextPrimary
                                )
                            }
                        }

                        when (val status = uiState.aiStatus) {
                            is AiGenerationStatus.Error -> Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.AccentDanger
                            )
                            is AiGenerationStatus.DailyAutoLimitReached -> Text(
                                text = strings.aiDailyUsageSummaryFmt(status.usedCount, status.limit),
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.AccentWarm
                            )
                            else -> Unit
                        }
                    }
                }

                // Pixel Launcher Tuning Card
                StudioGlassCard {
                    Text(
                        text = if (pt) "Ajustes para Pixel Launcher" else "Pixel Launcher Tuning",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (pt) "Paralaxe entre Páginas" else "Home Page Parallax",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = AmbientColors.TextPrimary
                            )
                            Text(
                                text = if (pt) {
                                    "Move o cenário e partículas suavemente ao deslizar páginas"
                                } else {
                                    "Gently pans scene depth and atmosphere across pages"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextMuted
                            )
                        }
                        Switch(
                            checked = settings.liveWallpaperParallaxEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateLiveWallpaperSettings { it.copy(liveWallpaperParallaxEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AmbientColors.AccentSky
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (pt) "Cartão de Clima na Tela" else "Weather Summary Pill Overlay",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = AmbientColors.TextPrimary
                        )
                        Text(
                            text = if (pt) {
                                "'Só Bloqueio' mantém os ícones do Pixel Launcher limpos na tela inicial"
                            } else {
                                "'Lock Screen Only' keeps Pixel Launcher unobstructed while showing weather on lock"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveWallpaperOverlayMode.entries.forEach { mode ->
                                val selected = settings.liveWallpaperOverlayMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateLiveWallpaperSettings {
                                            it.copy(
                                                liveWallpaperOverlayMode = mode,
                                                lockScreenShowWeatherOverlay = mode != LiveWallpaperOverlayMode.OFF
                                            )
                                        }
                                    },
                                    label = { Text(mode.label(locale), fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.22f),
                                        selectedLabelColor = AmbientColors.AccentSky
                                    )
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (pt) "Contraste para Ícones" else "Icon Legibility Scrim",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = AmbientColors.TextPrimary
                            )
                            Text(
                                text = "${(settings.liveWallpaperIconContrastScrim * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmbientColors.AccentSky
                            )
                        }
                        Slider(
                            value = settings.liveWallpaperIconContrastScrim.coerceIn(0f, 0.45f),
                            onValueChange = { v ->
                                onUpdateLiveWallpaperSettings {
                                    it.copy(liveWallpaperIconContrastScrim = v.coerceIn(0f, 0.45f))
                                }
                            },
                            valueRange = 0f..0.45f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmbientColors.AccentSky,
                                activeTrackColor = AmbientColors.AccentSky
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (pt) "Intensidade de Chuva / Partículas" else "Atmosphere Motion Intensity",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = AmbientColors.TextPrimary
                        )
                        val motionOptions = listOf(
                            0.6f to (if (pt) "Suave (0.6x)" else "Calm (0.6x)"),
                            1.0f to (if (pt) "Equilibrado (1.0x)" else "Balanced (1.0x)"),
                            1.35f to (if (pt) "Intenso (1.35x)" else "Vivid (1.35x)")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            motionOptions.forEach { (value, label) ->
                                val selected = abs(settings.liveWallpaperAnimationIntensity - value) < 0.12f
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateLiveWallpaperSettings {
                                            it.copy(liveWallpaperAnimationIntensity = value)
                                        }
                                    },
                                    label = { Text(label, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.22f),
                                        selectedLabelColor = AmbientColors.AccentSky
                                    )
                                )
                            }
                        }
                    }
                }

                // Tablet Launcher Mode switcher / Open Full Launcher option
                StudioGlassCard {
                    Text(
                        text = if (pt) "Modo Tablet / Launcher" else "Tablet & Launcher Mode",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "No celular, o modo Auto abre este estúdio mantendo o Pixel Launcher. Em tablets, abre direto o Launcher."
                        } else {
                            "Auto mode keeps Pixel Launcher as your phone Home while opening the full Launcher on tablets."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val compactModes = listOf(
                            AppExperienceMode.AUTO to (if (pt) "Auto (Padrão)" else "Auto (Default)"),
                            AppExperienceMode.LIVE_WALLPAPER_COMPANION to (if (pt) "Sempre Estúdio" else "Always Studio"),
                            AppExperienceMode.LAUNCHER to (if (pt) "Sempre Launcher" else "Always Launcher")
                        )
                        compactModes.forEach { (mode, label) ->
                            val selected = settings.appExperienceMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAppExperienceMode(mode) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.22f),
                                    selectedLabelColor = AmbientColors.AccentSky,
                                    selectedLeadingIconColor = AmbientColors.AccentSky
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenFullLauncherForSession,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = AmbientColors.AccentSky
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pt) "Abrir Launcher Completo Agora" else "Open Full Launcher Now",
                            color = AmbientColors.TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (cleanPreviewMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(AmbientColors.GlassPanelBg.copy(alpha = 0.88f))
                    .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(24.dp))
                    .clickable { cleanPreviewMode = false }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (pt) "Sair da Prévia" else "Exit Clean Preview",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun StudioGlassCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmbientColors.GlassPanelBg.copy(alpha = 0.80f))
            .border(1.dp, AmbientColors.GlassBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}
