package com.example.nonogram

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.HapticManager
import com.example.common.SoundManager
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
    val hintsUsed: Int = 0,
    val canUndo: Boolean = false,
    val highlightedCoord: Pair<Int, Int>? = null,
    val errorFlashCoord: Pair<Int, Int>? = null,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: Map<NonogramDifficulty, NonogramStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false
)

class NonogramViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = NonogramStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<List<List<NonogramCellState>>>()
    private var timerJob: Job? = null
    private var errorFlashJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false

    private var activeStrokeAction: NonogramStrokeAction? = null
    private var gridBeforeStroke: List<List<NonogramCellState>>? = null
    private var strokeDidMutate = false
    private var strokeHalted = false

    private val _uiState = MutableStateFlow(
        NonogramUiState(
            checkMistakes = statsRepository.isCheckMistakesEnabled(),
            autoCrossLines = statsRepository.isAutoCrossLinesEnabled()
        )
    )
    val uiState: StateFlow<NonogramUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                checkMistakes = statsRepository.isCheckMistakesEnabled(),
                autoCrossLines = statsRepository.isAutoCrossLinesEnabled(),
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
                timerJob?.cancel()
                undoStack.clear()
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
                        timerSeconds = saved.timerSeconds.coerceIn(0, 999),
                        mistakes = saved.mistakes.coerceIn(0, 2),
                        resetCount = saved.resetCount.coerceAtLeast(0),
                        showMistakeResetBanner = false,
                        remainingCellsToFill = remaining,
                        activeTool = saved.activeTool,
                        hintsUsed = saved.hintsUsed.coerceAtLeast(0),
                        canUndo = false,
                        highlightedCoord = null,
                        errorFlashCoord = null,
                        isNewBestTime = false,
                        showVictoryDialog = false,
                        stats = loadAllStats()
                    )
                }
                return
            }
        }

        startNewGame(NonogramDifficulty.EASY)
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && timerJob?.isActive != true) {
            startTimer()
        }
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
                hintsUsed = state.hintsUsed
            )
        )
    }

    fun startNewGame(difficulty: NonogramDifficulty = _uiState.value.difficulty) {
        val prevState = _uiState.value
        if (!currentGameRecorded && prevState.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                difficulty = prevState.difficulty,
                won = false,
                timeSeconds = prevState.timerSeconds
            )
        }
        timerJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val excludeId = prevState.puzzle?.id
        val allCuratedIds = NonogramGenerator.curatedIdsFor(difficulty)
        val seenCuratedIds = statsRepository.getPlayedCuratedIds(difficulty)
        val effectiveExcluded = if (seenCuratedIds.containsAll(allCuratedIds)) {
            statsRepository.clearPlayedCuratedIds(difficulty)
            emptySet()
        } else {
            seenCuratedIds
        }

        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                NonogramGenerator.generatePuzzle(
                    difficulty = difficulty,
                    excludePuzzleId = excludeId,
                    excludePuzzleIds = effectiveExcluded
                )
            }
            if (puzzle.id in allCuratedIds) {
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
                    canUndo = false,
                    highlightedCoord = null,
                    errorFlashCoord = null,
                    isNewBestTime = false,
                    showDailyStreakDialog = false,
                    showVictoryDialog = false,
                    stats = loadAllStats()
                )
            }
        }
    }

    fun selectTool(tool: NonogramTool) {
        if (_uiState.value.activeTool == tool) return
        if (_uiState.value.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(activeTool = tool) }
        persistCurrentBoardState()
    }

    fun beginStroke(row: Int, col: Int) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.status == GameStatus.WON) return
        if (row !in 0 until puzzle.size || col !in 0 until puzzle.size) return

        val startCell = state.playerGrid[row][col]
        val action = when (state.activeTool) {
            NonogramTool.FILL -> when (startCell) {
                NonogramCellState.EMPTY -> NonogramStrokeAction.FILL
                NonogramCellState.CROSSED -> NonogramStrokeAction.CLEAR
                NonogramCellState.FILLED -> {
                    if (state.checkMistakes) {
                        // Correctly filled cells are locked when mistake-check is ON
                        activeStrokeAction = null
                        _uiState.update { it.copy(highlightedCoord = row to col) }
                        return
                    } else {
                        NonogramStrokeAction.CLEAR
                    }
                }
            }
            NonogramTool.CROSS -> when (startCell) {
                NonogramCellState.EMPTY -> NonogramStrokeAction.CROSS
                NonogramCellState.CROSSED -> NonogramStrokeAction.CLEAR
                NonogramCellState.FILLED -> {
                    activeStrokeAction = null
                    _uiState.update { it.copy(highlightedCoord = row to col) }
                    return
                }
            }
        }

        activeStrokeAction = action
        gridBeforeStroke = state.playerGrid
        strokeDidMutate = false
        strokeHalted = false

        applyStrokeCell(row, col)
    }

    fun applyStrokeCell(row: Int, col: Int) {
        if (strokeHalted) return
        val action = activeStrokeAction ?: return
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.status == GameStatus.WON) return
        if (row !in 0 until puzzle.size || col !in 0 until puzzle.size) return

        _uiState.update { it.copy(highlightedCoord = row to col) }

        val currentCell = state.playerGrid[row][col]
        val targetCell: NonogramCellState?
        var isMistake = false

        when (action) {
            NonogramStrokeAction.FILL -> {
                if (currentCell != NonogramCellState.EMPTY) return
                if (state.checkMistakes && !puzzle.solution[row][col]) {
                    isMistake = true
                    targetCell = NonogramCellState.CROSSED
                } else {
                    targetCell = NonogramCellState.FILLED
                }
            }
            NonogramStrokeAction.CROSS -> {
                if (currentCell != NonogramCellState.EMPTY) return
                targetCell = NonogramCellState.CROSSED
            }
            NonogramStrokeAction.CLEAR -> {
                val canClear = when (currentCell) {
                    NonogramCellState.CROSSED -> true
                    NonogramCellState.FILLED -> !state.checkMistakes
                    NonogramCellState.EMPTY -> false
                }
                if (!canClear) return
                targetCell = NonogramCellState.EMPTY
            }
        }

        if (state.status == GameStatus.READY) {
            startTimer()
        }

        if (!strokeDidMutate) {
            gridBeforeStroke?.let { undoStack.add(it) }
            strokeDidMutate = true
        }

        var updatedGrid = state.playerGrid.mapIndexed { rIdx, rowList ->
            rowList.mapIndexed { cIdx, cell ->
                if (rIdx == row && cIdx == col) targetCell else cell
            }
        }

        if (isMistake) {
            if (state.isSoundEnabled) soundManager.playExplosion()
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

        if (state.isSoundEnabled) {
            if (targetCell == NonogramCellState.FILLED) soundManager.playFlag() else soundManager.playClick()
        }
        if (state.isHapticsEnabled) {
            hapticManager.performRevealHaptic()
        }

        applyGridUpdate(puzzle, updatedGrid, state.mistakes, state.hintsUsed)
    }

    fun endStroke() {
        activeStrokeAction = null
        gridBeforeStroke = null
        strokeDidMutate = false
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

    fun clearBoard() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.status == GameStatus.WON) return
        val hasMarks = state.playerGrid.any { row -> row.any { it != NonogramCellState.EMPTY } }
        if (!hasMarks) return

        undoStack.add(state.playerGrid)
        val cleared = List(puzzle.size) { List(puzzle.size) { NonogramCellState.EMPTY } }
        if (state.isSoundEnabled) soundManager.playClick()
        applyGridUpdate(puzzle, cleared, state.mistakes, state.hintsUsed)
    }

    fun undo() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (state.status == GameStatus.WON) return
        val prev = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playClick()
        applyGridUpdate(puzzle, prev, state.mistakes, state.hintsUsed)
    }

    private fun resetCurrentBoardAfterMistakeLimit() {
        val puzzle = _uiState.value.puzzle ?: return
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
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
                canUndo = false,
                highlightedCoord = null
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
        hintsUsed: Int
    ) {
        val (rowTokens, colTokens) = computeTokens(puzzle, grid)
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
            val updatedStats = statsRepository.recordGameFinished(
                difficulty = _uiState.value.difficulty,
                won = true,
                timeSeconds = time
            )
            val isNewBest = updatedStats.bestTimeSeconds == time
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.NONOGRAM)
            val streak = AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM)

            if (_uiState.value.isSoundEnabled) {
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
                    canUndo = false,
                    highlightedCoord = null,
                    isNewBestTime = isNewBest,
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
                    status = GameStatus.RUNNING,
                    canUndo = undoStack.isNotEmpty()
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
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.timerSeconds < 999) {
                delay(1000)
                val nextSeconds = (_uiState.value.timerSeconds + 1).coerceAtMost(999)
                _uiState.update { it.copy(timerSeconds = nextSeconds) }
                if (nextSeconds % 5 == 0) {
                    persistCurrentBoardState()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        persistCurrentBoardState()
        timerJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        soundManager.release()
    }
}
