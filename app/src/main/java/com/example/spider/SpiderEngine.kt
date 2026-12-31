package com.example.spider

import com.example.cards.PlayingCard
import com.example.cards.Rank
import com.example.cards.Suit

object SpiderEngine {

    fun createSpiderDeck(
        suitMode: SpiderSuitMode = SpiderSuitMode.ONE_SUIT,
        seed: Long? = null
    ): List<SpiderCard> {
        val suitsPattern = when (suitMode) {
            SpiderSuitMode.ONE_SUIT -> List(8) { Suit.SPADES }
            SpiderSuitMode.TWO_SUITS -> List(4) { Suit.SPADES } + List(4) { Suit.HEARTS }
            SpiderSuitMode.FOUR_SUITS -> List(2) { Suit.entries }.flatten()
        }
        val deck = ArrayList<SpiderCard>(104)
        var uid = 0
        for (suit in suitsPattern) {
            for (rank in Rank.entries) {
                deck.add(
                    SpiderCard(
                        uid = uid++,
                        card = PlayingCard(suit = suit, rank = rank, isFaceUp = false)
                    )
                )
            }
        }
        return if (seed != null) deck.shuffled(kotlin.random.Random(seed)) else deck.shuffled()
    }

    fun newDeal(
        suitMode: SpiderSuitMode = SpiderSuitMode.ONE_SUIT,
        seed: Long? = null
    ): SpiderGameState {
        val deck = createSpiderDeck(suitMode = suitMode, seed = seed)
        val tableau = MutableList(10) { mutableListOf<SpiderCard>() }
        var index = 0
        // Columns 0..3 receive 6 cards; columns 4..9 receive 5 cards (54 total)
        for (col in 0 until 10) {
            val count = if (col < 4) 6 else 5
            for (row in 0 until count) {
                val isTop = row == count - 1
                tableau[col].add(deck[index++].withFaceUp(isTop))
            }
        }
        val stock = deck.subList(index, deck.size).map { it.withFaceUp(false) }
        return SpiderGameState(
            tableau = tableau.map { it.toList() },
            stock = stock,
            completedSuits = emptyList(),
            suitMode = suitMode,
            moves = 0,
            score = 500
        )
    }

    /**
     * A movable Spider run must be all face-up, same suit, and descending by 1 rank per card.
     */
    fun isValidMovableRun(pile: List<SpiderCard>, startIndex: Int): Boolean {
        if (startIndex !in pile.indices) return false
        for (i in startIndex until pile.size) {
            if (!pile[i].isFaceUp) return false
        }
        for (i in startIndex until pile.lastIndex) {
            val current = pile[i]
            val next = pile[i + 1]
            if (current.suit != next.suit || next.rank.value != current.rank.value - 1) {
                return false
            }
        }
        return true
    }

    /**
     * Any single card or valid same-suit run can drop onto an empty column or onto a card
     * exactly one rank higher (of any suit).
     */
    fun canPlaceOnTableau(movingCard: SpiderCard, targetColumn: List<SpiderCard>): Boolean {
        if (targetColumn.isEmpty()) return true
        val top = targetColumn.last()
        return top.isFaceUp && movingCard.rank.value == top.rank.value - 1
    }

    fun moveTableauToTableau(
        state: SpiderGameState,
        sourceCol: Int,
        cardIndex: Int,
        targetCol: Int
    ): SpiderGameState? {
        if (sourceCol == targetCol) return null
        if (sourceCol !in state.tableau.indices || targetCol !in state.tableau.indices) return null
        val srcPile = state.tableau[sourceCol]
        if (!isValidMovableRun(srcPile, cardIndex)) return null

        val movingStack = srcPile.subList(cardIndex, srcPile.size)
        val dstPile = state.tableau[targetCol]
        if (!canPlaceOnTableau(movingStack.first(), dstPile)) return null

        val newSrc = srcPile.subList(0, cardIndex).toMutableList()
        if (newSrc.isNotEmpty() && !newSrc.last().isFaceUp) {
            newSrc[newSrc.lastIndex] = newSrc.last().withFaceUp(true)
        }
        val newDst = (dstPile + movingStack).toMutableList()

        val newTableau = state.tableau.toMutableList()
        newTableau[sourceCol] = newSrc.toList()
        newTableau[targetCol] = newDst.toList()

        return extractCompletedRuns(
            state.copy(
                tableau = newTableau.toList(),
                moves = state.moves + 1,
                score = (state.score - 1).coerceAtLeast(0)
            )
        )
    }

    fun smartMove(state: SpiderGameState, selection: SpiderSelection): SpiderGameState? {
        val srcPile = state.tableau.getOrNull(selection.col) ?: return null
        if (!isValidMovableRun(srcPile, selection.cardIndex)) return null
        val movingLead = srcPile[selection.cardIndex]

        // 1. Prefer matching-suit descending targets (extends same-suit run)
        val sameSuitTarget = state.tableau.indices.firstOrNull { col ->
            col != selection.col &&
                state.tableau[col].isNotEmpty() &&
                state.tableau[col].last().suit == movingLead.suit &&
                canPlaceOnTableau(movingLead, state.tableau[col])
        }
        if (sameSuitTarget != null) {
            return moveTableauToTableau(state, selection.col, selection.cardIndex, sameSuitTarget)
        }

        // 2. Next prefer any non-empty compatible column
        val anyNonEmptyTarget = state.tableau.indices.firstOrNull { col ->
            col != selection.col &&
                state.tableau[col].isNotEmpty() &&
                canPlaceOnTableau(movingLead, state.tableau[col])
        }
        if (anyNonEmptyTarget != null) {
            return moveTableauToTableau(state, selection.col, selection.cardIndex, anyNonEmptyTarget)
        }

        // 3. Finally allow moving to an empty column if it frees cards underneath
        if (selection.cardIndex > 0) {
            val emptyTarget = state.tableau.indices.firstOrNull { col ->
                col != selection.col && state.tableau[col].isEmpty()
            }
            if (emptyTarget != null) {
                return moveTableauToTableau(state, selection.col, selection.cardIndex, emptyTarget)
            }
        }
        return null
    }

    fun isStockDealBlockedByEmptyColumn(state: SpiderGameState): Boolean {
        if (state.stock.isEmpty()) return false
        val totalTableauCards = state.tableau.sumOf { it.size }
        return totalTableauCards >= state.tableau.size && state.tableau.any { it.isEmpty() }
    }

    fun canDealFromStock(state: SpiderGameState): Boolean {
        return state.stock.isNotEmpty() && !isStockDealBlockedByEmptyColumn(state)
    }

    fun dealFromStock(state: SpiderGameState): SpiderGameState? {
        if (!canDealFromStock(state)) return null
        val dealCount = minOf(state.tableau.size, state.stock.size)
        val dealtCards = state.stock.takeLast(dealCount).reversed()
        val remainingStock = state.stock.dropLast(dealCount)

        val newTableau = state.tableau.mapIndexed { col, pile ->
            if (col < dealtCards.size) {
                pile + dealtCards[col].withFaceUp(true)
            } else {
                pile
            }
        }

        return extractCompletedRuns(
            state.copy(
                tableau = newTableau,
                stock = remainingStock,
                moves = state.moves + 1,
                score = (state.score - 1).coerceAtLeast(0)
            )
        )
    }

    /**
     * Removes any completed King..Ace same-suit runs from the bottom of tableau columns,
     * exposes the newly uncovered card (if any), and awards +100 score per completed run.
     */
    fun extractCompletedRuns(state: SpiderGameState): SpiderGameState {
        val updatedTableau = state.tableau.toMutableList()
        val newlyCompleted = mutableListOf<Suit>()

        for (col in updatedTableau.indices) {
            var pile = updatedTableau[col]
            while (pile.size >= 13) {
                val tailStart = pile.size - 13
                val tail = pile.subList(tailStart, pile.size)
                val expectedSuit = tail.first().suit
                val isCompleteSuitRun = tail.indices.all { offset ->
                    val c = tail[offset]
                    c.isFaceUp &&
                        c.suit == expectedSuit &&
                        c.rank.value == Rank.KING.value - offset
                }
                if (!isCompleteSuitRun) break

                newlyCompleted.add(expectedSuit)
                val trimmed = pile.subList(0, tailStart).toMutableList()
                if (trimmed.isNotEmpty() && !trimmed.last().isFaceUp) {
                    trimmed[trimmed.lastIndex] = trimmed.last().withFaceUp(true)
                }
                pile = trimmed.toList()
            }
            updatedTableau[col] = pile
        }

        if (newlyCompleted.isEmpty()) return state

        return state.copy(
            tableau = updatedTableau.toList(),
            completedSuits = state.completedSuits + newlyCompleted,
            score = state.score + newlyCompleted.size * 100
        )
    }

    data class SpiderAutoMove(
        val sourceCol: Int,
        val cardIndex: Int,
        val targetCol: Int
    )

    private fun isEligibleForAutoComplete(state: SpiderGameState): Boolean {
        if (state.isWon || state.stock.isNotEmpty()) return false
        if (state.tableau.none { it.isNotEmpty() }) return false
        return state.tableau.all { col -> col.all { it.isFaceUp } }
    }

    private fun tailRunStart(pile: List<SpiderCard>): Int {
        var idx = pile.lastIndex
        while (idx > 0) {
            val prev = pile[idx - 1]
            val curr = pile[idx]
            if (prev.isFaceUp && curr.isFaceUp && prev.suit == curr.suit && prev.rank.value == curr.rank.value + 1) {
                idx--
            } else {
                break
            }
        }
        return idx
    }

    private fun canonicalAutoKey(state: SpiderGameState): String {
        val cols = ArrayList<String>(state.tableau.size)
        for (pile in state.tableau) {
            if (pile.isEmpty()) continue
            val sb = StringBuilder(pile.size * 2)
            for (c in pile) {
                sb.append(('A'.code + c.suit.ordinal).toChar())
                sb.append(('a'.code + c.rank.value).toChar())
            }
            cols.add(sb.toString())
        }
        cols.sort()
        return buildString {
            append(state.completedSuits.size)
            append('|')
            for (c in cols) {
                append(c)
                append(',')
            }
        }
    }

    private fun sameSuitMergeCandidates(state: SpiderGameState): List<SpiderAutoMove> {
        val candidates = mutableListOf<Pair<SpiderAutoMove, Int>>()
        for (srcCol in state.tableau.indices) {
            val srcPile = state.tableau[srcCol]
            if (srcPile.isEmpty()) continue
            val srcStart = tailRunStart(srcPile)
            val srcLen = srcPile.size - srcStart
            val lead = srcPile[srcStart]
            val exposedCard = if (srcStart > 0) srcPile[srcStart - 1] else null

            for (dstCol in state.tableau.indices) {
                if (dstCol == srcCol) continue
                val dstPile = state.tableau[dstCol]
                if (dstPile.isEmpty()) continue
                val dstStart = tailRunStart(dstPile)
                val dstLen = dstPile.size - dstStart
                val dstTop = dstPile.last()
                if (dstTop.suit == lead.suit && dstTop.rank.value == lead.rank.value + 1) {
                    val completesRun = srcLen + dstLen == 13
                    val emptiesCol = srcStart == 0
                    val exposesHelpful = exposedCard != null && exposedCard.isFaceUp && state.tableau.indices.any { other ->
                        if (other == srcCol || other == dstCol) return@any false
                        val otherPile = state.tableau[other]
                        if (otherPile.isEmpty()) return@any false
                        val otherTop = otherPile.last()
                        val otherLead = otherPile[tailRunStart(otherPile)]
                        (otherTop.isFaceUp &&
                            otherTop.suit == exposedCard.suit &&
                            otherTop.rank.value == exposedCard.rank.value + 1) ||
                            (otherLead.isFaceUp &&
                                otherLead.suit == exposedCard.suit &&
                                otherLead.rank.value == exposedCard.rank.value - 1)
                    }
                    // Score prioritizes completing a full 13-card run, then extending the longest run,
                    // emptying a column, or uncovering a same-suit link.
                    val score = (if (completesRun) 1_000_000 else 0) +
                        (if (emptiesCol) 10_000 else 0) +
                        (if (exposesHelpful) 5_000 else 0) +
                        dstLen * 100 +
                        lead.rank.value
                    candidates.add(SpiderAutoMove(srcCol, srcStart, dstCol) to score)
                }
            }
        }
        return candidates
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun unblockCandidates(state: SpiderGameState): List<SpiderAutoMove> {
        val candidates = mutableListOf<Pair<SpiderAutoMove, Int>>()
        val firstEmptyCol = state.tableau.indexOfFirst { it.isEmpty() }

        for (srcCol in state.tableau.indices) {
            val srcPile = state.tableau[srcCol]
            if (srcPile.isEmpty()) continue
            val srcStart = tailRunStart(srcPile)
            if (srcStart == 0) continue // Whole column is already a single clean run.
            val lead = srcPile[srcStart]
            val exposed = srcPile[srcStart - 1]
            val exposesSameSuit = state.tableau.indices.any { other ->
                other != srcCol && state.tableau[other].isNotEmpty() && run {
                    val otherPile = state.tableau[other]
                    val otherTop = otherPile.last()
                    val otherTailLead = otherPile[tailRunStart(otherPile)]
                    (otherTop.suit == exposed.suit && otherTop.rank.value == exposed.rank.value + 1) ||
                        (otherTailLead.suit == exposed.suit && otherTailLead.rank.value == exposed.rank.value - 1)
                }
            }

            if (firstEmptyCol >= 0) {
                val score = (if (exposesSameSuit) 20_000 else 1_000) + exposed.rank.value
                candidates.add(SpiderAutoMove(srcCol, srcStart, firstEmptyCol) to score)
            }

            for (dstCol in state.tableau.indices) {
                if (dstCol == srcCol) continue
                val dstPile = state.tableau[dstCol]
                if (dstPile.isEmpty()) continue
                val dstTop = dstPile.last()
                if (dstTop.suit != lead.suit && dstTop.rank.value == lead.rank.value + 1) {
                    val score = (if (exposesSameSuit) 15_000 else 500) + exposed.rank.value
                    candidates.add(SpiderAutoMove(srcCol, srcStart, dstCol) to score)
                }
            }
        }
        return candidates
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /**
     * Finds a deterministic winning sequence of legal moves once the stock is empty and every
     * tableau card is face-up. Phase 1 tries greedy same-suit tail merges (handling clean
     * columns and stacked runs with zero backtracking); Phase 2 runs a tightly bounded DFS with
     * canonical state deduplication to handle short unblocking moves.
     */
    fun findAutoCompletePlan(state: SpiderGameState): List<SpiderAutoMove>? {
        if (!isEligibleForAutoComplete(state)) return null

        // Phase 1: fast greedy same-suit tail merges.
        var sim = state
        val greedyPlan = mutableListOf<SpiderAutoMove>()
        val greedyVisited = HashSet<String>()
        greedyVisited.add(canonicalAutoKey(sim))
        while (!sim.isWon && greedyPlan.size < 48) {
            val move = sameSuitMergeCandidates(sim).firstOrNull() ?: break
            val next = moveTableauToTableau(sim, move.sourceCol, move.cardIndex, move.targetCol) ?: break
            val key = canonicalAutoKey(next)
            if (!greedyVisited.add(key)) break
            greedyPlan.add(move)
            sim = next
        }
        if (sim.isWon) return greedyPlan

        // Phase 2: bounded DFS allowing unblocking moves (to empty columns or compatible suits).
        val maxNodes = 350
        val maxDepth = 40
        var nodesVisited = 0
        val visited = HashSet<String>()
        val path = ArrayList<SpiderAutoMove>()

        fun dfs(curr: SpiderGameState, depth: Int): Boolean {
            if (curr.isWon) return true
            if (depth >= maxDepth || nodesVisited >= maxNodes) return false
            nodesVisited++

            val key = canonicalAutoKey(curr)
            if (!visited.add(key)) return false

            val sameSuit = sameSuitMergeCandidates(curr)
            val completingMove = sameSuit.firstOrNull { move ->
                val srcLen = curr.tableau[move.sourceCol].size - move.cardIndex
                val dstStart = tailRunStart(curr.tableau[move.targetCol])
                val dstLen = curr.tableau[move.targetCol].size - dstStart
                srcLen + dstLen == 13
            }

            val orderedMoves = if (completingMove != null) {
                listOf(completingMove)
            } else {
                sameSuit + unblockCandidates(curr)
            }

            for (move in orderedMoves) {
                val next = moveTableauToTableau(curr, move.sourceCol, move.cardIndex, move.targetCol)
                    ?: continue
                path.add(move)
                if (dfs(next, depth + 1)) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }

        return if (dfs(state, 0)) path.toList() else null
    }

    /**
     * Returns true when the stock is empty, every tableau card is face-up, and the board can be
     * provably finished automatically by a short sequence of legal Spider moves.
     */
    fun canAutoComplete(state: SpiderGameState): Boolean {
        return findAutoCompletePlan(state) != null
    }

    /**
     * Performs the next step along the computed auto-finish plan toward winning.
     */
    fun stepAutoComplete(state: SpiderGameState): SpiderGameState? {
        val move = findAutoCompletePlan(state)?.firstOrNull() ?: return null
        return moveTableauToTableau(state, move.sourceCol, move.cardIndex, move.targetCol)
    }
}
