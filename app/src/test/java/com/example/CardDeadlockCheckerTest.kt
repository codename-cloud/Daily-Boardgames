package com.example

import com.example.cards.CardPlayabilityStatus
import com.example.cards.PlayingCard
import com.example.cards.Rank
import com.example.cards.Suit
import com.example.freecell.FreeCellEngine
import com.example.freecell.FreeCellGameState
import com.example.freecell.FreeCellSolver
import com.example.solitaire.SolitaireDeadlockChecker
import com.example.solitaire.SolitaireDrawMode
import com.example.solitaire.SolitaireEngine
import com.example.solitaire.SolitaireGameState
import com.example.spider.SpiderCard
import com.example.spider.SpiderDeadlockChecker
import com.example.spider.SpiderGameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardDeadlockCheckerTest {

    private fun foundationUpTo(suit: Suit, topRank: Int): List<PlayingCard> =
        (1..topRank).map { r ->
            PlayingCard(suit, Rank.entries.first { it.value == r }, isFaceUp = true)
        }

    private fun card(suit: Suit, rank: Rank, faceUp: Boolean = true): PlayingCard =
        PlayingCard(suit, rank, isFaceUp = faceUp)

    @Test
    fun testSolitaireScreenshotBoardIsNoMoreMoves() {
        val state = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_1,
            stock = emptyList(),
            waste = listOf(card(Suit.SPADES, Rank.TEN)),
            foundations = listOf(
                foundationUpTo(Suit.DIAMONDS, 6),
                foundationUpTo(Suit.CLUBS, 8),
                foundationUpTo(Suit.HEARTS, 7),
                foundationUpTo(Suit.SPADES, 4)
            ),
            tableau = listOf(
                emptyList(),
                listOf(
                    card(Suit.SPADES, Rank.KING),
                    card(Suit.HEARTS, Rank.QUEEN),
                    card(Suit.CLUBS, Rank.JACK),
                    card(Suit.DIAMONDS, Rank.TEN),
                    card(Suit.CLUBS, Rank.NINE)
                ),
                listOf(
                    card(Suit.DIAMONDS, Rank.KING),
                    card(Suit.SPADES, Rank.QUEEN),
                    card(Suit.DIAMONDS, Rank.JACK),
                    card(Suit.CLUBS, Rank.TEN),
                    card(Suit.HEARTS, Rank.NINE)
                ),
                emptyList(),
                emptyList(),
                listOf(
                    card(Suit.CLUBS, Rank.KING),
                    card(Suit.DIAMONDS, Rank.QUEEN),
                    card(Suit.SPADES, Rank.JACK),
                    card(Suit.HEARTS, Rank.TEN),
                    card(Suit.SPADES, Rank.NINE),
                    card(Suit.HEARTS, Rank.EIGHT),
                    card(Suit.SPADES, Rank.SEVEN)
                ),
                listOf(
                    card(Suit.SPADES, Rank.FIVE, faceUp = false),
                    card(Suit.DIAMONDS, Rank.EIGHT, faceUp = false),
                    card(Suit.HEARTS, Rank.JACK, faceUp = false),
                    card(Suit.CLUBS, Rank.QUEEN, faceUp = false),
                    card(Suit.HEARTS, Rank.KING, faceUp = false),
                    card(Suit.DIAMONDS, Rank.NINE),
                    card(Suit.SPADES, Rank.EIGHT),
                    card(Suit.DIAMONDS, Rank.SEVEN),
                    card(Suit.SPADES, Rank.SIX)
                )
            )
        )

        val totalCards = state.stock.size + state.waste.size +
            state.foundations.sumOf { it.size } + state.tableau.sumOf { it.size }
        assertEquals("Screenshot reconstruction should contain 52 cards", 52, totalCards)

        val startMs = System.currentTimeMillis()
        val result = SolitaireDeadlockChecker.checkPlayability(state)
        val elapsedMs = System.currentTimeMillis() - startMs
        println("Solitaire screenshot deadlock check returned $result in ${elapsedMs}ms")

        assertEquals(CardPlayabilityStatus.NO_MORE_MOVES, result)
    }

    @Test
    fun testSolitaireCanUncoverFaceDownCardIsPlayable() {
        val state = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_1,
            stock = emptyList(),
            waste = emptyList(),
            foundations = listOf(
                emptyList(), emptyList(), emptyList(), emptyList()
            ),
            tableau = listOf(
                listOf(
                    card(Suit.SPADES, Rank.FIVE, faceUp = false),
                    card(Suit.HEARTS, Rank.SEVEN)
                ),
                listOf(card(Suit.SPADES, Rank.EIGHT)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertEquals(CardPlayabilityStatus.PLAYABLE, SolitaireDeadlockChecker.checkPlayability(state))
    }

    @Test
    fun testSolitaireFreshDealsArePlayable() {
        val draw1 = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_1, seed = 42L)
        val draw3 = SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_3, seed = 42L)
        assertEquals(CardPlayabilityStatus.PLAYABLE, SolitaireDeadlockChecker.checkPlayability(draw1))
        assertEquals(CardPlayabilityStatus.PLAYABLE, SolitaireDeadlockChecker.checkPlayability(draw3))
    }

    @Test
    fun testSolitaireDraw3TrappedCardIsNoMoreMoves() {
        val state = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_3,
            stock = listOf(
                card(Suit.CLUBS, Rank.TEN, faceUp = false),
                card(Suit.DIAMONDS, Rank.TEN, faceUp = false),
                card(Suit.HEARTS, Rank.ACE, faceUp = false)
            ),
            waste = emptyList(),
            foundations = listOf(emptyList(), emptyList(), emptyList(), emptyList()),
            tableau = listOf(
                listOf(
                    card(Suit.SPADES, Rank.KING, faceUp = false),
                    card(Suit.SPADES, Rank.NINE)
                ),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        // With 3-card draw, only HEARTS ACE would ever be reachable on top, wait - ACE of Hearts CAN go to foundation!
        // Make all 3 cards unplayable on 9S and empty foundations instead:
        val stuckState = state.copy(
            stock = listOf(
                card(Suit.CLUBS, Rank.TEN, faceUp = false),
                card(Suit.DIAMONDS, Rank.TEN, faceUp = false),
                card(Suit.HEARTS, Rank.FOUR, faceUp = false)
            )
        )
        assertEquals(CardPlayabilityStatus.NO_MORE_MOVES, SolitaireDeadlockChecker.checkPlayability(stuckState))
    }

    @Test
    fun testFreeCellDeadlockedBoardIsNoMoreMoves() {
        val state = FreeCellGameState(
            foundations = listOf(emptyList(), emptyList(), emptyList(), emptyList()),
            freeCells = listOf(
                card(Suit.SPADES, Rank.TEN),
                card(Suit.CLUBS, Rank.TEN),
                card(Suit.HEARTS, Rank.TEN),
                card(Suit.DIAMONDS, Rank.TEN)
            ),
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.THREE), card(Suit.SPADES, Rank.FOUR)),
                listOf(card(Suit.CLUBS, Rank.THREE), card(Suit.CLUBS, Rank.FOUR)),
                listOf(card(Suit.HEARTS, Rank.THREE), card(Suit.HEARTS, Rank.FOUR)),
                listOf(card(Suit.DIAMONDS, Rank.THREE), card(Suit.DIAMONDS, Rank.FOUR)),
                listOf(card(Suit.SPADES, Rank.FIVE), card(Suit.CLUBS, Rank.SEVEN)),
                listOf(card(Suit.HEARTS, Rank.FIVE), card(Suit.DIAMONDS, Rank.SEVEN)),
                listOf(card(Suit.CLUBS, Rank.FIVE), card(Suit.SPADES, Rank.SEVEN)),
                listOf(card(Suit.DIAMONDS, Rank.FIVE), card(Suit.HEARTS, Rank.SEVEN))
            )
        )
        // Zero legal moves, all free cells full, no aces
        assertEquals(CardPlayabilityStatus.NO_MORE_MOVES, FreeCellSolver.checkPlayability(state))
    }

    @Test
    fun testFreeCellWinnableDealIsPlayable() {
        val deal = FreeCellEngine.newDeal(dealNumber = 1)
        assertEquals(CardPlayabilityStatus.PLAYABLE, FreeCellSolver.checkPlayability(deal))
    }

    @Test
    fun testFreeCellCycleWithoutWinIsNoMoreMoves() {
        // Two alternating pairs can swap/move back and forth forever, yet Aces are missing/blocked beneath higher ranks with empty foundations
        val state = FreeCellGameState(
            foundations = listOf(emptyList(), emptyList(), emptyList(), emptyList()),
            freeCells = listOf(
                card(Suit.SPADES, Rank.NINE),
                card(Suit.CLUBS, Rank.NINE),
                card(Suit.HEARTS, Rank.NINE),
                card(Suit.DIAMONDS, Rank.NINE)
            ),
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.ACE), card(Suit.SPADES, Rank.SIX)),
                listOf(card(Suit.HEARTS, Rank.SEVEN), card(Suit.CLUBS, Rank.SIX)),
                listOf(card(Suit.SPADES, Rank.SEVEN), card(Suit.HEARTS, Rank.FIVE)),
                listOf(card(Suit.DIAMONDS, Rank.SEVEN), card(Suit.SPADES, Rank.FIVE)),
                listOf(card(Suit.CLUBS, Rank.THREE), card(Suit.CLUBS, Rank.KING)),
                listOf(card(Suit.HEARTS, Rank.THREE), card(Suit.HEARTS, Rank.KING)),
                listOf(card(Suit.DIAMONDS, Rank.THREE), card(Suit.DIAMONDS, Rank.KING)),
                listOf(card(Suit.SPADES, Rank.THREE), card(Suit.SPADES, Rank.KING))
            )
        )
        // 5H can move onto 6S or 6C, and 5S can move onto 6H (not present) — actually 5H/6S/6C ping-pongs, 6S exposes AS -> foundation, wait!
        // Put 2S under 7S instead of AS so even exposing can't start a foundation!
        val deadlocked = state.copy(
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.TWO), card(Suit.SPADES, Rank.SIX)),
                listOf(card(Suit.HEARTS, Rank.SEVEN), card(Suit.CLUBS, Rank.SIX)),
                listOf(card(Suit.SPADES, Rank.SEVEN), card(Suit.HEARTS, Rank.FIVE)),
                listOf(card(Suit.DIAMONDS, Rank.SEVEN), card(Suit.SPADES, Rank.FIVE)),
                listOf(card(Suit.CLUBS, Rank.THREE), card(Suit.CLUBS, Rank.KING)),
                listOf(card(Suit.HEARTS, Rank.THREE), card(Suit.HEARTS, Rank.KING)),
                listOf(card(Suit.DIAMONDS, Rank.THREE), card(Suit.DIAMONDS, Rank.KING)),
                listOf(card(Suit.SPADES, Rank.THREE), card(Suit.SPADES, Rank.KING))
            )
        )
        val result = FreeCellSolver.checkPlayability(deadlocked)
        assertTrue("Expected NO_MORE_MOVES for cyclic unsolvable FreeCell board, got $result", result == CardPlayabilityStatus.NO_MORE_MOVES)
    }

    @Test
    fun testSpiderNonEmptyStockIsPlayable() {
        var uid = 0
        fun sc(suit: Suit, rank: Rank, faceUp: Boolean = true) =
            SpiderCard(uid = uid++, card = PlayingCard(suit, rank, faceUp))

        val state = SpiderGameState(
            stock = listOf(sc(Suit.SPADES, Rank.ACE, faceUp = false)),
            tableau = List(10) { col ->
                if (col == 0) listOf(sc(Suit.SPADES, Rank.FIVE)) else emptyList()
            }
        )
        assertEquals(CardPlayabilityStatus.PLAYABLE, SpiderDeadlockChecker.checkPlayability(state))
    }

    @Test
    fun testSolitairePullbackUncoversCardIsPlayable() {
        // Only way to uncover the hidden card under 8C is to pull 7H from foundation onto 8C? No, put 7H under 8S,
        // so moving 7H onto 8S uncovers nothing - instead put 8H in foundation, 7S (on face-down) needs red 8:
        // Pull 8H from foundation onto 9C, then move 7S (uncovering hidden card) onto 8H!
        val state = SolitaireGameState(
            drawMode = SolitaireDrawMode.DRAW_1,
            stock = emptyList(),
            waste = emptyList(),
            foundations = listOf(
                foundationUpTo(Suit.HEARTS, 8),
                emptyList(),
                emptyList(),
                emptyList()
            ),
            tableau = listOf(
                listOf(card(Suit.SPADES, Rank.FIVE, faceUp = false), card(Suit.SPADES, Rank.SEVEN)),
                listOf(card(Suit.CLUBS, Rank.NINE)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertEquals(CardPlayabilityStatus.PLAYABLE, SolitaireDeadlockChecker.checkPlayability(state))
    }

    @Test
    fun testSpiderEmptyStockDeadlockIsNoMoreMoves() {
        var uid = 0
        fun sc(suit: Suit, rank: Rank, faceUp: Boolean = true) =
            SpiderCard(uid = uid++, card = PlayingCard(suit, rank, faceUp))

        // Ping-pong cycle (5S on 6H can move to 6C) with no empty col, no face-down uncover, no full run
        val state = SpiderGameState(
            stock = emptyList(),
            completedSuits = emptyList(),
            tableau = listOf(
                listOf(sc(Suit.SPADES, Rank.TWO), sc(Suit.HEARTS, Rank.SIX), sc(Suit.SPADES, Rank.FIVE)),
                listOf(sc(Suit.CLUBS, Rank.TWO), sc(Suit.CLUBS, Rank.SIX)),
                listOf(sc(Suit.DIAMONDS, Rank.KING), sc(Suit.DIAMONDS, Rank.NINE)),
                listOf(sc(Suit.DIAMONDS, Rank.KING), sc(Suit.DIAMONDS, Rank.NINE)),
                listOf(sc(Suit.HEARTS, Rank.KING), sc(Suit.HEARTS, Rank.THREE)),
                listOf(sc(Suit.HEARTS, Rank.KING), sc(Suit.HEARTS, Rank.THREE)),
                listOf(sc(Suit.CLUBS, Rank.KING), sc(Suit.CLUBS, Rank.THREE)),
                listOf(sc(Suit.CLUBS, Rank.KING), sc(Suit.CLUBS, Rank.THREE)),
                listOf(sc(Suit.SPADES, Rank.KING), sc(Suit.SPADES, Rank.QUEEN)),
                listOf(sc(Suit.SPADES, Rank.KING), sc(Suit.SPADES, Rank.QUEEN))
            )
        )
        assertEquals(CardPlayabilityStatus.NO_MORE_MOVES, SpiderDeadlockChecker.checkPlayability(state))
    }

    @Test
    fun testSpiderEmptyStockCanUncoverIsPlayable() {
        var uid = 0
        fun sc(suit: Suit, rank: Rank, faceUp: Boolean = true) =
            SpiderCard(uid = uid++, card = PlayingCard(suit, rank, faceUp))

        val state = SpiderGameState(
            stock = emptyList(),
            completedSuits = emptyList(),
            tableau = listOf(
                listOf(sc(Suit.SPADES, Rank.KING, faceUp = false), sc(Suit.SPADES, Rank.FIVE)),
                listOf(sc(Suit.SPADES, Rank.SIX)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        )
        assertEquals(CardPlayabilityStatus.PLAYABLE, SpiderDeadlockChecker.checkPlayability(state))
    }
}
