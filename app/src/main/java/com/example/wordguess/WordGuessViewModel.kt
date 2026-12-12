package com.example.wordguess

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
import kotlin.random.Random

data class WordGuessUiState(
    val game: WordGuessGameState = WordGuessGameState(),
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: WordGuessStats = WordGuessStats(),
    val isNewBestTime: Boolean = false,
    val feedbackMessage: String? = null,
    val shakeRowIndex: Int = -1,
    val shakeTrigger: Int = 0,
    val revealRowIndex: Int = -1,
    val revealTrigger: Int = 0,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val showLossDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val isDailyChallengeCompletedToday: Boolean = false
)

class WordGuessViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = WordGuessStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private var timerJob: Job? = null
    private var feedbackJob: Job? = null
    private var endDialogJob: Job? = null
    private var currentGameRecorded = false

    private val _uiState = MutableStateFlow(WordGuessUiState())
    val uiState: StateFlow<WordGuessUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrStartNewGame()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS)
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.WORD_GUESS)
        _uiState.update {
            it.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.wordGuessHandedness,
                dailyStreak = streak,
                stats = statsRepository.getStats(),
                isDailyChallengeCompletedToday = dailyChallengeDone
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
                endDialogJob?.cancel()
                currentGameRecorded = false

                val hasProgress = restored.guessesUsed > 0 ||
                    restored.currentInput.isNotEmpty() ||
                    saved.timerSeconds > 0
                val todayKey = DailyChallengeHelper.todayDateKey()
                val restoredDaily = saved.isDailyChallenge && saved.dailyChallengeDate == todayKey
                val restoredDailyDate = if (restoredDaily) todayKey else null
                _uiState.update {
                    it.copy(
                        game = restored,
                        status = if (hasProgress) GameStatus.RUNNING else GameStatus.READY,
                        timerSeconds = saved.timerSeconds.coerceIn(0, 999),
                        isNewBestTime = false,
                        feedbackMessage = null,
                        shakeRowIndex = -1,
                        revealRowIndex = -1,
                        showVictoryDialog = false,
                        showLossDialog = false,
                        stats = statsRepository.getStats(),
                        isDailyChallenge = restoredDaily,
                        dailyChallengeDate = restoredDailyDate,
                        isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                            GameDestination.WORD_GUESS,
                            todayKey
                        )
                    )
                }
                return
            }
        }

        startNewGame(isHardMode = statsRepository.isHardModePreferred())
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && !state.game.isGameOver && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        persistCurrentBoardState()
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        if (state.game.isGameOver) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.game.guessesUsed > 0 ||
            state.game.currentInput.isNotEmpty() ||
            state.timerSeconds > 0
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
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(isHardMode: Boolean = statsRepository.isHardModePreferred()) {
        if (!currentGameRecorded && _uiState.value.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                won = false,
                guessesUsed = _uiState.value.game.guessesUsed,
                timeSeconds = _uiState.value.timerSeconds
            )
        }
        timerJob?.cancel()
        feedbackJob?.cancel()
        endDialogJob?.cancel()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()

        val nextGame = WordGuessEngine.newGame(isHardMode = isHardMode)
        _uiState.update {
            it.copy(
                game = nextGame,
                status = GameStatus.READY,
                timerSeconds = 0,
                isNewBestTime = false,
                feedbackMessage = null,
                shakeRowIndex = -1,
                revealRowIndex = -1,
                showVictoryDialog = false,
                showLossDialog = false,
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
                guessesUsed = _uiState.value.game.guessesUsed,
                timeSeconds = _uiState.value.timerSeconds
            )
        }
        timerJob?.cancel()
        feedbackJob?.cancel()
        endDialogJob?.cancel()
        currentGameRecorded = false
        statsRepository.clearInProgressGame()

        val todayKey = DailyChallengeHelper.todayDateKey()
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.WORD_GUESS, todayKey)
        val dailyTarget = WordGuessDictionary.randomAnswer(Random(seed))
        val nextGame = WordGuessEngine.newGame(
            isHardMode = false,
            targetWord = dailyTarget
        )
        _uiState.update {
            it.copy(
                game = nextGame,
                status = GameStatus.READY,
                timerSeconds = 0,
                isNewBestTime = false,
                feedbackMessage = null,
                shakeRowIndex = -1,
                revealRowIndex = -1,
                showVictoryDialog = false,
                showLossDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = true,
                dailyChallengeDate = todayKey,
                isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                    GameDestination.WORD_GUESS,
                    todayKey
                )
            )
        }
    }

    fun restartCurrentMode() {
        if (_uiState.value.isDailyChallenge) {
            startDailyChallenge()
        } else {
            startNewGame(isHardMode = statsRepository.isHardModePreferred())
        }
    }

    fun toggleDailyChallengeMode() {
        if (_uiState.value.isDailyChallenge) {
            startNewGame(isHardMode = statsRepository.isHardModePreferred())
        } else {
            startDailyChallenge()
        }
    }

    fun onLetterClick(letter: Char) {
        val state = _uiState.value
        if (state.game.isGameOver) return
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
        if (state.game.isGameOver) return
        val next = WordGuessEngine.deleteLetter(state.game)
        if (next === state.game) return

        if (state.isSoundEnabled) soundManager.playClick()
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
        if (state.game.isGameOver) return

        val submittedRowIdx = state.game.currentRowIndex
        when (val result = WordGuessEngine.submitGuess(state.game)) {
            is WordGuessSubmitResult.Invalid -> {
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
                if (state.isSoundEnabled) soundManager.playFlag()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

                if (nextGame.isWon) {
                    timerJob?.cancel()
                    currentGameRecorded = true
                    statsRepository.clearInProgressGame()
                    val time = _uiState.value.timerSeconds
                    val updatedStats = statsRepository.recordGameFinished(
                        won = true,
                        guessesUsed = nextGame.guessesUsed,
                        timeSeconds = time
                    )
                    val isNewBest = updatedStats.bestTimeSeconds == time
                    val isFirstWinToday = AppSettingsStore.recordDailyWin(
                        getApplication(),
                        GameDestination.WORD_GUESS
                    )
                    val todayKey = DailyChallengeHelper.todayDateKey()
                    val wonTodayDailyChallenge = state.isDailyChallenge && state.dailyChallengeDate == todayKey
                    if (wonTodayDailyChallenge) {
                        AppSettingsStore.recordDailyChallengeWin(
                            getApplication(),
                            GameDestination.WORD_GUESS,
                            todayKey
                        )
                    }
                    val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS)
                    val compliment = WordGuessEngine.winCompliment(nextGame.guessesUsed)

                    if (state.isSoundEnabled) soundManager.playVictory(viewModelScope)
                    triggerFeedback(compliment, durationMs = 2400L)

                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.WON,
                            stats = updatedStats,
                            isNewBestTime = isNewBest,
                            dailyStreak = streak,
                            isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
                            revealRowIndex = submittedRowIdx,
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
                    currentGameRecorded = true
                    statsRepository.clearInProgressGame()
                    val updatedStats = statsRepository.recordGameFinished(
                        won = false,
                        guessesUsed = nextGame.guessesUsed,
                        timeSeconds = _uiState.value.timerSeconds
                    )
                    if (state.isSoundEnabled) soundManager.playExplosion()
                    if (state.isHapticsEnabled) hapticManager.performExplosionHaptic()
                    triggerFeedback("Word: ${nextGame.targetWord}", durationMs = 3000L)

                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.LOST,
                            stats = updatedStats,
                            revealRowIndex = submittedRowIdx,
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
                            revealTrigger = it.revealTrigger + 1,
                            feedbackMessage = null
                        )
                    }
                    persistCurrentBoardState()
                }
            }
        }
    }

    fun setHardMode(enabled: Boolean) {
        statsRepository.setHardModePreferred(enabled)
        val current = _uiState.value
        if (!current.isDailyChallenge && current.game.guessesUsed == 0 && !current.game.isGameOver) {
            _uiState.update {
                it.copy(game = it.game.copy(isHardMode = enabled))
            }
            persistCurrentBoardState()
        } else {
            startNewGame(isHardMode = enabled)
        }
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

    fun dismissLossDialog() {
        _uiState.update { it.copy(showLossDialog = false) }
    }

    fun resetStats() {
        statsRepository.resetStats()
        _uiState.update { it.copy(stats = statsRepository.getStats()) }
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
        feedbackJob?.cancel()
        endDialogJob?.cancel()
        soundManager.release()
    }
}
