package com.example.wordconnect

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

data class WordConnectUiState(
    val game: WordConnectGameState = WordConnectEngine.createGame(
        puzzleNumber = 1,
        difficulty = WordConnectDifficulty.PROGRESSIVE,
        hintsRemaining = WordConnectEngine.DEFAULT_HINTS_PER_GAME,
        bonusProgressTowardHint = 0,
        unlimitedHints = false
    ),
    val difficulty: WordConnectDifficulty = WordConnectDifficulty.PROGRESSIVE,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val dailyStreak: DailyStreak = DailyStreak(),
    val stats: WordConnectStats = WordConnectStats(),
    val isNewBestTime: Boolean = false,
    val feedbackMessage: String? = null,
    val shakePreviewTrigger: Int = 0,
    val keyboardPreview: String = "",
    val showBonusWordsDialog: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null,
    val dailyChallengeSeed: Long = 0L,
    val isDailyChallengeCompletedToday: Boolean = false
)

class WordConnectViewModel(application: Application) : AndroidViewModel(application) {
    private val statsRepository = WordConnectStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private var timerJob: Job? = null
    private var feedbackJob: Job? = null
    private var victoryDialogJob: Job? = null
    private var puzzleWinRecorded = false

    private val _uiState = MutableStateFlow(WordConnectUiState())
    val uiState: StateFlow<WordConnectUiState> = _uiState.asStateFlow()

    init {
        AppSettingsStore.init(application)
        refreshSharedSettings()
        restoreOrLoadCurrentPuzzle()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)
        val unlimitedHints = statsRepository.isUnlimitedHints()
        val dailyChallengeDone = AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.WORD_CONNECT)
        _uiState.update { state ->
            state.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                dailyStreak = streak,
                difficulty = statsRepository.getDifficulty(),
                stats = statsRepository.getStats(),
                game = state.game.copy(unlimitedHints = unlimitedHints),
                isDailyChallengeCompletedToday = dailyChallengeDone
            )
        }
    }

    private fun restoreOrLoadCurrentPuzzle() {
        val difficulty = statsRepository.getDifficulty()
        val puzzleNumber = statsRepository.getCurrentPuzzleNumber()
        val unlimitedHints = statsRepository.isUnlimitedHints()
        val saved = statsRepository.loadInProgressGame()
        val canRestoreSaved = saved != null && (
            (saved.isDailyChallenge && saved.dailyChallengeSeed != 0L) ||
                (!saved.isDailyChallenge && saved.puzzleNumber == puzzleNumber && saved.difficulty == difficulty)
            )

        if (canRestoreSaved && saved != null) {
            val restored = WordConnectEngine.restoreGame(
                saved = saved,
                unlimitedHints = unlimitedHints
            )
            if (restored != null) {
                timerJob?.cancel()
                feedbackJob?.cancel()
                victoryDialogJob?.cancel()
                puzzleWinRecorded = false

                val todayKey = DailyChallengeHelper.todayDateKey()
                val restoredDaily = saved.isDailyChallenge && saved.dailyChallengeDate == todayKey
                val restoredDailyDate = if (restoredDaily) todayKey else null
                val hasProgress = restored.foundWords.isNotEmpty() ||
                    restored.revealedCells.isNotEmpty() ||
                    restored.bonusWordsFound.isNotEmpty() ||
                    saved.timerSeconds > 0
                _uiState.update {
                    it.copy(
                        game = restored,
                        difficulty = difficulty,
                        status = if (hasProgress) GameStatus.RUNNING else GameStatus.READY,
                        timerSeconds = saved.timerSeconds.coerceIn(0, 999),
                        isNewBestTime = false,
                        feedbackMessage = null,
                        keyboardPreview = "",
                        showVictoryDialog = false,
                        showDailyStreakDialog = false,
                        stats = statsRepository.getStats(),
                        isDailyChallenge = restoredDaily,
                        dailyChallengeDate = restoredDailyDate,
                        dailyChallengeSeed = saved.dailyChallengeSeed,
                        isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                            GameDestination.WORD_CONNECT,
                            todayKey
                        )
                    )
                }
                return
            }
        }

        loadCurrentPuzzle(difficulty)
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.RUNNING && !state.game.isWon && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        persistCurrentBoardState()
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        if (state.game.isWon) return
        val hasProgress = state.status == GameStatus.RUNNING ||
            state.game.foundWords.isNotEmpty() ||
            state.game.revealedCells.isNotEmpty() ||
            state.game.bonusWordsFound.isNotEmpty() ||
            state.timerSeconds > 0
        if (!hasProgress) return

        statsRepository.saveInProgressGame(
            WordConnectSavedBoard(
                puzzleNumber = state.game.puzzle.puzzleNumber,
                difficulty = state.difficulty,
                seedWord = state.game.puzzle.seedWord,
                wheelOrder = state.game.wheelOrder,
                foundWords = state.game.foundWords,
                revealedCells = state.game.revealedCells,
                bonusWordsFound = state.game.bonusWordsFound,
                hintsRemaining = state.game.hintsRemaining,
                bonusProgressTowardHint = state.game.bonusProgressTowardHint,
                timerSeconds = state.timerSeconds,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate,
                dailyChallengeSeed = state.dailyChallengeSeed
            )
        )
    }

    fun loadCurrentPuzzle(difficulty: WordConnectDifficulty = statsRepository.getDifficulty()) {
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = false
        statsRepository.clearInProgressGame()

        val puzzleNumber = statsRepository.getCurrentPuzzleNumber()
        val nextGame = WordConnectEngine.createGame(
            puzzleNumber = puzzleNumber,
            difficulty = difficulty,
            hintsRemaining = WordConnectEngine.DEFAULT_HINTS_PER_GAME,
            bonusProgressTowardHint = 0,
            unlimitedHints = statsRepository.isUnlimitedHints()
        )
        _uiState.update {
            it.copy(
                game = nextGame,
                difficulty = difficulty,
                status = GameStatus.READY,
                timerSeconds = 0,
                isNewBestTime = false,
                feedbackMessage = null,
                keyboardPreview = "",
                showVictoryDialog = false,
                showDailyStreakDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = false,
                dailyChallengeDate = null,
                dailyChallengeSeed = 0L
            )
        }
    }

    fun startDailyChallenge() {
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = false
        statsRepository.clearInProgressGame()

        val todayKey = DailyChallengeHelper.todayDateKey()
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.WORD_CONNECT, todayKey)
        val nextGame = WordConnectEngine.createDailyGame(
            dailySeed = seed,
            hintsRemaining = WordConnectEngine.DEFAULT_HINTS_PER_GAME,
            bonusProgressTowardHint = 0,
            unlimitedHints = statsRepository.isUnlimitedHints()
        )
        _uiState.update {
            it.copy(
                game = nextGame,
                status = GameStatus.READY,
                timerSeconds = 0,
                isNewBestTime = false,
                feedbackMessage = null,
                keyboardPreview = "",
                showVictoryDialog = false,
                showDailyStreakDialog = false,
                stats = statsRepository.getStats(),
                isDailyChallenge = true,
                dailyChallengeDate = todayKey,
                dailyChallengeSeed = seed,
                isDailyChallengeCompletedToday = AppSettingsStore.isDailyChallengeCompletedToday(
                    GameDestination.WORD_CONNECT,
                    todayKey
                )
            )
        }
    }

    fun restartCurrentMode() {
        if (_uiState.value.isDailyChallenge) {
            startDailyChallenge()
        } else {
            loadCurrentPuzzle(_uiState.value.difficulty)
        }
    }

    fun toggleDailyChallengeMode() {
        if (_uiState.value.isDailyChallenge) {
            loadCurrentPuzzle(statsRepository.getDifficulty())
        } else {
            startDailyChallenge()
        }
    }

    fun shuffleWheel() {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update {
            it.copy(game = WordConnectEngine.shuffleWheel(it.game))
        }
        persistCurrentBoardState()
    }

    fun skipToNextPuzzle() {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        if (state.isDailyChallenge) {
            loadCurrentPuzzle(state.difficulty)
            val currentNumber = statsRepository.getCurrentPuzzleNumber()
            triggerFeedback("Free Play • Puzzle #$currentNumber", durationMs = 1400L)
        } else {
            val nextNumber = statsRepository.advanceToNextPuzzle()
            loadCurrentPuzzle(state.difficulty)
            triggerFeedback("Puzzle #$nextNumber", durationMs = 1400L)
        }
    }

    fun onWheelNodeStepped() {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
    }

    fun submitWord(rawWord: String) {
        val state = _uiState.value
        if (state.game.isWon) return
        val normalized = rawWord.trim().uppercase()
        if (normalized.length < 2) return

        if (state.status == GameStatus.READY) {
            startTimer()
        }

        when (val result = WordConnectEngine.submitWord(state.game, normalized)) {
            is WordConnectSubmitResult.TargetWordFound -> {
                val nextGame = result.nextState
                if (state.isSoundEnabled) soundManager.playFlag()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

                if (nextGame.isWon) {
                    handlePuzzleSolved(nextGame)
                } else {
                    _uiState.update {
                        it.copy(
                            game = nextGame,
                            status = GameStatus.RUNNING,
                            keyboardPreview = "",
                            feedbackMessage = null
                        )
                    }
                    persistCurrentBoardState()
                }
            }

            is WordConnectSubmitResult.BonusWordFound -> {
                statsRepository.recordBonusWordFound()
                if (state.isSoundEnabled) soundManager.playClick()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

                val msg = if (result.earnedHint) {
                    "Bonus word! +1 Hint earned"
                } else {
                    "Bonus word! (${result.nextState.bonusProgressTowardHint}/${WordConnectEngine.BONUS_WORDS_PER_HINT} to +1 Hint)"
                }
                triggerFeedback(msg)

                _uiState.update {
                    it.copy(
                        game = result.nextState,
                        status = GameStatus.RUNNING,
                        keyboardPreview = "",
                        stats = statsRepository.getStats()
                    )
                }
                persistCurrentBoardState()
            }

            is WordConnectSubmitResult.AlreadyFound -> {
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
                val msg = if (result.isBonus) "Already in bonus words" else "Already found"
                triggerFeedback(msg, durationMs = 1300L)
                _uiState.update {
                    it.copy(
                        keyboardPreview = "",
                        shakePreviewTrigger = it.shakePreviewTrigger + 1
                    )
                }
            }

            is WordConnectSubmitResult.Invalid -> {
                if (normalized.length >= 3) {
                    if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
                    triggerFeedback(result.message, durationMs = 1200L)
                    _uiState.update {
                        it.copy(
                            keyboardPreview = "",
                            shakePreviewTrigger = it.shakePreviewTrigger + 1
                        )
                    }
                } else {
                    _uiState.update { it.copy(keyboardPreview = "") }
                }
            }
        }
    }

    fun useRandomHint() {
        val state = _uiState.value
        if (state.game.isWon) return

        if (!state.game.unlimitedHints && state.game.hintsRemaining <= 0) {
            triggerFeedback("Find ${WordConnectEngine.BONUS_WORDS_PER_HINT} bonus words to earn a hint!")
            return
        }

        val nextGame = WordConnectEngine.useRandomHint(state.game) ?: return
        if (state.status == GameStatus.READY) {
            startTimer()
        }

        if (state.isSoundEnabled) soundManager.playFlag()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

        if (nextGame.isWon) {
            handlePuzzleSolved(nextGame)
        } else {
            _uiState.update {
                it.copy(
                    game = nextGame,
                    status = GameStatus.RUNNING
                )
            }
            persistCurrentBoardState()
        }
    }

    fun onKeyboardChar(ch: Char) {
        val state = _uiState.value
        if (state.game.isWon) return
        val upper = ch.uppercaseChar()
        val available = state.game.puzzle.wheelLetters.count { it == upper }
        val used = state.keyboardPreview.count { it == upper }
        if (used >= available) return
        if (state.isSoundEnabled) soundManager.playClick()
        _uiState.update {
            it.copy(keyboardPreview = it.keyboardPreview + upper)
        }
    }

    fun onKeyboardBackspace() {
        val current = _uiState.value.keyboardPreview
        if (current.isEmpty()) return
        if (_uiState.value.isSoundEnabled) soundManager.playClick()
        _uiState.update {
            it.copy(keyboardPreview = current.dropLast(1))
        }
    }

    fun onKeyboardEnter() {
        val current = _uiState.value.keyboardPreview
        if (current.isNotEmpty()) {
            submitWord(current)
        }
    }

    fun setDifficulty(difficulty: WordConnectDifficulty) {
        statsRepository.setDifficulty(difficulty)
        loadCurrentPuzzle(difficulty)
    }

    fun setUnlimitedHints(enabled: Boolean) {
        statsRepository.setUnlimitedHints(enabled)
        _uiState.update {
            it.copy(game = it.game.copy(unlimitedHints = enabled))
        }
    }

    fun showBonusWordsDialog(show: Boolean) {
        _uiState.update { it.copy(showBonusWordsDialog = show) }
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

    private fun handlePuzzleSolved(solvedGame: WordConnectGameState) {
        if (puzzleWinRecorded) return
        puzzleWinRecorded = true
        timerJob?.cancel()
        statsRepository.clearInProgressGame()

        val currentState = _uiState.value
        val time = currentState.timerSeconds
        val completedGame = solvedGame.copy(isWon = true)
        val updatedStats = statsRepository.recordPuzzleSolved(
            targetWordsCount = completedGame.puzzle.targetWords.size,
            timeSeconds = time,
            advancePuzzleNumber = !currentState.isDailyChallenge
        )
        val isNewBest = updatedStats.bestTimeSeconds == time
        val isFirstWinToday = AppSettingsStore.recordDailyWin(
            getApplication(),
            GameDestination.WORD_CONNECT
        )
        val todayKey = DailyChallengeHelper.todayDateKey()
        val wonTodayDailyChallenge = currentState.isDailyChallenge && currentState.dailyChallengeDate == todayKey
        if (wonTodayDailyChallenge) {
            AppSettingsStore.recordDailyChallengeWin(
                getApplication(),
                GameDestination.WORD_CONNECT,
                todayKey
            )
        }
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)

        if (currentState.isSoundEnabled) soundManager.playVictory(viewModelScope)
        triggerFeedback(
            if (wonTodayDailyChallenge) "Daily Challenge Solved!" else "Puzzle Solved!",
            durationMs = 2200L
        )

        _uiState.update {
            it.copy(
                game = completedGame,
                status = GameStatus.WON,
                stats = updatedStats,
                isNewBestTime = isNewBest,
                dailyStreak = streak,
                isDailyChallengeCompletedToday = it.isDailyChallengeCompletedToday || wonTodayDailyChallenge,
                keyboardPreview = ""
            )
        }

        victoryDialogJob?.cancel()
        victoryDialogJob = viewModelScope.launch {
            delay(650L)
            _uiState.update {
                it.copy(
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = true
                )
            }
        }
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
        victoryDialogJob?.cancel()
        soundManager.release()
    }
}
