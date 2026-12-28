package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.cards.CardBackTheme
import com.example.cards.CourtCardStyle
import com.example.common.AppSettingsStore
import com.example.common.BackupRestoreManager
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.common.EpochDayCalendar
import com.example.common.ThemeMode
import com.example.home.GameDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AppSettingsStore.resetForTesting()
        DailyChallengeStore.resetForTesting()
    }

    @Test
    fun `export and import round trip preserves settings stats streaks and all value types`() {
        AppSettingsStore.init(context)
        DailyChallengeStore.init(context)
        AppSettingsStore.setThemeMode(context, ThemeMode.DARK)
        AppSettingsStore.setOledMode(context, true)
        AppSettingsStore.setColorblindMode(context, true)
        AppSettingsStore.setFourColorDeck(context, true)
        AppSettingsStore.setCourtCardStyle(context, CourtCardStyle.MINIMAL)
        AppSettingsStore.setCardBackTheme(context, GameDestination.SOLITAIRE, CardBackTheme.EMERALD)
        AppSettingsStore.setPreferDailyChallengeDeals(context, false)
        AppSettingsStore.setSoundVolume(context, 0.42f)
        AppSettingsStore.moveGameOrder(context, GameDestination.WORD_GUESS, -1)

        val todayKey = DailyChallengeSeeds.currentDailyDateKey()
        DailyChallengeStore.recordCompletion(
            context = context,
            game = GameDestination.SUDOKU,
            variantKey = "MEDIUM",
            dateKey = todayKey,
            timeSeconds = 123,
            mistakes = 1
        )

        // Seed mixed primitive types + StringSet across stats and streak stores
        val sudokuStats = context.getSharedPreferences("sudoku_stats_prefs", Context.MODE_PRIVATE)
        sudokuStats.edit()
            .putInt("played", 14)
            .putInt("won", 11)
            .putLong("last_played_ms", 1_735_000_000_123L)
            .putString("tag", "personal_best")
            .putBoolean("hints_used", false)
            .putFloat("avg_ratio", 0.785f)
            .commit()

        val sweepPrefs = context.getSharedPreferences("daily_sweep_streak_prefs", Context.MODE_PRIVATE)
        val todayEpoch = EpochDayCalendar.currentLocalEpochDay()
        val lastWinDate = EpochDayCalendar.epochDayToDateString(todayEpoch - 1L)
        val expectedDates = setOf(
            EpochDayCalendar.epochDayToDateString(todayEpoch - 3L),
            EpochDayCalendar.epochDayToDateString(todayEpoch - 2L),
            lastWinDate
        )
        val expectedFrozen = setOf(EpochDayCalendar.epochDayToDateString(todayEpoch - 4L))
        sweepPrefs.edit()
            .putInt("daily_streak_count", 17)
            .putInt("daily_streak_longest", 23)
            .putString("daily_streak_last_win_date", lastWinDate)
            .putStringSet("daily_streak_win_dates", expectedDates)
            .putStringSet("daily_streak_frozen_dates", expectedFrozen)
            .putInt("daily_streak_freezes_available", 2)
            .putBoolean("daily_streak_freeze_initialized", true)
            .commit()

        val backupFile = File.createTempFile("daily-boardgames-test-", ".json", context.cacheDir)
        try {
            val uri = Uri.fromFile(backupFile)
            val exportResult = BackupRestoreManager.exportToUri(context, uri)
            assertTrue(exportResult.message, exportResult.success)
            assertTrue(backupFile.length() > 0L)

            // Wipe local prefs and reset in-memory store to simulate fresh install
            context.getSharedPreferences("minesweeper_settings_prefs", Context.MODE_PRIVATE).edit().clear().commit()
            context.getSharedPreferences(DailyChallengeStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
            sudokuStats.edit().clear().commit()
            sweepPrefs.edit().clear().commit()
            AppSettingsStore.resetForTesting()
            DailyChallengeStore.resetForTesting()
            AppSettingsStore.init(context)
            DailyChallengeStore.init(context)
            assertFalse(AppSettingsStore.settings.value.colorblindMode)
            assertTrue(AppSettingsStore.settings.value.preferDailyChallengeDeals)
            assertEquals(0, sudokuStats.getInt("played", 0))
            assertEquals(0, sweepPrefs.getInt("daily_streak_count", 0))
            assertFalse(DailyChallengeStore.isCompletedToday(GameDestination.SUDOKU, "MEDIUM"))

            // Restore from exported backup
            val importResult = BackupRestoreManager.importFromUri(context, uri)
            assertTrue(importResult.message, importResult.success)

            val restoredSettings = AppSettingsStore.settings.value
            assertEquals(ThemeMode.DARK, restoredSettings.themeMode)
            assertTrue(restoredSettings.isOledMode)
            assertTrue(restoredSettings.colorblindMode)
            assertTrue(restoredSettings.fourColorDeck)
            assertFalse(restoredSettings.preferDailyChallengeDeals)
            assertEquals(CourtCardStyle.MINIMAL, restoredSettings.courtCardStyle)
            assertEquals(CardBackTheme.EMERALD, restoredSettings.solitaireCardBackTheme)
            assertEquals(0.42f, restoredSettings.soundVolume, 0.001f)
            assertEquals(
                GameDestination.WORD_GUESS,
                restoredSettings.gameOrder[GameDestination.entries.indexOf(GameDestination.WORD_GUESS) - 1]
            )

            val restoredDaily = DailyChallengeStore.getRecord(todayKey, GameDestination.SUDOKU, "MEDIUM")
            assertNotNull(restoredDaily)
            assertEquals(123, restoredDaily!!.bestTimeSeconds)
            assertEquals(1, restoredDaily.lastMistakes)

            assertEquals(14, sudokuStats.getInt("played", 0))
            assertEquals(11, sudokuStats.getInt("won", 0))
            assertEquals(1_735_000_000_123L, sudokuStats.getLong("last_played_ms", 0L))
            assertEquals("personal_best", sudokuStats.getString("tag", null))
            assertFalse(sudokuStats.getBoolean("hints_used", true))
            assertEquals(0.785f, sudokuStats.getFloat("avg_ratio", 0f), 0.001f)

            assertEquals(17, sweepPrefs.getInt("daily_streak_count", 0))
            assertEquals(23, sweepPrefs.getInt("daily_streak_longest", 0))
            assertEquals(lastWinDate, sweepPrefs.getString("daily_streak_last_win_date", null))
            assertEquals(expectedDates, sweepPrefs.getStringSet("daily_streak_win_dates", emptySet()))
            assertEquals(expectedFrozen, sweepPrefs.getStringSet("daily_streak_frozen_dates", emptySet()))
            assertEquals(2, sweepPrefs.getInt("daily_streak_freezes_available", 0))
            assertTrue(sweepPrefs.getBoolean("daily_streak_freeze_initialized", false))
        } finally {
            backupFile.delete()
        }
    }

    @Test
    fun `import rejects invalid payloads and ignores unknown stores`() {
        val tempFile = File.createTempFile("daily-boardgames-bad-", ".json", context.cacheDir)
        try {
            val uri = Uri.fromFile(tempFile)

            // Empty file
            tempFile.writeText("   ")
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Malformed JSON
            tempFile.writeText("{not-json")
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Wrong app ID
            tempFile.writeText("""{"app":"other_app","version":1,"stores":{}}""")
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Unsupported version
            tempFile.writeText("""{"app":"daily_boardgames","version":99,"stores":{}}""")
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Missing stores object
            tempFile.writeText("""{"app":"daily_boardgames","version":1}""")
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Only unknown store -> rejected with no valid data restored
            tempFile.writeText(
                """{"app":"daily_boardgames","version":1,"stores":{"evil_store":{"k":{"t":"s","v":"x"}}}}"""
            )
            assertFalse(BackupRestoreManager.importFromUri(context, uri).success)

            // Mixed unknown + valid store -> restores valid store, ignores unknown
            tempFile.writeText(
                """{
                    "app":"daily_boardgames",
                    "version":1,
                    "stores":{
                        "unknown_prefs":{"secret":{"t":"s","v":"nope"}},
                        "sudoku_stats_prefs":{"played":{"t":"i","v":9}}
                    }
                }""".trimIndent()
            )
            val result = BackupRestoreManager.importFromUri(context, uri)
            assertTrue(result.message, result.success)
            assertEquals(9, context.getSharedPreferences("sudoku_stats_prefs", Context.MODE_PRIVATE).getInt("played", 0))
            assertTrue(context.getSharedPreferences("unknown_prefs", Context.MODE_PRIVATE).all.isEmpty())
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `suggestedFileName follows expected date format`() {
        val name = BackupRestoreManager.suggestedFileName()
        assertTrue(
            "Unexpected backup filename: $name",
            Regex("""^daily-boardgames-backup-\d{4}-\d{2}-\d{2}\.json$""").matches(name)
        )
    }
}
