package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.common.AppLauncherIcon
import com.example.common.AppSettingsStore
import com.example.common.AppStylePreset
import com.example.common.GameBoardTheme
import com.example.common.Handedness
import com.example.common.HideStatusBarMode
import com.example.common.ThemeMode
import com.example.common.tutorialStepsFor
import com.example.common.welcomeTutorialSteps
import com.example.home.GameDestination
import com.example.nonogram.NonogramStatsRepository
import com.example.solitaire.SolitaireDrawMode
import com.example.solitaire.SolitaireStatsRepository
import com.example.spider.SpiderStatsRepository
import com.example.spider.SpiderSuitMode
import com.example.wordguess.WordGuessMode
import com.example.wordguess.WordGuessStatsRepository
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PerGameDailyStreakTest {

    @Before
    fun setUp() {
        AppSettingsStore.resetForTesting()
    }

    @Test
    fun testEachGameHasIndependentDailyStreak() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // Win a Minesweeper board
        val isFirstMinesweeper = AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER)
        assertTrue(isFirstMinesweeper)
        assertEquals(1, AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER).currentStreak)
        assertTrue(AppSettingsStore.getDailyStreak(GameDestination.MINESWEEPER).isWinAwardedToday)

        // Other games' daily streaks must remain completely unaffected
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.FREECELL).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.FREECELL).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.SUDOKU).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.SUDOKU).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT).isWinAwardedToday)

        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM).currentStreak)
        assertFalse(AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM).isWinAwardedToday)

        // Win a Solitaire game and verify only Solitaire increments
        val isFirstSolitaire = AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SOLITAIRE)
        assertTrue(isFirstSolitaire)
        assertEquals(1, AppSettingsStore.getDailyStreak(GameDestination.SOLITAIRE).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.FREECELL).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.SPIDER_SOLITAIRE).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.SUDOKU).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.WORD_GUESS).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.WORD_CONNECT).currentStreak)
        assertEquals(0, AppSettingsStore.getDailyStreak(GameDestination.NONOGRAM).currentStreak)
    }

    @Test
    fun testTutorialSeenStateIsTrackedAndPersistedPerGame() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        GameDestination.entries.forEach { game ->
            assertFalse("Tutorial for $game should default to unseen", AppSettingsStore.hasSeenTutorial(game))
        }

        AppSettingsStore.markTutorialSeen(fakeContext, GameDestination.MINESWEEPER)
        assertTrue(AppSettingsStore.hasSeenTutorial(GameDestination.MINESWEEPER))
        assertFalse(AppSettingsStore.hasSeenTutorial(GameDestination.SOLITAIRE))
        assertFalse(AppSettingsStore.hasSeenTutorial(GameDestination.FREECELL))
        assertFalse(AppSettingsStore.hasSeenTutorial(GameDestination.SUDOKU))

        AppSettingsStore.markTutorialSeen(fakeContext, GameDestination.SUDOKU)
        assertTrue(AppSettingsStore.hasSeenTutorial(GameDestination.SUDOKU))

        // Simulate process restart against same backing SharedPreferences
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertTrue(AppSettingsStore.hasSeenTutorial(GameDestination.MINESWEEPER))
        assertTrue(AppSettingsStore.hasSeenTutorial(GameDestination.SUDOKU))
        assertFalse(AppSettingsStore.hasSeenTutorial(GameDestination.SOLITAIRE))
        assertFalse(AppSettingsStore.hasSeenTutorial(GameDestination.FREECELL))
    }

    @Test
    fun testAllGamesHaveMultiStepTutorials() {
        GameDestination.entries.forEach { game ->
            val steps = tutorialStepsFor(game)
            assertTrue("Expected multi-step tutorial for $game", steps.size >= 3)
            steps.forEach { step ->
                assertTrue(step.titleRes != 0)
                assertTrue(step.descriptionRes != 0)
            }
        }
    }

    @Test
    fun testThemeModeDefaultsToSystemAndBlocksOledInLightMode() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // Default follows device system theme
        assertEquals(ThemeMode.SYSTEM, AppSettingsStore.settings.value.themeMode)
        assertTrue(AppSettingsStore.settings.value.resolveIsDark(systemDark = true))
        assertFalse(AppSettingsStore.settings.value.resolveIsDark(systemDark = false))

        // Switch to Dark Mode and enable OLED
        AppSettingsStore.setDarkMode(fakeContext, true)
        assertEquals(ThemeMode.DARK, AppSettingsStore.settings.value.themeMode)
        assertTrue(AppSettingsStore.settings.value.resolveIsDark(systemDark = false))

        AppSettingsStore.setOledMode(fakeContext, true)
        assertTrue(AppSettingsStore.settings.value.isOledMode)
        assertTrue(AppSettingsStore.settings.value.resolveIsOled(systemDark = false))

        // Switching to Light Mode disables OLED and blocks enabling it while Light Mode is active
        AppSettingsStore.setDarkMode(fakeContext, false)
        assertEquals(ThemeMode.LIGHT, AppSettingsStore.settings.value.themeMode)
        assertFalse(AppSettingsStore.settings.value.resolveIsDark(systemDark = true))
        assertFalse(AppSettingsStore.settings.value.isOledMode)
        assertFalse(AppSettingsStore.settings.value.resolveIsOled(systemDark = true))

        AppSettingsStore.setOledMode(fakeContext, true)
        assertFalse(AppSettingsStore.settings.value.isOledMode)

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(ThemeMode.LIGHT, AppSettingsStore.settings.value.themeMode)
        assertFalse(AppSettingsStore.settings.value.isOledMode)

        // Three-way selector restores System theme while keeping Light/Dark switching intact
        AppSettingsStore.setThemeMode(fakeContext, ThemeMode.SYSTEM)
        AppSettingsStore.setOledMode(fakeContext, true)
        assertEquals(ThemeMode.SYSTEM, AppSettingsStore.settings.value.themeMode)
        assertTrue(AppSettingsStore.settings.value.isOledMode)
        assertTrue(AppSettingsStore.settings.value.resolveIsOled(systemDark = true))
        assertFalse(AppSettingsStore.settings.value.resolveIsOled(systemDark = false))
    }

    @Test
    fun testDailySweepCelebrationTriggersOnceAfterAllTrackedGamesWonToday() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.FREECELL)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SPIDER_SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SUDOKU)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_GUESS)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_CONNECT)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // 8th daily win completes 8/8
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.NONOGRAM)
        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Subsequent returns to the home screen on the same day should not re-trigger
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Even across process restart on the same day, the celebrated state is persisted
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
    }

    @Test
    fun testDailySweepCelebrationReplaysAfterAddingAndWinningNewGame() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // Exclude Nonogram and complete the 7-game Daily Sweep
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, false)
        listOf(
            GameDestination.MINESWEEPER,
            GameDestination.SOLITAIRE,
            GameDestination.FREECELL,
            GameDestination.SPIDER_SOLITAIRE,
            GameDestination.SUDOKU,
            GameDestination.WORD_GUESS,
            GameDestination.WORD_CONNECT
        ).forEach { AppSettingsStore.recordDailyWin(fakeContext, it) }

        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Adding an un-won game reopens the sweep; incomplete sweep should not celebrate
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, true)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Removing the un-won game again without winning it should not spuriously replay
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, false)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Re-adding and winning the new game replays the celebration without double-counting the day streak
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, true)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.NONOGRAM)

        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)

        // Subsequent returns and restart stay quiet
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
    }

    @Test
    fun testDailySweepCelebrationSkipsReplayWhenAddingAlreadyWonGame() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // Win all 8 games while Nonogram is excluded, so Nonogram is already won today
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, false)
        GameDestination.entries.forEach { AppSettingsStore.recordDailyWin(fakeContext, it) }
        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Adding an already-won game should not immediately replay the celebration
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, true)
        assertFalse(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
    }

    @Test
    fun testDailyWinsSelectionExcludesGamesAndPersistsAcrossRestart() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // All games enabled by default
        assertEquals(GameDestination.entries.toSet(), AppSettingsStore.settings.value.dailyWinsGames)

        // Exclude Sudoku from Daily Wins
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.SUDOKU, false)
        assertFalse(GameDestination.SUDOKU in AppSettingsStore.settings.value.dailyWinsGames)
        assertEquals(7, AppSettingsStore.settings.value.dailyWinsGames.size)

        // Winning the remaining 7 games triggers Daily Sweep without winning Sudoku
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.FREECELL)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SPIDER_SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_GUESS)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_CONNECT)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.NONOGRAM)
        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))

        // Guard prevents disabling the final remaining game
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.MINESWEEPER, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.SOLITAIRE, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.FREECELL, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.WORD_GUESS, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.WORD_CONNECT, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, false)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.SPIDER_SOLITAIRE, false)
        assertEquals(setOf(GameDestination.SPIDER_SOLITAIRE), AppSettingsStore.settings.value.dailyWinsGames)

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(setOf(GameDestination.SPIDER_SOLITAIRE), AppSettingsStore.settings.value.dailyWinsGames)
    }

    @Test
    fun testSolitaireAndSpiderHandednessDefaultsAndPersistence() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.solitaireHandedness)
        assertEquals(Handedness.RIGHT_HANDED, AppSettingsStore.settings.value.spiderHandedness)
        assertEquals(Handedness.RIGHT_HANDED, AppSettingsStore.settings.value.wordGuessHandedness)

        AppSettingsStore.setSolitaireHandedness(fakeContext, Handedness.RIGHT_HANDED)
        AppSettingsStore.setSpiderHandedness(fakeContext, Handedness.LEFT_HANDED)
        AppSettingsStore.setWordGuessHandedness(fakeContext, Handedness.LEFT_HANDED)

        assertEquals(Handedness.RIGHT_HANDED, AppSettingsStore.settings.value.solitaireHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.spiderHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.wordGuessHandedness)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(Handedness.RIGHT_HANDED, AppSettingsStore.settings.value.solitaireHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.spiderHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.wordGuessHandedness)
    }

    @Test
    fun testGameOrderReorderingAndPersistence() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertEquals(GameDestination.entries, AppSettingsStore.settings.value.gameOrder)

        // Move Word Guess up twice, and try moving Minesweeper up (boundary no-op)
        AppSettingsStore.moveGameOrder(fakeContext, GameDestination.MINESWEEPER, -1)
        AppSettingsStore.moveGameOrder(fakeContext, GameDestination.WORD_GUESS, -1)
        AppSettingsStore.moveGameOrder(fakeContext, GameDestination.WORD_GUESS, -1)

        val expectedOrder = listOf(
            GameDestination.MINESWEEPER,
            GameDestination.SOLITAIRE,
            GameDestination.FREECELL,
            GameDestination.WORD_GUESS,
            GameDestination.SPIDER_SOLITAIRE,
            GameDestination.SUDOKU,
            GameDestination.WORD_CONNECT,
            GameDestination.NONOGRAM
        )
        assertEquals(expectedOrder, AppSettingsStore.settings.value.gameOrder)

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(expectedOrder, AppSettingsStore.settings.value.gameOrder)
    }

    @Test
    fun testWelcomeTutorialStepsAndFirstLaunchPersistence() {
        val steps = welcomeTutorialSteps()
        assertTrue("Expected multi-step welcome tutorial", steps.size >= 3)
        steps.forEach { step ->
            assertTrue(step.titleRes != 0)
            assertTrue(step.descriptionRes != 0)
        }
        assertTrue(steps.any { it.descriptionRes == R.string.welcome_step_2_desc })
        assertTrue(steps.any { it.descriptionRes == R.string.welcome_step_3_desc })
        assertTrue(steps.any { it.descriptionRes == R.string.welcome_step_4_desc })
        assertTrue(steps.any { it.descriptionRes == R.string.welcome_step_style_desc })

        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.hasSeenWelcomeTutorial())
        assertEquals(AppStylePreset.STANDARD, AppSettingsStore.settings.value.detectedStylePreset)
        assertEquals(Handedness.RIGHT_HANDED, AppSettingsStore.settings.value.preferredHandedness)

        AppSettingsStore.applyStylePreset(fakeContext, AppStylePreset.MINIMAL)
        val minimal = AppSettingsStore.settings.value
        assertEquals(AppStylePreset.MINIMAL, minimal.detectedStylePreset)
        assertEquals(ThemeMode.SYSTEM, minimal.themeMode)
        assertTrue(minimal.isOledMode)
        assertFalse(minimal.resolveIsOled(systemDark = false))
        assertTrue(minimal.resolveIsOled(systemDark = true))
        assertTrue(minimal.timerEnabledGames.isEmpty())
        assertTrue(minimal.leftCounterEnabledGames.isEmpty())
        assertFalse(minimal.showHomeTileArtwork)
        assertEquals(com.example.cards.CourtCardStyle.MINIMAL, minimal.courtCardStyle)

        AppSettingsStore.setAllGamesHandedness(fakeContext, Handedness.LEFT_HANDED)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.preferredHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.solitaireHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.spiderHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.sudokuHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.nonogramHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.wordGuessHandedness)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.wordConnectHandedness)

        AppSettingsStore.markWelcomeTutorialSeen(fakeContext)
        assertTrue(AppSettingsStore.hasSeenWelcomeTutorial())

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertTrue(AppSettingsStore.hasSeenWelcomeTutorial())
        assertEquals(AppStylePreset.MINIMAL, AppSettingsStore.settings.value.detectedStylePreset)
        assertEquals(ThemeMode.SYSTEM, AppSettingsStore.settings.value.themeMode)
        assertTrue(AppSettingsStore.settings.value.isOledMode)
        assertEquals(Handedness.LEFT_HANDED, AppSettingsStore.settings.value.preferredHandedness)

        AppSettingsStore.applyStylePreset(fakeContext, AppStylePreset.STANDARD)
        val standard = AppSettingsStore.settings.value
        assertEquals(AppStylePreset.STANDARD, standard.detectedStylePreset)
        assertEquals(ThemeMode.SYSTEM, standard.themeMode)
        assertFalse(standard.isOledMode)
        assertEquals(GameDestination.entries.toSet(), standard.timerEnabledGames)
        assertEquals(GameDestination.entries.toSet(), standard.leftCounterEnabledGames)
        assertTrue(standard.showHomeTileArtwork)
        assertEquals(com.example.cards.CourtCardStyle.CLASSIC, standard.courtCardStyle)
    }

    @Test
    fun testDailySweepStreakTracksConsecutiveSweepsAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertEquals(0, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertFalse(AppSettingsStore.getDailySweepStreak().isWinAwardedToday)

        // Win 7 of 8 games — Daily Sweep is not earned yet
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.FREECELL)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SPIDER_SOLITAIRE)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.SUDOKU)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_GUESS)
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.WORD_CONNECT)
        assertEquals(0, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertFalse(AppSettingsStore.getDailySweepStreak().isWinAwardedToday)

        // Win the 8th game — Daily Sweep is earned for today
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.NONOGRAM)
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertTrue(AppSettingsStore.getDailySweepStreak().isWinAwardedToday)

        // Extra wins on the same day do not double-increment the sweep streak
        AppSettingsStore.recordDailyWin(fakeContext, GameDestination.MINESWEEPER)
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertTrue(AppSettingsStore.getDailySweepStreak().isWinAwardedToday)
    }

    @Test
    fun testResetAllDailyStreaksClearsGameAndSweepStreaksAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        GameDestination.entries.forEach { game ->
            AppSettingsStore.recordDailyWin(fakeContext, game)
        }
        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertTrue(AppSettingsStore.getDailySweepStreak().isWinAwardedToday)

        AppSettingsStore.resetAllDailyStreaks(fakeContext)

        GameDestination.entries.forEach { game ->
            val streak = AppSettingsStore.getDailyStreak(game)
            assertEquals(0, streak.currentStreak)
            assertEquals(1, streak.longestStreak)
            assertFalse(streak.isWinAwardedToday)
            assertEquals(null, streak.lastWinDate)
        }
        val sweep = AppSettingsStore.getDailySweepStreak()
        assertEquals(0, sweep.currentStreak)
        assertEquals(1, sweep.longestStreak)
        assertFalse(sweep.isWinAwardedToday)
        assertEquals(null, sweep.lastWinDate)

        // Persists across process restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        GameDestination.entries.forEach { game ->
            assertEquals(0, AppSettingsStore.getDailyStreak(game).currentStreak)
            assertEquals(1, AppSettingsStore.getDailyStreak(game).longestStreak)
        }
        assertEquals(0, AppSettingsStore.getDailySweepStreak().currentStreak)
        assertEquals(1, AppSettingsStore.getDailySweepStreak().longestStreak)

        // Fresh start: winning all games again on the same day earns Daily Sweep again
        GameDestination.entries.forEach { game ->
            assertTrue(AppSettingsStore.recordDailyWin(fakeContext, game))
        }
        assertTrue(AppSettingsStore.consumeDailySweepCelebrationIfReady(fakeContext))
        assertEquals(1, AppSettingsStore.getDailySweepStreak().currentStreak)
    }

    @Test
    fun testConfirmRestartInProgressDefaultsTrueAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertTrue(AppSettingsStore.settings.value.confirmRestartInProgress)

        AppSettingsStore.setConfirmRestartInProgress(fakeContext, false)
        assertFalse(AppSettingsStore.settings.value.confirmRestartInProgress)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.settings.value.confirmRestartInProgress)

        AppSettingsStore.setConfirmRestartInProgress(fakeContext, true)
        assertTrue(AppSettingsStore.settings.value.confirmRestartInProgress)
    }

    @Test
    fun testKeepScreenOnWhilePlayingDefaultsTrueAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertTrue(AppSettingsStore.settings.value.keepScreenOnWhilePlaying)

        AppSettingsStore.setKeepScreenOnWhilePlaying(fakeContext, false)
        assertFalse(AppSettingsStore.settings.value.keepScreenOnWhilePlaying)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.settings.value.keepScreenOnWhilePlaying)

        AppSettingsStore.setKeepScreenOnWhilePlaying(fakeContext, true)
        assertTrue(AppSettingsStore.settings.value.keepScreenOnWhilePlaying)
    }

    @Test
    fun testHideStatusBarModeDefaultsToLandscapeAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        val defaultSettings = AppSettingsStore.settings.value
        assertEquals(HideStatusBarMode.LANDSCAPE, defaultSettings.hideStatusBarMode)
        assertFalse(defaultSettings.shouldHideStatusBar(inGame = false, isLandscape = false))
        assertFalse(defaultSettings.shouldHideStatusBar(inGame = false, isLandscape = true))
        assertFalse(defaultSettings.shouldHideStatusBar(inGame = true, isLandscape = false))
        assertTrue(defaultSettings.shouldHideStatusBar(inGame = true, isLandscape = true))

        AppSettingsStore.setHideStatusBarMode(fakeContext, HideStatusBarMode.ALWAYS)
        assertEquals(HideStatusBarMode.ALWAYS, AppSettingsStore.settings.value.hideStatusBarMode)
        assertFalse(AppSettingsStore.settings.value.shouldHideStatusBar(inGame = false, isLandscape = true))
        assertTrue(AppSettingsStore.settings.value.shouldHideStatusBar(inGame = true, isLandscape = false))
        assertTrue(AppSettingsStore.settings.value.shouldHideStatusBar(inGame = true, isLandscape = true))

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(HideStatusBarMode.ALWAYS, AppSettingsStore.settings.value.hideStatusBarMode)

        AppSettingsStore.setHideStatusBarMode(fakeContext, HideStatusBarMode.OFF)
        assertFalse(AppSettingsStore.settings.value.shouldHideStatusBar(inGame = true, isLandscape = false))
        assertFalse(AppSettingsStore.settings.value.shouldHideStatusBar(inGame = true, isLandscape = true))
    }

    @Test
    fun testAppLauncherIconDefaultsToMedallionAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertEquals(AppLauncherIcon.MEDALLION, AppSettingsStore.settings.value.appLauncherIcon)
        assertEquals(4, AppLauncherIcon.entries.size)

        AppSettingsStore.setAppLauncherIcon(fakeContext, AppLauncherIcon.OVERLAPPING)
        assertEquals(AppLauncherIcon.OVERLAPPING, AppSettingsStore.settings.value.appLauncherIcon)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertEquals(AppLauncherIcon.OVERLAPPING, AppSettingsStore.settings.value.appLauncherIcon)

        AppSettingsStore.setAppLauncherIcon(fakeContext, AppLauncherIcon.CLOVER)
        assertEquals(AppLauncherIcon.CLOVER, AppSettingsStore.settings.value.appLauncherIcon)
    }

    @Test
    fun testSolitairePerModeStatsMigrationAndSelectiveReset() {
        val fakeContext = InMemoryPrefsContext()
        val prefs = fakeContext.getSharedPreferences("solitaire_stats_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("played", 5)
            .putInt("won", 3)
            .putInt("best_time", 88)
            .putInt("best_moves", 92)
            .putInt("curr_streak", 2)
            .putInt("max_streak", 3)
            .putString("in_progress_board_json", "{\"saved\":true}")
            .apply()

        val repo = SolitaireStatsRepository(fakeContext)
        val draw1Legacy = repo.getStats(SolitaireDrawMode.DRAW_1)
        assertEquals(5, draw1Legacy.played)
        assertEquals(3, draw1Legacy.won)
        assertEquals(88, draw1Legacy.bestTimeSeconds)
        assertEquals(92, draw1Legacy.bestMoves)
        assertEquals(0, repo.getStats(SolitaireDrawMode.DRAW_3).played)

        val draw3AfterWin = repo.recordGameFinished(
            mode = SolitaireDrawMode.DRAW_3,
            won = true,
            timeSeconds = 110,
            moves = 120
        )
        assertEquals(1, draw3AfterWin.played)
        assertEquals(1, draw3AfterWin.won)
        assertEquals(110, draw3AfterWin.bestTimeSeconds)
        assertEquals(5, repo.getStats(SolitaireDrawMode.DRAW_1).played)

        // Resetting Draw 1 clears Draw 1 + legacy keys, leaves Draw 3 and in-progress board intact
        repo.resetStats(SolitaireDrawMode.DRAW_1)
        assertEquals(0, repo.getStats(SolitaireDrawMode.DRAW_1).played)
        assertNull(repo.getStats(SolitaireDrawMode.DRAW_1).bestTimeSeconds)
        assertEquals(1, repo.getStats(SolitaireDrawMode.DRAW_3).played)
        assertEquals("{\"saved\":true}", prefs.getString("in_progress_board_json", null))
    }

    @Test
    fun testSpiderPerModeStatsMigrationAndSelectiveReset() {
        val fakeContext = InMemoryPrefsContext()
        val prefs = fakeContext.getSharedPreferences("spider_stats_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("played", 4)
            .putInt("won", 2)
            .putInt("best_time", 240)
            .putString("in_progress_board_json", "{\"spider\":1}")
            .apply()

        val repo = SpiderStatsRepository(fakeContext)
        assertEquals(4, repo.getStats(SpiderSuitMode.ONE_SUIT).played)
        assertEquals(240, repo.getStats(SpiderSuitMode.ONE_SUIT).bestTimeSeconds)
        assertEquals(0, repo.getStats(SpiderSuitMode.TWO_SUITS).played)
        assertEquals(0, repo.getStats(SpiderSuitMode.FOUR_SUITS).played)

        repo.recordGameFinished(SpiderSuitMode.FOUR_SUITS, won = true, timeSeconds = 300, moves = 180)
        assertEquals(1, repo.getStats(SpiderSuitMode.FOUR_SUITS).won)
        assertEquals(4, repo.getStats(SpiderSuitMode.ONE_SUIT).played)

        repo.resetStats(SpiderSuitMode.ONE_SUIT)
        assertEquals(0, repo.getStats(SpiderSuitMode.ONE_SUIT).played)
        assertEquals(1, repo.getStats(SpiderSuitMode.FOUR_SUITS).won)
        assertEquals("{\"spider\":1}", prefs.getString("in_progress_board_json", null))
    }

    @Test
    fun testWordGuessPerModeStatsMigrationAndSelectiveReset() {
        val fakeContext = InMemoryPrefsContext()
        val prefs = fakeContext.getSharedPreferences("word_guess_stats_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("played", 7)
            .putInt("won", 6)
            .putInt("best_time", 34)
            .putInt("dist_3", 4)
            .putBoolean("hard_mode", true)
            .putString("in_progress_board_json", "{\"wg\":1}")
            .apply()

        val repo = WordGuessStatsRepository(fakeContext)
        val standardStats = repo.getStats(WordGuessMode.STANDARD)
        assertEquals(7, standardStats.played)
        assertEquals(6, standardStats.won)
        assertEquals(34, standardStats.bestTimeSeconds)
        assertEquals(4, standardStats.guessDistribution[2])
        assertEquals(0, repo.getStats(WordGuessMode.HARD).played)

        val hardStats = repo.recordGameFinished(
            mode = WordGuessMode.HARD,
            won = true,
            guessesUsed = 4,
            timeSeconds = 52
        )
        assertEquals(1, hardStats.won)
        assertEquals(1, hardStats.guessDistribution[3])
        assertEquals(7, repo.getStats(WordGuessMode.STANDARD).played)

        repo.resetStats(WordGuessMode.STANDARD)
        assertEquals(0, repo.getStats(WordGuessMode.STANDARD).played)
        assertEquals(1, repo.getStats(WordGuessMode.HARD).won)
        assertTrue(repo.isHardModePreferred())
        assertEquals("{\"wg\":1}", prefs.getString("in_progress_board_json", null))
    }

    @Test
    fun testErgonomicLayoutPreferencesDefaultAndPersist() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        val defaults = AppSettingsStore.settings.value
        assertEquals(Handedness.RIGHT_HANDED, defaults.nonogramHandedness)
        assertFalse(defaults.nonogramSwapTools)
        assertEquals(Handedness.RIGHT_HANDED, defaults.sudokuHandedness)
        assertFalse(defaults.sudokuSwapActions)
        assertEquals(Handedness.RIGHT_HANDED, defaults.wordConnectHandedness)
        assertFalse(defaults.compactHomeCards)
        assertTrue(defaults.showHomeTileArtwork)

        AppSettingsStore.setNonogramHandedness(fakeContext, Handedness.LEFT_HANDED)
        AppSettingsStore.setNonogramSwapTools(fakeContext, true)
        AppSettingsStore.setSudokuHandedness(fakeContext, Handedness.LEFT_HANDED)
        AppSettingsStore.setSudokuSwapActions(fakeContext, true)
        AppSettingsStore.setWordConnectHandedness(fakeContext, Handedness.LEFT_HANDED)
        AppSettingsStore.setCompactHomeCards(fakeContext, true)
        AppSettingsStore.setShowHomeTileArtwork(fakeContext, false)

        val updated = AppSettingsStore.settings.value
        assertEquals(Handedness.LEFT_HANDED, updated.nonogramHandedness)
        assertTrue(updated.nonogramSwapTools)
        assertEquals(Handedness.LEFT_HANDED, updated.sudokuHandedness)
        assertTrue(updated.sudokuSwapActions)
        assertEquals(Handedness.LEFT_HANDED, updated.wordConnectHandedness)
        assertTrue(updated.compactHomeCards)
        assertFalse(updated.showHomeTileArtwork)

        // Simulate app restart and confirm all preferences reload cleanly
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        val reloaded = AppSettingsStore.settings.value
        assertEquals(Handedness.LEFT_HANDED, reloaded.nonogramHandedness)
        assertTrue(reloaded.nonogramSwapTools)
        assertEquals(Handedness.LEFT_HANDED, reloaded.sudokuHandedness)
        assertTrue(reloaded.sudokuSwapActions)
        assertEquals(Handedness.LEFT_HANDED, reloaded.wordConnectHandedness)
        assertTrue(reloaded.compactHomeCards)
        assertFalse(reloaded.showHomeTileArtwork)
    }

    @Test
    fun testCardBackThemeAndSingleTapAndOrderPersistence() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        val initial = AppSettingsStore.settings.value
        assertEquals(CardBackTheme.BLUE, initial.solitaireCardBackTheme)
        assertEquals(CardBackTheme.PURPLE, initial.spiderCardBackTheme)
        assertEquals(CardTableFelt.DEFAULT, initial.solitaireTableFelt)
        assertEquals(CardTableFelt.DEFAULT, initial.freecellTableFelt)
        assertEquals(CardTableFelt.DEFAULT, initial.spiderTableFelt)
        assertFalse(initial.solitaireSingleTapAutoMove)
        assertFalse(initial.freecellSingleTapAutoMove)
        assertFalse(initial.spiderSingleTapAutoMove)

        // Set per-game card back themes (Solitaire, Spider), table felts (all 3), and single-tap auto-move independently
        AppSettingsStore.setCardBackTheme(fakeContext, GameDestination.SOLITAIRE, CardBackTheme.EMERALD)
        AppSettingsStore.setTableFelt(fakeContext, GameDestination.SOLITAIRE, CardTableFelt.EMERALD)
        AppSettingsStore.setTableFelt(fakeContext, GameDestination.FREECELL, CardTableFelt.NAVY)
        AppSettingsStore.setCardBackTheme(fakeContext, GameDestination.SPIDER_SOLITAIRE, CardBackTheme.GOLD)
        AppSettingsStore.setTableFelt(fakeContext, GameDestination.SPIDER_SOLITAIRE, CardTableFelt.BURGUNDY)
        AppSettingsStore.setSingleTapAutoMove(fakeContext, GameDestination.SOLITAIRE, true)
        AppSettingsStore.setSingleTapAutoMove(fakeContext, GameDestination.SPIDER_SOLITAIRE, true)

        val updated = AppSettingsStore.settings.value
        assertEquals(CardBackTheme.EMERALD, updated.solitaireCardBackTheme)
        assertEquals(CardTableFelt.EMERALD, updated.solitaireTableFelt)
        assertEquals(CardTableFelt.NAVY, updated.freecellTableFelt)
        assertEquals(CardBackTheme.GOLD, updated.spiderCardBackTheme)
        assertEquals(CardTableFelt.BURGUNDY, updated.spiderTableFelt)
        assertTrue(updated.solitaireSingleTapAutoMove)
        assertFalse(updated.freecellSingleTapAutoMove)
        assertTrue(updated.spiderSingleTapAutoMove)

        // Test home screen order move (move Solitaire down by 1)
        val initialOrder = updated.gameOrder
        val solitaireIdx = initialOrder.indexOf(GameDestination.SOLITAIRE)
        assertTrue(solitaireIdx >= 0)
        AppSettingsStore.moveGameOrder(fakeContext, GameDestination.SOLITAIRE, 1)
        val newOrder = AppSettingsStore.settings.value.gameOrder
        assertEquals(solitaireIdx + 1, newOrder.indexOf(GameDestination.SOLITAIRE))

        // Test daily wins toggle (exclude Nonogram from daily wins)
        assertTrue(GameDestination.NONOGRAM in AppSettingsStore.settings.value.dailyWinsGames)
        AppSettingsStore.setGameCountsForDailyWins(fakeContext, GameDestination.NONOGRAM, false)
        assertFalse(GameDestination.NONOGRAM in AppSettingsStore.settings.value.dailyWinsGames)

        // App restart simulation
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        val reloaded = AppSettingsStore.settings.value

        assertEquals(CardBackTheme.EMERALD, reloaded.solitaireCardBackTheme)
        assertEquals(CardTableFelt.EMERALD, reloaded.solitaireTableFelt)
        assertEquals(CardTableFelt.NAVY, reloaded.freecellTableFelt)
        assertEquals(CardBackTheme.GOLD, reloaded.spiderCardBackTheme)
        assertEquals(CardTableFelt.BURGUNDY, reloaded.spiderTableFelt)
        assertTrue(reloaded.solitaireSingleTapAutoMove)
        assertFalse(reloaded.freecellSingleTapAutoMove)
        assertTrue(reloaded.spiderSingleTapAutoMove)
        assertEquals(solitaireIdx + 1, reloaded.gameOrder.indexOf(GameDestination.SOLITAIRE))
        assertFalse(GameDestination.NONOGRAM in reloaded.dailyWinsGames)
    }

    @Test
    fun testPerGameTimerTogglePersistsIndependently() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // All games default to timer enabled
        GameDestination.entries.forEach { game ->
            assertTrue(AppSettingsStore.settings.value.isTimerEnabled(game))
        }

        // Disable timer for Sudoku and Minesweeper only
        AppSettingsStore.setTimerEnabled(fakeContext, GameDestination.SUDOKU, false)
        AppSettingsStore.setTimerEnabled(fakeContext, GameDestination.MINESWEEPER, false)

        val updated = AppSettingsStore.settings.value
        assertFalse(updated.isTimerEnabled(GameDestination.SUDOKU))
        assertFalse(updated.isTimerEnabled(GameDestination.MINESWEEPER))
        assertTrue(updated.isTimerEnabled(GameDestination.SOLITAIRE))
        assertTrue(updated.isTimerEnabled(GameDestination.WORD_GUESS))

        // Verify disabling ALL timers persists cleanly and does not revert to all-enabled
        GameDestination.entries.forEach { game ->
            AppSettingsStore.setTimerEnabled(fakeContext, game, false)
        }
        AppSettingsStore.setTimerEnabled(fakeContext, GameDestination.WORD_CONNECT, true)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        val reloaded = AppSettingsStore.settings.value
        GameDestination.entries.forEach { game ->
            if (game == GameDestination.WORD_CONNECT) {
                assertTrue(reloaded.isTimerEnabled(game))
            } else {
                assertFalse(reloaded.isTimerEnabled(game))
            }
        }
    }

    @Test
    fun testPerGameLeftCounterToggleIncludesMinesweeperAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        // All games default to left counter enabled
        GameDestination.entries.forEach { game ->
            assertTrue(AppSettingsStore.settings.value.isLeftCounterEnabled(game))
        }

        // Disable left counter for Word Connect, Solitaire, and Minesweeper
        AppSettingsStore.setLeftCounterEnabled(fakeContext, GameDestination.WORD_CONNECT, false)
        AppSettingsStore.setLeftCounterEnabled(fakeContext, GameDestination.SOLITAIRE, false)
        AppSettingsStore.setLeftCounterEnabled(fakeContext, GameDestination.MINESWEEPER, false)

        val updated = AppSettingsStore.settings.value
        assertFalse(updated.isLeftCounterEnabled(GameDestination.WORD_CONNECT))
        assertFalse(updated.isLeftCounterEnabled(GameDestination.SOLITAIRE))
        assertFalse(updated.isLeftCounterEnabled(GameDestination.MINESWEEPER))
        assertTrue(updated.isLeftCounterEnabled(GameDestination.WORD_GUESS))

        // Persist across simulated restart
        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        val reloaded = AppSettingsStore.settings.value
        assertFalse(reloaded.isLeftCounterEnabled(GameDestination.WORD_CONNECT))
        assertFalse(reloaded.isLeftCounterEnabled(GameDestination.SOLITAIRE))
        assertFalse(reloaded.isLeftCounterEnabled(GameDestination.MINESWEEPER))
        assertTrue(reloaded.isLeftCounterEnabled(GameDestination.SUDOKU))
    }

    @Test
    fun testPerGameBoardThemesDefaultAndPersist() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        val initial = AppSettingsStore.settings.value
        assertEquals(GameBoardTheme.DEFAULT, initial.minesweeperTheme)
        assertEquals(GameBoardTheme.DEFAULT, initial.sudokuTheme)
        assertEquals(GameBoardTheme.DEFAULT, initial.nonogramTheme)
        assertEquals(GameBoardTheme.DEFAULT, initial.wordGuessTheme)
        assertEquals(GameBoardTheme.DEFAULT, initial.wordConnectTheme)

        AppSettingsStore.setGameBoardTheme(fakeContext, GameDestination.MINESWEEPER, GameBoardTheme.WARM_PAPER)
        AppSettingsStore.setGameBoardTheme(fakeContext, GameDestination.SUDOKU, GameBoardTheme.SAGE)
        AppSettingsStore.setGameBoardTheme(fakeContext, GameDestination.NONOGRAM, GameBoardTheme.INDIGO)
        AppSettingsStore.setGameBoardTheme(fakeContext, GameDestination.WORD_GUESS, GameBoardTheme.ROSEWOOD)
        AppSettingsStore.setGameBoardTheme(fakeContext, GameDestination.WORD_CONNECT, GameBoardTheme.OCEAN)

        val updated = AppSettingsStore.settings.value
        assertEquals(GameBoardTheme.WARM_PAPER, updated.minesweeperTheme)
        assertEquals(GameBoardTheme.SAGE, updated.sudokuTheme)
        assertEquals(GameBoardTheme.INDIGO, updated.nonogramTheme)
        assertEquals(GameBoardTheme.ROSEWOOD, updated.wordGuessTheme)
        assertEquals(GameBoardTheme.OCEAN, updated.wordConnectTheme)
        assertEquals(GameBoardTheme.WARM_PAPER, updated.boardThemeFor(GameDestination.MINESWEEPER))
        assertEquals(GameBoardTheme.SAGE, updated.boardThemeFor(GameDestination.SUDOKU))
        assertEquals(GameBoardTheme.INDIGO, updated.boardThemeFor(GameDestination.NONOGRAM))
        assertEquals(GameBoardTheme.ROSEWOOD, updated.boardThemeFor(GameDestination.WORD_GUESS))
        assertEquals(GameBoardTheme.OCEAN, updated.boardThemeFor(GameDestination.WORD_CONNECT))

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        val reloaded = AppSettingsStore.settings.value
        assertEquals(GameBoardTheme.WARM_PAPER, reloaded.minesweeperTheme)
        assertEquals(GameBoardTheme.SAGE, reloaded.sudokuTheme)
        assertEquals(GameBoardTheme.INDIGO, reloaded.nonogramTheme)
        assertEquals(GameBoardTheme.ROSEWOOD, reloaded.wordGuessTheme)
        assertEquals(GameBoardTheme.OCEAN, reloaded.wordConnectTheme)
    }

    @Test
    fun testSudokuShowRemainingCountsDefaultsToOnAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)

        assertTrue(AppSettingsStore.settings.value.sudokuShowRemainingCounts)

        AppSettingsStore.setSudokuShowRemainingCounts(fakeContext, false)
        assertFalse(AppSettingsStore.settings.value.sudokuShowRemainingCounts)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.settings.value.sudokuShowRemainingCounts)

        AppSettingsStore.setSudokuShowRemainingCounts(fakeContext, true)
        assertTrue(AppSettingsStore.settings.value.sudokuShowRemainingCounts)
    }

    @Test
    fun testNonogramDragToFillDefaultsToOffAndPersists() {
        val fakeContext = InMemoryPrefsContext()
        val repo = NonogramStatsRepository(fakeContext)

        assertFalse(repo.isDragToFillEnabled())

        repo.setDragToFillEnabled(true)
        assertTrue(NonogramStatsRepository(fakeContext).isDragToFillEnabled())

        repo.setDragToFillEnabled(false)
        assertFalse(NonogramStatsRepository(fakeContext).isDragToFillEnabled())
    }

    @Test
    fun testCustomCardTableFeltsKeepSameColorAcrossModes() {
        CardTableFelt.entries
            .filter { it != CardTableFelt.DEFAULT }
            .forEach { felt ->
                assertEquals("${felt.name} darkBoardColor should match lightBoardColor", felt.lightBoardColor, felt.darkBoardColor)
                assertEquals("${felt.name} oledBoardColor should match lightBoardColor", felt.lightBoardColor, felt.oledBoardColor)
            }
    }

    @Test
    fun testClockRollbackDoesNotExtendFreezeEnabledStreak() {
        val fakeContext = InMemoryPrefsContext()
        var today = 20_500L
        val manager = com.example.common.DailyStreakManager(
            context = fakeContext,
            prefsName = "freeze_clock_rollback_test",
            enableFreeze = true,
            todayEpochDayProvider = { today }
        )

        val firstWin = manager.recordWin()
        assertTrue(firstWin.isFirstWinToday)
        assertEquals(1, firstWin.streak.currentStreak)

        // Roll device clock backwards by 3 days and record another win
        today -= 3L
        val rollbackWin = manager.recordWin()
        assertEquals(1, rollbackWin.streak.currentStreak)
    }

    @Test
    fun testZeroSecondBestTimeIsPreservedAcrossStatsRepos() {
        val fakeContext = InMemoryPrefsContext()
        val wordConnect = com.example.wordconnect.WordConnectStatsRepository(fakeContext)
        wordConnect.recordPuzzleSolved(
            difficulty = com.example.wordconnect.WordConnectDifficulty.FOUR_LETTERS,
            wordLength = 4,
            targetWordsCount = 3,
            timeSeconds = 0
        )
        assertEquals(0, wordConnect.getStats(com.example.wordconnect.WordConnectDifficulty.FOUR_LETTERS).bestTimeSeconds)

        val wordGuess = WordGuessStatsRepository(fakeContext)
        wordGuess.recordGameFinished(WordGuessMode.STANDARD, won = true, guessesUsed = 1, timeSeconds = 0)
        assertEquals(0, wordGuess.getStats(WordGuessMode.STANDARD).bestTimeSeconds)

        val sudoku = com.example.sudoku.SudokuStatsRepository(fakeContext)
        sudoku.recordGameFinished(com.example.sudoku.SudokuDifficulty.EASY, won = true, timeSeconds = 0)
        assertEquals(0, sudoku.getStats(com.example.sudoku.SudokuDifficulty.EASY).bestTimeSeconds)

        val freecell = com.example.freecell.FreeCellStatsRepository(fakeContext)
        freecell.recordGameFinished(won = true, timeSeconds = 0, moves = 52)
        assertEquals(0, freecell.getStats().bestTimeSeconds)

        val spider = SpiderStatsRepository(fakeContext)
        spider.recordGameFinished(SpiderSuitMode.ONE_SUIT, won = true, timeSeconds = 0, moves = 100)
        assertEquals(0, spider.getStats(SpiderSuitMode.ONE_SUIT).bestTimeSeconds)

        val solitaire = SolitaireStatsRepository(fakeContext)
        solitaire.recordGameFinished(SolitaireDrawMode.DRAW_1, won = true, timeSeconds = 0, moves = 60)
        assertEquals(0, solitaire.getStats(SolitaireDrawMode.DRAW_1).bestTimeSeconds)

        val nonogram = NonogramStatsRepository(fakeContext)
        nonogram.recordGameFinished(com.example.nonogram.NonogramDifficulty.EASY, won = true, timeSeconds = 0)
        assertEquals(0, nonogram.getStats(com.example.nonogram.NonogramDifficulty.EASY).bestTimeSeconds)

        val minesweeper = com.example.minesweeper.data.GameStatsRepository(fakeContext)
        minesweeper.recordGameFinished(com.example.minesweeper.model.DifficultyType.BEGINNER, won = true, timeSeconds = 0)
        assertEquals(0, minesweeper.getStats(com.example.minesweeper.model.DifficultyType.BEGINNER).bestTimeSeconds)
    }

    @Test
    fun testWordGuessStandardMigrationRemovesLegacyKeysAndWordConnectResetClearsPuzzleNumber() {
        val fakeContext = InMemoryPrefsContext()
        val wgPrefs = fakeContext.getSharedPreferences("word_guess_stats_prefs", Context.MODE_PRIVATE)
        wgPrefs.edit()
            .putInt("played", 3)
            .putInt("won", 2)
            .putInt("current_streak", 1)
            .putInt("max_streak", 2)
            .putInt("best_time", 42)
            .putInt("dist_2", 2)
            .apply()

        val wgRepo = WordGuessStatsRepository(fakeContext)
        val updated = wgRepo.recordGameFinished(WordGuessMode.STANDARD, won = true, guessesUsed = 3, timeSeconds = 30)
        assertEquals(4, updated.played)
        assertEquals(3, updated.won)
        assertEquals(30, updated.bestTimeSeconds)
        assertFalse(wgPrefs.contains("played"))
        assertFalse(wgPrefs.contains("won"))
        assertFalse(wgPrefs.contains("current_streak"))
        assertFalse(wgPrefs.contains("max_streak"))
        assertFalse(wgPrefs.contains("best_time"))
        assertFalse(wgPrefs.contains("dist_2"))

        val wcRepo = com.example.wordconnect.WordConnectStatsRepository(fakeContext)
        wcRepo.advanceToNextPuzzle(com.example.wordconnect.WordConnectDifficulty.FIVE_LETTERS)
        wcRepo.advanceToNextPuzzle(com.example.wordconnect.WordConnectDifficulty.FIVE_LETTERS)
        assertEquals(3, wcRepo.getCurrentPuzzleNumber(com.example.wordconnect.WordConnectDifficulty.FIVE_LETTERS))
        wcRepo.resetStats(com.example.wordconnect.WordConnectDifficulty.FIVE_LETTERS)
        assertEquals(1, wcRepo.getCurrentPuzzleNumber(com.example.wordconnect.WordConnectDifficulty.FIVE_LETTERS))
    }

    @Test
    fun testReminderFormatHourLabelRespectsClockPreference() {
        assertEquals("8 PM", com.example.common.StreakReminderManager.formatHourLabel(20, is24Hour = false))
        assertEquals("12 AM", com.example.common.StreakReminderManager.formatHourLabel(0, is24Hour = false))
        assertEquals("20:00", com.example.common.StreakReminderManager.formatHourLabel(20, is24Hour = true))
        assertEquals("00:00", com.example.common.StreakReminderManager.formatHourLabel(0, is24Hour = true))
    }

    @Test
    fun testReduceMotionAndTitleResources() {
        val fakeContext = InMemoryPrefsContext()
        AppSettingsStore.init(fakeContext)
        assertFalse(AppSettingsStore.settings.value.reduceMotion)

        AppSettingsStore.setReduceMotion(fakeContext, true)
        assertTrue(AppSettingsStore.settings.value.reduceMotion)

        AppSettingsStore.resetForTesting()
        AppSettingsStore.init(fakeContext)
        assertTrue(AppSettingsStore.settings.value.reduceMotion)

        val titleResIds = GameDestination.entries.map { com.example.common.gameTitleResFor(it) }
        assertEquals(GameDestination.entries.size, titleResIds.distinct().size)
        titleResIds.forEach { resId -> assertTrue(resId != 0) }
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
