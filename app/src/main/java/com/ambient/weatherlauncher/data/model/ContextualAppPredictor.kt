package com.ambient.weatherlauncher.data.model

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import java.util.Calendar
import java.util.Locale
import kotlin.math.ln

data class PredictionContext(
    val hourOfDay: Int,
    val isWeekend: Boolean,
    val isAudioOutputConnected: Boolean,
    val isWifiConnected: Boolean,
    val isCharging: Boolean = false
)

data class PredictedAppSuggestion(
    val app: LaunchableApp,
    val score: Float,
    val reasonEn: String,
    val reasonPtBr: String
) {
    fun reason(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) reasonPtBr else reasonEn
}

private val PRIMARY_AUDIO_TOKENS = listOf(
    "spotify",
    "ytmusic",
    "youtube.music",
    "youtube music",
    "music",
    "podcast",
    "audible",
    "soundcloud",
    "deezer",
    "tidal",
    "pandora",
    "bandcamp",
    "pocketcasts",
    "castbox",
    "overcast",
    "shazam",
    "audiobook",
    "radio",
    "tunein",
    "plexamp",
    "poweramp",
    "musicolet",
    "apple.android.music"
)

private val SECONDARY_AUDIO_MEDIA_TOKENS = listOf(
    "youtube",
    "twitch",
    "vlc",
    "netflix",
    "plex"
)

private val CAMERA_GALLERY_EXCLUDE_TOKENS = listOf(
    "camera",
    "gallery",
    "photos",
    "scanner"
)

private val MORNING_CORE_TOKENS = listOf(
    "weather",
    "news",
    "feedly",
    "flipboard",
    "nytimes",
    "bbc",
    "g1",
    "uol",
    "maps",
    "waze",
    "uber",
    "transit",
    "moovit",
    "clock",
    "alarm",
    "strava",
    "fitness",
    "health"
)

private val MORNING_COMM_TOKENS = listOf(
    "calendar",
    "gmail",
    "outlook",
    "mail",
    "agenda"
)

private val WORKDAY_TOKENS = listOf(
    "slack",
    "teams",
    "zoom",
    "meet",
    "gmail",
    "outlook",
    "mail",
    "calendar",
    "docs",
    "sheets",
    "slides",
    "drive",
    "notes",
    "keep",
    "notion",
    "obsidian",
    "todo",
    "ticktick",
    "trello",
    "asana",
    "jira",
    "linear",
    "office",
    "word",
    "excel",
    "powerpoint",
    "onedrive",
    "dropbox",
    "github",
    "gitlab",
    "figma",
    "chatgpt",
    "claude",
    "gemini",
    "linkedin",
    "authenticator"
)

private val EVENING_TOKENS = listOf(
    "youtube",
    "netflix",
    "disney",
    "primevideo",
    "amazon.avod",
    "hbo",
    "hulu",
    "twitch",
    "crunchyroll",
    "plex",
    "stremio",
    "kindle",
    "kobo",
    "audible",
    "goodreads",
    "books",
    "reader",
    "pocket",
    "instagram",
    "tiktok",
    "twitter",
    "x.android",
    "threads",
    "reddit",
    "discord",
    "whatsapp",
    "telegram",
    "spotify",
    "steam",
    "chess"
)

private val ON_THE_GO_TOKENS = listOf(
    "maps",
    "waze",
    "uber",
    "transit",
    "moovit",
    "spotify",
    "podcast",
    "audible",
    "whatsapp"
)

private fun matchesAnyToken(haystack: String, tokens: List<String>): Boolean =
    tokens.any { token -> haystack.contains(token) }

private data class ContextualSignal(
    val boost: Float,
    val reasonEn: String,
    val reasonPtBr: String
)

/**
 * Pure on-device contextual app predictor combining [AppUsageStat] recency/launch frequency
 * with real-time device context (audio output, time of day, workday vs weekend, connectivity, charging).
 */
fun predictContextualApps(
    apps: List<LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    context: PredictionContext,
    pinnedFavorites: Set<String> = emptySet(),
    maxCount: Int = 5
): List<PredictedAppSuggestion> {
    if (maxCount <= 0 || apps.isEmpty()) return emptyList()

    val uniqueApps = apps
        .distinctBy { it.stableKey }
        .distinctBy { it.packageName }

    if (uniqueApps.isEmpty()) return emptyList()

    val statByKey: Map<String, AppUsageStat> = uniqueApps.associate { app ->
        val stat = usageStats[app.stableKey] ?: usageStats[app.packageName] ?: AppUsageStat()
        app.stableKey to stat
    }

    val maxLastLaunchedMillis = statByKey.values.maxOfOrNull { it.lastLaunchedMillis } ?: 0L
    val launchedOrdered = uniqueApps
        .mapNotNull { app ->
            val ts = statByKey[app.stableKey]?.lastLaunchedMillis ?: 0L
            if (ts > 0L) app.stableKey to ts else null
        }
        .sortedBy { it.second }
    val recencyRankByKey: Map<String, Float> = if (launchedOrdered.isEmpty()) {
        emptyMap()
    } else {
        val denom = launchedOrdered.size.toFloat()
        launchedOrdered.mapIndexed { idx, (key, _) ->
            key to ((idx + 1).toFloat() / denom)
        }.toMap()
    }

    val safeHour = ((context.hourOfDay % 24) + 24) % 24
    val isWorkdayWindow = !context.isWeekend && safeHour in 9..17
    val isMorningWindow = safeHour in 6..10
    val isEveningWindow = safeHour in 19..23 || safeHour in 0..3

    val scored = uniqueApps.map { app ->
        val stat = statByKey[app.stableKey] ?: AppUsageStat()
        val haystack = "${app.packageName} ${app.label}".lowercase(Locale.ROOT)
        val isCameraOrGallery = matchesAnyToken(haystack, CAMERA_GALLERY_EXCLUDE_TOKENS)

        // 1. Base usage score (frequency + recency decay + recency rank)
        val frequencyScore = if (stat.launchCount > 0) {
            (ln(1.0 + stat.launchCount.toDouble()).toFloat() * 8.5f).coerceAtMost(36f)
        } else {
            0f
        }
        val recencyScore = if (stat.lastLaunchedMillis > 0L && maxLastLaunchedMillis > 0L) {
            val ageMillis = (maxLastLaunchedMillis - stat.lastLaunchedMillis).coerceAtLeast(0L)
            val fourHoursMillis = 14_400_000.0
            val decay = (1.0 / (1.0 + ageMillis / fourHoursMillis)).toFloat()
            val rankBonus = (recencyRankByKey[app.stableKey] ?: 0f) * 6f
            decay * 14f + rankBonus
        } else {
            0f
        }

        // 2. Gentle pinned-favorite affinity tie-breaker
        val isPinned = app.stableKey in pinnedFavorites || app.packageName in pinnedFavorites
        val pinnedBoost = if (isPinned) 4f else 0f

        // 3. Contextual boosts
        val signals = mutableListOf<ContextualSignal>()

        if (context.isAudioOutputConnected && !isCameraOrGallery) {
            when {
                matchesAnyToken(haystack, PRIMARY_AUDIO_TOKENS) -> {
                    signals += ContextualSignal(46f, "Audio", "Áudio")
                }
                matchesAnyToken(haystack, SECONDARY_AUDIO_MEDIA_TOKENS) -> {
                    signals += ContextualSignal(22f, "Audio", "Áudio")
                }
                app.category == AppCategory.MEDIA -> {
                    signals += ContextualSignal(14f, "Audio", "Áudio")
                }
            }
        }

        if (isWorkdayWindow) {
            when {
                matchesAnyToken(haystack, WORKDAY_TOKENS) -> {
                    signals += ContextualSignal(36f, "Workday", "Trabalho")
                }
                app.category == AppCategory.PRODUCTIVITY -> {
                    signals += ContextualSignal(24f, "Workday", "Trabalho")
                }
            }
        }

        if (isMorningWindow) {
            val isMorningCore = matchesAnyToken(haystack, MORNING_CORE_TOKENS)
            val isMorningComm = matchesAnyToken(haystack, MORNING_COMM_TOKENS)
            when {
                isMorningCore -> {
                    signals += ContextualSignal(
                        boost = if (isWorkdayWindow) 28f else 34f,
                        reasonEn = "Morning",
                        reasonPtBr = "Manhã"
                    )
                }
                isMorningComm && !isWorkdayWindow -> {
                    signals += ContextualSignal(32f, "Morning", "Manhã")
                }
            }
        }

        if (isEveningWindow && !isCameraOrGallery) {
            when {
                matchesAnyToken(haystack, EVENING_TOKENS) -> {
                    signals += ContextualSignal(36f, "Evening", "Noite")
                }
                app.category == AppCategory.MEDIA || app.category == AppCategory.GAMES -> {
                    signals += ContextualSignal(22f, "Evening", "Noite")
                }
            }
        }

        if (!context.isWifiConnected && matchesAnyToken(haystack, ON_THE_GO_TOKENS)) {
            signals += ContextualSignal(9f, "On the go", "Na rua")
        }

        if (context.isCharging && !isCameraOrGallery &&
            (matchesAnyToken(haystack, EVENING_TOKENS) || app.category == AppCategory.GAMES)
        ) {
            signals += ContextualSignal(5f, "Charging", "Carregando")
        }

        val totalContextBoost = signals.sumOf { it.boost.toDouble() }.toFloat()
        val totalScore = frequencyScore + recencyScore + pinnedBoost + totalContextBoost

        val topSignal = signals.maxByOrNull { it.boost }
        val (reasonEn, reasonPtBr) = when {
            topSignal != null -> topSignal.reasonEn to topSignal.reasonPtBr
            stat.lastLaunchedMillis > 0L && recencyScore >= frequencyScore -> "Recent" to "Recente"
            stat.launchCount > 0 -> "Frequent" to "Frequente"
            isPinned -> "Favorite" to "Favorito"
            else -> "Suggested" to "Sugerido"
        }

        ScoredPrediction(
            suggestion = PredictedAppSuggestion(
                app = app,
                score = totalScore,
                reasonEn = reasonEn,
                reasonPtBr = reasonPtBr
            ),
            lastLaunchedMillis = stat.lastLaunchedMillis,
            launchCount = stat.launchCount
        )
    }

    return scored
        .sortedWith(
            compareByDescending<ScoredPrediction> { it.suggestion.score }
                .thenByDescending { it.lastLaunchedMillis }
                .thenByDescending { it.launchCount }
                .thenBy { it.suggestion.app.label.lowercase(Locale.ROOT) }
        )
        .take(maxCount)
        .map { it.suggestion }
}

private data class ScoredPrediction(
    val suggestion: PredictedAppSuggestion,
    val lastLaunchedMillis: Long,
    val launchCount: Int
)

/**
 * Safely reads current local time, audio output device connection (wired/Bluetooth/USB/BLE),
 * Wi-Fi transport state, and charging state with zero extra permissions required.
 */
fun readCurrentPredictionContext(
    context: Context,
    nowMillis: Long = System.currentTimeMillis()
): PredictionContext {
    val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val hourOfDay = calendar.get(Calendar.HOUR_OF_DAY)
    val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
    val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

    val isAudioOutputConnected = runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outputs = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        outputs.any { device -> isExternalAudioOutputType(device.type) }
    }.getOrDefault(false)

    val isWifiConnected = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork ?: return@runCatching false
        val capabilities = cm.getNetworkCapabilities(network) ?: return@runCatching false
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    val isCharging = runCatching {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent == null) {
            false
        } else {
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL ||
                plugged > 0
        }
    }.getOrDefault(false)

    return PredictionContext(
        hourOfDay = hourOfDay,
        isWeekend = isWeekend,
        isAudioOutputConnected = isAudioOutputConnected,
        isWifiConnected = isWifiConnected,
        isCharging = isCharging
    )
}

private fun isExternalAudioOutputType(deviceType: Int): Boolean {
    if (deviceType == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
        deviceType == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
        deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
        deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
        deviceType == AudioDeviceInfo.TYPE_USB_HEADSET ||
        deviceType == AudioDeviceInfo.TYPE_USB_DEVICE
    ) {
        return true
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        deviceType == AudioDeviceInfo.TYPE_HEARING_AID
    ) {
        return true
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (deviceType == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            deviceType == AudioDeviceInfo.TYPE_BLE_SPEAKER)
    ) {
        return true
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        deviceType == AudioDeviceInfo.TYPE_BLE_BROADCAST
    ) {
        return true
    }
    return false
}

private fun reasonIconFor(reasonEn: String): ImageVector = when (reasonEn) {
    "Audio" -> Icons.Rounded.Headphones
    "Morning" -> Icons.Rounded.WbSunny
    "Workday" -> Icons.Rounded.Work
    "Evening" -> Icons.Rounded.NightsStay
    "Charging" -> Icons.Rounded.Bolt
    "On the go" -> Icons.Rounded.Explore
    "Recent", "Frequent" -> Icons.Rounded.History
    else -> Icons.Rounded.AutoAwesome
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContextualPredictionStrip(
    suggestions: List<PredictedAppSuggestion>,
    onLaunchApp: (LaunchableApp) -> Unit,
    onLongPressApp: (LaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return

    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val spec = AmbientColors.currentSpec
    val containerShape = RoundedCornerShape(spec.cardCornerRadiusDp.coerceIn(12, 22).dp)
    val topSuggestion = suggestions.first()
    val topReasonLabel = topSuggestion.reason(locale)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = containerShape,
                tintColor = spec.glassCardBg,
                surfaceAlpha = 0.42f,
                borderWidth = spec.borderStrokeDp.dp,
                highlightIntensity = 0.72f,
                accentRim = spec.accentPrimary
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = spec.accentPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (pt) "Sugeridos para agora" else "Suggested for now",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = spec.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(spec.accentPrimary.copy(alpha = 0.14f))
                    .border(0.6.dp, spec.accentPrimary.copy(alpha = 0.32f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = reasonIconFor(topSuggestion.reasonEn),
                    contentDescription = null,
                    tint = spec.accentPrimary,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = topReasonLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    ),
                    color = spec.accentPrimary,
                    maxLines = 1
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = suggestions,
                key = { it.app.stableKey }
            ) { suggestion ->
                ContextualPredictedAppTile(
                    suggestion = suggestion,
                    locale = locale,
                    onLaunch = { onLaunchApp(suggestion.app) },
                    onLongPress = { onLongPressApp(suggestion.app) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContextualPredictedAppTile(
    suggestion: PredictedAppSuggestion,
    locale: Locale,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit
) {
    val spec = AmbientColors.currentSpec
    val iconBitmap = rememberAppIconBitmap(suggestion.app)
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(spec.iconCornerRadiusDp.coerceIn(10, 18).dp)
    val iconShape = RoundedCornerShape(spec.iconCornerRadiusDp.coerceIn(8, 16).dp)

    Column(
        modifier = Modifier
            .width(68.dp)
            .tactilePressScale(
                interactionSource = interactionSource,
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE
            )
            .clip(tileShape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(0.6.dp, spec.glassBorder, tileShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onLaunch()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(iconShape)
                .background(spec.surfaceSlate.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = suggestion.app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(38.dp)
                )
            } else {
                Text(
                    text = suggestion.app.label.take(1).uppercase(locale),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = spec.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = suggestion.app.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 10.5.sp
            ),
            color = spec.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(1.dp))

        Text(
            text = suggestion.reason(locale),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Normal
            ),
            color = spec.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
