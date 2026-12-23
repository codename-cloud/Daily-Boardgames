package com.example.solitaire

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.CardTableFelt
import com.example.cards.rememberCardBoardBackground
import com.example.common.AppSettingsStore
import com.example.common.ArcadeGameHUD
import com.example.common.ArcadeModeQuickSwitchChip
import com.example.common.ArcadePillButton
import com.example.common.ArcadeVictoryDialog
import com.example.common.DailyStreakDialog
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.Handedness
import com.example.common.ModeSwitchConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.formatGameTime
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination

@Composable
fun SolitaireScreen(
    viewModel: SolitaireViewModel,
    onBackToHome: () -> Unit,
    onPlayNextDailyGame: ((GameDestination) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHome)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showTutorialDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppSettingsStore.init(context)
        viewModel.refreshSharedSettings()
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.SOLITAIRE)) {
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
    var pendingDrawModeSwitch by remember { mutableStateOf<SolitaireDrawMode?>(null) }
    val showTimer = appSettings.isTimerEnabled(GameDestination.SOLITAIRE)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.SOLITAIRE)
    val colors = rememberArcadeThemeColors(uiState.isOledMode)
    val boardBackground = rememberCardBoardBackground(
        felt = appSettings.solitaireTableFelt,
        isOledMode = uiState.isOledMode,
        defaultBackground = colors.screenBackground
    )
    val isCustomFelt = appSettings.solitaireTableFelt != CardTableFelt.DEFAULT
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val game = uiState.game
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = boardBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(boardBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.hudBackground)
                    .gameHudInsetsPadding()
            ) {
                val onSelectDrawMode: (SolitaireDrawMode) -> Unit = { mode ->
                    if (mode != game.drawMode) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingDrawModeSwitch = mode
                        } else {
                            viewModel.setDrawMode(mode)
                        }
                    }
                }
                ArcadeGameHUD(
                title = "Solitaire",
                leftCounterValue = game.moves,
                leftCounterTag = "solitaire_moves_counter",
                leftCounterLabel = "MOVES",
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame() },
                onReplayDeal = { viewModel.restartCurrentDeal() },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    ArcadeModeQuickSwitchChip(
                        label = game.drawMode.label,
                        selected = game.drawMode,
                        options = SolitaireDrawMode.entries,
                        optionLabel = { it.label },
                        onSelect = onSelectDrawMode,
                        isOledMode = uiState.isOledMode,
                        contentDescriptionLabel = "Switch Solitaire draw mode: ${game.drawMode.label}",
                        testTag = "solitaire_draw_mode_label"
                    )
                    if (uiState.canAutoComplete && !uiState.isAutoCompleting) {
                        ArcadePillButton(
                            label = "Auto-Finish",
                            selected = true,
                            isOledMode = uiState.isOledMode,
                            accentColor = Color(0xFF16A34A),
                            onClick = { viewModel.triggerAutoComplete() },
                            testTag = "solitaire_autocomplete_button"
                        )
                    }
                    ArcadePillButton(
                        label = "Undo",
                        selected = false,
                        enabled = uiState.canUndo,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "solitaire_undo_button"
                    )
                },
                subRowLeftContent = { isCondensed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ArcadeModeQuickSwitchChip(
                            label = game.drawMode.label,
                            selected = game.drawMode,
                            options = SolitaireDrawMode.entries,
                            optionLabel = { it.label },
                            onSelect = onSelectDrawMode,
                            isOledMode = uiState.isOledMode,
                            contentDescriptionLabel = "Switch Solitaire draw mode: ${game.drawMode.label}",
                            testTag = "solitaire_draw_mode_label"
                        )
                        if (isCondensed && uiState.canAutoComplete && !uiState.isAutoCompleting) {
                            ArcadePillButton(
                                label = "Auto-Finish",
                                selected = true,
                                isOledMode = uiState.isOledMode,
                                accentColor = Color(0xFF16A34A),
                                onClick = { viewModel.triggerAutoComplete() },
                                testTag = "solitaire_autocomplete_button"
                            )
                        }
                    }
                },
                subRowRightContent = { isCondensed ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!isCondensed && uiState.canAutoComplete && !uiState.isAutoCompleting) {
                            ArcadePillButton(
                                label = "Auto-Finish",
                                selected = true,
                                isOledMode = uiState.isOledMode,
                                accentColor = Color(0xFF16A34A),
                                onClick = { viewModel.triggerAutoComplete() },
                                testTag = "solitaire_autocomplete_button"
                            )
                        }
                        ArcadePillButton(
                            label = "Undo",
                            selected = false,
                            enabled = uiState.canUndo,
                            isOledMode = uiState.isOledMode,
                            onClick = { viewModel.undo() },
                            testTag = "solitaire_undo_button"
                        )
                    }
                }
            )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                SolitairePlayfield(
                    game = game,
                    dealGeneration = uiState.dealGeneration,
                    selection = uiState.selection,
                    handedness = uiState.handedness,
                    isOledMode = uiState.isOledMode,
                    isLandscape = isLandscape,
                    onStockClick = viewModel::onStockClick,
                    onWasteClick = viewModel::onWasteClick,
                    onFoundationClick = viewModel::onFoundationClick,
                    onTableauCardClick = viewModel::onTableauCardClick,
                    cardBackTheme = appSettings.solitaireCardBackTheme,
                    boardBackground = boardBackground,
                    isDarkFelt = isCustomFelt,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                )

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = "Solitaire",
                        subtitle = game.drawMode.label,
                        timerSeconds = uiState.timerSeconds,
                        showTimer = showTimer,
                        isOledMode = uiState.isOledMode,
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

    if (uiState.showDailyStreakDialog) {
        DailyStreakDialog(
            streak = uiState.dailyStreak,
            isOledMode = uiState.isOledMode,
            gameLabel = "Solitaire",
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SOLITAIRE)
        ArcadeVictoryDialog(
            title = "Solitaire Cleared!",
            subtitle = if (showTimer) {
                "Completed in ${formatGameTime(uiState.timerSeconds)} with ${game.moves} moves!"
            } else {
                "Completed in ${game.moves} moves!"
            },
            isNewBest = showTimer && uiState.isNewBestTime,
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame() },
            onBackToHome = {
                viewModel.dismissVictoryDialog()
                onBackToHome()
            },
            onDismiss = { viewModel.dismissVictoryDialog() },
            nextDailyGame = if (onPlayNextDailyGame != null) nextDailyGame else null,
            onPlayNextGame = onPlayNextDailyGame?.let { navigate ->
                { next ->
                    viewModel.dismissVictoryDialog()
                    navigate(next)
                }
            }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isOledMode = uiState.isOledMode,
            singleTapAutoMove = appSettings.solitaireSingleTapAutoMove,
            onToggleSingleTapAutoMove = {
                AppSettingsStore.setSingleTapAutoMove(context, GameDestination.SOLITAIRE, it)
            },
            cardBackTheme = appSettings.solitaireCardBackTheme,
            onSelectCardBackTheme = {
                AppSettingsStore.setCardBackTheme(context, GameDestination.SOLITAIRE, it)
            },
            tableFelt = appSettings.solitaireTableFelt,
            onSelectTableFelt = {
                AppSettingsStore.setTableFelt(context, GameDestination.SOLITAIRE, it)
            },
            fourColorDeck = appSettings.fourColorDeck,
            onToggleFourColorDeck = {
                AppSettingsStore.setFourColorDeck(context, it)
            },
            courtCardStyle = appSettings.courtCardStyle,
            onSelectCourtCardStyle = {
                AppSettingsStore.setCourtCardStyle(context, it)
            },
            isTimerEnabled = showTimer,
            onToggleTimer = {
                AppSettingsStore.setTimerEnabled(context, GameDestination.SOLITAIRE, it)
            },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.SOLITAIRE, it)
            },
            leftCounterSettingTitle = "Show Moves Counter",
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
                            text = "Draw Mode",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val onSelectDrawMode: (SolitaireDrawMode) -> Unit = { mode ->
                                if (mode != game.drawMode) {
                                    if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                        pendingDrawModeSwitch = mode
                                    } else {
                                        viewModel.setDrawMode(mode)
                                    }
                                }
                            }
                            ArcadePillButton(
                                label = "Draw 1",
                                selected = game.drawMode == SolitaireDrawMode.DRAW_1,
                                isOledMode = uiState.isOledMode,
                                onClick = { onSelectDrawMode(SolitaireDrawMode.DRAW_1) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_draw1_pill"
                            )
                            ArcadePillButton(
                                label = "Draw 3",
                                selected = game.drawMode == SolitaireDrawMode.DRAW_3,
                                isOledMode = uiState.isOledMode,
                                onClick = { onSelectDrawMode(SolitaireDrawMode.DRAW_3) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_draw3_pill"
                            )
                        }
                    }

                    SettingsOptionDivider()

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Layout Handedness",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArcadePillButton(
                                label = Handedness.LEFT_HANDED.label,
                                selected = uiState.handedness == Handedness.LEFT_HANDED,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setHandedness(Handedness.LEFT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = Handedness.RIGHT_HANDED.label,
                                selected = uiState.handedness == Handedness.RIGHT_HANDED,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setHandedness(Handedness.RIGHT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_right_handed_pill"
                            )
                        }
                    }
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        SolitaireStatsDialog(
            stats = uiState.statsByMode,
            initialMode = uiState.game.drawMode,
            isOledMode = uiState.isOledMode,
            onReset = { mode -> viewModel.resetStats(mode) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.SOLITAIRE,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.SOLITAIRE)
                showTutorialDialog = false
            }
        )
    }

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDrawModeSwitch,
        gameTitle = "Solitaire",
        isOledMode = uiState.isOledMode,
        labelFor = { if (it == SolitaireDrawMode.DRAW_1) "Draw 1" else "Draw 3" },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setDrawMode(target)
        },
        onDismiss = { pendingDrawModeSwitch = null }
    )
}

