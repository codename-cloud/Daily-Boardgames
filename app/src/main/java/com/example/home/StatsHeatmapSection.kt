package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ArcadeThemeColors
import com.example.common.DailyStreak
import com.example.common.EpochDayCalendar
import com.example.ui.theme.ColorblindSuccessDark
import com.example.ui.theme.ColorblindSuccessLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily

private data class HeatmapDayCell(
    val dateStr: String,
    val winsCount: Int,
    val isFullSweep: Boolean,
    val isFrozen: Boolean,
    val isToday: Boolean
)

@Composable
internal fun ThirtyDayActivityHeatmapCard(
    games: List<GameMenuEntry>,
    trackedGameDestinations: Set<GameDestination>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    dailySweepStreak: DailyStreak,
    colors: ArcadeThemeColors,
    isDark: Boolean
) {
    val colorblindMode = LocalColorblindMode.current
    val successColor = when {
        colorblindMode && isDark -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        isDark -> Color(0xFF22C55E)
        else -> Color(0xFF16A34A)
    }
    val freezeColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val trackedList = remember(games, trackedGameDestinations) {
        games.filter { it.destination in trackedGameDestinations }.ifEmpty { games }
    }
    val totalTracked = trackedList.size.coerceAtLeast(1)

    val dayCells = remember(trackedList, dailyStreaks, dailySweepStreak) {
        val todayEpoch = EpochDayCalendar.currentLocalEpochDay()
        (29 downTo 0).map { daysAgo ->
            val epoch = todayEpoch - daysAgo
            val dateStr = EpochDayCalendar.epochDayToDateString(epoch)
            val winsCount = trackedList.count { entry ->
                val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                dateStr in streak.recentWinDates
            }
            val isFullSweep = winsCount >= totalTracked || dateStr in dailySweepStreak.recentWinDates
            val isFrozen = dateStr in dailySweepStreak.frozenDates
            HeatmapDayCell(
                dateStr = dateStr,
                winsCount = winsCount,
                isFullSweep = isFullSweep,
                isFrozen = isFrozen,
                isToday = daysAgo == 0
            )
        }
    }

    val activeDays = remember(dayCells) { dayCells.count { it.winsCount > 0 || it.isFullSweep } }
    val sweepDays = remember(dayCells) { dayCells.count { it.isFullSweep } }
    val avgTrackedLabel = remember(dayCells) {
        val avg = dayCells.map { it.winsCount }.average()
        if (avg >= 10.0) "${avg.toInt()}/d" else String.format(java.util.Locale.US, "%.1f/d", avg)
    }

    val cardShape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.pillInactiveBg.copy(alpha = if (isDark) 0.55f else 0.45f))
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(10.dp)
            .testTag("thirty_day_heatmap_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.stats_last_30_days),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = colors.primaryText
            )
            Text(
                text = stringResource(R.string.heatmap_summary, activeDays, sweepDays, avgTrackedLabel),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = colors.secondaryText
            )
        }

        val rows = remember(dayCells) { dayCells.chunked(10) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { rowCells ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowCells.forEach { cell ->
                        val fraction = (cell.winsCount.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f)
                        val fillColor = when {
                            cell.isFullSweep -> successColor
                            cell.isFrozen -> freezeColor.copy(alpha = if (isDark) 0.65f else 0.55f)
                            cell.winsCount > 0 -> successColor.copy(
                                alpha = (0.24f + fraction * 0.56f).coerceIn(0.24f, 0.80f)
                            )
                            isDark -> Color(0xFF1E293B)
                            else -> Color(0xFFE2E8F0)
                        }
                        val description = when {
                            cell.isFullSweep -> stringResource(R.string.heatmap_cd_sweep, cell.dateStr)
                            cell.isFrozen -> stringResource(R.string.heatmap_cd_frozen, cell.dateStr)
                            cell.winsCount > 0 -> stringResource(R.string.heatmap_cd_won, cell.dateStr, cell.winsCount, totalTracked)
                            else -> stringResource(R.string.heatmap_cd_none, cell.dateStr)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(fillColor)
                                .then(
                                    if (cell.isToday) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = colors.primaryText.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics { contentDescription = description }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.stats_heatmap_less),
                fontSize = 10.sp,
                color = colors.secondaryText,
                modifier = Modifier.padding(end = 4.dp)
            )
            listOf(
                if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                successColor.copy(alpha = 0.35f),
                successColor.copy(alpha = 0.68f),
                successColor
            ).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.5.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(swatch)
                )
            }
            Text(
                text = stringResource(R.string.stats_heatmap_more),
                fontSize = 10.sp,
                color = colors.secondaryText,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}
