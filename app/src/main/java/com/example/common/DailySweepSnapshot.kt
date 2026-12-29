package com.example.common

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.home.GameDestination

data class DailySweepSnapshot(
    val completedCount: Int,
    val totalCount: Int,
    val sweepStreakDays: Int,
    val freezesAvailable: Int,
    val nextUnfinishedGame: GameDestination?,
    val remainingGames: List<GameDestination> = emptyList()
) {
    val allCompleted: Boolean
        get() = totalCount > 0 && completedCount >= totalCount
}

enum class HomeDialogTarget {
    DAILY_WINS,
    ALL_STATS
}

object DailySweepDeepLinks {
    const val EXTRA_OPEN_GAME = "com.example.extra.OPEN_GAME"
    const val EXTRA_OPEN_HOME_DIALOG = "com.example.extra.OPEN_HOME_DIALOG"

    fun parseDestination(intent: Intent?): GameDestination? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_GAME) ?: return null
        return GameDestination.entries.firstOrNull { it.name == raw }
    }

    fun parseHomeDialog(intent: Intent?): HomeDialogTarget? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_HOME_DIALOG) ?: return null
        return HomeDialogTarget.entries.firstOrNull { it.name == raw }
    }

    fun buildLaunchIntent(
        context: Context,
        destination: GameDestination? = null,
        homeDialog: HomeDialogTarget? = null
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (destination != null) {
                putExtra(EXTRA_OPEN_GAME, destination.name)
            }
            if (homeDialog != null) {
                putExtra(EXTRA_OPEN_HOME_DIALOG, homeDialog.name)
            }
        }
    }

    fun buildLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        destination: GameDestination? = null
    ): PendingIntent {
        val intent = buildLaunchIntent(context, destination)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

object DailySweepSnapshotReader {
    private const val SETTINGS_PREFS = "minesweeper_settings_prefs"

    private fun streakPrefsName(dest: GameDestination): String = when (dest) {
        GameDestination.MINESWEEPER -> "minesweeper_daily_streak_prefs"
        GameDestination.SOLITAIRE -> "solitaire_daily_streak_prefs"
        GameDestination.FREECELL -> "freecell_daily_streak_prefs"
        GameDestination.SPIDER_SOLITAIRE -> "spider_daily_streak_prefs"
        GameDestination.SUDOKU -> "sudoku_daily_streak_prefs"
        GameDestination.WORD_GUESS -> "word_guess_daily_streak_prefs"
        GameDestination.WORD_CONNECT -> "word_connect_daily_streak_prefs"
        GameDestination.NONOGRAM -> "nonogram_daily_streak_prefs"
    }

    fun read(context: Context): DailySweepSnapshot {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
        val ordered = prefs.getString("game_order", null)
            ?.split(',')
            ?.mapNotNull { token -> GameDestination.entries.firstOrNull { it.name == token.trim() } }
            .orEmpty()
            .let { parsed ->
                val seen = parsed.toSet()
                parsed + GameDestination.entries.filterNot { it in seen }
            }
        val tracked = ordered.filter { dest ->
            prefs.getBoolean("daily_wins_include_${dest.name.lowercase()}", true)
        }.ifEmpty { ordered }

        var completed = 0
        val remaining = mutableListOf<GameDestination>()
        for (dest in tracked) {
            val wonToday = DailyStreakManager(appContext, streakPrefsName(dest))
                .getStreak()
                .isWinAwardedToday
            if (wonToday) {
                completed++
            } else {
                remaining.add(dest)
            }
        }
        val sweepStreak = DailyStreakManager(
            context = appContext,
            prefsName = "daily_sweep_streak_prefs",
            enableFreeze = true
        ).getStreak()

        return DailySweepSnapshot(
            completedCount = completed,
            totalCount = tracked.size,
            sweepStreakDays = sweepStreak.currentStreak,
            freezesAvailable = sweepStreak.freezesAvailable,
            nextUnfinishedGame = remaining.firstOrNull(),
            remainingGames = remaining
        )
    }
}
