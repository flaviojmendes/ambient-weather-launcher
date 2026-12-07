package com.ambient.weatherlauncher.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB: Int = 0xFF60CFFF.toInt()
private const val CALL_ACCENT_ARGB: Int = 0xFF22C55E.toInt()
private const val TIMER_ACCENT_ARGB: Int = 0xFFF59E0B.toInt()
private const val NAVIGATION_ACCENT_ARGB: Int = 0xFF38BDF8.toInt()
private const val DELIVERY_ACCENT_ARGB: Int = 0xFFFB7185.toInt()
private const val RIDE_ACCENT_ARGB: Int = 0xFF818CF8.toInt()

private const val PRIORITY_ONGOING_CALL = 100
private const val PRIORITY_TIMER = 90
private const val PRIORITY_NAVIGATION = 82
private const val PRIORITY_DELIVERY_RIDE = 76
private const val PRIORITY_MEDIA_PLAYING = 70
private const val PRIORITY_ONGOING_MEETING = 65
private const val PRIORITY_UPCOMING_MEETING = 55
private const val PRIORITY_MEDIA_PAUSED = 35

private const val UPCOMING_MEETING_WINDOW_MS = 15L * 60_000L

enum class LiveActivityKind {
    MEDIA_PLAYING,
    TIMER,
    DELIVERY_RIDE,
    NAVIGATION,
    ONGOING_CALL,
    ONGOING_MEETING
}

data class LiveMediaSessionState(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val accentColorArgb: Int,
    val hasArtwork: Boolean = false
) {
    val progressFraction: Float?
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

    val displaySubtitle: String
        get() = artist.ifBlank { appLabel }
}

data class LiveActivityItem(
    val id: String,
    val kind: LiveActivityKind,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val accentColorArgb: Int,
    val progress: Float? = null,
    val notificationKey: String? = null,
    val calendarEventId: Long? = null,
    val priority: Int = 0
)

private val CLOCK_TIME_REGEX = Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b""")
private val ETA_MINUTES_REGEX = Regex("""\b(\d{1,3})\s*(?:min(?:s|utes?|utos?)?|m)\b""", RegexOption.IGNORE_CASE)
private val ETA_HOURS_MIN_REGEX = Regex("""\b(\d{1,2})\s*h(?:\s*(\d{1,2})\s*m)?\b""", RegexOption.IGNORE_CASE)
private val DISTANCE_REGEX = Regex("""\b(\d+(?:[.,]\d+)?)\s*(?:km|mi|ft|m)\b""", RegexOption.IGNORE_CASE)
private val PERCENT_REGEX = Regex("""\b(\d{1,3})\s*%""")

private val DELIVERY_APP_TOKENS = listOf(
    "ubercab.eats", "uber eats", "ubereats",
    "ifood", "deliveroo", "doordash", "dd.doordash",
    "rappi", "glovo", "grubhub", "instacart",
    "justeat", "just eat", "postmates", "zedelivery", "zé delivery",
    "ze delivery", "aiqfome", "wolt", "foodpanda"
)

private val RIDE_APP_TOKENS = listOf(
    "com.ubercab", "uber", "taxis99", "99app", "99 ", " 99",
    "ee.mtakso", "bolt", "lyft", "cabify", "grabtaxi", "indriver", "indrive"
)

private val NAVIGATION_PACKAGES = listOf(
    "com.google.android.apps.maps",
    "com.waze",
    "com.here.app.maps",
    "com.tomtom",
    "net.osmand",
    "com.sygic",
    "com.mapfactor"
)

private val CLOCK_PACKAGES = listOf(
    "deskclock",
    "clockpackage",
    "alarmclock",
    "com.google.android.deskclock",
    "com.android.deskclock",
    "com.sec.android.app.clockpackage",
    "timer",
    "stopwatch",
    "pomodoro"
)

private val CALL_APP_TOKENS = listOf(
    "dialer", "telecom", "incallui", "phone",
    "whatsapp", "telegram", "teams", "zoom", "meet",
    "discord", "skype", "slack", "facetime", "signal", "viber"
)

fun extractLiveActivities(
    notifications: List<DashboardNotification>,
    calendarEvents: List<CalendarEventItem>,
    mediaSession: LiveMediaSessionState?,
    nowMillis: Long,
    pt: Boolean = false
): List<LiveActivityItem> {
    val items = mutableListOf<LiveActivityItem>()

    if (mediaSession != null && mediaSession.title.isNotBlank()) {
        val badge = when {
            mediaSession.isPlaying && mediaSession.durationMs > 0L ->
                formatMediaTimeMs(mediaSession.positionMs.coerceIn(0L, mediaSession.durationMs))
            mediaSession.isPlaying -> if (pt) "Tocando" else "Playing"
            else -> if (pt) "Pausado" else "Paused"
        }
        items += LiveActivityItem(
            id = "media:${mediaSession.packageName}",
            kind = LiveActivityKind.MEDIA_PLAYING,
            title = mediaSession.title,
            subtitle = mediaSession.displaySubtitle,
            badgeText = badge,
            accentColorArgb = ensureOpaqueArgb(mediaSession.accentColorArgb),
            progress = mediaSession.progressFraction,
            priority = if (mediaSession.isPlaying) PRIORITY_MEDIA_PLAYING else PRIORITY_MEDIA_PAUSED
        )
    }

    notifications.forEach { notif ->
        classifyNotificationAsLiveActivity(notif, pt)?.let { items += it }
    }

    calendarEvents.forEach { event ->
        extractCalendarLiveActivity(event, nowMillis, pt)?.let { items += it }
    }

    return items.sortedWith(
        compareByDescending<LiveActivityItem> { it.priority }
            .thenBy { it.kind.ordinal }
            .thenBy { it.id }
    )
}

private fun classifyNotificationAsLiveActivity(
    notif: DashboardNotification,
    pt: Boolean
): LiveActivityItem? {
    val pkg = notif.packageName.lowercase(Locale.ROOT)
    val app = notif.appName.lowercase(Locale.ROOT)
    val title = notif.title.trim()
    val text = notif.text.trim()
    val combined = "$title $text".lowercase(Locale.ROOT)
    val appAndPkg = "$pkg $app"

    // 1. Ongoing Call (highest priority; exclude missed calls)
    if (isOngoingCallNotification(appAndPkg, combined)) {
        val duration = CLOCK_TIME_REGEX.find(combined)?.value
        val badge = duration ?: if (pt) "Em chamada" else "On call"
        return LiveActivityItem(
            id = "call:${notif.key}",
            kind = LiveActivityKind.ONGOING_CALL,
            title = title.ifBlank { notif.appName },
            subtitle = text.ifBlank { notif.appName },
            badgeText = badge,
            accentColorArgb = CALL_ACCENT_ARGB,
            progress = null,
            notificationKey = notif.key,
            priority = PRIORITY_ONGOING_CALL
        )
    }

    // 2. Active Timer / Stopwatch / Chronometer
    if (isTimerNotification(appAndPkg, combined)) {
        val countdown = CLOCK_TIME_REGEX.find(combined)?.value
            ?: extractEtaBadge(combined)
            ?: if (pt) "Ativo" else "Running"
        return LiveActivityItem(
            id = "timer:${notif.key}",
            kind = LiveActivityKind.TIMER,
            title = title.ifBlank { if (pt) "Temporizador" else "Timer" },
            subtitle = text.ifBlank { notif.appName },
            badgeText = countdown,
            accentColorArgb = TIMER_ACCENT_ARGB,
            progress = extractExplicitPercent(combined),
            notificationKey = notif.key,
            priority = PRIORITY_TIMER
        )
    }

    // 3. Turn-by-turn Navigation (Maps / Waze)
    if (isNavigationNotification(pkg, app, combined)) {
        val badge = extractEtaBadge(combined)
            ?: DISTANCE_REGEX.find(combined)?.value
            ?: if (pt) "Navegando" else "Navigating"
        return LiveActivityItem(
            id = "nav:${notif.key}",
            kind = LiveActivityKind.NAVIGATION,
            title = title.ifBlank { notif.appName },
            subtitle = text.ifBlank { notif.appName },
            badgeText = badge,
            accentColorArgb = NAVIGATION_ACCENT_ARGB,
            progress = extractExplicitPercent(combined),
            notificationKey = notif.key,
            priority = PRIORITY_NAVIGATION
        )
    }

    // 4. Delivery & Ride-hailing (Uber, 99, Deliveroo, Uber Eats, iFood, DoorDash, Bolt, etc.)
    val deliveryRideMatch = matchDeliveryOrRideNotification(pkg, app, combined)
    if (deliveryRideMatch != DeliveryRideMatch.NONE) {
        val badge = extractEtaBadge(combined)
            ?: CLOCK_TIME_REGEX.find(combined)?.value
            ?: if (pt) "A caminho" else "Live"
        val progress = extractExplicitPercent(combined) ?: estimateDeliveryProgress(combined)
        val accent = if (deliveryRideMatch == DeliveryRideMatch.RIDE) RIDE_ACCENT_ARGB else DELIVERY_ACCENT_ARGB
        return LiveActivityItem(
            id = "delivery:${notif.key}",
            kind = LiveActivityKind.DELIVERY_RIDE,
            title = title.ifBlank { notif.appName },
            subtitle = text.ifBlank { notif.appName },
            badgeText = badge,
            accentColorArgb = accent,
            progress = progress,
            notificationKey = notif.key,
            priority = PRIORITY_DELIVERY_RIDE
        )
    }

    return null
}

private enum class DeliveryRideMatch { NONE, RIDE, DELIVERY }

private fun isOngoingCallNotification(appAndPkg: String, combined: String): Boolean {
    if (combined.contains("missed call") ||
        combined.contains("chamada perdida") ||
        combined.contains("ligação perdida") ||
        combined.contains("ligacao perdida") ||
        combined.contains("voicemail") ||
        combined.contains("correio de voz")
    ) {
        return false
    }
    val hasExplicitCallPhrase = combined.contains("ongoing call") ||
        combined.contains("call in progress") ||
        combined.contains("active call") ||
        combined.contains("tap to return to call") ||
        combined.contains("return to call") ||
        combined.contains("chamada em andamento") ||
        combined.contains("em chamada") ||
        combined.contains("em ligação") ||
        combined.contains("em ligacao") ||
        combined.contains("toque para voltar à chamada") ||
        combined.contains("toque para voltar a chamada") ||
        combined.contains("ligação em andamento") ||
        combined.contains("ligacao em andamento")
    if (hasExplicitCallPhrase) return true

    val isCallApp = CALL_APP_TOKENS.any { appAndPkg.contains(it) }
    if (!isCallApp) return false

    return combined.contains("voice call") ||
        combined.contains("video call") ||
        combined.contains("chamada de voz") ||
        combined.contains("chamada de vídeo") ||
        combined.contains("chamada de video") ||
        combined.contains("calling") ||
        combined.contains("ligando") ||
        combined.contains("dialing") ||
        combined.contains("discando") ||
        combined.contains("huddle")
}

private fun isTimerNotification(appAndPkg: String, combined: String): Boolean {
    val isClockApp = CLOCK_PACKAGES.any { appAndPkg.contains(it) }
    val hasTimerKeyword = combined.contains("timer") ||
        combined.contains("temporizador") ||
        combined.contains("cronômetro") ||
        combined.contains("cronometro") ||
        combined.contains("stopwatch") ||
        combined.contains("countdown") ||
        combined.contains("contagem regressiva") ||
        combined.contains("pomodoro")
    if (hasTimerKeyword) return true

    if (isClockApp) {
        val isUpcomingStaticAlarm = combined.contains("upcoming alarm") ||
            combined.contains("próximo alarme") ||
            combined.contains("proximo alarme")
        if (!isUpcomingStaticAlarm && (CLOCK_TIME_REGEX.containsMatchIn(combined) ||
                combined.contains("remaining") ||
                combined.contains("restante") ||
                combined.contains("snooz"))
        ) {
            return true
        }
    }
    return false
}

private fun isNavigationNotification(pkg: String, app: String, combined: String): Boolean {
    val isNavApp = NAVIGATION_PACKAGES.any { pkg.contains(it) } ||
        pkg.contains(".maps") ||
        pkg.contains("waze") ||
        app == "maps" ||
        app == "google maps" ||
        app == "waze"
    if (!isNavApp) return false

    // Ignore generic Maps review/promo notifications
    if (combined.contains("rate ") ||
        combined.contains("review ") ||
        combined.contains("avalie") ||
        combined.contains("timeline") ||
        combined.contains("your contributions")
    ) {
        return false
    }

    return ETA_MINUTES_REGEX.containsMatchIn(combined) ||
        ETA_HOURS_MIN_REGEX.containsMatchIn(combined) ||
        DISTANCE_REGEX.containsMatchIn(combined) ||
        combined.contains("turn ") ||
        combined.contains("vire ") ||
        combined.contains("head ") ||
        combined.contains("siga ") ||
        combined.contains("exit") ||
        combined.contains("saída") ||
        combined.contains("saida") ||
        combined.contains("eta") ||
        combined.contains("chegada") ||
        combined.contains("arriving") ||
        combined.contains("chegando") ||
        combined.contains("navigating") ||
        combined.contains("navegando") ||
        combined.contains("toward") ||
        combined.contains("em direção") ||
        combined.contains("em direcao") ||
        combined.contains("route") ||
        combined.contains("rota")
}

private fun matchDeliveryOrRideNotification(pkg: String, app: String, combined: String): DeliveryRideMatch {
    val appAndPkg = "$pkg $app"
    val isDeliveryApp = DELIVERY_APP_TOKENS.any { appAndPkg.contains(it) }
    val isRideApp = !isDeliveryApp && (
        RIDE_APP_TOKENS.any { token ->
            if (token.trim() == "99") {
                pkg.contains("taxis99") || pkg.contains("99app") || app == "99" || app.startsWith("99 ")
            } else {
                appAndPkg.contains(token)
            }
        }
    )

    val hasLiveStatusKeyword = ETA_MINUTES_REGEX.containsMatchIn(combined) ||
        combined.contains("eta") ||
        combined.contains("arriving") ||
        combined.contains("chegando") ||
        combined.contains("on the way") ||
        combined.contains("a caminho") ||
        combined.contains("preparing") ||
        combined.contains("preparando") ||
        combined.contains("picked up") ||
        combined.contains("retirado") ||
        combined.contains("driver") ||
        combined.contains("motorista") ||
        combined.contains("entregador") ||
        combined.contains("courier") ||
        combined.contains("rider") ||
        combined.contains("out for delivery") ||
        combined.contains("saiu para entrega") ||
        combined.contains("delivering") ||
        combined.contains("entregando") ||
        combined.contains("order") ||
        combined.contains("pedido") ||
        combined.contains("trip") ||
        combined.contains("viagem") ||
        combined.contains("corrida") ||
        combined.contains("ride") ||
        combined.contains("approaching") ||
        combined.contains("stops away") ||
        combined.contains("paradas")

    if (isDeliveryApp && hasLiveStatusKeyword) return DeliveryRideMatch.DELIVERY
    if (isRideApp && hasLiveStatusKeyword) return DeliveryRideMatch.RIDE

    // Generic delivery/ride status from any courier/store app (e.g. Amazon, Mercado Livre)
    val hasExplicitTrackingPhrase = combined.contains("out for delivery") ||
        combined.contains("saiu para entrega") ||
        combined.contains("arriving in ") ||
        combined.contains("chegando em ") ||
        combined.contains("order is on the way") ||
        combined.contains("pedido a caminho") ||
        combined.contains("driver is ") ||
        combined.contains("motorista está") ||
        combined.contains("motorista esta") ||
        combined.contains("stops away")
    if (hasExplicitTrackingPhrase) {
        return if (combined.contains("driver") || combined.contains("motorista")) {
            DeliveryRideMatch.RIDE
        } else {
            DeliveryRideMatch.DELIVERY
        }
    }

    return DeliveryRideMatch.NONE
}

private fun extractCalendarLiveActivity(
    event: CalendarEventItem,
    nowMillis: Long,
    pt: Boolean
): LiveActivityItem? {
    if (event.allDay || event.isMultiDaySpan || event.endMillis <= event.startMillis) return null
    val accent = ensureOpaqueArgb(event.calendarColor.toInt())

    // Ongoing meeting right now
    if (nowMillis in event.startMillis until event.endMillis) {
        val duration = (event.endMillis - event.startMillis).coerceAtLeast(60_000L).toFloat()
        val elapsed = (nowMillis - event.startMillis).coerceAtLeast(0L).toFloat()
        val progress = (elapsed / duration).coerceIn(0f, 1f)
        val remainingMin = (((event.endMillis - nowMillis) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
        val badge = if (pt) "${remainingMin}m rest." else "${remainingMin}m left"
        val subtitle = event.location.ifBlank {
            event.calendarDisplayName.ifBlank { if (pt) "Em andamento" else "In progress" }
        }
        return LiveActivityItem(
            id = "meeting:${event.id}:${event.startMillis}",
            kind = LiveActivityKind.ONGOING_MEETING,
            title = event.title.ifBlank { if (pt) "Reunião" else "Meeting" },
            subtitle = subtitle,
            badgeText = badge,
            accentColorArgb = accent,
            progress = progress,
            calendarEventId = event.id,
            priority = PRIORITY_ONGOING_MEETING
        )
    }

    // Starting soon (< 15 minutes)
    val untilMs = event.startMillis - nowMillis
    if (untilMs in 1L until UPCOMING_MEETING_WINDOW_MS) {
        val untilMin = ((untilMs + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
        val badge = if (pt) "Em ${untilMin}m" else "In ${untilMin}m"
        val subtitle = event.location.ifBlank {
            event.calendarDisplayName.ifBlank { if (pt) "Começa em breve" else "Starting soon" }
        }
        return LiveActivityItem(
            id = "meeting:${event.id}:${event.startMillis}",
            kind = LiveActivityKind.ONGOING_MEETING,
            title = event.title.ifBlank { if (pt) "Reunião" else "Meeting" },
            subtitle = subtitle,
            badgeText = badge,
            accentColorArgb = accent,
            progress = null,
            calendarEventId = event.id,
            priority = PRIORITY_UPCOMING_MEETING
        )
    }

    return null
}

private fun extractEtaBadge(text: String): String? {
    ETA_HOURS_MIN_REGEX.find(text)?.let { match ->
        val h = match.groupValues[1]
        val m = match.groupValues.getOrNull(2).orEmpty()
        return if (m.isNotEmpty()) "${h}h ${m}m" else "${h}h"
    }
    ETA_MINUTES_REGEX.find(text)?.let { match ->
        val mins = match.groupValues[1]
        return "$mins min"
    }
    return null
}

private fun extractExplicitPercent(text: String): Float? {
    val raw = PERCENT_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
    return (raw.coerceIn(0, 100)) / 100f
}

private fun estimateDeliveryProgress(combined: String): Float? {
    return when {
        combined.contains("arriving") || combined.contains("chegando") ||
            combined.contains("approaching") || combined.contains("1 min") ||
            combined.contains("2 min") -> 0.88f
        combined.contains("out for delivery") || combined.contains("saiu para entrega") ||
            combined.contains("on the way") || combined.contains("a caminho") ||
            combined.contains("picked up") || combined.contains("retirado") ||
            combined.contains("delivering") || combined.contains("entregando") -> 0.64f
        combined.contains("preparing") || combined.contains("preparando") ||
            combined.contains("confirmed") || combined.contains("confirmado") -> 0.30f
        else -> null
    }
}

fun formatMediaTimeMs(millis: Long): String {
    val totalSec = (millis.coerceAtLeast(0L) / 1_000L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.ROOT, "%d:%02d", mins, secs)
    }
}

/**
 * Extracts a vivid, legible accent ARGB color from sampled album-art pixels for Dynamic Island glow.
 * Pure Kotlin (no android.graphics.Color dependency) so it runs identically in JVM unit tests.
 */
fun extractVibrantColorArgb(pixels: IntArray): Int {
    if (pixels.isEmpty()) return DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB

    val bucketCount = 18 // 20-degree hue buckets
    val sumR = DoubleArray(bucketCount)
    val sumG = DoubleArray(bucketCount)
    val sumB = DoubleArray(bucketCount)
    val sumW = DoubleArray(bucketCount)

    val step = max(1, pixels.size / 1024)
    var index = 0
    while (index < pixels.size) {
        val pixel = pixels[index]
        index += step

        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue

        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF

        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f

        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC
        val value = maxC
        val saturation = if (maxC > 0f) delta / maxC else 0f

        // Skip near-grayscale, very dark, or washed-out highlights
        if (saturation < 0.22f || value < 0.20f || (value > 0.96f && saturation < 0.30f)) {
            continue
        }

        val hue = computeHueDegrees(rf, gf, bf, maxC, delta)
        val bucket = (((hue / 20f).toInt()) % bucketCount + bucketCount) % bucketCount
        val valueAffinity = (1f - abs(value - 0.68f)).coerceIn(0.15f, 1f)
        val weight = (saturation * saturation * valueAffinity).toDouble()

        sumR[bucket] += r * weight
        sumG[bucket] += g * weight
        sumB[bucket] += b * weight
        sumW[bucket] += weight
    }

    var bestBucket = -1
    var bestWeight = 0.0
    for (b in 0 until bucketCount) {
        if (sumW[b] > bestWeight) {
            bestWeight = sumW[b]
            bestBucket = b
        }
    }

    if (bestBucket < 0 || bestWeight <= 0.0) {
        return DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
    }

    val avgR = (sumR[bestBucket] / bestWeight).toFloat().coerceIn(0f, 255f) / 255f
    val avgG = (sumG[bestBucket] / bestWeight).toFloat().coerceIn(0f, 255f) / 255f
    val avgB = (sumB[bestBucket] / bestWeight).toFloat().coerceIn(0f, 255f) / 255f

    // Lift saturation & brightness slightly so the accent glows cleanly on dark glass surfaces
    val maxC = max(avgR, max(avgG, avgB))
    val minC = min(avgR, min(avgG, avgB))
    val delta = maxC - minC
    val hue = computeHueDegrees(avgR, avgG, avgB, maxC, delta)
    val sat = (if (maxC > 0f) delta / maxC else 0f).coerceIn(0.55f, 0.92f)
    val value = maxC.coerceIn(0.62f, 0.96f)

    return hsvToOpaqueArgb(hue, sat, value)
}

private fun computeHueDegrees(r: Float, g: Float, b: Float, maxC: Float, delta: Float): Float {
    if (delta <= 1e-5f) return 0f
    val raw = when (maxC) {
        r -> ((g - b) / delta) % 6f
        g -> ((b - r) / delta) + 2f
        else -> ((r - g) / delta) + 4f
    }
    val deg = raw * 60f
    return if (deg < 0f) deg + 360f else deg
}

private fun hsvToOpaqueArgb(hue: Float, sat: Float, value: Float): Int {
    val c = value * sat
    val hPrime = ((hue % 360f) + 360f) % 360f / 60f
    val x = c * (1f - abs(hPrime % 2f - 1f))
    val m = value - c

    val (rf, gf, bf) = when {
        hPrime < 1f -> Triple(c, x, 0f)
        hPrime < 2f -> Triple(x, c, 0f)
        hPrime < 3f -> Triple(0f, c, x)
        hPrime < 4f -> Triple(0f, x, c)
        hPrime < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
    val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
    val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private fun ensureOpaqueArgb(argb: Int): Int {
    return if (argb == 0) DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB else (0xFF shl 24) or (argb and 0x00FFFFFF)
}
