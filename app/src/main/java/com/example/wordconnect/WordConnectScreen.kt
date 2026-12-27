package com.example.wordconnect

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

internal val WordConnectAccent = Color(0xFF0284C7)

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
    var definitionWords by remember { mutableStateOf<List<String>?>(null) }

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
    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    var pendingDifficultySwitch by remember { mutableStateOf<WordConnectDifficulty?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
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
    val isLandscape = rememberIsLandscapeLayout()
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[
        DailyChallengeStore.recordKey(todayDateKey, GameDestination.WORD_CONNECT, uiState.difficulty.name)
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

    var activeDraggedWord by remember { mutableStateOf("") }
    val puzzle = uiState.game.puzzle
    val puzzleMetaLabel = when {
        uiState.isDailyChallenge && uiState.difficulty == WordConnectDifficulty.RANDOM ->
            stringResource(R.string.wc_puzzle_meta_daily_random, puzzle.wheelLetters.size)
        uiState.isDailyChallenge ->
            stringResource(R.string.wc_puzzle_meta_daily, DailyChallengeSeeds.formatShortDailyDate(activeDailyDateKey))
        uiState.difficulty == WordConnectDifficulty.RANDOM ->
            stringResource(R.string.wc_puzzle_meta_random, puzzle.wheelLetters.size, puzzle.puzzleNumber)
        else ->
            stringResource(R.string.wc_puzzle_meta, puzzle.puzzleNumber)
    }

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
                val onQuickSelectDifficulty: (WordConnectDifficulty) -> Unit = { diff ->
                    if (diff != uiState.difficulty) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingDifficultySwitch = diff
                        } else {
                            viewModel.setDifficulty(diff)
                        }
                    }
                }
                ArcadeGameHUD(
                title = stringResource(R.string.game_title_word_connect),
                leftCounterValue = uiState.game.wordsRemaining,
                leftCounterTag = "wordconnect_remaining_counter",
                leftCounterLabel = stringResource(R.string.hud_label_words),
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                boardTheme = boardTheme,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.loadCurrentPuzzle(uiState.difficulty, isDailyChallenge = false) },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                isDailyChallenge = uiState.isDailyChallenge,
                isDailyChallengeCompletedToday = isDailyCompletedToday,
                onOpenDailyChallenge = { showDailyChallengeDialog = true },
                landscapeActionsContent = {
                    ArcadeModeQuickSwitchChip(
                        label = uiState.difficulty.label,
                        selected = uiState.difficulty,
                        options = WordConnectDifficulty.entries,
                        optionLabel = { it.label },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = themeAccent,
                        contentDescriptionLabel = stringResource(R.string.wc_switch_diff_cd, uiState.difficulty.label),
                        modifier = Modifier.padding(end = 6.dp),
                        testTag = "wordconnect_difficulty_label"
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
                    ArcadeModeQuickSwitchChip(
                        label = uiState.difficulty.label,
                        selected = uiState.difficulty,
                        options = WordConnectDifficulty.entries,
                        optionLabel = { it.label },
                        onSelect = onQuickSelectDifficulty,
                        isOledMode = uiState.isOledMode,
                        accentColor = themeAccent,
                        contentDescriptionLabel = stringResource(R.string.wc_switch_diff_cd, uiState.difficulty.label),
                        testTag = "wordconnect_difficulty_label"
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
                                foundWords = uiState.game.foundWords,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent,
                                boardThemeColors = boardThemeColors,
                                onSolvedWordsTapped = { words -> definitionWords = words }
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
                                foundWords = uiState.game.foundWords,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent,
                                boardThemeColors = boardThemeColors,
                                onSolvedWordsTapped = { words -> definitionWords = words }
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
                            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
                        )
                    }
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = stringResource(R.string.game_title_word_connect),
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
            gameLabel = stringResource(R.string.game_title_word_connect),
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (uiState.showVictoryDialog) {
        val wordCount = uiState.game.puzzle.targetWords.size
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.WORD_CONNECT)
        val victoryTitle = when {
            uiState.isDailyChallenge ->
                stringResource(R.string.wc_victory_title_daily, DailyChallengeSeeds.formatShortDailyDate(activeDailyDateKey))
            uiState.difficulty == WordConnectDifficulty.RANDOM ->
                stringResource(R.string.wc_victory_title_random, puzzle.wheelLetters.size, puzzle.puzzleNumber)
            else ->
                stringResource(R.string.wc_victory_title, puzzle.puzzleNumber)
        }
        val wcGameTitle = stringResource(R.string.game_title_word_connect)
        val wcModeLabel = uiState.difficulty.label
        ArcadeVictoryDialog(
            title = victoryTitle,
            subtitle = if (showTimer) {
                stringResource(R.string.wc_victory_timed, wordCount, formatGameTime(uiState.timerSeconds))
            } else {
                stringResource(R.string.wc_victory_untimed, wordCount)
            },
            isNewBest = uiState.isNewBestTime,
            newBestTimeLabel = formatNewBestCaption(
                showTimer = showTimer,
                timeSeconds = uiState.timerSeconds,
                previousBestSeconds = uiState.previousBestTimeSeconds
            ),
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.loadCurrentPuzzle(uiState.difficulty, isDailyChallenge = false) },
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
            detailContent = if (uiState.isDailyChallenge) {
                {
                    val shareText = remember(context, wcGameTitle, wcModeLabel, activeDailyDateKey, uiState.timerSeconds, wordCount) {
                        ShareResultUtils.buildDailyChallengeShareText(
                            context = context,
                            gameTitle = wcGameTitle,
                            modeLabel = wcModeLabel,
                            dailyDate = activeDailyDateKey,
                            timerSeconds = uiState.timerSeconds,
                            statDetail = "$wordCount words"
                        )
                    }
                    ShareResultActionRow(
                        shareText = shareText,
                        clipboardLabel = stringResource(R.string.daily_challenge_clipboard_label, wcGameTitle),
                        shareTag = "wordconnect_daily_share_button",
                        copyTag = "wordconnect_daily_copy_button"
                    )
                }
            } else {
                null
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

    definitionWords?.let { words ->
        WordDefinitionDialog(
            words = words,
            isOledMode = uiState.isOledMode,
            accentColor = themeAccent,
            onDismiss = { definitionWords = null }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            title = stringResource(R.string.wc_settings_title),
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
            leftCounterSettingTitle = stringResource(R.string.wc_show_counter_title),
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
                            text = stringResource(R.string.wc_wheel_difficulty_title),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.wc_wheel_difficulty_desc),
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
                                    onClick = {
                                        if (diff != uiState.difficulty) {
                                            if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                                pendingDifficultySwitch = diff
                                            } else {
                                                viewModel.setDifficulty(diff)
                                            }
                                        }
                                    },
                                    testTag = "wordconnect_diff_${diff.name.lowercase()}"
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_layout_handedness),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.wc_handedness_desc),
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

                    SettingsOptionDivider()

                    SettingsSwitchRow(
                        title = stringResource(R.string.wc_unlimited_hints_title),
                        subtitle = stringResource(R.string.wc_unlimited_hints_desc),
                        checked = uiState.game.unlimitedHints,
                        onCheckedChange = { enabled -> viewModel.setUnlimitedHints(enabled) },
                        titleColor = colors.primaryText,
                        subTextColor = colors.secondaryText,
                        switchTestTag = "wordconnect_unlimited_hints_switch"
                    )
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

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingDifficultySwitch,
        gameTitle = stringResource(R.string.game_title_word_connect),
        isOledMode = uiState.isOledMode,
        labelFor = { it.label },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setDifficulty(target)
        },
        onDismiss = { pendingDifficultySwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_word_connect),
            variantLabel = uiState.difficulty.label,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = themeAccent,
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_word_connect),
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

