package com.example.minesweeper.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.HapticManager
import com.example.common.HapticStrength
import com.example.common.MAX_GAME_TIMER_SECONDS
import com.example.common.SoundManager
import com.example.home.GameDestination
import com.example.minesweeper.data.DifficultyStats
import com.example.minesweeper.data.GameStatsRepository
import com.example.minesweeper.data.MinesweeperSavedGame
import com.example.minesweeper.logic.GuessFreeBoardGenerator
import com.example.minesweeper.model.Cell
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.model.InteractionMode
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
import kotlin.random.Random

data class MinesweeperUiState(
    val difficulty: Difficulty = Difficulty.BEGINNER,
    val status: GameStatus = GameStatus.READY,
    val interactionMode: InteractionMode = InteractionMode.DIG,
    val timerSeconds: Int = 0,
    val remainingMines: Int = Difficulty.BEGINNER.mines,
    val board: List<List<Cell>> = emptyList(),
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val isFlagHapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val fillScreen: Boolean = true,
    val isExpertRotated: Boolean = false,
    val isPaused: Boolean = false,
    val showStatsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val isOledMode: Boolean = false,
    val dailyStreak: DailyStreak = DailyStreak(),
    val showDailyStreakDialog: Boolean = false,
    val stats: Map<DifficultyType, DifficultyStats> = emptyMap(),
    val lastWonTime: Int? = null,
    val isNewBestTime: Boolean = false,
    val previousBestTimeSeconds: Int? = null,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class MinesweeperViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("minesweeper_settings_prefs", Context.MODE_PRIVATE)
    private val statsRepository = GameStatsRepository(application)
    private val soundManager = SoundManager()
    private val hapticManager = HapticManager(application)

    private val _uiState = MutableStateFlow(
        statsRepository.getLastDifficulty().let { initialDifficulty ->
            AppSettingsStore.init(application)
            val appSettings = AppSettingsStore.settings.value
            MinesweeperUiState(
                difficulty = initialDifficulty,
                remainingMines = initialDifficulty.mines,
                isSoundEnabled = appSettings.isSoundEnabled,
                isHapticsEnabled = appSettings.isHapticsEnabled,
                isFlagHapticsEnabled = appSettings.isFlagHapticsEnabled,
                fillScreen = prefs.getBoolean("fill_screen", true),
                isOledMode = appSettings.isOledMode,
                dailyStreak = AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER),
                hapticStrength = appSettings.hapticStrength
            )
        }
    )
    val uiState: StateFlow<MinesweeperUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var generationJob: Job? = null

    init {
        DailyChallengeStore.init(application)
        loadStats()
        restoreOrStartNewGame()
    }

    fun refreshSettingsAndStreak() {
        AppSettingsStore.reloadFromPrefs()
        val appSettings = AppSettingsStore.settings.value
        val streak = AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER)
        _uiState.update {
            it.copy(
                isOledMode = appSettings.isOledMode,
                isSoundEnabled = appSettings.isSoundEnabled,
                isHapticsEnabled = appSettings.isHapticsEnabled,
                isFlagHapticsEnabled = appSettings.isFlagHapticsEnabled,
                hapticStrength = appSettings.hapticStrength,
                dailyStreak = streak
            )
        }
    }

    fun refreshDailyStreak() {
        val streak = com.example.common.AppSettingsStore.refreshStreak(
            getApplication(),
            com.example.home.GameDestination.MINESWEEPER
        )
        _uiState.update { it.copy(dailyStreak = streak) }
    }

    fun reloadStatsAndStreak() {
        DailyChallengeStore.init(getApplication())
        refreshSettingsAndStreak()
        loadStats()
    }

    fun reloadAfterBackupRestore() {
        DailyChallengeStore.init(getApplication())
        generationJob?.cancel()
        generationJob = null
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(status = GameStatus.READY) }
        refreshSettingsAndStreak()
        loadStats()
        restoreOrStartNewGame()
    }

    private fun loadStats() {
        val statsMap = DifficultyType.values().associateWith { statsRepository.getStats(it) }
        _uiState.update { it.copy(stats = statsMap) }
    }

    private fun restoreOrStartNewGame() {
        val saved = statsRepository.loadInProgressGame()
        if (saved != null) {
            val totalCells = saved.difficulty.rows * saved.difficulty.cols
            val totalSafeCells = totalCells - saved.difficulty.mines
            val revealedCount = saved.board.sumOf { rowCells ->
                rowCells.count { it.isRevealed && !it.isMine }
            }
            val anyExploded = saved.board.any { rowCells -> rowCells.any { it.isExploded } }
            val hasProgress = revealedCount > 0 || saved.timerSeconds > 0
            if (!anyExploded && revealedCount in 1 until totalSafeCells && hasProgress) {
                statsRepository.saveLastDifficulty(saved.difficulty)
                timerJob?.cancel()
                timerJob = null
                val flagsCount = saved.board.sumOf { rowCells -> rowCells.count { it.isFlagged } }
                val remaining = saved.difficulty.mines - flagsCount
                _uiState.update {
                    it.copy(
                        difficulty = saved.difficulty,
                        status = GameStatus.RUNNING,
                        interactionMode = saved.interactionMode,
                        timerSeconds = saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS),
                        remainingMines = remaining,
                        board = saved.board,
                        isExpertRotated = saved.isExpertRotated,
                        isPaused = false,
                        isNewBestTime = false,
                        lastWonTime = null,
                        isDailyChallenge = saved.isDailyChallenge,
                        dailyChallengeDate = if (saved.isDailyChallenge) {
                            saved.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
                        } else {
                            null
                        }
                    )
                }
                return
            }
        }

        val lastDifficulty = statsRepository.getLastDifficulty()
        val startDaily = AppSettingsStore.settings.value.preferDailyChallengeDeals &&
            !DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, lastDifficulty.type.name)
        startNewGame(lastDifficulty, isDailyChallenge = startDaily)
    }

    fun syncDailyChallengePreference(preferDaily: Boolean) {
        val state = _uiState.value
        val hasAnyFlags = state.board.any { row -> row.any { it.isFlagged } }
        if (state.status != GameStatus.READY || hasAnyFlags) return
        val desiredDaily = preferDaily &&
            !DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, state.difficulty.type.name)
        if (state.isDailyChallenge != desiredDaily) {
            startNewGame(difficulty = state.difficulty, isDailyChallenge = desiredDaily)
        }
    }

    fun onScreenResumed() {
        val state = _uiState.value
        if (state.status == GameStatus.READY &&
            state.isDailyChallenge &&
            state.dailyChallengeDate != DailyChallengeSeeds.currentDailyDateKey()
        ) {
            val shouldBeDaily = !DailyChallengeStore.isCompletedToday(
                GameDestination.MINESWEEPER,
                state.difficulty.type.name
            )
            startNewGame(difficulty = state.difficulty, isDailyChallenge = shouldBeDaily)
            return
        }
        if (state.status == GameStatus.RUNNING && !state.isPaused && timerJob?.isActive != true) {
            startTimer()
        }
    }

    fun onScreenPaused() {
        generationJob?.cancel()
        generationJob = null
        timerJob?.cancel()
        persistCurrentBoardState()
    }

    private fun persistCurrentBoardState() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING) return
        statsRepository.saveInProgressGame(
            MinesweeperSavedGame(
                difficulty = state.difficulty,
                board = state.board,
                timerSeconds = state.timerSeconds,
                interactionMode = state.interactionMode,
                isExpertRotated = state.isExpertRotated,
                isDailyChallenge = state.isDailyChallenge,
                dailyChallengeDate = state.dailyChallengeDate
            )
        )
    }

    fun startNewGame(
        difficulty: Difficulty = _uiState.value.difficulty,
        isDailyChallenge: Boolean = false
    ) {
        val currentState = _uiState.value
        if (currentState.status == GameStatus.RUNNING) {
            statsRepository.recordGameFinished(
                type = currentState.difficulty.type,
                won = false,
                timeSeconds = currentState.timerSeconds
            )
            loadStats()
        }
        statsRepository.saveLastDifficulty(difficulty)
        generationJob?.cancel()
        generationJob = null
        timerJob?.cancel()
        timerJob = null
        statsRepository.clearInProgressGame()

        val emptyBoard = List(difficulty.rows) { r ->
            List(difficulty.cols) { c ->
                Cell(row = r, col = c)
            }
        }
        val effectiveDaily = isDailyChallenge &&
            !DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, difficulty.type.name)
        val dailyDate = if (effectiveDaily) DailyChallengeSeeds.currentDailyDateKey() else null

        _uiState.update {
            it.copy(
                difficulty = difficulty,
                status = GameStatus.READY,
                timerSeconds = 0,
                remainingMines = difficulty.mines,
                board = emptyBoard,
                isPaused = false,
                isNewBestTime = false,
                lastWonTime = null,
                isDailyChallenge = effectiveDaily,
                dailyChallengeDate = dailyDate
            )
        }
    }

    fun setDailyChallengeMode(daily: Boolean) {
        startNewGame(difficulty = _uiState.value.difficulty, isDailyChallenge = daily)
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.status != GameStatus.RUNNING) return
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
        if (state.status == GameStatus.RUNNING && state.isPaused) {
            _uiState.update { it.copy(isPaused = false) }
            startTimer()
        }
    }

    fun setDifficulty(
        difficulty: Difficulty,
        isDailyChallenge: Boolean = _uiState.value.isDailyChallenge
    ) {
        startNewGame(difficulty, isDailyChallenge = isDailyChallenge)
    }

    fun toggleOrientation() {
        if (generationJob?.isActive == true) return
        val currentState = _uiState.value
        val current = currentState.difficulty
        if (current.rows == current.cols) return

        val isToLandscape = current.rows > current.cols
        val newDifficulty = when (current.type) {
            DifficultyType.BEGINNER -> if (isToLandscape) Difficulty.BEGINNER_LANDSCAPE else Difficulty.BEGINNER_PORTRAIT
            DifficultyType.INTERMEDIATE -> if (isToLandscape) Difficulty.INTERMEDIATE_LANDSCAPE else Difficulty.INTERMEDIATE_PORTRAIT
            DifficultyType.EXPERT -> if (isToLandscape) Difficulty.EXPERT_LANDSCAPE else Difficulty.EXPERT_PORTRAIT
            else -> current.copy(
                rows = current.cols,
                cols = current.rows,
                description = "${current.cols}x${current.rows} • ${current.mines} Mines"
            )
        }

        val oldBoard = currentState.board
        val rotatedBoard = if (oldBoard.isNotEmpty()) {
            rotateBoard(oldBoard, isToLandscape)
        } else {
            List(newDifficulty.rows) { r ->
                List(newDifficulty.cols) { c ->
                    Cell(row = r, col = c)
                }
            }
        }

        _uiState.update {
            it.copy(
                difficulty = newDifficulty,
                board = rotatedBoard,
                isExpertRotated = !isToLandscape
            )
        }
        statsRepository.saveLastDifficulty(newDifficulty)
        persistCurrentBoardState()
    }

    private fun rotateBoard(
        oldBoard: List<List<Cell>>,
        isToLandscape: Boolean
    ): List<List<Cell>> {
        val oldRows = oldBoard.size
        if (oldRows == 0) return emptyList()
        val oldCols = oldBoard[0].size
        val newRows = oldCols
        val newCols = oldRows

        val newGrid = MutableList(newRows) { MutableList<Cell?>(newCols) { null } }

        for (r in 0 until oldRows) {
            for (c in 0 until oldCols) {
                val cell = oldBoard[r][c]
                val newR: Int
                val newC: Int
                if (isToLandscape) {
                    newR = c
                    newC = oldRows - 1 - r
                } else {
                    newR = oldCols - 1 - c
                    newC = r
                }
                newGrid[newR][newC] = cell.copy(row = newR, col = newC)
            }
        }

        return newGrid.map { row -> row.filterNotNull() }
    }

    fun setBoardOrientation(toLandscape: Boolean) {
        val current = _uiState.value.difficulty
        if (current.rows == current.cols) return
        val currentlyLandscape = current.rows < current.cols
        if (currentlyLandscape == toLandscape) return
        toggleOrientation()
    }

    fun setInteractionMode(mode: InteractionMode) {
        _uiState.update { it.copy(interactionMode = mode) }
        persistCurrentBoardState()
    }

    fun toggleInteractionMode() {
        _uiState.update {
            val nextMode = if (it.interactionMode == InteractionMode.DIG) InteractionMode.FLAG else InteractionMode.DIG
            it.copy(interactionMode = nextMode)
        }
        persistCurrentBoardState()
    }

    fun setFlagHapticsEnabled(enabled: Boolean) {
        com.example.common.AppSettingsStore.setFlagHapticsEnabled(getApplication(), enabled)
        _uiState.update { it.copy(isFlagHapticsEnabled = enabled) }
    }

    fun showStatsDialog(show: Boolean) {
        if (show) loadStats()
        _uiState.update { it.copy(showStatsDialog = show) }
    }

    fun showSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun showDailyStreakDialog(show: Boolean) {
        _uiState.update { it.copy(showDailyStreakDialog = show) }
    }

    fun resetStats(type: DifficultyType) {
        statsRepository.resetStats(type)
        loadStats()
    }

    fun onCellPrimaryAction(row: Int, col: Int) {
        if (generationJob?.isActive == true) return
        val currentState = _uiState.value
        if (currentState.isPaused || currentState.status == GameStatus.WON || currentState.status == GameStatus.LOST) return

        val cell = currentState.board.getOrNull(row)?.getOrNull(col) ?: return
        if (cell.isRevealed) {
            if (cell.adjacentMines > 0) {
                onCellChord(row, col)
            }
            return
        }

        when (currentState.interactionMode) {
            InteractionMode.DIG -> revealCell(row, col)
            InteractionMode.FLAG -> toggleFlag(row, col)
        }
    }

    fun onCellSecondaryAction(row: Int, col: Int) {
        if (generationJob?.isActive == true) return
        val currentState = _uiState.value
        if (currentState.isPaused || currentState.status == GameStatus.WON || currentState.status == GameStatus.LOST) return

        val cell = currentState.board.getOrNull(row)?.getOrNull(col) ?: return
        if (cell.isRevealed) {
            if (cell.adjacentMines > 0) {
                onCellChord(row, col)
            }
            return
        }

        when (currentState.interactionMode) {
            InteractionMode.DIG -> toggleFlag(row, col)
            InteractionMode.FLAG -> revealCell(row, col)
        }
    }

    fun onCellChord(row: Int, col: Int) {
        val currentState = _uiState.value
        if (currentState.isPaused || currentState.status != GameStatus.RUNNING) return
        val board = currentState.board
        val cell = board.getOrNull(row)?.getOrNull(col) ?: return

        if (!cell.isRevealed || cell.adjacentMines == 0) return

        val neighbors = getNeighbors(row, col, board)
        val flaggedNeighbors = neighbors.count { it.isFlagged }

        if (flaggedNeighbors >= cell.adjacentMines) {
            val unrevealedUnflagged = neighbors.filter { !it.isRevealed && !it.isFlagged }
            if (unrevealedUnflagged.isEmpty()) return

            var currentBoard = board
            var hitMine = false
            var trippedCell: Cell? = null

            for (neighbor in unrevealedUnflagged) {
                if (neighbor.isMine) {
                    hitMine = true
                    trippedCell = neighbor
                    break
                }
            }

            if (hitMine && trippedCell != null) {
                handleGameOver(trippedCell.row, trippedCell.col)
            } else {
                if (currentState.isSoundEnabled) soundManager.playChord()
                if (currentState.isHapticsEnabled) hapticManager.performRevealHaptic()
                for (neighbor in unrevealedUnflagged) {
                    currentBoard = cascadeReveal(neighbor.row, neighbor.col, currentBoard)
                }
                updateBoardAndCheckWin(currentBoard)
            }
        }
    }

    private fun revealCell(row: Int, col: Int) {
        val currentState = _uiState.value
        val board = currentState.board
        val targetCell = board.getOrNull(row)?.getOrNull(col) ?: return

        if (targetCell.isRevealed || targetCell.isFlagged) return

        if (currentState.status == GameStatus.READY) {
            if (generationJob?.isActive == true) return
            val difficulty = currentState.difficulty
            val isDailyChallenge = currentState.isDailyChallenge
            val dailyDate = currentState.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey()
            val snapshotBoard = board
            generationJob = viewModelScope.launch {
                val generatedBoard = withContext(Dispatchers.Default) {
                    val boardRandom = if (isDailyChallenge) {
                        Random(
                            DailyChallengeSeeds.seedFor(
                                dateKey = dailyDate,
                                game = GameDestination.MINESWEEPER,
                                variantKey = "${difficulty.type.name}_${row}_${col}_${difficulty.rows}x${difficulty.cols}"
                            )
                        )
                    } else {
                        Random.Default
                    }
                    GuessFreeBoardGenerator.generate(
                        safeRow = row,
                        safeCol = col,
                        difficulty = difficulty,
                        existingBoard = snapshotBoard,
                        random = boardRandom
                    )
                }
                val latest = _uiState.value
                if (!isActive ||
                    latest.status != GameStatus.READY ||
                    latest.difficulty != difficulty ||
                    latest.isDailyChallenge != isDailyChallenge
                ) {
                    return@launch
                }
                _uiState.update { it.copy(status = GameStatus.RUNNING, board = generatedBoard) }
                startTimer()
                finishRevealCell(row, col, generatedBoard)
            }
            return
        }

        finishRevealCell(row, col, board)
    }

    private fun finishRevealCell(row: Int, col: Int, board: List<List<Cell>>) {
        val currentState = _uiState.value
        val clickedCell = board.getOrNull(row)?.getOrNull(col) ?: return
        if (clickedCell.isMine) {
            handleGameOver(row, col)
            return
        }

        if (currentState.isSoundEnabled) soundManager.playClick()
        if (currentState.isHapticsEnabled) hapticManager.performRevealHaptic()

        val newBoard = cascadeReveal(row, col, board)
        updateBoardAndCheckWin(newBoard)
    }

    private fun toggleFlag(row: Int, col: Int) {
        val currentState = _uiState.value
        val board = currentState.board
        val targetCell = board.getOrNull(row)?.getOrNull(col) ?: return

        if (targetCell.isRevealed) return

        val newFlagged = !targetCell.isFlagged
        if (currentState.isSoundEnabled) soundManager.playFlag()
        if (currentState.isHapticsEnabled && currentState.isFlagHapticsEnabled) {
            hapticManager.performFlagHaptic(currentState.hapticStrength)
        }

        val newBoard = board.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, cell ->
                if (r == row && c == col) cell.copy(isFlagged = newFlagged) else cell
            }
        }

        val flagsCount = newBoard.sumOf { rowCells -> rowCells.count { it.isFlagged } }
        val remaining = currentState.difficulty.mines - flagsCount

        _uiState.update {
            it.copy(board = newBoard, remainingMines = remaining)
        }
        persistCurrentBoardState()
    }

    private fun cascadeReveal(startRow: Int, startCol: Int, currentBoard: List<List<Cell>>): List<List<Cell>> {
        val mutableBoard = currentBoard.map { it.toMutableList() }.toMutableList()
        val rows = mutableBoard.size
        val cols = mutableBoard[0].size
        val queue = ArrayDeque<Pair<Int, Int>>()

        val start = mutableBoard[startRow][startCol]
        if (start.isRevealed || start.isFlagged) return currentBoard

        mutableBoard[startRow][startCol] = start.copy(isRevealed = true)
        if (start.adjacentMines == 0) {
            queue.add(startRow to startCol)
        }

        val directions = listOf(
            -1 to -1, -1 to 0, -1 to 1,
            0 to -1,          0 to 1,
            1 to -1,  1 to 0,  1 to 1
        )

        while (queue.isNotEmpty()) {
            val (currRow, currCol) = queue.removeFirst()

            for ((dr, dc) in directions) {
                val nr = currRow + dr
                val nc = currCol + dc

                if (nr in 0 until rows && nc in 0 until cols) {
                    val neighbor = mutableBoard[nr][nc]
                    if (!neighbor.isRevealed && !neighbor.isFlagged && !neighbor.isMine) {
                        mutableBoard[nr][nc] = neighbor.copy(isRevealed = true)
                        if (neighbor.adjacentMines == 0) {
                            queue.add(nr to nc)
                        }
                    }
                }
            }
        }

        return mutableBoard.map { it.toList() }
    }

    private fun updateBoardAndCheckWin(board: List<List<Cell>>) {
        val difficulty = _uiState.value.difficulty
        val totalCells = difficulty.rows * difficulty.cols
        val totalSafeCells = totalCells - difficulty.mines

        val revealedCount = board.sumOf { rowCells -> rowCells.count { it.isRevealed && !it.isMine } }

        if (revealedCount >= totalSafeCells) {
            timerJob?.cancel()
            statsRepository.clearInProgressGame()
            val time = _uiState.value.timerSeconds

            if (_uiState.value.isSoundEnabled) {
                soundManager.playVictory(viewModelScope)
            }

            val winBoard = board.map { rowList ->
                rowList.map { cell ->
                    if (cell.isMine) cell.copy(isFlagged = true) else cell
                }
            }

            val previousBest = _uiState.value.stats[difficulty.type]?.bestTimeSeconds
            val updatedStats = statsRepository.recordGameFinished(
                type = difficulty.type,
                won = true,
                timeSeconds = time
            )

            val isNewBest = updatedStats.bestTimeSeconds == time && (previousBest == null || time < previousBest)
            val isFirstWinToday = AppSettingsStore.recordDailyWin(
                getApplication(),
                GameDestination.MINESWEEPER
            )
            val streak = AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER)
            if (_uiState.value.isDailyChallenge) {
                DailyChallengeStore.recordCompletion(
                    context = getApplication(),
                    game = GameDestination.MINESWEEPER,
                    variantKey = difficulty.type.name,
                    dateKey = _uiState.value.dailyChallengeDate ?: DailyChallengeSeeds.currentDailyDateKey(),
                    timeSeconds = time
                )
            }

            _uiState.update {
                it.copy(
                    board = winBoard,
                    status = GameStatus.WON,
                    remainingMines = 0,
                    isPaused = false,
                    lastWonTime = time,
                    isNewBestTime = isNewBest,
                    previousBestTimeSeconds = if (isNewBest) previousBest else null,
                    dailyStreak = streak,
                    showDailyStreakDialog = isFirstWinToday
                )
            }
            loadStats()
        } else {
            val flagsCount = board.sumOf { rowCells -> rowCells.count { it.isFlagged } }
            val remaining = difficulty.mines - flagsCount
            _uiState.update {
                it.copy(
                    board = board,
                    remainingMines = remaining
                )
            }
            persistCurrentBoardState()
        }
    }

    private fun handleGameOver(explodedRow: Int, explodedCol: Int) {
        timerJob?.cancel()
        statsRepository.clearInProgressGame()
        val currentState = _uiState.value

        if (currentState.isSoundEnabled) soundManager.playExplosion()
        if (currentState.isHapticsEnabled) hapticManager.performExplosionHaptic()

        statsRepository.recordGameFinished(
            type = currentState.difficulty.type,
            won = false,
            timeSeconds = currentState.timerSeconds
        )
        loadStats()

        val revealedBoard = currentState.board.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, cell ->
                when {
                    r == explodedRow && c == explodedCol -> cell.copy(isRevealed = true, isExploded = true)
                    cell.isMine && !cell.isFlagged -> cell.copy(isRevealed = true)
                    !cell.isMine && cell.isFlagged -> cell.copy(isFalseFlag = true)
                    else -> cell
                }
            }
        }

        _uiState.update {
            it.copy(
                board = revealedBoard,
                status = GameStatus.LOST,
                isPaused = false
            )
        }
    }

    private fun getNeighbors(row: Int, col: Int, board: List<List<Cell>>): List<Cell> {
        val rows = board.size
        val cols = board[0].size
        val result = mutableListOf<Cell>()

        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until rows && nc in 0 until cols) {
                    result.add(board[nr][nc])
                }
            }
        }
        return result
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
        soundManager.release()
        generationJob?.cancel()
        timerJob?.cancel()
    }
}
