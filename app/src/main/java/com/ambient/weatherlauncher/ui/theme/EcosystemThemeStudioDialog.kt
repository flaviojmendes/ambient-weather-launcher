package com.ambient.weatherlauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.ui.widgets.WidgetPickerSheetScaffold

@Composable
fun EcosystemThemeStudioDialog(
    currentTheme: EcosystemTheme,
    onSelectTheme: (EcosystemTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { isCompactWidth ->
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
                            tintColor = AmbientColors.AccentSky,
                            surfaceAlpha = 0.22f,
                            highlightIntensity = 0.45f,
                            accentRim = AmbientColors.AccentSky
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (pt) "Temas do Ecossistema" else "Ecosystem Themes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AmbientColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pt) "Aplica em widgets, gaveta, barra e atalhos" else "Applies to widgets, drawer, bar & icons",
                        style = MaterialTheme.typography.bodySmall,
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
                    tint = AmbientColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isCompactWidth) 2 else 3),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(EcosystemTheme.entries, key = { it.name }) { theme ->
                val isSelected = theme == currentTheme
                EcosystemThemePreviewCard(
                    theme = theme,
                    selected = isSelected,
                    title = theme.label(locale),
                    tagline = theme.tagline(locale),
                    onClick = { onSelectTheme(theme) }
                )
            }
        }

        HorizontalDivider(color = AmbientColors.GlassBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmbientColors.AccentSky,
                    contentColor = AmbientColors.DeepNightNavy
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 9.dp)
            ) {
                Text(strings.doneButton, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EcosystemThemePreviewCard(
    theme: EcosystemTheme,
    selected: Boolean,
    title: String,
    tagline: String,
    onClick: () -> Unit
) {
    val visual = theme.visualSpec()
    val data = theme.dataPreset
    val outerShape = RoundedCornerShape(18.dp)
    val outerBorder = if (selected) visual.accentPrimary else Color.White.copy(alpha = 0.14f)
    val cardCorner = RoundedCornerShape((visual.cardCornerRadiusDp * 0.55f).coerceIn(4f, 16f).dp)
    val iconShape = if (visual.iconCornerRadiusDp >= 900) {
        CircleShape
    } else {
        RoundedCornerShape((visual.iconCornerRadiusDp * 0.5f).coerceIn(4f, 10f).dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                if (selected) visual.accentPrimary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f)
            )
            .border(if (selected) 1.6.dp else 1.dp, outerBorder, outerShape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature live preview of widget + drawer icons in this theme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(visual.drawerTopColor, visual.drawerBottomColor)
                    )
                )
                .border(0.75.dp, visual.glassBorder, RoundedCornerShape(13.dp))
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Miniature Weather + Clock Widget Card
                val isBorderless = data.widgetSpec.frameStyle == WidgetFrameStyle.BORDERLESS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardCorner)
                        .let { m ->
                            if (isBorderless) {
                                m
                            } else {
                                m.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            visual.frameTopColor.copy(alpha = (data.widgetSpec.backgroundOpacity + 0.35f).coerceIn(0.25f, 0.96f)),
                                            visual.frameBottomColor.copy(alpha = (data.widgetSpec.backgroundOpacity + 0.42f).coerceIn(0.32f, 0.98f))
                                        )
                                    )
                                ).border(visual.borderStrokeDp.dp * 0.7f, visual.specularBorderBrush, cardCorner)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "14:27",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = visual.textPrimary
                        )
                        Text(
                            text = "22°",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = visual.accentPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(visual.accentSecondary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = visual.accentSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Miniature App Icons Row reflecting icon corner radius & surface
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    listOf(visual.accentPrimary, visual.accentSecondary, visual.textSecondary).forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(iconShape)
                                .background(
                                    if (isBorderless) Color.White.copy(alpha = 0.12f)
                                    else visual.glassCardHighlight
                                )
                                .border(0.75.dp, visual.specularBorderBrush, iconShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(iconShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(visual.accentPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = visual.deepBackdrop,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) visual.accentPrimary else AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tagline,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = AmbientColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
