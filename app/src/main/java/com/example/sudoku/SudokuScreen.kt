package com.example.sudoku

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

@Composable
fun SudokuScreen(
    viewModel: SudokuViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.SUDOKU)) {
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
    val showTimer = appSettings.isTimerEnabled(GameDestination.SUDOKU)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.SUDOKU)
    val boardTheme = appSettings.sudokuTheme
    val boardThemeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, uiState.isOledMode)
    } else {
        null
    }
    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme)
    val isDark = LocalIsDarkTheme.current
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                title = "Sudoku",
                leftCounterValue = uiState.remainingEmptyCells,
                leftCounterTag = "sudoku_remaining_counter",
                leftCounterLabel = "CELLS",
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                boardTheme = boardTheme,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame() },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    Text(
                        text = uiState.difficulty.label,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "Mistakes: ${uiState.mistakes}/3",
                        color = if (uiState.mistakes > 0) Color(0xFFF87171) else colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        modifier = Modifier.testTag("sudoku_mistakes_text")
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
                        modifier = Modifier.testTag("sudoku_difficulty_label")
                    )
                },
                subRowRightContent = { _ ->
                    Text(
                        text = "Mistakes: ${uiState.mistakes}/3",
                        color = if (uiState.mistakes > 0) Color(0xFFF87171) else colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1,
                        modifier = Modifier.testTag("sudoku_mistakes_text")
                    )
                }
            )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            safeAreaInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                ) {
            if (uiState.showMistakeResetBanner) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF991B1B).copy(alpha = 0.92f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("sudoku_mistake_reset_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "3 mistakes reached — board cleared",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

            val digitCounts = remember(uiState.board) {
                val counts = IntArray(10)
                for (row in uiState.board) {
                    for (cell in row) {
                        if (cell.value in 1..9 && !cell.isError) counts[cell.value]++
                    }
                }
                counts
            }

            val effectiveOled = isDark && uiState.isOledMode

            val renderDigitButton: @Composable (Int, Modifier, androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.TextUnit) -> Unit =
                { digit, keyModifier, keyHeight, keyFontSize ->
                    val remaining = (9 - digitCounts[digit]).coerceAtLeast(0)
                    val isDone = remaining == 0
                    val keyBg = when {
                        isDone -> colors.pillInactiveBg.copy(alpha = 0.35f)
                        boardThemeColors != null -> boardThemeColors.surfaceBackground
                        effectiveOled -> Color(0xFF1D222B)
                        isDark -> Color(0xFF1E293B)
                        else -> Color.White
                    }
                    val keyBorder = when {
                        isDone -> Color.Transparent
                        boardThemeColors != null -> boardThemeColors.borderColor
                        effectiveOled -> Color(0xFF334155)
                        isDark -> Color(0xFF475569)
                        else -> Color(0xFF94A3B8)
                    }
                    val keyTextColor = when {
                        isDone -> colors.secondaryText.copy(alpha = 0.35f)
                        boardThemeColors != null -> boardThemeColors.inkAccent
                        isDark -> Color(0xFF60A5FA)
                        else -> Color(0xFF1D4ED8)
                    }

                    Box(
                        modifier = keyModifier
                            .height(keyHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(keyBg)
                            .border(1.dp, keyBorder, RoundedCornerShape(10.dp))
                            .clickable(
                                enabled = !isDone,
                                role = Role.Button,
                                onClick = { viewModel.enterDigit(digit) }
                            )
                            .testTag("sudoku_num_$digit"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (appSettings.sudokuShowRemainingCounts && !isDone) {
                            val subFontSize = if (keyHeight < 50.dp) 9.sp else 10.sp
                            val adjustedDigitSize = if (keyHeight < 50.dp) 17.sp else 20.sp
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = digit.toString(),
                                    color = keyTextColor,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = adjustedDigitSize,
                                        lineHeight = adjustedDigitSize,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    )
                                )
                                Text(
                                    text = remaining.toString(),
                                    color = keyTextColor.copy(alpha = 0.65f),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = subFontSize,
                                        lineHeight = subFontSize,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    ),
                                    modifier = Modifier.testTag("sudoku_num_remaining_$digit")
                                )
                            }
                        } else {
                            Text(
                                text = digit.toString(),
                                color = keyTextColor,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = keyFontSize
                            )
                        }
                    }
                }

            val undoButton: @Composable (Modifier) -> Unit = { btnMod ->
                SudokuActionButton(
                    label = "Undo",
                    selected = false,
                    enabled = uiState.canUndo,
                    isDark = isDark,
                    isOledMode = uiState.isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { viewModel.undo() },
                    modifier = btnMod.defaultMinSize(minHeight = 48.dp),
                    testTag = "sudoku_undo_button"
                )
            }
            val eraseButton: @Composable (Modifier) -> Unit = { btnMod ->
                SudokuActionButton(
                    label = "Erase",
                    selected = false,
                    isDark = isDark,
                    isOledMode = uiState.isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { viewModel.eraseCell() },
                    modifier = btnMod.defaultMinSize(minHeight = 48.dp),
                    testTag = "sudoku_erase_button"
                )
            }
            val notesButton: @Composable (Modifier) -> Unit = { btnMod ->
                SudokuActionButton(
                    label = if (uiState.isNotesMode) "Notes ON" else "Notes",
                    selected = uiState.isNotesMode,
                    isDark = isDark,
                    isOledMode = uiState.isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { viewModel.toggleNotesMode() },
                    modifier = btnMod.defaultMinSize(minHeight = 48.dp),
                    testTag = "sudoku_notes_button"
                )
            }

            if (isLandscape) {
                val boardPane: @Composable (Modifier) -> Unit = { paneMod ->
                    Box(
                        modifier = paneMod
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.board.isNotEmpty()) {
                            SudokuBoardView(
                                board = uiState.board,
                                selectedCell = uiState.selectedCell,
                                completionBurst = uiState.completionBurst,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                boardTheme = boardTheme,
                                onCellClick = { r, c -> viewModel.selectCell(r, c) }
                            )
                        }
                    }
                }

                val sideDockPane: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .width(188.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (rowIdx in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    for (colIdx in 0 until 3) {
                                        val digit = rowIdx * 3 + colIdx + 1
                                        renderDigitButton(
                                            digit,
                                            Modifier.weight(1f),
                                            46.dp,
                                            19.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.swapActions) {
                            notesButton(Modifier.fillMaxWidth())
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                eraseButton(Modifier.weight(1f))
                                undoButton(Modifier.weight(1f))
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                undoButton(Modifier.weight(1f))
                                eraseButton(Modifier.weight(1f))
                            }
                            notesButton(Modifier.fillMaxWidth())
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.handedness == Handedness.LEFT_HANDED) {
                        sideDockPane()
                        boardPane(Modifier.weight(1f))
                    } else {
                        boardPane(Modifier.weight(1f))
                        sideDockPane()
                    }
                }
            } else {
                // 9x9 Sudoku Grid centered between HUD and bottom controls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.board.isNotEmpty()) {
                        SudokuBoardView(
                            board = uiState.board,
                            selectedCell = uiState.selectedCell,
                            completionBurst = uiState.completionBurst,
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            boardTheme = boardTheme,
                            onCellClick = { r, c -> viewModel.selectCell(r, c) }
                        )
                    }
                }

                // Bottom Controls: 1..9 Number Pad above Undo / Erase / Notes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 20.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (digit in 1..9) {
                            renderDigitButton(
                                digit,
                                Modifier.weight(1f),
                                58.dp,
                                22.sp
                            )
                        }
                    }

                    // Tools Row: Undo, Erase, Notes (or Notes first when swapped)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        if (uiState.swapActions) {
                            notesButton(Modifier.weight(1f))
                            eraseButton(Modifier.weight(1f))
                            undoButton(Modifier.weight(1f))
                        } else {
                            undoButton(Modifier.weight(1f))
                            eraseButton(Modifier.weight(1f))
                            notesButton(Modifier.weight(1f))
                        }
                    }
                }
            }
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = "Sudoku",
                        subtitle = uiState.difficulty.label,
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

    if (uiState.showDailyStreakDialog) {
        DailyStreakDialog(
            streak = uiState.dailyStreak,
            isOledMode = uiState.isOledMode,
            gameLabel = "Sudoku",
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SUDOKU)
        val mistakeWord = if (uiState.mistakes == 1) "mistake" else "mistakes"
        ArcadeVictoryDialog(
            title = "Sudoku Solved!",
            subtitle = if (showTimer) {
                "Completed ${uiState.difficulty.label} in ${formatGameTime(uiState.timerSeconds)} with ${uiState.mistakes} $mistakeWord."
            } else {
                "Completed ${uiState.difficulty.label} with ${uiState.mistakes} $mistakeWord."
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
            boardTheme = boardTheme,
            onSelectBoardTheme = {
                AppSettingsStore.setGameBoardTheme(context, GameDestination.SUDOKU, it)
            },
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.SUDOKU, it) },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.SUDOKU, it)
            },
            leftCounterSettingTitle = "Show Remaining Cells Counter",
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
                            text = "Difficulty",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SudokuDifficulty.entries.forEach { diff ->
                                ArcadePillButton(
                                    label = diff.shortLabel,
                                    selected = uiState.difficulty == diff,
                                    isOledMode = uiState.isOledMode,
                                    accentColor = boardThemeColors?.solidAccent,
                                    onClick = { viewModel.startNewGame(diff) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "sudoku_diff_${diff.name.lowercase()}"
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
                        Text(
                            text = "Places the number pad on the left or right side in landscape",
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
                                    accentColor = boardThemeColors?.solidAccent,
                                    onClick = { viewModel.setHandedness(handedness) },
                                    modifier = Modifier.weight(1f),
                                    testTag = if (handedness == Handedness.LEFT_HANDED) {
                                        "sudoku_handedness_left"
                                    } else {
                                        "sudoku_handedness_right"
                                    }
                                )
                            }
                        }
                    }

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Notes Button First",
                        subtitle = "Put Notes ahead of Erase & Undo for quicker toggling",
                        checked = uiState.swapActions,
                        onCheckedChange = { viewModel.setSwapActions(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "sudoku_swap_actions_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Show Remaining Counts",
                        subtitle = "Display how many of each number remain on the keypad",
                        checked = appSettings.sudokuShowRemainingCounts,
                        onCheckedChange = { AppSettingsStore.setSudokuShowRemainingCounts(context, it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "sudoku_remaining_counts_switch"
                    )
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        SudokuStatsDialog(
            stats = uiState.stats,
            initialDifficulty = uiState.difficulty,
            isOledMode = uiState.isOledMode,
            onReset = { viewModel.resetStats(it) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.SUDOKU,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.SUDOKU)
                showTutorialDialog = false
            }
        )
    }
}

@Composable
private fun SudokuBoardView(
    board: List<List<SudokuCell>>,
    selectedCell: Pair<Int, Int>?,
    completionBurst: SudokuCompletionBurst?,
    isDark: Boolean,
    isOledMode: Boolean = false,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    onCellClick: (Int, Int) -> Unit
) {
    val themeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, isOledMode)
    } else {
        null
    }
    val selectedValue = selectedCell?.let { (r, c) -> board[r][c].value } ?: 0
    val thinLineColor = themeColors?.borderColor
        ?: if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val thickLineColor = themeColors?.majorBorderColor
        ?: if (isDark) Color(0xFF94A3B8) else Color(0xFF334155)
    val boardShape = RoundedCornerShape(10.dp)
    val completionGlowColor = when {
        boardTheme == GameBoardTheme.SAGE -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        isDark -> Color(0xFF34D399)
        else -> Color(0xFF10B981)
    }
    val completionProgress = remember { Animatable(0f) }

    LaunchedEffect(completionBurst?.id) {
        if (completionBurst == null || !completionBurst.hasAny) {
            completionProgress.snapTo(0f)
        } else {
            completionProgress.snapTo(0f)
            completionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = LinearEasing)
            )
            completionProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sudoku_board"),
        contentAlignment = Alignment.Center
    ) {
        val boardSide = minOf(maxWidth, maxHeight)

        Box(
            modifier = Modifier
                .size(boardSide)
                .clip(boardShape)
                .background(
                    themeColors?.screenBackground
                        ?: if (isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                )
                .drawWithContent {
                    drawContent()
                    val cellPx = size.width / 9f
                    for (i in 1 until 9) {
                        val pos = cellPx * i
                        val isThick = i % 3 == 0
                        val stroke = if (isThick) 2.dp.toPx() else 0.8.dp.toPx()
                        val color = if (isThick) thickLineColor else thinLineColor
                        drawLine(color = color, start = Offset(pos, 0f), end = Offset(pos, size.height), strokeWidth = stroke)
                        drawLine(color = color, start = Offset(0f, pos), end = Offset(size.width, pos), strokeWidth = stroke)
                    }
                }
                .border(2.dp, thickLineColor, boardShape)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 9) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (c in 0 until 9) {
                            val cell = board[r][c]
                            val isSelected = selectedCell == (r to c)
                            val isPeer = selectedCell != null && !isSelected && (
                                selectedCell.first == r ||
                                    selectedCell.second == c ||
                                    (selectedCell.first / 3 == r / 3 && selectedCell.second / 3 == c / 3)
                                )
                            val isSameDigit = selectedValue != 0 && cell.value == selectedValue && !isSelected
                            val isAltBox = ((r / 3) + (c / 3)) % 2 == 1

                            val cellBg = when {
                                isSelected -> if (themeColors != null) {
                                    themeColors.solidAccent.copy(alpha = if (isDark) 0.42f else 0.30f)
                                } else {
                                    if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.45f) else Color(0xFF93C5FD)
                                }
                                cell.isError -> Color(0xFFEF4444).copy(alpha = 0.28f)
                                isSameDigit -> if (themeColors != null) {
                                    themeColors.solidAccent.copy(alpha = if (isDark) 0.24f else 0.16f)
                                } else {
                                    if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.5f) else Color(0xFFBFDBFE)
                                }
                                isPeer -> themeColors?.peerHighlightBackground
                                    ?: if (isDark) Color(0xFF283548) else Color(0xFFDFE7F1)
                                isAltBox -> themeColors?.surfaceAltBackground
                                    ?: if (isDark) Color(0xFF253042) else Color(0xFFE9EFF6)
                                else -> themeColors?.surfaceBackground
                                    ?: if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                            }

                            val textColor = when {
                                cell.isError -> Color(0xFFEF4444)
                                cell.isGiven -> if (isDark) Color.White else Color(0xFF0F172A)
                                else -> themeColors?.inkAccent
                                    ?: if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                            }

                            val density = LocalDensity.current
                            val cellSide = boardSide / 9f
                            val subCellSide = (cellSide - 3.dp) / 3f
                            val digitFontSize = (cellSide.value * 0.54f).coerceIn(13f, 26f).sp
                            val noteTextDp = (subCellSide * 0.78f).coerceIn(7.dp, 12.dp)
                            val noteFontSize = with(density) { noteTextDp.toSp() }

                            val progress = completionProgress.value
                            val isInCompletionWave = progress > 0f && completionBurst?.containsCell(r, c) == true
                            val wavePulse = if (isInCompletionWave && completionBurst != null) {
                                val dr = (r - completionBurst.originRow).toFloat()
                                val dc = (c - completionBurst.originCol).toFloat()
                                val normalizedDist = (kotlin.math.hypot(dr, dc) / 8.5f).coerceIn(0f, 1f)
                                val start = normalizedDist * 0.42f
                                val localT = ((progress - start) / 0.58f).coerceIn(0f, 1f)
                                kotlin.math.sin(localT * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                            } else {
                                0f
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(cellBg)
                                    .drawBehind {
                                        if (wavePulse > 0f) {
                                            val maxAlpha = if (isDark) 0.34f else 0.28f
                                            drawRect(completionGlowColor.copy(alpha = maxAlpha * wavePulse))
                                        }
                                    }
                                    .clickable { onCellClick(r, c) }
                                    .testTag("sudoku_cell_${r}_${c}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell.value != 0) {
                                    Text(
                                        text = cell.value.toString(),
                                        color = textColor,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (cell.isGiven) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontSize = digitFontSize,
                                        textAlign = TextAlign.Center,
                                        modifier = if (wavePulse > 0f) {
                                            Modifier.graphicsLayer {
                                                val scale = 1f + 0.14f * wavePulse
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                } else if (cell.notes.isNotEmpty()) {
                                    val noteColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.5.dp)
                                    ) {
                                        for (nr in 0 until 3) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                            ) {
                                                for (nc in 0 until 3) {
                                                    val n = nr * 3 + nc + 1
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (n in cell.notes) {
                                                            Text(
                                                                text = n.toString(),
                                                                color = noteColor,
                                                                style = TextStyle(
                                                                    fontSize = noteFontSize,
                                                                    lineHeight = noteFontSize,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontWeight = FontWeight.Medium,
                                                                    textAlign = TextAlign.Center,
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                                    lineHeightStyle = LineHeightStyle(
                                                                        alignment = LineHeightStyle.Alignment.Center,
                                                                        trim = LineHeightStyle.Trim.Both
                                                                    )
                                                                ),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.wrapContentSize(unbounded = true)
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
                    }
                }
            }
        }
    }
}

@Composable
private fun SudokuStatsDialog(
    stats: Map<SudokuDifficulty, SudokuStats>,
    initialDifficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    isOledMode: Boolean,
    onReset: (SudokuDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    var selectedTab by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: SudokuStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Sudoku Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = SudokuDifficulty.entries.indexOf(selectedTab),
                    containerColor = Color.Transparent
                ) {
                    SudokuDifficulty.entries.forEach { diff ->
                        Tab(
                            selected = selectedTab == diff,
                            onClick = { selectedTab = diff }
                        ) {
                            Text(
                                text = diff.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == diff) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == diff) colors.primaryText else colors.secondaryText,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isOledMode) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SudokuStatRow("Games Played", current.played.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow("Games Solved", current.won.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow("Win Rate", "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        SudokuStatRow("Best Time", current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        SudokuStatRow("Current Streak", current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        SudokuStatRow("Best Streak", current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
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
private fun SudokuStatRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun SudokuActionButton(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    testTag: String? = null
) {
    val effectiveOled = isDark && isOledMode
    val colors = rememberArcadeThemeColors(isOledMode)
    val accentBg = boardThemeColors?.solidAccent ?: colors.pillActiveBg
    val surfaceBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val surfaceBorder = when {
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val bg = when {
        !enabled -> surfaceBg.copy(alpha = 0.45f)
        selected -> accentBg
        else -> surfaceBg
    }
    val border = when {
        !enabled -> surfaceBorder.copy(alpha = 0.3f)
        selected -> accentBg
        else -> surfaceBorder
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.primaryText
    }
    val shape = CircleShape

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = OutfitFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
