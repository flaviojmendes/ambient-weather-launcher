package com.ambient.weatherlauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeScreenIcon
import com.ambient.weatherlauncher.data.model.HomeScreenTemplate
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerSheetScaffold

fun HomeScreenIcon.toImageVector(): ImageVector = when (this) {
    HomeScreenIcon.HOME -> Icons.Rounded.Home
    HomeScreenIcon.OUTSIDE -> Icons.Rounded.WbSunny
    HomeScreenIcon.WORK -> Icons.Rounded.Work
    HomeScreenIcon.FOCUS -> Icons.Rounded.CenterFocusStrong
    HomeScreenIcon.TRAVEL -> Icons.Rounded.DirectionsCar
    HomeScreenIcon.NIGHT -> Icons.Rounded.NightsStay
    HomeScreenIcon.FITNESS -> Icons.Rounded.FitnessCenter
    HomeScreenIcon.MEDIA -> Icons.Rounded.MusicNote
}

@Composable
fun HomeScreenSwitcherPill(
    workspace: HomeWorkspaceConfig,
    isEditMode: Boolean,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier,
    homeLayoutMode: HomeLayoutMode = HomeLayoutMode.VERTICAL_SCROLL,
    horizontalPageIndex: Int = 0,
    horizontalPageCount: Int = 1,
    onAddHorizontalPage: (() -> Unit)? = null
) {
    val pt = isPortuguese(currentComposeLocale())
    val activeScreen = workspace.activeScreen
    val isPagedMode = homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED
    val safePageCount = horizontalPageCount.coerceAtLeast(1)
    val safePageIndex = horizontalPageIndex.coerceIn(0, safePageCount - 1)
    val showMinimalDotsOnly = !isEditMode && workspace.screens.size <= 1 && isPagedMode
    val pillShape = RoundedCornerShape(999.dp)

    val containerBg by animateColorAsState(
        targetValue = when {
            isEditMode -> AmbientColors.GlassPanelBg.copy(alpha = 0.72f)
            showMinimalDotsOnly -> Color.Black.copy(alpha = 0.24f)
            else -> AmbientColors.GlassPanelBg.copy(alpha = 0.48f)
        },
        animationSpec = FlagshipMotion.subtleSettleSpring(),
        label = "switcherPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isEditMode) {
            AmbientColors.AccentSky.copy(alpha = 0.48f)
        } else {
            Color.White.copy(alpha = 0.14f)
        },
        animationSpec = FlagshipMotion.subtleSettleSpring(),
        label = "switcherPillBorder"
    )

    Row(
        modifier = modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onOpenManager
            )
            .clip(pillShape)
            .background(containerBg)
            .border(width = 0.5.dp, color = borderColor, shape = pillShape)
            .padding(
                horizontal = if (showMinimalDotsOnly) 10.dp else 12.dp,
                vertical = if (showMinimalDotsOnly) 5.dp else 5.5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (!showMinimalDotsOnly) {
            Icon(
                imageVector = activeScreen.icon.toImageVector(),
                contentDescription = null,
                tint = AmbientColors.AccentSky.copy(alpha = 0.92f),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = activeScreen.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp
                ),
                color = AmbientColors.TextPrimary.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (workspace.screens.size > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                workspace.screens.forEach { screen ->
                    val isCurrent = screen.id == activeScreen.id
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 12.dp else 4.5.dp,
                        animationSpec = FlagshipMotion.subtleSettleSpring(),
                        label = "screenDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrent) {
                            Color.White.copy(alpha = 0.94f)
                        } else {
                            Color.White.copy(alpha = 0.30f)
                        },
                        animationSpec = FlagshipMotion.subtleSettleSpring(),
                        label = "screenDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 4.5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
        if (isPagedMode && (safePageCount > 1 || isEditMode)) {
            if (workspace.screens.size > 1) {
                Box(
                    modifier = Modifier
                        .size(width = 0.5.dp, height = 10.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(safePageCount) { pageIdx ->
                    val isCurrentPage = pageIdx == safePageIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrentPage) 12.dp else 4.5.dp,
                        animationSpec = FlagshipMotion.subtleSettleSpring(),
                        label = "pageDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrentPage) {
                            Color.White.copy(alpha = 0.94f)
                        } else {
                            Color.White.copy(alpha = 0.32f)
                        },
                        animationSpec = FlagshipMotion.subtleSettleSpring(),
                        label = "pageDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 4.5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
            if (isEditMode && onAddHorizontalPage != null) {
                Row(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onAddHorizontalPage
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .background(AmbientColors.AccentSky.copy(alpha = 0.18f))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (pt) "Nova página" else "Add page",
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (pt) "Pág" else "Page",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = AmbientColors.AccentSky
                    )
                }
            }
        } else if (workspace.screens.size <= 1 && isEditMode) {
            Text(
                text = if (pt) "+ Telas" else "+ Screens",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = AmbientColors.AccentSky
            )
        }
    }
}

private data class ScreenEditorDraft(
    val editingScreenId: String?,
    val name: String,
    val nameManuallyEdited: Boolean,
    val icon: HomeScreenIcon,
    val template: HomeScreenTemplate
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreensManagerDialog(
    workspace: HomeWorkspaceConfig,
    homeLayoutMode: HomeLayoutMode = HomeLayoutMode.VERTICAL_SCROLL,
    onSelectHomeLayoutMode: ((HomeLayoutMode) -> Unit)? = null,
    onSelectScreen: (String) -> Unit,
    onCreateScreen: (name: String, icon: HomeScreenIcon, template: HomeScreenTemplate) -> Unit,
    onUpdateScreenMeta: (screenId: String, name: String, icon: HomeScreenIcon) -> Unit,
    onReorderScreen: (screenId: String, delta: Int) -> Unit,
    onDeleteScreen: (screenId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val view = LocalView.current
    var editorDraft by remember { mutableStateOf<ScreenEditorDraft?>(null) }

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
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (editorDraft == null) {
                            if (pt) "Telas Iniciais" else "Home Screens"
                        } else if (editorDraft?.editingScreenId == null) {
                            if (pt) "Nova Tela Inicial" else "New Home Screen"
                        } else {
                            if (pt) "Editar Tela" else "Edit Screen"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AmbientColors.TextPrimary
                    )
                    Text(
                        text = if (pt) {
                            "Deslize na Home ou escolha o contexto ativo"
                        } else {
                            "Swipe on Home or switch active context"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AmbientColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeContentDesc,
                    tint = AmbientColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.42f))
        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = editorDraft == null,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "homeScreensManagerView"
        ) { isListView ->
            if (isListView) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (onSelectHomeLayoutMode != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HomeLayoutMode.entries.forEach { mode ->
                                val selected = homeLayoutMode == mode
                                val segBg by animateColorAsState(
                                    targetValue = if (selected) AmbientColors.AccentSky.copy(alpha = 0.18f) else Color.Transparent,
                                    animationSpec = FlagshipMotion.subtleSettleSpring(),
                                    label = "layoutSegBg"
                                )
                                val segBorder by animateColorAsState(
                                    targetValue = if (selected) AmbientColors.AccentSky.copy(alpha = 0.48f) else Color.Transparent,
                                    animationSpec = FlagshipMotion.subtleSettleSpring(),
                                    label = "layoutSegBorder"
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactileClickable(
                                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                            hapticOnTap = true,
                                            showRipple = false,
                                            onClick = { onSelectHomeLayoutMode(mode) }
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(segBg)
                                        .border(0.75.dp, segBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (mode == HomeLayoutMode.VERTICAL_SCROLL) {
                                            Icons.Rounded.ViewStream
                                        } else {
                                            Icons.Rounded.ViewCarousel
                                        },
                                        contentDescription = null,
                                        tint = if (selected) AmbientColors.AccentSky else AmbientColors.TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.label(locale),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        itemsIndexed(workspace.screens, key = { _, screen -> screen.id }) { idx, screen ->
                            val isActive = screen.id == workspace.activeScreen.id
                            val widgetCount = screen.weatherWidgets.count { it.enabled } + screen.boundWidgets.size
                            val appCount = screen.homeShortcuts.size + screen.homeFolders.size
                            val shape = RoundedCornerShape(16.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false,
                                        onClick = {
                                            onSelectScreen(screen.id)
                                            onDismiss()
                                        }
                                    )
                                    .clip(shape)
                                    .background(
                                        if (isActive) AmbientColors.AccentSky.copy(alpha = 0.11f)
                                        else Color.White.copy(alpha = 0.035f)
                                    )
                                    .border(
                                        width = if (isActive) 0.85.dp else 0.5.dp,
                                        color = if (isActive) {
                                            AmbientColors.AccentSky.copy(alpha = 0.55f)
                                        } else {
                                            AmbientColors.GlassBorder.copy(alpha = 0.38f)
                                        },
                                        shape = shape
                                    )
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            if (isActive) AmbientColors.AccentSky.copy(alpha = 0.18f)
                                            else Color.White.copy(alpha = 0.07f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = screen.icon.toImageVector(),
                                        contentDescription = null,
                                        tint = if (isActive) AmbientColors.AccentSky else AmbientColors.TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = screen.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = AmbientColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isActive) {
                                            Text(
                                                text = if (pt) "Ativa" else "Active",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = AmbientColors.AccentSky,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(AmbientColors.AccentSky.copy(alpha = 0.15f))
                                                    .padding(horizontal = 7.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$widgetCount widgets · $appCount ${if (pt) "atalhos" else "shortcuts"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmbientColors.TextMuted,
                                        maxLines = 1
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (workspace.screens.size > 1) {
                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onReorderScreen(screen.id, -1)
                                            },
                                            enabled = idx > 0,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = if (pt) "Mover acima" else "Move up",
                                                tint = if (idx > 0) AmbientColors.TextSecondary else AmbientColors.TextMuted.copy(alpha = 0.25f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onReorderScreen(screen.id, +1)
                                            },
                                            enabled = idx < workspace.screens.lastIndex,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = if (pt) "Mover abaixo" else "Move down",
                                                tint = if (idx < workspace.screens.lastIndex) AmbientColors.TextSecondary else AmbientColors.TextMuted.copy(alpha = 0.25f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            editorDraft = ScreenEditorDraft(
                                                editingScreenId = screen.id,
                                                name = screen.name,
                                                nameManuallyEdited = true,
                                                icon = screen.icon,
                                                template = HomeScreenTemplate.HOME_FULL
                                            )
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (pt) "Editar tela" else "Edit screen",
                                            tint = AmbientColors.TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    if (workspace.screens.size > 1) {
                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onDeleteScreen(screen.id)
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.removeButton,
                                                tint = AmbientColors.AccentDanger.copy(alpha = 0.85f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val newBtnInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.doneButton, color = AmbientColors.TextSecondary)
                        }
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                editorDraft = ScreenEditorDraft(
                                    editingScreenId = null,
                                    name = HomeScreenIcon.OUTSIDE.label(locale),
                                    nameManuallyEdited = false,
                                    icon = HomeScreenIcon.OUTSIDE,
                                    template = HomeScreenTemplate.OUTSIDE
                                )
                            },
                            interactionSource = newBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmbientColors.AccentSky,
                                contentColor = AmbientColors.DeepNightNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.tactilePressScale(
                                interactionSource = newBtnInteraction,
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pt) "Nova Tela" else "New Screen")
                        }
                    }
                }
            } else {
                val draft = editorDraft ?: return@AnimatedContent
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { updated ->
                                editorDraft = draft.copy(name = updated, nameManuallyEdited = updated.isNotBlank())
                            },
                            label = { Text(if (pt) "Nome da tela" else "Screen name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmbientColors.AccentSky,
                                unfocusedBorderColor = AmbientColors.GlassBorder.copy(alpha = 0.50f),
                                focusedTextColor = AmbientColors.TextPrimary,
                                unfocusedTextColor = AmbientColors.TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = if (pt) "Contexto e ícone" else "Context & icon",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmbientColors.TextSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeScreenIcon.entries.forEach { iconOpt ->
                                val selected = draft.icon == iconOpt
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        val nextTemplate = if (draft.editingScreenId == null && !draft.nameManuallyEdited) {
                                            when (iconOpt) {
                                                HomeScreenIcon.OUTSIDE -> HomeScreenTemplate.OUTSIDE
                                                HomeScreenIcon.WORK -> HomeScreenTemplate.WORK
                                                HomeScreenIcon.FOCUS, HomeScreenIcon.NIGHT -> HomeScreenTemplate.MINIMAL
                                                HomeScreenIcon.HOME -> HomeScreenTemplate.HOME_FULL
                                                else -> draft.template
                                            }
                                        } else draft.template
                                        editorDraft = draft.copy(
                                            icon = iconOpt,
                                            name = if (!draft.nameManuallyEdited) iconOpt.label(locale) else draft.name,
                                            template = nextTemplate
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = iconOpt.toImageVector(),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(iconOpt.label(locale)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.18f),
                                        selectedLabelColor = AmbientColors.AccentSky,
                                        selectedLeadingIconColor = AmbientColors.AccentSky,
                                        labelColor = AmbientColors.TextPrimary,
                                        iconColor = AmbientColors.TextSecondary
                                    )
                                )
                            }
                        }

                        if (draft.editingScreenId == null) {
                            Text(
                                text = if (pt) "Layout inicial" else "Starting layout",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmbientColors.TextSecondary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HomeScreenTemplate.entries.forEach { tpl ->
                                    val selected = draft.template == tpl
                                    val tplShape = RoundedCornerShape(14.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactileClickable(
                                                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                                                hapticOnTap = true,
                                                showRipple = false,
                                                onClick = { editorDraft = draft.copy(template = tpl) }
                                            )
                                            .clip(tplShape)
                                            .background(
                                                if (selected) AmbientColors.AccentSky.copy(alpha = 0.12f)
                                                else Color.White.copy(alpha = 0.035f)
                                            )
                                            .border(
                                                width = if (selected) 0.85.dp else 0.5.dp,
                                                color = if (selected) {
                                                    AmbientColors.AccentSky.copy(alpha = 0.55f)
                                                } else {
                                                    AmbientColors.GlassBorder.copy(alpha = 0.38f)
                                                },
                                                shape = tplShape
                                            )
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tpl.label(locale),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) AmbientColors.AccentSky else AmbientColors.TextPrimary
                                            )
                                            Text(
                                                text = tpl.description(locale),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AmbientColors.TextMuted
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = AmbientColors.AccentSky,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val saveBtnInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { editorDraft = null },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.cancelButton, color = AmbientColors.TextSecondary)
                        }
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val finalName = draft.name.trim().ifBlank { draft.icon.label(locale) }
                                if (draft.editingScreenId == null) {
                                    onCreateScreen(finalName, draft.icon, draft.template)
                                } else {
                                    onUpdateScreenMeta(draft.editingScreenId, finalName, draft.icon)
                                }
                                editorDraft = null
                            },
                            interactionSource = saveBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmbientColors.AccentSky,
                                contentColor = AmbientColors.DeepNightNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.tactilePressScale(
                                interactionSource = saveBtnInteraction,
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE
                            )
                        ) {
                            Text(
                                if (draft.editingScreenId == null) {
                                    if (pt) "Criar Tela" else "Create Screen"
                                } else {
                                    strings.saveButton
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
