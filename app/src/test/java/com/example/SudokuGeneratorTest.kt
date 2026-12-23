package com.example

import com.example.sudoku.SudokuDifficulty
import com.example.sudoku.SudokuGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuGeneratorTest {

    @Test
    fun `generated puzzles across all difficulties have valid grids and unique solutions`() {
        val seeds = listOf(1L, 42L, 2026L)
        val expectedDigits = (1..9).toSet()

        SudokuDifficulty.entries.forEach { difficulty ->
            seeds.forEach { seed ->
                val board = SudokuGenerator.generatePuzzle(difficulty, seed = seed)
                assertEquals(9, board.size)
                board.forEach { assertEquals(9, it.size) }

                // Validate full solution grid has 1..9 in every row, column, and 3x3 box
                for (r in 0 until 9) {
                    assertEquals(expectedDigits, board[r].map { it.solution }.toSet())
                }
                for (c in 0 until 9) {
                    assertEquals(expectedDigits, (0 until 9).map { r -> board[r][c].solution }.toSet())
                }
                for (boxR in 0 until 9 step 3) {
                    for (boxC in 0 until 9 step 3) {
                        val boxValues = buildSet {
                            for (dr in 0 until 3) {
                                for (dc in 0 until 3) {
                                    add(board[boxR + dr][boxC + dc].solution)
                                }
                            }
                        }
                        assertEquals(expectedDigits, boxValues)
                    }
                }

                // Verify given consistency and clue bounds
                var clues = 0
                val puzzleGrid = Array(9) { r ->
                    IntArray(9) { c ->
                        val cell = board[r][c]
                        assertEquals(cell.value != 0, cell.isGiven)
                        if (cell.isGiven) {
                            assertEquals(cell.solution, cell.value)
                            clues++
                        }
                        cell.value
                    }
                }
                assertTrue(
                    "Expected at least ${difficulty.cluesToKeep} clues for $difficulty seed=$seed, got $clues",
                    clues >= difficulty.cluesToKeep
                )
                assertTrue(
                    "Expected carved clues (< 81) for $difficulty seed=$seed, got $clues",
                    clues < 81
                )

                // Guarantee strict uniqueness (exactly 1 valid solution)
                assertEquals(
                    "Expected unique solution for $difficulty seed=$seed",
                    1,
                    SudokuGenerator.countSolutions(puzzleGrid, limit = 2)
                )
            }
        }
    }

    @Test
    fun `same seed produces identical puzzle deterministically`() {
        val first = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = 1337L)
        val second = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = 1337L)
        assertEquals(first, second)
    }

    @Test
    fun `hasConflict detects row column and box duplicates and ignores self or zero`() {
        val board = SudokuGenerator.generatePuzzle(SudokuDifficulty.EASY, seed = 99L)
        val target = board[0][0]
        val rowPeer = board[0][1]
        val colPeer = board[1][0]
        val boxPeer = board[1][1]

        // Zero and self never conflict
        assertFalse(SudokuGenerator.hasConflict(board, 0, 0, 0))
        val givenFilled = board.map { row ->
            row.map { cell -> cell.copy(value = cell.solution) }
        }
        assertFalse(SudokuGenerator.hasConflict(givenFilled, 0, 0, givenFilled[0][0].value))

        // Row, column, and 3x3 box conflicts
        assertTrue(SudokuGenerator.hasConflict(givenFilled, 0, 0, givenFilled[rowPeer.row][rowPeer.col].value))
        assertTrue(SudokuGenerator.hasConflict(givenFilled, 0, 0, givenFilled[colPeer.row][colPeer.col].value))
        assertTrue(SudokuGenerator.hasConflict(givenFilled, 0, 0, givenFilled[boxPeer.row][boxPeer.col].value))
        assertEquals(0, target.row)
    }
}
