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
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.common.GamePausedOverlay
import com.example.common.GameStatus
import com.example.common.GameTutorialDialog
import com.example.common.Handedness
import com.example.common.ResetStatsConfirmationDialog
import com.example.common.SettingsDialog
import com.example.common.rememberArcadeThemeColors
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@Composable
fun NonogramScreen(
    viewModel: NonogramViewModel,
    onBackToHome: () -> Unit,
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
    val colors = rememberArcadeThemeColors(uiState.isOledMode)
    val isDark = LocalIsDarkTheme.current
    val accent = Color(0xFF10B981)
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
                    .windowInsetsPadding(
                        safeAreaInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
            ) {
                ArcadeGameHUD(
                title = "Nonogram",
                leftCounterValue = uiState.remainingCellsToFill,
                leftCounterTag = "nonogram_remaining_counter",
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
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Board: ${uiState.difficulty.label}",
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("nonogram_difficulty_label")
                    )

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
                        modifier = Modifier.testTag("nonogram_mistakes_text")
                    )
                }
            }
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

            val effectiveOled = isDark && uiState.isOledMode
            val dockBg = when {
                effectiveOled -> Color(0xFF121316)
                isDark -> Color(0xFF111827)
                else -> Color(0xFFE2E8F0)
            }
            val dockBorder = when {
                effectiveOled -> Color(0xFF262A33)
                isDark -> Color(0xFF334155)
                else -> Color(0xFFCBD5E1)
            }
            val dockShape = RoundedCornerShape(20.dp)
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
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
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
                            .width(148.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                            .clip(dockShape)
                            .background(dockBg)
                            .border(1.dp, dockBorder, dockShape)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        val toolMod = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                        renderTools(toolMod, toolMod)

                        NonogramSecondaryActionButton(
                            label = zoomLabelText,
                            icon = zoomIcon,
                            selected = isZoomed,
                            accentColor = accent,
                            isOledMode = uiState.isOledMode,
                            onClick = { boardZoomScale = nextZoomScale },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 46.dp)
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
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            isWon = uiState.status == GameStatus.WON,
                            zoomScale = boardZoomScale,
                            onZoomScaleChange = { boardZoomScale = it },
                            onBeginStroke = { r, c -> viewModel.beginStroke(r, c) },
                            onDragCell = { r, c -> viewModel.applyStrokeCell(r, c) },
                            onEndStroke = { viewModel.endStroke() }
                        )
                    }
                }

                // Bottom Control Dock: Fill / Cross Toggle + Zoom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 8.dp,
                            end = 8.dp,
                            top = 2.dp,
                            bottom = 8.dp
                        )
                        .clip(dockShape)
                        .background(dockBg)
                        .border(1.dp, dockBorder, dockShape)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                    Text(
                        text = (if (showTimer) {
                            "Solved ${uiState.difficulty.label} in ${uiState.timerSeconds}s"
                        } else {
                            "Solved ${uiState.difficulty.label}"
                        }) + if (uiState.checkMistakes) " with ${uiState.mistakes} mistakes." else ".",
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
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            isOledMode = uiState.isOledMode,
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

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Check Mistakes",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Highlight wrong fills (3 mistakes clear board)",
                                fontSize = 12.sp,
                                color = colors.secondaryText
                            )
                        }
                        Switch(
                            checked = uiState.checkMistakes,
                            onCheckedChange = { viewModel.setCheckMistakes(it) },
                            modifier = Modifier.testTag("nonogram_check_mistakes_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Auto-Cross Completed Lines",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Fill ✕ on empty cells once a line is solved",
                                fontSize = 12.sp,
                                color = colors.secondaryText
                            )
                        }
                        Switch(
                            checked = uiState.autoCrossLines,
                            onCheckedChange = { viewModel.setAutoCrossLines(it) },
                            modifier = Modifier.testTag("nonogram_auto_cross_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Swap Fill & Cross",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Put Cross before Fill in the tool dock",
                                fontSize = 12.sp,
                                color = colors.secondaryText
                            )
                        }
                        Switch(
                            checked = uiState.swapTools,
                            onCheckedChange = { viewModel.setSwapTools(it) },
                            modifier = Modifier.testTag("nonogram_swap_tools_switch")
                        )
                    }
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
    modifier: Modifier = Modifier
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = isDark && isOledMode
    val bg = when {
        selected -> selectedBg
        effectiveOled -> Color(0xFF1D222B)
        isDark -> Color(0xFF1E293B)
        else -> Color.White
    }
    val border = when {
        selected -> selectedBg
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
    accentColor: Color? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val bg = when {
        !enabled -> colors.pillInactiveBg.copy(alpha = 0.45f)
        selected -> accentColor ?: colors.pillActiveBg
        else -> colors.pillInactiveBg
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.pillInactiveText
    }
    val shape = CircleShape

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(
                if (isOledMode && !selected) {
                    Modifier.border(1.dp, Color(0xFF262A33), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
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
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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
                        NonogramStatRow("Best Time", current.bestTimeSeconds?.let { "${it}s" } ?: "—", colors.secondaryText, colors.primaryText)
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
