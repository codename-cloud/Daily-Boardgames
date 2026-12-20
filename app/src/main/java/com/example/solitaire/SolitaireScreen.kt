package com.example.solitaire

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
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
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.BoardCardPlacement
import com.example.cards.EmptyCardSlot
import com.example.cards.PlayingCard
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
import com.example.common.RestartConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.formatGameTime
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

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
    var showReplayConfirmDialog by remember { mutableStateOf(false) }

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
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    if (uiState.canAutoComplete && !uiState.isAutoCompleting) {
                        ArcadePillButton(
                            label = "Auto",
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
                    ArcadePillButton(
                        label = "Replay",
                        selected = false,
                        isOledMode = uiState.isOledMode,
                        onClick = handleReplayClick,
                        testTag = "solitaire_replay_button"
                    )
                },
                subRowLeftContent = { isCondensed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = game.drawMode.label,
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .testTag("solitaire_draw_mode_label")
                        )
                        if (isCondensed && uiState.canAutoComplete && !uiState.isAutoCompleting) {
                            ArcadePillButton(
                                label = "Auto",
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
                                label = "Auto",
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
                        ArcadePillButton(
                            label = "Replay",
                            selected = false,
                            isOledMode = uiState.isOledMode,
                            onClick = handleReplayClick,
                            testTag = "solitaire_replay_button"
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

    if (showReplayConfirmDialog) {
        RestartConfirmationDialog(
            gameTitle = "Solitaire",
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
                            ArcadePillButton(
                                label = "Draw 1",
                                selected = game.drawMode == SolitaireDrawMode.DRAW_1,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setDrawMode(SolitaireDrawMode.DRAW_1) },
                                modifier = Modifier.weight(1f),
                                testTag = "solitaire_draw1_pill"
                            )
                            ArcadePillButton(
                                label = "Draw 3",
                                selected = game.drawMode == SolitaireDrawMode.DRAW_3,
                                isOledMode = uiState.isOledMode,
                                onClick = { viewModel.setDrawMode(SolitaireDrawMode.DRAW_3) },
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
}

private data class SolitaireCardEntry(
    val placement: BoardCardPlacement,
    val tapType: Int,
    val arg1: Int = 0,
    val arg2: Int = 0
)

private const val SOL_TAP_NONE = 0
private const val SOL_TAP_STOCK = 1
private const val SOL_TAP_WASTE = 2
private const val SOL_TAP_FOUNDATION = 3
private const val SOL_TAP_TABLEAU = 4

private class PrevSolitaireStateRef(
    var dealGen: Int = -1,
    var game: SolitaireGameState? = null
)

@Composable
private fun SolitairePlayfield(
    game: SolitaireGameState,
    dealGeneration: Int,
    selection: SolitaireSelection?,
    handedness: Handedness,
    isOledMode: Boolean,
    isLandscape: Boolean,
    onStockClick: () -> Unit,
    onWasteClick: () -> Unit,
    onFoundationClick: (Int) -> Unit,
    onTableauCardClick: (Int, Int) -> Unit,
    cardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    boardBackground: Color = Color.Unspecified,
    isDarkFelt: Boolean = false,
    modifier: Modifier = Modifier
) {
    val prevRef = remember { PrevSolitaireStateRef() }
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
                horizontal = if (isLandscape) 8.dp else 6.dp,
                vertical = if (isLandscape) 3.dp else 6.dp
            )
            .testTag("solitaire_board")
    ) {
        val density = LocalDensity.current
        val gap = 4.dp
        val boardMaxWidth = maxWidth
        val boardMaxHeight = maxHeight
        val rowSpacing = if (isLandscape) 5.dp else 10.dp
        val widthBasedCardWidth = ((boardMaxWidth - gap * 6) / 7f).coerceAtMost(74.dp)
        val maxCardHeightForLayout = if (isLandscape) {
            (boardMaxHeight * 0.25f).coerceAtLeast(48.dp)
        } else {
            200.dp
        }
        val cardWidth = minOf(widthBasedCardWidth, maxCardHeightForLayout * 0.70f)
        val cardHeight = cardWidth / 0.70f
        val cornerFont = (cardWidth.value * 0.24f).coerceIn(10f, 15f).sp
        val centerFont = (cardWidth.value * 0.42f).coerceIn(16f, 26f).sp

        val boardSizeKey = remember(boardMaxWidth, boardMaxHeight) {
            with(density) {
                (boardMaxWidth.toPx().roundToInt().toLong() shl 32) or
                    (boardMaxHeight.toPx().roundToInt().toLong() and 0xFFFFFFFFL)
            }
        }

        val isLeftHanded = handedness == Handedness.LEFT_HANDED
        val stockX = if (isLeftHanded) 0.dp else (boardMaxWidth - cardWidth).coerceAtLeast(0.dp)
        val wasteBaseX = if (isLeftHanded) {
            cardWidth + 8.dp
        } else {
            (stockX - 8.dp - cardWidth).coerceAtLeast(0.dp)
        }
        val stockOffsetPx = with(density) { Offset(stockX.toPx(), 0f) }
        val wasteBaseOffsetPx = with(density) { Offset(wasteBaseX.toPx(), 0f) }
        val wasteStepPx = with(density) { 12.dp.toPx() }
        val foundationsStartX = if (isLeftHanded) {
            (boardMaxWidth - (cardWidth * 4 + gap * 3)).coerceAtLeast(0.dp)
        } else {
            0.dp
        }
        val tableauTopY = cardHeight + rowSpacing
        val tableauAvailableHeight = (boardMaxHeight - tableauTopY).coerceAtLeast(48.dp)
        val tableauColGap = ((boardMaxWidth - cardWidth * 7) / 6f).coerceAtLeast(0.dp)
        val tableauColStep = cardWidth + tableauColGap

        val defaultFaceDownStep = if (isLandscape) 8.dp else 10.dp
        val minFaceDownStep = 4.dp
        val defaultFaceUpStep = maxOf(24.dp, cardHeight * 0.28f)
        val minFaceUpStep = maxOf(17.dp, cardHeight * 0.275f)

        val colOffsets = List(7) { col ->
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
            // Layer 1a: Scrollable empty tableau slots (measures scroll bounds)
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
                    for (col in 0..6) {
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .fillMaxHeight()
                                .testTag("solitaire_tableau_$col")
                        ) {
                            EmptyCardSlot(
                                label = "K",
                                isOledMode = isOledMode,
                                onDarkFelt = isDarkFelt,
                                onClick = remember(col, onTableauCardClick) { { onTableauCardClick(col, 0) } },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Layer 1b: Pinned top row backdrop & empty slots masking scrolled tableau cards underneath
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
                    val stockWasteSection: @Composable () -> Unit = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (isLeftHanded) {
                                EmptyCardSlot(
                                    label = "↻",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    onClick = onStockClick,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("solitaire_stock_pile")
                                )

                                Box(
                                    modifier = Modifier
                                        .width(cardWidth * 1.45f)
                                        .height(cardHeight)
                                        .testTag("solitaire_waste_pile")
                                ) {
                                    EmptyCardSlot(
                                        label = "",
                                        isOledMode = isOledMode,
                                        onDarkFelt = isDarkFelt,
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .align(Alignment.TopStart)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .width(cardWidth * 1.45f)
                                        .height(cardHeight)
                                        .testTag("solitaire_waste_pile")
                                ) {
                                    EmptyCardSlot(
                                        label = "",
                                        isOledMode = isOledMode,
                                        onDarkFelt = isDarkFelt,
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .align(Alignment.TopEnd)
                                    )
                                }

                                EmptyCardSlot(
                                    label = "↻",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    onClick = onStockClick,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("solitaire_stock_pile")
                                )
                            }
                        }
                    }

                    val foundationsSection: @Composable () -> Unit = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(gap),
                            verticalAlignment = Alignment.Top
                        ) {
                            for (f in 0..3) {
                                EmptyCardSlot(
                                    label = "A",
                                    isOledMode = isOledMode,
                                    onDarkFelt = isDarkFelt,
                                    onClick = remember(f, onFoundationClick) { { onFoundationClick(f) } },
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .testTag("solitaire_foundation_$f")
                                )
                            }
                        }
                    }

                    if (isLeftHanded) {
                        stockWasteSection()
                        foundationsSection()
                    } else {
                        foundationsSection()
                        stockWasteSection()
                    }
                }
            }

            // Layer 2: Keyed animated playing cards
            val placements = buildList {
                val stockVisible = game.stock.takeLast(2)
                val recycledFromWaste = prevGame != null && prevGame.stock.isEmpty() && game.stock.isNotEmpty()
                stockVisible.forEachIndexed { idx, card ->
                    val isTop = idx == stockVisible.lastIndex
                    add(
                        SolitaireCardEntry(
                            placement = BoardCardPlacement(
                                card = card,
                                pileKey = "stock",
                                targetOffsetPx = stockOffsetPx,
                                entranceOriginPx = if (isTop && recycledFromWaste) wasteBaseOffsetPx else null,
                                restZIndex = 51f + idx
                            ),
                            tapType = if (isTop) SOL_TAP_STOCK else SOL_TAP_NONE
                        )
                    )
                }

                val drawnFromStock = prevGame != null && prevGame.stock.size > game.stock.size
                val prevStockIds = if (drawnFromStock) prevGame!!.stock.map { it.id }.toSet() else emptySet()
                val visibleWaste = if (game.drawMode == SolitaireDrawMode.DRAW_3) {
                    game.waste.takeLast(3)
                } else {
                    game.waste.takeLast(2)
                }
                visibleWaste.forEachIndexed { idx, card ->
                    val isTop = idx == visibleWaste.lastIndex
                    val fanX = if (game.drawMode == SolitaireDrawMode.DRAW_3) {
                        if (isLeftHanded) idx * wasteStepPx else -idx * wasteStepPx
                    } else {
                        0f
                    }
                    val justDrawn = drawnFromStock && card.id in prevStockIds
                    add(
                        SolitaireCardEntry(
                            placement = BoardCardPlacement(
                                card = card,
                                pileKey = "waste",
                                targetOffsetPx = Offset(wasteBaseOffsetPx.x + fanX, wasteBaseOffsetPx.y),
                                entranceOriginPx = if (justDrawn) stockOffsetPx else null,
                                entranceDelayMs = if (justDrawn && game.drawMode == SolitaireDrawMode.DRAW_3) idx * 35 else 0,
                                entranceFlip = justDrawn,
                                restZIndex = 70f + idx,
                                isSelected = isTop && selection == SolitaireSelection.Waste
                            ),
                            tapType = if (isTop) SOL_TAP_WASTE else SOL_TAP_NONE
                        )
                    )
                }

                for (f in 0..3) {
                    val foundationX = foundationsStartX + (cardWidth + gap) * f
                    val foundationOffsetPx = with(density) { Offset(foundationX.toPx(), 0f) }
                    val visibleFoundation = game.foundations[f].takeLast(4)
                    visibleFoundation.forEachIndexed { idx, card ->
                        val isTop = idx == visibleFoundation.lastIndex
                        add(
                            SolitaireCardEntry(
                                placement = BoardCardPlacement(
                                    card = card,
                                    pileKey = "foundation_$f",
                                    targetOffsetPx = foundationOffsetPx,
                                    restZIndex = 55f + card.rank.value * 0.01f,
                                    isSelected = isTop && selection == SolitaireSelection.Foundation(f)
                                ),
                                tapType = if (isTop) SOL_TAP_FOUNDATION else SOL_TAP_NONE,
                                arg1 = f
                            )
                        )
                    }
                }

                for (col in 0..6) {
                    val pile = game.tableau[col]
                    if (pile.isNotEmpty()) {
                        val offsets = colOffsets[col]
                        val colX = tableauColStep * col
                        pile.forEachIndexed { idx, card ->
                            val isSelected = selection is SolitaireSelection.Tableau &&
                                selection.col == col && idx >= selection.cardIndex
                            val targetPx = with(density) {
                                Offset(colX.toPx(), (tableauTopY + offsets[idx]).toPx())
                            }
                            add(
                                SolitaireCardEntry(
                                    placement = BoardCardPlacement(
                                        card = card,
                                        pileKey = "tableau_$col",
                                        targetOffsetPx = targetPx,
                                        restZIndex = 10f + idx * 0.5f,
                                        isSelected = isSelected,
                                        applyTableauScroll = true
                                    ),
                                    tapType = SOL_TAP_TABLEAU,
                                    arg1 = col,
                                    arg2 = idx
                                )
                            )
                        }
                    }
                }
            }

            for (entry in placements) {
                key(entry.placement.card.id) {
                    val onCardClick = remember(
                        entry.tapType,
                        entry.arg1,
                        entry.arg2,
                        onStockClick,
                        onWasteClick,
                        onFoundationClick,
                        onTableauCardClick
                    ) {
                        when (entry.tapType) {
                            SOL_TAP_STOCK -> onStockClick
                            SOL_TAP_WASTE -> onWasteClick
                            SOL_TAP_FOUNDATION -> ({ onFoundationClick(entry.arg1) })
                            SOL_TAP_TABLEAU -> ({ onTableauCardClick(entry.arg1, entry.arg2) })
                            else -> null
                        }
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
private fun SolitaireStatsDialog(
    stats: Map<SolitaireDrawMode, SolitaireStats>,
    initialMode: SolitaireDrawMode,
    isOledMode: Boolean,
    onReset: (SolitaireDrawMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember { mutableStateOf(initialMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SolitaireStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Solitaire Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("solitaire_stats_dialog")
            ) {
                TabRow(
                    selectedTabIndex = SolitaireDrawMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    SolitaireDrawMode.entries.forEach { mode ->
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
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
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
                        StatLine("Games Played", current.played.toString(), colors.secondaryText, colors.primaryText)
                        StatLine("Games Won", current.won.toString(), colors.secondaryText, colors.primaryText)
                        StatLine("Win Rate", "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        StatLine("Best Time", current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        StatLine("Fewest Moves", current.bestMoves?.toString() ?: "—", colors.secondaryText, colors.primaryText)
                        StatLine("Current Streak", current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        StatLine("Best Streak", current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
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
private fun StatLine(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
