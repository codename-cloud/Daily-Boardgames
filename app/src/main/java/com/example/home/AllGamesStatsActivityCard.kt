package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ArcadeThemeColors
import com.example.common.DailyStreak
import com.example.common.EpochDayCalendar
import com.example.common.formatTimeUntilMidnight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily
import com.example.common.AppIcons

private data class CalendarDayInfo(
    val dateKey: String,
    val dayLetter: String,
    val isToday: Boolean
)

@Composable
internal fun SevenDayActivityCard(
    games: List<GameMenuEntry>,
    trackedGameDestinations: Set<GameDestination>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    dailySweepStreak: DailyStreak,
    colors: ArcadeThemeColors,
    isDark: Boolean
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val todayEpochDay = remember(nowMillis) { EpochDayCalendar.currentLocalEpochDay() }
    val days = remember(todayEpochDay) {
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
                text = stringResource(R.string.stats_past_7_days),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.primaryText
            )
            Text(
                text = stringResource(R.string.stats_sweeps_ratio, sweepCount),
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
        val resetLabel = remember(nowMillis) { formatTimeUntilMidnight(nowMillis) }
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
                text = stringResource(R.string.stats_sweep_short),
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
                                imageVector = AppIcons.AcUnit,
                                contentDescription = stringResource(R.string.stats_streak_freeze_used),
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                        } else if (colorblindMode && swept) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.stats_daily_sweep_completed),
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
                    text = stringResource(R.string.home_other_games),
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
