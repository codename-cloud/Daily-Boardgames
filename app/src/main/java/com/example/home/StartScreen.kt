package com.example.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.DailyStreak
import com.example.common.DailyStreakBadge
import com.example.common.DailyStreakDialog
import com.example.common.GitHubUpdateDialog
import com.example.common.GitHubUpdateManager
import com.example.common.HapticManager
import com.example.common.SettingsDialog
import com.example.common.SoundManager
import com.example.common.WelcomeTutorialDialog
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

enum class GameDestination {
    MINESWEEPER,
    SOLITAIRE,
    FREECELL,
    SPIDER_SOLITAIRE,
    SUDOKU,
    WORD_GUESS,
    WORD_CONNECT,
    NONOGRAM
}

data class GameOverviewStats(
    val played: Int = 0,
    val won: Int = 0,
    val bestTimeSeconds: Int? = null,
    val bestStreak: Int = 0,
    val isSolvedOnlyStyle: Boolean = false
) {
    val winRatePercent: Int
        get() = if (played > 0) (won * 100) / played else 0
}

data class GameMenuEntry(
    val destination: GameDestination,
    val title: String,
    val wins: Int,
    val dailyStreak: DailyStreak,
    val isInProgress: Boolean,
    val accentColor: Color,
    val testTag: String,
    val statsSummary: GameOverviewStats = GameOverviewStats()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartScreen(
    games: List<GameMenuEntry>,
    onSelectGame: (GameDestination) -> Unit,
    modifier: Modifier = Modifier,
    isSplashVisible: Boolean = false,
    onBackupRestored: () -> Unit = {}
) {
    val context = LocalContext.current
    val settings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    val dailyStreaks by AppSettingsStore.dailyStreaks.collectAsStateWithLifecycle()
    val dailySweepStreak by AppSettingsStore.dailySweepStreak.collectAsStateWithLifecycle()
    val updateState by GitHubUpdateManager.uiState.collectAsStateWithLifecycle()
    val colors = rememberArcadeThemeColors(settings.isOledMode)
    val isDark = LocalIsDarkTheme.current

    var selectedStreakEntry by remember { mutableStateOf<GameMenuEntry?>(null) }
    var showDailySweepStreakDialog by remember { mutableStateOf(false) }
    var showAllStatsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showDailySweepCelebration by remember { mutableStateOf(false) }
    var showWelcomeTutorial by rememberSaveable { mutableStateOf(false) }
    var isOtherGamesExpanded by rememberSaveable { mutableStateOf(false) }
    val hapticManager = remember { HapticManager(context) }
    val soundManager = remember { SoundManager() }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { soundManager.release() }
    }

    LaunchedEffect(isSplashVisible) {
        if (!isSplashVisible && !AppSettingsStore.hasSeenWelcomeTutorial()) {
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
                        text = "Daily Boardgames",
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
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = "Open GitHub Update",
                                        onClick = { showUpdateDialog = true }
                                    )
                                    .testTag("home_update_available_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF16A34A))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = "Update available",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Update",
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
                                imageVector = Icons.Default.BarChart,
                                contentDescription = "All Game Statistics",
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
                                contentDescription = "App Settings",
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
                    // Daily Wins summary strip across top
                    item(span = { GridItemSpan(columns) }) {
                        val allCompleted = totalTrackedGames > 0 && completedTodayCount >= totalTrackedGames
                        val counterBg = when {
                            allCompleted -> Color(0xFF16A34A).copy(alpha = if (isDark) 0.18f else 0.12f)
                            else -> colors.pillInactiveBg
                        }
                        val counterBorder = when {
                            allCompleted -> Color(0xFF16A34A).copy(alpha = if (isDark) 0.5f else 0.35f)
                            else -> colors.cardBorder
                        }
                        val counterTextColor = when {
                            allCompleted -> if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                            completedTodayCount > 0 -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
                            else -> colors.primaryText
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.cardBackground)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daily Wins",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )

                                val counterPulseScale by animateFloatAsState(
                                    targetValue = if (showDailySweepCelebration) 1.14f else 1f,
                                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                                    label = "daily_wins_counter_pulse"
                                )

                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = counterPulseScale
                                            scaleY = counterPulseScale
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(counterBg)
                                        .border(1.dp, counterBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$completedTodayCount / $totalTrackedGames",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = counterTextColor,
                                        modifier = Modifier.testTag("home_today_counter")
                                    )
                                }
                            }

                            val hasSweepStreak = dailySweepStreak.currentStreak > 0
                            val streakBg = if (hasSweepStreak) {
                                Color(0xFFEA580C).copy(alpha = if (isDark) 0.16f else 0.12f)
                            } else {
                                colors.pillInactiveBg
                            }
                            val streakBorder = if (hasSweepStreak) {
                                Color(0xFFEA580C).copy(alpha = if (isDark) 0.45f else 0.35f)
                            } else {
                                colors.cardBorder
                            }
                            val streakIconTint = if (hasSweepStreak) {
                                Color(0xFFF97316)
                            } else {
                                colors.secondaryText
                            }
                            val streakTextColor = if (hasSweepStreak) {
                                if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                            } else {
                                colors.secondaryText
                            }

                            val sweepBg = if (allCompleted) {
                                Color(0xFF16A34A).copy(alpha = if (isDark) 0.16f else 0.12f)
                            } else {
                                colors.pillInactiveBg
                            }
                            val sweepBorder = if (allCompleted) {
                                Color(0xFF16A34A).copy(alpha = if (isDark) 0.45f else 0.35f)
                            } else {
                                colors.cardBorder
                            }
                            val sweepIconTint = if (allCompleted) {
                                if (isDark) Color(0xFF22C55E) else Color(0xFF15803D)
                            } else {
                                colors.secondaryText
                            }
                            val sweepTextColor = if (allCompleted) {
                                if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                            } else {
                                colors.secondaryText
                            }

                            val pillSpacing = if (forcedCompactCards) 8.dp else 6.dp
                            val pillHorizontalPadding = if (forcedCompactCards) 10.dp else 8.dp
                            val nextHorizontalPadding = if (forcedCompactCards) 11.dp else 9.dp
                            val pillTextSize = if (forcedCompactCards) 11.5.sp else 11.sp
                            val pillIconSize = if (forcedCompactCards) 14.dp else 13.dp

                            val streakPill: @Composable () -> Unit = {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = "View Daily Sweep Streak: ${dailySweepStreak.currentStreak} days",
                                            onClick = { showDailySweepStreakDialog = true }
                                        )
                                        .testTag("home_daily_sweep_streak_pill"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(streakBg)
                                            .border(1.dp, streakBorder, RoundedCornerShape(14.dp))
                                            .padding(horizontal = pillHorizontalPadding, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = streakIconTint,
                                            modifier = Modifier.size(pillIconSize)
                                        )
                                        Text(
                                            text = "${dailySweepStreak.currentStreak}d Streak",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = pillTextSize,
                                            color = streakTextColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            val sweepPill: @Composable () -> Unit = {
                                Box(
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(sweepBg)
                                            .border(1.dp, sweepBorder, RoundedCornerShape(14.dp))
                                            .padding(horizontal = pillHorizontalPadding, vertical = 6.dp)
                                            .testTag("home_daily_sweep_status_pill"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = sweepIconTint,
                                            modifier = Modifier.size(pillIconSize)
                                        )
                                        Text(
                                            text = "Daily Sweep!",
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = pillTextSize,
                                            color = sweepTextColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            val nextPill: @Composable (Modifier) -> Unit = { boxModifier ->
                                if (nextDailyGame != null) {
                                    val shortcutLabel = if (nextDailyGame.isInProgress) {
                                        "Resume: ${nextDailyGame.title}"
                                    } else {
                                        "Next: ${nextDailyGame.title}"
                                    }
                                    Box(
                                        modifier = boxModifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(
                                                role = Role.Button,
                                                onClickLabel = shortcutLabel,
                                                onClick = { onSelectGame(nextDailyGame.destination) }
                                            )
                                            .testTag("home_play_next_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 36.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(nextDailyGame.accentColor)
                                                .padding(horizontal = nextHorizontalPadding, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(pillIconSize + 1.dp)
                                            )
                                            Text(
                                                text = shortcutLabel,
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = pillTextSize,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (forcedCompactCards) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(pillSpacing, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    streakPill()
                                    sweepPill()
                                    nextPill(Modifier)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(pillSpacing, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    streakPill()
                                    sweepPill()
                                    nextPill(Modifier.weight(1f, fill = false))
                                }
                            }
                        }
                    }

                    items(trackedGames, key = { it.destination.name }) { entry ->
                        val liveStreak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                        if (isCompactCards) {
                            CompactGameRowCard(
                                entry = entry.copy(dailyStreak = liveStreak),
                                isOledMode = settings.isOledMode,
                                isDark = isDark,
                                onClick = { onSelectGame(entry.destination) },
                                onStreakClick = {
                                    selectedStreakEntry = entry.copy(dailyStreak = liveStreak)
                                },
                                modifier = Modifier.animateItem()
                            )
                        } else {
                            GameSelectionCard(
                                entry = entry.copy(dailyStreak = liveStreak),
                                isOledMode = settings.isOledMode,
                                isDark = isDark,
                                onClick = { onSelectGame(entry.destination) },
                                onStreakClick = {
                                    selectedStreakEntry = entry.copy(dailyStreak = liveStreak)
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    if (otherGames.isNotEmpty()) {
                        item(
                            key = "other_games_folder_header",
                            span = { GridItemSpan(columns) }
                        ) {
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (isOtherGamesExpanded) 180f else 0f,
                                animationSpec = tween(durationMillis = 200),
                                label = "other_games_chevron_rotation"
                            )
                            val folderShape = RoundedCornerShape(10.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(folderShape)
                                    .background(colors.cardBackground)
                                    .border(1.dp, colors.cardBorder, folderShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = if (isOtherGamesExpanded) {
                                            "Collapse Other Games"
                                        } else {
                                            "Expand Other Games"
                                        },
                                        onClick = { isOtherGamesExpanded = !isOtherGamesExpanded }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("other_games_folder_header"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isOtherGamesExpanded) {
                                            Icons.Default.FolderOpen
                                        } else {
                                            Icons.Default.Folder
                                        },
                                        contentDescription = null,
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Other Games",
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = colors.primaryText
                                        )
                                        Text(
                                            text = "Not counted toward Daily Sweep",
                                            fontSize = 11.sp,
                                            color = colors.secondaryText
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(colors.pillInactiveBg)
                                            .border(1.dp, colors.cardBorder, RoundedCornerShape(7.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${otherGames.size}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = colors.primaryText,
                                            modifier = Modifier.testTag("other_games_count")
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isOtherGamesExpanded) "Collapse" else "Expand",
                                        tint = colors.secondaryText,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer { rotationZ = chevronRotation }
                                    )
                                }
                            }
                        }

                        if (isOtherGamesExpanded) {
                            items(otherGames, key = { it.destination.name }) { entry ->
                                val liveStreak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                                if (isCompactCards) {
                                    CompactGameRowCard(
                                        entry = entry.copy(dailyStreak = liveStreak),
                                        isOledMode = settings.isOledMode,
                                        isDark = isDark,
                                        onClick = { onSelectGame(entry.destination) },
                                        onStreakClick = {
                                            selectedStreakEntry = entry.copy(dailyStreak = liveStreak)
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                } else {
                                    GameSelectionCard(
                                        entry = entry.copy(dailyStreak = liveStreak),
                                        isOledMode = settings.isOledMode,
                                        isDark = isDark,
                                        onClick = { onSelectGame(entry.destination) },
                                        onStreakClick = {
                                            selectedStreakEntry = entry.copy(dailyStreak = liveStreak)
                                        },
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

    if (showDailySweepStreakDialog) {
        DailyStreakDialog(
            streak = dailySweepStreak,
            isOledMode = settings.isOledMode,
            gameLabel = "Daily Sweep",
            isDailySweep = true,
            onDismiss = { showDailySweepStreakDialog = false }
        )
    }

    if (showAllStatsDialog) {
        AllGamesStatsDialog(
            games = orderedGames,
            dailyStreaks = dailyStreaks,
            dailySweepStreak = dailySweepStreak,
            isOledMode = settings.isOledMode,
            onSelectGame = { dest ->
                showAllStatsDialog = false
                onSelectGame(dest)
            },
            onDismiss = { showAllStatsDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            title = "App Settings",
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
            showKeepScreenOnOption = true,
            keepScreenOnWhilePlaying = settings.keepScreenOnWhilePlaying,
            onToggleKeepScreenOn = { AppSettingsStore.setKeepScreenOnWhilePlaying(context, it) },
            showHideStatusBarOption = true,
            hideStatusBarMode = settings.hideStatusBarMode,
            onSelectHideStatusBarMode = { AppSettingsStore.setHideStatusBarMode(context, it) },
            showCompactHomeCardsOption = true,
            compactHomeCards = settings.compactHomeCards,
            onToggleCompactHomeCards = { AppSettingsStore.setCompactHomeCards(context, it) },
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
            tutorialButtonLabel = "Welcome Tutorial",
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

@Composable
private fun GameSelectionCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val borderWidth = if (isCompletedToday) 1.75.dp else 1.dp
    val borderColor = if (isCompletedToday) {
        if (isDark || isOledMode) {
            Color(0xFF4ADE80).copy(alpha = 0.72f)
        } else {
            Color(0xFF16A34A).copy(alpha = 0.72f)
        }
    } else {
        colors.cardBorder
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(entry.testTag)
            .clip(shape)
            .background(colors.cardBackground)
            .then(
                if (isCompletedToday) {
                    Modifier.background(
                        Color(0xFF22C55E).copy(alpha = if (isDark || isOledMode) 0.07f else 0.055f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Play ${entry.title}",
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            GameTileArtwork(
                entry = entry,
                modifier = Modifier.fillMaxSize()
            )

            if (entry.isInProgress) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF16A34A))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Resume",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = entry.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            DailyStreakBadge(
                streak = entry.dailyStreak,
                isOledMode = isOledMode,
                isDark = isDark,
                onClick = onStreakClick,
                dimWhenUncompleted = true,
                modifier = Modifier.testTag("${entry.testTag}_streak_badge")
            )
        }
    }
}

@Composable
private fun CompactGameRowCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val borderWidth = if (isCompletedToday) 1.75.dp else 1.dp
    val borderColor = if (isCompletedToday) {
        if (isDark || isOledMode) {
            Color(0xFF4ADE80).copy(alpha = 0.72f)
        } else {
            Color(0xFF16A34A).copy(alpha = 0.72f)
        }
    } else {
        colors.cardBorder
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(entry.testTag)
            .clip(shape)
            .background(colors.cardBackground)
            .then(
                if (isCompletedToday) {
                    Modifier.background(
                        Color(0xFF22C55E).copy(alpha = if (isDark || isOledMode) 0.07f else 0.055f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Play ${entry.title}",
                onClick = onClick
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GameTileArtwork(
            entry = entry,
            modifier = Modifier
                .width(96.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.isInProgress) {
                Text(
                    text = "Resume",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                    maxLines = 1
                )
            }
        }

        DailyStreakBadge(
            streak = entry.dailyStreak,
            isOledMode = isOledMode,
            isDark = isDark,
            onClick = onStreakClick,
            dimWhenUncompleted = true,
            modifier = Modifier.testTag("${entry.testTag}_streak_badge")
        )
    }
}
