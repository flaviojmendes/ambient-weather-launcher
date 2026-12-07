package com.ambient.weatherlauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.NotificationAppCategory
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.formatRelativeTime
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale

@Composable
fun NotificationCard(
    notification: DashboardNotification,
    nowMillis: Long,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = categoryColor(notification.category)
    val locale = currentComposeLocale()
    val strings = rememberAppStrings()
    val view = LocalView.current
    val themeSpec = AmbientColors.currentSpec
    val relativeTime = formatRelativeTime(notification.postTimeMillis, nowMillis, locale)
    val cardShape = RoundedCornerShape(themeSpec.cardCornerRadiusDp.coerceIn(14, 20).dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactileClickable(
                enabled = notification.contentIntent != null,
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(cardShape)
            .background(AmbientColors.GlassCardBg.copy(alpha = 0.78f))
            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.45f), cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.90f))
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = notification.appName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = badgeColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextMuted.copy(alpha = 0.70f)
                )
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextMuted,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = notification.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (notification.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notification.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (notification.isClearable) {
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onDismiss()
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.dismissNotificationContentDesc,
                    tint = AmbientColors.TextMuted.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun NotificationAccessPromptCard(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = rememberAppStrings()
    val themeSpec = AmbientColors.currentSpec
    val view = LocalView.current
    val cardShape = RoundedCornerShape(themeSpec.cardCornerRadiusDp.coerceIn(14, 20).dp)
    val buttonInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AmbientColors.GlassCardBg.copy(alpha = 0.78f))
            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.45f), cardShape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AmbientColors.AccentSky,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.notificationAccessDisabledTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AmbientColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.notificationAccessDisabledSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.TextSecondary.copy(alpha = 0.88f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onOpenSettings()
            },
            interactionSource = buttonInteraction,
            colors = ButtonDefaults.buttonColors(
                containerColor = AmbientColors.AccentSky.copy(alpha = 0.20f),
                contentColor = AmbientColors.TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.tactilePressScale(
                interactionSource = buttonInteraction,
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE
            )
        ) {
            Text(
                text = strings.enableAccessButton,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private fun categoryColor(category: NotificationAppCategory): Color {
    return when (category) {
        NotificationAppCategory.WHATSAPP -> AmbientColors.WhatsAppBadge
        NotificationAppCategory.GMAIL -> AmbientColors.GmailBadge
        NotificationAppCategory.TELEGRAM -> AmbientColors.TelegramBadge
        NotificationAppCategory.OUTLOOK -> AmbientColors.OutlookBadge
        NotificationAppCategory.SLACK -> AmbientColors.SlackBadge
        NotificationAppCategory.OTHER -> AmbientColors.DefaultAppBadge
    }
}
