package com.example.nonogram

object NonogramEngine {

    fun computeLineClues(line: List<Boolean>): List<Int> {
        val runs = mutableListOf<Int>()
        var currentRun = 0
        for (filled in line) {
            if (filled) {
                currentRun++
            } else if (currentRun > 0) {
                runs.add(currentRun)
                currentRun = 0
            }
        }
        if (currentRun > 0) {
            runs.add(currentRun)
        }
        return if (runs.isEmpty()) listOf(0) else runs
    }

    fun computeAllClues(solution: List<List<Boolean>>): Pair<List<List<Int>>, List<List<Int>>> {
        val size = solution.size
        val rowClues = solution.map { computeLineClues(it) }
        val colClues = List(size) { col ->
            computeLineClues(List(size) { row -> solution[row][col] })
        }
        return rowClues to colClues
    }

    fun isPuzzleSolved(
        solution: List<List<Boolean>>,
        playerGrid: List<List<NonogramCellState>>
    ): Boolean {
        if (solution.isEmpty() || playerGrid.size != solution.size) return false
        for (r in solution.indices) {
            val solRow = solution[r]
            val playerRow = playerGrid[r]
            if (playerRow.size != solRow.size) return false
            for (c in solRow.indices) {
                val isFilled = playerRow[c] == NonogramCellState.FILLED
                if (isFilled != solRow[c]) return false
            }
        }
        return true
    }

    fun countRemainingFilledCells(
        solution: List<List<Boolean>>,
        playerGrid: List<List<NonogramCellState>>
    ): Int {
        var remaining = 0
        for (r in solution.indices) {
            for (c in solution[r].indices) {
                if (solution[r][c] && playerGrid[r][c] != NonogramCellState.FILLED) {
                    remaining++
                }
            }
        }
        return remaining
    }

    fun resolveStrokeAction(
        tool: NonogramTool,
        startCell: NonogramCellState
    ): NonogramStrokeAction? = when (tool) {
        NonogramTool.FILL -> when (startCell) {
            NonogramCellState.EMPTY -> NonogramStrokeAction.FILL
            NonogramCellState.FILLED -> NonogramStrokeAction.CLEAR_FILL
            NonogramCellState.CROSSED -> NonogramStrokeAction.CLEAR_CROSS
        }
        NonogramTool.CROSS -> when (startCell) {
            NonogramCellState.EMPTY -> NonogramStrokeAction.CROSS
            NonogramCellState.CROSSED -> NonogramStrokeAction.CLEAR_CROSS
            NonogramCellState.FILLED -> null
        }
    }

    data class StrokeCellOutcome(
        val targetCell: NonogramCellState,
        val isMistake: Boolean = false
    )

    fun resolveStrokeCellOutcome(
        action: NonogramStrokeAction,
        currentCell: NonogramCellState,
        isSolutionCell: Boolean,
        checkMistakes: Boolean
    ): StrokeCellOutcome? = when (action) {
        NonogramStrokeAction.FILL -> {
            if (currentCell != NonogramCellState.EMPTY) null
            else if (checkMistakes && !isSolutionCell) {
                StrokeCellOutcome(targetCell = NonogramCellState.CROSSED, isMistake = true)
            } else {
                StrokeCellOutcome(targetCell = NonogramCellState.FILLED, isMistake = false)
            }
        }
        NonogramStrokeAction.CROSS -> {
            if (currentCell != NonogramCellState.EMPTY) null
            else StrokeCellOutcome(targetCell = NonogramCellState.CROSSED)
        }
        NonogramStrokeAction.CLEAR_FILL -> {
            if (currentCell != NonogramCellState.FILLED) null
            else StrokeCellOutcome(targetCell = NonogramCellState.EMPTY)
        }
        NonogramStrokeAction.CLEAR_CROSS -> {
            if (currentCell != NonogramCellState.CROSSED) null
            else StrokeCellOutcome(targetCell = NonogramCellState.EMPTY)
        }
    }

    fun isLineCompleteCorrectly(
        solutionLine: List<Boolean>,
        playerLine: List<NonogramCellState>
    ): Boolean {
        if (solutionLine.size != playerLine.size) return false
        for (i in solutionLine.indices) {
            val isFilled = playerLine[i] == NonogramCellState.FILLED
            if (isFilled != solutionLine[i]) return false
        }
        return true
    }

    /**
     * Marks which clues in a line are currently satisfied:
     * - For a [0] clue: satisfied when there are no FILLED cells and every cell is CROSSED.
     * - When the player's FILLED runs in the line match [clues] exactly: all clues are satisfied.
     * - Otherwise: edge-anchored runs sealed by the board edge or a CROSSED cell from both ends
     *   mark their matching prefix/suffix clues as satisfied.
     */
    fun computeSatisfiedClues(
        clues: List<Int>,
        playerLine: List<NonogramCellState>
    ): List<NonogramClueToken> {
        if (clues == listOf(0)) {
            val allCrossed = playerLine.all { it == NonogramCellState.CROSSED }
            return listOf(NonogramClueToken(0, isSatisfied = allCrossed))
        }

        val playerRuns = computeLineClues(playerLine.map { it == NonogramCellState.FILLED })
        if (playerRuns == clues) {
            return clues.map { NonogramClueToken(it, isSatisfied = true) }
        }

        val satisfied = BooleanArray(clues.size)

        // Prefix scan: scan from start while every cell is CROSSED or part of a sealed FILLED run
        var clueIdx = 0
        var i = 0
        while (i < playerLine.size && clueIdx < clues.size) {
            when (playerLine[i]) {
                NonogramCellState.CROSSED -> i++
                NonogramCellState.EMPTY -> break
                NonogramCellState.FILLED -> {
                    var runLen = 0
                    while (i < playerLine.size && playerLine[i] == NonogramCellState.FILLED) {
                        runLen++
                        i++
                    }
                    val sealedAfter = i >= playerLine.size || playerLine[i] == NonogramCellState.CROSSED
                    if (sealedAfter && runLen == clues[clueIdx]) {
                        satisfied[clueIdx] = true
                        clueIdx++
                    } else {
                        break
                    }
                }
            }
        }

        // Suffix scan from the end
        var revClueIdx = clues.lastIndex
        var j = playerLine.lastIndex
        while (j >= 0 && revClueIdx >= clueIdx) {
            when (playerLine[j]) {
                NonogramCellState.CROSSED -> j--
                NonogramCellState.EMPTY -> break
                NonogramCellState.FILLED -> {
                    var runLen = 0
                    while (j >= 0 && playerLine[j] == NonogramCellState.FILLED) {
                        runLen++
                        j--
                    }
                    val sealedBefore = j < 0 || playerLine[j] == NonogramCellState.CROSSED
                    if (sealedBefore && runLen == clues[revClueIdx]) {
                        satisfied[revClueIdx] = true
                        revClueIdx--
                    } else {
                        break
                    }
                }
            }
        }

        return clues.mapIndexed { index, value ->
            NonogramClueToken(value = value, isSatisfied = satisfied[index])
        }
    }

    /**
     * Auto-crosses remaining EMPTY cells on any row or column whose FILLED cells already
     * match [solution] completely (used when mistake checking is enabled or lines are valid).
     */
    fun autoCrossCompletedLines(
        solution: List<List<Boolean>>,
        grid: List<List<NonogramCellState>>
    ): List<List<NonogramCellState>> {
        val size = solution.size
        if (size == 0 || grid.size != size) return grid

        val mutable = grid.map { it.toMutableList() }

        for (r in 0 until size) {
            if (isLineCompleteCorrectly(solution[r], mutable[r])) {
                for (c in 0 until size) {
                    if (mutable[r][c] == NonogramCellState.EMPTY) {
                        mutable[r][c] = NonogramCellState.CROSSED
                    }
                }
            }
        }

        for (c in 0 until size) {
            val solCol = List(size) { r -> solution[r][c] }
            val playerCol = List(size) { r -> mutable[r][c] }
            if (isLineCompleteCorrectly(solCol, playerCol)) {
                for (r in 0 until size) {
                    if (mutable[r][c] == NonogramCellState.EMPTY) {
                        mutable[r][c] = NonogramCellState.CROSSED
                    }
                }
            }
        }

        return mutable.map { it.toList() }
    }

    /**
     * Deterministic line-logic solver used to verify that a Nonogram puzzle is 100% uniquely
     * solvable via pure line deductions without guessing.
     */
    fun isUniquelySolvableByLogic(
        rowClues: List<List<Int>>,
        colClues: List<List<Int>>
    ): Boolean {
        val size = rowClues.size
        if (size == 0 || colClues.size != size) return false

        // -1 = unknown, 0 = empty, 1 = filled
        val grid = Array(size) { IntArray(size) { -1 } }
        var changed = true
        val lineBuffer = IntArray(size)

        while (changed) {
            changed = false
            for (r in 0 until size) {
                for (c in 0 until size) lineBuffer[c] = grid[r][c]
                val deduced = deduceLine(rowClues[r], lineBuffer) ?: return false
                for (c in 0 until size) {
                    if (grid[r][c] == -1 && deduced[c] != -1) {
                        grid[r][c] = deduced[c]
                        changed = true
                    }
                }
            }
            for (c in 0 until size) {
                for (r in 0 until size) lineBuffer[r] = grid[r][c]
                val deduced = deduceLine(colClues[c], lineBuffer) ?: return false
                for (r in 0 until size) {
                    if (grid[r][c] == -1 && deduced[r] != -1) {
                        grid[r][c] = deduced[r]
                        changed = true
                    }
                }
            }
        }

        return grid.all { row -> row.all { it != -1 } }
    }

    /**
     * Given a line state (-1 unknown, 0 empty, 1 filled) and its clue runs, uses memoized DP
     * to find which unknown cells must be 0 or 1 in EVERY valid placement.
     * Returns null if no valid placement exists.
     */
    internal fun deduceLine(clues: List<Int>, current: IntArray): IntArray? {
        val n = current.size
        val effectiveClues = if (clues == listOf(0)) emptyList() else clues
        val k = effectiveClues.size

        // Prefix sums of known-filled (1) and known-empty (0) cells for O(1) validity checks
        val filledPrefix = IntArray(n + 1)
        val emptyPrefix = IntArray(n + 1)
        for (i in 0 until n) {
            filledPrefix[i + 1] = filledPrefix[i] + if (current[i] == 1) 1 else 0
            emptyPrefix[i + 1] = emptyPrefix[i] + if (current[i] == 0) 1 else 0
        }

        fun hasFilled(start: Int, endExclusive: Int): Boolean {
            if (start >= endExclusive) return false
            return filledPrefix[endExclusive] - filledPrefix[start] > 0
        }

        fun hasEmpty(start: Int, endExclusive: Int): Boolean {
            if (start >= endExclusive) return false
            return emptyPrefix[endExclusive] - emptyPrefix[start] > 0
        }

        if (k == 0) {
            if (hasFilled(0, n)) return null
            return IntArray(n) { 0 }
        }

        // dp[pos][clueIdx] = can suffix starting at pos place clues[clueIdx..k-1]?
        // pos in 0..n+1, clueIdx in 0..k
        val memo = Array(n + 2) { IntArray(k + 1) { -1 } }
        val canBeEmpty = BooleanArray(n)
        val canBeFilled = BooleanArray(n)

        fun canSolve(pos: Int, clueIdx: Int): Boolean {
            if (clueIdx == k) {
                val tailStart = pos.coerceAtMost(n)
                val ok = !hasFilled(tailStart, n)
                return ok
            }
            if (pos >= n) return false
            val cached = memo[pos][clueIdx]
            if (cached != -1) return cached == 1

            var possible = false

            // Option 1: leave cell pos empty (only if current[pos] != 1)
            if (current[pos] != 1 && canSolve(pos + 1, clueIdx)) {
                possible = true
            }

            // Option 2: place clues[clueIdx] starting at pos
            val len = effectiveClues[clueIdx]
            val blockEnd = pos + len
            if (blockEnd <= n && !hasEmpty(pos, blockEnd)) {
                val needGap = clueIdx < k - 1
                if (!needGap) {
                    if (canSolve(blockEnd, clueIdx + 1)) {
                        possible = true
                    }
                } else if (blockEnd < n && current[blockEnd] != 1) {
                    if (canSolve(blockEnd + 1, clueIdx + 1)) {
                        possible = true
                    }
                }
            }

            memo[pos][clueIdx] = if (possible) 1 else 0
            return possible
        }

        if (!canSolve(0, 0)) return null

        // Forward reachability from (0, 0) using memoized suffix feasibility to mark cell capabilities
        val visited = Array(n + 2) { BooleanArray(k + 1) }
        val queuePos = IntArray((n + 2) * (k + 1))
        val queueClue = IntArray((n + 2) * (k + 1))
        var head = 0
        var tail = 0

        visited[0][0] = true
        queuePos[tail] = 0
        queueClue[tail] = 0
        tail++

        while (head < tail) {
            val pos = queuePos[head]
            val clueIdx = queueClue[head]
            head++

            if (clueIdx == k) {
                for (i in pos.coerceAtMost(n) until n) {
                    canBeEmpty[i] = true
                }
                continue
            }
            if (pos >= n) continue

            // Transition 1: cell pos empty
            if (current[pos] != 1 && canSolve(pos + 1, clueIdx)) {
                canBeEmpty[pos] = true
                if (!visited[pos + 1][clueIdx]) {
                    visited[pos + 1][clueIdx] = true
                    queuePos[tail] = pos + 1
                    queueClue[tail] = clueIdx
                    tail++
                }
            }

            // Transition 2: place clues[clueIdx] at pos
            val len = effectiveClues[clueIdx]
            val blockEnd = pos + len
            if (blockEnd <= n && !hasEmpty(pos, blockEnd)) {
                val needGap = clueIdx < k - 1
                val nextPos = if (needGap) blockEnd + 1 else blockEnd
                val gapValid = !needGap || (blockEnd < n && current[blockEnd] != 1)
                if (gapValid && canSolve(nextPos, clueIdx + 1)) {
                    for (i in pos until blockEnd) {
                        canBeFilled[i] = true
                    }
                    if (needGap) {
                        canBeEmpty[blockEnd] = true
                    }
                    if (!visited[nextPos][clueIdx + 1]) {
                        visited[nextPos][clueIdx + 1] = true
                        queuePos[tail] = nextPos
                        queueClue[tail] = clueIdx + 1
                        tail++
                    }
                }
            }
        }

        return IntArray(n) { idx ->
            when {
                canBeFilled[idx] && !canBeEmpty[idx] -> 1
                canBeEmpty[idx] && !canBeFilled[idx] -> 0
                else -> -1
            }
        }
    }
}
