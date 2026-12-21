package com.example.nonogram

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.ArcadeGameHUD
import com.example.common.ArcadePillButton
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
import com.example.common.gameTitleFor
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberGameBoardThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@Composable
fun NonogramScreen(
    viewModel: NonogramViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.NONOGRAM)) {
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
    val showTimer = appSettings.isTimerEnabled(GameDestination.NONOGRAM)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.NONOGRAM)
    val boardTheme = appSettings.nonogramTheme
    val boardThemeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, uiState.isOledMode)
    } else {
        null
    }
    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme)
    val isDark = LocalIsDarkTheme.current
    val accent = boardThemeColors?.solidAccent ?: Color(0xFF10B981)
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
                title = "Nonogram",
                leftCounterValue = uiState.remainingCellsToFill,
                leftCounterTag = "nonogram_remaining_counter",
                leftCounterLabel = "SQUARES",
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
                        text = uiState.difficulty.shortLabel,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    if (uiState.checkMistakes) {
                        Text(
                            text = "Mistakes: ${uiState.mistakes}/3",
                            color = if (uiState.mistakes > 0) Color(0xFFF87171) else colors.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            modifier = Modifier.testTag("nonogram_mistakes_text")
                        )
                    }
                },
                subRowLeftContent = { _ ->
                    Text(
                        text = uiState.difficulty.shortLabel,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("nonogram_difficulty_label")
                    )
                },
                subRowRightContent = { _ ->
                    Text(
                        text = if (uiState.checkMistakes) {
                            "Mistakes: ${uiState.mistakes}/3"
                        } else {
                            "Free Play"
                        },
                        color = if (uiState.checkMistakes && uiState.mistakes > 0) {
                            Color(0xFFF87171)
                        } else {
                            colors.secondaryText
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1,
                        modifier = Modifier.testTag("nonogram_mistakes_text")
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
                        .testTag("nonogram_mistake_reset_banner"),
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
            var boardZoomScale by rememberSaveable(uiState.puzzle?.id) { mutableFloatStateOf(1f) }
            val nextZoomScale = when {
                boardZoomScale < 1.25f -> 1.5f
                boardZoomScale < 1.75f -> 2.0f
                else -> 1.0f
            }
            val roundedZoomTenths = (boardZoomScale * 10f).roundToInt()
            val zoomLabelText = if (roundedZoomTenths % 10 == 0) {
                "Zoom ${roundedZoomTenths / 10}×"
            } else {
                "Zoom ${roundedZoomTenths / 10f}×"
            }
            val isZoomed = boardZoomScale > 1.02f
            val zoomIcon = if (boardZoomScale >= 1.75f) Icons.Default.ZoomOut else Icons.Default.ZoomIn

            val isFillSelected = uiState.activeTool == NonogramTool.FILL
            val isCrossSelected = uiState.activeTool == NonogramTool.CROSS

            val renderTools: @Composable (Modifier, Modifier) -> Unit = { fillMod, crossMod ->
                if (uiState.swapTools) {
                    NonogramToolToggleButton(
                        label = "Cross",
                        iconContent = { tint -> NonogramCrossIcon(tint = tint) },
                        selected = isCrossSelected,
                        selectedBg = Color(0xFF0284C7),
                        isDark = isDark,
                        isOledMode = uiState.isOledMode,
                        boardThemeColors = boardThemeColors,
                        onClick = { viewModel.selectTool(NonogramTool.CROSS) },
                        modifier = crossMod.testTag("nonogram_tool_cross")
                    )
                    NonogramToolToggleButton(
                        label = "Fill",
                        iconContent = { tint -> NonogramFillIcon(tint = tint) },
                        selected = isFillSelected,
                        selectedBg = accent,
                        isDark = isDark,
                        isOledMode = uiState.isOledMode,
                        boardThemeColors = boardThemeColors,
                        onClick = { viewModel.selectTool(NonogramTool.FILL) },
                        modifier = fillMod.testTag("nonogram_tool_fill")
                    )
                } else {
                    NonogramToolToggleButton(
                        label = "Fill",
                        iconContent = { tint -> NonogramFillIcon(tint = tint) },
                        selected = isFillSelected,
                        selectedBg = accent,
                        isDark = isDark,
                        isOledMode = uiState.isOledMode,
                        boardThemeColors = boardThemeColors,
                        onClick = { viewModel.selectTool(NonogramTool.FILL) },
                        modifier = fillMod.testTag("nonogram_tool_fill")
                    )
                    NonogramToolToggleButton(
                        label = "Cross",
                        iconContent = { tint -> NonogramCrossIcon(tint = tint) },
                        selected = isCrossSelected,
                        selectedBg = Color(0xFF0284C7),
                        isDark = isDark,
                        isOledMode = uiState.isOledMode,
                        boardThemeColors = boardThemeColors,
                        onClick = { viewModel.selectTool(NonogramTool.CROSS) },
                        modifier = crossMod.testTag("nonogram_tool_cross")
                    )
                }
            }

            if (isLandscape) {
                val boardPane: @Composable (Modifier) -> Unit = { paneMod ->
                    Box(
                        modifier = paneMod.fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        uiState.puzzle?.let { puzzle ->
                            NonogramBoardView(
                                puzzle = puzzle,
                                playerGrid = uiState.playerGrid,
                                rowClueTokens = uiState.rowClueTokens,
                                colClueTokens = uiState.colClueTokens,
                                highlightedCoord = uiState.highlightedCoord,
                                errorFlashCoord = uiState.errorFlashCoord,
                                completionBurst = uiState.completionBurst,
                                dragToFillEnabled = uiState.dragToFill,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                boardTheme = boardTheme,
                                isWon = uiState.status == GameStatus.WON,
                                zoomScale = boardZoomScale,
                                onZoomScaleChange = { boardZoomScale = it },
                                onBeginStroke = { r, c -> viewModel.beginStroke(r, c) },
                                onDragCell = { r, c -> viewModel.applyStrokeCell(r, c) },
                                onEndStroke = { viewModel.endStroke() }
                            )
                        }
                    }
                }

                val dockPane: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                    ) {
                        val toolMod = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                        renderTools(toolMod, toolMod)

                        NonogramSecondaryActionButton(
                            label = zoomLabelText,
                            icon = zoomIcon,
                            selected = isZoomed,
                            accentColor = accent,
                            isOledMode = uiState.isOledMode,
                            boardThemeColors = boardThemeColors,
                            onClick = { boardZoomScale = nextZoomScale },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .semantics { contentDescription = "Cycle Nonogram board zoom" }
                                .testTag("nonogram_zoom_button")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.handedness == Handedness.LEFT_HANDED) {
                        dockPane()
                        boardPane(Modifier.weight(1f))
                    } else {
                        boardPane(Modifier.weight(1f))
                        dockPane()
                    }
                }
            } else {
                // Nonogram Grid & Clues
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    uiState.puzzle?.let { puzzle ->
                        NonogramBoardView(
                            puzzle = puzzle,
                            playerGrid = uiState.playerGrid,
                            rowClueTokens = uiState.rowClueTokens,
                            colClueTokens = uiState.colClueTokens,
                            highlightedCoord = uiState.highlightedCoord,
                            errorFlashCoord = uiState.errorFlashCoord,
                            completionBurst = uiState.completionBurst,
                            dragToFillEnabled = uiState.dragToFill,
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            boardTheme = boardTheme,
                            isWon = uiState.status == GameStatus.WON,
                            zoomScale = boardZoomScale,
                            onZoomScaleChange = { boardZoomScale = it },
                            onBeginStroke = { r, c -> viewModel.beginStroke(r, c) },
                            onDragCell = { r, c -> viewModel.applyStrokeCell(r, c) },
                            onEndStroke = { viewModel.endStroke() }
                        )
                    }
                }

                // Bottom Controls: Fill / Cross Toggle + Zoom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 20.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val toolMod = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                    renderTools(toolMod, toolMod)

                    NonogramSecondaryActionButton(
                        label = zoomLabelText,
                        icon = zoomIcon,
                        selected = isZoomed,
                        accentColor = accent,
                        isOledMode = uiState.isOledMode,
                        boardThemeColors = boardThemeColors,
                        onClick = { boardZoomScale = nextZoomScale },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .semantics { contentDescription = "Cycle Nonogram board zoom" }
                            .testTag("nonogram_zoom_button")
                    )
                }
            }
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = "Nonogram",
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
            gameLabel = "Nonogram",
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val puzzle = uiState.puzzle
        AlertDialog(
            onDismissRequest = { viewModel.dismissVictoryDialog() },
            containerColor = colors.dialogSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Text(text = "🎨", fontSize = 22.sp)
                    Text(
                        text = puzzle?.title ?: "Picture Solved!",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.primaryText,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nonogram_victory_dialog"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (puzzle != null) {
                        NonogramMiniPreview(
                            solution = puzzle.solution,
                            accentColor = accent,
                            isDark = isDark,
                            modifier = Modifier.size(96.dp)
                        )
                    }
                    val mistakeWord = if (uiState.mistakes == 1) "mistake" else "mistakes"
                    Text(
                        text = (if (showTimer) {
                            "Solved ${uiState.difficulty.label} in ${formatGameTime(uiState.timerSeconds)}"
                        } else {
                            "Solved ${uiState.difficulty.label}"
                        }) + if (uiState.checkMistakes) " with ${uiState.mistakes} $mistakeWord." else ".",
                        fontSize = 14.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showTimer && uiState.isNewBestTime) {
                        Text(
                            text = "🏆 NEW BEST TIME! 🏆",
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.NONOGRAM)
                if (nextDailyGame != null && onPlayNextDailyGame != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                viewModel.dismissVictoryDialog()
                                onPlayNextDailyGame(nextDailyGame)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("victory_next_game_button")
                        ) {
                            Text(
                                text = "Next: ${gameTitleFor(nextDailyGame)}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.dismissVictoryDialog()
                                    onBackToHome()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("victory_home_button")
                            ) {
                                Text("Games")
                            }
                            OutlinedButton(
                                onClick = { viewModel.startNewGame() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("victory_play_again_button")
                            ) {
                                Text("Play Again")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.dismissVictoryDialog()
                                onBackToHome()
                            },
                            modifier = Modifier.testTag("victory_home_button")
                        ) {
                            Text("Games")
                        }
                        Button(
                            onClick = { viewModel.startNewGame() },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.testTag("victory_play_again_button")
                        ) {
                            Text(
                                text = "Play Again",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isOledMode = uiState.isOledMode,
            boardTheme = boardTheme,
            onSelectBoardTheme = {
                AppSettingsStore.setGameBoardTheme(context, GameDestination.NONOGRAM, it)
            },
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.NONOGRAM, it) },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.NONOGRAM, it)
            },
            leftCounterSettingTitle = "Show Remaining Squares Counter",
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
                            text = "Grid Size",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NonogramDifficulty.entries.forEach { diff ->
                                ArcadePillButton(
                                    label = diff.shortLabel,
                                    selected = uiState.difficulty == diff,
                                    isOledMode = uiState.isOledMode,
                                    accentColor = accent,
                                    onClick = { viewModel.startNewGame(diff) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "nonogram_diff_${diff.name.lowercase()}"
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
                            text = "Moves the tool dock to the left or right side in landscape",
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
                                    accentColor = accent,
                                    onClick = { viewModel.setHandedness(handedness) },
                                    modifier = Modifier.weight(1f),
                                    testTag = if (handedness == Handedness.LEFT_HANDED) {
                                        "nonogram_handedness_left"
                                    } else {
                                        "nonogram_handedness_right"
                                    }
                                )
                            }
                        }
                    }

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Check Mistakes",
                        subtitle = "Highlight wrong fills (3 mistakes clear board)",
                        checked = uiState.checkMistakes,
                        onCheckedChange = { viewModel.setCheckMistakes(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_check_mistakes_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Auto-Cross Completed Lines",
                        subtitle = "Fill ✕ on empty cells once a line is solved",
                        checked = uiState.autoCrossLines,
                        onCheckedChange = { viewModel.setAutoCrossLines(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_auto_cross_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Drag to Fill",
                        subtitle = "Swipe across squares to mark multiple cells in one stroke",
                        checked = uiState.dragToFill,
                        onCheckedChange = { viewModel.setDragToFill(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_drag_to_fill_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = "Swap Fill & Cross",
                        subtitle = "Put Cross before Fill in the tool dock",
                        checked = uiState.swapTools,
                        onCheckedChange = { viewModel.setSwapTools(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_swap_tools_switch"
                    )
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        NonogramStatsDialog(
            stats = uiState.stats,
            initialDifficulty = uiState.difficulty,
            isOledMode = uiState.isOledMode,
            onReset = { viewModel.resetStats(it) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.NONOGRAM,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                AppSettingsStore.markTutorialSeen(context, GameDestination.NONOGRAM)
                showTutorialDialog = false
            }
        )
    }
}

@Composable
internal fun NonogramFillIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(15.dp)
            .background(tint)
    )
}

@Composable
internal fun NonogramCrossIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(15.dp)) {
        val stroke = 2.4.dp.toPx()
        val inset = stroke / 2f
        drawLine(
            color = tint,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun NonogramToolToggleButton(
    label: String,
    iconContent: @Composable (Color) -> Unit,
    selected: Boolean,
    selectedBg: Color,
    isDark: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = isDark && isOledMode
    val bg = when {
        selected -> selectedBg
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val border = when {
        selected -> selectedBg
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val contentColor = if (selected) Color.White else colors.primaryText
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        iconContent(contentColor)
        Text(
            text = label,
            color = contentColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp
        )
    }
}

@Composable
internal fun NonogramSecondaryActionButton(
    label: String,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color? = null,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val colors = rememberArcadeThemeColors(isOledMode)
    val bg = when {
        !enabled -> colors.pillInactiveBg.copy(alpha = 0.45f)
        selected -> accentColor ?: colors.pillActiveBg
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val border = when {
        !enabled -> Color.Transparent
        selected -> accentColor ?: colors.pillActiveBg
        boardThemeColors != null -> boardThemeColors.borderColor
        effectiveOled -> Color(0xFF334155)
        isDark -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.primaryText
    }
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
        }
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

@Composable
private fun NonogramStatsDialog(
    stats: Map<NonogramDifficulty, NonogramStats>,
    initialDifficulty: NonogramDifficulty = NonogramDifficulty.EASY,
    isOledMode: Boolean,
    onReset: (NonogramDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    var selectedTab by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: NonogramStats()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Nonogram Statistics",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = NonogramDifficulty.entries.indexOf(selectedTab),
                    containerColor = Color.Transparent
                ) {
                    NonogramDifficulty.entries.forEach { diff ->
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
                        NonogramStatRow("Puzzles Played", current.played.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow("Puzzles Solved", current.won.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow("Win Rate", "${current.winPercentage}%", colors.secondaryText, colors.primaryText)
                        NonogramStatRow("Best Time", current.bestTimeSeconds?.let(::formatGameTime) ?: "—", colors.secondaryText, colors.primaryText)
                        NonogramStatRow("Current Streak", current.currentStreak.toString(), colors.secondaryText, colors.primaryText)
                        NonogramStatRow("Best Streak", current.maxStreak.toString(), colors.secondaryText, colors.primaryText)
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
private fun NonogramStatRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = labelColor)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}
