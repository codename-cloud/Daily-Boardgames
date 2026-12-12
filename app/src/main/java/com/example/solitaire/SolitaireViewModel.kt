package com.example.solitaire

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeHelper
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.Handedness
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

data class SolitaireUiState(
    val game: SolitaireGameState = SolitaireGameState(),
    val dealGeneration: Int = 0,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selection: SolitaireSelection? = null,
    val canUndo: Boolean = false,
    val canAutoComplete: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.LEFT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: SolitaireStats = SolitaireStats(),
    val isNewBestTime: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val isDailyChallengeCompletedToday: Boolean = false
)

class SolitaireViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SolitaireStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<SolitaireGameState>()
    private var initialDeal: SolitaireGameState = SolitaireGameState()
    private var timerJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(SolitaireUiState())
    val uiState: StateFlow<SolitaireUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.SOLITAIRE)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.solitaireHandedness,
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
            autoCompleteJob?.cancel()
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
                    canAutoComplete = SolitaireEngine.canAutoComplete(saved.game),
                    isAutoCompleting = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = statsRepository.getStats(),
                    isDailyChallenge = restoredDaily,
                    dailyChallengeDate = restoredDailyDate,
                    isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                        GameDestination.SOLITAIRE,
                        todayKey
                    )
                )
            }
            return
        }

        startNewGame(SolitaireDrawMode.DRAW_1)
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && !state.game.isWon && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        autoCompleteJob?.cancel()
        if (_uiState.value.isAutoCompleting) {
            _uiState.update { it.copy(isAutoCompleting = false) }
        }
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
            SolitaireSavedGame(
                game = state.game,
                initialDeal = initialDeal,
                timerSeconds = state.timerSeconds,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(drawMode: SolitaireDrawMode = _uiState.value.game.drawMode) {
        if (currentGameRecorded.not() && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        autoCompleteJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        initialDeal = SolitaireEngine.newDeal(drawMode = drawMode)

        _uiState.update {
            it.copy(
                game = initialDeal,
                dealGeneration = it.dealGeneration + 1,
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = false,
                dailyChallengeDate = null
            )
        }
    }

    fun startDailyChallenge() {
        if (currentGameRecorded.not() && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        autoCompleteJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val todayKey = DailyChallengeHelper.todayDateKey()
        initialDeal = SolitaireEngine.newDeal(
            drawMode = SolitaireDrawMode.DRAW_1,
            seed = DailyChallengeHelper.dailySeedFor(GameDestination.SOLITAIRE, todayKey)
        )

        _uiState.update {
            it.copy(
                game = initialDeal,
                dealGeneration = it.dealGeneration + 1,
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = true,
                dailyChallengeDate = todayKey,
                isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                    GameDestination.SOLITAIRE,
                    todayKey
                )
            )
        }
    }

    fun restartCurrentMode() {
        if (_uiState.value.isDailyChallenge) {
            startDailyChallenge()
        } else {
            startNewGame(_uiState.value.game.drawMode)
        }
    }

    fun toggleDailyChallengeMode() {
        if (_uiState.value.isDailyChallenge) {
            startNewGame(_uiState.value.game.drawMode)
        } else {
            startDailyChallenge()
        }
    }

    fun restartCurrentDeal() {
        timerJob?.cancel()
        autoCompleteJob?.cancel()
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
                canAutoComplete = false,
                isAutoCompleting = false,
                isNewBestTime = false,
                showVictoryDialog = false
            )
        }
    }

    fun setDrawMode(mode: SolitaireDrawMode) {
        if (mode == _uiState.value.game.drawMode && !_uiState.value.isDailyChallenge) return
        startNewGame(mode)
    }

    fun onStockClick() {
        if (_uiState.value.status == GameStatus.WON || _uiState.value.isAutoCompleting) return
        val next = SolitaireEngine.drawFromStock(_uiState.value.game) ?: return
        applyMove(next, isCardPlace = false)
    }

    fun onWasteClick() {
        val state = _uiState.value
        if (state.status == GameStatus.WON || state.isAutoCompleting) return
        if (state.game.waste.isEmpty()) return

        if (state.selection == SolitaireSelection.Waste) {
            // Second tap auto-moves waste card
            val moved = SolitaireEngine.smartMove(state.game, SolitaireSelection.Waste)
            if (moved != null) {
                applyMove(moved, isCardPlace = true)
            } else {
                _uiState.update { it.copy(selection = null) }
            }
        } else {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = SolitaireSelection.Waste) }
        }
    }

    fun onFoundationClick(foundationIdx: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON || state.isAutoCompleting) return
        val sel = state.selection

        if (sel != null) {
            val next = when (sel) {
                is SolitaireSelection.Waste -> SolitaireEngine.moveWasteToFoundation(state.game, foundationIdx)
                is SolitaireSelection.Tableau -> SolitaireEngine.moveTableauToFoundation(state.game, sel.col, foundationIdx)
                is SolitaireSelection.Foundation -> null
            }
            if (next != null) {
                applyMove(next, isCardPlace = true)
                return
            }
        }

        // Select foundation top card if present
        if (state.game.foundations.getOrNull(foundationIdx)?.isNotEmpty() == true) {
            val newSel = if (sel == SolitaireSelection.Foundation(foundationIdx)) null else SolitaireSelection.Foundation(foundationIdx)
            _uiState.update { it.copy(selection = newSel) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onTableauCardClick(col: Int, cardIndex: Int) {
        val state = _uiState.value
        if (state.status == GameStatus.WON || state.isAutoCompleting) return
        val pile = state.game.tableau.getOrNull(col) ?: return

        val sel = state.selection
        if (sel != null) {
            // Tapping the same selected card triggers smart auto-move
            if (sel is SolitaireSelection.Tableau && sel.col == col && sel.cardIndex == cardIndex) {
                val smart = SolitaireEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart, isCardPlace = true)
                } else {
                    _uiState.update { it.copy(selection = null) }
                }
                return
            }

            // Try moving current selection onto this tableau column
            val next = when (sel) {
                is SolitaireSelection.Waste -> SolitaireEngine.moveWasteToTableau(state.game, col)
                is SolitaireSelection.Tableau -> SolitaireEngine.moveTableauToTableau(state.game, sel.col, sel.cardIndex, col)
                is SolitaireSelection.Foundation -> SolitaireEngine.moveFoundationToTableau(state.game, sel.index, col)
            }
            if (next != null) {
                applyMove(next, isCardPlace = true)
                return
            }
        }

        // Otherwise select the tapped face-up card (or stack starting at cardIndex)
        val tappedCard = pile.getOrNull(cardIndex)
        if (tappedCard != null && tappedCard.isFaceUp) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = SolitaireSelection.Tableau(col, cardIndex)) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun undo() {
        if (_uiState.value.isAutoCompleting || _uiState.value.status == GameStatus.WON) return
        val previous = undoStack.removeLastOrNull() ?: return
        if (_uiState.value.isSoundEnabled) soundManager.playClick()
        _uiState.update {
            it.copy(
                game = previous,
                selection = null,
                canUndo = undoStack.isNotEmpty(),
                canAutoComplete = SolitaireEngine.canAutoComplete(previous)
            )
        }
        persistCurrentBoardState()
    }

    fun triggerAutoComplete() {
        val state = _uiState.value
        if (!state.canAutoComplete || state.isAutoCompleting) return
        _uiState.update { it.copy(isAutoCompleting = true, selection = null) }
        autoCompleteJob?.cancel()
        autoCompleteJob = viewModelScope.launch {
            while (isActive) {
                val current = _uiState.value.game
                val next = SolitaireEngine.stepAutoComplete(current) ?: break
                applyMove(next, isCardPlace = true, recordUndo = false, performHaptic = false)
                if (next.isWon) break
                delay(90)
            }
            _uiState.update { it.copy(isAutoCompleting = false) }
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
        AppSettingsStore.setSolitaireHandedness(getApplication(), handedness)
        _uiState.update { it.copy(handedness = handedness) }
    }

    fun showSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun showStatsDialog(show: Boolean) {
        _uiState.update {
            it.copy(showStatsDialog = show, stats = statsRepository.getStats())
        }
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

    private fun applyMove(
        next: SolitaireGameState,
        isCardPlace: Boolean,
        recordUndo: Boolean = true,
        performHaptic: Boolean = true
    ) {
        val currentState = _uiState.value
        if (recordUndo) {
            undoStack.add(currentState.game)
        }
        if (currentState.status == GameStatus.READY) {
            startTimer()
        }

        if (currentState.isSoundEnabled) {
            if (isCardPlace) soundManager.playFlag() else soundManager.playClick()
        }
        if (performHaptic && currentState.isHapticsEnabled && isCardPlace) {
            hapticManager.performRevealHaptic()
        }

        if (next.isWon) {
            timerJob?.cancel()
            currentGameRecorded = true
            statsRepository.clearInProgressGame()
            val time = _uiState.value.timerSeconds
            val updatedStats = statsRepository.recordGameFinished(
                won = true,
                timeSeconds = time,
                moves = next.moves
            )
            val isNewBest = updatedStats.bestTimeSeconds == time
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.SOLITAIRE)
            val todayKey = DailyChallengeHelper.todayDateKey()
            val wonTodayDailyChallenge = currentState.isDailyChallenge && currentState.dailyChallengeDate == todayKey
            if (wonTodayDailyChallenge) {
                AppSettingsStore.recordDailyChallengeWin(
                    getApplication(),
                    GameDestination.SOLITAIRE,
                    todayKey
                )
            }
            val streak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)

            if (currentState.isSoundEnabled) {
                soundManager.playVictory(viewModelScope)
            }

            _uiState.update {
                it.copy(
                    game = next,
                    status = GameStatus.WON,
                    selection = null,
                    canUndo = false,
                    canAutoComplete = false,
                    isAutoCompleting = false,
                    stats = updatedStats,
                    isNewBestTime = isNewBest,
                    dailyStreak = streak,
                    isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = true
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    game = next,
                    status = GameStatus.RUNNING,
                    selection = null,
                    canUndo = undoStack.isNotEmpty(),
                    canAutoComplete = SolitaireEngine.canAutoComplete(next)
                )
            }
            if (!currentState.isAutoCompleting) {
                persistCurrentBoardState()
            }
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
        autoCompleteJob?.cancel()
        soundManager.release()
    }
}
