package com.example.freecell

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FreeCellUiState(
    val game: FreeCellGameState = FreeCellGameState(),
    val dealGeneration: Int = 0,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selection: FreeCellSelection? = null,
    val canUndo: Boolean = false,
    val isAutoFoundationEnabled: Boolean = true,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: FreeCellStats = FreeCellStats(),
    val isNewBestTime: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val isDailyChallengeCompletedToday: Boolean = false
)

class FreeCellViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = FreeCellStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<FreeCellGameState>()
    private var initialDeal: FreeCellGameState = FreeCellGameState()
    private var timerJob: Job? = null
    private var autoFoundationJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(FreeCellUiState())
    val uiState: StateFlow<FreeCellUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.FREECELL)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                dailyStreak = streak,
                stats = statsRepository.getStats(),
                isDailyChallengeCompletedToday = dailyChallengeDone
            )
        }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && !saved.game.isWon && (saved.game.moves > 0 || saved.timerSeconds > 0)) {
            timerJob?.cancel()
            autoFoundationJob?.cancel()
            undoStack.clear()
            currentGameRecorded = false
            initialDeal = saved.initialDeal
            val todayKey = DailyChallengeHelper.todayDateKey()
            val restoredDaily = saved.isDailyChallenge && saved.dailyChallengeDate == todayKey
            val restoredDailyDate = if (restoredDaily) todayKey else null
            _uiState.update {
                it.copy(
                    game = saved.game,
                    dealGeneration = it.dealGeneration + 1,
                    status = GameStatus.RUNNING,
                    timerSeconds = saved.timerSeconds.coerceIn(0, 999),
                    selection = null,
                    canUndo = false,
                    isAutoFoundationEnabled = saved.isAutoFoundationEnabled,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = statsRepository.getStats(),
                    isDailyChallenge = restoredDaily,
                    dailyChallengeDate = restoredDailyDate,
                    isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                        GameDestination.FREECELL,
                        todayKey
                    )
                )
            }
            return
        }

        startNewGame()
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && !state.game.isWon) {
            if (timerJob?.isActive != true) {
                startTimer()
            }
            if (state.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            }
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        persistCurrentBoardState()
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        if (state.status == GameStatus.WON || state.game.isWon) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.game.moves > 0 ||
            state.timerSeconds > 0
        if (!hasProgress) return

        statsRepository.saveInProgressGame(
            FreeCellSavedGame(
                game = state.game,
                initialDeal = initialDeal,
                timerSeconds = state.timerSeconds,
                isAutoFoundationEnabled = state.isAutoFoundationEnabled,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame() {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        initialDeal = FreeCellEngine.newDeal()

        _uiState.update {
            it.copy(
                game = initialDeal,
                dealGeneration = it.dealGeneration + 1,
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = false,
                dailyChallengeDate = null
            )
        }
    }

    fun startDailyChallenge() {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val todayKey = DailyChallengeHelper.todayDateKey()
        initialDeal = FreeCellEngine.newDeal(
            dealNumber = DailyChallengeHelper.dailyDealNumberForFreeCell(todayKey)
        )

        _uiState.update {
            it.copy(
                game = initialDeal,
                dealGeneration = it.dealGeneration + 1,
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = true,
                dailyChallengeDate = todayKey,
                isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                    GameDestination.FREECELL,
                    todayKey
                )
            )
        }
    }

    fun restartCurrentMode() {
        if (_uiState.value.isDailyChallenge) {
            startDailyChallenge()
        } else {
            startNewGame()
        }
    }

    fun toggleDailyChallengeMode() {
        if (_uiState.value.isDailyChallenge) {
            startNewGame()
        } else {
            startDailyChallenge()
        }
    }

    fun restartCurrentDeal() {
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        _uiState.update {
            it.copy(
                game = initialDeal,
                dealGeneration = it.dealGeneration + 1,
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                isNewBestTime = false,
                showVictoryDialog = false
            )
        }
    }

    fun setAutoFoundationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isAutoFoundationEnabled = enabled) }
        persistCurrentBoardState()
        if (enabled && _uiState.value.status == GameStatus.RUNNING) {
            scheduleAutoFoundations()
        }
    }

    fun onFreeCellClick(cellIdx: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON) return
        val sel = state.selection

        if (sel != null) {
            if (sel is FreeCellSelection.FreeCell && sel.index == cellIdx) {
                val smart = FreeCellEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart)
                } else {
                    _uiState.update { it.copy(selection = null) }
                }
                return
            }
            val next = when (sel) {
                is FreeCellSelection.FreeCell -> FreeCellEngine.moveFreeCellToFreeCell(state.game, sel.index, cellIdx)
                is FreeCellSelection.Tableau -> {
                    val pile = state.game.tableau.getOrNull(sel.col)
                    if (pile != null && sel.cardIndex == pile.lastIndex) {
                        FreeCellEngine.moveTableauToFreeCell(state.game, sel.col, cellIdx)
                    } else null
                }
                is FreeCellSelection.Foundation -> null
            }
            if (next != null) {
                applyMove(next)
                return
            }
        }

        if (state.game.freeCells.getOrNull(cellIdx) != null) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = FreeCellSelection.FreeCell(cellIdx)) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onFoundationClick(foundationIdx: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON) return
        val sel = state.selection

        if (sel != null) {
            val next = when (sel) {
                is FreeCellSelection.FreeCell -> FreeCellEngine.moveFreeCellToFoundation(state.game, sel.index, foundationIdx)
                is FreeCellSelection.Tableau -> {
                    val pile = state.game.tableau.getOrNull(sel.col)
                    if (pile != null && sel.cardIndex == pile.lastIndex) {
                        FreeCellEngine.moveTableauToFoundation(state.game, sel.col, foundationIdx)
                    } else null
                }
                is FreeCellSelection.Foundation -> null
            }
            if (next != null) {
                applyMove(next)
                return
            }
        }

        if (state.game.foundations.getOrNull(foundationIdx)?.isNotEmpty() == true) {
            val newSel = if (sel == FreeCellSelection.Foundation(foundationIdx)) null else FreeCellSelection.Foundation(foundationIdx)
            _uiState.update { it.copy(selection = newSel) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onTableauCardClick(col: Int, cardIndex: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON) return
        val pile = state.game.tableau.getOrNull(col) ?: return
        val sel = state.selection

        if (sel != null) {
            if (sel is FreeCellSelection.Tableau && sel.col == col && sel.cardIndex == cardIndex) {
                val smart = FreeCellEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart)
                } else {
                    _uiState.update { it.copy(selection = null) }
                }
                return
            }
            val next = when (sel) {
                is FreeCellSelection.FreeCell -> FreeCellEngine.moveFreeCellToTableau(state.game, sel.index, col)
                is FreeCellSelection.Tableau -> FreeCellEngine.moveTableauToTableau(state.game, sel.col, sel.cardIndex, col)
                is FreeCellSelection.Foundation -> FreeCellEngine.moveFoundationToTableau(state.game, sel.index, col)
            }
            if (next != null) {
                applyMove(next)
                return
            }
        }

        if (cardIndex in pile.indices && FreeCellEngine.isOrderedRun(pile, cardIndex)) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = FreeCellSelection.Tableau(col, cardIndex)) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun undo() {
        if (_uiState.value.status == GameStatus.WON) return
        autoFoundationJob?.cancel()
        val prev = undoStack.removeLastOrNull() ?: return
        if (_uiState.value.isSoundEnabled) soundManager.playClick()
        _uiState.update {
            it.copy(
                game = prev,
                selection = null,
                canUndo = undoStack.isNotEmpty()
            )
        }
        persistCurrentBoardState()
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
        _uiState.update { it.copy(showStatsDialog = show, stats = statsRepository.getStats()) }
    }

    fun showDailyStreakDialog(show: Boolean) {
        _uiState.update { it.copy(showDailyStreakDialog = show) }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun resetStats() {
        statsRepository.resetStats()
        _uiState.update { it.copy(stats = statsRepository.getStats()) }
    }

    private fun applyMove(next: FreeCellGameState, recordUndo: Boolean = true) {
        val currentState = _uiState.value
        if (recordUndo) {
            undoStack.add(currentState.game)
        }
        if (currentState.status == GameStatus.READY) {
            startTimer()
        }
        if (currentState.isSoundEnabled) soundManager.playFlag()
        if (currentState.isHapticsEnabled) hapticManager.performRevealHaptic()

        if (next.isWon) {
            handleWin(next)
        } else {
            _uiState.update {
                it.copy(
                    game = next,
                    status = GameStatus.RUNNING,
                    selection = null,
                    canUndo = undoStack.isNotEmpty()
                )
            }
            persistCurrentBoardState()
            if (currentState.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            }
        }
    }

    private fun scheduleAutoFoundations() {
        autoFoundationJob?.cancel()
        autoFoundationJob = viewModelScope.launch {
            while (isActive) {
                delay(90)
                val current = _uiState.value
                if (current.status == GameStatus.WON || !current.isAutoFoundationEnabled) break
                val step = FreeCellEngine.stepSafeAutoFoundation(current.game) ?: break
                if (current.isSoundEnabled) soundManager.playClick()
                if (step.isWon) {
                    handleWin(step)
                    break
                } else {
                    _uiState.update { it.copy(game = step) }
                }
            }
            persistCurrentBoardState()
        }
    }

    private fun handleWin(wonState: FreeCellGameState) {
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        currentGameRecorded = true
        statsRepository.clearInProgressGame()
        val time = _uiState.value.timerSeconds
        val updatedStats = statsRepository.recordGameFinished(
            won = true,
            timeSeconds = time,
            moves = wonState.moves
        )
        val isNewBest = updatedStats.bestTimeSeconds == time
        val currentState = _uiState.value
        val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.FREECELL)
        val todayKey = DailyChallengeHelper.todayDateKey()
        val wonTodayDailyChallenge = currentState.isDailyChallenge && currentState.dailyChallengeDate == todayKey
        if (wonTodayDailyChallenge) {
            AppSettingsStore.recordDailyChallengeWin(
                getApplication(),
                GameDestination.FREECELL,
                todayKey
            )
        }
        val streak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)

        if (currentState.isSoundEnabled) {
            soundManager.playVictory(viewModelScope)
        }

        _uiState.update {
            it.copy(
                game = wonState,
                status = GameStatus.WON,
                selection = null,
                canUndo = false,
                stats = updatedStats,
                isNewBestTime = isNewBest,
                dailyStreak = streak,
                isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
                showDailyStreakDialog = isFirstWinToday,
                showVictoryDialog = true
            )
        }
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
        autoFoundationJob?.cancel()
        soundManager.release()
    }
}
