package com.example.wordguess

import com.example.common.DailyChallengeSeeds
import com.example.home.GameDestination
import kotlin.random.Random

enum class WordGuessMode(
    val isHardMode: Boolean,
    val isHurdleMode: Boolean,
    val label: String
) {
    STANDARD(isHardMode = false, isHurdleMode = false, label = "Standard"),
    HARD(isHardMode = true, isHurdleMode = false, label = "Hard"),
    HURDLE(isHardMode = false, isHurdleMode = true, label = "Hurdle");

    companion object {
        fun fromHardMode(isHardMode: Boolean): WordGuessMode = if (isHardMode) HARD else STANDARD

        fun fromStorageKey(name: String?): WordGuessMode? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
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
    val isHurdleMode: Boolean = false,
    val hurdleRound: Int = 1,
    val hurdleTargetWords: List<String> = emptyList(),
    val hurdleSolvedAnswers: List<String> = emptyList(),
    val isHurdleRoundCleared: Boolean = false,
    val isWon: Boolean = false,
    val isLost: Boolean = false,
    val keyboardStates: Map<Char, LetterEvaluation> = emptyMap()
) {
    val activeMode: WordGuessMode
        get() = when {
            isHurdleMode -> WordGuessMode.HURDLE
            isHardMode -> WordGuessMode.HARD
            else -> WordGuessMode.STANDARD
        }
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
    val timerSeconds: Int,
    val isHurdleMode: Boolean = false,
    val hurdleRound: Int = 1,
    val hurdleTargetWords: List<String> = emptyList(),
    val hurdleSolvedAnswers: List<String> = emptyList(),
    val pendingHurdleAdvance: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

object WordGuessEngine {
    const val WORD_LENGTH = 5
    const val MAX_GUESSES = 6
    const val HURDLE_ROUNDS = 5

    fun dailyTargetWord(epochDay: Long): String {
        val seed = DailyChallengeSeeds.seedFor(epochDay, GameDestination.WORD_GUESS, "SINGLE")
        return WordGuessDictionary.randomAnswer(Random(seed))
    }

    fun dailyHurdleTargets(epochDay: Long): List<String> {
        val seed = DailyChallengeSeeds.seedFor(epochDay, GameDestination.WORD_GUESS, "HURDLE")
        return pickHurdleTargets(Random(seed))
    }

    fun pickHurdleTargets(random: Random = Random.Default): List<String> {
        return WordGuessDictionary.ANSWERS.shuffled(random).take(HURDLE_ROUNDS)
    }

    fun newGame(
        isHardMode: Boolean = false,
        targetWord: String = WordGuessDictionary.randomAnswer()
    ): WordGuessGameState {
        return WordGuessGameState(
            targetWord = targetWord.uppercase(),
            rows = List(MAX_GUESSES) { WordGuessRow() },
            currentRowIndex = 0,
            currentInput = "",
            isHardMode = isHardMode,
            isHurdleMode = false
        )
    }

    fun newHurdleGame(
        targetWords: List<String> = pickHurdleTargets(),
        random: Random = Random.Default
    ): WordGuessGameState {
        val normalizedTargets = normalizeHurdleTargets(targetWords, random)
        return WordGuessGameState(
            targetWord = normalizedTargets.first(),
            rows = List(MAX_GUESSES) { WordGuessRow() },
            currentRowIndex = 0,
            currentInput = "",
            isHardMode = false,
            isHurdleMode = true,
            hurdleRound = 1,
            hurdleTargetWords = normalizedTargets,
            hurdleSolvedAnswers = emptyList(),
            isHurdleRoundCleared = false
        )
    }

    private fun normalizeHurdleTargets(
        rawTargets: List<String>,
        random: Random = Random.Default
    ): List<String> {
        val cleaned = rawTargets
            .map { it.trim().uppercase() }
            .filter { it.length == WORD_LENGTH && it.all { ch -> ch in 'A'..'Z' } }
            .distinct()
            .toMutableList()
        while (cleaned.size < HURDLE_ROUNDS) {
            val candidate = WordGuessDictionary.randomAnswer(random)
            if (candidate !in cleaned) {
                cleaned.add(candidate)
            }
        }
        return cleaned.take(HURDLE_ROUNDS)
    }

    fun carryOverGuessesForRound(round: Int, solvedAnswers: List<String>): List<String> {
        return when {
            round <= 1 -> emptyList()
            round >= HURDLE_ROUNDS -> solvedAnswers.take(HURDLE_ROUNDS - 1)
            else -> listOfNotNull(solvedAnswers.getOrNull(round - 2))
        }
    }

    fun advanceHurdleRound(state: WordGuessGameState): WordGuessGameState {
        if (!state.isHurdleMode || !state.isHurdleRoundCleared || state.hurdleRound >= HURDLE_ROUNDS) {
            return state
        }
        val nextRound = state.hurdleRound + 1
        val targets = if (state.hurdleTargetWords.size == HURDLE_ROUNDS) {
            state.hurdleTargetWords
        } else {
            normalizeHurdleTargets(state.hurdleTargetWords)
        }
        val nextTarget = targets[nextRound - 1]
        val carryOver = carryOverGuessesForRound(nextRound, state.hurdleSolvedAnswers)
        return buildPrefilledRoundState(
            targetWord = nextTarget,
            hurdleRound = nextRound,
            hurdleTargetWords = targets,
            hurdleSolvedAnswers = state.hurdleSolvedAnswers,
            prefilledGuesses = carryOver
        )
    }

    private fun buildPrefilledRoundState(
        targetWord: String,
        hurdleRound: Int,
        hurdleTargetWords: List<String>,
        hurdleSolvedAnswers: List<String>,
        prefilledGuesses: List<String>
    ): WordGuessGameState {
        val rows = MutableList(MAX_GUESSES) { WordGuessRow() }
        val keyboard = mutableMapOf<Char, LetterEvaluation>()

        val capped = prefilledGuesses.take(MAX_GUESSES - 1)
        capped.forEachIndexed { idx, rawGuess ->
            val guess = rawGuess.trim().uppercase()
            val evals = evaluateGuess(guess, targetWord)
            rows[idx] = WordGuessRow(
                tiles = guess.indices.map { col ->
                    WordGuessTile(letter = guess[col], evaluation = evals[col])
                },
                isSubmitted = true
            )
            for (i in 0 until WORD_LENGTH) {
                val ch = guess[i]
                val eval = evals[i]
                val existing = keyboard[ch] ?: LetterEvaluation.EMPTY
                if (eval.priority > existing.priority) {
                    keyboard[ch] = eval
                }
            }
        }

        return WordGuessGameState(
            targetWord = targetWord,
            rows = rows,
            currentRowIndex = capped.size,
            currentInput = "",
            isHardMode = false,
            isHurdleMode = true,
            hurdleRound = hurdleRound,
            hurdleTargetWords = hurdleTargetWords,
            hurdleSolvedAnswers = hurdleSolvedAnswers,
            isHurdleRoundCleared = false,
            isWon = false,
            isLost = false,
            keyboardStates = keyboard
        )
    }

    fun restoreGame(
        saved: WordGuessSavedGame,
        validWords: Set<String> = WordGuessDictionary.ALL_VALID_GUESSES
    ): WordGuessGameState? {
        val target = saved.targetWord.trim().uppercase()
        if (target.length != WORD_LENGTH || !target.all { it in 'A'..'Z' }) return null

        if (saved.isHurdleMode) {
            if (saved.hurdleTargetWords.size != HURDLE_ROUNDS) return null
            val targets = saved.hurdleTargetWords.map { it.trim().uppercase() }
            if (targets.any { it.length != WORD_LENGTH || !it.all { ch -> ch in 'A'..'Z' } }) return null
            val round = saved.hurdleRound.coerceIn(1, HURDLE_ROUNDS)
            if (targets[round - 1] != target) return null

            val solved = saved.hurdleSolvedAnswers.map { it.trim().uppercase() }
            if (solved.any { it.length != WORD_LENGTH || !it.all { ch -> ch in 'A'..'Z' } }) return null
            if (saved.pendingHurdleAdvance) {
                if (round >= HURDLE_ROUNDS || solved.size < round) return null
                val clearedState = WordGuessGameState(
                    targetWord = target,
                    isHurdleMode = true,
                    hurdleRound = round,
                    hurdleTargetWords = targets,
                    hurdleSolvedAnswers = solved,
                    isHurdleRoundCleared = true
                )
                return advanceHurdleRound(clearedState)
            }
            if (solved.size != round - 1) return null

            var state = WordGuessGameState(
                targetWord = target,
                rows = List(MAX_GUESSES) { WordGuessRow() },
                currentRowIndex = 0,
                currentInput = "",
                isHardMode = false,
                isHurdleMode = true,
                hurdleRound = round,
                hurdleTargetWords = targets,
                hurdleSolvedAnswers = solved
            )
            for (rawGuess in saved.submittedGuesses.take(MAX_GUESSES)) {
                val guess = rawGuess.trim().uppercase()
                if (guess.length != WORD_LENGTH || !guess.all { it in 'A'..'Z' }) return null
                for (ch in guess) {
                    state = appendLetter(state, ch)
                }
                when (val result = submitGuess(state = state, validWords = validWords + guess)) {
                    is WordGuessSubmitResult.Success -> {
                        state = result.nextState
                        if (state.isGameOver) return null
                        if (state.isHurdleRoundCleared) {
                            return if (round < HURDLE_ROUNDS) advanceHurdleRound(state) else null
                        }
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
        if (state.isGameOver || state.isHurdleRoundCleared) return state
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
        if (state.isGameOver || state.isHurdleRoundCleared) return state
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
        if (state.isGameOver || state.isHurdleRoundCleared) {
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

        val solvedWord = evaluations.all { it == LetterEvaluation.CORRECT }
        val nextRow = state.currentRowIndex + 1
        val lost = !solvedWord && nextRow >= MAX_GUESSES

        val isHurdleRoundCleared = solvedWord && state.isHurdleMode && state.hurdleRound < HURDLE_ROUNDS
        val won = solvedWord && (!state.isHurdleMode || state.hurdleRound >= HURDLE_ROUNDS)
        val updatedSolvedAnswers = if (solvedWord && state.isHurdleMode) {
            state.hurdleSolvedAnswers + state.targetWord
        } else {
            state.hurdleSolvedAnswers
        }

        return WordGuessSubmitResult.Success(
            state.copy(
                rows = updatedRows,
                currentRowIndex = if (solvedWord || lost) state.currentRowIndex else nextRow,
                currentInput = "",
                hurdleSolvedAnswers = updatedSolvedAnswers,
                isHurdleRoundCleared = isHurdleRoundCleared,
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
