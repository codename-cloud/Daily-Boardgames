package com.example.wordguess

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.common.gameHudInsetsPadding
import com.example.common.rememberArcadeThemeColors
import com.example.common.rememberGameBoardThemeColors
import com.example.home.GameDestination
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

private val CorrectTileColor = Color(0xFF16A34A)
private val PresentTileColor = Color(0xFFCA8A04)

@Composable
fun WordGuessScreen(
    viewModel: WordGuessViewModel,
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
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val safeAreaInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val activeMode = uiState.game.activeMode
    val modeLabel = when {
        uiState.game.isHurdleMode -> "Hurdle ${uiState.game.hurdleRound}/${WordGuessEngine.HURDLE_ROUNDS}"
        uiState.game.isHardMode -> "5 Letters • Hard Mode"
        else -> "5 Letters • Standard"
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
            "Try $finaleTry/$finaleTotal"
        }
        uiState.game.isWon || uiState.game.isLost || uiState.game.isHurdleRoundCleared ->
            "Guess ${uiState.game.guessesUsed}/${WordGuessEngine.MAX_GUESSES}"
        else ->
            "Guess ${uiState.game.currentRowIndex + 1}/${WordGuessEngine.MAX_GUESSES}"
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
                ArcadeGameHUD(
                title = "Word Guess",
                leftCounterValue = uiState.game.guessesRemaining,
                leftCounterTag = "wordguess_remaining_counter",
                leftCounterLabel = "GUESSES",
                timerSeconds = uiState.timerSeconds,
                status = uiState.status,
                isOledMode = uiState.isOledMode,
                isPaused = uiState.isPaused,
                showTimer = showTimer,
                showLeftCounter = showLeftCounter,
                boardTheme = boardTheme,
                onTogglePause = { viewModel.togglePause() },
                onBackClick = onBackToHome,
                onResetClick = { viewModel.startNewGame() },
                onOpenSettings = { viewModel.showSettingsDialog(true) },
                onOpenStats = { viewModel.showStatsDialog(true) },
                landscapeActionsContent = {
                    val hudModeColor = if (uiState.game.isHurdleMode || uiState.game.isHardMode) {
                        Color(0xFFF43F5E)
                    } else {
                        colors.secondaryText
                    }
                    Text(
                        text = when {
                            uiState.game.isHurdleMode -> "Hurdle ${uiState.game.hurdleRound}/5"
                            uiState.game.isHardMode -> "Hard"
                            else -> "Standard"
                        },
                        color = hudModeColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 6.dp)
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
                    val modeColor = if (uiState.game.isHurdleMode || uiState.game.isHardMode) {
                        Color(0xFFF43F5E)
                    } else {
                        colors.secondaryText
                    }
                    val hudNeutralInactive = if (isDark || uiState.isOledMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                    if (isCondensed && uiState.game.isHurdleMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = modeLabel,
                                color = modeColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("wordguess_mode_label")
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
                        Text(
                            text = modeLabel,
                            color = modeColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("wordguess_mode_label")
                        )
                    }
                },
                subRowCenterContent = if (uiState.game.isHurdleMode) {
                    {
                        val hudNeutralInactive = if (isDark || uiState.isOledMode) Color(0xFF334155) else Color(0xFFE2E8F0)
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
                    null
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
                        gameTitle = "Word Guess",
                        subtitle = when {
                            uiState.game.isHurdleMode -> "Hurdle • Round ${uiState.game.hurdleRound}/${WordGuessEngine.HURDLE_ROUNDS}"
                            uiState.game.isHardMode -> "Hard Mode"
                            else -> "Standard"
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
            gameLabel = "Word Guess",
            onDismiss = {
                viewModel.showDailyStreakDialog(false)
            }
        )
    } else if (uiState.showVictoryDialog) {
        val guesses = uiState.game.guessesUsed
        val guessWord = if (guesses == 1) "guess" else "guesses"
        val title = if (uiState.game.isHurdleMode) {
            "Hurdle Cleared!"
        } else {
            WordGuessEngine.winCompliment(guesses)
        }
        val subtitle = if (uiState.game.isHurdleMode) {
            val finalTries = (guesses - (WordGuessEngine.HURDLE_ROUNDS - 1)).coerceIn(1, 2)
            val tryWord = if (finalTries == 1) "try" else "tries"
            if (showTimer) {
                "All 5 words solved in ${uiState.timerSeconds}s! Cracked ${uiState.game.targetWord} on Round 5 ($finalTries $tryWord)."
            } else {
                "All 5 words solved! Cracked ${uiState.game.targetWord} on Round 5 ($finalTries $tryWord)."
            }
        } else {
            if (showTimer) {
                "You solved ${uiState.game.targetWord} in $guesses $guessWord (${uiState.timerSeconds}s)."
            } else {
                "You solved ${uiState.game.targetWord} in $guesses $guessWord."
            }
        }
        ArcadeVictoryDialog(
            title = title,
            subtitle = subtitle,
            isNewBest = showTimer && uiState.isNewBestTime,
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame() },
            onBackToHome = {
                viewModel.dismissVictoryDialog()
                onBackToHome()
            },
            onDismiss = { viewModel.dismissVictoryDialog() }
        )
    }

    if (uiState.showLossDialog) {
        WordGuessLossDialog(
            targetWord = uiState.game.targetWord,
            hurdleRound = if (uiState.game.isHurdleMode) uiState.game.hurdleRound else null,
            solvedWords = uiState.game.hurdleSolvedAnswers,
            isOledMode = uiState.isOledMode,
            onPlayAgain = { viewModel.startNewGame() },
            onBackToHome = {
                viewModel.dismissLossDialog()
                onBackToHome()
            },
            onDismiss = { viewModel.dismissLossDialog() }
        )
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            title = "Word Guess Settings",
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
            leftCounterSettingTitle = "Show Guesses Counter",
            boardTheme = boardTheme,
            onSelectBoardTheme = { theme ->
                AppSettingsStore.setGameBoardTheme(context, GameDestination.WORD_GUESS, theme)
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
                            text = "Game Mode",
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
                                    onClick = { viewModel.setMode(mode) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "wordguess_mode_${mode.name.lowercase()}"
                                )
                            }
                        }
                        Text(
                            text = when (activeMode) {
                                WordGuessMode.STANDARD -> "Classic 5-letter word with up to 6 guesses."
                                WordGuessMode.HARD -> "Must reuse revealed green and yellow hints in later guesses."
                                WordGuessMode.HURDLE -> "5-round gauntlet: solved words carry over to open the next round, leaving 2 tries on Round 5."
                            },
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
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
                                accentColor = themeAccent,
                                onClick = { viewModel.setHandedness(Handedness.LEFT_HANDED) },
                                modifier = Modifier.weight(1f),
                                testTag = "wordguess_left_handed_pill"
                            )
                            ArcadePillButton(
                                label = Handedness.RIGHT_HANDED.label,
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
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (round in 1..WordGuessEngine.HURDLE_ROUNDS) {
            val pillColor = when {
                round < currentRound -> CorrectTileColor
                round == currentRound && (isRoundCleared || isWon) -> CorrectTileColor
                round == currentRound && isLost -> Color(0xFFEF4444)
                round == currentRound -> activeAccentColor
                else -> inactiveColor
            }
            Box(
                modifier = Modifier
                    .size(width = 14.dp, height = 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pillColor)
            )
        }
    }
}

@Composable
private fun WordGuessBoard(
    rows: List<WordGuessRow>,
    currentRowIndex: Int,
    shakeRowIndex: Int,
    shakeTrigger: Int,
    revealRowIndex: Int,
    revealMaxRowIndex: Int,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val gap = 6.dp
        val maxTileW = (maxWidth - gap * 4) / WordGuessEngine.WORD_LENGTH
        val maxTileH = (maxHeight - gap * 5) / WordGuessEngine.MAX_GUESSES
        val tileSize = minOf(maxTileW, maxTileH).coerceIn(32.dp, 64.dp)

        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.testTag("wordguess_board")
        ) {
            rows.forEachIndexed { r, row ->
                WordGuessRowView(
                    rowIndex = r,
                    row = row,
                    isActiveRow = r == currentRowIndex,
                    tileSize = tileSize,
                    gap = gap,
                    isShaking = r == shakeRowIndex && shakeTrigger > 0,
                    shakeTrigger = shakeTrigger,
                    isRevealing = (r == revealRowIndex || r <= revealMaxRowIndex) && revealTrigger > 0,
                    revealTrigger = revealTrigger,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors
                )
            }
        }
    }
}

@Composable
private fun WordGuessRowView(
    rowIndex: Int,
    row: WordGuessRow,
    isActiveRow: Boolean,
    tileSize: Dp,
    gap: Dp,
    isShaking: Boolean,
    shakeTrigger: Int,
    isRevealing: Boolean,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger, isShaking) {
        if (isShaking) {
            val offsets = listOf(-12f, 12f, -10f, 10f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, tween(durationMillis = 38))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    Row(
        modifier = Modifier
            .graphicsLayer { translationX = shakeOffset.value }
            .testTag("wordguess_row_$rowIndex"),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        row.tiles.forEachIndexed { c, tile ->
            WordGuessTileView(
                rowIndex = rowIndex,
                colIndex = c,
                tile = tile,
                isActiveRow = isActiveRow,
                tileSize = tileSize,
                isRevealing = isRevealing,
                revealTrigger = revealTrigger,
                isDark = isDark,
                isOledMode = isOledMode,
                boardThemeColors = boardThemeColors
            )
        }
    }
}

@Composable
private fun WordGuessTileView(
    rowIndex: Int,
    colIndex: Int,
    tile: WordGuessTile,
    isActiveRow: Boolean,
    tileSize: Dp,
    isRevealing: Boolean,
    revealTrigger: Int,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null
) {
    val density = LocalDensity.current.density
    val flipRotation = remember { Animatable(0f) }
    var flippedToBack by remember(rowIndex, colIndex) { mutableStateOf(true) }

    LaunchedEffect(revealTrigger, isRevealing) {
        if (isRevealing) {
            flippedToBack = false
            flipRotation.snapTo(0f)
            delay(colIndex * 90L)
            flipRotation.animateTo(
                targetValue = 90f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            flippedToBack = true
            flipRotation.snapTo(-90f)
            flipRotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
        } else {
            flippedToBack = true
            flipRotation.snapTo(0f)
        }
    }

    val popScale by animateFloatAsState(
        targetValue = if (isActiveRow && tile.letter != null) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "tile_pop_${rowIndex}_$colIndex"
    )

    val effectiveEval = if (flippedToBack) tile.evaluation else LetterEvaluation.TYPED
    val effectiveOled = isDark && isOledMode

    val absentBg = when {
        boardThemeColors != null && effectiveOled -> boardThemeColors.surfaceAltBackground
        boardThemeColors != null && isDark -> boardThemeColors.coveredCellBackground
        boardThemeColors != null -> boardThemeColors.majorBorderColor
        effectiveOled -> Color(0xFF1F242D)
        isDark -> Color(0xFF334155)
        else -> Color(0xFF64748B)
    }

    val emptyBg = when {
        boardThemeColors != null -> boardThemeColors.surfaceBackground
        effectiveOled -> Color(0xFF0A0A0A)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }

    val bg = when (effectiveEval) {
        LetterEvaluation.CORRECT -> CorrectTileColor
        LetterEvaluation.PRESENT -> PresentTileColor
        LetterEvaluation.ABSENT -> absentBg
        LetterEvaluation.TYPED, LetterEvaluation.EMPTY -> emptyBg
    }

    val borderColor = when (effectiveEval) {
        LetterEvaluation.CORRECT -> CorrectTileColor
        LetterEvaluation.PRESENT -> PresentTileColor
        LetterEvaluation.ABSENT -> when {
            boardThemeColors != null && effectiveOled -> boardThemeColors.borderColor
            effectiveOled -> Color(0xFF334155)
            else -> absentBg
        }
        LetterEvaluation.TYPED -> boardThemeColors?.majorBorderColor
            ?: if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
        LetterEvaluation.EMPTY -> boardThemeColors?.borderColor ?: when {
            isDark -> Color(0xFF334155)
            else -> Color(0xFFCBD5E1)
        }
    }

    val textColor = when (effectiveEval) {
        LetterEvaluation.CORRECT,
        LetterEvaluation.PRESENT,
        LetterEvaluation.ABSENT -> Color.White
        LetterEvaluation.TYPED, LetterEvaluation.EMPTY ->
            if (isDark) Color.White else Color(0xFF0F172A)
    }

    val fontSize = (tileSize.value * 0.52f).coerceIn(16f, 30f).sp

    Box(
        modifier = Modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
                rotationX = flipRotation.value
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (effectiveEval == LetterEvaluation.TYPED) 2.dp else 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .testTag("wordguess_tile_${rowIndex}_${colIndex}"),
        contentAlignment = Alignment.Center
    ) {
        if (tile.letter != null) {
            Text(
                text = tile.letter.toString(),
                color = textColor,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WordGuessKeyboard(
    keyboardStates: Map<Char, LetterEvaluation>,
    handedness: Handedness,
    isDark: Boolean,
    isOledMode: Boolean,
    compactHeight: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onLetterClick: (Char) -> Unit,
    onEnterClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyHeight = if (compactHeight) 44.dp else 60.dp
    val rowGap = if (compactHeight) 6.dp else 8.dp
    val keyGap = if (compactHeight) 4.dp else 5.dp

    val row1 = "QWERTYUIOP"
    val row2 = "ASDFGHJKL"
    val row3 = "ZXCVBNM"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("wordguess_keyboard"),
        verticalArrangement = Arrangement.spacedBy(rowGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            row1.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            row2.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            val enterKey: @Composable () -> Unit = {
                ActionKey(
                    label = "ENTER",
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    isAccent = true,
                    boardThemeColors = boardThemeColors,
                    onClick = onEnterClick,
                    testTag = "wordguess_key_enter",
                    modifier = Modifier.weight(1.55f)
                ) {
                    Text(
                        text = "ENTER",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compactHeight) 11.sp else 12.5.sp,
                        maxLines = 1
                    )
                }
            }

            val backspaceKey: @Composable () -> Unit = {
                ActionKey(
                    label = "Backspace",
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    isAccent = false,
                    boardThemeColors = boardThemeColors,
                    onClick = onBackspaceClick,
                    testTag = "wordguess_key_backspace",
                    modifier = Modifier.weight(1.55f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = if (isDark) Color.White else Color(0xFF0F172A),
                        modifier = Modifier.size(if (compactHeight) 19.dp else 22.dp)
                    )
                }
            }

            if (handedness == Handedness.LEFT_HANDED) {
                enterKey()
            } else {
                backspaceKey()
            }

            row3.forEach { ch ->
                LetterKey(
                    letter = ch,
                    evaluation = keyboardStates[ch],
                    height = keyHeight,
                    isDark = isDark,
                    isOledMode = isOledMode,
                    boardThemeColors = boardThemeColors,
                    onClick = { onLetterClick(ch) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (handedness == Handedness.LEFT_HANDED) {
                backspaceKey()
            } else {
                enterKey()
            }
        }
    }
}

@Composable
private fun LetterKey(
    letter: Char,
    evaluation: LetterEvaluation?,
    height: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveOled = isDark && isOledMode
    val defaultBg = when {
        boardThemeColors != null -> boardThemeColors.coveredCellBackground
        effectiveOled -> Color(0xFF272B36)
        isDark -> Color(0xFF475569)
        else -> Color(0xFFCBD5E1)
    }
    val absentBg = when {
        boardThemeColors != null && (isDark || effectiveOled) -> boardThemeColors.surfaceBackground
        boardThemeColors != null -> boardThemeColors.majorBorderColor
        effectiveOled -> Color(0xFF13161C)
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFF64748B)
    }

    val bg = when (evaluation) {
        LetterEvaluation.CORRECT -> CorrectTileColor
        LetterEvaluation.PRESENT -> PresentTileColor
        LetterEvaluation.ABSENT -> absentBg
        else -> defaultBg
    }

    val textColor = when (evaluation) {
        LetterEvaluation.CORRECT,
        LetterEvaluation.PRESENT,
        LetterEvaluation.ABSENT -> Color.White
        else -> if (isDark) Color.White else Color(0xFF0F172A)
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(
                role = Role.Button,
                onClickLabel = "Letter $letter",
                onClick = onClick
            )
            .testTag("wordguess_key_${letter.lowercaseChar()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            color = textColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (height < 48.dp) 15.sp else 18.sp
        )
    }
}

@Composable
private fun ActionKey(
    label: String,
    height: Dp,
    isDark: Boolean,
    isOledMode: Boolean,
    isAccent: Boolean,
    boardThemeColors: ResolvedBoardThemeColors? = null,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val effectiveOled = isDark && isOledMode
    val bg = when {
        isAccent -> boardThemeColors?.solidAccent ?: Color(0xFFE11D48)
        boardThemeColors != null -> boardThemeColors.coveredCellBackground
        effectiveOled -> Color(0xFF272B36)
        isDark -> Color(0xFF475569)
        else -> Color(0xFFCBD5E1)
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun WordGuessLossDialog(
    targetWord: String,
    hurdleRound: Int?,
    solvedWords: List<String>,
    isOledMode: Boolean,
    onPlayAgain: () -> Unit,
    onBackToHome: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = if (hurdleRound != null) {
                    "Hurdle Failed (Round $hurdleRound/${WordGuessEngine.HURDLE_ROUNDS})"
                } else {
                    "Out of Guesses"
                },
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wordguess_loss_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "The mystery word was:",
                    fontSize = 14.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    targetWord.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CorrectTileColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.toString(),
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
                if (solvedWords.isNotEmpty()) {
                    Text(
                        text = "Solved: ${solvedWords.joinToString(" → ")}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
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
                    onClick = onBackToHome,
                    modifier = Modifier.testTag("loss_home_button")
                ) {
                    Text("Games")
                }
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.testTag("loss_play_again_button")
                ) {
                    Text("Play Again")
                }
            }
        },
        dismissButton = null
    )
}

@Composable
private fun WordGuessStatsDialog(
    stats: Map<WordGuessMode, WordGuessStats>,
    activeMode: WordGuessMode,
    highlightedGuess: Int?,
    isOledMode: Boolean,
    onReset: (WordGuessMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val effectiveOled = LocalIsDarkTheme.current && isOledMode
    var selectedTab by remember(activeMode) { mutableStateOf(activeMode) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val current = stats[selectedTab] ?: WordGuessStats()
    val maxDist = (current.guessDistribution.maxOrNull() ?: 0).coerceAtLeast(1)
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
                text = "Word Guess Statistics",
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
                    .testTag("wordguess_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(
                    selectedTabIndex = WordGuessMode.entries.indexOf(selectedTab).coerceAtLeast(0),
                    containerColor = Color.Transparent
                ) {
                    WordGuessMode.entries.forEach { mode ->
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStatBox("Played", current.played.toString(), colors.primaryText, colors.secondaryText)
                    SummaryStatBox("Win %", "${current.winPercentage}%", colors.primaryText, colors.secondaryText)
                    SummaryStatBox("Streak", current.currentStreak.toString(), colors.primaryText, colors.secondaryText)
                    SummaryStatBox("Best", current.maxStreak.toString(), colors.primaryText, colors.secondaryText)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Guess Distribution",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.primaryText
                        )
                        current.guessDistribution.forEachIndexed { idx, count ->
                            val guessNum = idx + 1
                            val isHighlighted = selectedTab == activeMode && highlightedGuess == guessNum
                            val barFraction = if (count == 0) 0.08f else (count.toFloat() / maxDist.toFloat()).coerceIn(0.12f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = guessNum.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = colors.primaryText,
                                    modifier = Modifier.width(14.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isHighlighted) CorrectTileColor
                                                else if (count > 0) Color(0xFF64748B)
                                                else colors.pillInactiveBg
                                            )
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (count > 0 || isHighlighted) Color.White else colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = cardContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Best Time",
                            fontSize = 14.sp,
                            color = colors.secondaryText
                        )
                        Text(
                            text = current.bestTimeSeconds?.let { "${it}s" } ?: "—",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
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
private fun SummaryStatBox(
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
