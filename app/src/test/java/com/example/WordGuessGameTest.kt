package com.example

import com.example.wordguess.LetterEvaluation
import com.example.wordguess.WordGuessDictionary
import com.example.wordguess.WordGuessEngine
import com.example.wordguess.WordGuessSavedGame
import com.example.wordguess.WordGuessSubmitResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordGuessGameTest {

    @Test
    fun dictionaryWordsAreValidFiveLetterUppercaseWords() {
        assertTrue(WordGuessDictionary.ANSWERS.size >= 300)
        assertTrue(WordGuessDictionary.ALL_VALID_GUESSES.containsAll(WordGuessDictionary.ANSWERS))
        assertTrue(WordGuessDictionary.ANSWERS.all { it.length == 5 && it.all { ch -> ch in 'A'..'Z' } })
        assertTrue(WordGuessDictionary.ALL_VALID_GUESSES.all { it.length == 5 && it.all { ch -> ch in 'A'..'Z' } })
        assertTrue(WordGuessDictionary.isValidWord("crane"))
        assertTrue(WordGuessDictionary.isValidWord("tears"))
        assertTrue(WordGuessDictionary.isValidWord("tares"))
        assertTrue(WordGuessDictionary.isValidWord("heros"))
        assertTrue(WordGuessDictionary.isValidWord("shoed"))
        assertTrue(WordGuessDictionary.isValidWord("payed"))
        assertTrue(WordGuessDictionary.isValidWord("copay"))
        assertTrue(WordGuessDictionary.isValidWord("chemo"))
        assertTrue(WordGuessDictionary.isValidWord("latin"))
        assertTrue(WordGuessDictionary.isValidWord("unjam"))
        assertFalse(WordGuessDictionary.isValidWord("zzzzz"))
        assertFalse(WordGuessDictionary.isValidWord("ascog"))
        assertFalse(WordGuessDictionary.isValidWord("hapax"))
        assertFalse(WordGuessDictionary.isValidWord("coaxe"))
        assertFalse(WordGuessDictionary.isValidWord("clicks"))
    }

    @Test
    fun evaluateGuessHandlesExactPresentAbsentAndDuplicateLetters() {
        // Target CREPE vs Guess SPEED:
        // S(absent), P(present, index 2 vs 3), E(correct at index 2), E(present for index 4), D(absent)
        assertEquals(
            listOf(
                LetterEvaluation.ABSENT,
                LetterEvaluation.PRESENT,
                LetterEvaluation.CORRECT,
                LetterEvaluation.PRESENT,
                LetterEvaluation.ABSENT
            ),
            WordGuessEngine.evaluateGuess(guess = "SPEED", target = "CREPE")
        )

        // Target LLAMA vs Guess ALLOY:
        // A(present), L(correct at index 1), L(present for index 0), O(absent), Y(absent)
        assertEquals(
            listOf(
                LetterEvaluation.PRESENT,
                LetterEvaluation.CORRECT,
                LetterEvaluation.PRESENT,
                LetterEvaluation.ABSENT,
                LetterEvaluation.ABSENT
            ),
            WordGuessEngine.evaluateGuess(guess = "ALLOY", target = "LLAMA")
        )

        // Duplicate guess letter when target only has one (target CRANE, guess EERIE -> E at 0 present, E at 1 absent, E at 4 correct)
        assertEquals(
            listOf(
                LetterEvaluation.ABSENT,
                LetterEvaluation.ABSENT,
                LetterEvaluation.PRESENT,
                LetterEvaluation.ABSENT,
                LetterEvaluation.CORRECT
            ),
            WordGuessEngine.evaluateGuess(guess = "EERIE", target = "CRANE")
        )
    }

    @Test
    fun submitGuessRejectsShortOrUnknownWordsAndAdvancesOnWinOrLoss() {
        var state = WordGuessEngine.newGame(targetWord = "CRANE")

        // Too short
        "CRAN".forEach { state = WordGuessEngine.appendLetter(state, it) }
        val shortRes = WordGuessEngine.submitGuess(state)
        assertTrue(shortRes is WordGuessSubmitResult.Invalid)
        assertEquals("Not enough letters", (shortRes as WordGuessSubmitResult.Invalid).message)

        // Not in dictionary
        state = WordGuessEngine.appendLetter(state, 'Z')
        state = WordGuessEngine.deleteLetter(state)
        state = WordGuessEngine.newGame(targetWord = "CRANE")
        "QQQQQ".forEach { state = WordGuessEngine.appendLetter(state, it) }
        val unknownRes = WordGuessEngine.submitGuess(state)
        assertTrue(unknownRes is WordGuessSubmitResult.Invalid)
        assertEquals("Not in word list", (unknownRes as WordGuessSubmitResult.Invalid).message)

        // Win on valid guess
        var winState = WordGuessEngine.newGame(targetWord = "CRANE")
        "CRANE".forEach { winState = WordGuessEngine.appendLetter(winState, it) }
        val winRes = WordGuessEngine.submitGuess(winState)
        assertTrue(winRes is WordGuessSubmitResult.Success)
        val wonGame = (winRes as WordGuessSubmitResult.Success).nextState
        assertTrue(wonGame.isWon)
        assertFalse(wonGame.isLost)
        assertEquals(1, wonGame.guessesUsed)
        assertEquals(5, wonGame.guessesRemaining)
    }

    @Test
    fun keyboardStatesNeverDowngradeFromCorrectToPresentOrAbsent() {
        var state = WordGuessEngine.newGame(targetWord = "CRANE")
        "CRATE".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState

        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['C'])
        assertEquals(LetterEvaluation.ABSENT, state.keyboardStates['T'])

        // Guess a word where C is only PRESENT (not in position 0) -> C must remain CORRECT
        "SCALE".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['C'])
    }

    @Test
    fun hardModeEnforcesRevealedGreenAndYellowHints() {
        var state = WordGuessEngine.newGame(isHardMode = true, targetWord = "CRANE")
        "SLATE".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        // A is green at index 2, E is green at index 4

        // Try guessing a word without E in index 4 or A in index 2
        var badGuess = state
        "BRICK".forEach { badGuess = WordGuessEngine.appendLetter(badGuess, it) }
        val res1 = WordGuessEngine.submitGuess(badGuess)
        assertTrue(res1 is WordGuessSubmitResult.Invalid)

        // Lose after 6 failed valid guesses
        var lossState = WordGuessEngine.newGame(isHardMode = false, targetWord = "CRANE")
        repeat(6) {
            "SLOTH".forEach { lossState = WordGuessEngine.appendLetter(lossState, it) }
            lossState = (WordGuessEngine.submitGuess(lossState) as WordGuessSubmitResult.Success).nextState
        }
        assertTrue(lossState.isLost)
        assertFalse(lossState.isWon)
        assertEquals(6, lossState.guessesUsed)
        assertEquals(0, lossState.guessesRemaining)
    }

    @Test
    fun restoreGameReplaysGuessesAndPendingInput() {
        val restored = WordGuessEngine.restoreGame(
            WordGuessSavedGame(
                targetWord = "CRANE",
                submittedGuesses = listOf("SLATE"),
                currentInput = "CR",
                isHardMode = true,
                timerSeconds = 32
            )
        )
        assertNotNull(restored)
        assertEquals("CRANE", restored!!.targetWord)
        assertEquals(1, restored.guessesUsed)
        assertEquals(1, restored.currentRowIndex)
        assertEquals("CR", restored.currentInput)
        assertTrue(restored.isHardMode)
        assertFalse(restored.isGameOver)
        assertEquals(LetterEvaluation.CORRECT, restored.keyboardStates['A'])
        assertEquals(LetterEvaluation.CORRECT, restored.keyboardStates['E'])

        val wonSaved = WordGuessEngine.restoreGame(
            WordGuessSavedGame(
                targetWord = "CRANE",
                submittedGuesses = listOf("CRANE"),
                currentInput = "",
                isHardMode = false,
                timerSeconds = 12
            )
        )
        assertNull(wonSaved)

        val invalidTarget = WordGuessEngine.restoreGame(
            WordGuessSavedGame(
                targetWord = "BAD",
                submittedGuesses = emptyList(),
                currentInput = "",
                isHardMode = false,
                timerSeconds = 5
            )
        )
        assertNull(invalidTarget)
    }

    @Test
    fun hurdleModeCarriesOverPriorAnswerAndPreFillsFourInFinale() {
        val targets = listOf("CRANE", "SLATE", "BRICK", "GHOST", "PLANT")
        var state = WordGuessEngine.newHurdleGame(targetWords = targets)
        assertTrue(state.isHurdleMode)
        assertEquals(1, state.hurdleRound)
        assertEquals("CRANE", state.targetWord)
        assertEquals(0, state.currentRowIndex)
        assertEquals(6, state.guessesRemaining)

        // Round 1: solve CRANE
        "CRANE".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertTrue(state.isHurdleRoundCleared)
        assertFalse(state.isWon)
        assertEquals(listOf("CRANE"), state.hurdleSolvedAnswers)

        // Input is blocked while awaiting round transition
        val ignoredAppend = WordGuessEngine.appendLetter(state, 'A')
        assertEquals("", ignoredAppend.currentInput)

        // Advance to Round 2: CRANE opens Row 0, leaving 5 manual tries
        state = WordGuessEngine.advanceHurdleRound(state)
        assertFalse(state.isHurdleRoundCleared)
        assertEquals(2, state.hurdleRound)
        assertEquals("SLATE", state.targetWord)
        assertEquals(1, state.currentRowIndex)
        assertEquals(5, state.guessesRemaining)
        assertEquals("CRANE", state.rows[0].tiles.map { it.letter }.joinToString(""))
        assertTrue(state.rows[0].isSubmitted)

        // Round 2: solve SLATE -> Round 3 starts with SLATE only (not CRANE)
        "SLATE".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertTrue(state.isHurdleRoundCleared)
        state = WordGuessEngine.advanceHurdleRound(state)
        assertEquals(3, state.hurdleRound)
        assertEquals("BRICK", state.targetWord)
        assertEquals(1, state.currentRowIndex)
        assertEquals("SLATE", state.rows[0].tiles.map { it.letter }.joinToString(""))

        // Round 3: solve BRICK -> Round 4 opens with BRICK
        "BRICK".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        state = WordGuessEngine.advanceHurdleRound(state)
        assertEquals(4, state.hurdleRound)
        assertEquals("GHOST", state.targetWord)
        assertEquals(1, state.currentRowIndex)
        assertEquals("BRICK", state.rows[0].tiles.map { it.letter }.joinToString(""))

        // Round 4: solve GHOST -> Round 5 (finale) opens with all 4 solved words, 2 tries left
        "GHOST".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertTrue(state.isHurdleRoundCleared)
        state = WordGuessEngine.advanceHurdleRound(state)
        assertEquals(5, state.hurdleRound)
        assertEquals("PLANT", state.targetWord)
        assertEquals(4, state.currentRowIndex)
        assertEquals(2, state.guessesRemaining)
        assertEquals("CRANE", state.rows[0].tiles.map { it.letter }.joinToString(""))
        assertEquals("SLATE", state.rows[1].tiles.map { it.letter }.joinToString(""))
        assertEquals("BRICK", state.rows[2].tiles.map { it.letter }.joinToString(""))
        assertEquals("GHOST", state.rows[3].tiles.map { it.letter }.joinToString(""))
        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['L'])
        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['A'])
        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['N'])
        assertEquals(LetterEvaluation.CORRECT, state.keyboardStates['T'])

        // Win finale on 2nd try (Row 5)
        "SLOTH".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertFalse(state.isWon)
        assertFalse(state.isLost)
        assertEquals(5, state.currentRowIndex)
        assertEquals(1, state.guessesRemaining)

        "PLANT".forEach { state = WordGuessEngine.appendLetter(state, it) }
        state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        assertTrue(state.isWon)
        assertFalse(state.isLost)
        assertFalse(state.isHurdleRoundCleared)
        assertEquals(6, state.guessesUsed)
    }

    @Test
    fun hurdleModeFailsIfRoundFiveTwoTriesRunOutOrEarlierRoundFails() {
        val targets = listOf("CRANE", "SLATE", "BRICK", "GHOST", "PLANT")
        var state = WordGuessEngine.newHurdleGame(targetWords = targets)
        for (idx in 0..3) {
            targets[idx].forEach { state = WordGuessEngine.appendLetter(state, it) }
            state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
            state = WordGuessEngine.advanceHurdleRound(state)
        }
        assertEquals(5, state.hurdleRound)
        assertEquals(2, state.guessesRemaining)

        // Two wrong finale guesses lose the run
        repeat(2) {
            "AUDIO".forEach { state = WordGuessEngine.appendLetter(state, it) }
            state = (WordGuessEngine.submitGuess(state) as WordGuessSubmitResult.Success).nextState
        }
        assertTrue(state.isLost)
        assertFalse(state.isWon)

        // Failing Round 1 in 6 guesses also loses immediately
        var round1Fail = WordGuessEngine.newHurdleGame(targetWords = targets)
        repeat(6) {
            "AUDIO".forEach { round1Fail = WordGuessEngine.appendLetter(round1Fail, it) }
            round1Fail = (WordGuessEngine.submitGuess(round1Fail) as WordGuessSubmitResult.Success).nextState
        }
        assertTrue(round1Fail.isLost)
        assertFalse(round1Fail.isHurdleRoundCleared)
    }

    @Test
    fun hurdleModeRestoreHandlesMidRoundAndPendingAdvance() {
        val targets = listOf("CRANE", "SLATE", "BRICK", "GHOST", "PLANT")

        // Mid-Round 5 with 1 manual try already submitted + pending input
        val restoredMidRound5 = WordGuessEngine.restoreGame(
            WordGuessSavedGame(
                targetWord = "PLANT",
                submittedGuesses = listOf("CRANE", "SLATE", "BRICK", "GHOST", "AUDIO"),
                currentInput = "PL",
                isHardMode = false,
                timerSeconds = 95,
                isHurdleMode = true,
                hurdleRound = 5,
                hurdleTargetWords = targets,
                hurdleSolvedAnswers = listOf("CRANE", "SLATE", "BRICK", "GHOST"),
                pendingHurdleAdvance = false
            )
        )
        assertNotNull(restoredMidRound5)
        assertEquals(5, restoredMidRound5!!.hurdleRound)
        assertEquals(5, restoredMidRound5.currentRowIndex)
        assertEquals(1, restoredMidRound5.guessesRemaining)
        assertEquals("PL", restoredMidRound5.currentInput)

        // Saved right after clearing Round 2 during transition delay -> advances to Round 3
        val restoredPendingAdvance = WordGuessEngine.restoreGame(
            WordGuessSavedGame(
                targetWord = "SLATE",
                submittedGuesses = listOf("CRANE", "SLATE"),
                currentInput = "",
                isHardMode = false,
                timerSeconds = 40,
                isHurdleMode = true,
                hurdleRound = 2,
                hurdleTargetWords = targets,
                hurdleSolvedAnswers = listOf("CRANE", "SLATE"),
                pendingHurdleAdvance = true
            )
        )
        assertNotNull(restoredPendingAdvance)
        assertEquals(3, restoredPendingAdvance!!.hurdleRound)
        assertEquals("BRICK", restoredPendingAdvance.targetWord)
        assertEquals(1, restoredPendingAdvance.currentRowIndex)
        assertEquals("SLATE", restoredPendingAdvance.rows[0].tiles.map { it.letter }.joinToString(""))
    }
}
