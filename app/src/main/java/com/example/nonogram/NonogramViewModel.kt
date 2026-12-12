package com.example.nonogram

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeHelper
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
import kotlin.random.Random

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
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val isDailyChallengeCompletedToday: Boolean = false
)

class NonogramViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = NonogramStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private var timerJob: Job? = null
    private var errorFlashJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false

    private var activeStrokeAction: NonogramStrokeAction? = null
    private var strokeHalted = false
    private var lastFreePlayDifficulty: NonogramDifficulty = NonogramDifficulty.EASY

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
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.NONOGRAM)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                checkMistakes = statsRepository.isCheckMistakesEnabled(),
                autoCrossLines = statsRepository.isAutoCrossLinesEnabled(),
                dailyStreak = streak,
                stats = loadAllStats(),
                isDailyChallengeCompletedToday = dailyChallengeDone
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
                currentGameRecorded = false
                val (rowTokens, colTokens) = computeTokens(puzzle, saved.playerGrid)
                val remaining = NonogramEngine.countRemainingFilledCells(saved.solution, saved.playerGrid)
                val todayKey = DailyChallengeHelper.todayDateKey()
                val restoredDaily = saved.isDailyChallenge && saved.dailyChallengeDate == todayKey
                val restoredDailyDate = if (restoredDaily) todayKey else null
                if (!restoredDaily) {
                    lastFreePlayDifficulty = saved.difficulty
                }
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
                        highlightedCoord = null,
                        errorFlashCoord = null,
                        isNewBestTime = false,
                        showVictoryDialog = false,
                        stats = loadAllStats(),
                        isDailyChallenge = restoredDaily,
                        dailyChallengeDate = restoredDailyDate,
                        isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                            GameDestination.NONOGRAM,
                            todayKey
                        )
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
                hintsUsed = state.hintsUsed,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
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
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        lastFreePlayDifficulty = difficulty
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
                    highlightedCoord = null,
                    errorFlashCoord = null,
                    isNewBestTime = false,
                    showDailyStreakDialog = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    isDailyChallenge = false,
                    dailyChallengeDate = null
                )
            }
        }
    }

    fun startDailyChallenge() {
        val prevState = _uiState.value
        if (!currentGameRecorded && prevState.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                difficulty = prevState.difficulty,
                won = false,
                timeSeconds = prevState.timerSeconds
            )
        }
        if (!prevState.isDailyChallenge) {
            lastFreePlayDifficulty = prevState.difficulty
        }
        timerJob?.cancel()
        errorFlashJob?.cancel()
        mistakeResetBannerJob?.cancel()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val todayKey = DailyChallengeHelper.todayDateKey()
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.NONOGRAM, todayKey)

        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                NonogramGenerator.generatePuzzle(
                    difficulty = NonogramDifficulty.MEDIUM,
                    random = Random(seed)
                )
            }
            val emptyGrid = List(puzzle.size) { List(puzzle.size) { NonogramCellState.EMPTY } }
            val (rowTokens, colTokens) = computeTokens(puzzle, emptyGrid)
            val remaining = NonogramEngine.countRemainingFilledCells(puzzle.solution, emptyGrid)
            _uiState.update {
                it.copy(
                    difficulty = NonogramDifficulty.MEDIUM,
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
                    isNewBestTime = false,
                    showDailyStreakDialog = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    isDailyChallenge = true,
                    dailyChallengeDate = todayKey,
                    isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                        GameDestination.NONOGRAM,
                        todayKey
                    )
                )
            }
        }
    }

    fun restartCurrentMode() {
        if (_uiState.value.isDailyChallenge) {
            startDailyChallenge()
        } else {
            startNewGame(_uiState.value.difficulty)
        }
    }

    fun toggleDailyChallengeMode() {
        if (_uiState.value.isDailyChallenge) {
            startNewGame(lastFreePlayDifficulty)
        } else {
            startDailyChallenge()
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
        if (state.status == GameStatus.WON) return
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
            val currentState = _uiState.value
            val updatedStats = statsRepository.recordGameFinished(
                difficulty = currentState.difficulty,
                won = true,
                timeSeconds = time
            )
            val isNewBest = updatedStats.bestTimeSeconds == time
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.NONOGRAM)
            val todayKey = DailyChallengeHelper.todayDateKey()
            val wonTodayDailyChallenge = currentState.isDailyChallenge && currentState.dailyChallengeDate == todayKey
            if (wonTodayDailyChallenge) {
                AppSettingsStore.recordDailyChallengeWin(
                    getApplication(),
                    GameDestination.NONOGRAM,
                    todayKey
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
                    isNewBestTime = isNewBest,
                    dailyStreak = streak,
                    stats = loadAllStats(),
                    isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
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
