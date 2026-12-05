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
}
