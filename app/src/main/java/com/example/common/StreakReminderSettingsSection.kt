package com.example.common

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
internal fun StreakReminderSettingsSection(
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val context = LocalContext.current
    val initialPrefs = remember(context) { StreakReminderManager.readPrefs(context) }
    var reminderEnabled by remember { mutableStateOf(initialPrefs.enabled) }
    var reminderHour by remember { mutableIntStateOf(initialPrefs.hourOfDay) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            reminderEnabled = true
            StreakReminderManager.setEnabled(context, true)
        } else {
            permissionDeniedNote = true
            reminderEnabled = false
            StreakReminderManager.setEnabled(context, false)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_evening_reminder_title),
            subtitle = if (permissionDeniedNote) {
                stringResource(R.string.settings_evening_reminder_perm_desc)
            } else {
                stringResource(R.string.settings_evening_reminder_desc)
            },
            checked = reminderEnabled,
            onCheckedChange = { wantEnabled ->
                if (!wantEnabled) {
                    permissionDeniedNote = false
                    reminderEnabled = false
                    StreakReminderManager.setEnabled(context, false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !StreakReminderManager.hasNotificationPermission(context)
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    permissionDeniedNote = false
                    reminderEnabled = true
                    StreakReminderManager.setEnabled(context, true)
                }
            },
            titleColor = titleColor,
            subTextColor = if (permissionDeniedNote) Color(0xFFF59E0B) else subTextColor,
            switchTestTag = "streak_reminder_switch"
        )

        if (reminderEnabled) {
            Text(
                text = stringResource(R.string.settings_reminder_time_title),
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = subTextColor
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StreakReminderManager.AVAILABLE_HOURS.forEach { hour ->
                    ArcadePillButton(
                        label = StreakReminderManager.formatHourLabel(context, hour),
                        selected = reminderHour == hour,
                        isOledMode = effectiveOledMode,
                        onClick = {
                            reminderHour = hour
                            StreakReminderManager.setHour(context, hour)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("streak_reminder_hour_$hour")
                    )
                }
            }
        }
    }
}
