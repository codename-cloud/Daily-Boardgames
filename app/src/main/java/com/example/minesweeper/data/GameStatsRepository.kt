package com.example.minesweeper.data

import android.content.Context
import android.content.SharedPreferences
import com.example.common.MAX_GAME_TIMER_SECONDS
import com.example.minesweeper.model.Cell
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.model.InteractionMode
import org.json.JSONObject

data class DifficultyStats(
    val played: Int = 0,
    val won: Int = 0,
    val bestTimeSeconds: Int? = null,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0
) {
    val winPercentage: Int
        get() = if (played > 0) (won * 100) / played else 0
}

data class MinesweeperSavedGame(
    val difficulty: Difficulty,
    val board: List<List<Cell>>,
    val timerSeconds: Int,
    val interactionMode: InteractionMode,
    val isExpertRotated: Boolean,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class GameStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("minesweeper_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_LAST_DIFFICULTY = "last_difficulty_json"
    }

    fun getLastDifficulty(): Difficulty {
        val raw = prefs.getString(KEY_LAST_DIFFICULTY, null) ?: return Difficulty.BEGINNER
        return try {
            val obj = JSONObject(raw)
            val type = DifficultyType.valueOf(obj.getString("type"))
            val rows = obj.getInt("rows")
            val cols = obj.getInt("cols")
            val mines = obj.getInt("minesCount")
            if (rows <= 0 || cols <= 0 || mines <= 0 || mines >= rows * cols) {
                return Difficulty.BEGINNER
            }
            Difficulty(
                type = type,
                name = obj.getString("name"),
                rows = rows,
                cols = cols,
                mines = mines,
                description = obj.getString("description")
            )
        } catch (_: Exception) {
            Difficulty.BEGINNER
        }
    }

    fun saveLastDifficulty(difficulty: Difficulty) {
        val obj = JSONObject().apply {
            put("type", difficulty.type.name)
            put("name", difficulty.name)
            put("rows", difficulty.rows)
            put("cols", difficulty.cols)
            put("minesCount", difficulty.mines)
            put("description", difficulty.description)
        }
        prefs.edit().putString(KEY_LAST_DIFFICULTY, obj.toString()).apply()
    }

    fun getStats(type: DifficultyType): DifficultyStats {
        val played = prefs.getInt("${type.name}_played", 0)
        val won = prefs.getInt("${type.name}_won", 0)
        val bestTime = prefs.getInt("${type.name}_best_time", -1).let { if (it >= 0) it else null }
        val currentStreak = prefs.getInt("${type.name}_curr_streak", 0)
        val maxStreak = prefs.getInt("${type.name}_max_streak", 0)
        return DifficultyStats(played, won, bestTime, currentStreak, maxStreak)
    }

    fun recordGameFinished(type: DifficultyType, won: Boolean, timeSeconds: Int): DifficultyStats {
        val current = getStats(type)
        val newPlayed = current.played + 1
        val newWon = if (won) current.won + 1 else current.won
        val newBestTime = if (won) {
            if (current.bestTimeSeconds == null || timeSeconds < current.bestTimeSeconds) timeSeconds else current.bestTimeSeconds
        } else current.bestTimeSeconds
        val newCurrentStreak = if (won) current.currentStreak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newCurrentStreak)

        prefs.edit().apply {
            putInt("${type.name}_played", newPlayed)
            putInt("${type.name}_won", newWon)
            if (newBestTime != null) putInt("${type.name}_best_time", newBestTime)
            putInt("${type.name}_curr_streak", newCurrentStreak)
            putInt("${type.name}_max_streak", newMaxStreak)
            apply()
        }
        return DifficultyStats(newPlayed, newWon, newBestTime, newCurrentStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: MinesweeperSavedGame) {
        val rows = saved.difficulty.rows
        val cols = saved.difficulty.cols
        if (saved.board.size != rows || saved.board.any { it.size != cols }) return

        val total = rows * cols
        val mines = StringBuilder(total)
        val revealed = StringBuilder(total)
        val flagged = StringBuilder(total)
        val adj = StringBuilder(total)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = saved.board[r][c]
                mines.append(if (cell.isMine) '1' else '0')
                revealed.append(if (cell.isRevealed) '1' else '0')
                flagged.append(if (cell.isFlagged) '1' else '0')
                adj.append(cell.adjacentMines.coerceIn(0, 8).digitToChar())
            }
        }

        val obj = JSONObject().apply {
            put("type", saved.difficulty.type.name)
            put("name", saved.difficulty.name)
            put("rows", rows)
            put("cols", cols)
            put("minesCount", saved.difficulty.mines)
            put("description", saved.difficulty.description)
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("interactionMode", saved.interactionMode.name)
            put("isExpertRotated", saved.isExpertRotated)
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
            put("mines", mines.toString())
            put("revealed", revealed.toString())
            put("flagged", flagged.toString())
            put("adj", adj.toString())
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): MinesweeperSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val type = DifficultyType.valueOf(obj.getString("type"))
            val rows = obj.getInt("rows")
            val cols = obj.getInt("cols")
            val minesCount = obj.getInt("minesCount")
            if (rows <= 0 || cols <= 0 || minesCount <= 0 || minesCount >= rows * cols) return null

            val minesStr = obj.getString("mines")
            val revealedStr = obj.getString("revealed")
            val flaggedStr = obj.getString("flagged")
            val adjStr = obj.getString("adj")
            val expectedLen = rows * cols
            if (minesStr.length != expectedLen ||
                revealedStr.length != expectedLen ||
                flaggedStr.length != expectedLen ||
                adjStr.length != expectedLen
            ) {
                return null
            }

            val difficulty = Difficulty(
                type = type,
                name = obj.getString("name"),
                rows = rows,
                cols = cols,
                mines = minesCount,
                description = obj.getString("description")
            )
            val interactionMode = try {
                InteractionMode.valueOf(obj.optString("interactionMode", InteractionMode.DIG.name))
            } catch (_: Exception) {
                InteractionMode.DIG
            }

            val board = List(rows) { r ->
                List(cols) { c ->
                    val idx = r * cols + c
                    Cell(
                        row = r,
                        col = c,
                        isMine = minesStr[idx] == '1',
                        isRevealed = revealedStr[idx] == '1',
                        isFlagged = flaggedStr[idx] == '1',
                        adjacentMines = (adjStr[idx] - '0').coerceIn(0, 8)
                    )
                }
            }

            val dailyDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotEmpty() }
            MinesweeperSavedGame(
                difficulty = difficulty,
                board = board,
                timerSeconds = obj.optInt("timerSeconds", 0),
                interactionMode = interactionMode,
                isExpertRotated = obj.optBoolean("isExpertRotated", false),
                isDailyChallenge = obj.optBoolean("isDailyChallenge", false),
                dailyChallengeDate = dailyDate
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearInProgressGame() {
        prefs.edit().remove(KEY_IN_PROGRESS_GAME).apply()
    }

    fun resetStats(type: DifficultyType) {
        prefs.edit().apply {
            remove("${type.name}_played")
            remove("${type.name}_won")
            remove("${type.name}_best_time")
            remove("${type.name}_curr_streak")
            remove("${type.name}_max_streak")
            apply()
        }
    }
}
