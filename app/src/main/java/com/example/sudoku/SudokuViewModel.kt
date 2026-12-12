package com.example.sudoku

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
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: Map<SudokuDifficulty, SudokuStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val isDailyChallengeCompletedToday: Boolean = false
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SudokuStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<List<List<SudokuCell>>>()
    private var timerJob: Job? = null
    private var mistakeResetBannerJob: Job? = null
    private var currentGameRecorded = false
    private var lastFreePlayDifficulty: SudokuDifficulty = SudokuDifficulty.EASY

    private val _uiState = MutableStateFlow(SudokuUiState())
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
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.SUDOKU)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                dailyStreak = streak,
                stats = loadAllStats(),
                isDailyChallengeCompletedToday = dailyChallengeDone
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
                timerJob?.cancel()
                undoStack.clear()
                currentGameRecorded = false
                val emptyCount = saved.board.sumOf { row -> row.count { c -> c.value == 0 || c.isError } }
                val todayKey = DailyChallengeHelper.todayDateKey()
                val restoredDaily = saved.isDailyChallenge && saved.dailyChallengeDate == todayKey
                val restoredDailyDate = if (restoredDaily) todayKey else null
                if (!restoredDaily) {
                    lastFreePlayDifficulty = saved.difficulty
                }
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
                        isNewBestTime = false,
                        showVictoryDialog = false,
                        stats = loadAllStats(),
                        isDailyChallenge = restoredDaily,
                        dailyChallengeDate = restoredDailyDate,
                        isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                            GameDestination.SUDOKU,
                            todayKey
                        )
                    )
                }
                return
            }
        }

        startNewGame(SudokuDifficulty.EASY)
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

    fun startNewGame(difficulty: SudokuDifficulty = _uiState.value.difficulty) {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(_uiState.value.difficulty, won = false, timeSeconds = _uiState.value.timerSeconds)
        }
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        lastFreePlayDifficulty = difficulty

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
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    isDailyChallenge = false,
                    dailyChallengeDate = null
                )
            }
        }
    }

    fun startDailyChallenge() {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(_uiState.value.difficulty, won = false, timeSeconds = _uiState.value.timerSeconds)
        }
        if (!_uiState.value.isDailyChallenge) {
            lastFreePlayDifficulty = _uiState.value.difficulty
        }
        timerJob?.cancel()
        mistakeResetBannerJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val todayKey = DailyChallengeHelper.todayDateKey()
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.SUDOKU, todayKey)

        viewModelScope.launch {
            val board = withContext(Dispatchers.Default) {
                SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = seed)
            }
            val emptyCount = board.sumOf { row -> row.count { it.value == 0 } }
            _uiState.update {
                it.copy(
                    difficulty = SudokuDifficulty.MEDIUM,
                    board = board,
                    status = GameStatus.READY,
                    timerSeconds = 0,
                    selectedCell = null,
                    mistakes = 0,
                    resetCount = 0,
                    showMistakeResetBanner = false,
                    remainingEmptyCells = emptyCount,
                    canUndo = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = loadAllStats(),
                    isDailyChallenge = true,
                    dailyChallengeDate = todayKey,
                    isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                        GameDestination.SUDOKU,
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

    fun selectCell(row: Int, col: Int) {
        if (_uiState.value.status == GameStatus.WON) return
        if (_uiState.value.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update { it.copy(selectedCell = row to col) }
    }

    fun toggleNotesMode() {
        _uiState.update { it.copy(isNotesMode = !it.isNotesMode) }
        persistCurrentBoardState()
    }

    fun enterDigit(digit: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON) return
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
            if (state.isSoundEnabled) soundManager.playClick()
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
            if (state.isSoundEnabled) soundManager.playExplosion()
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
        if (state.status == GameStatus.WON) return
        val (r, c) = state.selectedCell ?: return
        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: return
        if (cell.isGiven || (cell.value == 0 && cell.notes.isEmpty())) return

        undoStack.add(state.board)
        val updatedBoard = state.board.mapIndexed { rowIdx, rowList ->
            rowList.mapIndexed { colIdx, cur ->
                if (rowIdx == r && colIdx == c) cur.copy(value = 0, notes = emptySet(), isError = false) else cur
            }
        }
        if (state.isSoundEnabled) soundManager.playClick()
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
                canUndo = false
            )
        }
        mistakeResetBannerJob = viewModelScope.launch {
            delay(2200)
            _uiState.update { it.copy(showMistakeResetBanner = false) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.status == GameStatus.WON) return
        val prev = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playClick()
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
            val todayKey = DailyChallengeHelper.todayDateKey()
            val wonTodayDailyChallenge = currentState.isDailyChallenge && currentState.dailyChallengeDate == todayKey
            if (wonTodayDailyChallenge) {
                AppSettingsStore.recordDailyChallengeWin(
                    getApplication(),
                    GameDestination.SUDOKU,
                    todayKey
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
                    isNewBestTime = isNewBest,
                    dailyStreak = streak,
                    stats = loadAllStats(),
                    isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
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
