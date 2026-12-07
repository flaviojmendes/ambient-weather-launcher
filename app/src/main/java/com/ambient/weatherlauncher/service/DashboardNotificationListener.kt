package com.ambient.weatherlauncher.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ambient.weatherlauncher.data.model.DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.LiveGmailNotificationItem
import com.ambient.weatherlauncher.data.model.LiveMediaSessionState
import com.ambient.weatherlauncher.data.model.NotificationAppCategory
import com.ambient.weatherlauncher.data.model.extractLiveActivities
import com.ambient.weatherlauncher.data.model.extractVibrantColorArgb
import com.ambient.weatherlauncher.ui.theme.appStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class DashboardNotificationListener : NotificationListenerService() {

    private val appNameCache = ConcurrentHashMap<String, String>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private val trackedMediaCallbacks = ConcurrentHashMap<MediaController, MediaController.Callback>()
    private var lastArtworkRef: Bitmap? = null
    private var lastArtworkAccentArgb: Int = DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        _isServiceConnected.value = true
        syncActiveNotifications()
        startMediaSessionTracking()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        stopMediaSessionTracking()
        if (activeInstance === this) {
            activeInstance = null
        }
        _isServiceConnected.value = false
        _ongoingLiveNotifications.value = emptyList()
        notificationIntentsByKey.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopMediaSessionTracking()
        if (activeInstance === this) {
            activeInstance = null
        }
        _isServiceConnected.value = false
        _ongoingLiveNotifications.value = emptyList()
        notificationIntentsByKey.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncActiveNotifications()
    }

    private fun syncActiveNotifications() {
        val rawList = runCatching { activeNotifications }.getOrNull() ?: return

        // Track groups that have non-summary child notifications so we avoid duplicate group headers.
        val groupsWithChildren = rawList
            .asSequence()
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { it.groupKey }
            .toSet()

        val mapped = rawList
            .asSequence()
            .filter { sbn -> sbn.packageName != packageName }
            .filter { sbn ->
                val isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary || !groupsWithChildren.contains(sbn.groupKey)
            }
            .mapNotNull { sbn -> mapNotification(sbn) }
            .sortedWith(
                compareBy<DashboardNotification> { it.priorityRank }
                    .thenByDescending { it.postTimeMillis }
            )
            .toList()

        _notifications.value = mapped
        syncOngoingLiveNotifications(rawList, groupsWithChildren)
        syncGmailFeed(rawList)
    }

    private fun syncOngoingLiveNotifications(
        rawList: Array<StatusBarNotification>,
        groupsWithChildren: Set<String>
    ) {
        val activeKeys = HashSet<String>(rawList.size)
        val candidates = rawList
            .asSequence()
            .filter { sbn -> sbn.packageName != packageName }
            .filter { sbn ->
                val isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary || !groupsWithChildren.contains(sbn.groupKey)
            }
            .mapNotNull { sbn ->
                val notification = sbn.notification ?: return@mapNotNull null
                notification.contentIntent?.let { pi ->
                    activeKeys.add(sbn.key)
                    notificationIntentsByKey[sbn.key] = pi
                }
                mapOngoingLiveCandidate(sbn)
            }
            .toList()

        notificationIntentsByKey.keys.retainAll(activeKeys)

        // Retain only notifications that genuinely classify as Live Activities (calls, timers, nav, rides/deliveries)
        val verifiedKeys = extractLiveActivities(
            notifications = candidates,
            calendarEvents = emptyList(),
            mediaSession = null,
            nowMillis = System.currentTimeMillis(),
            pt = false
        ).mapNotNull { it.notificationKey }.toSet()

        _ongoingLiveNotifications.value = candidates.filter { it.key in verifiedKeys }
    }

    private fun mapOngoingLiveCandidate(sbn: StatusBarNotification): DashboardNotification? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras

        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
            ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
            ?: ""
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        var preview = when {
            bigText.isNotBlank() -> bigText
            bodyText.isNotBlank() -> bodyText
            subText.isNotBlank() -> subText
            else -> ""
        }

        // Preserve chronometer / progress / category hints for foreground timer, call, and nav services
        val usesChronometer = extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
        val progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
        val progressVal = extras?.getInt(Notification.EXTRA_PROGRESS, 0) ?: 0
        val categoryTag = notification.category

        if (usesChronometer && !preview.contains("timer", ignoreCase = true) && !title.contains("timer", ignoreCase = true)) {
            val isCall = categoryTag == Notification.CATEGORY_CALL
            if (isCall) {
                preview = if (preview.isBlank()) "Ongoing call" else "$preview · Ongoing call"
            } else if (notification.`when` > 0L) {
                val deltaSec = kotlin.math.abs((notification.`when` - System.currentTimeMillis()) / 1_000L)
                val formatted = com.ambient.weatherlauncher.data.model.formatMediaTimeMs(deltaSec * 1_000L)
                if (!preview.contains(formatted)) {
                    preview = if (preview.isBlank()) "Timer $formatted" else "$preview · $formatted"
                }
            }
        }

        if (progressMax > 0 && progressVal in 0..progressMax && !preview.contains('%')) {
            val pct = ((progressVal * 100f) / progressMax.toFloat()).toInt().coerceIn(0, 100)
            preview = if (preview.isBlank()) "$pct%" else "$preview · $pct%"
        }

        if (categoryTag == Notification.CATEGORY_CALL &&
            !title.contains("call", ignoreCase = true) &&
            !preview.contains("call", ignoreCase = true)
        ) {
            preview = if (preview.isBlank()) "Ongoing call" else "$preview · Ongoing call"
        }

        if (categoryTag == Notification.CATEGORY_NAVIGATION &&
            !preview.contains("nav", ignoreCase = true) &&
            !preview.contains("min", ignoreCase = true)
        ) {
            preview = if (preview.isBlank()) "Navigating" else "$preview · Navigating"
        }

        if (title.isBlank() && preview.isBlank()) return null

        val category = classifyPackage(sbn.packageName)
        val appLabel = resolveAppLabel(sbn.packageName, category)

        return DashboardNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            category = category,
            title = title.ifBlank { appLabel },
            text = preview,
            postTimeMillis = sbn.postTime,
            contentIntent = notification.contentIntent,
            isClearable = sbn.isClearable,
            priorityRank = priorityFor(category)
        )
    }

    private fun startMediaSessionTracking() {
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = manager
            val component = ComponentName(this, DashboardNotificationListener::class.java)
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                updateActiveMediaSessions(controllers.orEmpty())
            }
            activeSessionsListener = listener
            manager.addOnActiveSessionsChangedListener(listener, component, mainHandler)
            val initial = runCatching { manager.getActiveSessions(component) }.getOrDefault(emptyList())
            updateActiveMediaSessions(initial)
        }
    }

    private fun stopMediaSessionTracking() {
        runCatching {
            trackedMediaCallbacks.forEach { (controller, callback) ->
                runCatching { controller.unregisterCallback(callback) }
            }
            trackedMediaCallbacks.clear()
        }
        runCatching {
            activeSessionsListener?.let { listener ->
                mediaSessionManager?.removeOnActiveSessionsChangedListener(listener)
            }
        }
        activeSessionsListener = null
        mediaSessionManager = null
        currentMediaController = null
        lastArtworkRef = null
        lastArtworkAccentArgb = DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
        _activeMediaSession.value = null
        _activeMediaArtwork.value = null
    }

    private fun updateActiveMediaSessions(controllers: List<MediaController>) {
        val filtered = controllers.filter { it.packageName != packageName }
        val activeSet = filtered.toSet()

        // Unregister callbacks for sessions that are no longer active
        val stale = trackedMediaCallbacks.keys.filterNot { it in activeSet }
        stale.forEach { controller ->
            trackedMediaCallbacks.remove(controller)?.let { cb ->
                runCatching { controller.unregisterCallback(cb) }
            }
        }

        // Register callbacks for new active sessions
        filtered.forEach { controller ->
            if (!trackedMediaCallbacks.containsKey(controller)) {
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        publishActiveMediaState(trackedMediaCallbacks.keys.toList())
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        publishActiveMediaState(trackedMediaCallbacks.keys.toList())
                    }

                    override fun onSessionDestroyed() {
                        trackedMediaCallbacks.remove(controller)
                        publishActiveMediaState(trackedMediaCallbacks.keys.toList())
                    }
                }
                val registered = runCatching {
                    controller.registerCallback(cb, mainHandler)
                    true
                }.getOrDefault(false)
                if (registered) {
                    trackedMediaCallbacks[controller] = cb
                }
            }
        }

        publishActiveMediaState(filtered)
    }

    private fun publishActiveMediaState(controllers: List<MediaController>) {
        val chosen = selectPrimaryMediaController(controllers)
        currentMediaController = chosen
        if (chosen == null) {
            lastArtworkRef = null
            lastArtworkAccentArgb = DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
            _activeMediaSession.value = null
            _activeMediaArtwork.value = null
            return
        }

        val metadata = runCatching { chosen.metadata }.getOrNull()
        val playbackState = runCatching { chosen.playbackState }.getOrNull()
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.trim().orEmpty() }
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty() }
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.trim().orEmpty() }
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty() }

        val pkg = chosen.packageName.orEmpty()
        val appLabel = resolveAppLabel(pkg, classifyPackage(pkg))
        if (title.isBlank() && !isPlaying) {
            _activeMediaSession.value = null
            _activeMediaArtwork.value = null
            return
        }

        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val positionMs = computeLivePlaybackPositionMs(playbackState, durationMs, isPlaying)

        val artwork = runCatching {
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        }.getOrNull()

        val accentArgb = resolveArtworkAccentArgb(artwork)
        _activeMediaArtwork.value = artwork
        _activeMediaSession.value = LiveMediaSessionState(
            packageName = pkg,
            appLabel = appLabel,
            title = title.ifBlank { appLabel },
            artist = artist,
            isPlaying = isPlaying,
            durationMs = durationMs,
            positionMs = positionMs,
            accentColorArgb = accentArgb,
            hasArtwork = artwork != null
        )
    }

    private fun selectPrimaryMediaController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null
        val playing = controllers.firstOrNull { ctrl ->
            val st = runCatching { ctrl.playbackState?.state }.getOrNull()
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        }
        if (playing != null) return playing

        return controllers.firstOrNull { ctrl ->
            val st = runCatching { ctrl.playbackState?.state }.getOrNull()
            val hasTitle = runCatching {
                !ctrl.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() ||
                    !ctrl.metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).isNullOrBlank()
            }.getOrDefault(false)
            hasTitle && st != PlaybackState.STATE_STOPPED && st != PlaybackState.STATE_NONE
        }
    }

    private fun computeLivePlaybackPositionMs(
        state: PlaybackState?,
        durationMs: Long,
        isPlaying: Boolean
    ): Long {
        if (state == null) return 0L
        val basePos = state.position.coerceAtLeast(0L)
        val livePos = if (isPlaying && state.lastPositionUpdateTime > 0L) {
            val elapsed = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
            val speed = state.playbackSpeed.takeIf { it > 0f } ?: 1f
            basePos + (elapsed * speed).toLong()
        } else {
            basePos
        }
        return if (durationMs > 0L) livePos.coerceIn(0L, durationMs) else livePos.coerceAtLeast(0L)
    }

    private fun resolveArtworkAccentArgb(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.isRecycled) {
            lastArtworkRef = null
            lastArtworkAccentArgb = DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
            return DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
        }
        if (bitmap === lastArtworkRef) {
            return lastArtworkAccentArgb
        }
        val computed = runCatching {
            val sampleSize = 24
            val scaled = Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)
            val pixels = IntArray(sampleSize * sampleSize)
            scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
            if (scaled !== bitmap) {
                scaled.recycle()
            }
            extractVibrantColorArgb(pixels)
        }.getOrDefault(DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB)
        lastArtworkRef = bitmap
        lastArtworkAccentArgb = computed
        return computed
    }

    private fun syncGmailFeed(rawList: Array<StatusBarNotification>) {
        val gmailNotifications = rawList.filter { it.packageName == GMAIL_PACKAGE_NAME }
        val nonSummaryGroupKeys = gmailNotifications
            .asSequence()
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { it.groupKey }
            .toSet()

        val activeKeys = HashSet<String>(gmailNotifications.size)
        val items = mutableListOf<LiveGmailNotificationItem>()

        gmailNotifications.forEach { sbn ->
            val notification = sbn.notification ?: return@forEach
            val extras = notification.extras
            val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0

            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val rawLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotBlank() } }
                .orEmpty()

            // Skip group summary when individual child notifications exist (children carry full bodies & actions)
            if (isSummary && nonSummaryGroupKeys.contains(sbn.groupKey)) {
                return@forEach
            }

            // Detect Gmail account email from subText (standard Gmail location), summary title, or info text
            val accountEmail = GmailLogic.extractEmailAddress(subText)
                .ifBlank { GmailLogic.extractEmailAddress(title) }
                .ifBlank { GmailLogic.extractEmailAddress(extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString().orEmpty()) }
                .ifBlank { "Gmail" }

            var markReadIntent: PendingIntent? = null
            var archiveIntent: PendingIntent? = null
            var deleteIntent: PendingIntent? = null

            notification.actions?.forEach { action ->
                val actionTitle = action?.title?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                val intent = action?.actionIntent ?: return@forEach
                when {
                    actionTitle.contains("read") ||
                        actionTitle.contains("lida") ||
                        actionTitle.contains("lido") ||
                        actionTitle.contains("leído") -> if (markReadIntent == null) markReadIntent = intent

                    actionTitle.contains("archive") ||
                        actionTitle.contains("arquiv") -> if (archiveIntent == null) archiveIntent = intent

                    actionTitle.contains("delete") ||
                        actionTitle.contains("trash") ||
                        actionTitle.contains("exclu") ||
                        actionTitle.contains("lixeira") ||
                        actionTitle.contains("apagar") -> if (deleteIntent == null) deleteIntent = intent
                }
            }

            activeKeys.add(sbn.key)
            gmailIntentsByKey[sbn.key] = GmailNotificationActionIntents(
                contentIntent = notification.contentIntent,
                markReadIntent = markReadIntent,
                archiveIntent = archiveIntent,
                deleteIntent = deleteIntent
            )

            // Parse bigText (Gmail commonly places "Subject\nBody snippet" in EXTRA_BIG_TEXT)
            val parsedSubject: String
            val parsedSnippet: String
            if (bigText.isNotBlank() && bigText.contains('\n')) {
                val firstBreak = bigText.indexOf('\n')
                parsedSubject = bigText.substring(0, firstBreak).trim()
                parsedSnippet = bigText.substring(firstBreak + 1).trim()
            } else if (text.isNotBlank() && bigText.isNotBlank() && bigText != text) {
                parsedSubject = text
                parsedSnippet = bigText.removePrefix(text).trim()
            } else {
                parsedSubject = text.ifBlank { bigText }
                parsedSnippet = bigText.takeIf { it != text }.orEmpty()
            }

            val parsedInboxLines = rawLines.map(GmailLogic::parseGmailInboxLine)
                .filter { it.sender.isNotBlank() || it.subject.isNotBlank() }

            if (isSummary && parsedInboxLines.isEmpty() && title.isBlank() && parsedSubject.isBlank()) {
                return@forEach
            }

            items += LiveGmailNotificationItem(
                key = sbn.key,
                accountEmail = accountEmail,
                senderName = title.ifBlank { accountEmail },
                subject = parsedSubject,
                snippet = parsedSnippet,
                postTimeMillis = sbn.postTime,
                isGroupSummary = isSummary,
                inboxLines = parsedInboxLines,
                hasContentIntent = notification.contentIntent != null,
                hasMarkReadAction = markReadIntent != null,
                hasArchiveAction = archiveIntent != null,
                hasDeleteAction = deleteIntent != null
            )
        }

        // Remove stale intent references no longer active in system shade
        gmailIntentsByKey.keys.retainAll(activeKeys)
        _gmailNotificationFeed.value = items.sortedByDescending { it.postTimeMillis }
    }

    private fun mapNotification(sbn: StatusBarNotification): DashboardNotification? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras

        val category = classifyPackage(sbn.packageName)
        val isForegroundService = (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        if (sbn.isOngoing && isForegroundService && category == NotificationAppCategory.OTHER) {
            return null
        }

        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
            ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
            ?: ""

        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val preview = when {
            bigText.isNotBlank() -> bigText
            bodyText.isNotBlank() -> bodyText
            subText.isNotBlank() -> subText
            else -> ""
        }

        if (title.isBlank() && preview.isBlank()) {
            return null
        }

        val appLabel = resolveAppLabel(sbn.packageName, category)
        val priorityRank = priorityFor(category)

        return DashboardNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            category = category,
            title = title.ifBlank { appLabel },
            text = preview.ifBlank { appStrings().newNotificationFallback },
            postTimeMillis = sbn.postTime,
            contentIntent = notification.contentIntent,
            isClearable = sbn.isClearable,
            priorityRank = priorityRank
        )
    }

    private fun resolveAppLabel(pkg: String, category: NotificationAppCategory): String {
        appNameCache[pkg]?.let { return it }

        val resolved = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: when (category) {
                NotificationAppCategory.WHATSAPP -> "WhatsApp"
                NotificationAppCategory.GMAIL -> "Gmail"
                NotificationAppCategory.TELEGRAM -> "Telegram"
                NotificationAppCategory.OUTLOOK -> "Outlook"
                NotificationAppCategory.SLACK -> "Slack"
                NotificationAppCategory.OTHER -> pkg.substringAfterLast('.').replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase() else it.toString()
                }
            }

        appNameCache[pkg] = resolved
        return resolved
    }

    private fun classifyPackage(packageName: String): NotificationAppCategory {
        return when (packageName) {
            "com.whatsapp", "com.whatsapp.w4b" -> NotificationAppCategory.WHATSAPP
            "com.google.android.gm" -> NotificationAppCategory.GMAIL
            "org.telegram.messenger", "org.telegram.messenger.web" -> NotificationAppCategory.TELEGRAM
            "com.microsoft.office.outlook" -> NotificationAppCategory.OUTLOOK
            "com.Slack" -> NotificationAppCategory.SLACK
            else -> NotificationAppCategory.OTHER
        }
    }

    private fun priorityFor(category: NotificationAppCategory): Int {
        return when (category) {
            NotificationAppCategory.WHATSAPP -> 0
            NotificationAppCategory.GMAIL -> 1
            NotificationAppCategory.TELEGRAM -> 2
            NotificationAppCategory.OUTLOOK -> 3
            NotificationAppCategory.SLACK -> 4
            NotificationAppCategory.OTHER -> 5
        }
    }

    private data class GmailNotificationActionIntents(
        val contentIntent: PendingIntent?,
        val markReadIntent: PendingIntent?,
        val archiveIntent: PendingIntent?,
        val deleteIntent: PendingIntent?
    )

    companion object {
        const val GMAIL_PACKAGE_NAME = "com.google.android.gm"

        @Volatile
        private var activeInstance: DashboardNotificationListener? = null

        @Volatile
        private var currentMediaController: MediaController? = null

        private val _notifications = MutableStateFlow<List<DashboardNotification>>(emptyList())
        val notifications: StateFlow<List<DashboardNotification>> = _notifications.asStateFlow()

        private val _ongoingLiveNotifications = MutableStateFlow<List<DashboardNotification>>(emptyList())
        val ongoingLiveNotifications: StateFlow<List<DashboardNotification>> = _ongoingLiveNotifications.asStateFlow()

        private val _activeMediaSession = MutableStateFlow<LiveMediaSessionState?>(null)
        val activeMediaSession: StateFlow<LiveMediaSessionState?> = _activeMediaSession.asStateFlow()

        private val _activeMediaArtwork = MutableStateFlow<Bitmap?>(null)
        val activeMediaArtwork: StateFlow<Bitmap?> = _activeMediaArtwork.asStateFlow()

        private val notificationIntentsByKey = ConcurrentHashMap<String, PendingIntent>()

        private val _gmailNotificationFeed = MutableStateFlow<List<LiveGmailNotificationItem>>(emptyList())
        val gmailNotificationFeed: StateFlow<List<LiveGmailNotificationItem>> = _gmailNotificationFeed.asStateFlow()

        private val gmailIntentsByKey = ConcurrentHashMap<String, GmailNotificationActionIntents>()

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        fun toggleMediaPlayPause(): Boolean {
            val controller = currentMediaController ?: return false
            return runCatching {
                val state = controller.playbackState?.state
                val controls = controller.transportControls
                if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                    controls.pause()
                } else {
                    controls.play()
                }
                true
            }.getOrDefault(false)
        }

        fun skipMediaNext(): Boolean {
            val controller = currentMediaController ?: return false
            return runCatching {
                controller.transportControls.skipToNext()
                true
            }.getOrDefault(false)
        }

        fun skipMediaPrevious(): Boolean {
            val controller = currentMediaController ?: return false
            return runCatching {
                controller.transportControls.skipToPrevious()
                true
            }.getOrDefault(false)
        }

        fun seekMediaTo(positionMs: Long): Boolean {
            val controller = currentMediaController ?: return false
            val target = positionMs.coerceAtLeast(0L)
            return runCatching {
                controller.transportControls.seekTo(target)
                _activeMediaSession.value?.let { current ->
                    val clamped = if (current.durationMs > 0L) target.coerceIn(0L, current.durationMs) else target
                    _activeMediaSession.value = current.copy(positionMs = clamped)
                }
                true
            }.getOrDefault(false)
        }

        fun openActiveMediaApp(context: Context): Boolean {
            val controller = currentMediaController
            if (controller != null) {
                val sentSessionIntent = runCatching {
                    val pi = controller.sessionActivity ?: return@runCatching false
                    pi.send()
                    true
                }.getOrDefault(false)
                if (sentSessionIntent) return true
            }

            val pkg = controller?.packageName ?: _activeMediaSession.value?.packageName ?: return false
            return runCatching {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?: return@runCatching false
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        }

        fun openNotificationContent(notificationKey: String): Boolean {
            val intent = notificationIntentsByKey[notificationKey]
                ?: _notifications.value.firstOrNull { it.key == notificationKey }?.contentIntent
                ?: return false
            return runCatching {
                intent.send()
                true
            }.getOrDefault(false)
        }

        fun openGmailNotificationContent(notificationKey: String): Boolean {
            val intent = gmailIntentsByKey[notificationKey]?.contentIntent ?: return false
            return runCatching {
                intent.send()
                true
            }.getOrDefault(false)
        }

        fun triggerGmailMarkRead(notificationKey: String): Boolean {
            val intent = gmailIntentsByKey[notificationKey]?.markReadIntent ?: return false
            return runCatching {
                intent.send()
                true
            }.getOrDefault(false)
        }

        fun triggerGmailArchive(notificationKey: String): Boolean {
            val intent = gmailIntentsByKey[notificationKey]?.archiveIntent ?: return false
            return runCatching {
                intent.send()
                true
            }.getOrDefault(false)
        }

        fun dismissNotification(key: String) {
            val service = activeInstance
            if (service != null) {
                runCatching {
                    service.cancelNotification(key)
                }
            }
            // Optimistically remove immediately so UI feels responsive
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun refreshActiveNotifications() {
            activeInstance?.syncActiveNotifications()
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false

            val component = ComponentName(context, DashboardNotificationListener::class.java)
            val flattened = component.flattenToString()
            val flattenedShort = component.flattenToShortString()
            return enabledListeners.split(':').any { entry ->
                entry.equals(flattened, ignoreCase = true) ||
                    entry.equals(flattenedShort, ignoreCase = true) ||
                    entry.startsWith("${context.packageName}/")
            }
        }
    }
}
