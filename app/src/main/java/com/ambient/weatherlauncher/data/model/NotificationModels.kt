package com.ambient.weatherlauncher.data.model

import android.app.PendingIntent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.os.Build
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import java.util.Locale

enum class NotificationAppCategory(val displayBadge: String) {
    WHATSAPP("WhatsApp"),
    GMAIL("Gmail"),
    TELEGRAM("Telegram"),
    OUTLOOK("Outlook"),
    SLACK("Slack"),
    OTHER("App")
}

data class DashboardNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val category: NotificationAppCategory,
    val title: String,
    val text: String,
    val postTimeMillis: Long,
    val contentIntent: PendingIntent?,
    val isClearable: Boolean,
    val priorityRank: Int
)

enum class AppCategory(val labelEn: String, val labelPtBr: String) {
    COMMUNICATION("Communication", "Comunicação"),
    MEDIA("Media & Video", "Mídia e Vídeo"),
    PRODUCTIVITY("Productivity", "Produtividade"),
    INTERNET("Internet & Maps", "Internet e Mapas"),
    GAMES("Games", "Jogos"),
    UTILITIES("Tools & Utilities", "Ferramentas"),
    SYSTEM("System & Settings", "Sistema");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

data class LaunchableApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?,
    val category: AppCategory = AppCategory.UTILITIES,
    val versionName: String = "",
    val apkSizeBytes: Long = 0L,
    val firstInstallMillis: Long = 0L,
    val lastUpdateMillis: Long = 0L,
    val isSystemApp: Boolean = false,
    val isUpdatedSystemApp: Boolean = false
) {
    val stableKey: String get() = "$packageName/$activityName"
    val canUninstall: Boolean get() = !isSystemApp || isUpdatedSystemApp
}

fun classifyAppCategory(
    androidCategory: Int,
    packageName: String
): AppCategory {
    val pkg = packageName.lowercase()
    return when {
        pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("slack") ||
            pkg.contains("discord") || pkg.contains("messaging") || pkg.contains("dialer") ||
            pkg.contains("contacts") || pkg.contains("gmail") || pkg.contains("outlook") ||
            pkg.contains("mail") || pkg.contains("teams") || pkg.contains("zoom") ->
            AppCategory.COMMUNICATION

        pkg.contains("chrome") || pkg.contains("firefox") || pkg.contains("browser") ||
            pkg.contains("maps") || pkg.contains("waze") || pkg.contains("earth") ||
            pkg.contains("reddit") ->
            AppCategory.INTERNET

        pkg.contains("spotify") || pkg.contains("youtube") || pkg.contains("netflix") ||
            pkg.contains("music") || pkg.contains("gallery") || pkg.contains("photos") ||
            pkg.contains("camera") || pkg.contains("vlc") || pkg.contains("twitch") ->
            AppCategory.MEDIA

        pkg.contains("docs") || pkg.contains("sheets") || pkg.contains("drive") ||
            pkg.contains("calendar") || pkg.contains("notes") || pkg.contains("keep") ||
            pkg.contains("notion") || pkg.contains("office") || pkg.contains("gemini") ||
            pkg.contains("bard") ->
            AppCategory.PRODUCTIVITY

        pkg.contains("settings") || pkg.contains("vending") || pkg.contains("store") ||
            pkg.contains("myfiles") || pkg.contains("sec.android") || pkg.contains("android.providers") ->
            AppCategory.SYSTEM

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> when (androidCategory) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE ->
                AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_NEWS -> AppCategory.INTERNET
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            else -> AppCategory.UTILITIES
        }

        else -> AppCategory.UTILITIES
    }
}
