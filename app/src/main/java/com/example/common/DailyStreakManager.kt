package com.example.common

import android.content.Context
import android.content.SharedPreferences
import java.util.TimeZone

data class DailyStreak(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastWinDate: String? = null,
    val isWinAwardedToday: Boolean = false,
    val recentWinDates: Set<String> = emptySet(),
    val freezesAvailable: Int = 0,
    val maxFreezes: Int = 0,
    val frozenDates: Set<String> = emptySet(),
    val daysUntilNextFreeze: Int = 0,
    val freezeUsedDate: String? = null
)

data class StreakWinResult(
    val streak: DailyStreak,
    val isFirstWinToday: Boolean,
    val earnedFreeze: Boolean = false
)

/**
 * Pure, thread-safe, DST-proof Gregorian epoch-day helpers (Howard Hinnant's civil calendar math).
 * Avoids SimpleDateFormat thread-safety bugs and Calendar DST arithmetic pitfalls without requiring
 * java.time core library desugaring.
 */
internal object EpochDayCalendar {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun currentLocalEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localMillis = nowMillis + timeZone.getOffset(nowMillis)
        return floorDiv(localMillis, MILLIS_PER_DAY)
    }

    fun civilToEpochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = floorDiv(y, 400L)
        val yoe = y - era * 400L // [0, 399]
        val mp = if (month > 2) month - 3L else month + 9L // [0, 11]
        val doy = (153L * mp + 2L) / 5L + day - 1L // [0, 365]
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy // [0, 146096]
        return era * 146097L + doe - 719468L
    }

    fun epochDayToDateString(epochDay: Long): String {
        val z = epochDay + 719468L
        val era = floorDiv(z, 146097L)
        val doe = z - era * 146097L // [0, 146096]
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L // [0, 399]
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L) // [0, 365]
        val mp = (5L * doy + 2L) / 153L // [0, 11]
        val d = doy - (153L * mp + 2L) / 5L + 1L // [1, 31]
        val m = if (mp < 10L) mp + 3L else mp - 9L // [1, 12]
        val year = if (m <= 2L) y + 1L else y
        return formatIsoDate(year.toInt(), m.toInt(), d.toInt())
    }

    fun parseDateToEpochDay(dateStr: String): Long? {
        if (dateStr.length != 10 || dateStr[4] != '-' || dateStr[7] != '-') return null
        val year = parseFixedDigits(dateStr, 0, 4) ?: return null
        val month = parseFixedDigits(dateStr, 5, 2) ?: return null
        val day = parseFixedDigits(dateStr, 8, 2) ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        val epochDay = civilToEpochDay(year, month, day)
        // Strict round-trip check rejects invalid dates such as Feb 29 on non-leap years or Apr 31
        return if (epochDayToDateString(epochDay) == dateStr) epochDay else null
    }

    private fun parseFixedDigits(source: String, start: Int, count: Int): Int? {
        var value = 0
        for (i in start until start + count) {
            val ch = source[i]
            if (ch !in '0'..'9') return null
            value = value * 10 + (ch - '0')
        }
        return value
    }

    private fun formatIsoDate(year: Int, month: Int, day: Int): String {
        val sb = StringBuilder(10)
        if (year < 1000) sb.append('0')
        if (year < 100) sb.append('0')
        if (year < 10) sb.append('0')
        sb.append(year).append('-')
        if (month < 10) sb.append('0')
        sb.append(month).append('-')
        if (day < 10) sb.append('0')
        sb.append(day)
        return sb.toString()
    }

    private val DAY_LETTERS = arrayOf("T", "F", "S", "S", "M", "T", "W")

    fun dayOfWeekLetter(epochDay: Long): String {
        val idx = ((epochDay % 7L) + 7L) % 7L
        return DAY_LETTERS[idx.toInt()]
    }

    private fun floorDiv(a: Long, b: Long): Long {
        val q = a / b
        return if ((a xor b) < 0L && q * b != a) q - 1L else q
    }
}

class DailyStreakManager(
    context: Context,
    prefsName: String = "minesweeper_daily_streak_prefs",
    private val enableFreeze: Boolean = false,
    private val freezeIntervalDays: Int = DEFAULT_FREEZE_INTERVAL_DAYS,
    private val maxFreezes: Int = DEFAULT_MAX_FREEZES,
    private val todayEpochDayProvider: () -> Long = { EpochDayCalendar.currentLocalEpochDay() }
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun getTodayString(): String = EpochDayCalendar.epochDayToDateString(todayEpochDayProvider())

    fun getYesterdayString(): String = EpochDayCalendar.epochDayToDateString(todayEpochDayProvider() - 1L)

    private fun getCutoffDateString(todayEpochDay: Long, daysAgo: Int): String =
        EpochDayCalendar.epochDayToDateString(todayEpochDay - daysAgo)

    private fun datesBetweenExclusive(startDateStr: String, endEpochDay: Long): List<String>? {
        val startEpochDay = EpochDayCalendar.parseDateToEpochDay(startDateStr) ?: return null
        if (startEpochDay >= endEpochDay) return emptyList()
        val gapDays = endEpochDay - startEpochDay - 1L
        if (gapDays <= 0L) return emptyList()
        val count = gapDays.coerceAtMost(MAX_GAP_SCAN_DAYS).toInt()
        return List(count) { idx ->
            EpochDayCalendar.epochDayToDateString(startEpochDay + 1L + idx)
        }
    }

    private fun loadAndBackfillWinDates(
        todayEpochDay: Long,
        lastWinDate: String?,
        currentStreak: Int
    ): Set<String> {
        val cutoffEpochDay = todayEpochDay - HISTORY_RETENTION_DAYS
        val cutoff = EpochDayCalendar.epochDayToDateString(cutoffEpochDay)
        val stored = prefs.getStringSet(KEY_WIN_DATES, null)
            ?.filter { it >= cutoff }
            ?.toMutableSet()
            ?: mutableSetOf()

        // Backfill continuous active streak days for users upgrading from older versions
        if (lastWinDate != null && currentStreak > 0 && lastWinDate !in stored) {
            val lastEpochDay = EpochDayCalendar.parseDateToEpochDay(lastWinDate)
            if (lastEpochDay != null) {
                val backfillDays = currentStreak.coerceAtMost(HISTORY_RETENTION_DAYS)
                for (offset in 0 until backfillDays) {
                    val day = lastEpochDay - offset
                    if (day < cutoffEpochDay) break
                    stored.add(EpochDayCalendar.epochDayToDateString(day))
                }
            } else if (lastWinDate >= cutoff) {
                stored.add(lastWinDate)
            }
        }
        return stored
    }

    private fun loadFrozenDates(todayEpochDay: Long): MutableSet<String> {
        if (!enableFreeze) return mutableSetOf()
        val cutoff = getCutoffDateString(todayEpochDay, HISTORY_RETENTION_DAYS)
        return prefs.getStringSet(KEY_FROZEN_DATES, null)
            ?.filter { it >= cutoff }
            ?.toMutableSet()
            ?: mutableSetOf()
    }

    private fun loadFreezesAvailable(currentStreak: Int): Int {
        if (!enableFreeze) return 0
        if (!prefs.getBoolean(KEY_FREEZE_INITIALIZED, false)) {
            val initial = (currentStreak / freezeIntervalDays).coerceIn(0, maxFreezes)
            prefs.edit()
                .putBoolean(KEY_FREEZE_INITIALIZED, true)
                .putInt(KEY_FREEZES_AVAILABLE, initial)
                .apply()
            return initial
        }
        return prefs.getInt(KEY_FREEZES_AVAILABLE, 0).coerceIn(0, maxFreezes)
    }

    private fun computeDaysUntilNextFreeze(currentStreak: Int, freezesAvailable: Int): Int {
        if (!enableFreeze || freezesAvailable >= maxFreezes) return 0
        return freezeIntervalDays - (currentStreak % freezeIntervalDays)
    }

    fun getStreak(): DailyStreak = getStreak(todayEpochDayProvider())

    private fun getStreak(todayEpochDay: Long): DailyStreak {
        val today = EpochDayCalendar.epochDayToDateString(todayEpochDay)
        val yesterday = EpochDayCalendar.epochDayToDateString(todayEpochDay - 1L)
        val lastWinDate = prefs.getString(KEY_LAST_WIN_DATE, null)
        var currentStreak = prefs.getInt(KEY_STREAK_COUNT, 0)
        val longestStreak = prefs.getInt(KEY_STREAK_LONGEST, 0)

        val isWinAwardedToday = (lastWinDate == today)
        var freezesAvailable = loadFreezesAvailable(currentStreak)
        val frozenDates = loadFrozenDates(todayEpochDay)
        var lastFreezeUsedDate = if (enableFreeze) prefs.getString(KEY_LAST_FREEZE_USED_DATE, null) else null

        // Check for missed days since the last recorded win
        if (lastWinDate != null && lastWinDate != today && lastWinDate != yesterday) {
            val missedDates = datesBetweenExclusive(lastWinDate, todayEpochDay)
            if (missedDates == null) {
                currentStreak = 0
                prefs.edit().putInt(KEY_STREAK_COUNT, 0).apply()
            } else {
                val unprotectedMissed = missedDates.filter { it !in frozenDates }
                if (unprotectedMissed.isNotEmpty()) {
                    if (enableFreeze && currentStreak > 0 && freezesAvailable >= unprotectedMissed.size) {
                        // Auto-consume Streak Freeze(s) to protect the active streak
                        freezesAvailable -= unprotectedMissed.size
                        frozenDates.addAll(unprotectedMissed)
                        lastFreezeUsedDate = unprotectedMissed.last()
                        val cutoff = getCutoffDateString(todayEpochDay, HISTORY_RETENTION_DAYS)
                        val trimmedFrozen = frozenDates.filter { it >= cutoff }.toSet()
                        prefs.edit()
                            .putInt(KEY_FREEZES_AVAILABLE, freezesAvailable)
                            .putStringSet(KEY_FROZEN_DATES, trimmedFrozen)
                            .putString(KEY_LAST_FREEZE_USED_DATE, lastFreezeUsedDate)
                            .apply()
                    } else {
                        currentStreak = 0
                        prefs.edit().putInt(KEY_STREAK_COUNT, 0).apply()
                    }
                }
            }
        }

        val recentDates = loadAndBackfillWinDates(todayEpochDay, lastWinDate, currentStreak)
        val activeFreezeUsedDate = lastFreezeUsedDate?.takeIf {
            enableFreeze && !isWinAwardedToday && currentStreak > 0 && it == yesterday
        }

        return DailyStreak(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            lastWinDate = lastWinDate,
            isWinAwardedToday = isWinAwardedToday,
            recentWinDates = recentDates,
            freezesAvailable = freezesAvailable,
            maxFreezes = if (enableFreeze) maxFreezes else 0,
            frozenDates = frozenDates,
            daysUntilNextFreeze = computeDaysUntilNextFreeze(currentStreak, freezesAvailable),
            freezeUsedDate = activeFreezeUsedDate
        )
    }

    /**
     * Records a game win. If this is the first won board of the day, increments or starts
     * the streak and returns isFirstWinToday = true.
     */
    fun recordWin(): StreakWinResult {
        val todayEpochDay = todayEpochDayProvider()
        val today = EpochDayCalendar.epochDayToDateString(todayEpochDay)
        val yesterday = EpochDayCalendar.epochDayToDateString(todayEpochDay - 1L)
        val currentStreakData = getStreak(todayEpochDay)

        if (currentStreakData.lastWinDate == today) {
            // Board already won today; ensure today is in recentWinDates and preserve streak
            if (today !in currentStreakData.recentWinDates) {
                val updatedDates = currentStreakData.recentWinDates + today
                prefs.edit().putStringSet(KEY_WIN_DATES, updatedDates).apply()
                return StreakWinResult(
                    currentStreakData.copy(recentWinDates = updatedDates),
                    isFirstWinToday = false
                )
            }
            return StreakWinResult(currentStreakData, isFirstWinToday = false)
        }

        val lastWinDate = currentStreakData.lastWinDate
        val lastEpochDay = lastWinDate?.let { EpochDayCalendar.parseDateToEpochDay(it) }
        if (lastEpochDay != null && lastEpochDay > todayEpochDay) {
            if (today !in currentStreakData.recentWinDates) {
                val cutoff = getCutoffDateString(todayEpochDay, HISTORY_RETENTION_DAYS)
                val updatedDates = (currentStreakData.recentWinDates + today)
                    .filter { it >= cutoff }
                    .toSet()
                prefs.edit().putStringSet(KEY_WIN_DATES, updatedDates).apply()
                return StreakWinResult(
                    currentStreakData.copy(recentWinDates = updatedDates),
                    isFirstWinToday = false
                )
            }
            return StreakWinResult(currentStreakData, isFirstWinToday = false)
        }
        val gapDates = if (lastWinDate != null) datesBetweenExclusive(lastWinDate, todayEpochDay) else null
        val bridgedByFreeze = enableFreeze &&
            lastWinDate != null &&
            currentStreakData.currentStreak > 0 &&
            gapDates != null &&
            gapDates.isNotEmpty() &&
            gapDates.all { it in currentStreakData.frozenDates }

        // First win of today: extend streak if played yesterday or bridged by Streak Freeze(s)
        val newStreak = if (lastWinDate == yesterday || bridgedByFreeze) {
            currentStreakData.currentStreak + 1
        } else {
            1
        }

        var freezesAvailable = currentStreakData.freezesAvailable
        var earnedFreeze = false
        if (enableFreeze &&
            newStreak > 0 &&
            newStreak % freezeIntervalDays == 0 &&
            freezesAvailable < maxFreezes
        ) {
            freezesAvailable += 1
            earnedFreeze = true
        }

        val newLongest = maxOf(currentStreakData.longestStreak, newStreak)
        val cutoff = getCutoffDateString(todayEpochDay, HISTORY_RETENTION_DAYS)
        val updatedDates = (currentStreakData.recentWinDates + today)
            .filter { it >= cutoff }
            .toSet()

        prefs.edit().apply {
            putInt(KEY_STREAK_COUNT, newStreak)
            putInt(KEY_STREAK_LONGEST, newLongest)
            putString(KEY_LAST_WIN_DATE, today)
            putStringSet(KEY_WIN_DATES, updatedDates)
            if (enableFreeze) {
                putBoolean(KEY_FREEZE_INITIALIZED, true)
                putInt(KEY_FREEZES_AVAILABLE, freezesAvailable)
            }
            apply()
        }

        val updatedStreak = DailyStreak(
            currentStreak = newStreak,
            longestStreak = newLongest,
            lastWinDate = today,
            isWinAwardedToday = true,
            recentWinDates = updatedDates,
            freezesAvailable = freezesAvailable,
            maxFreezes = if (enableFreeze) maxFreezes else 0,
            frozenDates = currentStreakData.frozenDates,
            daysUntilNextFreeze = computeDaysUntilNextFreeze(newStreak, freezesAvailable),
            freezeUsedDate = null
        )

        return StreakWinResult(
            streak = updatedStreak,
            isFirstWinToday = true,
            earnedFreeze = earnedFreeze
        )
    }

    fun resetCurrentStreak() {
        prefs.edit()
            .remove(KEY_STREAK_COUNT)
            .remove(KEY_LAST_WIN_DATE)
            .remove(KEY_WIN_DATES)
            .remove(KEY_FROZEN_DATES)
            .remove(KEY_LAST_FREEZE_USED_DATE)
            .remove(KEY_FREEZES_AVAILABLE)
            .putBoolean(KEY_FREEZE_INITIALIZED, enableFreeze)
            .apply()
    }

    fun resetStreak() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_STREAK_COUNT = "daily_streak_count"
        private const val KEY_STREAK_LONGEST = "daily_streak_longest"
        private const val KEY_LAST_WIN_DATE = "daily_streak_last_win_date"
        private const val KEY_WIN_DATES = "daily_streak_win_dates"
        private const val KEY_FREEZES_AVAILABLE = "daily_streak_freezes_available"
        private const val KEY_FROZEN_DATES = "daily_streak_frozen_dates"
        private const val KEY_FREEZE_INITIALIZED = "daily_streak_freeze_initialized"
        private const val KEY_LAST_FREEZE_USED_DATE = "daily_streak_last_freeze_used_date"
        private const val HISTORY_RETENTION_DAYS = 60
        private const val MAX_GAP_SCAN_DAYS = 367L
        const val DEFAULT_FREEZE_INTERVAL_DAYS = 7
        const val DEFAULT_MAX_FREEZES = 3
    }
}
