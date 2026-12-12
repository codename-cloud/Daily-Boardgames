package com.example

import com.example.nonogram.NonogramCellState
import com.example.nonogram.NonogramDifficulty
import com.example.nonogram.NonogramEngine
import com.example.nonogram.NonogramGenerator
import com.example.nonogram.NonogramStrokeAction
import com.example.nonogram.NonogramTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NonogramGameTest {

    @Test
    fun testComputeLineCluesHandlesEmptyFullAndMultipleRuns() {
        assertEquals(listOf(0), NonogramEngine.computeLineClues(listOf(false, false, false, false, false)))
        assertEquals(listOf(5), NonogramEngine.computeLineClues(listOf(true, true, true, true, true)))
        assertEquals(listOf(2, 1), NonogramEngine.computeLineClues(listOf(true, true, false, false, true)))
        assertEquals(listOf(1, 1, 1), NonogramEngine.computeLineClues(listOf(true, false, true, false, true)))
    }

    @Test
    fun testAllCuratedPuzzlesAreUniquelySolvableByLineLogic() {
        val curated = NonogramGenerator.allCuratedPuzzles()
        assertTrue(curated.isNotEmpty())
        val failures = mutableListOf<String>()
        for ((difficulty, puzzle) in curated) {
            assertEquals("Grid size mismatch for ${puzzle.id}", difficulty.gridSize, puzzle.size)
            assertEquals(puzzle.size, puzzle.solution.size)
            assertTrue(puzzle.solution.all { it.size == puzzle.size })
            val solvable = NonogramEngine.isUniquelySolvableByLogic(puzzle.rowClues, puzzle.colClues)
            if (!solvable) {
                failures.add("${puzzle.id} (${puzzle.title})")
            }
        }
        assertTrue("Non-line-solvable curated puzzles: $failures", failures.isEmpty())
    }

    @Test
    fun testProceduralGeneratorProducesValidUniquelySolvablePuzzles() {
        val seeded = Random(42)
        for (diff in NonogramDifficulty.entries) {
            val puzzle = NonogramGenerator.generateProceduralSolvablePuzzle(diff, seeded)
            assertTrue("Expected procedural puzzle for $diff", puzzle != null)
            puzzle!!
            assertEquals(diff.gridSize, puzzle.size)
            assertTrue(NonogramEngine.isUniquelySolvableByLogic(puzzle.rowClues, puzzle.colClues))
        }
    }

    @Test
    fun testCuratedPoolHasExpandedUniqueIdsAndRespectsExclusions() {
        val all = NonogramGenerator.allCuratedPuzzles()
        val ids = all.map { it.second.id }
        assertEquals("Curated puzzle IDs must be unique", ids.size, ids.toSet().size)

        assertTrue(NonogramGenerator.curatedIdsFor(NonogramDifficulty.EASY).size >= 30)
        assertTrue(NonogramGenerator.curatedIdsFor(NonogramDifficulty.MEDIUM).size >= 26)
        assertTrue(NonogramGenerator.curatedIdsFor(NonogramDifficulty.HARD).size >= 20)

        for (diff in NonogramDifficulty.entries) {
            val poolIds = NonogramGenerator.curatedIdsFor(diff)
            val targetId = poolIds.first()
            val excludedAllButOne = poolIds - targetId
            // Use a seeded Random whose first draw (< 80) selects from the curated pool
            val curatedHitRandom = object : Random() {
                override fun nextBits(bitCount: Int): Int = 0
                override fun nextInt(until: Int): Int = 0
            }
            val picked = NonogramGenerator.generatePuzzle(
                difficulty = diff,
                excludePuzzleId = null,
                excludePuzzleIds = excludedAllButOne,
                random = curatedHitRandom
            )
            assertEquals(targetId, picked.id)
        }
    }

    @Test
    fun testWinDetectionIgnoresCrossesAndEmptyNonSolutionCells() {
        val solution = listOf(
            listOf(true, false, true),
            listOf(false, true, false),
            listOf(true, false, true)
        )
        val gridWithEmpty = listOf(
            listOf(NonogramCellState.FILLED, NonogramCellState.EMPTY, NonogramCellState.FILLED),
            listOf(NonogramCellState.EMPTY, NonogramCellState.FILLED, NonogramCellState.CROSSED),
            listOf(NonogramCellState.FILLED, NonogramCellState.EMPTY, NonogramCellState.FILLED)
        )
        assertTrue(NonogramEngine.isPuzzleSolved(solution, gridWithEmpty))

        val gridWithWrongFill = listOf(
            listOf(NonogramCellState.FILLED, NonogramCellState.FILLED, NonogramCellState.FILLED),
            listOf(NonogramCellState.EMPTY, NonogramCellState.FILLED, NonogramCellState.CROSSED),
            listOf(NonogramCellState.FILLED, NonogramCellState.EMPTY, NonogramCellState.FILLED)
        )
        assertFalse(NonogramEngine.isPuzzleSolved(solution, gridWithWrongFill))
    }

    @Test
    fun testSatisfiedCluesMarksCompletedAndEdgeSealedRuns() {
        // Complete line marks all clues satisfied
        val completeTokens = NonogramEngine.computeSatisfiedClues(
            clues = listOf(2, 1),
            playerLine = listOf(
                NonogramCellState.FILLED,
                NonogramCellState.FILLED,
                NonogramCellState.EMPTY,
                NonogramCellState.EMPTY,
                NonogramCellState.FILLED
            )
        )
        assertTrue(completeTokens.all { it.isSatisfied })

        // Sealed prefix clue [2] before CROSSED is satisfied while second clue [1] isn't placed yet
        val partialTokens = NonogramEngine.computeSatisfiedClues(
            clues = listOf(2, 1),
            playerLine = listOf(
                NonogramCellState.FILLED,
                NonogramCellState.FILLED,
                NonogramCellState.CROSSED,
                NonogramCellState.EMPTY,
                NonogramCellState.EMPTY
            )
        )
        assertTrue(partialTokens[0].isSatisfied)
        assertFalse(partialTokens[1].isSatisfied)

        // Zero clue requires crossing all cells
        val zeroNotCrossed = NonogramEngine.computeSatisfiedClues(
            clues = listOf(0),
            playerLine = listOf(NonogramCellState.EMPTY, NonogramCellState.CROSSED)
        )
        assertFalse(zeroNotCrossed[0].isSatisfied)

        val zeroCrossed = NonogramEngine.computeSatisfiedClues(
            clues = listOf(0),
            playerLine = listOf(NonogramCellState.CROSSED, NonogramCellState.CROSSED)
        )
        assertTrue(zeroCrossed[0].isSatisfied)
    }

    @Test
    fun testAutoCrossCompletedLinesFillsRemainingEmptyCells() {
        val solution = listOf(
            listOf(true, true, false),
            listOf(true, false, true),
            listOf(false, false, false)
        )
        val grid = listOf(
            listOf(NonogramCellState.FILLED, NonogramCellState.FILLED, NonogramCellState.EMPTY),
            listOf(NonogramCellState.EMPTY, NonogramCellState.EMPTY, NonogramCellState.EMPTY),
            listOf(NonogramCellState.EMPTY, NonogramCellState.EMPTY, NonogramCellState.EMPTY)
        )
        val updated = NonogramEngine.autoCrossCompletedLines(solution, grid)
        // Row 0 and Row 2 (empty row) should be auto-crossed, while Row 1 remains untouched
        assertEquals(NonogramCellState.CROSSED, updated[0][2])
        assertEquals(NonogramCellState.EMPTY, updated[1][0])
        assertEquals(NonogramCellState.EMPTY, updated[1][2])
        assertEquals(NonogramCellState.CROSSED, updated[2][0])
    }

    @Test
    fun testFillAndCrossToolsSymmetricallyToggleOffMarks() {
        // Fill tool on a FILLED square removes the fill even with Check Mistakes enabled
        val fillToggleAction = NonogramEngine.resolveStrokeAction(
            tool = NonogramTool.FILL,
            startCell = NonogramCellState.FILLED
        )
        assertEquals(NonogramStrokeAction.CLEAR_FILL, fillToggleAction)
        val clearedFill = NonogramEngine.resolveStrokeCellOutcome(
            action = fillToggleAction!!,
            currentCell = NonogramCellState.FILLED,
            isSolutionCell = true,
            checkMistakes = true
        )
        assertEquals(NonogramCellState.EMPTY, clearedFill?.targetCell)
        assertFalse(clearedFill?.isMistake ?: true)

        // Clearing a fill drag ignores neighboring CROSSED cells
        val ignoredCross = NonogramEngine.resolveStrokeCellOutcome(
            action = fillToggleAction,
            currentCell = NonogramCellState.CROSSED,
            isSolutionCell = false,
            checkMistakes = true
        )
        assertEquals(null, ignoredCross)

        // Cross tool on a CROSSED square removes the cross identically
        val crossToggleAction = NonogramEngine.resolveStrokeAction(
            tool = NonogramTool.CROSS,
            startCell = NonogramCellState.CROSSED
        )
        assertEquals(NonogramStrokeAction.CLEAR_CROSS, crossToggleAction)
        val clearedCross = NonogramEngine.resolveStrokeCellOutcome(
            action = crossToggleAction!!,
            currentCell = NonogramCellState.CROSSED,
            isSolutionCell = false,
            checkMistakes = true
        )
        assertEquals(NonogramCellState.EMPTY, clearedCross?.targetCell)
        assertFalse(clearedCross?.isMistake ?: true)
    }
}
