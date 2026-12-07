package com.ambient.weatherlauncher.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ambient.weatherlauncher.data.gmail.GmailApiClient
import com.ambient.weatherlauncher.data.gmail.GmailOAuthPkceSession
import com.ambient.weatherlauncher.data.gmail.ImapGmailClient
import com.ambient.weatherlauncher.data.model.GmailAccountAuthType
import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import com.ambient.weatherlauncher.data.model.GmailSyncStatus
import com.ambient.weatherlauncher.service.DashboardNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class GmailRepository(
    private val context: Context,
    private val preferencesStore: PreferencesStore,
    private val gmailApiClient: GmailApiClient = GmailApiClient(),
    private val imapGmailClient: ImapGmailClient = ImapGmailClient()
) {
    val syncPreferencesFlow = preferencesStore.gmailSyncPreferencesFlow
    val cachedRemoteMessagesFlow: Flow<List<GmailMessageItem>> = preferencesStore.cachedGmailRemoteMessagesFlow
    val cachedNotifMessagesFlow: Flow<List<GmailMessageItem>> = preferencesStore.cachedGmailNotifMessagesFlow

    private val _syncStatus = MutableStateFlow<GmailSyncStatus>(GmailSyncStatus.Idle)
    val syncStatus: StateFlow<GmailSyncStatus> = _syncStatus.asStateFlow()

    private val _loadedBodies = MutableStateFlow<Map<String, String>>(emptyMap())
    val loadedBodies: StateFlow<Map<String, String>> = _loadedBodies.asStateFlow()

    private val _loadingBodyIds = MutableStateFlow<Set<String>>(emptySet())
    val loadingBodyIds: StateFlow<Set<String>> = _loadingBodyIds.asStateFlow()

    private val _isOAuthPending = MutableStateFlow(false)
    val isOAuthPending: StateFlow<Boolean> = _isOAuthPending.asStateFlow()

    @Volatile
    private var activePkceSession: GmailOAuthPkceSession? = null

    suspend fun ingestLiveNotifications() {
        val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
        if (!prefs.includeNotificationStream) return
        val liveFeed = DashboardNotificationListener.gmailNotificationFeed.value
        if (liveFeed.isEmpty()) return

        val existingNotifs = preferencesStore.cachedGmailNotifMessagesFlow.first()
        val (_, updatedCache) = GmailLogic.mergeNotificationFeedWithArchive(
            liveFeed = liveFeed,
            persistedNotificationMessages = existingNotifs,
            syncedRemoteAccounts = prefs.accounts,
            includeNotificationStream = true
        )
        if (updatedCache != existingNotifs) {
            preferencesStore.saveCachedGmailNotifMessages(updatedCache)
        }
    }

    suspend fun syncAllAccounts(): Result<Int> {
        val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
        val enabledAccounts = prefs.accounts.filter { it.enabled }
        if (enabledAccounts.isEmpty()) {
            ingestLiveNotifications()
            _syncStatus.value = GmailSyncStatus.Idle
            return Result.success(0)
        }

        if (_syncStatus.value is GmailSyncStatus.Syncing) {
            return Result.success(0)
        }
        _syncStatus.value = GmailSyncStatus.Syncing

        return try {
            val existingRemote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
            val results = coroutineScope {
                enabledAccounts.map { account ->
                    async(Dispatchers.IO) {
                        syncSingleAccount(account)
                    }
                }.awaitAll()
            }

            val updatedAccounts = prefs.accounts.map { orig ->
                results.firstOrNull { it.account.id == orig.id }?.account ?: orig
            }

            val existingById = existingRemote.associateBy { it.id }
            val mergedMessages = mutableListOf<GmailMessageItem>()
            updatedAccounts.forEach { acc ->
                val batch = results.firstOrNull { it.account.id == acc.id }
                if (batch != null && batch.error == null) {
                    batch.messages.forEach { msg ->
                        val prev = existingById[msg.id]
                        mergedMessages += if (prev != null && prev.bodyPreview.length > msg.bodyPreview.length) {
                            msg.copy(bodyPreview = prev.bodyPreview)
                        } else {
                            msg
                        }
                    }
                } else {
                    // Retain previous cached messages for an account if sync transiently failed
                    mergedMessages += existingRemote.filter { it.accountId == acc.id }
                }
            }

            preferencesStore.saveGmailSyncPreferences(prefs.copy(accounts = updatedAccounts))
            preferencesStore.saveCachedGmailRemoteMessages(mergedMessages.sortedByDescending { it.timestampMillis })

            val firstError = results.firstNotNullOfOrNull { it.error }
            if (firstError != null && results.all { it.error != null }) {
                _syncStatus.value = GmailSyncStatus.Error(firstError)
                Result.failure(IllegalStateException(firstError))
            } else {
                _syncStatus.value = GmailSyncStatus.Synced(
                    lastSyncMillis = System.currentTimeMillis(),
                    totalMessages = mergedMessages.size
                )
                Result.success(mergedMessages.size)
            }
        } catch (t: Throwable) {
            val msg = t.message ?: "Erro ao sincronizar Gmail"
            _syncStatus.value = GmailSyncStatus.Error(msg)
            Result.failure(t)
        }
    }

    private data class SingleAccountSyncOutcome(
        val account: GmailAccountConfig,
        val messages: List<GmailMessageItem> = emptyList(),
        val error: String? = null
    )

    private suspend fun syncSingleAccount(account: GmailAccountConfig): SingleAccountSyncOutcome {
        return try {
            when (account.authType) {
                GmailAccountAuthType.IMAP_APP_PASSWORD -> {
                    val batch = imapGmailClient.testConnectionAndFetchInbox(account)
                    SingleAccountSyncOutcome(
                        account = account.copy(
                            lastSyncedMillis = System.currentTimeMillis(),
                            lastReportedUnreadCount = batch.unreadCount,
                            lastError = null
                        ),
                        messages = batch.messages
                    )
                }

                GmailAccountAuthType.OAUTH_PKCE,
                GmailAccountAuthType.OAUTH_TOKEN -> {
                    val refreshedAccount = ensureValidOAuthToken(account)
                    val batch = gmailApiClient.fetchInboxMessages(
                        config = refreshedAccount,
                        accessToken = refreshedAccount.oauthAccessToken
                    )
                    SingleAccountSyncOutcome(
                        account = refreshedAccount.copy(
                            email = batch.emailAddress.ifBlank { refreshedAccount.email },
                            lastSyncedMillis = System.currentTimeMillis(),
                            lastReportedUnreadCount = batch.unreadCount,
                            lastError = null
                        ),
                        messages = batch.messages
                    )
                }
            }
        } catch (t: Throwable) {
            SingleAccountSyncOutcome(
                account = account.copy(lastError = t.message ?: "Sync failed"),
                error = "${account.email}: ${t.message ?: "Falha na sincronização"}"
            )
        }
    }

    private suspend fun ensureValidOAuthToken(account: GmailAccountConfig): GmailAccountConfig {
        val now = System.currentTimeMillis()
        val needsRefresh = account.oauthAccessToken.isBlank() ||
            (account.oauthTokenExpiryMillis in 1L..(now + 60_000L))

        if (!needsRefresh) return account

        if (account.oauthRefreshToken.isBlank() || account.oauthClientId.isBlank()) {
            if (account.oauthAccessToken.isNotBlank()) return account
            throw IllegalStateException("Token OAuth expirado. Reconecte a conta.")
        }

        val tokenDto = gmailApiClient.refreshAccessToken(
            clientId = account.oauthClientId,
            clientSecret = account.oauthClientSecret,
            refreshToken = account.oauthRefreshToken
        )
        return account.copy(
            oauthAccessToken = tokenDto.access_token,
            oauthRefreshToken = tokenDto.refresh_token ?: account.oauthRefreshToken,
            oauthTokenExpiryMillis = System.currentTimeMillis() + tokenDto.expires_in * 1000L
        )
    }

    suspend fun connectImapAccount(
        email: String,
        appPassword: String,
        displayName: String = ""
    ): Result<GmailAccountConfig> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim().lowercase(Locale.ROOT)
            val cleanPass = appPassword.replace(" ", "").trim()
            require(cleanEmail.contains("@")) { "Informe um endereço Gmail válido" }
            require(cleanPass.isNotBlank()) { "Informe a Senha de App do Google" }

            val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
            val existing = prefs.accounts.firstOrNull {
                it.email.equals(cleanEmail, ignoreCase = true) &&
                    it.authType == GmailAccountAuthType.IMAP_APP_PASSWORD
            }
            val candidate = GmailAccountConfig(
                id = existing?.id ?: "imap_${UUID.randomUUID().toString().take(8)}",
                email = cleanEmail,
                displayName = displayName.ifBlank { cleanEmail.substringBefore('@') },
                authType = GmailAccountAuthType.IMAP_APP_PASSWORD,
                imapAppPassword = cleanPass,
                enabled = true
            )

            val batch = imapGmailClient.testConnectionAndFetchInbox(candidate)
            val savedConfig = candidate.copy(
                lastSyncedMillis = System.currentTimeMillis(),
                lastReportedUnreadCount = batch.unreadCount,
                lastError = null
            )

            val nextAccounts = prefs.accounts
                .filterNot { it.id == savedConfig.id } + savedConfig
            preferencesStore.saveGmailSyncPreferences(prefs.copy(accounts = nextAccounts))

            val otherRemote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
                .filterNot { it.accountId == savedConfig.id }
            val merged = (otherRemote + batch.messages).sortedByDescending { it.timestampMillis }
            preferencesStore.saveCachedGmailRemoteMessages(merged)
            _syncStatus.value = GmailSyncStatus.Synced(System.currentTimeMillis(), merged.size)

            Result.success(savedConfig)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun connectOAuthTokenAccount(
        accessToken: String,
        clientId: String = "",
        clientSecret: String = "",
        refreshToken: String = "",
        expiresInSec: Long = 3600L
    ): Result<GmailAccountConfig> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = accessToken.trim()
            require(cleanToken.isNotBlank()) { "Cole o Access Token OAuth 2.0" }

            val profile = gmailApiClient.fetchProfile(cleanToken)
            val email = profile.emailAddress.trim().lowercase(Locale.ROOT)
            require(email.isNotBlank()) { "Não foi possível identificar o e-mail da conta" }

            val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
            val existing = prefs.accounts.firstOrNull {
                it.email.equals(email, ignoreCase = true) &&
                    it.authType != GmailAccountAuthType.IMAP_APP_PASSWORD
            }
            val authType = if (refreshToken.isNotBlank() && clientId.isNotBlank()) {
                GmailAccountAuthType.OAUTH_PKCE
            } else {
                GmailAccountAuthType.OAUTH_TOKEN
            }

            val candidate = GmailAccountConfig(
                id = existing?.id ?: "oauth_${UUID.randomUUID().toString().take(8)}",
                email = email,
                displayName = email.substringBefore('@'),
                authType = authType,
                oauthClientId = clientId.trim(),
                oauthClientSecret = clientSecret.trim(),
                oauthAccessToken = cleanToken,
                oauthRefreshToken = refreshToken.trim(),
                oauthTokenExpiryMillis = System.currentTimeMillis() + expiresInSec * 1000L,
                enabled = true
            )

            val batch = gmailApiClient.fetchInboxMessages(candidate, cleanToken)
            val savedConfig = candidate.copy(
                lastSyncedMillis = System.currentTimeMillis(),
                lastReportedUnreadCount = batch.unreadCount,
                lastError = null
            )

            val nextAccounts = prefs.accounts
                .filterNot { it.id == savedConfig.id } + savedConfig
            preferencesStore.saveGmailSyncPreferences(prefs.copy(accounts = nextAccounts))

            val otherRemote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
                .filterNot { it.accountId == savedConfig.id }
            val merged = (otherRemote + batch.messages).sortedByDescending { it.timestampMillis }
            preferencesStore.saveCachedGmailRemoteMessages(merged)
            _syncStatus.value = GmailSyncStatus.Synced(System.currentTimeMillis(), merged.size)

            Result.success(savedConfig)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun launchAndAwaitOAuthPkce(
        clientId: String,
        clientSecret: String = ""
    ): Result<GmailAccountConfig> {
        cancelOAuthPkce()
        return try {
            _isOAuthPending.value = true
            val session = withContext(Dispatchers.IO) {
                GmailOAuthPkceSession.create(clientId)
            }
            activePkceSession = session

            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(session.authUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(browserIntent)
            }

            val code = session.awaitAuthCodeAndRespond()
            val tokenDto = gmailApiClient.exchangeAuthorizationCode(
                clientId = clientId,
                clientSecret = clientSecret,
                code = code,
                codeVerifier = session.codeVerifier,
                redirectUri = session.redirectUri
            )

            connectOAuthTokenAccount(
                accessToken = tokenDto.access_token,
                clientId = clientId,
                clientSecret = clientSecret,
                refreshToken = tokenDto.refresh_token.orEmpty(),
                expiresInSec = tokenDto.expires_in
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            activePkceSession?.closeQuietly()
            activePkceSession = null
            _isOAuthPending.value = false
        }
    }

    fun cancelOAuthPkce() {
        activePkceSession?.closeQuietly()
        activePkceSession = null
        _isOAuthPending.value = false
    }

    suspend fun removeAccount(accountId: String) {
        val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
        preferencesStore.saveGmailSyncPreferences(
            prefs.copy(accounts = prefs.accounts.filterNot { it.id == accountId })
        )
        val remaining = preferencesStore.cachedGmailRemoteMessagesFlow.first()
            .filterNot { it.accountId == accountId }
        preferencesStore.saveCachedGmailRemoteMessages(remaining)
    }

    suspend fun setIncludeNotificationStream(enabled: Boolean) {
        val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
        preferencesStore.saveGmailSyncPreferences(prefs.copy(includeNotificationStream = enabled))
        if (enabled) ingestLiveNotifications()
    }

    suspend fun clearNotificationArchive() {
        preferencesStore.saveCachedGmailNotifMessages(emptyList())
    }

    suspend fun toggleReadState(item: GmailMessageItem) {
        val nextUnread = !item.isUnread
        updateLocalMessage(item.id) { current ->
            withReadState(current, nextUnread)
        }
        adjustAccountReportedUnread(mapOf(item.accountId to if (nextUnread) 1 else -1))

        when (item.source) {
            GmailSyncSource.LIVE_NOTIFICATIONS -> {
                if (!nextUnread && item.notificationKey != null) {
                    DashboardNotificationListener.triggerGmailMarkRead(item.notificationKey)
                }
            }

            GmailSyncSource.IMAP_TLS -> {
                val account = findAccount(item.accountId) ?: return
                runCatching {
                    imapGmailClient.setReadState(account, item.remoteId, markUnread = nextUnread)
                }
            }

            GmailSyncSource.GMAIL_API_OAUTH -> {
                val account = findAccount(item.accountId) ?: return
                runCatching {
                    val fresh = ensureValidOAuthToken(account)
                    gmailApiClient.modifyLabels(
                        accessToken = fresh.oauthAccessToken,
                        messageId = item.remoteId,
                        addLabels = if (nextUnread) listOf("UNREAD") else emptyList(),
                        removeLabels = if (nextUnread) emptyList() else listOf("UNREAD")
                    )
                }
            }
        }
    }

    suspend fun markAllAsRead(items: List<GmailMessageItem>) {
        val unreadItems = items.filter { it.isUnread }
        if (unreadItems.isEmpty()) return

        val targetIds = unreadItems.map { it.id }.toSet()
        val remote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
        if (remote.any { it.id in targetIds }) {
            preferencesStore.saveCachedGmailRemoteMessages(
                remote.map { if (it.id in targetIds) withReadState(it, unread = false) else it }
            )
        }
        val notifs = preferencesStore.cachedGmailNotifMessagesFlow.first()
        if (notifs.any { it.id in targetIds }) {
            preferencesStore.saveCachedGmailNotifMessages(
                notifs.map { if (it.id in targetIds) withReadState(it, unread = false) else it }
            )
        }

        val deltasByAccount = unreadItems
            .groupingBy { it.accountId }
            .eachCount()
            .mapValues { (_, count) -> -count }
        adjustAccountReportedUnread(deltasByAccount)

        unreadItems
            .filter { it.source == GmailSyncSource.LIVE_NOTIFICATIONS }
            .mapNotNull { it.notificationKey }
            .distinct()
            .forEach { key ->
                DashboardNotificationListener.triggerGmailMarkRead(key)
            }

        unreadItems
            .filter { it.source == GmailSyncSource.IMAP_TLS }
            .groupBy { it.accountId }
            .forEach { (accountId, group) ->
                val account = findAccount(accountId) ?: return@forEach
                runCatching {
                    imapGmailClient.markMessagesRead(account, group.map { it.remoteId })
                }
            }

        unreadItems
            .filter { it.source == GmailSyncSource.GMAIL_API_OAUTH }
            .groupBy { it.accountId }
            .forEach { (accountId, group) ->
                val account = findAccount(accountId) ?: return@forEach
                runCatching {
                    val fresh = ensureValidOAuthToken(account)
                    gmailApiClient.batchModifyRemoveLabel(
                        accessToken = fresh.oauthAccessToken,
                        messageIds = group.map { it.remoteId },
                        labelId = "UNREAD"
                    )
                }
            }
    }

    private fun withReadState(item: GmailMessageItem, unread: Boolean): GmailMessageItem {
        val updatedLabels = if (unread) {
            (item.labels + "UNREAD").distinct()
        } else {
            item.labels.filterNot { it.equals("UNREAD", ignoreCase = true) }
        }
        return item.copy(isUnread = unread, labels = updatedLabels)
    }

    private suspend fun adjustAccountReportedUnread(deltasByAccountId: Map<String, Int>) {
        if (deltasByAccountId.isEmpty()) return
        val prefs = preferencesStore.gmailSyncPreferencesFlow.first()
        var changed = false
        val updatedAccounts = prefs.accounts.map { acc ->
            val delta = deltasByAccountId[acc.id] ?: 0
            val current = acc.lastReportedUnreadCount
            if (delta != 0 && current != null) {
                changed = true
                acc.copy(lastReportedUnreadCount = (current + delta).coerceAtLeast(0))
            } else {
                acc
            }
        }
        if (changed) {
            preferencesStore.saveGmailSyncPreferences(prefs.copy(accounts = updatedAccounts))
        }
    }

    suspend fun toggleStarState(item: GmailMessageItem) {
        val nextStarred = !item.isStarred
        updateLocalMessage(item.id) { current ->
            val updatedLabels = if (nextStarred) {
                (current.labels + "STARRED").distinct()
            } else {
                current.labels.filterNot { it.equals("STARRED", ignoreCase = true) }
            }
            current.copy(isStarred = nextStarred, labels = updatedLabels)
        }

        when (item.source) {
            GmailSyncSource.LIVE_NOTIFICATIONS -> Unit // Stored locally in launcher inbox
            GmailSyncSource.IMAP_TLS -> {
                val account = findAccount(item.accountId) ?: return
                runCatching {
                    imapGmailClient.setStarredState(account, item.remoteId, starred = nextStarred)
                }
            }

            GmailSyncSource.GMAIL_API_OAUTH -> {
                val account = findAccount(item.accountId) ?: return
                runCatching {
                    val fresh = ensureValidOAuthToken(account)
                    gmailApiClient.modifyLabels(
                        accessToken = fresh.oauthAccessToken,
                        messageId = item.remoteId,
                        addLabels = if (nextStarred) listOf("STARRED") else emptyList(),
                        removeLabels = if (nextStarred) emptyList() else listOf("STARRED")
                    )
                }
            }
        }
    }

    suspend fun archiveMessage(item: GmailMessageItem) {
        if (item.source == GmailSyncSource.LIVE_NOTIFICATIONS) {
            val notifs = preferencesStore.cachedGmailNotifMessagesFlow.first()
            preferencesStore.saveCachedGmailNotifMessages(
                notifs.map { if (it.id == item.id) it.copy(isArchivedLocally = true) else it }
            )
            item.notificationKey?.let { key ->
                val triggered = DashboardNotificationListener.triggerGmailArchive(key)
                if (!triggered) DashboardNotificationListener.dismissNotification(key)
            }
            return
        }

        val remote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
        preferencesStore.saveCachedGmailRemoteMessages(remote.filterNot { it.id == item.id })

        when (item.source) {
            GmailSyncSource.IMAP_TLS -> {
                val account = findAccount(item.accountId) ?: return
                runCatching { imapGmailClient.archiveFromInbox(account, item.remoteId) }
            }

            GmailSyncSource.GMAIL_API_OAUTH -> {
                val account = findAccount(item.accountId) ?: return
                runCatching {
                    val fresh = ensureValidOAuthToken(account)
                    gmailApiClient.modifyLabels(
                        accessToken = fresh.oauthAccessToken,
                        messageId = item.remoteId,
                        removeLabels = listOf("INBOX")
                    )
                }
            }

            GmailSyncSource.LIVE_NOTIFICATIONS -> Unit
        }
    }

    suspend fun loadFullBody(item: GmailMessageItem) {
        if (_loadedBodies.value.containsKey(item.id) || item.remoteId.isBlank()) return
        if (item.source == GmailSyncSource.LIVE_NOTIFICATIONS) {
            val existing = item.bodyPreview.ifBlank { item.snippet }
            if (existing.isNotBlank()) {
                _loadedBodies.value = _loadedBodies.value + (item.id to existing)
            }
            return
        }

        val account = findAccount(item.accountId) ?: return
        _loadingBodyIds.value = _loadingBodyIds.value + item.id
        try {
            val fullText = when (item.source) {
                GmailSyncSource.IMAP_TLS -> imapGmailClient.fetchFullMessageBody(account, item.remoteId)
                GmailSyncSource.GMAIL_API_OAUTH -> {
                    val fresh = ensureValidOAuthToken(account)
                    gmailApiClient.fetchFullMessageBody(fresh.oauthAccessToken, item.remoteId)
                }
                GmailSyncSource.LIVE_NOTIFICATIONS -> item.bodyPreview
            }.trim()

            if (fullText.isNotBlank()) {
                _loadedBodies.value = _loadedBodies.value + (item.id to fullText)
                updateLocalMessage(item.id) { it.copy(bodyPreview = fullText.take(4000)) }
            }
        } catch (_: Throwable) {
            // Keep existing snippet fallback gracefully if transient fetch fails
        } finally {
            _loadingBodyIds.value = _loadingBodyIds.value - item.id
        }
    }

    fun openInGmailApp(item: GmailMessageItem? = null): Boolean {
        if (item?.notificationKey != null) {
            if (DashboardNotificationListener.openGmailNotificationContent(item.notificationKey)) {
                return true
            }
        }
        val pm = context.packageManager
        val gmailLaunch = pm.getLaunchIntentForPackage(DashboardNotificationListener.GMAIL_PACKAGE_NAME)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (gmailLaunch != null) {
            return runCatching {
                context.startActivity(gmailLaunch)
                true
            }.getOrDefault(false)
        }
        val genericEmail = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_EMAIL)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(genericEmail)
            true
        }.getOrDefault(false)
    }

    fun composeEmail(toEmail: String = "", subject: String = ""): Boolean {
        val uri = buildString {
            append("mailto:")
            append(Uri.encode(toEmail.trim()))
            if (subject.isNotBlank()) {
                append("?subject=").append(Uri.encode(subject))
            }
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(DashboardNotificationListener.GMAIL_PACKAGE_NAME)
        }
        val launchedGmail = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launchedGmail) return true

        val fallback = Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    private suspend fun findAccount(accountId: String): GmailAccountConfig? {
        return preferencesStore.gmailSyncPreferencesFlow.first()
            .accounts
            .firstOrNull { it.id == accountId }
    }

    private suspend fun updateLocalMessage(
        id: String,
        transform: (GmailMessageItem) -> GmailMessageItem
    ) {
        val remote = preferencesStore.cachedGmailRemoteMessagesFlow.first()
        if (remote.any { it.id == id }) {
            preferencesStore.saveCachedGmailRemoteMessages(
                remote.map { if (it.id == id) transform(it) else it }
            )
            return
        }
        val notifs = preferencesStore.cachedGmailNotifMessagesFlow.first()
        if (notifs.any { it.id == id }) {
            preferencesStore.saveCachedGmailNotifMessages(
                notifs.map { if (it.id == id) transform(it) else it }
            )
        }
    }
}
