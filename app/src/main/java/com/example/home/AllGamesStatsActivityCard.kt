package com.example.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.AppIcons
import com.example.common.ArcadeStatusColors
import com.example.common.ArcadeThemeColors
import com.example.common.DailyStreak
import com.example.common.EpochDayCalendar
import com.example.common.formatTimeUntilMidnight
import com.example.common.rememberArcadeStatusColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

private data class CalendarDayInfo(
    val dateKey: String,
    val epochDay: Long,
    val dayLetter: String,
    val dayNumber: String,
    val isToday: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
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
    var showThirtyDays by remember { mutableStateOf(false) }
    var selectedDateKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val statusColors = rememberArcadeStatusColors()
    val colorblindMode = LocalColorblindMode.current
    val todayEpochDay = remember(nowMillis) { EpochDayCalendar.currentLocalEpochDay(nowMillis) }
    val dayCount = if (showThirtyDays) 30 else 7
    val days = remember(todayEpochDay, dayCount) {
        List(dayCount) { idx ->
            val epochDay = todayEpochDay - ((dayCount - 1) - idx).toLong()
            val dateKey = EpochDayCalendar.epochDayToDateString(epochDay)
            CalendarDayInfo(
                dateKey = dateKey,
                epochDay = epochDay,
                dayLetter = EpochDayCalendar.dayOfWeekLetter(epochDay),
                dayNumber = dateKey.substring(8, 10).trimStart('0').ifEmpty { "0" },
                isToday = idx == dayCount - 1
            )
        }
    }

    val sweepCount = days.count { day -> day.dateKey in dailySweepStreak.recentWinDates }
    val cardShape = RoundedCornerShape(10.dp)
    val emptyCellColor = if (isDark) Color(0xFF1F2937) else Color(0xFFE2E8F0)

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (showThirtyDays) R.string.stats_past_30_days else R.string.stats_past_7_days
                    ),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.primaryText
                )
                Text(
                    text = if (showThirtyDays) {
                        stringResource(R.string.stats_sweeps_ratio_30d, sweepCount)
                    } else {
                        stringResource(R.string.stats_sweeps_ratio, sweepCount)
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sweepCount > 0) statusColors.sweepText else colors.secondaryText
                )
            }

            // 7D / 30D range toggle
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.cardBackground)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RangeToggleChip(
                    label = stringResource(R.string.stats_range_7d),
                    selected = !showThirtyDays,
                    colors = colors,
                    testTag = "stats_range_7d_button",
                    onClick = {
                        showThirtyDays = false
                        val minSevenDayKey = EpochDayCalendar.epochDayToDateString(todayEpochDay - 6L)
                        val maxSevenDayKey = EpochDayCalendar.epochDayToDateString(todayEpochDay)
                        val currentSelected = selectedDateKey
                        if (currentSelected != null &&
                            (currentSelected < minSevenDayKey || currentSelected > maxSevenDayKey)
                        ) {
                            selectedDateKey = null
                        }
                    }
                )
                RangeToggleChip(
                    label = stringResource(R.string.stats_range_30d),
                    selected = showThirtyDays,
                    colors = colors,
                    testTag = "stats_range_30d_button",
                    onClick = { showThirtyDays = true }
                )
            }
        }

        val context = LocalContext.current
        val resetLabel = remember(context, nowMillis) { formatTimeUntilMidnight(context, nowMillis) }
        Text(
            text = resetLabel,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = colors.secondaryText,
            modifier = Modifier.testTag("all_games_reset_countdown")
        )

        if (!showThirtyDays) {
            // Weekday headers (tappable to pick any day)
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
                        val isSelected = selectedDateKey == day.dateKey
                        val dayCd = stringResource(R.string.cd_activity_day, formatShortDate(day.dateKey))
                        Text(
                            text = day.dayLetter,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = if (day.isToday || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = when {
                                isSelected -> statusColors.sweepText
                                day.isToday -> MaterialTheme.colorScheme.primary
                                else -> colors.secondaryText
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .width(14.dp)
                                .semantics { contentDescription = dayCd }
                                .clickable(role = Role.Button) {
                                    selectedDateKey = if (isSelected) null else day.dateKey
                                }
                                .padding(vertical = 4.dp)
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
                    days.forEach { day ->
                        val swept = day.dateKey in dailySweepStreak.recentWinDates
                        val frozen = !swept && day.dateKey in dailySweepStreak.frozenDates
                        val someWon = games.any { entry ->
                            val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                            day.dateKey in streak.recentWinDates
                        }
                        val isSelected = selectedDateKey == day.dateKey
                        val dayCd = stringResource(R.string.cd_activity_day, formatShortDate(day.dateKey))
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        swept -> statusColors.sweepGold
                                        frozen -> statusColors.freezeAccent
                                        someWon -> statusColors.sweepPartialBg
                                        else -> emptyCellColor
                                    }
                                )
                                .then(
                                    when {
                                        isSelected -> Modifier.border(
                                            1.5.dp,
                                            colors.primaryText,
                                            RoundedCornerShape(4.dp)
                                        )
                                        day.isToday && !swept -> Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            RoundedCornerShape(4.dp)
                                        )
                                        else -> Modifier
                                    }
                                )
                                .semantics { contentDescription = dayCd }
                                .clickable(role = Role.Button) {
                                    selectedDateKey = if (isSelected) null else day.dateKey
                                }
                                .testTag("activity_day_${day.dateKey}"),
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
                    labelColor = colors.secondaryText,
                    selectedDateKey = selectedDateKey,
                    onSelectDay = { key -> selectedDateKey = if (selectedDateKey == key) null else key }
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
                        labelColor = colors.secondaryText,
                        selectedDateKey = selectedDateKey,
                        onSelectDay = { key -> selectedDateKey = if (selectedDateKey == key) null else key }
                    )
                }
            }
        } else {
            // 30-Day Rolling Grid (6 columns x 5 rows)
            val rows = remember(days) { days.chunked(6) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .testTag("thirty_day_activity_grid"),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rows.forEach { rowDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowDays.forEach { day ->
                            val swept = day.dateKey in dailySweepStreak.recentWinDates
                            val frozen = !swept && day.dateKey in dailySweepStreak.frozenDates
                            val wonCount = games.count { entry ->
                                val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                                day.dateKey in streak.recentWinDates
                            }
                            val isSelected = selectedDateKey == day.dateKey
                            val intensityAlpha = when {
                                wonCount == 0 -> 0f
                                trackedGameDestinations.isEmpty() -> 0.5f
                                else -> (0.28f + 0.55f * (wonCount.toFloat() / trackedGameDestinations.size.coerceAtLeast(1))).coerceAtMost(0.85f)
                            }
                            val bgColor = when {
                                swept -> statusColors.sweepGold
                                frozen -> statusColors.freezeAccent
                                wonCount > 0 -> statusColors.successAccent.copy(alpha = intensityAlpha)
                                else -> emptyCellColor
                            }
                            val fgColor = when {
                                swept -> Color(0xFF0F172A)
                                frozen -> Color.White
                                wonCount > 0 && intensityAlpha > 0.5f && !isDark -> Color.White
                                else -> colors.primaryText
                            }
                            val dayCd = stringResource(R.string.cd_activity_day, formatShortDate(day.dateKey))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.15f)
                                    .defaultMinSize(minHeight = 32.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(bgColor)
                                    .then(
                                        when {
                                            isSelected -> Modifier.border(2.dp, colors.primaryText, RoundedCornerShape(7.dp))
                                            day.isToday -> Modifier.border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(7.dp)
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .semantics { contentDescription = dayCd }
                                    .clickable(role = Role.Button) {
                                        selectedDateKey = if (isSelected) null else day.dateKey
                                    }
                                    .testTag("activity_day_${day.dateKey}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.dayNumber,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (day.isToday || swept || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = fgColor,
                                        maxLines = 1
                                    )
                                    if (frozen) {
                                        Icon(
                                            imageVector = AppIcons.AcUnit,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    } else if (swept && colorblindMode) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF0F172A),
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected day details or subtle hint
        AnimatedVisibility(
            visible = selectedDateKey != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            selectedDateKey?.let { dateKey ->
                val swept = dateKey in dailySweepStreak.recentWinDates
                val frozen = !swept && dateKey in dailySweepStreak.frozenDates
                val wonGames = games.filter { entry ->
                    val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                    dateKey in streak.recentWinDates
                }
                SelectedDayDetailCard(
                    dateKey = dateKey,
                    swept = swept,
                    frozen = frozen,
                    wonGames = wonGames,
                    totalTracked = trackedGameDestinations.size.coerceAtLeast(1),
                    colors = colors,
                    statusColors = statusColors
                )
            }
        }

        if (selectedDateKey == null) {
            Text(
                text = stringResource(R.string.stats_day_detail_hint),
                fontSize = 10.sp,
                color = colors.secondaryText.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun RangeToggleChip(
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
private fun SelectedDayDetailCard(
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
private fun HeatmapGameRow(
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
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
                        .semantics { contentDescription = cellCd }
                        .clickable(role = Role.Button) { onSelectDay(day.dateKey) }
                )
            }
        }
    }
}

private fun formatShortDate(dateKey: String): String {
    if (dateKey.length != 10) return dateKey
    val month = dateKey.substring(5, 7).toIntOrNull() ?: return dateKey
    val day = dateKey.substring(8, 10).toIntOrNull() ?: return dateKey
    if (month !in 1..12) return dateKey
    val shortMonths = java.text.DateFormatSymbols.getInstance().shortMonths
    val monthName = shortMonths.getOrNull(month - 1)?.takeIf { it.isNotBlank() } ?: return dateKey
    return "$monthName $day"
}
