package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeHelper
import com.example.home.GameDestination
import com.example.minesweeper.logic.GuessFreeBoardGenerator
import com.example.minesweeper.model.Difficulty
import com.example.sudoku.SudokuDifficulty
import com.example.sudoku.SudokuGenerator
import com.example.wordconnect.WordConnectEngine
import com.example.wordconnect.WordConnectStatsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DailyChallengeTest {

    @Before
    fun setUp() {
        AppSettingsStore.resetForTesting()
    }

    @Test
    fun testDailySeedAndDealAreDeterministicPerDateAndGame() {
        val dateA = "2026-12-11"
        val dateB = "2026-12-12"

        val minesA1 = DailyChallengeHelper.dailySeedFor(GameDestination.MINESWEEPER, dateA)
        val minesA2 = DailyChallengeHelper.dailySeedFor(GameDestination.MINESWEEPER, dateA)
        val minesB = DailyChallengeHelper.dailySeedFor(GameDestination.MINESWEEPER, dateB)
        val sudokuA = DailyChallengeHelper.dailySeedFor(GameDestination.SUDOKU, dateA)

        assertEquals(minesA1, minesA2)
        assertNotEquals(minesA1, minesB)
        assertNotEquals(minesA1, sudokuA)

        val dealA1 = DailyChallengeHelper.dailyDealNumberForFreeCell(dateA)
        val dealA2 = DailyChallengeHelper.dailyDealNumberForFreeCell(dateA)
        val dealB = DailyChallengeHelper.dailyDealNumberForFreeCell(dateB)
        assertEquals(dealA1, dealA2)
        assertTrue(dealA1 in 1..99_999)
        assertNotEquals(dealA1, dealB)
    }

    @Test
    fun testFreePlayEarnsDailyWinWhileDailyChallengeAwardsBadgeOncePerDay() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // Winning Free Play counts for Daily Win / Streak, without completing the Daily Challenge
        assertTrue(AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER))
        assertTrue(AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER).isWinAwardedToday)
        assertFalse(AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.MINESWEEPER))
        assertEquals(0, AppSettingsStore.dailyChallengeTotalWins.value[GameDestination.MINESWEEPER] ?: 0)

        // Completing today's Daily Challenge awards the badge and increments total count once
        assertTrue(AppSettingsStore.recordDailyChallengeWin(fakeContext, GameDestination.SUDOKU))
        assertTrue(AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.SUDOKU))
        assertEquals(1, AppSettingsStore.dailyChallengeTotalWins.value[GameDestination.SUDOKU])

        // Replaying and winning today's Daily Challenge again does not double-increment
        assertFalse(AppSettingsStore.recordDailyChallengeWin(fakeContext, GameDestination.SUDOKU))
        assertEquals(1, AppSettingsStore.dailyChallengeTotalWins.value[GameDestination.SUDOKU])

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertTrue(AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.SUDOKU))
        assertFalse(AppSettingsStore.isDailyChallengeCompletedToday(GameDestination.MINESWEEPER))
        assertEquals(1, AppSettingsStore.dailyChallengeTotalWins.value[GameDestination.SUDOKU])
    }

    @Test
    fun testMinesweeperSeedProducesIdenticalBoards() {
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.MINESWEEPER, "2026-12-11")
        val board1 = GuessFreeBoardGenerator.generate(
            safeRow = 4,
            safeCol = 4,
            difficulty = Difficulty.BEGINNER,
            randomSeed = seed
        )
        val board2 = GuessFreeBoardGenerator.generate(
            safeRow = 4,
            safeCol = 4,
            difficulty = Difficulty.BEGINNER,
            randomSeed = seed
        )
        assertEquals(
            board1.map { row -> row.map { it.isMine to it.adjacentMines } },
            board2.map { row -> row.map { it.isMine to it.adjacentMines } }
        )
    }

    @Test
    fun testSudokuSeedProducesIdenticalPuzzles() {
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.SUDOKU, "2026-12-11")
        val p1 = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = seed)
        val p2 = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = seed)

        assertEquals(
            p1.map { row -> row.map { Triple(it.value, it.solution, it.isGiven) } },
            p2.map { row -> row.map { Triple(it.value, it.solution, it.isGiven) } }
        )
    }

    @Test
    fun testWordConnectDailySeedAndNonAdvancingStatsRecording() {
        val seed = DailyChallengeHelper.dailySeedFor(GameDestination.WORD_CONNECT, "2026-12-11")
        val g1 = WordConnectEngine.createDailyGame(dailySeed = seed)
        val g2 = WordConnectEngine.createDailyGame(dailySeed = seed)

        assertEquals(g1.puzzle.seedWord, g2.puzzle.seedWord)
        assertEquals(g1.puzzle.targetWords, g2.puzzle.targetWords)
        assertEquals(g1.puzzle.wheelLetters, g2.puzzle.wheelLetters)

        val repo = WordConnectStatsRepository(InMemoryPrefsContext())
        val initial = repo.getStats()
        assertEquals(1, initial.currentPuzzleNumber)

        val afterDaily = repo.recordPuzzleSolved(
            targetWordsCount = g1.puzzle.targetWords.size,
            timeSeconds = 42,
            advancePuzzleNumber = false
        )
        assertEquals(1, afterDaily.currentPuzzleNumber)
        assertEquals(1, afterDaily.puzzlesSolved)
        assertEquals(42, afterDaily.bestTimeSeconds)
    }

    private class InMemoryPrefsContext : ContextWrapper(null) {
        private val prefsMap = mutableMapOf<String, InMemorySharedPreferences>()

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
            return prefsMap.getOrPut(name) { InMemorySharedPreferences() }
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = null }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) data.clear()
                for ((k, v) in pending) {
                    if (v == null) data.remove(k) else data[k] = v
                }
            }
        }
    }
}
