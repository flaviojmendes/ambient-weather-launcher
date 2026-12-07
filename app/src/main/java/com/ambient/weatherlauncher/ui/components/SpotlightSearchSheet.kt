package com.ambient.weatherlauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.CalendarLogic
import com.ambient.weatherlauncher.data.model.DownloadFileKind
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.SpotlightActionPayload
import com.ambient.weatherlauncher.data.model.SpotlightIntentLauncher
import com.ambient.weatherlauncher.data.model.SpotlightResult
import com.ambient.weatherlauncher.data.model.evaluateSpotlightQuery
import com.ambient.weatherlauncher.data.model.formatFileSizeCompact
import com.ambient.weatherlauncher.data.repository.ClipboardSnippet
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
fun SpotlightSearchSheet(
    uiState: DashboardUiState,
    nowMillis: Long,
    clipboardSnippets: List<ClipboardSnippet>,
    onRefreshClipboard: () -> Unit,
    onCopySnippet: (String) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onOpenCalendarEvent: (Long) -> Unit,
    onInsertCalendarEvent: (title: String, startMillis: Long) -> Unit,
    onOpenGmailMessage: (GmailMessageItem) -> Unit,
    onOpenDownload: (RecentDownloadItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val spec = AmbientColors.currentSpec
    val windowInfo = LocalWindowInfo.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var copiedFeedbackKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRefreshClipboard()
        delay(60L)
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            onRefreshClipboard()
        }
    }

    LaunchedEffect(copiedFeedbackKey) {
        if (copiedFeedbackKey != null) {
            delay(1400L)
            copiedFeedbackKey = null
        }
    }

    val results = remember(
        query,
        uiState.launchableApps,
        uiState.calendarState.visibleEvents,
        uiState.gmailState.messages,
        uiState.recentDownloads.items,
        nowMillis,
        pt
    ) {
        evaluateSpotlightQuery(
            query = query,
            apps = uiState.launchableApps,
            calendarEvents = uiState.calendarState.visibleEvents,
            gmailMessages = uiState.gmailState.messages,
            downloads = uiState.recentDownloads.items,
            nowMillis = nowMillis,
            pt = pt
        )
    }

    val quickActions = remember(results) { results.filterIsInstance<SpotlightResult.QuickAction>() }
    val appResults = remember(results) { results.filterIsInstance<SpotlightResult.AppResult>() }
    val calendarResults = remember(results) { results.filterIsInstance<SpotlightResult.CalendarResult>() }
    val gmailResults = remember(results) { results.filterIsInstance<SpotlightResult.GmailResult>() }
    val downloadResults = remember(results) { results.filterIsInstance<SpotlightResult.DownloadResult>() }
    val webAction = remember(results) { results.filterIsInstance<SpotlightResult.WebSearchAction>().firstOrNull() }

    val frequentApps = remember(uiState.launchableApps, uiState.appUsageStats) {
        uiState.launchableApps
            .sortedWith(
                compareByDescending<LaunchableApp> { uiState.appUsageStats[it.stableKey]?.launchCount ?: 0 }
                    .thenByDescending { uiState.appUsageStats[it.stableKey]?.lastLaunchedMillis ?: 0L }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            .take(5)
    }

    fun executeResult(result: SpotlightResult) {
        when (result) {
            is SpotlightResult.QuickAction -> {
                when (val payload = result.payload) {
                    is SpotlightActionPayload.SetTimer -> {
                        SpotlightIntentLauncher.launchTimer(context, payload.durationSeconds, payload.label)
                        onDismiss()
                    }
                    is SpotlightActionPayload.SetAlarm -> {
                        SpotlightIntentLauncher.launchAlarm(context, payload.hour, payload.minute, payload.label)
                        onDismiss()
                    }
                    is SpotlightActionPayload.CreateCalendarEvent -> {
                        onInsertCalendarEvent(payload.title, payload.startMillis)
                        onDismiss()
                    }
                    is SpotlightActionPayload.CopyValue -> {
                        onCopySnippet(payload.copyText)
                        copiedFeedbackKey = result.id
                    }
                }
            }
            is SpotlightResult.AppResult -> {
                onLaunchApp(result.app)
                onDismiss()
            }
            is SpotlightResult.CalendarResult -> {
                onOpenCalendarEvent(result.event.id)
                onDismiss()
            }
            is SpotlightResult.GmailResult -> {
                onOpenGmailMessage(result.message)
                onDismiss()
            }
            is SpotlightResult.DownloadResult -> {
                onOpenDownload(result.item)
                onDismiss()
            }
            is SpotlightResult.WebSearchAction -> {
                SpotlightIntentLauncher.launchWebSearch(context, result.query)
                onDismiss()
            }
        }
    }

    val sheetCorner = spec.cardCornerRadiusDp.coerceIn(14, 28).dp
    val sheetShape = RoundedCornerShape(sheetCorner)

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
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactWidth = maxWidth < 680.dp

        Column(
            modifier = Modifier
                .then(
                    if (isCompactWidth) {
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .heightIn(max = (maxHeight * 0.86f).coerceAtLeast(320.dp))
                    } else {
                        Modifier
                            .displayCutoutPadding()
                            .statusBarsPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                            .widthIn(max = 680.dp)
                            .heightIn(max = 640.dp)
                            .fillMaxWidth()
                    }
                )
                .flagshipSheetSurface(sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Instant Command Bar
            SpotlightInputHeader(
                query = query,
                hasQuickAction = quickActions.isNotEmpty(),
                pt = pt,
                focusRequester = focusRequester,
                onQueryChange = { query = it },
                onSubmit = {
                    val primary = results.firstOrNull()
                    if (primary != null) {
                        executeResult(primary)
                    }
                },
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.6.dp,
                color = spec.glassBorder.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (query.isBlank()) {
                SpotlightEmptyStateShelf(
                    pt = pt,
                    nowMillis = nowMillis,
                    clipboardSnippets = clipboardSnippets,
                    recentDownloads = uiState.recentDownloads.items,
                    frequentApps = frequentApps,
                    copiedFeedbackKey = copiedFeedbackKey,
                    onSelectPromptChip = { sample -> query = sample },
                    onRefreshClipboard = onRefreshClipboard,
                    onCopySnippet = { snippet ->
                        onCopySnippet(snippet.text)
                        copiedFeedbackKey = snippet.id
                    },
                    onOpenUrlSnippet = { snippet ->
                        SpotlightIntentLauncher.openUrl(context, snippet.text)
                        onDismiss()
                    },
                    onOpenDownload = { item ->
                        onOpenDownload(item)
                        onDismiss()
                    },
                    onLaunchApp = { app ->
                        onLaunchApp(app)
                        onDismiss()
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (quickActions.isNotEmpty()) {
                        item(key = "hdr_actions") {
                            SpotlightSectionLabel(
                                text = if (pt) "Ação Instantânea" else "Instant Action",
                                accent = spec.accentPrimary
                            )
                        }
                        items(quickActions, key = { it.id }) { action ->
                            SpotlightQuickActionCard(
                                action = action,
                                pt = pt,
                                isCopied = copiedFeedbackKey == action.id,
                                onClick = { executeResult(action) }
                            )
                        }
                    }

                    if (appResults.isNotEmpty()) {
                        item(key = "hdr_apps") {
                            SpotlightSectionLabel(
                                text = if (pt) "Aplicativos" else "Apps",
                                count = appResults.size
                            )
                        }
                        items(appResults, key = { "app_${it.app.stableKey}" }) { appResult ->
                            SpotlightAppRow(
                                app = appResult.app,
                                locale = locale,
                                onClick = { executeResult(appResult) }
                            )
                        }
                    }

                    if (calendarResults.isNotEmpty()) {
                        item(key = "hdr_calendar") {
                            SpotlightSectionLabel(
                                text = if (pt) "Calendário" else "Calendar",
                                count = calendarResults.size
                            )
                        }
                        items(calendarResults, key = { "cal_${it.event.id}_${it.event.startMillis}" }) { calResult ->
                            SpotlightCalendarRow(
                                event = calResult.event,
                                nowMillis = nowMillis,
                                use24HourClock = uiState.settings.use24HourClock,
                                pt = pt,
                                locale = locale,
                                onClick = { executeResult(calResult) }
                            )
                        }
                    }

                    if (gmailResults.isNotEmpty()) {
                        item(key = "hdr_gmail") {
                            SpotlightSectionLabel(
                                text = "Gmail",
                                count = gmailResults.size
                            )
                        }
                        items(gmailResults, key = { "mail_${it.message.id}" }) { mailResult ->
                            SpotlightGmailRow(
                                message = mailResult.message,
                                onClick = { executeResult(mailResult) }
                            )
                        }
                    }

                    if (downloadResults.isNotEmpty()) {
                        item(key = "hdr_downloads") {
                            SpotlightSectionLabel(
                                text = "Downloads",
                                count = downloadResults.size
                            )
                        }
                        items(downloadResults, key = { "dl_${it.item.id}" }) { dlResult ->
                            SpotlightDownloadRow(
                                item = dlResult.item,
                                onClick = { executeResult(dlResult) }
                            )
                        }
                    }

                    if (webAction != null) {
                        item(key = "web_search_footer") {
                            Spacer(modifier = Modifier.height(2.dp))
                            SpotlightWebSearchRow(
                                query = webAction.query,
                                pt = pt,
                                onClick = { executeResult(webAction) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightInputHeader(
    query: String,
    hasQuickAction: Boolean,
    pt: Boolean,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val spec = AmbientColors.currentSpec

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.065f))
                .border(
                    width = 0.85.dp,
                    color = if (hasQuickAction) spec.accentPrimary.copy(alpha = 0.55f) else spec.glassBorderStrong.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (hasQuickAction) Icons.Rounded.Bolt else Icons.Rounded.Search,
                contentDescription = null,
                tint = if (hasQuickAction) spec.accentPrimary else spec.textMuted,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = if (pt) {
                            "Apps, agenda, e-mail, 250km em mi, timer 15m…"
                        } else {
                            "Apps, calendar, mail, 250km in mi, timer 15m…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = spec.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = spec.textPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(spec.accentPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            showRipple = false
                        ) { onQueryChange("") }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (pt) "Limpar busca" else "Clear search",
                        tint = spec.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .tactileClickable(
                    pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                    showRipple = false,
                    onClick = onDismiss
                )
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.65.dp, spec.glassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = if (pt) "Fechar" else "Close",
                tint = spec.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SpotlightEmptyStateShelf(
    pt: Boolean,
    nowMillis: Long,
    clipboardSnippets: List<ClipboardSnippet>,
    recentDownloads: List<RecentDownloadItem>,
    frequentApps: List<LaunchableApp>,
    copiedFeedbackKey: String?,
    onSelectPromptChip: (String) -> Unit,
    onRefreshClipboard: () -> Unit,
    onCopySnippet: (ClipboardSnippet) -> Unit,
    onOpenUrlSnippet: (ClipboardSnippet) -> Unit,
    onOpenDownload: (RecentDownloadItem) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit
) {
    val spec = AmbientColors.currentSpec
    val starterChips = remember(pt) {
        if (pt) {
            listOf("timer 15m", "alarme 07:30", "100 eur em brl", "72f em c", "reuniao amanha 14h", "15% de 240")
        } else {
            listOf("timer 15m", "alarm 7:30", "100 eur in brl", "250km in mi", "coffee tomorrow 10am", "15% of 240")
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Quick Action Starter Chips
        item(key = "starter_chips") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SpotlightSectionLabel(
                    text = if (pt) "Ações Rápidas" else "Quick Actions",
                    accent = spec.accentPrimary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(starterChips, key = { it }) { chip ->
                        Row(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { onSelectPromptChip(chip) }
                                .clip(CircleShape)
                                .background(spec.accentPrimary.copy(alpha = 0.10f))
                                .border(0.7.dp, spec.accentPrimary.copy(alpha = 0.28f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = spec.accentPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelMedium,
                                color = spec.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Clipboard History Shelf
        item(key = "clipboard_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpotlightSectionLabel(
                    text = if (pt) "Área de Transferência" else "Recent Clipboard",
                    count = clipboardSnippets.size.takeIf { it > 0 }
                )
                Row(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onRefreshClipboard
                        )
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(0.6.dp, spec.glassBorder, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = if (pt) "Atualizar área de transferência" else "Refresh clipboard",
                        tint = spec.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (pt) "Atualizar" else "Refresh",
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.textSecondary
                    )
                }
            }
        }

        if (clipboardSnippets.isEmpty()) {
            item(key = "clipboard_empty") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.035f))
                        .border(0.6.dp, spec.glassBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = spec.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (pt) {
                            "Links e textos copiados recentemente aparecem aqui."
                        } else {
                            "Recently copied links & text snippets appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = spec.textMuted
                    )
                }
            }
        } else {
            items(clipboardSnippets.take(5), key = { "clip_${it.id}_${it.timestampMillis}" }) { snippet ->
                SpotlightClipboardCard(
                    snippet = snippet,
                    nowMillis = nowMillis,
                    pt = pt,
                    isCopied = copiedFeedbackKey == snippet.id,
                    onCopy = { onCopySnippet(snippet) },
                    onOpenUrl = { onOpenUrlSnippet(snippet) }
                )
            }
        }

        // Recent Downloads Shelf
        if (recentDownloads.isNotEmpty()) {
            item(key = "downloads_shelf_header") {
                SpotlightSectionLabel(
                    text = if (pt) "Downloads Recentes" else "Recent Downloads",
                    count = recentDownloads.take(5).size
                )
            }
            items(recentDownloads.take(5), key = { "shelf_dl_${it.id}" }) { item ->
                SpotlightDownloadRow(
                    item = item,
                    onClick = { onOpenDownload(item) }
                )
            }
        }

        // Quick Apps Strip
        if (frequentApps.isNotEmpty()) {
            item(key = "frequent_apps_shelf") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SpotlightSectionLabel(
                        text = if (pt) "Sugestões de Apps" else "Suggested Apps"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(frequentApps, key = { "quick_app_${it.stableKey}" }) { app ->
                            SpotlightCompactAppChip(
                                app = app,
                                onClick = { onLaunchApp(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightSectionLabel(
    text: String,
    count: Int? = null,
    accent: Color? = null
) {
    val spec = AmbientColors.currentSpec
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = text.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            ),
            color = accent ?: spec.textMuted
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun SpotlightQuickActionCard(
    action: SpotlightResult.QuickAction,
    pt: Boolean,
    isCopied: Boolean,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val (icon, accent, ctaLabel) = when (action.payload) {
        is SpotlightActionPayload.SetTimer -> Triple(
            Icons.Rounded.Timer,
            spec.accentPrimary,
            if (pt) "Iniciar" else "Start"
        )
        is SpotlightActionPayload.SetAlarm -> Triple(
            Icons.Rounded.Alarm,
            spec.accentSecondary,
            if (pt) "Definir" else "Set"
        )
        is SpotlightActionPayload.CreateCalendarEvent -> Triple(
            Icons.Rounded.Event,
            spec.accentPrimary,
            if (pt) "Criar" else "Create"
        )
        is SpotlightActionPayload.CopyValue -> Triple(
            Icons.Rounded.Calculate,
            spec.accentSecondary,
            if (isCopied) {
                if (pt) "Copiado" else "Copied"
            } else {
                if (pt) "Copiar" else "Copy"
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(0.85.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCopied) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = spec.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = action.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = spec.textSecondary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f))
                .border(0.65.dp, accent.copy(alpha = 0.50f), CircleShape)
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Text(
                text = ctaLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = spec.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpotlightClipboardCard(
    snippet: ClipboardSnippet,
    nowMillis: Long,
    pt: Boolean,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onOpenUrl: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val accent = if (snippet.isUrl) spec.accentPrimary else spec.accentSecondary
    val relTime = remember(snippet.timestampMillis, nowMillis, pt) {
        formatRelativeClipboardTime(snippet.timestampMillis, nowMillis, pt)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = { if (snippet.isUrl) onOpenUrl() else onCopy() }
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.65.dp, spec.glassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (snippet.isUrl) Icons.Rounded.Link else Icons.Rounded.ContentPaste,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = snippet.text.replace('\n', ' '),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = spec.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(if (snippet.isUrl) "URL" else if (pt) "Texto" else "Text")
                    if (relTime.isNotEmpty()) {
                        append(" · ")
                        append(relTime)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .tactileClickable(
                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onCopy
                    )
                    .clip(CircleShape)
                    .background(
                        if (isCopied) spec.accentPrimary.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.07f)
                    )
                    .border(0.6.dp, spec.glassBorder, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (pt) "Copiar" else "Copy",
                        tint = if (isCopied) spec.accentPrimary else spec.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isCopied) {
                            if (pt) "Copiado" else "Copied"
                        } else {
                            if (pt) "Copiar" else "Copy"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCopied) spec.accentPrimary else spec.textSecondary
                    )
                }
            }

            if (snippet.isUrl) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onOpenUrl
                        )
                        .clip(CircleShape)
                        .background(spec.accentPrimary.copy(alpha = 0.16f))
                        .border(0.6.dp, spec.accentPrimary.copy(alpha = 0.36f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = if (pt) "Abrir link" else "Open link",
                        tint = spec.accentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightCompactAppChip(
    app: LaunchableApp,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val iconBitmap = rememberAppIconBitmap(app)

    Column(
        modifier = Modifier
            .width(66.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.6.dp, spec.glassBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(spec.iconCornerRadiusDp.coerceIn(8, 14).dp))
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
                Text(
                    text = app.label.take(1).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = spec.textPrimary
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = spec.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SpotlightAppRow(
    app: LaunchableApp,
    locale: Locale,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val iconBitmap = rememberAppIconBitmap(app)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, spec.glassBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(spec.iconCornerRadiusDp.coerceIn(8, 14).dp))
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
                Text(
                    text = app.label.take(1).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = spec.textPrimary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = spec.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.category.label(locale),
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = spec.textMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun SpotlightCalendarRow(
    event: CalendarEventItem,
    nowMillis: Long,
    use24HourClock: Boolean,
    pt: Boolean,
    locale: Locale,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val eventColor = Color(event.calendarColor)
    val subtitle = remember(event, nowMillis, use24HourClock, pt, locale) {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val eventDate = Instant.ofEpochMilli(event.startMillis).atZone(zone).toLocalDate()
        val dayText = CalendarLogic.formatRelativeDayLabel(eventDate, today, pt = pt, locale = locale)
        val timeText = CalendarLogic.formatEventTimeRange(event, use24HourClock, pt = pt, zoneId = zone, locale = locale)
        buildString {
            append(dayText)
            append(" · ")
            append(timeText)
            if (event.location.isNotBlank()) {
                append(" · ")
                append(event.location)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, spec.glassBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(eventColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Event,
                contentDescription = null,
                tint = eventColor,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = event.title.ifBlank { if (pt) "(Sem título)" else "(No title)" },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = spec.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpotlightGmailRow(
    message: GmailMessageItem,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val avatarColor = remember(message.senderName) {
        Color(GmailLogic.avatarColorHexFor(message.senderName))
    }
    val initials = remember(message.senderName, message.senderEmail) {
        GmailLogic.senderInitials(message.senderName, message.senderEmail)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, spec.glassBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(avatarColor.copy(alpha = 0.24f))
                .border(0.6.dp, avatarColor.copy(alpha = 0.50f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = spec.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (message.isUnread) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(spec.accentPrimary)
                    )
                }
                Text(
                    text = message.subject.ifBlank { message.senderName },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (message.isUnread) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = spec.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = buildString {
                    append(message.senderName)
                    if (message.snippet.isNotBlank()) {
                        append(" — ")
                        append(message.snippet)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpotlightDownloadRow(
    item: RecentDownloadItem,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val (icon, tint) = downloadKindVisual(item.kind, spec.accentPrimary, spec.accentSecondary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, spec.glassBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = spec.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatFileSizeCompact(item.sizeBytes)} · ${item.kind.name}",
                style = MaterialTheme.typography.labelSmall,
                color = spec.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpotlightWebSearchRow(
    query: String,
    pt: Boolean,
    onClick: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = true,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.65.dp, spec.glassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = spec.accentPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = if (pt) "Pesquisar na web por \"$query\"" else "Search web for \"$query\"",
            style = MaterialTheme.typography.bodyMedium,
            color = spec.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = spec.textMuted,
            modifier = Modifier.size(15.dp)
        )
    }
}

private fun downloadKindVisual(
    kind: DownloadFileKind,
    primary: Color,
    secondary: Color
): Pair<ImageVector, Color> = when (kind) {
    DownloadFileKind.PDF -> Icons.Rounded.PictureAsPdf to Color(0xFFEF4444)
    DownloadFileKind.IMAGE -> Icons.Rounded.Image to primary
    DownloadFileKind.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFA78BFA)
    DownloadFileKind.AUDIO -> Icons.Rounded.AudioFile to Color(0xFF34D399)
    DownloadFileKind.ARCHIVE -> Icons.Rounded.FolderZip to secondary
    DownloadFileKind.APK -> Icons.Rounded.Android to Color(0xFF4ADE80)
    DownloadFileKind.DOCUMENT -> Icons.Rounded.Description to primary
    DownloadFileKind.OTHER -> Icons.AutoMirrored.Rounded.InsertDriveFile to secondary
}

private fun formatRelativeClipboardTime(timestampMillis: Long, nowMillis: Long, pt: Boolean): String {
    val diffMs = (nowMillis - timestampMillis).coerceAtLeast(0L)
    val mins = (diffMs / 60_000L).toInt()
    val hours = mins / 60
    return when {
        mins < 1 -> if (pt) "Agora" else "Just now"
        mins < 60 -> if (pt) "há ${mins}m" else "${mins}m ago"
        hours < 24 -> if (pt) "há ${hours}h" else "${hours}h ago"
        else -> {
            val days = hours / 24
            if (pt) "há ${days}d" else "${days}d ago"
        }
    }
}
