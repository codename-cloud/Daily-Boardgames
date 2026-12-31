package com.example.spider

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.cards.AnimatedBoardCard
import com.example.cards.BoardCardPlacement
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.EmptyCardSlot
import com.example.cards.PlayingCard
import com.example.cards.PlayingCardView
import com.example.cards.Rank
import com.example.cards.TableauScrollIndicator
import com.example.cards.computeTableauCascadeOffsets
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
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.RestartConfirmationDialog
import com.example.common.ModeSwitchConfirmationDialog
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun SpiderScreen(
    viewModel: SpiderViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.SPIDER_SOLITAIRE)) {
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
    var pendingSuitModeSwitch by remember { mutableStateOf<SpiderSuitMode?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
    val showTimer = appSettings.isTimerEnabled(GameDestination.SPIDER_SOLITAIRE)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.SPIDER_SOLITAIRE)
    val colors = rememberArcadeThemeColors(uiState.isOledMode)
    val boardBackground = rememberCardBoardBackground(
        felt = appSettings.spiderTableFelt,
        isOledMode = uiState.isOledMode,
        defaultBackground = colors.screenBackground
    )
    val isCustomFelt = appSettings.spiderTableFelt != CardTableFelt.DEFAULT
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val game = uiState.game
    val isLandscape = rememberIsLandscapeLayout()

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.SPIDER_SOLITAIRE, game.suitMode.name)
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
                title = stringResource(R.string.game_title_spider),
                leftCounterValue = game.moves,
                leftCounterTag = "spider_moves_counter",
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
                        label = game.suitMode.label,
                        selected = game.suitMode,
                        options = SpiderSuitMode.entries,
                        optionLabel = { it.label },
                        onSelect = { mode ->
                            if (mode != game.suitMode) {
                                if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                    pendingSuitModeSwitch = mode
                                } else {
                                    viewModel.setSuitMode(mode)
                                }
                            }
                        },
                        isOledMode = uiState.isOledMode,
                        accentColor = Color(0xFF7C3AED),
                        contentDescriptionLabel = stringResource(R.string.spider_switch_suit_cd, game.suitMode.label),
                        testTag = "spider_mode_label"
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
                            testTag = "spider_autocomplete_button"
                        )
                    }
                    ArcadePillButton(
                        label = stringResource(R.string.action_undo),
                        selected = false,
                        enabled = uiState.canUndo && !uiState.isAutoCompleting,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "spider_undo_button"
                    )
                },
                subRowLeftContent = { _ ->
                    ArcadeModeQuickSwitchChip(
                        label = game.suitMode.label,
                        selected = game.suitMode,
                        options = SpiderSuitMode.entries,
                        optionLabel = { it.label },
                        onSelect = { mode ->
                            if (mode != game.suitMode) {
                                if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                    pendingSuitModeSwitch = mode
                                } else {
                                    viewModel.setSuitMode(mode)
                                }
                            }
                        },
                        isOledMode = uiState.isOledMode,
                        accentColor = Color(0xFF7C3AED),
                        contentDescriptionLabel = stringResource(R.string.spider_switch_suit_cd, game.suitMode.label),
                        testTag = "spider_mode_label"
                    )
                },
                subRowRightContent = { _ ->
                    ArcadePillButton(
                        label = stringResource(R.string.action_undo),
                        selected = false,
                        enabled = uiState.canUndo && !uiState.isAutoCompleting,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "spider_undo_button"
                    )
                }
            )
            }

            if (!isLandscape) {
                com.example.common.CardAutoFinishBar(
                    visible = uiState.canAutoComplete && !uiState.isAutoCompleting,
                    onClick = { viewModel.triggerAutoComplete() },
                    testTag = "spider_autocomplete_button"
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(
                        safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
            ) {
                SpiderPlayfield(
                    game = game,
                    dealGeneration = uiState.dealGeneration,
                    selection = uiState.selection,
                    handedness = uiState.handedness,
                    highlightEmptyColumns = uiState.stockBlockedMessage != null,
                    isOledMode = uiState.isOledMode,
                    isLandscape = isLandscape,
                    onStockClick = viewModel::onStockClick,
                    onTableauCardClick = viewModel::onTableauCardClick,
                    cardBackTheme = appSettings.spiderCardBackTheme,
                    boardBackground = boardBackground,
                    isDarkFelt = isCustomFelt,
                    modifier = Modifier.fillMaxSize()
                )

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = stringResource(R.string.game_title_spider),
                        subtitle = game.suitMode.label,
                        timerSeconds = uiState.timerSeconds,
                        showTimer = showTimer,
                        isOledMode = uiState.isOledMode,
                        onResume = { viewModel.resumeGame() },
                        onBackToHome = onBackToHome
                    )
                }

                var lastStockBlockedMessage by remember { mutableStateOf("") }
                val activeStockBlockedMessage = uiState.stockBlockedMessage
                if (activeStockBlockedMessage != null) {
                    lastStockBlockedMessage = activeStockBlockedMessage
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeStockBlockedMessage != null,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF991B1B).copy(alpha = 0.94f))
                            .border(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("spider_stock_blocked_banner")
                    ) {
                        Text(
                            text = activeStockBlockedMessage ?: lastStockBlockedMessage,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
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
            gameLabel = stringResource(R.string.game_title_spider),
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SPIDER_SOLITAIRE)
        val spiderTitle = stringResource(R.string.game_title_spider)
        val suitModeLabel = game.suitMode.label
        val movesDetail = pluralStringResource(R.plurals.daily_challenge_moves_used, game.moves, game.moves)
        ArcadeVictoryDialog(
            title = stringResource(R.string.spider_victory_title),
            subtitle = if (showTimer) {
                stringResource(R.string.spider_victory_timed, formatGameTime(uiState.timerSeconds), game.moves)
            } else {
                stringResource(R.string.spider_victory_untimed, game.moves)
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
                    spiderTitle,
                    suitModeLabel,
                    activeDailyDateKey,
                    uiState.timerSeconds,
                    showTimer,
                    movesDetail
                ) {
                    if (uiState.isDailyChallenge) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = spiderTitle,
                            modeLabel = suitModeLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = movesDetail
                        )
                    } else {
                        ShareResultUtils.buildResultShareText(
                            context = context,
                            gameTitle = spiderTitle,
                            modeLabel = suitModeLabel,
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
                        spiderTitle
                    ),
                    shareTag = "spider_daily_share_button",
                    copyTag = "spider_daily_copy_button",
                    collapsible = true,
                    isOledMode = uiState.isOledMode
                )
            }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isOledMode = uiState.isOledMode,
            singleTapAutoMove = appSettings.spiderSingleTapAutoMove,
            onToggleSingleTapAutoMove = {
                AppSettingsStore.setSingleTapAutoMove(context, GameDestination.SPIDER_SOLITAIRE, it)
            },
            cardBackTheme = appSettings.spiderCardBackTheme,
            onSelectCardBackTheme = {
                AppSettingsStore.setCardBackTheme(context, GameDestination.SPIDER_SOLITAIRE, it)
            },
            tableFelt = appSettings.spiderTableFelt,
            onSelectTableFelt = {
                AppSettingsStore.setTableFelt(context, GameDestination.SPIDER_SOLITAIRE, it)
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
                AppSettingsStore.setTimerEnabled(context, GameDestination.SPIDER_SOLITAIRE, it)
            },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.SPIDER_SOLITAIRE, it)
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
                            text = stringResource(R.string.spider_suit_difficulty_title),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpiderSuitMode.entries.forEach { mode ->
                                ArcadePillButton(
                                    label = mode.label,
                                    selected = game.suitMode == mode,
                                    isOledMode = uiState.isOledMode,
                                    onClick = {
                                        if (mode != game.suitMode) {
                                            if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                                pendingSuitModeSwitch = mode
                                            } else {
                                                viewModel.setSuitMode(mode)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "spider_suit_${mode.suitCount}_pill"
                                )
                            }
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
                                testTag = "spider_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = stringResource(Handedness.RIGHT_HANDED.labelRes),
                                selected = uiState.handedness == Handedness.RIGHT_HANDED,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setHandedness(Handedness.RIGHT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "spider_right_handed_pill"
                            )
                        }
                    }
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        SpiderStatsDialog(
            stats = uiState.statsByMode,
            initialMode = uiState.game.suitMode,
            isOledMode = uiState.isOledMode,
            onReset = { mode -> viewModel.resetStats(mode) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.SPIDER_SOLITAIRE,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.SPIDER_SOLITAIRE)
                showTutorialDialog = false
            }
        )
    }

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingSuitModeSwitch,
        gameTitle = stringResource(R.string.game_title_spider),
        isOledMode = uiState.isOledMode,
        labelFor = { it.label },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setSuitMode(target)
        },
        onDismiss = { pendingSuitModeSwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_spider),
            variantLabel = game.suitMode.label,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = Color(0xFF7C3AED),
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_spider),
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
