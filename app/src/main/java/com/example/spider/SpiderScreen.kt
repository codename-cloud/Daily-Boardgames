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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.example.common.ArcadePillButton
import com.example.common.ArcadeVictoryDialog
import com.example.common.DailyStreakDialog
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.Handedness
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.ModeSwitchConfirmationDialog
import com.example.common.RestartConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.formatGameTime
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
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
    var showReplayConfirmDialog by remember { mutableStateOf(false) }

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
    var pendingSuitModeSwitch by remember { mutableStateOf<SpiderSuitMode?>(null) }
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
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val handleReplayClick = {
        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
            showReplayConfirmDialog = true
        } else {
            viewModel.restartCurrentDeal()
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
                title = "Spider Solitaire",
                leftCounterValue = game.moves,
                leftCounterTag = "spider_moves_counter",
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
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    if (uiState.canAutoComplete && !uiState.isAutoCompleting) {
                        ArcadePillButton(
                            label = "Finish",
                            selected = true,
                            isOledMode = uiState.isOledMode,
                            accentColor = Color(0xFF16A34A),
                            onClick = { viewModel.triggerAutoComplete() },
                            testTag = "spider_autocomplete_button"
                        )
                    }
                    ArcadePillButton(
                        label = "Undo",
                        selected = false,
                        enabled = uiState.canUndo && !uiState.isAutoCompleting,
                        isOledMode = uiState.isOledMode,
                        onClick = { viewModel.undo() },
                        testTag = "spider_undo_button"
                    )
                    ArcadePillButton(
                        label = "Replay",
                        selected = false,
                        isOledMode = uiState.isOledMode,
                        onClick = handleReplayClick,
                        testTag = "spider_replay_button"
                    )
                },
                subRowLeftContent = { isCondensed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = game.suitMode.label,
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .testTag("spider_mode_label")
                        )
                        if (isCondensed && uiState.canAutoComplete && !uiState.isAutoCompleting) {
                            ArcadePillButton(
                                label = "Finish",
                                selected = true,
                                isOledMode = uiState.isOledMode,
                                accentColor = Color(0xFF16A34A),
                                onClick = { viewModel.triggerAutoComplete() },
                                testTag = "spider_autocomplete_button"
                            )
                        }
                    }
                },
                subRowRightContent = { isCondensed ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!isCondensed && uiState.canAutoComplete && !uiState.isAutoCompleting) {
                            ArcadePillButton(
                                label = "Finish",
                                selected = true,
                                isOledMode = uiState.isOledMode,
                                accentColor = Color(0xFF16A34A),
                                onClick = { viewModel.triggerAutoComplete() },
                                testTag = "spider_autocomplete_button"
                            )
                        }
                        ArcadePillButton(
                            label = "Undo",
                            selected = false,
                            enabled = uiState.canUndo && !uiState.isAutoCompleting,
                            isOledMode = uiState.isOledMode,
                            onClick = { viewModel.undo() },
                            testTag = "spider_undo_button"
                        )
                        ArcadePillButton(
                            label = "Replay",
                            selected = false,
                            isOledMode = uiState.isOledMode,
                            onClick = handleReplayClick,
                            testTag = "spider_replay_button"
                        )
                    }
                }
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
                        gameTitle = "Spider Solitaire",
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
            gameLabel = "Spider Solitaire",
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SPIDER_SOLITAIRE)
        ArcadeVictoryDialog(
            title = "Spider Cleared!",
            subtitle = if (showTimer) {
                "Completed all 8 runs in ${formatGameTime(uiState.timerSeconds)} (${game.moves} moves)!"
            } else {
                "Completed all 8 runs in ${game.moves} moves!"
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

    if (showReplayConfirmDialog) {
        RestartConfirmationDialog(
            gameTitle = "Spider Solitaire",
            isOledMode = uiState.isOledMode,
            onConfirm = {
                showReplayConfirmDialog = false
                viewModel.restartCurrentDeal()
            },
            onDismiss = { showReplayConfirmDialog = false },
            title = "Replay Current Deal?",
            message = "Your current progress on this deal will be lost.",
            confirmLabel = "Replay"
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
            isTimerEnabled = showTimer,
            onToggleTimer = {
                AppSettingsStore.setTimerEnabled(context, GameDestination.SPIDER_SOLITAIRE, it)
            },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.SPIDER_SOLITAIRE, it)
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
                            text = "Suit Difficulty",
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
                                testTag = "spider_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = Handedness.RIGHT_HANDED.label,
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
        gameTitle = "Spider Solitaire",
        isOledMode = uiState.isOledMode,
        labelFor = { it.label },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setSuitMode(target)
        },
        onDismiss = { pendingSuitModeSwitch = null }
    )
}

private data class SpiderCardEntry(
    val uid: Int,
    val placement: BoardCardPlacement,
    val tapCol: Int,
    val tapCardIndex: Int
)

private class PrevSpiderStateRef(
    var dealGen: Int = -1,
    var game: SpiderGameState? = null
)

@Composable
private fun SpiderPlayfield(
    game: SpiderGameState,
    dealGeneration: Int,
    selection: SpiderSelection?,
    handedness: Handedness,
    highlightEmptyColumns: Boolean,
    isOledMode: Boolean,
    isLandscape: Boolean,
    onStockClick: () -> Unit,
    onTableauCardClick: (Int, Int) -> Unit,
    cardBackTheme: CardBackTheme = CardBackTheme.PURPLE,
    boardBackground: Color = Color.Unspecified,
    isDarkFelt: Boolean = false,
    modifier: Modifier = Modifier
) {
    val prevRef = remember { PrevSpiderStateRef() }
    val prevGame = if (prevRef.dealGen == dealGeneration) prevRef.game else null
    SideEffect {
        prevRef.dealGen = dealGeneration
        prevRef.game = game
    }

    val colors = rememberArcadeThemeColors(isOledMode)
    val tableauScrollState = rememberScrollState()
    LaunchedEffect(dealGeneration) {
        tableauScrollState.scrollTo(0)
    }

    BoxWithConstraints(
        modifier = modifier
            .padding(
                horizontal = if (isLandscape) 8.dp else 5.dp,
                vertical = if (isLandscape) 3.dp else 6.dp
            )
            .testTag("spider_board")
    ) {
        val density = LocalDensity.current
        val gap = 2.5.dp
        val boardMaxWidth = maxWidth
        val boardMaxHeight = maxHeight
        val rowSpacing = if (isLandscape) 4.dp else 9.dp
        val widthBasedCardWidth = ((boardMaxWidth - gap * 9) / 10f).coerceAtMost(64.dp)
        val maxCardHeightForLayout = if (isLandscape) {
            (boardMaxHeight * 0.245f).coerceAtLeast(44.dp)
        } else {
            180.dp
        }
        val cardWidth = minOf(widthBasedCardWidth, maxCardHeightForLayout * 0.70f)
        val cardHeight = cardWidth / 0.70f
        val cornerFont = (cardWidth.value * 0.24f).coerceIn(9f, 14f).sp
        val centerFont = (cardWidth.value * 0.42f).coerceIn(14f, 24f).sp

        val boardSizeKey = remember(boardMaxWidth, boardMaxHeight) {
            with(density) {
                (boardMaxWidth.toPx().roundToInt().toLong() shl 32) or
                    (boardMaxHeight.toPx().roundToInt().toLong() and 0xFFFFFFFFL)
            }
        }

        val isLeftHanded = handedness == Handedness.LEFT_HANDED
        val colGap = ((boardMaxWidth - cardWidth * 10) / 9f).coerceAtLeast(0.dp)
        val colStep = cardWidth + colGap
        val stockOffsetPx = if (isLeftHanded) {
            Offset.Zero
        } else {
            with(density) { Offset((colStep * 9).toPx(), 0f) }
        }
        val tableauTopY = cardHeight + rowSpacing
        val tableauAvailableHeight = (boardMaxHeight - tableauTopY).coerceAtLeast(48.dp)

        val defaultFaceDownStep = if (isLandscape) 6.dp else 7.dp
        val minFaceDownStep = 3.5.dp
        val defaultFaceUpStep = maxOf(18.dp, cardHeight * 0.28f)
        val minFaceUpStep = maxOf(17.dp, cardHeight * 0.275f)

        val colOffsets = List(10) { col ->
            val pile = game.tableau[col]
            computeTableauCascadeOffsets(
                faceUpFlags = pile.map { it.isFaceUp },
                availableHeight = tableauAvailableHeight,
                cardHeight = cardHeight,
                defaultFaceDownStep = defaultFaceDownStep,
                minFaceDownStep = minFaceDownStep,
                defaultFaceUpStep = defaultFaceUpStep,
                minFaceUpStep = minFaceUpStep
            )
        }
        val maxColBottom = colOffsets.maxOfOrNull { offsets ->
            if (offsets.isEmpty()) cardHeight else offsets.last() + cardHeight
        } ?: cardHeight
        val isTableauOverflowing = maxColBottom > tableauAvailableHeight
        val tableauContentHeight = if (isTableauOverflowing) {
            maxColBottom + 10.dp
        } else {
            tableauAvailableHeight
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .scrollable(
                    state = tableauScrollState,
                    orientation = Orientation.Vertical,
                    enabled = isTableauOverflowing,
                    reverseDirection = true,
                    flingBehavior = ScrollableDefaults.flingBehavior()
                )
        ) {
            // Layer 1a: Scrollable empty tableau column slots (measures scroll bounds)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tableauTopY)
                    .height(tableauAvailableHeight)
                    .clipToBounds()
                    .verticalScroll(tableauScrollState, enabled = false)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tableauContentHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    for (col in 0 until 10) {
                        val isEmptyCol = game.tableau[col].isEmpty()
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .fillMaxHeight()
                                .testTag("spider_tableau_$col")
                        ) {
                            EmptyCardSlot(
                                label = "",
                                isHighlighted = highlightEmptyColumns && isEmptyCol,
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                cornerRadius = 4.dp,
                                onClick = remember(col, onTableauCardClick) { { onTableauCardClick(col, 0) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Layer 1b: Pinned top row (8 completed suit piles + spacer + stock) masking scrolled cards underneath
            val effectiveBoardBg = if (boardBackground != Color.Unspecified) boardBackground else colors.screenBackground
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tableauTopY)
                    .zIndex(45f)
                    .background(effectiveBoardBg)
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    val completedSlotsSection: @Composable () -> Unit = {
                        for (slot in 0 until 8) {
                            val completedSuit = game.completedSuits.getOrNull(slot)
                            if (completedSuit != null) {
                                PlayingCardView(
                                    card = PlayingCard(suit = completedSuit, rank = Rank.KING, isFaceUp = true),
                                    isOledMode = isOledMode,
                                    cornerFontSize = cornerFont,
                                    centerFontSize = centerFont,
                                    cornerRadius = 4.dp,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    modifier = Modifier
                                        .size(width = cardWidth, height = cardHeight)
                                        .testTag("spider_completed_$slot")
                                )
                            } else {
                                EmptyCardSlot(
                                    label = "K",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("spider_completed_$slot")
                                )
                            }
                        }
                    }

                    val stockSlotSection: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .testTag("spider_stock_pile")
                        ) {
                            if (game.stock.isEmpty()) {
                                EmptyCardSlot(
                                    label = "✓",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                PlayingCardView(
                                    card = game.stock.last().card,
                                    isOledMode = isOledMode,
                                    cardBackTheme = cardBackTheme,
                                    cornerRadius = 4.dp,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    onClick = onStockClick,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable(role = Role.Button, onClick = onStockClick)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${game.stockDealsRemaining}",
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    if (isLeftHanded) {
                        stockSlotSection()
                        Spacer(modifier = Modifier.width(cardWidth))
                        completedSlotsSection()
                    } else {
                        completedSlotsSection()
                        Spacer(modifier = Modifier.width(cardWidth))
                        stockSlotSection()
                    }
                }
            }

            // Layer 2: Keyed animated playing cards across the 10 tableau columns
            val dealtFromStock = prevGame != null && prevGame.stock.size > game.stock.size
            val prevStockUids = if (dealtFromStock) {
                prevGame!!.stock.map { it.uid }.toSet()
            } else {
                emptySet()
            }

            val placements = buildList {
                for (col in 0 until 10) {
                    val pile = game.tableau[col]
                    if (pile.isNotEmpty()) {
                        val offsets = colOffsets[col]
                        val colX = colStep * col
                        pile.forEachIndexed { idx, spiderCard ->
                            val isSelected = selection != null &&
                                selection.col == col &&
                                idx >= selection.cardIndex
                            val justDealt = dealtFromStock && spiderCard.uid in prevStockUids
                            val targetPx = with(density) {
                                Offset(colX.toPx(), (tableauTopY + offsets[idx]).toPx())
                            }
                            add(
                                SpiderCardEntry(
                                    uid = spiderCard.uid,
                                    placement = BoardCardPlacement(
                                        card = spiderCard.card,
                                        pileKey = "spider_tableau_$col",
                                        targetOffsetPx = targetPx,
                                        entranceOriginPx = if (justDealt) stockOffsetPx else null,
                                        entranceDelayMs = if (justDealt) col * 24 else 0,
                                        entranceFlip = justDealt,
                                        restZIndex = 10f + idx * 0.5f,
                                        isSelected = isSelected,
                                        applyTableauScroll = true
                                    ),
                                    tapCol = col,
                                    tapCardIndex = idx
                                )
                            )
                        }
                    }
                }
            }

            for (entry in placements) {
                key("spider_${entry.uid}") {
                    val onCardClick = remember(entry.tapCol, entry.tapCardIndex, onTableauCardClick) {
                        { onTableauCardClick(entry.tapCol, entry.tapCardIndex) }
                    }
                    AnimatedBoardCard(
                        placement = entry.placement,
                        onClick = onCardClick,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        dealGeneration = dealGeneration,
                        boardSizeKey = boardSizeKey,
                        isOledMode = isOledMode,
                        cornerFont = cornerFont,
                        centerFont = centerFont,
                        cardBackTheme = cardBackTheme,
                        tableauScrollPx = { tableauScrollState.value.toFloat() }
                    )
                }
            }

            TableauScrollIndicator(
                scrollState = tableauScrollState,
                contentHeight = tableauContentHeight,
                viewportHeight = tableauAvailableHeight,
                onDarkFelt = isDarkFelt,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = tableauTopY)
                    .height(tableauAvailableHeight)
                    .zIndex(48f)
            )
        }
    }
}

@Composable
private fun SpiderStatsDialog(
    stats: Map<SpiderSuitMode, SpiderStats>,
    initialMode: SpiderSuitMode,
    isOledMode: Boolean,
    onReset: (SpiderSuitMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember { mutableStateOf(initialMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SpiderStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Spider Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spider_stats_dialog")
            ) {
                TabRow(
                    selectedTabIndex = SpiderSuitMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    SpiderSuitMode.entries.forEach { mode ->
                        val isSelected = selectedTab == mode
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = mode }
                        ) {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (effectiveOled) {
                            Color(0xFF1A1A1A)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpiderStatLine("Games Played", current.played.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Games Won", current.won.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Win Rate", "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Best Time", current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Fewest Moves", current.bestMoves?.toString() ?: "—", colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Current Streak", current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        SpiderStatLine("Best Streak", current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Text("Reset Category", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_stats_button")
            ) {
                Text("Close")
            }
        }
    )

    if (showResetConfirm) {
        ResetStatsConfirmationDialog(
            categoryLabel = selectedTab.label,
            isOledMode = isOledMode,
            onConfirm = {
                showResetConfirm = false
                onReset(selectedTab)
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

@Composable
private fun SpiderStatLine(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
