package com.example.spider

import com.example.cards.CardPlayabilityStatus
import java.util.PriorityQueue

internal object SpiderDeadlockChecker {

    private fun encode(card: SpiderCard): Int = (card.suit.ordinal shl 4) or card.rank.value
    private fun suitOf(code: Int): Int = code ushr 4
    private fun rankOf(code: Int): Int = code and 0xF

    private fun isValidMovableRun(up: IntArray, startIdx: Int): Boolean {
        for (i in startIdx until up.lastIndex) {
            val cur = up[i]
            val next = up[i + 1]
            if (suitOf(cur) != suitOf(next) || rankOf(next) != rankOf(cur) - 1) return false
        }
        return true
    }

    private fun stateKey(completedCount: Int, faceDown: IntArray, faceUp: Array<IntArray>): Long {
        val colHashes = LongArray(10)
        for (c in 0 until 10) {
            var h = -0x340d631b7bdddcdbL
            h = (h xor (faceDown[c].toLong() shl 8)) * 0x100000001b3L
            val up = faceUp[c]
            h = (h xor (up.size.toLong() + 100L)) * 0x100000001b3L
            for (v in up) {
                h = (h xor v.toLong()) * 0x100000001b3L
            }
            colHashes[c] = h
        }
        colHashes.sort()
        var h = 0x517cc1b727220a95L xor completedCount.toLong()
        for (i in 0 until 10) {
            h = h xor (colHashes[i] + -0x61c8864680b583ebL + (h shl 6) + (h ushr 2))
        }
        return h
    }

    private fun stripCompletedRuns(
        faceDown: IntArray,
        faceUp: Array<IntArray>,
        completedRef: IntArray
    ): Boolean {
        var changed = true
        while (changed) {
            changed = false
            for (c in 0 until 10) {
                val up = faceUp[c]
                if (up.size >= 13) {
                    val start = up.size - 13
                    val s = suitOf(up[start])
                    var complete = true
                    for (k in 0 until 13) {
                        val code = up[start + k]
                        if (suitOf(code) != s || rankOf(code) != 13 - k) {
                            complete = false
                            break
                        }
                    }
                    if (complete) {
                        completedRef[0]++
                        faceUp[c] = up.copyOf(start)
                        // Uncovering a face-down card means the player still has meaningful progress!
                        if (start == 0 && faceDown[c] > 0) return true
                        changed = true
                    }
                }
            }
        }
        return false
    }

    private fun scoreState(completed: Int, faceUp: Array<IntArray>, depth: Int): Int {
        var sameSuitPairs = 0
        var emptyCols = 0
        for (c in 0 until 10) {
            val up = faceUp[c]
            if (up.isEmpty()) {
                emptyCols++
                continue
            }
            for (i in 0 until up.lastIndex) {
                val a = up[i]
                val b = up[i + 1]
                if (suitOf(a) == suitOf(b) && rankOf(b) == rankOf(a) - 1) {
                    sameSuitPairs++
                }
            }
        }
        return completed * 1000 + sameSuitPairs * 25 + emptyCols * 40 - depth * 4
    }

    private class Node(
        val completed: Int,
        val faceDown: IntArray,
        val faceUp: Array<IntArray>,
        val depth: Int,
        val score: Int
    ) : Comparable<Node> {
        override fun compareTo(other: Node): Int = other.score.compareTo(score)
    }

    /**
     * Spoiler-free deadlock checker for Spider Solitaire.
     * - While stock is non-empty, dealing is always reachable (by pigeonhole principle, any empty
     *   column can be filled when >= 10 tableau cards remain).
     * - When stock is empty, explores legal moves with canonical column deduplication.
     *   Returns [CardPlayabilityStatus.PLAYABLE] immediately if a win OR uncovering any face-down
     *   card is reachable; [CardPlayabilityStatus.NO_MORE_MOVES] only when the entire reachable
     *   subgraph is exhausted without progress; [CardPlayabilityStatus.UNKNOWN] if budget runs out.
     */
    fun checkPlayability(
        state: SpiderGameState,
        maxExpandedStates: Int = 2500
    ): CardPlayabilityStatus {
        if (state.isWon) return CardPlayabilityStatus.PLAYABLE
        if (state.stock.isNotEmpty()) return CardPlayabilityStatus.PLAYABLE

        val initCompleted = state.completedSuits.size
        val initFaceDown = IntArray(10) { c -> state.tableau.getOrNull(c)?.count { !it.isFaceUp } ?: 0 }
        val initFaceUp = Array(10) { c ->
            val up = state.tableau.getOrNull(c)?.filter { it.isFaceUp } ?: emptyList()
            IntArray(up.size) { i -> encode(up[i]) }
        }

        val initCompletedRef = intArrayOf(initCompleted)
        if (stripCompletedRuns(initFaceDown, initFaceUp, initCompletedRef)) {
            return CardPlayabilityStatus.PLAYABLE
        }
        if (initCompletedRef[0] >= 8) return CardPlayabilityStatus.PLAYABLE

        val visited = HashSet<Long>(maxExpandedStates * 2)
        val queue = PriorityQueue<Node>(256)
        visited.add(stateKey(initCompletedRef[0], initFaceDown, initFaceUp))
        queue.add(
            Node(
                completed = initCompletedRef[0],
                faceDown = initFaceDown,
                faceUp = initFaceUp,
                depth = 0,
                score = scoreState(initCompletedRef[0], initFaceUp, 0)
            )
        )

        var expanded = 0
        while (queue.isNotEmpty() && expanded < maxExpandedStates) {
            val cur = queue.poll() ?: break
            expanded++

            val firstEmptyCol = (0 until 10).firstOrNull { cur.faceDown[it] == 0 && cur.faceUp[it].isEmpty() } ?: -1

            for (src in 0 until 10) {
                val sUp = cur.faceUp[src]
                if (sUp.isEmpty()) continue

                for (startIdx in sUp.indices) {
                    if (!isValidMovableRun(sUp, startIdx)) continue
                    val lead = sUp[startIdx]
                    val leadRank = rankOf(lead)
                    val movesWholeFaceUp = startIdx == 0

                    // If moving this run uncovers a face-down card, progress is guaranteed without peeking!
                    val uncoversFaceDown = movesWholeFaceUp && cur.faceDown[src] > 0

                    // Try moving onto any compatible non-empty column
                    for (dst in 0 until 10) {
                        if (dst == src) continue
                        val dUp = cur.faceUp[dst]
                        if (dUp.isEmpty()) continue
                        if (rankOf(dUp.last()) != leadRank + 1) continue

                        if (uncoversFaceDown) return CardPlayabilityStatus.PLAYABLE

                        val nfd = cur.faceDown.copyOf()
                        val nfu = cur.faceUp.copyOf()
                        val runLen = sUp.size - startIdx
                        val newDst = IntArray(dUp.size + runLen)
                        dUp.copyInto(newDst)
                        sUp.copyInto(newDst, destinationOffset = dUp.size, startIndex = startIdx)
                        nfu[src] = if (startIdx == 0) IntArray(0) else sUp.copyOf(startIdx)
                        nfu[dst] = newDst

                        val cRef = intArrayOf(cur.completed)
                        if (stripCompletedRuns(nfd, nfu, cRef)) return CardPlayabilityStatus.PLAYABLE
                        if (cRef[0] >= 8) return CardPlayabilityStatus.PLAYABLE

                        val key = stateKey(cRef[0], nfd, nfu)
                        if (visited.add(key)) {
                            val nd = cur.depth + 1
                            queue.add(Node(cRef[0], nfd, nfu, nd, scoreState(cRef[0], nfu, nd)))
                        }
                    }

                    // Try moving onto one canonical empty column (skip moving a whole face-down-free column)
                    if (firstEmptyCol >= 0 && (!movesWholeFaceUp || cur.faceDown[src] > 0)) {
                        if (uncoversFaceDown) return CardPlayabilityStatus.PLAYABLE

                        val nfd = cur.faceDown.copyOf()
                        val nfu = cur.faceUp.copyOf()
                        nfu[src] = sUp.copyOf(startIdx)
                        nfu[firstEmptyCol] = sUp.copyOfRange(startIdx, sUp.size)

                        val cRef = intArrayOf(cur.completed)
                        if (stripCompletedRuns(nfd, nfu, cRef)) return CardPlayabilityStatus.PLAYABLE
                        if (cRef[0] >= 8) return CardPlayabilityStatus.PLAYABLE

                        val key = stateKey(cRef[0], nfd, nfu)
                        if (visited.add(key)) {
                            val nd = cur.depth + 1
                            queue.add(Node(cRef[0], nfd, nfu, nd, scoreState(cRef[0], nfu, nd)))
                        }
                    }
                }
            }
        }

        return if (queue.isEmpty()) {
            CardPlayabilityStatus.NO_MORE_MOVES
        } else {
            CardPlayabilityStatus.UNKNOWN
        }
    }
}
