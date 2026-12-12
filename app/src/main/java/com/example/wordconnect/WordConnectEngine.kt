package com.example.wordconnect

import kotlin.random.Random

enum class WordConnectDifficulty(val label: String) {
    PROGRESSIVE("Progressive"),
    FOUR_LETTERS("4 Letters"),
    FIVE_LETTERS("5 Letters"),
    SIX_LETTERS("6 Letters"),
    SEVEN_LETTERS("7 Letters"),
    EIGHT_LETTERS("8 Letters")
}

enum class WordOrientation {
    HORIZONTAL,
    VERTICAL
}

data class GridCoord(val row: Int, val col: Int)

data class PlacedWord(
    val word: String,
    val startRow: Int,
    val startCol: Int,
    val orientation: WordOrientation
) {
    fun cells(): List<Pair<GridCoord, Char>> = word.mapIndexed { index, ch ->
        val coord = when (orientation) {
            WordOrientation.HORIZONTAL -> GridCoord(startRow, startCol + index)
            WordOrientation.VERTICAL -> GridCoord(startRow + index, startCol)
        }
        coord to ch
    }

    fun coords(): List<GridCoord> = word.indices.map { index ->
        when (orientation) {
            WordOrientation.HORIZONTAL -> GridCoord(startRow, startCol + index)
            WordOrientation.VERTICAL -> GridCoord(startRow + index, startCol)
        }
    }
}

data class CrosswordPuzzle(
    val puzzleNumber: Int,
    val seedWord: String,
    val wheelLetters: List<Char>,
    val placedWords: List<PlacedWord>,
    val rows: Int,
    val cols: Int,
    val validBonusWords: Set<String>
) {
    val targetWords: Set<String> = placedWords.map { it.word }.toSet()

    val cellLetters: Map<GridCoord, Char> = buildMap {
        placedWords.forEach { placed ->
            placed.cells().forEach { (coord, ch) ->
                put(coord, ch)
            }
        }
    }
}

data class WordConnectGameState(
    val puzzle: CrosswordPuzzle,
    val wheelOrder: List<Int>,
    val foundWords: Set<String> = emptySet(),
    val revealedCells: Set<GridCoord> = emptySet(),
    val bonusWordsFound: List<String> = emptyList(),
    val hintsRemaining: Int = WordConnectEngine.DEFAULT_HINTS_PER_GAME,
    val bonusProgressTowardHint: Int = 0,
    val unlimitedHints: Boolean = false,
    val isWon: Boolean = false,
    val lastFoundWord: String? = null
) {
    val wordsRemaining: Int
        get() = (puzzle.targetWords.size - foundWords.size).coerceAtLeast(0)

    val orderedWheelLetters: List<Pair<Int, Char>>
        get() = wheelOrder.map { idx -> idx to puzzle.wheelLetters[idx] }
}

sealed class WordConnectSubmitResult {
    data class TargetWordFound(
        val word: String,
        val nextState: WordConnectGameState
    ) : WordConnectSubmitResult()

    data class BonusWordFound(
        val word: String,
        val earnedHint: Boolean,
        val nextState: WordConnectGameState
    ) : WordConnectSubmitResult()

    data class AlreadyFound(val word: String, val isBonus: Boolean) : WordConnectSubmitResult()
    data class Invalid(val word: String, val message: String) : WordConnectSubmitResult()
}

data class WordConnectSavedBoard(
    val puzzleNumber: Int,
    val difficulty: WordConnectDifficulty,
    val seedWord: String,
    val wheelOrder: List<Int>,
    val foundWords: Set<String>,
    val revealedCells: Set<GridCoord>,
    val bonusWordsFound: List<String>,
    val hintsRemaining: Int,
    val bonusProgressTowardHint: Int,
    val timerSeconds: Int,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val dailyChallengeSeed: Long = 0L
)

object WordConnectEngine {
    const val DEFAULT_HINTS_PER_GAME = 0
    const val BONUS_WORDS_PER_HINT = 3
    private const val MAX_GRID_ROWS = 11
    private const val MAX_GRID_COLS = 11

    fun createGame(
        puzzleNumber: Int,
        difficulty: WordConnectDifficulty,
        hintsRemaining: Int = DEFAULT_HINTS_PER_GAME,
        bonusProgressTowardHint: Int = 0,
        unlimitedHints: Boolean = false
    ): WordConnectGameState {
        val puzzle = generatePuzzle(puzzleNumber = puzzleNumber, difficulty = difficulty)
        val initialOrder = puzzle.wheelLetters.indices.toList()
        return WordConnectGameState(
            puzzle = puzzle,
            wheelOrder = initialOrder,
            hintsRemaining = hintsRemaining,
            bonusProgressTowardHint = bonusProgressTowardHint,
            unlimitedHints = unlimitedHints
        )
    }

    fun createDailyGame(
        dailySeed: Long,
        hintsRemaining: Int = DEFAULT_HINTS_PER_GAME,
        bonusProgressTowardHint: Int = 0,
        unlimitedHints: Boolean = false
    ): WordConnectGameState {
        val puzzle = generateDailyPuzzle(dailySeed = dailySeed)
        val initialOrder = puzzle.wheelLetters.indices.toList()
        return WordConnectGameState(
            puzzle = puzzle,
            wheelOrder = initialOrder,
            hintsRemaining = hintsRemaining,
            bonusProgressTowardHint = bonusProgressTowardHint,
            unlimitedHints = unlimitedHints
        )
    }

    fun restoreGame(
        saved: WordConnectSavedBoard,
        unlimitedHints: Boolean = false
    ): WordConnectGameState? {
        val puzzle = if (saved.dailyChallengeSeed != 0L) {
            generateDailyPuzzle(dailySeed = saved.dailyChallengeSeed)
        } else {
            generatePuzzle(
                puzzleNumber = saved.puzzleNumber,
                difficulty = saved.difficulty
            )
        }
        if (!puzzle.seedWord.equals(saved.seedWord, ignoreCase = true)) {
            return null
        }

        val expectedOrder = puzzle.wheelLetters.indices.toList()
        val validOrder = if (
            saved.wheelOrder.size == puzzle.wheelLetters.size &&
            saved.wheelOrder.sorted() == expectedOrder
        ) {
            saved.wheelOrder
        } else {
            expectedOrder
        }

        val validFoundWords = saved.foundWords
            .map { it.trim().uppercase() }
            .filterTo(mutableSetOf()) { it in puzzle.targetWords }

        val validRevealedCells = saved.revealedCells
            .filterTo(mutableSetOf()) { it in puzzle.cellLetters }

        puzzle.placedWords
            .filter { it.word in validFoundWords }
            .forEach { validRevealedCells.addAll(it.coords()) }

        val validBonusWords = saved.bonusWordsFound
            .map { it.trim().uppercase() }
            .distinct()
            .filter { it in puzzle.validBonusWords }

        val restored = reconcileRevealedWords(
            WordConnectGameState(
                puzzle = puzzle,
                wheelOrder = validOrder,
                foundWords = validFoundWords,
                revealedCells = validRevealedCells,
                bonusWordsFound = validBonusWords,
                hintsRemaining = saved.hintsRemaining.coerceAtLeast(0),
                bonusProgressTowardHint = saved.bonusProgressTowardHint.coerceIn(0, BONUS_WORDS_PER_HINT - 1),
                unlimitedHints = unlimitedHints
            )
        )
        return if (restored.isWon) null else restored
    }

    fun generatePuzzle(
        puzzleNumber: Int,
        difficulty: WordConnectDifficulty = WordConnectDifficulty.PROGRESSIVE
    ): CrosswordPuzzle {
        val safeNumber = puzzleNumber.coerceAtLeast(1)
        val seedPool = when (difficulty) {
            WordConnectDifficulty.FOUR_LETTERS -> WordConnectDictionary.SEEDS_4
            WordConnectDifficulty.FIVE_LETTERS -> WordConnectDictionary.SEEDS_5
            WordConnectDifficulty.SIX_LETTERS -> WordConnectDictionary.SEEDS_6
            WordConnectDifficulty.SEVEN_LETTERS -> WordConnectDictionary.SEEDS_7
            WordConnectDifficulty.EIGHT_LETTERS -> WordConnectDictionary.SEEDS_8
            WordConnectDifficulty.PROGRESSIVE -> when {
                safeNumber <= 2 -> WordConnectDictionary.SEEDS_4
                safeNumber <= 5 -> WordConnectDictionary.SEEDS_5
                safeNumber <= 9 -> WordConnectDictionary.SEEDS_6
                safeNumber <= 14 -> WordConnectDictionary.SEEDS_7
                else -> WordConnectDictionary.SEEDS_8
            }
        }

        val poolOffset = when (difficulty) {
            WordConnectDifficulty.PROGRESSIVE -> when {
                safeNumber <= 2 -> safeNumber - 1
                safeNumber <= 5 -> safeNumber - 3
                safeNumber <= 9 -> safeNumber - 6
                safeNumber <= 14 -> safeNumber - 10
                else -> safeNumber - 15
            }
            else -> safeNumber - 1
        }
        val seedIndex = ((poolOffset % seedPool.size) + seedPool.size) % seedPool.size
        val seedWord = seedPool[seedIndex]

        val targetCandidates = WordConnectDictionary.targetWordsFor(seedWord)
        val allSubWords = WordConnectDictionary.subWordsFor(seedWord)
        val desiredMaxWords = when (seedWord.length) {
            4 -> 5
            5 -> 7
            6 -> 9
            7 -> 10
            else -> 11
        }

        val primaryCandidates = if (targetCandidates.size >= 3) targetCandidates else allSubWords
        var placed = packBestCrossword(
            seedWord = seedWord,
            candidates = primaryCandidates,
            desiredMaxWords = desiredMaxWords,
            randomSeed = safeNumber * 31337L + seedWord.hashCode()
        )
        if (placed.size < 3 && primaryCandidates !== allSubWords) {
            placed = packBestCrossword(
                seedWord = seedWord,
                candidates = allSubWords,
                desiredMaxWords = desiredMaxWords,
                randomSeed = safeNumber * 31337L + seedWord.hashCode()
            )
        }

        val placedSet = placed.map { it.word }.toSet()
        val bonusWords = allSubWords.filterNot { it in placedSet }.toSet()

        val rng = Random(safeNumber * 9973L + seedWord.hashCode())
        val wheelLetters = seedWord.toList().shuffled(rng)

        val maxRow = placed.maxOfOrNull { pw ->
            pw.coords().maxOf { it.row }
        } ?: 0
        val maxCol = placed.maxOfOrNull { pw ->
            pw.coords().maxOf { it.col }
        } ?: 0

        return CrosswordPuzzle(
            puzzleNumber = safeNumber,
            seedWord = seedWord,
            wheelLetters = wheelLetters,
            placedWords = placed,
            rows = maxRow + 1,
            cols = maxCol + 1,
            validBonusWords = bonusWords
        )
    }

    fun generateDailyPuzzle(dailySeed: Long): CrosswordPuzzle {
        val pool = WordConnectDictionary.SEEDS_6 + WordConnectDictionary.SEEDS_7
        val rng = Random(dailySeed)
        val seedWord = pool[rng.nextInt(pool.size)]
        val targetCandidates = WordConnectDictionary.targetWordsFor(seedWord)
        val allSubWords = WordConnectDictionary.subWordsFor(seedWord)
        val desiredMaxWords = if (seedWord.length <= 6) 9 else 10

        val primaryCandidates = if (targetCandidates.size >= 3) targetCandidates else allSubWords
        var placed = packBestCrossword(
            seedWord = seedWord,
            candidates = primaryCandidates,
            desiredMaxWords = desiredMaxWords,
            randomSeed = dailySeed xor seedWord.hashCode().toLong()
        )
        if (placed.size < 3 && primaryCandidates !== allSubWords) {
            placed = packBestCrossword(
                seedWord = seedWord,
                candidates = allSubWords,
                desiredMaxWords = desiredMaxWords,
                randomSeed = dailySeed xor seedWord.hashCode().toLong()
            )
        }

        val placedSet = placed.map { it.word }.toSet()
        val bonusWords = allSubWords.filterNot { it in placedSet }.toSet()
        val wheelLetters = seedWord.toList().shuffled(Random(dailySeed + 9973L))

        val maxRow = placed.maxOfOrNull { pw -> pw.coords().maxOf { it.row } } ?: 0
        val maxCol = placed.maxOfOrNull { pw -> pw.coords().maxOf { it.col } } ?: 0

        return CrosswordPuzzle(
            puzzleNumber = 0,
            seedWord = seedWord,
            wheelLetters = wheelLetters,
            placedWords = placed,
            rows = maxRow + 1,
            cols = maxCol + 1,
            validBonusWords = bonusWords
        )
    }

    private fun packBestCrossword(
        seedWord: String,
        candidates: List<String>,
        desiredMaxWords: Int,
        randomSeed: Long
    ): List<PlacedWord> {
        val rng = Random(randomSeed)
        var bestLayout: List<PlacedWord> = emptyList()
        var bestScore = Int.MIN_VALUE

        val orderedPool = candidates.take(36)
        repeat(16) { attempt ->
            val attemptWords = buildList {
                add(seedWord)
                val rest = orderedPool.filter { it != seedWord }
                if (attempt == 0) {
                    addAll(rest)
                } else {
                    addAll(
                        rest.groupBy { it.length }
                            .toSortedMap(compareByDescending { it })
                            .values
                            .flatMap { it.shuffled(rng) }
                    )
                }
            }

            val layout = buildGreedyLayout(
                words = attemptWords,
                maxWords = desiredMaxWords,
                startVertical = attempt % 2 == 1
            )

            val score = scoreLayout(layout)
            if (score > bestScore) {
                bestScore = score
                bestLayout = layout
            }
        }

        return normalizeLayout(bestLayout)
    }

    private fun buildGreedyLayout(
        words: List<String>,
        maxWords: Int,
        startVertical: Boolean
    ): List<PlacedWord> {
        if (words.isEmpty()) return emptyList()

        val placed = mutableListOf<PlacedWord>()
        val grid = mutableMapOf<GridCoord, Char>()
        val cellOrientations = mutableMapOf<GridCoord, MutableSet<WordOrientation>>()

        val firstWord = words.first()
        val firstOrientation = if (startVertical) WordOrientation.VERTICAL else WordOrientation.HORIZONTAL
        val firstPlaced = PlacedWord(firstWord, 0, 0, firstOrientation)
        addWordToGrid(firstPlaced, placed, grid, cellOrientations)

        val remaining = words.drop(1).toMutableList()
        var progress = true
        while (progress && placed.size < maxWords && remaining.isNotEmpty()) {
            progress = false
            var bestCandidate: PlacedWord? = null
            var bestCandidateScore = Int.MIN_VALUE

            for (word in remaining) {
                val placements = findValidPlacements(word, placed, grid, cellOrientations)
                for (candidate in placements) {
                    val s = candidatePlacementScore(candidate, placed, grid)
                    if (s > bestCandidateScore) {
                        bestCandidateScore = s
                        bestCandidate = candidate
                    }
                }
                if (bestCandidate != null && word.length >= 4) {
                    break
                }
            }

            if (bestCandidate != null) {
                addWordToGrid(bestCandidate, placed, grid, cellOrientations)
                remaining.remove(bestCandidate.word)
                progress = true
            }
        }

        return placed
    }

    private fun findValidPlacements(
        word: String,
        placed: List<PlacedWord>,
        grid: Map<GridCoord, Char>,
        cellOrientations: Map<GridCoord, Set<WordOrientation>>
    ): List<PlacedWord> {
        val results = mutableListOf<PlacedWord>()
        val seen = HashSet<PlacedWord>()

        for (existing in placed) {
            val targetOrientation = when (existing.orientation) {
                WordOrientation.HORIZONTAL -> WordOrientation.VERTICAL
                WordOrientation.VERTICAL -> WordOrientation.HORIZONTAL
            }
            for ((existingCoord, existingChar) in existing.cells()) {
                for (i in word.indices) {
                    if (word[i] != existingChar) continue
                    val startRow = if (targetOrientation == WordOrientation.VERTICAL) {
                        existingCoord.row - i
                    } else {
                        existingCoord.row
                    }
                    val startCol = if (targetOrientation == WordOrientation.HORIZONTAL) {
                        existingCoord.col - i
                    } else {
                        existingCoord.col
                    }
                    val candidate = PlacedWord(word, startRow, startCol, targetOrientation)
                    if (candidate in seen) continue
                    if (isValidPlacement(candidate, grid, cellOrientations)) {
                        seen.add(candidate)
                        results.add(candidate)
                    }
                }
            }
        }
        return results
    }

    private fun isValidPlacement(
        candidate: PlacedWord,
        grid: Map<GridCoord, Char>,
        cellOrientations: Map<GridCoord, Set<WordOrientation>>
    ): Boolean {
        val dr = if (candidate.orientation == WordOrientation.VERTICAL) 1 else 0
        val dc = if (candidate.orientation == WordOrientation.HORIZONTAL) 1 else 0

        // Cell immediately before start and after end must be empty
        val beforeCoord = GridCoord(candidate.startRow - dr, candidate.startCol - dc)
        val afterCoord = GridCoord(
            candidate.startRow + dr * candidate.word.length,
            candidate.startCol + dc * candidate.word.length
        )
        if (beforeCoord in grid || afterCoord in grid) return false

        var intersections = 0
        val coords = candidate.coords()

        for (i in candidate.word.indices) {
            val coord = coords[i]
            val ch = candidate.word[i]
            val existingChar = grid[coord]

            if (existingChar != null) {
                if (existingChar != ch) return false
                val existingDirs = cellOrientations[coord].orEmpty()
                if (candidate.orientation in existingDirs) return false
                intersections++
            } else {
                // Non-intersecting cells must have empty perpendicular neighbors
                val perp1 = GridCoord(coord.row - dc, coord.col - dr)
                val perp2 = GridCoord(coord.row + dc, coord.col + dr)
                if (perp1 in grid || perp2 in grid) return false
            }
        }

        if (intersections == 0) return false

        // Keep layout compact inside viewport bounds
        val allRows = grid.keys.map { it.row } + coords.map { it.row }
        val allCols = grid.keys.map { it.col } + coords.map { it.col }
        val spanRows = (allRows.max() - allRows.min()) + 1
        val spanCols = (allCols.max() - allCols.min()) + 1
        return spanRows <= MAX_GRID_ROWS && spanCols <= MAX_GRID_COLS
    }

    private fun addWordToGrid(
        placedWord: PlacedWord,
        placed: MutableList<PlacedWord>,
        grid: MutableMap<GridCoord, Char>,
        cellOrientations: MutableMap<GridCoord, MutableSet<WordOrientation>>
    ) {
        placed.add(placedWord)
        for ((coord, ch) in placedWord.cells()) {
            grid[coord] = ch
            cellOrientations.getOrPut(coord) { mutableSetOf() }.add(placedWord.orientation)
        }
    }

    private fun candidatePlacementScore(
        candidate: PlacedWord,
        placed: List<PlacedWord>,
        grid: Map<GridCoord, Char>
    ): Int {
        val coords = candidate.coords()
        val intersections = coords.count { it in grid }
        val allRows = grid.keys.map { it.row } + coords.map { it.row }
        val allCols = grid.keys.map { it.col } + coords.map { it.col }
        val spanRows = (allRows.max() - allRows.min()) + 1
        val spanCols = (allCols.max() - allCols.min()) + 1
        val area = spanRows * spanCols
        val balancePenalty = kotlin.math.abs(spanRows - spanCols) * 3
        val hCount = placed.count { it.orientation == WordOrientation.HORIZONTAL }
        val vCount = placed.size - hCount
        val orientationBonus = if (
            (candidate.orientation == WordOrientation.HORIZONTAL && hCount < vCount) ||
            (candidate.orientation == WordOrientation.VERTICAL && vCount < hCount)
        ) 8 else 0
        return (intersections * 35) + (candidate.word.length * 10) + orientationBonus - area - balancePenalty
    }

    private fun scoreLayout(layout: List<PlacedWord>): Int {
        if (layout.isEmpty()) return Int.MIN_VALUE
        val allCoords = layout.flatMap { it.coords() }
        val minR = allCoords.minOf { it.row }
        val maxR = allCoords.maxOf { it.row }
        val minC = allCoords.minOf { it.col }
        val maxC = allCoords.maxOf { it.col }
        val area = (maxR - minR + 1) * (maxC - minC + 1)
        val intersections = allCoords.size - allCoords.toSet().size
        return (layout.size * 120) + (intersections * 30) - area
    }

    private fun normalizeLayout(layout: List<PlacedWord>): List<PlacedWord> {
        if (layout.isEmpty()) return emptyList()
        val minRow = layout.flatMap { it.coords() }.minOf { it.row }
        val minCol = layout.flatMap { it.coords() }.minOf { it.col }
        return layout.map { pw ->
            pw.copy(
                startRow = pw.startRow - minRow,
                startCol = pw.startCol - minCol
            )
        }
    }

    fun shuffleWheel(state: WordConnectGameState, random: Random = Random.Default): WordConnectGameState {
        if (state.wheelOrder.size <= 1) return state
        var next = state.wheelOrder.shuffled(random)
        var guard = 0
        while (next == state.wheelOrder && guard < 6) {
            next = state.wheelOrder.shuffled(random)
            guard++
        }
        return state.copy(wheelOrder = next)
    }

    fun submitWord(state: WordConnectGameState, rawWord: String): WordConnectSubmitResult {
        if (state.isWon) {
            return WordConnectSubmitResult.Invalid(rawWord, "Puzzle already solved!")
        }
        val word = rawWord.trim().uppercase()
        if (word.length < 3) {
            return WordConnectSubmitResult.Invalid(word, "Too short")
        }

        if (word in state.foundWords) {
            return WordConnectSubmitResult.AlreadyFound(word, isBonus = false)
        }
        if (word in state.bonusWordsFound) {
            return WordConnectSubmitResult.AlreadyFound(word, isBonus = true)
        }

        val matchingPlaced = state.puzzle.placedWords.firstOrNull { it.word == word }
        if (matchingPlaced != null) {
            val nextRevealed = state.revealedCells + matchingPlaced.coords()
            val updatedState = reconcileRevealedWords(
                state.copy(
                    revealedCells = nextRevealed,
                    foundWords = state.foundWords + word,
                    lastFoundWord = word
                )
            )
            return WordConnectSubmitResult.TargetWordFound(word = word, nextState = updatedState)
        }

        if (word in state.puzzle.validBonusWords) {
            val newBonusList = state.bonusWordsFound + word
            val rawProgress = state.bonusProgressTowardHint + 1
            val earnedHint = rawProgress >= BONUS_WORDS_PER_HINT
            val nextProgress = if (earnedHint) rawProgress % BONUS_WORDS_PER_HINT else rawProgress
            val nextHints = if (earnedHint) state.hintsRemaining + 1 else state.hintsRemaining

            val updatedState = state.copy(
                bonusWordsFound = newBonusList,
                bonusProgressTowardHint = nextProgress,
                hintsRemaining = nextHints,
                lastFoundWord = null
            )
            return WordConnectSubmitResult.BonusWordFound(
                word = word,
                earnedHint = earnedHint,
                nextState = updatedState
            )
        }

        return WordConnectSubmitResult.Invalid(word, "Not in word list")
    }

    fun useRandomHint(state: WordConnectGameState, random: Random = Random.Default): WordConnectGameState? {
        if (state.isWon) return null
        if (!state.unlimitedHints && state.hintsRemaining <= 0) return null

        val unrevealedCells = state.puzzle.cellLetters.keys.filterNot { it in state.revealedCells }
        if (unrevealedCells.isEmpty()) return null

        // Prefer revealing a cell in an unfound word with fewest unrevealed letters
        val targetWord = state.puzzle.placedWords
            .filter { it.word !in state.foundWords }
            .minByOrNull { pw -> pw.coords().count { it !in state.revealedCells } }

        val candidateCells = targetWord?.coords()?.filter { it !in state.revealedCells }
            ?.takeIf { it.isNotEmpty() } ?: unrevealedCells

        val chosen = candidateCells[random.nextInt(candidateCells.size)]
        return applyHintReveal(state, chosen)
    }

    private fun applyHintReveal(state: WordConnectGameState, coord: GridCoord): WordConnectGameState {
        val nextHints = if (state.unlimitedHints) state.hintsRemaining else (state.hintsRemaining - 1).coerceAtLeast(0)
        val nextState = state.copy(
            revealedCells = state.revealedCells + coord,
            hintsRemaining = nextHints,
            lastFoundWord = null
        )
        return reconcileRevealedWords(nextState)
    }

    private fun reconcileRevealedWords(state: WordConnectGameState): WordConnectGameState {
        val completedWords = state.puzzle.placedWords
            .filter { pw -> pw.coords().all { it in state.revealedCells } }
            .map { it.word }
            .toSet()
        val mergedFound = state.foundWords + completedWords
        val won = mergedFound.containsAll(state.puzzle.targetWords)
        return state.copy(
            foundWords = mergedFound,
            isWon = won
        )
    }
}
