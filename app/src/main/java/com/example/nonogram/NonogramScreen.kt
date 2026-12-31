package com.example.nonogram

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.common.gameTitleFor
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberIsLandscapeLayout
import com.example.common.rememberGameBoardThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.AppIcons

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
    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    var pendingDifficultySwitch by remember { mutableStateOf<NonogramDifficulty?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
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

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.NONOGRAM, uiState.difficulty.name)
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
                val onQuickSelectDifficulty: (NonogramDifficulty) -> Unit = { diff ->
                    if (diff != uiState.difficulty) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingDifficultySwitch = diff
                        } else {
                            viewModel.startNewGame(diff, isDailyChallenge = uiState.isDailyChallenge)
                        }
                    }
                }
                val colorblindMode = com.example.ui.theme.LocalColorblindMode.current
                val mistakeAlertColor = when {
                    colorblindMode && isDark -> com.example.ui.theme.ColorblindAlertDark
                    colorblindMode -> com.example.ui.theme.ColorblindAlertLight
                    isDark -> Color(0xFFF87171)
                    else -> Color(0xFFDC2626)
                }
                ArcadeGameHUD(
                title = stringResource(R.string.game_title_nonogram),
                leftCounterValue = uiState.remainingCellsToFill,
                leftCounterTag = "nonogram_remaining_counter",
                leftCounterLabel = stringResource(R.string.hud_label_squares),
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
                        label = uiState.difficulty.shortLabel,
                        selected = uiState.difficulty,
                        options = NonogramDifficulty.entries,
                        optionLabel = { it.shortLabel },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = accent,
                        contentDescriptionLabel = stringResource(R.string.nonogram_switch_size_cd, uiState.difficulty.shortLabel),
                        modifier = Modifier.padding(end = 6.dp),
                        testTag = "nonogram_difficulty_label"
                    )
                    if (uiState.checkMistakes) {
                        Text(
                            text = stringResource(R.string.hud_mistakes_counter, uiState.mistakes),
                            color = if (uiState.mistakes > 0) mistakeAlertColor else colors.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            modifier = Modifier.testTag("nonogram_mistakes_text")
                        )
                    }
                },
                subRowLeftContent = { _ ->
                    ArcadeModeQuickSwitchChip(
                        label = uiState.difficulty.shortLabel,
                        selected = uiState.difficulty,
                        options = NonogramDifficulty.entries,
                        optionLabel = { it.shortLabel },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = accent,
                        contentDescriptionLabel = stringResource(R.string.nonogram_switch_size_cd, uiState.difficulty.shortLabel),
                        testTag = "nonogram_difficulty_label"
                    )
                },
                subRowRightContent = { _ ->
                    Text(
                        text = if (uiState.checkMistakes) {
                            stringResource(R.string.hud_mistakes_counter, uiState.mistakes)
                        } else {
                            stringResource(R.string.nonogram_free_play)
                        },
                        color = if (uiState.checkMistakes && uiState.mistakes > 0) {
                            mistakeAlertColor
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
                        text = stringResource(R.string.banner_three_mistakes_reset),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val isLandscape = rememberIsLandscapeLayout()
            var boardZoomScale by rememberSaveable(uiState.puzzle?.id) { mutableFloatStateOf(1f) }
            val nextZoomScale = when {
                boardZoomScale < 1.25f -> 1.5f
                boardZoomScale < 1.75f -> 2.0f
                else -> 1.0f
            }
            val roundedZoomTenths = (boardZoomScale * 10f).roundToInt()
            val zoomLabelText = stringResource(
                R.string.nonogram_zoom_label,
                if (roundedZoomTenths % 10 == 0) (roundedZoomTenths / 10).toString() else (roundedZoomTenths / 10f).toString()
            )
            val cycleZoomCd = stringResource(R.string.nonogram_cd_cycle_zoom)
            val isZoomed = boardZoomScale > 1.02f
            val showZoomButton = (uiState.puzzle?.size ?: 0) > 5
            val zoomIcon = if (boardZoomScale >= 1.75f) AppIcons.ZoomOut else AppIcons.ZoomIn

            val isFillSelected = uiState.activeTool == NonogramTool.FILL
            val isCrossSelected = uiState.activeTool == NonogramTool.CROSS
            val fillLabel = stringResource(R.string.tutorial_nonogram_fill)
            val crossLabel = stringResource(R.string.tutorial_nonogram_cross)

            val renderTools: @Composable (Modifier, Modifier) -> Unit = { fillMod, crossMod ->
                if (uiState.swapTools) {
                    NonogramToolToggleButton(
                        label = crossLabel,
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
                        label = fillLabel,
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
                        label = fillLabel,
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
                        label = crossLabel,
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

                        if (showZoomButton) {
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
                                    .semantics { contentDescription = cycleZoomCd }
                                    .testTag("nonogram_zoom_button")
                            )
                        }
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

                    if (showZoomButton) {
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
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = stringResource(R.string.game_title_nonogram),
                        subtitle = uiState.difficulty.shortLabel,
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
            gameLabel = stringResource(R.string.game_title_nonogram),
            onDismiss = { viewModel.showDailyStreakDialog(false) }
        )
    } else if (uiState.showVictoryDialog) {
        val puzzle = uiState.puzzle
        val mistakeWord = stringResource(if (uiState.mistakes == 1) R.string.word_mistake_singular else R.string.word_mistake_plural)
        val baseSubtitle = if (showTimer) {
            stringResource(R.string.nonogram_victory_timed, uiState.difficulty.shortLabel, formatGameTime(uiState.timerSeconds))
        } else {
            stringResource(R.string.nonogram_victory_untimed, uiState.difficulty.shortLabel)
        }
        val subtitle = if (uiState.checkMistakes) {
            stringResource(R.string.nonogram_victory_with_mistakes, baseSubtitle, uiState.mistakes, mistakeWord)
        } else {
            stringResource(R.string.nonogram_victory_no_mistakes, baseSubtitle)
        }
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.NONOGRAM)
        val nonogramGameTitle = stringResource(R.string.game_title_nonogram)
        val nonogramDiffLabel = uiState.difficulty.shortLabel
        ArcadeVictoryDialog(
            title = puzzle?.title ?: stringResource(R.string.nonogram_victory_fallback_title),
            subtitle = subtitle,
            isNewBest = uiState.isNewBestTime,
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame(uiState.difficulty, isDailyChallenge = false) },
            onBackToHome = {
                viewModel.dismissVictoryDialog()
                onBackToHome()
            },
            onDismiss = { viewModel.dismissVictoryDialog() },
            nextDailyGame = nextDailyGame,
            onPlayNextGame = onPlayNextDailyGame?.let { callback ->
                { next ->
                    viewModel.dismissVictoryDialog()
                    callback(next)
                }
            },
            newBestTimeLabel = formatNewBestCaption(
                showTimer = showTimer,
                timeSeconds = uiState.timerSeconds,
                previousBestSeconds = uiState.previousBestTimeSeconds
            ),
            titleIcon = AppIcons.Palette,
            titleIconTint = accent,
            primaryButtonColor = accent,
            dialogTestTag = "nonogram_victory_dialog",
            customContent = if (puzzle != null) {
                {
                    NonogramMiniPreview(
                        solution = puzzle.solution,
                        accentColor = accent,
                        isDark = isDark,
                        modifier = Modifier.size(96.dp)
                    )
                }
            } else {
                null
            },
            detailContent = {
                val statDetail = if (uiState.checkMistakes) "${uiState.mistakes} $mistakeWord" else null
                val shareText = remember(
                    context,
                    uiState.isDailyChallenge,
                    nonogramGameTitle,
                    nonogramDiffLabel,
                    activeDailyDateKey,
                    uiState.timerSeconds,
                    showTimer,
                    statDetail
                ) {
                    if (uiState.isDailyChallenge) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = nonogramGameTitle,
                            modeLabel = nonogramDiffLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = statDetail
                        )
                    } else {
                        ShareResultUtils.buildResultShareText(
                            context = context,
                            gameTitle = nonogramGameTitle,
                            modeLabel = nonogramDiffLabel,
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
                        nonogramGameTitle
                    ),
                    shareTag = "nonogram_daily_share_button",
                    copyTag = "nonogram_daily_copy_button",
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
                AppSettingsStore.setGameBoardTheme(context, GameDestination.NONOGRAM, it)
            },
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.NONOGRAM, it) },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.NONOGRAM, it)
            },
            leftCounterSettingTitle = stringResource(R.string.nonogram_show_counter_title),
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
                            text = stringResource(R.string.nonogram_grid_size_title),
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
                                    testTag = "nonogram_diff_${diff.name.lowercase()}"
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
                            text = stringResource(R.string.nonogram_handedness_desc),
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
                        title = stringResource(R.string.nonogram_check_mistakes_title),
                        subtitle = stringResource(R.string.nonogram_check_mistakes_desc),
                        checked = uiState.checkMistakes,
                        onCheckedChange = { viewModel.setCheckMistakes(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_check_mistakes_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.nonogram_auto_cross_title),
                        subtitle = stringResource(R.string.nonogram_auto_cross_desc),
                        checked = uiState.autoCrossLines,
                        onCheckedChange = { viewModel.setAutoCrossLines(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_auto_cross_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.nonogram_drag_to_fill_title),
                        subtitle = stringResource(R.string.nonogram_drag_to_fill_desc),
                        checked = uiState.dragToFill,
                        onCheckedChange = { viewModel.setDragToFill(it) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "nonogram_drag_to_fill_switch"
                    )

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.nonogram_swap_tools_title),
                        subtitle = stringResource(R.string.nonogram_swap_tools_desc),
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

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDifficultySwitch,
        gameTitle = stringResource(R.string.game_title_nonogram),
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
            gameTitle = stringResource(R.string.game_title_nonogram),
            variantLabel = uiState.difficulty.shortLabel,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = accent,
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_nonogram),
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

