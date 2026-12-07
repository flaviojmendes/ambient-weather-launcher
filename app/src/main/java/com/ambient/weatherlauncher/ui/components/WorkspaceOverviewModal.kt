package com.ambient.weatherlauncher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeScreenPage
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable

@Composable
fun WorkspaceOverviewModal(
    workspace: HomeWorkspaceConfig,
    homeLayoutMode: HomeLayoutMode,
    activeHorizontalPageIndex: Int,
    horizontalPageCount: Int,
    onSelectScreen: (String) -> Unit,
    onSelectHorizontalPage: (Int) -> Unit,
    onAddScreenOrPage: () -> Unit,
    onDeleteScreen: (String) -> Unit,
    onOpenEditMode: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val spec = AmbientColors.currentSpec
    val isPagedMode = homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED
    val safePageCount = horizontalPageCount.coerceAtLeast(1)
    val safePageIndex = activeHorizontalPageIndex.coerceIn(0, safePageCount - 1)
    var pendingDeleteScreenId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .zIndex(140f)
            .fillMaxSize()
            .background(Color(0xB3040916))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val isCompactWidth = maxWidth < 680.dp
        val sheetShape = if (isCompactWidth) {
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        } else {
            RoundedCornerShape(28.dp)
        }

        Column(
            modifier = Modifier
                .then(
                    if (isCompactWidth) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .heightIn(max = maxHeight * 0.86f)
                    } else {
                        Modifier
                            .displayCutoutPadding()
                            .padding(20.dp)
                            .widthIn(max = 840.dp)
                            .heightIn(max = 680.dp)
                            .fillMaxWidth()
                    }
                )
                .flagshipSheetSurface(sheetShape)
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
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }

            // Header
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(spec.accentPrimary.copy(alpha = 0.15f))
                            .border(0.75.dp, spec.accentPrimary.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (pt) "Visão Geral das Telas" else "Workspace Overview",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = spec.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val countLabel = if (isPagedMode) {
                            if (pt) {
                                "${workspace.screens.size} tela(s) · $safePageCount pág. · ${homeLayoutMode.label(locale)}"
                            } else {
                                "${workspace.screens.size} screen(s) · $safePageCount page(s) · ${homeLayoutMode.label(locale)}"
                            }
                        } else {
                            if (pt) {
                                "${workspace.screens.size} tela(s) · ${homeLayoutMode.label(locale)}"
                            } else {
                                "${workspace.screens.size} screen(s) · ${homeLayoutMode.label(locale)}"
                            }
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onDismiss
                        )
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, spec.glassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (pt) "Fechar" else "Close",
                        tint = spec.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Pages Strip when in Horizontal Paged layout mode
            if (isPagedMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewCarousel,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (pt) "Páginas da Tela Ativa" else "Active Screen Pages",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = spec.textSecondary
                        )
                    }
                    Text(
                        text = if (pt) "Página ${safePageIndex + 1} de $safePageCount" else "Page ${safePageIndex + 1} of $safePageCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val activeScreen = workspace.activeScreen
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items((0 until safePageCount).toList(), key = { "hpage_$it" }) { pageIdx ->
                        HorizontalPagePreviewCard(
                            pageIndex = pageIdx,
                            isActive = pageIdx == safePageIndex,
                            activeScreen = activeScreen,
                            isPortuguese = pt,
                            onSelect = {
                                onSelectHorizontalPage(pageIdx)
                                onDismiss()
                            }
                        )
                    }
                    item(key = "add_hpage_card") {
                        CompactAddPageCard(
                            label = if (pt) "Nova Página" else "New Page",
                            onClick = onAddScreenOrPage
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = spec.glassBorder, thickness = 0.6.dp)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Home Screens Live Preview Grid
            Text(
                text = if (pt) "Telas do Workspace" else "Home Screens",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = spec.textSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            val columns = if (isCompactWidth) 2 else 3
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 180.dp, max = 380.dp)
            ) {
                items(workspace.screens, key = { it.id }) { screen ->
                    val isActive = screen.id == workspace.activeScreenId
                    val canDelete = workspace.screens.size > 1
                    val isConfirmingDelete = pendingDeleteScreenId == screen.id

                    ScreenMiniatureCard(
                        screen = screen,
                        isActive = isActive,
                        canDelete = canDelete,
                        isConfirmingDelete = isConfirmingDelete,
                        isPortuguese = pt,
                        onSelect = {
                            pendingDeleteScreenId = null
                            onSelectScreen(screen.id)
                            onDismiss()
                        },
                        onRequestDelete = {
                            if (isConfirmingDelete) {
                                pendingDeleteScreenId = null
                                onDeleteScreen(screen.id)
                            } else {
                                pendingDeleteScreenId = screen.id
                            }
                        }
                    )
                }

                item(key = "add_screen_or_page_tile") {
                    AddWorkspaceTileCard(
                        label = if (isPagedMode) {
                            if (pt) "+ Nova Página" else "+ New Page"
                        } else {
                            if (pt) "+ Nova Tela" else "+ New Screen"
                        },
                        subtitle = if (isPagedMode) {
                            if (pt) "Expandir espaço horizontal" else "Add another home page"
                        } else {
                            if (pt) "Criar layout dedicado" else "Create a dedicated layout"
                        },
                        onClick = onAddScreenOrPage
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = spec.glassBorder, thickness = 0.6.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // Quick Actions Footer: Edit Home & Spotlight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OverviewActionPill(
                    icon = Icons.Rounded.Edit,
                    label = if (pt) "Editar Início" else "Edit Home",
                    accent = spec.accentPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onOpenEditMode()
                        onDismiss()
                    }
                )
                OverviewActionPill(
                    icon = Icons.Rounded.Search,
                    label = if (pt) "Spotlight" else "Spotlight",
                    accent = spec.accentSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onOpenSpotlight()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ScreenMiniatureCard(
    screen: HomeScreenPage,
    isActive: Boolean,
    canDelete: Boolean,
    isConfirmingDelete: Boolean,
    isPortuguese: Boolean,
    onSelect: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val cardShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(12, 20).dp)
    val enabledWeather = remember(screen.weatherWidgets) {
        screen.weatherWidgets.filter { it.enabled }
    }
    val totalWidgetCount = enabledWeather.size + screen.boundWidgets.size
    val shortcutCount = screen.homeShortcuts.size
    val folderCount = screen.homeFolders.size

    val borderColor by animateColorAsState(
        targetValue = if (isActive) spec.accentPrimary.copy(alpha = 0.82f) else spec.glassBorder,
        animationSpec = FlagshipMotion.subtleSettleSpring(),
        label = "overviewCardBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onSelect
            )
            .clip(cardShape)
            .background(
                if (isActive) spec.glassCardHighlight.copy(alpha = 0.72f)
                else spec.glassCardBg.copy(alpha = 0.56f)
            )
            .border(
                width = if (isActive) 1.25.dp else 0.75.dp,
                color = borderColor,
                shape = cardShape
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature Live Canvas Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(spec.frameTopColor, spec.frameBottomColor)
                    )
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(11.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val w = size.width
                val h = size.height

                // Miniature weather widget cards
                enabledWeather.take(5).forEachIndexed { idx, widget ->
                    val fracX = widget.xFraction.coerceIn(0f, 0.72f)
                    val fracY = widget.yFraction.coerceIn(0f, 0.72f)
                    val cardW = (w * (widget.widthDp / 960f).coerceIn(0.24f, 0.78f)).coerceAtMost(w - fracX * w)
                    val cardH = (h * (widget.heightDp / 620f).coerceIn(0.16f, 0.34f)).coerceAtMost(h - fracY * h)
                    val left = if (enabledWeather.size <= 3 && fracX == 0f && fracY == 0f) {
                        w * 0.06f
                    } else {
                        fracX * w
                    }
                    val top = if (enabledWeather.size <= 3 && fracX == 0f && fracY == 0f) {
                        h * (0.08f + idx * 0.28f)
                    } else {
                        fracY * h
                    }.coerceIn(0f, (h - cardH).coerceAtLeast(0f))

                    drawRoundRect(
                        color = if (idx == 0) spec.accentPrimary.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.18f),
                        topLeft = Offset(left, top),
                        size = Size(cardW.coerceAtLeast(14f), cardH.coerceAtLeast(8f)),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }

                // Miniature bound Android widgets
                screen.boundWidgets.take(3).forEach { bound ->
                    val left = (bound.xFraction.coerceIn(0f, 0.72f)) * w
                    val top = (bound.yFraction.coerceIn(0f, 0.72f)) * h
                    drawRoundRect(
                        color = spec.accentSecondary.copy(alpha = 0.32f),
                        topLeft = Offset(left, top),
                        size = Size((w * 0.32f).coerceAtMost(w - left), (h * 0.24f).coerceAtMost(h - top)),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }

                // Miniature app shortcut dots along bottom or positioned coordinates
                val dotRadius = 3.2.dp.toPx()
                screen.homeShortcuts.take(8).forEachIndexed { idx, sc ->
                    val cx = if (sc.xFraction > 0f || sc.yFraction > 0f) {
                        (sc.xFraction.coerceIn(0.08f, 0.92f)) * w
                    } else {
                        w * (0.14f + (idx % 4) * 0.24f)
                    }
                    val cy = if (sc.xFraction > 0f || sc.yFraction > 0f) {
                        (sc.yFraction.coerceIn(0.12f, 0.90f)) * h
                    } else {
                        h * 0.84f
                    }
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                }

                // Miniature folder squares
                screen.homeFolders.take(4).forEach { folder ->
                    val left = (folder.xFraction.coerceIn(0.06f, 0.84f)) * w
                    val top = (folder.yFraction.coerceIn(0.10f, 0.80f)) * h
                    drawRoundRect(
                        color = Color(folder.accentHex).copy(alpha = 0.72f),
                        topLeft = Offset(left, top),
                        size = Size(8.dp.toPx(), 8.dp.toPx()),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }

            if (isActive) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(spec.accentPrimary.copy(alpha = 0.92f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = spec.deepBackdrop,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = if (isPortuguese) "Ativa" else "Active",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = spec.deepBackdrop
                    )
                }
            }
        }

        // Screen Title & Optional Delete Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = screen.icon.toImageVector(),
                    contentDescription = null,
                    tint = if (isActive) spec.accentPrimary else spec.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = screen.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = spec.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canDelete) {
                Box(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onRequestDelete
                        )
                        .clip(CircleShape)
                        .background(
                            if (isConfirmingDelete) spec.accentDanger.copy(alpha = 0.24f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            width = 0.6.dp,
                            color = if (isConfirmingDelete) spec.accentDanger.copy(alpha = 0.65f) else Color.Transparent,
                            shape = CircleShape
                        )
                        .padding(
                            horizontal = if (isConfirmingDelete) 7.dp else 5.dp,
                            vertical = 4.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isConfirmingDelete) {
                        Text(
                            text = if (isPortuguese) "Excluir?" else "Delete?",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = spec.accentDanger
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isPortuguese) "Excluir tela" else "Delete screen",
                            tint = spec.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Counts Row: widgets, shortcuts, folders
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniCountTag(
                icon = Icons.Rounded.Widgets,
                count = totalWidgetCount,
                tint = spec.accentPrimary
            )
            MiniCountTag(
                icon = Icons.Rounded.Apps,
                count = shortcutCount,
                tint = spec.textSecondary
            )
            if (folderCount > 0) {
                MiniCountTag(
                    icon = Icons.Rounded.Folder,
                    count = folderCount,
                    tint = spec.accentSecondary
                )
            }
        }
    }
}

@Composable
private fun HorizontalPagePreviewCard(
    pageIndex: Int,
    isActive: Boolean,
    activeScreen: HomeScreenPage,
    isPortuguese: Boolean,
    onSelect: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val cardShape = RoundedCornerShape(14.dp)
    val shortcutsOnPage = remember(activeScreen.homeShortcuts, pageIndex) {
        activeScreen.homeShortcuts.count { (it.pagedPortrait?.pageIndex ?: 0) == pageIndex }
    }
    val enabledWidgetsCount = remember(activeScreen.weatherWidgets, activeScreen.boundWidgets) {
        activeScreen.weatherWidgets.count { it.enabled } + activeScreen.boundWidgets.size
    }

    Column(
        modifier = Modifier
            .width(114.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onSelect
            )
            .clip(cardShape)
            .background(
                if (isActive) spec.accentPrimary.copy(alpha = 0.16f)
                else spec.glassCardBg.copy(alpha = 0.50f)
            )
            .border(
                width = if (isActive) 1.25.dp else 0.75.dp,
                color = if (isActive) spec.accentPrimary.copy(alpha = 0.80f) else spec.glassBorder,
                shape = cardShape
            )
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isPortuguese) "Página ${pageIndex + 1}" else "Page ${pageIndex + 1}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isActive) spec.accentPrimary else spec.textPrimary,
                maxLines = 1
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(spec.accentPrimary)
                )
            }
        }

        // Mini wireframe bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(listOf(spec.frameTopColor, spec.frameBottomColor))
                )
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (pageIndex == 0) 0.78f else 0.54f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isActive) spec.accentPrimary.copy(alpha = 0.42f)
                            else Color.White.copy(alpha = 0.18f)
                        )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(shortcutsOnPage.coerceIn(if (pageIndex == 0) 3 else 1, 5)) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.56f))
                        )
                    }
                }
            }
        }

        Text(
            text = if (pageIndex == 0) {
                if (isPortuguese) "$enabledWidgetsCount widgets · $shortcutsOnPage apps"
                else "$enabledWidgetsCount widgets · $shortcutsOnPage apps"
            } else {
                if (isPortuguese) "$shortcutsOnPage atalho(s)" else "$shortcutsOnPage shortcut(s)"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = spec.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactAddPageCard(
    label: String,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .width(102.dp)
            .height(98.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(shape)
            .background(spec.accentPrimary.copy(alpha = 0.08f))
            .border(0.9.dp, spec.accentPrimary.copy(alpha = 0.36f), shape),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(spec.accentPrimary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = label,
                    tint = spec.accentPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = spec.accentPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddWorkspaceTileCard(
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val shape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(12, 20).dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(shape)
            .background(spec.accentPrimary.copy(alpha = 0.07f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = spec.cardCornerRadiusDp.coerceIn(12, 20).dp.toPx()
            drawRoundRect(
                color = spec.accentPrimary.copy(alpha = 0.42f),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(spec.accentPrimary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = label,
                    tint = spec.accentPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = spec.accentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = spec.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniCountTag(
    icon: ImageVector,
    count: Int,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.85f),
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = AmbientColors.TextMuted
        )
    }
}

@Composable
private fun OverviewActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(0.75.dp, accent.copy(alpha = 0.36f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
