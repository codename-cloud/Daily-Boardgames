package com.example.wordconnect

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
import com.example.common.launchElapsedTimer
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
    val game: WordConnectGameState = WordConnectGameState.EMPTY,
    val difficulty: WordConnectDifficulty = WordConnectDifficulty.RANDOM,
    val status: GameStatus = GameStatus.READY,
    val timerSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val handedness: Handedness = Handedness.RIGHT_HANDED,
    val dailyStreak: DailyStreak = DailyStreak(),
    val statsByMode: Map<WordConnectDifficulty, WordConnectStats> = emptyMap(),
    val savedPuzzlesByMode: Map<WordConnectDifficulty, Set<Int>> = emptyMap(),
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val feedbackMessage: String? = null,
    val shakePreviewTrigger: Int = 0,
    val keyboardPreview: String = "",
    val showBonusWordsDialog: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showDailyStreakDialog: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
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
        DailyChallengeStore.init(application)
        refreshSharedSettings(reloadPrefs = false)
        restoreOrLoadCurrentPuzzle()
    }

    fun refreshSharedSettings(reloadPrefs: Boolean = true) {
        if (reloadPrefs) {
            AppSettingsStore.reloadFromPrefs()
        }
        val settings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)
        val unlimitedHints = statsRepository.isUnlimitedHints()
        _uiState.update { state ->
            state.copy(
                isOledMode = settings.isOledMode,
                isSoundEnabled = settings.isSoundEnabled,
                isHapticsEnabled = settings.isHapticsEnabled,
                handedness = settings.wordConnectHandedness,
                dailyStreak = streak,
                difficulty = statsRepository.getDifficulty(),
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                game = state.game.copy(unlimitedHints = unlimitedHints)
            )
        }
    }

    private fun restoreOrLoadCurrentPuzzle() {
        val difficulty = statsRepository.getDifficulty()
        val unlimitedHints = statsRepository.isUnlimitedHints()
        val saved = statsRepository.loadInProgressGame()
        if (saved != null && saved.difficulty == difficulty) {
            val puzzleMatchesExpectation = if (saved.isDailyChallenge) {
                saved.dailyChallengeDate != null
            } else {
                val resolvedSize = if (difficulty == WordConnectDifficulty.RANDOM) {
                    WordConnectDifficulty.fromWordLength(saved.seedWord.length)
                } else {
                    difficulty
                }
                saved.puzzleNumber == statsRepository.getCurrentPuzzleNumber(resolvedSize)
            }
            if (puzzleMatchesExpectation) {
                val restored = WordConnectEngine.restoreGame(
                    saved = saved,
                    unlimitedHints = unlimitedHints
                )
                if (restored != null) {
                    timerJob?.cancel()
                    feedbackJob?.cancel()
                    victoryDialogJob?.cancel()
                    puzzleWinRecorded = false

                    val hasProgress = restored.foundWords.isNotEmpty() ||
                        restored.revealedCells.isNotEmpty() ||
                        restored.bonusWordsFound.isNotEmpty() ||
                        saved.timerSeconds > 0
                    _uiState.update {
                        it.copy(
                            game = restored,
                            difficulty = difficulty,
                            status = if (hasProgress) GameStatus.RUNNING else GameStatus.READY,
                            timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                            isPaused = false,
                            isNewBestTime = false,
                            previousBestTimeSeconds = null,
                            feedbackMessage = null,
                            keyboardPreview = "",
                            showBonusWordsDialog = false,
                            showStatsDialog = false,
                            showSettingsDialog = false,
                            showVictoryDialog = false,
                            showDailyStreakDialog = false,
                            statsByMode = statsRepository.getAllStats(),
                            savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                            isDailyChallenge = saved.isDailyChallenge,
                            dailyChallengeDate = if (saved.isDailyChallenge) saved.dailyChallengeDate else null
                        )
                    }
                    return
                }
            }
        }

        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.WORD_CONNECT, difficulty.name)
        loadCurrentPuzzle(difficulty, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        val hasProgress = state.game.foundWords.isNotEmpty() ||
            state.game.revealedCells.isNotEmpty() ||
            state.game.bonusWordsFound.isNotEmpty()
        if (state.status != GameStatus.READY || hasProgress) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.WORD_CONNECT, state.difficulty.name)
        if (state.isDailyChallenge != desiredDaily) {
            loadCurrentPuzzle(difficulty = state.difficulty, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.game.foundWords.isEmpty() &&
            state.game.revealedCells.isEmpty() &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(
                GameDestination.WORD_CONNECT,
                state.difficulty.name
            )
            loadCurrentPuzzle(difficulty = state.difficulty, isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && !state.game.isWon && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)
        _uiState.update { it.copy(statsByMode = statsRepository.getAllStats(), dailyStreak = streak) }
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = true
        _uiState.update {
            it.copy(
                status = GameStatus.READY,
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)
            )
        }
        restoreOrLoadCurrentPuzzle()
    }

    fun onScreenPaused() {
        timerJob?.cancel()
        persistCurrentBoardState(refreshSavedIndex = true)
    }

    private fun persistCurrentBoardState(refreshSavedIndex: Boolean = false) {
        val state = _uiState.value
        if (state.game.isWon || state.game.puzzle.seedWord.isEmpty()) return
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
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
        val shouldRefresh = refreshSavedIndex || (
            !state.isDailyChallenge &&
                state.game.puzzle.puzzleNumber !in state.savedPuzzlesByMode[
                    WordConnectDifficulty.fromWordLength(state.game.puzzle.seedWord.length)
                ].orEmpty()
            )
        if (shouldRefresh) {
            _uiState.update { it.copy(savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers()) }
        }
    }

    fun loadCurrentPuzzle(
        difficulty: WordConnectDifficulty = statsRepository.getDifficulty(),
        isDailyChallenge: Boolean = false
    ) {
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.WORD_CONNECT, difficulty.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null
        val epochDay = dailyDate?.let { DailyChallengeSeeds.epochDayForDateKey(it) }

        if (effectiveDaily && epochDay != null) {
            val dailyNumber = WordConnectEngine.dailyPuzzleNumber(epochDay, difficulty)
            applyLoadedPuzzle(
                mode = difficulty,
                generationSize = difficulty,
                puzzleNumber = dailyNumber,
                isDailyChallenge = true,
                dailyDate = dailyDate
            )
        } else {
            val targetSize = if (difficulty == WordConnectDifficulty.RANDOM) {
                WordConnectDifficulty.FIXED_SIZES.random()
            } else {
                difficulty
            }
            val puzzleNumber = statsRepository.getCurrentPuzzleNumber(targetSize)
            applyLoadedPuzzle(
                mode = difficulty,
                generationSize = targetSize,
                puzzleNumber = puzzleNumber,
                isDailyChallenge = false,
                dailyDate = null
            )
        }
    }

    fun resetCurrentPuzzle() {
        val state = _uiState.value
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = false
        statsRepository.clearInProgressGame()

        val currentSize = if (state.isDailyChallenge) {
            state.difficulty
        } else {
            WordConnectDifficulty.fromWordLength(state.game.puzzle.seedWord.length)
        }
        statsRepository.clearSavedPuzzle(
            size = currentSize,
            puzzleNumber = state.game.puzzle.puzzleNumber,
            isDailyChallenge = state.isDailyChallenge,
            dailyDate = state.dailyChallengeDate
        )

        if (state.isDailyChallenge) {
            loadCurrentPuzzle(difficulty = state.difficulty, isDailyChallenge = true)
        } else {
            applyLoadedPuzzle(
                mode = state.difficulty,
                generationSize = currentSize,
                puzzleNumber = state.game.puzzle.puzzleNumber,
                isDailyChallenge = false,
                dailyDate = null,
                allowSavedRestore = false
            )
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        persistCurrentBoardState()
        loadCurrentPuzzle(difficulty = _uiState.value.difficulty, isDailyChallenge = daily)
    }

    fun selectPuzzle(targetSize: WordConnectDifficulty, puzzleNumber: Int) {
        val state = _uiState.value
        val currentSize = WordConnectDifficulty.fromWordLength(state.game.puzzle.seedWord.length)
        val resolvedSize = if (targetSize == WordConnectDifficulty.RANDOM) {
            currentSize
        } else {
            targetSize
        }
        val safeNumber = puzzleNumber.coerceAtLeast(1)
        val isSameRegularPuzzle = !state.isDailyChallenge &&
            state.game.puzzle.seedWord.isNotEmpty() &&
            currentSize == resolvedSize &&
            state.game.puzzle.puzzleNumber == safeNumber

        if (!isSameRegularPuzzle) {
            persistCurrentBoardState()
        }

        val currentMode = state.difficulty
        val nextMode = if (currentMode == WordConnectDifficulty.RANDOM) {
            WordConnectDifficulty.RANDOM
        } else {
            resolvedSize
        }
        statsRepository.setDifficulty(nextMode)
        statsRepository.setCurrentPuzzleNumber(resolvedSize, safeNumber)

        val restoredFromSaved = applyLoadedPuzzle(
            mode = nextMode,
            generationSize = resolvedSize,
            puzzleNumber = safeNumber,
            isDailyChallenge = false,
            dailyDate = null,
            allowSavedRestore = true
        )
        val app = getApplication<Application>()
        val lengthDigits = resolvedSize.label.substringBefore(' ').toIntOrNull()
        val label = if (nextMode == WordConnectDifficulty.RANDOM && lengthDigits != null) {
            app.getString(R.string.wc_feedback_puzzle_label_random, lengthDigits, safeNumber)
        } else {
            app.getString(R.string.wc_feedback_puzzle_label, safeNumber)
        }
        val feedback = if (restoredFromSaved) {
            app.getString(R.string.wc_feedback_puzzle_resumed, label)
        } else {
            label
        }
        triggerFeedback(feedback, durationMs = 1500L)
    }

    private fun applyLoadedPuzzle(
        mode: WordConnectDifficulty,
        generationSize: WordConnectDifficulty,
        puzzleNumber: Int,
        isDailyChallenge: Boolean,
        dailyDate: String?,
        allowSavedRestore: Boolean = true
    ): Boolean {
        timerJob?.cancel()
        feedbackJob?.cancel()
        victoryDialogJob?.cancel()
        puzzleWinRecorded = false

        val unlimitedHints = statsRepository.isUnlimitedHints()
        val saved = if (allowSavedRestore) {
            statsRepository.loadSavedPuzzle(
                size = if (isDailyChallenge) mode else generationSize,
                puzzleNumber = puzzleNumber,
                isDailyChallenge = isDailyChallenge,
                dailyDate = dailyDate
            )
        } else {
            null
        }
        val restored = saved?.let { WordConnectEngine.restoreGame(it, unlimitedHints = unlimitedHints) }

        if (saved != null && restored != null) {
            val hasProgress = restored.foundWords.isNotEmpty() ||
                restored.revealedCells.isNotEmpty() ||
                restored.bonusWordsFound.isNotEmpty() ||
                saved.timerSeconds > 0
            val activeBoard = saved.copy(
                difficulty = mode,
                isDailyChallenge = isDailyChallenge,
                dailyChallengeDate = dailyDate
            )
            if (hasProgress) {
                statsRepository.saveInProgressGame(activeBoard)
            } else {
                statsRepository.clearInProgressGame()
            }
            val nextStatus = if (hasProgress) GameStatus.RUNNING else GameStatus.READY
            _uiState.update {
                it.copy(
                    game = restored,
                    difficulty = mode,
                    status = nextStatus,
                    timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                    isPaused = false,
                    isNewBestTime = false,
                    previousBestTimeSeconds = null,
                    feedbackMessage = null,
                    keyboardPreview = "",
                    showBonusWordsDialog = false,
                    showStatsDialog = false,
                    showSettingsDialog = false,
                    showVictoryDialog = false,
                    showDailyStreakDialog = false,
                    statsByMode = statsRepository.getAllStats(),
                    savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                    isDailyChallenge = isDailyChallenge,
                    dailyChallengeDate = dailyDate
                )
            }
            if (nextStatus == GameStatus.RUNNING) {
                startTimer()
            }
            return hasProgress
        }

        statsRepository.clearInProgressGame()
        val nextGame = WordConnectEngine.createGame(
            puzzleNumber = puzzleNumber,
            difficulty = generationSize,
            hintsRemaining = WordConnectEngine.DEFAULT_HINTS_PER_GAME,
            bonusProgressTowardHint = 0,
            unlimitedHints = unlimitedHints
        )
        _uiState.update {
            it.copy(
                game = nextGame,
                difficulty = mode,
                status = GameStatus.READY,
                timerSeconds = 0,
                isPaused = false,
                isNewBestTime = false,
                previousBestTimeSeconds = null,
                feedbackMessage = null,
                keyboardPreview = "",
                showBonusWordsDialog = false,
                showStatsDialog = false,
                showSettingsDialog = false,
                showVictoryDialog = false,
                showDailyStreakDialog = false,
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                isDailyChallenge = isDailyChallenge,
                dailyChallengeDate = dailyDate
            )
        }
        return false
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING || state.game.isWon) return
        if (state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        } else {
            timerJob?.cancel()
            _uiState.update { it.copy(isPaused = true) }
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

    fun shuffleWheel() {
        val state = _uiState.value
        if (state.isPaused) return
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        _uiState.update {
            it.copy(game = WordConnectEngine.shuffleWheel(it.game))
        }
        persistCurrentBoardState()
    }

    fun skipToNextPuzzle() {
        val state = _uiState.value
        if (state.isPaused) return
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
        persistCurrentBoardState()

        if (state.isDailyChallenge) {
            loadCurrentPuzzle(state.difficulty, isDailyChallenge = false)
            val loadedPuzzle = _uiState.value.game.puzzle
            val app = getApplication<Application>()
            val feedback = if (state.difficulty == WordConnectDifficulty.RANDOM) {
                app.getString(
                    R.string.wc_feedback_puzzle_label_random,
                    loadedPuzzle.wheelLetters.size,
                    loadedPuzzle.puzzleNumber
                )
            } else {
                app.getString(R.string.wc_feedback_puzzle_label, loadedPuzzle.puzzleNumber)
            }
            triggerFeedback(feedback, durationMs = 1400L)
            return
        }
        val currentSize = WordConnectDifficulty.fromWordLength(state.game.puzzle.seedWord.length)
        val nextNumber = statsRepository.advanceToNextPuzzle(currentSize)
        if (state.difficulty == WordConnectDifficulty.RANDOM) {
            loadCurrentPuzzle(state.difficulty, isDailyChallenge = false)
        } else {
            applyLoadedPuzzle(
                mode = state.difficulty,
                generationSize = currentSize,
                puzzleNumber = nextNumber,
                isDailyChallenge = false,
                dailyDate = null
            )
        }
        val loadedPuzzle = _uiState.value.game.puzzle
        val app = getApplication<Application>()
        val feedback = if (state.difficulty == WordConnectDifficulty.RANDOM) {
            app.getString(
                R.string.wc_feedback_puzzle_label_random,
                loadedPuzzle.wheelLetters.size,
                loadedPuzzle.puzzleNumber
            )
        } else {
            app.getString(R.string.wc_feedback_puzzle_label, nextNumber)
        }
        triggerFeedback(feedback, durationMs = 1400L)
    }

    fun onWheelNodeStepped() {
        val state = _uiState.value
        if (state.isSoundEnabled) soundManager.playClick()
        if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
    }

    fun submitWord(rawWord: String) {
        val state = _uiState.value
        if (state.isPaused || state.game.isWon) return
        val normalized = rawWord.trim().uppercase()
        if (normalized.length < 2) return

        when (val result = WordConnectEngine.submitWord(state.game, normalized)) {
            is WordConnectSubmitResult.TargetWordFound -> {
                val nextGame = result.nextState
                if (state.status == GameStatus.READY && !nextGame.isWon) {
                    startTimer()
                }
                if (state.isSoundEnabled && !nextGame.isWon) {
                    val step = (nextGame.foundWords.size - 1).coerceIn(0, 12)
                    soundManager.playAscendingChime(step)
                }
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
                if (state.status == GameStatus.READY) {
                    startTimer()
                }
                statsRepository.recordBonusWordFound(state.difficulty, state.game.puzzle.seedWord.length)
                if (state.isSoundEnabled) soundManager.playFlag()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()

                val app = getApplication<Application>()
                val msg = if (result.earnedHint) {
                    app.getString(R.string.wc_feedback_bonus_earned_hint)
                } else {
                    app.getString(
                        R.string.wc_feedback_bonus_progress,
                        result.nextState.bonusProgressTowardHint,
                        WordConnectEngine.BONUS_WORDS_PER_HINT
                    )
                }
                triggerFeedback(msg)

                _uiState.update {
                    it.copy(
                        game = result.nextState,
                        status = GameStatus.RUNNING,
                        keyboardPreview = "",
                        statsByMode = statsRepository.getAllStats()
                    )
                }
                persistCurrentBoardState()
            }

            is WordConnectSubmitResult.AlreadyFound -> {
                if (state.isSoundEnabled) soundManager.playNoteTick()
                if (state.isHapticsEnabled) hapticManager.performRevealHaptic()
                val app = getApplication<Application>()
                val msg = app.getString(
                    if (result.isBonus) R.string.wc_feedback_already_bonus
                    else R.string.wc_feedback_already_found
                )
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
                    if (state.isSoundEnabled) soundManager.playError()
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
        if (state.isPaused || state.game.isWon) return

        if (!state.game.unlimitedHints && state.game.hintsRemaining <= 0) {
            val needed = (WordConnectEngine.BONUS_WORDS_PER_HINT - state.game.bonusProgressTowardHint)
                .coerceIn(1, WordConnectEngine.BONUS_WORDS_PER_HINT)
            val app = getApplication<Application>()
            triggerFeedback(
                app.resources.getQuantityString(R.plurals.wc_feedback_bonus_for_hint, needed, needed)
            )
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
        if (state.isPaused || state.game.isWon) return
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
        val state = _uiState.value
        if (state.isPaused || state.game.isWon) return
        val current = state.keyboardPreview
        if (current.isEmpty()) return
        if (state.isSoundEnabled) soundManager.playUndo()
        _uiState.update {
            it.copy(keyboardPreview = current.dropLast(1))
        }
    }

    fun onKeyboardEnter() {
        val state = _uiState.value
        if (state.isPaused || state.game.isWon) return
        val current = state.keyboardPreview
        if (current.isEmpty()) return
        if (current.length < 2) {
            _uiState.update { it.copy(keyboardPreview = "") }
            return
        }
        submitWord(current)
    }

    fun setDifficulty(difficulty: WordConnectDifficulty) {
        if (difficulty != _uiState.value.difficulty) {
            persistCurrentBoardState()
        }
        val keepDaily = _uiState.value.isDailyChallenge
        statsRepository.setDifficulty(difficulty)
        loadCurrentPuzzle(difficulty, isDailyChallenge = keepDaily)
    }

    fun setUnlimitedHints(enabled: Boolean) {
        statsRepository.setUnlimitedHints(enabled)
        _uiState.update {
            it.copy(game = it.game.copy(unlimitedHints = enabled))
        }
    }

    fun setHandedness(handedness: Handedness) {
        AppSettingsStore.setWordConnectHandedness(getApplication(), handedness)
        _uiState.update { it.copy(handedness = handedness) }
    }

    fun showBonusWordsDialog(show: Boolean) {
        _uiState.update { it.copy(showBonusWordsDialog = show) }
    }

    fun showSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun showStatsDialog(show: Boolean) {
        _uiState.update {
            it.copy(
                showStatsDialog = show,
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers()
            )
        }
    }

    fun showDailyStreakDialog(show: Boolean) {
        _uiState.update { it.copy(showDailyStreakDialog = show) }
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun resetStats(difficulty: WordConnectDifficulty) {
        statsRepository.resetStats(difficulty)
        _uiState.update {
            it.copy(
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers()
            )
        }
    }

    private fun handlePuzzleSolved(solvedGame: WordConnectGameState) {
        if (puzzleWinRecorded) return
        puzzleWinRecorded = true
        timerJob?.cancel()
        val currentState = _uiState.value
        statsRepository.clearInProgressGame()
        statsRepository.clearSavedPuzzle(
            size = if (currentState.isDailyChallenge) currentState.difficulty
            else WordConnectDifficulty.fromWordLength(solvedGame.puzzle.seedWord.length),
            puzzleNumber = solvedGame.puzzle.puzzleNumber,
            isDailyChallenge = currentState.isDailyChallenge,
            dailyDate = currentState.dailyChallengeDate
        )
        val time = currentState.timerSeconds
        val completedGame = solvedGame.copy(isWon = true)
        val effectiveDifficulty = if (currentState.difficulty == WordConnectDifficulty.RANDOM) {
            WordConnectDifficulty.fromWordLength(completedGame.puzzle.seedWord.length)
        } else {
            currentState.difficulty
        }
        val previousBest = currentState.statsByMode[effectiveDifficulty]?.bestTimeSeconds
        val updatedStats = statsRepository.recordPuzzleSolved(
            difficulty = currentState.difficulty,
            wordLength = completedGame.puzzle.seedWord.length,
            targetWordsCount = completedGame.puzzle.targetWords.size,
            timeSeconds = time,
            advancePuzzleNumber = !currentState.isDailyChallenge
        )
        val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
        val isFirstWinToday = AppSettingsStore.recordDailyWin(
            getApplication(),
            GameDestination.WORD_CONNECT
        )
        if (currentState.isDailyChallenge) {
            val dateKey = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
            DailyChallengeStore.recordCompletion(
                context = getApplication(),
                game = GameDestination.WORD_CONNECT,
                variantKey = currentState.difficulty.name,
                dateKey = dateKey,
                timeSeconds = time
            )
        }
        val streak = AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT)

        if (currentState.isSoundEnabled) soundManager.playVictory(viewModelScope)
        triggerFeedback(getApplication<Application>().getString(R.string.wc_feedback_puzzle_solved), durationMs = 2200L)

        _uiState.update {
            it.copy(
                game = completedGame,
                status = GameStatus.WON,
                isPaused = false,
                statsByMode = statsRepository.getAllStats(),
                savedPuzzlesByMode = statsRepository.getAllSavedPuzzleNumbers(),
                isNewBestTime = isNewBest,
                previousBestTimeSeconds = if (isNewBest) previousBest else null,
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
        timerJob = viewModelScope.launchElapsedTimer(_uiState.value.timerSeconds) { actualSeconds ->
            _uiState.update { it.copy(timerSeconds = actualSeconds) }
            if (actualSeconds % 5 == 0) {
                persistCurrentBoardState(refreshSavedIndex = false)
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
