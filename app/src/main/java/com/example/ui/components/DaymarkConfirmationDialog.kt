package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlacementScreen
import com.example.ui.theme.LocalDaymarkBrandColors
import com.example.viewmodel.PendingConfirmation

@Composable
fun DaymarkConfirmationDialog(
    confirmation: PendingConfirmation?,
    countdownSummary: String,
    targetDisplayName: String,
    separateScreenLayouts: Boolean = false,
    editingScreen: PlacementScreen = PlacementScreen.HOME,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (confirmation == null) return

    val brand = LocalDaymarkBrandColors.current

    val spec = when (confirmation) {
        is PendingConfirmation.ResumeAutomation -> ConfirmationDialogSpec(
            icon = Icons.Rounded.PlayCircle,
            title = stringResource(R.string.confirm_resume_title),
            body = stringResource(R.string.confirm_resume_body, countdownSummary, targetDisplayName),
            confirmLabel = stringResource(R.string.confirm_resume_action),
            isDestructive = false
        )

        is PendingConfirmation.PauseAutomation -> ConfirmationDialogSpec(
            icon = Icons.Rounded.PauseCircle,
            title = stringResource(R.string.confirm_pause_title),
            body = stringResource(R.string.confirm_pause_body),
            confirmLabel = stringResource(R.string.confirm_pause_action),
            isDestructive = false
        )

        is PendingConfirmation.DeleteSavedEvent -> ConfirmationDialogSpec(
            icon = Icons.Rounded.DeleteOutline,
            title = stringResource(R.string.confirm_delete_event_title),
            body = stringResource(
                R.string.confirm_delete_event_body,
                confirmation.title.ifBlank { "Untitled Event" }
            ),
            confirmLabel = stringResource(R.string.confirm_delete_action),
            isDestructive = true
        )

        is PendingConfirmation.ResetTextLayout -> {
            val (titleRes, bodyRes) = when {
                !separateScreenLayouts -> R.string.confirm_reset_layout_title to R.string.confirm_reset_layout_body
                editingScreen == PlacementScreen.LOCK -> R.string.confirm_reset_lock_layout_title to R.string.confirm_reset_lock_layout_body
                else -> R.string.confirm_reset_home_layout_title to R.string.confirm_reset_home_layout_body
            }
            ConfirmationDialogSpec(
                icon = Icons.Rounded.RestartAlt,
                title = stringResource(titleRes),
                body = stringResource(bodyRes),
                confirmLabel = stringResource(R.string.confirm_reset_action),
                isDestructive = true
            )
        }

        is PendingConfirmation.StartNewEvent -> ConfirmationDialogSpec(
            icon = Icons.Rounded.AddCircleOutline,
            title = stringResource(R.string.confirm_new_event_title),
            body = stringResource(R.string.confirm_new_event_body),
            confirmLabel = stringResource(R.string.confirm_new_event_action),
            isDestructive = false
        )

        is PendingConfirmation.ApplyTemplate -> ConfirmationDialogSpec(
            icon = Icons.Rounded.Palette,
            title = stringResource(R.string.confirm_apply_template_title, confirmation.template.title),
            body = stringResource(R.string.confirm_apply_template_body),
            confirmLabel = stringResource(R.string.confirm_apply_template_action),
            isDestructive = false
        )

        is PendingConfirmation.ApplyWallpaperNow -> ConfirmationDialogSpec(
            icon = Icons.Rounded.Wallpaper,
            title = stringResource(R.string.confirm_apply_wallpaper_title),
            body = stringResource(
                R.string.confirm_apply_wallpaper_body,
                countdownSummary,
                targetDisplayName
            ),
            confirmLabel = stringResource(R.string.confirm_apply_wallpaper_action),
            isDestructive = false
        )
    }

    val iconBg = if (spec.isDestructive) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (spec.isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = brand.glassSurfaceStrong,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = iconBg,
                border = BorderStroke(1.dp, iconTint.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = spec.body,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = if (spec.isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_dialog_confirm_button")
            ) {
                Text(
                    text = spec.confirmLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_dialog_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    )
}

private data class ConfirmationDialogSpec(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val confirmLabel: String,
    val isDestructive: Boolean
)
