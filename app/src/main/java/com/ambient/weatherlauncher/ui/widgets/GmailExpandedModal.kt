package com.ambient.weatherlauncher.ui.widgets

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.GmailAccountAuthType
import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailFilterTab
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import com.ambient.weatherlauncher.data.model.GmailSyncStatus
import com.ambient.weatherlauncher.data.model.GmailUiState
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.formatRelativeTime
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GmailInboxExpandedDialog(
    gmailState: GmailUiState,
    use24HourClock: Boolean,
    nowMillis: Long,
    initialSelectedMessageId: String? = null,
    openConnectSheetInitially: Boolean = false,
    actions: GmailWidgetActions,
    onRequestStyle: (WeatherWidgetKind) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedMessageId by remember(initialSelectedMessageId) {
        mutableStateOf(initialSelectedMessageId)
    }
    var showConnectModal by remember(openConnectSheetInitially) {
        mutableStateOf(openConnectSheetInitially)
    }

    val displayedMessages = remember(
        gmailState.messages,
        gmailState.selectedFilter,
        gmailState.selectedAccountEmail,
        searchQuery
    ) {
        GmailLogic.filterAndSortMessages(
            messages = gmailState.messages,
            filter = gmailState.selectedFilter,
            selectedAccountEmail = gmailState.selectedAccountEmail,
            searchQuery = searchQuery
        )
    }

    val unreadDisplayedMessages = remember(displayedMessages) {
        displayedMessages.filter { it.isUnread }
    }

    val selectedMessage = remember(displayedMessages, selectedMessageId) {
        displayedMessages.firstOrNull { it.id == selectedMessageId }
            ?: displayedMessages.firstOrNull()
    }

    LaunchedEffect(selectedMessage?.id) {
        selectedMessage?.let { msg ->
            actions.onLoadFullBody(msg)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .zIndex(94f)
            .fillMaxSize()
            .background(Color(0xCE020612))
            .displayCutoutPadding()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompactToolbar = maxWidth < 740.dp
        val isShortModal = maxHeight < 520.dp

        Column(
            modifier = Modifier
                .widthIn(max = 1140.dp)
                .heightIn(max = 730.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(if (isCompactToolbar) 22.dp else 28.dp))
                .background(AmbientColors.DialogSurface)
                .border(1.dp, AmbientColors.SpecularBorderBrush, RoundedCornerShape(if (isCompactToolbar) 22.dp else 28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = if (isCompactToolbar) 14.dp else 20.dp, vertical = if (isShortModal) 12.dp else 18.dp)
        ) {
            val statusSubtitle = when (val st = gmailState.syncStatus) {
                GmailSyncStatus.Syncing -> if (pt) "Sincronizando contas..." else "Syncing accounts..."
                is GmailSyncStatus.Synced -> {
                    val rel = formatRelativeTime(st.lastSyncMillis, nowMillis, locale)
                    if (pt) "${gmailState.preferences.accounts.size} conta(s) conectada(s) • $rel"
                    else "${gmailState.preferences.accounts.size} account(s) connected • $rel"
                }
                is GmailSyncStatus.Error -> st.message
                GmailSyncStatus.Idle -> {
                    if (gmailState.isNotificationAccessEnabled) {
                        if (pt) "Notificações ao vivo ativas" else "Live notifications active"
                    } else {
                        if (pt) "Sem conta conectada" else "No account connected"
                    }
                }
            }

            @Composable
            fun gmailActionPills() {
                if (unreadDisplayedMessages.isNotEmpty()) {
                    HeaderActionPill(
                        icon = Icons.Rounded.DoneAll,
                        label = if (pt) {
                            "Marcar lidos (${unreadDisplayedMessages.size})"
                        } else {
                            "Mark all read (${unreadDisplayedMessages.size})"
                        },
                        accent = Color(0xFF4ADE80),
                        onClick = { actions.onMarkAllRead(unreadDisplayedMessages) }
                    )
                }
                HeaderActionPill(
                    icon = Icons.Rounded.PersonAdd,
                    label = if (pt) "Contas" else "Accounts",
                    accent = if (gmailState.preferences.accounts.isEmpty()) GmailAccentRed else AmbientColors.AccentSky,
                    onClick = { showConnectModal = true }
                )
                HeaderActionPill(
                    icon = Icons.Rounded.Edit,
                    label = if (pt) "Escrever" else "Compose",
                    accent = AmbientColors.AccentWarm,
                    onClick = { actions.onComposeEmail("", "") }
                )
                if (gmailState.syncStatus is GmailSyncStatus.Syncing) {
                    Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AmbientColors.AccentSky
                        )
                    }
                } else {
                    HeaderIconButton(
                        icon = Icons.Rounded.Refresh,
                        tint = AmbientColors.AccentSky,
                        onClick = actions.onRefresh
                    )
                }
            }

            if (isCompactToolbar) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(GmailAccentRed.copy(alpha = 0.18f))
                                .border(1.dp, GmailAccentRed.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mail,
                                contentDescription = null,
                                tint = GmailAccentRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (pt) "Gmail" else "Gmail Inbox",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = AmbientColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GmailAccentRed.copy(alpha = 0.22f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (pt) "${gmailState.unreadCount} não lidos" else "${gmailState.unreadCount} unread",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = GmailAccentRed
                                    )
                                }
                            }
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (gmailState.syncStatus is GmailSyncStatus.Error) {
                                    AmbientColors.AccentDanger
                                } else {
                                    AmbientColors.TextSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeContentDesc,
                                tint = AmbientColors.TextPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = if (pt) "Buscar email..." else "Search email...",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentSky,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.clearSearchContentDesc,
                                            tint = AmbientColors.TextMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmbientColors.AccentSky,
                                unfocusedBorderColor = AmbientColors.GlassBorder,
                                focusedTextColor = AmbientColors.TextPrimary,
                                unfocusedTextColor = AmbientColors.TextPrimary,
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gmailActionPills()
                    }
                }
            } else {
                // Wide Top Studio Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GmailAccentRed.copy(alpha = 0.18f))
                            .border(1.dp, GmailAccentRed.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mail,
                            contentDescription = null,
                            tint = GmailAccentRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(0.95f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (pt) "Gmail Caixa de Entrada" else "Gmail Inbox",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AmbientColors.TextPrimary,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GmailAccentRed.copy(alpha = 0.22f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (pt) "${gmailState.unreadCount} não lidos" else "${gmailState.unreadCount} unread",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = GmailAccentRed
                                )
                            }
                        }
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (gmailState.syncStatus is GmailSyncStatus.Error) {
                                AmbientColors.AccentDanger
                            } else {
                                AmbientColors.TextSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (pt) "Buscar remetente ou assunto..." else "Search sender or subject...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = AmbientColors.AccentSky,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchContentDesc,
                                        tint = AmbientColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmbientColors.AccentSky,
                            unfocusedBorderColor = AmbientColors.GlassBorder,
                            focusedTextColor = AmbientColors.TextPrimary,
                            unfocusedTextColor = AmbientColors.TextPrimary,
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.width(260.dp)
                    )

                    gmailActionPills()

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeContentDesc,
                            tint = AmbientColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter & Account Switcher Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GmailFilterTab.entries.forEach { tab ->
                    val selected = gmailState.selectedFilter == tab
                    val accent = when (tab) {
                        GmailFilterTab.UNREAD -> GmailAccentRed
                        GmailFilterTab.STARRED -> AmbientColors.AccentWarm
                        else -> AmbientColors.AccentSky
                    }
                    val badgeCount = when (tab) {
                        GmailFilterTab.UNREAD -> gmailState.unreadCount.takeIf { it > 0 }
                        GmailFilterTab.STARRED -> gmailState.starredCount.takeIf { it > 0 }
                        else -> null
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (selected) accent.copy(alpha = 0.68f) else AmbientColors.GlassBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { actions.onSelectFilter(tab) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = tab.label(pt),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else AmbientColors.TextSecondary
                        )
                        if (badgeCount != null) {
                            Text(
                                text = badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                    }
                }

                if (gmailState.availableAccountEmails.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(AmbientColors.GlassBorder)
                    )

                    val allSelected = gmailState.selectedAccountEmail == null
                    AccountFilterPill(
                        label = if (pt) "Todas as contas" else "All accounts",
                        selected = allSelected,
                        onClick = { actions.onSelectAccount(null) }
                    )

                    gmailState.availableAccountEmails.forEach { email ->
                        val selected = gmailState.selectedAccountEmail.equals(email, ignoreCase = true)
                        AccountFilterPill(
                            label = email,
                            selected = selected,
                            onClick = { actions.onSelectAccount(email) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = AmbientColors.GlassBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // Main Split Master-Detail Body
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 700.dp

                if (displayedMessages.isEmpty()) {
                    ExpandedGmailEmptyState(
                        gmailState = gmailState,
                        hasFilter = searchQuery.isNotBlank() || gmailState.selectedFilter != GmailFilterTab.ALL,
                        pt = pt,
                        onResetFilter = {
                            searchQuery = ""
                            actions.onSelectFilter(GmailFilterTab.ALL)
                        },
                        onConnectAccount = { showConnectModal = true },
                        onOpenNotifSettings = actions.onOpenNotificationSettings,
                        onOpenGmailApp = { actions.onOpenInGmailApp(null) }
                    )
                } else if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Left: Email Thread List
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.43f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(end = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(displayedMessages, key = { it.id }) { email ->
                                ExpandedEmailListCard(
                                    item = email,
                                    selected = selectedMessage?.id == email.id,
                                    nowMillis = nowMillis,
                                    locale = locale,
                                    onClick = { selectedMessageId = email.id },
                                    onToggleStar = { actions.onToggleStar(email) },
                                    onArchive = {
                                        if (selectedMessage?.id == email.id) {
                                            val curIdx = displayedMessages.indexOfFirst { it.id == email.id }
                                            selectedMessageId = displayedMessages.getOrNull(curIdx + 1)?.id
                                                ?: displayedMessages.getOrNull(curIdx - 1)?.id
                                        }
                                        actions.onArchive(email)
                                    }
                                )
                            }
                        }

                        // Right: Detailed Reader Pane
                        Box(
                            modifier = Modifier
                                .weight(0.57f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(20.dp))
                                .padding(18.dp)
                        ) {
                            selectedMessage?.let { msg ->
                                GmailMessageReaderPane(
                                    item = msg,
                                    fullBody = gmailState.loadedBodiesById[msg.id]
                                        ?: msg.bodyPreview.ifBlank { msg.snippet },
                                    isLoadingBody = gmailState.loadingBodyMessageIds.contains(msg.id),
                                    use24HourClock = use24HourClock,
                                    locale = locale,
                                    pt = pt,
                                    onToggleRead = { actions.onToggleRead(msg) },
                                    onToggleStar = { actions.onToggleStar(msg) },
                                    onArchive = {
                                        val curIdx = displayedMessages.indexOfFirst { it.id == msg.id }
                                        selectedMessageId = displayedMessages.getOrNull(curIdx + 1)?.id
                                            ?: displayedMessages.getOrNull(curIdx - 1)?.id
                                        actions.onArchive(msg)
                                    },
                                    onReply = {
                                        val to = msg.senderEmail.ifBlank { "" }
                                        val subj = if (msg.subject.startsWith("Re:", ignoreCase = true)) {
                                            msg.subject
                                        } else {
                                            "Re: ${msg.subject}"
                                        }
                                        actions.onComposeEmail(to, subj)
                                    },
                                    onOpenInGmailApp = { actions.onOpenInGmailApp(msg) }
                                )
                            }
                        }
                    }
                } else {
                    // Narrower fallback: stacked list + compact reader bottom card
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(0.52f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(displayedMessages, key = { it.id }) { email ->
                                ExpandedEmailListCard(
                                    item = email,
                                    selected = selectedMessage?.id == email.id,
                                    nowMillis = nowMillis,
                                    locale = locale,
                                    onClick = { selectedMessageId = email.id },
                                    onToggleStar = { actions.onToggleStar(email) },
                                    onArchive = { actions.onArchive(email) }
                                )
                            }
                        }
                        selectedMessage?.let { msg ->
                            Box(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                GmailMessageReaderPane(
                                    item = msg,
                                    fullBody = gmailState.loadedBodiesById[msg.id]
                                        ?: msg.bodyPreview.ifBlank { msg.snippet },
                                    isLoadingBody = gmailState.loadingBodyMessageIds.contains(msg.id),
                                    use24HourClock = use24HourClock,
                                    locale = locale,
                                    pt = pt,
                                    onToggleRead = { actions.onToggleRead(msg) },
                                    onToggleStar = { actions.onToggleStar(msg) },
                                    onArchive = { actions.onArchive(msg) },
                                    onReply = {
                                        actions.onComposeEmail(msg.senderEmail, "Re: ${msg.subject}")
                                    },
                                    onOpenInGmailApp = { actions.onOpenInGmailApp(msg) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showConnectModal) {
            ConnectGmailAccountSheet(
                gmailState = gmailState,
                nowMillis = nowMillis,
                locale = locale,
                pt = pt,
                actions = actions,
                onOpenAppPasswordsHelp = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/apppasswords"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onDismiss = { showConnectModal = false }
            )
        }
    }
}

@Composable
private fun ExpandedEmailListCard(
    item: GmailMessageItem,
    selected: Boolean,
    nowMillis: Long,
    locale: Locale,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onArchive: () -> Unit
) {
    val avatarColor = Color(GmailLogic.avatarColorHexFor(item.senderName.ifBlank { item.senderEmail }))
    val initials = remember(item.senderName, item.senderEmail) {
        GmailLogic.senderInitials(item.senderName, item.senderEmail)
    }
    val relTime = formatRelativeTime(item.timestampMillis, nowMillis, locale)
    val bg = when {
        selected -> AmbientColors.AccentSky.copy(alpha = 0.14f)
        item.isUnread -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.035f)
    }
    val border = when {
        selected -> AmbientColors.AccentSky.copy(alpha = 0.72f)
        item.isUnread -> GmailAccentRed.copy(alpha = 0.35f)
        else -> AmbientColors.GlassBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(36.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.24f))
                    .border(1.dp, avatarColor.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = avatarColor
                )
            }
            if (item.isUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(GmailAccentRed)
                        .border(1.5.dp, AmbientColors.DeepNightNavy, CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.senderName.ifBlank { item.senderEmail.ifBlank { "Gmail" } },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (item.isUnread) AmbientColors.TextPrimary else AmbientColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = relTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isUnread) GmailAccentRed else AmbientColors.TextMuted
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = item.subject.ifBlank { "(Sem assunto)" },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (item.isUnread) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.snippet.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val sourceTag = when (item.source) {
                        GmailSyncSource.GMAIL_API_OAUTH -> "API"
                        GmailSyncSource.IMAP_TLS -> "IMAP"
                        GmailSyncSource.LIVE_NOTIFICATIONS -> "LIVE"
                    }
                    val sourceColor = when (item.source) {
                        GmailSyncSource.GMAIL_API_OAUTH -> AmbientColors.WhatsAppBadge
                        GmailSyncSource.IMAP_TLS -> AmbientColors.AccentSky
                        GmailSyncSource.LIVE_NOTIFICATIONS -> AmbientColors.AccentWarm
                    }
                    Text(
                        text = sourceTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = sourceColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(sourceColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    if (item.accountEmail.contains("@")) {
                        Text(
                            text = item.accountEmail.substringBefore('@'),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmbientColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleStar),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (item.isStarred) AmbientColors.AccentWarm else AmbientColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onArchive),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = AmbientColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GmailMessageReaderPane(
    item: GmailMessageItem,
    fullBody: String,
    isLoadingBody: Boolean,
    use24HourClock: Boolean,
    locale: Locale,
    pt: Boolean,
    onToggleRead: () -> Unit,
    onToggleStar: () -> Unit,
    onArchive: () -> Unit,
    onReply: () -> Unit,
    onOpenInGmailApp: () -> Unit
) {
    val avatarColor = Color(GmailLogic.avatarColorHexFor(item.senderName.ifBlank { item.senderEmail }))
    val initials = remember(item.senderName, item.senderEmail) {
        GmailLogic.senderInitials(item.senderName, item.senderEmail)
    }
    val formattedDateTime = remember(item.timestampMillis, use24HourClock, locale) {
        val pattern = DateFormat.getBestDateTimePattern(
            locale,
            if (use24HourClock) "EEE d MMM HHmm" else "EEE d MMM hmma"
        )
        Instant.ofEpochMilli(item.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Action Bar
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HeaderActionPill(
                icon = if (item.isUnread) Icons.Rounded.MarkEmailRead else Icons.Rounded.MarkEmailUnread,
                label = if (item.isUnread) {
                    if (pt) "Marcar lido" else "Mark Read"
                } else {
                    if (pt) "Marcar não lido" else "Mark Unread"
                },
                accent = AmbientColors.AccentSky,
                onClick = onToggleRead
            )
            HeaderActionPill(
                icon = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                label = if (item.isStarred) {
                    if (pt) "Com estrela" else "Starred"
                } else {
                    if (pt) "Estrela" else "Star"
                },
                accent = AmbientColors.AccentWarm,
                onClick = onToggleStar
            )
            HeaderActionPill(
                icon = Icons.Rounded.Archive,
                label = if (pt) "Arquivar" else "Archive",
                accent = GmailAccentRed,
                onClick = onArchive
            )
            HeaderActionPill(
                icon = Icons.AutoMirrored.Rounded.Reply,
                label = if (pt) "Responder" else "Reply",
                accent = AmbientColors.WhatsAppBadge,
                onClick = onReply
            )
            HeaderActionPill(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = if (pt) "Abrir no Gmail" else "Open Gmail",
                accent = AmbientColors.TextSecondary,
                onClick = onOpenInGmailApp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = AmbientColors.GlassBorder)
        Spacer(modifier = Modifier.height(14.dp))

        // Subject & Sender Metadata
        Text(
            text = item.subject.ifBlank { "(Sem assunto)" },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AmbientColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.24f))
                    .border(1.dp, avatarColor.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = avatarColor
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.senderName.ifBlank { item.senderEmail.ifBlank { "Gmail" } },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.TextPrimary
                )
                val metaSubtitle = buildString {
                    if (item.senderEmail.isNotBlank()) {
                        append(item.senderEmail)
                    }
                    if (item.accountEmail.contains("@")) {
                        if (isNotEmpty()) append("  •  ")
                        append(if (pt) "Para: ${item.accountEmail}" else "To: ${item.accountEmail}")
                    }
                }
                if (metaSubtitle.isNotBlank()) {
                    Text(
                        text = metaSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = formattedDateTime,
                style = MaterialTheme.typography.labelMedium,
                color = AmbientColors.TextSecondary
            )
        }

        if (item.labels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.labels.take(5).forEach { label ->
                    Text(
                        text = label.removePrefix("CATEGORY_"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmbientColors.TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = AmbientColors.GlassBorder)
        Spacer(modifier = Modifier.height(12.dp))

        // Selectable Full Body Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (isLoadingBody && fullBody.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = AmbientColors.AccentSky
                    )
                    Text(
                        text = if (pt) "Carregando corpo completo do e-mail..." else "Loading full email body...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmbientColors.TextSecondary
                    )
                }
            } else {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isLoadingBody) {
                            Text(
                                text = if (pt) "Carregando corpo completo..." else "Loading full message...",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmbientColors.AccentSky
                            )
                        }
                        Text(
                            text = fullBody.ifBlank {
                                if (pt) "Prévia indisponível neste e-mail. Toque em \"Abrir no Gmail\" acima."
                                else "Preview unavailable. Tap \"Open Gmail\" above."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15f),
                            color = AmbientColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

private enum class ConnectGmailTab {
    IMAP_PASSWORD,
    OAUTH_GOOGLE,
    NOTIFICATIONS
}

@Composable
private fun ConnectGmailAccountSheet(
    gmailState: GmailUiState,
    nowMillis: Long,
    locale: Locale,
    pt: Boolean,
    actions: GmailWidgetActions,
    onOpenAppPasswordsHelp: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(ConnectGmailTab.IMAP_PASSWORD) }

    // IMAP state
    var imapEmail by remember { mutableStateOf("") }
    var imapPassword by remember { mutableStateOf("") }
    var showImapPass by remember { mutableStateOf(false) }

    // OAuth state
    var useDirectToken by remember { mutableStateOf(false) }
    var oauthClientId by remember { mutableStateOf("") }
    var oauthClientSecret by remember { mutableStateOf("") }
    var directAccessToken by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }

    var isConnecting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Box(
        modifier = Modifier
            .zIndex(98f)
            .fillMaxSize()
            .background(Color(0xC802050E))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .heightIn(max = 680.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(AmbientColors.DialogSurface)
                .border(1.dp, AmbientColors.SpecularBorderBrush, RoundedCornerShape(26.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = GmailAccentRed
                    )
                    Column {
                        Text(
                            text = if (pt) "Conectar Contas Gmail" else "Connect Gmail Accounts",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AmbientColors.TextPrimary
                        )
                        Text(
                            text = if (pt) "Híbrido: IMAP direto, Google OAuth 2.0 ou Notificações ao vivo"
                            else "Hybrid sync: Direct IMAP, Google OAuth 2.0, or Live Notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AmbientColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Method Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConnectMethodTabPill(
                    icon = Icons.Rounded.Lock,
                    label = if (pt) "IMAP + App Password" else "IMAP + App Password",
                    selected = selectedTab == ConnectGmailTab.IMAP_PASSWORD,
                    accent = AmbientColors.AccentSky,
                    onClick = { selectedTab = ConnectGmailTab.IMAP_PASSWORD }
                )
                ConnectMethodTabPill(
                    icon = Icons.Rounded.Key,
                    label = "Google OAuth 2.0 (API)",
                    selected = selectedTab == ConnectGmailTab.OAUTH_GOOGLE,
                    accent = GmailAccentRed,
                    onClick = { selectedTab = ConnectGmailTab.OAUTH_GOOGLE }
                )
                ConnectMethodTabPill(
                    icon = Icons.Rounded.NotificationsActive,
                    label = if (pt) "Notificações ao Vivo" else "Live Notifications",
                    selected = selectedTab == ConnectGmailTab.NOTIFICATIONS,
                    accent = AmbientColors.AccentWarm,
                    onClick = { selectedTab = ConnectGmailTab.NOTIFICATIONS }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    ConnectGmailTab.IMAP_PASSWORD -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmbientColors.AccentSky.copy(alpha = 0.09f))
                                .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (pt) "Sincroniza Caixa de Entrada completa sem Google Cloud:"
                                    else "Syncs your full Inbox without needing Google Cloud Console:",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmbientColors.AccentSky
                                )
                                Text(
                                    text = if (pt) {
                                        "1. Com verificação em 2 etapas ativa, gere uma Senha de App (16 letras) na sua Conta Google.\n" +
                                            "2. Cole seu e-mail Gmail e a Senha de App abaixo (imap.gmail.com:993 TLS)."
                                    } else {
                                        "1. With 2-Step Verification active, generate a 16-char App Password in your Google Account.\n" +
                                            "2. Paste your Gmail address and App Password below (imap.gmail.com:993 TLS)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmbientColors.TextSecondary
                                )
                                OutlinedButton(
                                    onClick = onOpenAppPasswordsHelp,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = AmbientColors.AccentSky,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (pt) "Abrir myaccount.google.com/apppasswords" else "Open Google App Passwords",
                                        color = AmbientColors.AccentSky
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = imapEmail,
                            onValueChange = { imapEmail = it },
                            label = { Text(if (pt) "E-mail do Gmail" else "Gmail Address") },
                            placeholder = { Text("nome@gmail.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = connectFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = imapPassword,
                            onValueChange = { imapPassword = it },
                            label = { Text(if (pt) "Senha de App Google (16 letras)" else "Google App Password (16 chars)") },
                            placeholder = { Text("xxxx xxxx xxxx xxxx") },
                            visualTransformation = if (showImapPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showImapPass = !showImapPass }) {
                                    Icon(
                                        imageVector = if (showImapPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = AmbientColors.TextMuted
                                    )
                                }
                            },
                            singleLine = true,
                            colors = connectFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                isConnecting = true
                                statusMessage = null
                                actions.onConnectImap(imapEmail, imapPassword) { res ->
                                    isConnecting = false
                                    res.onSuccess { acc ->
                                        imapPassword = ""
                                        statusMessage = true to (
                                            if (pt) "Conectado com sucesso: ${acc.email}"
                                            else "Connected successfully: ${acc.email}"
                                            )
                                    }.onFailure { err ->
                                        statusMessage = false to (err.message ?: "Erro de conexão IMAP")
                                    }
                                }
                            },
                            enabled = !isConnecting && imapEmail.contains("@") && imapPassword.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmbientColors.AccentSky,
                                contentColor = AmbientColors.DeepNightNavy
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AmbientColors.DeepNightNavy
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (pt) "Testar e Conectar Gmail IMAP" else "Test & Connect Gmail IMAP")
                        }
                    }

                    ConnectGmailTab.OAUTH_GOOGLE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConnectMethodTabPill(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                label = if (pt) "Login Navegador (PKCE)" else "Browser OAuth (PKCE)",
                                selected = !useDirectToken,
                                accent = GmailAccentRed,
                                onClick = { useDirectToken = false }
                            )
                            ConnectMethodTabPill(
                                icon = Icons.Rounded.Key,
                                label = if (pt) "Colar Access Token" else "Paste Access Token",
                                selected = useDirectToken,
                                accent = GmailAccentRed,
                                onClick = { useDirectToken = true }
                            )
                        }

                        if (!useDirectToken) {
                            Text(
                                text = if (pt) {
                                    "Use um OAuth Client ID do tipo \"App para computador (Desktop)\" no Google Cloud (API Gmail ativada). " +
                                        "O launcher abre o login do Google e recebe o retorno em http://127.0.0.1 automaticamente."
                                } else {
                                    "Use a Google Cloud \"Desktop App\" OAuth Client ID (with Gmail API enabled). " +
                                        "The launcher opens Google Sign-In and captures the loopback callback automatically."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmbientColors.TextSecondary
                            )

                            OutlinedTextField(
                                value = oauthClientId,
                                onValueChange = { oauthClientId = it },
                                label = { Text("Google OAuth Client ID") },
                                placeholder = { Text("123456-abc.apps.googleusercontent.com") },
                                singleLine = true,
                                colors = connectFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = oauthClientSecret,
                                onValueChange = { oauthClientSecret = it },
                                label = { Text(if (pt) "Client Secret (se exigido pelo cliente Google)" else "Client Secret (if required)") },
                                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showSecret = !showSecret }) {
                                        Icon(
                                            imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = AmbientColors.TextMuted
                                        )
                                    }
                                },
                                singleLine = true,
                                colors = connectFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        statusMessage = null
                                        actions.onStartOAuthPkce(oauthClientId, oauthClientSecret) { res ->
                                            res.onSuccess { acc ->
                                                statusMessage = true to (
                                                    if (pt) "OAuth conectado: ${acc.email}"
                                                    else "OAuth connected: ${acc.email}"
                                                    )
                                            }.onFailure { err ->
                                                statusMessage = false to (err.message ?: "Erro OAuth")
                                            }
                                        }
                                    },
                                    enabled = !gmailState.isOAuthSignInPending && oauthClientId.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GmailAccentRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (gmailState.isOAuthSignInPending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (pt) "Aguardando login Google..." else "Waiting for Google sign-in...")
                                    } else {
                                        Text(if (pt) "Autorizar com Google (OAuth 2.0)" else "Sign in with Google (OAuth 2.0)")
                                    }
                                }

                                if (gmailState.isOAuthSignInPending) {
                                    OutlinedButton(
                                        onClick = actions.onCancelOAuthPkce,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(if (pt) "Cancelar" else "Cancel", color = AmbientColors.TextPrimary)
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = directAccessToken,
                                onValueChange = { directAccessToken = it },
                                label = { Text("Gmail API OAuth Access Token (ya29....)") },
                                singleLine = true,
                                colors = connectFieldColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    isConnecting = true
                                    statusMessage = null
                                    actions.onConnectOAuthToken(directAccessToken, "", "", "") { res ->
                                        isConnecting = false
                                        res.onSuccess { acc ->
                                            directAccessToken = ""
                                            statusMessage = true to (
                                                if (pt) "Token validado e conectado: ${acc.email}"
                                                else "Token validated: ${acc.email}"
                                                )
                                        }.onFailure { err ->
                                            statusMessage = false to (err.message ?: "Token inválido")
                                        }
                                    }
                                },
                                enabled = !isConnecting && directAccessToken.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GmailAccentRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (pt) "Validar Token e Sincronizar" else "Validate Token & Sync")
                            }
                        }
                    }

                    ConnectGmailTab.NOTIFICATIONS -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = if (pt) "Capturar alertas do Gmail ao vivo" else "Capture live Gmail notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmbientColors.TextPrimary
                                )
                                Text(
                                    text = if (pt) {
                                        "Mostra imediatamente novos e-mails que chegam no app Gmail mesmo sem conta IMAP/OAuth conectada."
                                    } else {
                                        "Immediately displays incoming Gmail alerts in the widget even before IMAP/OAuth setup."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmbientColors.TextSecondary
                                )
                            }
                            Switch(
                                checked = gmailState.preferences.includeNotificationStream,
                                onCheckedChange = actions.onSetIncludeNotifications,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AmbientColors.DeepNightNavy,
                                    checkedTrackColor = AmbientColors.AccentSky
                                )
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = actions.onOpenNotificationSettings,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (gmailState.isNotificationAccessEnabled) {
                                        if (pt) "Permissão de Notificações Ativa" else "Notification Access Active"
                                    } else {
                                        if (pt) "Ativar Acesso às Notificações" else "Enable Notification Access"
                                    },
                                    color = if (gmailState.isNotificationAccessEnabled) {
                                        AmbientColors.WhatsAppBadge
                                    } else {
                                        AmbientColors.AccentWarm
                                    }
                                )
                            }
                            OutlinedButton(
                                onClick = actions.onClearNotificationArchive,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (pt) "Limpar histórico ao vivo" else "Clear live cache",
                                    color = AmbientColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                statusMessage?.let { (ok, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                (if (ok) AmbientColors.WhatsAppBadge else AmbientColors.AccentDanger).copy(alpha = 0.14f)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (ok) AmbientColors.WhatsAppBadge else AmbientColors.AccentDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextPrimary
                        )
                    }
                }

                // Connected Accounts Ledger
                if (gmailState.preferences.accounts.isNotEmpty()) {
                    HorizontalDivider(color = AmbientColors.GlassBorder)
                    Text(
                        text = if (pt) "Contas Conectadas" else "Connected Accounts",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmbientColors.AccentSky
                    )
                    gmailState.preferences.accounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acc.email,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmbientColors.TextPrimary
                                )
                                val typeLabel = when (acc.authType) {
                                    GmailAccountAuthType.IMAP_APP_PASSWORD -> "IMAP TLS (App Password)"
                                    GmailAccountAuthType.OAUTH_PKCE -> "Google OAuth 2.0 (PKCE)"
                                    GmailAccountAuthType.OAUTH_TOKEN -> "Gmail API (Token)"
                                }
                                val syncInfo = acc.lastError ?: if (acc.lastSyncedMillis > 0L) {
                                    formatRelativeTime(acc.lastSyncedMillis, nowMillis, locale)
                                } else ""
                                Text(
                                    text = if (syncInfo.isNotBlank()) "$typeLabel • $syncInfo" else typeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (acc.lastError != null) AmbientColors.AccentDanger else AmbientColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { actions.onRemoveAccount(acc.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentDanger
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentSky,
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (pt) "Concluir" else "Done")
                }
            }
        }
    }
}

@Composable
private fun ExpandedGmailEmptyState(
    gmailState: GmailUiState,
    hasFilter: Boolean,
    pt: Boolean,
    onResetFilter: () -> Unit,
    onConnectAccount: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onOpenGmailApp: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Mail,
            contentDescription = null,
            tint = GmailAccentRed.copy(alpha = 0.78f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when {
                hasFilter -> if (pt) "Nenhum e-mail encontrado neste filtro" else "No emails matching current filter"
                gmailState.preferences.accounts.isNotEmpty() -> if (pt) "Caixa de entrada vazia" else "Inbox is empty"
                else -> if (pt) "Conecte seu Gmail para sincronizar toda a Caixa de Entrada" else "Connect Gmail to sync your full Inbox"
            },
            style = MaterialTheme.typography.titleMedium,
            color = AmbientColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (pt) {
                "Suporta IMAP com Senha de App (rápido, sem Google Cloud), Google OAuth 2.0 API ou Notificações ao vivo."
            } else {
                "Supports IMAP App Password (fast, no Google Cloud required), Google OAuth 2.0 API, or Live Notifications."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasFilter) {
                Button(onClick = onResetFilter, shape = RoundedCornerShape(12.dp)) {
                    Text(if (pt) "Limpar filtro" else "Reset Filter")
                }
            } else {
                Button(
                    onClick = onConnectAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = GmailAccentRed, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (pt) "Conectar Gmail agora" else "Connect Gmail Now")
                }
                if (!gmailState.isNotificationAccessEnabled) {
                    OutlinedButton(onClick = onOpenNotifSettings, shape = RoundedCornerShape(12.dp)) {
                        Text(if (pt) "Ativar Notificações" else "Enable Notifications", color = AmbientColors.AccentWarm)
                    }
                }
                OutlinedButton(onClick = onOpenGmailApp, shape = RoundedCornerShape(12.dp)) {
                    Text(if (pt) "Abrir App Gmail" else "Open Gmail App", color = AmbientColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun HeaderActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1)
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, AmbientColors.GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AccountFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) AmbientColors.AccentWarm.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.05f)
            )
            .border(
                1.dp,
                if (selected) AmbientColors.AccentWarm.copy(alpha = 0.65f) else AmbientColors.GlassBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) AmbientColors.AccentWarm else AmbientColors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ConnectMethodTabPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.72f) else AmbientColors.GlassBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else AmbientColors.TextMuted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else AmbientColors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun connectFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AmbientColors.AccentSky,
    unfocusedBorderColor = AmbientColors.GlassBorder,
    focusedTextColor = AmbientColors.TextPrimary,
    unfocusedTextColor = AmbientColors.TextPrimary,
    focusedLabelColor = AmbientColors.AccentSky,
    unfocusedLabelColor = AmbientColors.TextSecondary,
    focusedPlaceholderColor = AmbientColors.TextMuted,
    unfocusedPlaceholderColor = AmbientColors.TextMuted
)
