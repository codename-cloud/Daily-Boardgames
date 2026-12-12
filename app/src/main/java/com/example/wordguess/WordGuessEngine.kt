package com.example.wordguess

enum class WordGuessMode(val isHardMode: Boolean, val label: String) {
    STANDARD(false, "Standard"),
    HARD(true, "Hard");

    companion object {
        fun fromHardMode(isHardMode: Boolean): WordGuessMode = if (isHardMode) HARD else STANDARD
    }
}

enum class LetterEvaluation {
    EMPTY,
    TYPED,
    ABSENT,
    PRESENT,
    CORRECT;

    val priority: Int
        get() = when (this) {
            EMPTY -> 0
            TYPED -> 1
            ABSENT -> 2
            PRESENT -> 3
            CORRECT -> 4
        }
}

data class WordGuessTile(
    val letter: Char? = null,
    val evaluation: LetterEvaluation = LetterEvaluation.EMPTY
)

data class WordGuessRow(
    val tiles: List<WordGuessTile> = List(WordGuessEngine.WORD_LENGTH) { WordGuessTile() },
    val isSubmitted: Boolean = false
)

data class WordGuessGameState(
    val targetWord: String = "CRANE",
    val rows: List<WordGuessRow> = List(WordGuessEngine.MAX_GUESSES) { WordGuessRow() },
    val currentRowIndex: Int = 0,
    val currentInput: String = "",
    val isHardMode: Boolean = false,
    val isWon: Boolean = false,
    val isLost: Boolean = false,
    val keyboardStates: Map<Char, LetterEvaluation> = emptyMap()
) {
    val isGameOver: Boolean get() = isWon || isLost
    val guessesUsed: Int get() = rows.count { it.isSubmitted }
    val guessesRemaining: Int get() = (WordGuessEngine.MAX_GUESSES - guessesUsed).coerceAtLeast(0)
}

sealed interface WordGuessSubmitResult {
    data class Success(val nextState: WordGuessGameState) : WordGuessSubmitResult
    data class Invalid(val message: String) : WordGuessSubmitResult
}

data class WordGuessSavedGame(
    val targetWord: String,
    val submittedGuesses: List<String>,
    val currentInput: String,
    val isHardMode: Boolean,
    val timerSeconds: Int
)

object WordGuessEngine {
    const val WORD_LENGTH = 5
    const val MAX_GUESSES = 6

    fun newGame(
        isHardMode: Boolean = false,
        targetWord: String = WordGuessDictionary.randomAnswer()
    ): WordGuessGameState {
        return WordGuessGameState(
            targetWord = targetWord.uppercase(),
            rows = List(MAX_GUESSES) { WordGuessRow() },
            currentRowIndex = 0,
            currentInput = "",
            isHardMode = isHardMode
        )
    }

    fun restoreGame(
        saved: WordGuessSavedGame,
        validWords: Set<String> = WordGuessDictionary.ALL_VALID_GUESSES
    ): WordGuessGameState? {
        val target = saved.targetWord.trim().uppercase()
        if (target.length != WORD_LENGTH || !target.all { it in 'A'..'Z' }) return null

        var state = newGame(isHardMode = saved.isHardMode, targetWord = target)
        for (rawGuess in saved.submittedGuesses.take(MAX_GUESSES)) {
            val guess = rawGuess.trim().uppercase()
            if (guess.length != WORD_LENGTH || !guess.all { it in 'A'..'Z' }) return null
            for (ch in guess) {
                state = appendLetter(state, ch)
            }
            val result = submitGuess(
                state = state,
                validWords = validWords + guess
            )
            when (result) {
                is WordGuessSubmitResult.Success -> {
                    state = result.nextState
                    if (state.isGameOver) return null
                }
                is WordGuessSubmitResult.Invalid -> return null
            }
        }

        val pendingInput = saved.currentInput.trim().uppercase().take(WORD_LENGTH)
        for (ch in pendingInput) {
            state = appendLetter(state, ch)
        }
        return if (state.isGameOver) null else state
    }

    fun evaluateGuess(guess: String, target: String): List<LetterEvaluation> {
        val g = guess.uppercase()
        val t = target.uppercase()
        require(g.length == WORD_LENGTH && t.length == WORD_LENGTH) {
            "Guess and target must each be $WORD_LENGTH letters"
        }

        val result = MutableList(WORD_LENGTH) { LetterEvaluation.ABSENT }
        val remainingCounts = IntArray(26)

        // Pass 1: exact positional matches (Green)
        for (i in 0 until WORD_LENGTH) {
            if (g[i] == t[i]) {
                result[i] = LetterEvaluation.CORRECT
            } else {
                val idx = t[i] - 'A'
                if (idx in 0 until 26) remainingCounts[idx]++
            }
        }

        // Pass 2: present elsewhere matches (Yellow) respecting duplicate counts
        for (i in 0 until WORD_LENGTH) {
            if (result[i] == LetterEvaluation.CORRECT) continue
            val idx = g[i] - 'A'
            if (idx in 0 until 26 && remainingCounts[idx] > 0) {
                result[i] = LetterEvaluation.PRESENT
                remainingCounts[idx]--
            }
        }

        return result
    }

    fun appendLetter(state: WordGuessGameState, letter: Char): WordGuessGameState {
        if (state.isGameOver) return state
        val upper = letter.uppercaseChar()
        if (upper !in 'A'..'Z') return state
        if (state.currentInput.length >= WORD_LENGTH) return state

        val nextInput = state.currentInput + upper
        val updatedRows = state.rows.mapIndexed { idx, row ->
            if (idx == state.currentRowIndex) buildActiveRow(nextInput) else row
        }
        return state.copy(currentInput = nextInput, rows = updatedRows)
    }

    fun deleteLetter(state: WordGuessGameState): WordGuessGameState {
        if (state.isGameOver) return state
        if (state.currentInput.isEmpty()) return state

        val nextInput = state.currentInput.dropLast(1)
        val updatedRows = state.rows.mapIndexed { idx, row ->
            if (idx == state.currentRowIndex) buildActiveRow(nextInput) else row
        }
        return state.copy(currentInput = nextInput, rows = updatedRows)
    }

    fun validateHardMode(guess: String, priorRows: List<WordGuessRow>): String? {
        val submitted = priorRows.filter { it.isSubmitted }
        if (submitted.isEmpty()) return null

        // Check exact green positions first
        for (row in submitted) {
            for (i in 0 until WORD_LENGTH) {
                val tile = row.tiles[i]
                val expected = tile.letter
                if (tile.evaluation == LetterEvaluation.CORRECT && expected != null && guess[i] != expected) {
                    return "${ordinalLabel(i + 1)} letter must be $expected"
                }
            }
        }

        // Check required minimum letter counts (yellow + green)
        val requiredCounts = mutableMapOf<Char, Int>()
        for (row in submitted) {
            val rowCounts = mutableMapOf<Char, Int>()
            for (tile in row.tiles) {
                val ch = tile.letter ?: continue
                if (tile.evaluation == LetterEvaluation.CORRECT || tile.evaluation == LetterEvaluation.PRESENT) {
                    rowCounts[ch] = (rowCounts[ch] ?: 0) + 1
                }
            }
            for ((ch, count) in rowCounts) {
                requiredCounts[ch] = maxOf(requiredCounts[ch] ?: 0, count)
            }
        }

        for ((ch, needed) in requiredCounts) {
            val actual = guess.count { it == ch }
            if (actual < needed) {
                return if (needed == 1) {
                    "Guess must contain $ch"
                } else {
                    "Guess must contain $needed ${ch}'s"
                }
            }
        }

        return null
    }

    fun submitGuess(
        state: WordGuessGameState,
        validWords: Set<String> = WordGuessDictionary.ALL_VALID_GUESSES
    ): WordGuessSubmitResult {
        if (state.isGameOver) {
            return WordGuessSubmitResult.Invalid("Game is already finished")
        }
        val guess = state.currentInput.uppercase()
        if (guess.length < WORD_LENGTH) {
            return WordGuessSubmitResult.Invalid("Not enough letters")
        }
        if (guess !in validWords) {
            return WordGuessSubmitResult.Invalid("Not in word list")
        }
        if (state.isHardMode) {
            val hardModeViolation = validateHardMode(guess, state.rows.take(state.currentRowIndex))
            if (hardModeViolation != null) {
                return WordGuessSubmitResult.Invalid(hardModeViolation)
            }
        }

        val evaluations = evaluateGuess(guess, state.targetWord)
        val evaluatedRow = WordGuessRow(
            tiles = guess.indices.map { i ->
                WordGuessTile(letter = guess[i], evaluation = evaluations[i])
            },
            isSubmitted = true
        )

        val updatedRows = state.rows.mapIndexed { idx, row ->
            if (idx == state.currentRowIndex) evaluatedRow else row
        }

        val updatedKeyboard = state.keyboardStates.toMutableMap()
        for (i in 0 until WORD_LENGTH) {
            val ch = guess[i]
            val eval = evaluations[i]
            val existing = updatedKeyboard[ch] ?: LetterEvaluation.EMPTY
            if (eval.priority > existing.priority) {
                updatedKeyboard[ch] = eval
            }
        }

        val won = evaluations.all { it == LetterEvaluation.CORRECT }
        val nextRow = state.currentRowIndex + 1
        val lost = !won && nextRow >= MAX_GUESSES

        return WordGuessSubmitResult.Success(
            state.copy(
                rows = updatedRows,
                currentRowIndex = if (won || lost) state.currentRowIndex else nextRow,
                currentInput = "",
                isWon = won,
                isLost = lost,
                keyboardStates = updatedKeyboard
            )
        )
    }

    fun winCompliment(guessesUsed: Int): String = when (guessesUsed) {
        1 -> "Genius!"
        2 -> "Magnificent!"
        3 -> "Impressive!"
        4 -> "Splendid!"
        5 -> "Great!"
        else -> "Phew!"
    }

    private fun buildActiveRow(input: String): WordGuessRow {
        val tiles = List(WORD_LENGTH) { index ->
            val ch = input.getOrNull(index)
            if (ch != null) {
                WordGuessTile(letter = ch, evaluation = LetterEvaluation.TYPED)
            } else {
                WordGuessTile(letter = null, evaluation = LetterEvaluation.EMPTY)
            }
        }
        return WordGuessRow(tiles = tiles, isSubmitted = false)
    }

    private fun ordinalLabel(n: Int): String = when (n) {
        1 -> "1st"
        2 -> "2nd"
        3 -> "3rd"
        else -> "${n}th"
    }
}
