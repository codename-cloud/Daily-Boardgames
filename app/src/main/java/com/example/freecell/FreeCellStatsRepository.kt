package com.example.freecell

import android.content.Context
import android.content.SharedPreferences
import com.example.cards.CardSerialization
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONObject

data class FreeCellSavedGame(
    val game: FreeCellGameState,
    val initialDeal: FreeCellGameState,
    val timerSeconds: Int,
    val isAutoFoundationEnabled: Boolean,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class FreeCellStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("freecell_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
    }

    fun getStats(): FreeCellStats {
        val played = prefs.getInt("played", 0)
        val won = prefs.getInt("won", 0)
        val bestTime = prefs.getInt("best_time", -1).let { if (it >= 0) it else null }
        val bestMoves = prefs.getInt("best_moves", -1).let { if (it > 0) it else null }
        val currStreak = prefs.getInt("curr_streak", 0)
        val maxStreak = prefs.getInt("max_streak", 0)
        return FreeCellStats(played, won, bestTime, bestMoves, currStreak, maxStreak)
    }

    fun recordGameFinished(won: Boolean, timeSeconds: Int, moves: Int): FreeCellStats {
        val current = getStats()
        val newPlayed = current.played + 1
        val newWon = if (won) current.won + 1 else current.won
        val newBestTime = if (won) {
            if (current.bestTimeSeconds == null || timeSeconds < current.bestTimeSeconds) timeSeconds else current.bestTimeSeconds
        } else current.bestTimeSeconds
        val newBestMoves = if (won) {
            if (current.bestMoves == null || moves < current.bestMoves) moves else current.bestMoves
        } else current.bestMoves
        val newCurrStreak = if (won) current.currentStreak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newCurrStreak)

        prefs.edit().apply {
            putInt("played", newPlayed)
            putInt("won", newWon)
            if (newBestTime != null) putInt("best_time", newBestTime)
            if (newBestMoves != null) putInt("best_moves", newBestMoves)
            putInt("curr_streak", newCurrStreak)
            putInt("max_streak", newMaxStreak)
            apply()
        }
        return FreeCellStats(newPlayed, newWon, newBestTime, newBestMoves, newCurrStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: FreeCellSavedGame) {
        val obj = JSONObject().apply {
            put("game", gameStateToJson(saved.game))
            put("initialDeal", gameStateToJson(saved.initialDeal))
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("isAutoFoundationEnabled", saved.isAutoFoundationEnabled)
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): FreeCellSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val game = gameStateFromJson(obj.getJSONObject("game")) ?: return null
            val initialDeal = gameStateFromJson(obj.optJSONObject("initialDeal") ?: obj.getJSONObject("game"))
                ?: game
            val dailyDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotEmpty() }
            FreeCellSavedGame(
                game = game,
                initialDeal = initialDeal,
                timerSeconds = obj.optInt("timerSeconds", 0),
                isAutoFoundationEnabled = obj.optBoolean("isAutoFoundationEnabled", true),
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

    private fun gameStateToJson(state: FreeCellGameState): JSONObject = JSONObject().apply {
        put("dealNumber", state.dealNumber)
        put("freeCells", CardSerialization.nullableCardListToJson(state.freeCells))
        put("foundations", CardSerialization.pilesToJson(state.foundations))
        put("tableau", CardSerialization.pilesToJson(state.tableau))
        put("moves", state.moves.coerceAtLeast(0))
    }

    private fun gameStateFromJson(obj: JSONObject): FreeCellGameState? {
        val freeCells = CardSerialization.nullableCardListFromJson(obj.getJSONArray("freeCells"))
        val foundations = CardSerialization.pilesFromJson(obj.getJSONArray("foundations"))
        val tableau = CardSerialization.pilesFromJson(obj.getJSONArray("tableau"))
        if (freeCells.size != 4 || foundations.size != 4 || tableau.size != 8) return null

        val allCards = freeCells.filterNotNull() + foundations.flatten() + tableau.flatten()
        if (allCards.size != 52 || allCards.map { it.id }.toSet().size != 52) return null

        return FreeCellGameState(
            dealNumber = obj.optInt("dealNumber", 1),
            freeCells = freeCells,
            foundations = foundations,
            tableau = tableau,
            moves = obj.optInt("moves", 0).coerceAtLeast(0)
        )
    }

    fun resetStats() {
        val inProgress = prefs.getString(KEY_IN_PROGRESS_GAME, null)
        prefs.edit()
            .clear()
            .apply {
                if (inProgress != null) {
                    putString(KEY_IN_PROGRESS_GAME, inProgress)
                }
            }
            .apply()
    }
}
