package com.example.nonogram

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.Handedness
import com.example.common.HapticManager
import com.example.common.MAX_GAME_TIMER_SECONDS
import com.example.common.SoundManager
import com.example.common.launchElapsedTimer
import com.example.home.GameDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class NonogramCompletionBurst(
    val id: Long,
    val originRow: Int,
    val originCol: Int,
    val completedRows: Set<Int> = emptySet(),
    val completedCols: Set<Int> = emptySet()
) {
    val hasAny: Boolean
        get() = completedRows.isNotEmpty() || completedCols.isNotEmpty()

    fun containsCell(row: Int, col: Int): Boolean {
        return row in completedRows || col in completedCols
    }
}

internal fun detectNewlyCompletedNonogramLines(
    puzzle: NonogramPuzzle,
    previousGrid: List<List<NonogramCellState>>,
    updatedGrid: List<List<NonogramCellState>>,
    previousRowTokens: List<List<NonogramClueToken>>,
    updatedRowTokens: List<List<NonogramClueToken>>,
    previousColTokens: List<List<NonogramClueToken>>,
    updatedColTokens: List<List<NonogramClueToken>>,
    touchedRow: Int,
    touchedCol: Int,
    burstId: Long
): NonogramCompletionBurst? {
    val size = puzzle.size
    if (size == 0 || previousGrid.size != size || updatedGrid.size != size) return null
    if (touchedRow !in 0 until size || touchedCol !in 0 until size) return null

    val completedRows = mutableSetOf<Int>()
    for (r in 0 until size) {
        val isZeroClue = puzzle.rowClues.getOrNull(r) == listOf(0)
        val newlyCompleted = if (isZeroClue) {
            val wasSatisfied = previousRowTokens.getOrNull(r)?.all { it.isSatisfied } == true
            val nowSatisfied = updatedRowTokens.getOrNull(r)?.all { it.isSatisfied } == true
            !wasSatisfied && nowSatisfied
        } else {
            val wasSolved = NonogramEngine.isLineCompleteCorrectly(puzzle.solution[r], previousGrid[r])
            val nowSolved = NonogramEngine.isLineCompleteCorrectly(puzzle.solution[r], updatedGrid[r])
            !wasSolved && nowSolved
        }
        if (newlyCompleted) completedRows.add(r)
    }

    val completedCols = mutableSetOf<Int>()
    for (c in 0 until size) {
        val isZeroClue = puzzle.colClues.getOrNull(c) == listOf(0)
        val newlyCompleted = if (isZeroClue) {
            val wasSatisfied = previousColTokens.getOrNull(c)?.all { it.isSatisfied } == true
            val nowSatisfied = updatedColTokens.getOrNull(c)?.all { it.isSatisfied } == true
            !wasSatisfied && nowSatisfied
        } else {
            val solCol = List(size) { r -> puzzle.solution[r][c] }
            val prevCol = List(size) { r -> previousGrid[r][c] }
            val nextCol = List(size) { r -> updatedGrid[r][c] }
            val wasSolved = NonogramEngine.isLineCompleteCorrectly(solCol, prevCol)
            val nowSolved = NonogramEngine.isLineCompleteCorrectly(solCol, nextCol)
            !wasSolved && nowSolved
        }
        if (newlyCompleted) completedCols.add(c)
    }

    val burst = NonogramCompletionBurst(
        id = burstId,
        originRow = touchedRow,
        originCol = touchedCol,
        completedRows = completedRows,
        completedCols = completedCols
    )
    return if (burst.hasAny) burst else null
}

data class NonogramUiState(
    val difficulty: NonogramDifficulty = NonogramDifficulty.EASY,
    val puzzle: NonogramPuzzle? = null,
    val playerGrid: List<List<NonogramCellState>> = emptyList(),
    val rowClueTokens: List<List<NonogramClueToken>> = emptyList(),
    val colClueTokens: List<List<NonogramClueToken>> = emptyList(),
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val mistakes: Int = 0,
    val resetCount: Int = 0,
    val showMistakeResetBanner: Boolean = false,
    val remainingCellsToFill: Int = 0,
    val activeTool: NonogramTool = NonogramTool.FILL,
    val checkMistakes: Boolean = true,
    val autoCrossLines: Boolean = true,
    val dragToFill: Boolean = false,
    val hintsUsed: Int = 0,
    val highlightedCoord: Pair<Int, Int>? = null,
    val errorFlashCoord: Pair<Int, Int>? = null,
    val completionBurst: NonogramCompletionBurst? = null,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val swapTools: Boolean = false,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: Map<NonogramDifficulty, NonogramStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class NonogramViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = NonogramStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private var timerJob: Job? = null
    private var generationJob: Job? = null
    private var errorFlashJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false
    private var nextBurstId = 1L

    private var activeStrokeAction: NonogramStrokeAction? = null
    private var strokeHalted = false

    private val _uiState = MutableStateFlow(
        NonogramUiState(
            difficulty = statsRepository.getPreferredDifficulty(),
            checkMistakes = statsRepository.isCheckMistakesEnabled(),
            autoCrossLines = statsRepository.isAutoCrossLinesEnabled(),
            dragToFill = statsRepository.isDragToFillEnabled()
        )
    )
    val uiState: StateFlow<NonogramUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        DailyChallengeStore.init(application)
        refreshSharedSettings(reloadPrefs = false)
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings(reloadPrefs: Boolean = true) {
        if (reloadPrefs) {
            AppSettingsStore.reloadFromPrefs()
        }
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.nonogramHandedness,
                swapTools = settings.nonogramSwapTools,
                checkMistakes = statsRepository.isCheckMistakesEnabled(),
                autoCrossLines = statsRepository.isAutoCrossLinesEnabled(),
                dragToFill = statsRepository.isDragToFillEnabled(),
                dailyStreak = streak,
                stats = loadAllStats()
            )
        }
    }

    private fun loadAllStats(): Map<NonogramDifficulty, NonogramStats> {
        return NonogramDifficulty.entries.associateWith { statsRepository.getStats(it) }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && saved.solution.size == saved.size && saved.playerGrid.size == saved.size) {
            val (rowClues, colClues) = NonogramEngine.computeAllClues(saved.solution)
            val puzzle = NonogramPuzzle(
                id = saved.puzzleId,
                title = saved.puzzleTitle,
                size = saved.size,
                solution = saved.solution,
                rowClues = rowClues,
                colClues = colClues
            )
            val hasProgress = saved.playerGrid.any { row ->
                row.any { it != NonogramCellState.EMPTY }
            } || saved.mistakes > 0 || saved.timerSeconds > 0

            if (!NonogramEngine.isPuzzleSolved(saved.solution, saved.playerGrid) && hasProgress) {
                statsRepository.setPreferredDifficulty(saved.difficulty)
                timerJob?.cancel()
                currentGameRecorded = false
                val (rowTokens, colTokens) = computeTokens(puzzle, saved.playerGrid)
                val remaining = NonogramEngine.countRemainingFilledCells(saved.solution, saved.playerGrid)
                _uiState.update {
                    it.copy(
                        difficulty = saved.difficulty,
                        puzzle = puzzle,
                        playerGrid = saved.playerGrid,
                        rowClueTokens = rowTokens,
                        colClueTokens = colTokens,
                        status = GameStatus.RUNNING,
                        timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                        mistakes = saved.mistakes.coerceIn(0, 2),
                        resetCount = saved.resetCount.coerceAtLeast(0),
                        showMistakeResetBanner = false,
                        remainingCellsToFill = remaining,
                        activeTool = saved.activeTool,
                        hintsUsed = saved.hintsUsed.coerceAtLeast(0),
                        highlightedCoord = null,
                        errorFlashCoord = null,
                        completionBurst = null,
                        isPaused = false,
                        isNewBestTime = false,
                        showVictoryDialog = false,
                        stats = loadAllStats(),
                        isDailyChallenge = saved.isDailyChallenge,
                        dailyChallengeDate = if (saved.isDailyChallenge) {
                            saved.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                        } else {
                            null
                        }
                    )
                }
                return
            }
        }

        val preferredDifficulty = statsRepository.getPreferredDifficulty()
        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.NONOGRAM, preferredDifficulty.name)
        startNewGame(preferredDifficulty, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        val hasAnyEdits = state.mistakes > 0 || state.playerGrid.any { row ->
            row.any { it != NonogramCellState.EMPTY }
        }
        if (state.status != GameStatus.READY || hasAnyEdits) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.NONOGRAM, state.difficulty.name)
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(difficulty = state.difficulty, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(
                GameDestination.NONOGRAM,
                state.difficulty.name
            )
            startNewGame(difficulty = state.difficulty, isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        val streak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)
        _uiState.update { it.copy(stats = loadAllStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        generationJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        activeStrokeAction = null
        strokeHalted = false
        currentGameRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                stats = loadAllStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)
            )
        }
        restoreOrStartNewGame()
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        persistCurrentBoardState()
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.status == GameStatus.WON || state.playerGrid.size != puzzle.size) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.playerGrid.any { row -> row.any { it != NonogramCellState.EMPTY } } ||
            state.mistakes > 0 ||
            state.timerSeconds > 0
        if (!hasProgress) return

        statsRepository.saveInProgressGame(
            NonogramSavedGame(
                difficulty = state.difficulty,
                puzzleId = puzzle.id,
                puzzleTitle = puzzle.title,
                size = puzzle.size,
                solution = puzzle.solution,
                playerGrid = state.playerGrid,
                timerSeconds = state.timerSeconds,
                mistakes = state.mistakes,
                resetCount = state.resetCount,
                activeTool = state.activeTool,
                hintsUsed = state.hintsUsed,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(
        difficulty: NonogramDifficulty = _uiState.value.difficulty,
        isDailyChallenge: Boolean = false
    ) {
        statsRepository.setPreferredDifficulty(difficulty)
        val prevState = _uiState.value
        if (!currentGameRecorded && prevState.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                difficulty = prevState.difficulty,
                won = false,
                timeSeconds = prevState.timerSeconds
            )
        }
        timerJob?.cancel()
        generationJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        activeStrokeAction = null
        strokeHalted = false
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.NONOGRAM, difficulty.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        _uiState.update {
            it.copy(
                difficulty = difficulty,
                puzzle = null,
                playerGrid = emptyList(),
                rowClueTokens = emptyList(),
                colClueTokens = emptyList(),
                status = GameStatus.READY,
                timerSeconds = 0,
                mistakes = 0,
                highlightedCoord = null,
                errorFlashCoord = null,
                completionBurst = null,
                isPaused = false,
                showMistakeResetBanner = false,
                showVictoryDialog = false,
                showDailyStreakDialog = false,
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }

        val allCuratedIds = NonogramGenerator.curatedIdsFor(difficulty)
        val excludeId = if (effectiveDaily) null else prevState.puzzle?.id
        val effectiveExcluded = if (effectiveDaily) {
            emptySet()
        } else {
            val seenCuratedIds = statsRepository.getPlayedCuratedIds(difficulty)
            if (seenCuratedIds.containsAll(allCuratedIds)) {
                statsRepository.clearPlayedCuratedIds(difficulty)
                emptySet()
            } else {
                seenCuratedIds
            }
        }
        val rng = if (dailyDate != null) {
            Random(DailyChallengeSeeds.seedFor(dailyDate, GameDestination.NONOGRAM, difficulty.name))
        } else {
            Random.Default
        }

        generationJob = viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                NonogramGenerator.generatePuzzle(
                    difficulty = difficulty,
                    excludePuzzleId = excludeId,
                    excludePuzzleIds = effectiveExcluded,
                    random = rng
                )
            }
            if (!isActive) return@launch
            if (!effectiveDaily && puzzle.id in allCuratedIds) {
                statsRepository.markCuratedPuzzlePlayed(difficulty, puzzle.id)
            }
            val emptyGrid = List(puzzle.size) { List(puzzle.size) { NonogramCellState.EMPTY } }
            val (rowTokens, colTokens) = computeTokens(puzzle, emptyGrid)
            val remaining = NonogramEngine.countRemainingFilledCells(puzzle.solution, emptyGrid)
            _uiState.update {
                it.copy(
                    difficulty = difficulty,
                    puzzle = puzzle,
                    playerGrid = emptyGrid,
                    rowClueTokens = rowTokens,
                    colClueTokens = colTokens,
                    status = GameStatus.READY,
                    timerSeconds = 0,
                    mistakes = 0,
                    resetCount = 0,
                    showMistakeResetBanner = false,
                    remainingCellsToFill = remaining,
                    hintsUsed = 0,
                    highlightedCoord = null,
                    errorFlashCoord = null,
                    completionBurst = null,
                    isPaused = false,
                    isNewBestTime = false,
                    showDailyStreakDialog = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    isDailyChallenge = effectiveDaily,
                    dailyChallengeDate = dailyDate
                )
            }
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(_uiState.value.difficulty, isDailyChallenge = daily)
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING) return
        if (state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        } else {
            timerJob?.cancel()
            activeStrokeAction = null
            strokeHalted = false
            _uiState.update { it.copy(isPaused = true, highlightedCoord = null) }
            persistCurrentBoardState()
        }
    }

    fun resumeGame() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        }
    }

    fun selectTool(tool: NonogramTool) {
        if (generationJob?.isActive == true || _uiState.value.isPaused || _uiState.value.activeTool == tool) return
        if (_uiState.value.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(activeTool = tool) }
        persistCurrentBoardState()
    }

    fun beginStroke(row: Int, col: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        if (row !in 0 until puzzle.size || col !in 0 until puzzle.size) return

        val startCell = state.playerGrid[row][col]
        val action = NonogramEngine.resolveStrokeAction(state.activeTool, startCell)
        if (action == null) {
            activeStrokeAction = null
            _uiState.update { it.copy(highlightedCoord = row to col) }
            return
        }

        activeStrokeAction = action
        strokeHalted = false

        applyStrokeCell(row, col)
    }

    fun applyStrokeCell(row: Int, col: Int) {
        if (strokeHalted) return
        val action = activeStrokeAction ?: return
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        if (row !in 0 until puzzle.size || col !in 0 until puzzle.size) return

        _uiState.update { it.copy(highlightedCoord = row to col) }

        val currentCell = state.playerGrid[row][col]
        val outcome = NonogramEngine.resolveStrokeCellOutcome(
            action = action,
            currentCell = currentCell,
            isSolutionCell = puzzle.solution[row][col],
            checkMistakes = state.checkMistakes
        ) ?: return
        val targetCell = outcome.targetCell
        val isMistake = outcome.isMistake

        if (state.status == GameStatus.READY) {
            startTimer()
        }

        var updatedGrid = state.playerGrid.mapIndexed { rIdx, rowList ->
            rowList.mapIndexed { cIdx, cell ->
                if (rIdx == row && cIdx == col) targetCell else cell
            }
        }

        if (isMistake) {
            if (state.isSoundEnabled) soundManager.playError()
            if (state.isHapticsEnabled) hapticManager.performFlagHaptic()
            triggerErrorFlash(row to col)
            strokeHalted = true

            val newMistakes = state.mistakes + 1
            if (newMistakes >= 3) {
                resetCurrentBoardAfterMistakeLimit()
                return
            }
            applyGridUpdate(puzzle, updatedGrid, newMistakes, state.hintsUsed)
            return
        }

        if (targetCell == NonogramCellState.FILLED && state.autoCrossLines) {
            val allowAutoCross = state.checkMistakes || !hasWrongFillInTouchedLines(puzzle, updatedGrid, row, col)
            if (allowAutoCross) {
                updatedGrid = NonogramEngine.autoCrossCompletedLines(puzzle.solution, updatedGrid)
            }
        }

        val (nextRowTokens, nextColTokens) = computeTokens(puzzle, updatedGrid)
        val completionBurst = detectNewlyCompletedNonogramLines(
            puzzle = puzzle,
            previousGrid = state.playerGrid,
            updatedGrid = updatedGrid,
            previousRowTokens = state.rowClueTokens,
            updatedRowTokens = nextRowTokens,
            previousColTokens = state.colClueTokens,
            updatedColTokens = nextColTokens,
            touchedRow = row,
            touchedCol = col,
            burstId = nextBurstId
        )?.also { nextBurstId++ }
        val willWinPuzzle = NonogramEngine.isPuzzleSolved(puzzle.solution, updatedGrid)

        if (completionBurst != null) {
            if (state.isSoundEnabled && !willWinPuzzle) {
                val solvedLines = nextRowTokens.count { row -> row.all { it.isSatisfied } } +
                    nextColTokens.count { col -> col.all { it.isSatisfied } }
                soundManager.playAscendingChime((solvedLines - 1).coerceIn(0, 12))
            }
            if (state.isHapticsEnabled) {
                hapticManager.performCompletionHaptic()
            }
        } else {
            if (state.isSoundEnabled) {
                if (targetCell == NonogramCellState.FILLED) soundManager.playFlag() else soundManager.playNoteTick()
            }
            if (state.isHapticsEnabled) {
                hapticManager.performRevealHaptic()
            }
        }

        applyGridUpdate(
            puzzle = puzzle,
            grid = updatedGrid,
            mistakes = state.mistakes,
            hintsUsed = state.hintsUsed,
            precomputedTokens = nextRowTokens to nextColTokens,
            completionBurst = completionBurst,
            preserveExistingBurst = true
        )
    }

    fun endStroke() {
        activeStrokeAction = null
        strokeHalted = false
        _uiState.update { it.copy(highlightedCoord = null) }
    }

    private fun hasWrongFillInTouchedLines(
        puzzle: NonogramPuzzle,
        grid: List<List<NonogramCellState>>,
        row: Int,
        col: Int
    ): Boolean {
        val wrongInRow = (0 until puzzle.size).any { c ->
            grid[row][c] == NonogramCellState.FILLED && !puzzle.solution[row][c]
        }
        val wrongInCol = (0 until puzzle.size).any { r ->
            grid[r][col] == NonogramCellState.FILLED && !puzzle.solution[r][col]
        }
        return wrongInRow || wrongInCol
    }

    private fun resetCurrentBoardAfterMistakeLimit() {
        val puzzle = _uiState.value.puzzle ?: return
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        statsRepository.clearInProgressGame()
        val cleared = List(puzzle.size) { List(puzzle.size) { NonogramCellState.EMPTY } }
        val (rowTokens, colTokens) = computeTokens(puzzle, cleared)
        val remaining = NonogramEngine.countRemainingFilledCells(puzzle.solution, cleared)
        _uiState.update {
            it.copy(
                playerGrid = cleared,
                rowClueTokens = rowTokens,
                colClueTokens = colTokens,
                status = GameStatus.READY,
                timerSeconds = 0,
                mistakes = 0,
                resetCount = it.resetCount + 1,
                showMistakeResetBanner = true,
                remainingCellsToFill = remaining,
                highlightedCoord = null,
                completionBurst = null,
                isPaused = false
            )
        }
        mistakeResetBannerJob = viewModelScope.launch {
            delay(2200)
            _uiState.update { it.copy(showMistakeResetBanner = false) }
        }
    }

    private fun applyGridUpdate(
        puzzle: NonogramPuzzle,
        grid: List<List<NonogramCellState>>,
        mistakes: Int,
        hintsUsed: Int,
        precomputedTokens: Pair<List<List<NonogramClueToken>>, List<List<NonogramClueToken>>>? = null,
        completionBurst: NonogramCompletionBurst? = null,
        preserveExistingBurst: Boolean = false
    ) {
        val (rowTokens, colTokens) = precomputedTokens ?: computeTokens(puzzle, grid)
        val isWon = NonogramEngine.isPuzzleSolved(puzzle.solution, grid)

        if (isWon) {
            timerJob?.cancel()
            currentGameRecorded = true
            statsRepository.clearInProgressGame()

            // Fill any remaining EMPTY cells with CROSSED so the finished pixel art looks clean
            val polishedGrid = grid.map { row ->
                row.map { if (it == NonogramCellState.EMPTY) NonogramCellState.CROSSED else it }
            }
            val (finalRowTokens, finalColTokens) = computeTokens(puzzle, polishedGrid)

            val time = _uiState.value.timerSeconds
            val currentState = _uiState.value
            val previousBest = currentState.stats[currentState.difficulty]?.bestTimeSeconds
            val updatedStats = statsRepository.recordGameFinished(
                difficulty = currentState.difficulty,
                won = true,
                timeSeconds = time
            )
            val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.NONOGRAM)
            if (currentState.isDailyChallenge) {
                val dateKey = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                DailyChallengeStore.recordCompletion(
                    context = getApplication(),
                    game = GameDestination.NONOGRAM,
                    variantKey = currentState.difficulty.name,
                    dateKey = dateKey,
                    timeSeconds = time,
                    mistakes = if (currentState.checkMistakes) mistakes else null
                )
            }
            val streak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)

            if (currentState.isSoundEnabled) {
                soundManager.playVictory(viewModelScope)
            }

            _uiState.update {
                it.copy(
                    playerGrid = polishedGrid,
                    rowClueTokens = finalRowTokens,
                    colClueTokens = finalColTokens,
                    mistakes = mistakes,
                    hintsUsed = hintsUsed,
                    remainingCellsToFill = 0,
                    status = GameStatus.WON,
                    highlightedCoord = null,
                    completionBurst = completionBurst ?: if (preserveExistingBurst) it.completionBurst else null,
                    isPaused = false,
                    isNewBestTime = isNewBest,
                    previousBestTimeSeconds = if (isNewBest) previousBest else null,
                    dailyStreak = streak,
                    stats = loadAllStats(),
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = true
                )
            }
        } else {
            val remaining = NonogramEngine.countRemainingFilledCells(puzzle.solution, grid)
            _uiState.update {
                it.copy(
                    playerGrid = grid,
                    rowClueTokens = rowTokens,
                    colClueTokens = colTokens,
                    mistakes = mistakes,
                    hintsUsed = hintsUsed,
                    remainingCellsToFill = remaining,
                    completionBurst = completionBurst ?: if (preserveExistingBurst) it.completionBurst else null,
                    status = GameStatus.RUNNING
                )
            }
            persistCurrentBoardState()
        }
    }

    private fun computeTokens(
        puzzle: NonogramPuzzle,
        grid: List<List<NonogramCellState>>
    ): Pair<List<List<NonogramClueToken>>, List<List<NonogramClueToken>>> {
        val rowTokens = puzzle.rowClues.mapIndexed { r, clues ->
            NonogramEngine.computeSatisfiedClues(clues, grid[r])
        }
        val colTokens = puzzle.colClues.mapIndexed { c, clues ->
            val colLine = List(puzzle.size) { r -> grid[r][c] }
            NonogramEngine.computeSatisfiedClues(clues, colLine)
        }
        return rowTokens to colTokens
    }

    private fun triggerErrorFlash(coord: Pair<Int, Int>) {
        errorFlashJob?.cancel()
        _uiState.update { it.copy(errorFlashCoord = coord) }
        errorFlashJob = viewModelScope.launch {
            delay(500)
            _uiState.update { it.copy(errorFlashCoord = null) }
        }
    }

    fun setCheckMistakes(enabled: Boolean) {
        statsRepository.setCheckMistakesEnabled(enabled)
        _uiState.update { it.copy(checkMistakes = enabled) }
    }

    fun setAutoCrossLines(enabled: Boolean) {
        statsRepository.setAutoCrossLinesEnabled(enabled)
        _uiState.update { it.copy(autoCrossLines = enabled) }
    }

    fun setDragToFill(enabled: Boolean) {
        statsRepository.setDragToFillEnabled(enabled)
        _uiState.update { it.copy(dragToFill = enabled) }
    }

    fun setOledMode(enabled: Boolean) {
        AppSettingsStore.setOledMode(getApplication(), enabled)
        _uiState.update { it.copy(isOledMode = enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        AppSettingsStore.setSoundEnabled(getApplication(), enabled)
        _uiState.update { it.copy(isSoundEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        AppSettingsStore.setHapticsEnabled(getApplication(), enabled)
        _uiState.update { it.copy(isHapticsEnabled = enabled) }
    }

    fun setHandedness(handedness: Handedness) {
        AppSettingsStore.setNonogramHandedness(getApplication(), handedness)
        _uiState.update { it.copy(handedness = handedness) }
    }

    fun setSwapTools(swap: Boolean) {
        AppSettingsStore.setNonogramSwapTools(getApplication(), swap)
        _uiState.update { it.copy(swapTools = swap) }
    }

    fun showSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun showStatsDialog(show: Boolean) {
        _uiState.update { it.copy(showStatsDialog = show, stats = loadAllStats()) }
    }

    fun showDailyStreakDialog(show: Boolean) {
        _uiState.update { it.copy(showDailyStreakDialog = show) }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun resetStats(difficulty: NonogramDifficulty) {
        statsRepository.resetStats(difficulty)
        _uiState.update { it.copy(stats = loadAllStats()) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launchElapsedTimer(_uiState.value.timerSeconds) { actualSeconds ->
            _uiState.update { it.copy(timerSeconds = actualSeconds) }
            if (actualSeconds % 5 == 0) {
                persistCurrentBoardState()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        persistCurrentBoardState()
        timerJob?.cancel()
        generationJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        soundManager.release()
    }
}
