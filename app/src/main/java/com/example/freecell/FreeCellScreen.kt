package com.example.freecell

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.AnimatedBoardCard
import com.example.cards.CardTableFelt
import com.example.cards.BoardCardPlacement
import com.example.cards.EmptyCardSlot
import com.example.cards.TableauScrollIndicator
import com.example.cards.computeTableauCascadeOffsets
import com.example.cards.rememberCardBoardBackground
import com.example.common.AppSettingsStore
import com.example.common.ArcadeGameHUD
import com.example.common.ArcadeModeToggleChip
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
import com.example.common.ResetStatsConfirmationDialog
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
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun FreeCellScreen(
    viewModel: FreeCellViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.FREECELL)) {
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
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
    val showTimer = appSettings.isTimerEnabled(GameDestination.FREECELL)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.FREECELL)
    val colors = rememberArcadeThemeColors(uiState.isOledMode)
    val boardBackground = rememberCardBoardBackground(
        felt = appSettings.freecellTableFelt,
        isOledMode = uiState.isOledMode,
        defaultBackground = colors.screenBackground
    )
    val isCustomFelt = appSettings.freecellTableFelt != CardTableFelt.DEFAULT
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val game = uiState.game
    val isLandscape = rememberIsLandscapeLayout()

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.FREECELL, "CLASSIC")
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
                ArcadeGameHUD(
                title = stringResource(R.string.game_title_freecell),
                leftCounterValue = game.moves,
                leftCounterTag = "freecell_moves_counter",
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ArcadeModeToggleChip(
                            checked = uiState.isAutoFoundationEnabled,
                            checkedLabel = stringResource(R.string.freecell_auto_move),
                            uncheckedLabel = stringResource(R.string.freecell_manual),
                            onToggle = {
                                viewModel.setAutoFoundationEnabled(!uiState.isAutoFoundationEnabled)
                            },
                            isOledMode = uiState.isOledMode,
                            testTag = "freecell_mode_label"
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
                                testTag = "freecell_autocomplete_button"
                            )
                        }
                        ArcadePillButton(
                            label = stringResource(R.string.action_undo),
                            selected = false,
                            enabled = uiState.canUndo && !uiState.isAutoCompleting,
                            isOledMode = uiState.isOledMode,
                            onClick = { viewModel.undo() },
                            testTag = "freecell_undo_button"
                        )
                    }
                },
                subRowLeftContent = { _ ->
                    ArcadeModeToggleChip(
                        checked = uiState.isAutoFoundationEnabled,
                        checkedLabel = stringResource(R.string.freecell_auto_move),
                        uncheckedLabel = stringResource(R.string.freecell_manual),
                        onToggle = {
                            viewModel.setAutoFoundationEnabled(!uiState.isAutoFoundationEnabled)
                        },
                        isOledMode = uiState.isOledMode,
                        testTag = "freecell_mode_label"
                    )
                },
                subRowRightContent = { _ ->
                    ArcadePillButton(
                        label = stringResource(R.string.action_undo),
                        selected = false,
                        enabled = uiState.canUndo && !uiState.isAutoCompleting,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "freecell_undo_button"
                    )
                }
            )
            }

            if (!isLandscape) {
                com.example.common.CardAutoFinishBar(
                    visible = uiState.canAutoComplete && !uiState.isAutoCompleting,
                    onClick = { viewModel.triggerAutoComplete() },
                    testTag = "freecell_autocomplete_button"
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                FreeCellPlayfield(
                    game = game,
                    dealGeneration = uiState.dealGeneration,
                    selection = uiState.selection,
                    isOledMode = uiState.isOledMode,
                    isLandscape = isLandscape,
                    onFreeCellClick = viewModel::onFreeCellClick,
                    onFoundationClick = viewModel::onFoundationClick,
                    onTableauCardClick = viewModel::onTableauCardClick,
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
                        gameTitle = stringResource(R.string.game_title_freecell),
                        subtitle = stringResource(R.string.freecell_deal_subtitle, game.dealNumber),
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

                var lastMoveBlockedMessage by remember { mutableStateOf("") }
                val activeMoveBlockedMessage = uiState.moveBlockedMessage
                if (activeMoveBlockedMessage != null) {
                    lastMoveBlockedMessage = activeMoveBlockedMessage
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeMoveBlockedMessage != null,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(
                            safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                        .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF991B1B).copy(alpha = 0.94f))
                            .border(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("freecell_move_blocked_banner")
                    ) {
                        Text(
                            text = activeMoveBlockedMessage ?: lastMoveBlockedMessage,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (uiState.showDailyStreakDialog) {
        DailyStreakDialog(
            streak = uiState.dailyStreak,
            isOledMode = uiState.isOledMode,
            gameLabel = stringResource(R.string.game_title_freecell),
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.FREECELL)
        val freecellTitle = stringResource(R.string.game_title_freecell)
        val dealLabel = stringResource(R.string.freecell_deal_subtitle, game.dealNumber)
        val movesDetail = pluralStringResource(R.plurals.daily_challenge_moves_used, game.moves, game.moves)
        ArcadeVictoryDialog(
            title = stringResource(R.string.freecell_victory_title),
            subtitle = if (showTimer) {
                stringResource(R.string.freecell_victory_timed, game.dealNumber, formatGameTime(uiState.timerSeconds), game.moves)
            } else {
                stringResource(R.string.freecell_victory_untimed, game.dealNumber, game.moves)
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
                    freecellTitle,
                    dealLabel,
                    activeDailyDateKey,
                    uiState.timerSeconds,
                    showTimer,
                    movesDetail
                ) {
                    if (uiState.isDailyChallenge) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = freecellTitle,
                            modeLabel = dealLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = movesDetail
                        )
                    } else {
                        ShareResultUtils.buildResultShareText(
                            context = context,
                            gameTitle = freecellTitle,
                            modeLabel = dealLabel,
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
                        freecellTitle
                    ),
                    shareTag = "freecell_daily_share_button",
                    copyTag = "freecell_daily_copy_button",
                    collapsible = true,
                    isOledMode = uiState.isOledMode
                )
            }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isOledMode = uiState.isOledMode,
            singleTapAutoMove = appSettings.freecellSingleTapAutoMove,
            onToggleSingleTapAutoMove = {
                AppSettingsStore.setSingleTapAutoMove(context, GameDestination.FREECELL, it)
            },
            tableFelt = appSettings.freecellTableFelt,
            onSelectTableFelt = {
                AppSettingsStore.setTableFelt(context, GameDestination.FREECELL, it)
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
                AppSettingsStore.setTimerEnabled(context, GameDestination.FREECELL, it)
            },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.FREECELL, it)
            },
            leftCounterSettingTitle = stringResource(R.string.settings_show_moves_counter),
            onOpenTutorial = {
                viewModel.showSettingsDialog(false)
                showTutorialDialog = true
            },
            onDismiss = { viewModel.showSettingsDialog(false) },
            gameOptionsContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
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

                    SettingsSwitchRow(
                        title = stringResource(R.string.freecell_auto_foundation_title),
                        subtitle = stringResource(R.string.freecell_auto_foundation_desc),
                        checked = uiState.isAutoFoundationEnabled,
                        onCheckedChange = { viewModel.setAutoFoundationEnabled(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "freecell_auto_switch"
                    )
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        FreeCellStatsDialog(
            stats = uiState.stats,
            isOledMode = uiState.isOledMode,
            onReset = { viewModel.resetStats() },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.FREECELL,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.FREECELL)
                showTutorialDialog = false
            }
        )
    }

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_freecell),
            variantLabel = stringResource(R.string.freecell_variant_classic),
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
            gameTitle = stringResource(R.string.game_title_freecell),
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
