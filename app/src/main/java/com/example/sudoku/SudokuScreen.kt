package com.example.sudoku

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
import com.example.common.GameBoardTheme
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.Handedness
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
import com.example.common.rememberGameBoardThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme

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
    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    var pendingDifficultySwitch by remember { mutableStateOf<SudokuDifficulty?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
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

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.SUDOKU, uiState.difficulty.name)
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
                val onQuickSelectDifficulty: (SudokuDifficulty) -> Unit = { diff ->
                    if (diff != uiState.difficulty) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingDifficultySwitch = diff
                        } else {
                            viewModel.startNewGame(diff, isDailyChallenge = uiState.isDailyChallenge)
                        }
                    }
                }
                ArcadeGameHUD(
                title = stringResource(R.string.game_title_sudoku),
                leftCounterValue = uiState.remainingEmptyCells,
                leftCounterTag = "sudoku_remaining_counter",
                leftCounterLabel = stringResource(R.string.hud_label_cells),
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                boardTheme = boardTheme,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame(uiState.difficulty, isDailyChallenge = false) },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                isDailyChallenge = uiState.isDailyChallenge,
                isDailyChallengeCompletedToday = isDailyCompletedToday,
                onOpenDailyChallenge = { showDailyChallengeDialog = true },
                landscapeActionsContent = {
                    ArcadeModeQuickSwitchChip(
                        label = uiState.difficulty.label,
                        selected = uiState.difficulty,
                        options = SudokuDifficulty.entries,
                        optionLabel = { it.label },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = boardThemeColors?.solidAccent,
                        contentDescriptionLabel = stringResource(R.string.sudoku_switch_diff_cd, uiState.difficulty.label),
                        modifier = Modifier.padding(end = 6.dp),
                        testTag = "sudoku_difficulty_label"
                    )
                    Text(
                        text = stringResource(R.string.hud_mistakes_counter, uiState.mistakes),
                        color = if (uiState.mistakes > 0) Color(0xFFF87171) else colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        modifier = Modifier.testTag("sudoku_mistakes_text")
                    )
                },
                subRowLeftContent = { _ ->
                    ArcadeModeQuickSwitchChip(
                        label = uiState.difficulty.label,
                        selected = uiState.difficulty,
                        options = SudokuDifficulty.entries,
                        optionLabel = { it.label },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = boardThemeColors?.solidAccent,
                        contentDescriptionLabel = stringResource(R.string.sudoku_switch_diff_cd, uiState.difficulty.label),
                        testTag = "sudoku_difficulty_label"
                    )
                },
                subRowRightContent = { _ ->
                    Text(
                        text = stringResource(R.string.hud_mistakes_counter, uiState.mistakes),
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
                        text = stringResource(R.string.banner_three_mistakes_reset),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val isLandscape = rememberIsLandscapeLayout()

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
                    label = stringResource(R.string.action_undo),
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
                    label = stringResource(R.string.action_erase),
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
                    label = stringResource(if (uiState.isNotesMode) R.string.tutorial_sudoku_notes_on else R.string.sudoku_notes_label),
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
                        gameTitle = stringResource(R.string.game_title_sudoku),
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
            gameLabel = stringResource(R.string.game_title_sudoku),
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.SUDOKU)
        val mistakeWord = stringResource(if (uiState.mistakes == 1) R.string.word_mistake_singular else R.string.word_mistake_plural)
        val sudokuGameTitle = stringResource(R.string.game_title_sudoku)
        val sudokuDiffLabel = uiState.difficulty.label
        ArcadeVictoryDialog(
            title = stringResource(R.string.sudoku_victory_title),
            subtitle = if (showTimer) {
                stringResource(R.string.sudoku_victory_timed, uiState.difficulty.label, formatGameTime(uiState.timerSeconds), uiState.mistakes, mistakeWord)
            } else {
                stringResource(R.string.sudoku_victory_untimed, uiState.difficulty.label, uiState.mistakes, mistakeWord)
            },
            isNewBest = uiState.isNewBestTime,
            newBestTimeLabel = formatNewBestCaption(
                showTimer = showTimer,
                timeSeconds = uiState.timerSeconds,
                previousBestSeconds = uiState.previousBestTimeSeconds
            ),
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame(uiState.difficulty, isDailyChallenge = false) },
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
                val statDetail = "${uiState.mistakes} $mistakeWord"
                val shareText = remember(
                    context,
                    uiState.isDailyChallenge,
                    sudokuGameTitle,
                    sudokuDiffLabel,
                    activeDailyDateKey,
                    uiState.timerSeconds,
                    showTimer,
                    statDetail
                ) {
                    if (uiState.isDailyChallenge) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = sudokuGameTitle,
                            modeLabel = sudokuDiffLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = statDetail
                        )
                    } else {
                        ShareResultUtils.buildResultShareText(
                            context = context,
                            gameTitle = sudokuGameTitle,
                            modeLabel = sudokuDiffLabel,
                            timerSeconds = if (showTimer) uiState.timerSeconds else null,
                            statDetail = statDetail
                        )
                    }
                }
                ShareResultActionRow(
                    shareText = shareText,
                    clipboardLabel = stringResource(
                        if (uiState.isDailyChallenge) R.string.daily_challenge_clipboard_label
                        else R.string.game_result_clipboard_label,
                        sudokuGameTitle
                    ),
                    shareTag = "sudoku_daily_share_button",
                    copyTag = "sudoku_daily_copy_button",
                    collapsible = true,
                    isOledMode = uiState.isOledMode
                )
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
            leftCounterSettingTitle = stringResource(R.string.sudoku_show_counter_title),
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
                                    onClick = {
                                        if (diff != uiState.difficulty) {
                                            if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                                pendingDifficultySwitch = diff
                                            } else {
                                                viewModel.startNewGame(diff, isDailyChallenge = uiState.isDailyChallenge)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "sudoku_diff_${diff.name.lowercase()}"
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
                        Text(
                            text = stringResource(R.string.sudoku_handedness_desc),
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Handedness.entries.forEach { handedness ->
                                ArcadePillButton(
                                    label = stringResource(handedness.labelRes),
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
                        title = stringResource(R.string.sudoku_notes_first_title),
                        subtitle = stringResource(R.string.sudoku_notes_first_desc),
                        checked = uiState.swapActions,
                        onCheckedChange = { viewModel.setSwapActions(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "sudoku_swap_actions_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.sudoku_remaining_counts_title),
                        subtitle = stringResource(R.string.sudoku_remaining_counts_desc),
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

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDifficultySwitch,
        gameTitle = stringResource(R.string.game_title_sudoku),
        isOledMode = uiState.isOledMode,
        labelFor = { it.shortLabel },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.startNewGame(target, isDailyChallenge = uiState.isDailyChallenge)
        },
        onDismiss = { pendingDifficultySwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_sudoku),
            variantLabel = uiState.difficulty.label,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = boardThemeColors?.solidAccent ?: Color(0xFF2563EB),
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_sudoku),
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

