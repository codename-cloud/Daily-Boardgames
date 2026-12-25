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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.common.DailyStreak
import com.example.common.formatGameTime
import com.example.common.formatTimeUntilMidnight
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.EpochDayCalendar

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
    val overallWinRatePercent = if (totalPlayed > 0) (totalWins * 100) / totalPlayed else 0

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
                                    onClickLabel = "Play ${entry.title}",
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
                                            contentDescription = "Won today",
                                            tint = checkTint,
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open ${entry.title}",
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
private fun LifetimeStatsHeroBanner(
    totalWins: Int,
    totalPlayed: Int,
    winRatePercent: Int,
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
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("all_stats_hero_banner"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeroStatSegment(
            value = totalWins.toString(),
            label = "Total Wins",
            valueColor = colors.primaryText,
            labelColor = colors.secondaryText,
            emphasize = true,
            modifier = Modifier.weight(1.1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(colors.cardBorder)
        )
        HeroStatSegment(
            value = totalPlayed.toString(),
            label = "Played",
            valueColor = colors.primaryText,
            labelColor = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(colors.cardBorder)
        )
        HeroStatSegment(
            value = if (totalPlayed > 0) "$winRatePercent%" else "—",
            label = "Win Rate",
            valueColor = if (totalPlayed > 0) MaterialTheme.colorScheme.primary else colors.secondaryText,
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
    modifier: Modifier = Modifier,
    emphasize: Boolean = false
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (emphasize) 18.sp else 16.sp,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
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

private data class CalendarDayInfo(
    val dateKey: String,
    val dayLetter: String,
    val isToday: Boolean
)

@Composable
private fun SevenDayActivityCard(
    games: List<GameMenuEntry>,
    trackedGameDestinations: Set<GameDestination>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    dailySweepStreak: DailyStreak,
    colors: com.example.common.ArcadeThemeColors,
    isDark: Boolean
) {
    val days = remember {
        val todayEpochDay = EpochDayCalendar.currentLocalEpochDay()
        List(7) { idx ->
            val epochDay = todayEpochDay - (6L - idx)
            CalendarDayInfo(
                dateKey = EpochDayCalendar.epochDayToDateString(epochDay),
                dayLetter = EpochDayCalendar.dayOfWeekLetter(epochDay),
                isToday = idx == 6
            )
        }
    }

    val sweepCount = days.count { day -> day.dateKey in dailySweepStreak.recentWinDates }
    val cardShape = RoundedCornerShape(10.dp)
    val emptyCellColor = if (isDark) Color(0xFF1F2937) else Color(0xFFE2E8F0)
    val sweepGold = Color(0xFFF59E0B)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.pillInactiveBg.copy(alpha = if (isDark) 0.55f else 0.45f))
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("seven_day_streak_calendar"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Past 7 Days",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.primaryText
            )
            Text(
                text = "$sweepCount/7 sweeps",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (sweepCount > 0) {
                    if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                } else {
                    colors.secondaryText
                }
            )
        }
        val resetLabel = remember { formatTimeUntilMidnight() }
        Text(
            text = resetLabel,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = colors.secondaryText,
            modifier = Modifier.testTag("all_games_reset_countdown")
        )

        // Weekday headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                days.forEach { day ->
                    Text(
                        text = day.dayLetter,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (day.isToday) MaterialTheme.colorScheme.primary else colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(14.dp)
                    )
                }
            }
        }

        // Daily Sweep row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sweep",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primaryText,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val colorblindMode = LocalColorblindMode.current
                days.forEach { day ->
                    val swept = day.dateKey in dailySweepStreak.recentWinDates
                    val frozen = !swept && day.dateKey in dailySweepStreak.frozenDates
                    val someWon = games.any { entry ->
                        val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                        day.dateKey in streak.recentWinDates
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    swept -> sweepGold
                                    frozen -> Color(0xFF38BDF8)
                                    someWon -> sweepGold.copy(alpha = if (isDark) 0.30f else 0.28f)
                                    else -> emptyCellColor
                                }
                            )
                            .then(
                                if (day.isToday && !swept) {
                                    Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        RoundedCornerShape(4.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (frozen) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = "Streak Freeze used",
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                        } else if (colorblindMode && swept) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Daily Sweep completed",
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Per-game rows (tracked Daily Sweep games first, then optional Other Games divider)
        val sweepGames = games.filter { it.destination in trackedGameDestinations }.ifEmpty { games }
        val otherGames = games.filter { it.destination !in trackedGameDestinations }
            .takeIf { sweepGames.size < games.size }
            .orEmpty()

        sweepGames.forEach { entry ->
            HeatmapGameRow(
                entry = entry,
                days = days,
                dailyStreaks = dailyStreaks,
                emptyCellColor = emptyCellColor,
                labelColor = colors.secondaryText
            )
        }

        if (otherGames.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp, bottom = 1.dp)
                    .testTag("all_stats_heatmap_other_divider"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(
                    color = colors.cardBorder,
                    thickness = 1.dp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Other Games",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.secondaryText,
                    maxLines = 1
                )
                HorizontalDivider(
                    color = colors.cardBorder,
                    thickness = 1.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            otherGames.forEach { entry ->
                HeatmapGameRow(
                    entry = entry,
                    days = days,
                    dailyStreaks = dailyStreaks,
                    emptyCellColor = emptyCellColor,
                    labelColor = colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun HeatmapGameRow(
    entry: GameMenuEntry,
    days: List<CalendarDayInfo>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    emptyCellColor: Color,
    labelColor: Color
) {
    val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.title,
            fontSize = 10.5.sp,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            days.forEach { day ->
                val won = day.dateKey in streak.recentWinDates
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (won) entry.accentColor else emptyCellColor
                        )
                )
            }
        }
    }
}

private fun formatCompactSeconds(seconds: Int?): String {
    if (seconds == null || seconds < 0) return "—"
    return formatGameTime(seconds)
}
