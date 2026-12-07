package com.ambient.weatherlauncher.data.gmail

import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class GmailProfileDto(
    val emailAddress: String = "",
    val messagesTotal: Int = 0,
    val threadsTotal: Int = 0
)

@Serializable
data class GmailLabelDto(
    val id: String = "",
    val messagesTotal: Int = 0,
    val messagesUnread: Int = 0
)

@Serializable
private data class GmailMessageListDto(
    val messages: List<GmailMessageRefDto> = emptyList()
)

@Serializable
private data class GmailMessageRefDto(
    val id: String = "",
    val threadId: String = ""
)

@Serializable
private data class GmailMessageDto(
    val id: String = "",
    val threadId: String = "",
    val labelIds: List<String> = emptyList(),
    val snippet: String = "",
    val internalDate: String = "0",
    val payload: GmailPayloadDto? = null
)

@Serializable
private data class GmailPayloadDto(
    val mimeType: String = "",
    val headers: List<GmailHeaderDto> = emptyList(),
    val body: GmailBodyDto? = null,
    val parts: List<GmailPayloadDto> = emptyList()
)

@Serializable
private data class GmailHeaderDto(
    val name: String = "",
    val value: String = ""
)

@Serializable
private data class GmailBodyDto(
    val size: Int = 0,
    val data: String? = null
)

@Serializable
private data class GmailModifyRequestDto(
    val addLabelIds: List<String> = emptyList(),
    val removeLabelIds: List<String> = emptyList()
)

@Serializable
private data class GmailBatchModifyRequestDto(
    val ids: List<String>,
    val addLabelIds: List<String> = emptyList(),
    val removeLabelIds: List<String> = emptyList()
)

@Serializable
data class OAuthTokenResponseDto(
    val access_token: String = "",
    val expires_in: Long = 3600L,
    val refresh_token: String? = null,
    val scope: String = "",
    val token_type: String = ""
)

data class GmailApiBatchResult(
    val emailAddress: String,
    val messages: List<GmailMessageItem>,
    val unreadCount: Int
)

class GmailApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun fetchProfile(accessToken: String): GmailProfileDto = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://gmail.googleapis.com/gmail/v1/users/me/profile")
            .header("Authorization", "Bearer $accessToken")
            .build()
        executeJson(req)
    }

    suspend fun fetchInboxUnreadCount(accessToken: String): Int = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://gmail.googleapis.com/gmail/v1/users/me/labels/INBOX")
            .header("Authorization", "Bearer $accessToken")
            .build()
        val label: GmailLabelDto = executeJson(req)
        label.messagesUnread
    }

    suspend fun fetchInboxMessages(
        config: GmailAccountConfig,
        accessToken: String,
        maxResults: Int = 28
    ): GmailApiBatchResult = withContext(Dispatchers.IO) {
        val profile = fetchProfile(accessToken)
        val resolvedEmail = profile.emailAddress.ifBlank { config.email }
        val inboxUnread = runCatching { fetchInboxUnreadCount(accessToken) }.getOrNull()

        val listReq = Request.Builder()
            .url("https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=$maxResults&labelIds=INBOX")
            .header("Authorization", "Bearer $accessToken")
            .build()
        val listDto: GmailMessageListDto = executeJson(listReq)

        val semaphore = Semaphore(6)
        val details = coroutineScope {
            listDto.messages.map { ref ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        runCatching {
                            val msgReq = Request.Builder()
                                .url(
                                    "https://gmail.googleapis.com/gmail/v1/users/me/messages/${ref.id}" +
                                        "?format=metadata&metadataHeaders=From&metadataHeaders=Subject&metadataHeaders=Date"
                                )
                                .header("Authorization", "Bearer $accessToken")
                                .build()
                            val dto: GmailMessageDto = executeJson(msgReq)
                            mapDtoToMessageItem(dto, config.id, resolvedEmail)
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull()
        }.sortedByDescending { it.timestampMillis }

        GmailApiBatchResult(
            emailAddress = resolvedEmail,
            messages = details,
            unreadCount = inboxUnread ?: details.count { it.isUnread }
        )
    }

    suspend fun fetchFullMessageBody(accessToken: String, messageId: String): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/$messageId?format=full")
                .header("Authorization", "Bearer $accessToken")
                .build()
            val dto: GmailMessageDto = executeJson(req)
            val extracted = dto.payload?.let(::extractBodyText).orEmpty()
            extracted.ifBlank { decodeHtmlEntitiesQuick(dto.snippet) }
        }

    suspend fun modifyLabels(
        accessToken: String,
        messageId: String,
        addLabels: List<String> = emptyList(),
        removeLabels: List<String> = emptyList()
    ) = withContext(Dispatchers.IO) {
        val bodyJson = json.encodeToString(GmailModifyRequestDto(addLabels, removeLabels))
        val req = Request.Builder()
            .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/$messageId/modify")
            .header("Authorization", "Bearer $accessToken")
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                throw IllegalStateException("Gmail API HTTP ${resp.code}: ${errBody.take(160)}")
            }
        }
    }

    suspend fun batchModifyRemoveLabel(
        accessToken: String,
        messageIds: List<String>,
        labelId: String = "UNREAD"
    ) = withContext(Dispatchers.IO) {
        val cleanIds = messageIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return@withContext

        cleanIds.chunked(500).forEach { chunk ->
            val bodyJson = json.encodeToString(
                GmailBatchModifyRequestDto(
                    ids = chunk,
                    removeLabelIds = listOf(labelId)
                )
            )
            val req = Request.Builder()
                .url("https://gmail.googleapis.com/gmail/v1/users/me/messages/batchModify")
                .header("Authorization", "Bearer $accessToken")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errBody = resp.body?.string().orEmpty()
                    throw IllegalStateException("Gmail API HTTP ${resp.code}: ${errBody.take(160)}")
                }
            }
        }
    }

    suspend fun exchangeAuthorizationCode(
        clientId: String,
        clientSecret: String,
        code: String,
        codeVerifier: String,
        redirectUri: String
    ): OAuthTokenResponseDto = withContext(Dispatchers.IO) {
        val formBuilder = FormBody.Builder()
            .add("client_id", clientId.trim())
            .add("code", code.trim())
            .add("code_verifier", codeVerifier)
            .add("redirect_uri", redirectUri)
            .add("grant_type", "authorization_code")
        if (clientSecret.isNotBlank()) {
            formBuilder.add("client_secret", clientSecret.trim())
        }
        val req = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(formBuilder.build())
            .build()
        executeJson(req)
    }

    suspend fun refreshAccessToken(
        clientId: String,
        clientSecret: String,
        refreshToken: String
    ): OAuthTokenResponseDto = withContext(Dispatchers.IO) {
        val formBuilder = FormBody.Builder()
            .add("client_id", clientId.trim())
            .add("refresh_token", refreshToken.trim())
            .add("grant_type", "refresh_token")
        if (clientSecret.isNotBlank()) {
            formBuilder.add("client_secret", clientSecret.trim())
        }
        val req = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(formBuilder.build())
            .build()
        executeJson(req)
    }

    private inline fun <reified T> executeJson(request: Request): T {
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = raw.ifBlank { "HTTP ${resp.code}" }
                throw IllegalStateException("HTTP ${resp.code}: ${msg.take(220)}")
            }
            return json.decodeFromString(raw)
        }
    }

    private fun mapDtoToMessageItem(
        dto: GmailMessageDto,
        accountId: String,
        accountEmail: String
    ): GmailMessageItem {
        val headers = dto.payload?.headers.orEmpty()
        val rawFrom = headers.firstOrNull { it.name.equals("From", ignoreCase = true) }?.value.orEmpty()
        val (senderName, senderEmail) = GmailLogic.parseSenderHeader(ImapMimeParser.decodeRfc2047(rawFrom))
        val subject = headers.firstOrNull { it.name.equals("Subject", ignoreCase = true) }?.value
            ?.let(ImapMimeParser::decodeRfc2047)
            ?.ifBlank { "(Sem assunto)" }
            ?: "(Sem assunto)"
        val snippet = decodeHtmlEntitiesQuick(dto.snippet).trim()
        val timestampMillis = dto.internalDate.toLongOrNull() ?: System.currentTimeMillis()
        val labels = dto.labelIds

        return GmailMessageItem(
            id = "oauth:$accountId:${dto.id}",
            accountId = accountId,
            accountEmail = accountEmail,
            remoteId = dto.id,
            threadId = dto.threadId,
            senderName = senderName,
            senderEmail = senderEmail,
            subject = subject,
            snippet = snippet,
            bodyPreview = snippet,
            timestampMillis = timestampMillis,
            isUnread = labels.any { it.equals("UNREAD", ignoreCase = true) },
            isStarred = labels.any { it.equals("STARRED", ignoreCase = true) },
            isImportant = labels.any { it.equals("IMPORTANT", ignoreCase = true) },
            labels = labels,
            source = GmailSyncSource.GMAIL_API_OAUTH
        )
    }

    private fun extractBodyText(payload: GmailPayloadDto): String {
        val plain = findMimePartData(payload, "text/plain")
        if (!plain.isNullOrBlank()) return plain.trim()
        val html = findMimePartData(payload, "text/html")
        if (!html.isNullOrBlank()) return ImapMimeParser.stripHtmlToPlainText(html)
        return ""
    }

    private fun findMimePartData(payload: GmailPayloadDto, targetMime: String): String? {
        if (payload.mimeType.equals(targetMime, ignoreCase = true)) {
            val encoded = payload.body?.data
            if (!encoded.isNullOrBlank()) {
                return decodeBase64Url(encoded)
            }
        }
        payload.parts.forEach { child ->
            val found = findMimePartData(child, targetMime)
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private fun decodeBase64Url(encoded: String): String {
        return runCatching {
            val bytes = Base64.getUrlDecoder().decode(encoded.trim())
            String(bytes, StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    private fun decodeHtmlEntitiesQuick(text: String): String {
        return text
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}

class GmailOAuthPkceSession(
    val serverSocket: ServerSocket,
    val redirectUri: String,
    val authUrl: String,
    val codeVerifier: String,
    val expectedState: String
) {
    suspend fun awaitAuthCodeAndRespond(): String = withContext(Dispatchers.IO) {
        serverSocket.soTimeout = 180_000
        try {
            serverSocket.accept().use { client ->
                client.soTimeout = 5_000
                val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                val requestLine = reader.readLine().orEmpty()
                val rawTarget = requestLine.split(' ').getOrNull(1).orEmpty()
                val queryParams = parseQueryParams(rawTarget)

                val errorParam = queryParams["error"]
                val codeParam = queryParams["code"]
                val stateParam = queryParams["state"]

                val isSuccess = errorParam == null &&
                    !codeParam.isNullOrBlank() &&
                    stateParam == expectedState

                val htmlBody = if (isSuccess) {
                    """
                    <!doctype html>
                    <html>
                    <head>
                      <meta charset="utf-8" />
                      <meta name="viewport" content="width=device-width,initial-scale=1" />
                      <meta http-equiv="refresh" content="1;url=weatherlauncher://oauth-done" />
                      <title>Gmail Conectado</title>
                      <style>
                        body{margin:0;font-family:sans-serif;background:#071022;color:#f3f7ff;display:flex;align-items:center;justify-content:center;min-height:100vh;text-align:center;padding:24px;}
                        .card{background:#0f1c36;border:1px solid #2b4570;border-radius:20px;padding:28px;max-width:380px;}
                        .btn{display:inline-block;margin-top:16px;padding:12px 20px;border-radius:12px;background:#38bdf8;color:#041022;font-weight:700;text-decoration:none;}
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h2>Gmail autorizado</h2>
                        <p>Voltando para o Weather Launcher...</p>
                        <a class="btn" href="weatherlauncher://oauth-done">Voltar ao Launcher</a>
                      </div>
                    </body>
                    </html>
                    """.trimIndent()
                } else {
                    """
                    <!doctype html>
                    <html><body style="font-family:sans-serif;background:#071022;color:#f3f7ff;padding:32px;text-align:center;">
                    <h2>Autorização não concluída</h2>
                    <p>${errorParam ?: "Código ausente ou estado inválido"}</p>
                    <a href="weatherlauncher://oauth-done" style="color:#38bdf8;">Voltar ao Launcher</a>
                    </body></html>
                    """.trimIndent()
                }

                val htmlBytes = htmlBody.toByteArray(StandardCharsets.UTF_8)
                val response = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: text/html; charset=UTF-8\r\n")
                    append("Content-Length: ${htmlBytes.size}\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(StandardCharsets.US_ASCII)

                client.getOutputStream().apply {
                    write(response)
                    write(htmlBytes)
                    flush()
                }

                if (!errorParam.isNullOrBlank()) {
                    throw IllegalStateException("Google OAuth error: $errorParam")
                }
                if (stateParam != expectedState) {
                    throw IllegalStateException("OAuth state mismatch")
                }
                codeParam?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Authorization code not returned by Google")
            }
        } catch (_: SocketTimeoutException) {
            throw IllegalStateException("Tempo esgotado aguardando autorização no navegador")
        } finally {
            closeQuietly()
        }
    }

    fun closeQuietly() {
        runCatching { serverSocket.close() }
    }

    companion object {
        private const val VERIFIER_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

        fun create(clientId: String): GmailOAuthPkceSession {
            val cleanClientId = clientId.trim()
            require(cleanClientId.isNotBlank()) { "OAuth Client ID is required" }

            val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
            val redirectUri = "http://127.0.0.1:${socket.localPort}/oauth2redirect"
            val random = SecureRandom()
            val codeVerifier = buildString(64) {
                repeat(64) {
                    append(VERIFIER_CHARS[random.nextInt(VERIFIER_CHARS.length)])
                }
            }
            val state = buildString(32) {
                repeat(32) {
                    append(VERIFIER_CHARS[random.nextInt(VERIFIER_CHARS.length)])
                }
            }
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(codeVerifier.toByteArray(StandardCharsets.US_ASCII))
            val codeChallenge = Base64.getUrlEncoder().withoutPadding().encodeToString(digest)

            val enc: (String) -> String = { URLEncoder.encode(it, StandardCharsets.UTF_8.name()) }
            val scopes = "https://www.googleapis.com/auth/gmail.modify https://www.googleapis.com/auth/userinfo.email"
            val authUrl = "https://accounts.google.com/o/oauth2/v2/auth" +
                "?client_id=${enc(cleanClientId)}" +
                "&redirect_uri=${enc(redirectUri)}" +
                "&response_type=code" +
                "&scope=${enc(scopes)}" +
                "&code_challenge=${enc(codeChallenge)}" +
                "&code_challenge_method=S256" +
                "&state=${enc(state)}" +
                "&access_type=offline" +
                "&prompt=consent"

            return GmailOAuthPkceSession(
                serverSocket = socket,
                redirectUri = redirectUri,
                authUrl = authUrl,
                codeVerifier = codeVerifier,
                expectedState = state
            )
        }

        private fun parseQueryParams(rawTarget: String): Map<String, String> {
            val query = rawTarget.substringAfter('?', "")
            if (query.isBlank()) return emptyMap()
            return query.split('&')
                .mapNotNull { pair ->
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx <= 0) return@mapNotNull null
                    val k = URLDecoder.decode(pair.substring(0, eqIdx), StandardCharsets.UTF_8.name())
                    val v = URLDecoder.decode(pair.substring(eqIdx + 1), StandardCharsets.UTF_8.name())
                    k to v
                }
                .toMap()
        }
    }
}
