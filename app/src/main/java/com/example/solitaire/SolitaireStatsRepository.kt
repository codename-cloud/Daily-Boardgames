package com.example.solitaire

import android.content.Context
import android.content.SharedPreferences
import com.example.cards.CardSerialization
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONObject

data class SolitaireSavedGame(
    val game: SolitaireGameState,
    val initialDeal: SolitaireGameState,
    val timerSeconds: Int,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class SolitaireStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("solitaire_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_PREFERRED_DRAW_MODE = "preferred_draw_mode"
    }

    fun getPreferredDrawMode(): SolitaireDrawMode {
        val raw = prefs.getString(KEY_PREFERRED_DRAW_MODE, null) ?: return SolitaireDrawMode.DRAW_1
        return try {
            SolitaireDrawMode.valueOf(raw)
        } catch (_: Exception) {
            SolitaireDrawMode.DRAW_1
        }
    }

    fun setPreferredDrawMode(mode: SolitaireDrawMode) {
        prefs.edit().putString(KEY_PREFERRED_DRAW_MODE, mode.name).apply()
    }

    fun getStats(mode: SolitaireDrawMode = SolitaireDrawMode.DRAW_1): SolitaireStats {
        val prefix = "${mode.name}_"
        val useLegacy = mode == SolitaireDrawMode.DRAW_1 &&
            !prefs.contains("${prefix}played") &&
            prefs.contains("played")
        val keyPrefix = if (useLegacy) "" else prefix

        val played = prefs.getInt("${keyPrefix}played", 0)
        val won = prefs.getInt("${keyPrefix}won", 0)
        val bestTime = prefs.getInt("${keyPrefix}best_time", -1).let { if (it >= 0) it else null }
        val bestMoves = prefs.getInt("${keyPrefix}best_moves", -1).let { if (it > 0) it else null }
        val currStreak = prefs.getInt("${keyPrefix}curr_streak", 0)
        val maxStreak = prefs.getInt("${keyPrefix}max_streak", 0)
        return SolitaireStats(played, won, bestTime, bestMoves, currStreak, maxStreak)
    }

    fun getAllStats(): Map<SolitaireDrawMode, SolitaireStats> {
        return SolitaireDrawMode.entries.associateWith { getStats(it) }
    }

    fun recordGameFinished(
        mode: SolitaireDrawMode = SolitaireDrawMode.DRAW_1,
        won: Boolean,
        timeSeconds: Int,
        moves: Int
    ): SolitaireStats {
        val current = getStats(mode)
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

        val prefix = "${mode.name}_"
        prefs.edit().apply {
            putInt("${prefix}played", newPlayed)
            putInt("${prefix}won", newWon)
            if (newBestTime != null) putInt("${prefix}best_time", newBestTime)
            if (newBestMoves != null) putInt("${prefix}best_moves", newBestMoves)
            putInt("${prefix}curr_streak", newCurrStreak)
            putInt("${prefix}max_streak", newMaxStreak)
            if (mode == SolitaireDrawMode.DRAW_1) {
                remove("played")
                remove("won")
                remove("best_time")
                remove("best_moves")
                remove("curr_streak")
                remove("max_streak")
            }
            apply()
        }
        return SolitaireStats(newPlayed, newWon, newBestTime, newBestMoves, newCurrStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: SolitaireSavedGame) {
        val obj = JSONObject().apply {
            put("game", gameStateToJson(saved.game))
            put("initialDeal", gameStateToJson(saved.initialDeal))
            put("timerSeconds", saved.timerSeconds.coerceIn(0, MAX_GAME_TIMER_SECONDS))
            put("isDailyChallenge", saved.isDailyChallenge)
            if (saved.dailyChallengeDate != null) {
                put("dailyChallengeDate", saved.dailyChallengeDate)
            }
        }
        prefs.edit().putString(KEY_IN_PROGRESS_GAME, obj.toString()).apply()
    }

    fun loadInProgressGame(): SolitaireSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val game = gameStateFromJson(obj.getJSONObject("game")) ?: return null
            val initialDeal = gameStateFromJson(obj.optJSONObject("initialDeal") ?: obj.getJSONObject("game"))
                ?: game
            val dailyDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotEmpty() }
            SolitaireSavedGame(
                game = game,
                initialDeal = initialDeal,
                timerSeconds = obj.optInt("timerSeconds", 0),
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

    private fun gameStateToJson(state: SolitaireGameState): JSONObject = JSONObject().apply {
        put("stock", CardSerialization.cardListToJson(state.stock))
        put("waste", CardSerialization.cardListToJson(state.waste))
        put("foundations", CardSerialization.pilesToJson(state.foundations))
        put("tableau", CardSerialization.pilesToJson(state.tableau))
        put("drawMode", state.drawMode.name)
        put("moves", state.moves.coerceAtLeast(0))
        put("score", state.score)
    }

    private fun gameStateFromJson(obj: JSONObject): SolitaireGameState? {
        val stock = CardSerialization.cardListFromJson(obj.getJSONArray("stock"))
        val waste = CardSerialization.cardListFromJson(obj.getJSONArray("waste"))
        val foundations = CardSerialization.pilesFromJson(obj.getJSONArray("foundations"))
        val tableau = CardSerialization.pilesFromJson(obj.getJSONArray("tableau"))
        if (foundations.size != 4 || tableau.size != 7) return null

        val allCards = stock + waste + foundations.flatten() + tableau.flatten()
        if (allCards.size != 52 || allCards.map { it.id }.toSet().size != 52) return null

        val drawMode = SolitaireDrawMode.valueOf(obj.getString("drawMode"))
        return SolitaireGameState(
            stock = stock,
            waste = waste,
            foundations = foundations,
            tableau = tableau,
            drawMode = drawMode,
            moves = obj.optInt("moves", 0).coerceAtLeast(0),
            score = obj.optInt("score", 0)
        )
    }

    fun resetStats(mode: SolitaireDrawMode) {
        val prefix = "${mode.name}_"
        prefs.edit().apply {
            remove("${prefix}played")
            remove("${prefix}won")
            remove("${prefix}best_time")
            remove("${prefix}best_moves")
            remove("${prefix}curr_streak")
            remove("${prefix}max_streak")
            if (mode == SolitaireDrawMode.DRAW_1) {
                remove("played")
                remove("won")
                remove("best_time")
                remove("best_moves")
                remove("curr_streak")
                remove("max_streak")
            }
            apply()
        }
    }

    fun resetStats() {
        SolitaireDrawMode.entries.forEach { resetStats(it) }
    }
}
