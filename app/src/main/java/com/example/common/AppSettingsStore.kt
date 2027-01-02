package com.example.common

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import com.example.BuildConfig
import com.example.cards.CardBackTheme
import com.example.cards.CardTableFelt
import com.example.cards.CourtCardStyle
import com.example.home.GameDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
        synchronized(this) {
            if (!::prefs.isInitialized) return
            reloadFromPrefsLocked()
        }
    }

    private fun reloadFromPrefsLocked() {
        val themeMode = loadEnum("theme_mode", ThemeMode.SYSTEM)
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
        val effectiveRepo = storedRepo.ifEmpty { defaultRepo }
        val storedOled = prefs.getBoolean("oled_mode", false)
        val solitaireHandedness = loadEnum("solitaire_handedness", Handedness.LEFT_HANDED)
        val spiderHandedness = loadEnum("spider_handedness", Handedness.RIGHT_HANDED)
        val wordGuessHandedness = loadEnum("word_guess_handedness", Handedness.RIGHT_HANDED)
        val nonogramHandedness = loadEnum("nonogram_handedness", Handedness.RIGHT_HANDED)
        val sudokuHandedness = loadEnum("sudoku_handedness", Handedness.RIGHT_HANDED)
        val wordConnectHandedness = loadEnum("word_connect_handedness", Handedness.RIGHT_HANDED)
        val hideStatusBarMode = loadEnum("hide_status_bar_mode", HideStatusBarMode.LANDSCAPE)
        _settings.value = AppSettings(
            themeMode = themeMode,
            isOledMode = if (themeMode == ThemeMode.LIGHT) false else storedOled,
            isSoundEnabled = prefs.getBoolean("sound_enabled", true),
            soundVolume = prefs.getFloat("sound_volume", 1.0f).coerceIn(0.1f, 1.0f),
            isHapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            isFlagHapticsEnabled = prefs.getBoolean("flag_haptics_enabled", true),
            hapticStrength = loadEnum("haptic_strength", HapticStrength.MEDIUM),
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
            showHomeTileArtwork = prefs.getBoolean("show_home_tile_artwork", true),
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
            solitaireCardBackTheme = loadEnum(
                key = "solitaire_card_back_theme",
                default = CardBackTheme.BLUE,
                fallbackKey = "card_back_theme"
            ),
            solitaireTableFelt = loadEnum("solitaire_table_felt", CardTableFelt.DEFAULT),
            freecellTableFelt = loadEnum("freecell_table_felt", CardTableFelt.DEFAULT),
            spiderCardBackTheme = loadEnum("spider_card_back_theme", CardBackTheme.PURPLE),
            spiderTableFelt = loadEnum("spider_table_felt", CardTableFelt.DEFAULT),
            fourColorDeck = prefs.getBoolean("four_color_deck", false),
            courtCardStyle = loadEnum("court_card_style", CourtCardStyle.CLASSIC),
            colorblindMode = prefs.getBoolean("colorblind_mode", false),
            minesweeperDimSatisfiedNumbers = prefs.getBoolean("minesweeper_dim_satisfied_numbers", true),
            minesweeperOverFlagWarning = prefs.getBoolean("minesweeper_over_flag_warning", true),
            minesweeperHighlightNeighbors = prefs.getBoolean("minesweeper_highlight_neighbors", true),
            appLauncherIcon = loadEnum("app_launcher_icon", AppLauncherIcon.MEDALLION),
            timerEnabledGames = GameDestination.entries.filter { dest ->
                prefs.getBoolean(timerEnabledPrefKey(dest), true)
            }.toSet(),
            leftCounterEnabledGames = GameDestination.entries.filter { dest ->
                prefs.getBoolean(leftCounterEnabledPrefKey(dest), true)
            }.toSet(),
            minesweeperTheme = loadEnum("minesweeper_board_theme", GameBoardTheme.DEFAULT),
            sudokuTheme = loadEnum("sudoku_board_theme", GameBoardTheme.DEFAULT),
            nonogramTheme = loadEnum("nonogram_board_theme", GameBoardTheme.DEFAULT),
            wordGuessTheme = loadEnum("word_guess_board_theme", GameBoardTheme.DEFAULT),
            wordConnectTheme = loadEnum("word_connect_board_theme", GameBoardTheme.DEFAULT),
            preferDailyChallengeDeals = prefs.getBoolean("prefer_daily_challenge_deals", true),
            reduceMotion = prefs.getBoolean("reduce_motion", false)
        )
        SoundManager.setMasterVolume(_settings.value.soundVolume)
        HapticManager.setGlobalStrength(_settings.value.hapticStrength)
        _dailyStreaks.value = streakManagers.mapValues { (_, manager) -> manager.getStreak() }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
    }

    private inline fun <reified T : Enum<T>> loadEnum(
        key: String,
        default: T,
        fallbackKey: String? = null
    ): T {
        val raw = prefs.getString(key, null)
            ?: fallbackKey?.let { prefs.getString(it, null) }
            ?: return default
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            default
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
        prefs.edit().putString("theme_mode", mode.name).apply()
        if (mode == ThemeMode.LIGHT) {
            _settings.update { it.copy(themeMode = mode, isOledMode = false) }
        } else {
            val savedOled = prefs.getBoolean("oled_mode", false)
            _settings.update { it.copy(themeMode = mode, isOledMode = savedOled) }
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

    fun setPreferDailyChallengeDeals(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("prefer_daily_challenge_deals", enabled).apply()
        _settings.update { it.copy(preferDailyChallengeDeals = enabled) }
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

    fun setShowHomeTileArtwork(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("show_home_tile_artwork", enabled).apply()
        _settings.update { it.copy(showHomeTileArtwork = enabled) }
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
        syncLauncherIconAlias(context, icon)
        AppShortcutHelper.updateDynamicShortcuts(context)
    }

    internal fun syncLauncherIconAlias(
        context: Context,
        selected: AppLauncherIcon = _settings.value.appLauncherIcon
    ) {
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
        notifyWidgetsSafely(context)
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
        notifyWidgetsSafely(context)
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

    fun setReduceMotion(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean("reduce_motion", enabled).apply()
        _settings.update { it.copy(reduceMotion = enabled) }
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

    fun applyStylePreset(context: Context, preset: AppStylePreset) {
        init(context)
        val isMinimal = preset == AppStylePreset.MINIMAL
        val enabledGames = if (isMinimal) emptySet() else GameDestination.entries.toSet()
        val showArtwork = !isMinimal
        val courtStyle = if (isMinimal) CourtCardStyle.MINIMAL else CourtCardStyle.CLASSIC
        val themeMode = ThemeMode.SYSTEM
        val isOled = isMinimal
        val editor = prefs.edit()
            .putString("theme_mode", themeMode.name)
            .putBoolean("oled_mode", isOled)
            .putBoolean("show_home_tile_artwork", showArtwork)
            .putString("court_card_style", courtStyle.name)
        GameDestination.entries.forEach { game ->
            editor.putBoolean(timerEnabledPrefKey(game), !isMinimal)
            editor.putBoolean(leftCounterEnabledPrefKey(game), !isMinimal)
        }
        editor.apply()
        _settings.update {
            it.copy(
                themeMode = themeMode,
                isOledMode = isOled,
                timerEnabledGames = enabledGames,
                leftCounterEnabledGames = enabledGames,
                showHomeTileArtwork = showArtwork,
                courtCardStyle = courtStyle
            )
        }
    }

    fun setAllGamesHandedness(context: Context, handedness: Handedness) {
        init(context)
        prefs.edit()
            .putString("solitaire_handedness", handedness.name)
            .putString("spider_handedness", handedness.name)
            .putString("word_guess_handedness", handedness.name)
            .putString("nonogram_handedness", handedness.name)
            .putString("sudoku_handedness", handedness.name)
            .putString("word_connect_handedness", handedness.name)
            .apply()
        _settings.update {
            it.copy(
                solitaireHandedness = handedness,
                spiderHandedness = handedness,
                wordGuessHandedness = handedness,
                nonogramHandedness = handedness,
                sudokuHandedness = handedness,
                wordConnectHandedness = handedness
            )
        }
    }

    fun getDailyStreak(game: GameDestination): DailyStreak {
        return _dailyStreaks.value[game] ?: DailyStreak()
    }

    fun getDailySweepStreak(): DailyStreak {
        return _dailySweepStreak.value
    }

    fun refreshAllStreaks(context: Context) {
        init(context)
        _dailyStreaks.value = streakManagers.mapValues { (_, manager) -> manager.getStreak() }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
        notifyWidgetsSafely(context)
    }

    fun refreshStreak(context: Context, game: GameDestination): DailyStreak {
        init(context)
        val streak = streakManagers.getValue(game).getStreak()
        _dailyStreaks.update { current -> current + (game to streak) }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
        notifyWidgetsSafely(context)
        return streak
    }

    fun recordDailyWin(context: Context, game: GameDestination): Boolean {
        init(context)
        val res = streakManagers.getValue(game).recordWin()
        _dailyStreaks.value = streakManagers.mapValues { (dest, manager) ->
            if (dest == game) res.streak else manager.getStreak()
        }
        _dailySweepStreak.value = dailySweepStreakManager.getStreak()
        syncDailySweepStreakIfEarned()
        notifyWidgetsSafely(context)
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
        notifyWidgetsSafely(context)
    }

    private fun notifyWidgetsSafely(context: Context) {
        val appContext = context.applicationContext ?: return
        widgetUpdateScope.launch {
            try {
                com.example.widget.DailySweepWidgetProvider.updateAllWidgets(appContext)
            } catch (_: Exception) {
                // Ignored in environments where AppWidgetService is unavailable
            }
        }
    }

    private fun isWonToday(streak: DailyStreak?, today: String): Boolean =
        streak?.isWinAwardedToday == true && streak.lastWinDate == today

    private fun syncDailySweepStreakIfEarned() {
        val targetGames = _settings.value.dailyWinsGames
        if (targetGames.isEmpty()) return
        val today = todayDateKey()
        val allWonToday = targetGames.all { game ->
            isWonToday(_dailyStreaks.value[game], today)
        }
        if (allWonToday && !isWonToday(_dailySweepStreak.value, today)) {
            val res = dailySweepStreakManager.recordWin()
            _dailySweepStreak.value = res.streak
        }
    }

    private const val KEY_DAILY_SWEEP_CELEBRATED_DATE = "daily_sweep_celebrated_date"
    private const val KEY_DAILY_SWEEP_CELEBRATED_GAMES = "daily_sweep_celebrated_games"

    private fun todayDateKey(): String =
        EpochDayCalendar.epochDayToDateString(EpochDayCalendar.currentLocalEpochDay())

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
        val addedAlreadyWon = isWonToday(_dailyStreaks.value[addedGame], today)
        val allUpdatedWon = updatedGames.all { isWonToday(_dailyStreaks.value[it], today) }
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
        val today = todayDateKey()
        val completedToday = targetGames.count { game ->
            isWonToday(_dailyStreaks.value[game], today)
        }
        if (completedToday < targetGames.size) return false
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
