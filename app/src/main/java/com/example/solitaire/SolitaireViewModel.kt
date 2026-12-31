package com.example.solitaire

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cards.CardPlayabilityStatus
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.Handedness
import com.example.common.HapticManager
import com.example.common.MAX_GAME_TIMER_SECONDS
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

data class SolitaireUiState(
    val game: SolitaireGameState = SolitaireGameState(),
    val dealGeneration: Int = 0,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selection: SolitaireSelection? = null,
    val canUndo: Boolean = false,
    val canAutoComplete: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val isNoMoreMoves: Boolean = false,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.LEFT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val statsByMode: Map<SolitaireDrawMode, SolitaireStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class SolitaireViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SolitaireStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<SolitaireGameState>()
    private var initialDeal: SolitaireGameState = SolitaireGameState()
    private var timerJob: Job? = null
    private var dealJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var playabilityCheckJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(SolitaireUiState())
    val uiState: StateFlow<SolitaireUiState> = _uiState.asStateFlow()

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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.solitaireHandedness,
                dailyStreak = streak,
                statsByMode = statsRepository.getAllStats()
            )
        }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && !saved.game.isWon && (saved.game.moves > 0 || saved.timerSeconds > 0)) {
            statsRepository.setPreferredDrawMode(saved.game.drawMode)
            timerJob?.cancel()
            dealJob?.cancel()
            autoCompleteJob?.cancel()
            undoStack.clear()
            currentGameRecorded = false
            initialDeal = saved.initialDeal
            _uiState.update {
                it.copy(
                    game = saved.game,
                    dealGeneration = it.dealGeneration + 1,
                    status = GameStatus.RUNNING,
                    timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                    selection = null,
                    canUndo = false,
                    canAutoComplete = SolitaireEngine.canAutoComplete(saved.game),
                    isAutoCompleting = false,
                    isNoMoreMoves = false,
                    isPaused = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    statsByMode = statsRepository.getAllStats(),
                    isDailyChallenge = saved.isDailyChallenge,
                    dailyChallengeDate = if (saved.isDailyChallenge) {
                        saved.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                    } else {
                        null
                    }
                )
            }
            schedulePlayabilityCheck(saved.game)
            return
        }

        val preferredDrawMode = statsRepository.getPreferredDrawMode()
        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SOLITAIRE, preferredDrawMode.name)
        startNewGame(preferredDrawMode, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        if (state.status != GameStatus.READY || state.game.moves > 0) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SOLITAIRE, state.game.drawMode.name)
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(drawMode = state.game.drawMode, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(
                GameDestination.SOLITAIRE,
                state.game.drawMode.name
            )
            startNewGame(drawMode = state.game.drawMode, isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && !state.game.isWon) {
            if (timerJob?.isActive != true) {
                startTimer()
            }
            if (!state.isAutoCompleting) {
                schedulePlayabilityCheck(state.game)
            }
        }
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        dealJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        currentGameRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                statsByMode = statsRepository.getAllStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)
            )
        }
        restoreOrStartNewGame()
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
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

    fun startNewGame(
        drawMode: SolitaireDrawMode = _uiState.value.game.drawMode,
        isDailyChallenge: Boolean = false
    ) {
        statsRepository.setPreferredDrawMode(drawMode)
        if (currentGameRecorded.not() && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                mode = _uiState.value.game.drawMode,
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        dealJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SOLITAIRE, drawMode.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        _uiState.update {
            it.copy(
                game = it.game.copy(drawMode = drawMode),
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNoMoreMoves = false,
                isPaused = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                statsByMode = statsRepository.getAllStats(),
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }

        dealJob = viewModelScope.launch {
            val deal = withContext(Dispatchers.Default) {
                val seed = if (effectiveDaily) {
                    DailyChallengeSeeds.seedFor(dailyDate, GameDestination.SOLITAIRE, drawMode.name)
                } else {
                    null
                }
                SolitaireEngine.newDeal(drawMode = drawMode, seed = seed)
            }
            if (!isActive) return@launch
            initialDeal = deal
            _uiState.update {
                it.copy(
                    game = deal,
                    dealGeneration = it.dealGeneration + 1,
                    status = GameStatus.READY,
                    timerSeconds = 0,
                    selection = null,
                    canUndo = false,
                    canAutoComplete = false,
                    isAutoCompleting = false,
                    isPaused = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    statsByMode = statsRepository.getAllStats(),
                    isDailyChallenge = effectiveDaily,
                    dailyChallengeDate = dailyDate
                )
            }
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(drawMode = _uiState.value.game.drawMode, isDailyChallenge = daily)
    }

    fun restartCurrentDeal() {
        val currentState = _uiState.value
        if (currentState.isDailyChallenge &&
            (currentState.status == GameStatus.WON ||
                DailyChallengeStore.isCompletedToday(GameDestination.SOLITAIRE, currentState.game.drawMode.name))
        ) {
            startNewGame(drawMode = currentState.game.drawMode, isDailyChallenge = false)
            return
        }
        timerJob?.cancel()
        dealJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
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
                isNoMoreMoves = false,
                isPaused = false,
                isNewBestTime = false,
                showVictoryDialog = false
            )
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING || state.game.isWon) return
        if (state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        } else {
            timerJob?.cancel()
            autoCompleteJob?.cancel()
            _uiState.update { it.copy(isPaused = true, isAutoCompleting = false) }
            persistCurrentBoardState()
        }
    }

    fun resumeGame() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && state.isPaused && !state.game.isWon) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        }
    }

    fun setDrawMode(mode: SolitaireDrawMode) {
        if (mode == _uiState.value.game.drawMode) return
        startNewGame(drawMode = mode, isDailyChallenge = _uiState.value.isDailyChallenge)
    }

    fun onStockClick() {
        if (dealJob?.isActive == true || _uiState.value.isPaused || _uiState.value.status == GameStatus.WON || _uiState.value.isAutoCompleting) return
        val next = SolitaireEngine.drawFromStock(_uiState.value.game) ?: return
        applyMove(next, isCardPlace = false)
    }

    fun onWasteClick() {
        val state = _uiState.value
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        if (state.game.waste.isEmpty()) return

        val singleTap = AppSettingsStore.settings.value.solitaireSingleTapAutoMove
        if (singleTap) {
            val smart = SolitaireEngine.smartMove(state.game, SolitaireSelection.Waste)
            if (smart != null) {
                applyMove(smart, isCardPlace = true)
                return
            }
        }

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
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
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
            if (newSel != null && state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = newSel) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onTableauCardClick(col: Int, cardIndex: Int) {
        val state = _uiState.value
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        val pile = state.game.tableau.getOrNull(col) ?: return

        val sel = state.selection
        val tappedCard = pile.getOrNull(cardIndex)
        val singleTap = AppSettingsStore.settings.value.solitaireSingleTapAutoMove
        if (singleTap && sel == null && tappedCard != null && tappedCard.isFaceUp) {
            val potentialSel = SolitaireSelection.Tableau(col, cardIndex)
            val smart = SolitaireEngine.smartMove(state.game, potentialSel)
            if (smart != null) {
                applyMove(smart, isCardPlace = true)
                return
            }
        }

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
        if (tappedCard != null && tappedCard.isFaceUp) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            _uiState.update { it.copy(selection = SolitaireSelection.Tableau(col, cardIndex)) }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.isPaused || state.isAutoCompleting || state.status == GameStatus.WON) return
        val previous = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playUndo()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update {
            it.copy(
                game = previous,
                selection = null,
                canUndo = undoStack.isNotEmpty(),
                canAutoComplete = SolitaireEngine.canAutoComplete(previous),
                isNoMoreMoves = false
            )
        }
        persistCurrentBoardState()
        schedulePlayabilityCheck(previous)
    }

    fun triggerAutoComplete() {
        val state = _uiState.value
        if (state.isPaused || !state.canAutoComplete || state.isAutoCompleting) return
        if (state.isHapticsEnabled) hapticManager.performCompletionHaptic()
        playabilityCheckJob?.cancel()
        _uiState.update { it.copy(isAutoCompleting = true, isNoMoreMoves = false, selection = null) }
        autoCompleteJob?.cancel()
        autoCompleteJob = viewModelScope.launch {
            while (isActive) {
                val current = _uiState.value.game
                val next = SolitaireEngine.stepAutoComplete(current) ?: break
                val isFoundationMove = next.foundationCardCount > current.foundationCardCount
                applyMove(next, isCardPlace = isFoundationMove, recordUndo = false, performHaptic = false)
                if (next.isWon) break
                delay(if (isFoundationMove) 95L else 120L)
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
            it.copy(showStatsDialog = show, statsByMode = statsRepository.getAllStats())
        }
    }

    fun showDailyStreakDialog(show: Boolean) {
        _uiState.update { it.copy(showDailyStreakDialog = show) }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun resetStats(mode: SolitaireDrawMode) {
        statsRepository.resetStats(mode)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats()) }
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

        if (currentState.isSoundEnabled && !next.isWon) {
            when {
                next.foundationCardCount > currentState.game.foundationCardCount -> {
                    val movedFoundationSize = next.foundations.indices
                        .firstOrNull { idx -> next.foundations[idx].size > currentState.game.foundations[idx].size }
                        ?.let { idx -> next.foundations[idx].size }
                        ?: 1
                    soundManager.playAscendingChime(movedFoundationSize - 1)
                }
                isCardPlace -> soundManager.playCardSlide()
                else -> soundManager.playCardSlide()
            }
        }
        if (performHaptic && currentState.isHapticsEnabled) {
            val completedFoundation = next.foundations.indices.any { idx ->
                next.foundations[idx].size == 13 && currentState.game.foundations[idx].size < 13
            }
            if (completedFoundation) {
                hapticManager.performCompletionHaptic()
            } else {
                hapticManager.performRevealHaptic()
            }
        }

        if (next.isWon) {
            timerJob?.cancel()
            playabilityCheckJob?.cancel()
            currentGameRecorded = true
            statsRepository.clearInProgressGame()
            val time = _uiState.value.timerSeconds
            val mode = currentState.game.drawMode
            val previousBest = currentState.statsByMode[mode]?.bestTimeSeconds
            val updatedStats = statsRepository.recordGameFinished(
                mode = mode,
                won = true,
                timeSeconds = time,
                moves = next.moves
            )
            val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
            val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.SOLITAIRE)
            val streak = AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE)
            if (currentState.isDailyChallenge) {
                DailyChallengeStore.recordCompletion(
                    context = getApplication(),
                    game = GameDestination.SOLITAIRE,
                    variantKey = mode.name,
                    dateKey = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey(),
                    timeSeconds = time,
                    moves = next.moves
                )
            }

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
                    isNoMoreMoves = false,
                    isPaused = false,
                    statsByMode = statsRepository.getAllStats(),
                    isNewBestTime = isNewBest,
                    previousBestTimeSeconds = if (isNewBest) previousBest else null,
                    dailyStreak = streak,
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
                    canAutoComplete = SolitaireEngine.canAutoComplete(next),
                    isNoMoreMoves = false
                )
            }
            if (!currentState.isAutoCompleting) {
                persistCurrentBoardState()
                schedulePlayabilityCheck(next)
            }
        }
    }

    private fun schedulePlayabilityCheck(game: SolitaireGameState) {
        playabilityCheckJob?.cancel()
        if (game.isWon || SolitaireEngine.canAutoComplete(game)) return
        playabilityCheckJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                SolitaireDeadlockChecker.checkPlayability(game)
            }
            if (!isActive) return@launch
            _uiState.update { state ->
                if (state.game === game && !state.game.isWon && !state.isAutoCompleting) {
                    state.copy(isNoMoreMoves = (result == CardPlayabilityStatus.NO_MORE_MOVES))
                } else {
                    state
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val baseSeconds = _uiState.value.timerSeconds
            val startNano = System.nanoTime() - baseSeconds * 1_000_000_000L
            while (isActive && _uiState.value.timerSeconds < MAX_GAME_TIMER_SECONDS) {
                val elapsedNanos = (System.nanoTime() - startNano).coerceAtLeast(0L)
                val targetSeconds = (elapsedNanos / 1_000_000_000L).toInt() + 1
                val delayMs = ((targetSeconds * 1_000_000_000L - elapsedNanos) / 1_000_000L).coerceIn(1L, 1000L)
                delay(delayMs)
                if (!isActive) break
                val actualSeconds = (((System.nanoTime() - startNano).coerceAtLeast(0L)) / 1_000_000_000L)
                    .toInt()
                    .coerceAtMost(MAX_GAME_TIMER_SECONDS)
                if (actualSeconds > _uiState.value.timerSeconds) {
                    _uiState.update { it.copy(timerSeconds = actualSeconds) }
                    if (actualSeconds % 5 == 0) {
                        persistCurrentBoardState()
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        persistCurrentBoardState()
        timerJob?.cancel()
        dealJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        soundManager.release()
    }
}
