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
        ),
        CuratedSpec(
            id = "easy_ghost",
            title = "Ghost",
            rows = listOf(
                ".###.",
                "#####",
                "#.#.#",
                "#####",
                "#.#.#"
            )
        ),
        CuratedSpec(
            id = "easy_cat",
            title = "Cat Face",
            rows = listOf(
                "#...#",
                "#####",
                "#.#.#",
                "#####",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_bell",
            title = "Bell",
            rows = listOf(
                "..#..",
                ".###.",
                ".###.",
                "#####",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_umbrella",
            title = "Umbrella",
            rows = listOf(
                ".###.",
                "#####",
                "..#..",
                "..#..",
                ".##.."
            )
        ),
        CuratedSpec(
            id = "easy_anchor",
            title = "Mini Anchor",
            rows = listOf(
                "..#..",
                ".###.",
                "..#..",
                "#.#.#",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_note",
            title = "Music Note",
            rows = listOf(
                "..###",
                "..#.#",
                "..#..",
                ".##..",
                ".##.."
            )
        ),
        CuratedSpec(
            id = "easy_cactus",
            title = "Cactus",
            rows = listOf(
                "..#..",
                "#.#.#",
                "#####",
                "..#..",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_rocket",
            title = "Mini Rocket",
            rows = listOf(
                "..#..",
                ".###.",
                ".###.",
                "#####",
                "#.#.#"
            )
        ),
        CuratedSpec(
            id = "easy_cross",
            title = "Plus Sign",
            rows = listOf(
                "..#..",
                "..#..",
                "#####",
                "..#..",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_moon",
            title = "Crescent",
            rows = listOf(
                ".###.",
                "##...",
                "##...",
                "##...",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_butterfly",
            title = "Butterfly",
            rows = listOf(
                "#...#",
                "##.##",
                ".###.",
                "##.##",
                "#...#"
            )
        ),
        CuratedSpec(
            id = "easy_mushroom",
            title = "Toadstool",
            rows = listOf(
                ".###.",
                "#####",
                "#.#.#",
                "..#..",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_plane",
            title = "Jet Plane",
            rows = listOf(
                "....#",
                "..###",
                "#####",
                "..###",
                "....#"
            )
        ),
        CuratedSpec(
            id = "easy_duck",
            title = "Duckling",
            rows = listOf(
                ".##..",
                "###..",
                ".####",
                ".####",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_tulip",
            title = "Tulip",
            rows = listOf(
                "#.#.#",
                "#####",
                ".###.",
                "..#..",
                ".###."
            )
        ),
        CuratedSpec(
            id = "easy_mug",
            title = "Coffee Cup",
            rows = listOf(
                "###..",
                "####.",
                "###.#",
                "####.",
                "###.."
            )
        ),
        CuratedSpec(
            id = "easy_bowtie",
            title = "Bowtie",
            rows = listOf(
                "#...#",
                "##.##",
                "#####",
                "##.##",
                "#...#"
            )
        ),
        CuratedSpec(
            id = "easy_castle",
            title = "Tower",
            rows = listOf(
                "#.#.#",
                "#####",
                ".###.",
                ".#.#.",
                "#####"
            )
        ),
        CuratedSpec(
            id = "easy_shield",
            title = "Shield",
            rows = listOf(
                "#####",
                "#####",
                "#####",
                ".###.",
                "..#.."
            )
        ),
        CuratedSpec(
            id = "easy_lamp",
            title = "Desk Lamp",
            rows = listOf(
                "..##.",
                ".####",
                "..#..",
                "..#..",
                ".####"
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
        ),
        CuratedSpec(
            id = "med_cat",
            title = "Cat",
            rows = listOf(
                ".#......#.",
                ".##....##.",
                ".########.",
                "###.##.###",
                "##########",
                ".########.",
                "..######..",
                "..######..",
                "..##..##..",
                ".###..###."
            )
        ),
        CuratedSpec(
            id = "med_butterfly",
            title = "Butterfly",
            rows = listOf(
                ".##....##.",
                "###.##.###",
                "##########",
                "##########",
                ".########.",
                "..######..",
                ".########.",
                "###.##.###",
                ".##.##.##.",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_tree",
            title = "Oak Tree",
            rows = listOf(
                "...####...",
                "..######..",
                ".########.",
                "##########",
                "##########",
                ".########.",
                "..######..",
                "....##....",
                "....##....",
                "..######.."
            )
        ),
        CuratedSpec(
            id = "med_camera",
            title = "Camera",
            rows = listOf(
                "..........",
                "...####...",
                ".########.",
                "##########",
                "###.##.###",
                "##.#..#.##",
                "##.#..#.##",
                "###.##.###",
                "##########",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_cupcake",
            title = "Cupcake",
            rows = listOf(
                "....##....",
                "...####...",
                "..######..",
                ".########.",
                "##########",
                ".########.",
                "..######..",
                "..######..",
                "...####...",
                "...####..."
            )
        ),
        CuratedSpec(
            id = "med_whale",
            title = "Whale",
            rows = listOf(
                "....#.#...",
                ".....#....",
                "...#####..",
                "..#######.",
                ".#########",
                "##########",
                "##.#######",
                ".########.",
                "..######..",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_penguin",
            title = "Penguin",
            rows = listOf(
                "...####...",
                "..######..",
                "..##..##..",
                "..######..",
                ".###..###.",
                "####..####",
                "####..####",
                ".########.",
                "..##..##..",
                ".###..###."
            )
        ),
        CuratedSpec(
            id = "med_apple",
            title = "Apple",
            rows = listOf(
                ".....##...",
                "....##....",
                "..######..",
                ".########.",
                "##########",
                "##########",
                "##########",
                ".########.",
                "..######..",
                "..##..##.."
            )
        ),
        CuratedSpec(
            id = "med_umbrella",
            title = "Umbrella",
            rows = listOf(
                "....##....",
                "..######..",
                ".########.",
                "##########",
                "##########",
                "....##....",
                "....##....",
                "....##....",
                "..#.##....",
                "..###....."
            )
        ),
        CuratedSpec(
            id = "med_ghost",
            title = "Arcade Ghost",
            rows = listOf(
                "..######..",
                ".########.",
                "##########",
                "#..####..#",
                "#..####..#",
                "##########",
                "##########",
                "##########",
                "##..##..##",
                "#........#"
            )
        ),
        CuratedSpec(
            id = "med_cactus",
            title = "Cactus",
            rows = listOf(
                "....##....",
                ".#..##..#.",
                "##..##..##",
                "##..##..##",
                "######..##",
                ".#########",
                "....##....",
                "..######..",
                "..######..",
                "...####..."
            )
        ),
        CuratedSpec(
            id = "med_car",
            title = "Race Car",
            rows = listOf(
                "..........",
                "...####...",
                "..######..",
                ".########.",
                "##########",
                "##########",
                "##########",
                ".##....##.",
                ".##....##.",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_crown",
            title = "Royal Crown",
            rows = listOf(
                "..........",
                "#...##...#",
                "#...##...#",
                "##.####.##",
                "##########",
                "#.######.#",
                "##########",
                "##########",
                ".########.",
                ".########."
            )
        ),
        CuratedSpec(
            id = "med_fish",
            title = "Tropical Fish",
            rows = listOf(
                "..........",
                "....###...",
                "..#######.",
                "#.########",
                "####.#####",
                "##########",
                "#.########",
                "..#######.",
                "....###...",
                ".........."
            )
        ),
        CuratedSpec(
            id = "med_bell",
            title = "Golden Bell",
            rows = listOf(
                "....##....",
                "...####...",
                "..######..",
                "..######..",
                ".########.",
                ".########.",
                "##########",
                "##########",
                "....##....",
                "....##...."
            )
        ),
        CuratedSpec(
            id = "med_trophy",
            title = "Champion Cup",
            rows = listOf(
                ".########.",
                "##########",
                "#.######.#",
                "#.######.#",
                ".########.",
                "..######..",
                "...####...",
                "....##....",
                "..######..",
                ".########."
            )
        ),
        CuratedSpec(
            id = "med_hourglass",
            title = "Hourglass",
            rows = listOf(
                "##########",
                ".########.",
                "..######..",
                "...####...",
                "....##....",
                "....##....",
                "...####...",
                "..######..",
                ".########.",
                "##########"
            )
        ),
        CuratedSpec(
            id = "med_teapot",
            title = "Teapot",
            rows = listOf(
                "....##....",
                "..######..",
                "..######..",
                "#..####...",
                "##########",
                "#########.",
                "########..",
                ".#######..",
                "..#####...",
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
        ),
        CuratedSpec(
            id = "hard_owl",
            title = "Night Owl",
            rows = listOf(
                "..##.......##..",
                ".####.....####.",
                ".#############.",
                "###..#####..###",
                "##.#.#####.#.##",
                "###..##.##..###",
                ".######.######.",
                ".#############.",
                "..###########..",
                "..###.###.###..",
                "..###.###.###..",
                "...#########...",
                "....#######....",
                "...###...###...",
                "..####...####.."
            )
        ),
        CuratedSpec(
            id = "hard_sailboat",
            title = "Tall Ship",
            rows = listOf(
                ".......#.......",
                ".......##......",
                "......###......",
                ".....####......",
                "....#####......",
                "...######......",
                "..#######......",
                ".########......",
                ".......#.......",
                "###############",
                ".#############.",
                "..###########..",
                "...#########...",
                "...............",
                ".###..###..###."
            )
        ),
        CuratedSpec(
            id = "hard_butterfly",
            title = "Monarch",
            rows = listOf(
                ".###.......###.",
                "#####.....#####",
                "######.#.######",
                "###############",
                "######.#.######",
                ".#############.",
                "..#####.#####..",
                "...#########...",
                "..#####.#####..",
                ".######.######.",
                ".#####...#####.",
                "..###.....###..",
                ".......#.......",
                ".......#.......",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_guitar",
            title = "Acoustic Guitar",
            rows = listOf(
                "..........###..",
                "..........###..",
                ".........###...",
                "........###....",
                ".......###.....",
                "......###......",
                "....#####......",
                "...#######.....",
                "..####.####....",
                "..###...###....",
                "..####.####....",
                "...#######.....",
                "...#######.....",
                "....#####......",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_cat",
            title = "Sitting Cat",
            rows = listOf(
                "..##.......##..",
                "..###.....###..",
                "..###########..",
                "..##.##.##.##..",
                "..###########..",
                "...#########...",
                "....#######....",
                "...#########...",
                "...#########...",
                "...#########..#",
                "...#########.##",
                "...#########.##",
                "...#########.##",
                "...###...#####.",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_coffee",
            title = "Steaming Mug",
            rows = listOf(
                "...#...#...#...",
                "....#...#...#..",
                "...#...#...#...",
                "...............",
                ".###########...",
                ".###########...",
                ".##############",
                ".###########.##",
                ".###########.##",
                ".##############",
                ".###########...",
                "..#########....",
                "...#######.....",
                "#############..",
                ".###########..."
            )
        ),
        CuratedSpec(
            id = "hard_whale",
            title = "Blue Whale",
            rows = listOf(
                "....##...##....",
                ".....#.#.#.....",
                ".......#.......",
                "....#######....",
                "..###########..",
                ".#############.",
                "###############",
                "###.###########",
                "###############",
                ".##############",
                "..############.",
                "....########...",
                "...............",
                "#####.###.#####",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_cactus",
            title = "Saguaro",
            rows = listOf(
                "......###......",
                "......###......",
                ".##...###...##.",
                "####..###..####",
                "####..###..####",
                "####..###..####",
                "#########..####",
                ".##############",
                "......########.",
                "......###......",
                "...#########...",
                "...#########...",
                "....#######....",
                "....#######....",
                ".....#####....."
            )
        ),
        CuratedSpec(
            id = "hard_camera",
            title = "Retro Camera",
            rows = listOf(
                "...............",
                ".....#####.....",
                "....#######....",
                ".#############.",
                "###############",
                "####..###..####",
                "###..#####..###",
                "###.##...##.###",
                "###.##...##.###",
                "###..#####..###",
                "####..###..####",
                "###############",
                ".#############.",
                "...............",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_robot",
            title = "Friendly Bot",
            rows = listOf(
                ".......#.......",
                "......###......",
                "...#########...",
                "..###########..",
                "..##..###..##..",
                "..###########..",
                "..###.###.###..",
                "...#########...",
                "......###......",
                ".#############.",
                "###.#######.###",
                "###.#######.###",
                "....#######....",
                "....##...##....",
                "...###...###..."
            )
        ),
        CuratedSpec(
            id = "hard_mushroom",
            title = "Toadstool",
            rows = listOf(
                "....#######....",
                "..###########..",
                ".###..###..###.",
                "####..###..####",
                "###############",
                "###.#######.###",
                "##...#####...##",
                "###############",
                ".#############.",
                ".....#####.....",
                ".....#####.....",
                ".....#####.....",
                "....#######....",
                "...#########...",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_heart",
            title = "Grand Heart",
            rows = listOf(
                "..###.....###..",
                ".#####...#####.",
                "#######.#######",
                "###############",
                "###############",
                "###############",
                "###############",
                ".#############.",
                "..###########..",
                "...#########...",
                "....#######....",
                ".....#####.....",
                "......###......",
                ".......#.......",
                "..............."
            )
        ),
        CuratedSpec(
            id = "hard_anchor",
            title = "Sea Anchor",
            rows = listOf(
                ".....#####.....",
                "....##...##....",
                ".....#####.....",
                "......###......",
                "..###########..",
                "......###......",
                "......###......",
                "#.....###.....#",
                "##....###....##",
                "###...###...###",
                "#####.###.#####",
                ".####.###.####.",
                "..###########..",
                "...#########...",
                ".....#####....."
            )
        ),
        CuratedSpec(
            id = "hard_train",
            title = "Locomotive",
            rows = listOf(
                ".......##......",
                "......###......",
                ".......#.......",
                "..####.###.....",
                "..####.###.....",
                ".#############.",
                ".#############.",
                "###############",
                "###############",
                "###############",
                ".###..###..###.",
                ".###..###..###.",
                "..#....#....#..",
                "###############",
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

    internal fun curatedIdsFor(difficulty: NonogramDifficulty): Set<String> = when (difficulty) {
        NonogramDifficulty.EASY -> curatedEasy5x5
        NonogramDifficulty.MEDIUM -> curatedMedium10x10
        NonogramDifficulty.HARD -> curatedHard15x15
    }.map { it.id }.toSet()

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
}
