package com.example.sudoku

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
import com.example.common.MAX_UNDO_STACK_SIZE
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

data class SudokuCompletionBurst(
    val id: Long,
    val originRow: Int,
    val originCol: Int,
    val completedRows: Set<Int> = emptySet(),
    val completedCols: Set<Int> = emptySet(),
    val completedBoxes: Set<Pair<Int, Int>> = emptySet()
) {
    val hasAny: Boolean
        get() = completedRows.isNotEmpty() || completedCols.isNotEmpty() || completedBoxes.isNotEmpty()

    fun containsCell(row: Int, col: Int): Boolean {
        return row in completedRows || col in completedCols || (row / 3 to col / 3) in completedBoxes
    }
}

internal fun detectNewlyCompletedUnits(
    previousBoard: List<List<SudokuCell>>,
    updatedBoard: List<List<SudokuCell>>,
    placedRow: Int,
    placedCol: Int,
    burstId: Long
): SudokuCompletionBurst? {
    if (previousBoard.size != 9 || updatedBoard.size != 9) return null
    if (placedRow !in 0 until 9 || placedCol !in 0 until 9) return null

    fun isCellSolved(cell: SudokuCell): Boolean = cell.value != 0 && cell.value == cell.solution && !cell.isError

    fun isRowSolved(board: List<List<SudokuCell>>, row: Int): Boolean {
        val rowCells = board.getOrNull(row) ?: return false
        return rowCells.size == 9 && rowCells.all(::isCellSolved)
    }

    fun isColSolved(board: List<List<SudokuCell>>, col: Int): Boolean {
        return board.all { rowCells -> rowCells.getOrNull(col)?.let(::isCellSolved) == true }
    }

    fun isBoxSolved(board: List<List<SudokuCell>>, boxRow: Int, boxCol: Int): Boolean {
        val startR = boxRow * 3
        val startC = boxCol * 3
        for (dr in 0 until 3) {
            for (dc in 0 until 3) {
                val cell = board.getOrNull(startR + dr)?.getOrNull(startC + dc) ?: return false
                if (!isCellSolved(cell)) return false
            }
        }
        return true
    }

    val boxRow = placedRow / 3
    val boxCol = placedCol / 3
    val completedRows = if (!isRowSolved(previousBoard, placedRow) && isRowSolved(updatedBoard, placedRow)) {
        setOf(placedRow)
    } else emptySet()
    val completedCols = if (!isColSolved(previousBoard, placedCol) && isColSolved(updatedBoard, placedCol)) {
        setOf(placedCol)
    } else emptySet()
    val completedBoxes = if (!isBoxSolved(previousBoard, boxRow, boxCol) && isBoxSolved(updatedBoard, boxRow, boxCol)) {
        setOf(boxRow to boxCol)
    } else emptySet()

    val burst = SudokuCompletionBurst(
        id = burstId,
        originRow = placedRow,
        originCol = placedCol,
        completedRows = completedRows,
        completedCols = completedCols,
        completedBoxes = completedBoxes
    )
    return if (burst.hasAny) burst else null
}

data class SudokuUiState(
    val difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    val board: List<List<SudokuCell>> = emptyList(),
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selectedCell: Pair<Int, Int>? = null,
    val isNotesMode: Boolean = false,
    val mistakes: Int = 0,
    val resetCount: Int = 0,
    val showMistakeResetBanner: Boolean = false,
    val remainingEmptyCells: Int = 41,
    val canUndo: Boolean = false,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val swapActions: Boolean = false,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: Map<SudokuDifficulty, SudokuStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val completionBurst: SudokuCompletionBurst? = null,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SudokuStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<List<List<SudokuCell>>>()
    private var timerJob: Job? = null
    private var generationJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false
    private var nextBurstId = 1L

    private val _uiState = MutableStateFlow(
        SudokuUiState(difficulty = statsRepository.getPreferredDifficulty())
    )
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SUDOKU)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.sudokuHandedness,
                swapActions = settings.sudokuSwapActions,
                dailyStreak = streak,
                stats = loadAllStats()
            )
        }
    }

    private fun loadAllStats(): Map<SudokuDifficulty, SudokuStats> {
        return SudokuDifficulty.entries.associateWith { statsRepository.getStats(it) }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && saved.board.size == 9 && saved.board.all { it.size == 9 }) {
            val remainingToSolve = saved.board.sumOf { row -> row.count { it.value != it.solution } }
            val hasProgress = saved.board.any { row ->
                row.any { !it.isGiven && (it.value != 0 || it.notes.isNotEmpty()) }
            } || saved.mistakes > 0 || saved.timerSeconds > 0

            if (remainingToSolve > 0 && hasProgress) {
                statsRepository.setPreferredDifficulty(saved.difficulty)
                timerJob?.cancel()
                undoStack.clear()
                currentGameRecorded = false
                val emptyCount = saved.board.sumOf { row -> row.count { c -> c.value == 0 || c.isError } }
                _uiState.update {
                    it.copy(
                        difficulty = saved.difficulty,
                        board = saved.board,
                        status = GameStatus.RUNNING,
                        timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                        selectedCell = null,
                        isNotesMode = saved.isNotesMode,
                        mistakes = saved.mistakes.coerceIn(0, 2),
                        resetCount = saved.resetCount.coerceAtLeast(0),
                        showMistakeResetBanner = false,
                        remainingEmptyCells = emptyCount,
                        canUndo = false,
                        isPaused = false,
                        isNewBestTime = false,
                        showVictoryDialog = false,
                        stats = loadAllStats(),
                        completionBurst = null,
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
            !DailyChallengeStore.isCompletedToday(GameDestination.SUDOKU, preferredDifficulty.name)
        startNewGame(preferredDifficulty, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        val hasAnyEdits = state.mistakes > 0 || state.board.any { row ->
            row.any { !it.isGiven && (it.value != 0 || it.notes.isNotEmpty()) }
        }
        if (state.status != GameStatus.READY || hasAnyEdits) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SUDOKU, state.difficulty.name)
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
                GameDestination.SUDOKU,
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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SUDOKU)
        _uiState.update { it.copy(stats = loadAllStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        generationJob?.cancel()
        mistakeResetBannerJob?.cancel()
        currentGameRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                stats = loadAllStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.SUDOKU)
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
        if (state.status == GameStatus.WON || state.board.size != 9) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.board.any { row -> row.any { !it.isGiven && (it.value != 0 || it.notes.isNotEmpty()) } } ||
            state.mistakes > 0 ||
            state.timerSeconds > 0
        if (!hasProgress) return

        statsRepository.saveInProgressGame(
            SudokuSavedGame(
                difficulty = state.difficulty,
                board = state.board,
                timerSeconds = state.timerSeconds,
                mistakes = state.mistakes,
                resetCount = state.resetCount,
                isNotesMode = state.isNotesMode,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(
        difficulty: SudokuDifficulty = _uiState.value.difficulty,
        isDailyChallenge: Boolean = false
    ) {
        statsRepository.setPreferredDifficulty(difficulty)
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(_uiState.value.difficulty, won = false, timeSeconds = _uiState.value.timerSeconds)
        }
        timerJob?.cancel()
        generationJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SUDOKU, difficulty.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        val seed = dailyDate?.let {
            DailyChallengeSeeds.seedFor(it, GameDestination.SUDOKU, difficulty.name)
        }
        _uiState.update {
            it.copy(
                difficulty = difficulty,
                board = emptyList(),
                status = GameStatus.READY,
                selectedCell = null,
                timerSeconds = 0,
                mistakes = 0,
                canUndo = false,
                isPaused = false,
                showMistakeResetBanner = false,
                showVictoryDialog = false,
                completionBurst = null,
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }

        generationJob = viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                SudokuGenerator.generatePuzzle(difficulty, seed = seed)
            }
            if (!isActive) return@launch
            val emptyCount = board.sumOf { row -> row.count { it.value == 0 } }
            _uiState.update {
                it.copy(
                    difficulty = difficulty,
                    board = board,
                    status = GameStatus.READY,
                    timerSeconds = 0,
                    selectedCell = null,
                    mistakes = 0,
                    resetCount = 0,
                    showMistakeResetBanner = false,
                    remainingEmptyCells = emptyCount,
                    canUndo = false,
                    isPaused = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    completionBurst = null,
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
            _uiState.update { it.copy(isPaused = true) }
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

    fun selectCell(row: Int, col: Int) {
        if (generationJob?.isActive == true || _uiState.value.isPaused || _uiState.value.status == GameStatus.WON) return
        if (_uiState.value.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(selectedCell = row to col) }
    }

    fun toggleNotesMode() {
        val state = _uiState.value
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(isNotesMode = !it.isNotesMode) }
        persistCurrentBoardState()
    }

    fun enterDigit(digit: Int) {
        val state = _uiState.value
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        val (r, c) = state.selectedCell ?: return
        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: return
        if (cell.isGiven) return
        if (state.isNotesMode && cell.value != 0) return

        if (state.status == GameStatus.READY) {
            startTimer()
        }

        if (undoStack.size >= MAX_UNDO_STACK_SIZE) {
            undoStack.removeAt(0)
        }
        undoStack.add(state.board)

        if (state.isNotesMode) {
            val newNotes = if (digit in cell.notes) cell.notes - digit else cell.notes + digit
            val updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
                rowList.mapIndexed { colIdx, cur ->
                    if (rowIdx == r && colIdx == c) cur.copy(notes = newNotes) else cur
                }
            }
            if (state.isSoundEnabled) soundManager.playNoteTick()
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update {
                it.copy(
                    board = updatedBoard,
                    status = GameStatus.RUNNING,
                    canUndo = undoStack.isNotEmpty()
                )
            }
            persistCurrentBoardState()
            return
        }

        // Normal digit entry
        val isMistake = digit != cell.solution
        val newValue = if (cell.value == digit) 0 else digit
        val isError = newValue != 0 && newValue != cell.solution

        var updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
            rowList.mapIndexed { colIdx, cur ->
                if (rowIdx == r && colIdx == c) {
                    cur.copy(
                        value = newValue,
                        notes = if (newValue == 0) cur.notes else emptySet(),
                        isError = isError
                    )
                } else {
                    cur
                }
            }
        }

        // Auto-clear matching note in row, col, and 3x3 box when placing a valid digit
        if (newValue != 0 && !isError) {
            val boxR = (r / 3) * 3
            val boxC = (c / 3) * 3
            updatedBoard = updatedBoard.mapIndexed { rowIdx, rowList ->
                rowList.mapIndexed { colIdx, cur ->
                    val samePeer = rowIdx == r || colIdx == c ||
                        (rowIdx in boxR until boxR + 3 && colIdx in boxC until boxC + 3)
                    if (samePeer && newValue in cur.notes) {
                        cur.copy(notes = cur.notes - newValue)
                    } else {
                        cur
                    }
                }
            }
        }

        val completionBurst = if (newValue != 0 && !isError) {
            detectNewlyCompletedUnits(
                previousBoard = state.board,
                updatedBoard = updatedBoard,
                placedRow = r,
                placedCol = c,
                burstId = nextBurstId
            )?.also { nextBurstId++ }
        } else {
            null
        }
        val willWinBoard = !isError && updatedBoard.sumOf { row -> row.count { it.value != it.solution } } == 0

        if (isError) {
            if (state.isSoundEnabled) soundManager.playError()
            if (state.isHapticsEnabled) hapticManager.performFlagHaptic()
        } else if (completionBurst != null) {
            if (state.isSoundEnabled && !willWinBoard) soundManager.playChord()
            if (state.isHapticsEnabled) hapticManager.performCompletionHaptic()
        } else {
            if (state.isSoundEnabled) soundManager.playFlag()
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        }

        val newMistakes = if (newValue != 0 && isMistake) state.mistakes + 1 else state.mistakes
        if (newMistakes >= 3) {
            resetCurrentBoardAfterMistakeLimit()
            return
        }
        applyBoardUpdate(updatedBoard, newMistakes, completionBurst = completionBurst, preserveExistingBurst = true)
    }

    fun eraseCell() {
        val state = _uiState.value
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        val (r, c) = state.selectedCell ?: return
        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: return
        if (cell.isGiven || (cell.value == 0 && cell.notes.isEmpty())) return

        if (undoStack.size >= MAX_UNDO_STACK_SIZE) {
            undoStack.removeAt(0)
        }
        undoStack.add(state.board)
        val updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
            rowList.mapIndexed { colIdx, cur ->
                if (rowIdx == r && colIdx == c) cur.copy(value = 0, notes = emptySet(), isError = false) else cur
            }
        }
        if (state.isSoundEnabled) soundManager.playUndo()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        applyBoardUpdate(updatedBoard, state.mistakes)
    }

    private fun resetCurrentBoardAfterMistakeLimit() {
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        statsRepository.clearInProgressGame()
        val clearedBoard = _uiState.value.board.map { rowList ->
            rowList.map { cell ->
                if (cell.isGiven) cell
                else cell.copy(value = 0, notes = emptySet(), isError = false)
            }
        }
        val emptyCount = clearedBoard.sumOf { row -> row.count { it.value == 0 } }
        _uiState.update {
            it.copy(
                board = clearedBoard,
                status = GameStatus.READY,
                timerSeconds = 0,
                selectedCell = null,
                mistakes = 0,
                resetCount = it.resetCount + 1,
                showMistakeResetBanner = true,
                remainingEmptyCells = emptyCount,
                canUndo = false,
                isPaused = false,
                completionBurst = null
            )
        }
        mistakeResetBannerJob = viewModelScope.launch {
            delay(2200)
            _uiState.update { it.copy(showMistakeResetBanner = false) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (generationJob?.isActive == true || state.isPaused || state.status == GameStatus.WON) return
        val prev = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playUndo()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        applyBoardUpdate(prev, state.mistakes)
    }

    private fun applyBoardUpdate(
        board: List<List<SudokuCell>>,
        mistakes: Int,
        completionBurst: SudokuCompletionBurst? = null,
        preserveExistingBurst: Boolean = false
    ) {
        val remainingToSolve = board.sumOf { row -> row.count { it.value != it.solution } }
        val isWon = board.isNotEmpty() && remainingToSolve == 0

        if (isWon) {
            timerJob?.cancel()
            currentGameRecorded = true
            statsRepository.clearInProgressGame()
            val time = _uiState.value.timerSeconds
            val difficulty = _uiState.value.difficulty
            val previousBest = _uiState.value.stats[difficulty]?.bestTimeSeconds
            val updatedStats = statsRepository.recordGameFinished(
                difficulty = difficulty,
                won = true,
                timeSeconds = time
            )
            val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
            val currentState = _uiState.value
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.SUDOKU)
            if (currentState.isDailyChallenge) {
                val dateKey = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                DailyChallengeStore.recordCompletion(
                    context = getApplication(),
                    game = GameDestination.SUDOKU,
                    variantKey = difficulty.name,
                    dateKey = dateKey,
                    timeSeconds = time,
                    mistakes = mistakes
                )
            }
            val streak = AppSettingsStore.getDailyStreak(GameDestination.SUDOKU)

            if (currentState.isSoundEnabled) {
                soundManager.playVictory(viewModelScope)
            }

            _uiState.update {
                it.copy(
                    board = board,
                    mistakes = mistakes,
                    remainingEmptyCells = 0,
                    status = GameStatus.WON,
                    canUndo = false,
                    isPaused = false,
                    isNewBestTime = isNewBest,
                    previousBestTimeSeconds = if (isNewBest) previousBest else null,
                    dailyStreak = streak,
                    stats = loadAllStats(),
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = true,
                    completionBurst = completionBurst ?: if (preserveExistingBurst) it.completionBurst else null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    board = board,
                    mistakes = mistakes,
                    remainingEmptyCells = board.sumOf { row -> row.count { c -> c.value == 0 || c.isError } },
                    status = GameStatus.RUNNING,
                    canUndo = undoStack.isNotEmpty(),
                    completionBurst = completionBurst ?: if (preserveExistingBurst) it.completionBurst else null
                )
            }
            persistCurrentBoardState()
        }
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
        AppSettingsStore.setSudokuHandedness(getApplication(), handedness)
        _uiState.update { it.copy(handedness = handedness) }
    }

    fun setSwapActions(swap: Boolean) {
        AppSettingsStore.setSudokuSwapActions(getApplication(), swap)
        _uiState.update { it.copy(swapActions = swap) }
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

    fun resetStats(difficulty: SudokuDifficulty) {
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
        mistakeResetBannerJob?.cancel()
        soundManager.release()
    }
}
