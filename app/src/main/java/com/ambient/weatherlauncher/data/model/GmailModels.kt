package com.ambient.weatherlauncher.data.model

import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs

@Serializable
enum class GmailSyncSource {
    LIVE_NOTIFICATIONS,
    GMAIL_API_OAUTH,
    IMAP_TLS
}

@Serializable
enum class GmailAccountAuthType {
    IMAP_APP_PASSWORD,
    OAUTH_PKCE,
    OAUTH_TOKEN
}

enum class GmailFilterTab(val labelEn: String, val labelPtBr: String) {
    ALL("All", "Todos"),
    UNREAD("Unread", "Não lidos"),
    STARRED("Starred", "Com estrela"),
    PRIMARY("Primary", "Principal"),
    UPDATES_PROMOS("Updates", "Atualizações");

    fun label(isPortuguese: Boolean): String = if (isPortuguese) labelPtBr else labelEn
}

@Serializable
data class GmailAccountConfig(
    val id: String,
    val email: String,
    val displayName: String = "",
    val authType: GmailAccountAuthType,
    val imapHost: String = "imap.gmail.com",
    val imapPort: Int = 993,
    val imapAppPassword: String = "",
    val oauthClientId: String = "",
    val oauthClientSecret: String = "",
    val oauthAccessToken: String = "",
    val oauthRefreshToken: String = "",
    val oauthTokenExpiryMillis: Long = 0L,
    val enabled: Boolean = true,
    val lastSyncedMillis: Long = 0L,
    val lastReportedUnreadCount: Int? = null,
    val lastError: String? = null
)

@Serializable
data class GmailMessageItem(
    val id: String,
    val accountId: String = "",
    val accountEmail: String,
    val remoteId: String = "",
    val threadId: String = "",
    val senderName: String,
    val senderEmail: String = "",
    val subject: String,
    val snippet: String = "",
    val bodyPreview: String = "",
    val timestampMillis: Long,
    val isUnread: Boolean = true,
    val isStarred: Boolean = false,
    val isImportant: Boolean = false,
    val labels: List<String> = emptyList(),
    val source: GmailSyncSource,
    val notificationKey: String? = null,
    val hasMarkReadAction: Boolean = false,
    val hasArchiveAction: Boolean = false,
    val isArchivedLocally: Boolean = false
)

@Serializable
data class GmailSyncPreferences(
    val includeNotificationStream: Boolean = true,
    val accounts: List<GmailAccountConfig> = emptyList()
)

sealed interface GmailSyncStatus {
    data object Idle : GmailSyncStatus
    data object Syncing : GmailSyncStatus
    data class Synced(val lastSyncMillis: Long, val totalMessages: Int) : GmailSyncStatus
    data class Error(val message: String) : GmailSyncStatus
}

data class GmailUiState(
    val messages: List<GmailMessageItem> = emptyList(),
    val filteredMessages: List<GmailMessageItem> = emptyList(),
    val preferences: GmailSyncPreferences = GmailSyncPreferences(),
    val selectedFilter: GmailFilterTab = GmailFilterTab.ALL,
    val selectedAccountEmail: String? = null,
    val availableAccountEmails: List<String> = emptyList(),
    val unreadCount: Int = 0,
    val starredCount: Int = 0,
    val syncStatus: GmailSyncStatus = GmailSyncStatus.Idle,
    val isNotificationAccessEnabled: Boolean = false,
    val isOAuthSignInPending: Boolean = false,
    val loadingBodyMessageIds: Set<String> = emptySet(),
    val loadedBodiesById: Map<String, String> = emptyMap()
)

data class LiveGmailInboxLine(
    val sender: String,
    val subject: String,
    val rawText: String
)

data class LiveGmailNotificationItem(
    val key: String,
    val accountEmail: String,
    val senderName: String,
    val subject: String,
    val snippet: String,
    val postTimeMillis: Long,
    val isGroupSummary: Boolean,
    val inboxLines: List<LiveGmailInboxLine> = emptyList(),
    val hasContentIntent: Boolean = false,
    val hasMarkReadAction: Boolean = false,
    val hasArchiveAction: Boolean = false,
    val hasDeleteAction: Boolean = false
)

object GmailLogic {

    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")

    fun extractEmailAddress(raw: String): String {
        val match = EMAIL_REGEX.find(raw) ?: return ""
        return match.value.lowercase(Locale.ROOT)
    }

    fun parseSenderHeader(rawFrom: String): Pair<String, String> {
        val trimmed = rawFrom.trim().removeSurrounding("\"").trim()
        val email = extractEmailAddress(trimmed)
        if (email.isBlank()) {
            return trimmed.ifBlank { "Gmail" } to ""
        }
        val angleStart = trimmed.indexOf('<')
        val namePart = if (angleStart >= 0) {
            trimmed.substring(0, angleStart).trim().removeSurrounding("\"").trim()
        } else {
            trimmed.replace(Regex(Regex.escape(email), RegexOption.IGNORE_CASE), "")
                .trim()
                .removeSurrounding("\"")
                .trim()
        }
        val resolvedName = namePart.ifBlank {
            email.substringBefore('@')
                .replace('.', ' ')
                .replace('_', ' ')
                .trim()
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
        return resolvedName to email
    }

    fun parseGmailInboxLine(rawLine: String): LiveGmailInboxLine {
        val cleaned = rawLine.trim()
        if (cleaned.isBlank()) return LiveGmailInboxLine("", "", "")
        // Gmail Android InboxStyle uses multiple spaces, tabs, or " — "/" : " between sender & subject.
        val doubleSpaceIdx = cleaned.indexOf("  ")
        if (doubleSpaceIdx in 1 until (cleaned.length - 2)) {
            val sender = cleaned.substring(0, doubleSpaceIdx).trim()
            val subject = cleaned.substring(doubleSpaceIdx + 2).trim()
            if (sender.isNotBlank() && subject.isNotBlank()) {
                return LiveGmailInboxLine(sender = sender, subject = subject, rawText = cleaned)
            }
        }
        val colonIdx = cleaned.indexOf(": ")
        if (colonIdx in 1..42) {
            val sender = cleaned.substring(0, colonIdx).trim()
            val subject = cleaned.substring(colonIdx + 2).trim()
            if (sender.isNotBlank() && subject.isNotBlank()) {
                return LiveGmailInboxLine(sender = sender, subject = subject, rawText = cleaned)
            }
        }
        val dashIdx = cleaned.indexOf(" - ")
        if (dashIdx in 1..42) {
            val sender = cleaned.substring(0, dashIdx).trim()
            val subject = cleaned.substring(dashIdx + 3).trim()
            if (sender.isNotBlank() && subject.isNotBlank()) {
                return LiveGmailInboxLine(sender = sender, subject = subject, rawText = cleaned)
            }
        }
        return LiveGmailInboxLine(sender = cleaned, subject = "", rawText = cleaned)
    }

    fun senderInitials(senderName: String, senderEmail: String): String {
        val source = senderName.trim().ifBlank { senderEmail.trim() }.ifBlank { "G" }
        val tokens = source.split(Regex("[\\s.@_\\-]+")).filter { it.isNotBlank() }
        return when {
            tokens.size >= 2 -> "${tokens[0].first().uppercaseChar()}${tokens[1].first().uppercaseChar()}"
            tokens.isNotEmpty() -> tokens[0].take(2).uppercase(Locale.getDefault())
            else -> "GM"
        }
    }

    private val AVATAR_COLOR_HEX = longArrayOf(
        0xFFEA4335L, // Gmail Red
        0xFF4285F4L, // Google Blue
        0xFF34A853L, // Emerald Green
        0xFFFBBC05L, // Warm Amber
        0xFFA78BFAL, // Soft Indigo
        0xFF38BDF8L, // Cyan Sky
        0xFFF472B6L, // Rose
        0xFF2DD4BFL  // Teal
    )

    fun avatarColorHexFor(sender: String): Long {
        val normalized = sender.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return AVATAR_COLOR_HEX[0]
        val idx = abs(normalized.hashCode()) % AVATAR_COLOR_HEX.size
        return AVATAR_COLOR_HEX[idx]
    }

    fun matchesCategory(item: GmailMessageItem, filter: GmailFilterTab): Boolean {
        return when (filter) {
            GmailFilterTab.ALL -> true
            GmailFilterTab.UNREAD -> item.isUnread
            GmailFilterTab.STARRED -> item.isStarred
            GmailFilterTab.PRIMARY -> {
                val labelsUpper = item.labels.map { it.uppercase(Locale.ROOT) }
                val hasSecondaryLabel = labelsUpper.any {
                    it.contains("PROMO") || it.contains("SOCIAL") || it.contains("FORUM") || it.contains("UPDATES")
                }
                !hasSecondaryLabel || item.isImportant || labelsUpper.any { it.contains("PERSONAL") || it.contains("PRIMARY") }
            }
            GmailFilterTab.UPDATES_PROMOS -> {
                val labelsUpper = item.labels.map { it.uppercase(Locale.ROOT) }
                labelsUpper.any {
                    it.contains("PROMO") || it.contains("SOCIAL") || it.contains("UPDATES") || it.contains("NOTIFICATION")
                }
            }
        }
    }

    fun filterAndSortMessages(
        messages: List<GmailMessageItem>,
        filter: GmailFilterTab,
        selectedAccountEmail: String?,
        searchQuery: String = ""
    ): List<GmailMessageItem> {
        val trimmedQuery = searchQuery.trim()
        val accountNorm = selectedAccountEmail?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }

        return messages.asSequence()
            .filter { !it.isArchivedLocally }
            .filter { item ->
                accountNorm == null || item.accountEmail.trim().lowercase(Locale.ROOT) == accountNorm
            }
            .filter { item -> matchesCategory(item, filter) }
            .filter { item ->
                trimmedQuery.isBlank() ||
                    item.senderName.contains(trimmedQuery, ignoreCase = true) ||
                    item.senderEmail.contains(trimmedQuery, ignoreCase = true) ||
                    item.subject.contains(trimmedQuery, ignoreCase = true) ||
                    item.snippet.contains(trimmedQuery, ignoreCase = true) ||
                    item.bodyPreview.contains(trimmedQuery, ignoreCase = true) ||
                    item.accountEmail.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedByDescending { it.timestampMillis }
            .toList()
    }

    fun mergeNotificationFeedWithArchive(
        liveFeed: List<LiveGmailNotificationItem>,
        persistedNotificationMessages: List<GmailMessageItem>,
        syncedRemoteAccounts: List<GmailAccountConfig>,
        includeNotificationStream: Boolean
    ): Pair<List<GmailMessageItem>, List<GmailMessageItem>> {
        if (!includeNotificationStream) {
            return emptyList<GmailMessageItem>() to emptyList()
        }

        val syncedAccountEmails = syncedRemoteAccounts
            .filter { it.enabled && it.lastSyncedMillis > 0L }
            .map { it.email.trim().lowercase(Locale.ROOT) }
            .toSet()

        val activeNotifItems = mutableListOf<GmailMessageItem>()
        liveFeed.forEach { live ->
            val account = live.accountEmail.ifBlank { "Gmail" }
            if (live.isGroupSummary && live.inboxLines.isNotEmpty()) {
                live.inboxLines.forEachIndexed { idx, line ->
                    val stableHash = "${account.lowercase(Locale.ROOT)}|${line.sender.lowercase(Locale.ROOT)}|${line.subject.lowercase(Locale.ROOT)}".hashCode()
                    activeNotifItems += GmailMessageItem(
                        id = "notif_line_$stableHash",
                        accountId = "notif_${account.lowercase(Locale.ROOT)}",
                        accountEmail = account,
                        senderName = line.sender.ifBlank { live.senderName.ifBlank { "Gmail" } },
                        subject = line.subject.ifBlank { live.subject },
                        snippet = if (idx == 0) live.snippet else "",
                        timestampMillis = live.postTimeMillis - idx * 1000L,
                        isUnread = true,
                        labels = listOf("INBOX", "UNREAD", "NOTIFICATION"),
                        source = GmailSyncSource.LIVE_NOTIFICATIONS,
                        notificationKey = live.key,
                        hasMarkReadAction = live.hasMarkReadAction,
                        hasArchiveAction = live.hasArchiveAction
                    )
                }
            } else {
                val senderClean = live.senderName.ifBlank { "Gmail" }
                val subjectClean = live.subject.ifBlank { live.snippet.take(80) }.ifBlank { "Nova mensagem" }
                val stableHash = "${account.lowercase(Locale.ROOT)}|${senderClean.lowercase(Locale.ROOT)}|${subjectClean.lowercase(Locale.ROOT)}".hashCode()
                activeNotifItems += GmailMessageItem(
                    id = "notif_$stableHash",
                    accountId = "notif_${account.lowercase(Locale.ROOT)}",
                    accountEmail = account,
                    senderName = senderClean,
                    senderEmail = extractEmailAddress(senderClean),
                    subject = subjectClean,
                    snippet = live.snippet,
                    bodyPreview = live.snippet,
                    timestampMillis = live.postTimeMillis,
                    isUnread = true,
                    labels = listOf("INBOX", "UNREAD", "NOTIFICATION"),
                    source = GmailSyncSource.LIVE_NOTIFICATIONS,
                    notificationKey = live.key,
                    hasMarkReadAction = live.hasMarkReadAction,
                    hasArchiveAction = live.hasArchiveAction
                )
            }
        }

        // Merge newly observed active notifications into persisted notification cache
        val persistedById = persistedNotificationMessages
            .associateBy { it.id }
            .toMutableMap()

        activeNotifItems.forEach { fresh ->
            val existing = persistedById[fresh.id]
            if (existing == null || !existing.isArchivedLocally) {
                val keepUnread = existing?.isUnread ?: true
                val mergedLabels = if (keepUnread) {
                    fresh.labels
                } else {
                    fresh.labels.filterNot { it.equals("UNREAD", ignoreCase = true) }
                }
                persistedById[fresh.id] = fresh.copy(
                    isUnread = keepUnread,
                    labels = mergedLabels,
                    isStarred = existing?.isStarred ?: false,
                    bodyPreview = existing?.bodyPreview?.takeIf { it.length > fresh.bodyPreview.length }
                        ?: fresh.bodyPreview
                )
            }
        }

        val updatedPersistedCache = persistedById.values
            .sortedByDescending { it.timestampMillis }
            .take(80)

        // When displaying combined inbox, skip notification duplicates for accounts already actively synced via API/IMAP
        // unless no synced remote items exist for that account yet.
        val visibleNotificationItems = updatedPersistedCache.filter { item ->
            !item.isArchivedLocally &&
                !syncedAccountEmails.contains(item.accountEmail.trim().lowercase(Locale.ROOT))
        }

        return visibleNotificationItems to updatedPersistedCache
    }
}
