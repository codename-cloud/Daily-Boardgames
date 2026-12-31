package com.example.freecell

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cards.CardPlayabilityStatus
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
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

data class FreeCellUiState(
    val game: FreeCellGameState = FreeCellGameState(),
    val dealGeneration: Int = 0,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selection: FreeCellSelection? = null,
    val canUndo: Boolean = false,
    val canAutoComplete: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val isNoMoreMoves: Boolean = false,
    val moveBlockedMessage: String? = null,
    val isAutoFoundationEnabled: Boolean = true,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: FreeCellStats = FreeCellStats(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class FreeCellViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = FreeCellStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<FreeCellGameState>()
    private var initialDeal: FreeCellGameState = FreeCellGameState()
    private var timerJob: Job? = null
    private var dealJob: Job? = null
    private var noticeJob: Job? = null
    private var autoFoundationJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var playabilityCheckJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(FreeCellUiState())
    val uiState: StateFlow<FreeCellUiState> = _uiState.asStateFlow()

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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                dailyStreak = streak,
                stats = statsRepository.getStats()
            )
        }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && !saved.game.isWon && (saved.game.moves > 0 || saved.timerSeconds > 0)) {
            timerJob?.cancel()
            dealJob?.cancel()
            noticeJob?.cancel()
            autoFoundationJob?.cancel()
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
                    canAutoComplete = shouldOfferAutoComplete(saved.game, saved.isAutoFoundationEnabled, isAutoCompleting = false),
                    isAutoCompleting = false,
                    isNoMoreMoves = false,
                    moveBlockedMessage = null,
                    isAutoFoundationEnabled = saved.isAutoFoundationEnabled,
                    isPaused = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = statsRepository.getStats(),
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

        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.FREECELL, "CLASSIC")
        startNewGame(isDailyChallenge = startDaily)
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        val streak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)
        _uiState.update { it.copy(stats = statsRepository.getStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        dealJob?.cancel()
        noticeJob?.cancel()
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        currentGameRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                stats = statsRepository.getStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)
            )
        }
        restoreOrStartNewGame()
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        if (state.status != GameStatus.READY || state.game.moves > 0) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.FREECELL, "CLASSIC")
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(GameDestination.FREECELL, "CLASSIC")
            startNewGame(isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && !state.game.isWon) {
            if (timerJob?.isActive != true) {
                startTimer()
            }
            if (state.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            } else if (!state.isAutoCompleting) {
                schedulePlayabilityCheck(state.game)
            }
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        if (_uiState.value.isAutoCompleting) {
            _uiState.update {
                it.copy(
                    isAutoCompleting = false,
                    canAutoComplete = shouldOfferAutoComplete(it.game, it.isAutoFoundationEnabled, isAutoCompleting = false)
                )
            }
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

    fun startNewGame(isDailyChallenge: Boolean = false) {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        dealJob?.cancel()
        noticeJob?.cancel()
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.FREECELL, "CLASSIC")
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                timerSeconds = 0,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNoMoreMoves = false,
                moveBlockedMessage = null,
                isPaused = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }

        dealJob = viewModelScope.launch {
            val deal = withContext(Dispatchers.Default) {
                if (effectiveDaily) {
                    val dailyDealNum = DailyChallengeSeeds.dailyDealNumberFor(
                        epochDay = DailyChallengeSeeds.epochDayForDateKey(dailyDate),
                        game = GameDestination.FREECELL,
                        variantKey = "CLASSIC",
                        maxExclusive = 99_999
                    )
                    FreeCellEngine.newDeal(dealNumber = dailyDealNum)
                } else {
                    FreeCellEngine.newDeal()
                }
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
                    canAutoComplete = shouldOfferAutoComplete(deal, it.isAutoFoundationEnabled, isAutoCompleting = false),
                    isAutoCompleting = false,
                    moveBlockedMessage = null,
                    isPaused = false,
                    isNewBestTime = false,
                    showVictoryDialog = false,
                    stats = statsRepository.getStats(),
                    isDailyChallenge = effectiveDaily,
                    dailyChallengeDate = dailyDate
                )
            }
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(isDailyChallenge = daily)
    }

    fun restartCurrentDeal() {
        val currentState = _uiState.value
        if (currentState.isDailyChallenge &&
            (currentState.status == GameStatus.WON ||
                DailyChallengeStore.isCompletedToday(GameDestination.FREECELL, "CLASSIC"))
        ) {
            startNewGame(isDailyChallenge = false)
            return
        }
        timerJob?.cancel()
        dealJob?.cancel()
        noticeJob?.cancel()
        autoFoundationJob?.cancel()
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
                canAutoComplete = shouldOfferAutoComplete(initialDeal, it.isAutoFoundationEnabled, isAutoCompleting = false),
                isAutoCompleting = false,
                isNoMoreMoves = false,
                moveBlockedMessage = null,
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
            if (state.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            }
        } else {
            timerJob?.cancel()
            autoFoundationJob?.cancel()
            autoCompleteJob?.cancel()
            _uiState.update {
                it.copy(
                    isPaused = true,
                    isAutoCompleting = false,
                    canAutoComplete = shouldOfferAutoComplete(it.game, it.isAutoFoundationEnabled, isAutoCompleting = false)
                )
            }
            persistCurrentBoardState()
        }
    }

    fun resumeGame() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && state.isPaused && !state.game.isWon) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
            if (state.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            }
        }
    }

    fun setAutoFoundationEnabled(enabled: Boolean) {
        if (!enabled) {
            autoFoundationJob?.cancel()
        }
        _uiState.update {
            it.copy(
                isAutoFoundationEnabled = enabled,
                canAutoComplete = shouldOfferAutoComplete(it.game, enabled, it.isAutoCompleting)
            )
        }
        persistCurrentBoardState()
        if (enabled && _uiState.value.status == GameStatus.RUNNING && !_uiState.value.isPaused) {
            scheduleAutoFoundations()
        } else if (!enabled && _uiState.value.status == GameStatus.RUNNING && !_uiState.value.isPaused) {
            schedulePlayabilityCheck(_uiState.value.game)
        }
    }

    fun onFreeCellClick(cellIdx: Int) {
        val state = _uiState.value
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        val sel = state.selection
        val singleTap = AppSettingsStore.settings.value.freecellSingleTapAutoMove
        if (singleTap && sel == null && state.game.freeCells.getOrNull(cellIdx) != null) {
            val potentialSel = FreeCellSelection.FreeCell(cellIdx)
            val smart = FreeCellEngine.smartMove(state.game, potentialSel)
            if (smart != null) {
                applyMove(smart)
                return
            }
            val reason = FreeCellEngine.blockedReasonForSmartMove(state.game, potentialSel)
            if (reason != null) {
                showMoveBlockedNotice(reason, nextSelection = potentialSel)
                return
            }
        }

        if (sel != null) {
            if (sel is FreeCellSelection.FreeCell && sel.index == cellIdx) {
                val smart = FreeCellEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart)
                } else {
                    val reason = FreeCellEngine.blockedReasonForSmartMove(state.game, sel)
                    if (reason != null) {
                        showMoveBlockedNotice(reason, nextSelection = null)
                    } else {
                        _uiState.update { it.copy(selection = null) }
                    }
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
            val blockedReason = FreeCellEngine.blockedReasonForFreeCellTarget(state.game, sel, cellIdx)
            if (blockedReason != null) {
                showMoveBlockedNotice(blockedReason, nextSelection = sel)
                return
            }
        }

        if (state.game.freeCells.getOrNull(cellIdx) != null) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    selection = FreeCellSelection.FreeCell(cellIdx),
                    moveBlockedMessage = null
                )
            }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onFoundationClick(foundationIdx: Int) {
        val state = _uiState.value
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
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
            val blockedReason = FreeCellEngine.blockedReasonForFoundationTarget(state.game, sel, foundationIdx)
            if (blockedReason != null) {
                showMoveBlockedNotice(blockedReason, nextSelection = sel)
                return
            }
        }

        if (state.game.foundations.getOrNull(foundationIdx)?.isNotEmpty() == true) {
            val newSel = if (sel == FreeCellSelection.Foundation(foundationIdx)) null else FreeCellSelection.Foundation(foundationIdx)
            if (newSel != null && state.isHapticsEnabled) hapticManager.performRevealHaptic()
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    selection = newSel,
                    moveBlockedMessage = null
                )
            }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun onTableauCardClick(col: Int, cardIndex: Int) {
        val state = _uiState.value
        if (dealJob?.isActive == true || state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        val pile = state.game.tableau.getOrNull(col) ?: return
        val sel = state.selection
        val singleTap = AppSettingsStore.settings.value.freecellSingleTapAutoMove
        if (singleTap && sel == null && cardIndex in pile.indices && FreeCellEngine.isOrderedRun(pile, cardIndex)) {
            val potentialSel = FreeCellSelection.Tableau(col, cardIndex)
            val smart = FreeCellEngine.smartMove(state.game, potentialSel)
            if (smart != null) {
                applyMove(smart)
                return
            }
            val reason = FreeCellEngine.blockedReasonForSmartMove(state.game, potentialSel)
            if (reason != null) {
                showMoveBlockedNotice(reason, nextSelection = potentialSel)
                return
            }
        }

        if (sel != null) {
            if (sel is FreeCellSelection.Tableau && sel.col == col && sel.cardIndex == cardIndex) {
                val smart = FreeCellEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart)
                } else {
                    val reason = FreeCellEngine.blockedReasonForSmartMove(state.game, sel)
                    if (reason != null) {
                        showMoveBlockedNotice(reason, nextSelection = null)
                    } else {
                        _uiState.update { it.copy(selection = null) }
                    }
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
            val blockedReason = FreeCellEngine.blockedReasonForTableauTarget(state.game, sel, col, cardIndex)
            if (blockedReason != null) {
                showMoveBlockedNotice(blockedReason, nextSelection = sel)
                return
            }
        }

        if (cardIndex in pile.indices && FreeCellEngine.isOrderedRun(pile, cardIndex)) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    selection = FreeCellSelection.Tableau(col, cardIndex),
                    moveBlockedMessage = null
                )
            }
        } else if (cardIndex in pile.indices && cardIndex < pile.lastIndex) {
            showMoveBlockedNotice("Only alternating descending runs can be moved", nextSelection = null)
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    private fun showMoveBlockedNotice(message: String, nextSelection: FreeCellSelection?) {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playError()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        noticeJob?.cancel()
        _uiState.update { it.copy(moveBlockedMessage = message, selection = nextSelection) }
        noticeJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(moveBlockedMessage = null) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        noticeJob?.cancel()
        val prev = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playUndo()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update {
            it.copy(
                game = prev,
                selection = null,
                canUndo = undoStack.isNotEmpty(),
                canAutoComplete = shouldOfferAutoComplete(prev, it.isAutoFoundationEnabled, isAutoCompleting = false),
                isAutoCompleting = false,
                isNoMoreMoves = false,
                moveBlockedMessage = null
            )
        }
        persistCurrentBoardState()
        schedulePlayabilityCheck(prev)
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
        val isFoundationMove = next.foundations.sumOf { it.size } > currentState.game.foundations.sumOf { it.size }
        if (currentState.isSoundEnabled && !next.isWon) {
            if (isFoundationMove) {
                val movedFoundationSize = next.foundations.indices
                    .firstOrNull { idx -> next.foundations[idx].size > currentState.game.foundations[idx].size }
                    ?.let { idx -> next.foundations[idx].size }
                    ?: 1
                soundManager.playAscendingChime(movedFoundationSize - 1)
            } else {
                soundManager.playCardSlide()
            }
        }
        if (currentState.isHapticsEnabled) {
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
            handleWin(next)
        } else {
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    game = next,
                    status = GameStatus.RUNNING,
                    selection = null,
                    canUndo = undoStack.isNotEmpty(),
                    canAutoComplete = shouldOfferAutoComplete(next, currentState.isAutoFoundationEnabled, isAutoCompleting = false),
                    isNoMoreMoves = false,
                    moveBlockedMessage = null
                )
            }
            persistCurrentBoardState()
            if (currentState.isAutoFoundationEnabled) {
                scheduleAutoFoundations()
            } else {
                schedulePlayabilityCheck(next)
            }
        }
    }

    fun triggerAutoComplete() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        if (!FreeCellEngine.canAutoFinish(state.game)) return

        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        noticeJob?.cancel()
        if (state.status == GameStatus.READY) {
            startTimer()
        }
        _uiState.update {
            it.copy(
                status = GameStatus.RUNNING,
                selection = null,
                moveBlockedMessage = null,
                isAutoCompleting = true,
                isNoMoreMoves = false,
                canAutoComplete = false
            )
        }

        autoCompleteJob = viewModelScope.launch {
            while (isActive) {
                val current = _uiState.value
                if (current.isPaused || current.status == GameStatus.WON) break
                val next = FreeCellEngine.findAutoFinishMove(current.game)
                if (next == null) {
                    _uiState.update {
                        it.copy(
                            isAutoCompleting = false,
                            canAutoComplete = shouldOfferAutoComplete(it.game, it.isAutoFoundationEnabled, isAutoCompleting = false)
                        )
                    }
                    break
                }

                val movedFoundationSize = next.foundations.indices
                    .firstOrNull { idx -> next.foundations[idx].size > current.game.foundations[idx].size }
                    ?.let { idx -> next.foundations[idx].size }
                    ?: 1

                if (current.isSoundEnabled && !next.isWon) {
                    soundManager.playAscendingChime(movedFoundationSize - 1)
                }
                if (current.isHapticsEnabled) {
                    if (movedFoundationSize == 13) {
                        hapticManager.performCompletionHaptic()
                    } else {
                        hapticManager.performRevealHaptic()
                    }
                }

                if (next.isWon) {
                    handleWin(next)
                    break
                } else {
                    _uiState.update { it.copy(game = next) }
                    delay(95L)
                }
            }
        }
    }

    private fun scheduleAutoFoundations() {
        autoFoundationJob?.cancel()
        autoFoundationJob = viewModelScope.launch {
            while (isActive) {
                delay(90)
                val current = _uiState.value
                if (current.isPaused || current.status == GameStatus.WON || current.isAutoCompleting || !current.isAutoFoundationEnabled) break
                val step = FreeCellEngine.stepSafeAutoFoundation(current.game)
                if (step == null) {
                    _uiState.update {
                        it.copy(
                            canAutoComplete = shouldOfferAutoComplete(
                                game = it.game,
                                isAutoFoundationEnabled = it.isAutoFoundationEnabled,
                                isAutoCompleting = it.isAutoCompleting
                            )
                        )
                    }
                    schedulePlayabilityCheck(current.game)
                    break
                }
                if (step.isWon) {
                    handleWin(step)
                    break
                } else {
                    if (current.isSoundEnabled) {
                        val movedFoundationSize = step.foundations.indices
                            .firstOrNull { idx -> step.foundations[idx].size > current.game.foundations[idx].size }
                            ?.let { idx -> step.foundations[idx].size }
                            ?: 1
                        soundManager.playAscendingChime(movedFoundationSize - 1)
                    }
                    _uiState.update {
                        it.copy(
                            game = step,
                            canAutoComplete = shouldOfferAutoComplete(
                                game = step,
                                isAutoFoundationEnabled = it.isAutoFoundationEnabled,
                                isAutoCompleting = it.isAutoCompleting
                            )
                        )
                    }
                }
            }
            persistCurrentBoardState()
        }
    }

    private fun shouldOfferAutoComplete(
        game: FreeCellGameState,
        isAutoFoundationEnabled: Boolean,
        isAutoCompleting: Boolean
    ): Boolean {
        if (isAutoCompleting || !FreeCellEngine.canAutoFinish(game)) return false
        if (isAutoFoundationEnabled && FreeCellEngine.stepSafeAutoFoundation(game) != null) {
            return false
        }
        return true
    }

    private fun handleWin(wonState: FreeCellGameState) {
        timerJob?.cancel()
        noticeJob?.cancel()
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        currentGameRecorded = true
        statsRepository.clearInProgressGame()
        val time = _uiState.value.timerSeconds
        val previousBest = _uiState.value.stats.bestTimeSeconds
        val updatedStats = statsRepository.recordGameFinished(
            won = true,
            timeSeconds = time,
            moves = wonState.moves
        )
        val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
        val currentState = _uiState.value
        val isFirstWinToday = AppSettingsStore.recordDailyWin(getApplication(), GameDestination.FREECELL)
        val streak = AppSettingsStore.getDailyStreak(GameDestination.FREECELL)
        if (currentState.isDailyChallenge) {
            DailyChallengeStore.recordCompletion(
                context = getApplication(),
                game = GameDestination.FREECELL,
                variantKey = "CLASSIC",
                dateKey = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey(),
                timeSeconds = time,
                moves = wonState.moves
            )
        }

        if (currentState.isSoundEnabled) {
            soundManager.playVictory(viewModelScope)
        }

        _uiState.update {
            it.copy(
                game = wonState,
                status = GameStatus.WON,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNoMoreMoves = false,
                moveBlockedMessage = null,
                isPaused = false,
                stats = updatedStats,
                isNewBestTime = isNewBest,
                previousBestTimeSeconds = if (isNewBest) previousBest else null,
                dailyStreak = streak,
                showDailyStreakDialog = isFirstWinToday,
                showVictoryDialog = true
            )
        }
    }

    private fun schedulePlayabilityCheck(game: FreeCellGameState) {
        playabilityCheckJob?.cancel()
        if (game.isWon || FreeCellEngine.canAutoFinish(game)) return
        playabilityCheckJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                FreeCellSolver.checkPlayability(game)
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
        noticeJob?.cancel()
        autoFoundationJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        soundManager.release()
    }
}
