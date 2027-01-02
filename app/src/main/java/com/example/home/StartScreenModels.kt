package com.example.home

import androidx.compose.ui.graphics.Color
import com.example.common.DailyStreak

enum class GameDestination {
    MINESWEEPER,
    SOLITAIRE,
    FREECELL,
    SPIDER_SOLITAIRE,
    SUDOKU,
    WORD_GUESS,
    WORD_CONNECT,
    NONOGRAM
}

data class GameOverviewStats(
    val played: Int = 0,
    val won: Int = 0,
    val bestTimeSeconds: Int? = null,
    val bestStreak: Int = 0,
    val isSolvedOnlyStyle: Boolean = false
) {
    val winRatePercent: Int
        get() = if (played > 0) (won * 100) / played else 0
}

data class GameMenuEntry(
    val destination: GameDestination,
    val title: String,
    val wins: Int,
    val dailyStreak: DailyStreak,
    val isInProgress: Boolean,
    val accentColor: Color,
    val testTag: String,
    val statsSummary: GameOverviewStats = GameOverviewStats(),
    val isDailyChallengeCompletedToday: Boolean = false
)
