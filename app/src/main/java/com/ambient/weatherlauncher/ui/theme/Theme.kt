package com.ambient.weatherlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun AmbientWeatherLauncherTheme(
    content: @Composable () -> Unit
) {
    val activeTheme = AmbientColors.activeTheme
    val colorScheme = remember(activeTheme) {
        val spec = activeTheme.visualSpec()
        darkColorScheme(
            primary = spec.accentPrimary,
            onPrimary = spec.deepBackdrop,
            secondary = spec.accentSecondary,
            onSecondary = spec.deepBackdrop,
            background = spec.deepBackdrop,
            onBackground = spec.textPrimary,
            surface = spec.dialogSurface,
            onSurface = spec.textPrimary,
            surfaceVariant = spec.dialogSurfaceElevated,
            onSurfaceVariant = spec.textSecondary,
            outline = spec.glassBorderStrong,
            outlineVariant = spec.glassBorder,
            error = spec.accentDanger
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AmbientTypography,
        content = content
    )
}
