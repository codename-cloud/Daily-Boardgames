package com.example.wordguess

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class WordGuessUiState(
    val game: WordGuessGameState = WordGuessGameState(),
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val statsByMode: Map<WordGuessMode, WordGuessStats> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val feedbackMessage: String? = null,
    val shakeRowIndex: Int = -1,
    val shakeTrigger: Int = 0,
    val revealRowIndex: Int = -1,
    val revealMaxRowIndex: Int = -1,
    val revealTrigger: Int = 0,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val showLossDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val dailyPriorGuesses: Int = 0,
    val dailyPriorAttempts: Int = 0,
    val isLossAnswerRevealed: Boolean = false,
    val revealedDailyGroupsToday: Set<String> = emptySet()
) {
    val totalDailyGuesses: Int
        get() = if (isDailyChallenge && !game.isHurdleMode) {
            dailyPriorGuesses + game.guessesUsed
        } else {
            game.guessesUsed
        }

    val dailyAttemptNumber: Int
        get() = if (isDailyChallenge) dailyPriorAttempts + 1 else 1
}

class WordGuessViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = WordGuessStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private var timerJob: Job? = null
    private var feedbackJob: Job? = null
    private var roundAdvanceJob: Job? = null
    private var endDialogJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(WordGuessUiState())
    val uiState: StateFlow<WordGuessUiState> = _uiState.asStateFlow()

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
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS)
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.wordGuessHandedness,
                dailyStreak = streak,
                statsByMode = statsRepository.getAllStats(),
                revealedDailyGroupsToday = statsRepository.getRevealedDailyGroupsForDate(todayKey)
            )
        }
    }

    fun setHandedness(handedness: Handedness) {
        AppSettingsStore.setWordGuessHandedness(getApplication(), handedness)
        _uiState.update { it.copy(handedness = handedness) }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null) {
            val restored = WordGuessEngine.restoreGame(saved)
            if (restored != null) {
                timerJob?.cancel()
                feedbackJob?.cancel()
                roundAdvanceJob?.cancel()
                endDialogJob?.cancel()
                currentGameRecorded = false

                val hasProgress = restored.guessesUsed > 0 ||
                    restored.currentInput.isNotEmpty() ||
                    saved.timerSeconds > 0 ||
                    (restored.isHurdleMode && restored.hurdleRound > 1)
                val restoredDailyDate = if (saved.isDailyChallenge) {
                    saved.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                } else {
                    null
                }
                val attemptProgress = if (saved.isDailyChallenge && restoredDailyDate != null) {
                    statsRepository.getDailyAttemptProgress(restoredDailyDate, restored.activeMode)
                } else {
                    DailyAttemptProgress()
                }
                _uiState.update {
                    it.copy(
                        game = restored,
                        status = if (hasProgress) GameStatus.RUNNING else GameStatus.READY,
                        timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                        isPaused = false,
                        isNewBestTime = false,
                        feedbackMessage = null,
                        shakeRowIndex = -1,
                        revealRowIndex = -1,
                        revealMaxRowIndex = -1,
                        showVictoryDialog = false,
                        showLossDialog = false,
                        statsByMode = statsRepository.getAllStats(),
                        isDailyChallenge = saved.isDailyChallenge,
                        dailyChallengeDate = restoredDailyDate,
                        dailyPriorGuesses = if (restored.isHurdleMode) 0 else attemptProgress.priorGuesses,
                        dailyPriorAttempts = attemptProgress.priorAttempts
                    )
                }
                return
            }
        }

        val preferredMode = statsRepository.getPreferredMode()
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !isDailyBlockedToday(preferredMode, todayKey)
        startNewGame(mode = preferredMode, isDailyChallenge = startDaily)
    }

    private fun isDailyCompletedForGroup(mode: WordGuessMode): Boolean {
        return if (mode.isHurdleMode) {
            DailyChallengeStore.isCompletedToday(GameDestination.WORD_GUESS, WordGuessMode.HURDLE.name)
        } else {
            DailyChallengeStore.isCompletedToday(GameDestination.WORD_GUESS, WordGuessMode.STANDARD.name) ||
                DailyChallengeStore.isCompletedToday(GameDestination.WORD_GUESS, WordGuessMode.HARD.name)
        }
    }

    private fun isDailyBlockedToday(mode: WordGuessMode, todayKey: String): Boolean {
        return isDailyCompletedForGroup(mode) || statsRepository.isDailyAnswerRevealed(todayKey, mode)
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS)
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        _uiState.update {
            it.copy(
                statsByMode = statsRepository.getAllStats(),
                dailyStreak = streak,
                revealedDailyGroupsToday = statsRepository.getRevealedDailyGroupsForDate(todayKey)
            )
        }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        feedbackJob?.cancel()
        roundAdvanceJob?.cancel()
        endDialogJob?.cancel()
        currentGameRecorded = true
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                statsByMode = statsRepository.getAllStats(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS),
                revealedDailyGroupsToday = statsRepository.getRevealedDailyGroupsForDate(todayKey)
            )
        }
        restoreOrStartNewGame()
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        val hasProgress = state.game.guessesUsed > 0 ||
            state.game.currentInput.isNotEmpty() ||
            (state.game.isHurdleMode && state.game.hurdleRound > 1)
        if (state.status != GameStatus.READY || hasProgress) return
        val activeMode = state.game.activeMode
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        val desiredDaily = preferDaily && !isDailyBlockedToday(activeMode, todayKey)
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(mode = activeMode, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        val revealedGroups = statsRepository.getRevealedDailyGroupsForDate(todayKey)
        if (state.revealedDailyGroupsToday != revealedGroups) {
            _uiState.update { it.copy(revealedDailyGroupsToday = revealedGroups) }
        }
        if (state.status == GameStatus.READY &&
            state.game.guessesUsed == 0 &&
            state.game.currentInput.isEmpty() &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != todayKey
        ) {
            val activeMode = state.game.activeMode
            val shouldBeDaily = !isDailyBlockedToday(activeMode, todayKey)
            startNewGame(mode = activeMode, isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.game.isHurdleRoundCleared && !state.isPaused && roundAdvanceJob?.isActive != true) {
            scheduleRoundAdvance()
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && !state.game.isGameOver && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        commitPendingRoundAdvanceIfNeeded()
        persistCurrentBoardState()
    }

    private fun commitPendingRoundAdvanceIfNeeded() {
        val state = _uiState.value
        if (state.game.isHurdleRoundCleared) {
            roundAdvanceJob?.cancel()
            val advanced = WordGuessEngine.advanceHurdleRound(state.game)
            _uiState.update {
                it.copy(
                    game = advanced,
                    revealRowIndex = -1,
                    revealMaxRowIndex = -1
                )
            }
        }
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        if (state.game.isGameOver) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.game.guessesUsed > 0 ||
            state.game.currentInput.isNotEmpty() ||
            state.timerSeconds > 0 ||
            (state.game.isHurdleMode && state.game.hurdleRound > 1)
        if (!hasProgress) return

        val submittedGuesses = state.game.rows
            .filter { it.isSubmitted }
            .map { row ->
                row.tiles.mapNotNull { it.letter }.joinToString("")
            }
        statsRepository.saveInProgressGame(
            WordGuessSavedGame(
                targetWord = state.game.targetWord,
                submittedGuesses = submittedGuesses,
                currentInput = state.game.currentInput,
                isHardMode = state.game.isHardMode,
                timerSeconds = state.timerSeconds,
                isHurdleMode = state.game.isHurdleMode,
                hurdleRound = state.game.hurdleRound,
                hurdleTargetWords = state.game.hurdleTargetWords,
                hurdleSolvedAnswers = state.game.hurdleSolvedAnswers,
                pendingHurdleAdvance = state.game.isHurdleRoundCleared,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(
        mode: WordGuessMode = statsRepository.getPreferredMode(),
        isDailyChallenge: Boolean = false
    ) {
        val previousState = _uiState.value
        val hasSubstantiveProgress = previousState.game.guessesUsed > 0 ||
            (previousState.game.isHurdleMode && previousState.game.hurdleRound > 1)
        if (!currentGameRecorded && previousState.status == GameStatus.RUNNING && hasSubstantiveProgress) {
            statsRepository.recordGameFinished(
                mode = previousState.game.activeMode,
                won = false,
                guessesUsed = previousState.game.guessesUsed,
                timeSeconds = previousState.timerSeconds
            )
            if (previousState.isDailyChallenge) {
                val prevDateKey = previousState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                statsRepository.recordDailyAttemptProgress(
                    dateKey = prevDateKey,
                    mode = previousState.game.activeMode,
                    guessesUsed = if (previousState.game.isHurdleMode) 0 else previousState.game.guessesUsed
                )
            }
        }
        timerJob?.cancel()
        feedbackJob?.cancel()
        roundAdvanceJob?.cancel()
        endDialogJob?.cancel()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()

        val todayDate = DailyChallengeSeeds.currentDailyDateKey()
        val isBlockedByReveal = isDailyChallenge && statsRepository.isDailyAnswerRevealed(todayDate, mode)
        val isBlockedByCompletion = isDailyChallenge && !isBlockedByReveal && isDailyCompletedForGroup(mode)
        val effectiveDaily = isDailyChallenge && !isBlockedByReveal && !isBlockedByCompletion
        val dailyDate = if (effectiveDaily) todayDate else null
        val epochDay = dailyDate?.let { DailyChallengeSeeds.epochDayForDateKey(it) }
        val nextGame = if (effectiveDaily && epochDay != null) {
            if (mode.isHurdleMode) {
                WordGuessEngine.newHurdleGame(
                    targetWords = WordGuessEngine.dailyHurdleTargets(epochDay)
                )
            } else {
                WordGuessEngine.newGame(
                    isHardMode = mode.isHardMode,
                    targetWord = WordGuessEngine.dailyTargetWord(epochDay)
                )
            }
        } else {
            if (mode.isHurdleMode) {
                WordGuessEngine.newHurdleGame()
            } else {
                WordGuessEngine.newGame(isHardMode = mode.isHardMode)
            }
        }
        val attemptProgress = if (effectiveDaily && dailyDate != null) {
            statsRepository.getDailyAttemptProgress(dailyDate, mode)
        } else {
            DailyAttemptProgress()
        }
        _uiState.update {
            it.copy(
                game = nextGame,
                status = GameStatus.READY,
                timerSeconds = 0,
                isPaused = false,
                isNewBestTime = false,
                feedbackMessage = null,
                shakeRowIndex = -1,
                revealRowIndex = -1,
                revealMaxRowIndex = -1,
                showVictoryDialog = false,
                showLossDialog = false,
                isLossAnswerRevealed = false,
                revealedDailyGroupsToday = statsRepository.getRevealedDailyGroupsForDate(todayDate),
                statsByMode = statsRepository.getAllStats(),
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate,
                dailyPriorGuesses = if (mode.isHurdleMode) 0 else attemptProgress.priorGuesses,
                dailyPriorAttempts = attemptProgress.priorAttempts
            )
        }
        val app = getApplication<Application>()
        if (isBlockedByReveal) {
            triggerFeedback(app.getString(R.string.wg_feedback_daily_revealed_random), durationMs = 2400L)
        } else if (isBlockedByCompletion) {
            triggerFeedback(app.getString(R.string.wg_feedback_daily_completed_random), durationMs = 2400L)
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(mode = _uiState.value.game.activeMode, isDailyChallenge = daily)
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING || state.game.isGameOver) return
        if (state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            if (_uiState.value.game.isHurdleRoundCleared) {
                scheduleRoundAdvance()
            }
            startTimer()
        } else {
            timerJob?.cancel()
            commitPendingRoundAdvanceIfNeeded()
            _uiState.update { it.copy(isPaused = true) }
            persistCurrentBoardState()
        }
    }

    fun resumeGame() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && state.isPaused && !state.game.isGameOver) {
            _uiState.update { it.copy(isPaused = false) }
            if (_uiState.value.game.isHurdleRoundCleared) {
                scheduleRoundAdvance()
            }
            startTimer()
        }
    }

    fun onLetterClick(letter: Char) {
        val state = _uiState.value
        if (state.isPaused || state.game.isGameOver || state.game.isHurdleRoundCleared) return
        val next = WordGuessEngine.appendLetter(state.game, letter)
        if (next === state.game) return

        if (state.status == GameStatus.READY) {
            startTimer()
        }
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

        _uiState.update {
            it.copy(
                game = next,
                status = GameStatus.RUNNING,
                feedbackMessage = null
            )
        }
        persistCurrentBoardState()
    }

    fun onBackspaceClick() {
        val state = _uiState.value
        if (state.isPaused || state.game.isGameOver || state.game.isHurdleRoundCleared) return
        val next = WordGuessEngine.deleteLetter(state.game)
        if (next === state.game) return

        if (state.isSoundEnabled) soundManager.playUndo()
        _uiState.update {
            it.copy(
                game = next,
                feedbackMessage = null
            )
        }
        persistCurrentBoardState()
    }

    fun onEnterClick() {
        val state = _uiState.value
        if (state.isPaused || state.game.isGameOver || state.game.isHurdleRoundCleared) return

        val submittedRowIdx = state.game.currentRowIndex
        when (val result = WordGuessEngine.submitGuess(state.game)) {
            is WordGuessSubmitResult.Invalid -> {
                if (state.isSoundEnabled) soundManager.playError()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
                triggerFeedback(result.message)
                _uiState.update {
                    it.copy(
                        shakeRowIndex = submittedRowIdx,
                        shakeTrigger = it.shakeTrigger + 1
                    )
                }
            }

            is WordGuessSubmitResult.Success -> {
                val nextGame = result.nextState
                if (state.status == GameStatus.READY) {
                    startTimer()
                }
                if (state.isSoundEnabled && !nextGame.isWon && !nextGame.isLost) {
                    soundManager.playWordFound()
                }
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

                if (nextGame.isHurdleRoundCleared) {
                    val app = getApplication<Application>()
                    triggerFeedback(app.getString(R.string.wg_feedback_round_cleared, nextGame.hurdleRound), durationMs = 1200L)
                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.RUNNING,
                            revealRowIndex = submittedRowIdx,
                            revealMaxRowIndex = -1,
                            revealTrigger = it.revealTrigger + 1
                        )
                    }
                    persistCurrentBoardState()
                    scheduleRoundAdvance()
                } else if (nextGame.isWon) {
                    timerJob?.cancel()
                    roundAdvanceJob?.cancel()
                    currentGameRecorded = true
                    statsRepository.clearInProgressGame()
                    val time = _uiState.value.timerSeconds
                    val previousBest = state.statsByMode[nextGame.activeMode]?.bestTimeSeconds
                    val updatedStats = statsRepository.recordGameFinished(
                        mode = nextGame.activeMode,
                        won = true,
                        guessesUsed = nextGame.guessesUsed,
                        timeSeconds = time
                    )
                    val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
                    val isFirstWinToday = AppSettingsStore.recordDailyWin(
                        getApplication(),
                        GameDestination.WORD_GUESS
                    )
                    val totalDailyGuesses = if (state.isDailyChallenge && !nextGame.isHurdleMode) {
                        state.dailyPriorGuesses + nextGame.guessesUsed
                    } else {
                        nextGame.guessesUsed
                    }
                    if (state.isDailyChallenge) {
                        val dateKey = state.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                        DailyChallengeStore.recordCompletion(
                            context = getApplication(),
                            game = GameDestination.WORD_GUESS,
                            variantKey = nextGame.activeMode.name,
                            dateKey = dateKey,
                            timeSeconds = time,
                            guessesUsed = totalDailyGuesses
                        )
                    }
                    val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS)
                    val compliment = if (nextGame.isHurdleMode) {
                        "Hurdle Cleared!"
                    } else {
                        WordGuessEngine.winCompliment(totalDailyGuesses)
                    }

                    if (state.isSoundEnabled) soundManager.playVictory(viewModelScope)
                    triggerFeedback(compliment, durationMs = 2400L)

                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.WON,
                            isPaused = false,
                            statsByMode = statsRepository.getAllStats(),
                            isNewBestTime = isNewBest,
                            previousBestTimeSeconds = if (isNewBest) previousBest else null,
                            dailyStreak = streak,
                            revealRowIndex = submittedRowIdx,
                            revealMaxRowIndex = -1,
                            revealTrigger = it.revealTrigger + 1
                        )
                    }

                    endDialogJob?.cancel()
                    endDialogJob = viewModelScope.launch {
                        delay(850L)
                        _uiState.update {
                            it.copy(
                                showDailyStreakDialog = isFirstWinToday,
                                showVictoryDialog = true
                            )
                        }
                    }
                } else if (nextGame.isLost) {
                    timerJob?.cancel()
                    roundAdvanceJob?.cancel()
                    currentGameRecorded = true
                    statsRepository.clearInProgressGame()
                    statsRepository.recordGameFinished(
                        mode = nextGame.activeMode,
                        won = false,
                        guessesUsed = nextGame.guessesUsed,
                        timeSeconds = _uiState.value.timerSeconds
                    )
                    if (state.isSoundEnabled) soundManager.playError()
                    if (state.isHapticsEnabled) hapticManager.performExplosionHaptic()
                    val lossDateKey = state.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                    if (state.isDailyChallenge) {
                        statsRepository.recordDailyAttemptProgress(
                            dateKey = lossDateKey,
                            mode = nextGame.activeMode,
                            guessesUsed = if (nextGame.isHurdleMode) 0 else nextGame.guessesUsed
                        )
                    }
                    val hideDailyAnswer = state.isDailyChallenge &&
                        !statsRepository.isDailyAnswerRevealed(lossDateKey, nextGame.activeMode)
                    val app = getApplication<Application>()
                    if (hideDailyAnswer) {
                        triggerFeedback(
                            app.getString(
                                if (nextGame.isHurdleMode) R.string.wg_feedback_loss_hurdle
                                else R.string.wg_feedback_loss_standard
                            ),
                            durationMs = 2400L
                        )
                    } else {
                        triggerFeedback(app.getString(R.string.wg_feedback_loss_word, nextGame.targetWord), durationMs = 3000L)
                    }

                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.LOST,
                            isPaused = false,
                            isLossAnswerRevealed = !hideDailyAnswer,
                            statsByMode = statsRepository.getAllStats(),
                            revealRowIndex = submittedRowIdx,
                            revealMaxRowIndex = -1,
                            revealTrigger = it.revealTrigger + 1
                        )
                    }

                    endDialogJob?.cancel()
                    endDialogJob = viewModelScope.launch {
                        delay(850L)
                        _uiState.update { it.copy(showLossDialog = true) }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.RUNNING,
                            revealRowIndex = submittedRowIdx,
                            revealMaxRowIndex = -1,
                            revealTrigger = it.revealTrigger + 1,
                            feedbackMessage = null
                        )
                    }
                    persistCurrentBoardState()
                }
            }
        }
    }

    private fun scheduleRoundAdvance() {
        roundAdvanceJob?.cancel()
        roundAdvanceJob = viewModelScope.launch {
            delay(1100L)
            advanceToNextHurdleRound()
        }
    }

    private fun advanceToNextHurdleRound() {
        val current = _uiState.value
        if (!current.game.isHurdleRoundCleared || current.isPaused) return
        val advanced = WordGuessEngine.advanceHurdleRound(current.game)
        val nextMaxRevealRow = if (advanced.hurdleRound == WordGuessEngine.HURDLE_ROUNDS) {
            WordGuessEngine.HURDLE_ROUNDS - 2
        } else {
            0
        }
        val app = getApplication<Application>()
        val banner = if (advanced.hurdleRound == WordGuessEngine.HURDLE_ROUNDS) {
            app.getString(R.string.wg_feedback_hurdle_finale)
        } else {
            app.getString(
                R.string.wg_feedback_hurdle_next_round,
                advanced.hurdleRound,
                WordGuessEngine.HURDLE_ROUNDS
            )
        }
        if (current.isSoundEnabled) soundManager.playCardSlide()
        triggerFeedback(banner, durationMs = 2000L)
        _uiState.update {
            it.copy(
                game = advanced,
                status = GameStatus.RUNNING,
                revealRowIndex = -1,
                revealMaxRowIndex = nextMaxRevealRow,
                revealTrigger = it.revealTrigger + 1
            )
        }
        persistCurrentBoardState()
    }

    fun setMode(mode: WordGuessMode) {
        statsRepository.setPreferredMode(mode)
        val current = _uiState.value
        val currentMode = current.game.activeMode
        if (currentMode == mode) return

        val keepDaily = current.isDailyChallenge
        val canSwitchInPlace = !current.game.isGameOver &&
            !current.game.isHurdleMode &&
            !mode.isHurdleMode &&
            current.game.guessesUsed == 0
        if (canSwitchInPlace) {
            _uiState.update {
                it.copy(game = it.game.copy(isHardMode = mode.isHardMode))
            }
            persistCurrentBoardState()
        } else {
            startNewGame(mode = mode, isDailyChallenge = keepDaily)
        }
    }

    fun setHardMode(enabled: Boolean) {
        setMode(WordGuessMode.fromHardMode(enabled))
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

    fun dismissLossDialog() {
        _uiState.update { it.copy(showLossDialog = false) }
    }

    fun revealLossAnswer() {
        val state = _uiState.value
        if (!state.game.isLost || state.isLossAnswerRevealed) return
        if (state.isDailyChallenge) {
            val dateKey = state.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
            statsRepository.markDailyAnswerRevealed(dateKey, state.game.activeMode)
        }
        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        _uiState.update {
            it.copy(
                isLossAnswerRevealed = true,
                revealedDailyGroupsToday = statsRepository.getRevealedDailyGroupsForDate(todayKey)
            )
        }
    }

    fun resetStats(mode: WordGuessMode) {
        statsRepository.resetStats(mode)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats()) }
    }

    private fun triggerFeedback(message: String, durationMs: Long = 1800L) {
        feedbackJob?.cancel()
        _uiState.update { it.copy(feedbackMessage = message) }
        feedbackJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(feedbackMessage = null) }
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
        commitPendingRoundAdvanceIfNeeded()
        persistCurrentBoardState()
        timerJob?.cancel()
        feedbackJob?.cancel()
        roundAdvanceJob?.cancel()
        endDialogJob?.cancel()
        soundManager.release()
    }
}
