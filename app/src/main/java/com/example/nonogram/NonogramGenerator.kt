package com.example.nonogram

import kotlin.random.Random

object NonogramGenerator {

    private data class CuratedSpec(
        val id: String,
        val title: String,
        val rows: List<String>
    )

    private val curatedEasy5x5 = listOf(
        CuratedSpec(
            id = "easy_heart",
            title = "Heart",
            rows = listOf(
                ".#.#.",
                "#####",
                "#####",
                ".###.",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_arrow",
            title = "Up Arrow",
            rows = listOf(
                "..#..",
                ".###.",
                "#####",
                "..#..",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_house",
            title = "Cottage",
            rows = listOf(
                "..#..",
                ".###.",
                "#####",
                ".#.#.",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_goblet",
            title = "Trophy",
            rows = listOf(
                ".###.",
                "#####",
                ".###.",
                "..#..",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_pine",
            title = "Pine Tree",
            rows = listOf(
                "..#..",
                ".###.",
                "#####",
                "..#..",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_diamond",
            title = "Diamond",
            rows = listOf(
                "..#..",
                ".###.",
                "#####",
                ".###.",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_crown",
            title = "Crown",
            rows = listOf(
                "#.#.#",
                "#####",
                "#####",
                "#####",
                "....."
            )
        ),
        CuratedSpec(
            id = "easy_hourglass",
            title = "Hourglass",
            rows = listOf(
                "#####",
                ".###.",
                "..#..",
                ".###.",
                "#####"
            )
        ),
        CuratedSpec(
            id = "easy_sailboat",
            title = "Sailboat",
            rows = listOf(
                "..#..",
                "..##.",
                "..###",
                "#####",
                "..##."
            )
        ),
        CuratedSpec(
            id = "easy_smiley",
            title = "Smiley",
            rows = listOf(
                ".#.#.",
                ".#.#.",
                ".....",
                "#...#",
                "#####"
            )
        )
    )

    private val curatedMedium10x10 = listOf(
        CuratedSpec(
            id = "med_heart",
            title = "Pixel Heart",
            rows = listOf(
                ".##....##.",
                "####..####",
                "##########",
                "##########",
                "##########",
                ".########.",
                "..######..",
                "...####...",
                "....##....",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_sailboat",
            title = "Sailboat",
            rows = listOf(
                "....#.....",
                "....##....",
                "....###...",
                "....####..",
                "...######.",
                "....#.....",
                "##########",
                ".########.",
                "..######..",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_rocket",
            title = "Rocket",
            rows = listOf(
                "....##....",
                "...####...",
                "..######..",
                "..##..##..",
                "..######..",
                "..######..",
                ".########.",
                "##########",
                "###.##.###",
                "....##...."
            )
        ),
        CuratedSpec(
            id = "med_mushroom",
            title = "Mushroom",
            rows = listOf(
                "...####...",
                ".########.",
                "##########",
                "##..##..##",
                "##########",
                "##########",
                "...####...",
                "...####...",
                "...####...",
                "..######.."
            )
        ),
        CuratedSpec(
            id = "med_anchor",
            title = "Anchor",
            rows = listOf(
                "....##....",
                "...#..#...",
                "....##....",
                ".########.",
                "....##....",
                "....##....",
                "#...##...#",
                "##..##..##",
                "##########",
                "..######.."
            )
        ),
        CuratedSpec(
            id = "med_coffee",
            title = "Coffee Mug",
            rows = listOf(
                "..#...#...",
                "...#...#..",
                ".######...",
                ".########.",
                ".######.#.",
                ".######.#.",
                ".########.",
                ".######...",
                "..####....",
                "########.."
            )
        ),
        CuratedSpec(
            id = "med_house",
            title = "Cozy Home",
            rows = listOf(
                "....##....",
                "...####...",
                "..######..",
                ".########.",
                "##########",
                ".########.",
                ".###..###.",
                ".###..###.",
                ".###..###.",
                "##########"
            )
        ),
        CuratedSpec(
            id = "med_music",
            title = "Music Note",
            rows = listOf(
                "....######",
                "....######",
                "....##..##",
                "....##..##",
                "....##..##",
                "..####.###",
                ".#####.###",
                ".#####..##",
                "..###.....",
                ".........."
            )
        )
    )

    private val curatedHard15x15 = listOf(
        CuratedSpec(
            id = "hard_castle",
            title = "Fortress",
            rows = listOf(
                "###...###...###",
                "###...###...###",
                "###############",
                "###############",
                ".#############.",
                ".#####...#####.",
                ".#####...#####.",
                ".#############.",
                "###############",
                "######...######",
                "#####.....#####",
                "#####.....#####",
                "#####.....#####",
                "#####.....#####",
                "###############"
            )
        ),
        CuratedSpec(
            id = "hard_lighthouse",
            title = "Lighthouse",
            rows = listOf(
                "......###......",
                ".....#####.....",
                ".##..#####..##.",
                "..#..#...#..#..",
                ".....#####.....",
                ".....#####.....",
                "....#######....",
                "....#######....",
                "....#######....",
                "...#########...",
                "...####.####...",
                "...####.####...",
                "..###########..",
                ".#############.",
                "###############"
            )
        ),
        CuratedSpec(
            id = "hard_chalice",
            title = "Royal Cup",
            rows = listOf(
                "....#######....",
                "..###########..",
                ".#############.",
                ".#############.",
                "..###########..",
                "...#########...",
                "....#######....",
                ".....#####.....",
                "......###......",
                "......###......",
                "......###......",
                ".....#####.....",
                "....#######....",
                "..###########..",
                ".#############."
            )
        ),
        CuratedSpec(
            id = "hard_rocket",
            title = "Starship",
            rows = listOf(
                ".......#.......",
                "......###......",
                ".....#####.....",
                ".....#####.....",
                "....#######....",
                "....##...##....",
                "....##...##....",
                "...#########...",
                "...#########...",
                "..###########..",
                ".####.###.####.",
                "###...###...###",
                "#.....###.....#",
                "......#.#......",
                ".....#...#....."
            )
        ),
        CuratedSpec(
            id = "hard_tree",
            title = "Evergreen",
            rows = listOf(
                ".......#.......",
                "......###......",
                ".....#####.....",
                "....#######....",
                "......###......",
                "....#######....",
                "...#########...",
                "..###########..",
                ".....#####.....",
                "...#########...",
                "..###########..",
                ".#############.",
                "###############",
                "......###......",
                "....#######...."
            )
        ),
        CuratedSpec(
            id = "hard_crown",
            title = "Monarch Crown",
            rows = listOf(
                ".......#.......",
                "#.....###.....#",
                "##....###....##",
                "###..#####..###",
                "####.#####.####",
                "###############",
                "###############",
                "###..#####..###",
                "###############",
                ".#############.",
                ".#############.",
                ".#############.",
                ".#############.",
                "..###########..",
                "..............."
            )
        )
    )

    internal fun allCuratedPuzzles(): List<Pair<NonogramDifficulty, NonogramPuzzle>> {
        val list = mutableListOf<Pair<NonogramDifficulty, NonogramPuzzle>>()
        curatedEasy5x5.forEach { list.add(NonogramDifficulty.EASY to fromSpec(it)) }
        curatedMedium10x10.forEach { list.add(NonogramDifficulty.MEDIUM to fromSpec(it)) }
        curatedHard15x15.forEach { list.add(NonogramDifficulty.HARD to fromSpec(it)) }
        return list
    }

    fun generatePuzzle(
        difficulty: NonogramDifficulty,
        excludePuzzleId: String? = null,
        random: Random = Random.Default
    ): NonogramPuzzle {
        val curatedPool = when (difficulty) {
            NonogramDifficulty.EASY -> curatedEasy5x5
            NonogramDifficulty.MEDIUM -> curatedMedium10x10
            NonogramDifficulty.HARD -> curatedHard15x15
        }.map { fromSpec(it) }
            .filter { NonogramEngine.isUniquelySolvableByLogic(it.rowClues, it.colClues) }

        val candidates = curatedPool.filter { it.id != excludePuzzleId }
        // 75% chance to pick a curated pixel-art puzzle (when available), 25% fresh logic-verified pattern
        if (candidates.isNotEmpty() && random.nextInt(100) < 75) {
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
}
