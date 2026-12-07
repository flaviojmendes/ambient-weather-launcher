package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.CalendarLogic
import com.ambient.weatherlauncher.data.model.CalendarMonthCell
import com.ambient.weatherlauncher.data.model.CalendarTimelineBlock
import com.ambient.weatherlauncher.data.model.CalendarUiState
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.DailyForecastPoint
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class CalendarWidgetActions(
    val onRequestPermission: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onToggleCalendarVisibility: (Long) -> Unit = {},
    val onOpenCalendarApp: (Long?) -> Unit = {},
    val onOpenEvent: (Long) -> Unit = {},
    val onInsertEvent: (Long?) -> Unit = {},
    val onOpenExpanded: (initialSelectedEpochDay: Long?, initialSelectedEventId: Long?) -> Unit = { _, _ -> }
)

@Composable
internal fun CalendarWidgetContent(
    calendarState: CalendarUiState,
    weather: WeatherSnapshot?,
    visualStyle: CalendarVisualStyle,
    use24HourClock: Boolean,
    nowMillis: Long,
    isNightPeriod: Boolean,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow,
    actions: CalendarWidgetActions,
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)

    if (!calendarState.hasPermission) {
        CalendarPermissionCard(
            pt = pt,
            palette = palette,
            scale = scale,
            availHeightDp = availHeightDp,
            onRequestPermission = actions.onRequestPermission,
            modifier = modifier
        )
        return
    }

    when (visualStyle) {
        CalendarVisualStyle.NEXT_UP_FOCUS -> NextUpFocusCalendarView(
            calendarState = calendarState,
            weather = weather,
            use24HourClock = use24HourClock,
            nowMillis = nowMillis,
            isNightPeriod = isNightPeriod,
            contentTint = contentTint,
            palette = palette,
            scale = scale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            textShadow = textShadow,
            actions = actions,
            locale = locale,
            pt = pt,
            modifier = modifier
        )

        CalendarVisualStyle.AGENDA_LIST -> AgendaListCalendarView(
            calendarState = calendarState,
            use24HourClock = use24HourClock,
            nowMillis = nowMillis,
            contentTint = contentTint,
            palette = palette,
            scale = scale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            actions = actions,
            locale = locale,
            pt = pt,
            modifier = modifier
        )

        CalendarVisualStyle.TODAY_TIMELINE -> TodayTimelineCalendarView(
            calendarState = calendarState,
            use24HourClock = use24HourClock,
            nowMillis = nowMillis,
            contentTint = contentTint,
            palette = palette,
            scale = scale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            actions = actions,
            locale = locale,
            pt = pt,
            modifier = modifier
        )

        CalendarVisualStyle.MONTH_GRID -> MonthGridCalendarView(
            calendarState = calendarState,
            use24HourClock = use24HourClock,
            nowMillis = nowMillis,
            contentTint = contentTint,
            palette = palette,
            scale = scale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            actions = actions,
            locale = locale,
            pt = pt,
            modifier = modifier
        )

        CalendarVisualStyle.WEEK_STRIP_WEATHER -> WeekStripWeatherCalendarView(
            calendarState = calendarState,
            weather = weather,
            use24HourClock = use24HourClock,
            nowMillis = nowMillis,
            isNightPeriod = isNightPeriod,
            contentTint = contentTint,
            palette = palette,
            scale = scale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            actions = actions,
            locale = locale,
            pt = pt,
            modifier = modifier
        )
    }
}

@Composable
private fun CalendarPermissionCard(
    pt: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    availHeightDp: Float,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compact = availHeightDp < 130f
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileClickable(
                        pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onRequestPermission
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accent.copy(alpha = 0.11f))
                    .border(0.65.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pt) "Conectar Calendário" else "Connect Calendar",
                        color = palette.primary,
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pt) "Toque para liberar eventos" else "Tap to grant calendar access",
                        color = palette.secondary,
                        fontSize = (10.5f * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.16f))
                        .border(1.dp, palette.accent.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (pt) "Calendário & Agenda" else "Calendar & Schedule",
                    color = palette.primary,
                    fontSize = (14.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pt) {
                        "Permita acesso para exibir compromissos reais em 5 layouts."
                    } else {
                        "Allow calendar read access to show your real events across 5 layouts."
                    },
                    color = palette.secondary,
                    fontSize = (11f * scale).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onRequestPermission
                        )
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.18f))
                        .border(0.65.dp, palette.accent.copy(alpha = 0.38f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (pt) "Permitir Calendário" else "Grant Access",
                        color = palette.primary,
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun NextUpFocusCalendarView(
    calendarState: CalendarUiState,
    weather: WeatherSnapshot?,
    use24HourClock: Boolean,
    nowMillis: Long,
    isNightPeriod: Boolean,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow,
    actions: CalendarWidgetActions,
    locale: Locale,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    val events = calendarState.visibleEvents
    val focus = remember(events, nowMillis) {
        CalendarLogic.buildNextEventFocus(events = events, nowMillis = nowMillis)
    }
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val compact = availHeightDp < 138f
    val narrow = availWidthDp < 230f

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (!compact) {
            CalendarCardHeader(
                title = if (pt) "PRÓXIMO COMPROMISSO" else "NEXT UP",
                subtitle = CalendarLogic.formatRelativeDayLabel(today, today, pt, locale),
                isLoading = calendarState.isLoading,
                palette = palette,
                scale = scale,
                narrow = narrow,
                onRefresh = actions.onRefresh,
                onInsert = { actions.onInsertEvent(nowMillis) },
                onExpand = { actions.onOpenExpanded(today.toEpochDay(), focus.primaryEvent?.id) }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        val primary = focus.primaryEvent
        if (primary == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .tactileClickable(
                        pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                        showRipple = false
                    ) {
                        actions.onOpenExpanded(today.toEpochDay(), null)
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = palette.good,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (pt) "Agenda livre" else "Schedule is clear",
                            color = palette.primary,
                            fontSize = ((if (compact) 13f else 14.5f) * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact || availWidthDp >= 220f) {
                            Text(
                                text = if (pt) "Nenhum próximo evento encontrado" else "No upcoming events queued",
                                color = palette.secondary,
                                fontSize = (10.5f * scale).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            return@Column
        }

        val eventColor = resolveEventColor(primary, contentTint, palette)
        val badgeText = when {
            focus.isOngoing && primary.allDay -> if (pt) "HOJE" else "ALL DAY"
            focus.isOngoing -> {
                val left = CalendarLogic.formatDurationMinutes(focus.minutesUntilOrRemaining, pt)
                if (pt) "AGORA · $left rest." else "NOW · $left left"
            }
            else -> {
                val evDate = Instant.ofEpochMilli(primary.startMillis).atZone(zone).toLocalDate()
                if (evDate == today) {
                    val until = CalendarLogic.formatDurationMinutes(focus.minutesUntilOrRemaining, pt)
                    if (focus.minutesUntilOrRemaining <= 1) {
                        if (pt) "EM BREVE" else "STARTING"
                    } else {
                        if (pt) "EM $until" else "IN $until"
                    }
                } else {
                    CalendarLogic.formatRelativeDayLabel(evDate, today, pt, locale).uppercase(locale)
                }
            }
        }
        val eventWeather = remember(weather, primary.startMillis) {
            findHourlyWeatherNear(weather, primary.startMillis)
        }

        Column(
            modifier = Modifier
                .then(if (focus.upcomingQueue.isEmpty() || compact) Modifier.weight(1f) else Modifier)
                .fillMaxWidth()
                .tactileClickable(
                    pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                    showRipple = false
                ) {
                    actions.onOpenExpanded(today.toEpochDay(), primary.id)
                }
                .clip(RoundedCornerShape(14.dp))
                .background(eventColor.copy(alpha = if (focus.isOngoing) 0.14f else 0.09f))
                .border(
                    0.65.dp,
                    eventColor.copy(alpha = if (focus.isOngoing) 0.38f else 0.22f),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(if (compact) 28.dp else 40.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(eventColor)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(eventColor.copy(alpha = 0.24f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = palette.primary,
                                fontSize = (9.5f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = CalendarLogic.formatEventTimeRange(primary, use24HourClock, pt, zone, locale),
                            color = palette.secondary,
                            fontSize = (10.5f * scale).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = primary.title,
                        color = palette.primary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = ((if (compact) 13.5f else 15.5f) * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = textShadow
                        ),
                        maxLines = if (compact || availHeightDp < 185f) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact && (primary.location.isNotBlank() || (!narrow && primary.calendarDisplayName.isNotBlank()))) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (primary.location.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Place,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = primary.location,
                                    color = palette.secondary,
                                    fontSize = (10.5f * scale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            } else {
                                Text(
                                    text = primary.calendarDisplayName,
                                    color = palette.secondary,
                                    fontSize = (10f * scale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (eventWeather != null && availWidthDp >= 225f) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x26000000))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        WeatherConditionIcon(
                            weatherId = eventWeather.second,
                            isNight = isNightPeriod,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${eventWeather.first}°",
                            color = palette.primary,
                            fontSize = (11f * scale).sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (focus.isOngoing && !primary.allDay) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(focus.progressFraction.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(eventColor)
                    )
                }
            }
        }

        val maxQueueRows = if (compact) {
            if (availHeightDp >= 104f && focus.upcomingQueue.isNotEmpty()) 1 else 0
        } else {
            ((availHeightDp - 148f) / 30f).toInt().coerceIn(0, 3)
        }

        if (maxQueueRows > 0 && focus.upcomingQueue.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                focus.upcomingQueue.take(maxQueueRows).forEach { nextEv ->
                    val evColor = resolveEventColor(nextEv, contentTint, palette)
                    val evDate = Instant.ofEpochMilli(nextEv.startMillis).atZone(zone).toLocalDate()
                    val timeLabel = if (nextEv.allDay || evDate != today) {
                        "${CalendarLogic.formatRelativeDayLabel(evDate, today, pt, locale)} · ${
                            CalendarLogic.formatEventStartShort(nextEv, use24HourClock, pt, zone, locale)
                        }"
                    } else {
                        CalendarLogic.formatEventStartShort(nextEv, use24HourClock, pt, zone, locale)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(
                                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                                showRipple = false
                            ) {
                                actions.onOpenExpanded(evDate.toEpochDay(), nextEv.id)
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .padding(horizontal = 8.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(evColor)
                        )
                        Text(
                            text = nextEv.title,
                            color = palette.primary,
                            fontSize = (11.5f * scale).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = timeLabel,
                            color = palette.secondary,
                            fontSize = (10.5f * scale).sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaListCalendarView(
    calendarState: CalendarUiState,
    use24HourClock: Boolean,
    nowMillis: Long,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    actions: CalendarWidgetActions,
    locale: Locale,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    val events = calendarState.visibleEvents
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val grouped = remember(events, nowMillis) {
        CalendarLogic.groupUpcomingAgendaByDate(events = events, nowMillis = nowMillis, horizonDays = 21)
    }
    val compact = availHeightDp < 130f
    val narrow = availWidthDp < 235f
    val totalCount = remember(grouped) { grouped.sumOf { it.second.size } }

    Column(modifier = modifier.fillMaxSize()) {
        if (!compact) {
            CalendarCardHeader(
                title = if (pt) "AGENDA" else "UPCOMING AGENDA",
                subtitle = if (totalCount == 0) {
                    if (pt) "Livre" else "Clear"
                } else {
                    if (pt) "$totalCount eventos" else "$totalCount events"
                },
                isLoading = calendarState.isLoading,
                palette = palette,
                scale = scale,
                narrow = narrow,
                onRefresh = actions.onRefresh,
                onInsert = { actions.onInsertEvent(nowMillis) },
                onExpand = { actions.onOpenExpanded(today.toEpochDay(), null) }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (grouped.isEmpty()) {
            EmptyCalendarState(
                pt = pt,
                palette = palette,
                scale = scale,
                onClick = { actions.onOpenExpanded(today.toEpochDay(), null) },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            grouped.forEach { (date, dayEvents) ->
                item(key = "hdr-${date.toEpochDay()}") {
                    val isToday = date == today
                    Text(
                        text = CalendarLogic.formatRelativeDayLabel(date, today, pt, locale).uppercase(locale),
                        color = if (isToday) palette.accent else palette.secondary,
                        fontSize = (10f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 2.dp, bottom = 1.dp)
                    )
                }
                items(dayEvents, key = { "ag-${date.toEpochDay()}-${it.id}-${it.startMillis}" }) { event ->
                    CompactEventCardRow(
                        event = event,
                        isOngoing = event.isHappeningNow(nowMillis, zone),
                        use24HourClock = use24HourClock,
                        contentTint = contentTint,
                        palette = palette,
                        scale = scale,
                        narrow = narrow,
                        pt = pt,
                        zone = zone,
                        locale = locale,
                        onClick = { actions.onOpenExpanded(date.toEpochDay(), event.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayTimelineCalendarView(
    calendarState: CalendarUiState,
    use24HourClock: Boolean,
    nowMillis: Long,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    actions: CalendarWidgetActions,
    locale: Locale,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    val events = calendarState.visibleEvents
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val timeline = remember(events, today, nowMillis) {
        CalendarLogic.buildTodayTimeline(events = events, date = today, nowMillis = nowMillis, zoneId = zone)
    }
    val compact = availHeightDp < 130f
    val narrow = availWidthDp < 235f
    val nowTimeText = remember(nowMillis, use24HourClock, locale) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        Instant.ofEpochMilli(nowMillis).atZone(zone).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!compact) {
            CalendarCardHeader(
                title = if (pt) "LINHA DO TEMPO · HOJE" else "TODAY TIMELINE",
                subtitle = nowTimeText,
                isLoading = calendarState.isLoading,
                palette = palette,
                scale = scale,
                narrow = narrow,
                onRefresh = actions.onRefresh,
                onInsert = { actions.onInsertEvent(nowMillis) },
                onExpand = { actions.onOpenExpanded(today.toEpochDay(), null) }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (timeline.isEmpty()) {
            EmptyCalendarState(
                pt = pt,
                palette = palette,
                scale = scale,
                messagePt = "Sem compromissos hoje",
                messageEn = "No events scheduled today",
                onClick = { actions.onOpenExpanded(today.toEpochDay(), null) },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(
                items = timeline,
                key = { block ->
                    when (block) {
                        is CalendarTimelineBlock.AllDayStrip -> "allday-${block.events.firstOrNull()?.id ?: 0L}"
                        is CalendarTimelineBlock.EventEntry -> "ev-${block.event.id}-${block.event.startMillis}"
                        is CalendarTimelineBlock.FreeGap -> "gap-${block.startMillis}"
                    }
                }
            ) { block ->
                when (block) {
                    is CalendarTimelineBlock.AllDayStrip -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accent.copy(alpha = 0.14f))
                                .border(1.dp, palette.accent.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                                .clickable {
                                    actions.onOpenExpanded(today.toEpochDay(), block.events.firstOrNull()?.id)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (pt) "DIA TODO" else "ALL DAY",
                                color = palette.accent,
                                fontSize = (9.5f * scale).sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = block.events.joinToString(" · ") { it.title },
                                color = palette.primary,
                                fontSize = (11.5f * scale).sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is CalendarTimelineBlock.FreeGap -> {
                        if (!compact) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (narrow) 40.dp else 46.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(palette.good.copy(alpha = 0.55f))
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = palette.good.copy(alpha = 0.25f)
                                )
                                Text(
                                    text = "${CalendarLogic.formatDurationMinutes(block.durationMinutes, pt)} ${
                                        if (pt) "livre" else "free"
                                    }",
                                    color = palette.good.copy(alpha = 0.85f),
                                    fontSize = (9.5f * scale).sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    is CalendarTimelineBlock.EventEntry -> {
                        val ev = block.event
                        val evColor = resolveEventColor(ev, contentTint, palette)
                        val startText = CalendarLogic.formatEventStartShort(ev, use24HourClock, pt, zone, locale)
                        val rowAlpha = if (block.isPast) 0.54f else 1f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(rowAlpha)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (block.isOngoing) evColor.copy(alpha = 0.20f) else Color(0x1E000000)
                                )
                                .border(
                                    width = if (block.isOngoing) 1.dp else 0.5.dp,
                                    color = if (block.isOngoing) evColor.copy(alpha = 0.65f) else Color(0x26FFFFFF),
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable { actions.onOpenExpanded(today.toEpochDay(), ev.id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = startText,
                                color = if (block.isOngoing) evColor else palette.secondary,
                                fontSize = (11f * scale).sp,
                                fontWeight = if (block.isOngoing) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.width(if (narrow) 40.dp else 46.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(evColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.title,
                                    color = palette.primary,
                                    fontSize = (12f * scale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!narrow && (block.isOngoing || ev.location.isNotBlank())) {
                                    val sub = if (block.isOngoing) {
                                        val minsLeft = ((ev.endMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(1)
                                        "${if (pt) "Agora" else "Now"} · ${CalendarLogic.formatDurationMinutes(minsLeft, pt)} ${
                                            if (pt) "rest." else "left"
                                        }" + if (ev.location.isNotBlank()) " · ${ev.location}" else ""
                                    } else {
                                        ev.location
                                    }
                                    Text(
                                        text = sub,
                                        color = palette.secondary,
                                        fontSize = (10f * scale).sp,
                                        maxLines = 1,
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
}

@Composable
private fun MonthGridCalendarView(
    calendarState: CalendarUiState,
    use24HourClock: Boolean,
    nowMillis: Long,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    actions: CalendarWidgetActions,
    locale: Locale,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    val events = calendarState.visibleEvents
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val cells = remember(displayedMonth, selectedDate, today, events, locale) {
        CalendarLogic.buildMonthGridCells(
            month = displayedMonth,
            selectedDate = selectedDate,
            today = today,
            events = events,
            locale = locale,
            zoneId = zone
        )
    }
    val orderedDays = remember(locale) { CalendarLogic.orderedWeekDays(locale) }
    val selectedDayEvents = remember(events, selectedDate) {
        CalendarLogic.eventsForDate(events, selectedDate, zone)
    }
    val showTwoPane = availWidthDp >= 370f && availHeightDp >= 145f
    val showStackedEvents = !showTwoPane && availHeightDp >= 220f
    val rowCount = remember(cells) { if (cells.drop(35).any { it.inCurrentMonth }) 6 else 5 }

    val monthHeaderText = remember(displayedMonth, locale, availWidthDp) {
        val pattern = if (availWidthDp < 230f) "MMM yyyy" else "MMMM yyyy"
        displayedMonth.format(DateTimeFormatter.ofPattern(pattern, locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    if (showTwoPane) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                MonthGridMatrix(
                    monthTitle = monthHeaderText,
                    orderedDays = orderedDays,
                    cells = cells,
                    rowCount = rowCount,
                    contentTint = contentTint,
                    palette = palette,
                    scale = scale,
                    compactCells = availHeightDp < 195f,
                    narrowGrid = false,
                    locale = locale,
                    onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                    onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                    onTapTitle = {
                        displayedMonth = YearMonth.from(today)
                        selectedDate = today
                    },
                    onSelectDate = { date ->
                        if (selectedDate == date) {
                            actions.onOpenExpanded(date.toEpochDay(), null)
                        } else {
                            selectedDate = date
                            if (YearMonth.from(date) != displayedMonth) {
                                displayedMonth = YearMonth.from(date)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x1E000000))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { actions.onOpenExpanded(selectedDate.toEpochDay(), null) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = CalendarLogic.formatRelativeDayLabel(selectedDate, today, pt, locale),
                        color = palette.primary,
                        fontSize = (12.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                if (selectedDayEvents.isEmpty()) {
                    EmptyCalendarState(
                        pt = pt,
                        palette = palette,
                        scale = scale,
                        messagePt = "Dia livre",
                        messageEn = "No events",
                        onClick = { actions.onOpenExpanded(selectedDate.toEpochDay(), null) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(selectedDayEvents, key = { "m-${it.id}-${it.startMillis}" }) { event ->
                            CompactEventCardRow(
                                event = event,
                                isOngoing = event.isHappeningNow(nowMillis, zone),
                                use24HourClock = use24HourClock,
                                contentTint = contentTint,
                                palette = palette,
                                scale = scale,
                                narrow = true,
                                pt = pt,
                                zone = zone,
                                locale = locale,
                                onClick = { actions.onOpenExpanded(selectedDate.toEpochDay(), event.id) }
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            MonthGridMatrix(
                monthTitle = monthHeaderText,
                orderedDays = orderedDays,
                cells = cells,
                rowCount = rowCount,
                contentTint = contentTint,
                palette = palette,
                scale = scale,
                compactCells = availHeightDp < 170f || showStackedEvents,
                narrowGrid = availWidthDp < 245f,
                locale = locale,
                onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                onTapTitle = {
                    if (displayedMonth == YearMonth.from(today) && selectedDate == today) {
                        actions.onOpenExpanded(today.toEpochDay(), null)
                    } else {
                        displayedMonth = YearMonth.from(today)
                        selectedDate = today
                    }
                },
                onSelectDate = { date ->
                    if (!showStackedEvents || selectedDate == date) {
                        selectedDate = date
                        if (YearMonth.from(date) != displayedMonth) {
                            displayedMonth = YearMonth.from(date)
                        }
                        actions.onOpenExpanded(date.toEpochDay(), null)
                    } else {
                        selectedDate = date
                        if (YearMonth.from(date) != displayedMonth) {
                            displayedMonth = YearMonth.from(date)
                        }
                    }
                },
                modifier = if (showStackedEvents) {
                    Modifier.fillMaxWidth().weight(0.56f)
                } else {
                    Modifier.fillMaxSize()
                }
            )

            if (showStackedEvents) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color(0x26FFFFFF))
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { actions.onOpenExpanded(selectedDate.toEpochDay(), null) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = CalendarLogic.formatRelativeDayLabel(selectedDate, today, pt, locale),
                        color = palette.accent,
                        fontSize = (11f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = if (selectedDayEvents.isEmpty()) {
                            if (pt) "Livre" else "Clear"
                        } else {
                            "${selectedDayEvents.size}"
                        },
                        color = palette.secondary,
                        fontSize = (10.5f * scale).sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Column(
                    modifier = Modifier.weight(0.44f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selectedDayEvents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { actions.onOpenExpanded(selectedDate.toEpochDay(), null) },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = if (pt) "Nenhum evento nesta data" else "No events on this day",
                                color = palette.secondary,
                                fontSize = (11f * scale).sp
                            )
                        }
                    } else {
                        val maxRows = ((availHeightDp * 0.40f) / 34f).toInt().coerceIn(1, 3)
                        selectedDayEvents.take(maxRows).forEach { ev ->
                            CompactEventCardRow(
                                event = ev,
                                isOngoing = ev.isHappeningNow(nowMillis, zone),
                                use24HourClock = use24HourClock,
                                contentTint = contentTint,
                                palette = palette,
                                scale = scale,
                                narrow = availWidthDp < 245f,
                                pt = pt,
                                zone = zone,
                                locale = locale,
                                onClick = { actions.onOpenExpanded(selectedDate.toEpochDay(), ev.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGridMatrix(
    monthTitle: String,
    orderedDays: List<java.time.DayOfWeek>,
    cells: List<CalendarMonthCell>,
    rowCount: Int,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    compactCells: Boolean,
    narrowGrid: Boolean,
    locale: Locale,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTapTitle: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = monthTitle,
                color = palette.primary,
                fontSize = ((if (compactCells) 12.5f else 14f) * scale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTapTitle)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x22000000))
                        .clickable(onClick = onPrevMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x22000000))
                        .clickable(onClick = onNextMonth),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compactCells) 2.dp else 4.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            orderedDays.forEach { dow ->
                val style = if (narrowGrid) TextStyle.NARROW else TextStyle.SHORT
                val lbl = dow.getDisplayName(style, locale).take(if (narrowGrid) 1 else 2)
                Text(
                    text = lbl.uppercase(locale),
                    color = palette.secondary,
                    fontSize = ((if (compactCells) 8.5f else 9.5f) * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(if (compactCells) 1.dp else 3.dp))

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compactCells) 1.dp else 2.dp)
        ) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (col in 0 until 7) {
                        val cell = cells[row * 7 + col]
                        val bgColor = when {
                            cell.isToday -> palette.accent.copy(alpha = 0.34f)
                            cell.isSelected -> Color(0x30FFFFFF)
                            else -> Color.Transparent
                        }
                        val borderColor = when {
                            cell.isSelected && !cell.isToday -> palette.accent.copy(alpha = 0.72f)
                            cell.isToday -> palette.accent.copy(alpha = 0.85f)
                            else -> Color.Transparent
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(bgColor)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                    } else Modifier
                                )
                                .clickable { onSelectDate(cell.date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = cell.date.dayOfMonth.toString(),
                                color = when {
                                    cell.isToday || cell.isSelected -> palette.primary
                                    cell.inCurrentMonth -> palette.primary.copy(alpha = 0.88f)
                                    else -> palette.secondary.copy(alpha = 0.35f)
                                },
                                fontSize = ((if (compactCells) 10.5f else 11.5f) * scale).sp,
                                lineHeight = ((if (compactCells) 12f else 13f) * scale).sp,
                                fontWeight = if (cell.isToday || cell.isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            if (cell.dotColors.isNotEmpty() && cell.inCurrentMonth) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(top = 0.5.dp)
                                ) {
                                    cell.dotColors.forEach { rawColor ->
                                        val dotColor = if (contentTint == WidgetContentTint.ORIGINAL) {
                                            Color(rawColor)
                                        } else {
                                            palette.accent
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(if (compactCells) 3.5.dp else 4.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStripWeatherCalendarView(
    calendarState: CalendarUiState,
    weather: WeatherSnapshot?,
    use24HourClock: Boolean,
    nowMillis: Long,
    isNightPeriod: Boolean,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    actions: CalendarWidgetActions,
    locale: Locale,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    val events = calendarState.visibleEvents
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    var selectedDate by remember { mutableStateOf(today) }

    val weekDays = remember(today) { List(7) { today.plusDays(it.toLong()) } }
    val dailyWeatherByDate = remember(weather, zone) {
        weather?.dailyForecast?.associateBy { point ->
            Instant.ofEpochSecond(point.timestampSec).atZone(zone).toLocalDate()
        }.orEmpty()
    }
    val selectedDayEvents = remember(events, selectedDate) {
        CalendarLogic.eventsForDate(events, selectedDate, zone)
    }
    val selectedWeather = dailyWeatherByDate[selectedDate]
    val stripOnly = availHeightDp < 145f
    val narrow = availWidthDp < 260f

    Column(modifier = modifier.fillMaxSize()) {
        if (!stripOnly) {
            val subtitleText = buildString {
                append(CalendarLogic.formatRelativeDayLabel(selectedDate, today, pt, locale))
                if (selectedWeather != null) {
                    append(" · ${selectedWeather.tempMaxCelsius.roundToInt()}°/${selectedWeather.tempMinCelsius.roundToInt()}°")
                }
            }
            CalendarCardHeader(
                title = if (pt) "SEMANA & CLIMA" else "WEEK + WEATHER",
                subtitle = subtitleText,
                isLoading = calendarState.isLoading,
                palette = palette,
                scale = scale,
                narrow = narrow,
                onRefresh = actions.onRefresh,
                onInsert = {
                    val startOfSel = selectedDate.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                    actions.onInsertEvent(startOfSel)
                },
                onExpand = { actions.onOpenExpanded(selectedDate.toEpochDay(), null) }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (stripOnly) Modifier.weight(1f) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(if (narrow) 3.dp else 5.dp)
        ) {
            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = day == today
                val dayEvents = remember(events, day) { CalendarLogic.eventsForDate(events, day, zone) }
                val dayWeather: DailyForecastPoint? = dailyWeatherByDate[day]
                val dayLabel = day.dayOfWeek.getDisplayName(
                    if (narrow) TextStyle.NARROW else TextStyle.SHORT,
                    locale
                ).take(if (narrow) 1 else 3).uppercase(locale)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(if (stripOnly) Modifier.fillMaxHeight() else Modifier)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) {
                            if (stripOnly || selectedDate == day) {
                                selectedDate = day
                                actions.onOpenExpanded(day.toEpochDay(), null)
                            } else {
                                selectedDate = day
                            }
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isSelected -> palette.accent.copy(alpha = 0.22f)
                                isToday -> Color.White.copy(alpha = 0.10f)
                                else -> Color.White.copy(alpha = 0.035f)
                            }
                        )
                        .border(
                            width = if (isSelected) 0.85.dp else 0.5.dp,
                            color = if (isSelected) palette.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = if (stripOnly) 6.dp else 5.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dayLabel,
                        color = if (isSelected || isToday) palette.accent else palette.secondary,
                        fontSize = (9f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        color = palette.primary,
                        fontSize = ((if (narrow) 11.5f else 13f) * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (dayWeather != null && (!narrow || stripOnly)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            WeatherConditionIcon(
                                weatherId = dayWeather.weatherId,
                                isNight = isNightPeriod && isToday,
                                modifier = Modifier.size(if (narrow) 11.dp else 13.dp)
                            )
                            Text(
                                text = "${dayWeather.tempMaxCelsius.roundToInt()}°",
                                color = palette.secondary,
                                fontSize = (9.5f * scale).sp,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.height(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dots = dayEvents.map { it.calendarColor }.distinct().take(3)
                        dots.forEach { raw ->
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (contentTint == WidgetContentTint.ORIGINAL) Color(raw) else palette.accent
                                    )
                            )
                        }
                    }
                }
            }
        }

        if (!stripOnly) {
            Spacer(modifier = Modifier.height(7.dp))
            if (selectedDayEvents.isEmpty()) {
                EmptyCalendarState(
                    pt = pt,
                    palette = palette,
                    scale = scale,
                    messagePt = "Sem compromissos neste dia",
                    messageEn = "Nothing scheduled on this day",
                    onClick = { actions.onOpenExpanded(selectedDate.toEpochDay(), null) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(selectedDayEvents, key = { "wk-${selectedDate.toEpochDay()}-${it.id}-${it.startMillis}" }) { event ->
                        CompactEventCardRow(
                            event = event,
                            isOngoing = event.isHappeningNow(nowMillis, zone),
                            use24HourClock = use24HourClock,
                            contentTint = contentTint,
                            palette = palette,
                            scale = scale,
                            narrow = narrow,
                            pt = pt,
                            zone = zone,
                            locale = locale,
                            onClick = { actions.onOpenExpanded(selectedDate.toEpochDay(), event.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarCardHeader(
    title: String,
    subtitle: String,
    isLoading: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    narrow: Boolean,
    onRefresh: () -> Unit,
    onInsert: () -> Unit,
    onExpand: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onExpand)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = title,
                color = palette.primary,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!narrow && subtitle.isNotBlank()) {
                Text(
                    text = "· $subtitle",
                    color = palette.secondary,
                    fontSize = (10.5f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 1.6.dp,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onRefresh
                        )
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            if (!narrow) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onInsert
                        )
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false,
                        onClick = onExpand
                    )
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactEventCardRow(
    event: CalendarEventItem,
    isOngoing: Boolean,
    use24HourClock: Boolean,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette,
    scale: Float,
    narrow: Boolean,
    pt: Boolean,
    zone: ZoneId,
    locale: Locale,
    onClick: () -> Unit
) {
    val evColor = resolveEventColor(event, contentTint, palette)
    val startText = CalendarLogic.formatEventStartShort(event, use24HourClock, pt, zone, locale)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(11.dp))
            .background(if (isOngoing) evColor.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.045f))
            .border(
                width = if (isOngoing) 0.75.dp else 0.5.dp,
                color = if (isOngoing) evColor.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 8.dp, vertical = 5.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(evColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                color = palette.primary,
                fontSize = (11.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!narrow && event.location.isNotBlank()) {
                Text(
                    text = event.location,
                    color = palette.secondary,
                    fontSize = (9.5f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = startText,
            color = if (isOngoing) evColor else palette.secondary,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10.5f * scale).sp,
                fontWeight = if (isOngoing) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun EmptyCalendarState(
    pt: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    messagePt: String = "Nenhum compromisso próximo",
    messageEn: String = "No upcoming events",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = palette.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (pt) messagePt else messageEn,
                color = palette.secondary,
                fontSize = (11.5f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun resolveEventColor(
    event: CalendarEventItem,
    contentTint: WidgetContentTint,
    palette: WidgetTintPalette
): Color {
    return if (contentTint == WidgetContentTint.ORIGINAL) {
        Color(event.calendarColor)
    } else {
        palette.accent
    }
}

private fun findHourlyWeatherNear(weather: WeatherSnapshot?, targetMillis: Long): Pair<Int, Int>? {
    val hourly = weather?.hourlyForecast.orEmpty()
    if (hourly.isEmpty()) return null
    val targetSec = targetMillis / 1000L
    val match = hourly.minByOrNull { abs(it.timestampSec - targetSec) } ?: return null
    if (abs(match.timestampSec - targetSec) > 3 * 3600L) return null
    return match.tempCelsius.roundToInt() to match.weatherId
}
