package com.example.wordguess

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.common.formatGameTime
import com.example.common.formatNewBestCaption
import com.example.common.gameHudInsetsPadding
import com.example.common.ShareResultActionRow
import com.example.common.ShareResultUtils
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberIsLandscapeLayout
import com.example.common.rememberGameBoardThemeColors
import com.example.common.rememberNextDailyGame
import com.example.home.GameDestination
import com.example.ui.theme.ColorblindAlertDark
import com.example.ui.theme.ColorblindAlertLight
import com.example.ui.theme.ColorblindCorrectOrange
import com.example.ui.theme.ColorblindPresentBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

internal val CorrectTileColor = Color(0xFF16A34A)
internal val PresentTileColor = Color(0xFFCA8A04)

internal fun resolveCorrectTileColor(colorblindMode: Boolean): Color =
    if (colorblindMode) ColorblindCorrectOrange else CorrectTileColor

internal fun resolvePresentTileColor(colorblindMode: Boolean): Color =
    if (colorblindMode) ColorblindPresentBlue else PresentTileColor

@Composable
fun WordGuessScreen(
    viewModel: WordGuessViewModel,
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
        if (!AppSettingsStore.hasSeenTutorial(GameDestination.WORD_GUESS)) {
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
    var pendingModeSwitch by remember { mutableStateOf<WordGuessMode?>(null) }
    var showDailyChallengeDialog by remember { mutableStateOf(false) }
    var pendingDailyModeSwitch by remember { mutableStateOf<Boolean?>(null) }
    val showTimer = appSettings.isTimerEnabled(GameDestination.WORD_GUESS)
    val showLeftCounter = appSettings.isLeftCounterEnabled(GameDestination.WORD_GUESS)
    val boardTheme = appSettings.wordGuessTheme
    val boardThemeColors = if (boardTheme != GameBoardTheme.DEFAULT) {
        rememberGameBoardThemeColors(boardTheme, uiState.isOledMode)
    } else {
        null
    }
    val colors = rememberArcadeThemeColors(uiState.isOledMode, boardTheme = boardTheme)
    val themeAccent = boardThemeColors?.solidAccent ?: Color(0xFFE11D48)
    val themeInkAccent = boardThemeColors?.inkAccent ?: Color(0xFFF43F5E)
    val isDark = LocalIsDarkTheme.current
    val isLandscape = rememberIsLandscapeLayout()
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val activeMode = uiState.game.activeMode
    val todayDateKey = DailyChallengeSeeds.currentDailyDateKey()
    val activeDailyDateKey = uiState.dailyChallengeDate ?: todayDateKey
    val todayDailyRecord = dailyRecords[DailyChallengeStore.recordKey(todayDateKey, GameDestination.WORD_GUESS, activeMode.name)]
    val isDailyCompletedToday = todayDailyRecord != null
    val isSharedSingleCompletedToday = !activeMode.isHurdleMode && (
        dailyRecords.containsKey(DailyChallengeStore.recordKey(todayDateKey, GameDestination.WORD_GUESS, WordGuessMode.STANDARD.name)) ||
            dailyRecords.containsKey(DailyChallengeStore.recordKey(todayDateKey, GameDestination.WORD_GUESS, WordGuessMode.HARD.name))
        )
    val activeDailyGroupKey = if (activeMode.isHurdleMode) "HURDLE" else "SINGLE"
    val isDailyRevealedLockout = uiState.revealedDailyGroupsToday.contains(activeDailyGroupKey) && !isDailyCompletedToday
    val isDailyCompletedSharedLockout = isSharedSingleCompletedToday && !isDailyCompletedToday
    val isDailyLockedOutToday = isDailyRevealedLockout || isDailyCompletedSharedLockout
    val onRequestDailyMode: (Boolean) -> Unit = { targetDaily ->
        showDailyChallengeDialog = false
        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
            pendingDailyModeSwitch = targetDaily
        } else {
            viewModel.setDailyChallengeMode(targetDaily)
        }
    }
    val modeLabel = when {
        uiState.game.isHurdleMode -> stringResource(R.string.wg_mode_hurdle_round, uiState.game.hurdleRound, WordGuessEngine.HURDLE_ROUNDS)
        uiState.game.isHardMode -> stringResource(R.string.wg_mode_hard)
        else -> stringResource(R.string.wg_mode_standard)
    }
    val activeGuessDisplay = when {
        uiState.game.isHurdleMode && uiState.game.hurdleRound == WordGuessEngine.HURDLE_ROUNDS -> {
            val prefilled = WordGuessEngine.HURDLE_ROUNDS - 1
            val finaleTotal = WordGuessEngine.MAX_GUESSES - prefilled
            val finaleTry = if (uiState.game.isWon || uiState.game.isLost) {
                (uiState.game.guessesUsed - prefilled).coerceIn(1, finaleTotal)
            } else {
                (uiState.game.currentRowIndex - prefilled + 1).coerceIn(1, finaleTotal)
            }
            stringResource(R.string.wg_try_counter, finaleTry, finaleTotal)
        }
        uiState.game.isWon || uiState.game.isLost || uiState.game.isHurdleRoundCleared ->
            stringResource(R.string.wg_guess_counter, uiState.game.guessesUsed, WordGuessEngine.MAX_GUESSES)
        else ->
            stringResource(R.string.wg_guess_counter, uiState.game.currentRowIndex + 1, WordGuessEngine.MAX_GUESSES)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusable()
            .onPreviewKeyEvent { event ->
                if (uiState.isPaused || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Enter -> {
                        viewModel.onEnterClick()
                        true
                    }
                    Key.Backspace -> {
                        viewModel.onBackspaceClick()
                        true
                    }
                    else -> {
                        val unicode = event.nativeKeyEvent.unicodeChar
                        val ch = unicode.toChar().uppercaseChar()
                        if (ch in 'A'..'Z') {
                            viewModel.onLetterClick(ch)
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
                val onQuickSelectMode: (WordGuessMode) -> Unit = { mode ->
                    if (mode != activeMode) {
                        if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                            pendingModeSwitch = mode
                        } else {
                            viewModel.setMode(mode)
                        }
                    }
                }
                ArcadeGameHUD(
                title = stringResource(R.string.game_title_word_guess),
                leftCounterValue = uiState.game.guessesRemaining,
                leftCounterTag = "wordguess_remaining_counter",
                leftCounterLabel = stringResource(R.string.hud_label_guesses),
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                boardTheme = boardTheme,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame(mode = activeMode, isDailyChallenge = false) },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                isDailyChallenge = uiState.isDailyChallenge,
                isDailyChallengeCompletedToday = isDailyCompletedToday,
                onOpenDailyChallenge = { showDailyChallengeDialog = true },
                landscapeActionsContent = {
                    val isElevatedMode = uiState.game.isHurdleMode || uiState.game.isHardMode
                    ArcadeModeQuickSwitchChip(
                        label = modeLabel,
                        selected = activeMode,
                        options = WordGuessMode.entries,
                        optionLabel = { it.label },
                        onSelect = onQuickSelectMode,
                        isOledMode = uiState.isOledMode,
                        accentColor = themeInkAccent,
                        isHighlighted = isElevatedMode,
                        contentDescriptionLabel = stringResource(R.string.wg_switch_mode_cd, modeLabel),
                        modifier = Modifier.padding(end = 6.dp),
                        testTag = "wordguess_mode_label"
                    )
                    Text(
                        text = activeGuessDisplay,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                },
                subRowLeftContent = { isCondensed ->
                    val isElevatedMode = uiState.game.isHurdleMode || uiState.game.isHardMode
                    val hudNeutralInactive = if (isDark || uiState.isOledMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                    if (isCondensed && uiState.game.isHurdleMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ArcadeModeQuickSwitchChip(
                                label = modeLabel,
                                selected = activeMode,
                                options = WordGuessMode.entries,
                                optionLabel = { it.label },
                                onSelect = onQuickSelectMode,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeInkAccent,
                                isHighlighted = isElevatedMode,
                                contentDescriptionLabel = stringResource(R.string.wg_switch_mode_cd, modeLabel),
                                testTag = "wordguess_mode_label"
                            )
                            HurdleRoundProgressPills(
                                currentRound = uiState.game.hurdleRound,
                                isRoundCleared = uiState.game.isHurdleRoundCleared,
                                isWon = uiState.game.isWon,
                                isLost = uiState.game.isLost,
                                activeAccentColor = Color(0xFFE11D48),
                                inactiveColor = hudNeutralInactive,
                                modifier = Modifier.testTag("wordguess_hurdle_progress")
                            )
                        }
                    } else {
                        ArcadeModeQuickSwitchChip(
                            label = modeLabel,
                            selected = activeMode,
                            options = WordGuessMode.entries,
                            optionLabel = { it.label },
                            onSelect = onQuickSelectMode,
                            isOledMode = uiState.isOledMode,
                            accentColor = themeInkAccent,
                            isHighlighted = isElevatedMode,
                            contentDescriptionLabel = stringResource(R.string.wg_switch_mode_cd, modeLabel),
                            testTag = "wordguess_mode_label"
                        )
                    }
                },
                subRowRightContent = { _ ->
                    Text(
                        text = activeGuessDisplay,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        maxLines = 1,
                        modifier = Modifier.testTag("wordguess_guess_label")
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
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            WordGuessBoard(
                                rows = uiState.game.rows,
                                currentRowIndex = uiState.game.currentRowIndex,
                                shakeRowIndex = uiState.shakeRowIndex,
                                shakeTrigger = uiState.shakeTrigger,
                                revealRowIndex = uiState.revealRowIndex,
                                revealMaxRowIndex = uiState.revealMaxRowIndex,
                                revealTrigger = uiState.revealTrigger,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                boardThemeColors = boardThemeColors
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            WordGuessKeyboard(
                                keyboardStates = uiState.game.keyboardStates,
                                handedness = uiState.handedness,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                compactHeight = true,
                                boardThemeColors = boardThemeColors,
                                canSubmit = uiState.game.currentInput.length == WordGuessEngine.WORD_LENGTH,
                                onLetterClick = viewModel::onLetterClick,
                                onEnterClick = viewModel::onEnterClick,
                                onBackspaceClick = viewModel::onBackspaceClick
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            WordGuessBoard(
                                rows = uiState.game.rows,
                                currentRowIndex = uiState.game.currentRowIndex,
                                shakeRowIndex = uiState.shakeRowIndex,
                                shakeTrigger = uiState.shakeTrigger,
                                revealRowIndex = uiState.revealRowIndex,
                                revealMaxRowIndex = uiState.revealMaxRowIndex,
                                revealTrigger = uiState.revealTrigger,
                                isDark = isDark,
                                isOledMode = uiState.isOledMode,
                                boardThemeColors = boardThemeColors
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        WordGuessKeyboard(
                            keyboardStates = uiState.game.keyboardStates,
                            handedness = uiState.handedness,
                            isDark = isDark,
                            isOledMode = uiState.isOledMode,
                            compactHeight = false,
                            boardThemeColors = boardThemeColors,
                            canSubmit = uiState.game.currentInput.length == WordGuessEngine.WORD_LENGTH,
                            onLetterClick = viewModel::onLetterClick,
                            onEnterClick = viewModel::onEnterClick,
                            onBackspaceClick = viewModel::onBackspaceClick,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                }

                // Floating toast-style feedback pill banner
                var lastFeedbackMessage by remember { mutableStateOf("") }
                val activeFeedbackMessage = uiState.feedbackMessage
                if (activeFeedbackMessage != null) {
                    lastFeedbackMessage = activeFeedbackMessage
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = activeFeedbackMessage != null,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                ) {
                    val message = activeFeedbackMessage ?: lastFeedbackMessage
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("wordguess_feedback_banner")
                    ) {
                        Text(
                            text = message,
                            color = if (isDark) Color(0xFF0F172A) else Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                if (uiState.isPaused && uiState.status == GameStatus.RUNNING) {
                    GamePausedOverlay(
                        gameTitle = stringResource(R.string.game_title_word_guess),
                        subtitle = when {
                            uiState.game.isHurdleMode -> stringResource(
                                R.string.wg_mode_hurdle_paused,
                                uiState.game.hurdleRound,
                                WordGuessEngine.HURDLE_ROUNDS
                            )
                            uiState.game.isHardMode -> stringResource(R.string.tutorial_wg_hard_mode)
                            else -> stringResource(R.string.wg_mode_standard)
                        },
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
            gameLabel = stringResource(R.string.game_title_word_guess),
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (uiState.showVictoryDialog) {
        val guesses = uiState.game.guessesUsed
        val totalGuesses = uiState.totalDailyGuesses
        val attemptNumber = uiState.dailyAttemptNumber
        val isDailyRetry = uiState.isDailyChallenge && attemptNumber > 1
        val displayGuesses = if (isDailyRetry && !uiState.game.isHurdleMode) totalGuesses else guesses
        val guessWord = if (displayGuesses == 1) {
            stringResource(R.string.wg_word_guess_singular)
        } else {
            stringResource(R.string.wg_word_guess_plural)
        }
        val title = if (uiState.game.isHurdleMode) {
            stringResource(R.string.wg_hurdle_victory_title)
        } else {
            WordGuessEngine.winCompliment(displayGuesses)
        }
        val subtitle = if (uiState.game.isHurdleMode) {
            val finalTries = (guesses - (WordGuessEngine.HURDLE_ROUNDS - 1)).coerceIn(1, 2)
            val tryWord = if (finalTries == 1) {
                stringResource(R.string.wg_word_try_singular)
            } else {
                stringResource(R.string.wg_word_try_plural)
            }
            when {
                isDailyRetry && showTimer -> stringResource(
                    R.string.wg_hurdle_victory_retry_timed,
                    attemptNumber,
                    formatGameTime(uiState.timerSeconds),
                    uiState.game.targetWord,
                    finalTries,
                    tryWord
                )
                isDailyRetry -> stringResource(
                    R.string.wg_hurdle_victory_retry_untimed,
                    attemptNumber,
                    uiState.game.targetWord,
                    finalTries,
                    tryWord
                )
                showTimer -> stringResource(
                    R.string.wg_hurdle_victory_timed,
                    formatGameTime(uiState.timerSeconds),
                    uiState.game.targetWord,
                    finalTries,
                    tryWord
                )
                else -> stringResource(
                    R.string.wg_hurdle_victory_untimed,
                    uiState.game.targetWord,
                    finalTries,
                    tryWord
                )
            }
        } else {
            when {
                isDailyRetry && showTimer -> stringResource(
                    R.string.wg_victory_retry_timed,
                    uiState.game.targetWord,
                    totalGuesses,
                    guessWord,
                    attemptNumber,
                    formatGameTime(uiState.timerSeconds)
                )
                isDailyRetry -> stringResource(
                    R.string.wg_victory_retry_untimed,
                    uiState.game.targetWord,
                    totalGuesses,
                    guessWord,
                    attemptNumber
                )
                showTimer -> stringResource(
                    R.string.wg_victory_timed,
                    uiState.game.targetWord,
                    guesses,
                    guessWord,
                    formatGameTime(uiState.timerSeconds)
                )
                else -> stringResource(
                    R.string.wg_victory_untimed,
                    uiState.game.targetWord,
                    guesses,
                    guessWord
                )
            }
        }
        val nextDailyGame = rememberNextDailyGame(excluding = GameDestination.WORD_GUESS)
        ArcadeVictoryDialog(
            title = title,
            subtitle = subtitle,
            isNewBest = uiState.isNewBestTime,
            newBestTimeLabel = formatNewBestCaption(
                showTimer = showTimer,
                timeSeconds = uiState.timerSeconds,
                previousBestSeconds = uiState.previousBestTimeSeconds
            ),
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame(mode = activeMode, isDailyChallenge = false) },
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
                val colorblindMode = LocalColorblindMode.current
                val context = LocalContext.current
                val dailyDateForShare = uiState.dailyChallengeDate.takeIf { uiState.isDailyChallenge }
                val shareText = remember(
                    context,
                    uiState.game,
                    uiState.timerSeconds,
                    showTimer,
                    colorblindMode,
                    dailyDateForShare,
                    totalGuesses,
                    attemptNumber
                ) {
                    ShareResultUtils.buildWordGuessShareText(
                        context = context,
                        game = uiState.game,
                        colorblindMode = colorblindMode,
                        timerSeconds = if (showTimer) uiState.timerSeconds else null,
                        dailyDate = dailyDateForShare,
                        totalGuesses = if (isDailyRetry && !uiState.game.isHurdleMode) totalGuesses else null,
                        attemptNumber = if (isDailyRetry) attemptNumber else 1
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.game.isHurdleMode) {
                        val hurdleWords = uiState.game.hurdleTargetWords.ifEmpty {
                            uiState.game.hurdleSolvedAnswers
                        }
                        WordGuessHurdleWordsRecap(
                            words = hurdleWords,
                            solvedCount = hurdleWords.size,
                            failedRound = null,
                            accentColor = themeInkAccent,
                            isOledMode = uiState.isOledMode
                        )
                    } else {
                        WordGuessDefinitionCard(
                            word = uiState.game.targetWord,
                            accentColor = themeInkAccent,
                            isOledMode = uiState.isOledMode,
                            showHeaderWord = true
                        )
                    }
                    ShareResultActionRow(
                        shareText = shareText,
                        clipboardLabel = stringResource(R.string.wg_share_clipboard_label),
                        shareTag = "wordguess_share_button",
                        copyTag = "wordguess_copy_button",
                        collapsible = true,
                        isOledMode = uiState.isOledMode
                    )
                }
            }
        )
    }

    if (uiState.showLossDialog) {
        val colorblindMode = LocalColorblindMode.current
        val context = LocalContext.current
        val dailyDateForShare = uiState.dailyChallengeDate.takeIf { uiState.isDailyChallenge }
        val totalDailyGuesses = uiState.totalDailyGuesses
        val attemptNumber = uiState.dailyAttemptNumber
        val isDailyRetry = uiState.isDailyChallenge && attemptNumber > 1
        val lossShareText = remember(
            context,
            uiState.game,
            colorblindMode,
            dailyDateForShare,
            totalDailyGuesses,
            attemptNumber
        ) {
            ShareResultUtils.buildWordGuessShareText(
                context = context,
                game = uiState.game,
                colorblindMode = colorblindMode,
                timerSeconds = null,
                dailyDate = dailyDateForShare,
                totalGuesses = if (isDailyRetry && !uiState.game.isHurdleMode) totalDailyGuesses else null,
                attemptNumber = if (isDailyRetry) attemptNumber else 1
            )
        }
        WordGuessLossDialog(
            targetWord = uiState.game.targetWord,
            hurdleRound = if (uiState.game.isHurdleMode) uiState.game.hurdleRound else null,
            solvedWords = uiState.game.hurdleSolvedAnswers,
            hurdleTargetWords = if (uiState.game.isHurdleMode) uiState.game.hurdleTargetWords else emptyList(),
            isOledMode = uiState.isOledMode,
            accentColor = themeInkAccent,
            shareText = lossShareText,
            isDailyChallenge = uiState.isDailyChallenge,
            isAnswerRevealed = uiState.isLossAnswerRevealed,
            totalDailyGuesses = if (uiState.isDailyChallenge && !uiState.game.isHurdleMode) totalDailyGuesses else null,
            dailyAttemptNumber = attemptNumber,
            onRevealAnswer = { viewModel.revealLossAnswer() },
            onRetryDaily = { viewModel.startNewGame(mode = activeMode, isDailyChallenge = true) },
            onPlayAgain = { viewModel.startNewGame(mode = activeMode, isDailyChallenge = false) },
            onBackToHome = {
                viewModel.dismissLossDialog()
                onBackToHome()
            },
            onDismiss = { viewModel.dismissLossDialog() }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            title = stringResource(R.string.wg_settings_title),
            isOledMode = uiState.isOledMode,
            showThemeSection = false,
            showSoundAndHapticsSection = false,
            showFlagHapticsSection = false,
            showAppUpdatesOption = false,
            isTimerEnabled = showTimer,
            onToggleTimer = { AppSettingsStore.setTimerEnabled(context, GameDestination.WORD_GUESS, it) },
            isLeftCounterEnabled = showLeftCounter,
            onToggleLeftCounter = {
                AppSettingsStore.setLeftCounterEnabled(context, GameDestination.WORD_GUESS, it)
            },
            leftCounterSettingTitle = stringResource(R.string.wg_show_counter_title),
            boardTheme = boardTheme,
            onSelectBoardTheme = { theme ->
                AppSettingsStore.setGameBoardTheme(context, GameDestination.WORD_GUESS, theme)
            },
            colorblindMode = appSettings.colorblindMode,
            onToggleColorblindMode = { enabled ->
                AppSettingsStore.setColorblindMode(context, enabled)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.wg_game_mode_title),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = colors.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WordGuessMode.entries.forEach { mode ->
                                ArcadePillButton(
                                    label = mode.label,
                                    selected = activeMode == mode,
                                    isOledMode = uiState.isOledMode,
                                    accentColor = themeAccent,
                                    onClick = {
                                        if (mode != activeMode) {
                                            if (uiState.status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                                                pendingModeSwitch = mode
                                            } else {
                                                viewModel.setMode(mode)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "wordguess_mode_${mode.name.lowercase()}"
                                )
                            }
                        }
                        Text(
                            text = when (activeMode) {
                                WordGuessMode.STANDARD -> stringResource(R.string.wg_mode_standard_desc)
                                WordGuessMode.HARD -> stringResource(R.string.wg_mode_hard_desc)
                                WordGuessMode.HURDLE -> stringResource(R.string.wg_mode_hurdle_desc)
                            },
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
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
                                accentColor = themeAccent,
                                onClick = { viewModel.setHandedness(Handedness.LEFT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "wordguess_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = stringResource(Handedness.RIGHT_HANDED.labelRes),
                                selected = uiState.handedness == Handedness.RIGHT_HANDED,
                                isOledMode = uiState.isOledMode,
                                accentColor = themeAccent,
                                onClick = { viewModel.setHandedness(Handedness.RIGHT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "wordguess_right_handed_pill"
                            )
                        }
                    }
                }
            }
        )
    }

    if (uiState.showStatsDialog) {
        WordGuessStatsDialog(
            stats = uiState.statsByMode,
            activeMode = activeMode,
            highlightedGuess = if (uiState.game.isWon) uiState.game.guessesUsed else null,
            isOledMode = uiState.isOledMode,
            onReset = { mode -> viewModel.resetStats(mode) },
            onDismiss = { viewModel.showStatsDialog(false) }
        )
    }

    if (showTutorialDialog) {
        GameTutorialDialog(
            game = GameDestination.WORD_GUESS,
            isOledMode = uiState.isOledMode,
            onDismiss = {
                showTutorialDialog = false
                AppSettingsStore.markTutorialSeen(context, GameDestination.WORD_GUESS)
            }
        )
    }

    ModeSwitchConfirmationDialog(
        pendingTarget = pendingModeSwitch,
        gameTitle = stringResource(R.string.game_title_word_guess),
        isOledMode = uiState.isOledMode,
        labelFor = { it.label },
        onConfirmSwitch = { target ->
            viewModel.showSettingsDialog(false)
            viewModel.setMode(target)
        },
        onDismiss = { pendingModeSwitch = null }
    )

    if (showDailyChallengeDialog) {
        DailyChallengeDialog(
            gameTitle = stringResource(R.string.game_title_word_guess),
            variantLabel = activeMode.label,
            dateKey = activeDailyDateKey,
            isDailyModeActive = uiState.isDailyChallenge,
            todayRecord = todayDailyRecord,
            isOledMode = uiState.isOledMode,
            accentColor = themeAccent,
            isDailyLockedOutToday = isDailyLockedOutToday,
            lockedOutMessage = stringResource(
                if (isDailyRevealedLockout) R.string.wg_daily_revealed_locked_message
                else R.string.wg_daily_completed_shared_word_message
            ),
            onPlayDaily = { onRequestDailyMode(true) },
            onPlayRandom = { onRequestDailyMode(false) },
            onDismiss = { showDailyChallengeDialog = false }
        )
    }

    pendingDailyModeSwitch?.let { targetDaily ->
        RestartConfirmationDialog(
            gameTitle = stringResource(R.string.game_title_word_guess),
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

@Composable
private fun HurdleRoundProgressPills(
    currentRound: Int,
    isRoundCleared: Boolean,
    isWon: Boolean,
    isLost: Boolean,
    activeAccentColor: Color = Color(0xFFE11D48),
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val colorblindMode = LocalColorblindMode.current
    val isDark = LocalIsDarkTheme.current
    val correctColor = resolveCorrectTileColor(colorblindMode)
    val lostColor = if (colorblindMode) {
        if (isDark) ColorblindAlertDark else ColorblindAlertLight
    } else {
        Color(0xFFEF4444)
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (round in 1..WordGuessEngine.HURDLE_ROUNDS) {
            val isCleared = round < currentRound || (round == currentRound && (isRoundCleared || isWon))
            val isCurrentLost = round == currentRound && isLost
            val pillColor = when {
                isCleared -> correctColor
                isCurrentLost -> lostColor
                round == currentRound -> activeAccentColor
                else -> inactiveColor
            }
            val pillHeight = when {
                colorblindMode && isCleared -> 8.dp
                colorblindMode && isCurrentLost -> 4.dp
                else -> 6.dp
            }
            Box(
                modifier = Modifier
                    .size(width = 14.dp, height = pillHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pillColor)
                    .then(
                        if (colorblindMode && round == currentRound && !isCleared && !isCurrentLost) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

