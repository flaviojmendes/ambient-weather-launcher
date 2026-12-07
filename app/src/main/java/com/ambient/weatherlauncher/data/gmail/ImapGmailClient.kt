package com.ambient.weatherlauncher.data.gmail

import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Locale
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class ImapSyncBatchResult(
    val messages: List<GmailMessageItem>,
    val unreadCount: Int,
    val totalInInbox: Int
)

class ImapGmailClient {

    suspend fun testConnectionAndFetchInbox(
        config: GmailAccountConfig,
        maxMessages: Int = 28
    ): ImapSyncBatchResult = withContext(Dispatchers.IO) {
        withAuthenticatedSession(config) { session ->
            val selectStats = selectInbox(session)
            val uidLines = executeCommand(session, "UID SEARCH ALL")
            val allUids = parseUidSearchResult(uidLines)
            val recentUids = allUids.takeLast(maxMessages).reversed()
            if (recentUids.isEmpty()) {
                return@withAuthenticatedSession ImapSyncBatchResult(
                    messages = emptyList(),
                    unreadCount = selectStats.unseenCount ?: 0,
                    totalInInbox = selectStats.existsCount ?: 0
                )
            }

            val uidRange = recentUids.joinToString(",")
            val fetchResp = executeCommand(
                session,
                "UID FETCH $uidRange (UID FLAGS INTERNALDATE X-GM-LABELS BODY.PEEK[HEADER.FIELDS (FROM SUBJECT DATE)] BODY.PEEK[TEXT]<0.4096>)"
            )
            val items = parseFetchMessages(
                response = fetchResp,
                accountConfig = config
            ).sortedByDescending { it.timestampMillis }

            val unreadTotal = selectStats.unseenCount ?: items.count { it.isUnread }
            ImapSyncBatchResult(
                messages = items,
                unreadCount = unreadTotal,
                totalInInbox = selectStats.existsCount ?: items.size
            )
        }
    }

    suspend fun fetchFullMessageBody(
        config: GmailAccountConfig,
        uid: String
    ): String = withContext(Dispatchers.IO) {
        val numericUid = uid.trim().toLongOrNull()
            ?: throw IllegalArgumentException("Invalid IMAP UID: $uid")
        withAuthenticatedSession(config) { session ->
            selectInbox(session)
            val fetchResp = executeCommand(session, "UID FETCH $numericUid BODY.PEEK[]")
            val firstLiteral = fetchResp.literals.firstOrNull() ?: return@withAuthenticatedSession ""
            ImapMimeParser.extractReadableBody(firstLiteral)
        }
    }

    suspend fun setReadState(
        config: GmailAccountConfig,
        uid: String,
        markUnread: Boolean
    ) = setReadStateForUids(config = config, uids = listOf(uid), markUnread = markUnread)

    suspend fun markMessagesRead(
        config: GmailAccountConfig,
        uids: List<String>
    ) = setReadStateForUids(config = config, uids = uids, markUnread = false)

    private suspend fun setReadStateForUids(
        config: GmailAccountConfig,
        uids: List<String>,
        markUnread: Boolean
    ) = withContext(Dispatchers.IO) {
        val numericUids = uids.mapNotNull { it.trim().toLongOrNull() }.distinct()
        if (numericUids.isEmpty()) return@withContext
        withAuthenticatedSession(config) { session ->
            selectInbox(session)
            val op = if (markUnread) "-FLAGS.SILENT" else "+FLAGS.SILENT"
            numericUids.chunked(200).forEach { chunk ->
                executeCommand(session, "UID STORE ${chunk.joinToString(",")} $op (\\Seen)")
            }
        }
    }

    suspend fun setStarredState(
        config: GmailAccountConfig,
        uid: String,
        starred: Boolean
    ) = withContext(Dispatchers.IO) {
        val numericUid = uid.trim().toLongOrNull() ?: return@withContext
        withAuthenticatedSession(config) { session ->
            selectInbox(session)
            val op = if (starred) "+FLAGS.SILENT" else "-FLAGS.SILENT"
            executeCommand(session, "UID STORE $numericUid $op (\\Flagged)")
        }
    }

    suspend fun archiveFromInbox(
        config: GmailAccountConfig,
        uid: String
    ) = withContext(Dispatchers.IO) {
        val numericUid = uid.trim().toLongOrNull() ?: return@withContext
        withAuthenticatedSession(config) { session ->
            selectInbox(session)
            // On Gmail IMAP, deleting from INBOX removes the Inbox label while preserving in All Mail (Archive).
            executeCommand(session, "UID STORE $numericUid +FLAGS.SILENT (\\Deleted)")
            runCatching {
                executeCommand(session, "UID EXPUNGE $numericUid")
            }.onFailure {
                executeCommand(session, "EXPUNGE")
            }
        }
    }

    private data class ImapSession(
        val socket: SSLSocket,
        val input: BufferedInputStream,
        val writer: OutputStreamWriter,
        var tagCounter: Int = 1
    )

    private data class ImapCommandResponse(
        val structureText: String,
        val literals: List<ByteArray>,
        val statusCode: String,
        val statusLine: String
    )

    private data class InboxSelectStats(
        val existsCount: Int?,
        val unseenCount: Int?
    )

    private fun <T> withAuthenticatedSession(
        config: GmailAccountConfig,
        block: (ImapSession) -> T
    ): T {
        val host = config.imapHost.ifBlank { "imap.gmail.com" }
        val port = config.imapPort.takeIf { it > 0 } ?: 993
        val email = config.email.trim()
        val password = config.imapAppPassword.replace(" ", "").trim()

        require(email.isNotBlank()) { "Email address is required" }
        require(password.isNotBlank()) { "Gmail App Password is required" }

        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val rawSocket = factory.createSocket() as SSLSocket
        rawSocket.soTimeout = 20_000
        rawSocket.connect(InetSocketAddress(host, port), 15_000)
        rawSocket.startHandshake()

        val input = BufferedInputStream(rawSocket.getInputStream(), 16 * 1024)
        val writer = OutputStreamWriter(rawSocket.getOutputStream(), Charsets.UTF_8)
        val session = ImapSession(rawSocket, input, writer)

        return try {
            // Consume server greeting (* OK ...)
            readSingleLine(input)
            executeCommand(
                session,
                "LOGIN ${quoteImapString(email)} ${quoteImapString(password)}"
            )
            val result = block(session)
            runCatching { executeCommand(session, "LOGOUT") }
            result
        } finally {
            runCatching { rawSocket.close() }
        }
    }

    private fun selectInbox(session: ImapSession): InboxSelectStats {
        val selectResp = executeCommand(session, "SELECT \"INBOX\"")
        var existsCount: Int? = null
        var unseenCount: Int? = null

        val existsRegex = Regex("^\\*\\s+(\\d+)\\s+EXISTS", RegexOption.IGNORE_CASE)
        selectResp.structureText.lineSequence().forEach { line ->
            existsRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                existsCount = it
            }
        }

        // Also query exact STATUS INBOX (UNSEEN MESSAGES) for accurate badge count
        runCatching {
            val statusResp = executeCommand(session, "STATUS \"INBOX\" (MESSAGES UNSEEN)")
            val unseenMatch = Regex("UNSEEN\\s+(\\d+)", RegexOption.IGNORE_CASE)
                .find(statusResp.structureText)
            val msgMatch = Regex("MESSAGES\\s+(\\d+)", RegexOption.IGNORE_CASE)
                .find(statusResp.structureText)
            if (unseenMatch != null) {
                unseenCount = unseenMatch.groupValues[1].toIntOrNull()
            }
            if (msgMatch != null && existsCount == null) {
                existsCount = msgMatch.groupValues[1].toIntOrNull()
            }
        }

        return InboxSelectStats(existsCount = existsCount, unseenCount = unseenCount)
    }

    private fun executeCommand(session: ImapSession, command: String): ImapCommandResponse {
        val tag = "A%04d".format(Locale.US, session.tagCounter++)
        session.writer.write("$tag $command\r\n")
        session.writer.flush()

        val structure = StringBuilder()
        val literals = mutableListOf<ByteArray>()
        val literalCountRegex = Regex("\\{(\\d+)\\}\\s*$")

        while (true) {
            var line = readSingleLine(session.input)
                ?: throw IllegalStateException("IMAP connection closed unexpectedly while running command")

            while (true) {
                val litMatch = literalCountRegex.find(line)
                if (litMatch != null) {
                    val litLen = litMatch.groupValues[1].toIntOrNull() ?: 0
                    val litIdx = literals.size
                    val bytes = readExactBytes(session.input, litLen)
                    literals += bytes
                    val prefix = line.substring(0, litMatch.range.first)
                    structure.append(prefix).append(literalToken(litIdx))
                    // Continue reading the rest of the IMAP logical line after the literal
                    line = readSingleLine(session.input) ?: ""
                } else {
                    structure.append(line).append('\n')
                    break
                }
            }

            if (line.startsWith("$tag ", ignoreCase = true)) {
                val statusRemainder = line.substring(tag.length + 1).trim()
                val statusWord = statusRemainder.substringBefore(' ').uppercase(Locale.ROOT)
                if (statusWord != "OK") {
                    throw IllegalStateException(
                        statusRemainder.removePrefix(statusWord).trim()
                            .ifBlank { "IMAP command failed: $statusWord" }
                    )
                }
                return ImapCommandResponse(
                    structureText = structure.toString(),
                    literals = literals,
                    statusCode = statusWord,
                    statusLine = statusRemainder
                )
            }
        }
    }

    private fun readSingleLine(input: BufferedInputStream): String? {
        val buffer = ByteArrayOutputStream(128)
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (buffer.size() == 0) null else buffer.toString(Charsets.UTF_8.name())
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) buffer.write(b)
        }
        return buffer.toString(Charsets.UTF_8.name())
    }

    private fun readExactBytes(input: BufferedInputStream, count: Int): ByteArray {
        if (count <= 0) return ByteArray(0)
        val result = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(result, offset, count - offset)
            if (read == -1) break
            offset += read
        }
        return if (offset == count) result else result.copyOf(offset)
    }

    private fun parseUidSearchResult(response: ImapCommandResponse): List<Long> {
        return response.structureText
            .lineSequence()
            .filter { it.startsWith("* SEARCH", ignoreCase = true) }
            .flatMap { line ->
                line.substringAfter("SEARCH", "")
                    .trim()
                    .split(Regex("\\s+"))
                    .asSequence()
                    .mapNotNull { it.toLongOrNull() }
            }
            .sorted()
            .toList()
    }

    private fun parseFetchMessages(
        response: ImapCommandResponse,
        accountConfig: GmailAccountConfig
    ): List<GmailMessageItem> {
        // Split response at untagged FETCH lines ("* <seq> FETCH (")
        val lines = response.structureText.lines()
        val records = mutableListOf<String>()
        var current = StringBuilder()

        lines.forEach { line ->
            if (line.startsWith("* ") && line.contains(" FETCH (", ignoreCase = true)) {
                if (current.isNotEmpty()) records += current.toString()
                current = StringBuilder(line).append('\n')
            } else if (!line.startsWith("A")) {
                current.append(line).append('\n')
            }
        }
        if (current.isNotEmpty()) records += current.toString()

        return records.mapNotNull { recordText ->
            parseSingleFetchRecord(recordText, response.literals, accountConfig)
        }
    }

    private fun parseSingleFetchRecord(
        recordText: String,
        literals: List<ByteArray>,
        accountConfig: GmailAccountConfig
    ): GmailMessageItem? {
        val uid = Regex("UID\\s+(\\d+)", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1)
            ?: return null

        val flagsRaw = Regex("FLAGS\\s*\\(([^)]*)\\)", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1).orEmpty()
        val isUnread = !flagsRaw.contains("\\Seen", ignoreCase = true)
        val isStarred = flagsRaw.contains("\\Flagged", ignoreCase = true)

        val internalDateStr = Regex("INTERNALDATE\\s+\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1).orEmpty()
        val internalMillis = parseImapInternalDate(internalDateStr)

        val gmLabelsRaw = Regex("X-GM-LABELS\\s*\\(([^)]*)\\)", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1).orEmpty()
        val labels = parseGmLabels(gmLabelsRaw, isUnread, isStarred)

        val headerLitIdx = Regex("BODY\\[HEADER[^\\]]*\\]\\s*${Regex.escape(LIT_PREFIX)}(\\d+)${Regex.escape(LIT_SUFFIX)}", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val textLitIdx = Regex("BODY\\[TEXT\\](?:<\\d+>)?\\s*${Regex.escape(LIT_PREFIX)}(\\d+)${Regex.escape(LIT_SUFFIX)}", RegexOption.IGNORE_CASE)
            .find(recordText)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val headerText = headerLitIdx?.let { literals.getOrNull(it) }?.toString(Charsets.UTF_8).orEmpty()
        val headers = ImapMimeParser.parseHeaders(headerText)

        val rawFrom = ImapMimeParser.decodeRfc2047(headers["from"].orEmpty())
        val (senderName, senderEmail) = GmailLogic.parseSenderHeader(rawFrom)
        val subject = ImapMimeParser.decodeRfc2047(headers["subject"].orEmpty()).ifBlank { "(Sem assunto)" }
        val rfcDate = headers["date"].orEmpty()
        val timestampMillis = internalMillis ?: parseRfc2822Date(rfcDate) ?: System.currentTimeMillis()

        val rawBodySnippetBytes = textLitIdx?.let { literals.getOrNull(it) }
        val previewText = rawBodySnippetBytes?.let { ImapMimeParser.extractReadableBody(it) }.orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .take(260)

        return GmailMessageItem(
            id = "imap:${accountConfig.id}:$uid",
            accountId = accountConfig.id,
            accountEmail = accountConfig.email,
            remoteId = uid,
            senderName = senderName,
            senderEmail = senderEmail,
            subject = subject,
            snippet = previewText,
            bodyPreview = previewText,
            timestampMillis = timestampMillis,
            isUnread = isUnread,
            isStarred = isStarred,
            isImportant = labels.any { it.equals("IMPORTANT", ignoreCase = true) },
            labels = labels,
            source = GmailSyncSource.IMAP_TLS
        )
    }

    private fun parseGmLabels(raw: String, isUnread: Boolean, isStarred: Boolean): List<String> {
        val labels = mutableListOf("INBOX")
        if (isUnread) labels += "UNREAD"
        if (isStarred) labels += "STARRED"
        val lower = raw.lowercase(Locale.ROOT)
        if (lower.contains("important") || lower.contains("\\important")) labels += "IMPORTANT"
        if (lower.contains("smartlabel_personal")) labels += "CATEGORY_PERSONAL"
        if (lower.contains("smartlabel_promo")) labels += "CATEGORY_PROMOTIONS"
        if (lower.contains("smartlabel_social")) labels += "CATEGORY_SOCIAL"
        if (lower.contains("smartlabel_notification") || lower.contains("smartlabel_receipt")) labels += "CATEGORY_UPDATES"
        return labels.distinct()
    }

    private fun parseImapInternalDate(raw: String): Long? {
        if (raw.isBlank()) return null
        val patterns = listOf(
            "dd-MMM-yyyy HH:mm:ss Z",
            "d-MMM-yyyy HH:mm:ss Z"
        )
        patterns.forEach { pattern ->
            runCatching {
                return SimpleDateFormat(pattern, Locale.US).parse(raw)?.time
            }
        }
        return null
    }

    private fun parseRfc2822Date(raw: String): Long? {
        if (raw.isBlank()) return null
        val normalized = raw.replace(Regex("\\s*\\([^)]*\\)$"), "").trim()
        val patterns = listOf(
            "EEE, d MMM yyyy HH:mm:ss Z",
            "d MMM yyyy HH:mm:ss Z",
            "EEE, d MMM yyyy HH:mm:ss z"
        )
        patterns.forEach { pattern ->
            runCatching {
                return SimpleDateFormat(pattern, Locale.US).parse(normalized)?.time
            }
        }
        return null
    }

    private fun quoteImapString(value: String): String {
        val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
        return "\"$escaped\""
    }

    private companion object {
        const val LIT_PREFIX = "\u0000LIT:"
        const val LIT_SUFFIX = "\u0000"
        fun literalToken(index: Int): String = "$LIT_PREFIX$index$LIT_SUFFIX"
    }
}

object ImapMimeParser {

    private val ENCODED_WORD_REGEX = Regex("=\\?([^?\\s]+)\\?([BbQq])\\?([^?\\s]*)\\?=")
    private val ADJACENT_ENCODED_WORDS_WHITESPACE = Regex("(\\?=)\\s+(=\\?)")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]+")

    fun decodeRfc2047(input: String): String {
        if (!input.contains("=?")) return input.trim()
        val normalized = ADJACENT_ENCODED_WORDS_WHITESPACE.replace(input, "$1$2")
        return ENCODED_WORD_REGEX.replace(normalized) { match ->
            val charsetName = match.groupValues[1]
            val encoding = match.groupValues[2].uppercase(Locale.ROOT)
            val payload = match.groupValues[3]
            val charset = safeCharset(charsetName)
            runCatching {
                when (encoding) {
                    "B" -> String(Base64.getDecoder().decode(payload), charset)
                    "Q" -> decodeQuotedPrintable(payload.replace('_', ' ').toByteArray(Charsets.ISO_8859_1), charset)
                    else -> match.value
                }
            }.getOrDefault(match.value)
        }.trim()
    }

    fun parseHeaders(rawHeaderText: String): Map<String, String> {
        val unfolded = rawHeaderText.replace(Regex("\r?\n[ \t]+"), " ")
        val headers = linkedMapOf<String, String>()
        unfolded.lineSequence().forEach { line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val key = line.substring(0, colonIdx).trim().lowercase(Locale.ROOT)
                val value = line.substring(colonIdx + 1).trim()
                headers[key] = value
            }
        }
        return headers
    }

    fun extractReadableBody(rawMimeBytes: ByteArray): String {
        if (rawMimeBytes.isEmpty()) return ""
        val rawAscii = rawMimeBytes.toString(Charsets.ISO_8859_1)

        // Check if this starts with MIME headers (Content-Type / Content-Transfer-Encoding / --boundary)
        val splitIdxCrLf = rawAscii.indexOf("\r\n\r\n")
        val splitIdxLf = rawAscii.indexOf("\n\n")
        val splitIdx: Int
        val sepLen: Int
        when {
            splitIdxCrLf >= 0 && (splitIdxLf < 0 || splitIdxCrLf < splitIdxLf) -> {
                splitIdx = splitIdxCrLf
                sepLen = 4
            }
            splitIdxLf >= 0 -> {
                splitIdx = splitIdxLf
                sepLen = 2
            }
            else -> {
                splitIdx = -1
                sepLen = 0
            }
        }

        if (splitIdx in 1..8192) {
            val headerPart = rawAscii.substring(0, splitIdx)
            val headers = parseHeaders(headerPart)
            if (headers.containsKey("content-type") ||
                headers.containsKey("content-transfer-encoding") ||
                headers.containsKey("from") ||
                headers.containsKey("mime-version")
            ) {
                val bodyBytes = rawMimeBytes.copyOfRange(
                    (splitIdx + sepLen).coerceAtMost(rawMimeBytes.size),
                    rawMimeBytes.size
                )
                return decodeMimeEntity(headers, bodyBytes)
            }
        }

        // Partial <0.4096> BODY[TEXT] snippet without root headers: locate text boundary or clean raw chunk
        if (rawAscii.trimStart().startsWith("--")) {
            val boundaryLine = rawAscii.lineSequence().firstOrNull { it.startsWith("--") }?.trim()
            if (!boundaryLine.isNullOrBlank()) {
                val parts = splitMultipart(rawAscii, boundaryLine.removePrefix("--"))
                if (parts.isNotEmpty()) {
                    val extracted = extractBestFromParts(parts)
                    if (extracted.isNotBlank()) return extracted
                }
            }
        }

        val fallbackText = decodeQuotedPrintable(rawMimeBytes, Charsets.UTF_8)
        return if (looksLikeHtml(fallbackText)) stripHtmlToPlainText(fallbackText) else fallbackText.trim()
    }

    private fun decodeMimeEntity(headers: Map<String, String>, bodyBytes: ByteArray): String {
        val contentType = headers["content-type"].orEmpty().lowercase(Locale.ROOT)
        val transferEncoding = headers["content-transfer-encoding"].orEmpty().trim().lowercase(Locale.ROOT)
        val charset = extractCharsetFromContentType(contentType)

        if (contentType.contains("multipart/")) {
            val boundary = extractBoundary(headers["content-type"].orEmpty())
            if (boundary.isNotBlank()) {
                val parts = splitMultipart(bodyBytes.toString(Charsets.ISO_8859_1), boundary)
                val resolved = extractBestFromParts(parts)
                if (resolved.isNotBlank()) return resolved
            }
        }

        val decodedText = when (transferEncoding) {
            "base64" -> {
                val clean = bodyBytes.toString(Charsets.ISO_8859_1).replace(Regex("\\s+"), "")
                runCatching { String(Base64.getMimeDecoder().decode(clean), charset) }
                    .getOrDefault(bodyBytes.toString(charset))
            }
            "quoted-printable" -> decodeQuotedPrintable(bodyBytes, charset)
            else -> bodyBytes.toString(charset)
        }

        return if (contentType.contains("text/html") || (!contentType.contains("text/plain") && looksLikeHtml(decodedText))) {
            stripHtmlToPlainText(decodedText)
        } else {
            decodedText.replace("\r\n", "\n").trim()
        }
    }

    private fun extractBestFromParts(parts: List<String>): String {
        var htmlCandidate = ""
        for (part in parts) {
            val splitCrLf = part.indexOf("\r\n\r\n")
            val splitLf = part.indexOf("\n\n")
            val splitPos: Int
            val sepLen: Int
            when {
                splitCrLf >= 0 && (splitLf < 0 || splitCrLf < splitLf) -> {
                    splitPos = splitCrLf; sepLen = 4
                }
                splitLf >= 0 -> {
                    splitPos = splitLf; sepLen = 2
                }
                else -> continue
            }
            val headers = parseHeaders(part.substring(0, splitPos))
            val bodyBytes = part.substring(splitPos + sepLen).toByteArray(Charsets.ISO_8859_1)
            val ct = headers["content-type"].orEmpty().lowercase(Locale.ROOT)

            if (ct.contains("multipart/")) {
                val nested = decodeMimeEntity(headers, bodyBytes)
                if (nested.isNotBlank()) return nested
            } else if (ct.contains("text/plain") || ct.isBlank()) {
                val decoded = decodeMimeEntity(headers, bodyBytes)
                if (decoded.isNotBlank()) return decoded
            } else if (ct.contains("text/html") && htmlCandidate.isBlank()) {
                htmlCandidate = decodeMimeEntity(headers, bodyBytes)
            }
        }
        return htmlCandidate
    }

    private fun splitMultipart(rawAscii: String, boundary: String): List<String> {
        val marker = "--$boundary"
        val segments = rawAscii.split(marker)
        if (segments.size <= 1) return emptyList()
        return segments.drop(1)
            .takeWhile { !it.startsWith("--") }
            .map { it.removePrefix("\r\n").removePrefix("\n") }
            .filter { it.isNotBlank() && !it.trimStart().startsWith("--") }
    }

    private fun extractBoundary(contentTypeHeader: String): String {
        val quoted = Regex("boundary=\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(contentTypeHeader)
        if (quoted != null) return quoted.groupValues[1]
        val bare = Regex("boundary=([^;\\s]+)", RegexOption.IGNORE_CASE).find(contentTypeHeader)
        return bare?.groupValues?.getOrNull(1).orEmpty().trim()
    }

    private fun extractCharsetFromContentType(contentType: String): Charset {
        val match = Regex("charset=\"?([^;\"\\s]+)\"?", RegexOption.IGNORE_CASE).find(contentType)
        return safeCharset(match?.groupValues?.getOrNull(1) ?: "UTF-8")
    }

    private fun safeCharset(name: String): Charset =
        runCatching { Charset.forName(name.trim()) }.getOrDefault(Charsets.UTF_8)

    fun decodeQuotedPrintable(input: ByteArray, charset: Charset = Charsets.UTF_8): String {
        val out = ByteArrayOutputStream(input.size)
        var i = 0
        while (i < input.size) {
            val b = input[i].toInt() and 0xFF
            if (b == '='.code) {
                if (i + 1 < input.size && input[i + 1] == '\n'.code.toByte()) {
                    i += 2
                    continue
                }
                if (i + 2 < input.size &&
                    input[i + 1] == '\r'.code.toByte() &&
                    input[i + 2] == '\n'.code.toByte()
                ) {
                    i += 3
                    continue
                }
                if (i + 2 < input.size) {
                    val h1 = hexDigit(input[i + 1].toInt().toChar())
                    val h2 = hexDigit(input[i + 2].toInt().toChar())
                    if (h1 >= 0 && h2 >= 0) {
                        out.write((h1 shl 4) or h2)
                        i += 3
                        continue
                    }
                }
            }
            out.write(b)
            i++
        }
        return out.toString(charset.name())
    }

    private fun hexDigit(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> 10 + (c - 'a')
        in 'A'..'F' -> 10 + (c - 'A')
        else -> -1
    }

    private fun looksLikeHtml(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return lower.contains("<html") ||
            lower.contains("<body") ||
            lower.contains("<div") ||
            lower.contains("<br") ||
            lower.contains("<p>") ||
            lower.contains("<table")
    }

    fun stripHtmlToPlainText(html: String): String {
        var text = html
            .replace(Regex("<(style|script|head)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|li|tr|h[1-6])>", RegexOption.IGNORE_CASE), "\n")
        text = HTML_TAG_REGEX.replace(text, " ")
        text = decodeHtmlEntities(text)
        return text
            .replace("\r\n", "\n")
            .lineSequence()
            .map { MULTI_SPACE_REGEX.replace(it, " ").trim() }
            .filterIndexed { index, line -> line.isNotEmpty() || index > 0 }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        var out = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
        out = Regex("&#(\\d+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code > 0) code.toChar().toString() else ""
        }
        out = Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code > 0) code.toChar().toString() else ""
        }
        return out
    }
}
