package com.example.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: ((ThemeMode) -> Unit)? = null,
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
    showCompactHomeCardsOption: Boolean = false,
    compactHomeCards: Boolean = false,
    onToggleCompactHomeCards: ((Boolean) -> Unit)? = null,
    singleTapAutoMove: Boolean = false,
    onToggleSingleTapAutoMove: ((Boolean) -> Unit)? = null,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    onSelectCardBackTheme: ((CardBackTheme) -> Unit)? = null,
    tableFelt: CardTableFelt = CardTableFelt.DEFAULT,
    onSelectTableFelt: ((CardTableFelt) -> Unit)? = null,
    useCategorizedAppLanding: Boolean = false,
    showAppIconSelector: Boolean = false,
    selectedAppIcon: AppLauncherIcon = AppLauncherIcon.MEDALLION,
    onSelectAppIcon: ((AppLauncherIcon) -> Unit)? = null,
    isTimerEnabled: Boolean? = null,
    onToggleTimer: ((Boolean) -> Unit)? = null,
    isLeftCounterEnabled: Boolean? = null,
    onToggleLeftCounter: ((Boolean) -> Unit)? = null,
    leftCounterSettingTitle: String = "Show Counter",
    gameOptionsContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val forcedCompactCardsByFontScale = LocalDensity.current.fontScale >= COMPACT_CARDS_FONT_SCALE_THRESHOLD
    val isDarkMode = LocalIsDarkTheme.current
    val effectiveOledMode = isDarkMode && isOledMode
    val dialogContainer = if (effectiveOledMode) Color(0xFF121212) else MaterialTheme.colorScheme.surface
    val titleColor = if (effectiveOledMode) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (effectiveOledMode) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
    var showInternalUpdateDialog by remember { mutableStateOf(false) }
    var showResetStreaksConfirm by remember { mutableStateOf(false) }
    var streaksJustReset by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf(AppSettingsPage.LANDING) }
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()

    if (useCategorizedAppLanding && currentPage != AppSettingsPage.LANDING) {
        BackHandler {
            currentPage = AppSettingsPage.LANDING
        }
    }

    val headerTitle = when {
        !useCategorizedAppLanding -> title
        currentPage == AppSettingsPage.LOOK_AND_FEEL -> "Look and Feel"
        currentPage == AppSettingsPage.HOME_AND_GAMES -> "Home and Games"
        else -> title
    }

    val openUpdates: () -> Unit = {
        if (onOpenAppUpdates != null) {
            onOpenAppUpdates()
        } else {
            showInternalUpdateDialog = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogContainer,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (useCategorizedAppLanding && currentPage != AppSettingsPage.LANDING) {
                    IconButton(
                        onClick = { currentPage = AppSettingsPage.LANDING },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to $title",
                            tint = titleColor
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = headerTitle,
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
                if (useCategorizedAppLanding) {
                    when (currentPage) {
                        AppSettingsPage.LANDING -> {
                            val folderCardColor = if (effectiveOledMode) {
                                Color(0xFF1A1A1A)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppSettingsFolderCard(
                                    title = "Look and Feel",
                                    subtitle = "Theme, layout, sound, haptics & icon",
                                    icon = Icons.Default.Palette,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    containerColor = folderCardColor,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    testTag = "settings_folder_look_and_feel",
                                    onClick = { currentPage = AppSettingsPage.LOOK_AND_FEEL }
                                )

                                AppSettingsFolderCard(
                                    title = "Home and Games",
                                    subtitle = "Restart prompt, home order, daily wins & streaks",
                                    icon = Icons.Default.SportsEsports,
                                    iconTint = MaterialTheme.colorScheme.tertiary,
                                    containerColor = folderCardColor,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    testTag = "settings_folder_home_and_games",
                                    onClick = { currentPage = AppSettingsPage.HOME_AND_GAMES }
                                )

                                if (onOpenTutorial != null || showAppUpdatesOption) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }

                                if (onOpenTutorial != null) {
                                    TutorialActionButton(
                                        label = tutorialButtonLabel,
                                        onClick = onOpenTutorial
                                    )
                                }

                                if (showAppUpdatesOption) {
                                    AppUpdatesActionButton(
                                        availableTag = updateState.availableUpdate?.tagOrVersion,
                                        onClick = openUpdates
                                    )
                                }
                            }
                        }

                        AppSettingsPage.LOOK_AND_FEEL -> {
                            var hasPrevious = false
                            if (showThemeSection) {
                                ThemeSettingsSection(
                                    themeMode = themeMode,
                                    isOledMode = isOledMode,
                                    onSelectThemeMode = onSelectThemeMode
                                        ?: { mode -> AppSettingsStore.setThemeMode(context, mode) },
                                    onToggleOledMode = onToggleOledMode,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor
                                )
                                hasPrevious = true
                            }

                            if (showCompactHomeCardsOption && onToggleCompactHomeCards != null) {
                                if (hasPrevious) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                }
                                SettingsSwitchRow(
                                    title = "Compact List Cards",
                                    subtitle = if (forcedCompactCardsByFontScale) {
                                        "System font size is too large to disable Compact List Cards."
                                    } else {
                                        "Show single-row game cards on the home screen"
                                    },
                                    checked = forcedCompactCardsByFontScale || compactHomeCards,
                                    onCheckedChange = { enabled ->
                                        if (!forcedCompactCardsByFontScale) {
                                            onToggleCompactHomeCards(enabled)
                                        }
                                    },
                                    enabled = !forcedCompactCardsByFontScale,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    switchTestTag = "compact_home_cards_switch"
                                )
                                hasPrevious = true
                            }

                            if (showSoundAndHapticsSection) {
                                SoundAndMasterHapticsSection(
                                    isSoundEnabled = isSoundEnabled,
                                    onToggleSound = onToggleSound,
                                    isHapticsEnabled = isHapticsEnabled,
                                    onToggleMasterHaptics = onToggleMasterHaptics,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    leadingDivider = hasPrevious
                                )
                                hasPrevious = true
                            }

                            if (onToggleSingleTapAutoMove != null) {
                                if (hasPrevious) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                }
                                SettingsSwitchRow(
                                    title = "Single-Tap Auto-Move",
                                    subtitle = "Instantly move cards to foundations or tableau with a single tap",
                                    checked = singleTapAutoMove,
                                    onCheckedChange = onToggleSingleTapAutoMove,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    switchTestTag = "single_tap_auto_move_switch"
                                )
                                hasPrevious = true
                            }

                            if (showAppIconSelector && onSelectAppIcon != null) {
                                if (hasPrevious) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                                }
                                AppIconSelectorSection(
                                    selectedIcon = selectedAppIcon,
                                    onSelectIcon = onSelectAppIcon,
                                    effectiveOledMode = effectiveOledMode,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor
                                )
                            }
                        }

                        AppSettingsPage.HOME_AND_GAMES -> {
                            var hasPrevious = false
                            if (showConfirmRestartOption && onToggleConfirmRestart != null) {
                                SettingsSwitchRow(
                                    title = "Confirm Game Restart",
                                    subtitle = "Ask before restarting an active game",
                                    checked = confirmRestartInProgress,
                                    onCheckedChange = onToggleConfirmRestart,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor,
                                    switchTestTag = "confirm_restart_switch"
                                )
                                hasPrevious = true
                            }

                            if (showDailyWinsSelector && onToggleDailyWinsGame != null) {
                                if (hasPrevious) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                                }
                                HomeOrderAndDailyWinsSection(
                                    gameOrder = gameOrder,
                                    dailyWinsGames = dailyWinsGames,
                                    onToggleDailyWinsGame = onToggleDailyWinsGame,
                                    onMoveGameOrder = onMoveGameOrder,
                                    effectiveOledMode = effectiveOledMode,
                                    titleColor = titleColor,
                                    subTextColor = subTextColor
                                )
                                hasPrevious = true
                            }

                            if (showResetStreaksOption && onResetAllDailyStreaks != null) {
                                if (hasPrevious) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                                }
                                ResetDailyStreaksSection(
                                    streaksJustReset = streaksJustReset,
                                    subTextColor = subTextColor,
                                    onRequestConfirm = { showResetStreaksConfirm = true }
                                )
                            }
                        }
                    }
                } else {
                    var hasPreviousSection = false

                    if (gameOptionsContent != null) {
                        gameOptionsContent()
                        hasPreviousSection = true
                    }

                    val hasTimerToggle = isTimerEnabled != null && onToggleTimer != null
                    val hasLeftCounterToggle = isLeftCounterEnabled != null && onToggleLeftCounter != null
                    if (hasTimerToggle || hasLeftCounterToggle) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        hasPreviousSection = true
                        if (isTimerEnabled != null && onToggleTimer != null) {
                            SettingsSwitchRow(
                                title = "Show Timer",
                                subtitle = null,
                                checked = isTimerEnabled,
                                onCheckedChange = onToggleTimer,
                                titleColor = titleColor,
                                subTextColor = subTextColor,
                                switchTestTag = "game_timer_switch"
                            )
                        }
                        if (isLeftCounterEnabled != null && onToggleLeftCounter != null) {
                            SettingsSwitchRow(
                                title = leftCounterSettingTitle,
                                subtitle = null,
                                checked = isLeftCounterEnabled,
                                onCheckedChange = onToggleLeftCounter,
                                titleColor = titleColor,
                                subTextColor = subTextColor,
                                switchTestTag = "game_left_counter_switch"
                            )
                        }
                    }

                    if (onToggleSingleTapAutoMove != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = "Single-Tap Auto-Move",
                            subtitle = "Instantly move cards to foundations or tableau with a single tap",
                            checked = singleTapAutoMove,
                            onCheckedChange = onToggleSingleTapAutoMove,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "single_tap_auto_move_switch"
                        )
                    }

                    if (onSelectCardBackTheme != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        CardBackThemeSelectorSection(
                            selectedTheme = cardBackTheme,
                            onSelectTheme = onSelectCardBackTheme,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (onSelectTableFelt != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        CardTableFeltSelectorSection(
                            selectedFelt = tableFelt,
                            onSelectFelt = onSelectTableFelt,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (showThemeSection) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        ThemeSettingsSection(
                            themeMode = themeMode,
                            isOledMode = isOledMode,
                            onSelectThemeMode = onSelectThemeMode
                                ?: { mode -> AppSettingsStore.setThemeMode(context, mode) },
                            onToggleOledMode = onToggleOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (showCompactHomeCardsOption && onToggleCompactHomeCards != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = "Compact List Cards",
                            subtitle = if (forcedCompactCardsByFontScale) {
                                "System font size is too large to disable Compact List Cards."
                            } else {
                                "Show single-row game cards on the home screen"
                            },
                            checked = forcedCompactCardsByFontScale || compactHomeCards,
                            onCheckedChange = { enabled ->
                                if (!forcedCompactCardsByFontScale) {
                                    onToggleCompactHomeCards(enabled)
                                }
                            },
                            enabled = !forcedCompactCardsByFontScale,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "compact_home_cards_switch"
                        )
                    }

                    if (showSoundAndHapticsSection) {
                        SoundAndMasterHapticsSection(
                            isSoundEnabled = isSoundEnabled,
                            onToggleSound = onToggleSound,
                            isHapticsEnabled = isHapticsEnabled,
                            onToggleMasterHaptics = onToggleMasterHaptics,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            leadingDivider = hasPreviousSection
                        )
                        hasPreviousSection = true
                    }

                    if (showAppIconSelector && onSelectAppIcon != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        AppIconSelectorSection(
                            selectedIcon = selectedAppIcon,
                            onSelectIcon = onSelectAppIcon,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (showConfirmRestartOption && onToggleConfirmRestart != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = "Confirm Game Restart",
                            subtitle = "Ask before restarting an active game",
                            checked = confirmRestartInProgress,
                            onCheckedChange = onToggleConfirmRestart,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "confirm_restart_switch"
                        )
                    }

                    if (showFlagHapticsSection) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                        hasPreviousSection = true

                        SettingsSwitchRow(
                            title = "Flag Placement Haptic",
                            subtitle = "Vibrate when planting or removing a flag",
                            checked = isFlagHapticsEnabled,
                            onCheckedChange = onToggleFlagHaptics,
                            enabled = isHapticsEnabled,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "flag_haptics_switch"
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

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
                        HomeOrderAndDailyWinsSection(
                            gameOrder = gameOrder,
                            dailyWinsGames = dailyWinsGames,
                            onToggleDailyWinsGame = onToggleDailyWinsGame,
                            onMoveGameOrder = onMoveGameOrder,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (onOpenTutorial != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        TutorialActionButton(
                            label = tutorialButtonLabel,
                            onClick = onOpenTutorial
                        )
                    }

                    if (showAppUpdatesOption) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        hasPreviousSection = true
                        AppUpdatesActionButton(
                            availableTag = updateState.availableUpdate?.tagOrVersion,
                            onClick = openUpdates
                        )
                    }

                    if (showResetStreaksOption && onResetAllDailyStreaks != null) {
                        if (hasPreviousSection) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        }
                        ResetDailyStreaksSection(
                            streaksJustReset = streaksJustReset,
                            subTextColor = subTextColor,
                            onRequestConfirm = { showResetStreaksConfirm = true }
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
