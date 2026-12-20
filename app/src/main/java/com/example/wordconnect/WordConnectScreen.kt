package com.example.wordconnect

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.ArcadeGameHUD
import com.example.common.ArcadePillButton
import com.example.common.ArcadeVictoryDialog
import com.example.common.DailyStreakDialog
import com.example.common.GameBoardTheme
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.Handedness
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.ResolvedBoardThemeColors
import com.example.common.SettingsDialog
import com.example.common.SettingsOptionDivider
import com.example.common.SettingsSwitchRow
import com.example.common.formatGameTime
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberGameBoardThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val WordConnectAccent = Color(0xFF0284C7)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordConnectScreen(
    viewModel: WordConnectViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.WORD_CONNECT)) {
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
    val showTimer = appSettings.isTimerEnabled(GameDestination.WORD_CONNECT)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.WORD_CONNECT)
    val boardTheme = appSettings.wordConnectTheme
    val boardThemeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, uiState.isOledMode)
    } else {
        null
    }
    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme = boardTheme)
    val themeAccent = boardThemeColors?.solidAccent ?: WordConnectAccent
    val themeInkAccent = boardThemeColors?.inkAccent ?: WordConnectAccent
    val isDark = LocalIsDarkTheme.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    var activeDraggedWord by remember { mutableStateOf("") }
    val puzzle = uiState.game.puzzle
    val puzzleMetaLabel = "Puzzle #${puzzle.puzzleNumber}"

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusable()
            .onPreviewKeyEvent { event ->
                if (uiState.isPaused || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Enter -> {
                        viewModel.onKeyboardEnter()
                        true
                    }
                    Key.Backspace -> {
                        viewModel.onKeyboardBackspace()
                        true
                    }
                    else -> {
                        val unicode = event.nativeKeyEvent.unicodeChar
                        val ch = unicode.toChar().uppercaseChar()
                        if (ch in 'A'..'Z') {
                            viewModel.onKeyboardChar(ch)
                            true
                        } else {
                            false
                        }
                    }
                }
            },
        containerColor = colors.screenBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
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
                ArcadeGameHUD(
                title = "Word Connect",
                leftCounterValue = uiState.game.wordsRemaining,
                leftCounterTag = "wordconnect_remaining_counter",
                leftCounterLabel = "WORDS",
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                boardTheme = boardTheme,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.loadCurrentPuzzle() },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    Text(
                        text = uiState.difficulty.label,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = puzzleMetaLabel,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1
                    )
                },
                subRowLeftContent = { _ ->
                    Text(
                        text = uiState.difficulty.label,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("wordconnect_difficulty_label")
                    )
                },
                subRowRightContent = { _ ->
                    Text(
                        text = puzzleMetaLabel,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("wordconnect_puzzle_label")
                    )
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
                if (isLandscape) {
                    val gridPane: @Composable (Modifier) -> Unit = { paneMod ->
                        Box(
                            modifier = paneMod.fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            CrosswordGridBoard(
                                puzzle = puzzle,
                                revealedCells = uiState.game.revealedCells,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent,
                                boardThemeColors = boardThemeColors
                            )
                        }
                    }
                    val wheelPane: @Composable (Modifier) -> Unit = { paneMod ->
                        Column(
                            modifier = paneMod.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            WordPreviewBar(
                                activeWord = activeDraggedWord.ifEmpty { uiState.keyboardPreview },
                                feedbackMessage = uiState.feedbackMessage,
                                shakeTrigger = uiState.shakePreviewTrigger,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            WordWheelDeck(
                                game = uiState.game,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                maxWheelDiameter = 204.dp,
                                accentColor = themeAccent,
                                boardThemeColors = boardThemeColors,
                                onDragWordChanged = { activeDraggedWord = it },
                                onWheelNodeStepped = viewModel::onWheelNodeStepped,
                                onSubmitWord = viewModel::submitWord,
                                onShuffle = viewModel::shuffleWheel,
                                onRandomHint = viewModel::useRandomHint,
                                onOpenBonusWords = { viewModel.showBonusWordsDialog(true) },
                                onSkipPuzzle = viewModel::skipToNextPuzzle
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.handedness == Handedness.LEFT_HANDED) {
                            wheelPane(Modifier.weight(1f))
                            gridPane(Modifier.weight(1.15f))
                        } else {
                            gridPane(Modifier.weight(1.15f))
                            wheelPane(Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CrosswordGridBoard(
                                puzzle = puzzle,
                                revealedCells = uiState.game.revealedCells,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent,
                                boardThemeColors = boardThemeColors
                            )
                        }

                        WordPreviewBar(
                            activeWord = activeDraggedWord.ifEmpty { uiState.keyboardPreview },
                            feedbackMessage = uiState.feedbackMessage,
                            shakeTrigger = uiState.shakePreviewTrigger,
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            accentColor = themeAccent,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        WordWheelDeck(
                            game = uiState.game,
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            maxWheelDiameter = 236.dp,
                            accentColor = themeAccent,
                            boardThemeColors = boardThemeColors,
                            onDragWordChanged = { activeDraggedWord = it },
                            onWheelNodeStepped = viewModel::onWheelNodeStepped,
                            onSubmitWord = viewModel::submitWord,
                            onShuffle = viewModel::shuffleWheel,
                            onRandomHint = viewModel::useRandomHint,
                            onOpenBonusWords = { viewModel.showBonusWordsDialog(true) },
                            onSkipPuzzle = viewModel::skipToNextPuzzle,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )
                    }
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = "Word Connect",
                        subtitle = puzzleMetaLabel,
                        timerSeconds = uiState.timerSeconds,
                        showTimer = showTimer,
                        isOledMode = uiState.isOledMode,
                        boardTheme = boardTheme,
                        onResume = { viewModel.resumeGame() },
                        onBackToHome = onBackToHome
                    )
                }
            }
        }
    }

    if (uiState.showDailyStreakDialog) {
        DailyStreakDialog(
            streak = uiState.dailyStreak,
            isOledMode = uiState.isOledMode,
            gameLabel = "Word Connect",
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (uiState.showVictoryDialog) {
        val wordCount = uiState.game.puzzle.targetWords.size
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.WORD_CONNECT)
        ArcadeVictoryDialog(
            title = "Puzzle #${uiState.game.puzzle.puzzleNumber} Cleared!",
            subtitle = if (showTimer) {
                "You solved all $wordCount words in ${formatGameTime(uiState.timerSeconds)}."
            } else {
                "You solved all $wordCount words!"
            },
            isNewBest = showTimer && uiState.isNewBestTime,
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.loadCurrentPuzzle() },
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

    if (uiState.showBonusWordsDialog) {
        WordConnectBonusWordsDialog(
            bonusWords = uiState.game.bonusWordsFound,
            progressTowardHint = uiState.game.bonusProgressTowardHint,
            isOledMode = uiState.isOledMode,
            accentColor = themeAccent,
            onDismiss = { viewModel.showBonusWordsDialog(false) }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            title = "Word Connect Settings",
            isOledMode = uiState.isOledMode,
            showThemeSection = false,
            showSoundAndHapticsSection = false,
            showFlagHapticsSection = false,
            showAppUpdatesOption = false,
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.WORD_CONNECT, it) },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.WORD_CONNECT, it)
            },
            leftCounterSettingTitle = "Show Words Remaining Counter",
            boardTheme = boardTheme,
            onSelectBoardTheme = { theme ->
                AppSettingsStore.setGameBoardTheme(context, GameDestination.WORD_CONNECT, theme)
            },
            onOpenTutorial = {
                viewModel.showSettingsDialog(false)
                showTutorialDialog = true
            },
            onDismiss = { viewModel.showSettingsDialog(false) },
            gameOptionsContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Wheel Difficulty",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Higher difficulties add more letters to the wheel",
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WordConnectDifficulty.entries.forEach { diff ->
                                ArcadePillButton(
                                    label = diff.label,
                                    selected = uiState.difficulty == diff,
                                    isOledMode = uiState.isOledMode,
                                    accentColor = themeAccent,
                                    onClick = { viewModel.setDifficulty(diff) },
                                    testTag = "wordconnect_diff_${diff.name.lowercase()}"
                                )
                            }
                        }
                    }

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Unlimited Hints",
                        subtitle = "Use lightbulb hints freely",
                        checked = uiState.game.unlimitedHints,
                        onCheckedChange = { enabled -> viewModel.setUnlimitedHints(enabled) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "wordconnect_unlimited_hints_switch"
                    )

                    SettingsOptionDivider()

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Layout Handedness",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Swaps the letter wheel side in landscape",
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Handedness.entries.forEach { handedness ->
                                ArcadePillButton(
                                    label = handedness.label,
                                    selected = uiState.handedness == handedness,
                                    isOledMode = uiState.isOledMode,
                                    accentColor = themeAccent,
                                    onClick = { viewModel.setHandedness(handedness) },
                                    modifier = Modifier.weight(1f),
                                    testTag = if (handedness == Handedness.LEFT_HANDED) {
                                        "wordconnect_handedness_left"
                                    } else {
                                        "wordconnect_handedness_right"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        WordConnectStatsDialog(
            statsByMode = uiState.statsByMode,
            currentDifficulty = uiState.difficulty,
            activeWheelLetterCount = puzzle.wheelLetters.size,
            hintsRemaining = uiState.game.hintsRemaining,
            unlimitedHints = uiState.game.unlimitedHints,
            isOledMode = uiState.isOledMode,
            onReset = { diff -> viewModel.resetStats(diff) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.WORD_CONNECT,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                showTutorialDialog = false
                AppSettingsStore.markTutorialSeen(context, GameDestination.WORD_CONNECT)
            }
        )
    }
}

@Composable
private fun CrosswordGridBoard(
    puzzle: CrosswordPuzzle,
    revealedCells: Set<GridCoord>,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val rows = puzzle.rows.coerceAtLeast(1)
    val cols = puzzle.cols.coerceAtLeast(1)
    val effectiveOled = isDark && isOledMode

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wordconnect_grid"),
        contentAlignment = Alignment.Center
    ) {
        val gap = if (cols >= 9 || rows >= 9) 3.dp else 4.dp
        val maxTileW = (maxWidth - gap * (cols - 1)) / cols
        val maxTileH = (maxHeight - gap * (rows - 1)) / rows
        val tileSize = minOf(maxTileW, maxTileH).coerceIn(22.dp, 46.dp)
        val cornerRadius = (tileSize.value * 0.2f).coerceIn(4f, 8f).dp
        val letterSize = (tileSize.value * 0.52f).coerceIn(12f, 24f).sp

        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0 until cols) {
                        val coord = GridCoord(r, c)
                        val letter = puzzle.cellLetters[coord]
                        if (letter == null) {
                            Spacer(modifier = Modifier.size(tileSize))
                        } else {
                            val isRevealed = coord in revealedCells
                            val popScale by animateFloatAsState(
                                targetValue = if (isRevealed) 1f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
                                label = "wc_cell_${r}_$c"
                            )
                            val tileBg = when {
                                isRevealed -> accentColor
                                boardThemeColors != null -> boardThemeColors.surfaceBackground
                                effectiveOled -> Color(0xFF141821)
                                isDark -> Color(0xFF1E293B)
                                else -> Color.White.copy(alpha = 0.92f)
                            }
                            val tileBorder = when {
                                isRevealed -> accentColor
                                boardThemeColors != null -> boardThemeColors.borderColor
                                effectiveOled -> Color(0xFF334155)
                                isDark -> Color(0xFF475569)
                                else -> Color(0xFF94A3B8)
                            }

                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .graphicsLayer {
                                        scaleX = popScale
                                        scaleY = popScale
                                    }
                                    .clip(RoundedCornerShape(cornerRadius))
                                    .background(tileBg)
                                    .border(
                                        width = 1.25.dp,
                                        color = tileBorder,
                                        shape = RoundedCornerShape(cornerRadius)
                                    )
                                    .testTag("wordconnect_cell_${r}_${c}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isRevealed) {
                                    Text(
                                        text = letter.toString(),
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = letterSize,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordPreviewBar(
    activeWord: String,
    feedbackMessage: String?,
    shakeTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, tween(durationMillis = 36))
            }
        }
    }

    val effectiveOled = isDark && isOledMode
    Box(
        modifier = modifier
            .height(36.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        when {
            activeWord.isNotEmpty() -> {
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = shakeOffset.value }
                        .clip(RoundedCornerShape(18.dp))
                        .background(accentColor)
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("wordconnect_preview_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeWord,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 2.sp
                    )
                }
            }

            feedbackMessage != null -> {
                val text = feedbackMessage.orEmpty()
                val bg = if (effectiveOled) {
                    Color(0xFF1E293B)
                } else if (isDark) {
                    Color(0xFFF8FAFC)
                } else {
                    Color(0xFF0F172A)
                }
                val fg = if (!effectiveOled && isDark) {
                    Color(0xFF0F172A)
                } else {
                    Color.White
                }

                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(160))
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { translationX = shakeOffset.value }
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("wordconnect_feedback_banner"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text,
                            color = fg,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordWheelDeck(
    game: WordConnectGameState,
    isDark: Boolean,
    isOledMode: Boolean,
    maxWheelDiameter: Dp,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onDragWordChanged: (String) -> Unit,
    onWheelNodeStepped: () -> Unit,
    onSubmitWord: (String) -> Unit,
    onShuffle: () -> Unit,
    onRandomHint: () -> Unit,
    onOpenBonusWords: () -> Unit,
    onSkipPuzzle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelSize = maxWheelDiameter
    val hintBadgeText = if (game.unlimitedHints) "∞" else game.hintsRemaining.toString()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 368.dp)
            .height(wheelSize + 16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Top-Left: Shuffle
        WheelSideButton(
            icon = Icons.Default.Shuffle,
            label = "Shuffle",
            contentDescription = "Shuffle Letters",
            badgeText = null,
            isDark = isDark,
            isOledMode = isOledMode,
            accentColor = accentColor,
            boardThemeColors = boardThemeColors,
            onClick = onShuffle,
            testTag = "wordconnect_shuffle_button",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 6.dp, top = 2.dp)
        )

        // Top-Right: Hint
        WheelSideButton(
            icon = Icons.Default.Lightbulb,
            label = "Hint",
            contentDescription = "Reveal Letter Hint ($hintBadgeText remaining)",
            badgeText = hintBadgeText,
            isDark = isDark,
            isOledMode = isOledMode,
            accentColor = accentColor,
            boardThemeColors = boardThemeColors,
            onClick = onRandomHint,
            testTag = "wordconnect_hint_button",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 6.dp, top = 2.dp)
        )

        // Bottom-Left: Bonus Words Book
        WheelSideButton(
            icon = Icons.Default.MenuBook,
            label = "Bonus",
            contentDescription = "Bonus Words (${game.bonusWordsFound.size})",
            badgeText = game.bonusWordsFound.size.toString(),
            isDark = isDark,
            isOledMode = isOledMode,
            accentColor = accentColor,
            boardThemeColors = boardThemeColors,
            onClick = onOpenBonusWords,
            testTag = "wordconnect_bonus_button",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 2.dp)
        )

        // Bottom-Right: Skip to Next Puzzle
        WheelSideButton(
            icon = Icons.Default.SkipNext,
            label = "Skip",
            contentDescription = "Skip to New Puzzle",
            badgeText = null,
            isDark = isDark,
            isOledMode = isOledMode,
            accentColor = accentColor,
            boardThemeColors = boardThemeColors,
            onClick = onSkipPuzzle,
            testTag = "wordconnect_skip_button",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 2.dp)
        )

        CircularLetterWheel(
            orderedLetters = game.orderedWheelLetters,
            isWon = game.isWon,
            wheelDiameter = wheelSize,
            isDark = isDark,
            isOledMode = isOledMode,
            accentColor = accentColor,
            boardThemeColors = boardThemeColors,
            onDragWordChanged = onDragWordChanged,
            onWheelNodeStepped = onWheelNodeStepped,
            onSubmitWord = onSubmitWord
        )
    }
}

@Composable
private fun WheelSideButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    badgeText: String?,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val effectiveOled = isDark && isOledMode
    val bg = boardThemeColors?.surfaceBackground ?: when {
        effectiveOled -> Color(0xFF141821)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val borderColor = boardThemeColors?.borderColor ?: when {
        effectiveOled -> Color(0xFF2D3748)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }
    val iconTint = if (isDark) Color.White else Color(0xFF1E293B)
    val labelColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.5.dp, borderColor, CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = contentDescription,
                        onClick = onClick
                    )
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor)
                        .border(1.dp, if (isDark) Color(0xFF0F172A) else Color.White, RoundedCornerShape(10.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CircularLetterWheel(
    orderedLetters: List<Pair<Int, Char>>,
    isWon: Boolean,
    wheelDiameter: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onDragWordChanged: (String) -> Unit,
    onWheelNodeStepped: () -> Unit,
    onSubmitWord: (String) -> Unit
) {
    val effectiveOled = isDark && isOledMode
    val density = LocalDensity.current
    val letterCount = orderedLetters.size.coerceAtLeast(1)

    val nodeDiameter = when {
        letterCount <= 5 -> 50.dp
        letterCount == 6 -> 45.dp
        letterCount == 7 -> 41.dp
        else -> 37.dp
    }
    val letterFontSize = when {
        letterCount <= 5 -> 24.sp
        letterCount == 6 -> 21.sp
        letterCount == 7 -> 19.sp
        else -> 17.sp
    }

    val wheelSizePx = with(density) { wheelDiameter.toPx() }
    val nodeDiameterPx = with(density) { nodeDiameter.toPx() }
    val nodeRadiusPx = nodeDiameterPx / 2f
    val ringRadiusPx = (wheelSizePx / 2f) - nodeRadiusPx - with(density) { 10.dp.toPx() }
    val center = Offset(wheelSizePx / 2f, wheelSizePx / 2f)

    val nodeCenters = remember(orderedLetters, wheelSizePx, ringRadiusPx) {
        orderedLetters.indices.map { index ->
            val angle = (-PI / 2.0) + (2.0 * PI * index.toDouble() / letterCount.toDouble())
            Offset(
                x = center.x + (ringRadiusPx * cos(angle)).toFloat(),
                y = center.y + (ringRadiusPx * sin(angle)).toFloat()
            )
        }
    }

    var tappedPositions by remember(orderedLetters) { mutableStateOf<List<Int>>(emptyList()) }
    var swipePositions by remember(orderedLetters) { mutableStateOf<List<Int>>(emptyList()) }
    var pressedPosition by remember(orderedLetters) { mutableStateOf<Int?>(null) }
    var dragPointer by remember(orderedLetters) { mutableStateOf<Offset?>(null) }

    val latestOrderedLetters by rememberUpdatedState(orderedLetters)
    val latestNodeCenters by rememberUpdatedState(nodeCenters)
    val latestOnDragWordChanged by rememberUpdatedState(onDragWordChanged)
    val latestOnStepped by rememberUpdatedState(onWheelNodeStepped)
    val latestOnSubmit by rememberUpdatedState(onSubmitWord)
    val latestIsWon by rememberUpdatedState(isWon)

    LaunchedEffect(orderedLetters, isWon) {
        tappedPositions = emptyList()
        swipePositions = emptyList()
        pressedPosition = null
        dragPointer = null
        latestOnDragWordChanged("")
    }

    val activePositions = if (swipePositions.isNotEmpty()) swipePositions else tappedPositions
    val canSubmitTapped = tappedPositions.size >= 3 && swipePositions.isEmpty() && !isWon

    val wheelBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground.copy(
            alpha = if (effectiveOled) 1f else 0.94f
        )
        effectiveOled -> Color(0xFF0E131D)
        isDark -> Color(0xFF1E293B).copy(alpha = 0.92f)
        else -> Color.White.copy(alpha = 0.94f)
    }
    val wheelBorder = boardThemeColors?.borderColor ?: when {
        effectiveOled -> Color(0xFF283548)
        isDark -> Color(0xFF334155)
        else -> Color(0xFFCBD5E1)
    }

    Box(
        modifier = Modifier
            .size(wheelDiameter)
            .clip(CircleShape)
            .background(wheelBg)
            .border(2.dp, wheelBorder, CircleShape)
            .pointerInput(orderedLetters) {
                val hitRadius = nodeRadiusPx * 1.18f
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (latestIsWon) return@awaitEachGesture
                    val initialHit = latestNodeCenters.indexOfFirst { c ->
                        hypot(down.position.x - c.x, down.position.y - c.y) <= hitRadius
                    }
                    if (initialHit < 0) return@awaitEachGesture

                    down.consume()
                    val downPos = down.position
                    var didEnterSwipe = false
                    var currentSwipe = emptyList<Int>()
                    pressedPosition = initialHit

                    fun wordFor(positions: List<Int>): String =
                        positions.joinToString("") { pos ->
                            latestOrderedLetters[pos].second.toString()
                        }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()

                        val hitPos = latestNodeCenters.indexOfFirst { c ->
                            hypot(change.position.x - c.x, change.position.y - c.y) <= hitRadius
                        }

                        if (!didEnterSwipe) {
                            val movedDistance = hypot(
                                change.position.x - downPos.x,
                                change.position.y - downPos.y
                            )
                            val draggedToOtherNode = hitPos >= 0 && hitPos != initialHit
                            if (draggedToOtherNode || movedDistance > touchSlopPx) {
                                didEnterSwipe = true
                                pressedPosition = null
                                tappedPositions = emptyList()
                                currentSwipe = listOf(initialHit)
                                if (draggedToOtherNode) {
                                    currentSwipe = currentSwipe + hitPos
                                }
                                swipePositions = currentSwipe
                                dragPointer = change.position
                                latestOnStepped()
                                latestOnDragWordChanged(wordFor(currentSwipe))
                            }
                        } else {
                            dragPointer = change.position
                            if (hitPos >= 0) {
                                val previousPos = currentSwipe.dropLast(1).lastOrNull()
                                if (previousPos != null && hitPos == previousPos) {
                                    currentSwipe = currentSwipe.dropLast(1)
                                    swipePositions = currentSwipe
                                    latestOnStepped()
                                    latestOnDragWordChanged(wordFor(currentSwipe))
                                } else if (hitPos !in currentSwipe) {
                                    currentSwipe = currentSwipe + hitPos
                                    swipePositions = currentSwipe
                                    latestOnStepped()
                                    latestOnDragWordChanged(wordFor(currentSwipe))
                                }
                            }
                        }
                    }

                    pressedPosition = null
                    if (didEnterSwipe) {
                        val submitted = wordFor(currentSwipe)
                        swipePositions = emptyList()
                        dragPointer = null
                        latestOnDragWordChanged("")
                        if (submitted.length >= 2) {
                            latestOnSubmit(submitted)
                        }
                    } else {
                        val nextTapped = when {
                            initialHit == tappedPositions.lastOrNull() -> tappedPositions.dropLast(1)
                            initialHit !in tappedPositions -> tappedPositions + initialHit
                            else -> tappedPositions
                        }
                        if (nextTapped != tappedPositions) {
                            tappedPositions = nextTapped
                            latestOnStepped()
                            latestOnDragWordChanged(wordFor(nextTapped))
                        }
                    }
                }
            }
            .testTag("wordconnect_wheel")
    ) {
        // Connector path behind nodes
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (activePositions.isNotEmpty()) {
                val points = activePositions.map { pos -> nodeCenters[pos] }.toMutableList()
                dragPointer?.let { pointer ->
                    points.add(pointer)
                }
                if (points.size >= 2) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = accentColor.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 9.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        // Letter nodes positioned around the circle
        orderedLetters.forEachIndexed { pos, (letterIdx, ch) ->
            val nodeCenter = nodeCenters[pos]
            val isSelected = pos in activePositions
            val isPressed = pos == pressedPosition && !isSelected
            val nodeBg = when {
                isSelected -> accentColor
                isPressed -> accentColor.copy(alpha = 0.25f)
                else -> Color.Transparent
            }
            val letterColor = when {
                isSelected -> Color.White
                isDark -> Color.White
                else -> Color(0xFF0F172A)
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (nodeCenter.x - nodeRadiusPx).roundToInt(),
                            y = (nodeCenter.y - nodeRadiusPx).roundToInt()
                        )
                    }
                    .size(nodeDiameter)
                    .clip(CircleShape)
                    .background(nodeBg)
                    .testTag("wordconnect_wheel_letter_$letterIdx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = letterColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = letterFontSize,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Center checkmark submit button shown after 3+ tapped letters
        AnimatedVisibility(
            visible = canSubmitTapped,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f)
            ),
            exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.75f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16A34A))
                    .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Submit spelled word"
                    ) {
                        val wordToSubmit = tappedPositions.joinToString("") { pos ->
                            orderedLetters[pos].second.toString()
                        }
                        tappedPositions = emptyList()
                        dragPointer = null
                        onDragWordChanged("")
                        if (wordToSubmit.length >= 3) {
                            onSubmitWord(wordToSubmit)
                        }
                    }
                    .testTag("wordconnect_submit_check_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Submit spelled word",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordConnectBonusWordsDialog(
    bonusWords: List<String>,
    progressTowardHint: Int,
    isOledMode: Boolean,
    accentColor: Color = WordConnectAccent,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val progressRatio = (progressTowardHint.toFloat() / WordConnectEngine.BONUS_WORDS_PER_HINT.toFloat())
        .coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Bonus Words",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("wordconnect_bonus_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Valid extra words earn hints for this puzzle! Find ${WordConnectEngine.BONUS_WORDS_PER_HINT} bonus words for +1 Hint.",
                    fontSize = 13.sp,
                    color = colors.secondaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next Hint Progress",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = "$progressTowardHint / ${WordConnectEngine.BONUS_WORDS_PER_HINT}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = accentColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = accentColor,
                        trackColor = colors.pillInactiveBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (bonusWords.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.pillInactiveBg.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No bonus words found in this puzzle yet. Swipe or tap extra 3+ letter words from the wheel!",
                            fontSize = 13.sp,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        bonusWords.sorted().forEach { word ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accentColor.copy(alpha = 0.16f))
                                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun WordConnectStatsDialog(
    statsByMode: Map<WordConnectDifficulty, WordConnectStats>,
    currentDifficulty: WordConnectDifficulty,
    activeWheelLetterCount: Int,
    hintsRemaining: Int,
    unlimitedHints: Boolean,
    isOledMode: Boolean,
    onReset: (WordConnectDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val statDifficulties = listOf(
        WordConnectDifficulty.FOUR_LETTERS,
        WordConnectDifficulty.FIVE_LETTERS,
        WordConnectDifficulty.SIX_LETTERS,
        WordConnectDifficulty.SEVEN_LETTERS,
        WordConnectDifficulty.EIGHT_LETTERS
    )
    val initialTab = if (currentDifficulty == WordConnectDifficulty.PROGRESSIVE || !statDifficulties.contains(currentDifficulty)) {
        when (activeWheelLetterCount) {
            4 -> WordConnectDifficulty.FOUR_LETTERS
            5 -> WordConnectDifficulty.FIVE_LETTERS
            6 -> WordConnectDifficulty.SIX_LETTERS
            7 -> WordConnectDifficulty.SEVEN_LETTERS
            8 -> WordConnectDifficulty.EIGHT_LETTERS
            else -> WordConnectDifficulty.FOUR_LETTERS
        }
    } else {
        currentDifficulty
    }
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val stats = statsByMode[selectedTab] ?: WordConnectStats()
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    val cardContainer = if (effectiveOled) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Word Connect Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("wordconnect_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScrollableTabRow(
                    selectedTabIndex = statDifficulties.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent,
                    edgePadding = 0.dp
                ) {
                    statDifficulties.forEach { diff ->
                        val isSelected = selectedTab == diff
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = diff }
                        ) {
                            Text(
                                text = diff.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.primaryText else colors.secondaryText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("Puzzles", stats.puzzlesSolved.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn("Words", stats.wordsFoundTotal.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn("Bonus", stats.bonusWordsTotal.toString(), colors.primaryText, colors.secondaryText)
                    StatColumn(
                        "Hints",
                        if (unlimitedHints) "∞" else hintsRemaining.toString(),
                        colors.primaryText,
                        colors.secondaryText
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Current Puzzle",
                                fontSize = 14.sp,
                                color = colors.secondaryText
                            )
                            Text(
                                text = "#${stats.currentPuzzleNumber}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.primaryText
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Best Time",
                                fontSize = 14.sp,
                                color = colors.secondaryText
                            )
                            Text(
                                text = stats.bestTimeSeconds?.let(::formatGameTime) ?: "—",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_stats_button")
                    ) {
                        Text("Reset ${selectedTab.label} Stats", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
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
private fun StatColumn(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = labelColor
        )
    }
}
