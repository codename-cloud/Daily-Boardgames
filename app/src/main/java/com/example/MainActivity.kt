package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.GameStatus
import com.example.freecell.FreeCellScreen
import com.example.freecell.FreeCellViewModel
import com.example.home.GameDestination
import com.example.home.GameMenuEntry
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettingsStore.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveIsDark = appSettings.resolveIsDark(systemDark)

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
            }

            MyApplicationTheme(darkTheme = effectiveIsDark) {
                var activeGame by rememberSaveable { mutableStateOf<GameDestination?>(null) }
                var showSplash by rememberSaveable { mutableStateOf(true) }

                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = activeGame,
                        animationSpec = tween(durationMillis = 200),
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
                                onSelectGame = { selected -> activeGame = selected }
                            )

                        GameDestination.MINESWEEPER -> MinesweeperScreen(
                            viewModel = minesweeperViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.SOLITAIRE -> SolitaireScreen(
                            viewModel = solitaireViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.FREECELL -> FreeCellScreen(
                            viewModel = freeCellViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.SPIDER_SOLITAIRE -> SpiderScreen(
                            viewModel = spiderViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.SUDOKU -> SudokuScreen(
                            viewModel = sudokuViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.WORD_GUESS -> WordGuessScreen(
                            viewModel = wordGuessViewModel,
                            onBackToHome = { activeGame = null }
                        )

                        GameDestination.WORD_CONNECT -> WordConnectScreen(
                            viewModel = wordConnectViewModel,
                            onBackToHome = { activeGame = null }
                        )

                            GameDestination.NONOGRAM -> NonogramScreen(
                                viewModel = nonogramViewModel,
                                onBackToHome = { activeGame = null }
                            )
                        }
                    }

                    SplashIntroOverlay(
                        visible = showSplash,
                        onFinished = { showSplash = false }
                    )
                }
            }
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

    val mineWins = mineState.stats.values.sumOf { it.won }
    val sudokuWins = sudokuState.stats.values.sumOf { it.won }
    val nonogramWins = nonogramState.stats.values.sumOf { it.won }

    val menuEntries = listOf(
        GameMenuEntry(
            destination = GameDestination.MINESWEEPER,
            title = "Minesweeper",
            wins = mineWins,
            dailyStreak = mineState.dailyStreak,
            isInProgress = mineState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF2563EB),
            imageRes = R.drawable.simple_minesweeper_thumb_1795482654311,
            testTag = "game_card_minesweeper"
        ),
        GameMenuEntry(
            destination = GameDestination.SOLITAIRE,
            title = "Solitaire",
            wins = solitaireState.stats.won,
            dailyStreak = solitaireState.dailyStreak,
            isInProgress = solitaireState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF16A34A),
            imageRes = R.drawable.simple_solitaire_v3_thumb_1795889872699,
            testTag = "game_card_solitaire"
        ),
        GameMenuEntry(
            destination = GameDestination.FREECELL,
            title = "FreeCell",
            wins = freeCellState.stats.won,
            dailyStreak = freeCellState.dailyStreak,
            isInProgress = freeCellState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF0D9488),
            imageRes = R.drawable.simple_freecell_v2_thumb_1795889858146,
            testTag = "game_card_freecell"
        ),
        GameMenuEntry(
            destination = GameDestination.SPIDER_SOLITAIRE,
            title = "Spider Solitaire",
            wins = spiderState.stats.won,
            dailyStreak = spiderState.dailyStreak,
            isInProgress = spiderState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF7C3AED),
            imageRes = R.drawable.simple_spider_thumb_1795889635229,
            testTag = "game_card_spider_solitaire"
        ),
        GameMenuEntry(
            destination = GameDestination.SUDOKU,
            title = "Sudoku",
            wins = sudokuWins,
            dailyStreak = sudokuState.dailyStreak,
            isInProgress = sudokuState.status == GameStatus.RUNNING,
            accentColor = Color(0xFFD97706),
            imageRes = R.drawable.simple_sudoku_thumb_1795482655682,
            testTag = "game_card_sudoku"
        ),
        GameMenuEntry(
            destination = GameDestination.WORD_GUESS,
            title = "Word Guess",
            wins = wordGuessState.stats.won,
            dailyStreak = wordGuessState.dailyStreak,
            isInProgress = wordGuessState.status == GameStatus.RUNNING,
            accentColor = Color(0xFFE11D48),
            imageRes = R.drawable.simple_word_guess_thumb_1795886862841,
            testTag = "game_card_word_guess"
        ),
        GameMenuEntry(
            destination = GameDestination.WORD_CONNECT,
            title = "Word Connect",
            wins = wordConnectState.stats.puzzlesSolved,
            dailyStreak = wordConnectState.dailyStreak,
            isInProgress = wordConnectState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF0284C7),
            imageRes = R.drawable.simple_word_connect_thumb_1796151791274,
            testTag = "game_card_word_connect"
        ),
        GameMenuEntry(
            destination = GameDestination.NONOGRAM,
            title = "Nonogram",
            wins = nonogramWins,
            dailyStreak = nonogramState.dailyStreak,
            isInProgress = nonogramState.status == GameStatus.RUNNING,
            accentColor = Color(0xFF10B981),
            imageRes = R.drawable.img_nonogram_thumb_1796568422963,
            testTag = "game_card_nonogram"
        )
    )

    StartScreen(
        games = menuEntries,
        onSelectGame = onSelectGame,
        isSplashVisible = isSplashVisible
    )
}
