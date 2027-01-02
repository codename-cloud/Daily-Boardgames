package com.example.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.home.GameDestination

@Composable
internal fun AppSettingsLandingPage(
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color,
    onOpenTutorial: (() -> Unit)?,
    tutorialButtonLabel: String,
    showAppUpdatesOption: Boolean,
    availableUpdateTag: String?,
    onOpenLookAndFeel: () -> Unit,
    onOpenHomeAndGames: () -> Unit,
    onOpenUpdates: () -> Unit
) {
    val folderCardColor = if (effectiveOledMode) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppSettingsFolderCard(
            title = stringResource(R.string.settings_page_look_and_feel),
            subtitle = stringResource(R.string.settings_page_look_and_feel_desc),
            icon = AppIcons.Palette,
            iconTint = MaterialTheme.colorScheme.primary,
            containerColor = folderCardColor,
            titleColor = titleColor,
            subTextColor = subTextColor,
            testTag = "settings_folder_look_and_feel",
            onClick = onOpenLookAndFeel
        )

        AppSettingsFolderCard(
            title = stringResource(R.string.settings_page_home_and_games),
            subtitle = stringResource(R.string.settings_page_home_and_games_desc),
            icon = AppIcons.SportsEsports,
            iconTint = MaterialTheme.colorScheme.tertiary,
            containerColor = folderCardColor,
            titleColor = titleColor,
            subTextColor = subTextColor,
            testTag = "settings_folder_home_and_games",
            onClick = onOpenHomeAndGames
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
                availableTag = availableUpdateTag,
                onClick = onOpenUpdates
            )
        }
    }
}

@Composable
internal fun AppSettingsLookAndFeelPage(
    showThemeSection: Boolean,
    themeMode: ThemeMode,
    isOledMode: Boolean,
    effectiveOledMode: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleOledMode: (Boolean) -> Unit,
    showStylePresetOption: Boolean,
    selectedStylePreset: AppStylePreset,
    onSelectStylePreset: ((AppStylePreset) -> Unit)?,
    colorblindMode: Boolean,
    onToggleColorblindMode: ((Boolean) -> Unit)?,
    showReduceMotionOption: Boolean,
    reduceMotion: Boolean,
    onToggleReduceMotion: ((Boolean) -> Unit)?,
    showCompactHomeCardsOption: Boolean,
    forcedCompactCardsByFontScale: Boolean,
    compactHomeCards: Boolean,
    onToggleCompactHomeCards: ((Boolean) -> Unit)?,
    showHomeTileArtworkOption: Boolean,
    showHomeTileArtwork: Boolean,
    onToggleShowHomeTileArtwork: ((Boolean) -> Unit)?,
    showSoundAndHapticsSection: Boolean,
    isSoundEnabled: Boolean?,
    onToggleSound: ((Boolean) -> Unit)?,
    soundVolume: Float,
    onChangeSoundVolume: ((Float) -> Unit)?,
    isHapticsEnabled: Boolean,
    onToggleMasterHaptics: (Boolean) -> Unit,
    hapticStrength: HapticStrength,
    onSelectHapticStrength: ((HapticStrength) -> Unit)?,
    showAppIconSelector: Boolean,
    selectedAppIcon: AppLauncherIcon,
    onSelectAppIcon: ((AppLauncherIcon) -> Unit)?,
    titleColor: Color,
    subTextColor: Color
) {
    var hasPrevious = false
    if (showThemeSection) {
        ThemeSettingsSection(
            themeMode = themeMode,
            isOledMode = isOledMode,
            onSelectThemeMode = onSelectThemeMode,
            onToggleOledMode = onToggleOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (showStylePresetOption && onSelectStylePreset != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        StylePresetSettingsSection(
            selectedPreset = selectedStylePreset,
            onSelectPreset = onSelectStylePreset,
            effectiveOledMode = effectiveOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (onToggleColorblindMode != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        ColorblindModeSettingRow(
            enabled = colorblindMode,
            onToggle = onToggleColorblindMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (showReduceMotionOption && onToggleReduceMotion != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_reduce_motion_title),
            subtitle = stringResource(R.string.settings_reduce_motion_desc),
            checked = reduceMotion,
            onCheckedChange = onToggleReduceMotion,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "reduce_motion_switch"
        )
        hasPrevious = true
    }

    if (showCompactHomeCardsOption && onToggleCompactHomeCards != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_compact_list_cards_title),
            subtitle = if (forcedCompactCardsByFontScale) {
                stringResource(R.string.settings_compact_list_cards_forced_desc)
            } else {
                stringResource(R.string.settings_compact_list_cards_desc)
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

    if (showHomeTileArtworkOption && onToggleShowHomeTileArtwork != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_home_tile_artwork_title),
            subtitle = stringResource(R.string.settings_home_tile_artwork_desc),
            checked = showHomeTileArtwork,
            onCheckedChange = onToggleShowHomeTileArtwork,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "home_tile_artwork_switch"
        )
        hasPrevious = true
    }

    if (showSoundAndHapticsSection) {
        SoundAndMasterHapticsSection(
            isSoundEnabled = isSoundEnabled,
            onToggleSound = onToggleSound,
            soundVolume = soundVolume,
            onChangeSoundVolume = onChangeSoundVolume,
            isHapticsEnabled = isHapticsEnabled,
            onToggleMasterHaptics = onToggleMasterHaptics,
            hapticStrength = hapticStrength,
            onSelectHapticStrength = onSelectHapticStrength,
            effectiveOledMode = effectiveOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor,
            leadingDivider = hasPrevious
        )
        hasPrevious = true
    }

    if (showAppIconSelector && onSelectAppIcon != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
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

@Composable
internal fun AppSettingsHomeAndGamesPage(
    showConfirmRestartOption: Boolean,
    confirmRestartInProgress: Boolean,
    onToggleConfirmRestart: ((Boolean) -> Unit)?,
    showPreferDailyChallengeOption: Boolean,
    preferDailyChallengeDeals: Boolean,
    onTogglePreferDailyChallenge: ((Boolean) -> Unit)?,
    showKeepScreenOnOption: Boolean,
    keepScreenOnWhilePlaying: Boolean,
    onToggleKeepScreenOn: ((Boolean) -> Unit)?,
    showHideStatusBarOption: Boolean,
    hideStatusBarMode: HideStatusBarMode,
    onSelectHideStatusBarMode: ((HideStatusBarMode) -> Unit)?,
    showDefaultHandednessOption: Boolean,
    preferredHandedness: Handedness,
    onSelectDefaultHandedness: ((Handedness) -> Unit)?,
    showDailyWinsSelector: Boolean,
    gameOrder: List<GameDestination>,
    dailyWinsGames: Set<GameDestination>,
    onToggleDailyWinsGame: ((GameDestination, Boolean) -> Unit)?,
    onMoveGameOrder: ((GameDestination, Int) -> Unit)?,
    showBackupRestoreOption: Boolean,
    backupStatusMessage: String?,
    backupStatusIsError: Boolean,
    isBackupBusy: Boolean,
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit,
    showResetStreaksOption: Boolean,
    streaksJustReset: Boolean,
    onResetAllDailyStreaks: (() -> Unit)?,
    onRequestResetStreaksConfirm: () -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    var hasPrevious = false
    if (showConfirmRestartOption && onToggleConfirmRestart != null) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_confirm_restart_title),
            subtitle = stringResource(R.string.settings_confirm_restart_desc),
            checked = confirmRestartInProgress,
            onCheckedChange = onToggleConfirmRestart,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "confirm_restart_switch"
        )
        hasPrevious = true
    }

    if (showPreferDailyChallengeOption && onTogglePreferDailyChallenge != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_prefer_daily_challenge_title),
            subtitle = stringResource(R.string.settings_prefer_daily_challenge_desc),
            checked = preferDailyChallengeDeals,
            onCheckedChange = onTogglePreferDailyChallenge,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "prefer_daily_challenge_switch"
        )
        hasPrevious = true
    }

    if (showKeepScreenOnOption && onToggleKeepScreenOn != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_keep_screen_on_title),
            subtitle = stringResource(R.string.settings_keep_screen_on_desc),
            checked = keepScreenOnWhilePlaying,
            onCheckedChange = onToggleKeepScreenOn,
            titleColor = titleColor,
            subTextColor = subTextColor,
            switchTestTag = "keep_screen_on_switch"
        )
        hasPrevious = true
    }

    if (showHideStatusBarOption && onSelectHideStatusBarMode != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        HideStatusBarSection(
            mode = hideStatusBarMode,
            onSelectMode = onSelectHideStatusBarMode,
            effectiveOledMode = effectiveOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (showDefaultHandednessOption && onSelectDefaultHandedness != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        DefaultHandednessSettingsSection(
            selectedHandedness = preferredHandedness,
            onSelectHandedness = onSelectDefaultHandedness,
            effectiveOledMode = effectiveOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (showDailyWinsSelector && onToggleDailyWinsGame != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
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

    if (showDailyWinsSelector) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        StreakReminderSettingsSection(
            effectiveOledMode = effectiveOledMode,
            titleColor = titleColor,
            subTextColor = subTextColor
        )
        hasPrevious = true
    }

    if (showBackupRestoreOption) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        BackupRestoreSection(
            statusMessage = backupStatusMessage,
            statusIsError = backupStatusIsError,
            isBusy = isBackupBusy,
            titleColor = titleColor,
            subTextColor = subTextColor,
            onExportClick = onExportClick,
            onRestoreClick = onRestoreClick
        )
        hasPrevious = true
    }

    if (showResetStreaksOption && onResetAllDailyStreaks != null) {
        if (hasPrevious) {
            SettingsOptionDivider()
        }
        ResetDailyStreaksSection(
            streaksJustReset = streaksJustReset,
            subTextColor = subTextColor,
            onRequestConfirm = onRequestResetStreaksConfirm
        )
    }
}
