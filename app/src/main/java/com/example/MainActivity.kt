package com.example

import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cards.LocalCourtCardStyle
import com.example.cards.LocalFourColorDeck
import com.example.common.AppSettingsStore
import com.example.common.AppShortcutHelper
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.DailySweepDeepLinks
import com.example.common.GameBoardTheme
import com.example.common.GameStatus
import com.example.common.HomeDialogTarget
import com.example.common.LocalContainerIsLandscape
import com.example.common.SoundManager
import com.example.freecell.FreeCellScreen
import com.example.freecell.FreeCellViewModel
import com.example.home.GameDestination
import com.example.home.GameMenuEntry
import com.example.home.GameOverviewStats
import com.example.home.SplashIntroOverlay
import com.example.home.StartScreen
import com.example.minesweeper.ui.MinesweeperScreen
import com.example.minesweeper.viewmodel.MinesweeperViewModel
import com.example.nonogram.NonogramScreen
import com.example.nonogram.NonogramViewModel
import com.example.solitaire.SolitaireScreen
import com.example.solitaire.SolitaireViewModel
import com.example.spider.SpiderScreen
import com.example.spider.SpiderViewModel
import com.example.sudoku.SudokuScreen
import com.example.sudoku.SudokuViewModel
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.MyApplicationTheme
import com.example.wordconnect.WordConnectScreen
import com.example.wordconnect.WordConnectViewModel
import com.example.wordguess.WordGuessScreen
import com.example.wordguess.WordGuessViewModel

class MainActivity : ComponentActivity() {
    private val minesweeperViewModel: MinesweeperViewModel by viewModels()
    private val solitaireViewModel: SolitaireViewModel by viewModels()
    private val freeCellViewModel: FreeCellViewModel by viewModels()
    private val spiderViewModel: SpiderViewModel by viewModels()
    private val sudokuViewModel: SudokuViewModel by viewModels()
    private val wordGuessViewModel: WordGuessViewModel by viewModels()
    private val wordConnectViewModel: WordConnectViewModel by viewModels()
    private val nonogramViewModel: NonogramViewModel by viewModels()

    private var pendingDeepLinkGame = mutableStateOf<GameDestination?>(null)
    private var pendingHomeDialog = mutableStateOf<HomeDialogTarget?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DailySweepDeepLinks.parseDestination(intent)?.let { dest ->
            pendingDeepLinkGame.value = dest
        }
        DailySweepDeepLinks.parseHomeDialog(intent)?.let { dialog ->
            pendingHomeDialog.value = dialog
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettingsStore.init(applicationContext)
        DailyChallengeStore.init(applicationContext)
        AppShortcutHelper.updateDynamicShortcuts(applicationContext)
        if (savedInstanceState == null) {
            pendingDeepLinkGame.value = DailySweepDeepLinks.parseDestination(intent)
            pendingHomeDialog.value = DailySweepDeepLinks.parseHomeDialog(intent)
        }
        enableEdgeToEdge()
        setContent {
            val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveIsDark = appSettings.resolveIsDark(systemDark)

            val isWindowFocused = LocalWindowInfo.current.isWindowFocused
            val initialDeepLink = pendingDeepLinkGame.value
            val initialHomeDialog = pendingHomeDialog.value
            var activeGame by rememberSaveable { mutableStateOf<GameDestination?>(initialDeepLink) }
            var showSplash by rememberSaveable { mutableStateOf(initialDeepLink == null && initialHomeDialog == null) }
            LaunchedEffect(pendingDeepLinkGame.value) {
                val target = pendingDeepLinkGame.value
                if (target != null) {
                    activeGame = target
                    showSplash = false
                    pendingDeepLinkGame.value = null
                }
            }
            LaunchedEffect(pendingHomeDialog.value) {
                if (pendingHomeDialog.value != null) {
                    activeGame = null
                    showSplash = false
                }
            }
            val syncAllReadyGamesToDailyPreference: (Boolean) -> Unit = { preferDaily ->
                minesweeperViewModel.syncDailyChallengePreference(preferDaily)
                solitaireViewModel.syncDailyChallengePreference(preferDaily)
                freeCellViewModel.syncDailyChallengePreference(preferDaily)
                spiderViewModel.syncDailyChallengePreference(preferDaily)
                sudokuViewModel.syncDailyChallengePreference(preferDaily)
                wordGuessViewModel.syncDailyChallengePreference(preferDaily)
                wordConnectViewModel.syncDailyChallengePreference(preferDaily)
                nonogramViewModel.syncDailyChallengePreference(preferDaily)
            }
            var lastAppliedPreferDaily by remember { mutableStateOf(appSettings.preferDailyChallengeDeals) }
            LaunchedEffect(appSettings.preferDailyChallengeDeals) {
                val enabled = appSettings.preferDailyChallengeDeals
                if (enabled != lastAppliedPreferDaily) {
                    lastAppliedPreferDaily = enabled
                    syncAllReadyGamesToDailyPreference(enabled)
                }
            }
            val shouldKeepScreenOn = activeGame != null && appSettings.keepScreenOnWhilePlaying
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 480.dp
            val shouldHideStatusBar = appSettings.shouldHideStatusBar(
                inGame = activeGame != null,
                isLandscape = isLandscape
            )

            val applyStatusBarVisibility = {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (shouldHideStatusBar) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            LaunchedEffect(effectiveIsDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (effectiveIsDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (effectiveIsDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                applyStatusBarVisibility()
            }

            LaunchedEffect(shouldHideStatusBar, isWindowFocused) {
                applyStatusBarVisibility()
            }

            val activeBoardTheme = activeGame?.let { appSettings.boardThemeFor(it) } ?: GameBoardTheme.DEFAULT
            MyApplicationTheme(
                darkTheme = effectiveIsDark,
                accentTheme = activeBoardTheme
            ) {
                CompositionLocalProvider(
                    LocalContainerIsLandscape provides isLandscape,
                    LocalColorblindMode provides appSettings.colorblindMode,
                    LocalFourColorDeck provides (appSettings.fourColorDeck || appSettings.colorblindMode),
                    LocalCourtCardStyle provides appSettings.courtCardStyle,
                    LocalReduceMotion provides appSettings.reduceMotion
                ) {
                DisposableEffect(shouldKeepScreenOn) {
                    if (shouldKeepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = activeGame,
                        transitionSpec = {
                            if (appSettings.reduceMotion) {
                                return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
                            }
                            val enteringGame = targetState != null && initialState == null
                            val exitingToHome = targetState == null && initialState != null
                            val duration = 220
                            val slideOffset: (Int) -> Int = { fullWidth -> (fullWidth * 0.08f).toInt() }
                            when {
                                enteringGame -> (slideInHorizontally(
                                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                                    initialOffsetX = slideOffset
                                ) + fadeIn(tween(duration))) togetherWith (slideOutHorizontally(
                                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -slideOffset(it) }
                                ) + fadeOut(tween(duration / 2)))
                                exitingToHome -> (slideInHorizontally(
                                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                                    initialOffsetX = { -slideOffset(it) }
                                ) + fadeIn(tween(duration))) togetherWith (slideOutHorizontally(
                                    animationSpec = tween(duration, easing = FastOutSlowInEasing),
                                    targetOffsetX = slideOffset
                                ) + fadeOut(tween(duration / 2)))
                                else -> fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                            }
                        },
                        label = "game_navigation"
                    ) { destination ->
                        when (destination) {
                            null -> HomeDestinationContent(
                                minesweeperViewModel = minesweeperViewModel,
                                solitaireViewModel = solitaireViewModel,
                                freeCellViewModel = freeCellViewModel,
                                spiderViewModel = spiderViewModel,
                                sudokuViewModel = sudokuViewModel,
                                wordGuessViewModel = wordGuessViewModel,
                                wordConnectViewModel = wordConnectViewModel,
                                nonogramViewModel = nonogramViewModel,
                                isSplashVisible = showSplash,
                                pendingHomeDialog = pendingHomeDialog.value,
                                onConsumeHomeDialog = { pendingHomeDialog.value = null },
                                onSelectGame = { selected -> activeGame = selected }
                            )

                        GameDestination.MINESWEEPER -> MinesweeperScreen(
                            viewModel = minesweeperViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.SOLITAIRE -> SolitaireScreen(
                            viewModel = solitaireViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.FREECELL -> FreeCellScreen(
                            viewModel = freeCellViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.SPIDER_SOLITAIRE -> SpiderScreen(
                            viewModel = spiderViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.SUDOKU -> SudokuScreen(
                            viewModel = sudokuViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.WORD_GUESS -> WordGuessScreen(
                            viewModel = wordGuessViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                        GameDestination.WORD_CONNECT -> WordConnectScreen(
                            viewModel = wordConnectViewModel,
                            onBackToHome = { activeGame = null },
                            onPlayNextDailyGame = { next -> activeGame = next }
                        )

                            GameDestination.NONOGRAM -> NonogramScreen(
                                viewModel = nonogramViewModel,
                                onBackToHome = { activeGame = null },
                                onPlayNextDailyGame = { next -> activeGame = next }
                            )
                        }
                    }

                    SplashIntroOverlay(
                        visible = showSplash,
                        selectedIcon = appSettings.appLauncherIcon,
                        onFinished = { showSplash = false }
                    )
                }
                }
            }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            SoundManager.releaseIdleTracks()
        }
    }
}

@androidx.compose.runtime.Composable
private fun HomeDestinationContent(
    minesweeperViewModel: MinesweeperViewModel,
    solitaireViewModel: SolitaireViewModel,
    freeCellViewModel: FreeCellViewModel,
    spiderViewModel: SpiderViewModel,
    sudokuViewModel: SudokuViewModel,
    wordGuessViewModel: WordGuessViewModel,
    wordConnectViewModel: WordConnectViewModel,
    nonogramViewModel: NonogramViewModel,
    isSplashVisible: Boolean,
    pendingHomeDialog: HomeDialogTarget? = null,
    onConsumeHomeDialog: () -> Unit = {},
    onSelectGame: (GameDestination) -> Unit
) {
    val mineState by minesweeperViewModel.uiState.collectAsStateWithLifecycle()
    val solitaireState by solitaireViewModel.uiState.collectAsStateWithLifecycle()
    val freeCellState by freeCellViewModel.uiState.collectAsStateWithLifecycle()
    val spiderState by spiderViewModel.uiState.collectAsStateWithLifecycle()
    val sudokuState by sudokuViewModel.uiState.collectAsStateWithLifecycle()
    val wordGuessState by wordGuessViewModel.uiState.collectAsStateWithLifecycle()
    val wordConnectState by wordConnectViewModel.uiState.collectAsStateWithLifecycle()
    val nonogramState by nonogramViewModel.uiState.collectAsStateWithLifecycle()

    val dailyRecords by DailyChallengeStore.records.collectAsStateWithLifecycle()
    val completedDailyGamesToday = remember(dailyRecords) {
        val today = DailyChallengeSeeds.currentDailyDateKey()
        dailyRecords.values.filter { it.date == today }.map { it.game }.toSet()
    }

    val mineWins = mineState.stats.values.sumOf { it.won }
    val solitaireWins = solitaireState.statsByMode.values.sumOf { it.won }
    val spiderWins = spiderState.statsByMode.values.sumOf { it.won }
    val sudokuWins = sudokuState.stats.values.sumOf { it.won }
    val wordGuessWins = wordGuessState.statsByMode.values.sumOf { it.won }
    val nonogramWins = nonogramState.stats.values.sumOf { it.won }

    val menuEntries = listOf(
        GameMenuEntry(
            destination = GameDestination.MINESWEEPER,
            title = stringResource(R.string.game_title_minesweeper),
            wins = mineWins,
            dailyStreak = mineState.dailyStreak,
            isInProgress = mineState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF2563EB),
            testTag = "game_card_minesweeper",
            statsSummary = GameOverviewStats(
                played = mineState.stats.values.sumOf { it.played },
                won = mineWins,
                bestTimeSeconds = mineState.stats.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    mineState.stats.values.maxOfOrNull { it.maxStreak } ?: 0,
                    mineState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.MINESWEEPER in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.SOLITAIRE,
            title = stringResource(R.string.game_title_solitaire),
            wins = solitaireWins,
            dailyStreak = solitaireState.dailyStreak,
            isInProgress = solitaireState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF16A34A),
            testTag = "game_card_solitaire",
            statsSummary = GameOverviewStats(
                played = solitaireState.statsByMode.values.sumOf { it.played },
                won = solitaireWins,
                bestTimeSeconds = solitaireState.statsByMode.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    solitaireState.statsByMode.values.maxOfOrNull { it.maxStreak } ?: 0,
                    solitaireState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.SOLITAIRE in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.FREECELL,
            title = stringResource(R.string.game_title_freecell),
            wins = freeCellState.stats.won,
            dailyStreak = freeCellState.dailyStreak,
            isInProgress = freeCellState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF0D9488),
            testTag = "game_card_freecell",
            statsSummary = GameOverviewStats(
                played = freeCellState.stats.played,
                won = freeCellState.stats.won,
                bestTimeSeconds = freeCellState.stats.bestTimeSeconds,
                bestStreak = maxOf(freeCellState.stats.maxStreak, freeCellState.dailyStreak.longestStreak)
            ),
            isDailyChallengeCompletedToday = GameDestination.FREECELL in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.SPIDER_SOLITAIRE,
            title = stringResource(R.string.game_title_spider),
            wins = spiderWins,
            dailyStreak = spiderState.dailyStreak,
            isInProgress = spiderState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF7C3AED),
            testTag = "game_card_spider_solitaire",
            statsSummary = GameOverviewStats(
                played = spiderState.statsByMode.values.sumOf { it.played },
                won = spiderWins,
                bestTimeSeconds = spiderState.statsByMode.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    spiderState.statsByMode.values.maxOfOrNull { it.maxStreak } ?: 0,
                    spiderState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.SPIDER_SOLITAIRE in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.SUDOKU,
            title = stringResource(R.string.game_title_sudoku),
            wins = sudokuWins,
            dailyStreak = sudokuState.dailyStreak,
            isInProgress = sudokuState.status == GameStatus.RUNNING,
            accentColor = Color(0xFFD97706),
            testTag = "game_card_sudoku",
            statsSummary = GameOverviewStats(
                played = sudokuState.stats.values.sumOf { it.played },
                won = sudokuWins,
                bestTimeSeconds = sudokuState.stats.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    sudokuState.stats.values.maxOfOrNull { it.maxStreak } ?: 0,
                    sudokuState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.SUDOKU in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.WORD_GUESS,
            title = stringResource(R.string.game_title_word_guess),
            wins = wordGuessWins,
            dailyStreak = wordGuessState.dailyStreak,
            isInProgress = wordGuessState.status == GameStatus.RUNNING,
            accentColor = Color(0xFFE11D48),
            testTag = "game_card_word_guess",
            statsSummary = GameOverviewStats(
                played = wordGuessState.statsByMode.values.sumOf { it.played },
                won = wordGuessWins,
                bestTimeSeconds = wordGuessState.statsByMode.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    wordGuessState.statsByMode.values.maxOfOrNull { it.maxStreak } ?: 0,
                    wordGuessState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.WORD_GUESS in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.WORD_CONNECT,
            title = stringResource(R.string.game_title_word_connect),
            wins = wordConnectState.statsByMode.values.sumOf { it.puzzlesSolved },
            dailyStreak = wordConnectState.dailyStreak,
            isInProgress = wordConnectState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF0284C7),
            testTag = "game_card_word_connect",
            statsSummary = GameOverviewStats(
                played = wordConnectState.statsByMode.values.sumOf { it.puzzlesSolved },
                won = wordConnectState.statsByMode.values.sumOf { it.puzzlesSolved },
                bestTimeSeconds = wordConnectState.statsByMode.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = wordConnectState.dailyStreak.longestStreak,
                isSolvedOnlyStyle = true
            ),
            isDailyChallengeCompletedToday = GameDestination.WORD_CONNECT in completedDailyGamesToday
        ),
        GameMenuEntry(
            destination = GameDestination.NONOGRAM,
            title = stringResource(R.string.game_title_nonogram),
            wins = nonogramWins,
            dailyStreak = nonogramState.dailyStreak,
            isInProgress = nonogramState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF10B981),
            testTag = "game_card_nonogram",
            statsSummary = GameOverviewStats(
                played = nonogramState.stats.values.sumOf { it.played },
                won = nonogramWins,
                bestTimeSeconds = nonogramState.stats.values.mapNotNull { it.bestTimeSeconds }.minOrNull(),
                bestStreak = maxOf(
                    nonogramState.stats.values.maxOfOrNull { it.maxStreak } ?: 0,
                    nonogramState.dailyStreak.longestStreak
                )
            ),
            isDailyChallengeCompletedToday = GameDestination.NONOGRAM in completedDailyGamesToday
        )
    )

    StartScreen(
        games = menuEntries,
        onSelectGame = onSelectGame,
        isSplashVisible = isSplashVisible,
        pendingHomeDialog = pendingHomeDialog,
        onConsumeHomeDialog = onConsumeHomeDialog,
        onBackupRestored = {
            DailyChallengeStore.reloadFromPrefs()
            val restoredPreferDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals
            val restoreHooks: List<Pair<() -> Unit, (Boolean) -> Unit>> = listOf(
                minesweeperViewModel::reloadAfterBackupRestore to minesweeperViewModel::syncDailyChallengePreference,
                solitaireViewModel::reloadAfterBackupRestore to solitaireViewModel::syncDailyChallengePreference,
                freeCellViewModel::reloadAfterBackupRestore to freeCellViewModel::syncDailyChallengePreference,
                spiderViewModel::reloadAfterBackupRestore to spiderViewModel::syncDailyChallengePreference,
                sudokuViewModel::reloadAfterBackupRestore to sudokuViewModel::syncDailyChallengePreference,
                wordGuessViewModel::reloadAfterBackupRestore to wordGuessViewModel::syncDailyChallengePreference,
                wordConnectViewModel::reloadAfterBackupRestore to wordConnectViewModel::syncDailyChallengePreference,
                nonogramViewModel::reloadAfterBackupRestore to nonogramViewModel::syncDailyChallengePreference
            )
            restoreHooks.forEach { (reload, syncPreference) ->
                reload()
                syncPreference(restoredPreferDaily)
            }
        }
    )
}
