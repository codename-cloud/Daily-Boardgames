package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun SettingsDialog(
    title: String = "Game Settings",
    isHapticsEnabled: Boolean = true,
    isFlagHapticsEnabled: Boolean = true,
    hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    isOledMode: Boolean,
    onToggleMasterHaptics: (Boolean) -> Unit = {},
    onToggleFlagHaptics: (Boolean) -> Unit = {},
    onSelectHapticStrength: (HapticStrength) -> Unit = {},
    onTestFlagHaptic: () -> Unit = {},
    onToggleOledMode: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    isSoundEnabled: Boolean? = null,
    onToggleSound: ((Boolean) -> Unit)? = null,
    showThemeSection: Boolean = false,
    showSoundAndHapticsSection: Boolean = false,
    showFlagHapticsSection: Boolean = false,
    onOpenTutorial: (() -> Unit)? = null,
    tutorialButtonLabel: String = "Watch Tutorial",
    showAppUpdatesOption: Boolean = false,
    onOpenAppUpdates: (() -> Unit)? = null,
    showDailyWinsSelector: Boolean = false,
    dailyWinsGames: Set<GameDestination> = GameDestination.entries.toSet(),
    onToggleDailyWinsGame: ((GameDestination, Boolean) -> Unit)? = null,
    gameOrder: List<GameDestination> = GameDestination.entries,
    onMoveGameOrder: ((GameDestination, Int) -> Unit)? = null,
    showResetStreaksOption: Boolean = false,
    onResetAllDailyStreaks: (() -> Unit)? = null,
    showConfirmRestartOption: Boolean = false,
    confirmRestartInProgress: Boolean = true,
    onToggleConfirmRestart: ((Boolean) -> Unit)? = null,
    gameOptionsContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val isDarkMode = LocalIsDarkTheme.current
    val effectiveOledMode = isDarkMode && isOledMode
    val dialogContainer = if (effectiveOledMode) Color(0xFF121212) else MaterialTheme.colorScheme.surface
    val titleColor = if (effectiveOledMode) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (effectiveOledMode) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
    var showInternalUpdateDialog by remember { mutableStateOf(false) }
    var showResetStreaksConfirm by remember { mutableStateOf(false) }
    var streaksJustReset by remember { mutableStateOf(false) }
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogContainer,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = titleColor
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("haptic_settings_dialog")
            ) {
                var hasPreviousSection = false

                if (gameOptionsContent != null) {
                    gameOptionsContent()
                    hasPreviousSection = true
                }

                if (showThemeSection) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }
                    hasPreviousSection = true

                    // Theme Section: Dark Mode + OLED Pure Black Mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Dark Mode",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = titleColor
                            )
                            Text(
                                text = if (isDarkMode) "Dark slate theme active" else "Light theme active",
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { enabled ->
                                AppSettingsStore.setDarkMode(context, enabled)
                                if (!enabled && isOledMode) {
                                    onToggleOledMode(false)
                                }
                            },
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "OLED Pure Black Mode",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = if (isDarkMode) titleColor else titleColor.copy(alpha = 0.4f)
                            )
                            Text(
                                text = if (isDarkMode) {
                                    "Pure #000000 theme for OLED screens"
                                } else {
                                    "Enable Dark Mode to use OLED Pure Black"
                                },
                                fontSize = 12.sp,
                                color = if (isDarkMode) subTextColor else subTextColor.copy(alpha = 0.35f)
                            )
                        }
                        Switch(
                            checked = effectiveOledMode,
                            onCheckedChange = { enabled ->
                                if (isDarkMode) {
                                    onToggleOledMode(enabled)
                                }
                            },
                            enabled = isDarkMode,
                            modifier = Modifier.testTag("oled_mode_switch")
                        )
                    }
                }

                if (showSoundAndHapticsSection) {
                    if (isSoundEnabled != null && onToggleSound != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        hasPreviousSection = true

                        // Sound Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Sound Effects",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = titleColor
                                )
                                Text(
                                    text = "Play audio cues for moves and wins",
                                    fontSize = 12.sp,
                                    color = subTextColor
                                )
                            }
                            Switch(
                                checked = isSoundEnabled,
                                onCheckedChange = onToggleSound,
                                modifier = Modifier.testTag("sound_enabled_switch")
                            )
                        }
                    }

                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    hasPreviousSection = true

                    // Master Haptics Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Vibrations & Haptics",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = titleColor
                            )
                            Text(
                                text = "Enable all tactile feedback",
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }
                        Switch(
                            checked = isHapticsEnabled,
                            onCheckedChange = onToggleMasterHaptics,
                            modifier = Modifier.testTag("master_haptics_switch")
                        )
                    }
                }

                if (showConfirmRestartOption && onToggleConfirmRestart != null) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    hasPreviousSection = true

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Confirm Game Restart",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = titleColor
                            )
                            Text(
                                text = "Ask before restarting an active game",
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }
                        Switch(
                            checked = confirmRestartInProgress,
                            onCheckedChange = onToggleConfirmRestart,
                            modifier = Modifier.testTag("confirm_restart_switch")
                        )
                    }
                }

                if (showFlagHapticsSection) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    hasPreviousSection = true

                    // Flag Placement Haptic Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Flag Placement Haptic",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = if (isHapticsEnabled) titleColor else titleColor.copy(alpha = 0.4f)
                            )
                            Text(
                                text = "Vibrate when planting or removing a flag",
                                fontSize = 12.sp,
                                color = if (isHapticsEnabled) subTextColor else subTextColor.copy(alpha = 0.35f)
                            )
                        }
                        Switch(
                            checked = isFlagHapticsEnabled,
                            onCheckedChange = onToggleFlagHaptics,
                            enabled = isHapticsEnabled,
                            modifier = Modifier.testTag("flag_haptics_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    // Vibration Strength Selector
                    Text(
                        text = "Vibration Strength",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (isHapticsEnabled && isFlagHapticsEnabled) titleColor else titleColor.copy(alpha = 0.4f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (effectiveOledMode) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            HapticStrength.values().forEach { strength ->
                                val isSelected = hapticStrength == strength
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            enabled = isHapticsEnabled && isFlagHapticsEnabled,
                                            onClick = { onSelectHapticStrength(strength) }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectHapticStrength(strength) },
                                        enabled = isHapticsEnabled && isFlagHapticsEnabled,
                                        modifier = Modifier.testTag("haptic_strength_${strength.name.lowercase()}")
                                    )
                                    Text(
                                        text = strength.label,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                        color = if (isHapticsEnabled && isFlagHapticsEnabled) {
                                            titleColor
                                        } else {
                                            titleColor.copy(alpha = 0.4f)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onTestFlagHaptic,
                        enabled = isHapticsEnabled && isFlagHapticsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_flag_haptic_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Test Flag Vibration (${hapticStrength.label})")
                    }
                }

                if (showDailyWinsSelector && onToggleDailyWinsGame != null) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }
                    hasPreviousSection = true

                    val orderedGames = remember(gameOrder) {
                        val unique = gameOrder.distinct()
                        unique + GameDestination.entries.filterNot { it in unique }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_wins_settings_section"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (onMoveGameOrder != null) "Home Order & Daily Wins" else "Daily Wins Tracker",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = titleColor
                        )
                        Text(
                            text = if (onMoveGameOrder != null) {
                                "Reorder games on the home screen and toggle Daily Wins"
                            } else {
                                "Choose which games count toward Daily Wins & Daily Sweep"
                            },
                            fontSize = 12.sp,
                            color = subTextColor
                        )

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (effectiveOledMode) Color(0xFF1E1E1E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                orderedGames.forEachIndexed { index, game ->
                                    val isIncluded = game in dailyWinsGames
                                    val canToggleOff = !(isIncluded && dailyWinsGames.size <= 1)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = gameTitleFor(game),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 4.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (onMoveGameOrder != null) {
                                                val canMoveUp = index > 0
                                                val canMoveDown = index < orderedGames.lastIndex
                                                IconButton(
                                                    onClick = { onMoveGameOrder(game, -1) },
                                                    enabled = canMoveUp,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .testTag("move_game_up_${game.name.lowercase()}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Move ${gameTitleFor(game)} up",
                                                        tint = if (canMoveUp) titleColor else subTextColor.copy(alpha = 0.28f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onMoveGameOrder(game, 1) },
                                                    enabled = canMoveDown,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .testTag("move_game_down_${game.name.lowercase()}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Move ${gameTitleFor(game)} down",
                                                        tint = if (canMoveDown) titleColor else subTextColor.copy(alpha = 0.28f),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = isIncluded,
                                                enabled = canToggleOff,
                                                onCheckedChange = { checked ->
                                                    onToggleDailyWinsGame(game, checked)
                                                },
                                                modifier = Modifier.testTag("daily_wins_toggle_${game.name.lowercase()}")
                                            )
                                        }
                                    }
                                    if (index < orderedGames.lastIndex) {
                                        HorizontalDivider(
                                            color = subTextColor.copy(alpha = 0.14f)
                                        )
                                    }
                                }
                            }
                        }

                        if (dailyWinsGames.size <= 1) {
                            Text(
                                text = "At least 1 game must remain active.",
                                fontSize = 11.sp,
                                color = subTextColor
                            )
                        }
                    }
                }

                if (onOpenTutorial != null) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }
                    hasPreviousSection = true

                    OutlinedButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_tutorial_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = tutorialButtonLabel,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (showAppUpdatesOption) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }
                    hasPreviousSection = true

                    val hasUpdate = updateState.availableUpdate != null
                    OutlinedButton(
                        onClick = {
                            if (onOpenAppUpdates != null) {
                                onOpenAppUpdates()
                            } else {
                                showInternalUpdateDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_updates_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = if (hasUpdate) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = if (hasUpdate) {
                                "Update Available (${updateState.availableUpdate?.tagOrVersion})"
                            } else {
                                "GitHub Updates (v${BuildConfig.VERSION_NAME})"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (showResetStreaksOption && onResetAllDailyStreaks != null) {
                    if (hasPreviousSection) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }

                    OutlinedButton(
                        onClick = { showResetStreaksConfirm = true },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_all_daily_streaks_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "Reset All Daily Streaks",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (streaksJustReset) {
                        Text(
                            text = "All daily streaks have been reset.",
                            fontSize = 12.sp,
                            color = subTextColor,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("streaks_reset_confirmation_text")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_haptic_settings_button")
            ) {
                Text("Done")
            }
        }
    )

    if (showResetStreaksConfirm && onResetAllDailyStreaks != null) {
        AlertDialog(
            onDismissRequest = { showResetStreaksConfirm = false },
            containerColor = dialogContainer,
            title = {
                Text(
                    text = "Reset All Daily Streaks?",
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            },
            text = {
                Text(
                    text = "This will reset your current daily streaks for all games and Daily Sweep back to 0 while keeping your longest streaks. This cannot be undone.",
                    fontSize = 14.sp,
                    color = subTextColor
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetStreaksConfirm = false },
                    modifier = Modifier.testTag("cancel_reset_daily_streaks_button")
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllDailyStreaks()
                        streaksJustReset = true
                        showResetStreaksConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_reset_daily_streaks_button")
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showInternalUpdateDialog) {
        GitHubUpdateDialog(
            isOledMode = effectiveOledMode,
            onDismiss = { showInternalUpdateDialog = false }
        )
    }
}
