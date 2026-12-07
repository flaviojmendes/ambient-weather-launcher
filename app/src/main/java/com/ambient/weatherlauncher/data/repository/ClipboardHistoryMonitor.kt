package com.ambient.weatherlauncher.data.repository

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class ClipboardSnippet(
    val id: String,
    val text: String,
    val timestampMillis: Long,
    val isUrl: Boolean
)

/**
 * Lightweight, privacy-aware clipboard history monitor holding up to [MAX_SNIPPETS]
 * recent copied text/URL snippets in memory. Safely guards Android 10+ background focus
 * restrictions and skips Android 13+ sensitive clipboard entries (passwords / OTPs).
 */
class ClipboardHistoryMonitor(
    private val maxSnippets: Int = MAX_SNIPPETS
) {
    private val _snippets = MutableStateFlow<List<ClipboardSnippet>>(emptyList())
    val snippets: StateFlow<List<ClipboardSnippet>> = _snippets.asStateFlow()

    /**
     * Reads the current system clipboard entry safely (Android 10+ requires window focus;
     * returns false gracefully if unavailable, empty, or marked sensitive).
     */
    fun refreshFromClipboard(context: Context): Boolean {
        return runCatching {
            val manager = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@runCatching false
            if (!manager.hasPrimaryClip()) return@runCatching false

            val description = manager.primaryClipDescription
            if (isSensitiveClip(description)) {
                return@runCatching false
            }

            val clip = manager.primaryClip ?: return@runCatching false
            if (clip.itemCount <= 0) return@runCatching false

            val item = clip.getItemAt(0) ?: return@runCatching false
            val text = item.coerceToText(context.applicationContext)?.toString()?.trim().orEmpty()
            if (text.isEmpty()) return@runCatching false

            val clipTimestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && description != null) {
                description.timestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            recordSnippet(rawText = text, timestampMillis = clipTimestamp)
        }.getOrDefault(false)
    }

    /**
     * Writes [text] to the system clipboard and records it at the top of the snippet shelf.
     */
    fun copyToClipboard(context: Context, text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return false
        return runCatching {
            val manager = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@runCatching false
            manager.setPrimaryClip(ClipData.newPlainText("Spotlight", cleaned))
            recordSnippet(rawText = cleaned, timestampMillis = System.currentTimeMillis())
            true
        }.getOrDefault(false)
    }

    /**
     * Inserts or promotes a snippet in memory, deduplicating identical text and capping at [maxSnippets].
     */
    fun recordSnippet(
        rawText: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val normalized = rawText.trim()
        if (normalized.isEmpty()) return false
        val bounded = if (normalized.length > MAX_SNIPPET_LENGTH) {
            normalized.take(MAX_SNIPPET_LENGTH)
        } else {
            normalized
        }
        val safeMax = maxSnippets.coerceIn(1, 20)
        val entry = ClipboardSnippet(
            id = "clip_${bounded.hashCode()}",
            text = bounded,
            timestampMillis = timestampMillis,
            isUrl = isLikelyUrl(bounded)
        )
        _snippets.update { current ->
            val existing = current.firstOrNull { it.text == bounded }
            if (existing != null && current.firstOrNull()?.text == bounded) {
                // Already at the top; only update timestamp if newer
                if (timestampMillis > existing.timestampMillis) {
                    listOf(existing.copy(timestampMillis = timestampMillis)) + current.drop(1)
                } else {
                    current
                }
            } else {
                val filtered = current.filterNot { it.text == bounded }
                (listOf(entry) + filtered).take(safeMax)
            }
        }
        return true
    }

    fun removeSnippet(id: String) {
        _snippets.update { list -> list.filterNot { it.id == id } }
    }

    fun clearHistory() {
        _snippets.value = emptyList()
    }

    private fun isSensitiveClip(description: ClipDescription?): Boolean {
        val extras = description?.extras ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) {
                return true
            }
        }
        return extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
    }

    companion object {
        const val MAX_SNIPPETS: Int = 5
        const val MAX_SNIPPET_LENGTH: Int = 2000

        val shared: ClipboardHistoryMonitor by lazy { ClipboardHistoryMonitor() }

        private val EXPLICIT_URL_REGEX = Regex(
            "^(?:https?://)[^\\s/$.?#].[^\\s]*$",
            RegexOption.IGNORE_CASE
        )
        private val BARE_DOMAIN_REGEX = Regex(
            "^(?:www\\.)?[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*\\.(?:com|org|net|io|dev|app|ai|br|gov|edu|co|uk|de|fr|me|tv|gg|xyz)(?:/[^\\s]*)?$",
            RegexOption.IGNORE_CASE
        )

        fun isLikelyUrl(text: String): Boolean {
            val trimmed = text.trim()
            if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
            if (EXPLICIT_URL_REGEX.matches(trimmed)) return true
            val lower = trimmed.lowercase(Locale.ROOT)
            return !lower.contains('@') && BARE_DOMAIN_REGEX.matches(lower)
        }
    }
}
