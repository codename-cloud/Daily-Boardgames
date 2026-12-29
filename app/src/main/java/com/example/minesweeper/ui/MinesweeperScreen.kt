package com.example.minesweeper.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.common.AppSettingsStore
import androidx.compose.ui.text.style.TextOverflow
import com.example.common.ArcadeGameHUD
import com.example.common.ArcadeModeQuickSwitchChip
import com.example.common.ArcadePillButton
import com.example.common.ArcadeVictoryDialog
import com.example.common.DailyChallengeDialog
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeSettingsRow
import com.example.common.DailyChallengeStore
import com.example.common.DailyStreakDialog
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.ModeSwitchConfirmationDialog
import com.example.common.RestartConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.SettingsSwitchRow
import com.example.common.ShareResultActionRow
import com.example.common.ShareResultUtils
import com.example.common.formatGameTime
import com.example.common.formatNewBestCaption
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberIsLandscapeLayout
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.ui.components.GameOverDialog
import com.example.minesweeper.ui.components.MinesweeperBoard
import com.example.minesweeper.ui.components.MinesweeperModeToggleButton
import com.example.minesweeper.ui.components.MinesweeperZoomChip
import com.example.minesweeper.ui.components.StatsDialog
import com.example.minesweeper.viewmodel.MinesweeperViewModel
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun MinesweeperScreen(
    viewModel: MinesweeperViewModel,
    onBackToHome: (() -> Unit)? = null,
    onPlayNextDailyGame: ((GameDestination) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBackToHome != null) {
        BackHandler(onBack = onBackToHome)
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showTutorialDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppSettingsStore.init(context)
        viewModel.refreshSettingsAndStreak()
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.MINESWEEPER)) {
            showTutorialDialog = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.onScreenResumed()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onScreenResumed()
                Lifecycle.Event.ON_PAUSE -> viewModel.onScreenPaused()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenPaused()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    val showTimer = appSettings.isTimerEnabled(GameDestination.MINESWEEPER)
    val showMinesCounter = appSettings.isLeftCounterEnabled(GameDestination.MINESWEEPER)
    val boardTheme = appSettings.minesweeperTheme
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && uiState.isOledMode

    val isLandscape = rememberIsLandscapeLayout()

    // When the screen is physically rotated, synchronize the board orientation without resetting game state
    LaunchedEffect(isLandscape) {
        viewModel.setBoardOrientation(toLandscape = isLandscape)
    }

    var showGameOverDialog by remember { mutableStateOf(false) }
    var pendingDifficultySwitch by remember { mutableStateOf<Difficulty?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(uiState.status) {
        if (uiState.status == GameStatus.WON || uiState.status == GameStatus.LOST) {
            showGameOverDialog = true
        } else {
            showGameOverDialog = false
        }
    }

    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme)
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.MINESWEEPER, uiState.difficulty.type.name)
    ]
    val isDailyCompletedToday = todayDailyRecord != null
    val onRequestDailyMode: (Boolean) -> Unit = { targetDaily ->
        showDailyChallengeDialog = false
        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
            pendingDailyModeSwitch = targetDaily
        } else {
            viewModel.setDailyChallengeMode(targetDaily)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.screenBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        var boardZoomScale by rememberSaveable(uiState.difficulty.type) { mutableFloatStateOf(1f) }
        val nextZoomScale = when {
            boardZoomScale < 1.25f -> 1.5f
            boardZoomScale < 1.75f -> 2.0f
            else -> 1.0f
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.screenBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.hudBackground)
                    .gameHudInsetsPadding()
            ) {
                val difficultyOptions = listOf(
                    Difficulty.BEGINNER,
                    Difficulty.INTERMEDIATE,
                    Difficulty.EXPERT_PORTRAIT
                )
                val onQuickSelectDifficulty: (Difficulty) -> Unit = { target ->
                    if (target.type != uiState.difficulty.type) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingDifficultySwitch = target
                        } else {
                            viewModel.setDifficulty(target, isDailyChallenge = uiState.isDailyChallenge)
                        }
                    }
                }
                ArcadeGameHUD(
                    title = stringResource(R.string.game_title_minesweeper),
                    leftCounterValue = uiState.remainingMines,
                    leftCounterTag = "counter_mines",
                    leftCounterLabel = stringResource(R.string.hud_label_mines),
                    leftCounterIsWarning = uiState.remainingMines < 0,
                    timerSeconds = uiState.timerSeconds,
                    status = uiState.status,
                    isOledMode = uiState.isOledMode,
                    boardTheme = boardTheme,
                    isPaused = uiState.isPaused,
                    onTogglePause = { viewModel.togglePause() },
                    showTimer = showTimer,
                    showLeftCounter = showMinesCounter,
                    onBackClick = { onBackToHome?.invoke() },
                    onResetClick = { viewModel.startNewGame(isDailyChallenge = false) },
                    onOpenSettings = { viewModel.showSettingsDialog(true) },
                    onOpenStats = { viewModel.showStatsDialog(true) },
                    isDailyChallenge = uiState.isDailyChallenge,
                    isDailyChallengeCompletedToday = isDailyCompletedToday,
                    onOpenDailyChallenge = { showDailyChallengeDialog = true },
                    landscapeActionsContent = {
                        ArcadeModeQuickSwitchChip(
                            label = uiState.difficulty.name,
                            selected = uiState.difficulty,
                            options = difficultyOptions,
                            optionLabel = { it.name },
                            isOptionSelected = { it.type == uiState.difficulty.type },
                            onSelect = onQuickSelectDifficulty,
                            isOledMode = uiState.isOledMode,
                            contentDescriptionLabel = stringResource(R.string.minesweeper_switch_diff_cd, uiState.difficulty.name),
                            testTag = "minesweeper_difficulty_label"
                        )
                        MinesweeperZoomChip(
                            zoomScale = boardZoomScale,
                            isOledMode = uiState.isOledMode,
                            onClick = { boardZoomScale = nextZoomScale }
                        )
                        MinesweeperModeToggleButton(
                            currentMode = uiState.interactionMode,
                            isOledMode = uiState.isOledMode,
                            onToggle = { viewModel.toggleInteractionMode() }
                        )
                    },
                    subRowLeftContent = { _ ->
                        ArcadeModeQuickSwitchChip(
                            label = uiState.difficulty.name,
                            selected = uiState.difficulty,
                            options = difficultyOptions,
                            optionLabel = { it.name },
                            isOptionSelected = { it.type == uiState.difficulty.type },
                            onSelect = onQuickSelectDifficulty,
                            isOledMode = uiState.isOledMode,
                            contentDescriptionLabel = stringResource(R.string.minesweeper_switch_diff_cd, uiState.difficulty.name),
                            testTag = "minesweeper_difficulty_label"
                        )
                    },
                    subRowRightContent = { _ ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MinesweeperZoomChip(
                                zoomScale = boardZoomScale,
                                isOledMode = uiState.isOledMode,
                                onClick = { boardZoomScale = nextZoomScale }
                            )
                            MinesweeperModeToggleButton(
                                currentMode = uiState.interactionMode,
                                isOledMode = uiState.isOledMode,
                                onToggle = { viewModel.toggleInteractionMode() }
                            )
                        }
                    }
                )
            }

            // Board occupies all remaining vertical & horizontal space
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                        .padding(
                            horizontal = if (isLandscape) 14.dp else 12.dp,
                            vertical = if (isLandscape) 8.dp else 12.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    MinesweeperBoard(
                        board = uiState.board,
                        fillScreen = uiState.fillScreen,
                        isOledMode = uiState.isOledMode,
                        boardTheme = boardTheme,
                        dimSatisfiedNumbers = appSettings.minesweeperDimSatisfiedNumbers,
                        overFlagWarning = appSettings.minesweeperOverFlagWarning,
                        highlightNeighbors = appSettings.minesweeperHighlightNeighbors,
                        zoomScale = boardZoomScale,
                        onZoomScaleChange = { boardZoomScale = it },
                        onCellClick = { r, c -> viewModel.onCellPrimaryAction(r, c) },
                        onCellLongClick = { r, c -> viewModel.onCellSecondaryAction(r, c) }
                    )
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = stringResource(R.string.game_title_minesweeper),
                        subtitle = uiState.difficulty.name,
                        timerSeconds = uiState.timerSeconds,
                        showTimer = showTimer,
                        isOledMode = uiState.isOledMode,
                        boardTheme = boardTheme,
                        onResume = { viewModel.resumeGame() },
                        onBackToHome = onBackToHome,
                        modifier = Modifier.windowInsetsPadding(
                            safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                    )
                }
            }
        }
    }

    // Daily Streak Dialog: Pops up after winning the first board of the day (or when tapped in HUD)
    if (uiState.showDailyStreakDialog) {
        DailyStreakDialog(
            streak = uiState.dailyStreak,
            isOledMode = uiState.isOledMode,
            gameLabel = stringResource(R.string.game_title_minesweeper),
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (showGameOverDialog) {
        if (uiState.status == GameStatus.WON) {
            val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.MINESWEEPER)
            val minesweeperTitle = stringResource(R.string.game_title_minesweeper)
            val diffName = uiState.difficulty.name
            ArcadeVictoryDialog(
                title = stringResource(R.string.minesweeper_victory_title),
                subtitle = if (showTimer) {
                    stringResource(R.string.minesweeper_victory_timed, uiState.difficulty.name, formatGameTime(uiState.timerSeconds))
                } else {
                    stringResource(R.string.minesweeper_victory_untimed, uiState.difficulty.name)
                },
                isNewBest = uiState.isNewBestTime,
                newBestTimeLabel = formatNewBestCaption(
                    showTimer = showTimer,
                    timeSeconds = uiState.timerSeconds,
                    previousBestSeconds = uiState.previousBestTimeSeconds
                ),
                isOledMode = uiState.isOledMode,
                onPlayAgain = {
                    showGameOverDialog = false
                    viewModel.startNewGame(isDailyChallenge = false)
                },
                onBackToHome = {
                    showGameOverDialog = false
                    onBackToHome?.invoke()
                },
                onDismiss = {
                    showGameOverDialog = false
                },
                nextDailyGame = if (onPlayNextDailyGame != null) nextDailyGame else null,
                onPlayNextGame = onPlayNextDailyGame?.let { navigate ->
                    { next ->
                        showGameOverDialog = false
                        navigate(next)
                    }
                },
                detailContent = {
                    val shareText = remember(
                        context,
                        uiState.isDailyChallenge,
                        minesweeperTitle,
                        diffName,
                        activeDailyDateKey,
                        uiState.timerSeconds,
                        showTimer
                    ) {
                        if (uiState.isDailyChallenge) {
                            ShareResultUtils.buildDailyChallengeShareText(
                                context = context,
                                gameTitle = minesweeperTitle,
                                modeLabel = diffName,
                                dailyDate = activeDailyDateKey,
                                timerSeconds = uiState.timerSeconds,
                                statDetail = null
                            )
                        } else {
                            ShareResultUtils.buildResultShareText(
                                context = context,
                                gameTitle = minesweeperTitle,
                                modeLabel = diffName,
                                timerSeconds = if (showTimer) uiState.timerSeconds else null,
                                statDetail = null
                            )
                        }
                    }
                    ShareResultActionRow(
                        shareText = shareText,
                        clipboardLabel = stringResource(
                            if (uiState.isDailyChallenge) R.string.daily_challenge_clipboard_label
                            else R.string.game_result_clipboard_label,
                            minesweeperTitle
                        ),
                        shareTag = "minesweeper_daily_share_button",
                        copyTag = "minesweeper_daily_copy_button",
                        collapsible = true,
                        isOledMode = uiState.isOledMode
                    )
                }
            )
        } else {
            GameOverDialog(
                isOledMode = uiState.isOledMode,
                onPlayAgain = {
                    showGameOverDialog = false
                    viewModel.startNewGame(isDailyChallenge = false)
                },
                onBackToHome = onBackToHome?.let { goHome ->
                    {
                        showGameOverDialog = false
                        goHome()
                    }
                },
                onDismiss = {
                    showGameOverDialog = false
                }
            )
        }
    }

    // Settings & Statistics Dialogs
    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isHapticsEnabled = uiState.isHapticsEnabled,
            isFlagHapticsEnabled = uiState.isFlagHapticsEnabled,
            isOledMode = uiState.isOledMode,
            onToggleFlagHaptics = { viewModel.setFlagHapticsEnabled(it) },
            showFlagHapticsSection = true,
            boardTheme = boardTheme,
            onSelectBoardTheme = {
                AppSettingsStore.setGameBoardTheme(context, GameDestination.MINESWEEPER, it)
            },
            isLeftCounterEnabled = showMinesCounter,
            onToggleLeftCounter = { AppSettingsStore.setLeftCounterEnabled(context, GameDestination.MINESWEEPER, it) },
            leftCounterSettingTitle = stringResource(R.string.minesweeper_show_counter_title),
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.MINESWEEPER, it) },
            onOpenTutorial = {
                viewModel.showSettingsDialog(false)
                showTutorialDialog = true
            },
            onDismiss = { viewModel.showSettingsDialog(false) },
            gameOptionsContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_difficulty_title),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = if (uiState.isOledMode) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("difficulty_row"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val onSelectDiff: (Difficulty) -> Unit = { target ->
                                if (target.type != uiState.difficulty.type) {
                                    if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                        pendingDifficultySwitch = target
                                    } else {
                                        viewModel.setDifficulty(target, isDailyChallenge = uiState.isDailyChallenge)
                                    }
                                }
                            }
                            ArcadePillButton(
                                label = stringResource(R.string.minesweeper_diff_beginner),
                                selected = uiState.difficulty.type == DifficultyType.BEGINNER,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { onSelectDiff(Difficulty.BEGINNER) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_beginner"
                            )
                            ArcadePillButton(
                                label = stringResource(R.string.minesweeper_diff_interm_short),
                                selected = uiState.difficulty.type == DifficultyType.INTERMEDIATE,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { onSelectDiff(Difficulty.INTERMEDIATE) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_intermediate"
                            )
                            ArcadePillButton(
                                label = stringResource(R.string.minesweeper_diff_expert),
                                selected = uiState.difficulty.type == DifficultyType.EXPERT,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { onSelectDiff(Difficulty.EXPERT_PORTRAIT) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_expert"
                            )
                        }
                    }

                    SettingsOptionDivider()

                    val dialogTitleColor = if (effectiveOled) Color.White else MaterialTheme.colorScheme.onSurface
                    val dialogSubColor = if (effectiveOled) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant

                    DailyChallengeSettingsRow(
                        isDailyChallenge = uiState.isDailyChallenge,
                        isCompletedToday = isDailyCompletedToday,
                        onSelectDaily = {
                            viewModel.showSettingsDialog(false)
                            onRequestDailyMode(true)
                        },
                        onSelectRandom = {
                            if (uiState.isDailyChallenge) {
                                viewModel.showSettingsDialog(false)
                                onRequestDailyMode(false)
                            }
                        },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.minesweeper_dim_satisfied_title),
                        subtitle = stringResource(R.string.minesweeper_dim_satisfied_desc),
                        checked = appSettings.minesweeperDimSatisfiedNumbers,
                        onCheckedChange = { AppSettingsStore.setMinesweeperDimSatisfiedNumbers(context, it) },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor,
                        switchTestTag = "minesweeper_dim_satisfied_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.minesweeper_over_flag_title),
                        subtitle = stringResource(R.string.minesweeper_over_flag_desc),
                        checked = appSettings.minesweeperOverFlagWarning,
                        onCheckedChange = { AppSettingsStore.setMinesweeperOverFlagWarning(context, it) },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor,
                        switchTestTag = "minesweeper_over_flag_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.minesweeper_highlight_neighbors_title),
                        subtitle = stringResource(R.string.minesweeper_highlight_neighbors_desc),
                        checked = appSettings.minesweeperHighlightNeighbors,
                        onCheckedChange = { AppSettingsStore.setMinesweeperHighlightNeighbors(context, it) },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor,
                        switchTestTag = "minesweeper_highlight_neighbors_switch"
                    )
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        StatsDialog(
            stats = uiState.stats,
            initialDifficulty = uiState.difficulty.type,
            isOledMode = uiState.isOledMode,
            onResetStats = { viewModel.resetStats(it) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.MINESWEEPER,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.MINESWEEPER)
                showTutorialDialog = false
            }
        )
    }

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDifficultySwitch,
        gameTitle = stringResource(R.string.game_title_minesweeper),
        isOledMode = uiState.isOledMode,
        labelFor = { it.name },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setDifficulty(target, isDailyChallenge = uiState.isDailyChallenge)
        },
        onDismiss = { pendingDifficultySwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_minesweeper),
            variantLabel = uiState.difficulty.name,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = colors.pillActiveBg,
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_minesweeper),
            isOledMode = uiState.isOledMode,
            title = stringResource(
                if (targetDaily) R.string.daily_challenge_switch_to_daily_title
                else R.string.daily_challenge_switch_to_random_title
            ),
            confirmLabel = stringResource(R.string.action_switch),
            onConfirm = {
                pendingDailyModeSwitch = null
                viewModel.setDailyChallengeMode(targetDaily)
            },
            onDismiss = { pendingDailyModeSwitch = null }
        )
    }
}
