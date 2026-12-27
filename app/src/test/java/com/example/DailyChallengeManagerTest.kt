package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeSeeds
import com.example.common.DailyChallengeStore
import com.example.freecell.FreeCellEngine
import com.example.freecell.FreeCellViewModel
import com.example.home.GameDestination
import com.example.minesweeper.logic.GuessFreeBoardGenerator
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.viewmodel.MinesweeperViewModel
import com.example.nonogram.NonogramDifficulty
import com.example.nonogram.NonogramGenerator
import com.example.nonogram.NonogramViewModel
import com.example.solitaire.SolitaireDrawMode
import com.example.solitaire.SolitaireEngine
import com.example.solitaire.SolitaireViewModel
import com.example.spider.SpiderEngine
import com.example.spider.SpiderSuitMode
import com.example.spider.SpiderViewModel
import com.example.sudoku.SudokuDifficulty
import com.example.sudoku.SudokuGenerator
import com.example.sudoku.SudokuViewModel
import com.example.wordconnect.WordConnectDifficulty
import com.example.wordconnect.WordConnectEngine
import com.example.wordconnect.WordConnectViewModel
import com.example.wordguess.WordGuessEngine
import com.example.wordguess.WordGuessMode
import com.example.wordguess.WordGuessViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyChallengeManagerTest {

    private lateinit var context: Context

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        clearTestStores()
    }

    @After
    fun tearDown() {
        clearTestStores()
    }

    private fun clearTestStores() {
        listOf(
            DailyChallengeStore.PREFS_NAME,
            "minesweeper_settings_prefs",
            "minesweeper_stats_prefs",
            "solitaire_stats_prefs",
            "freecell_stats_prefs",
            "spider_stats_prefs",
            "sudoku_stats_prefs",
            "word_guess_stats_prefs",
            "word_connect_stats_prefs",
            "nonogram_stats_prefs"
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        AppSettingsStore.resetForTesting()
        DailyChallengeStore.resetForTesting()
    }

    @Test
    fun `daily seed derivation is deterministic and distinct across dates games and variants`() {
        val dateA = "2026-07-15"
        val dateB = "2026-07-16"

        val seedA1 = DailyChallengeSeeds.seedFor(dateA, GameDestination.SUDOKU, "EASY")
        val seedA2 = DailyChallengeSeeds.seedFor(dateA, GameDestination.SUDOKU, "easy ")
        val seedB = DailyChallengeSeeds.seedFor(dateB, GameDestination.SUDOKU, "EASY")
        val seedHard = DailyChallengeSeeds.seedFor(dateA, GameDestination.SUDOKU, "HARD")
        val seedOtherGame = DailyChallengeSeeds.seedFor(dateA, GameDestination.FREECELL, "EASY")

        assertEquals(seedA1, seedA2)
        assertNotEquals(seedA1, seedB)
        assertNotEquals(seedA1, seedHard)
        assertNotEquals(seedA1, seedOtherGame)

        val deal = DailyChallengeSeeds.dailyDealNumberFor(
            epochDay = DailyChallengeSeeds.epochDayForDateKey(dateA),
            game = GameDestination.FREECELL,
            variantKey = "CLASSIC",
            maxExclusive = 99_999
        )
        assertTrue(deal in 1..99_999)
        assertEquals("Jul 15", DailyChallengeSeeds.formatShortDailyDate(dateA))
    }

    @Test
    fun `daily challenge store records completions keeps best time and reloads from prefs`() {
        DailyChallengeStore.init(context)
        val today = DailyChallengeSeeds.currentDailyDateKey()

        assertFalse(DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, "BEGINNER"))

        val first = DailyChallengeStore.recordCompletion(
            context = context,
            game = GameDestination.MINESWEEPER,
            variantKey = "beginner",
            dateKey = today,
            timeSeconds = 95
        )
        assertEquals(1, first.completions)
        assertEquals(95, first.bestTimeSeconds)
        assertTrue(DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, "BEGINNER"))
        assertFalse(DailyChallengeStore.isCompletedToday(GameDestination.MINESWEEPER, "EXPERT"))

        val second = DailyChallengeStore.recordCompletion(
            context = context,
            game = GameDestination.MINESWEEPER,
            variantKey = "BEGINNER",
            dateKey = today,
            timeSeconds = 110
        )
        assertEquals(2, second.completions)
        assertEquals(95, second.bestTimeSeconds)

        val third = DailyChallengeStore.recordCompletion(
            context = context,
            game = GameDestination.MINESWEEPER,
            variantKey = "BEGINNER",
            dateKey = today,
            timeSeconds = 72
        )
        assertEquals(3, third.completions)
        assertEquals(72, third.bestTimeSeconds)

        DailyChallengeStore.resetForTesting()
        DailyChallengeStore.init(context)
        val reloaded = DailyChallengeStore.getRecord(today, GameDestination.MINESWEEPER, "BEGINNER")
        assertNotNull(reloaded)
        assertEquals(3, reloaded!!.completions)
        assertEquals(72, reloaded.bestTimeSeconds)
    }

    @Test
    fun `all eight games produce identical deals for identical daily seeds`() {
        val dateKey = "2026-08-21"
        val epochDay = DailyChallengeSeeds.epochDayForDateKey(dateKey)

        // 1. Word Guess (Single + Hurdle)
        assertEquals(WordGuessEngine.dailyTargetWord(epochDay), WordGuessEngine.dailyTargetWord(epochDay))
        assertEquals(WordGuessEngine.dailyHurdleTargets(epochDay), WordGuessEngine.dailyHurdleTargets(epochDay))

        // 2. Word Connect
        val wcNum1 = WordConnectEngine.dailyPuzzleNumber(epochDay, WordConnectDifficulty.FIVE_LETTERS)
        val wcNum2 = WordConnectEngine.dailyPuzzleNumber(epochDay, WordConnectDifficulty.FIVE_LETTERS)
        assertEquals(wcNum1, wcNum2)
        val wcPuzzle1 = WordConnectEngine.generatePuzzle(wcNum1, WordConnectDifficulty.FIVE_LETTERS)
        val wcPuzzle2 = WordConnectEngine.generatePuzzle(wcNum2, WordConnectDifficulty.FIVE_LETTERS)
        assertEquals(wcPuzzle1.seedWord, wcPuzzle2.seedWord)
        assertEquals(wcPuzzle1.placedWords, wcPuzzle2.placedWords)

        // 3. Sudoku
        val sudokuSeed = DailyChallengeSeeds.seedFor(dateKey, GameDestination.SUDOKU, SudokuDifficulty.MEDIUM.name)
        val s1 = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = sudokuSeed)
        val s2 = SudokuGenerator.generatePuzzle(SudokuDifficulty.MEDIUM, seed = sudokuSeed)
        assertEquals(s1, s2)

        // 4. Nonogram
        val nonoSeed = DailyChallengeSeeds.seedFor(dateKey, GameDestination.NONOGRAM, NonogramDifficulty.EASY.name)
        val n1 = NonogramGenerator.generatePuzzle(NonogramDifficulty.EASY, random = Random(nonoSeed))
        val n2 = NonogramGenerator.generatePuzzle(NonogramDifficulty.EASY, random = Random(nonoSeed))
        assertEquals(n1.id, n2.id)
        assertEquals(n1.solution, n2.solution)

        // 5. FreeCell
        val fcDealNum = DailyChallengeSeeds.dailyDealNumberFor(epochDay, GameDestination.FREECELL, "CLASSIC", 99_999)
        assertEquals(FreeCellEngine.newDeal(fcDealNum), FreeCellEngine.newDeal(fcDealNum))

        // 6. Solitaire
        val solSeed = DailyChallengeSeeds.seedFor(dateKey, GameDestination.SOLITAIRE, SolitaireDrawMode.DRAW_1.name)
        assertEquals(
            SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_1, seed = solSeed),
            SolitaireEngine.newDeal(SolitaireDrawMode.DRAW_1, seed = solSeed)
        )

        // 7. Spider Solitaire
        val spiSeed = DailyChallengeSeeds.seedFor(dateKey, GameDestination.SPIDER_SOLITAIRE, SpiderSuitMode.TWO_SUITS.name)
        assertEquals(
            SpiderEngine.newDeal(SpiderSuitMode.TWO_SUITS, seed = spiSeed),
            SpiderEngine.newDeal(SpiderSuitMode.TWO_SUITS, seed = spiSeed)
        )

        // 8. Minesweeper
        val diff = Difficulty.BEGINNER
        val msSeed = DailyChallengeSeeds.seedFor(
            dateKey = dateKey,
            game = GameDestination.MINESWEEPER,
            variantKey = "${diff.type.name}_4_4_${diff.rows}x${diff.cols}"
        )
        val m1 = GuessFreeBoardGenerator.generate(4, 4, diff, random = Random(msSeed))
        val m2 = GuessFreeBoardGenerator.generate(4, 4, diff, random = Random(msSeed))
        assertEquals(m1, m2)
    }

    @Test
    fun `preferDailyChallengeDeals starts uncompleted viewmodels on daily board and skips completed ones`() {
        AppSettingsStore.init(app)
        AppSettingsStore.setPreferDailyChallengeDeals(app, true)
        DailyChallengeStore.init(app)

        // Mark FreeCell today complete before ViewModels initialize
        DailyChallengeStore.recordCompletion(
            context = app,
            game = GameDestination.FREECELL,
            variantKey = "CLASSIC",
            timeSeconds = 42
        )

        val msVm = MinesweeperViewModel(app)
        val solVm = SolitaireViewModel(app)
        val fcVm = FreeCellViewModel(app)
        val spVm = SpiderViewModel(app)
        val suVm = SudokuViewModel(app)
        val wgVm = WordGuessViewModel(app)
        val wcVm = WordConnectViewModel(app)
        val noVm = NonogramViewModel(app)

        assertTrue(msVm.uiState.value.isDailyChallenge)
        assertTrue(solVm.uiState.value.isDailyChallenge)
        assertFalse(fcVm.uiState.value.isDailyChallenge)
        assertTrue(spVm.uiState.value.isDailyChallenge)
        assertTrue(suVm.uiState.value.isDailyChallenge)
        assertTrue(wgVm.uiState.value.isDailyChallenge)
        assertTrue(wcVm.uiState.value.isDailyChallenge)
        assertTrue(noVm.uiState.value.isDailyChallenge)
    }

    @Test
    fun `live syncDailyChallengePreference updates ready viewmodels without clobbering running games`() {
        AppSettingsStore.init(app)
        DailyChallengeStore.init(app)
        assertFalse(AppSettingsStore.settings.value.preferDailyChallengeDeals)

        val msVm = MinesweeperViewModel(app)
        val solVm = SolitaireViewModel(app)
        val fcVm = FreeCellViewModel(app)
        val spVm = SpiderViewModel(app)
        val suVm = SudokuViewModel(app)
        val wgVm = WordGuessViewModel(app)
        val wcVm = WordConnectViewModel(app)
        val noVm = NonogramViewModel(app)

        // Put Word Guess in progress before enabling preference
        wgVm.onLetterClick('A')
        assertFalse(wgVm.uiState.value.isDailyChallenge)
        assertFalse(msVm.uiState.value.isDailyChallenge)
        assertFalse(solVm.uiState.value.isDailyChallenge)
        assertFalse(fcVm.uiState.value.isDailyChallenge)
        assertFalse(spVm.uiState.value.isDailyChallenge)
        assertFalse(suVm.uiState.value.isDailyChallenge)
        assertFalse(wcVm.uiState.value.isDailyChallenge)
        assertFalse(noVm.uiState.value.isDailyChallenge)

        // Syncing preference ON switches untouched READY games to Daily, leaving started Word Guess unchanged
        AppSettingsStore.setPreferDailyChallengeDeals(app, true)
        listOf(
            { msVm.syncDailyChallengePreference(true) },
            { solVm.syncDailyChallengePreference(true) },
            { fcVm.syncDailyChallengePreference(true) },
            { spVm.syncDailyChallengePreference(true) },
            { suVm.syncDailyChallengePreference(true) },
            { wgVm.syncDailyChallengePreference(true) },
            { wcVm.syncDailyChallengePreference(true) },
            { noVm.syncDailyChallengePreference(true) }
        ).forEach { it() }

        assertTrue(msVm.uiState.value.isDailyChallenge)
        assertTrue(solVm.uiState.value.isDailyChallenge)
        assertTrue(fcVm.uiState.value.isDailyChallenge)
        assertTrue(spVm.uiState.value.isDailyChallenge)
        assertTrue(suVm.uiState.value.isDailyChallenge)
        assertFalse(wgVm.uiState.value.isDailyChallenge)
        assertTrue(wcVm.uiState.value.isDailyChallenge)
        assertTrue(noVm.uiState.value.isDailyChallenge)

        // Syncing preference OFF switches untouched READY games back to Random
        AppSettingsStore.setPreferDailyChallengeDeals(app, false)
        listOf(
            { msVm.syncDailyChallengePreference(false) },
            { solVm.syncDailyChallengePreference(false) },
            { fcVm.syncDailyChallengePreference(false) },
            { spVm.syncDailyChallengePreference(false) },
            { suVm.syncDailyChallengePreference(false) },
            { wgVm.syncDailyChallengePreference(false) },
            { wcVm.syncDailyChallengePreference(false) },
            { noVm.syncDailyChallengePreference(false) }
        ).forEach { it() }

        assertFalse(msVm.uiState.value.isDailyChallenge)
        assertFalse(solVm.uiState.value.isDailyChallenge)
        assertFalse(fcVm.uiState.value.isDailyChallenge)
        assertFalse(spVm.uiState.value.isDailyChallenge)
        assertFalse(suVm.uiState.value.isDailyChallenge)
        assertFalse(wcVm.uiState.value.isDailyChallenge)
        assertFalse(noVm.uiState.value.isDailyChallenge)

        // Word Guess resets cleanly on untouched READY state when toggled ON
        wgVm.startNewGame(mode = WordGuessMode.STANDARD, isDailyChallenge = false)
        wgVm.syncDailyChallengePreference(true)
        assertTrue(wgVm.uiState.value.isDailyChallenge)
    }

    @Test
    fun testWordGuessDailyLossHidesAnswerUntilRevealedAndLocksSharedGroup() {
        val vm = WordGuessViewModel(app)
        vm.startNewGame(mode = WordGuessMode.STANDARD, isDailyChallenge = true)
        assertTrue(vm.uiState.value.isDailyChallenge)

        val target = vm.uiState.value.game.targetWord
        val wrongGuess = if (target == "AUDIO") "CRANE" else "AUDIO"

        // Lose today's daily challenge in 6 wrong guesses
        repeat(WordGuessEngine.MAX_GUESSES) {
            wrongGuess.forEach { ch -> vm.onLetterClick(ch) }
            vm.onEnterClick()
        }

        val lostState = vm.uiState.value
        assertTrue(lostState.game.isLost)
        assertTrue(lostState.isDailyChallenge)
        assertFalse("Daily loss should hide the answer until user reveals it", lostState.isLossAnswerRevealed)
        assertFalse(lostState.feedbackMessage.orEmpty().contains(target))
        assertTrue("Daily should not be marked revealed before tapping Reveal Answer", lostState.revealedDailyGroupsToday.isEmpty())

        // Retrying today's daily before revealing is still allowed
        vm.startNewGame(mode = WordGuessMode.STANDARD, isDailyChallenge = true)
        assertTrue(vm.uiState.value.isDailyChallenge)

        // Lose again, then tap Reveal Answer
        repeat(WordGuessEngine.MAX_GUESSES) {
            wrongGuess.forEach { ch -> vm.onLetterClick(ch) }
            vm.onEnterClick()
        }
        vm.revealLossAnswer()

        val revealedState = vm.uiState.value
        assertTrue(revealedState.isLossAnswerRevealed)
        assertTrue(revealedState.revealedDailyGroupsToday.contains("SINGLE"))
        assertFalse(revealedState.revealedDailyGroupsToday.contains("HURDLE"))

        // Attempting to start today's Standard or Hard daily falls back to random
        vm.startNewGame(mode = WordGuessMode.STANDARD, isDailyChallenge = true)
        assertFalse(vm.uiState.value.isDailyChallenge)
        vm.startNewGame(mode = WordGuessMode.HARD, isDailyChallenge = true)
        assertFalse(vm.uiState.value.isDailyChallenge)

        // Hurdle has a separate daily word set, so it remains playable as daily
        vm.startNewGame(mode = WordGuessMode.HURDLE, isDailyChallenge = true)
        assertTrue(vm.uiState.value.isDailyChallenge)
    }

    @Test
    fun testMonthlyChallengeCalendarAlignmentAndLeapYear() {
        val todayEpoch = com.example.common.EpochDayCalendar.civilToEpochDay(2026, 12, 27)
        val dec = com.example.common.buildMonthlyChallengeCalendar(todayEpoch)

        assertEquals("December 2026", dec.monthLabel)
        assertEquals(31, dec.daysInMonth)
        assertEquals("2026-12-01", dec.firstDateKey)
        assertEquals("2026-12-31", dec.lastDateKey)
        assertTrue("All rows must have 7 weekday columns", dec.weeks.all { it.size == 7 })

        val inMonth = dec.weeks.flatten().filter { it.inMonth }
        assertEquals(31, inMonth.size)
        assertEquals(1, inMonth.count { it.isToday })
        assertTrue(inMonth.first { it.dateKey == "2026-12-27" }.isToday)
        assertEquals(4, inMonth.count { it.isFuture })
        // Dec 1, 2026 is a Tuesday (col 2)
        assertEquals("2026-12-01", dec.weeks.first()[2].dateKey)

        // Leap year February 2024 should have 29 days
        val febLeap = com.example.common.buildMonthlyChallengeCalendar(
            com.example.common.EpochDayCalendar.civilToEpochDay(2024, 2, 15)
        )
        assertEquals("February 2024", febLeap.monthLabel)
        assertEquals(29, febLeap.daysInMonth)
        assertEquals("2024-02-29", febLeap.lastDateKey)
    }
}
