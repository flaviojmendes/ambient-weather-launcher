package com.ambient.weatherlauncher.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ambient.weatherlauncher.data.model.EcosystemTheme

object AmbientColors {
    var activeTheme by mutableStateOf(EcosystemTheme.IOS_LIQUID_GLASS)

    val currentSpec: EcosystemThemeVisualSpec
        get() = activeTheme.visualSpec()

    val DeepNightNavy: Color
        get() = currentSpec.deepBackdrop
    val MidnightSlate: Color
        get() = currentSpec.surfaceSlate
    val TextPrimary: Color
        get() = currentSpec.textPrimary
    val TextSecondary: Color
        get() = currentSpec.textSecondary
    val TextMuted: Color
        get() = currentSpec.textMuted

    val GlassPanelBg: Color
        get() = currentSpec.glassPanelBg
    val GlassCardBg: Color
        get() = currentSpec.glassCardBg
    val GlassCardHighlight: Color
        get() = currentSpec.glassCardHighlight
    val GlassBorder: Color
        get() = currentSpec.glassBorder
    val GlassBorderStrong: Color
        get() = currentSpec.glassBorderStrong

    val SpecularBorderBrush: Brush
        get() = currentSpec.specularBorderBrush

    val AccentSky: Color
        get() = currentSpec.accentPrimary
    val AccentWarm: Color
        get() = currentSpec.accentSecondary
    val AccentDanger: Color
        get() = currentSpec.accentDanger

    val WhatsAppBadge = Color(0xFF25D366)
    val GmailBadge = Color(0xFFEA4335)
    val TelegramBadge = Color(0xFF2AABEE)
    val OutlookBadge = Color(0xFF1A8CFF)
    val SlackBadge = Color(0xFFE01E5A)
    val DefaultAppBadge = Color(0xFF8FA8D6)

    val DialogSurface: Color
        get() = currentSpec.dialogSurface
    val DialogSurfaceElevated: Color
        get() = currentSpec.dialogSurfaceElevated
}
