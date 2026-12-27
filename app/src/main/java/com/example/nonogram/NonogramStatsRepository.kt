package com.example.nonogram

import android.content.Context
import android.content.SharedPreferences
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONArray
import org.json.JSONObject

class NonogramStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("nonogram_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_CHECK_MISTAKES = "check_mistakes_enabled"
        const val KEY_AUTO_CROSS_LINES = "auto_cross_lines_enabled"
        const val KEY_DRAG_TO_FILL = "drag_to_fill_enabled"
        const val KEY_PREFERRED_DIFFICULTY = "preferred_difficulty"
    }

    fun getPreferredDifficulty(): NonogramDifficulty {
        val raw = prefs.getString(KEY_PREFERRED_DIFFICULTY, null) ?: return NonogramDifficulty.EASY
        return try {
            NonogramDifficulty.valueOf(raw)
        } catch (_: Exception) {
            NonogramDifficulty.EASY
        }
    }

    fun setPreferredDifficulty(difficulty: NonogramDifficulty) {
        prefs.edit().putString(KEY_PREFERRED_DIFFICULTY, difficulty.name).apply()
    }

    fun isCheckMistakesEnabled(): Boolean = prefs.getBoolean(KEY_CHECK_MISTAKES, true)

    fun setCheckMistakesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CHECK_MISTAKES, enabled).apply()
    }

    fun isAutoCrossLinesEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CROSS_LINES, true)

    fun setAutoCrossLinesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CROSS_LINES, enabled).apply()
    }

    fun isDragToFillEnabled(): Boolean = prefs.getBoolean(KEY_DRAG_TO_FILL, false)

    fun setDragToFillEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DRAG_TO_FILL, enabled).apply()
    }

    fun getStats(difficulty: NonogramDifficulty): NonogramStats {
        val played = prefs.getInt("${difficulty.name}_played", 0)
        val won = prefs.getInt("${difficulty.name}_won", 0)
        val bestTime = prefs.getInt("${difficulty.name}_best_time", -1).let { if (it >= 0) it else null }
        val currStreak = prefs.getInt("${difficulty.name}_curr_streak", 0)
        val maxStreak = prefs.getInt("${difficulty.name}_max_streak", 0)
        return NonogramStats(played, won, bestTime, currStreak, maxStreak)
    }

    fun recordGameFinished(difficulty: NonogramDifficulty, won: Boolean, timeSeconds: Int): NonogramStats {
        val current = getStats(difficulty)
        val newPlayed = current.played + 1
        val newWon = if (won) current.won + 1 else current.won
        val newBestTime = if (won) {
            if (current.bestTimeSeconds == null || timeSeconds < current.bestTimeSeconds) timeSeconds else current.bestTimeSeconds
        } else current.bestTimeSeconds
        val newCurrStreak = if (won) current.currentStreak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newCurrStreak)

        prefs.edit().apply {
            putInt("${difficulty.name}_played", newPlayed)
            putInt("${difficulty.name}_won", newWon)
            if (newBestTime != null) putInt("${difficulty.name}_best_time", newBestTime)
            putInt("${difficulty.name}_curr_streak", newCurrStreak)
            putInt("${difficulty.name}_max_streak", newMaxStreak)
            apply()
        }
        return NonogramStats(newPlayed, newWon, newBestTime, newCurrStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: NonogramSavedGame) {
        val solArr = JSONArray()
        for (row in saved.solution) {
            solArr.put(row.joinToString("") { if (it) "1" else "0" })
        }

        val gridArr = JSONArray()
        for (row in saved.playerGrid) {
            gridArr.put(
                row.joinToString("") { cell ->
                    when (cell) {
                        NonogramCellState.EMPTY -> "."
                        NonogramCellState.FILLED -> "#"
                        NonogramCellState.CROSSED -> "X"
                    }
                }
            )
        }

        val obj = JSONObject().apply {
            put("difficulty", saved.difficulty.name)
            put("puzzleId", saved.puzzleId)
            put("puzzleTitle", saved.puzzleTitle)
            put("size", saved.size)
            put("solution", solArr)
            put("playerGrid", gridArr)
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("mistakes", saved.mistakes.coerceAtLeast(0))
            put("resetCount", saved.resetCount.coerceAtLeast(0))
            put("activeTool", saved.activeTool.name)
            put("hintsUsed", saved.hintsUsed.coerceAtLeast(0))
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): NonogramSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val difficulty = NonogramDifficulty.valueOf(obj.getString("difficulty"))
            val size = obj.getInt("size")
            if (size != difficulty.gridSize) return null

            val solArr = obj.getJSONArray("solution")
            val gridArr = obj.getJSONArray("playerGrid")
            if (solArr.length() != size || gridArr.length() != size) return null

            val solution = List(size) { r ->
                val rowStr = solArr.getString(r)
                if (rowStr.length != size) return null
                rowStr.map { it == '1' }
            }

            val playerGrid = List(size) { r ->
                val rowStr = gridArr.getString(r)
                if (rowStr.length != size) return null
                rowStr.map { ch ->
                    when (ch) {
                        '#' -> NonogramCellState.FILLED
                        'X' -> NonogramCellState.CROSSED
                        else -> NonogramCellState.EMPTY
                    }
                }
            }

            val activeTool = try {
                NonogramTool.valueOf(obj.optString("activeTool", NonogramTool.FILL.name))
            } catch (_: Exception) {
                NonogramTool.FILL
            }

            NonogramSavedGame(
                difficulty = difficulty,
                puzzleId = obj.getString("puzzleId"),
                puzzleTitle = obj.optString("puzzleTitle", "Picture"),
                size = size,
                solution = solution,
                playerGrid = playerGrid,
                timerSeconds = obj.optInt("timerSeconds", 0),
                mistakes = obj.optInt("mistakes", 0),
                resetCount = obj.optInt("resetCount", 0),
                activeTool = activeTool,
                hintsUsed = obj.optInt("hintsUsed", 0),
                isDailyChallenge = obj.optBoolean("isDailyChallenge", false),
                dailyChallengeDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearInProgressGame() {
        prefs.edit().remove(KEY_IN_PROGRESS_GAME).apply()
    }

    fun getPlayedCuratedIds(difficulty: NonogramDifficulty): Set<String> {
        return prefs.getStringSet("${difficulty.name}_played_curated_ids", emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun markCuratedPuzzlePlayed(difficulty: NonogramDifficulty, puzzleId: String) {
        val updated = getPlayedCuratedIds(difficulty) + puzzleId
        prefs.edit().putStringSet("${difficulty.name}_played_curated_ids", updated).apply()
    }

    fun clearPlayedCuratedIds(difficulty: NonogramDifficulty) {
        prefs.edit().remove("${difficulty.name}_played_curated_ids").apply()
    }

    fun resetStats(difficulty: NonogramDifficulty) {
        prefs.edit().apply {
            remove("${difficulty.name}_played")
            remove("${difficulty.name}_won")
            remove("${difficulty.name}_best_time")
            remove("${difficulty.name}_curr_streak")
            remove("${difficulty.name}_max_streak")
            apply()
        }
    }
}
