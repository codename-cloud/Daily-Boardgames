package com.example.common

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.BuildConfig
import com.example.R
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.CourtCardStyle
import com.example.home.GameDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppLauncherIcon(
    val label: String,
    val aliasClassName: String,
    @param:DrawableRes val foregroundRes: Int
) {
    MEDALLION(
        label = "Circle Medallion",
        aliasClassName = "com.example.LauncherAliasMedallion",
        foregroundRes = R.drawable.ic_launcher_foreground
    ),
    ROUNDED(
        label = "Rounded Squircles",
        aliasClassName = "com.example.LauncherAliasRounded",
        foregroundRes = R.drawable.ic_launcher_rounded_foreground
    ),
    OVERLAPPING(
        label = "Fanned Tiles",
        aliasClassName = "com.example.LauncherAliasOverlapping",
        foregroundRes = R.drawable.ic_launcher_overlapping_foreground
    ),
    CLOVER(
        label = "Clover Crest",
        aliasClassName = "com.example.LauncherAliasClover",
        foregroundRes = R.drawable.ic_launcher_clover_foreground
    )
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class Handedness(val label: String) {
    LEFT_HANDED("Left-Handed"),
    RIGHT_HANDED("Right-Handed")
}

enum class HideStatusBarMode(val label: String) {
    OFF("Off"),
    LANDSCAPE("Landscape"),
    ALWAYS("Always")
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
    val wordConnectTheme: GameBoardTheme = GameBoardTheme.DEFAULT
) {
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

object AppSettingsStore {
    private const val PREFS_NAME = "minesweeper_settings_prefs"

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _dailyStreaks = MutableStateFlow<Map<GameDestination, DailyStreak>>(emptyMap())
    val dailyStreaks: StateFlow<Map<GameDestination, DailyStreak>> = _dailyStreaks.asStateFlow()

    private val _dailySweepStreak = MutableStateFlow(DailyStreak())
    val dailySweepStreak: StateFlow<DailyStreak> = _dailySweepStreak.asStateFlow()

    @Volatile
    private var initialized = false
    private lateinit var prefs: SharedPreferences
    private lateinit var streakManagers: Map<GameDestination, DailyStreakManager>
    private lateinit var dailySweepStreakManager: DailyStreakManager

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            streakManagers = mapOf(
                GameDestination.MINESWEEPER to DailyStreakManager(appContext, "minesweeper_daily_streak_prefs"),
                GameDestination.SOLITAIRE to DailyStreakManager(appContext, "solitaire_daily_streak_prefs"),
                GameDestination.FREECELL to DailyStreakManager(appContext, "freecell_daily_streak_prefs"),
                GameDestination.SPIDER_SOLITAIRE to DailyStreakManager(appContext, "spider_daily_streak_prefs"),
                GameDestination.SUDOKU to DailyStreakManager(appContext, "sudoku_daily_streak_prefs"),
                GameDestination.WORD_GUESS to DailyStreakManager(appContext, "word_guess_daily_streak_prefs"),
                GameDestination.WORD_CONNECT to DailyStreakManager(appContext, "word_connect_daily_streak_prefs"),
                GameDestination.NONOGRAM to DailyStreakManager(appContext, "nonogram_daily_streak_prefs")
            )
            dailySweepStreakManager = DailyStreakManager(
                context = appContext,
                prefsName = "daily_sweep_streak_prefs",
                enableFreeze = true
            )
            reloadFromPrefs()
            initialized = true
        }
    }

    fun reloadFromPrefs() {
        if (!::prefs.isInitialized) return
        val themeMode = try {
            ThemeMode.valueOf(
                prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
            )
        } catch (_: Exception) {
            ThemeMode.SYSTEM
        }
        val seen = GameDestination.entries.filter { dest ->
            prefs.getBoolean(tutorialPrefKey(dest), false)
        }.toSet()
        val trackedDailyGames = GameDestination.entries.filter { dest ->
            prefs.getBoolean(dailyWinsPrefKey(dest), true)
        }.toSet().ifEmpty { GameDestination.entries.toSet() }
        val gameOrder = normalizeGameOrder(
            prefs.getString("game_order", null)
                ?.split(',')
                ?.mapNotNull { token ->
                    GameDestination.entries.firstOrNull { it.name == token.trim() }
                }
                .orEmpty()
        )
        val defaultRepo = normalizeGithubRepo(BuildConfig.DEFAULT_GITHUB_REPO).orEmpty()
        val storedRepo = prefs.getString("github_repo", null).orEmpty()
        val effectiveRepo = defaultRepo.ifEmpty { storedRepo }
        val storedOled = prefs.getBoolean("oled_mode", false)
        val solitaireHandedness = try {
            Handedness.valueOf(
                prefs.getString("solitaire_handedness", Handedness.LEFT_HANDED.name)
                    ?: Handedness.LEFT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.LEFT_HANDED
        }
        val spiderHandedness = try {
            Handedness.valueOf(
                prefs.getString("spider_handedness", Handedness.RIGHT_HANDED.name)
                    ?: Handedness.RIGHT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.RIGHT_HANDED
        }
        val wordGuessHandedness = try {
            Handedness.valueOf(
                prefs.getString("word_guess_handedness", Handedness.RIGHT_HANDED.name)
                    ?: Handedness.RIGHT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.RIGHT_HANDED
        }
        val nonogramHandedness = try {
            Handedness.valueOf(
                prefs.getString("nonogram_handedness", Handedness.RIGHT_HANDED.name)
                    ?: Handedness.RIGHT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.RIGHT_HANDED
        }
        val sudokuHandedness = try {
            Handedness.valueOf(
                prefs.getString("sudoku_handedness", Handedness.RIGHT_HANDED.name)
                    ?: Handedness.RIGHT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.RIGHT_HANDED
        }
        val wordConnectHandedness = try {
            Handedness.valueOf(
                prefs.getString("word_connect_handedness", Handedness.RIGHT_HANDED.name)
                    ?: Handedness.RIGHT_HANDED.name
            )
        } catch (_: Exception) {
            Handedness.RIGHT_HANDED
        }
        val hideStatusBarMode = try {
            HideStatusBarMode.valueOf(
                prefs.getString("hide_status_bar_mode", HideStatusBarMode.LANDSCAPE.name)
                    ?: HideStatusBarMode.LANDSCAPE.name
            )
        } catch (_: Exception) {
            HideStatusBarMode.LANDSCAPE
        }
        _settings.value = AppSettings(
            themeMode = themeMode,
            isOledMode = if (themeMode == ThemeMode.LIGHT) false else storedOled,
            isSoundEnabled = prefs.getBoolean("sound_enabled", true),
            soundVolume = prefs.getFloat("sound_volume", 1.0f).coerceIn(0.1f, 1.0f),
            isHapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            isFlagHapticsEnabled = prefs.getBoolean("flag_haptics_enabled", true),
            hapticStrength = try {
                HapticStrength.valueOf(
                    prefs.getString("haptic_strength", HapticStrength.MEDIUM.name)
                        ?: HapticStrength.MEDIUM.name
                )
            } catch (_: Exception) {
                HapticStrength.MEDIUM
            },
            seenTutorials = seen,
            dailyWinsGames = trackedDailyGames,
            gameOrder = gameOrder,
            solitaireHandedness = solitaireHandedness,
            spiderHandedness = spiderHandedness,
            wordGuessHandedness = wordGuessHandedness,
            nonogramHandedness = nonogramHandedness,
            nonogramSwapTools = prefs.getBoolean("nonogram_swap_tools", false),
            sudokuHandedness = sudokuHandedness,
            sudokuSwapActions = prefs.getBoolean("sudoku_swap_actions", false),
            sudokuShowRemainingCounts = prefs.getBoolean("sudoku_show_remaining_counts", true),
            wordConnectHandedness = wordConnectHandedness,
            githubRepo = effectiveRepo,
            ignoredReleaseTimestamp = prefs.getString("ignored_release_timestamp", null).orEmpty(),
            ignoredReleaseTag = prefs.getString("ignored_release_tag", null).orEmpty(),
            hasSeenWelcomeTutorial = prefs.getBoolean(KEY_WELCOME_TUTORIAL_SEEN, false),
            confirmRestartInProgress = prefs.getBoolean("confirm_restart_in_progress", true),
            keepScreenOnWhilePlaying = prefs.getBoolean("keep_screen_on_while_playing", true),
            hideStatusBarMode = hideStatusBarMode,
            compactHomeCards = prefs.getBoolean("compact_home_cards", false),
            solitaireSingleTapAutoMove = prefs.getBoolean(
                "solitaire_single_tap_auto_move",
                prefs.getBoolean("single_tap_auto_move", false)
            ),
            freecellSingleTapAutoMove = prefs.getBoolean(
                "freecell_single_tap_auto_move",
                prefs.getBoolean("single_tap_auto_move", false)
            ),
            spiderSingleTapAutoMove = prefs.getBoolean(
                "spider_single_tap_auto_move",
                prefs.getBoolean("single_tap_auto_move", false)
            ),
            solitaireCardBackTheme = loadCardBackTheme(
                key = "solitaire_card_back_theme",
                fallbackKey = "card_back_theme",
                default = CardBackTheme.BLUE
            ),
            solitaireTableFelt = loadCardTableFelt("solitaire_table_felt"),
            freecellTableFelt = loadCardTableFelt("freecell_table_felt"),
            spiderCardBackTheme = loadCardBackTheme(
                key = "spider_card_back_theme",
                fallbackKey = null,
                default = CardBackTheme.PURPLE
            ),
            spiderTableFelt = loadCardTableFelt("spider_table_felt"),
            fourColorDeck = prefs.getBoolean("four_color_deck", false),
            courtCardStyle = loadCourtCardStyle("court_card_style"),
            colorblindMode = prefs.getBoolean("colorblind_mode", false),
            minesweeperDimSatisfiedNumbers = prefs.getBoolean("minesweeper_dim_satisfied_numbers", true),
            minesweeperOverFlagWarning = prefs.getBoolean("minesweeper_over_flag_warning", true),
            minesweeperHighlightNeighbors = prefs.getBoolean("minesweeper_highlight_neighbors", true),
            appLauncherIcon = try {
                AppLauncherIcon.valueOf(
                    prefs.getString("app_launcher_icon", AppLauncherIcon.MEDALLION.name)
                        ?: AppLauncherIcon.MEDALLION.name
                )
            } catch (_: Exception) {
                AppLauncherIcon.MEDALLION
            },
            timerEnabledGames = GameDestination.entries.filter { dest ->
                prefs.getBoolean(timerEnabledPrefKey(dest), true)
            }.toSet(),
            leftCounterEnabledGames = GameDestination.entries.filter { dest ->
                prefs.getBoolean(leftCounterEnabledPrefKey(dest), true)
            }.toSet(),
            minesweeperTheme = loadBoardTheme("minesweeper_board_theme"),
            sudokuTheme = loadBoardTheme("sudoku_board_theme"),
            nonogramTheme = loadBoardTheme("nonogram_board_theme"),
            wordGuessTheme = loadBoardTheme("word_guess_board_theme"),
            wordConnectTheme = loadBoardTheme("word_connect_board_theme")
        )
        SoundManager.setMasterVolume(_settings.value.soundVolume)
        HapticManager.setGlobalStrength(_settings.value.hapticStrength)
        _dailyStreaks.value = streakManagers.mapValues { (_, manager) -> manager.getStreak() }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
    }

    private fun loadBoardTheme(key: String): GameBoardTheme {
        val raw = prefs.getString(key, GameBoardTheme.DEFAULT.name) ?: GameBoardTheme.DEFAULT.name
        return try {
            GameBoardTheme.valueOf(raw)
        } catch (_: Exception) {
            GameBoardTheme.DEFAULT
        }
    }

    private fun loadCardBackTheme(
        key: String,
        fallbackKey: String?,
        default: CardBackTheme
    ): CardBackTheme {
        val raw = prefs.getString(key, null)
            ?: fallbackKey?.let { prefs.getString(it, null) }
            ?: default.name
        return try {
            CardBackTheme.valueOf(raw)
        } catch (_: Exception) {
            default
        }
    }

    private fun loadCardTableFelt(key: String): CardTableFelt {
        val raw = prefs.getString(key, CardTableFelt.DEFAULT.name) ?: CardTableFelt.DEFAULT.name
        return try {
            CardTableFelt.valueOf(raw)
        } catch (_: Exception) {
            CardTableFelt.DEFAULT
        }
    }

    private fun loadCourtCardStyle(key: String): CourtCardStyle {
        val raw = prefs.getString(key, CourtCardStyle.CLASSIC.name) ?: CourtCardStyle.CLASSIC.name
        return try {
            CourtCardStyle.valueOf(raw)
        } catch (_: Exception) {
            CourtCardStyle.CLASSIC
        }
    }

    private fun tutorialPrefKey(game: GameDestination): String =
        "tutorial_seen_${game.name.lowercase()}"

    private fun dailyWinsPrefKey(game: GameDestination): String =
        "daily_wins_include_${game.name.lowercase()}"

    private fun timerEnabledPrefKey(game: GameDestination): String =
        "timer_enabled_${game.name.lowercase()}"

    private fun leftCounterEnabledPrefKey(game: GameDestination): String =
        "left_counter_enabled_${game.name.lowercase()}"

    fun setGithubRepo(context: Context, repoInput: String): String {
        init(context)
        val normalized = normalizeGithubRepo(repoInput).orEmpty()
        prefs.edit().putString("github_repo", normalized).apply()
        _settings.update { it.copy(githubRepo = normalized) }
        return normalized
    }

    fun ignoreGitHubRelease(context: Context, publishedAt: String, tagOrVersion: String) {
        init(context)
        val cleanTimestamp = publishedAt.trim()
        val cleanTag = tagOrVersion.trim()
        prefs.edit()
            .putString("ignored_release_timestamp", cleanTimestamp)
            .putString("ignored_release_tag", cleanTag)
            .apply()
        _settings.update {
            it.copy(
                ignoredReleaseTimestamp = cleanTimestamp,
                ignoredReleaseTag = cleanTag
            )
        }
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        init(context)
        if (mode == ThemeMode.LIGHT) {
            prefs.edit()
                .putString("theme_mode", mode.name)
                .putBoolean("oled_mode", false)
                .apply()
            _settings.update { it.copy(themeMode = mode, isOledMode = false) }
        } else {
            prefs.edit().putString("theme_mode", mode.name).apply()
            _settings.update { it.copy(themeMode = mode) }
        }
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        setThemeMode(context, if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
    }

    fun setOledMode(context: Context, enabled: Boolean) {
        init(context)
        if (enabled && _settings.value.themeMode == ThemeMode.LIGHT) {
            return
        }
        prefs.edit().putBoolean("oled_mode", enabled).apply()
        _settings.update { it.copy(isOledMode = enabled) }
    }

    fun toggleOledMode(context: Context) {
        init(context)
        setOledMode(context, !_settings.value.isOledMode)
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        _settings.update { it.copy(isSoundEnabled = enabled) }
    }

    fun setSoundVolume(context: Context, volume: Float) {
        init(context)
        val clamped = volume.coerceIn(0.1f, 1.0f)
        prefs.edit().putFloat("sound_volume", clamped).apply()
        SoundManager.setMasterVolume(clamped)
        _settings.update { it.copy(soundVolume = clamped) }
    }

    fun toggleSound(context: Context) {
        init(context)
        setSoundEnabled(context, !_settings.value.isSoundEnabled)
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
        _settings.update { it.copy(isHapticsEnabled = enabled) }
    }

    fun setFlagHapticsEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("flag_haptics_enabled", enabled).apply()
        _settings.update { it.copy(isFlagHapticsEnabled = enabled) }
    }

    fun setHapticStrength(context: Context, strength: HapticStrength) {
        init(context)
        prefs.edit().putString("haptic_strength", strength.name).apply()
        HapticManager.setGlobalStrength(strength)
        _settings.update { it.copy(hapticStrength = strength) }
    }

    fun setConfirmRestartInProgress(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("confirm_restart_in_progress", enabled).apply()
        _settings.update { it.copy(confirmRestartInProgress = enabled) }
    }

    fun setKeepScreenOnWhilePlaying(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("keep_screen_on_while_playing", enabled).apply()
        _settings.update { it.copy(keepScreenOnWhilePlaying = enabled) }
    }

    fun setHideStatusBarMode(context: Context, mode: HideStatusBarMode) {
        init(context)
        prefs.edit().putString("hide_status_bar_mode", mode.name).apply()
        _settings.update { it.copy(hideStatusBarMode = mode) }
    }

    fun setCompactHomeCards(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("compact_home_cards", enabled).apply()
        _settings.update { it.copy(compactHomeCards = enabled) }
    }

    fun setAppLauncherIcon(context: Context, icon: AppLauncherIcon) {
        init(context)
        if (_settings.value.appLauncherIcon == icon &&
            prefs.getString("app_launcher_icon", null) == icon.name
        ) {
            return
        }
        prefs.edit().putString("app_launcher_icon", icon.name).apply()
        _settings.update { it.copy(appLauncherIcon = icon) }
        applyLauncherIconAlias(context, icon)
    }

    private fun applyLauncherIconAlias(context: Context, selected: AppLauncherIcon) {
        try {
            val appContext = context.applicationContext
            val pm = appContext.packageManager ?: return
            val pkg = appContext.packageName
            // Enable the newly chosen alias first before disabling the rest.
            pm.setComponentEnabledSetting(
                ComponentName(pkg, selected.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            AppLauncherIcon.entries.forEach { entry ->
                if (entry != selected) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, entry.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        } catch (_: Exception) {
            // Ignore in test environments where manifest aliases are not registered
        }
    }

    fun setGameCountsForDailyWins(context: Context, game: GameDestination, enabled: Boolean) {
        init(context)
        val current = _settings.value.dailyWinsGames
        if (!enabled && current.size <= 1 && game in current) {
            return
        }
        val updated = if (enabled) current + game else current - game
        val addedNewGame = enabled && game !in current
        prefs.edit().putBoolean(dailyWinsPrefKey(game), enabled).apply()
        _settings.update { it.copy(dailyWinsGames = updated) }
        if (addedNewGame) {
            updateCelebratedGamesOnAdd(previousGames = current, updatedGames = updated, addedGame = game)
        }
        syncDailySweepStreakIfEarned()
    }

    fun moveGameOrder(context: Context, game: GameDestination, delta: Int) {
        init(context)
        val current = normalizeGameOrder(_settings.value.gameOrder).toMutableList()
        val index = current.indexOf(game)
        if (index < 0) return
        val targetIndex = (index + delta).coerceIn(0, current.lastIndex)
        if (targetIndex == index) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        setGameOrder(context, current)
    }

    fun setGameOrder(context: Context, order: List<GameDestination>) {
        init(context)
        val normalized = normalizeGameOrder(order)
        prefs.edit().putString("game_order", normalized.joinToString(",") { it.name }).apply()
        _settings.update { it.copy(gameOrder = normalized) }
    }

    private fun normalizeGameOrder(order: List<GameDestination>): List<GameDestination> {
        val unique = order.distinct()
        val missing = GameDestination.entries.filterNot { it in unique }
        return unique + missing
    }

    fun setSolitaireHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("solitaire_handedness", handedness.name).apply()
        _settings.update { it.copy(solitaireHandedness = handedness) }
    }

    fun setSpiderHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("spider_handedness", handedness.name).apply()
        _settings.update { it.copy(spiderHandedness = handedness) }
    }

    fun setWordGuessHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("word_guess_handedness", handedness.name).apply()
        _settings.update { it.copy(wordGuessHandedness = handedness) }
    }

    fun setNonogramHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("nonogram_handedness", handedness.name).apply()
        _settings.update { it.copy(nonogramHandedness = handedness) }
    }

    fun setNonogramSwapTools(context: Context, swap: Boolean) {
        init(context)
        prefs.edit().putBoolean("nonogram_swap_tools", swap).apply()
        _settings.update { it.copy(nonogramSwapTools = swap) }
    }

    fun setSudokuHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("sudoku_handedness", handedness.name).apply()
        _settings.update { it.copy(sudokuHandedness = handedness) }
    }

    fun setSudokuSwapActions(context: Context, swap: Boolean) {
        init(context)
        prefs.edit().putBoolean("sudoku_swap_actions", swap).apply()
        _settings.update { it.copy(sudokuSwapActions = swap) }
    }

    fun setSudokuShowRemainingCounts(context: Context, show: Boolean) {
        init(context)
        prefs.edit().putBoolean("sudoku_show_remaining_counts", show).apply()
        _settings.update { it.copy(sudokuShowRemainingCounts = show) }
    }

    fun setSingleTapAutoMove(context: Context, game: GameDestination, enabled: Boolean) {
        init(context)
        when (game) {
            GameDestination.SOLITAIRE -> {
                prefs.edit().putBoolean("solitaire_single_tap_auto_move", enabled).apply()
                _settings.update { it.copy(solitaireSingleTapAutoMove = enabled) }
            }
            GameDestination.FREECELL -> {
                prefs.edit().putBoolean("freecell_single_tap_auto_move", enabled).apply()
                _settings.update { it.copy(freecellSingleTapAutoMove = enabled) }
            }
            GameDestination.SPIDER_SOLITAIRE -> {
                prefs.edit().putBoolean("spider_single_tap_auto_move", enabled).apply()
                _settings.update { it.copy(spiderSingleTapAutoMove = enabled) }
            }
            else -> Unit
        }
    }

    fun setCardBackTheme(context: Context, game: GameDestination, theme: CardBackTheme) {
        init(context)
        when (game) {
            GameDestination.SOLITAIRE -> {
                prefs.edit().putString("solitaire_card_back_theme", theme.name).apply()
                _settings.update { it.copy(solitaireCardBackTheme = theme) }
            }
            GameDestination.SPIDER_SOLITAIRE -> {
                prefs.edit().putString("spider_card_back_theme", theme.name).apply()
                _settings.update { it.copy(spiderCardBackTheme = theme) }
            }
            else -> Unit
        }
    }

    fun setTableFelt(context: Context, game: GameDestination, felt: CardTableFelt) {
        init(context)
        when (game) {
            GameDestination.SOLITAIRE -> {
                prefs.edit().putString("solitaire_table_felt", felt.name).apply()
                _settings.update { it.copy(solitaireTableFelt = felt) }
            }
            GameDestination.FREECELL -> {
                prefs.edit().putString("freecell_table_felt", felt.name).apply()
                _settings.update { it.copy(freecellTableFelt = felt) }
            }
            GameDestination.SPIDER_SOLITAIRE -> {
                prefs.edit().putString("spider_table_felt", felt.name).apply()
                _settings.update { it.copy(spiderTableFelt = felt) }
            }
            else -> Unit
        }
    }

    fun setFourColorDeck(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("four_color_deck", enabled).apply()
        _settings.update { it.copy(fourColorDeck = enabled) }
    }

    fun setCourtCardStyle(context: Context, style: CourtCardStyle) {
        init(context)
        prefs.edit().putString("court_card_style", style.name).apply()
        _settings.update { it.copy(courtCardStyle = style) }
    }

    fun setColorblindMode(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("colorblind_mode", enabled).apply()
        _settings.update { it.copy(colorblindMode = enabled) }
    }

    fun setGameBoardTheme(context: Context, game: GameDestination, theme: GameBoardTheme) {
        init(context)
        when (game) {
            GameDestination.MINESWEEPER -> {
                prefs.edit().putString("minesweeper_board_theme", theme.name).apply()
                _settings.update { it.copy(minesweeperTheme = theme) }
            }
            GameDestination.SUDOKU -> {
                prefs.edit().putString("sudoku_board_theme", theme.name).apply()
                _settings.update { it.copy(sudokuTheme = theme) }
            }
            GameDestination.NONOGRAM -> {
                prefs.edit().putString("nonogram_board_theme", theme.name).apply()
                _settings.update { it.copy(nonogramTheme = theme) }
            }
            GameDestination.WORD_GUESS -> {
                prefs.edit().putString("word_guess_board_theme", theme.name).apply()
                _settings.update { it.copy(wordGuessTheme = theme) }
            }
            GameDestination.WORD_CONNECT -> {
                prefs.edit().putString("word_connect_board_theme", theme.name).apply()
                _settings.update { it.copy(wordConnectTheme = theme) }
            }
            else -> Unit
        }
    }

    fun setWordConnectHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit().putString("word_connect_handedness", handedness.name).apply()
        _settings.update { it.copy(wordConnectHandedness = handedness) }
    }

    fun setMinesweeperDimSatisfiedNumbers(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("minesweeper_dim_satisfied_numbers", enabled).apply()
        _settings.update { it.copy(minesweeperDimSatisfiedNumbers = enabled) }
    }

    fun setMinesweeperOverFlagWarning(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("minesweeper_over_flag_warning", enabled).apply()
        _settings.update { it.copy(minesweeperOverFlagWarning = enabled) }
    }

    fun setMinesweeperHighlightNeighbors(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("minesweeper_highlight_neighbors", enabled).apply()
        _settings.update { it.copy(minesweeperHighlightNeighbors = enabled) }
    }

    fun setTimerEnabled(context: Context, game: GameDestination, enabled: Boolean) {
        init(context)
        val current = _settings.value.timerEnabledGames
        val updated = if (enabled) current + game else current - game
        prefs.edit().putBoolean(timerEnabledPrefKey(game), enabled).apply()
        _settings.update { it.copy(timerEnabledGames = updated) }
    }

    fun setLeftCounterEnabled(context: Context, game: GameDestination, enabled: Boolean) {
        init(context)
        val current = _settings.value.leftCounterEnabledGames
        val updated = if (enabled) current + game else current - game
        prefs.edit().putBoolean(leftCounterEnabledPrefKey(game), enabled).apply()
        _settings.update { it.copy(leftCounterEnabledGames = updated) }
    }

    fun getDailyStreak(game: GameDestination): DailyStreak {
        return _dailyStreaks.value[game] ?: DailyStreak()
    }

    fun getDailySweepStreak(): DailyStreak {
        return _dailySweepStreak.value
    }

    fun refreshStreak(context: Context, game: GameDestination): DailyStreak {
        init(context)
        val streak = streakManagers.getValue(game).getStreak()
        _dailyStreaks.update { current -> current + (game to streak) }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
        return streak
    }

    fun recordDailyWin(context: Context, game: GameDestination): Boolean {
        init(context)
        val res = streakManagers.getValue(game).recordWin()
        _dailyStreaks.update { current -> current + (game to res.streak) }
        syncDailySweepStreakIfEarned()
        return res.isFirstWinToday
    }

    fun resetAllDailyStreaks(context: Context) {
        init(context)
        streakManagers.values.forEach { it.resetCurrentStreak() }
        dailySweepStreakManager.resetCurrentStreak()
        prefs.edit()
            .remove(KEY_DAILY_SWEEP_CELEBRATED_DATE)
            .remove(KEY_DAILY_SWEEP_CELEBRATED_GAMES)
            .apply()
        _dailyStreaks.value = streakManagers.mapValues { (_, manager) -> manager.getStreak() }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
    }

    private fun syncDailySweepStreakIfEarned() {
        val targetGames = _settings.value.dailyWinsGames
        if (targetGames.isEmpty()) return
        val allWonToday = targetGames.all { game ->
            _dailyStreaks.value[game]?.isWinAwardedToday == true
        }
        if (allWonToday && !_dailySweepStreak.value.isWinAwardedToday) {
            val res = dailySweepStreakManager.recordWin()
            _dailySweepStreak.value = res.streak
        }
    }

    private const val KEY_DAILY_SWEEP_CELEBRATED_DATE = "daily_sweep_celebrated_date"
    private const val KEY_DAILY_SWEEP_CELEBRATED_GAMES = "daily_sweep_celebrated_games"

    private fun todayDateKey(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private fun encodeCelebratedGames(games: Set<GameDestination>): String =
        games.map { it.name }.sorted().joinToString(",")

    private fun readCelebratedGames(): Set<GameDestination>? {
        val raw = prefs.getString(KEY_DAILY_SWEEP_CELEBRATED_GAMES, null) ?: return null
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { name ->
            GameDestination.entries.firstOrNull { it.name == name }
        }.toSet()
    }

    private fun updateCelebratedGamesOnAdd(
        previousGames: Set<GameDestination>,
        updatedGames: Set<GameDestination>,
        addedGame: GameDestination
    ) {
        val today = todayDateKey()
        if (prefs.getString(KEY_DAILY_SWEEP_CELEBRATED_DATE, null) != today) return
        val existing = readCelebratedGames() ?: previousGames
        val addedAlreadyWon = _dailyStreaks.value[addedGame]?.isWinAwardedToday == true
        val allUpdatedWon = updatedGames.all { _dailyStreaks.value[it]?.isWinAwardedToday == true }
        val nextCelebrated = if (addedAlreadyWon && allUpdatedWon) {
            // Avoid immediately replaying the celebration inside Settings when adding an already-won game.
            existing + addedGame
        } else {
            // Keep existing celebrated set so winning the newly added game replays the sweep celebration,
            // while removing it again without winning won't falsely re-trigger.
            existing
        }
        prefs.edit().putString(KEY_DAILY_SWEEP_CELEBRATED_GAMES, encodeCelebratedGames(nextCelebrated)).apply()
    }

    fun consumeDailySweepCelebrationIfReady(
        context: Context,
        trackedGames: Set<GameDestination> = _settings.value.dailyWinsGames
    ): Boolean {
        init(context)
        val targetGames = trackedGames.ifEmpty { return false }
        val completedToday = targetGames.count { game ->
            _dailyStreaks.value[game]?.isWinAwardedToday == true
        }
        if (completedToday < targetGames.size) return false
        val today = todayDateKey()
        val lastCelebrated = prefs.getString(KEY_DAILY_SWEEP_CELEBRATED_DATE, null)
        if (lastCelebrated == today) {
            val celebratedGames = readCelebratedGames() ?: return false
            if (targetGames.all { it in celebratedGames }) return false
        }
        prefs.edit()
            .putString(KEY_DAILY_SWEEP_CELEBRATED_DATE, today)
            .putString(KEY_DAILY_SWEEP_CELEBRATED_GAMES, encodeCelebratedGames(targetGames))
            .apply()
        return true
    }

    private const val KEY_WELCOME_TUTORIAL_SEEN = "welcome_tutorial_seen"

    fun hasSeenWelcomeTutorial(): Boolean {
        return _settings.value.hasSeenWelcomeTutorial
    }

    fun markWelcomeTutorialSeen(context: Context) {
        init(context)
        prefs.edit().putBoolean(KEY_WELCOME_TUTORIAL_SEEN, true).apply()
        _settings.update { it.copy(hasSeenWelcomeTutorial = true) }
    }

    fun hasSeenTutorial(game: GameDestination): Boolean {
        return _settings.value.seenTutorials.contains(game)
    }

    fun markTutorialSeen(context: Context, game: GameDestination) {
        init(context)
        prefs.edit().putBoolean(tutorialPrefKey(game), true).apply()
        _settings.update { it.copy(seenTutorials = it.seenTutorials + game) }
    }

    internal fun resetForTesting() {
        initialized = false
        _settings.value = AppSettings()
        _dailyStreaks.value = emptyMap()
        _dailySweepStreak.value = DailyStreak()
    }
}
