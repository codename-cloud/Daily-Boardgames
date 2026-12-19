package com.example.common

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyStreak(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastWinDate: String? = null,
    val isWinAwardedToday: Boolean = false,
    val recentWinDates: Set<String> = emptySet()
)

data class StreakWinResult(
    val streak: DailyStreak,
    val isFirstWinToday: Boolean
)

class DailyStreakManager(
    context: Context,
    prefsName: String = "minesweeper_daily_streak_prefs"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun getTodayString(): String = dateFormat.format(Date())

    fun getYesterdayString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dateFormat.format(cal.time)
    }

    private fun getCutoffDateString(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateFormat.format(cal.time)
    }

    private fun loadAndBackfillWinDates(
        lastWinDate: String?,
        currentStreak: Int
    ): Set<String> {
        val cutoff = getCutoffDateString(60)
        val stored = prefs.getStringSet(KEY_WIN_DATES, null)
            ?.filter { it >= cutoff }
            ?.toMutableSet()
            ?: mutableSetOf()

        // Backfill continuous active streak days for users upgrading from older versions
        if (lastWinDate != null && currentStreak > 0 && lastWinDate !in stored) {
            try {
                val parsed = dateFormat.parse(lastWinDate)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    repeat(currentStreak.coerceAtMost(60)) {
                        val dateStr = dateFormat.format(cal.time)
                        if (dateStr >= cutoff) {
                            stored.add(dateStr)
                        }
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                    }
                }
            } catch (_: Exception) {
                if (lastWinDate >= cutoff) stored.add(lastWinDate)
            }
        }
        return stored
    }

    fun getStreak(): DailyStreak {
        val today = getTodayString()
        val yesterday = getYesterdayString()
        val lastWinDate = prefs.getString("daily_streak_last_win_date", null)
        var currentStreak = prefs.getInt("daily_streak_count", 0)
        val longestStreak = prefs.getInt("daily_streak_longest", 0)

        val isWinAwardedToday = (lastWinDate == today)

        // The streak restarts whenever a day is missed
        if (lastWinDate != null && lastWinDate != today && lastWinDate != yesterday) {
            currentStreak = 0
            prefs.edit().putInt("daily_streak_count", 0).apply()
        }

        val recentDates = loadAndBackfillWinDates(lastWinDate, currentStreak)

        return DailyStreak(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            lastWinDate = lastWinDate,
            isWinAwardedToday = isWinAwardedToday,
            recentWinDates = recentDates
        )
    }

    /**
     * Records a game win. If this is the first won board of the day, increments or starts
     * the streak and returns isFirstWinToday = true.
     */
    fun recordWin(): StreakWinResult {
        val today = getTodayString()
        val yesterday = getYesterdayString()
        val currentStreakData = getStreak()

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

        // First win of today: extend streak if played yesterday, else start at 1
        val newStreak = if (currentStreakData.lastWinDate == yesterday) {
            currentStreakData.currentStreak + 1
        } else {
            1
        }

        val newLongest = maxOf(currentStreakData.longestStreak, newStreak)
        val cutoff = getCutoffDateString(60)
        val updatedDates = (currentStreakData.recentWinDates + today)
            .filter { it >= cutoff }
            .toSet()

        prefs.edit().apply {
            putInt("daily_streak_count", newStreak)
            putInt("daily_streak_longest", newLongest)
            putString("daily_streak_last_win_date", today)
            putStringSet(KEY_WIN_DATES, updatedDates)
            apply()
        }

        val updatedStreak = DailyStreak(
            currentStreak = newStreak,
            longestStreak = newLongest,
            lastWinDate = today,
            isWinAwardedToday = true,
            recentWinDates = updatedDates
        )

        return StreakWinResult(updatedStreak, isFirstWinToday = true)
    }

    fun resetCurrentStreak() {
        prefs.edit()
            .remove("daily_streak_count")
            .remove("daily_streak_last_win_date")
            .remove(KEY_WIN_DATES)
            .apply()
    }

    fun resetStreak() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_WIN_DATES = "daily_streak_win_dates"
    }
}
