package com.example.minesweeper.logic

import com.example.minesweeper.model.Cell
import com.example.minesweeper.model.Difficulty
import kotlin.random.Random

object GuessFreeBoardGenerator {

    /**
     * Generates a Minesweeper board using pure logical deduction. When the search budget is
     * exhausted on dense boards, falls back to the highest-progress candidate discovered.
     */
    fun generate(
        safeRow: Int,
        safeCol: Int,
        difficulty: Difficulty,
        existingBoard: List<List<Cell>>? = null,
        random: Random = Random.Default
    ): List<List<Cell>> {
        val rows = difficulty.rows
        val cols = difficulty.cols
        val totalMines = difficulty.mines

        // 3x3 area around first click must have 0 mines to give an opening cascade
        val excludedPositions = mutableSetOf<Pair<Int, Int>>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                val nr = safeRow + dr
                val nc = safeCol + dc
                if (nr in 0 until rows && nc in 0 until cols) {
                    excludedPositions.add(nr to nc)
                }
            }
        }

        val availableCandidates = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!excludedPositions.contains(r to c)) {
                    availableCandidates.add(r to c)
                }
            }
        }

        fun randomCandidateGrid(): Array<BooleanArray> {
            val grid = Array(rows) { BooleanArray(cols) }
            availableCandidates.shuffle(random)
            for (i in 0 until totalMines) {
                val (r, c) = availableCandidates[i]
                grid[r][c] = true
            }
            return grid
        }

        fun cloneGrid(src: Array<BooleanArray>): Array<BooleanArray> =
            Array(rows) { r -> src[r].clone() }

        var globalBestGrid: Array<BooleanArray>? = null
        var globalBestReport: GuessFreeSolver.SolveReport? = null

        // Phase 1: Fast random sampling (immediately succeeds for Beginner and most Intermediate boards)
        val initialRandomSamples = if (totalMines <= 40) 60 else 25
        for (attempt in 0 until initialRandomSamples) {
            val candidateMines = randomCandidateGrid()
            val report = GuessFreeSolver(rows, cols, totalMines, candidateMines)
                .solveReport(safeRow, safeCol)
            if (report.isSolved) {
                return buildBoard(candidateMines, rows, cols, existingBoard)
            }
            if (globalBestReport == null || report.revealedSafeCount > globalBestReport.revealedSafeCount) {
                globalBestGrid = candidateMines
                globalBestReport = report
            }
        }

        // Phase 2: Iterative frontier mine-swap repair until 100% logically solvable
        val maxRestartRounds = 12
        val maxSwapsPerRound = 240
        var activeGrid = cloneGrid(globalBestGrid ?: randomCandidateGrid())
        var activeReport = globalBestReport
            ?: GuessFreeSolver(rows, cols, totalMines, activeGrid).solveReport(safeRow, safeCol)

        for (round in 0 until maxRestartRounds) {
            if (round > 0) {
                // Start from a fresh random seed every alternate round, or perturb the global best
                val best = globalBestGrid
                activeGrid = if (round % 2 == 1 || best == null) {
                    randomCandidateGrid()
                } else {
                    cloneGrid(best)
                }
                activeReport = GuessFreeSolver(rows, cols, totalMines, activeGrid)
                    .solveReport(safeRow, safeCol)
                if (activeReport.isSolved) {
                    return buildBoard(activeGrid, rows, cols, existingBoard)
                }
            }

            var stagnantSwaps = 0
            for (step in 0 until maxSwapsPerRound) {
                val frontierMines = activeReport.frontierUnrevealed.filter { (r, c) -> activeGrid[r][c] }
                val frontierSafe = activeReport.frontierUnrevealed.filter { (r, c) -> !activeGrid[r][c] }
                val farMines = activeReport.nonFrontierUnrevealed.filter { (r, c) ->
                    !excludedPositions.contains(r to c) && activeGrid[r][c]
                }
                val farSafe = activeReport.nonFrontierUnrevealed.filter { (r, c) ->
                    !excludedPositions.contains(r to c) && !activeGrid[r][c]
                }

                // Prefer relocating a mine at the stuck frontier to break the ambiguity
                val mineSourcePool = when {
                    frontierMines.isNotEmpty() && (farMines.isEmpty() || random.nextInt(100) < 85) -> frontierMines
                    farMines.isNotEmpty() -> farMines
                    else -> emptyList()
                }
                val safeTargetPool = when {
                    frontierSafe.isNotEmpty() && farSafe.isNotEmpty() -> {
                        if (random.nextBoolean()) frontierSafe else farSafe
                    }
                    frontierSafe.isNotEmpty() -> frontierSafe
                    farSafe.isNotEmpty() -> farSafe
                    else -> emptyList()
                }

                if (mineSourcePool.isEmpty() || safeTargetPool.isEmpty()) break

                val (mr, mc) = mineSourcePool[random.nextInt(mineSourcePool.size)]
                val (sr, sc) = safeTargetPool[random.nextInt(safeTargetPool.size)]

                activeGrid[mr][mc] = false
                activeGrid[sr][sc] = true

                val nextReport = GuessFreeSolver(rows, cols, totalMines, activeGrid)
                    .solveReport(safeRow, safeCol)

                if (nextReport.isSolved) {
                    return buildBoard(activeGrid, rows, cols, existingBoard)
                }

                if (nextReport.revealedSafeCount > activeReport.revealedSafeCount) {
                    activeReport = nextReport
                    stagnantSwaps = 0
                    if (nextReport.revealedSafeCount > (globalBestReport?.revealedSafeCount ?: -1)) {
                        globalBestGrid = cloneGrid(activeGrid)
                        globalBestReport = nextReport
                    }
                } else if (nextReport.revealedSafeCount == activeReport.revealedSafeCount && stagnantSwaps < 25) {
                    // Allow occasional flat sideways moves to escape plateaus
                    activeReport = nextReport
                    stagnantSwaps++
                } else {
                    // Revert swap
                    activeGrid[mr][mc] = true
                    activeGrid[sr][sc] = false
                    stagnantSwaps++
                    if (stagnantSwaps >= 55) break
                }
            }
        }

        // Fallback to the highest-progress board discovered when the repair budget is exhausted.
        val fallbackReport = globalBestReport
        if (fallbackReport != null && !fallbackReport.isSolved) {
            android.util.Log.w(
                "GuessFreeBoardGenerator",
                "Search budget exhausted for ${rows}x${cols} ($totalMines mines); using best partial candidate"
            )
        }
        return buildBoard(globalBestGrid ?: randomCandidateGrid(), rows, cols, existingBoard)
    }

    private fun buildBoard(
        mineGrid: Array<BooleanArray>,
        rows: Int,
        cols: Int,
        existingBoard: List<List<Cell>>?
    ): List<List<Cell>> {
        val directions = listOf(
            -1 to -1, -1 to 0, -1 to 1,
            0 to -1,          0 to 1,
            1 to -1,  1 to 0,  1 to 1
        )

        return List(rows) { r ->
            List(cols) { c ->
                val isMine = mineGrid[r][c]
                val adjacentCount = if (isMine) 0 else {
                    directions.count { (dr, dc) ->
                        val nr = r + dr
                        val nc = c + dc
                        nr in 0 until rows && nc in 0 until cols && mineGrid[nr][nc]
                    }
                }
                val wasFlagged = existingBoard?.getOrNull(r)?.getOrNull(c)?.isFlagged ?: false
                Cell(
                    row = r,
                    col = c,
                    isMine = isMine,
                    isFlagged = wasFlagged,
                    adjacentMines = adjacentCount
                )
            }
        }
    }
}
