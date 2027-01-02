package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.common.AppSettingsStore
import com.example.common.DailyStreakDialog
import com.example.common.GitHubUpdateDialog
import com.example.common.GitHubUpdateManager
import com.example.common.HapticManager
import com.example.common.HomeDialogTarget
import com.example.common.SettingsDialog
import com.example.common.SoundManager
import com.example.common.WelcomeTutorialDialog
import com.example.common.rememberArcadeStatusColors
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.AppIcons

@Composable
fun StartScreen(
    games: List<GameMenuEntry>,
    onSelectGame: (GameDestination) -> Unit,
    modifier: Modifier = Modifier,
    isSplashVisible: Boolean = false,
    pendingHomeDialog: HomeDialogTarget? = null,
    onConsumeHomeDialog: () -> Unit = {},
    onBackupRestored: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val dailyStreaks by AppSettingsStore.dailyStreaks.collectAsStateWithLifecycle()
    val dailySweepStreak by AppSettingsStore.dailySweepStreak.collectAsStateWithLifecycle()
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()
    val colors = rememberArcadeThemeColors(settings.isOledMode)
    val statusColors = rememberArcadeStatusColors(settings.isOledMode)
    val isDark = LocalIsDarkTheme.current

    var selectedStreakEntry by remember { mutableStateOf<GameMenuEntry?>(null) }
    var quickActionsEntry by remember { mutableStateOf<GameMenuEntry?>(null) }
    var showDailySweepStreakDialog by remember { mutableStateOf(false) }
    var showDailyWinsDialog by remember { mutableStateOf(false) }
    var showAllStatsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showDailySweepCelebration by remember { mutableStateOf(false) }
    var showWelcomeTutorial by rememberSaveable { mutableStateOf(false) }
    var launchedWithHomeDialog by rememberSaveable { mutableStateOf(false) }
    var isOtherGamesExpanded by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val hapticManager = remember(context) { HapticManager(context.applicationContext) }
    val soundManager = remember { SoundManager() }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AppSettingsStore.refreshAllStreaks(context.applicationContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundManager.release()
        }
    }

    LaunchedEffect(pendingHomeDialog) {
        when (pendingHomeDialog) {
            HomeDialogTarget.DAILY_WINS -> {
                launchedWithHomeDialog = true
                showWelcomeTutorial = false
                showDailyWinsDialog = true
                onConsumeHomeDialog()
            }
            HomeDialogTarget.ALL_STATS -> {
                launchedWithHomeDialog = true
                showWelcomeTutorial = false
                showAllStatsDialog = true
                onConsumeHomeDialog()
            }
            null -> Unit
        }
    }

    LaunchedEffect(isSplashVisible, pendingHomeDialog) {
        if (!isSplashVisible &&
            pendingHomeDialog == null &&
            !launchedWithHomeDialog &&
            !AppSettingsStore.hasSeenWelcomeTutorial()
        ) {
            showWelcomeTutorial = true
        }
    }

    LaunchedEffect(Unit) {
        GitHubUpdateManager.clearCachedUpdatesIfIdle(context)
    }

    LaunchedEffect(settings.githubRepo) {
        if (settings.githubRepo.isNotBlank()) {
            GitHubUpdateManager.autoCheckIfNeeded(settings.githubRepo, context)
        }
    }

    val orderedGames = remember(games, settings.gameOrder) {
        val orderRank = settings.gameOrder.withIndex().associate { (index, dest) -> dest to index }
        games.sortedBy { orderRank[it.destination] ?: Int.MAX_VALUE }
    }

    val trackedGames = remember(orderedGames, settings.dailyWinsGames) {
        orderedGames.filter { it.destination in settings.dailyWinsGames }
            .ifEmpty { orderedGames }
    }
    val otherGames = remember(orderedGames, trackedGames) {
        val trackedSet = trackedGames.map { it.destination }.toSet()
        orderedGames.filterNot { it.destination in trackedSet }
    }
    val pausedOtherGamesCount = remember(otherGames) {
        otherGames.count { it.isInProgress }
    }
    val completedTodayCount = trackedGames.count { entry ->
        (dailyStreaks[entry.destination] ?: entry.dailyStreak).isWinAwardedToday
    }
    val totalTrackedGames = trackedGames.size
    val nextDailyGame = remember(trackedGames, dailyStreaks) {
        trackedGames.firstOrNull { entry ->
            !(dailyStreaks[entry.destination] ?: entry.dailyStreak).isWinAwardedToday
        }
    }

    LaunchedEffect(completedTodayCount, totalTrackedGames, settings.dailyWinsGames) {
        if (totalTrackedGames > 0 &&
            completedTodayCount >= totalTrackedGames &&
            AppSettingsStore.consumeDailySweepCelebrationIfReady(context)
        ) {
            showDailySweepCelebration = true
            if (settings.isSoundEnabled) {
                soundManager.playVictory(coroutineScope)
            }
            if (settings.isHapticsEnabled) {
                hapticManager.performFlagHaptic()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.screenBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.screenBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Simplified Top Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val availableUpdate = updateState.availableUpdate
                            if (availableUpdate != null) {
                                val openUpdateLabel = stringResource(R.string.cd_open_github_update)
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = openUpdateLabel,
                                            onClick = { showUpdateDialog = true }
                                        )
                                        .testTag("home_update_available_badge"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(statusColors.successSolid)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.SystemUpdate,
                                            contentDescription = stringResource(R.string.cd_update_available),
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.home_update_badge),
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { showAllStatsDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_stats_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.BarChart,
                                    contentDescription = stringResource(R.string.cd_all_game_statistics),
                                    tint = colors.primaryText
                                )
                            }

                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.home_app_settings),
                                    tint = colors.primaryText
                                )
                            }
                        }
                    }
                }

                // Adaptive Grid of Games
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val fontScale = LocalDensity.current.fontScale
                    val forcedCompactCards = fontScale >= com.example.common.COMPACT_CARDS_FONT_SCALE_THRESHOLD
                    val isCompactCards = forcedCompactCards || settings.compactHomeCards
                    val columns = when {
                        forcedCompactCards -> if (maxWidth >= 900.dp) 2 else 1
                        isCompactCards -> if (maxWidth >= 640.dp) 2 else 1
                        maxWidth >= 1050.dp -> 6
                        maxWidth >= 580.dp -> 3
                        else -> 2
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxSize()
                            .testTag("start_screen_game_grid"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(span = { GridItemSpan(columns) }) {
                            DailySweepHeaderRow(
                                dailySweepStreak = dailySweepStreak,
                                completedTodayCount = completedTodayCount,
                                totalTrackedGames = totalTrackedGames,
                                nextDailyGame = nextDailyGame,
                                showDailySweepCelebration = showDailySweepCelebration,
                                forcedCompactCards = forcedCompactCards,
                                isDark = isDark,
                                colors = colors,
                                onStreakClick = { showDailySweepStreakDialog = true },
                                onSweepStatusClick = { showDailyWinsDialog = true },
                                onPlayNextGame = onSelectGame
                            )
                        }

                        items(trackedGames, key = { it.destination.name }) { entry ->
                            val liveStreak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                            val liveEntry = entry.copy(dailyStreak = liveStreak)
                            if (isCompactCards) {
                                CompactGameRowCard(
                                    entry = liveEntry,
                                    isOledMode = settings.isOledMode,
                                    isDark = isDark,
                                    onClick = { onSelectGame(entry.destination) },
                                    onStreakClick = { selectedStreakEntry = liveEntry },
                                    onLongClick = { quickActionsEntry = liveEntry },
                                    showArtwork = settings.showHomeTileArtwork,
                                    modifier = Modifier.animateItem()
                                )
                            } else {
                                GameSelectionCard(
                                    entry = liveEntry,
                                    isOledMode = settings.isOledMode,
                                    isDark = isDark,
                                    onClick = { onSelectGame(entry.destination) },
                                    onStreakClick = { selectedStreakEntry = liveEntry },
                                    onLongClick = { quickActionsEntry = liveEntry },
                                    showArtwork = settings.showHomeTileArtwork,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        if (otherGames.isNotEmpty()) {
                            item(
                                key = "other_games_folder_header",
                                span = { GridItemSpan(columns) }
                            ) {
                                OtherGamesFolderHeader(
                                    otherGamesCount = otherGames.size,
                                    isExpanded = isOtherGamesExpanded,
                                    colors = colors,
                                    pausedOtherGamesCount = pausedOtherGamesCount,
                                    onClick = { isOtherGamesExpanded = !isOtherGamesExpanded },
                                    modifier = Modifier.animateItem()
                                )
                            }

                            if (isOtherGamesExpanded) {
                                items(otherGames, key = { it.destination.name }) { entry ->
                                    val liveStreak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                                    val liveEntry = entry.copy(dailyStreak = liveStreak)
                                    if (isCompactCards) {
                                        CompactGameRowCard(
                                            entry = liveEntry,
                                            isOledMode = settings.isOledMode,
                                            isDark = isDark,
                                            onClick = { onSelectGame(entry.destination) },
                                            onStreakClick = { selectedStreakEntry = liveEntry },
                                            onLongClick = { quickActionsEntry = liveEntry },
                                            showArtwork = settings.showHomeTileArtwork,
                                            modifier = Modifier.animateItem()
                                        )
                                    } else {
                                        GameSelectionCard(
                                            entry = liveEntry,
                                            isOledMode = settings.isOledMode,
                                            isDark = isDark,
                                            onClick = { onSelectGame(entry.destination) },
                                            onStreakClick = { selectedStreakEntry = liveEntry },
                                            onLongClick = { quickActionsEntry = liveEntry },
                                            showArtwork = settings.showHomeTileArtwork,
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        DailySweepCelebrationOverlay(
            visible = showDailySweepCelebration,
            completedCount = completedTodayCount,
            totalCount = totalTrackedGames,
            isOledMode = settings.isOledMode,
            isDark = isDark,
            onFinished = { showDailySweepCelebration = false }
        )
    }

    selectedStreakEntry?.let { entry ->
        DailyStreakDialog(
            streak = entry.dailyStreak,
            isOledMode = settings.isOledMode,
            gameLabel = entry.title,
            onDismiss = { selectedStreakEntry = null }
        )
    }

    quickActionsEntry?.let { entry ->
        val isTracked = entry.destination in settings.dailyWinsGames
        val canRemove = isTracked && settings.dailyWinsGames.size > 1
        val currentIndex = orderedGames.indexOfFirst { it.destination == entry.destination }
        HomeCardQuickActionsSheet(
            entry = entry,
            isTrackedInDailySweep = isTracked,
            canRemoveFromDailySweep = canRemove,
            canMoveToTop = currentIndex > 0,
            isOledMode = settings.isOledMode,
            onPlay = { onSelectGame(entry.destination) },
            onViewStreak = { selectedStreakEntry = entry },
            onToggleDailySweep = { enabled ->
                AppSettingsStore.setGameCountsForDailyWins(context, entry.destination, enabled)
            },
            onMoveToTop = {
                val reordered = listOf(entry.destination) +
                    orderedGames.map { it.destination }.filterNot { it == entry.destination }
                AppSettingsStore.setGameOrder(context, reordered)
            },
            onDismiss = { quickActionsEntry = null }
        )
    }

    if (showDailySweepStreakDialog) {
        DailyStreakDialog(
            streak = dailySweepStreak,
            isOledMode = settings.isOledMode,
            gameLabel = stringResource(R.string.daily_sweep_streak_label),
            isDailySweep = true,
            onDismiss = { showDailySweepStreakDialog = false }
        )
    }

    if (showDailyWinsDialog) {
        DailyWinsDialog(
            trackedGames = trackedGames,
            dailyStreaks = dailyStreaks,
            isOledMode = settings.isOledMode,
            sweepStreakCount = dailySweepStreak.currentStreak,
            onSelectGame = { dest ->
                showDailyWinsDialog = false
                onSelectGame(dest)
            },
            onDismiss = { showDailyWinsDialog = false }
        )
    }

    if (showAllStatsDialog) {
        AllGamesStatsDialog(
            games = orderedGames,
            dailyStreaks = dailyStreaks,
            dailySweepStreak = dailySweepStreak,
            isOledMode = settings.isOledMode,
            trackedGameDestinations = trackedGames.map { it.destination }.toSet(),
            onSelectGame = { dest ->
                showAllStatsDialog = false
                onSelectGame(dest)
            },
            onDismiss = { showAllStatsDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            title = stringResource(R.string.home_app_settings),
            isHapticsEnabled = settings.isHapticsEnabled,
            isFlagHapticsEnabled = settings.isFlagHapticsEnabled,
            isOledMode = settings.isOledMode,
            isSoundEnabled = settings.isSoundEnabled,
            onToggleSound = { AppSettingsStore.setSoundEnabled(context, it) },
            soundVolume = settings.soundVolume,
            onChangeSoundVolume = { AppSettingsStore.setSoundVolume(context, it) },
            hapticStrength = settings.hapticStrength,
            onSelectHapticStrength = { AppSettingsStore.setHapticStrength(context, it) },
            showBackupRestoreOption = true,
            onBackupRestored = onBackupRestored,
            onToggleMasterHaptics = { AppSettingsStore.setHapticsEnabled(context, it) },
            onToggleFlagHaptics = { AppSettingsStore.setFlagHapticsEnabled(context, it) },
            onToggleOledMode = { AppSettingsStore.setOledMode(context, it) },
            showThemeSection = true,
            themeMode = settings.themeMode,
            onSelectThemeMode = { AppSettingsStore.setThemeMode(context, it) },
            showSoundAndHapticsSection = true,
            showFlagHapticsSection = false,
            showConfirmRestartOption = true,
            confirmRestartInProgress = settings.confirmRestartInProgress,
            onToggleConfirmRestart = { AppSettingsStore.setConfirmRestartInProgress(context, it) },
            showPreferDailyChallengeOption = true,
            preferDailyChallengeDeals = settings.preferDailyChallengeDeals,
            onTogglePreferDailyChallenge = { AppSettingsStore.setPreferDailyChallengeDeals(context, it) },
            showKeepScreenOnOption = true,
            keepScreenOnWhilePlaying = settings.keepScreenOnWhilePlaying,
            onToggleKeepScreenOn = { AppSettingsStore.setKeepScreenOnWhilePlaying(context, it) },
            showHideStatusBarOption = true,
            hideStatusBarMode = settings.hideStatusBarMode,
            onSelectHideStatusBarMode = { AppSettingsStore.setHideStatusBarMode(context, it) },
            showCompactHomeCardsOption = true,
            compactHomeCards = settings.compactHomeCards,
            onToggleCompactHomeCards = { AppSettingsStore.setCompactHomeCards(context, it) },
            showHomeTileArtworkOption = true,
            showHomeTileArtwork = settings.showHomeTileArtwork,
            onToggleShowHomeTileArtwork = { AppSettingsStore.setShowHomeTileArtwork(context, it) },
            showStylePresetOption = true,
            selectedStylePreset = settings.detectedStylePreset,
            onSelectStylePreset = { AppSettingsStore.applyStylePreset(context, it) },
            colorblindMode = settings.colorblindMode,
            onToggleColorblindMode = { AppSettingsStore.setColorblindMode(context, it) },
            showReduceMotionOption = true,
            reduceMotion = settings.reduceMotion,
            onToggleReduceMotion = { AppSettingsStore.setReduceMotion(context, it) },
            showDefaultHandednessOption = true,
            preferredHandedness = settings.preferredHandedness,
            onSelectDefaultHandedness = { AppSettingsStore.setAllGamesHandedness(context, it) },
            useCategorizedAppLanding = true,
            showAppIconSelector = true,
            selectedAppIcon = settings.appLauncherIcon,
            onSelectAppIcon = { AppSettingsStore.setAppLauncherIcon(context, it) },
            showAppUpdatesOption = true,
            showDailyWinsSelector = true,
            dailyWinsGames = settings.dailyWinsGames,
            onToggleDailyWinsGame = { game, enabled ->
                AppSettingsStore.setGameCountsForDailyWins(context, game, enabled)
            },
            gameOrder = settings.gameOrder,
            onMoveGameOrder = { game, delta ->
                AppSettingsStore.moveGameOrder(context, game, delta)
            },
            showResetStreaksOption = true,
            onResetAllDailyStreaks = {
                AppSettingsStore.resetAllDailyStreaks(context)
            },
            onOpenTutorial = {
                showSettingsDialog = false
                showWelcomeTutorial = true
            },
            tutorialButtonLabel = stringResource(R.string.home_welcome_tutorial),
            onOpenAppUpdates = {
                showSettingsDialog = false
                showUpdateDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showWelcomeTutorial) {
        WelcomeTutorialDialog(
            isOledMode = settings.isOledMode,
            trackedGames = settings.dailyWinsGames,
            gameOrder = settings.gameOrder,
            onToggleTrackedGame = { game, enabled ->
                AppSettingsStore.setGameCountsForDailyWins(context, game, enabled)
            },
            selectedStylePreset = settings.detectedStylePreset,
            onSelectStylePreset = { preset ->
                AppSettingsStore.applyStylePreset(context, preset)
            },
            selectedHandedness = settings.preferredHandedness,
            onSelectHandedness = { handedness ->
                AppSettingsStore.setAllGamesHandedness(context, handedness)
            },
            onDismiss = {
                AppSettingsStore.markWelcomeTutorialSeen(context)
                showWelcomeTutorial = false
            }
        )
    }

    if (showUpdateDialog) {
        GitHubUpdateDialog(
            isOledMode = settings.isOledMode,
            onDismiss = { showUpdateDialog = false }
        )
    }
}
