package com.example

import com.example.common.DailyStreak
import com.example.common.GameStatus
import com.example.common.HapticStrength
import com.example.common.resolveDailyStreakDialogCopy
import com.example.minesweeper.model.Cell
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinesweeperGameTest {

    @Test
    fun testBeginnerDifficultyConfig() {
        val beginner = Difficulty.BEGINNER
        assertEquals(DifficultyType.BEGINNER, beginner.type)
        assertEquals(16, beginner.rows)
        assertEquals(9, beginner.cols)
        assertEquals(18, beginner.mines)
    }

    @Test
    fun testIntermediateDifficultyConfig() {
        val intermediate = Difficulty.INTERMEDIATE
        assertEquals(DifficultyType.INTERMEDIATE, intermediate.type)
        assertEquals(21, intermediate.rows)
        assertEquals(12, intermediate.cols)
        assertEquals(40, intermediate.mines)
    }

    @Test
    fun testExpertDifficultyConfig() {
        val expert = Difficulty.EXPERT_PORTRAIT
        assertEquals(DifficultyType.EXPERT, expert.type)
        assertEquals(30, expert.rows)
        assertEquals(16, expert.cols)
        assertEquals(99, expert.mines)
    }

    @Test
    fun testCellDefaultState() {
        val cell = Cell(row = 0, col = 0)
        assertFalse(cell.isMine)
        assertFalse(cell.isRevealed)
        assertFalse(cell.isFlagged)
        assertEquals(0, cell.adjacentMines)
        assertTrue(cell.canInteract)
    }

    @Test
    fun testHapticStrengths() {
        val values = HapticStrength.values()
        assertEquals(3, values.size)
        assertTrue(values.contains(HapticStrength.LIGHT))
        assertTrue(values.contains(HapticStrength.MEDIUM))
        assertTrue(values.contains(HapticStrength.STRONG))
    }

    @Test
    fun testBoardOrientationVariants() {
        assertEquals(16, Difficulty.BEGINNER_PORTRAIT.rows)
        assertEquals(9, Difficulty.BEGINNER_PORTRAIT.cols)
        assertEquals(9, Difficulty.BEGINNER_LANDSCAPE.rows)
        assertEquals(16, Difficulty.BEGINNER_LANDSCAPE.cols)

        assertEquals(21, Difficulty.INTERMEDIATE_PORTRAIT.rows)
        assertEquals(12, Difficulty.INTERMEDIATE_PORTRAIT.cols)
        assertEquals(12, Difficulty.INTERMEDIATE_LANDSCAPE.rows)
        assertEquals(21, Difficulty.INTERMEDIATE_LANDSCAPE.cols)

        assertEquals(30, Difficulty.EXPERT_PORTRAIT.rows)
        assertEquals(16, Difficulty.EXPERT_PORTRAIT.cols)
        assertEquals(16, Difficulty.EXPERT_LANDSCAPE.rows)
        assertEquals(30, Difficulty.EXPERT_LANDSCAPE.cols)
    }

    @Test
    fun testDefaultOledModeState() {
        val defaultState = com.example.minesweeper.viewmodel.MinesweeperUiState()
        assertFalse(defaultState.isOledMode)
    }

    @Test
    fun testDefaultDailyStreakState() {
        val defaultState = com.example.minesweeper.viewmodel.MinesweeperUiState()
        assertEquals(0, defaultState.dailyStreak.currentStreak)
        assertEquals(0, defaultState.dailyStreak.longestStreak)
        assertFalse(defaultState.dailyStreak.isWinAwardedToday)
        assertFalse(defaultState.showDailyStreakDialog)
    }

    @Test
    fun testGuessFreeBoardGeneratorSafeStart() {
        val difficulty = Difficulty.BEGINNER
        val safeRow = 3
        val safeCol = 3
        val board = com.example.minesweeper.logic.GuessFreeBoardGenerator.generate(safeRow, safeCol, difficulty)

        assertEquals(difficulty.rows, board.size)
        assertEquals(difficulty.cols, board[0].size)

        // Count total mines
        val totalMines = board.sumOf { row -> row.count { it.isMine } }
        assertEquals(difficulty.mines, totalMines)

        // Verify 3x3 area around first click has 0 mines
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = safeRow + dr
                val c = safeCol + dc
                if (r in 0 until difficulty.rows && c in 0 until difficulty.cols) {
                    assertFalse("Cell ($r, $c) around first click must not be a mine", board[r][c].isMine)
                }
            }
        }
    }

    @Test
    fun testGuessFreeSolverKnownLayout() {
        // Simple 3x3 layout with 1 mine at (0, 0)
        val mineGrid = Array(3) { BooleanArray(3) }
        mineGrid[0][0] = true

        val solver = com.example.minesweeper.logic.GuessFreeSolver(
            rows = 3,
            cols = 3,
            totalMines = 1,
            mineGrid = mineGrid
        )
        // Starting at (2, 2) should logically deduce and solve all safe cells
        assertTrue(solver.isSolvable(2, 2))
    }

    @Test
    fun testGuessFreeSolverHandlesNonSubsetOverlap() {
        // 1x5 board: mine at col 2 and col 4? Let's test 1x4 with 2 mines at col 2 and col 3:
        // Start at (0,0) -> (0,0)=0, (0,1)=1 (unrevealed: (0,2)? no, 0 reveals (0,1)).
        // Better: 3x4 board with mines at (0,3) and (2,2) -> wait, let's test direct overlap:
        // 2x4 board: mines at (0,2), (0,3) -> start (0,0)=0 reveals (0,1)=1, (1,0)=0 reveals (1,1)=1, (1,2)=2, (1,3)=2
        // Wait, even simpler: 1x5 with mine at (0,3) and (0,4) started at (0,0).
        val mineGrid = Array(3) { BooleanArray(4) }
        mineGrid[0][3] = true
        mineGrid[2][3] = true
        val solver = com.example.minesweeper.logic.GuessFreeSolver(3, 4, 2, mineGrid)
        assertTrue(solver.isSolvable(1, 0))
    }

    @Test
    fun testGeneratedBoardsAre100PercentGuessFreeAcrossAllDifficulties() {
        val difficulties = listOf(
            Difficulty.BEGINNER,
            Difficulty.INTERMEDIATE,
            Difficulty.EXPERT_PORTRAIT,
            Difficulty.EXPERT_LANDSCAPE
        )
        val rng = kotlin.random.Random(2026)

        for (diff in difficulties) {
            val startSpots = listOf(
                0 to 0,
                diff.rows / 2 to diff.cols / 2,
                diff.rows - 1 to diff.cols - 1
            )
            val trials = if (diff.type == DifficultyType.EXPERT) 15 else 20
            for (trial in 0 until trials) {
                val (sr, sc) = startSpots[trial % startSpots.size]
                val board = com.example.minesweeper.logic.GuessFreeBoardGenerator.generate(
                    safeRow = sr,
                    safeCol = sc,
                    difficulty = diff,
                    random = rng
                )
                val mineGrid = Array(diff.rows) { r ->
                    BooleanArray(diff.cols) { c -> board[r][c].isMine }
                }
                val report = com.example.minesweeper.logic.GuessFreeSolver(
                    rows = diff.rows,
                    cols = diff.cols,
                    totalMines = diff.mines,
                    mineGrid = mineGrid
                ).solveReport(sr, sc)

                assertTrue(
                    "${diff.name} (${diff.rows}x${diff.cols}) trial $trial start ($sr,$sc) should be 100% guess-free, solved ${report.revealedSafeCount}/${report.totalSafeCells}",
                    report.isSolved
                )
            }
        }
    }

    @Test
    fun testDailyStreakDialogCopyBeforeAndAfterDailyWin() {
        val noStreak = DailyStreak(
            currentStreak = 0,
            longestStreak = 3,
            isWinAwardedToday = false
        )
        val noStreakCopy = resolveDailyStreakDialogCopy(noStreak)
        assertEquals("Start a Streak!", noStreakCopy.title)
        assertTrue(noStreakCopy.subtitle.contains("Win a board today"))

        val pendingOneDay = DailyStreak(
            currentStreak = 1,
            longestStreak = 3,
            isWinAwardedToday = false
        )
        val pendingOneDayCopy = resolveDailyStreakDialogCopy(pendingOneDay)
        assertEquals("1-Day Streak!", pendingOneDayCopy.title)
        assertEquals("You've won a board 1 day in a row! Win a board today to keep the flame alive!", pendingOneDayCopy.subtitle)

        val pendingMultiDay = DailyStreak(
            currentStreak = 5,
            longestStreak = 5,
            isWinAwardedToday = false
        )
        val pendingMultiDayCopy = resolveDailyStreakDialogCopy(pendingMultiDay)
        assertEquals("5-Day Streak!", pendingMultiDayCopy.title)
        assertEquals("You've won a board 5 days in a row! Win a board today to keep the flame alive!", pendingMultiDayCopy.subtitle)

        val completedFirstDay = DailyStreak(
            currentStreak = 1,
            longestStreak = 1,
            isWinAwardedToday = true
        )
        val completedFirstDayCopy = resolveDailyStreakDialogCopy(completedFirstDay)
        assertEquals("First Win of the Day!", completedFirstDayCopy.title)
        assertTrue(completedFirstDayCopy.subtitle.contains("completed your first board today"))

        val completedMultiDay = DailyStreak(
            currentStreak = 5,
            longestStreak = 5,
            isWinAwardedToday = true
        )
        val completedMultiDayCopy = resolveDailyStreakDialogCopy(completedMultiDay)
        assertEquals("5-Day Streak!", completedMultiDayCopy.title)
        assertTrue(completedMultiDayCopy.subtitle.contains("Come back tomorrow to keep the flame alive"))
    }

    @Test
    fun testMinesweeperSmartHelperDefaultsAndRemovedUndoSnapshot() {
        val defaults = com.example.common.AppSettings()
        assertTrue(defaults.minesweeperDimSatisfiedNumbers)
        assertTrue(defaults.minesweeperOverFlagWarning)
        assertTrue(defaults.minesweeperHighlightNeighbors)

        val msState = com.example.minesweeper.viewmodel.MinesweeperUiState()
        assertFalse(msState.isPaused)
        val propertyNames = com.example.minesweeper.viewmodel.MinesweeperUiState::class.java.declaredFields.map { it.name }
        assertFalse(propertyNames.contains("canUndo"))
        assertFalse(propertyNames.contains("undoSnapshot"))
    }

    @Test
    fun testAllTimedGamesStartUnpaused() {
        assertFalse(com.example.minesweeper.viewmodel.MinesweeperUiState().isPaused)
        assertFalse(com.example.solitaire.SolitaireUiState().isPaused)
        assertFalse(com.example.freecell.FreeCellUiState().isPaused)
        assertFalse(com.example.spider.SpiderUiState().isPaused)
        assertFalse(com.example.sudoku.SudokuUiState().isPaused)
        assertFalse(com.example.nonogram.NonogramUiState().isPaused)
        assertFalse(com.example.wordguess.WordGuessUiState().isPaused)
        assertFalse(com.example.wordconnect.WordConnectUiState().isPaused)
    }
}
