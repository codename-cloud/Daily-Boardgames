package com.example.minesweeper.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.common.AppSettingsStore
import com.example.common.DailyChallengeCompactPill
import com.example.common.DailyChallengeHudConfig
import com.example.common.DailyChallengeSwitchBar
import com.example.common.DailyStreak
import com.example.common.DailyStreakBadge
import com.example.common.DigitalCounter
import com.example.common.GameStatus
import com.example.common.ModeSwitchConfirmationDialog
import com.example.common.RestartConfirmationDialog
import com.example.common.SmileyButton
import com.example.minesweeper.model.Difficulty
import com.example.minesweeper.model.DifficultyType
import com.example.minesweeper.model.InteractionMode
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun GameHUD(
    status: GameStatus,
    remainingMines: Int,
    timerSeconds: Int,
    currentDifficulty: Difficulty,
    interactionMode: InteractionMode,
    isSoundEnabled: Boolean,
    isOledMode: Boolean = false,
    dailyStreak: DailyStreak = DailyStreak(),
    dailyChallenge: DailyChallengeHudConfig? = null,
    onResetClick: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onToggleExpertOrientation: () -> Unit,
    onToggleInteractionMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleOledMode: () -> Unit = {},
    onOpenDailyStreak: () -> Unit = {},
    onOpenHapticSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onBackToHome: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    var showRestartConfirmDialog by remember { mutableStateOf(false) }
    var showModeSwitchConfirmDialog by remember { mutableStateOf(false) }
    val handleResetAction: () -> Unit = {
        if (status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
            showRestartConfirmDialog = true
        } else {
            onResetClick()
        }
    }
    val handleToggleDailyMode: () -> Unit = {
        if (dailyChallenge != null) {
            if (status == GameStatus.RUNNING && appSettings.confirmRestartInProgress) {
                showModeSwitchConfirmDialog = true
            } else {
                dailyChallenge.onToggleDailyMode()
            }
        }
    }
    val hudBackground = when {
        effectiveOled -> Color.Black
        isDark -> Color(0xFF1E293B)
        else -> Color(0xFFF1F5F9)
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // Compact single-row HUD in landscape mode to maximize vertical space for the board
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(hudBackground)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Back button, Mode switch, Daily Streak badge, and quick settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBackToHome != null) {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier.size(34.dp).testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Game Selection",
                            modifier = Modifier.size(18.dp),
                            tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                        )
                    }
                }
                ModeToggleButton(
                    currentMode = interactionMode,
                    isOledMode = isOledMode,
                    onToggle = onToggleInteractionMode
                )

                DailyStreakBadge(
                    streak = dailyStreak,
                    isOledMode = isOledMode,
                    isDark = isDark,
                    onClick = onOpenDailyStreak
                )

                IconButton(
                    onClick = onOpenHapticSettings,
                    modifier = Modifier.size(36.dp).testTag("haptic_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Game Settings",
                        modifier = Modifier.size(20.dp),
                        tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                    )
                }
                IconButton(
                    onClick = onOpenStats,
                    modifier = Modifier.size(36.dp).testTag("stats_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Game statistics",
                        modifier = Modifier.size(20.dp),
                        tint = if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
                    )
                }
            }

            // Center: Mines, Smiley, Timer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DigitalCounter(
                    value = remainingMines,
                    testTag = "counter_mines"
                )
                SmileyButton(
                    status = status,
                    onClick = handleResetAction
                )
                DigitalCounter(
                    value = timerSeconds,
                    testTag = "counter_timer"
                )
            }

            // Right: Daily Challenge toggle + Current difficulty indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dailyChallenge != null) {
                    DailyChallengeCompactPill(
                        isDailyMode = dailyChallenge.isDailyMode,
                        isCompletedToday = dailyChallenge.isCompletedToday,
                        isOledMode = isOledMode,
                        onClick = handleToggleDailyMode
                    )
                }
                Text(
                    text = currentDifficulty.name,
                    color = if (isDark || isOledMode) Color(0xFF94A3B8) else Color(0xFF475569),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    } else {
        // Portrait Layout: Top nav + status bar, LED counters + Smiley, and Difficulty + Mode strip
        val primaryText = if (isDark || isOledMode) Color.White else Color(0xFF0F172A)
        val secondaryText = if (isOledMode) Color(0xFF94A3B8) else if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back, Title, Daily Streak, Settings, Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onBackToHome != null) {
                        IconButton(
                            onClick = onBackToHome,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("back_to_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Game Selection",
                                tint = primaryText
                            )
                        }
                    }

                    Text(
                        text = "Minesweeper",
                        color = primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = if (onBackToHome == null) 4.dp else 0.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DailyStreakBadge(
                        streak = dailyStreak,
                        isOledMode = isOledMode,
                        isDark = isDark,
                        onClick = onOpenDailyStreak
                    )

                    IconButton(
                        onClick = onOpenHapticSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("haptic_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            tint = primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Game statistics",
                            tint = primaryText
                        )
                    }
                }
            }

            // Middle Row: Digital Mines Counter, Smiley Reset, Digital Timer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DigitalCounter(
                    value = remainingMines,
                    testTag = "counter_mines"
                )

                SmileyButton(
                    status = status,
                    onClick = handleResetAction
                )

                DigitalCounter(
                    value = timerSeconds,
                    testTag = "counter_timer"
                )
            }

            if (dailyChallenge != null) {
                Box(modifier = Modifier.padding(top = 4.dp)) {
                    DailyChallengeSwitchBar(
                        isDailyMode = dailyChallenge.isDailyMode,
                        isCompletedToday = dailyChallenge.isCompletedToday,
                        isOledMode = isOledMode,
                        onToggleDailyMode = handleToggleDailyMode
                    )
                }
            }

            // Sub Row: Active Difficulty & Dig/Flag Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentDifficulty.name} · ${currentDifficulty.cols}×${currentDifficulty.rows}",
                    color = secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("minesweeper_difficulty_label")
                )

                ModeToggleButton(
                    currentMode = interactionMode,
                    isOledMode = isOledMode,
                    onToggle = onToggleInteractionMode
                )
            }
        }
    }

    if (showRestartConfirmDialog) {
        RestartConfirmationDialog(
            gameTitle = "Minesweeper",
            isOledMode = isOledMode,
            onConfirm = {
                showRestartConfirmDialog = false
                onResetClick()
            },
            onDismiss = { showRestartConfirmDialog = false }
        )
    }

    if (showModeSwitchConfirmDialog && dailyChallenge != null) {
        ModeSwitchConfirmationDialog(
            switchingToDaily = !dailyChallenge.isDailyMode,
            isOledMode = isOledMode,
            onConfirm = {
                showModeSwitchConfirmDialog = false
                dailyChallenge.onToggleDailyMode()
            },
            onDismiss = { showModeSwitchConfirmDialog = false }
        )
    }
}

@Composable
private fun DifficultyPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    val activeBg = if (isDark) Color(0xFF2563EB) else Color(0xFF1D4ED8)
    val inactiveBg = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val activeText = Color.White
    val inactiveText = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)

    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .testTag(testTag)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) activeBg else inactiveBg)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (selected) activeText else inactiveText,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ModeToggleButton(
    currentMode: InteractionMode,
    isOledMode: Boolean = false,
    onToggle: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val useDarkPalette = isDark || isOledMode
    val isDig = currentMode == InteractionMode.DIG

    Row(
        modifier = Modifier
            .testTag("mode_toggle_button")
            .clip(RoundedCornerShape(20.dp))
            .background(
                when {
                    isOledMode -> Color(0xFF0A0A0A)
                    isDark -> Color(0xFF0F172A)
                    else -> Color(0xFFE2E8F0)
                }
            )
            .border(1.dp, if (useDarkPalette) Color(0xFF334155) else Color(0xFFCBD5E1), RoundedCornerShape(20.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = "Toggle Dig or Flag mode",
                onClick = onToggle
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDig) Color(0xFF2563EB) else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⛏️ DIG",
                color = if (isDig) Color.White else (if (useDarkPalette) Color(0xFF94A3B8) else Color(0xFF64748B)),
                fontSize = 12.sp,
                fontWeight = if (isDig) FontWeight.Bold else FontWeight.Normal
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (!isDig) Color(0xFFDC2626) else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MinesweeperFlagIcon(
                    color = if (!isDig) Color.White else Color(0xFFEF4444),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "FLAG",
                    color = if (!isDig) Color.White else (if (useDarkPalette) Color(0xFF94A3B8) else Color(0xFF64748B)),
                    fontSize = 12.sp,
                    fontWeight = if (!isDig) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
