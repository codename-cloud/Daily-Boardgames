package com.example.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.CourtCardStyle
import com.example.home.GameDestination

enum class AppLauncherIcon(
    @param:StringRes val labelRes: Int,
    val aliasClassName: String,
    @param:DrawableRes val foregroundRes: Int
) {
    MEDALLION(
        labelRes = R.string.app_icon_medallion,
        aliasClassName = "com.example.LauncherAliasMedallion",
        foregroundRes = R.drawable.ic_launcher_foreground
    ),
    ROUNDED(
        labelRes = R.string.app_icon_rounded,
        aliasClassName = "com.example.LauncherAliasRounded",
        foregroundRes = R.drawable.ic_launcher_rounded_foreground
    ),
    OVERLAPPING(
        labelRes = R.string.app_icon_overlapping,
        aliasClassName = "com.example.LauncherAliasOverlapping",
        foregroundRes = R.drawable.ic_launcher_overlapping_foreground
    ),
    CLOVER(
        labelRes = R.string.app_icon_clover,
        aliasClassName = "com.example.LauncherAliasClover",
        foregroundRes = R.drawable.ic_launcher_clover_foreground
    )
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class Handedness(@param:StringRes val labelRes: Int) {
    LEFT_HANDED(R.string.handedness_left),
    RIGHT_HANDED(R.string.handedness_right)
}

enum class AppStylePreset {
    STANDARD,
    MINIMAL
}

enum class HideStatusBarMode(@param:StringRes val labelRes: Int) {
    OFF(R.string.hide_status_bar_off),
    LANDSCAPE(R.string.hide_status_bar_landscape),
    ALWAYS(R.string.hide_status_bar_always)
}

internal const val COMPACT_CARDS_FONT_SCALE_THRESHOLD = 1.25f

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isOledMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val soundVolume: Float = 1.0f,
    val isHapticsEnabled: Boolean = true,
    val isFlagHapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val seenTutorials: Set<GameDestination> = emptySet(),
    val dailyWinsGames: Set<GameDestination> = GameDestination.entries.toSet(),
    val gameOrder: List<GameDestination> = GameDestination.entries,
    val solitaireHandedness: Handedness = Handedness.LEFT_HANDED,
    val spiderHandedness: Handedness = Handedness.RIGHT_HANDED,
    val wordGuessHandedness: Handedness = Handedness.RIGHT_HANDED,
    val nonogramHandedness: Handedness = Handedness.RIGHT_HANDED,
    val nonogramSwapTools: Boolean = false,
    val sudokuHandedness: Handedness = Handedness.RIGHT_HANDED,
    val sudokuSwapActions: Boolean = false,
    val sudokuShowRemainingCounts: Boolean = true,
    val wordConnectHandedness: Handedness = Handedness.RIGHT_HANDED,
    val githubRepo: String = "",
    val ignoredReleaseTimestamp: String = "",
    val ignoredReleaseTag: String = "",
    val hasSeenWelcomeTutorial: Boolean = false,
    val confirmRestartInProgress: Boolean = true,
    val keepScreenOnWhilePlaying: Boolean = true,
    val hideStatusBarMode: HideStatusBarMode = HideStatusBarMode.LANDSCAPE,
    val compactHomeCards: Boolean = false,
    val showHomeTileArtwork: Boolean = true,
    val solitaireSingleTapAutoMove: Boolean = false,
    val freecellSingleTapAutoMove: Boolean = false,
    val spiderSingleTapAutoMove: Boolean = false,
    val solitaireCardBackTheme: CardBackTheme = CardBackTheme.BLUE,
    val solitaireTableFelt: CardTableFelt = CardTableFelt.DEFAULT,
    val freecellTableFelt: CardTableFelt = CardTableFelt.DEFAULT,
    val spiderCardBackTheme: CardBackTheme = CardBackTheme.PURPLE,
    val spiderTableFelt: CardTableFelt = CardTableFelt.DEFAULT,
    val fourColorDeck: Boolean = false,
    val courtCardStyle: CourtCardStyle = CourtCardStyle.CLASSIC,
    val colorblindMode: Boolean = false,
    val minesweeperDimSatisfiedNumbers: Boolean = true,
    val minesweeperOverFlagWarning: Boolean = true,
    val minesweeperHighlightNeighbors: Boolean = true,
    val appLauncherIcon: AppLauncherIcon = AppLauncherIcon.MEDALLION,
    val timerEnabledGames: Set<GameDestination> = GameDestination.entries.toSet(),
    val leftCounterEnabledGames: Set<GameDestination> = GameDestination.entries.toSet(),
    val minesweeperTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    val sudokuTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    val nonogramTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    val wordGuessTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    val wordConnectTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    val preferDailyChallengeDeals: Boolean = true,
    val reduceMotion: Boolean = false
) {
    val detectedStylePreset: AppStylePreset
        get() = if (
            isOledMode &&
            themeMode != ThemeMode.LIGHT &&
            !showHomeTileArtwork &&
            courtCardStyle == CourtCardStyle.MINIMAL &&
            timerEnabledGames.isEmpty() &&
            leftCounterEnabledGames.isEmpty()
        ) {
            AppStylePreset.MINIMAL
        } else {
            AppStylePreset.STANDARD
        }

    val preferredHandedness: Handedness
        get() {
            val allHandedness = listOf(
                solitaireHandedness,
                spiderHandedness,
                wordGuessHandedness,
                nonogramHandedness,
                sudokuHandedness,
                wordConnectHandedness
            )
            val leftCount = allHandedness.count { it == Handedness.LEFT_HANDED }
            return if (leftCount > allHandedness.size / 2) {
                Handedness.LEFT_HANDED
            } else {
                Handedness.RIGHT_HANDED
            }
        }

    fun isTimerEnabled(game: GameDestination): Boolean = game in timerEnabledGames

    fun isLeftCounterEnabled(game: GameDestination): Boolean = game in leftCounterEnabledGames

    fun boardThemeFor(game: GameDestination): GameBoardTheme = when (game) {
        GameDestination.MINESWEEPER -> minesweeperTheme
        GameDestination.SUDOKU -> sudokuTheme
        GameDestination.NONOGRAM -> nonogramTheme
        GameDestination.WORD_GUESS -> wordGuessTheme
        GameDestination.WORD_CONNECT -> wordConnectTheme
        else -> GameBoardTheme.DEFAULT
    }

    fun shouldHideStatusBar(inGame: Boolean, isLandscape: Boolean): Boolean = when {
        !inGame -> false
        hideStatusBarMode == HideStatusBarMode.ALWAYS -> true
        hideStatusBarMode == HideStatusBarMode.LANDSCAPE -> isLandscape
        else -> false
    }

    fun resolveIsDark(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    fun resolveIsOled(systemDark: Boolean): Boolean = resolveIsDark(systemDark) && isOledMode
}
