package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.gmail.ImapMimeParser
import com.ambient.weatherlauncher.data.model.GmailAccountAuthType
import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailFilterTab
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import com.ambient.weatherlauncher.data.model.LiveGmailInboxLine
import com.ambient.weatherlauncher.data.model.LiveGmailNotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class GmailLogicAndMimeParserTest {

    @Test
    fun `rfc2047 decodes utf8 base64 and quoted printable headers cleanly`() {
        val b64 = "=?UTF-8?B?Q29uZmlybWHDp8OjbyBkZSBQYWdhbWVudG8=?="
        assertEquals("Confirmação de Pagamento", ImapMimeParser.decodeRfc2047(b64))

        val qp = "=?UTF-8?Q?Ol=C3=A1_Fl=C3=A1vio=2C_resumo_do_dia?="
        assertEquals("Olá Flávio, resumo do dia", ImapMimeParser.decodeRfc2047(qp))
    }

    @Test
    fun `mime parser prefers plain text part and falls back cleanly to html`() {
        val multipartRaw = """
            Content-Type: multipart/alternative; boundary="bnd_test_123"

            --bnd_test_123
            Content-Type: text/plain; charset=UTF-8
            Content-Transfer-Encoding: quoted-printable

            Bom dia Fl=C3=A1vio,=0ASua fatura chegou.

            --bnd_test_123
            Content-Type: text/html; charset=UTF-8

            <html><body><p>HTML Ignored</p></body></html>
            --bnd_test_123--
        """.trimIndent().toByteArray(StandardCharsets.ISO_8859_1)

        val body = ImapMimeParser.extractReadableBody(multipartRaw)
        assertTrue(body.contains("Bom dia Flávio"))
        assertTrue(body.contains("Sua fatura chegou."))
        assertFalse(body.contains("HTML Ignored"))

        val htmlOnlyRaw = """
            Content-Type: text/html; charset=UTF-8

            <html><head><style>.x{color:red;}</style></head><body><div>Olá &amp; bem-vindo!</div><p>Código: <b>482910</b></p></body></html>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val stripped = ImapMimeParser.extractReadableBody(htmlOnlyRaw)
        assertTrue(stripped.contains("Olá & bem-vindo!"))
        assertTrue(stripped.contains("Código: 482910"))
        assertFalse(stripped.contains("<style>"))
    }

    @Test
    fun `parseSenderHeader extracts display name and lowercase email`() {
        val (name1, email1) = GmailLogic.parseSenderHeader("\"Developers iFood\" <dev@IFOOD.com.br>")
        assertEquals("Developers iFood", name1)
        assertEquals("dev@ifood.com.br", email1)

        val (name2, email2) = GmailLogic.parseSenderHeader("<alerts@github.com>")
        assertEquals("Alerts", name2)
        assertEquals("alerts@github.com", email2)
    }

    @Test
    fun `merge notification feed skips notification duplicates for actively synced accounts`() {
        val syncedAcc = GmailAccountConfig(
            id = "imap_1",
            email = "flavio@gmail.com",
            authType = GmailAccountAuthType.IMAP_APP_PASSWORD,
            lastSyncedMillis = 1_700_000_000_000L
        )
        val live = listOf(
            LiveGmailNotificationItem(
                key = "k1",
                accountEmail = "flavio@gmail.com",
                senderName = "GitHub",
                subject = "PR #42 merged",
                snippet = "Looks good",
                postTimeMillis = 10_000L,
                isGroupSummary = false
            ),
            LiveGmailNotificationItem(
                key = "k2",
                accountEmail = "trabalho@gmail.com",
                senderName = "Summary",
                subject = "2 unread",
                snippet = "",
                postTimeMillis = 20_000L,
                isGroupSummary = true,
                inboxLines = listOf(
                    LiveGmailInboxLine("shJobs", "New Head of Engineering roles", "shJobs  New Head of Engineering roles")
                )
            )
        )

        val (visible, archive) = GmailLogic.mergeNotificationFeedWithArchive(
            liveFeed = live,
            persistedNotificationMessages = emptyList(),
            syncedRemoteAccounts = listOf(syncedAcc),
            includeNotificationStream = true
        )

        // flavio@gmail.com is already remotely synced via IMAP, so visible notification feed shows trabalho@gmail.com
        assertEquals(2, archive.size)
        assertEquals(1, visible.size)
        assertEquals("trabalho@gmail.com", visible.first().accountEmail)
        assertEquals("shJobs", visible.first().senderName)
    }

    @Test
    fun `filter and sort respects unread starred primary updates and search`() {
        val messages = listOf(
            GmailMessageItem(
                id = "m1",
                accountEmail = "pessoal@gmail.com",
                senderName = "Nubank",
                senderEmail = "fatura@nubank.com.br",
                subject = "Sua fatura fechou",
                timestampMillis = 3000L,
                isUnread = true,
                isStarred = true,
                labels = listOf("INBOX", "UNREAD", "STARRED", "CATEGORY_UPDATES"),
                source = GmailSyncSource.GMAIL_API_OAUTH
            ),
            GmailMessageItem(
                id = "m2",
                accountEmail = "trabalho@gmail.com",
                senderName = "Ana Silva",
                senderEmail = "ana@empresa.com",
                subject = "Reunião 10h",
                timestampMillis = 5000L,
                isUnread = false,
                isStarred = false,
                labels = listOf("INBOX", "CATEGORY_PERSONAL"),
                source = GmailSyncSource.IMAP_TLS
            )
        )

        assertEquals(listOf("m2", "m1"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.ALL, null).map { it.id })
        assertEquals(listOf("m1"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.UNREAD, null).map { it.id })
        assertEquals(listOf("m1"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.STARRED, null).map { it.id })
        assertEquals(listOf("m2"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.PRIMARY, null).map { it.id })
        assertEquals(listOf("m1"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.UPDATES_PROMOS, null).map { it.id })
        assertEquals(listOf("m2"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.ALL, "TRABALHO@gmail.com").map { it.id })
        assertEquals(listOf("m1"), GmailLogic.filterAndSortMessages(messages, GmailFilterTab.ALL, null, "fatura").map { it.id })
    }

    @Test
    fun `merge notification feed preserves read state for already read messages`() {
        val live = listOf(
            LiveGmailNotificationItem(
                key = "k1",
                accountEmail = "trabalho@gmail.com",
                senderName = "GitHub",
                subject = "PR #42 merged",
                snippet = "Looks good",
                postTimeMillis = 10_000L,
                isGroupSummary = false
            )
        )
        val (_, initialArchive) = GmailLogic.mergeNotificationFeedWithArchive(
            liveFeed = live,
            persistedNotificationMessages = emptyList(),
            syncedRemoteAccounts = emptyList(),
            includeNotificationStream = true
        )
        val markedReadArchive = initialArchive.map {
            it.copy(
                isUnread = false,
                labels = it.labels.filterNot { lbl -> lbl.equals("UNREAD", ignoreCase = true) }
            )
        }

        val (visibleAfterReingest, archiveAfterReingest) = GmailLogic.mergeNotificationFeedWithArchive(
            liveFeed = live,
            persistedNotificationMessages = markedReadArchive,
            syncedRemoteAccounts = emptyList(),
            includeNotificationStream = true
        )

        assertEquals(1, visibleAfterReingest.size)
        assertFalse(visibleAfterReingest.first().isUnread)
        assertFalse(visibleAfterReingest.first().labels.contains("UNREAD"))
        assertFalse(archiveAfterReingest.first().isUnread)
    }
}
