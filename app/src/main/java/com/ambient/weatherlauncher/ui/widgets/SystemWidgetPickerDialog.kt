package com.ambient.weatherlauncher.ui.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import kotlin.math.min

internal data class SystemWidgetEntry(
    val info: AppWidgetProviderInfo,
    val label: String,
    val description: String?,
    val spanWidth: Int,
    val spanHeight: Int,
    val hasPreviewLayout: Boolean
)

internal data class SystemWidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val widgets: List<SystemWidgetEntry>
)

internal data class RecommendedWidgetPreviewItem(
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val entry: SystemWidgetEntry
)

/**
 * Pure helper: computes natural layout measurement dimensions (in dp) for rendering a miniature
 * widget preview proportionally to its cell span (`W×H`) without squishing wide 4×1 bars or tall 2×4 cards.
 */
fun computeWidgetPreviewTargetSizeDp(
    spanWidth: Int,
    spanHeight: Int,
    maxWidthDp: Float = 320f,
    maxHeightDp: Float = 240f
): Pair<Float, Float> {
    val safeW = spanWidth.coerceIn(1, 6)
    val safeH = spanHeight.coerceIn(1, 6)
    val rawW = (safeW * 82f).coerceIn(124f, maxWidthDp)
    val rawH = (safeH * 78f).coerceIn(76f, maxHeightDp)
    return rawW to rawH
}

/**
 * Pure helper: computes Pixel Launcher-style horizontal preview card width (in dp) proportional
 * to the widget's grid span so wide widgets get breathing room and compact widgets stay tidy.
 */
fun computePixelPreviewCardWidthDp(spanWidth: Int, spanHeight: Int): Float {
    val safeW = spanWidth.coerceIn(1, 6)
    val safeH = spanHeight.coerceIn(1, 6)
    val aspect = safeW.toFloat() / safeH.toFloat()
    return when {
        aspect >= 2.2f -> 252f
        safeW >= 4 -> 228f
        safeW == 3 -> 202f
        else -> 166f
    }
}

private val RECOMMENDED_WIDGET_KEYWORDS = listOf(
    "clock", "calendar", "weather", "keep", "notes", "music", "spotify",
    "photos", "gmail", "search", "google", "battery", "fitness", "health", "agenda"
)

internal fun selectRecommendedWidgets(
    groups: List<SystemWidgetAppGroup>,
    maxCount: Int = 6
): List<RecommendedWidgetPreviewItem> {
    if (groups.isEmpty() || maxCount <= 0) return emptyList()
    val scored = groups.mapNotNull { group ->
        val bestEntry = group.widgets
            .sortedWith(
                compareByDescending<SystemWidgetEntry> { it.hasPreviewLayout }
                    .thenByDescending { it.spanWidth in 2..4 && it.spanHeight in 1..3 }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            .firstOrNull() ?: return@mapNotNull null

        val text = "${group.appLabel} ${group.packageName} ${bestEntry.label}".lowercase(Locale.ROOT)
        var score = 0
        if (bestEntry.hasPreviewLayout) score += 40
        if (RECOMMENDED_WIDGET_KEYWORDS.any { text.contains(it) }) score += 30
        if (group.widgets.size >= 2) score += 10
        if (bestEntry.spanWidth in 2..4 && bestEntry.spanHeight in 1..3) score += 8
        score to RecommendedWidgetPreviewItem(
            appLabel = group.appLabel,
            appIcon = group.appIcon,
            entry = bestEntry
        )
    }
    return scored
        .sortedWith(compareByDescending<Pair<Int, RecommendedWidgetPreviewItem>> { it.first }
            .thenBy { it.second.appLabel.lowercase(Locale.ROOT) })
        .take(maxCount)
        .map { it.second }
}

@Composable
fun SystemWidgetPickerDialog(
    onSelectWidget: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val spec = AmbientColors.currentSpec

    var searchQuery by remember { mutableStateOf("") }
    var expandedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var groups by remember { mutableStateOf<List<SystemWidgetAppGroup>>(emptyList()) }

    LaunchedEffect(context, locale) {
        isLoading = true
        groups = withContext(Dispatchers.IO) {
            loadGroupedSystemWidgets(context, locale)
        }
        isLoading = false
    }

    val recommendedItems = remember(groups) {
        selectRecommendedWidgets(groups, maxCount = 6)
    }

    val filteredGroups = remember(groups, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            groups
        } else {
            groups.mapNotNull { group ->
                val appMatches = group.appLabel.contains(q, ignoreCase = true)
                val matchingWidgets = if (appMatches) {
                    group.widgets
                } else {
                    group.widgets.filter { entry ->
                        entry.label.contains(q, ignoreCase = true) ||
                            (entry.description?.contains(q, ignoreCase = true) == true)
                    }
                }
                if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
            }
        }
    }

    val totalWidgetCount = remember(groups) { groups.sumOf { it.widgets.size } }

    WidgetPickerSheetScaffold(onDismiss = onDismiss) { _ ->
        // Pixel-style Sheet Header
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
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = spec.accentPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = if (pt) "Widgets Android" else "Android Widgets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = spec.textPrimary
                    )
                    Text(
                        text = if (isLoading) {
                            if (pt) "Carregando miniaturas…" else "Loading widget previews…"
                        } else {
                            "${groups.size} apps • $totalWidgetCount widgets"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textMuted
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
            placeholder = if (pt) "Buscar widgets ou apps…" else "Search widgets or apps…",
            clearContentDesc = strings.clearSearchContentDesc,
            onQueryChange = { searchQuery = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = spec.accentPrimary,
                        strokeWidth = 2.5.dp
                    )
                }
            }

            filteredGroups.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (pt) "Nenhum widget encontrado" else "No matching widgets found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textMuted
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    // Pixel Launcher "Recommendations" Miniature Carousel (when not searching)
                    if (searchQuery.isBlank() && recommendedItems.isNotEmpty()) {
                        item(key = "recommended_shelf") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = spec.accentPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (pt) "RECOMENDADOS" else "RECOMMENDED",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = spec.accentPrimary
                                    )
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    items(
                                        items = recommendedItems,
                                        key = { "rec_${it.entry.info.provider.flattenToShortString()}" }
                                    ) { rec ->
                                        val cardW = computePixelPreviewCardWidthDp(
                                            rec.entry.spanWidth,
                                            rec.entry.spanHeight
                                        ).dp
                                        PixelWidgetMiniatureCard(
                                            entry = rec.entry,
                                            appLabelBadge = rec.appLabel,
                                            appIcon = rec.appIcon,
                                            cardWidth = cardW,
                                            stageHeight = 118.dp,
                                            onClick = { onSelectWidget(rec.entry.info) }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "all_apps_header") {
                            Text(
                                text = if (pt) "TODOS OS APPS" else "ALL APPS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = spec.textMuted,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp, bottom = 2.dp)
                            )
                        }
                    }

                    items(
                        items = filteredGroups,
                        key = { it.packageName }
                    ) { group ->
                        val isExpanded = searchQuery.isNotBlank() ||
                            expandedPackages.contains(group.packageName)

                        PixelWidgetAppAccordion(
                            group = group,
                            isExpanded = isExpanded,
                            pt = pt,
                            onToggleExpand = {
                                expandedPackages = if (expandedPackages.contains(group.packageName)) {
                                    expandedPackages - group.packageName
                                } else {
                                    // Pixel Launcher behavior: smoothly expand selected app
                                    expandedPackages + group.packageName
                                }
                            },
                            onSelectWidget = onSelectWidget
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelWidgetAppAccordion(
    group: SystemWidgetAppGroup,
    isExpanded: Boolean,
    pt: Boolean,
    onToggleExpand: () -> Unit,
    onSelectWidget: (AppWidgetProviderInfo) -> Unit
) {
    val spec = AmbientColors.currentSpec
    val cardShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(12, 22).dp)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = FlagshipMotion.sheetSpring(),
        label = "widgetGroupChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                if (isExpanded) spec.glassCardHighlight else spec.glassCardBg
            )
            .border(
                width = if (isExpanded) 1.dp else 0.75.dp,
                color = if (isExpanded) spec.accentPrimary.copy(alpha = 0.45f) else spec.glassBorder,
                shape = cardShape
            )
    ) {
        // App Row Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tactileClickable(
                    pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                    hapticOnTap = true,
                    showRipple = false,
                    onClick = onToggleExpand
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (group.appIcon != null) {
                    Image(
                        bitmap = group.appIcon,
                        contentDescription = group.appLabel,
                        modifier = Modifier.size(32.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = spec.accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.appLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = spec.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (group.widgets.size == 1) "1 widget" else "${group.widgets.size} widgets",
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textMuted
                )
            }

            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (isExpanded) {
                    if (pt) "Recolher" else "Collapse"
                } else {
                    if (pt) "Expandir" else "Expand"
                },
                tint = if (isExpanded) spec.accentPrimary else spec.textSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
            )
        }

        // Pixel Launcher Horizontal Miniature Carousel per App
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(FlagshipMotion.sheetSpring()) + fadeIn(),
            exit = shrinkVertically(FlagshipMotion.sheetSpring()) + fadeOut()
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = group.widgets,
                    key = { it.info.provider.flattenToShortString() }
                ) { entry ->
                    val cardW = computePixelPreviewCardWidthDp(entry.spanWidth, entry.spanHeight).dp
                    PixelWidgetMiniatureCard(
                        entry = entry,
                        appLabelBadge = null,
                        appIcon = group.appIcon,
                        cardWidth = cardW,
                        stageHeight = 134.dp,
                        onClick = { onSelectWidget(entry.info) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelWidgetMiniatureCard(
    entry: SystemWidgetEntry,
    appLabelBadge: String?,
    appIcon: ImageBitmap?,
    cardWidth: Dp,
    stageHeight: Dp,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val spec = AmbientColors.currentSpec
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = entry.info.provider) {
        value = withContext(Dispatchers.IO) {
            loadWidgetPreviewBitmap(context, entry.info)
        }
    }

    val tileShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 18).dp)
    val stageShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(8, 14).dp)

    Column(
        modifier = Modifier
            .width(cardWidth)
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(tileShape)
            .background(spec.dialogSurface.copy(alpha = 0.72f))
            .border(0.85.dp, spec.glassBorder, tileShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature Visual Preview Stage (on top, just like Pixel Launcher!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .clip(stageShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            spec.frameTopColor.copy(alpha = 0.42f),
                            spec.frameBottomColor.copy(alpha = 0.52f)
                        )
                    )
                )
                .border(0.6.dp, Color.White.copy(alpha = 0.08f), stageShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                entry.hasPreviewLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    LiveWidgetPreviewMiniature(
                        info = entry.info,
                        spanWidth = entry.spanWidth,
                        spanHeight = entry.spanHeight,
                        fallbackBitmap = previewBitmap ?: appIcon
                    )
                }

                previewBitmap != null -> {
                    Image(
                        bitmap = previewBitmap!!,
                        contentDescription = entry.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                appIcon != null -> {
                    Image(
                        bitmap = appIcon,
                        contentDescription = entry.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(46.dp)
                    )
                }

                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = spec.textMuted,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        // Title + Span Size Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = spec.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!appLabelBadge.isNullOrBlank()) {
                    Text(
                        text = appLabelBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = spec.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(spec.accentPrimary.copy(alpha = 0.18f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${entry.spanWidth} × ${entry.spanHeight}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = spec.accentPrimary
                )
            }
        }

        if (!entry.description.isNullOrBlank()) {
            Text(
                text = entry.description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = spec.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
        }
    }
}

/**
 * Inflates an Android 12+ `previewLayout` RemoteViews and scales it proportionally into a
 * non-interactive miniature inside the preview stage, falling back cleanly if inflation fails.
 */
@Composable
private fun LiveWidgetPreviewMiniature(
    info: AppWidgetProviderInfo,
    spanWidth: Int,
    spanHeight: Int,
    fallbackBitmap: ImageBitmap?
) {
    val spec = AmbientColors.currentSpec
    var inflationFailed by remember(info.provider) { mutableStateOf(false) }

    if (inflationFailed) {
        if (fallbackBitmap != null) {
            Image(
                bitmap = fallbackBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                tint = spec.textMuted,
                modifier = Modifier.size(34.dp)
            )
        }
        return
    }

    val (targetWDp, targetHDp) = remember(spanWidth, spanHeight) {
        computeWidgetPreviewTargetSizeDp(spanWidth, spanHeight)
    }

    AndroidView(
        factory = { ctx ->
            ScaledPreviewContainer(ctx, targetWDp, targetHDp).apply {
                val inflated = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.previewLayout != 0) {
                        val remoteViews = RemoteViews(info.provider.packageName, info.previewLayout)
                        remoteViews.apply(ctx, this)
                    } else {
                        null
                    }
                }.getOrNull()

                if (inflated != null) {
                    val lp = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER
                    )
                    addView(inflated, lp)
                } else {
                    inflationFailed = true
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Non-interactive FrameLayout that measures its child preview at natural span-proportional widget
 * dimensions and smoothly scales it down to fit inside the miniature preview stage without clipping.
 */
private class ScaledPreviewContainer(
    context: Context,
    private val naturalWidthDp: Float,
    private val naturalHeightDp: Float
) : FrameLayout(context) {
    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean = true

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availW = MeasureSpec.getSize(widthMeasureSpec).coerceAtLeast(1)
        val availH = MeasureSpec.getSize(heightMeasureSpec).coerceAtLeast(1)
        setMeasuredDimension(availW, availH)

        if (childCount > 0) {
            val child = getChildAt(0)
            val density = resources.displayMetrics.density
            val naturalW = (naturalWidthDp * density).toInt().coerceAtLeast(availW)
            val naturalH = (naturalHeightDp * density).toInt().coerceAtLeast(availH)
            child.measure(
                MeasureSpec.makeMeasureSpec(naturalW, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(naturalH, MeasureSpec.AT_MOST)
            )
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        if (childCount == 0) return
        val child = getChildAt(0)
        val cw = child.measuredWidth.coerceAtLeast(1)
        val ch = child.measuredHeight.coerceAtLeast(1)
        val pw = (right - left).coerceAtLeast(1)
        val ph = (bottom - top).coerceAtLeast(1)

        val childLeft = (pw - cw) / 2
        val childTop = (ph - ch) / 2
        child.layout(childLeft, childTop, childLeft + cw, childTop + ch)

        val scale = min(pw.toFloat() / cw.toFloat(), ph.toFloat() / ch.toFloat()).coerceIn(0.20f, 1.0f)
        child.pivotX = cw / 2f
        child.pivotY = ch / 2f
        child.scaleX = scale
        child.scaleY = scale
        child.isClickable = false
        child.isFocusable = false
        child.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }
}

private fun loadGroupedSystemWidgets(
    context: Context,
    locale: Locale
): List<SystemWidgetAppGroup> {
    val pm = context.packageManager
    val manager = AppWidgetManager.getInstance(context)
    val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }

    return providers
        .groupBy { it.provider.packageName }
        .mapNotNull { (pkg, pkgProviders) ->
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val appLabel = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
                ?.takeIf { it.isNotBlank() }
                ?: pkg.substringAfterLast('.')

            val appIcon = appInfo?.let {
                runCatching { pm.getApplicationIcon(it).toSafeImageBitmap(maxDimPx = 96) }.getOrNull()
            }

            val entries = pkgProviders.map { info ->
                val label = runCatching { info.loadLabel(pm) }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: appLabel
                val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { info.loadDescription(context)?.toString() }.getOrNull()
                } else {
                    null
                }
                val (spanW, spanH) = computeWidgetCellSpan(info)
                val hasPreviewLayout = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.previewLayout != 0
                SystemWidgetEntry(
                    info = info,
                    label = label,
                    description = description,
                    spanWidth = spanW,
                    spanHeight = spanH,
                    hasPreviewLayout = hasPreviewLayout
                )
            }.sortedWith { a, b ->
                val cmp = collator.compare(a.label, b.label)
                if (cmp != 0) cmp else (a.spanWidth * a.spanHeight).compareTo(b.spanWidth * b.spanHeight)
            }

            if (entries.isEmpty()) null else SystemWidgetAppGroup(
                packageName = pkg,
                appLabel = appLabel,
                appIcon = appIcon,
                widgets = entries
            )
        }
        .sortedWith { a, b -> collator.compare(a.appLabel, b.appLabel) }
}

private fun computeWidgetCellSpan(info: AppWidgetProviderInfo): Pair<Int, Int> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val tw = info.targetCellWidth
        val th = info.targetCellHeight
        if (tw > 0 && th > 0) {
            return tw.coerceIn(1, 6) to th.coerceIn(1, 6)
        }
    }
    val w = ((info.minWidth + 30) / 70).coerceIn(1, 6)
    val h = ((info.minHeight + 30) / 70).coerceIn(1, 6)
    return w to h
}

private fun loadWidgetPreviewBitmap(
    context: Context,
    info: AppWidgetProviderInfo
): ImageBitmap? {
    val previewDrawable = runCatching {
        info.loadPreviewImage(context, DisplayMetrics.DENSITY_XHIGH)
    }.getOrNull()
    if (previewDrawable != null) {
        return previewDrawable.toSafeImageBitmap(maxDimPx = 460)
    }
    val iconDrawable = runCatching {
        info.loadIcon(context, DisplayMetrics.DENSITY_XHIGH)
    }.getOrNull()
    return iconDrawable?.toSafeImageBitmap(maxDimPx = 144)
}

private fun Drawable.toSafeImageBitmap(maxDimPx: Int): ImageBitmap? {
    return runCatching {
        val iw = intrinsicWidth
        val ih = intrinsicHeight
        val (targetW, targetH) = if (iw > 0 && ih > 0) {
            val scale = min(1f, maxDimPx.toFloat() / maxOf(iw, ih).toFloat())
            (iw * scale).toInt().coerceAtLeast(1) to (ih * scale).toInt().coerceAtLeast(1)
        } else {
            maxDimPx.coerceAtMost(128) to maxDimPx.coerceAtMost(128)
        }
        toBitmap(width = targetW, height = targetH).asImageBitmap()
    }.getOrNull()
}
