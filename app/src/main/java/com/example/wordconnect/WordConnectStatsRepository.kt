package com.example.wordconnect

import android.content.Context
import android.content.SharedPreferences
import com.example.common.MAX_GAME_TIMER_SECONDS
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
        val raw = prefs.getString("difficulty", WordConnectDifficulty.RANDOM.name)
        return WordConnectDifficulty.fromStoredName(raw)
    }

    fun setDifficulty(difficulty: WordConnectDifficulty) {
        prefs.edit().putString("difficulty", difficulty.name).apply()
    }

    fun isUnlimitedHints(): Boolean = prefs.getBoolean("unlimited_hints", false)

    fun setUnlimitedHints(enabled: Boolean) {
        prefs.edit().putBoolean("unlimited_hints", enabled).apply()
    }

    private fun readPuzzlesSolved(effective: WordConnectDifficulty): Int {
        val prefix = "${effective.name}_"
        val useLegacy = effective == WordConnectDifficulty.FOUR_LETTERS &&
            !prefs.contains("${prefix}puzzles_solved") &&
            prefs.contains("puzzles_solved")
        val keyPrefix = if (useLegacy) "" else prefix
        return prefs.getInt("${keyPrefix}puzzles_solved", 0)
    }

    fun getCurrentPuzzleNumber(difficulty: WordConnectDifficulty): Int {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val key = "${effective.name}_current_puzzle_number"
        val fallback = (readPuzzlesSolved(effective) + 1).coerceAtLeast(1)
        return prefs.getInt(key, fallback).coerceAtLeast(1)
    }

    fun advanceToNextPuzzle(difficulty: WordConnectDifficulty): Int {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val next = getCurrentPuzzleNumber(effective) + 1
        prefs.edit().putInt("${effective.name}_current_puzzle_number", next).apply()
        return next
    }

    private fun resolveEffectiveDifficulty(difficulty: WordConnectDifficulty, wordLength: Int?): WordConnectDifficulty {
        if (difficulty != WordConnectDifficulty.RANDOM) return difficulty
        return WordConnectDifficulty.fromWordLength(wordLength)
    }

    fun getStats(difficulty: WordConnectDifficulty): WordConnectStats {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val prefix = "${effective.name}_"
        val useLegacy = effective == WordConnectDifficulty.FOUR_LETTERS &&
            !prefs.contains("${prefix}puzzles_solved") &&
            prefs.contains("puzzles_solved")
        val keyPrefix = if (useLegacy) "" else prefix

        val best = prefs.getInt("${keyPrefix}best_time", -1)
        return WordConnectStats(
            currentPuzzleNumber = getCurrentPuzzleNumber(effective),
            puzzlesSolved = prefs.getInt("${keyPrefix}puzzles_solved", 0),
            wordsFoundTotal = prefs.getInt("${keyPrefix}words_found_total", 0),
            bonusWordsTotal = prefs.getInt("${keyPrefix}bonus_words_total", 0),
            bestTimeSeconds = if (best >= 0) best else null
        )
    }

    fun getAllStats(): Map<WordConnectDifficulty, WordConnectStats> {
        return WordConnectDifficulty.FIXED_SIZES.associateWith { getStats(it) }
    }

    fun recordBonusWordFound(difficulty: WordConnectDifficulty = getDifficulty(), wordLength: Int? = null) {
        val effectiveDiff = resolveEffectiveDifficulty(difficulty, wordLength)
        val prefix = "${effectiveDiff.name}_"
        val useLegacy = effectiveDiff == WordConnectDifficulty.FOUR_LETTERS &&
            !prefs.contains("${prefix}bonus_words_total") &&
            prefs.contains("bonus_words_total")
        val cur = prefs.getInt(if (useLegacy) "bonus_words_total" else "${prefix}bonus_words_total", 0)
        prefs.edit().apply {
            putInt("${prefix}bonus_words_total", cur + 1)
            if (useLegacy) remove("bonus_words_total")
            apply()
        }
    }

    fun recordPuzzleSolved(
        difficulty: WordConnectDifficulty,
        wordLength: Int?,
        targetWordsCount: Int,
        timeSeconds: Int,
        advancePuzzleNumber: Boolean = true
    ): WordConnectStats {
        val effectiveDiff = resolveEffectiveDifficulty(difficulty, wordLength)
        val cur = getStats(effectiveDiff)
        val newBest = if (cur.bestTimeSeconds == null || timeSeconds < cur.bestTimeSeconds) {
            timeSeconds
        } else {
            cur.bestTimeSeconds
        }

        val prefix = "${effectiveDiff.name}_"
        prefs.edit().apply {
            if (advancePuzzleNumber) {
                putInt("${prefix}current_puzzle_number", getCurrentPuzzleNumber(effectiveDiff) + 1)
            }
            putInt("${prefix}puzzles_solved", cur.puzzlesSolved + 1)
            putInt("${prefix}words_found_total", cur.wordsFoundTotal + targetWordsCount)
            putInt("${prefix}bonus_words_total", cur.bonusWordsTotal)
            putInt("${prefix}best_time", newBest)
            if (effectiveDiff == WordConnectDifficulty.FOUR_LETTERS) {
                remove("puzzles_solved")
                remove("words_found_total")
                remove("bonus_words_total")
                remove("best_time")
            }
            apply()
        }
        return getStats(effectiveDiff)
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
            put("timerSeconds", board.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("isDailyChallenge", board.isDailyChallenge)
            if (board.dailyChallengeDate != null) {
                put("dailyChallengeDate", board.dailyChallengeDate)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): WordConnectSavedBoard? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val puzzleNumber = obj.getInt("puzzleNumber")
            val rawDiff = obj.getString("difficulty")
            val difficulty = WordConnectDifficulty.fromStoredName(rawDiff)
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
                dailyChallengeDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearInProgressGame() {
        prefs.edit().remove(KEY_IN_PROGRESS_GAME).apply()
    }

    fun resetStats(difficulty: WordConnectDifficulty) {
        val prefix = "${difficulty.name}_"
        prefs.edit().apply {
            remove("${prefix}current_puzzle_number")
            remove("${prefix}puzzles_solved")
            remove("${prefix}words_found_total")
            remove("${prefix}bonus_words_total")
            remove("${prefix}best_time")
            if (difficulty == WordConnectDifficulty.FOUR_LETTERS) {
                remove("puzzles_solved")
                remove("words_found_total")
                remove("bonus_words_total")
                remove("best_time")
            }
            apply()
        }
    }

    fun resetStats() {
        WordConnectDifficulty.FIXED_SIZES.forEach { resetStats(it) }
    }
}
