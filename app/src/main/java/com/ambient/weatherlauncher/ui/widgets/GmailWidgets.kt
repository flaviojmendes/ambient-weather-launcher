package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailFilterTab
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import com.ambient.weatherlauncher.data.model.GmailSyncStatus
import com.ambient.weatherlauncher.data.model.GmailUiState
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.formatRelativeTime
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import java.util.Locale

@Immutable
data class GmailWidgetActions(
    val onSelectFilter: (GmailFilterTab) -> Unit = {},
    val onSelectAccount: (String?) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onOpenEmailExpanded: (GmailMessageItem?) -> Unit = {},
    val onOpenConnectAccount: () -> Unit = {},
    val onToggleRead: (GmailMessageItem) -> Unit = {},
    val onMarkAllRead: (List<GmailMessageItem>) -> Unit = {},
    val onToggleStar: (GmailMessageItem) -> Unit = {},
    val onArchive: (GmailMessageItem) -> Unit = {},
    val onLoadFullBody: (GmailMessageItem) -> Unit = {},
    val onOpenInGmailApp: (GmailMessageItem?) -> Unit = {},
    val onComposeEmail: (to: String, subject: String) -> Unit = { _, _ -> },
    val onConnectImap: (email: String, password: String, (Result<GmailAccountConfig>) -> Unit) -> Unit = { _, _, _ -> },
    val onConnectOAuthToken: (accessToken: String, clientId: String, clientSecret: String, refreshToken: String, (Result<GmailAccountConfig>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    val onStartOAuthPkce: (clientId: String, clientSecret: String, (Result<GmailAccountConfig>) -> Unit) -> Unit = { _, _, _ -> },
    val onCancelOAuthPkce: () -> Unit = {},
    val onRemoveAccount: (String) -> Unit = {},
    val onSetIncludeNotifications: (Boolean) -> Unit = {},
    val onClearNotificationArchive: () -> Unit = {},
    val onOpenNotificationSettings: () -> Unit = {}
)

internal val GmailAccentRed = Color(0xFFEA4335)

internal fun scaleSp(baseSp: Float, scale: Float): TextUnit =
    (baseSp * scale).coerceIn(8.5f, baseSp * 1.45f).sp

@Composable
internal fun GmailInboxWidgetContent(
    gmailState: GmailUiState,
    contentTint: WidgetContentTint,
    nowMillis: Long,
    palette: WidgetTintPalette,
    scale: Float,
    actions: GmailWidgetActions,
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val gmailBrandColor = if (contentTint == WidgetContentTint.ORIGINAL) GmailAccentRed else palette.accent
    val isSyncing = gmailState.syncStatus is GmailSyncStatus.Syncing
    val hasRemoteAccounts = gmailState.preferences.accounts.isNotEmpty()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wDp = maxWidth.value
        val hDp = maxHeight.value
        val showInlineQuickActions = wDp >= 390f
        val showSnippet = hDp >= 225f
        val showFilterBar = hDp >= 145f
        val showAccountSelector = gmailState.availableAccountEmails.isNotEmpty()

        Column(modifier = Modifier.fillMaxSize()) {
            // Header strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size((26f * scale).coerceIn(22f, 32f).dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(gmailBrandColor.copy(alpha = 0.16f))
                            .border(0.6.dp, gmailBrandColor.copy(alpha = 0.30f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mail,
                            contentDescription = null,
                            tint = gmailBrandColor,
                            modifier = Modifier.size((15f * scale).coerceIn(13f, 19f).dp)
                        )
                    }

                    Text(
                        text = "Gmail",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = scaleSp(14f, scale),
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.primary,
                        maxLines = 1
                    )

                    val unreadLabel = if (gmailState.unreadCount > 99) {
                        "99+"
                    } else {
                        gmailState.unreadCount.toString()
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (gmailState.unreadCount > 0) gmailBrandColor.copy(alpha = 0.16f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (wDp < 235f) unreadLabel else if (pt) "$unreadLabel não lidos" else "$unreadLabel unread",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = scaleSp(10f, scale),
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (gmailState.unreadCount > 0) gmailBrandColor else palette.secondary,
                            maxLines = 1
                        )
                    }

                    if (showAccountSelector && wDp >= 355f) {
                        val accountLabel = gmailState.selectedAccountEmail
                            ?.substringBefore('@')
                            ?: if (gmailState.availableAccountEmails.size > 1) {
                                if (pt) "Todas (${gmailState.availableAccountEmails.size})"
                                else "All (${gmailState.availableAccountEmails.size})"
                            } else {
                                gmailState.availableAccountEmails.first().substringBefore('@')
                            }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.accent.copy(alpha = 0.12f))
                                .clickable(enabled = gmailState.availableAccountEmails.size > 1) {
                                    val accounts = gmailState.availableAccountEmails
                                    val curIdx = accounts.indexOfFirst {
                                        it.equals(gmailState.selectedAccountEmail, ignoreCase = true)
                                    }
                                    val next = when {
                                        accounts.isEmpty() -> null
                                        gmailState.selectedAccountEmail == null -> accounts.first()
                                        curIdx >= accounts.lastIndex -> null
                                        else -> accounts[curIdx + 1]
                                    }
                                    actions.onSelectAccount(next)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = accountLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = scaleSp(10f, scale)),
                                color = palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (wDp >= 340f) {
                        WidgetMiniIconButton(
                            icon = Icons.Rounded.Edit,
                            tint = palette.secondary,
                            contentDescription = if (pt) "Escrever" else "Compose",
                            onClick = { actions.onComposeEmail("", "") }
                        )
                    }

                    if (isSyncing) {
                        Box(
                            modifier = Modifier.size(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = palette.accent
                            )
                        }
                    } else {
                        WidgetMiniIconButton(
                            icon = if (hasRemoteAccounts) Icons.Rounded.Refresh else Icons.Rounded.Add,
                            tint = if (hasRemoteAccounts) palette.accent else gmailBrandColor,
                            contentDescription = if (hasRemoteAccounts) {
                                if (pt) "Sincronizar" else "Sync"
                            } else {
                                if (pt) "Conectar conta" else "Connect account"
                            },
                            onClick = {
                                if (hasRemoteAccounts) actions.onRefresh() else actions.onOpenConnectAccount()
                            }
                        )
                    }

                    WidgetMiniIconButton(
                        icon = Icons.Rounded.OpenInFull,
                        tint = palette.secondary,
                        contentDescription = if (pt) "Expandir caixa" else "Expand inbox",
                        onClick = { actions.onOpenEmailExpanded(null) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Interactive Filter Chips Row (collapsed when card height is very compact so inbox list fits)
            if (showFilterBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val visibleTabs = remember(wDp) {
                        if (wDp >= 410f) {
                            listOf(
                                GmailFilterTab.ALL,
                                GmailFilterTab.UNREAD,
                                GmailFilterTab.STARRED,
                                GmailFilterTab.PRIMARY,
                                GmailFilterTab.UPDATES_PROMOS
                            )
                        } else {
                            listOf(
                                GmailFilterTab.ALL,
                                GmailFilterTab.UNREAD,
                                GmailFilterTab.STARRED,
                                GmailFilterTab.PRIMARY
                            )
                        }
                    }
                    visibleTabs.forEach { tab ->
                        val selected = gmailState.selectedFilter == tab
                        val activeAccent = when (tab) {
                            GmailFilterTab.STARRED -> palette.warm
                            GmailFilterTab.UNREAD -> gmailBrandColor
                            else -> palette.accent
                        }
                        Row(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) { actions.onSelectFilter(tab) }
                                .clip(CircleShape)
                                .background(
                                    if (selected) activeAccent.copy(alpha = 0.17f)
                                    else Color.White.copy(alpha = 0.045f)
                                )
                                .border(
                                    0.65.dp,
                                    if (selected) activeAccent.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.08f),
                                    CircleShape
                                )
                                .padding(horizontal = 9.dp, vertical = 3.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tab.label(pt),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = scaleSp(10.5f, scale),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) activeAccent else palette.secondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
            Spacer(modifier = Modifier.height(4.dp))

            // Email List or Onboarding State
            val itemsToShow = gmailState.filteredMessages
            if (itemsToShow.isEmpty()) {
                GmailWidgetEmptyState(
                    gmailState = gmailState,
                    hasRemoteAccounts = hasRemoteAccounts,
                    pt = pt,
                    palette = palette,
                    brandColor = gmailBrandColor,
                    scale = scale,
                    actions = actions,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(itemsToShow, key = { it.id }) { email ->
                        CompactGmailMessageRow(
                            item = email,
                            nowMillis = nowMillis,
                            locale = locale,
                            palette = palette,
                            brandColor = gmailBrandColor,
                            scale = scale,
                            showSnippet = showSnippet,
                            showQuickActions = showInlineQuickActions,
                            showAccountBadge = gmailState.availableAccountEmails.size > 1 &&
                                gmailState.selectedAccountEmail == null,
                            onClick = { actions.onOpenEmailExpanded(email) },
                            onToggleStar = { actions.onToggleStar(email) },
                            onToggleRead = { actions.onToggleRead(email) },
                            onArchive = { actions.onArchive(email) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactGmailMessageRow(
    item: GmailMessageItem,
    nowMillis: Long,
    locale: Locale,
    palette: WidgetTintPalette,
    brandColor: Color,
    scale: Float,
    showSnippet: Boolean,
    showQuickActions: Boolean,
    showAccountBadge: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onToggleRead: () -> Unit,
    onArchive: () -> Unit
) {
    val avatarColor = Color(GmailLogic.avatarColorHexFor(item.senderName.ifBlank { item.senderEmail }))
    val initials = remember(item.senderName, item.senderEmail) {
        GmailLogic.senderInitials(item.senderName, item.senderEmail)
    }
    val relativeTime = formatRelativeTime(item.timestampMillis, nowMillis, locale)
    val rowBg = if (item.isUnread) {
        Color.White.copy(alpha = 0.07f)
    } else {
        Color.White.copy(alpha = 0.03f)
    }
    val borderCol = if (item.isUnread) {
        brandColor.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.06f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .border(0.6.dp, borderCol, RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size((30f * scale).coerceIn(26f, 36f).dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.20f))
                    .border(0.5.dp, avatarColor.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = scaleSp(10f, scale),
                        fontWeight = FontWeight.Bold
                    ),
                    color = avatarColor
                )
            }
            if (item.isUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(brandColor)
                        .border(1.dp, AmbientColors.DeepNightNavy, CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = item.senderName.ifBlank { item.senderEmail.ifBlank { "Gmail" } },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = scaleSp(12f, scale),
                            fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (item.isUnread) palette.primary else palette.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showAccountBadge && item.accountEmail.contains("@")) {
                        Text(
                            text = item.accountEmail.substringBefore('@'),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = scaleSp(9f, scale)),
                            color = palette.accent,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (item.source == GmailSyncSource.LIVE_NOTIFICATIONS) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = scaleSp(8.5f, scale)),
                            color = palette.warm,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = scaleSp(10f, scale)),
                    color = if (item.isUnread) brandColor else palette.muted,
                    maxLines = 1
                )
            }

            Text(
                text = item.subject.ifBlank { "(Sem assunto)" },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = scaleSp(12f, scale),
                    fontWeight = if (item.isUnread) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (showSnippet && item.snippet.isNotBlank()) {
                Text(
                    text = item.snippet,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = scaleSp(10.5f, scale)),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        hapticOnTap = true,
                        onClick = onToggleStar
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = null,
                    tint = if (item.isStarred) palette.warm else palette.muted.copy(alpha = 0.7f),
                    modifier = Modifier.size(15.dp)
                )
            }

            if (showQuickActions) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            onClick = onToggleRead
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isUnread) Icons.Rounded.MarkEmailRead else Icons.Rounded.MarkEmailUnread,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            onClick = onArchive
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GmailWidgetEmptyState(
    gmailState: GmailUiState,
    hasRemoteAccounts: Boolean,
    pt: Boolean,
    palette: WidgetTintPalette,
    brandColor: Color,
    scale: Float,
    actions: GmailWidgetActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val headline = when {
            gmailState.messages.isNotEmpty() -> {
                if (pt) "Nenhum e-mail em \"${gmailState.selectedFilter.label(true)}\""
                else "No emails in \"${gmailState.selectedFilter.label(false)}\""
            }
            hasRemoteAccounts -> {
                if (pt) "Caixa de entrada vazia ou sincronizando"
                else "Inbox empty or syncing"
            }
            gmailState.isNotificationAccessEnabled -> {
                if (pt) "Stream ao vivo ativo — aguardando e-mails ou conecte sua conta completa"
                else "Live notification stream active — waiting or connect full inbox"
            }
            else -> {
                if (pt) "Conecte sua conta Gmail (IMAP / OAuth) ou ative notificações"
                else "Connect your Gmail account (IMAP / OAuth) or enable notifications"
            }
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = scaleSp(11.5f, scale)),
            color = palette.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (gmailState.messages.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { actions.onSelectFilter(GmailFilterTab.ALL) }
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.16f))
                        .border(0.65.dp, palette.accent.copy(alpha = 0.36f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (pt) "Mostrar Todos" else "Show All",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = scaleSp(11f, scale)),
                        color = palette.accent
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { actions.onOpenConnectAccount() }
                        .clip(CircleShape)
                        .background(brandColor.copy(alpha = 0.88f))
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (pt) "Conectar Gmail (IMAP / OAuth)" else "Connect Gmail (IMAP / OAuth)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = scaleSp(11f, scale),
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                }

                if (!gmailState.isNotificationAccessEnabled) {
                    Box(
                        modifier = Modifier
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) { actions.onOpenNotificationSettings() }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.65.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = palette.warm,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (pt) "Notificações" else "Notifications",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = scaleSp(10.5f, scale)),
                                color = palette.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetMiniIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
    }
}
