package com.example

import com.example.cards.PlayingCard
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.freecell.FreeCellEngine
import com.example.freecell.FreeCellGameState
import com.example.freecell.FreeCellSelection
import com.example.freecell.FreeCellSolver
import com.example.solitaire.SolitaireDrawMode
import com.example.solitaire.SolitaireEngine
import com.example.solitaire.SolitaireGameState
import com.example.solitaire.SolitaireSolver
import com.example.spider.SpiderCard
import com.example.spider.SpiderEngine
import com.example.spider.SpiderGameState
import com.example.spider.SpiderSuitMode
import com.example.sudoku.SudokuCell
import com.example.sudoku.SudokuDifficulty
import com.example.sudoku.SudokuGenerator
import com.example.sudoku.detectNewlyCompletedUnits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardgamesEngineTest {

    @Test
    fun testSolitaireInitialDeal() {
        val deal = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_1, seed = 42L)
        assertEquals(24, deal.stock.size)
        assertTrue(deal.waste.isEmpty())
        assertEquals(7, deal.tableau.size)
        for (col in 0 until 7) {
            assertEquals(col + 1, deal.tableau[col].size)
            assertTrue(deal.tableau[col].last().isFaceUp)
            for (i in 0 until col) {
                assertFalse(deal.tableau[col][i].isFaceUp)
            }
        }
    }

    @Test
    fun testSolitaireDraw3AndRecycle() {
        var state = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_3, seed = 7L)
        state = SolitaireEngine.drawFromStock(state)!!
        assertEquals(21, state.stock.size)
        assertEquals(3, state.waste.size)
        assertTrue(state.waste.all { it.isFaceUp })

        // Draw remaining 7 times (21 cards)
        repeat(7) {
            state = SolitaireEngine.drawFromStock(state)!!
        }
        assertEquals(0, state.stock.size)
        assertEquals(24, state.waste.size)

        // Next draw recycles waste back to stock
        state = SolitaireEngine.drawFromStock(state)!!
        assertEquals(24, state.stock.size)
        assertEquals(0, state.waste.size)
    }

    @Test
    fun testSolitaireAutoCompleteDetection() {
        val tableau = List(7) { col ->
            if (col == 0) listOf(PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = true))
            else emptyList()
        }
        val state = SolitaireGameState(tableau = tableau)
        assertTrue(SolitaireEngine.canAutoComplete(state))
        val stepped = SolitaireEngine.stepAutoComplete(state)
        assertNotNull(stepped)
        assertEquals(1, stepped!!.foundations[0].size)

        // Face-down tableau card prevents auto-complete even in Draw 1
        val hiddenState = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_1,
            tableau = List(7) { col ->
                if (col == 0) listOf(PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = false))
                else emptyList()
            }
        )
        assertFalse(SolitaireEngine.canAutoComplete(hiddenState))

        // Draw 1 allows auto-complete as soon as all tableau cards are face-up, even with stock & waste cards
        val draw1WithStockAndWaste = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_1,
            stock = listOf(PlayingCard(Suit.HEARTS, Rank.ACE, isFaceUp = false)),
            waste = listOf(
                PlayingCard(Suit.HEARTS, Rank.TWO, isFaceUp = true),
                PlayingCard(Suit.SPADES, Rank.THREE, isFaceUp = true)
            ),
            tableau = List(7) { col ->
                when (col) {
                    0 -> listOf(
                        PlayingCard(Suit.SPADES, Rank.TWO, isFaceUp = true),
                        PlayingCard(Suit.SPADES, Rank.ACE, isFaceUp = true)
                    )
                    else -> emptyList()
                }
            }
        )
        assertTrue(SolitaireEngine.canAutoComplete(draw1WithStockAndWaste))

        // Draw 3 still requires stock/waste to be cleared down
        assertFalse(
            SolitaireEngine.canAutoComplete(
                draw1WithStockAndWaste.copy(drawMode = SolitaireDrawMode.DRAW_3)
            )
        )

        // Stepping auto-complete should clear all cards to foundations without penalizing score
        var current = draw1WithStockAndWaste
        var safety = 0
        while (safety++ < 30 && current.foundationCardCount < 5) {
            val next = SolitaireEngine.stepAutoComplete(current)
            assertNotNull("Expected auto-complete step at iteration $safety", next)
            current = next!!
        }
        assertEquals(5, current.foundationCardCount)
        assertTrue(current.stock.isEmpty())
        assertTrue(current.waste.isEmpty())
        assertTrue(current.tableau.all { it.isEmpty() })
    }

    @Test
    fun testFreeCellInitialDealAndSupermoveCapacity() {
        val deal = FreeCellEngine.newDeal(dealNumber = 123)
        assertEquals(4, deal.freeCells.size)
        assertTrue(deal.freeCells.all { it == null })
        assertEquals(8, deal.tableau.size)
        assertEquals(52, deal.tableau.sumOf { it.size })
        // 4 empty free cells, 0 empty tableau cols => (1 + 4) * 2^0 = 5
        assertEquals(5, FreeCellEngine.maxMovableCards(deal, targetIsEmptyTableau = false))
    }

    @Test
    fun testFreeCellOrderedRunAndMove() {
        val state = FreeCellGameState(
            tableau = listOf(
                listOf(
                    PlayingCard(Suit.SPADES, Rank.SIX),
                    PlayingCard(Suit.HEARTS, Rank.FIVE)
                ),
                listOf(PlayingCard(Suit.DIAMONDS, Rank.SEVEN)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertTrue(FreeCellEngine.isOrderedRun(state.tableau[0], 0))
        val moved = FreeCellEngine.moveTableauToTableau(state, sourceCol = 0, cardIndex = 0, targetCol = 1)
        assertNotNull(moved)
        assertTrue(moved!!.tableau[0].isEmpty())
        assertEquals(3, moved.tableau[1].size)

        // Invalid same-color move rejected
        val invalid = FreeCellEngine.moveTableauToTableau(state, sourceCol = 1, cardIndex = 0, targetCol = 0)
        assertNull(invalid)
    }

    @Test
    fun testSudokuGeneratorProducesUniqueValidPuzzles() {
        for (diff in SudokuDifficulty.entries) {
            val board = SudokuGenerator.generatePuzzle(diff, seed = 99L)
            assertEquals(9, board.size)
            assertTrue(board.all { it.size == 9 })

            val rawGrid = Array(9) { r -> IntArray(9) { c -> board[r][c].value } }
            assertEquals(1, SudokuGenerator.countSolutions(rawGrid, limit = 2))

            // Verify solution itself has no row/col/box duplicates
            for (r in 0 until 9) {
                val rowVals = board[r].map { it.solution }.toSet()
                assertEquals(9, rowVals.size)
            }
            for (c in 0 until 9) {
                val colVals = (0 until 9).map { r -> board[r][c].solution }.toSet()
                assertEquals(9, colVals.size)
            }
        }
    }

    @Test
    fun testAllGeneratedSolitaireDealsAreWinnable() {
        val startMs = System.currentTimeMillis()
        for (seed in 1L..25L) {
            val draw1 = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_1, seed = seed)
            assertEquals(52, draw1.stock.size + draw1.tableau.sumOf { it.size })
            assertTrue("Draw-1 deal for seed $seed should be winnable", SolitaireSolver.isWinnable(draw1))

            val draw3 = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_3, seed = seed)
            assertEquals(52, draw3.stock.size + draw3.tableau.sumOf { it.size })
            assertTrue("Draw-3 deal for seed $seed should be winnable", SolitaireSolver.isWinnable(draw3))
        }
        val elapsed = System.currentTimeMillis() - startMs
        println("Generated and verified 50 Solitaire deals (25 Draw-1 + 25 Draw-3) in ${elapsed}ms")
    }

    @Test
    fun testAllGeneratedFreeCellDealsAreWinnable() {
        val startMs = System.currentTimeMillis()
        for (dealNum in 1..25) {
            val deal = FreeCellEngine.newDeal(dealNumber = dealNum)
            assertEquals(52, deal.tableau.sumOf { it.size })
            assertTrue("FreeCell deal #${deal.dealNumber} should be winnable", FreeCellSolver.isWinnable(deal))
        }
        val elapsed = System.currentTimeMillis() - startMs
        println("Generated and verified 25 FreeCell deals in ${elapsed}ms")
    }

    @Test
    fun testSpiderInitialDealAndSuitModes() {
        val oneSuit = SpiderEngine.newDeal(SpiderSuitMode.ONE_SUIT, seed = 11L)
        assertEquals(50, oneSuit.stock.size)
        assertEquals(5, oneSuit.stockDealsRemaining)
        assertEquals(10, oneSuit.tableau.size)
        assertEquals(54, oneSuit.tableau.sumOf { it.size })
        for (col in 0 until 10) {
            val expectedCount = if (col < 4) 6 else 5
            assertEquals(expectedCount, oneSuit.tableau[col].size)
            assertTrue(oneSuit.tableau[col].last().isFaceUp)
            assertTrue(oneSuit.tableau[col].dropLast(1).none { it.isFaceUp })
        }
        val allOneSuitCards = oneSuit.stock + oneSuit.tableau.flatten()
        assertEquals(104, allOneSuitCards.map { it.uid }.toSet().size)
        assertTrue(allOneSuitCards.all { it.suit == Suit.SPADES })

        val twoSuits = SpiderEngine.createSpiderDeck(SpiderSuitMode.TWO_SUITS, seed = 11L)
        assertEquals(setOf(Suit.SPADES, Suit.HEARTS), twoSuits.map { it.suit }.toSet())

        val fourSuits = SpiderEngine.createSpiderDeck(SpiderSuitMode.FOUR_SUITS, seed = 11L)
        assertEquals(Suit.entries.toSet(), fourSuits.map { it.suit }.toSet())
    }

    @Test
    fun testSpiderRunRulesStockGuardAndSuitRunCompletion() {
        var uid = 0
        fun card(suit: Suit, rank: Rank, faceUp: Boolean = true) =
            SpiderCard(uid = uid++, card = PlayingCard(suit = suit, rank = rank, isFaceUp = faceUp))

        // Mixed-suit descending sequence cannot move together, only bottom card can move
        val mixedCol = listOf(
            card(Suit.SPADES, Rank.NINE),
            card(Suit.HEARTS, Rank.EIGHT),
            card(Suit.HEARTS, Rank.SEVEN)
        )
        assertFalse(SpiderEngine.isValidMovableRun(mixedCol, 0))
        assertTrue(SpiderEngine.isValidMovableRun(mixedCol, 1))

        val initialState = SpiderGameState(
            tableau = listOf(
                mixedCol,
                listOf(card(Suit.SPADES, Rank.NINE)),
                List(6) { card(Suit.SPADES, Rank.THREE) },
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            ),
            stock = List(10) { card(Suit.SPADES, Rank.TWO, faceUp = false) }
        )

        // Stock deal blocked when an empty column exists and >= 10 cards are on tableau
        assertTrue(SpiderEngine.isStockDealBlockedByEmptyColumn(initialState))
        assertNull(SpiderEngine.dealFromStock(initialState))

        // Same-suit sub-run (8H, 7H) can drop onto any suit 9 (9S)
        val moved = SpiderEngine.moveTableauToTableau(initialState, sourceCol = 0, cardIndex = 1, targetCol = 1)
        assertNotNull(moved)
        assertEquals(1, moved!!.tableau[0].size)
        assertEquals(3, moved.tableau[1].size)

        // Completing a K..A same-suit run automatically clears it and reveals underlying card
        val nearlyFullRun = Rank.entries.sortedByDescending { it.value }.dropLast(1).map { r ->
            card(Suit.SPADES, r, faceUp = true)
        }
        val stateBeforeComplete = SpiderGameState(
            tableau = listOf(
                listOf(card(Suit.HEARTS, Rank.FOUR, faceUp = false)) + nearlyFullRun,
                listOf(card(Suit.SPADES, Rank.ACE, faceUp = true)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            ),
            completedSuits = List(7) { Suit.SPADES }
        )
        val completedState = SpiderEngine.moveTableauToTableau(stateBeforeComplete, sourceCol = 1, cardIndex = 0, targetCol = 0)
        assertNotNull(completedState)
        assertEquals(8, completedState!!.completedSuits.size)
        assertTrue(completedState.isWon)
        assertEquals(1, completedState.tableau[0].size)
        assertTrue(completedState.tableau[0].first().isFaceUp)
        assertEquals(Rank.FOUR, completedState.tableau[0].first().rank)
    }

    @Test
    fun testSpiderAutoComplete() {
        var uid = 1
        fun card(suit: Suit, rank: Rank, faceUp: Boolean = true) =
            SpiderCard(uid = uid++, card = PlayingCard(suit = suit, rank = rank, isFaceUp = faceUp))

        val descendingSpades = Rank.entries.sortedByDescending { it.value }
        val topHalf = descendingSpades.take(6).map { card(Suit.SPADES, it) } // K..8
        val bottomHalf = descendingSpades.drop(6).map { card(Suit.SPADES, it) } // 7..A

        val readyState = SpiderGameState(
            tableau = listOf(
                topHalf,
                bottomHalf.take(3), // 7..5
                bottomHalf.drop(3), // 4..A
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            ),
            completedSuits = List(7) { Suit.SPADES }
        )
        assertTrue(SpiderEngine.canAutoComplete(readyState))

        // Step until won
        var current = readyState
        var steps = 0
        while (!current.isWon && steps < 10) {
            val next = SpiderEngine.stepAutoComplete(current)
            assertNotNull(next)
            current = next!!
            steps++
        }
        assertTrue(current.isWon)
        assertEquals(2, steps)

        // Blocked if stock is non-empty
        val withStock = readyState.copy(stock = listOf(card(Suit.HEARTS, Rank.TWO, faceUp = false)))
        assertFalse(SpiderEngine.canAutoComplete(withStock))
        assertNull(SpiderEngine.stepAutoComplete(withStock))

        // Blocked if any card is face-down
        val withFaceDown = readyState.copy(
            tableau = listOf(listOf(card(Suit.SPADES, Rank.KING, faceUp = false)) + topHalf.drop(1)) +
                readyState.tableau.drop(1)
        )
        assertFalse(SpiderEngine.canAutoComplete(withFaceDown))
        assertNull(SpiderEngine.stepAutoComplete(withFaceDown))

        // Blocked if a column mixes suits in an unwinnable way
        val mixedSuit = readyState.copy(
            tableau = listOf(
                topHalf.dropLast(1) + card(Suit.HEARTS, Rank.EIGHT),
                bottomHalf.take(3),
                bottomHalf.drop(3),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertFalse(SpiderEngine.canAutoComplete(mixedSuit))

        // Allowed when a column contains multiple separate face-up same-suit runs (e.g. K..Q with 4..A stacked below)
        val splitColumn = SpiderGameState(
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.KING), card(Suit.SPADES, Rank.QUEEN)) +
                    bottomHalf.drop(3), // 4..A stacked on top of Q
                listOf(
                    card(Suit.SPADES, Rank.JACK),
                    card(Suit.SPADES, Rank.TEN),
                    card(Suit.SPADES, Rank.NINE),
                    card(Suit.SPADES, Rank.EIGHT),
                    card(Suit.SPADES, Rank.SEVEN),
                    card(Suit.SPADES, Rank.SIX),
                    card(Suit.SPADES, Rank.FIVE)
                ),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            ),
            completedSuits = List(7) { Suit.SPADES }
        )
        assertTrue(SpiderEngine.canAutoComplete(splitColumn))
        val splitPlan = SpiderEngine.findAutoCompletePlan(splitColumn)
        assertNotNull(splitPlan)
        var splitSim = splitColumn
        for (move in splitPlan!!) {
            val next = SpiderEngine.moveTableauToTableau(splitSim, move.sourceCol, move.cardIndex, move.targetCol)
            assertNotNull(next)
            splitSim = next!!
        }
        assertTrue(splitSim.isWon)

        // Allowed when a blocking card of another suit must move to an empty column to uncover a winning run
        val spadesTop = descendingSpades.take(6).map { card(Suit.SPADES, it) } // K..8
        val spadesBottom = descendingSpades.drop(6).map { card(Suit.SPADES, it) } // 7..A
        val heartsFullExceptOne = descendingSpades.dropLast(1).map { card(Suit.HEARTS, it) } // K..2
        val blockedByOtherSuit = SpiderGameState(
            tableau = listOf(
                spadesTop + card(Suit.HEARTS, Rank.ACE),
                spadesBottom,
                heartsFullExceptOne,
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            ),
            completedSuits = List(6) { Suit.SPADES }
        )
        assertTrue(SpiderEngine.canAutoComplete(blockedByOtherSuit))
        val unblockPlan = SpiderEngine.findAutoCompletePlan(blockedByOtherSuit)
        assertNotNull(unblockPlan)
        var unblockSim = blockedByOtherSuit
        for (move in unblockPlan!!) {
            val next = SpiderEngine.moveTableauToTableau(unblockSim, move.sourceCol, move.cardIndex, move.targetCol)
            assertNotNull(next)
            unblockSim = next!!
        }
        assertTrue(unblockSim.isWon)
    }

    @Test
    fun testSudokuUnitCompletionDetection() {
        val solution = arrayOf(
            intArrayOf(5, 3, 4, 6, 7, 8, 9, 1, 2),
            intArrayOf(6, 7, 2, 1, 9, 5, 3, 4, 8),
            intArrayOf(1, 9, 8, 3, 4, 2, 5, 6, 7),
            intArrayOf(8, 5, 9, 7, 6, 1, 4, 2, 3),
            intArrayOf(4, 2, 6, 8, 5, 3, 7, 9, 1),
            intArrayOf(7, 1, 3, 9, 2, 4, 8, 5, 6),
            intArrayOf(9, 6, 1, 5, 3, 7, 2, 8, 4),
            intArrayOf(2, 8, 7, 4, 1, 9, 6, 3, 5),
            intArrayOf(3, 4, 5, 2, 8, 6, 1, 7, 9)
        )

        fun buildBoard(filledPredicate: (Int, Int) -> Boolean): List<List<SudokuCell>> {
            return List(9) { r ->
                List(9) { c ->
                    val sol = solution[r][c]
                    SudokuCell(
                        row = r,
                        col = c,
                        value = if (filledPredicate(r, c)) sol else 0,
                        solution = sol,
                        isGiven = false
                    )
                }
            }
        }

        // 1. Completing only a row
        val beforeRow = buildBoard { r, c -> r == 0 && c != 4 }
        val afterRow = buildBoard { r, c -> r == 0 }
        val rowBurst = detectNewlyCompletedUnits(beforeRow, afterRow, placedRow = 0, placedCol = 4, burstId = 1L)
        assertNotNull(rowBurst)
        assertEquals(setOf(0), rowBurst!!.completedRows)
        assertTrue(rowBurst.completedCols.isEmpty())
        assertTrue(rowBurst.completedBoxes.isEmpty())
        assertTrue(rowBurst.containsCell(0, 8))
        assertFalse(rowBurst.containsCell(1, 4))

        // 2. Completing a column and 3x3 box simultaneously
        val beforeColBox = buildBoard { r, c ->
            (c == 8 && r != 8) || (r in 6..8 && c in 6..8 && !(r == 8 && c == 8))
        }
        val afterColBox = buildBoard { r, c ->
            c == 8 || (r in 6..8 && c in 6..8)
        }
        val multiBurst = detectNewlyCompletedUnits(beforeColBox, afterColBox, placedRow = 8, placedCol = 8, burstId = 2L)
        assertNotNull(multiBurst)
        assertTrue(multiBurst!!.completedRows.isEmpty())
        assertEquals(setOf(8), multiBurst.completedCols)
        assertEquals(setOf(2 to 2), multiBurst.completedBoxes)
        assertTrue(multiBurst.containsCell(0, 8))
        assertTrue(multiBurst.containsCell(6, 6))
        assertFalse(multiBurst.containsCell(8, 0))

        // 3. Mistake (isError = true or wrong value) does not trigger completion
        val errorBoard = afterRow.mapIndexed { r, rowList ->
            rowList.mapIndexed { c, cell ->
                if (r == 0 && c == 4) cell.copy(value = 9, isError = true) else cell
            }
        }
        assertNull(detectNewlyCompletedUnits(beforeRow, errorBoard, placedRow = 0, placedCol = 4, burstId = 3L))

        // 4. Already-completed row does not re-trigger on unrelated edit
        assertNull(detectNewlyCompletedUnits(afterRow, afterRow, placedRow = 0, placedCol = 4, burstId = 4L))
    }

    @Test
    fun testFreeCellBlockedMoveReasons() {
        fun card(suit: Suit, rank: Rank) = PlayingCard(suit, rank, isFaceUp = true)
        val run = listOf(
            card(Suit.SPADES, Rank.SEVEN),
            card(Suit.HEARTS, Rank.SIX),
            card(Suit.CLUBS, Rank.FIVE)
        )
        val state = FreeCellGameState(
            freeCells = listOf(
                card(Suit.DIAMONDS, Rank.KING),
                card(Suit.CLUBS, Rank.QUEEN),
                card(Suit.HEARTS, Rank.JACK),
                card(Suit.SPADES, Rank.TEN)
            ),
            foundations = listOf(
                emptyList(),
                listOf(card(Suit.HEARTS, Rank.ACE)),
                emptyList(),
                emptyList()
            ),
            tableau = listOf(
                run,
                listOf(card(Suit.DIAMONDS, Rank.EIGHT)),
                emptyList(),
                listOf(card(Suit.CLUBS, Rank.EIGHT)),
                listOf(card(Suit.HEARTS, Rank.NINE)),
                listOf(card(Suit.SPADES, Rank.NINE)),
                listOf(card(Suit.DIAMONDS, Rank.FOUR)),
                listOf(card(Suit.CLUBS, Rank.THREE))
            )
        )

        // Multi-card run onto empty Free Cell
        val stateWithOpenCell = state.copy(freeCells = listOf(null) + state.freeCells.drop(1))
        assertEquals(
            "Free Cells hold only 1 card at a time",
            FreeCellEngine.blockedReasonForFreeCellTarget(
                stateWithOpenCell,
                FreeCellSelection.Tableau(0, 0),
                0
            )
        )

        // Multi-card run onto Foundation
        assertEquals(
            "Foundations accept only 1 card at a time",
            FreeCellEngine.blockedReasonForFoundationTarget(
                state,
                FreeCellSelection.Tableau(0, 0),
                0
            )
        )

        // Wrong card onto empty Foundation
        assertEquals(
            "Start a Foundation with an Ace (A)",
            FreeCellEngine.blockedReasonForFoundationTarget(
                state,
                FreeCellSelection.Tableau(0, 2),
                0
            )
        )

        // Wrong card onto non-empty Foundation (Hearts A -> needs 2♥)
        assertEquals(
            "Need 2♥ on this Foundation",
            FreeCellEngine.blockedReasonForFoundationTarget(
                state,
                FreeCellSelection.Tableau(0, 2),
                1
            )
        )

        // Foundation -> empty Free Cell
        assertEquals(
            "Can't move from Foundation to a Free Cell",
            FreeCellEngine.blockedReasonForFreeCellTarget(
                stateWithOpenCell,
                FreeCellSelection.Foundation(1),
                0
            )
        )

        // Supermove limit onto non-empty matching column (0 open free cells, 1 empty col -> max 2)
        assertEquals(
            "Need more open spaces to move 3 cards (max 2)",
            FreeCellEngine.blockedReasonForTableauTarget(
                state,
                FreeCellSelection.Tableau(0, 0),
                1,
                0
            )
        )

        // Supermove limit onto empty column (0 open free cells, 0 usable empty cols -> max 1)
        assertEquals(
            "Can only move 1 card here — free up more space",
            FreeCellEngine.blockedReasonForTableauTarget(
                state,
                FreeCellSelection.Tableau(0, 0),
                2,
                0
            )
        )

        // Same color with right rank (7♠ onto 8♣)
        assertEquals(
            "Stack alternating colors (red on black, black on red)",
            FreeCellEngine.blockedReasonForTableauTarget(
                state,
                FreeCellSelection.Tableau(0, 0),
                3,
                0
            )
        )

        // Smart move failure reports capacity reason for blocked multi-card run
        assertEquals(
            "Need more open spaces to move 3 cards (max 2)",
            FreeCellEngine.blockedReasonForSmartMove(
                state,
                FreeCellSelection.Tableau(0, 0)
            )
        )

        // Non-ordered run selection gives clear reason
        val unordered = state.copy(
            tableau = listOf(listOf(card(Suit.SPADES, Rank.SEVEN), card(Suit.CLUBS, Rank.SIX))) +
                state.tableau.drop(1)
        )
        assertEquals(
            "Only alternating descending runs can be moved",
            FreeCellEngine.blockedReasonForTableauTarget(
                unordered,
                FreeCellSelection.Tableau(0, 0),
                1,
                0
            )
        )
    }

    @Test
    fun testFreeCellAutoFinishDetectionAndCascade() {
        fun card(suit: Suit, rank: Rank) = PlayingCard(suit, rank, isFaceUp = true)

        // Ascending pair blocks auto-finish
        val blocked = FreeCellGameState(
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.TWO), card(Suit.HEARTS, Rank.THREE)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertFalse(FreeCellEngine.canAutoFinish(blocked))

        // Build a complete descending board for all 4 suits (ranks 1..13) with a couple cards in free cells
        val suitOrder = listOf(Suit.SPADES, Suit.HEARTS, Suit.DIAMONDS, Suit.CLUBS)
        val foundations = suitOrder.map { suit ->
            Rank.entries.filter { it.value <= 10 }.map { rank -> card(suit, rank) }
        }
        var ready = FreeCellGameState(
            freeCells = listOf(card(Suit.SPADES, Rank.JACK), null, null, null),
            foundations = foundations,
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.KING), card(Suit.SPADES, Rank.QUEEN)),
                listOf(card(Suit.HEARTS, Rank.KING), card(Suit.HEARTS, Rank.QUEEN), card(Suit.HEARTS, Rank.JACK)),
                listOf(card(Suit.DIAMONDS, Rank.KING), card(Suit.DIAMONDS, Rank.QUEEN), card(Suit.DIAMONDS, Rank.JACK)),
                listOf(card(Suit.CLUBS, Rank.KING), card(Suit.CLUBS, Rank.QUEEN), card(Suit.CLUBS, Rank.JACK)),
                emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertTrue(FreeCellEngine.canAutoFinish(ready))

        // Step until won; verify lowest eligible rank is selected first (Jack = 11)
        var steps = 0
        while (!ready.isWon && steps < 20) {
            val next = FreeCellEngine.findAutoFinishMove(ready)
            assertNotNull("Expected auto-finish move at step $steps", next)
            val prevCount = ready.foundationCount
            assertEquals(prevCount + 1, next!!.foundationCount)
            if (steps == 0) {
                assertEquals(11, next.foundations.first { it.size == 11 }.last().rank.value)
            }
            ready = next
            steps++
        }
        assertTrue(ready.isWon)
        assertEquals(12, steps)
        assertFalse(FreeCellEngine.canAutoFinish(ready))
    }
}

