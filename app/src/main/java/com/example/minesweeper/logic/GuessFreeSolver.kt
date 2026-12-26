package com.example.minesweeper.logic

/**
 * Validates whether a Minesweeper board can be 100% solved purely through logic
 * (no guessing required) starting from the initial opened cell.
 */
class GuessFreeSolver(
    private val rows: Int,
    private val cols: Int,
    private val totalMines: Int,
    private val mineGrid: Array<BooleanArray>
) {
    data class SolveReport(
        val isSolved: Boolean,
        val revealedSafeCount: Int,
        val totalSafeCells: Int,
        val frontierUnrevealed: List<Pair<Int, Int>>,
        val nonFrontierUnrevealed: List<Pair<Int, Int>>
    )

    // 0 = UNREVEALED, 1 = REVEALED, 2 = FLAGGED_MINE
    private val state = Array(rows) { IntArray(cols) }
    private val adjacentMines = Array(rows) { IntArray(cols) }

    init {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!mineGrid[r][c]) {
                    var count = 0
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            if (dr == 0 && dc == 0) continue
                            val nr = r + dr
                            val nc = c + dc
                            if (nr in 0 until rows && nc in 0 until cols && mineGrid[nr][nc]) {
                                count++
                            }
                        }
                    }
                    adjacentMines[r][c] = count
                }
            }
        }
    }

    /**
     * Checks if all safe cells can be logically deduced and revealed.
     */
    fun isSolvable(startRow: Int, startCol: Int): Boolean {
        return solveReport(startRow, startCol).isSolved
    }

    fun solveReport(startRow: Int, startCol: Int): SolveReport {
        val totalSafeCells = (rows * cols) - totalMines
        if (mineGrid[startRow][startCol]) {
            return SolveReport(
                isSolved = false,
                revealedSafeCount = 0,
                totalSafeCells = totalSafeCells,
                frontierUnrevealed = emptyList(),
                nonFrontierUnrevealed = emptyList()
            )
        }

        // Reset state in case solveReport is called
        for (r in 0 until rows) {
            state[r].fill(0)
        }

        // First click opening
        revealCell(startRow, startCol)
        var revealedSafeCount = countRevealed()

        var progress = true
        while (progress && revealedSafeCount < totalSafeCells) {
            progress = false

            // Step 1: Single-cell direct deductions
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (state[r][c] != 1) continue
                    val targetMines = adjacentMines[r][c]
                    if (targetMines == 0) continue

                    val unrevealed = mutableListOf<Pair<Int, Int>>()
                    var flagged = 0

                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            if (dr == 0 && dc == 0) continue
                            val nr = r + dr
                            val nc = c + dc
                            if (nr in 0 until rows && nc in 0 until cols) {
                                when (state[nr][nc]) {
                                    0 -> unrevealed.add(nr to nc)
                                    2 -> flagged++
                                }
                            }
                        }
                    }

                    if (unrevealed.isEmpty()) continue

                    val remainingMinesNeeded = targetMines - flagged

                    // Rule 1: Remaining unrevealed neighbors must all be mines
                    if (unrevealed.size == remainingMinesNeeded) {
                        for ((ur, uc) in unrevealed) {
                            if (state[ur][uc] == 0) {
                                state[ur][uc] = 2
                                progress = true
                            }
                        }
                    }
                    // Rule 2: All required mines are flagged; all other neighbors are safe
                    else if (remainingMinesNeeded == 0) {
                        for ((ur, uc) in unrevealed) {
                            if (state[ur][uc] == 0) {
                                revealCell(ur, uc)
                                progress = true
                            }
                        }
                    }
                }
            }

            if (progress) {
                revealedSafeCount = countRevealed()
                continue
            }

            // Step 2: Generalized pairwise overlap/subset reduction between frontier clues
            val frontier = mutableListOf<Triple<Int, Int, Int>>()
            val frontierNeighbors = mutableMapOf<Pair<Int, Int>, Set<Pair<Int, Int>>>()

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (state[r][c] == 1 && adjacentMines[r][c] > 0) {
                        val unrevealed = mutableSetOf<Pair<Int, Int>>()
                        var flagged = 0
                        for (dr in -1..1) {
                            for (dc in -1..1) {
                                if (dr == 0 && dc == 0) continue
                                val nr = r + dr
                                val nc = c + dc
                                if (nr in 0 until rows && nc in 0 until cols) {
                                    when (state[nr][nc]) {
                                        0 -> unrevealed.add(nr to nc)
                                        2 -> flagged++
                                    }
                                }
                            }
                        }
                        if (unrevealed.isNotEmpty()) {
                            val rem = adjacentMines[r][c] - flagged
                            frontier.add(Triple(r, c, rem))
                            frontierNeighbors[r to c] = unrevealed
                        }
                    }
                }
            }

            for (i in 0 until frontier.size) {
                val (r1, c1, rem1) = frontier[i]
                val set1 = frontierNeighbors[r1 to c1] ?: continue

                for (j in i + 1 until frontier.size) {
                    val (r2, c2, rem2) = frontier[j]
                    val set2 = frontierNeighbors[r2 to c2] ?: continue
                    if (set1.none { it in set2 }) continue

                    val only2 = set2 - set1
                    val only1 = set1 - set2

                    if (only2.isNotEmpty() && rem2 - rem1 == only2.size) {
                        for ((mr, mc) in only2) {
                            if (state[mr][mc] == 0) {
                                state[mr][mc] = 2
                                progress = true
                            }
                        }
                        for ((sr, sc) in only1) {
                            if (state[sr][sc] == 0) {
                                revealCell(sr, sc)
                                progress = true
                            }
                        }
                    } else if (only1.isNotEmpty() && rem1 - rem2 == only1.size) {
                        for ((mr, mc) in only1) {
                            if (state[mr][mc] == 0) {
                                state[mr][mc] = 2
                                progress = true
                            }
                        }
                        for ((sr, sc) in only2) {
                            if (state[sr][sc] == 0) {
                                revealCell(sr, sc)
                                progress = true
                            }
                        }
                    }
                }
                if (progress) break
            }

            if (progress) {
                revealedSafeCount = countRevealed()
                continue
            }

            // Step 3: Exact small-component coupled constraint solver (Tank)
            var totalFlagged = 0
            val allUnrevealed = mutableListOf<Pair<Int, Int>>()
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    when (state[r][c]) {
                        2 -> totalFlagged++
                        0 -> allUnrevealed.add(r to c)
                    }
                }
            }
            val remainingMinesTotal = totalMines - totalFlagged

            if (frontier.isNotEmpty()) {
                progress = solveFrontierComponents(
                    frontier = frontier,
                    frontierNeighbors = frontierNeighbors,
                    remainingMinesTotal = remainingMinesTotal,
                    totalUnrevealedCount = allUnrevealed.size
                )
                if (progress) {
                    revealedSafeCount = countRevealed()
                    continue
                }
            }

            // Step 4: Global remaining mine count deduction
            if (remainingMinesTotal == 0 && allUnrevealed.isNotEmpty()) {
                for ((ur, uc) in allUnrevealed) {
                    revealCell(ur, uc)
                    progress = true
                }
            } else if (remainingMinesTotal == allUnrevealed.size && allUnrevealed.isNotEmpty()) {
                for ((ur, uc) in allUnrevealed) {
                    state[ur][uc] = 2
                    progress = true
                }
            }

            if (progress) {
                revealedSafeCount = countRevealed()
            }
        }

        val frontierCells = mutableSetOf<Pair<Int, Int>>()
        val nonFrontierCells = mutableListOf<Pair<Int, Int>>()
        if (revealedSafeCount < totalSafeCells) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (state[r][c] != 0) continue
                    var touchesRevealed = false
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            if (dr == 0 && dc == 0) continue
                            val nr = r + dr
                            val nc = c + dc
                            if (nr in 0 until rows && nc in 0 until cols && state[nr][nc] == 1) {
                                touchesRevealed = true
                                break
                            }
                        }
                        if (touchesRevealed) break
                    }
                    if (touchesRevealed) {
                        frontierCells.add(r to c)
                    } else {
                        nonFrontierCells.add(r to c)
                    }
                }
            }
        }

        return SolveReport(
            isSolved = revealedSafeCount == totalSafeCells,
            revealedSafeCount = revealedSafeCount,
            totalSafeCells = totalSafeCells,
            frontierUnrevealed = frontierCells.toList(),
            nonFrontierUnrevealed = nonFrontierCells
        )
    }

    private fun solveFrontierComponents(
        frontier: List<Triple<Int, Int, Int>>,
        frontierNeighbors: Map<Pair<Int, Int>, Set<Pair<Int, Int>>>,
        remainingMinesTotal: Int,
        totalUnrevealedCount: Int
    ): Boolean {
        val varToClues = mutableMapOf<Pair<Int, Int>, MutableList<Int>>()
        frontier.forEachIndexed { clueIdx, (r, c, _) ->
            val neighbors = frontierNeighbors[r to c].orEmpty()
            for (cell in neighbors) {
                varToClues.getOrPut(cell) { mutableListOf() }.add(clueIdx)
            }
        }

        val visitedVars = mutableSetOf<Pair<Int, Int>>()
        var deducedAny = false

        for (startVar in varToClues.keys) {
            if (!visitedVars.add(startVar)) continue

            val compVars = mutableListOf<Pair<Int, Int>>()
            val compClues = mutableSetOf<Int>()
            val queue = ArrayDeque<Pair<Int, Int>>()
            queue.add(startVar)

            while (queue.isNotEmpty()) {
                val cell = queue.removeFirst()
                compVars.add(cell)
                for (clueIdx in varToClues[cell].orEmpty()) {
                    if (compClues.add(clueIdx)) {
                        val (cr, cc, _) = frontier[clueIdx]
                        for (n in frontierNeighbors[cr to cc].orEmpty()) {
                            if (visitedVars.add(n)) {
                                queue.add(n)
                            }
                        }
                    }
                }
            }

            if (compVars.size > 16 || compVars.isEmpty()) continue

            val varIndex = compVars.withIndex().associate { (idx, cell) -> cell to idx }
            val clueConstraints = compClues.map { clueIdx ->
                val (cr, cc, rem) = frontier[clueIdx]
                val indices = frontierNeighbors[cr to cc].orEmpty().map { varIndex.getValue(it) }.toIntArray()
                indices to rem
            }

            // Order variables by degree (most constrained first) for fast pruning
            val orderedVars = (compVars.indices).sortedByDescending { idx ->
                clueConstraints.count { (indices, _) -> idx in indices }
            }.toIntArray()

            val n = compVars.size
            val assign = IntArray(n) { -1 }
            val canBeSafe = BooleanArray(n)
            val canBeMine = BooleanArray(n)
            var solutionsFound = 0
            var aborted = false
            var nodesVisited = 0
            val maxNodes = 4096
            val coversAllUnrevealed = n == totalUnrevealedCount
            val outsideCount = totalUnrevealedCount - n

            fun constraintsPartialOk(): Boolean {
                for ((indices, target) in clueConstraints) {
                    var mines = 0
                    var unknowns = 0
                    for (idx in indices) {
                        when (assign[idx]) {
                            1 -> mines++
                            -1 -> unknowns++
                        }
                    }
                    if (mines > target || mines + unknowns < target) return false
                }
                return true
            }

            fun backtrack(depth: Int, minesSoFar: Int) {
                if (aborted) return
                nodesVisited++
                if (nodesVisited > maxNodes) {
                    aborted = true
                    return
                }
                if (minesSoFar > remainingMinesTotal) return
                val remainingVars = n - depth
                if (coversAllUnrevealed && minesSoFar + remainingVars < remainingMinesTotal) return
                if (!coversAllUnrevealed && minesSoFar + remainingVars + outsideCount < remainingMinesTotal) return

                if (depth == n) {
                    if (constraintsPartialOk()) {
                        solutionsFound++
                        for (i in 0 until n) {
                            if (assign[i] == 1) canBeMine[i] = true else canBeSafe[i] = true
                        }
                    }
                    return
                }

                val varIdx = orderedVars[depth]
                // Try 0 (safe) and 1 (mine)
                assign[varIdx] = 0
                if (constraintsPartialOk()) {
                    backtrack(depth + 1, minesSoFar)
                }
                assign[varIdx] = 1
                if (constraintsPartialOk()) {
                    backtrack(depth + 1, minesSoFar + 1)
                }
                assign[varIdx] = -1
            }

            backtrack(0, 0)
            if (aborted || solutionsFound == 0) continue

            for (i in 0 until n) {
                val (vr, vc) = compVars[i]
                if (state[vr][vc] != 0) continue
                if (canBeMine[i] && !canBeSafe[i]) {
                    state[vr][vc] = 2
                    deducedAny = true
                } else if (canBeSafe[i] && !canBeMine[i]) {
                    revealCell(vr, vc)
                    deducedAny = true
                }
            }
            if (deducedAny) return true
        }

        return deducedAny
    }

    private fun revealCell(r: Int, c: Int) {
        if (state[r][c] != 0) return
        state[r][c] = 1

        if (adjacentMines[r][c] == 0) {
            val queue = ArrayDeque<Pair<Int, Int>>()
            queue.add(r to c)

            while (queue.isNotEmpty()) {
                val (currR, currC) = queue.removeFirst()
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val nr = currR + dr
                        val nc = currC + dc
                        if (nr in 0 until rows && nc in 0 until cols && state[nr][nc] == 0) {
                            state[nr][nc] = 1
                            if (adjacentMines[nr][nc] == 0) {
                                queue.add(nr to nc)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun countRevealed(): Int {
        var count = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (state[r][c] == 1) count++
            }
        }
        return count
    }
}
