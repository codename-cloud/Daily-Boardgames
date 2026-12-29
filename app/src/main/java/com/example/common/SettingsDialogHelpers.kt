package com.example.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun ResetStreaksConfirmDialog(
    containerColor: Color,
    titleColor: Color,
    subTextColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        title = {
            Text(
                text = stringResource(R.string.settings_reset_streaks_dialog_title),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_reset_streaks_dialog_body),
                fontSize = 14.sp,
                color = subTextColor
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_reset_daily_streaks_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_reset_daily_streaks_button")
            ) {
                Text(stringResource(R.string.action_reset), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun RestoreBackupConfirmDialog(
    containerColor: Color,
    titleColor: Color,
    subTextColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        title = {
            Text(
                text = stringResource(R.string.settings_restore_backup_dialog_title),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_restore_backup_dialog_body),
                fontSize = 14.sp,
                color = subTextColor
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_restore_backup_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_restore_backup_button")
            ) {
                Text(stringResource(R.string.settings_choose_file), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun SettingsSectionHeader(
    title: String,
    tagKey: String,
    color: Color
) {
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp)
            .testTag("settings_section_$tagKey")
    )
}
