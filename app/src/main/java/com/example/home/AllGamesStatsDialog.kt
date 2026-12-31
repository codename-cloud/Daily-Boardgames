package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.DailyStreak
import com.example.common.formatGameTime
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.EpochDayCalendar
import com.example.common.AppIcons

@Composable
fun AllGamesStatsDialog(
    games: List<GameMenuEntry>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    dailySweepStreak: DailyStreak,
    isOledMode: Boolean,
    trackedGameDestinations: Set<GameDestination> = games.map { it.destination }.toSet(),
    onSelectGame: (GameDestination) -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current

    val totalWins = games.sumOf { it.statsSummary.won }
    val totalPlayed = games.sumOf { it.statsSummary.played }
    val winRateGames = games.filterNot { it.statsSummary.isSolvedOnlyStyle }
    val winRateWins = winRateGames.sumOf { it.statsSummary.won }
    val winRatePlayed = winRateGames.sumOf { it.statsSummary.played }
    val hasWinRate = winRatePlayed > 0
    val overallWinRatePercent = if (hasWinRate) (winRateWins * 100) / winRatePlayed else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.stats_all_title),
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
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("all_games_stats_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact lifetime stats hero banner
                LifetimeStatsHeroBanner(
                    totalWins = totalWins,
                    totalPlayed = totalPlayed,
                    winRatePercent = overallWinRatePercent,
                    hasWinRate = hasWinRate,
                    bestSweepStreak = dailySweepStreak.longestStreak,
                    colors = colors,
                    isDark = isDark
                )

                // Compact 7-day activity calendar
                SevenDayActivityCard(
                    games = games,
                    trackedGameDestinations = trackedGameDestinations,
                    dailyStreaks = dailyStreaks,
                    dailySweepStreak = dailySweepStreak,
                    colors = colors,
                    isDark = isDark
                )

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
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.cd_play_game, entry.title),
                                    onClick = { onSelectGame(entry.destination) }
                                )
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

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (streak.isWinAwardedToday) {
                                        val checkTint = when {
                                            LocalColorblindMode.current && isDark -> com.example.ui.theme.ColorblindSuccessDark
                                            LocalColorblindMode.current -> com.example.ui.theme.ColorblindSuccessLight
                                            else -> Color(0xFF22C55E)
                                        }
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = stringResource(R.string.stats_won_today),
                                            tint = checkTint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = if (streak.currentStreak > 0) Color(0xFFF97316) else colors.secondaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.stats_days_short, streak.currentStreak),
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_open_game, entry.title),
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (stats.isSolvedOnlyStyle) {
                                    StatCell(
                                        label = stringResource(R.string.stats_solved),
                                        value = stats.won.toString(),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = stringResource(R.string.stats_best_time),
                                        value = formatCompactSeconds(stats.bestTimeSeconds),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = stringResource(R.string.stats_best_daily),
                                        value = stringResource(R.string.stats_days_short, streak.longestStreak),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                } else {
                                    StatCell(
                                        label = stringResource(R.string.stats_won_played),
                                        value = "${stats.won}/${stats.played}",
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = stringResource(R.string.stats_win_pct),
                                        value = "${stats.winRatePercent}%",
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = stringResource(R.string.stats_best_time),
                                        value = formatCompactSeconds(stats.bestTimeSeconds),
                                        primaryColor = colors.primaryText,
                                        secondaryColor = colors.secondaryText
                                    )
                                    StatCell(
                                        label = stringResource(R.string.stats_streak),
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
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun LifetimeStatsHeroBanner(
    totalWins: Int,
    totalPlayed: Int,
    winRatePercent: Int,
    hasWinRate: Boolean,
    bestSweepStreak: Int,
    colors: com.example.common.ArcadeThemeColors,
    isDark: Boolean
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.pillInactiveBg.copy(alpha = if (isDark) 0.85f else 0.9f))
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("all_stats_hero_banner"),
        verticalAlignment = Alignment.Top
    ) {
        HeroStatSegment(
            value = totalWins.toString(),
            label = stringResource(R.string.stats_hero_total_wins),
            valueColor = colors.primaryText,
            labelColor = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .width(1.dp)
                .height(34.dp)
                .background(colors.cardBorder)
        )
        HeroStatSegment(
            value = totalPlayed.toString(),
            label = stringResource(R.string.stats_hero_total_played),
            valueColor = colors.primaryText,
            labelColor = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .width(1.dp)
                .height(34.dp)
                .background(colors.cardBorder)
        )
        HeroStatSegment(
            value = if (hasWinRate) "$winRatePercent%" else "—",
            label = stringResource(R.string.stats_hero_win_rate),
            valueColor = if (hasWinRate) MaterialTheme.colorScheme.primary else colors.secondaryText,
            labelColor = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .width(1.dp)
                .height(34.dp)
                .background(colors.cardBorder)
        )
        HeroStatSegment(
            value = stringResource(R.string.stats_days_short, bestSweepStreak),
            label = stringResource(R.string.stats_hero_best_sweep),
            valueColor = if (bestSweepStreak > 0) {
                if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
            } else {
                colors.secondaryText
            },
            labelColor = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HeroStatSegment(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            lineHeight = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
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
    return formatGameTime(seconds)
}
