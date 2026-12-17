package com.example.sudoku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.Handedness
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
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SudokuStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<List<List<SudokuCell>>>()
    private var timerJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(
        SudokuUiState(difficulty = statsRepository.getPreferredDifficulty())
    )
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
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
                        timerSeconds = saved.timerSeconds.coerceIn(0, 999),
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
                        stats = loadAllStats()
                    )
                }
                return
            }
        }

        startNewGame(statsRepository.getPreferredDifficulty())
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && !state.isPaused && timerJob?.isActive != true) {
            startTimer()
        }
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
                isNotesMode = state.isNotesMode
            )
        )
    }

    fun startNewGame(difficulty: SudokuDifficulty = _uiState.value.difficulty) {
        statsRepository.setPreferredDifficulty(difficulty)
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(_uiState.value.difficulty, won = false, timeSeconds = _uiState.value.timerSeconds)
        }
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        _uiState.update { it.copy(difficulty = difficulty) }

        viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                SudokuGenerator.generatePuzzle(difficulty)
            }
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
                    stats = loadAllStats()
                )
            }
        }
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
        if (_uiState.value.isPaused || _uiState.value.status == GameStatus.WON) return
        if (_uiState.value.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(selectedCell = row to col) }
    }

    fun toggleNotesMode() {
        if (_uiState.value.isPaused || _uiState.value.status == GameStatus.WON) return
        _uiState.update { it.copy(isNotesMode = !it.isNotesMode) }
        persistCurrentBoardState()
    }

    fun enterDigit(digit: Int) {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        val (r, c) = state.selectedCell ?: return
        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: return
        if (cell.isGiven) return

        if (state.status == GameStatus.READY) {
            startTimer()
        }

        undoStack.add(state.board)

        if (state.isNotesMode) {
            if (cell.value != 0) return
            val newNotes = if (digit in cell.notes) cell.notes - digit else cell.notes + digit
            val updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
                rowList.mapIndexed { colIdx, cur ->
                    if (rowIdx == r && colIdx == c) cur.copy(notes = newNotes) else cur
                }
            }
            if (state.isSoundEnabled) soundManager.playNoteTick()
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

        if (isError) {
            if (state.isSoundEnabled) soundManager.playError()
            if (state.isHapticsEnabled) hapticManager.performFlagHaptic()
        } else {
            if (state.isSoundEnabled) soundManager.playFlag()
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        }

        val newMistakes = if (newValue != 0 && isMistake) state.mistakes + 1 else state.mistakes
        if (newMistakes >= 3) {
            resetCurrentBoardAfterMistakeLimit()
            return
        }
        applyBoardUpdate(updatedBoard, newMistakes)
    }

    fun eraseCell() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        val (r, c) = state.selectedCell ?: return
        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: return
        if (cell.isGiven || (cell.value == 0 && cell.notes.isEmpty())) return

        undoStack.add(state.board)
        val updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
            rowList.mapIndexed { colIdx, cur ->
                if (rowIdx == r && colIdx == c) cur.copy(value = 0, notes = emptySet(), isError = false) else cur
            }
        }
        if (state.isSoundEnabled) soundManager.playUndo()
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
                isPaused = false
            )
        }
        mistakeResetBannerJob = viewModelScope.launch {
            delay(2200)
            _uiState.update { it.copy(showMistakeResetBanner = false) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        val prev = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playUndo()
        applyBoardUpdate(prev, state.mistakes)
    }

    private fun applyBoardUpdate(board: List<List<SudokuCell>>, mistakes: Int) {
        val remainingToSolve = board.sumOf { row -> row.count { it.value != it.solution } }
        val isWon = board.isNotEmpty() && remainingToSolve == 0

        if (isWon) {
            timerJob?.cancel()
            currentGameRecorded = true
            statsRepository.clearInProgressGame()
            val time = _uiState.value.timerSeconds
            val updatedStats = statsRepository.recordGameFinished(
                difficulty = _uiState.value.difficulty,
                won = true,
                timeSeconds = time
            )
            val isNewBest = updatedStats.bestTimeSeconds == time
            val currentState = _uiState.value
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.SUDOKU)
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
                    dailyStreak = streak,
                    stats = loadAllStats(),
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = true
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    board = board,
                    mistakes = mistakes,
                    remainingEmptyCells = board.sumOf { row -> row.count { c -> c.value == 0 || c.isError } },
                    status = GameStatus.RUNNING,
                    canUndo = undoStack.isNotEmpty()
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
        mistakeResetBannerJob?.cancel()
        soundManager.release()
    }
}
