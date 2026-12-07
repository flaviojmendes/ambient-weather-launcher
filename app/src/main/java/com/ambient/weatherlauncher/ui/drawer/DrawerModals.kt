package com.ambient.weatherlauncher.ui.drawer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DrawerAppItem
import com.ambient.weatherlauncher.data.model.DrawerAppearanceConfig
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.DrawerCatalogLayout
import com.ambient.weatherlauncher.data.model.DrawerCommandWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerFolderItem
import com.ambient.weatherlauncher.data.model.DrawerPageConfig
import com.ambient.weatherlauncher.data.model.DrawerWeatherWidgetItem
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.StudioBackendKind
import com.ambient.weatherlauncher.data.model.StudioNanoAvailabilityState
import com.ambient.weatherlauncher.data.model.StudioNanoDownloadState
import com.ambient.weatherlauncher.data.model.StudioOrganizeMode
import com.ambient.weatherlauncher.data.model.StudioOrganizerUiState
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.EcosystemThemeStudioDialog
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.formatRelativeTime
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import com.ambient.weatherlauncher.ui.widgets.DrawerBuiltInMiniaturePreview
import com.ambient.weatherlauncher.ui.widgets.WeatherWidgetMiniaturePreview
import com.ambient.weatherlauncher.ui.widgets.WidgetCatalogCategory
import com.ambient.weatherlauncher.ui.widgets.WidgetCatalogPreviewTile
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerFilterRow
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerFooterPill
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerSearchBar
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerSheetScaffold
import com.ambient.weatherlauncher.ui.widgets.catalogCategory
import com.ambient.weatherlauncher.ui.widgets.catalogSortIndex
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Immutable
data class StudioOrganizerActions(
    val onRefreshAvailability: () -> Unit = {},
    val onDownloadNanoModel: () -> Unit = {},
    val onGeneratePlan: (mode: StudioOrganizeMode, customInstruction: String, targetPageId: String) -> Unit = { _, _, _ -> },
    val onApplyPlan: () -> Unit = {},
    val onTidyPage: (pageId: String) -> Unit = {},
    val onUndoLastOrganize: () -> Unit = {},
    val onClearPlan: () -> Unit = {}
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioAiOrganizerDialog(
    pageId: String,
    pageName: String,
    totalInstalledApps: Int,
    appsByKey: Map<String, LaunchableApp>,
    state: StudioOrganizerUiState,
    actions: StudioOrganizerActions,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)

    var selectedMode by remember { mutableStateOf(StudioOrganizeMode.SMART_FOLDERS) }
    var customPrompt by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        actions.onRefreshAvailability()
    }

    ModalDialogShell(
        maxWidthDp = 660,
        maxHeightDp = 680,
        onDismiss = onDismiss
    ) {
        ModalHeader(
            icon = Icons.Rounded.AutoAwesome,
            title = if (pt) "Organizador IA do Estúdio" else "AI Studio Organizer",
            onDismiss = onDismiss
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Engine Status Banner
            val statusTint = when (state.availability) {
                StudioNanoAvailabilityState.AVAILABLE -> Color(0xFF4ADE80)
                StudioNanoAvailabilityState.DOWNLOADABLE,
                StudioNanoAvailabilityState.DOWNLOADING -> AmbientColors.AccentWarm
                StudioNanoAvailabilityState.CHECKING -> AmbientColors.AccentSky
                StudioNanoAvailabilityState.UNAVAILABLE -> AmbientColors.AccentSky
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(statusTint.copy(alpha = 0.08f))
                    .border(0.65.dp, statusTint.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val statusTitle = when (state.availability) {
                        StudioNanoAvailabilityState.AVAILABLE ->
                            if (pt) "Gemini Nano • No Dispositivo (Grátis & Offline)"
                            else "Gemini Nano • On-Device (Free & Offline)"
                        StudioNanoAvailabilityState.DOWNLOADABLE ->
                            if (pt) "Gemini Nano Pronto para Baixar (Grátis)"
                            else "Gemini Nano Ready to Download (Free On-Device)"
                        StudioNanoAvailabilityState.DOWNLOADING ->
                            if (pt) "Baixando Gemini Nano via AICore…"
                            else "Downloading Gemini Nano via AICore…"
                        StudioNanoAvailabilityState.CHECKING ->
                            if (pt) "Verificando AICore no dispositivo…"
                            else "Checking on-device Gemini Nano…"
                        StudioNanoAvailabilityState.UNAVAILABLE ->
                            if (pt) "Motor Local Inteligente (Offline)"
                            else "Smart Local Engine (Offline Fallback)"
                    }
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = statusTint,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.availability == StudioNanoAvailabilityState.DOWNLOADABLE) {
                        OutlinedButton(onClick = actions.onDownloadNanoModel) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = statusTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pt) "Baixar" else "Download", color = statusTint)
                        }
                    }
                }

                val statusSubtitle = when (state.availability) {
                    StudioNanoAvailabilityState.AVAILABLE -> {
                        val modelSuffix = state.modelName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                        if (pt) {
                            "Roda 100% localmente pelo Android AICore$modelSuffix sem chamadas de API ou custo. Página alvo: $pageName ($totalInstalledApps apps)."
                        } else {
                            "Runs 100% locally via Android AICore$modelSuffix with zero API calls or cost. Target page: $pageName ($totalInstalledApps apps)."
                        }
                    }
                    StudioNanoAvailabilityState.DOWNLOADABLE ->
                        if (pt) {
                            "Você já pode organizar instantaneamente com o motor local, ou baixar o Gemini Nano para prompts livres em linguagem natural."
                        } else {
                            "You can organize right away with the local engine, or download Gemini Nano for on-device natural-language grouping."
                        }
                    StudioNanoAvailabilityState.DOWNLOADING -> {
                        val dlText = when (val dl = state.downloadState) {
                            is StudioNanoDownloadState.Started ->
                                if (pt) "Iniciando (${dl.totalBytes / (1024 * 1024)} MB)…"
                                else "Starting (${dl.totalBytes / (1024 * 1024)} MB)…"
                            is StudioNanoDownloadState.InProgress -> {
                                val mb = dl.downloadedBytes / (1024 * 1024)
                                val tot = dl.totalBytes.coerceAtLeast(1L)
                                val pct = ((dl.downloadedBytes * 100L) / tot).coerceIn(0L, 100L)
                                if (pt) "Baixado: $mb MB ($pct%)" else "Downloaded: $mb MB ($pct%)"
                            }
                            else -> if (pt) "Preparando modelo…" else "Preparing model…"
                        }
                        dlText
                    }
                    StudioNanoAvailabilityState.CHECKING ->
                        if (pt) "Detectando hardware Gemini Nano / AICore…"
                        else "Detecting Android AICore support…"
                    StudioNanoAvailabilityState.UNAVAILABLE ->
                        if (pt) {
                            "Este dispositivo não possui AICore; usando classificação local offline para $totalInstalledApps apps em $pageName. Widgets existentes permanecem intactos."
                        } else {
                            "This device does not support AICore; using zero-network local clustering for $totalInstalledApps apps on $pageName. Existing widgets stay untouched."
                        }
                }

                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary
                )

                if (state.availability == StudioNanoAvailabilityState.DOWNLOADING) {
                    val dl = state.downloadState as? StudioNanoDownloadState.InProgress
                    val fraction = if (dl != null && dl.totalBytes > 0L) {
                        (dl.downloadedBytes.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else null
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = statusTint
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = statusTint
                        )
                    }
                }
            }

            state.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.AccentDanger
                )
            }

            // Mode Selection
            Text(
                text = if (pt) "Modo de Organização" else "Organization Style",
                style = MaterialTheme.typography.labelMedium,
                color = AmbientColors.AccentSky
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    StudioOrganizeMode.SMART_FOLDERS to (if (pt) "Pastas Inteligentes" else "Smart Categories"),
                    StudioOrganizeMode.WORK_AND_FOCUS to (if (pt) "Foco e Trabalho" else "Focus & Work"),
                    StudioOrganizeMode.DAILY_ESSENTIALS to (if (pt) "Essenciais Mínimos" else "Minimal Essentials"),
                    StudioOrganizeMode.CUSTOM_PROMPT to (if (pt) "Comando Livre" else "Custom Prompt")
                )
                modes.forEach { (mode, label) ->
                    val selected = selectedMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMode = mode },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.25f),
                            selectedLabelColor = AmbientColors.TextPrimary,
                            containerColor = Color.White.copy(alpha = 0.05f),
                            labelColor = AmbientColors.TextSecondary
                        )
                    )
                }
            }

            if (selectedMode == StudioOrganizeMode.CUSTOM_PROMPT) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            if (pt) "Como você quer organizar seu Estúdio?"
                            else "How should AI organize your Studio canvas?"
                        )
                    },
                    placeholder = {
                        Text(
                            if (pt) "Ex: Agrupe bancos, viagens e trabalho; deixe os mais usados fora"
                            else "e.g. Group Finance & Travel cleanly; pin my top used tools outside"
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AmbientColors.TextPrimary,
                        unfocusedTextColor = AmbientColors.TextPrimary,
                        focusedBorderColor = AmbientColors.AccentSky,
                        unfocusedBorderColor = AmbientColors.GlassBorder
                    )
                )

                val quickExamples = if (pt) {
                    listOf(
                        "Agrupar bancos e finanças, viagens e trabalho",
                        "Priorizar IA, dev e produtividade no topo",
                        "Layout minimalista com jogos separados"
                    )
                } else {
                    listOf(
                        "Group Finance & Banks and create a Travel folder",
                        "Bring AI, coding & work tools upfront",
                        "Minimal studio with games & media tucked cleanly"
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickExamples.forEach { suggestion ->
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmbientColors.AccentSky,
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { customPrompt = suggestion }
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmbientColors.AccentSky.copy(alpha = 0.10f))
                                .border(0.6.dp, AmbientColors.AccentSky.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = !state.isGenerating &&
                        totalInstalledApps > 0 &&
                        (selectedMode != StudioOrganizeMode.CUSTOM_PROMPT || customPrompt.isNotBlank()),
                    onClick = {
                        actions.onGeneratePlan(selectedMode, customPrompt, pageId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentSky,
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AmbientColors.DeepNightNavy
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pt) "Organizando…" else "Organizing…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pt) "Gerar Prévia do Layout" else "Generate Studio Plan")
                    }
                }

                if (state.canUndo) {
                    OutlinedButton(
                        enabled = !state.isGenerating,
                        onClick = {
                            actions.onUndoLastOrganize()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = AmbientColors.AccentWarm,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pt) "Desfazer IA" else "Undo Last",
                            color = AmbientColors.AccentWarm
                        )
                    }
                }
            }

            // Plan Preview
            state.pendingPlan?.let { plan ->
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(0.65.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (pt) "Prévia Proposta" else "Proposed Studio Plan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AmbientColors.TextPrimary
                        )
                        val engineTag = when (plan.backendUsed) {
                            StudioBackendKind.GEMINI_NANO_ON_DEVICE -> "Gemini Nano"
                            else -> if (pt) "Motor Local" else "Local Engine"
                        }
                        Text(
                            text = engineTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (plan.backendUsed == StudioBackendKind.GEMINI_NANO_ON_DEVICE) {
                                Color(0xFF4ADE80)
                            } else {
                                AmbientColors.AccentSky
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = plan.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextSecondary
                    )

                    plan.fallbackReason?.takeIf { it.isNotBlank() }?.let { reason ->
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmbientColors.AccentWarm
                        )
                    }

                    if (plan.canvasAppKeys.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = AmbientColors.AccentSky,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (pt) {
                                    "Atalhos no Canvas (${plan.canvasAppKeys.size}): ${
                                        plan.canvasAppKeys.take(6).mapNotNull { appsByKey[it]?.label }.joinToString(", ")
                                    }"
                                } else {
                                    "Pinned on Canvas (${plan.canvasAppKeys.size}): ${
                                        plan.canvasAppKeys.take(6).mapNotNull { appsByKey[it]?.label }.joinToString(", ")
                                    }"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (plan.folders.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            plan.folders.forEach { folder ->
                                val accent = Color(folder.accentHex)
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 140.dp, max = 220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.09f))
                                        .border(0.65.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${folder.name} (${folder.appKeys.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = AmbientColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val previewNames = folder.appKeys
                                        .take(4)
                                        .mapNotNull { appsByKey[it]?.label }
                                        .joinToString(", ")
                                    if (previewNames.isNotBlank()) {
                                        Text(
                                            text = previewNames,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmbientColors.TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        state.pendingPlan?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = actions.onClearPlan,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (pt) "Descartar" else "Discard", color = AmbientColors.TextSecondary)
                }
                Button(
                    onClick = {
                        actions.onApplyPlan()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4ADE80),
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pt) "Aplicar" else "Apply",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerAppearanceDialog(
    appearance: DrawerAppearanceConfig,
    currentTheme: EcosystemTheme = AmbientColors.activeTheme,
    onOpenThemeStudio: () -> Unit = {},
    onUpdateAppearance: (DrawerAppearanceConfig) -> Unit,
    onRefreshApps: (() -> Unit)? = null,
    onResetWorkspace: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()

    ModalDialogShell(
        maxWidthDp = 640,
        maxHeightDp = 620,
        onDismiss = onDismiss
    ) {
        ModalHeader(
            icon = Icons.Rounded.Palette,
            title = if (pt) "Configurações da Gaveta" else "Drawer Behavior & Layout",
            onDismiss = onDismiss
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileClickable(
                        pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false
                    ) {
                        onDismiss()
                        onOpenThemeStudio()
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmbientColors.AccentSky.copy(alpha = 0.09f))
                    .border(0.65.dp, AmbientColors.AccentSky.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Tema do Ecossistema" else "Ecosystem Theme",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbientColors.AccentSky
                    )
                    Text(
                        text = currentTheme.label(locale),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = currentTheme.tagline(locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))

            Text(
                text = if (pt) "Estilo do Catálogo (Todos Apps)" else "App Drawer Catalog Style",
                style = MaterialTheme.typography.bodySmall,
                color = AmbientColors.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerCatalogLayout.entries.forEach { layoutMode ->
                    val selected = appearance.catalogLayout == layoutMode
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) {
                                onUpdateAppearance(appearance.copy(catalogLayout = layoutMode))
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) AmbientColors.AccentSky.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.045f)
                            )
                            .border(
                                width = if (selected) 0.9.dp else 0.6.dp,
                                color = if (selected) AmbientColors.AccentSky.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = if (layoutMode == DrawerCatalogLayout.NIAGARA_LIST) {
                                Icons.AutoMirrored.Rounded.ViewList
                            } else {
                                Icons.Rounded.GridView
                            },
                            contentDescription = null,
                            tint = if (selected) AmbientColors.AccentSky else AmbientColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = layoutMode.label(locale),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))

            Text(
                text = if (pt) "Escala global dos ícones: ${(appearance.globalIconScale * 100).roundToInt()}%" else "Global icon scale: ${(appearance.globalIconScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = AmbientColors.TextSecondary
            )
            Slider(
                value = appearance.globalIconScale,
                onValueChange = { onUpdateAppearance(appearance.copy(globalIconScale = it)) },
                valueRange = 0.75f..1.35f,
                colors = SliderDefaults.colors(
                    thumbColor = AmbientColors.AccentSky,
                    activeTrackColor = AmbientColors.AccentSky,
                    inactiveTrackColor = AmbientColors.GlassBorder
                )
            )

            Text(
                text = if (pt) "Profundidade do vidro de fundo: ${(appearance.backdropDimOpacity * 100).roundToInt()}%" else "Backdrop glass dim: ${(appearance.backdropDimOpacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = AmbientColors.TextSecondary
            )
            Slider(
                value = appearance.backdropDimOpacity,
                onValueChange = { onUpdateAppearance(appearance.copy(backdropDimOpacity = it)) },
                valueRange = 0.35f..0.95f,
                colors = SliderDefaults.colors(
                    thumbColor = AmbientColors.AccentSky,
                    activeTrackColor = AmbientColors.AccentSky,
                    inactiveTrackColor = AmbientColors.GlassBorder
                )
            )

            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))

            DrawerSwitchRow(
                title = if (pt) "Grade magnética (Snap-to-Grid)" else "Magnetic grid snapping",
                subtitle = if (pt) "Alinha automaticamente aplicativos ao soltar no canvas" else "Snaps apps neatly to spatial slots on drop",
                checked = appearance.snapToGrid,
                onCheckedChange = { onUpdateAppearance(appearance.copy(snapToGrid = it)) }
            )
            DrawerSwitchRow(
                title = if (pt) "Guias de alinhamento a laser" else "Laser alignment guides",
                subtitle = if (pt) "Exibe linhas guias ao alinhar com outros apps ou widgets" else "Highlights matching horizontal & vertical centers while dragging",
                checked = appearance.showAlignmentGuides,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showAlignmentGuides = it)) }
            )
            DrawerSwitchRow(
                title = if (pt) "Emblemas de contagem de uso" else "Launch telemetry badges",
                subtitle = if (pt) "Exibe contador de aberturas e detalhes nos aplicativos" else "Shows usage counts & metadata badges on tiles",
                checked = appearance.showTelemetryBadges,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showTelemetryBadges = it)) }
            )
            DrawerSwitchRow(
                title = if (pt) "Barra fixa de Favoritos" else "Persistent Favorites Dock",
                subtitle = if (pt) "Mantém seus aplicativos favoritos sempre visíveis na gaveta" else "Keeps your pinned favorites one tap away across all pages",
                checked = appearance.showFavoritesDock,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showFavoritesDock = it)) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        onResetWorkspace()
                        onDismiss()
                    }
                ) {
                    Text(
                        text = if (pt) "Restaurar Padrão" else "Reset Default",
                        color = AmbientColors.AccentDanger
                    )
                }
                if (onRefreshApps != null) {
                    TextButton(
                        onClick = {
                            onRefreshApps()
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = if (pt) "Recarregar Apps" else "Reload Apps",
                            color = AmbientColors.TextSecondary
                        )
                    }
                }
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

private enum class DrawerWidgetTab {
    ALL,
    DRAWER,
    DAILY,
    WEATHER,
    SENSORS
}

private sealed interface DrawerWidgetCandidate {
    val key: String
    val title: String
    val description: String

    data class Command(
        val type: DrawerBuiltInWidgetType,
        override val title: String,
        override val description: String
    ) : DrawerWidgetCandidate {
        override val key: String = "cmd_${type.name}"
    }

    data class Weather(
        val kind: WeatherWidgetKind,
        override val title: String,
        override val description: String
    ) : DrawerWidgetCandidate {
        override val key: String = "wx_${kind.name}"
    }
}

@Composable
fun DrawerWidgetStudioDialog(
    pageName: String,
    onAddCommandWidget: (DrawerBuiltInWidgetType) -> Unit,
    onAddWeatherWidget: (WeatherWidgetKind) -> Unit,
    onPickAndroidWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(DrawerWidgetTab.ALL) }

    val sortedWeatherKinds = remember {
        WeatherWidgetKind.entries.sortedBy { it.catalogSortIndex() }
    }

    val filteredItems = remember(locale, selectedTab, searchQuery, sortedWeatherKinds) {
        val q = searchQuery.trim()
        val commands = if (selectedTab == DrawerWidgetTab.ALL || selectedTab == DrawerWidgetTab.DRAWER) {
            DrawerBuiltInWidgetType.entries.map { type ->
                DrawerWidgetCandidate.Command(
                    type = type,
                    title = type.title(locale),
                    description = type.description(locale)
                )
            }
        } else {
            emptyList()
        }
        val weather = sortedWeatherKinds.mapNotNull { kind ->
            val matchesTab = when (selectedTab) {
                DrawerWidgetTab.ALL -> true
                DrawerWidgetTab.DRAWER -> false
                DrawerWidgetTab.DAILY -> kind.catalogCategory() == WidgetCatalogCategory.DAILY
                DrawerWidgetTab.WEATHER -> kind.catalogCategory() == WidgetCatalogCategory.WEATHER
                DrawerWidgetTab.SENSORS -> kind.catalogCategory() == WidgetCatalogCategory.SENSORS
            }
            if (!matchesTab) null
            else DrawerWidgetCandidate.Weather(
                kind = kind,
                title = kind.title(locale),
                description = kind.description(locale)
            )
        }
        (commands + weather).filter { item ->
            q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.description.contains(q, ignoreCase = true)
        }
    }

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { isCompactWidth ->
        ModalHeader(
            icon = Icons.Rounded.Widgets,
            title = if (pt) "Adicionar em \"$pageName\"" else "Add to \"$pageName\"",
            onDismiss = onDismiss
        )

        Spacer(modifier = Modifier.height(8.dp))

        WidgetPickerSearchBar(
            query = searchQuery,
            placeholder = if (pt) "Buscar widgets…" else "Search widgets…",
            clearContentDesc = strings.clearSearchContentDesc,
            onQueryChange = { searchQuery = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        val tabs = remember(pt) {
            listOf(
                DrawerWidgetTab.ALL to if (pt) "Todos" else "All",
                DrawerWidgetTab.DRAWER to if (pt) "Gaveta" else "Drawer",
                DrawerWidgetTab.DAILY to if (pt) "Dia a Dia" else "Daily",
                DrawerWidgetTab.WEATHER to if (pt) "Clima" else "Weather",
                DrawerWidgetTab.SENSORS to if (pt) "Sensores" else "Sensors"
            )
        }
        WidgetPickerFilterRow(
            tabs = tabs,
            selectedTab = selectedTab,
            keyOf = { it.name },
            onSelectTab = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (pt) "Nenhum widget encontrado" else "No matching widgets found",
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
                items(filteredItems, key = { it.key }) { item ->
                    when (item) {
                        is DrawerWidgetCandidate.Command -> {
                            WidgetCatalogPreviewTile(
                                title = item.title,
                                isActive = false,
                                accent = AmbientColors.AccentWarm,
                                onClick = {
                                    onAddCommandWidget(item.type)
                                    onDismiss()
                                }
                            ) {
                                DrawerBuiltInMiniaturePreview(type = item.type)
                            }
                        }

                        is DrawerWidgetCandidate.Weather -> {
                            val defaultConfig = remember(item.kind) { item.kind.toDefaultConfig() }
                            WidgetCatalogPreviewTile(
                                title = item.title,
                                isActive = false,
                                accent = AmbientColors.AccentSky,
                                onClick = {
                                    onAddWeatherWidget(item.kind)
                                    onDismiss()
                                }
                            ) {
                                WeatherWidgetMiniaturePreview(config = defaultConfig)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = AmbientColors.GlassBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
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
fun DrawerAddAppDialog(
    pageName: String,
    apps: List<LaunchableApp>,
    placedAppKeys: Set<String>,
    titleOverride: String? = null,
    onPlaceApp: (LaunchableApp) -> Unit,
    onDismiss: () -> Unit
) {
    val pt = isPortuguese(currentComposeLocale())
    val strings = rememberAppStrings()
    var filter by remember { mutableStateOf("") }
    val visibleApps = remember(apps, filter) {
        val q = filter.trim()
        if (q.isBlank()) apps else apps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, true) }
    }

    ModalDialogShell(
        maxWidthDp = 760,
        maxHeightDp = 620,
        onDismiss = onDismiss
    ) {
        ModalHeader(
            icon = Icons.Rounded.Add,
            title = titleOverride ?: if (pt) "Adicionar Apps em \"$pageName\"" else "Place Apps onto \"$pageName\"",
            onDismiss = onDismiss
        )

        Spacer(modifier = Modifier.height(10.dp))

        ModalSearchPill(
            value = filter,
            onValueChange = { filter = it },
            placeholder = strings.searchAppsPlaceholder,
            clearContentDesc = strings.clearSearchContentDesc
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (visibleApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noAppsFound,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 155.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(visibleApps, key = { it.stableKey }) { app ->
                    val alreadyOnPage = placedAppKeys.contains(app.stableKey)
                    val bitmap = rememberAppIconBitmap(app)
                    Row(
                        modifier = Modifier
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) {
                                onPlaceApp(app)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (alreadyOnPage) AmbientColors.AccentSky.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.04f)
                            )
                            .border(
                                width = if (alreadyOnPage) 0.9.dp else 0.6.dp,
                                color = if (alreadyOnPage) AmbientColors.AccentSky.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        AppBitmapIcon(bitmap, app.label, 34)
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (alreadyOnPage) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = AmbientColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (alreadyOnPage) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AmbientColors.AccentSky,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmbientColors.AccentSky,
                    contentColor = AmbientColors.DeepNightNavy
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp)
            ) {
                Text(strings.doneButton, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerFolderDialog(
    existingFolder: DrawerFolderItem?,
    apps: List<LaunchableApp>,
    appsByKey: Map<String, LaunchableApp>,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp) -> Unit,
    onUninstallApp: ((LaunchableApp) -> Unit)? = null,
    onSaveFolder: (name: String, appKeys: List<String>, accentHex: Long) -> Unit,
    onDeleteFolder: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val pt = isPortuguese(currentComposeLocale())
    val strings = rememberAppStrings()
    val haptic = LocalHapticFeedback.current
    val themeSpec = AmbientColors.currentSpec
    var isEditingContents by remember(existingFolder) { mutableStateOf(existingFolder == null) }
    var name by remember(existingFolder) { mutableStateOf(existingFolder?.name ?: if (pt) "Nova Pasta" else "New Folder") }
    var selectedKeys by remember(existingFolder) { mutableStateOf(existingFolder?.appKeys?.toSet() ?: emptySet()) }
    var accentHex by remember(existingFolder) { mutableStateOf(existingFolder?.accentHex ?: 0xFF56CCF2L) }
    var appFilter by remember(existingFolder) { mutableStateOf("") }
    val paletteColors = listOf(0xFF56CCF2L, 0xFFFFB74DL, 0xFF4ADE80L, 0xFFF472B6L, 0xFFA78BFAL)
    val iconShape = if (themeSpec.iconCornerRadiusDp >= 900) {
        CircleShape
    } else {
        RoundedCornerShape(themeSpec.iconCornerRadiusDp.coerceIn(10, 18).dp)
    }

    ModalDialogShell(
        maxWidthDp = 580,
        maxHeightDp = 560,
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(accentHex))
                )
                Text(
                    text = if (isEditingContents) {
                        if (existingFolder == null) {
                            if (pt) "Nova Pasta" else "New Folder"
                        } else {
                            if (pt) "Editar Pasta" else "Edit Folder"
                        }
                    } else {
                        name
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AmbientColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existingFolder != null) {
                    Box(
                        modifier = Modifier
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) {
                                isEditingContents = !isEditingContents
                            }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEditingContents) strings.doneButton else if (pt) "Editar" else "Edit",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = AmbientColors.TextPrimary
                        )
                    }
                }
                ModalCloseButton(
                    contentDescription = strings.closeContentDesc,
                    onClick = onDismiss
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = !isEditingContents && existingFolder != null,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.97f, animationSpec = FlagshipMotion.subtleSettleSpring())) togetherWith
                    (fadeOut(tween(110)) + scaleOut(targetScale = 0.97f))
            },
            label = "folderViewEditSwitch",
            modifier = Modifier.weight(1f, fill = false)
        ) { isViewMode ->
            if (isViewMode && existingFolder != null) {
                val folderApps = remember(existingFolder.appKeys, appsByKey) {
                    existingFolder.appKeys.mapNotNull { appsByKey[it] }
                }
                var menuApp by remember { mutableStateOf<LaunchableApp?>(null) }

                if (folderApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (pt) "Pasta vazia" else "Empty folder",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmbientColors.TextMuted
                        )
                        Box(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { isEditingContents = true }
                                .clip(CircleShape)
                                .background(AmbientColors.AccentSky.copy(alpha = 0.14f))
                                .border(0.65.dp, AmbientColors.AccentSky.copy(alpha = 0.40f), CircleShape)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (pt) "Adicionar apps" else "Add apps",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AmbientColors.AccentSky
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 84.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(folderApps, key = { it.stableKey }) { app ->
                            val bitmap = rememberAppIconBitmap(app)
                            val tileInteraction = remember { MutableInteractionSource() }
                            Box(contentAlignment = Alignment.TopCenter) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tactilePressScale(
                                            interactionSource = tileInteraction,
                                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE
                                        )
                                        .clip(RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            interactionSource = tileInteraction,
                                            indication = null,
                                            onClick = {
                                                onLaunchApp(app)
                                                onDismiss()
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuApp = app
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(iconShape)
                                            .background(Color.White.copy(alpha = 0.06f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppBitmapIcon(bitmap, app.label, 44)
                                    }
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 14.sp
                                        ),
                                        color = AmbientColors.TextPrimary.copy(alpha = 0.94f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuApp?.stableKey == app.stableKey,
                                    onDismissRequest = { menuApp = null },
                                    containerColor = AmbientColors.DialogSurfaceElevated
                                ) {
                                    if (app.canUninstall && onUninstallApp != null) {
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
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            onClick = {
                                                menuApp = null
                                                onDismiss()
                                                onUninstallApp(app)
                                            }
                                        )
                                    }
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
                                                text = if (pt) "Info do app" else "App info",
                                                color = AmbientColors.TextPrimary
                                            )
                                        },
                                        onClick = {
                                            menuApp = null
                                            onDismiss()
                                            onInspectApp(app)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val filteredApps = remember(apps, appFilter) {
                    val q = appFilter.trim()
                    if (q.isBlank()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (pt) "Nome da pasta" else "Folder name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(accentHex),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                            focusedTextColor = AmbientColors.TextPrimary,
                            unfocusedTextColor = AmbientColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (pt) "Cor" else "Accent",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextSecondary
                        )
                        paletteColors.forEach { hex ->
                            val isChosen = accentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .tactileClickable(
                                        pressedScale = 0.88f,
                                        hapticOnTap = true,
                                        showRipple = false
                                    ) { accentHex = hex }
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isChosen) 2.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = AmbientColors.DeepNightNavy,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ModalSearchPill(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = strings.searchAppsPlaceholder,
                        clearContentDesc = strings.clearSearchContentDesc
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filteredApps, key = { it.stableKey }) { app ->
                            val chosen = selectedKeys.contains(app.stableKey)
                            val bitmap = rememberAppIconBitmap(app)
                            Row(
                                modifier = Modifier
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false
                                    ) {
                                        selectedKeys = if (chosen) selectedKeys - app.stableKey else selectedKeys + app.stableKey
                                    }
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        if (chosen) Color(accentHex).copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        width = if (chosen) 0.9.dp else 0.6.dp,
                                        color = if (chosen) Color(accentHex).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(13.dp)
                                    )
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppBitmapIcon(bitmap, app.label, 30)
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = AmbientColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (chosen) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(accentHex),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onDeleteFolder != null) {
                            TextButton(
                                onClick = {
                                    onDeleteFolder()
                                    onDismiss()
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AmbientColors.AccentDanger, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.removeButton, color = AmbientColors.AccentDanger)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Button(
                            onClick = {
                                onSaveFolder(name.trim().ifBlank { "Folder" }, selectedKeys.toList(), accentHex)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmbientColors.AccentSky,
                                contentColor = AmbientColors.DeepNightNavy
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            val countSuffix = if (selectedKeys.isNotEmpty()) " (${selectedKeys.size})" else ""
                            Text("${strings.saveButton}$countSuffix", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDossierInspectorDialog(
    app: LaunchableApp,
    placement: DrawerAppItem?,
    usageStat: AppUsageStat?,
    isPinnedFavorite: Boolean,
    isPlacedOnCurrentPage: Boolean,
    isOnHomeScreen: Boolean = false,
    currentPageName: String,
    nowMillis: Long,
    onLaunchApp: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleOnCurrentPage: () -> Unit,
    onToggleOnHomeScreen: () -> Unit = {},
    onUpdatePlacement: (DrawerAppItem) -> Unit,
    onOpenSystemInfo: () -> Unit,
    onUninstallApp: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val bitmap = rememberAppIconBitmap(app)

    var customLabel by remember(app.stableKey, placement?.customLabel) {
        mutableStateOf(placement?.customLabel.orEmpty())
    }
    var iconScale by remember(app.stableKey, placement?.iconScale) {
        mutableFloatStateOf(placement?.iconScale ?: 1.0f)
    }

    val apkMb = app.apkSizeBytes / (1024.0 * 1024.0)
    val dateFmt = remember(locale) { DateFormat.getDateInstance(DateFormat.MEDIUM, locale) }
    val updatedStr = if (app.lastUpdateMillis > 0L) dateFmt.format(Date(app.lastUpdateMillis)) else "--"
    val lastUsedStr = usageStat?.lastLaunchedMillis?.takeIf { it > 0L }
        ?.let { formatRelativeTime(it, nowMillis, locale) }
        ?: if (pt) "Nunca aberto" else "Not launched yet"

    ModalDialogShell(
        maxWidthDp = 560,
        maxHeightDp = 620,
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppBitmapIcon(bitmap, app.label, 52)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AmbientColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.category.label(locale)} • v${app.versionName.ifBlank { "1.0" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ModalCloseButton(
                contentDescription = strings.closeContentDesc,
                onClick = onDismiss
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quiet unified metadata strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DossierMetaCell(if (pt) "Tamanho" else "Size", "%.1f MB".format(apkMb), Modifier.weight(1f))
                    DossierMetaCell(if (pt) "Aberturas" else "Launches", "${usageStat?.launchCount ?: 0}", Modifier.weight(1f))
                    DossierMetaCell(if (pt) "Atualizado" else "Updated", updatedStr, Modifier.weight(1f))
                }
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pt) "Último uso" else "Last opened",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted
                    )
                    Text(
                        text = lastUsedStr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = AmbientColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlagshipActionPill(
                    icon = Icons.AutoMirrored.Rounded.Launch,
                    label = if (pt) "Abrir" else "Open",
                    filled = true,
                    accent = AmbientColors.AccentSky,
                    onClick = {
                        onLaunchApp()
                        onDismiss()
                    }
                )

                FlagshipActionPill(
                    icon = Icons.Rounded.PushPin,
                    label = if (isPinnedFavorite) {
                        if (pt) "Desafixar" else "Unpin"
                    } else {
                        if (pt) "Favorito" else "Pin"
                    },
                    accent = if (isPinnedFavorite) AmbientColors.AccentWarm else AmbientColors.TextPrimary,
                    highlighted = isPinnedFavorite,
                    onClick = onToggleFavorite
                )

                FlagshipActionPill(
                    icon = Icons.Rounded.Home,
                    label = if (isOnHomeScreen) strings.removeFromHomeButton else strings.addToHomeButton,
                    accent = if (isOnHomeScreen) AmbientColors.AccentDanger else AmbientColors.TextPrimary,
                    highlighted = isOnHomeScreen,
                    onClick = onToggleOnHomeScreen
                )

                FlagshipActionPill(
                    icon = if (isPlacedOnCurrentPage) Icons.Rounded.Check else Icons.Rounded.Add,
                    label = if (isPlacedOnCurrentPage) {
                        if (pt) "Remover de \"$currentPageName\"" else "Remove from \"$currentPageName\""
                    } else {
                        if (pt) "Em \"$currentPageName\"" else "Add to \"$currentPageName\""
                    },
                    accent = if (isPlacedOnCurrentPage) AmbientColors.AccentSky else AmbientColors.TextPrimary,
                    highlighted = isPlacedOnCurrentPage,
                    onClick = onToggleOnCurrentPage
                )

                FlagshipActionPill(
                    icon = Icons.Rounded.Info,
                    label = if (pt) "Info do sistema" else "App info",
                    accent = AmbientColors.TextSecondary,
                    onClick = onOpenSystemInfo
                )

                if (app.canUninstall) {
                    FlagshipActionPill(
                        icon = Icons.Rounded.DeleteForever,
                        label = strings.uninstallAppAction,
                        accent = AmbientColors.AccentDanger,
                        highlighted = true,
                        onClick = {
                            onDismiss()
                            onUninstallApp()
                        }
                    )
                }
            }

            if (placement != null) {
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
                Text(
                    text = if (pt) "Personalizar neste Canvas" else "Customize Tile",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmbientColors.TextSecondary
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = {
                        customLabel = it
                        onUpdatePlacement(placement.copy(customLabel = it))
                    },
                    label = { Text(if (pt) "Rótulo personalizado (opcional)" else "Custom label (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmbientColors.AccentSky,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedTextColor = AmbientColors.TextPrimary,
                        unfocusedTextColor = AmbientColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (pt) "Tamanho: ${(iconScale * 100).roundToInt()}%" else "Tile scale: ${(iconScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary
                )
                Slider(
                    value = iconScale,
                    onValueChange = {
                        iconScale = it
                        onUpdatePlacement(placement.copy(iconScale = it))
                    },
                    valueRange = 0.75f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmbientColors.AccentSky,
                        activeTrackColor = AmbientColors.AccentSky,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )
            }
        }
    }
}

@Composable
fun ActiveDrawerWidgetStyleOverlay(
    target: DrawerStyleDialogTarget?,
    pages: List<DrawerPageConfig>,
    widgetHostManager: WidgetHostManager,
    currentTheme: EcosystemTheme = AmbientColors.activeTheme,
    onSelectEcosystemTheme: (EcosystemTheme) -> Unit = {},
    onUpdateCommandWidget: (String, DrawerCommandWidgetItem) -> Unit,
    onUpdateWeatherWidget: (String, DrawerWeatherWidgetItem) -> Unit,
    onUpdateAndroidWidget: (String, BoundWidgetConfig) -> Unit,
    onApplyGlobalWidgetStyle: ((WidgetThemeStyleSpec, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (target != null) {
        EcosystemThemeStudioDialog(
            currentTheme = currentTheme,
            onSelectTheme = onSelectEcosystemTheme,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun DossierMetaCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AmbientColors.TextMuted,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AmbientColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FlagshipActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    filled: Boolean = false,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = when {
        filled -> accent
        highlighted -> accent.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val borderColor = when {
        filled -> Color.Transparent
        highlighted -> accent.copy(alpha = 0.35f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val contentColor = if (filled) AmbientColors.DeepNightNavy else accent

    Row(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(0.65.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (filled || highlighted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (filled) AmbientColors.DeepNightNavy else AmbientColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ModalSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearContentDesc: String,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) {
        AmbientColors.AccentSky.copy(alpha = 0.60f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (isFocused) 0.09f else 0.055f))
            .border(0.75.dp, borderColor, CircleShape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (isFocused) AmbientColors.AccentSky else AmbientColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = AmbientColors.TextPrimary),
                cursorBrush = SolidColor(AmbientColors.AccentSky),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false
                    ) { onValueChange("") }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = clearContentDesc,
                    tint = AmbientColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ModalCloseButton(
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.6.dp, Color.White.copy(alpha = 0.10f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription,
            tint = AmbientColors.TextPrimary.copy(alpha = 0.88f),
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun DrawerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false
            ) { onCheckedChange(!checked) }
            .clip(RoundedCornerShape(12.dp))
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = AmbientColors.TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AmbientColors.TextMuted)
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
private fun ModalDialogShell(
    maxWidthDp: Int,
    maxHeightDp: Int,
    onDismiss: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val sheetScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = FlagshipMotion.sheetSpring(),
        label = "modalShellScale"
    )
    val sheetAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "modalShellAlpha"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (entered) 0.62f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "modalScrimAlpha"
    )

    Box(
        modifier = Modifier
            .zIndex(120f)
            .fillMaxSize()
            .background(Color(0xFF040814).copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = maxWidthDp.dp)
                .heightIn(max = maxHeightDp.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = sheetScale
                    scaleY = sheetScale
                    alpha = sheetAlpha
                }
                .flagshipSheetSurface(
                    shape = RoundedCornerShape(28.dp),
                    borderWidth = 0.75.dp
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
private fun ModalHeader(
    icon: ImageVector,
    title: String,
    onDismiss: () -> Unit
) {
    val strings = rememberAppStrings()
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AmbientColors.AccentSky,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        ModalCloseButton(
            contentDescription = strings.closeContentDesc,
            onClick = onDismiss
        )
    }
}
