package com.example.wordconnect

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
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
        hintsRemaining = 5,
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
    val showVictoryDialog: Boolean = false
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
        loadCurrentPuzzle()
    }

    fun refreshSharedSettings() {
        AppSettingsStore.reloadFromPrefs()
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)
        val unlimitedHints = statsRepository.isUnlimitedHints()
        _uiState.update { state ->
            state.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                dailyStreak = streak,
                difficulty = statsRepository.getDifficulty(),
                stats = statsRepository.getStats(),
                game = state.game.copy(unlimitedHints = unlimitedHints)
            )
        }
    }

    fun loadCurrentPuzzle(difficulty: WordConnectDifficulty = statsRepository.getDifficulty()) {
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = false

        val puzzleNumber = statsRepository.getCurrentPuzzleNumber()
        val nextGame = WordConnectEngine.createGame(
            puzzleNumber = puzzleNumber,
            difficulty = difficulty,
            hintsRemaining = statsRepository.getHintsRemaining(),
            bonusProgressTowardHint = statsRepository.getBonusProgressTowardHint(),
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
                stats = statsRepository.getStats()
            )
        }
    }

    fun shuffleWheel() {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update {
            it.copy(game = WordConnectEngine.shuffleWheel(it.game))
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
                }
            }

            is WordConnectSubmitResult.BonusWordFound -> {
                statsRepository.recordBonusWordFound()
                statsRepository.saveHintState(
                    result.nextState.hintsRemaining,
                    result.nextState.bonusProgressTowardHint
                )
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
        statsRepository.saveHintState(nextGame.hintsRemaining, nextGame.bonusProgressTowardHint)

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
        _uiState.update {
            it.copy(
                stats = statsRepository.getStats(),
                game = it.game.copy(bonusProgressTowardHint = statsRepository.getBonusProgressTowardHint())
            )
        }
    }

    private fun handlePuzzleSolved(solvedGame: WordConnectGameState) {
        if (puzzleWinRecorded) return
        puzzleWinRecorded = true
        timerJob?.cancel()

        val time = _uiState.value.timerSeconds
        val rewardedGame = solvedGame.copy(
            hintsRemaining = solvedGame.hintsRemaining + 1,
            isWon = true
        )
        val updatedStats = statsRepository.recordPuzzleSolved(
            targetWordsCount = rewardedGame.puzzle.targetWords.size,
            timeSeconds = time,
            hintsAfterReward = rewardedGame.hintsRemaining,
            bonusProgressTowardHint = rewardedGame.bonusProgressTowardHint
        )
        val isNewBest = updatedStats.bestTimeSeconds == time
        val isFirstWinToday = AppSettingsStore.recordDailyWin(
            getApplication(),
            GameDestination.WORD_CONNECT
        )
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)

        if (_uiState.value.isSoundEnabled) soundManager.playVictory(viewModelScope)
        triggerFeedback("Puzzle Solved! +1 Hint", durationMs = 2200L)

        _uiState.update {
            it.copy(
                game = rewardedGame,
                status = GameStatus.WON,
                stats = updatedStats,
                isNewBestTime = isNewBest,
                dailyStreak = streak,
                keyboardPreview = ""
            )
        }

        victoryDialogJob?.cancel()
        victoryDialogJob = viewModelScope.launch {
            delay(650L)
            _uiState.update {
                it.copy(
                    showDailyStreakDialog = isFirstWinToday,
                    showVictoryDialog = !isFirstWinToday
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
                _uiState.update { it.copy(timerSeconds = (it.timerSeconds + 1).coerceAtMost(999)) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        soundManager.release()
    }
}
