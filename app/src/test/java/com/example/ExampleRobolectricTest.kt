package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.cards.PlayingCard
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.common.AppSettingsStore
import com.example.home.GameDestination
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.viewmodel.MinesweeperViewModel
import com.example.nonogram.NonogramDifficulty
import com.example.nonogram.NonogramViewModel
import com.example.solitaire.SolitaireDrawMode
import com.example.solitaire.SolitaireGameState
import com.example.solitaire.SolitaireSavedGame
import com.example.solitaire.SolitaireSelection
import com.example.solitaire.SolitaireStatsRepository
import com.example.solitaire.SolitaireViewModel
import com.example.spider.SpiderSuitMode
import com.example.spider.SpiderViewModel
import com.example.sudoku.SudokuDifficulty
import com.example.sudoku.SudokuViewModel
import com.example.wordconnect.WordConnectDifficulty
import com.example.wordconnect.WordConnectViewModel
import com.example.wordguess.WordGuessMode
import com.example.wordguess.WordGuessViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Before
    fun setUp() {
        AppSettingsStore.resetForTesting()
    }

    @Test
    fun testAppName() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val appName = app.getString(R.string.app_name)
        assertEquals("Daily Boardgames", appName)
    }

    private fun fullDeckSolitaireState(
        waste: List<PlayingCard>,
        foundations: List<List<PlayingCard>> = List(4) { emptyList() },
        tableau: List<List<PlayingCard>> = List(7) { emptyList() },
        moves: Int = 1
    ): SolitaireGameState {
        val used = (waste + foundations.flatten() + tableau.flatten()).map { it.id }.toSet()
        val remainingStock = Suit.entries.flatMap { suit ->
            Rank.entries.map { rank -> PlayingCard(suit, rank, isFaceUp = false) }
        }.filterNot { it.id in used }
        return SolitaireGameState(
            stock = remainingStock,
            waste = waste,
            foundations = foundations,
            tableau = tableau,
            moves = moves
        )
    }

    @Test
    fun testSolitaireWasteSingleTapAutoMove() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppSettingsStore.init(app)
        AppSettingsStore.setSingleTapAutoMove(app, GameDestination.SOLITAIRE, true)

        val aceOfSpades = PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = true)
        val unplayableQueen = PlayingCard(Suit.HEARTS, Rank.QUEEN, isFaceUp = true)
        val state = fullDeckSolitaireState(
            waste = listOf(unplayableQueen, aceOfSpades),
            tableau = List(7) { col ->
                if (col == 0) listOf(PlayingCard(Suit.CLUBS, Rank.FIVE, isFaceUp = true)) else emptyList()
            },
            moves = 1
        )
        SolitaireStatsRepository(app).saveInProgressGame(
            SolitaireSavedGame(game = state, initialDeal = state, timerSeconds = 5)
        )

        val vm = SolitaireViewModel(app)
        // Single tap on Ace of Spades in waste auto-moves it directly to foundation
        vm.onWasteClick()
        assertEquals(1, vm.uiState.value.game.foundations[0].size)
        assertEquals(aceOfSpades, vm.uiState.value.game.foundations[0].last())
        assertEquals(listOf(unplayableQueen), vm.uiState.value.game.waste)
        assertNull(vm.uiState.value.selection)

        // Single tap on Queen of Hearts when no valid target exists falls back to selecting waste
        vm.onWasteClick()
        assertEquals(SolitaireSelection.Waste, vm.uiState.value.selection)

        // Disable single-tap auto-move and verify first tap selects instead of moving
        AppSettingsStore.setSingleTapAutoMove(app, GameDestination.SOLITAIRE, false)
        val twoOfSpades = PlayingCard(Suit.SPADES, Rank.TWO, isFaceUp = true)
        val state2 = fullDeckSolitaireState(
            waste = listOf(twoOfSpades),
            foundations = listOf(listOf(aceOfSpades), emptyList(), emptyList(), emptyList()),
            moves = 2
        )
        SolitaireStatsRepository(app).saveInProgressGame(
            SolitaireSavedGame(game = state2, initialDeal = state2, timerSeconds = 5)
        )
        val vm2 = SolitaireViewModel(app)
        vm2.onWasteClick()
        assertTrue(vm2.uiState.value.game.waste.isNotEmpty())
        assertEquals(SolitaireSelection.Waste, vm2.uiState.value.selection)

        // Second tap completes the smart move
        vm2.onWasteClick()
        assertTrue(vm2.uiState.value.game.waste.isEmpty())
        assertEquals(2, vm2.uiState.value.game.foundations[0].size)
        assertNull(vm2.uiState.value.selection)
    }

    @Test
    fun testAllGamesRestoreLastPlayedDifficultyAndMode() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // Minesweeper (preset and custom)
        val customMinesweeper = Difficulty(
            type = DifficultyType.CUSTOM,
            name = "Custom",
            rows = 14,
            cols = 11,
            mines = 25,
            description = "11x14 • 25 Mines"
        )
        MinesweeperViewModel(app).setDifficulty(customMinesweeper)
        assertEquals(customMinesweeper, MinesweeperViewModel(app).uiState.value.difficulty)

        // Solitaire
        SolitaireViewModel(app).setDrawMode(SolitaireDrawMode.DRAW_3)
        assertEquals(SolitaireDrawMode.DRAW_3, SolitaireViewModel(app).uiState.value.game.drawMode)

        // Spider Solitaire
        SpiderViewModel(app).setSuitMode(SpiderSuitMode.FOUR_SUITS)
        assertEquals(SpiderSuitMode.FOUR_SUITS, SpiderViewModel(app).uiState.value.game.suitMode)

        // Sudoku
        SudokuViewModel(app).startNewGame(SudokuDifficulty.HARD)
        assertEquals(SudokuDifficulty.HARD, SudokuViewModel(app).uiState.value.difficulty)

        // Nonogram
        NonogramViewModel(app).startNewGame(NonogramDifficulty.MEDIUM)
        assertEquals(NonogramDifficulty.MEDIUM, NonogramViewModel(app).uiState.value.difficulty)

        // Word Guess
        WordGuessViewModel(app).setMode(WordGuessMode.HURDLE)
        assertEquals(WordGuessMode.HURDLE, WordGuessViewModel(app).uiState.value.game.activeMode)

        // Word Connect
        WordConnectViewModel(app).setDifficulty(WordConnectDifficulty.SIX_LETTERS)
        assertEquals(WordConnectDifficulty.SIX_LETTERS, WordConnectViewModel(app).uiState.value.difficulty)
    }

    @Test
    fun wordConnectRandomModeMigrationAndPerSizePuzzleNumbers() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("word_connect_stats_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().putString("difficulty", "PROGRESSIVE").commit()

        val repo = com.example.wordconnect.WordConnectStatsRepository(app)
        assertEquals(WordConnectDifficulty.RANDOM, repo.getDifficulty())

        // Each letter size tracks its own puzzle number independently
        assertEquals(1, repo.getCurrentPuzzleNumber(WordConnectDifficulty.FOUR_LETTERS))
        assertEquals(1, repo.getCurrentPuzzleNumber(WordConnectDifficulty.SIX_LETTERS))

        assertEquals(2, repo.advanceToNextPuzzle(WordConnectDifficulty.SIX_LETTERS))
        assertEquals(2, repo.getCurrentPuzzleNumber(WordConnectDifficulty.SIX_LETTERS))
        assertEquals(1, repo.getCurrentPuzzleNumber(WordConnectDifficulty.FOUR_LETTERS))

        repo.recordPuzzleSolved(
            difficulty = WordConnectDifficulty.RANDOM,
            wordLength = 4,
            targetWordsCount = 4,
            timeSeconds = 25
        )
        assertEquals(2, repo.getCurrentPuzzleNumber(WordConnectDifficulty.FOUR_LETTERS))
        assertEquals(2, repo.getCurrentPuzzleNumber(WordConnectDifficulty.SIX_LETTERS))
        assertEquals(1, repo.getCurrentPuzzleNumber(WordConnectDifficulty.EIGHT_LETTERS))

        // Saved board from a RANDOM 6-letter puzzle restores deterministically
        val puzzle = com.example.wordconnect.WordConnectEngine.generatePuzzle(
            puzzleNumber = 2,
            difficulty = WordConnectDifficulty.SIX_LETTERS
        )
        repo.saveInProgressGame(
            com.example.wordconnect.WordConnectSavedBoard(
                puzzleNumber = 2,
                difficulty = WordConnectDifficulty.RANDOM,
                seedWord = puzzle.seedWord,
                wheelOrder = puzzle.wheelLetters.indices.toList(),
                foundWords = emptySet(),
                revealedCells = emptySet(),
                bonusWordsFound = emptyList(),
                hintsRemaining = 0,
                bonusProgressTowardHint = 0,
                timerSeconds = 12
            )
        )
        val restored = com.example.wordconnect.WordConnectEngine.restoreGame(repo.loadInProgressGame()!!)
        assertEquals(puzzle.seedWord, restored?.puzzle?.seedWord)
        assertEquals(2, restored?.puzzle?.puzzleNumber)
    }
}
