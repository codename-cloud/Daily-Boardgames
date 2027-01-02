package com.example.common

import android.content.Context
import android.content.SharedPreferences
import com.example.home.GameDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject

object DailyChallengeSeeds {
    private val MONTH_NAMES = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun currentDailyEpochDay(): Long = EpochDayCalendar.currentLocalEpochDay()

    fun currentDailyDateKey(): String =
        EpochDayCalendar.epochDayToDateString(currentDailyEpochDay())

    fun epochDayForDateKey(dateKey: String?): Long =
        dateKey?.let { EpochDayCalendar.parseDateToEpochDay(it) } ?: currentDailyEpochDay()

    fun formatShortDailyDate(dateKey: String): String {
        if (EpochDayCalendar.parseDateToEpochDay(dateKey) == null) return dateKey
        val month = dateKey.substring(5, 7).toIntOrNull()?.coerceIn(1, 12) ?: return dateKey
        val day = dateKey.substring(8, 10).toIntOrNull() ?: return dateKey
        return "${MONTH_NAMES[month - 1]} $day"
    }

    /**
     * Derives a deterministic 64-bit seed from local calendar day, game, and mode/difficulty variant.
     */
    fun seedFor(epochDay: Long, game: GameDestination, variantKey: String): Long {
        val tag = "${epochDay}|${game.name}|${variantKey.trim().uppercase()}"
        var hash = 0xcbf29ce484222325UL.toLong()
        val prime = 0x100000001b3L
        for (ch in tag) {
            hash = hash xor ch.code.toLong()
            hash *= prime
        }
        return splitMix64(hash)
    }

    fun seedFor(dateKey: String?, game: GameDestination, variantKey: String): Long =
        seedFor(epochDayForDateKey(dateKey), game, variantKey)

    fun dailyDealNumberFor(
        epochDay: Long,
        game: GameDestination,
        variantKey: String,
        maxExclusive: Int
    ): Int {
        require(maxExclusive > 0) { "maxExclusive must be positive" }
        val raw = (seedFor(epochDay, game, variantKey) ushr 1) % maxExclusive.toLong()
        return raw.toInt() + 1
    }

    private fun splitMix64(initial: Long): Long {
        var z = initial + 0x9e3779b97f4a7c15UL.toLong()
        z = (z xor (z ushr 30)) * 0xbf58476d1ce4e5b9UL.toLong()
        z = (z xor (z ushr 27)) * 0x94d049bb133111ebUL.toLong()
        return z xor (z ushr 31)
    }
}

data class DailyChallengeRecord(
    val date: String,
    val game: GameDestination,
    val variantKey: String,
    val completions: Int = 1,
    val bestTimeSeconds: Int? = null,
    val lastMoves: Int? = null,
    val lastMistakes: Int? = null,
    val lastGuessesUsed: Int? = null
)

object DailyChallengeStore {
    const val PREFS_NAME = "daily_challenge_prefs"
    private const val RETENTION_DAYS = 60L

    private val _records = MutableStateFlow<Map<String, DailyChallengeRecord>>(emptyMap())
    val records: StateFlow<Map<String, DailyChallengeRecord>> = _records.asStateFlow()

    @Volatile
    private var initialized = false
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            reloadFromPrefsLocked()
            initialized = true
        }
    }

    fun reloadFromPrefs() {
        synchronized(this) {
            if (!::prefs.isInitialized) return
            reloadFromPrefsLocked()
        }
    }

    private fun reloadFromPrefsLocked() {
        val cutoff = EpochDayCalendar.epochDayToDateString(
            DailyChallengeSeeds.currentDailyEpochDay() - RETENTION_DAYS
        )
        val loaded = linkedMapOf<String, DailyChallengeRecord>()
        val staleKeys = mutableListOf<String>()
        for ((key, rawValue) in prefs.all) {
            val jsonStr = rawValue as? String ?: continue
            val parsed = parseRecord(jsonStr)
            if (parsed == null || parsed.date < cutoff) {
                staleKeys.add(key)
                continue
            }
            val canonicalKey = recordKey(parsed.date, parsed.game, parsed.variantKey)
            loaded[canonicalKey] = parsed
        }
        if (staleKeys.isNotEmpty()) {
            val editor = prefs.edit()
            staleKeys.forEach { editor.remove(it) }
            editor.apply()
        }
        _records.value = loaded
    }

    fun recordCompletion(
        context: Context,
        game: GameDestination,
        variantKey: String,
        dateKey: String = DailyChallengeSeeds.currentDailyDateKey(),
        timeSeconds: Int? = null,
        moves: Int? = null,
        mistakes: Int? = null,
        guessesUsed: Int? = null
    ): DailyChallengeRecord {
        init(context)
        val normalizedVariant = variantKey.trim().uppercase()
        val key = recordKey(dateKey, game, normalizedVariant)
        lateinit var updated: DailyChallengeRecord
        synchronized(this) {
            val existing = _records.value[key]
            val mergedBestTime = listOfNotNull(existing?.bestTimeSeconds, timeSeconds?.coerceAtLeast(0)).minOrNull()
            updated = DailyChallengeRecord(
                date = dateKey,
                game = game,
                variantKey = normalizedVariant,
                completions = (existing?.completions ?: 0) + 1,
                bestTimeSeconds = mergedBestTime,
                lastMoves = moves ?: existing?.lastMoves,
                lastMistakes = mistakes ?: existing?.lastMistakes,
                lastGuessesUsed = guessesUsed ?: existing?.lastGuessesUsed
            )
            prefs.edit().putString(key, encodeRecord(updated)).apply()
            _records.update { it + (key to updated) }
        }
        return updated
    }

    fun getRecord(
        dateKey: String,
        game: GameDestination,
        variantKey: String
    ): DailyChallengeRecord? {
        return _records.value[recordKey(dateKey, game, variantKey)]
    }

    fun getRecordForToday(
        game: GameDestination,
        variantKey: String
    ): DailyChallengeRecord? {
        return getRecord(DailyChallengeSeeds.currentDailyDateKey(), game, variantKey)
    }

    fun isCompletedToday(game: GameDestination, variantKey: String): Boolean {
        return getRecordForToday(game, variantKey) != null
    }

    fun isAnyCompletedToday(
        game: GameDestination,
        dateKey: String = DailyChallengeSeeds.currentDailyDateKey()
    ): Boolean {
        return _records.value.values.any { it.date == dateKey && it.game == game }
    }

    fun recordKey(dateKey: String, game: GameDestination, variantKey: String): String {
        return "${dateKey}|${game.name}|${variantKey.trim().uppercase()}"
    }

    private fun encodeRecord(record: DailyChallengeRecord): String {
        return JSONObject().apply {
            put("date", record.date)
            put("game", record.game.name)
            put("variant", record.variantKey)
            put("completions", record.completions)
            if (record.bestTimeSeconds != null) put("bestTime", record.bestTimeSeconds)
            if (record.lastMoves != null) put("lastMoves", record.lastMoves)
            if (record.lastMistakes != null) put("lastMistakes", record.lastMistakes)
            if (record.lastGuessesUsed != null) put("lastGuessesUsed", record.lastGuessesUsed)
        }.toString()
    }

    private fun parseRecord(raw: String): DailyChallengeRecord? {
        return try {
            val obj = JSONObject(raw)
            val date = obj.getString("date")
            if (EpochDayCalendar.parseDateToEpochDay(date) == null) return null
            val game = GameDestination.entries.firstOrNull { it.name == obj.getString("game") } ?: return null
            val variant = obj.getString("variant").trim().uppercase()
            if (variant.isEmpty()) return null
            DailyChallengeRecord(
                date = date,
                game = game,
                variantKey = variant,
                completions = obj.optInt("completions", 1).coerceAtLeast(1),
                bestTimeSeconds = obj.optNullableInt("bestTime"),
                lastMoves = obj.optNullableInt("lastMoves"),
                lastMistakes = obj.optNullableInt("lastMistakes"),
                lastGuessesUsed = obj.optNullableInt("lastGuessesUsed")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) runCatching { getInt(key) }.getOrNull() else null

    internal fun resetForTesting() {
        synchronized(this) {
            initialized = false
            _records.value = emptyMap()
        }
    }
}
