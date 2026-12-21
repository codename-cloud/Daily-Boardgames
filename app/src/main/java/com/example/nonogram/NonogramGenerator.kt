package com.example.nonogram

import kotlin.random.Random

object NonogramGenerator {
    fun generatePuzzle(
        difficulty: NonogramDifficulty,
        excludePuzzleId: String? = null,
        excludePuzzleIds: Set<String> = emptySet(),
        random: Random = Random.Default
    ): NonogramPuzzle {
        val curatedPool = when (difficulty) {
            NonogramDifficulty.EASY -> curatedEasy5x5
            NonogramDifficulty.MEDIUM -> curatedMedium10x10
            NonogramDifficulty.HARD -> curatedHard15x15
        }.map { fromSpec(it) }
            .filter { NonogramEngine.isUniquelySolvableByLogic(it.rowClues, it.colClues) }

        val excluded = if (excludePuzzleId != null) excludePuzzleIds + excludePuzzleId else excludePuzzleIds
        val unseen = curatedPool.filter { it.id !in excluded }
        val fallback = curatedPool.filter { it.id != excludePuzzleId }.ifEmpty { curatedPool }
        val candidates = unseen.ifEmpty { fallback }

        // 80% chance to pick an unseen curated pixel-art puzzle, 20% fresh logic-verified pattern
        if (candidates.isNotEmpty() && random.nextInt(100) < 80) {
            return candidates[random.nextInt(candidates.size)]
        }

        return generateProceduralSolvablePuzzle(difficulty, random)
            ?: candidates.firstOrNull()
            ?: curatedPool.first()
    }

    internal fun generateProceduralSolvablePuzzle(
        difficulty: NonogramDifficulty,
        random: Random = Random.Default
    ): NonogramPuzzle? {
        val size = difficulty.gridSize
        val density = when (difficulty) {
            NonogramDifficulty.EASY -> 0.58
            NonogramDifficulty.MEDIUM -> 0.58
            NonogramDifficulty.HARD -> 0.62
        }

        repeat(450) { attempt ->
            val symmetric = attempt % 2 == 0
            val grid = Array(size) { BooleanArray(size) }
            for (r in 0 until size) {
                val maxC = if (symmetric) (size + 1) / 2 else size
                for (c in 0 until maxC) {
                    val value = random.nextDouble() < density
                    grid[r][c] = value
                    if (symmetric) {
                        grid[r][size - 1 - c] = value
                    }
                }
            }

            // Ensure no completely empty board or all-filled board
            val totalFilled = grid.sumOf { row -> row.count { it } }
            val minFilled = (size * size) / 3
            val maxFilled = (size * size * 4) / 5
            if (totalFilled !in minFilled..maxFilled) return@repeat

            val solution = grid.map { it.toList() }
            val (rowClues, colClues) = NonogramEngine.computeAllClues(solution)
            if (NonogramEngine.isUniquelySolvableByLogic(rowClues, colClues)) {
                return NonogramPuzzle(
                    id = "proc_${size}x${size}_${random.nextInt(100000)}",
                    title = "Logic Pattern #${random.nextInt(100, 999)}",
                    size = size,
                    solution = solution,
                    rowClues = rowClues,
                    colClues = colClues
                )
            }
        }
        return null
    }

    private fun fromSpec(spec: CuratedSpec): NonogramPuzzle {
        val size = spec.rows.size
        val solution = spec.rows.map { rowStr ->
            rowStr.map { ch -> ch == '#' }
        }
        val (rowClues, colClues) = NonogramEngine.computeAllClues(solution)
        return NonogramPuzzle(
            id = spec.id,
            title = spec.title,
            size = size,
            solution = solution,
            rowClues = rowClues,
            colClues = colClues
        )
    }

    internal fun allCuratedPuzzles(): List<Pair<NonogramDifficulty, NonogramPuzzle>> {
        val list = mutableListOf<Pair<NonogramDifficulty, NonogramPuzzle>>()
        curatedEasy5x5.forEach { list.add(NonogramDifficulty.EASY to fromSpec(it)) }
        curatedMedium10x10.forEach { list.add(NonogramDifficulty.MEDIUM to fromSpec(it)) }
        curatedHard15x15.forEach { list.add(NonogramDifficulty.HARD to fromSpec(it)) }
        return list
    }

    internal fun curatedIdsFor(difficulty: NonogramDifficulty): Set<String> = when (difficulty) {
        NonogramDifficulty.EASY -> curatedEasy5x5
        NonogramDifficulty.MEDIUM -> curatedMedium10x10
        NonogramDifficulty.HARD -> curatedHard15x15
    }.map { it.id }.toSet()
}
