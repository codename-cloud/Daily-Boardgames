package com.example.wordconnect

import android.content.Context
import android.content.SharedPreferences

data class WordConnectStats(
    val currentPuzzleNumber: Int = 1,
    val puzzlesSolved: Int = 0,
    val wordsFoundTotal: Int = 0,
    val bonusWordsTotal: Int = 0,
    val bestTimeSeconds: Int? = null
)

class WordConnectStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("word_connect_stats_prefs", Context.MODE_PRIVATE)

    fun getDifficulty(): WordConnectDifficulty {
        val raw = prefs.getString("difficulty", WordConnectDifficulty.PROGRESSIVE.name)
            ?: WordConnectDifficulty.PROGRESSIVE.name
        return try {
            WordConnectDifficulty.valueOf(raw)
        } catch (_: Exception) {
            WordConnectDifficulty.PROGRESSIVE
        }
    }

    fun setDifficulty(difficulty: WordConnectDifficulty) {
        prefs.edit().putString("difficulty", difficulty.name).apply()
    }

    fun isUnlimitedHints(): Boolean = prefs.getBoolean("unlimited_hints", false)

    fun setUnlimitedHints(enabled: Boolean) {
        prefs.edit().putBoolean("unlimited_hints", enabled).apply()
    }

    fun getHintsRemaining(): Int = prefs.getInt("hints_remaining", 5).coerceAtLeast(0)

    fun getBonusProgressTowardHint(): Int =
        prefs.getInt("bonus_toward_hint", 0).coerceIn(0, WordConnectEngine.BONUS_WORDS_PER_HINT - 1)

    fun saveHintState(hintsRemaining: Int, bonusProgressTowardHint: Int) {
        prefs.edit()
            .putInt("hints_remaining", hintsRemaining.coerceAtLeast(0))
            .putInt(
                "bonus_toward_hint",
                bonusProgressTowardHint.coerceIn(0, WordConnectEngine.BONUS_WORDS_PER_HINT - 1)
            )
            .apply()
    }

    fun getCurrentPuzzleNumber(): Int = prefs.getInt("current_puzzle_number", 1).coerceAtLeast(1)

    fun getStats(): WordConnectStats {
        val best = prefs.getInt("best_time", -1)
        return WordConnectStats(
            currentPuzzleNumber = getCurrentPuzzleNumber(),
            puzzlesSolved = prefs.getInt("puzzles_solved", 0),
            wordsFoundTotal = prefs.getInt("words_found_total", 0),
            bonusWordsTotal = prefs.getInt("bonus_words_total", 0),
            bestTimeSeconds = if (best >= 0) best else null
        )
    }

    fun recordBonusWordFound() {
        val cur = prefs.getInt("bonus_words_total", 0)
        prefs.edit().putInt("bonus_words_total", cur + 1).apply()
    }

    fun recordPuzzleSolved(
        targetWordsCount: Int,
        timeSeconds: Int,
        hintsAfterReward: Int,
        bonusProgressTowardHint: Int
    ): WordConnectStats {
        val cur = getStats()
        val newBest = if (cur.bestTimeSeconds == null || timeSeconds < cur.bestTimeSeconds) {
            timeSeconds
        } else {
            cur.bestTimeSeconds
        }

        prefs.edit().apply {
            putInt("current_puzzle_number", cur.currentPuzzleNumber + 1)
            putInt("puzzles_solved", cur.puzzlesSolved + 1)
            putInt("words_found_total", cur.wordsFoundTotal + targetWordsCount)
            putInt("best_time", newBest)
            putInt("hints_remaining", hintsAfterReward.coerceAtLeast(0))
            putInt(
                "bonus_toward_hint",
                bonusProgressTowardHint.coerceIn(0, WordConnectEngine.BONUS_WORDS_PER_HINT - 1)
            )
            apply()
        }
        return getStats()
    }

    fun resetStats() {
        val difficulty = getDifficulty()
        val unlimitedHints = isUnlimitedHints()
        val hints = getHintsRemaining()
        val puzzleNumber = getCurrentPuzzleNumber()
        prefs.edit()
            .clear()
            .putString("difficulty", difficulty.name)
            .putBoolean("unlimited_hints", unlimitedHints)
            .putInt("hints_remaining", hints)
            .putInt("current_puzzle_number", puzzleNumber)
            .apply()
    }
}
