package com.example.wordguess

import android.content.Context
import android.content.SharedPreferences
import com.example.common.EpochDayCalendar
import com.example.common.MAX_GAME_TIMER_SECONDS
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

data class DailyAttemptProgress(
    val priorGuesses: Int = 0,
    val priorAttempts: Int = 0
)

class WordGuessStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("word_guess_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_PREFERRED_MODE = "preferred_mode"
        const val KEY_REVEALED_DAILY_KEYS = "revealed_daily_keys"
        const val KEY_DAILY_ATTEMPT_PROGRESS = "daily_attempt_progress_json"
        const val REVEALED_RETENTION_DAYS = 60L
    }

    internal fun dailyWordGroupKey(mode: WordGuessMode): String =
        if (mode.isHurdleMode) "HURDLE" else "SINGLE"

    fun markDailyAnswerRevealed(dateKey: String, mode: WordGuessMode) {
        val groupKey = dailyWordGroupKey(mode)
        val entry = "$dateKey|$groupKey"
        val cutoff = EpochDayCalendar.epochDayToDateString(
            EpochDayCalendar.currentLocalEpochDay() - REVEALED_RETENTION_DAYS
        )
        val updated = prefs.getStringSet(KEY_REVEALED_DAILY_KEYS, emptySet())
            .orEmpty()
            .filterTo(mutableSetOf()) { existing ->
                val datePart = existing.substringBefore('|', "")
                datePart >= cutoff
            }
        updated.add(entry)
        prefs.edit().putStringSet(KEY_REVEALED_DAILY_KEYS, updated).apply()
    }

    fun isDailyAnswerRevealed(dateKey: String, mode: WordGuessMode): Boolean {
        val entry = "$dateKey|${dailyWordGroupKey(mode)}"
        return prefs.getStringSet(KEY_REVEALED_DAILY_KEYS, emptySet()).orEmpty().contains(entry)
    }

    fun getRevealedDailyGroupsForDate(dateKey: String): Set<String> {
        val prefix = "$dateKey|"
        return prefs.getStringSet(KEY_REVEALED_DAILY_KEYS, emptySet())
            .orEmpty()
            .mapNotNullTo(mutableSetOf()) { entry ->
                if (entry.startsWith(prefix)) entry.removePrefix(prefix) else null
            }
    }

    fun getDailyAttemptProgress(dateKey: String, mode: WordGuessMode): DailyAttemptProgress {
        val entryKey = "$dateKey|${dailyWordGroupKey(mode)}"
        val raw = prefs.getString(KEY_DAILY_ATTEMPT_PROGRESS, null) ?: return DailyAttemptProgress()
        return try {
            val root = JSONObject(raw)
            val entry = root.optJSONObject(entryKey) ?: return DailyAttemptProgress()
            DailyAttemptProgress(
                priorGuesses = entry.optInt("guesses", 0).coerceAtLeast(0),
                priorAttempts = entry.optInt("attempts", 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            DailyAttemptProgress()
        }
    }

    fun recordDailyAttemptProgress(
        dateKey: String,
        mode: WordGuessMode,
        guessesUsed: Int,
        attemptsAdded: Int = 1
    ): DailyAttemptProgress {
        val entryKey = "$dateKey|${dailyWordGroupKey(mode)}"
        val cutoff = EpochDayCalendar.epochDayToDateString(
            EpochDayCalendar.currentLocalEpochDay() - REVEALED_RETENTION_DAYS
        )
        val root = try {
            prefs.getString(KEY_DAILY_ATTEMPT_PROGRESS, null)?.let { JSONObject(it) } ?: JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        val pruned = JSONObject()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val datePart = key.substringBefore('|', "")
            if (datePart >= cutoff) {
                root.optJSONObject(key)?.let { pruned.put(key, it) }
            }
        }

        val existing = pruned.optJSONObject(entryKey)
        val updatedGuesses = (existing?.optInt("guesses", 0) ?: 0).coerceAtLeast(0) + guessesUsed.coerceAtLeast(0)
        val updatedAttempts = (existing?.optInt("attempts", 0) ?: 0).coerceAtLeast(0) + attemptsAdded.coerceAtLeast(0)
        pruned.put(
            entryKey,
            JSONObject()
                .put("guesses", updatedGuesses)
                .put("attempts", updatedAttempts)
        )
        prefs.edit().putString(KEY_DAILY_ATTEMPT_PROGRESS, pruned.toString()).apply()
        return DailyAttemptProgress(
            priorGuesses = updatedGuesses,
            priorAttempts = updatedAttempts
        )
    }

    fun isHardModePreferred(): Boolean = prefs.getBoolean("hard_mode", false)

    fun setHardModePreferred(enabled: Boolean) {
        prefs.edit()
            .putBoolean("hard_mode", enabled)
            .putString(KEY_PREFERRED_MODE, WordGuessMode.fromHardMode(enabled).name)
            .apply()
    }

    fun getPreferredMode(): WordGuessMode {
        val stored = prefs.getString(KEY_PREFERRED_MODE, null)
        return WordGuessMode.fromStorageKey(stored)
            ?: WordGuessMode.fromHardMode(isHardModePreferred())
    }

    fun setPreferredMode(mode: WordGuessMode) {
        prefs.edit()
            .putString(KEY_PREFERRED_MODE, mode.name)
            .putBoolean("hard_mode", mode == WordGuessMode.HARD)
            .apply()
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
        return getStats(mode)
    }

    fun saveInProgressGame(saved: WordGuessSavedGame) {
        val obj = JSONObject().apply {
            put("targetWord", saved.targetWord)
            put("submittedGuesses", JSONArray(saved.submittedGuesses))
            put("currentInput", saved.currentInput)
            put("isHardMode", saved.isHardMode)
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("isHurdleMode", saved.isHurdleMode)
            put("hurdleRound", saved.hurdleRound)
            put("hurdleTargetWords", JSONArray(saved.hurdleTargetWords))
            put("hurdleSolvedAnswers", JSONArray(saved.hurdleSolvedAnswers))
            put("pendingHurdleAdvance", saved.pendingHurdleAdvance)
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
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
            val hurdleTargetsArr = obj.optJSONArray("hurdleTargetWords")
            val hurdleTargets = buildList {
                if (hurdleTargetsArr != null) {
                    for (i in 0 until hurdleTargetsArr.length()) {
                        add(hurdleTargetsArr.getString(i))
                    }
                }
            }
            val hurdleSolvedArr = obj.optJSONArray("hurdleSolvedAnswers")
            val hurdleSolved = buildList {
                if (hurdleSolvedArr != null) {
                    for (i in 0 until hurdleSolvedArr.length()) {
                        add(hurdleSolvedArr.getString(i))
                    }
                }
            }
            WordGuessSavedGame(
                targetWord = targetWord,
                submittedGuesses = guesses,
                currentInput = obj.optString("currentInput", ""),
                isHardMode = obj.optBoolean("isHardMode", false),
                timerSeconds = obj.optInt("timerSeconds", 0),
                isHurdleMode = obj.optBoolean("isHurdleMode", false),
                hurdleRound = obj.optInt("hurdleRound", 1),
                hurdleTargetWords = hurdleTargets,
                hurdleSolvedAnswers = hurdleSolved,
                pendingHurdleAdvance = obj.optBoolean("pendingHurdleAdvance", false),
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
