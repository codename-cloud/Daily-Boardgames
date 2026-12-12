package com.example.wordconnect

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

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

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
    }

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

    fun getCurrentPuzzleNumber(): Int = prefs.getInt("current_puzzle_number", 1).coerceAtLeast(1)

    fun advanceToNextPuzzle(): Int {
        val next = getCurrentPuzzleNumber() + 1
        prefs.edit().putInt("current_puzzle_number", next).apply()
        return next
    }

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
        advancePuzzleNumber: Boolean = true
    ): WordConnectStats {
        val cur = getStats()
        val newBest = if (cur.bestTimeSeconds == null || timeSeconds < cur.bestTimeSeconds) {
            timeSeconds
        } else {
            cur.bestTimeSeconds
        }

        prefs.edit().apply {
            if (advancePuzzleNumber) {
                putInt("current_puzzle_number", cur.currentPuzzleNumber + 1)
            }
            putInt("puzzles_solved", cur.puzzlesSolved + 1)
            putInt("words_found_total", cur.wordsFoundTotal + targetWordsCount)
            putInt("best_time", newBest)
            apply()
        }
        return getStats()
    }

    fun saveInProgressGame(board: WordConnectSavedBoard) {
        val obj = JSONObject().apply {
            put("puzzleNumber", board.puzzleNumber)
            put("difficulty", board.difficulty.name)
            put("seedWord", board.seedWord)
            put("wheelOrder", JSONArray(board.wheelOrder))
            put("foundWords", JSONArray(board.foundWords.toList()))
            put("revealedCells", JSONArray().apply {
                board.revealedCells.forEach { coord ->
                    put(JSONObject().apply {
                        put("r", coord.row)
                        put("c", coord.col)
                    })
                }
            })
            put("bonusWordsFound", JSONArray(board.bonusWordsFound))
            put("hintsRemaining", board.hintsRemaining.coerceAtLeast(0))
            put(
                "bonusProgressTowardHint",
                board.bonusProgressTowardHint.coerceIn(0, WordConnectEngine.BONUS_WORDS_PER_HINT - 1)
            )
            put("timerSeconds", board.timerSeconds.coerceIn(0, 999))
            put("isDailyChallenge", board.isDailyChallenge)
            if (board.dailyChallengeDate != null) {
                put("dailyChallengeDate", board.dailyChallengeDate)
            }
            if (board.dailyChallengeSeed != 0L) {
                put("dailyChallengeSeed", board.dailyChallengeSeed)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): WordConnectSavedBoard? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val puzzleNumber = obj.getInt("puzzleNumber")
            val difficulty = WordConnectDifficulty.valueOf(obj.getString("difficulty"))
            val seedWord = obj.getString("seedWord")

            val wheelArr = obj.optJSONArray("wheelOrder")
            val wheelOrder = buildList {
                if (wheelArr != null) {
                    for (i in 0 until wheelArr.length()) {
                        add(wheelArr.getInt(i))
                    }
                }
            }

            val foundArr = obj.optJSONArray("foundWords")
            val foundWords = buildSet {
                if (foundArr != null) {
                    for (i in 0 until foundArr.length()) {
                        add(foundArr.getString(i))
                    }
                }
            }

            val revealedArr = obj.optJSONArray("revealedCells")
            val revealedCells = buildSet {
                if (revealedArr != null) {
                    for (i in 0 until revealedArr.length()) {
                        val cellObj = revealedArr.getJSONObject(i)
                        add(GridCoord(cellObj.getInt("r"), cellObj.getInt("c")))
                    }
                }
            }

            val bonusArr = obj.optJSONArray("bonusWordsFound")
            val bonusWords = buildList {
                if (bonusArr != null) {
                    for (i in 0 until bonusArr.length()) {
                        add(bonusArr.getString(i))
                    }
                }
            }

            WordConnectSavedBoard(
                puzzleNumber = puzzleNumber,
                difficulty = difficulty,
                seedWord = seedWord,
                wheelOrder = wheelOrder,
                foundWords = foundWords,
                revealedCells = revealedCells,
                bonusWordsFound = bonusWords,
                hintsRemaining = obj.optInt("hintsRemaining", 0),
                bonusProgressTowardHint = obj.optInt("bonusProgressTowardHint", 0),
                timerSeconds = obj.optInt("timerSeconds", 0),
                isDailyChallenge = obj.optBoolean("isDailyChallenge", false),
                dailyChallengeDate = obj.optString("dailyChallengeDate", "").ifBlank { null },
                dailyChallengeSeed = obj.optLong("dailyChallengeSeed", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearInProgressGame() {
        prefs.edit().remove(KEY_IN_PROGRESS_GAME).apply()
    }

    fun resetStats() {
        val difficulty = getDifficulty()
        val unlimitedHints = isUnlimitedHints()
        val puzzleNumber = getCurrentPuzzleNumber()
        val inProgress = prefs.getString(KEY_IN_PROGRESS_GAME, null)
        prefs.edit()
            .clear()
            .putString("difficulty", difficulty.name)
            .putBoolean("unlimited_hints", unlimitedHints)
            .putInt("current_puzzle_number", puzzleNumber)
            .apply {
                if (inProgress != null) {
                    putString(KEY_IN_PROGRESS_GAME, inProgress)
                }
            }
            .apply()
    }
}
