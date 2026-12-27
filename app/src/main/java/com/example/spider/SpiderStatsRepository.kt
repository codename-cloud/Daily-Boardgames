package com.example.spider

import android.content.Context
import android.content.SharedPreferences
import com.example.cards.CardSerialization
import com.example.cards.Suit
import com.example.common.MAX_GAME_TIMER_SECONDS
import org.json.JSONArray
import org.json.JSONObject

data class SpiderSavedGame(
    val game: SpiderGameState,
    val initialDeal: SpiderGameState,
    val timerSeconds: Int,
    val isDailyChallenge: Boolean = false,
    val dailyChallengeDate: String? = null
)

class SpiderStatsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("spider_stats_prefs", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_IN_PROGRESS_GAME = "in_progress_board_json"
        const val KEY_PREFERRED_SUIT_MODE = "preferred_suit_mode"
    }

    fun getPreferredSuitMode(): SpiderSuitMode {
        val raw = prefs.getString(KEY_PREFERRED_SUIT_MODE, null) ?: return SpiderSuitMode.ONE_SUIT
        return try {
            SpiderSuitMode.valueOf(raw)
        } catch (_: Exception) {
            SpiderSuitMode.ONE_SUIT
        }
    }

    fun setPreferredSuitMode(mode: SpiderSuitMode) {
        prefs.edit().putString(KEY_PREFERRED_SUIT_MODE, mode.name).apply()
    }

    fun getStats(mode: SpiderSuitMode = SpiderSuitMode.ONE_SUIT): SpiderStats {
        val prefix = "${mode.name}_"
        val useLegacy = mode == SpiderSuitMode.ONE_SUIT &&
            !prefs.contains("${prefix}played") &&
            prefs.contains("played")
        val keyPrefix = if (useLegacy) "" else prefix

        val played = prefs.getInt("${keyPrefix}played", 0)
        val won = prefs.getInt("${keyPrefix}won", 0)
        val bestTime = prefs.getInt("${keyPrefix}best_time", -1).let { if (it >= 0) it else null }
        val bestMoves = prefs.getInt("${keyPrefix}best_moves", -1).let { if (it > 0) it else null }
        val currStreak = prefs.getInt("${keyPrefix}curr_streak", 0)
        val maxStreak = prefs.getInt("${keyPrefix}max_streak", 0)
        return SpiderStats(played, won, bestTime, bestMoves, currStreak, maxStreak)
    }

    fun getAllStats(): Map<SpiderSuitMode, SpiderStats> {
        return SpiderSuitMode.entries.associateWith { getStats(it) }
    }

    fun recordGameFinished(
        mode: SpiderSuitMode = SpiderSuitMode.ONE_SUIT,
        won: Boolean,
        timeSeconds: Int,
        moves: Int
    ): SpiderStats {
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
            if (mode == SpiderSuitMode.ONE_SUIT) {
                remove("played")
                remove("won")
                remove("best_time")
                remove("best_moves")
                remove("curr_streak")
                remove("max_streak")
            }
            apply()
        }
        return SpiderStats(newPlayed, newWon, newBestTime, newBestMoves, newCurrStreak, newMaxStreak)
    }

    fun saveInProgressGame(saved: SpiderSavedGame) {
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

    fun loadInProgressGame(): SpiderSavedGame? {
        val raw = prefs.getString(KEY_IN_PROGRESS_GAME, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val game = gameStateFromJson(obj.getJSONObject("game")) ?: return null
            val initialDeal = gameStateFromJson(obj.optJSONObject("initialDeal") ?: obj.getJSONObject("game"))
                ?: game
            val dailyDate = obj.optString("dailyChallengeDate", "").takeIf { it.isNotEmpty() }
            SpiderSavedGame(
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

    private fun spiderCardListToJson(cards: List<SpiderCard>): JSONArray = JSONArray().apply {
        cards.forEach { sc ->
            put(JSONObject().apply {
                put("uid", sc.uid)
                put("c", CardSerialization.cardToJson(sc.card))
            })
        }
    }

    private fun spiderCardListFromJson(arr: JSONArray): List<SpiderCard> = List(arr.length()) { i ->
        val obj = arr.getJSONObject(i)
        SpiderCard(
            uid = obj.getInt("uid"),
            card = CardSerialization.cardFromJson(obj.getJSONObject("c"))
        )
    }

    private fun gameStateToJson(state: SpiderGameState): JSONObject = JSONObject().apply {
        put("tableau", JSONArray().apply {
            state.tableau.forEach { pile -> put(spiderCardListToJson(pile)) }
        })
        put("stock", spiderCardListToJson(state.stock))
        put("completedSuits", JSONArray(state.completedSuits.map { it.name }))
        put("suitMode", state.suitMode.name)
        put("moves", state.moves.coerceAtLeast(0))
        put("score", state.score)
    }

    private fun gameStateFromJson(obj: JSONObject): SpiderGameState? {
        val tabArr = obj.getJSONArray("tableau")
        if (tabArr.length() != 10) return null
        val tableau = List(10) { i -> spiderCardListFromJson(tabArr.getJSONArray(i)) }
        val stock = spiderCardListFromJson(obj.getJSONArray("stock"))
        val completedArr = obj.getJSONArray("completedSuits")
        val completedSuits = List(completedArr.length()) { i -> Suit.valueOf(completedArr.getString(i)) }
        val totalCards = tableau.sumOf { it.size } + stock.size + completedSuits.size * 13
        if (totalCards != 104) return null

        val suitMode = SpiderSuitMode.valueOf(obj.getString("suitMode"))
        return SpiderGameState(
            tableau = tableau,
            stock = stock,
            completedSuits = completedSuits,
            suitMode = suitMode,
            moves = obj.optInt("moves", 0).coerceAtLeast(0),
            score = obj.optInt("score", 500)
        )
    }

    fun resetStats(mode: SpiderSuitMode) {
        val prefix = "${mode.name}_"
        prefs.edit().apply {
            remove("${prefix}played")
            remove("${prefix}won")
            remove("${prefix}best_time")
            remove("${prefix}best_moves")
            remove("${prefix}curr_streak")
            remove("${prefix}max_streak")
            if (mode == SpiderSuitMode.ONE_SUIT) {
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
        SpiderSuitMode.entries.forEach { resetStats(it) }
    }
}
