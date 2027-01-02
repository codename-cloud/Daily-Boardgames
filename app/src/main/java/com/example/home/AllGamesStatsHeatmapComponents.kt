package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.ArcadeStatusColors
import com.example.common.ArcadeThemeColors
import com.example.common.DailyStreak
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

internal val HeatmapColumnTouchWidth = 19.dp
internal val HeatmapRowTouchHeight = 24.dp

internal data class CalendarDayInfo(
    val dateKey: String,
    val epochDay: Long,
    val dayLetter: String,
    val dayNumber: String,
    val isToday: Boolean
)

@Composable
internal fun RangeToggleChip(
    label: String,
    selected: Boolean,
    colors: ArcadeThemeColors,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.secondaryText,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectedDayDetailCard(
    dateKey: String,
    swept: Boolean,
    frozen: Boolean,
    wonGames: List<GameMenuEntry>,
    totalTracked: Int,
    colors: ArcadeThemeColors,
    statusColors: ArcadeStatusColors
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.cardBackground)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("activity_day_detail_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatShortDate(dateKey),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = colors.primaryText
            )
            val badgeLabel = when {
                swept -> stringResource(R.string.stats_day_detail_sweep)
                frozen -> stringResource(R.string.stats_day_detail_frozen)
                wonGames.isNotEmpty() -> stringResource(R.string.stats_day_detail_partial, wonGames.size, totalTracked)
                else -> stringResource(R.string.stats_day_detail_none)
            }
            val badgeBg = when {
                swept -> statusColors.sweepGold.copy(alpha = 0.2f)
                frozen -> statusColors.freezeAccent.copy(alpha = 0.2f)
                wonGames.isNotEmpty() -> statusColors.successBg
                else -> colors.pillInactiveBg
            }
            val badgeColor = when {
                swept -> statusColors.sweepText
                frozen -> statusColors.freezeText
                wonGames.isNotEmpty() -> statusColors.successText
                else -> colors.secondaryText
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    maxLines = 1
                )
            }
        }

        if (wonGames.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                wonGames.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(entry.accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(entry.accentColor)
                        )
                        Text(
                            text = entry.title,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HeatmapGameRow(
    entry: GameMenuEntry,
    days: List<CalendarDayInfo>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    emptyCellColor: Color,
    labelColor: Color,
    selectedDateKey: String?,
    onSelectDay: (String) -> Unit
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.forEach { day ->
                val won = day.dateKey in streak.recentWinDates
                val isSelected = selectedDateKey == day.dateKey
                val cellCd = stringResource(
                    if (won) R.string.cd_activity_game_day_won else R.string.cd_activity_game_day_incomplete,
                    entry.title,
                    formatShortDate(day.dateKey)
                )
                Box(
                    modifier = Modifier
                        .width(HeatmapColumnTouchWidth)
                        .defaultMinSize(minHeight = HeatmapRowTouchHeight)
                        .semantics { contentDescription = cellCd }
                        .clickable(role = Role.Button) { onSelectDay(day.dateKey) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (won) entry.accentColor else emptyCellColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.dp, labelColor, RoundedCornerShape(4.dp))
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }
        }
    }
}

internal fun formatShortDate(dateKey: String): String {
    if (dateKey.length != 10) return dateKey
    val month = dateKey.substring(5, 7).toIntOrNull() ?: return dateKey
    val day = dateKey.substring(8, 10).toIntOrNull() ?: return dateKey
    if (month !in 1..12) return dateKey
    val shortMonths = java.text.DateFormatSymbols.getInstance().shortMonths
    val monthName = shortMonths.getOrNull(month - 1)?.takeIf { it.isNotBlank() } ?: return dateKey
    return "$monthName $day"
}
