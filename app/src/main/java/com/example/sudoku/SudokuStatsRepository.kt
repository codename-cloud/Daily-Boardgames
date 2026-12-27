package com.example.sudoku

import android.content.Context
import android.content.SharedPreferences
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONArray
import org.json.JSONObject

class SudokuStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sudoku_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_PREFERRED_DIFFICULTY = "preferred_difficulty"
    }

    fun getPreferredDifficulty(): SudokuDifficulty {
        val raw = prefs.getString(KEY_PREFERRED_DIFFICULTY, null) ?: return SudokuDifficulty.EASY
        return try {
            SudokuDifficulty.valueOf(raw)
        } catch (_: Exception) {
            SudokuDifficulty.EASY
        }
    }

    fun setPreferredDifficulty(difficulty: SudokuDifficulty) {
        prefs.edit().putString(KEY_PREFERRED_DIFFICULTY, difficulty.name).apply()
    }

    fun getStats(difficulty: SudokuDifficulty): SudokuStats {
        val played = prefs.getInt("${difficulty.name}_played", 0)
        val won = prefs.getInt("${difficulty.name}_won", 0)
        val bestTime = prefs.getInt("${difficulty.name}_best_time", -1).let { if (it >= 0) it else null }
        val currStreak = prefs.getInt("${difficulty.name}_curr_streak", 0)
        val maxStreak = prefs.getInt("${difficulty.name}_max_streak", 0)
        return SudokuStats(played, won, bestTime, currStreak, maxStreak)
    }

    fun recordGameFinished(difficulty: SudokuDifficulty, won: Boolean, timeSeconds: Int): SudokuStats {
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
        return SudokuStats(newPlayed, newWon, newBestTime, newCurrStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: SudokuSavedGame) {
        val boardArr = JSONArray()
        for (row in saved.board) {
            val rowArr = JSONArray()
            for (cell in row) {
                rowArr.put(JSONObject().apply {
                    put("v", cell.value)
                    put("s", cell.solution)
                    put("g", cell.isGiven)
                    put("e", cell.isError)
                    put("n", JSONArray(cell.notes.sorted()))
                })
            }
            boardArr.put(rowArr)
        }
        val obj = JSONObject().apply {
            put("difficulty", saved.difficulty.name)
            put("board", boardArr)
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("mistakes", saved.mistakes.coerceAtLeast(0))
            put("resetCount", saved.resetCount.coerceAtLeast(0))
            put("isNotesMode", saved.isNotesMode)
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): SudokuSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val difficulty = SudokuDifficulty.valueOf(obj.getString("difficulty"))
            val boardArr = obj.getJSONArray("board")
            if (boardArr.length() != 9) return null

            val board = List(9) { r ->
                val rowArr = boardArr.getJSONArray(r)
                if (rowArr.length() != 9) return null
                List(9) { c ->
                    val cellObj = rowArr.getJSONObject(c)
                    val notesArr = cellObj.optJSONArray("n")
                    val notes = buildSet {
                        if (notesArr != null) {
                            for (i in 0 until notesArr.length()) {
                                val digit = notesArr.getInt(i)
                                if (digit in 1..9) add(digit)
                            }
                        }
                    }
                    SudokuCell(
                        row = r,
                        col = c,
                        value = cellObj.getInt("v").coerceIn(0, 9),
                        solution = cellObj.getInt("s").coerceIn(1, 9),
                        isGiven = cellObj.getBoolean("g"),
                        notes = notes,
                        isError = cellObj.optBoolean("e", false)
                    )
                }
            }

            SudokuSavedGame(
                difficulty = difficulty,
                board = board,
                timerSeconds = obj.optInt("timerSeconds", 0),
                mistakes = obj.optInt("mistakes", 0),
                resetCount = obj.optInt("resetCount", 0),
                isNotesMode = obj.optBoolean("isNotesMode", false),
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

    fun resetStats(difficulty: SudokuDifficulty) {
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
