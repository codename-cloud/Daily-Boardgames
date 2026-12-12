package com.example.wordguess

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class WordGuessStats(
    val played: Int = 0,
    val won: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val bestTimeSeconds: Int? = null,
    val guessDistribution: List<Int> = List(WordGuessEngine.MAX_GUESSES) { 0 }
) {
    val winPercentage: Int
        get() = if (played == 0) 0 else ((won * 100f) / played).toInt()
}

class WordGuessStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("word_guess_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
    }

    fun isHardModePreferred(): Boolean = prefs.getBoolean("hard_mode", false)

    fun setHardModePreferred(enabled: Boolean) {
        prefs.edit().putBoolean("hard_mode", enabled).apply()
    }

    fun getStats(mode: WordGuessMode = WordGuessMode.STANDARD): WordGuessStats {
        val prefix = "${mode.name}_"
        val useLegacy = mode == WordGuessMode.STANDARD &&
            !prefs.contains("${prefix}played") &&
            prefs.contains("played")
        val keyPrefix = if (useLegacy) "" else prefix

        val best = prefs.getInt("${keyPrefix}best_time", -1)
        val distribution = (1..WordGuessEngine.MAX_GUESSES).map { guess ->
            prefs.getInt("${keyPrefix}dist_$guess", 0)
        }
        return WordGuessStats(
            played = prefs.getInt("${keyPrefix}played", 0),
            won = prefs.getInt("${keyPrefix}won", 0),
            currentStreak = prefs.getInt("${keyPrefix}current_streak", 0),
            maxStreak = prefs.getInt("${keyPrefix}max_streak", 0),
            bestTimeSeconds = if (best >= 0) best else null,
            guessDistribution = distribution
        )
    }

    fun getAllStats(): Map<WordGuessMode, WordGuessStats> {
        return WordGuessMode.entries.associateWith { getStats(it) }
    }

    fun recordGameFinished(
        mode: WordGuessMode = WordGuessMode.STANDARD,
        won: Boolean,
        guessesUsed: Int,
        timeSeconds: Int
    ): WordGuessStats {
        val cur = getStats(mode)
        val played = cur.played + 1
        val newWon = if (won) cur.won + 1 else cur.won
        val newStreak = if (won) cur.currentStreak + 1 else 0
        val newMax = maxOf(cur.maxStreak, newStreak)
        val newBest = if (won) {
            if (cur.bestTimeSeconds == null || timeSeconds < cur.bestTimeSeconds) timeSeconds else cur.bestTimeSeconds
        } else {
            cur.bestTimeSeconds
        }

        val updatedDist = cur.guessDistribution.toMutableList()
        if (won && guessesUsed in 1..WordGuessEngine.MAX_GUESSES) {
            updatedDist[guessesUsed - 1] = updatedDist[guessesUsed - 1] + 1
        }

        val prefix = "${mode.name}_"
        prefs.edit().apply {
            putInt("${prefix}played", played)
            putInt("${prefix}won", newWon)
            putInt("${prefix}current_streak", newStreak)
            putInt("${prefix}max_streak", newMax)
            putInt("${prefix}best_time", newBest ?: -1)
            for (i in 1..WordGuessEngine.MAX_GUESSES) {
                putInt("${prefix}dist_$i", updatedDist[i - 1])
            }
            apply()
        }
        return getStats(mode)
    }

    fun saveInProgressGame(saved: WordGuessSavedGame) {
        val obj = JSONObject().apply {
            put("targetWord", saved.targetWord)
            put("submittedGuesses", JSONArray(saved.submittedGuesses))
            put("currentInput", saved.currentInput)
            put("isHardMode", saved.isHardMode)
            put("timerSeconds", saved.timerSeconds.coerceIn(0, 999))
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): WordGuessSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val targetWord = obj.getString("targetWord")
            val guessesArr = obj.optJSONArray("submittedGuesses")
            val guesses = buildList {
                if (guessesArr != null) {
                    for (i in 0 until guessesArr.length()) {
                        add(guessesArr.getString(i))
                    }
                }
            }
            WordGuessSavedGame(
                targetWord = targetWord,
                submittedGuesses = guesses,
                currentInput = obj.optString("currentInput", ""),
                isHardMode = obj.optBoolean("isHardMode", false),
                timerSeconds = obj.optInt("timerSeconds", 0)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearInProgressGame() {
        prefs.edit().remove(KEY_IN_PROGRESS_GAME).apply()
    }

    fun resetStats(mode: WordGuessMode) {
        val prefix = "${mode.name}_"
        prefs.edit().apply {
            remove("${prefix}played")
            remove("${prefix}won")
            remove("${prefix}current_streak")
            remove("${prefix}max_streak")
            remove("${prefix}best_time")
            for (i in 1..WordGuessEngine.MAX_GUESSES) {
                remove("${prefix}dist_$i")
            }
            if (mode == WordGuessMode.STANDARD) {
                remove("played")
                remove("won")
                remove("current_streak")
                remove("max_streak")
                remove("best_time")
                for (i in 1..WordGuessEngine.MAX_GUESSES) {
                    remove("dist_$i")
                }
            }
            apply()
        }
    }

    fun resetStats() {
        WordGuessMode.entries.forEach { resetStats(it) }
    }
}
