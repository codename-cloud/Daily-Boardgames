package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.common.DailyStreakManager
import com.example.common.EpochDayCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EpochDayCalendarTest {

    @Test
    fun `epoch day conversions handle epoch leap years and invalid dates`() {
        assertEquals(0L, EpochDayCalendar.civilToEpochDay(1970, 1, 1))
        assertEquals("1970-01-01", EpochDayCalendar.epochDayToDateString(0L))

        val leapDay = EpochDayCalendar.parseDateToEpochDay("2024-02-29")
        assertEquals("2024-02-29", EpochDayCalendar.epochDayToDateString(leapDay!!))
        assertEquals("2024-03-01", EpochDayCalendar.epochDayToDateString(leapDay + 1L))

        // Year rollover
        val nye = EpochDayCalendar.parseDateToEpochDay("2025-12-31")!!
        assertEquals("2026-01-01", EpochDayCalendar.epochDayToDateString(nye + 1L))

        // Reject invalid calendar dates
        assertNull(EpochDayCalendar.parseDateToEpochDay("2023-02-29"))
        assertNull(EpochDayCalendar.parseDateToEpochDay("2026-04-31"))
        assertNull(EpochDayCalendar.parseDateToEpochDay("2026-13-01"))
        assertNull(EpochDayCalendar.parseDateToEpochDay("not-a-date"))
    }

    @Test
    fun `currentLocalEpochDay stays accurate across DST transitions`() {
        val la = TimeZone.getTimeZone("America/Los_Angeles")
        // 2026-03-08 01:30 PST (UTC-8) -> 2026-03-08 09:30 UTC
        val beforeSpringForward = 1_772_962_200_000L
        // 2026-03-08 03:30 PDT (UTC-7) -> 2026-03-08 10:30 UTC (only 1 hour later)
        val afterSpringForward = beforeSpringForward + 3_600_000L
        assertEquals(
            "2026-03-08",
            EpochDayCalendar.epochDayToDateString(EpochDayCalendar.currentLocalEpochDay(beforeSpringForward, la))
        )
        assertEquals(
            "2026-03-08",
            EpochDayCalendar.epochDayToDateString(EpochDayCalendar.currentLocalEpochDay(afterSpringForward, la))
        )
        // Next day after a 23-hour DST spring-forward day
        val nextDayAfterSpringForward = beforeSpringForward + 23L * 3_600_000L
        assertEquals(
            "2026-03-09",
            EpochDayCalendar.epochDayToDateString(EpochDayCalendar.currentLocalEpochDay(nextDayAfterSpringForward, la))
        )
    }

    @Test
    fun `streak manager bridges missed day with freeze using epoch day clock`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_epoch_day_streak_prefs"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()

        var day = EpochDayCalendar.civilToEpochDay(2026, 3, 1)
        val manager = DailyStreakManager(
            context = context,
            prefsName = prefsName,
            enableFreeze = true,
            freezeIntervalDays = 7,
            maxFreezes = 3,
            todayEpochDayProvider = { day }
        )

        // Win 7 consecutive days across spring-forward DST week -> earns 1 freeze on day 7
        repeat(6) { idx ->
            val res = manager.recordWin()
            assertTrue(res.isFirstWinToday)
            assertFalse(res.earnedFreeze)
            assertEquals(idx + 1, res.streak.currentStreak)
            day += 1L
        }
        val day7 = manager.recordWin()
        assertEquals(7, day7.streak.currentStreak)
        assertTrue(day7.earnedFreeze)
        assertEquals(1, day7.streak.freezesAvailable)

        // Skip day 8 entirely, play on day 9 -> freeze auto-consumed, streak extends to 8
        day += 2L
        val afterGap = manager.getStreak()
        assertEquals(7, afterGap.currentStreak)
        assertEquals(0, afterGap.freezesAvailable)
        assertEquals("2026-03-08", afterGap.freezeUsedDate)
        assertTrue("2026-03-08" in afterGap.frozenDates)

        val day9Win = manager.recordWin()
        assertEquals(8, day9Win.streak.currentStreak)
        assertNull(day9Win.streak.freezeUsedDate)
    }
}
