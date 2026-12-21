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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.ArcadePillButton
import com.example.common.ArcadeVictoryDialog
import com.example.common.DailyStreakDialog
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.SettingsSwitchRow
import com.example.common.formatGameTime
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.ui.components.GameHUD
import com.example.minesweeper.ui.components.GameOverDialog
import com.example.minesweeper.ui.components.MinesweeperBoard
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
    val showTimer = appSettings.isTimerEnabled(GameDestination.MINESWEEPER)
    val showMinesCounter = appSettings.isLeftCounterEnabled(GameDestination.MINESWEEPER)
    val boardTheme = appSettings.minesweeperTheme
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && uiState.isOledMode

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // When the screen is physically rotated, synchronize the board orientation without resetting game state
    LaunchedEffect(isLandscape) {
        viewModel.setBoardOrientation(toLandscape = isLandscape)
    }

    var showGameOverDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.status) {
        if (uiState.status == GameStatus.WON || uiState.status == GameStatus.LOST) {
            showGameOverDialog = true
        } else {
            showGameOverDialog = false
        }
    }

    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme)
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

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
                // Adaptive Game HUD (compact single-row in landscape, clean 3-row in portrait)
                GameHUD(
                    status = uiState.status,
                    remainingMines = uiState.remainingMines,
                    timerSeconds = uiState.timerSeconds,
                    currentDifficulty = uiState.difficulty,
                    interactionMode = uiState.interactionMode,
                    isSoundEnabled = uiState.isSoundEnabled,
                    isOledMode = uiState.isOledMode,
                    isPaused = uiState.isPaused,
                    showTimer = showTimer,
                    showMinesCounter = showMinesCounter,
                    boardTheme = boardTheme,
                    onTogglePause = { viewModel.togglePause() },
                    zoomScale = boardZoomScale,
                    onCycleZoom = { boardZoomScale = nextZoomScale },
                    onResetClick = { viewModel.startNewGame() },
                    onSelectDifficulty = { viewModel.setDifficulty(it) },
                    onToggleExpertOrientation = { viewModel.toggleOrientation() },
                    onToggleInteractionMode = { viewModel.toggleInteractionMode() },
                    onToggleSound = { viewModel.toggleSound() },
                    onToggleOledMode = { viewModel.toggleOledMode() },
                    onOpenHapticSettings = { viewModel.showHapticSettingsDialog(true) },
                    onOpenStats = { viewModel.showStatsDialog(true) },
                    onBackToHome = onBackToHome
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
                        gameTitle = "Minesweeper",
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
            gameLabel = "Minesweeper",
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (showGameOverDialog) {
        if (uiState.status == GameStatus.WON) {
            val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.MINESWEEPER)
            ArcadeVictoryDialog(
                title = "Victory!",
                subtitle = if (showTimer) {
                    "You cleared the ${uiState.difficulty.name} board in ${formatGameTime(uiState.timerSeconds)}."
                } else {
                    "You cleared the ${uiState.difficulty.name} board!"
                },
                isNewBest = showTimer && uiState.isNewBestTime,
                isOledMode = uiState.isOledMode,
                onPlayAgain = {
                    showGameOverDialog = false
                    viewModel.startNewGame()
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
                }
            )
        } else {
            GameOverDialog(
                status = uiState.status,
                timerSeconds = uiState.timerSeconds,
                difficulty = uiState.difficulty,
                isNewBestTime = uiState.isNewBestTime,
                isOledMode = uiState.isOledMode,
                showTimer = showTimer,
                onPlayAgain = {
                    showGameOverDialog = false
                    viewModel.startNewGame()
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
    if (uiState.showHapticSettingsDialog) {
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
            leftCounterSettingTitle = "Show Mines Counter",
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.MINESWEEPER, it) },
            onOpenTutorial = {
                viewModel.showHapticSettingsDialog(false)
                showTutorialDialog = true
            },
            onDismiss = { viewModel.showHapticSettingsDialog(false) },
            gameOptionsContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Difficulty",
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
                            ArcadePillButton(
                                label = "Beginner",
                                selected = uiState.difficulty.type == DifficultyType.BEGINNER,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { viewModel.setDifficulty(Difficulty.BEGINNER) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_beginner"
                            )
                            ArcadePillButton(
                                label = "Interm.",
                                selected = uiState.difficulty.type == DifficultyType.INTERMEDIATE,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { viewModel.setDifficulty(Difficulty.INTERMEDIATE) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_intermediate"
                            )
                            ArcadePillButton(
                                label = "Expert",
                                selected = uiState.difficulty.type == DifficultyType.EXPERT,
                                isOledMode = uiState.isOledMode,
                                accentColor = colors.pillActiveBg,
                                onClick = { viewModel.setDifficulty(Difficulty.EXPERT_PORTRAIT) },
                                modifier = Modifier.weight(1f),
                                testTag = "diff_expert"
                            )
                        }
                    }

                    SettingsOptionDivider()

                    val dialogTitleColor = if (effectiveOled) Color.White else MaterialTheme.colorScheme.onSurface
                    val dialogSubColor = if (effectiveOled) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant

                    SettingsSwitchRow(
                        title = "Dim Satisfied Numbers",
                        subtitle = "Fade numbers that already have the matching number of nearby flags",
                        checked = appSettings.minesweeperDimSatisfiedNumbers,
                        onCheckedChange = { AppSettingsStore.setMinesweeperDimSatisfiedNumbers(context, it) },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor,
                        switchTestTag = "minesweeper_dim_satisfied_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Over-Flag Warning",
                        subtitle = "Highlight numbers in red when too many adjacent flags are placed",
                        checked = appSettings.minesweeperOverFlagWarning,
                        onCheckedChange = { AppSettingsStore.setMinesweeperOverFlagWarning(context, it) },
                        titleColor = dialogTitleColor,
                        subTextColor = dialogSubColor,
                        switchTestTag = "minesweeper_over_flag_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Hold Number to Highlight",
                        subtitle = "Press and hold a revealed number to highlight its 8 surrounding squares",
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
}
