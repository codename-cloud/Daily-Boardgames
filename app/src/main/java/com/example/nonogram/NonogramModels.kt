package com.example.nonogram

enum class NonogramDifficulty(
    val label: String,
    val shortLabel: String,
    val gridSize: Int
) {
    EASY("5×5 Easy", "5×5", 5),
    MEDIUM("10×10 Medium", "10×10", 10),
    HARD("15×15 Hard", "15×15", 15)
}

enum class NonogramCellState {
    EMPTY,
    FILLED,
    CROSSED
}

enum class NonogramTool {
    FILL,
    CROSS
}

enum class NonogramStrokeAction {
    FILL,
    CROSS,
    CLEAR_FILL,
    CLEAR_CROSS
}

data class NonogramClueToken(
    val value: Int,
    val isSatisfied: Boolean
)

data class NonogramPuzzle(
    val id: String,
    val title: String,
    val size: Int,
    val solution: List<List<Boolean>>,
    val rowClues: List<List<Int>>,
    val colClues: List<List<Int>>
)

data class NonogramStats(
    val played: Int = 0,
    val won: Int = 0,
    val bestTimeSeconds: Int? = null,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0
) {
    val winPercentage: Int
        get() = if (played > 0) (won * 100) / played else 0
}

data class NonogramSavedGame(
    val difficulty: NonogramDifficulty,
    val puzzleId: String,
    val puzzleTitle: String,
    val size: Int,
    val solution: List<List<Boolean>>,
    val playerGrid: List<List<NonogramCellState>>,
    val timerSeconds: Int,
    val mistakes: Int,
    val resetCount: Int,
    val activeTool: NonogramTool,
    val hintsUsed: Int,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)
