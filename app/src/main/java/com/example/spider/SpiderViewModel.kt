package com.example.spider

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

data class SpiderUiState(
    val game: SpiderGameState = SpiderGameState(),
    val dealGeneration: Int = 0,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val selection: SpiderSelection? = null,
    val canUndo: Boolean = false,
    val canAutoComplete: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val isNoMoreMoves: Boolean = false,
    val stockBlockedMessage: String? = null,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val statsByMode: Map<SpiderSuitMode, SpiderStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class SpiderViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = SpiderStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val undoStack = mutableListOf<SpiderGameState>()
    private var initialDeal: SpiderGameState = SpiderGameState()
    private var timerJob: Job? = null
    private var noticeJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var playabilityCheckJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(SpiderUiState())
    val uiState: StateFlow<SpiderUiState> = _uiState.asStateFlow()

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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.spiderHandedness,
                dailyStreak = streak,
                statsByMode = statsRepository.getAllStats()
            )
        }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && !saved.game.isWon && (saved.game.moves > 0 || saved.timerSeconds > 0)) {
            statsRepository.setPreferredSuitMode(saved.game.suitMode)
            timerJob?.cancel()
            noticeJob?.cancel()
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
                    canAutoComplete = SpiderEngine.canAutoComplete(saved.game),
                    isAutoCompleting = false,
                    isNoMoreMoves = false,
                    stockBlockedMessage = null,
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

        val preferredSuitMode = statsRepository.getPreferredSuitMode()
        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SPIDER_SOLITAIRE, preferredSuitMode.name)
        startNewGame(preferredSuitMode, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        if (state.status != GameStatus.READY || state.game.moves > 0) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SPIDER_SOLITAIRE, state.game.suitMode.name)
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(suitMode = state.game.suitMode, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(
                GameDestination.SPIDER_SOLITAIRE,
                state.game.suitMode.name
            )
            startNewGame(suitMode = state.game.suitMode, isDailyChallenge = shouldBeDaily)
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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        noticeJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        currentGameRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                statsByMode = statsRepository.getAllStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE)
            )
        }
        restoreOrStartNewGame()
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        if (_uiState.value.isAutoCompleting) {
            _uiState.update {
                it.copy(
                    isAutoCompleting = false,
                    canAutoComplete = if (it.game.isWon) false else SpiderEngine.canAutoComplete(it.game)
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
            SpiderSavedGame(
                game = state.game,
                initialDeal = initialDeal,
                timerSeconds = state.timerSeconds,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(
        suitMode: SpiderSuitMode = _uiState.value.game.suitMode,
        isDailyChallenge: Boolean = false
    ) {
        statsRepository.setPreferredSuitMode(suitMode)
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                mode = _uiState.value.game.suitMode,
                won = false,
                timeSeconds = _uiState.value.timerSeconds,
                moves = _uiState.value.game.moves
            )
        }
        timerJob?.cancel()
        noticeJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        undoStack.clear()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.SPIDER_SOLITAIRE, suitMode.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        val seed = if (effectiveDaily) {
            DailyChallengeSeeds.seedFor(dailyDate, GameDestination.SPIDER_SOLITAIRE, suitMode.name)
        } else {
            null
        }
        initialDeal = SpiderEngine.newDeal(suitMode = suitMode, seed = seed)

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
                stockBlockedMessage = null,
                isPaused = false,
                isNewBestTime = false,
                showVictoryDialog = false,
                statsByMode = statsRepository.getAllStats(),
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(suitMode = _uiState.value.game.suitMode, isDailyChallenge = daily)
    }

    fun restartCurrentDeal() {
        val currentState = _uiState.value
        if (currentState.isDailyChallenge &&
            (currentState.status == GameStatus.WON ||
                DailyChallengeStore.isCompletedToday(GameDestination.SPIDER_SOLITAIRE, currentState.game.suitMode.name))
        ) {
            startNewGame(suitMode = currentState.game.suitMode, isDailyChallenge = false)
            return
        }
        timerJob?.cancel()
        noticeJob?.cancel()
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
                stockBlockedMessage = null,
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

    fun setSuitMode(mode: SpiderSuitMode) {
        if (mode == _uiState.value.game.suitMode) return
        startNewGame(suitMode = mode, isDailyChallenge = _uiState.value.isDailyChallenge)
    }

    fun onStockClick() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        if (state.game.stock.isEmpty()) return

        if (SpiderEngine.isStockDealBlockedByEmptyColumn(state.game)) {
            if (state.isSoundEnabled) soundManager.playError()
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            showStockBlockedNotice("Fill all empty columns before dealing from Stock")
            return
        }

        val next = SpiderEngine.dealFromStock(state.game) ?: return
        applyMove(next, isCardPlace = false)
    }

    fun onTableauCardClick(col: Int, cardIndex: Int) {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON) return
        val pile = state.game.tableau.getOrNull(col) ?: return

        val sel = state.selection
        val singleTap = AppSettingsStore.settings.value.spiderSingleTapAutoMove
        if (singleTap && sel == null && pile.isNotEmpty() && SpiderEngine.isValidMovableRun(pile, cardIndex)) {
            val potentialSel = SpiderSelection(col, cardIndex)
            val smart = SpiderEngine.smartMove(state.game, potentialSel)
            if (smart != null) {
                applyMove(smart, isCardPlace = true)
                return
            }
        }

        if (sel != null) {
            if (sel.col == col && sel.cardIndex == cardIndex) {
                val smart = SpiderEngine.smartMove(state.game, sel)
                if (smart != null) {
                    applyMove(smart, isCardPlace = true)
                } else {
                    _uiState.update { it.copy(selection = null) }
                }
                return
            }

            val moved = SpiderEngine.moveTableauToTableau(
                state = state.game,
                sourceCol = sel.col,
                cardIndex = sel.cardIndex,
                targetCol = col
            )
            if (moved != null) {
                applyMove(moved, isCardPlace = true)
                return
            }
        }

        if (pile.isNotEmpty() && SpiderEngine.isValidMovableRun(pile, cardIndex)) {
            if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    selection = SpiderSelection(col, cardIndex),
                    stockBlockedMessage = null
                )
            }
        } else {
            _uiState.update { it.copy(selection = null) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.isPaused || state.status == GameStatus.WON || state.isAutoCompleting) return
        val previous = undoStack.removeLastOrNull() ?: return
        if (state.isSoundEnabled) soundManager.playUndo()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        noticeJob?.cancel()
        _uiState.update {
            it.copy(
                game = previous,
                selection = null,
                canUndo = undoStack.isNotEmpty(),
                canAutoComplete = SpiderEngine.canAutoComplete(previous),
                isNoMoreMoves = false,
                stockBlockedMessage = null
            )
        }
        persistCurrentBoardState()
        schedulePlayabilityCheck(previous)
    }

    fun triggerAutoComplete() {
        val state = _uiState.value
        if (state.isPaused || !state.canAutoComplete || state.isAutoCompleting) return
        val plan = SpiderEngine.findAutoCompletePlan(state.game) ?: return
        if (state.isHapticsEnabled) hapticManager.performCompletionHaptic()
        playabilityCheckJob?.cancel()
        _uiState.update {
            it.copy(
                isAutoCompleting = true,
                isNoMoreMoves = false,
                canAutoComplete = false,
                selection = null,
                stockBlockedMessage = null
            )
        }
        autoCompleteJob?.cancel()
        autoCompleteJob = viewModelScope.launch {
            for (step in plan) {
                if (!isActive || _uiState.value.isPaused) break
                val current = _uiState.value.game
                val next = SpiderEngine.moveTableauToTableau(
                    state = current,
                    sourceCol = step.sourceCol,
                    cardIndex = step.cardIndex,
                    targetCol = step.targetCol
                ) ?: break
                val completedRun = next.completedSuits.size > current.completedSuits.size
                if (next.isWon) {
                    val currentState = _uiState.value
                    if (currentState.isSoundEnabled) {
                        soundManager.playAscendingChime(
                            (next.completedSuits.size - 1).coerceIn(0, 6) * 2
                        )
                    }
                    if (currentState.isHapticsEnabled) {
                        hapticManager.performCompletionHaptic()
                    }
                    _uiState.update {
                        it.copy(
                            game = next,
                            selection = null,
                            canUndo = false,
                            canAutoComplete = false,
                            stockBlockedMessage = null
                        )
                    }
                    val (updatedStats, isNewBest, previousBest, isFirstWinToday, streak) = recordWinStats(next)
                    // Let the final cards finish sliding and the chime ring out before the fanfare.
                    delay(260L)
                    presentVictory(next, updatedStats, isNewBest, previousBest, isFirstWinToday, streak)
                    return@launch
                }
                applyMove(
                    next = next,
                    isCardPlace = true,
                    recordUndo = false,
                    performHaptic = false,
                    isAutoFinishStep = true
                )
                // Match the 210ms card glide so each slide lands and sounds stay in sync.
                delay(if (completedRun) 320L else 225L)
            }
            val finishedGame = _uiState.value.game
            _uiState.update {
                it.copy(
                    isAutoCompleting = false,
                    canAutoComplete = if (finishedGame.isWon) false else SpiderEngine.canAutoComplete(finishedGame)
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
        AppSettingsStore.setSpiderHandedness(getApplication(), handedness)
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

    fun resetStats(mode: SpiderSuitMode) {
        statsRepository.resetStats(mode)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats()) }
    }

    private fun showStockBlockedNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(stockBlockedMessage = message, selection = null) }
        noticeJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(stockBlockedMessage = null) }
        }
    }

    private data class RecordedWin(
        val stats: Map<SpiderSuitMode, SpiderStats>,
        val isNewBest: Boolean,
        val previousBest: Int?,
        val isFirstWinToday: Boolean,
        val streak: DailyStreak
    )

    private fun recordWinStats(wonState: SpiderGameState): RecordedWin {
        timerJob?.cancel()
        noticeJob?.cancel()
        currentGameRecorded = true
        statsRepository.clearInProgressGame()
        val time = _uiState.value.timerSeconds
        val mode = _uiState.value.game.suitMode
        val previousBest = _uiState.value.statsByMode[mode]?.bestTimeSeconds
        val updatedStats = statsRepository.recordGameFinished(
            mode = mode,
            won = true,
            timeSeconds = time,
            moves = wonState.moves
        )
        val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
        val isFirstWinToday = AppSettingsStore.recordDailyWin(
            getApplication(),
            GameDestination.SPIDER_SOLITAIRE
        )
        val streak = AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE)
        if (_uiState.value.isDailyChallenge) {
            DailyChallengeStore.recordCompletion(
                context = getApplication(),
                game = GameDestination.SPIDER_SOLITAIRE,
                variantKey = mode.name,
                dateKey = _uiState.value.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey(),
                timeSeconds = time,
                moves = wonState.moves
            )
        }
        return RecordedWin(
            stats = statsRepository.getAllStats(),
            isNewBest = isNewBest,
            previousBest = if (isNewBest) previousBest else null,
            isFirstWinToday = isFirstWinToday,
            streak = streak
        )
    }

    private fun presentVictory(
        wonState: SpiderGameState,
        updatedStats: Map<SpiderSuitMode, SpiderStats>,
        isNewBest: Boolean,
        previousBest: Int?,
        isFirstWinToday: Boolean,
        streak: DailyStreak
    ) {
        if (_uiState.value.isSoundEnabled) {
            soundManager.playVictory(viewModelScope)
        }
        playabilityCheckJob?.cancel()
        _uiState.update {
            it.copy(
                game = wonState,
                status = GameStatus.WON,
                selection = null,
                canUndo = false,
                canAutoComplete = false,
                isAutoCompleting = false,
                isNoMoreMoves = false,
                stockBlockedMessage = null,
                isPaused = false,
                statsByMode = updatedStats,
                isNewBestTime = isNewBest,
                previousBestTimeSeconds = previousBest,
                dailyStreak = streak,
                showDailyStreakDialog = isFirstWinToday,
                showVictoryDialog = true
            )
        }
    }

    private fun applyMove(
        next: SpiderGameState,
        isCardPlace: Boolean,
        recordUndo: Boolean = true,
        performHaptic: Boolean = true,
        isAutoFinishStep: Boolean = false
    ) {
        val currentState = _uiState.value
        if (recordUndo) {
            undoStack.add(currentState.game)
        }
        if (currentState.status == GameStatus.READY) {
            startTimer()
        }

        val completedSuitRun = next.completedSuits.size > currentState.game.completedSuits.size
        if (currentState.isSoundEnabled && !next.isWon) {
            when {
                completedSuitRun -> soundManager.playAscendingChime((next.completedSuits.size - 1).coerceIn(0, 6) * 2)
                isCardPlace -> soundManager.playCardSlide()
                else -> soundManager.playCardSlide()
            }
        }
        if (performHaptic && currentState.isHapticsEnabled) {
            if (completedSuitRun) {
                hapticManager.performCompletionHaptic()
            } else {
                hapticManager.performRevealHaptic()
            }
        }

        if (next.isWon) {
            val recorded = recordWinStats(next)
            presentVictory(next, recorded.stats, recorded.isNewBest, recorded.previousBest, recorded.isFirstWinToday, recorded.streak)
        } else {
            noticeJob?.cancel()
            _uiState.update {
                it.copy(
                    game = next,
                    status = GameStatus.RUNNING,
                    selection = null,
                    canUndo = undoStack.isNotEmpty(),
                    canAutoComplete = if (isAutoFinishStep) false else SpiderEngine.canAutoComplete(next),
                    isNoMoreMoves = false,
                    stockBlockedMessage = null
                )
            }
            if (!isAutoFinishStep) {
                persistCurrentBoardState()
                schedulePlayabilityCheck(next)
            }
        }
    }

    private fun schedulePlayabilityCheck(game: SpiderGameState) {
        playabilityCheckJob?.cancel()
        if (game.isWon || game.stock.isNotEmpty() || SpiderEngine.canAutoComplete(game)) return
        playabilityCheckJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                SpiderDeadlockChecker.checkPlayability(game)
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
        noticeJob?.cancel()
        autoCompleteJob?.cancel()
        playabilityCheckJob?.cancel()
        soundManager.release()
    }
}
