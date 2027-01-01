package com.example.wordconnect

import android.content.Context
import android.content.SharedPreferences
import com.example.common.EpochDayCalendar
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONArray
import org.json.JSONObject

data class WordConnectStats(
    val currentPuzzleNumber: Int = 1,
    val puzzlesSolved: Int = 0,
    val wordsFoundTotal: Int = 0,
    val bonusWordsTotal: Int = 0,
    val bestTimeSeconds: Int? = null,
    val highestPuzzleNumber: Int = currentPuzzleNumber
)

class WordConnectStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("word_connect_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val PREFIX_SAVED_PUZZLE = "saved_puzzle_"
        const val PREFIX_SAVED_DAILY = "saved_daily_"
        const val DAILY_RETENTION_DAYS = 60L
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

    fun getHighestPuzzleNumber(difficulty: WordConnectDifficulty): Int {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val current = getCurrentPuzzleNumber(effective)
        val stored = prefs.getInt("${effective.name}_highest_puzzle_number", current)
        return maxOf(stored, current).coerceAtLeast(1)
    }

    fun setCurrentPuzzleNumber(difficulty: WordConnectDifficulty, puzzleNumber: Int): Int {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val safeNumber = puzzleNumber.coerceAtLeast(1)
        val nextHighest = maxOf(getHighestPuzzleNumber(effective), safeNumber)
        prefs.edit()
            .putInt("${effective.name}_current_puzzle_number", safeNumber)
            .putInt("${effective.name}_highest_puzzle_number", nextHighest)
            .apply()
        return safeNumber
    }

    fun advanceToNextPuzzle(difficulty: WordConnectDifficulty): Int {
        val effective = resolveEffectiveDifficulty(difficulty, wordLength = null)
        val next = getCurrentPuzzleNumber(effective) + 1
        val nextHighest = maxOf(getHighestPuzzleNumber(effective), next)
        prefs.edit()
            .putInt("${effective.name}_current_puzzle_number", next)
            .putInt("${effective.name}_highest_puzzle_number", nextHighest)
            .apply()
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
        val currentPuzzle = getCurrentPuzzleNumber(effective)
        return WordConnectStats(
            currentPuzzleNumber = currentPuzzle,
            puzzlesSolved = prefs.getInt("${keyPrefix}puzzles_solved", 0),
            wordsFoundTotal = prefs.getInt("${keyPrefix}words_found_total", 0),
            bonusWordsTotal = prefs.getInt("${keyPrefix}bonus_words_total", 0),
            bestTimeSeconds = if (best >= 0) best else null,
            highestPuzzleNumber = maxOf(
                prefs.getInt("${prefix}highest_puzzle_number", currentPuzzle),
                currentPuzzle
            )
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
                val nextPuzzle = getCurrentPuzzleNumber(effectiveDiff) + 1
                val nextHighest = maxOf(getHighestPuzzleNumber(effectiveDiff), nextPuzzle)
                putInt("${prefix}current_puzzle_number", nextPuzzle)
                putInt("${prefix}highest_puzzle_number", nextHighest)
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

    private fun puzzleProgressKey(size: WordConnectDifficulty, puzzleNumber: Int): String {
        val effective = resolveEffectiveDifficulty(size, wordLength = null)
        return "${PREFIX_SAVED_PUZZLE}${effective.name}_${puzzleNumber.coerceAtLeast(1)}"
    }

    private fun dailyProgressKey(dateKey: String, mode: WordConnectDifficulty): String {
        return "${PREFIX_SAVED_DAILY}${dateKey}_${mode.name}"
    }

    fun saveInProgressGame(board: WordConnectSavedBoard) {
        val encoded = encodeSavedBoard(board)
        val editor = prefs.edit().putString(KEY_IN_PROGRESS_GAME, encoded)
        val perPuzzleKey = if (board.isDailyChallenge && board.dailyChallengeDate != null) {
            pruneOldSavedDailyEntries(editor)
            dailyProgressKey(board.dailyChallengeDate, board.difficulty)
        } else {
            val resolvedSize = WordConnectDifficulty.fromWordLength(board.seedWord.length)
            puzzleProgressKey(resolvedSize, board.puzzleNumber)
        }
        editor.putString(perPuzzleKey, encoded).apply()
    }

    private fun pruneOldSavedDailyEntries(editor: SharedPreferences.Editor) {
        val cutoff = EpochDayCalendar.epochDayToDateString(
            EpochDayCalendar.currentLocalEpochDay() - DAILY_RETENTION_DAYS
        )
        prefs.all.keys.forEach { key ->
            if (!key.startsWith(PREFIX_SAVED_DAILY)) return@forEach
            val datePart = key.removePrefix(PREFIX_SAVED_DAILY).take(10)
            if (EpochDayCalendar.parseDateToEpochDay(datePart) != null && datePart < cutoff) {
                editor.remove(key)
            }
        }
    }

    fun loadInProgressGame(): WordConnectSavedBoard? {
        return decodeSavedBoard(prefs.getString(KEY_IN_PROGRESS_GAME, null))
    }

    fun loadSavedPuzzle(
        size: WordConnectDifficulty,
        puzzleNumber: Int,
        isDailyChallenge: Boolean = false,
        dailyDate: String? = null
    ): WordConnectSavedBoard? {
        val key = if (isDailyChallenge && dailyDate != null) {
            dailyProgressKey(dailyDate, size)
        } else {
            puzzleProgressKey(size, puzzleNumber)
        }
        return decodeSavedBoard(prefs.getString(key, null))
    }

    fun clearSavedPuzzle(
        size: WordConnectDifficulty,
        puzzleNumber: Int,
        isDailyChallenge: Boolean = false,
        dailyDate: String? = null
    ) {
        val key = if (isDailyChallenge && dailyDate != null) {
            dailyProgressKey(dailyDate, size)
        } else {
            puzzleProgressKey(size, puzzleNumber)
        }
        prefs.edit().remove(key).apply()
    }

    fun getSavedPuzzleNumbers(size: WordConnectDifficulty): Set<Int> {
        val effective = resolveEffectiveDifficulty(size, wordLength = null)
        val prefix = "${PREFIX_SAVED_PUZZLE}${effective.name}_"
        return prefs.all.keys
            .asSequence()
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .filter { it >= 1 }
            .toSet()
    }

    fun getAllSavedPuzzleNumbers(): Map<WordConnectDifficulty, Set<Int>> {
        val buckets = WordConnectDifficulty.FIXED_SIZES.associateWith { mutableSetOf<Int>() }
        for (key in prefs.all.keys) {
            if (!key.startsWith(PREFIX_SAVED_PUZZLE)) continue
            val remainder = key.removePrefix(PREFIX_SAVED_PUZZLE)
            val sepIdx = remainder.lastIndexOf('_')
            if (sepIdx <= 0) continue
            val diffName = remainder.substring(0, sepIdx)
            val num = remainder.substring(sepIdx + 1).toIntOrNull() ?: continue
            if (num < 1) continue
            val diff = WordConnectDifficulty.FIXED_SIZES.firstOrNull { it.name == diffName } ?: continue
            buckets[diff]?.add(num)
        }
        return buckets
    }

    private fun encodeSavedBoard(board: WordConnectSavedBoard): String {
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
        return obj.toString()
    }

    private fun decodeSavedBoard(raw: String?): WordConnectSavedBoard? {
        if (raw == null) return null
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
        val savedPuzzlePrefix = "${PREFIX_SAVED_PUZZLE}${difficulty.name}_"
        val savedDailySuffix = "_${difficulty.name}"
        prefs.edit().apply {
            remove("${prefix}current_puzzle_number")
            remove("${prefix}highest_puzzle_number")
            remove("${prefix}puzzles_solved")
            remove("${prefix}words_found_total")
            remove("${prefix}bonus_words_total")
            remove("${prefix}best_time")
            prefs.all.keys.forEach { key ->
                if (key.startsWith(savedPuzzlePrefix) ||
                    (key.startsWith(PREFIX_SAVED_DAILY) && key.endsWith(savedDailySuffix))
                ) {
                    remove(key)
                }
            }
            if (difficulty == WordConnectDifficulty.FOUR_LETTERS) {
                remove("puzzles_solved")
                remove("words_found_total")
                remove("bonus_words_total")
                remove("best_time")
            }
            val inProgress = loadInProgressGame()
            if (inProgress != null) {
                val matchesDifficulty = inProgress.difficulty == difficulty ||
                    (!inProgress.isDailyChallenge &&
                        WordConnectDifficulty.fromWordLength(inProgress.seedWord.length) == difficulty)
                if (matchesDifficulty) {
                    remove(KEY_IN_PROGRESS_GAME)
                }
            }
            apply()
        }
    }

    fun resetStats() {
        val randomDailySuffix = "_${WordConnectDifficulty.RANDOM.name}"
        WordConnectDifficulty.FIXED_SIZES.forEach { resetStats(it) }
        prefs.edit().apply {
            remove(KEY_IN_PROGRESS_GAME)
            prefs.all.keys.forEach { key ->
                if (key.startsWith(PREFIX_SAVED_DAILY) && key.endsWith(randomDailySuffix)) {
                    remove(key)
                }
            }
            apply()
        }
    }
}
