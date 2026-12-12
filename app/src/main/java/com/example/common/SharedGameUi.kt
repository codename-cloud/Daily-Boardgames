package com.example.common

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LocalIsDarkTheme

data class ArcadeThemeColors(
    val screenBackground: Color,
    val hudBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val pillInactiveBg: Color,
    val pillInactiveText: Color,
    val pillActiveBg: Color,
    val dialogSurface: Color
)

data class DailyChallengeHudConfig(
    val isDailyMode: Boolean,
    val isCompletedToday: Boolean,
    val onToggleDailyMode: () -> Unit
)

@Composable
fun rememberArcadeThemeColors(isOledMode: Boolean): ArcadeThemeColors {
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    return ArcadeThemeColors(
        screenBackground = when {
            effectiveOled -> Color.Black
            isDark -> Color(0xFF0F172A)
            else -> Color(0xFFE2E8F0)
        },
        hudBackground = when {
            effectiveOled -> Color.Black
            isDark -> Color(0xFF1E293B)
            else -> Color(0xFFF1F5F9)
        },
        cardBackground = when {
            effectiveOled -> Color(0xFF0A0A0A)
            isDark -> Color(0xFF1E293B)
            else -> Color.White
        },
        cardBorder = when {
            effectiveOled -> Color(0xFF262626)
            isDark -> Color(0xFF334155)
            else -> Color(0xFFCBD5E1)
        },
        primaryText = if (isDark || effectiveOled) Color.White else Color(0xFF0F172A),
        secondaryText = if (effectiveOled) Color(0xFF94A3B8) else if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
        pillInactiveBg = when {
            effectiveOled -> Color(0xFF171717)
            isDark -> Color(0xFF334155)
            else -> Color(0xFFE2E8F0)
        },
        pillInactiveText = if (isDark || effectiveOled) Color(0xFFCBD5E1) else Color(0xFF334155),
        pillActiveBg = if (isDark || effectiveOled) Color(0xFF2563EB) else Color(0xFF1D4ED8),
        dialogSurface = when {
            effectiveOled -> Color(0xFF121212)
            isDark -> Color(0xFF1E293B)
            else -> Color.White
        }
    )
}

/**
 * Minesweeper-style top HUD shared by Solitaire, FreeCell, and Sudoku:
 * - Top row: Left LED counter, center Smiley reset button, right LED timer
 * - Action row: Back to menu, game title, Daily Streak badge, Sound toggle, OLED toggle, Stats
 */
@Composable
fun ArcadeGameHUD(
    title: String,
    leftCounterValue: Int,
    leftCounterTag: String,
    timerSeconds: Int,
    status: GameStatus,
    isOledMode: Boolean,
    dailyStreak: DailyStreak,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDailyStreak: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
    dailyChallenge: DailyChallengeHudConfig? = null,
    landscapeActionsContent: (@Composable RowScope.() -> Unit)? = null,
    subRowContent: (@Composable () -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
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
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // Single-row compact HUD in landscape to maximize vertical board space
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("back_to_home_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Game Selection",
                        modifier = Modifier.size(18.dp),
                        tint = colors.primaryText
                    )
                }

                Text(
                    text = title,
                    color = colors.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                DailyStreakBadge(
                    streak = dailyStreak,
                    isOledMode = isOledMode,
                    isDark = isDark,
                    onClick = onOpenDailyStreak
                )

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("game_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Game Settings",
                        modifier = Modifier.size(19.dp),
                        tint = colors.primaryText
                    )
                }

                IconButton(
                    onClick = onOpenStats,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("stats_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Game statistics",
                        modifier = Modifier.size(19.dp),
                        tint = colors.primaryText
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                DigitalCounter(
                    value = leftCounterValue,
                    testTag = leftCounterTag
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

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
            ) {
                if (dailyChallenge != null) {
                    DailyChallengeCompactPill(
                        isDailyMode = dailyChallenge.isDailyMode,
                        isCompletedToday = dailyChallenge.isCompletedToday,
                        isOledMode = isOledMode,
                        onClick = handleToggleDailyMode
                    )
                }
                if (landscapeActionsContent != null) {
                    landscapeActionsContent()
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Navigation + Quick settings bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Game Selection",
                            tint = colors.primaryText
                        )
                    }

                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DailyStreakBadge(
                        streak = dailyStreak,
                        isOledMode = isOledMode,
                        isDark = isDark,
                        onClick = onOpenDailyStreak
                    )

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Game Settings",
                            tint = colors.primaryText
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
                            tint = colors.primaryText
                        )
                    }
                }
            }

            // Signature Minesweeper LED counters + Smiley reset button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DigitalCounter(
                    value = leftCounterValue,
                    testTag = leftCounterTag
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
                Spacer(modifier = Modifier.height(4.dp))
                DailyChallengeSwitchBar(
                    isDailyMode = dailyChallenge.isDailyMode,
                    isCompletedToday = dailyChallenge.isCompletedToday,
                    isOledMode = isOledMode,
                    onToggleDailyMode = handleToggleDailyMode
                )
            }

            if (subRowContent != null) {
                Spacer(modifier = Modifier.height(4.dp))
                subRowContent()
            }
        }
    }

    if (showRestartConfirmDialog) {
        RestartConfirmationDialog(
            gameTitle = title,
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
fun DailyChallengeSwitchBar(
    isDailyMode: Boolean,
    isCompletedToday: Boolean,
    isOledMode: Boolean,
    onToggleDailyMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val dailyAccent = if (isCompletedToday) Color(0xFF16A34A) else Color(0xFFD97706)
    val statusTextColor = when {
        isDailyMode && isCompletedToday -> if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
        isDailyMode -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
        else -> colors.secondaryText
    }
    val statusLabel = when {
        isDailyMode && isCompletedToday -> "Daily Challenge • Completed"
        isDailyMode -> "Today's Daily Challenge"
        isCompletedToday -> "Free Play • Daily Done"
        else -> "Free Play Mode"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isCompletedToday) Icons.Default.Check else Icons.Default.Star,
                contentDescription = null,
                tint = if (isDailyMode || isCompletedToday) dailyAccent else colors.secondaryText,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = statusLabel,
                color = statusTextColor,
                fontSize = 11.5.sp,
                fontWeight = if (isDailyMode) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("daily_challenge_status_label")
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(colors.pillInactiveBg)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (isDailyMode) "Switch to Free Play" else "Switch to Daily Challenge",
                    onClick = onToggleDailyMode
                )
                .padding(2.dp)
                .testTag("daily_challenge_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (!isDailyMode) colors.pillActiveBg else Color.Transparent)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Free",
                    color = if (!isDailyMode) Color.White else colors.pillInactiveText,
                    fontSize = 11.sp,
                    fontWeight = if (!isDailyMode) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDailyMode) dailyAccent else Color.Transparent)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (isCompletedToday) Icons.Default.Check else Icons.Default.Star,
                    contentDescription = null,
                    tint = if (isDailyMode) Color.White else dailyAccent,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "Daily",
                    color = if (isDailyMode) Color.White else colors.pillInactiveText,
                    fontSize = 11.sp,
                    fontWeight = if (isDailyMode) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DailyChallengeCompactPill(
    isDailyMode: Boolean,
    isCompletedToday: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val dailyAccent = if (isCompletedToday) Color(0xFF16A34A) else Color(0xFFD97706)
    val bg = if (isDailyMode) dailyAccent else colors.pillInactiveBg
    val fg = if (isDailyMode) Color.White else colors.pillInactiveText
    val label = when {
        isDailyMode && isCompletedToday -> "Daily ✓"
        isDailyMode -> "Daily"
        isCompletedToday -> "Daily ✓"
        else -> "Daily"
    }

    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .then(
                if (!isDailyMode) {
                    Modifier.border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .clickable(
                role = Role.Button,
                onClickLabel = if (isDailyMode) "Switch to Free Play" else "Switch to Daily Challenge",
                onClick = onClick
            )
            .padding(horizontal = 9.dp)
            .testTag("daily_challenge_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (isCompletedToday) Icons.Default.Check else Icons.Default.Star,
            contentDescription = null,
            tint = if (isDailyMode) Color.White else dailyAccent,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun ModeSwitchConfirmationDialog(
    switchingToDaily: Boolean,
    isOledMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val targetLabel = if (switchingToDaily) "Daily Challenge" else "Free Play"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Switch to $targetLabel?",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = "Your current board progress will be lost when switching modes.",
                fontSize = 14.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("confirm_mode_switch_dialog")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_mode_switch_button")
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_mode_switch_accept_button")
            ) {
                Text("Switch", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun RestartConfirmationDialog(
    gameTitle: String,
    isOledMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = "Restart $gameTitle?",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = "Your current board progress will be lost.",
                fontSize = 14.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("confirm_restart_dialog")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_restart_button")
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_restart_accept_button")
            ) {
                Text("Restart", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ArcadePillButton(
    label: String,
    selected: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTag: String? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val bg = when {
        !enabled -> colors.pillInactiveBg.copy(alpha = 0.45f)
        selected -> accentColor ?: colors.pillActiveBg
        else -> colors.pillInactiveBg
    }
    val textColor = when {
        !enabled -> colors.pillInactiveText.copy(alpha = 0.4f)
        selected -> Color.White
        else -> colors.pillInactiveText
    }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .then(
                if (isOledMode && !selected) {
                    Modifier.border(1.dp, Color(0xFF262626), RoundedCornerShape(15.dp))
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun ArcadeVictoryDialog(
    title: String,
    subtitle: String,
    isNewBest: Boolean,
    isOledMode: Boolean,
    onPlayAgain: () -> Unit,
    onBackToHome: () -> Unit,
    onDismiss: () -> Unit,
    isDailyChallengeWin: Boolean = false,
    playAgainLabel: String = "Play Again"
) {
    val colors = rememberArcadeThemeColors(isOledMode)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Text(text = "😎", fontSize = 24.sp)
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arcade_victory_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isDailyChallengeWin) {
                    Row(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFD97706))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("victory_daily_challenge_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "DAILY CHALLENGE COMPLETED",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isNewBest) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🏆 NEW BEST TIME! 🏆",
                        color = Color(0xFF60A5FA),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBackToHome,
                    modifier = Modifier.testTag("victory_home_button")
                ) {
                    Text("Games")
                }
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.testTag("victory_play_again_button")
                ) {
                    Text(playAgainLabel)
                }
            }
        },
        dismissButton = null
    )
}
