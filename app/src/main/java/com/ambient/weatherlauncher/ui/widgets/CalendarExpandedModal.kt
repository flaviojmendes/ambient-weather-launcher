package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.CalendarLogic
import com.ambient.weatherlauncher.data.model.CalendarUiState
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Formats an event's duration into a compact human-readable badge (e.g., "All day", "45 min", "1h 30m").
 */
fun formatCalendarEventDuration(event: CalendarEventItem, pt: Boolean): String {
    if (event.allDay) {
        return if (pt) "Dia inteiro" else "All day"
    }
    val durationMs = (event.endMillis - event.startMillis).coerceAtLeast(0L)
    val totalMinutes = (durationMs / 60_000L).toInt()
    if (totalMinutes <= 0) return ""
    val days = totalMinutes / (24 * 60)
    if (days >= 1) {
        val remHours = (totalMinutes % (24 * 60)) / 60
        return if (remHours > 0) "${days}d ${remHours}h" else "${days}d"
    }
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> "${minutes} min"
        minutes == 0 -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarExpandedDialog(
    widgetConfig: WeatherWidgetConfig,
    calendarState: CalendarUiState,
    weather: WeatherSnapshot?,
    use24HourClock: Boolean,
    nowMillis: Long,
    isNightPeriod: Boolean,
    initialSelectedEpochDay: Long? = null,
    initialSelectedEventId: Long? = null,
    actions: CalendarWidgetActions,
    onSelectVisualStyle: ((CalendarVisualStyle) -> Unit)? = null,
    onRequestFrameStyle: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val spec = AmbientColors.currentSpec
    val zone = ZoneId.systemDefault()
    val today = remember(nowMillis) { Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate() }
    val initialDate = remember(initialSelectedEpochDay, today) {
        if (initialSelectedEpochDay != null) {
            runCatching { LocalDate.ofEpochDay(initialSelectedEpochDay) }.getOrDefault(today)
        } else {
            today
        }
    }

    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var displayedMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    var expandedEventIds by remember(initialDate, initialSelectedEventId) {
        mutableStateOf(initialSelectedEventId?.let { setOf(it) } ?: emptySet())
    }
    var showMonthOnCompact by remember { mutableStateOf(true) }

    val visibleEvents = calendarState.visibleEvents
    val dayEvents = remember(visibleEvents, selectedDate) {
        CalendarLogic.eventsForDate(visibleEvents, selectedDate, zone)
    }

    // If opened with a specific event, keep it expanded; if a day has only 1 event, allow instant toggle
    LaunchedEffect(selectedDate) {
        val idsOnDay = dayEvents.mapTo(HashSet()) { it.id }
        expandedEventIds = expandedEventIds.filterTo(HashSet()) { it in idsOnDay }
    }

    val cells = remember(displayedMonth, selectedDate, today, visibleEvents, locale) {
        CalendarLogic.buildMonthGridCells(
            month = displayedMonth,
            selectedDate = selectedDate,
            today = today,
            events = visibleEvents,
            locale = locale,
            zoneId = zone
        )
    }
    val orderedDays = remember(locale) { CalendarLogic.orderedWeekDays(locale) }
    val dayForecast = remember(weather, selectedDate, zone) {
        weather?.dailyForecast?.firstOrNull { ptWeather ->
            Instant.ofEpochSecond(ptWeather.timestampSec).atZone(zone).toLocalDate() == selectedDate
        }
    }

    val selectNewDate: (LocalDate) -> Unit = { target ->
        selectedDate = target
        expandedEventIds = emptySet()
        if (YearMonth.from(target) != displayedMonth) {
            displayedMonth = YearMonth.from(target)
        }
    }

    val dialogShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(14, 28).dp)
    val subCardShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 20).dp)

    Box(
        modifier = Modifier
            .zIndex(95f)
            .fillMaxSize()
            .background(Color(0xBA040814))
            .displayCutoutPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .heightIn(max = 760.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.93f)
                .flagshipSheetSurface(dialogShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(18.dp)
        ) {
            // Top bar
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(spec.accentPrimary.copy(alpha = 0.2f))
                            .border(0.75.dp, spec.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = spec.accentPrimary
                        )
                    }
                    Column {
                        Text(
                            text = if (pt) "Calendário & Agenda" else "Calendar & Schedule",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = spec.textPrimary
                        )
                        Text(
                            text = displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
                                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = {
                            val epoch = selectedDate.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                            actions.onInsertEvent(epoch)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = spec.accentPrimary
                        )
                    }
                    IconButton(onClick = actions.onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = spec.textPrimary
                        )
                    }
                    IconButton(onClick = {
                        val ms = selectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
                        actions.onOpenCalendarApp(ms)
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = spec.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = spec.textPrimary
                        )
                    }
                }
            }

            if (onSelectVisualStyle != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CalendarVisualStyle.entries.forEach { variation ->
                        val isSelected = widgetConfig.calendarVisualStyle == variation
                        Box(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { onSelectVisualStyle(variation) }
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) spec.accentPrimary.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = if (isSelected) 0.9.dp else 0.65.dp,
                                    color = if (isSelected) spec.accentPrimary.copy(alpha = 0.6f) else spec.glassBorder,
                                    shape = CircleShape
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = variation.label(locale),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) spec.accentPrimary else spec.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = spec.glassBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            if (!calendarState.hasPermission) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 360.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (pt) "Acesso ao Calendário Necessário" else "Calendar Access Needed",
                            style = MaterialTheme.typography.titleMedium,
                            color = spec.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (pt) {
                                "Conceda permissão de leitura para sincronizar seus eventos locais e do Google Calendar."
                            } else {
                                "Grant read permission to sync your local and Google Calendar events into all 5 widget variations."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = spec.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = actions.onRequestPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = spec.accentPrimary,
                                contentColor = spec.deepBackdrop
                            )
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pt) "Permitir Calendário" else "Grant Permission")
                        }
                    }
                }
                return@Column
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth >= 600.dp

                val monthPane: @Composable (Modifier) -> Unit = { paneModifier ->
                    Column(modifier = paneModifier) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
                                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
                                style = MaterialTheme.typography.titleSmall,
                                color = spec.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { selectNewDate(today) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(if (pt) "Hoje" else "Today", fontSize = 11.sp, color = spec.accentPrimary)
                                }
                                IconButton(
                                    onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = spec.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = spec.textPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            orderedDays.forEach { dow ->
                                Text(
                                    text = dow.getDisplayName(TextStyle.SHORT, locale).take(3).uppercase(locale),
                                    color = spec.textMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val visibleRowCount = remember(cells) {
                            if (cells.drop(35).any { it.inCurrentMonth }) 6 else 5
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (row in 0 until visibleRowCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cell = cells[row * 7 + col]
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(if (wide) 42.dp else 34.dp)
                                                .tactileClickable(
                                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                                    hapticOnTap = true,
                                                    showRipple = false
                                                ) { selectNewDate(cell.date) }
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        cell.isSelected && cell.isToday -> spec.accentPrimary.copy(alpha = 0.34f)
                                                        cell.isSelected -> spec.accentPrimary.copy(alpha = 0.22f)
                                                        cell.isToday -> Color.White.copy(alpha = 0.12f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (cell.isSelected || cell.isToday) 1.dp else 0.dp,
                                                    color = when {
                                                        cell.isSelected -> spec.accentPrimary
                                                        cell.isToday -> spec.accentPrimary.copy(alpha = 0.5f)
                                                        else -> Color.Transparent
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = cell.date.dayOfMonth.toString(),
                                                color = if (cell.inCurrentMonth) {
                                                    if (cell.isSelected) spec.textPrimary else spec.textPrimary.copy(alpha = 0.92f)
                                                } else {
                                                    spec.textMuted.copy(alpha = 0.45f)
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = if (cell.isToday || cell.isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                }
                                            )
                                            if (cell.dotColors.isNotEmpty() && cell.inCurrentMonth) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                                    modifier = Modifier.padding(top = 1.5.dp)
                                                ) {
                                                    cell.dotColors.take(4).forEach { rawColor ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.5.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(rawColor))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (calendarState.calendars.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                calendarState.calendars.forEach { cal ->
                                    val hidden = cal.calendarId in calendarState.hiddenCalendarIds
                                    FilterChip(
                                        selected = !hidden,
                                        onClick = { actions.onToggleCalendarVisibility(cal.calendarId) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(cal.color))
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = cal.displayName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 11.sp
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(cal.color).copy(alpha = 0.22f),
                                            selectedLabelColor = spec.textPrimary,
                                            labelColor = spec.textSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                val agendaPane: @Composable (Modifier) -> Unit = { paneModifier ->
                    val allExpanded = dayEvents.isNotEmpty() && dayEvents.all { it.id in expandedEventIds }

                    Column(
                        modifier = paneModifier
                            .clip(subCardShape)
                            .background(spec.glassCardBg)
                            .border(0.85.dp, spec.glassBorder, subCardShape)
                            .padding(12.dp)
                    ) {
                        // Day Navigator & Summary Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { selectNewDate(selectedDate.minusDays(1)) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = if (pt) "Dia anterior" else "Previous day",
                                    tint = spec.textPrimary
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = CalendarLogic.formatRelativeDayLabel(selectedDate, today, pt, locale),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = spec.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (dayEvents.isNotEmpty()) spec.accentPrimary.copy(alpha = 0.20f)
                                                else Color.White.copy(alpha = 0.08f)
                                            )
                                            .padding(horizontal = 7.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(
                                            text = when (dayEvents.size) {
                                                0 -> if (pt) "Livre" else "Clear"
                                                1 -> if (pt) "1 evento" else "1 event"
                                                else -> if (pt) "${dayEvents.size} eventos" else "${dayEvents.size} events"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = if (dayEvents.isNotEmpty()) spec.accentPrimary else spec.textMuted
                                        )
                                    }
                                }
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", locale))
                                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = spec.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { selectNewDate(selectedDate.plusDays(1)) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = if (pt) "Próximo dia" else "Next day",
                                    tint = spec.textPrimary
                                )
                            }
                        }

                        // Secondary utility strip: Weather forecast for the day + Expand All + Focus Day toggle
                        if (dayForecast != null || dayEvents.size >= 2 || !wide) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (dayForecast != null) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.07f))
                                            .border(0.6.dp, spec.glassBorder, CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        WeatherConditionIcon(
                                            weatherId = dayForecast.weatherId,
                                            isNight = isNightPeriod && selectedDate == today,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${dayForecast.tempMaxCelsius.roundToInt()}° / ${dayForecast.tempMinCelsius.roundToInt()}°",
                                            color = spec.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val rainPct = dayForecast.precipProbabilityMax.coerceIn(0, 100)
                                        if (rainPct >= 15) {
                                            Icon(
                                                imageVector = Icons.Rounded.WaterDrop,
                                                contentDescription = null,
                                                tint = spec.accentPrimary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "$rainPct%",
                                                color = spec.accentPrimary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                if (dayEvents.size >= 2) {
                                    Row(
                                        modifier = Modifier
                                            .tactileClickable(
                                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                                hapticOnTap = true,
                                                showRipple = false
                                            ) {
                                                expandedEventIds = if (allExpanded) {
                                                    emptySet()
                                                } else {
                                                    dayEvents.mapTo(HashSet()) { it.id }
                                                }
                                            }
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.07f))
                                            .border(0.6.dp, spec.glassBorder, CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                            contentDescription = null,
                                            tint = spec.accentPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (allExpanded) {
                                                if (pt) "Recolher" else "Collapse"
                                            } else {
                                                if (pt) "Expandir" else "Expand all"
                                            },
                                            color = spec.textSecondary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                if (!wide) {
                                    Row(
                                        modifier = Modifier
                                            .tactileClickable(
                                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                                hapticOnTap = true,
                                                showRipple = false
                                            ) { showMonthOnCompact = !showMonthOnCompact }
                                            .clip(CircleShape)
                                            .background(spec.accentPrimary.copy(alpha = 0.14f))
                                            .border(0.6.dp, spec.accentPrimary.copy(alpha = 0.4f), CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = spec.accentPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (showMonthOnCompact) {
                                                if (pt) "Focar dia" else "Focus day"
                                            } else {
                                                if (pt) "Ver mês" else "Show month"
                                            },
                                            color = spec.accentPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (dayEvents.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = spec.textMuted,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = if (pt) "Nenhum compromisso neste dia" else "No events scheduled on this day",
                                        color = spec.textSecondary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val startMs = selectedDate.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                                            actions.onInsertEvent(startMs)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (pt) "Criar Evento" else "New Event")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 4.dp)
                            ) {
                                items(dayEvents, key = { "exp-${selectedDate.toEpochDay()}-${it.id}-${it.startMillis}" }) { ev ->
                                    val isExpanded = ev.id in expandedEventIds
                                    ExpandableDayEventCard(
                                        event = ev,
                                        isExpanded = isExpanded,
                                        isOngoing = ev.isHappeningNow(nowMillis, zone),
                                        use24HourClock = use24HourClock,
                                        pt = pt,
                                        zone = zone,
                                        locale = locale,
                                        onToggleExpand = {
                                            expandedEventIds = if (isExpanded) {
                                                expandedEventIds - ev.id
                                            } else {
                                                expandedEventIds + ev.id
                                            }
                                        },
                                        onOpenInApp = { actions.onOpenEvent(ev.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        monthPane(Modifier.weight(0.46f).fillMaxHeight())
                        agendaPane(Modifier.weight(0.54f).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = showMonthOnCompact,
                            enter = expandVertically(FlagshipMotion.sheetSpring()) + fadeIn(),
                            exit = shrinkVertically(FlagshipMotion.sheetSpring()) + fadeOut()
                        ) {
                            monthPane(Modifier.fillMaxWidth())
                        }
                        agendaPane(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableDayEventCard(
    event: CalendarEventItem,
    isExpanded: Boolean,
    isOngoing: Boolean,
    use24HourClock: Boolean,
    pt: Boolean,
    zone: ZoneId,
    locale: Locale,
    onToggleExpand: () -> Unit,
    onOpenInApp: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val evColor = Color(event.calendarColor)
    val cardShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(10, 16).dp)
    val durationLabel = remember(event, pt) { formatCalendarEventDuration(event, pt) }
    val timeRangeText = remember(event, use24HourClock, pt, zone, locale) {
        CalendarLogic.formatEventTimeRange(event, use24HourClock, pt, zone, locale)
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = FlagshipMotion.sheetSpring(),
        label = "eventExpandChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onToggleExpand
            )
            .clip(cardShape)
            .background(
                when {
                    isOngoing -> evColor.copy(alpha = 0.20f)
                    isExpanded -> spec.glassCardHighlight
                    else -> Color.White.copy(alpha = 0.055f)
                }
            )
            .border(
                width = if (isOngoing || isExpanded) 1.dp else 0.7.dp,
                color = when {
                    isOngoing -> evColor.copy(alpha = 0.65f)
                    isExpanded -> evColor.copy(alpha = 0.50f)
                    else -> spec.glassBorder
                },
                shape = cardShape
            )
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(evColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = event.title,
                        color = spec.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (isExpanded) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOngoing) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(evColor.copy(alpha = 0.30f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (pt) "AGORA" else "NOW",
                                color = spec.textPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = timeRangeText,
                        color = spec.textSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (durationLabel.isNotBlank()) {
                        Text(
                            text = "· $durationLabel",
                            color = spec.accentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                if (!isExpanded && event.location.isNotBlank()) {
                    Text(
                        text = event.location,
                        color = spec.textMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (isExpanded) {
                    if (pt) "Recolher evento" else "Collapse event"
                } else {
                    if (pt) "Expandir evento" else "Expand event"
                },
                tint = if (isExpanded) spec.accentPrimary else spec.textMuted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(FlagshipMotion.sheetSpring()) + fadeIn(),
            exit = shrinkVertically(FlagshipMotion.sheetSpring()) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = spec.glassBorder.copy(alpha = 0.6f))

                // Calendar Source Chip + Full Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(evColor.copy(alpha = 0.22f))
                            .border(0.6.dp, evColor.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(evColor)
                        )
                        Text(
                            text = event.calendarDisplayName,
                            color = spec.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (durationLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = durationLabel,
                                color = spec.textSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (event.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = null,
                            tint = spec.accentPrimary,
                            modifier = Modifier.size(15.dp).padding(top = 1.dp)
                        )
                        Text(
                            text = event.location,
                            color = spec.textPrimary,
                            fontSize = 12.5.sp
                        )
                    }
                }

                if (event.organizer.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = spec.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = event.organizer,
                            color = spec.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (event.description.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = spec.textMuted,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = event.description.trim(),
                            color = spec.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 17.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onOpenInApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = evColor.copy(alpha = 0.88f),
                            contentColor = Color.White
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pt) "Abrir no Calendário" else "Open in Calendar",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
