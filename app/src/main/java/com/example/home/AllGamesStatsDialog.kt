package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.DailyStreak
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily

@Composable
fun AllGamesStatsDialog(
    games: List<GameMenuEntry>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    dailySweepStreak: DailyStreak,
    dailyChallengeCompletedToday: Set<GameDestination> = emptySet(),
    dailyChallengeTotalWins: Map<GameDestination, Int> = emptyMap(),
    isOledMode: Boolean,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current

    val totalWins = games.sumOf { it.statsSummary.won }
    val totalPlayed = games.sumOf { it.statsSummary.played }
    val wonTodayCount = games.count { (dailyStreaks[it.destination] ?: it.dailyStreak).isWinAwardedToday }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "All Statistics",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.primaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("all_games_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Overall summary cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryMetricCard(
                        label = "Total Wins",
                        value = totalWins.toString(),
                        subLabel = "$totalPlayed played",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        label = "Won Today",
                        value = "$wonTodayCount/${games.size}",
                        subLabel = "active games",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        label = "Daily Sweep",
                        value = "${dailySweepStreak.currentStreak}d",
                        subLabel = "Best ${dailySweepStreak.longestStreak}d",
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Per-game rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    games.forEach { entry ->
                        val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                        val stats = entry.statsSummary
                        val cardShape = RoundedCornerShape(10.dp)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(colors.pillInactiveBg.copy(alpha = if (isDark) 0.55f else 0.45f))
                                .border(1.dp, colors.cardBorder, cardShape)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("all_stats_row_${entry.destination.name.lowercase()}"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(entry.accentColor)
                                    )
                                    Text(
                                        text = entry.title,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val dailyCount = dailyChallengeTotalWins[entry.destination] ?: 0
                                val isDailyToday = entry.destination in dailyChallengeCompletedToday
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (dailyCount > 0 || isDailyToday) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = if (isDailyToday) "Daily Challenge completed today" else "Daily Challenges won",
                                                tint = if (isDailyToday) Color(0xFFF59E0B) else colors.secondaryText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "$dailyCount",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = if (isDailyToday) {
                                                    if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                                                } else {
                                                    colors.secondaryText
                                                }
                                            )
                                        }
                                    }
                                    if (streak.isWinAwardedToday) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Won today",
                                            tint = Color(0xFF22C55E),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = if (streak.currentStreak > 0) Color(0xFFF97316) else colors.secondaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${streak.currentStreak}d",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = if (streak.currentStreak > 0) {
                                                if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                                            } else {
                                                colors.secondaryText
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (stats.isSolvedOnlyStyle) {
                                    StatCell(
                                        label = "Solved",
                                        value = stats.won.toString(),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = "Best Time",
                                        value = formatCompactSeconds(stats.bestTimeSeconds),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = "Best Daily",
                                        value = "${streak.longestStreak}d",
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                } else {
                                    StatCell(
                                        label = "Won / Played",
                                        value = "${stats.won}/${stats.played}",
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = "Win %",
                                        value = "${stats.winRatePercent}%",
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = "Best Time",
                                        value = formatCompactSeconds(stats.bestTimeSeconds),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = "Streak",
                                        value = stats.bestStreak.toString(),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_all_stats_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    subLabel: String,
    colors: com.example.common.ArcadeThemeColors,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.pillInactiveBg)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = colors.primaryText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subLabel,
            fontSize = 9.5.sp,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    primaryColor: Color,
    secondaryColor: Color
) {
    Column {
        Text(
            text = label,
            fontSize = 10.sp,
            color = secondaryColor,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = primaryColor,
            maxLines = 1
        )
    }
}

private fun formatCompactSeconds(seconds: Int?): String {
    if (seconds == null || seconds < 0) return "—"
    if (seconds < 60) return "${seconds}s"
    val mins = seconds / 60
    val rem = seconds % 60
    return if (mins < 60) {
        "${mins}m ${rem.toString().padStart(2, '0')}s"
    } else {
        val hrs = mins / 60
        val remMins = mins % 60
        "${hrs}h ${remMins}m"
    }
}
