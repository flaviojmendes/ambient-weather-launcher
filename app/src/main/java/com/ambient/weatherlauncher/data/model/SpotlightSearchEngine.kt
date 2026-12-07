package com.ambient.weatherlauncher.data.model

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.E
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed interface SpotlightActionPayload {
    data class SetTimer(
        val durationSeconds: Int,
        val label: String = ""
    ) : SpotlightActionPayload

    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String = ""
    ) : SpotlightActionPayload

    data class CreateCalendarEvent(
        val title: String,
        val startMillis: Long,
        val endMillis: Long
    ) : SpotlightActionPayload

    data class CopyValue(
        val copyText: String,
        val detail: String = ""
    ) : SpotlightActionPayload
}

sealed interface SpotlightResult {
    val score: Int

    data class QuickAction(
        val id: String,
        val title: String,
        val subtitle: String,
        val badge: String,
        val payload: SpotlightActionPayload,
        override val score: Int = 1000
    ) : SpotlightResult

    data class AppResult(
        val app: LaunchableApp,
        override val score: Int
    ) : SpotlightResult

    data class CalendarResult(
        val event: CalendarEventItem,
        override val score: Int
    ) : SpotlightResult

    data class GmailResult(
        val message: GmailMessageItem,
        override val score: Int
    ) : SpotlightResult

    data class DownloadResult(
        val item: RecentDownloadItem,
        override val score: Int
    ) : SpotlightResult

    data class WebSearchAction(
        val query: String,
        override val score: Int = 1
    ) : SpotlightResult
}

fun evaluateSpotlightQuery(
    query: String,
    apps: List<LaunchableApp>,
    calendarEvents: List<CalendarEventItem>,
    gmailMessages: List<GmailMessageItem>,
    downloads: List<RecentDownloadItem>,
    nowMillis: Long,
    pt: Boolean = false,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<SpotlightResult> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()

    val results = ArrayList<SpotlightResult>(24)

    // 1. On-device micro-actions (timer, alarm, conversion, math, quick calendar event)
    val quickAction = SpotlightQuickActionParser.parse(
        rawQuery = trimmed,
        nowMillis = nowMillis,
        pt = pt,
        zoneId = zoneId
    )
    if (quickAction != null) {
        results += quickAction
    }

    val normalizedQuery = foldSearchText(trimmed)
    val queryTokens = normalizedQuery.split(' ').filter { it.isNotBlank() }

    // 2. Installed apps
    if (normalizedQuery.isNotEmpty()) {
        val rankedApps = apps.asSequence()
            .mapNotNull { app ->
                val score = scoreAppMatch(app, normalizedQuery, queryTokens)
                if (score > 0) SpotlightResult.AppResult(app = app, score = score) else null
            }
            .sortedWith(
                compareByDescending<SpotlightResult.AppResult> { it.score }
                    .thenBy { it.app.label.lowercase(Locale.ROOT) }
            )
            .take(8)
            .toList()
        results += rankedApps

        // 3. Calendar events
        val rankedCalendar = calendarEvents.asSequence()
            .mapNotNull { event ->
                val score = scoreCalendarMatch(event, normalizedQuery, queryTokens, nowMillis)
                if (score > 0) SpotlightResult.CalendarResult(event = event, score = score) else null
            }
            .sortedWith(
                compareByDescending<SpotlightResult.CalendarResult> { it.score }
                    .thenBy { abs(it.event.startMillis - nowMillis) }
            )
            .take(6)
            .toList()
        results += rankedCalendar

        // 4. Gmail messages
        val rankedGmail = gmailMessages.asSequence()
            .filter { !it.isArchivedLocally }
            .mapNotNull { message ->
                val score = scoreGmailMatch(message, normalizedQuery, queryTokens)
                if (score > 0) SpotlightResult.GmailResult(message = message, score = score) else null
            }
            .sortedWith(
                compareByDescending<SpotlightResult.GmailResult> { it.score }
                    .thenByDescending { it.message.timestampMillis }
            )
            .take(6)
            .toList()
        results += rankedGmail

        // 5. Recent downloads
        val rankedDownloads = downloads.asSequence()
            .mapNotNull { item ->
                val score = scoreDownloadMatch(item, normalizedQuery, queryTokens)
                if (score > 0) SpotlightResult.DownloadResult(item = item, score = score) else null
            }
            .sortedWith(
                compareByDescending<SpotlightResult.DownloadResult> { it.score }
                    .thenByDescending { it.item.lastModifiedMillis }
            )
            .take(5)
            .toList()
        results += rankedDownloads
    }

    // 6. Always offer web search as final fallback action
    results += SpotlightResult.WebSearchAction(query = trimmed, score = 1)

    return results.sortedWith(
        compareByDescending<SpotlightResult> { it.score }
            .thenBy { resultTypePriority(it) }
    )
}

private fun resultTypePriority(result: SpotlightResult): Int = when (result) {
    is SpotlightResult.QuickAction -> 0
    is SpotlightResult.AppResult -> 1
    is SpotlightResult.CalendarResult -> 2
    is SpotlightResult.GmailResult -> 3
    is SpotlightResult.DownloadResult -> 4
    is SpotlightResult.WebSearchAction -> 5
}

// ============================================================================
// Search Text Folding & Cross-Source Scoring
// ============================================================================

private val COMBINING_MARKS_REGEX = Regex("\\p{Mn}+")
private val MULTI_SPACE_REGEX = Regex("\\s+")

internal fun foldSearchText(raw: String): String {
    if (raw.isBlank()) return ""
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
    val stripped = COMBINING_MARKS_REGEX.replace(decomposed, "")
    return MULTI_SPACE_REGEX.replace(stripped.trim().lowercase(Locale.ROOT), " ")
}

private fun scoreTextMatch(
    targetRaw: String,
    query: String,
    tokens: List<String>,
    exactScore: Int,
    prefixScore: Int,
    wordPrefixScore: Int,
    substringScore: Int,
    multiTokenScore: Int
): Int {
    val target = foldSearchText(targetRaw)
    if (target.isEmpty()) return 0
    if (target == query) return exactScore
    if (target.startsWith(query)) {
        val brevityBonus = (20 - (target.length - query.length).coerceIn(0, 20))
        return prefixScore + brevityBonus
    }
    val words = target.split(Regex("[\\s._\\-/]+")).filter { it.isNotBlank() }
    if (words.any { it.startsWith(query) }) return wordPrefixScore
    if (target.contains(query)) return substringScore
    if (tokens.size > 1 && tokens.all { token -> target.contains(token) }) {
        return multiTokenScore
    }
    return 0
}

private fun isAcronymOrSubsequence(labelFolded: String, query: String): Boolean {
    if (query.length < 2 || query.length > 8 || query.contains(' ')) return false
    val words = labelFolded.split(Regex("[\\s._\\-]+")).filter { it.isNotBlank() }
    if (words.size >= query.length) {
        val acronym = words.joinToString("") { it.first().toString() }
        if (acronym.startsWith(query)) return true
    }
    var qi = 0
    var wordBoundaryHits = 0
    for (i in labelFolded.indices) {
        if (labelFolded[i] == query[qi]) {
            if (i == 0 || !labelFolded[i - 1].isLetterOrDigit()) {
                wordBoundaryHits++
            }
            qi++
            if (qi == query.length) {
                return wordBoundaryHits >= 1 && (query.length >= 3 || wordBoundaryHits >= 2)
            }
        }
    }
    return false
}

private fun scoreAppMatch(app: LaunchableApp, query: String, tokens: List<String>): Int {
    val labelScore = scoreTextMatch(
        targetRaw = app.label,
        query = query,
        tokens = tokens,
        exactScore = 950,
        prefixScore = 820,
        wordPrefixScore = 740,
        substringScore = 620,
        multiTokenScore = 680
    )
    if (labelScore > 0) return labelScore

    val foldedLabel = foldSearchText(app.label)
    if (isAcronymOrSubsequence(foldedLabel, query)) {
        return 500
    }

    val pkgFolded = foldSearchText(app.packageName)
    if (pkgFolded.contains(query)) {
        return 420
    }
    val categoryEn = foldSearchText(app.category.labelEn)
    val categoryPt = foldSearchText(app.category.labelPtBr)
    if (query.length >= 3 && (categoryEn.contains(query) || categoryPt.contains(query))) {
        return 360
    }
    return 0
}

private fun scoreCalendarMatch(
    event: CalendarEventItem,
    query: String,
    tokens: List<String>,
    nowMillis: Long
): Int {
    val titleScore = scoreTextMatch(
        targetRaw = event.title,
        query = query,
        tokens = tokens,
        exactScore = 840,
        prefixScore = 750,
        wordPrefixScore = 680,
        substringScore = 600,
        multiTokenScore = 630
    )
    val metaScore = maxOf(
        scoreTextMatch(event.location, query, tokens, 540, 520, 500, 480, 470),
        scoreTextMatch(event.description, query, tokens, 500, 490, 470, 450, 440),
        scoreTextMatch(event.calendarDisplayName, query, tokens, 480, 460, 440, 420, 410)
    )
    val base = maxOf(titleScore, metaScore)
    if (base == 0) return 0
    val upcomingBoost = if (!event.isPast(nowMillis)) 45 else 0
    val ongoingBoost = if (event.isHappeningNow(nowMillis)) 30 else 0
    return base + upcomingBoost + ongoingBoost
}

private fun scoreGmailMatch(
    message: GmailMessageItem,
    query: String,
    tokens: List<String>
): Int {
    val subjectScore = scoreTextMatch(
        targetRaw = message.subject,
        query = query,
        tokens = tokens,
        exactScore = 810,
        prefixScore = 730,
        wordPrefixScore = 690,
        substringScore = 620,
        multiTokenScore = 640
    )
    val senderScore = maxOf(
        scoreTextMatch(message.senderName, query, tokens, 790, 720, 680, 590, 610),
        scoreTextMatch(message.senderEmail, query, tokens, 700, 640, 600, 550, 560)
    )
    val bodyScore = maxOf(
        scoreTextMatch(message.snippet, query, tokens, 540, 510, 490, 470, 460),
        scoreTextMatch(message.bodyPreview, query, tokens, 520, 490, 470, 450, 440),
        scoreTextMatch(message.accountEmail, query, tokens, 450, 430, 410, 390, 380)
    )
    val base = maxOf(subjectScore, senderScore, bodyScore)
    if (base == 0) return 0
    val unreadBoost = if (message.isUnread) 30 else 0
    val starBoost = if (message.isStarred) 20 else 0
    return base + unreadBoost + starBoost
}

private fun scoreDownloadMatch(
    item: RecentDownloadItem,
    query: String,
    tokens: List<String>
): Int {
    val nameScore = scoreTextMatch(
        targetRaw = item.displayName,
        query = query,
        tokens = tokens,
        exactScore = 780,
        prefixScore = 700,
        wordPrefixScore = 620,
        substringScore = 560,
        multiTokenScore = 590
    )
    if (nameScore > 0) return nameScore

    val kindFolded = foldSearchText(item.kind.name)
    val mimeFolded = foldSearchText(item.mimeType)
    if (query.length >= 2 && (kindFolded == query || mimeFolded.contains(query))) {
        return 490
    }
    return 0
}

// ============================================================================
// On-Device Quick Action Parsers (Timer, Alarm, Conversion, Math, Calendar)
// ============================================================================

internal object SpotlightQuickActionParser {

    fun parse(
        rawQuery: String,
        nowMillis: Long,
        pt: Boolean,
        zoneId: ZoneId
    ): SpotlightResult.QuickAction? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return null

        parseTimer(trimmed, pt)?.let { return it }
        parseAlarm(trimmed, pt)?.let { return it }
        parseConversion(trimmed, pt)?.let { return it }
        parseMathExpression(trimmed, pt)?.let { return it }
        parseCalendarEvent(trimmed, nowMillis, pt, zoneId)?.let { return it }

        return null
    }

    // ---- 1. Timer ----
    private val TIMER_PREFIX_REGEX = Regex(
        "^(?:timer|temporizador|cronometro|countdown|contagem)(?:\\s+(?:de|for|of))?\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val DURATION_PART_REGEX = Regex(
        "(\\d+(?:[.,]\\d+)?)\\s*(hours?|hrs?|horas?|h|minutes?|mins?|minutos?|min|m|seconds?|secs?|segundos?|seg|s)\\b",
        RegexOption.IGNORE_CASE
    )
    private val BARE_NUMBER_REGEX = Regex("^(\\d+)(?:\\s+(.*))?$")

    private fun parseTimer(rawQuery: String, pt: Boolean): SpotlightResult.QuickAction? {
        val folded = foldSearchText(rawQuery)
        val match = TIMER_PREFIX_REGEX.matchEntire(folded) ?: return null
        val remainder = match.groupValues[1].trim()
        if (remainder.isEmpty()) return null

        val durationMatches = DURATION_PART_REGEX.findAll(remainder).toList()
        var totalSeconds = 0.0
        val labelSource: String
        if (durationMatches.isNotEmpty()) {
            durationMatches.forEach { m ->
                val value = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@forEach
                val unit = m.groupValues[2].lowercase(Locale.ROOT)
                totalSeconds += when {
                    unit.startsWith("h") -> value * 3600.0
                    unit.startsWith("m") -> value * 60.0
                    else -> value
                }
            }
            val afterLast = remainder.substring(durationMatches.last().range.last + 1).trim()
            labelSource = afterLast.replace(Regex("^(?:for|para|de)\\s+", RegexOption.IGNORE_CASE), "").trim()
        } else {
            val bare = BARE_NUMBER_REGEX.matchEntire(remainder) ?: return null
            val minutes = bare.groupValues[1].toIntOrNull() ?: return null
            if (minutes <= 0) return null
            totalSeconds = minutes * 60.0
            labelSource = bare.groupValues[2]
                .replace(Regex("^(?:for|para|de)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
        }

        val clampedSeconds = totalSeconds.roundToInt().coerceIn(0, 86_400)
        if (clampedSeconds <= 0) return null

        val formattedDuration = formatTimerDuration(clampedSeconds)
        val cleanLabel = labelSource.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        val title = if (pt) {
            "Iniciar timer de $formattedDuration"
        } else {
            "Start $formattedDuration timer"
        }
        val subtitle = when {
            cleanLabel.isNotBlank() && pt -> "Rótulo: $cleanLabel · Relógio"
            cleanLabel.isNotBlank() -> "Label: $cleanLabel · Clock"
            pt -> "Abre o temporizador do Relógio"
            else -> "Starts Clock timer"
        }
        return SpotlightResult.QuickAction(
            id = "action_timer_${clampedSeconds}_$cleanLabel",
            title = title,
            subtitle = subtitle,
            badge = if (pt) "TIMER" else "TIMER",
            payload = SpotlightActionPayload.SetTimer(
                durationSeconds = clampedSeconds,
                label = cleanLabel
            ),
            score = 1000
        )
    }

    private fun formatTimerDuration(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return buildString {
            if (h > 0) append("${h}h")
            if (m > 0) {
                if (isNotEmpty()) append(' ')
                append("${m}m")
            }
            if (s > 0 || isEmpty()) {
                if (isNotEmpty()) append(' ')
                append("${s}s")
            }
        }
    }

    // ---- 2. Alarm ----
    private val ALARM_PREFIX_REGEX = Regex(
        "^(?:alarm|alarme|despertador|wake(?:\\s+up)?|acordar)(?:\\s+(?:at|for|as|para))?\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val ALARM_TIME_REGEX = Regex(
        "^(\\d{1,2})(?:(?::|h)(\\d{1,2})?|\\s*(am|pm))(?:\\s*(am|pm))?(?:\\s+(.*))?$",
        RegexOption.IGNORE_CASE
    )

    private fun parseAlarm(rawQuery: String, pt: Boolean): SpotlightResult.QuickAction? {
        val folded = foldSearchText(rawQuery)
        val match = ALARM_PREFIX_REGEX.matchEntire(folded) ?: return null
        val remainder = match.groupValues[1].trim()
        val timeMatch = ALARM_TIME_REGEX.matchEntire(remainder) ?: return null

        val rawHour = timeMatch.groupValues[1].toIntOrNull() ?: return null
        val rawMinute = timeMatch.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        val meridiem = (timeMatch.groupValues[3].ifEmpty { timeMatch.groupValues[4] }).lowercase(Locale.ROOT)
        val label = timeMatch.groupValues[5]
            .replace(Regex("^(?:for|para|de)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

        val resolvedHour = resolveHour(rawHour, meridiem) ?: return null
        if (rawMinute !in 0..59) return null

        val formattedTime = String.format(Locale.US, "%02d:%02d", resolvedHour, rawMinute)
        val title = if (pt) "Definir alarme para $formattedTime" else "Set alarm for $formattedTime"
        val subtitle = when {
            label.isNotBlank() && pt -> "Rótulo: $label · Relógio"
            label.isNotBlank() -> "Label: $label · Clock"
            pt -> "Abre o alarme no Relógio"
            else -> "Sets Clock alarm"
        }
        return SpotlightResult.QuickAction(
            id = "action_alarm_${resolvedHour}_${rawMinute}_$label",
            title = title,
            subtitle = subtitle,
            badge = if (pt) "ALARME" else "ALARM",
            payload = SpotlightActionPayload.SetAlarm(
                hour = resolvedHour,
                minute = rawMinute,
                label = label
            ),
            score = 1000
        )
    }

    private fun resolveHour(rawHour: Int, meridiem: String): Int? {
        return when (meridiem) {
            "am" -> when (rawHour) {
                12 -> 0
                in 1..11 -> rawHour
                else -> null
            }
            "pm" -> when (rawHour) {
                12 -> 12
                in 1..11 -> rawHour + 12
                else -> null
            }
            else -> if (rawHour in 0..23) rawHour else null
        }
    }

    // ---- 3. Unit & Currency Conversion ----
    private val CONVERSION_REGEX = Regex(
        "^([+-]?(?:\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?|\\d+(?:[.,]\\d+)?))\\s*([a-zA-Z°$€£¥/²]+)\\s+(?:in|to|as|em|para|->|=)\\s+([a-zA-Z°$€£¥/²]+)$",
        RegexOption.IGNORE_CASE
    )

    private enum class UnitDimension {
        LENGTH,
        MASS,
        VOLUME,
        SPEED,
        DATA,
        AREA,
        TEMPERATURE,
        CURRENCY
    }

    private data class UnitSpec(
        val canonicalSymbol: String,
        val dimension: UnitDimension,
        val toBaseFactor: Double // unused for temperature
    )

    private val UNIT_TABLE: Map<String, UnitSpec> = buildMap {
        fun register(symbol: String, dim: UnitDimension, factor: Double, vararg aliases: String) {
            val spec = UnitSpec(symbol, dim, factor)
            put(symbol.lowercase(Locale.ROOT), spec)
            aliases.forEach { put(it.lowercase(Locale.ROOT), spec) }
        }

        // Length (base: meter)
        register("mm", UnitDimension.LENGTH, 0.001, "millimeter", "millimeters", "milimetro", "milimetros")
        register("cm", UnitDimension.LENGTH, 0.01, "centimeter", "centimeters", "centimetro", "centimetros")
        register("m", UnitDimension.LENGTH, 1.0, "meter", "meters", "metre", "metres", "metro", "metros")
        register("km", UnitDimension.LENGTH, 1000.0, "kilometer", "kilometers", "kilometre", "kilometres", "quilometro", "quilometros")
        register("in", UnitDimension.LENGTH, 0.0254, "inch", "inches", "pol", "polegada", "polegadas")
        register("ft", UnitDimension.LENGTH, 0.3048, "foot", "feet", "pe", "pes")
        register("yd", UnitDimension.LENGTH, 0.9144, "yard", "yards", "jarda", "jardas")
        register("mi", UnitDimension.LENGTH, 1609.344, "mile", "miles", "milha", "milhas")
        register("nmi", UnitDimension.LENGTH, 1852.0, "nm")

        // Mass (base: kilogram)
        register("mg", UnitDimension.MASS, 0.000001, "milligram", "milligrams", "miligrama", "miligramas")
        register("g", UnitDimension.MASS, 0.001, "gram", "grams", "grama", "gramas")
        register("kg", UnitDimension.MASS, 1.0, "kilogram", "kilograms", "quilo", "quilos", "quilograma", "quilogramas")
        register("oz", UnitDimension.MASS, 0.028349523125, "ounce", "ounces", "onca", "oncas")
        register("lb", UnitDimension.MASS, 0.45359237, "lbs", "pound", "pounds", "libra", "libras")
        register("st", UnitDimension.MASS, 6.35029318, "stone", "stones")
        register("t", UnitDimension.MASS, 1000.0, "ton", "tons", "tonne", "tonnes", "tonelada", "toneladas")

        // Volume (base: liter)
        register("ml", UnitDimension.VOLUME, 0.001, "milliliter", "milliliters", "mililitro", "mililitros")
        register("L", UnitDimension.VOLUME, 1.0, "l", "liter", "liters", "litre", "litres", "litro", "litros")
        register("floz", UnitDimension.VOLUME, 0.0295735295625)
        register("cup", UnitDimension.VOLUME, 0.2365882365, "cups", "xicara", "xicaras")
        register("pt", UnitDimension.VOLUME, 0.473176473, "pint", "pints")
        register("qt", UnitDimension.VOLUME, 0.946352946, "quart", "quarts")
        register("gal", UnitDimension.VOLUME, 3.785411784, "gallon", "gallons", "galao", "galoes")

        // Speed (base: m/s)
        register("m/s", UnitDimension.SPEED, 1.0, "mps")
        register("km/h", UnitDimension.SPEED, 1.0 / 3.6, "kmh", "kph")
        register("mph", UnitDimension.SPEED, 0.44704)
        register("kn", UnitDimension.SPEED, 0.5144444444, "kt", "knot", "knots", "nos")

        // Data (base: byte, binary-decimal 1024 standard for OS/device storage)
        register("B", UnitDimension.DATA, 1.0, "byte", "bytes")
        register("KB", UnitDimension.DATA, 1024.0, "kb")
        register("MB", UnitDimension.DATA, 1024.0 * 1024.0, "mb")
        register("GB", UnitDimension.DATA, 1024.0 * 1024.0 * 1024.0, "gb")
        register("TB", UnitDimension.DATA, 1024.0 * 1024.0 * 1024.0 * 1024.0, "tb")

        // Area (base: m²)
        register("m²", UnitDimension.AREA, 1.0, "m2", "sqm")
        register("km²", UnitDimension.AREA, 1_000_000.0, "km2", "sqkm")
        register("ft²", UnitDimension.AREA, 0.09290304, "ft2", "sqft")
        register("ha", UnitDimension.AREA, 10_000.0, "hectare", "hectares")
        register("acre", UnitDimension.AREA, 4046.8564224, "acres")

        // Temperature
        register("°C", UnitDimension.TEMPERATURE, 1.0, "c", "°c", "celsius")
        register("°F", UnitDimension.TEMPERATURE, 1.0, "f", "°f", "fahrenheit")
        register("K", UnitDimension.TEMPERATURE, 1.0, "k", "kelvin")

        // Currencies (reference USD-per-unit factor: value_in_USD = amount * toBaseFactor)
        // Reference rates (approx. on-device table, offline-capable)
        register("USD", UnitDimension.CURRENCY, 1.0, "usd", "$", "dollar", "dollars", "dolar", "dolares")
        register("EUR", UnitDimension.CURRENCY, 1.0 / 0.92, "eur", "€", "euro", "euros")
        register("BRL", UnitDimension.CURRENCY, 1.0 / 5.80, "brl", "r$", "real", "reais")
        register("GBP", UnitDimension.CURRENCY, 1.0 / 0.79, "gbp", "£", "pound", "libra")
        register("JPY", UnitDimension.CURRENCY, 1.0 / 154.0, "jpy", "¥", "yen", "iene")
        register("CAD", UnitDimension.CURRENCY, 1.0 / 1.39, "cad")
        register("AUD", UnitDimension.CURRENCY, 1.0 / 1.53, "aud")
        register("CHF", UnitDimension.CURRENCY, 1.0 / 0.88, "chf")
        register("CNY", UnitDimension.CURRENCY, 1.0 / 7.25, "cny", "rmb")
        register("INR", UnitDimension.CURRENCY, 1.0 / 84.50, "inr")
        register("MXN", UnitDimension.CURRENCY, 1.0 / 20.00, "mxn")
        register("ARS", UnitDimension.CURRENCY, 1.0 / 1050.0, "ars")
    }

    private fun parseLocalizedNumber(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.contains(',') && !cleaned.contains('.')) {
            val parts = cleaned.split(',')
            return if (parts.size == 2 && parts[1].length != 3) {
                cleaned.replace(',', '.').toDoubleOrNull()
            } else {
                cleaned.replace(",", "").toDoubleOrNull()
            }
        }
        return cleaned.replace(",", "").toDoubleOrNull()
    }

    private fun parseConversion(rawQuery: String, pt: Boolean): SpotlightResult.QuickAction? {
        val folded = foldSearchText(rawQuery)
        val match = CONVERSION_REGEX.matchEntire(folded) ?: return null
        val amount = parseLocalizedNumber(match.groupValues[1]) ?: return null
        val fromKey = match.groupValues[2].lowercase(Locale.ROOT)
        val toKey = match.groupValues[3].lowercase(Locale.ROOT)

        val fromSpec = UNIT_TABLE[fromKey] ?: return null
        val toSpec = UNIT_TABLE[toKey] ?: return null
        if (fromSpec.dimension != toSpec.dimension) return null
        if (fromSpec.canonicalSymbol == toSpec.canonicalSymbol) return null

        val converted = if (fromSpec.dimension == UnitDimension.TEMPERATURE) {
            convertTemperature(amount, fromSpec.canonicalSymbol, toSpec.canonicalSymbol)
        } else {
            val baseValue = amount * fromSpec.toBaseFactor
            baseValue / toSpec.toBaseFactor
        }
        if (!converted.isFinite()) return null

        val isCurrency = fromSpec.dimension == UnitDimension.CURRENCY
        val formattedInput = "${formatNumberClean(amount, maxDecimals = if (isCurrency) 2 else 4)} ${fromSpec.canonicalSymbol}"
        val formattedOutput = if (isCurrency) {
            "${formatCurrencyAmount(converted, toSpec.canonicalSymbol)} ${toSpec.canonicalSymbol}"
        } else {
            "${formatNumberClean(converted, maxDecimals = 2)} ${toSpec.canonicalSymbol}"
        }

        val subtitle = when {
            isCurrency && pt -> "$formattedInput · Taxa de ref. offline · Toque para copiar"
            isCurrency -> "$formattedInput · Offline ref. rate · Tap to copy"
            pt -> "$formattedInput · Conversão · Toque para copiar"
            else -> "$formattedInput · Conversion · Tap to copy"
        }

        return SpotlightResult.QuickAction(
            id = "action_convert_${fromKey}_${toKey}_$amount",
            title = formattedOutput,
            subtitle = subtitle,
            badge = if (isCurrency) {
                if (pt) "CÂMBIO" else "FX"
            } else {
                if (pt) "CONVERTER" else "CONVERT"
            },
            payload = SpotlightActionPayload.CopyValue(
                copyText = formattedOutput,
                detail = "$formattedInput = $formattedOutput"
            ),
            score = 1000
        )
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val celsius = when (from) {
            "°C" -> value
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°C" -> celsius
            "°F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> celsius
        }
    }

    private fun formatCurrencyAmount(value: Double, symbol: String): String {
        val decimals = if (symbol == "JPY") 0 else 2
        return String.format(Locale.US, "%.${decimals}f", value)
    }

    private fun formatNumberClean(value: Double, maxDecimals: Int = 4): String {
        if (abs(value - round(value)) < 1e-9 && abs(value) < 1e15) {
            return round(value).toLong().toString()
        }
        val formatted = String.format(Locale.US, "%.${maxDecimals}f", value)
        return formatted.trimEnd('0').trimEnd('.')
    }

    // ---- 4. Arithmetic Math Evaluator ----
    private val PERCENT_OF_REGEX = Regex(
        "^([+-]?\\d+(?:[.,]\\d+)?)%\\s*(?:of|de)\\s*([+-]?\\d+(?:[.,]\\d+)?)$",
        RegexOption.IGNORE_CASE
    )
    private val PLUS_MINUS_PERCENT_REGEX = Regex(
        "^([+-]?\\d+(?:[.,]\\d+)?)\\s*([+-])\\s*(\\d+(?:[.,]\\d+)?)%$"
    )
    private val MATH_HAS_OPERATOR_OR_FUNC = Regex(
        "[+\\-*/^%×÷]|\\b(?:sqrt|abs|sin|cos|tan|log|ln|round)\\s*\\(",
        RegexOption.IGNORE_CASE
    )
    private val MULTIPLY_X_BETWEEN_NUMBERS = Regex("(?<=[\\d)])\\s*[xX]\\s*(?=[\\d(])")

    private fun parseMathExpression(rawQuery: String, pt: Boolean): SpotlightResult.QuickAction? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || trimmed.contains(':')) return null

        // Special percentage idioms: "15% of 240", "200 + 15%"
        PERCENT_OF_REGEX.matchEntire(trimmed)?.let { m ->
            val pct = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val base = m.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
            val answer = (pct / 100.0) * base
            return buildMathAction(trimmed, answer, pt)
        }
        PLUS_MINUS_PERCENT_REGEX.matchEntire(trimmed)?.let { m ->
            val base = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            val sign = if (m.groupValues[2] == "-") -1.0 else 1.0
            val pct = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
            val answer = base + sign * (base * pct / 100.0)
            return buildMathAction(trimmed, answer, pt)
        }

        val normalizedExpr = MULTIPLY_X_BETWEEN_NUMBERS.replace(trimmed, " * ")
            .replace('×', '*')
            .replace('÷', '/')
            .replace(',', '.')

        if (!MATH_HAS_OPERATOR_OR_FUNC.containsMatchIn(normalizedExpr)) return null
        // Avoid treating a lone negative number like "-5" as a calculation
        if (Regex("^[+-]?\\d+(?:\\.\\d+)?$").matches(normalizedExpr.trim())) return null

        val value = MathParser(normalizedExpr).parseOrNull() ?: return null
        if (!value.isFinite()) return null
        return buildMathAction(trimmed, value, pt)
    }

    private fun buildMathAction(expression: String, value: Double, pt: Boolean): SpotlightResult.QuickAction {
        val formatted = formatNumberClean(value, maxDecimals = 6)
        return SpotlightResult.QuickAction(
            id = "action_math_$expression",
            title = "= $formatted",
            subtitle = if (pt) "$expression · Toque para copiar" else "$expression · Tap to copy",
            badge = if (pt) "CALC" else "MATH",
            payload = SpotlightActionPayload.CopyValue(
                copyText = formatted,
                detail = "$expression = $formatted"
            ),
            score = 1000
        )
    }

    private class MathParser(private val input: String) {
        private var pos = 0

        fun parseOrNull(): Double? {
            val result = runCatching {
                val v = parseExpression()
                skipWhitespace()
                if (pos != input.length) return null
                v
            }.getOrNull()
            return result
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? {
            skipWhitespace()
            return if (pos < input.length) input[pos] else null
        }

        private fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        pos++
                        left += parseTerm()
                    }
                    '-' -> {
                        pos++
                        left -= parseTerm()
                    }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                when (peek()) {
                    '*' -> {
                        pos++
                        left *= parsePower()
                    }
                    '/' -> {
                        pos++
                        val right = parsePower()
                        if (abs(right) < 1e-15) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    '%' -> {
                        pos++
                        val right = parsePower()
                        if (abs(right) < 1e-15) throw ArithmeticException("Modulo by zero")
                        left %= right
                    }
                    else -> return left
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (peek() == '^') {
                pos++
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> {
                    pos++
                    parseUnary()
                }
                '-' -> {
                    pos++
                    -parseUnary()
                }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end")

            val ch = input[pos]
            if (ch == '(') {
                pos++
                val v = parseExpression()
                skipWhitespace()
                if (pos >= input.length || input[pos] != ')') {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                pos++
                return v
            }

            if (ch.isDigit() || ch == '.') {
                val start = pos
                var dotCount = 0
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                    if (input[pos] == '.') dotCount++
                    pos++
                }
                if (dotCount > 1) throw IllegalArgumentException("Invalid number")
                var num = input.substring(start, pos).toDouble()
                skipWhitespace()
                if (pos < input.length && input[pos] == '%') {
                    // Check if followed by end, ')', or binary operator (+, -, *, /, ^)
                    val nextIdx = pos + 1
                    val nextChar = input.drop(nextIdx).firstOrNull { !it.isWhitespace() }
                    if (nextChar == null || nextChar in charArrayOf(')', '+', '-', '*', '/', '^')) {
                        pos++
                        num /= 100.0
                    }
                }
                return num
            }

            if (ch.isLetter()) {
                val start = pos
                while (pos < input.length && input[pos].isLetter()) pos++
                val ident = input.substring(start, pos).lowercase(Locale.ROOT)
                return when (ident) {
                    "pi" -> PI
                    "e" -> E
                    "sqrt", "abs", "sin", "cos", "tan", "log", "ln", "round" -> {
                        skipWhitespace()
                        if (pos >= input.length || input[pos] != '(') {
                            throw IllegalArgumentException("Expected '(' after $ident")
                        }
                        pos++
                        val arg = parseExpression()
                        skipWhitespace()
                        if (pos >= input.length || input[pos] != ')') {
                            throw IllegalArgumentException("Missing ')'")
                        }
                        pos++
                        when (ident) {
                            "sqrt" -> if (arg < 0.0) throw ArithmeticException("sqrt(<0)") else sqrt(arg)
                            "abs" -> abs(arg)
                            "sin" -> sin(arg)
                            "cos" -> cos(arg)
                            "tan" -> tan(arg)
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "round" -> round(arg)
                            else -> throw IllegalArgumentException("Unknown function")
                        }
                    }
                    else -> throw IllegalArgumentException("Unknown identifier $ident")
                }
            }

            throw IllegalArgumentException("Unexpected char $ch")
        }
    }

    // ---- 5. Natural-Language Calendar Event Parser ----
    private val EVENT_TIME_TOKEN_REGEX = Regex(
        "^(?:(\\d{1,2}):(\\d{2})(am|pm)?|(\\d{1,2})h(\\d{2})?|(\\d{1,2})(am|pm))$",
        RegexOption.IGNORE_CASE
    )
    private val EVENT_DAY_MAP: Map<String, Int> = mapOf(
        "today" to 0,
        "hoje" to 0,
        "tomorrow" to 1,
        "amanha" to 1
    )
    private val WEEKDAY_MAP: Map<String, DayOfWeek> = mapOf(
        "monday" to DayOfWeek.MONDAY,
        "mon" to DayOfWeek.MONDAY,
        "segunda" to DayOfWeek.MONDAY,
        "segunda-feira" to DayOfWeek.MONDAY,
        "seg" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY,
        "tue" to DayOfWeek.TUESDAY,
        "terca" to DayOfWeek.TUESDAY,
        "terca-feira" to DayOfWeek.TUESDAY,
        "ter" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY,
        "wed" to DayOfWeek.WEDNESDAY,
        "quarta" to DayOfWeek.WEDNESDAY,
        "quarta-feira" to DayOfWeek.WEDNESDAY,
        "qua" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY,
        "thu" to DayOfWeek.THURSDAY,
        "quinta" to DayOfWeek.THURSDAY,
        "quinta-feira" to DayOfWeek.THURSDAY,
        "qui" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY,
        "fri" to DayOfWeek.FRIDAY,
        "sexta" to DayOfWeek.FRIDAY,
        "sexta-feira" to DayOfWeek.FRIDAY,
        "sex" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY,
        "sat" to DayOfWeek.SATURDAY,
        "sabado" to DayOfWeek.SATURDAY,
        "sab" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY,
        "sun" to DayOfWeek.SUNDAY,
        "domingo" to DayOfWeek.SUNDAY,
        "dom" to DayOfWeek.SUNDAY
    )
    private val EVENT_LEADING_KEYWORDS = setOf("event", "evento", "schedule", "agendar", "lembrete", "calendar")
    private val EVENT_CONNECTORS = setOf("at", "as", "on", "em", "na", "no", "para", "for")

    private fun parseCalendarEvent(
        rawQuery: String,
        nowMillis: Long,
        pt: Boolean,
        zoneId: ZoneId
    ): SpotlightResult.QuickAction? {
        val rawTokens = rawQuery.trim().split(MULTI_SPACE_REGEX).filter { it.isNotBlank() }
        if (rawTokens.size < 2) return null

        val foldedTokens = rawTokens.map { foldSearchText(it) }
        val consumed = BooleanArray(rawTokens.size)

        var explicitDayOffset: Int? = null
        var targetWeekday: DayOfWeek? = null
        var parsedTime: LocalTime? = null

        // Strip leading explicit command keyword (e.g. "event", "evento", "agendar")
        if (foldedTokens.first() in EVENT_LEADING_KEYWORDS) {
            consumed[0] = true
        }

        // Scan for day & time tokens
        var i = 0
        while (i < foldedTokens.size) {
            if (consumed[i]) {
                i++
                continue
            }
            val tok = foldedTokens[i]

            // Check two-token time like "10 am" or "2 pm"
            if (parsedTime == null && i + 1 < foldedTokens.size && (foldedTokens[i + 1] == "am" || foldedTokens[i + 1] == "pm")) {
                val combined = tok + foldedTokens[i + 1]
                val candidate = parseEventTimeToken(combined)
                if (candidate != null) {
                    parsedTime = candidate
                    consumed[i] = true
                    consumed[i + 1] = true
                    markPrecedingConnector(i, foldedTokens, consumed)
                    i += 2
                    continue
                }
            }

            if (parsedTime == null) {
                val candidate = parseEventTimeToken(tok)
                if (candidate != null) {
                    parsedTime = candidate
                    consumed[i] = true
                    markPrecedingConnector(i, foldedTokens, consumed)
                    i++
                    continue
                }
            }

            if (explicitDayOffset == null && targetWeekday == null) {
                val dayOffset = EVENT_DAY_MAP[tok]
                if (dayOffset != null) {
                    explicitDayOffset = dayOffset
                    consumed[i] = true
                    markPrecedingConnector(i, foldedTokens, consumed)
                    i++
                    continue
                }
                val weekday = WEEKDAY_MAP[tok]
                if (weekday != null) {
                    targetWeekday = weekday
                    consumed[i] = true
                    markPrecedingConnector(i, foldedTokens, consumed)
                    i++
                    continue
                }
            }

            i++
        }

        if (parsedTime == null && explicitDayOffset == null && targetWeekday == null) {
            return null
        }

        val titleParts = rawTokens.filterIndexed { idx, _ -> !consumed[idx] }
        val cleanTitle = titleParts.joinToString(" ").trim()
        if (cleanTitle.isEmpty() || cleanTitle.none { it.isLetter() }) return null

        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val time = parsedTime ?: LocalTime.of(9, 0)

        val eventDate: LocalDate = when {
            explicitDayOffset != null -> today.plusDays(explicitDayOffset.toLong())
            targetWeekday != null -> {
                val diff = (targetWeekday.value - today.dayOfWeek.value + 7) % 7
                if (diff == 0) {
                    val todayDateTime = LocalDateTime.of(today, time).atZone(zoneId)
                    if (todayDateTime.toInstant().toEpochMilli() > nowMillis) today else today.plusDays(7)
                } else {
                    today.plusDays(diff.toLong())
                }
            }
            else -> {
                val todayDateTime = LocalDateTime.of(today, time).atZone(zoneId)
                if (todayDateTime.toInstant().toEpochMilli() > nowMillis) today else today.plusDays(1)
            }
        }

        val startZdt = LocalDateTime.of(eventDate, time).atZone(zoneId)
        val startMillis = startZdt.toInstant().toEpochMilli()
        val endMillis = startMillis + 3_600_000L

        val displayTitle = cleanTitle.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        val locale = if (pt) Locale("pt", "BR") else Locale.US
        val dayLabel = CalendarLogic.formatRelativeDayLabel(eventDate, today, pt = pt, locale = locale)
        val timeLabel = startZdt.format(DateTimeFormatter.ofPattern("HH:mm", locale))

        val actionTitle = if (pt) "Criar evento: $displayTitle" else "Add event: $displayTitle"
        val subtitle = "$dayLabel · $timeLabel"

        return SpotlightResult.QuickAction(
            id = "action_event_${displayTitle}_$startMillis",
            title = actionTitle,
            subtitle = subtitle,
            badge = if (pt) "AGENDA" else "EVENT",
            payload = SpotlightActionPayload.CreateCalendarEvent(
                title = displayTitle,
                startMillis = startMillis,
                endMillis = endMillis
            ),
            score = 960
        )
    }

    private fun markPrecedingConnector(index: Int, foldedTokens: List<String>, consumed: BooleanArray) {
        if (index > 0 && !consumed[index - 1] && foldedTokens[index - 1] in EVENT_CONNECTORS) {
            consumed[index - 1] = true
        }
    }

    private fun parseEventTimeToken(token: String): LocalTime? {
        val m = EVENT_TIME_TOKEN_REGEX.matchEntire(token) ?: return null
        return when {
            m.groupValues[1].isNotEmpty() -> {
                val h = m.groupValues[1].toIntOrNull() ?: return null
                val min = m.groupValues[2].toIntOrNull() ?: return null
                val mer = m.groupValues[3].lowercase(Locale.ROOT)
                val resolvedH = resolveHour(h, mer) ?: return null
                if (min !in 0..59) return null
                LocalTime.of(resolvedH, min)
            }
            m.groupValues[4].isNotEmpty() -> {
                val h = m.groupValues[4].toIntOrNull() ?: return null
                val min = m.groupValues[5].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
                if (h !in 0..23 || min !in 0..59) return null
                LocalTime.of(h, min)
            }
            m.groupValues[6].isNotEmpty() -> {
                val h = m.groupValues[6].toIntOrNull() ?: return null
                val mer = m.groupValues[7].lowercase(Locale.ROOT)
                val resolvedH = resolveHour(h, mer) ?: return null
                LocalTime.of(resolvedH, 0)
            }
            else -> null
        }
    }
}

// ============================================================================
// Safe Android Intent Launcher for Spotlight Actions
// ============================================================================

object SpotlightIntentLauncher {

    fun launchTimer(
        context: Context,
        durationSeconds: Int,
        label: String = ""
    ): Boolean = runCatching {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, durationSeconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            if (label.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        label: String = ""
    ): Boolean = runCatching {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            if (label.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchCalendarInsert(
        context: Context,
        title: String,
        startMillis: Long,
        endMillis: Long = startMillis + 3_600_000L
    ): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis.coerceAtLeast(startMillis + 900_000L))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchWebSearch(
        context: Context,
        query: String
    ): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        val nativeStarted = runCatching {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, trimmed)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (nativeStarted) return true

        return runCatching {
            val url = "https://www.google.com/search?q=${Uri.encode(trimmed)}"
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    fun openUrl(
        context: Context,
        rawUrl: String
    ): Boolean = runCatching {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return@runCatching false
        val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
