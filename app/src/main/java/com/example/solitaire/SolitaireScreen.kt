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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.cards.CardTableFelt
import com.example.cards.rememberCardBoardBackground
import com.example.common.AppSettingsStore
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
import com.example.common.Handedness
import com.example.common.ModeSwitchConfirmationDialog
import com.example.common.RestartConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.ShareResultActionRow
import com.example.common.ShareResultUtils
import com.example.common.formatGameTime
import com.example.common.formatNewBestCaption
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberIsLandscapeLayout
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
    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    var pendingDrawModeSwitch by remember { mutableStateOf<SolitaireDrawMode?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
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
    val isLandscape = rememberIsLandscapeLayout()

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.SOLITAIRE, game.drawMode.name)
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
                title = stringResource(R.string.game_title_solitaire),
                leftCounterValue = game.moves,
                leftCounterTag = "solitaire_moves_counter",
                leftCounterLabel = stringResource(R.string.hud_label_moves),
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame(isDailyChallenge = false) },
                onReplayDeal = { viewModel.restartCurrentDeal() },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                isDailyChallenge = uiState.isDailyChallenge,
                isDailyChallengeCompletedToday = isDailyCompletedToday,
                onOpenDailyChallenge = { showDailyChallengeDialog = true },
                highlightResetPulse = uiState.isNoMoreMoves,
                landscapeActionsContent = {
                    ArcadeModeQuickSwitchChip(
                        label = game.drawMode.label,
                        selected = game.drawMode,
                        options = SolitaireDrawMode.entries,
                        optionLabel = { it.label },
                        onSelect = onSelectDrawMode,
                        isOledMode = uiState.isOledMode,
                        contentDescriptionLabel = stringResource(R.string.solitaire_switch_draw_cd, game.drawMode.label),
                        testTag = "solitaire_draw_mode_label"
                    )
                    if (uiState.canAutoComplete && !uiState.isAutoCompleting) {
                        ArcadePillButton(
                            label = stringResource(R.string.action_auto_finish),
                            selected = true,
                            isOledMode = uiState.isOledMode,
                            accentColor = if (com.example.ui.theme.LocalColorblindMode.current) {
                                com.example.ui.theme.ColorblindSuccessLight
                            } else {
                                Color(0xFF16A34A)
                            },
                            onClick = { viewModel.triggerAutoComplete() },
                            testTag = "solitaire_autocomplete_button"
                        )
                    }
                    ArcadePillButton(
                        label = stringResource(R.string.action_undo),
                        selected = false,
                        enabled = uiState.canUndo,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "solitaire_undo_button"
                    )
                },
                subRowLeftContent = { _ ->
                    ArcadeModeQuickSwitchChip(
                        label = game.drawMode.label,
                        selected = game.drawMode,
                        options = SolitaireDrawMode.entries,
                        optionLabel = { it.label },
                        onSelect = onSelectDrawMode,
                        isOledMode = uiState.isOledMode,
                        contentDescriptionLabel = stringResource(R.string.solitaire_switch_draw_cd, game.drawMode.label),
                        testTag = "solitaire_draw_mode_label"
                    )
                },
                subRowRightContent = { _ ->
                    ArcadePillButton(
                        label = stringResource(R.string.action_undo),
                        selected = false,
                        enabled = uiState.canUndo,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "solitaire_undo_button"
                    )
                }
            )
            }

            if (!isLandscape) {
                com.example.common.CardAutoFinishBar(
                    visible = uiState.canAutoComplete && !uiState.isAutoCompleting,
                    onClick = { viewModel.triggerAutoComplete() },
                    testTag = "solitaire_autocomplete_button"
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
                        gameTitle = stringResource(R.string.game_title_solitaire),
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
            gameLabel = stringResource(R.string.game_title_solitaire),
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SOLITAIRE)
        val solitaireTitle = stringResource(R.string.game_title_solitaire)
        val drawModeLabel = game.drawMode.label
        val movesDetail = pluralStringResource(R.plurals.daily_challenge_moves_used, game.moves, game.moves)
        ArcadeVictoryDialog(
            title = stringResource(R.string.solitaire_victory_title),
            subtitle = if (showTimer) {
                stringResource(R.string.solitaire_victory_timed, formatGameTime(uiState.timerSeconds), game.moves)
            } else {
                stringResource(R.string.solitaire_victory_untimed, game.moves)
            },
            isNewBest = uiState.isNewBestTime,
            newBestTimeLabel = formatNewBestCaption(
                showTimer = showTimer,
                timeSeconds = uiState.timerSeconds,
                previousBestSeconds = uiState.previousBestTimeSeconds
            ),
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame(isDailyChallenge = false) },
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
            },
            detailContent = {
                val shareText = remember(
                    context,
                    uiState.isDailyChallenge,
                    solitaireTitle,
                    drawModeLabel,
                    activeDailyDateKey,
                    uiState.timerSeconds,
                    showTimer,
                    movesDetail
                ) {
                    if (uiState.isDailyChallenge) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = solitaireTitle,
                            modeLabel = drawModeLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = movesDetail
                        )
                    } else {
                        ShareResultUtils.buildResultShareText(
                            context = context,
                            gameTitle = solitaireTitle,
                            modeLabel = drawModeLabel,
                            timerSeconds = if (showTimer) uiState.timerSeconds else null,
                            statDetail = movesDetail
                        )
                    }
                }
                ShareResultActionRow(
                    shareText = shareText,
                    clipboardLabel = stringResource(
                        if (uiState.isDailyChallenge) R.string.daily_challenge_clipboard_label
                        else R.string.game_result_clipboard_label,
                        solitaireTitle
                    ),
                    shareTag = "solitaire_daily_share_button",
                    copyTag = "solitaire_daily_copy_button",
                    collapsible = true,
                    isOledMode = uiState.isOledMode
                )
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
            leftCounterSettingTitle = stringResource(R.string.settings_show_moves_counter),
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
                            text = stringResource(R.string.solitaire_draw_mode_title),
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
                                label = stringResource(R.string.solitaire_draw_1),
                                selected = game.drawMode == SolitaireDrawMode.DRAW_1,
                                isOledMode = uiState.isOledMode,
                                onClick = { onSelectDrawMode(SolitaireDrawMode.DRAW_1) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_draw1_pill"
                            )
                            ArcadePillButton(
                                label = stringResource(R.string.solitaire_draw_3),
                                selected = game.drawMode == SolitaireDrawMode.DRAW_3,
                                isOledMode = uiState.isOledMode,
                                onClick = { onSelectDrawMode(SolitaireDrawMode.DRAW_3) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_draw3_pill"
                            )
                        }
                    }

                    SettingsOptionDivider()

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
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText
                    )

                    SettingsOptionDivider()

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_layout_handedness),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArcadePillButton(
                                label = stringResource(Handedness.LEFT_HANDED.labelRes),
                                selected = uiState.handedness == Handedness.LEFT_HANDED,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setHandedness(Handedness.LEFT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = stringResource(Handedness.RIGHT_HANDED.labelRes),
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

    val draw1Label = stringResource(R.string.solitaire_draw_1)
    val draw3Label = stringResource(R.string.solitaire_draw_3)
    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDrawModeSwitch,
        gameTitle = stringResource(R.string.game_title_solitaire),
        isOledMode = uiState.isOledMode,
        labelFor = { if (it == SolitaireDrawMode.DRAW_1) draw1Label else draw3Label },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setDrawMode(target)
        },
        onDismiss = { pendingDrawModeSwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_solitaire),
            variantLabel = game.drawMode.label,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = Color(0xFF059669),
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_solitaire),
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

