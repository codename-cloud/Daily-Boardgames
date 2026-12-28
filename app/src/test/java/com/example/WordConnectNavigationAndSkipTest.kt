package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeStore
import com.example.home.GameDestination
import com.example.ui.theme.MyApplicationTheme
import com.example.wordconnect.WordConnectDifficulty
import com.example.wordconnect.WordConnectEngine
import com.example.wordconnect.WordConnectScreen
import com.example.wordconnect.WordConnectViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WordConnectNavigationAndSkipTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("word_connect_stats_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(app)
        AppSettingsStore.setPreferDailyChallengeDeals(app, false)
        AppSettingsStore.markTutorialSeen(app, GameDestination.WORD_CONNECT)
        DailyChallengeStore.init(app)
    }

    @Test
    fun selectPuzzleRestoresEarlierEightLetterPuzzleAfterAccidentalSkip() {
        val vm = WordConnectViewModel(app)
        vm.setDifficulty(WordConnectDifficulty.EIGHT_LETTERS)
        vm.selectPuzzle(WordConnectDifficulty.EIGHT_LETTERS, 3)

        assertEquals(WordConnectDifficulty.EIGHT_LETTERS, vm.uiState.value.difficulty)
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
        assertEquals(8, vm.uiState.value.game.puzzle.wheelLetters.size)
        val expectedPuzzle3 = WordConnectEngine.generatePuzzle(3, WordConnectDifficulty.EIGHT_LETTERS)
        assertEquals(expectedPuzzle3.seedWord, vm.uiState.value.game.puzzle.seedWord)

        // Simulate accidental skip from #3 -> #4
        vm.skipToNextPuzzle()
        assertEquals(4, vm.uiState.value.game.puzzle.puzzleNumber)
        assertEquals(4, vm.uiState.value.statsByMode[WordConnectDifficulty.EIGHT_LETTERS]?.highestPuzzleNumber)

        // Jump back to 8-Letters #3
        vm.selectPuzzle(WordConnectDifficulty.EIGHT_LETTERS, 3)
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
        assertEquals(expectedPuzzle3.seedWord, vm.uiState.value.game.puzzle.seedWord)
        assertEquals(3, vm.uiState.value.statsByMode[WordConnectDifficulty.EIGHT_LETTERS]?.currentPuzzleNumber)
        assertEquals(4, vm.uiState.value.statsByMode[WordConnectDifficulty.EIGHT_LETTERS]?.highestPuzzleNumber)
    }

    @Test
    fun selectPuzzleInRandomModeKeepsRandomModeWhileLoadingChosenPuzzle() {
        val vm = WordConnectViewModel(app)
        vm.setDifficulty(WordConnectDifficulty.RANDOM)
        vm.selectPuzzle(WordConnectDifficulty.EIGHT_LETTERS, 3)

        assertEquals(WordConnectDifficulty.RANDOM, vm.uiState.value.difficulty)
        assertFalse(vm.uiState.value.isDailyChallenge)
        assertEquals(8, vm.uiState.value.game.puzzle.wheelLetters.size)
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
    }

    @Test
    fun skipButtonShowsConfirmationBeforeAdvancingAndPuzzleChipJumpsToChosenPuzzle() {
        val vm = WordConnectViewModel(app)
        vm.setDifficulty(WordConnectDifficulty.FOUR_LETTERS)

        composeTestRule.setContent {
            MyApplicationTheme {
                WordConnectScreen(
                    viewModel = vm,
                    onBackToHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(1, vm.uiState.value.game.puzzle.puzzleNumber)

        // Tapping skip opens confirmation dialog without skipping immediately
        composeTestRule.onNodeWithTag("wordconnect_skip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wordconnect_skip_confirm_dialog").assertIsDisplayed()
        assertEquals(1, vm.uiState.value.game.puzzle.puzzleNumber)

        // Cancel keeps puzzle #1
        composeTestRule.onNodeWithTag("wordconnect_skip_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wordconnect_skip_confirm_dialog").assertDoesNotExist()
        assertEquals(1, vm.uiState.value.game.puzzle.puzzleNumber)

        // Confirm advances to puzzle #2
        composeTestRule.onNodeWithTag("wordconnect_skip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wordconnect_skip_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, vm.uiState.value.game.puzzle.puzzleNumber)

        // Switch to 8 Letters via HUD/ViewModel, then use puzzle picker to jump to #3
        vm.setDifficulty(WordConnectDifficulty.EIGHT_LETTERS)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("wordconnect_puzzle_label").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wordconnect_puzzle_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puzzle_picker_size_eight_letters").assertDoesNotExist()
        composeTestRule.onNodeWithTag("puzzle_picker_dec_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("puzzle_picker_inc_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("puzzle_picker_cell_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("puzzle_picker_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(WordConnectDifficulty.EIGHT_LETTERS, vm.uiState.value.difficulty)
        assertEquals(8, vm.uiState.value.game.puzzle.wheelLetters.size)
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
    }

    @Test
    fun unfinishedPuzzleProgressIsSavedAcrossSkipsAndRestoredOnReturn() {
        val vm = WordConnectViewModel(app)
        vm.setDifficulty(WordConnectDifficulty.EIGHT_LETTERS)
        vm.selectPuzzle(WordConnectDifficulty.EIGHT_LETTERS, 3)

        val targetWord = vm.uiState.value.game.puzzle.targetWords.first()
        val bonusWord = vm.uiState.value.game.puzzle.validBonusWords.firstOrNull()
        vm.submitWord(targetWord)
        if (bonusWord != null) {
            vm.submitWord(bonusWord)
        }

        // Skip to puzzle #4
        vm.skipToNextPuzzle()
        assertEquals(4, vm.uiState.value.game.puzzle.puzzleNumber)
        assertFalse(targetWord in vm.uiState.value.game.foundWords)
        assertTrue(3 in vm.uiState.value.savedPuzzlesByMode[WordConnectDifficulty.EIGHT_LETTERS].orEmpty())

        // Jump back to puzzle #3 -> progress is restored
        vm.selectPuzzle(WordConnectDifficulty.EIGHT_LETTERS, 3)
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
        assertTrue(targetWord in vm.uiState.value.game.foundWords)
        if (bonusWord != null) {
            assertTrue(bonusWord in vm.uiState.value.game.bonusWordsFound)
        }

        // Resetting clears only #3's saved progress
        vm.resetCurrentPuzzle()
        assertEquals(3, vm.uiState.value.game.puzzle.puzzleNumber)
        assertTrue(vm.uiState.value.game.foundWords.isEmpty())
        assertFalse(3 in vm.uiState.value.savedPuzzlesByMode[WordConnectDifficulty.EIGHT_LETTERS].orEmpty())
    }

    @Test
    fun solvingRestoredPuzzleClearsSavedProgressAndAdvances() {
        val vm = WordConnectViewModel(app)
        vm.setDifficulty(WordConnectDifficulty.FOUR_LETTERS)
        val firstWord = vm.uiState.value.game.puzzle.targetWords.first()
        vm.submitWord(firstWord)

        // Switch away to puzzle #2 and back to #1
        vm.selectPuzzle(WordConnectDifficulty.FOUR_LETTERS, 2)
        assertTrue(1 in vm.uiState.value.savedPuzzlesByMode[WordConnectDifficulty.FOUR_LETTERS].orEmpty())
        vm.selectPuzzle(WordConnectDifficulty.FOUR_LETTERS, 1)
        assertTrue(firstWord in vm.uiState.value.game.foundWords)

        // Solve remaining words
        val remaining = vm.uiState.value.game.puzzle.targetWords.filter { it !in vm.uiState.value.game.foundWords }
        remaining.forEach { vm.submitWord(it) }

        assertTrue(vm.uiState.value.game.isWon)
        assertFalse(1 in vm.uiState.value.savedPuzzlesByMode[WordConnectDifficulty.FOUR_LETTERS].orEmpty())
        assertEquals(2, vm.uiState.value.statsByMode[WordConnectDifficulty.FOUR_LETTERS]?.currentPuzzleNumber)
    }
}

