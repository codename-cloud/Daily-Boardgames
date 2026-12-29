package com.example.common

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.OutfitFontFamily
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.CourtCardStyle
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun SettingsDialog(
    title: String = stringResource(R.string.cd_game_settings),
    isHapticsEnabled: Boolean = true,
    isFlagHapticsEnabled: Boolean = true,
    isOledMode: Boolean,
    onToggleMasterHaptics: (Boolean) -> Unit = {},
    onToggleFlagHaptics: (Boolean) -> Unit = {},
    onToggleOledMode: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    isSoundEnabled: Boolean? = null,
    onToggleSound: ((Boolean) -> Unit)? = null,
    soundVolume: Float = 1.0f,
    onChangeSoundVolume: ((Float) -> Unit)? = null,
    hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    onSelectHapticStrength: ((HapticStrength) -> Unit)? = null,
    showBackupRestoreOption: Boolean = false,
    onBackupRestored: (() -> Unit)? = null,
    showThemeSection: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: ((ThemeMode) -> Unit)? = null,
    showSoundAndHapticsSection: Boolean = false,
    showFlagHapticsSection: Boolean = false,
    onOpenTutorial: (() -> Unit)? = null,
    tutorialButtonLabel: String = stringResource(R.string.settings_watch_tutorial),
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
    showPreferDailyChallengeOption: Boolean = false,
    preferDailyChallengeDeals: Boolean = true,
    onTogglePreferDailyChallenge: ((Boolean) -> Unit)? = null,
    showKeepScreenOnOption: Boolean = false,
    keepScreenOnWhilePlaying: Boolean = true,
    onToggleKeepScreenOn: ((Boolean) -> Unit)? = null,
    showHideStatusBarOption: Boolean = false,
    hideStatusBarMode: HideStatusBarMode = HideStatusBarMode.LANDSCAPE,
    onSelectHideStatusBarMode: ((HideStatusBarMode) -> Unit)? = null,
    showCompactHomeCardsOption: Boolean = false,
    compactHomeCards: Boolean = false,
    onToggleCompactHomeCards: ((Boolean) -> Unit)? = null,
    singleTapAutoMove: Boolean = false,
    onToggleSingleTapAutoMove: ((Boolean) -> Unit)? = null,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    onSelectCardBackTheme: ((CardBackTheme) -> Unit)? = null,
    tableFelt: CardTableFelt = CardTableFelt.DEFAULT,
    onSelectTableFelt: ((CardTableFelt) -> Unit)? = null,
    fourColorDeck: Boolean = false,
    onToggleFourColorDeck: ((Boolean) -> Unit)? = null,
    courtCardStyle: CourtCardStyle = CourtCardStyle.CLASSIC,
    onSelectCourtCardStyle: ((CourtCardStyle) -> Unit)? = null,
    colorblindMode: Boolean = false,
    onToggleColorblindMode: ((Boolean) -> Unit)? = null,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    onSelectBoardTheme: ((GameBoardTheme) -> Unit)? = null,
    useCategorizedAppLanding: Boolean = false,
    showAppIconSelector: Boolean = false,
    selectedAppIcon: AppLauncherIcon = AppLauncherIcon.MEDALLION,
    onSelectAppIcon: ((AppLauncherIcon) -> Unit)? = null,
    isTimerEnabled: Boolean? = null,
    onToggleTimer: ((Boolean) -> Unit)? = null,
    isLeftCounterEnabled: Boolean? = null,
    onToggleLeftCounter: ((Boolean) -> Unit)? = null,
    leftCounterSettingTitle: String = stringResource(R.string.settings_show_counter),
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
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusIsError by remember { mutableStateOf(false) }
    var isBackupBusy by remember { mutableStateOf(false) }
    var pendingRestoreConfirm by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf(AppSettingsPage.LANDING) }
    val currentOnBackupRestored by rememberUpdatedState(onBackupRestored)
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()

    val savingBackupMsg = stringResource(R.string.settings_saving_backup)
    val restoringBackupMsg = stringResource(R.string.settings_restoring_backup)

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && !isBackupBusy) {
            isBackupBusy = true
            backupStatusMessage = savingBackupMsg
            backupStatusIsError = false
            BackupRestoreManager.exportAsync(context, uri) { result ->
                backupStatusMessage = result.message
                backupStatusIsError = !result.success
                isBackupBusy = false
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !isBackupBusy) {
            isBackupBusy = true
            backupStatusMessage = restoringBackupMsg
            backupStatusIsError = false
            BackupRestoreManager.importAsync(context, uri) { result ->
                backupStatusMessage = result.message
                backupStatusIsError = !result.success
                isBackupBusy = false
                if (result.success) {
                    currentOnBackupRestored?.invoke()
                }
            }
        }
    }

    if (isBackupBusy) {
        BackHandler { /* Wait for active backup or restore to finish. */ }
    } else if (useCategorizedAppLanding && currentPage != AppSettingsPage.LANDING) {
        BackHandler {
            currentPage = AppSettingsPage.LANDING
        }
    }

    val headerTitle = when {
        !useCategorizedAppLanding -> title
        currentPage == AppSettingsPage.LOOK_AND_FEEL -> stringResource(R.string.settings_page_look_and_feel)
        currentPage == AppSettingsPage.HOME_AND_GAMES -> stringResource(R.string.settings_page_home_and_games)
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
        onDismissRequest = { if (!isBackupBusy) onDismiss() },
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
                            contentDescription = stringResource(R.string.cd_back_to, title),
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
                    fontFamily = OutfitFontFamily,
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
                        AppSettingsPage.LANDING -> AppSettingsLandingPage(
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            onOpenTutorial = onOpenTutorial,
                            tutorialButtonLabel = tutorialButtonLabel,
                            showAppUpdatesOption = showAppUpdatesOption,
                            availableUpdateTag = updateState.availableUpdate?.tagOrVersion,
                            onOpenLookAndFeel = { currentPage = AppSettingsPage.LOOK_AND_FEEL },
                            onOpenHomeAndGames = { currentPage = AppSettingsPage.HOME_AND_GAMES },
                            onOpenUpdates = openUpdates
                        )

                        AppSettingsPage.LOOK_AND_FEEL -> AppSettingsLookAndFeelPage(
                            showThemeSection = showThemeSection,
                            themeMode = themeMode,
                            isOledMode = isOledMode,
                            effectiveOledMode = effectiveOledMode,
                            onSelectThemeMode = onSelectThemeMode
                                ?: { mode -> AppSettingsStore.setThemeMode(context, mode) },
                            onToggleOledMode = onToggleOledMode,
                            colorblindMode = colorblindMode,
                            onToggleColorblindMode = onToggleColorblindMode,
                            showCompactHomeCardsOption = showCompactHomeCardsOption,
                            forcedCompactCardsByFontScale = forcedCompactCardsByFontScale,
                            compactHomeCards = compactHomeCards,
                            onToggleCompactHomeCards = onToggleCompactHomeCards,
                            showSoundAndHapticsSection = showSoundAndHapticsSection,
                            isSoundEnabled = isSoundEnabled,
                            onToggleSound = onToggleSound,
                            soundVolume = soundVolume,
                            onChangeSoundVolume = onChangeSoundVolume,
                            isHapticsEnabled = isHapticsEnabled,
                            onToggleMasterHaptics = onToggleMasterHaptics,
                            hapticStrength = hapticStrength,
                            onSelectHapticStrength = onSelectHapticStrength,
                            showAppIconSelector = showAppIconSelector,
                            selectedAppIcon = selectedAppIcon,
                            onSelectAppIcon = onSelectAppIcon,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )

                        AppSettingsPage.HOME_AND_GAMES -> AppSettingsHomeAndGamesPage(
                            showConfirmRestartOption = showConfirmRestartOption,
                            confirmRestartInProgress = confirmRestartInProgress,
                            onToggleConfirmRestart = onToggleConfirmRestart,
                            showPreferDailyChallengeOption = showPreferDailyChallengeOption,
                            preferDailyChallengeDeals = preferDailyChallengeDeals,
                            onTogglePreferDailyChallenge = onTogglePreferDailyChallenge,
                            showKeepScreenOnOption = showKeepScreenOnOption,
                            keepScreenOnWhilePlaying = keepScreenOnWhilePlaying,
                            onToggleKeepScreenOn = onToggleKeepScreenOn,
                            showHideStatusBarOption = showHideStatusBarOption,
                            hideStatusBarMode = hideStatusBarMode,
                            onSelectHideStatusBarMode = onSelectHideStatusBarMode,
                            showDailyWinsSelector = showDailyWinsSelector,
                            gameOrder = gameOrder,
                            dailyWinsGames = dailyWinsGames,
                            onToggleDailyWinsGame = onToggleDailyWinsGame,
                            onMoveGameOrder = onMoveGameOrder,
                            showBackupRestoreOption = showBackupRestoreOption,
                            backupStatusMessage = backupStatusMessage,
                            backupStatusIsError = backupStatusIsError,
                            isBackupBusy = isBackupBusy,
                            onExportClick = {
                                exportBackupLauncher.launch(BackupRestoreManager.suggestedFileName())
                            },
                            onRestoreClick = {
                                pendingRestoreConfirm = true
                            },
                            showResetStreaksOption = showResetStreaksOption,
                            streaksJustReset = streaksJustReset,
                            onResetAllDailyStreaks = onResetAllDailyStreaks,
                            onRequestResetStreaksConfirm = { showResetStreaksConfirm = true },
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }
                } else {
                    val hasGameplaySection = gameOptionsContent != null ||
                        onToggleSingleTapAutoMove != null ||
                        showFlagHapticsSection
                    val hasDisplaySection = (isLeftCounterEnabled != null && onToggleLeftCounter != null) ||
                        (isTimerEnabled != null && onToggleTimer != null)
                    val hasAppearanceSection = onSelectCardBackTheme != null ||
                        onSelectTableFelt != null ||
                        onToggleFourColorDeck != null ||
                        onSelectCourtCardStyle != null ||
                        onToggleColorblindMode != null ||
                        onSelectBoardTheme != null ||
                        showThemeSection ||
                        (showCompactHomeCardsOption && onToggleCompactHomeCards != null) ||
                        (showAppIconSelector && onSelectAppIcon != null)
                    var hasPreviousSection = false

                    if (hasGameplaySection) {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_section_gameplay),
                            tagKey = "gameplay",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (gameOptionsContent != null) {
                        gameOptionsContent()
                        hasPreviousSection = true
                    }

                    if (onToggleSingleTapAutoMove != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_single_tap_auto_move_title),
                            subtitle = stringResource(R.string.settings_single_tap_auto_move_desc),
                            checked = singleTapAutoMove,
                            onCheckedChange = onToggleSingleTapAutoMove,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "single_tap_auto_move_switch"
                        )
                    }

                    if (showFlagHapticsSection) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_flag_haptics_title),
                            subtitle = stringResource(R.string.settings_flag_haptics_desc),
                            checked = isFlagHapticsEnabled,
                            onCheckedChange = onToggleFlagHaptics,
                            enabled = isHapticsEnabled,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "flag_haptics_switch"
                        )
                    }

                    if (hasDisplaySection) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_section_display),
                            tagKey = "display",
                            color = MaterialTheme.colorScheme.primary
                        )
                        hasPreviousSection = false
                    }

                    if (isLeftCounterEnabled != null && onToggleLeftCounter != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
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

                    if (isTimerEnabled != null && onToggleTimer != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_show_timer),
                            subtitle = null,
                            checked = isTimerEnabled,
                            onCheckedChange = onToggleTimer,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "game_timer_switch"
                        )
                    }

                    if (hasAppearanceSection) {
                        if (hasPreviousSection || hasGameplaySection || hasDisplaySection) {
                            SettingsOptionDivider()
                        }
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_section_appearance),
                            tagKey = "appearance",
                            color = MaterialTheme.colorScheme.primary
                        )
                        hasPreviousSection = false
                    }

                    if (onSelectCardBackTheme != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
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
                            SettingsOptionDivider()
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

                    if (onToggleFourColorDeck != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        FourColorDeckSettingRow(
                            enabled = fourColorDeck,
                            onToggle = onToggleFourColorDeck,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (onSelectCourtCardStyle != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        CourtCardStyleSelectorSection(
                            selectedStyle = courtCardStyle,
                            fourColorDeck = fourColorDeck,
                            onSelectStyle = onSelectCourtCardStyle,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (onToggleColorblindMode != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        ColorblindModeSettingRow(
                            enabled = colorblindMode,
                            onToggle = onToggleColorblindMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (onSelectBoardTheme != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        GameBoardThemeSelectorSection(
                            selectedTheme = boardTheme,
                            onSelectTheme = onSelectBoardTheme,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (showThemeSection) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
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
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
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
                            leadingDivider = hasPreviousSection
                        )
                        hasPreviousSection = true
                    }

                    if (showAppIconSelector && onSelectAppIcon != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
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
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_confirm_restart_title),
                            subtitle = stringResource(R.string.settings_confirm_restart_desc),
                            checked = confirmRestartInProgress,
                            onCheckedChange = onToggleConfirmRestart,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "confirm_restart_switch"
                        )
                    }

                    if (showKeepScreenOnOption && onToggleKeepScreenOn != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_keep_screen_on_title),
                            subtitle = stringResource(R.string.settings_keep_screen_on_desc),
                            checked = keepScreenOnWhilePlaying,
                            onCheckedChange = onToggleKeepScreenOn,
                            titleColor = titleColor,
                            subTextColor = subTextColor,
                            switchTestTag = "keep_screen_on_switch"
                        )
                    }

                    if (showHideStatusBarOption && onSelectHideStatusBarMode != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        HideStatusBarSection(
                            mode = hideStatusBarMode,
                            onSelectMode = onSelectHideStatusBarMode,
                            effectiveOledMode = effectiveOledMode,
                            titleColor = titleColor,
                            subTextColor = subTextColor
                        )
                    }

                    if (showDailyWinsSelector && onToggleDailyWinsGame != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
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
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        TutorialActionButton(
                            label = tutorialButtonLabel,
                            onClick = onOpenTutorial
                        )
                    }

                    if (showAppUpdatesOption) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
                        }
                        hasPreviousSection = true
                        AppUpdatesActionButton(
                            availableTag = updateState.availableUpdate?.tagOrVersion,
                            onClick = openUpdates
                        )
                    }

                    if (showResetStreaksOption && onResetAllDailyStreaks != null) {
                        if (hasPreviousSection) {
                            SettingsOptionDivider()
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
                enabled = !isBackupBusy,
                modifier = Modifier.testTag("close_haptic_settings_button")
            ) {
                Text(stringResource(R.string.action_done))
            }
        }
    )

    if (showResetStreaksConfirm && onResetAllDailyStreaks != null) {
        AlertDialog(
            onDismissRequest = { showResetStreaksConfirm = false },
            containerColor = dialogContainer,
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
                    onClick = { showResetStreaksConfirm = false },
                    modifier = Modifier.testTag("cancel_reset_daily_streaks_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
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
                    Text(stringResource(R.string.action_reset), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (pendingRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { pendingRestoreConfirm = false },
            containerColor = dialogContainer,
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
                    onClick = { pendingRestoreConfirm = false },
                    modifier = Modifier.testTag("cancel_restore_backup_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestoreConfirm = false
                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text(stringResource(R.string.settings_choose_file), fontWeight = FontWeight.Bold)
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

@Composable
private fun SettingsSectionHeader(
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
