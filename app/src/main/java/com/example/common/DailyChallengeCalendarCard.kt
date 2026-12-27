package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.home.GameDestination
import com.example.ui.theme.ColorblindSuccessDark
import com.example.ui.theme.ColorblindSuccessLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme

internal data class DailyCalendarDay(
    val epochDay: Long,
    val dateKey: String,
    val dayOfMonth: Int,
    val inMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

internal data class MonthlyCalendarData(
    val monthLabel: String,
    val firstDateKey: String,
    val lastDateKey: String,
    val daysInMonth: Int,
    val weeks: List<List<DailyCalendarDay>>
)

private val FULL_MONTH_NAMES = arrayOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

/**
 * Builds Sunday-aligned calendar weeks for the Gregorian calendar month containing [todayEpochDay].
 */
internal fun buildMonthlyChallengeCalendar(todayEpochDay: Long): MonthlyCalendarData {
    val todayIso = EpochDayCalendar.epochDayToDateString(todayEpochDay)
    val year = todayIso.substring(0, 4).toInt()
    val month = todayIso.substring(5, 7).toInt().coerceIn(1, 12)

    val firstEpochDay = EpochDayCalendar.civilToEpochDay(year, month, 1)
    val nextMonthYear = if (month == 12) year + 1 else year
    val nextMonth = if (month == 12) 1 else month + 1
    val lastEpochDay = EpochDayCalendar.civilToEpochDay(nextMonthYear, nextMonth, 1) - 1L
    val daysInMonth = (lastEpochDay - firstEpochDay + 1L).toInt()

    // Epoch day 0 (1970-01-01) was Thursday (4); shift so 0 = Sunday, 6 = Saturday.
    val startDow = (((firstEpochDay + 4L) % 7L) + 7L) % 7L
    val endDow = (((lastEpochDay + 4L) % 7L) + 7L) % 7L
    val gridStart = firstEpochDay - startDow
    val gridEnd = lastEpochDay + (6L - endDow)

    val weeks = mutableListOf<List<DailyCalendarDay>>()
    var cursor = gridStart
    while (cursor <= gridEnd) {
        val week = ArrayList<DailyCalendarDay>(7)
        for (i in 0 until 7) {
            val d = cursor + i
            val dateStr = EpochDayCalendar.epochDayToDateString(d)
            val dayNum = dateStr.substring(8, 10).toIntOrNull() ?: 0
            week.add(
                DailyCalendarDay(
                    epochDay = d,
                    dateKey = dateStr,
                    dayOfMonth = dayNum,
                    inMonth = d in firstEpochDay..lastEpochDay,
                    isToday = d == todayEpochDay,
                    isFuture = d > todayEpochDay
                )
            )
        }
        weeks.add(week)
        cursor += 7L
    }

    return MonthlyCalendarData(
        monthLabel = "${FULL_MONTH_NAMES[month - 1]} $year",
        firstDateKey = EpochDayCalendar.epochDayToDateString(firstEpochDay),
        lastDateKey = EpochDayCalendar.epochDayToDateString(lastEpochDay),
        daysInMonth = daysInMonth,
        weeks = weeks
    )
}

private val WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
internal fun DailyChallengeCalendarCard(
    game: GameDestination,
    variantKeys: Set<String>,
    isOledMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        DailyChallengeStore.init(context)
    }

    val records by DailyChallengeStore.records.collectAsStateWithLifecycle()
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val colorblindMode = LocalColorblindMode.current

    val todayEpochDay = DailyChallengeSeeds.currentDailyEpochDay()
    val calendar = remember(todayEpochDay) {
        buildMonthlyChallengeCalendar(todayEpochDay)
    }
    val normalizedVariants = remember(variantKeys) {
        variantKeys.mapTo(mutableSetOf()) { it.trim().uppercase() }
    }
    val completedDates = remember(records, game, normalizedVariants, calendar.firstDateKey, calendar.lastDateKey) {
        records.values
            .asSequence()
            .filter {
                it.game == game &&
                    it.variantKey.uppercase() in normalizedVariants &&
                    it.date in calendar.firstDateKey..calendar.lastDateKey
            }
            .mapTo(mutableSetOf()) { it.date }
    }

    val cardContainer = if (effectiveOled) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val completedFill = when {
        colorblindMode && isDark -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        isDark -> Color(0xFF16A34A)
        else -> Color(0xFF15803D)
    }
    val completedContentColor = if (colorblindMode && isDark) Color(0xFF0F172A) else Color.White
    val incompleteFill = if (effectiveOled) {
        Color(0xFF262626)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    val futureFill = incompleteFill.copy(alpha = incompleteFill.alpha * 0.45f)
    val completedCount = completedDates.size

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_challenge_calendar_card"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_daily_calendar_title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Text(
                        text = calendar.monthLabel,
                        fontSize = 11.sp,
                        color = colors.secondaryText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (completedCount > 0) completedFill.copy(alpha = 0.16f) else incompleteFill,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (completedCount > 0) completedFill.copy(alpha = 0.45f) else Color.Transparent
                    )
                ) {
                    Text(
                        text = stringResource(R.string.stats_daily_calendar_ratio, completedCount, calendar.daysInMonth),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (completedCount > 0) {
                            if (colorblindMode && isDark) ColorblindSuccessDark else if (isDark) Color(0xFF4ADE80) else completedFill
                        } else {
                            colors.secondaryText
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WEEKDAY_HEADERS.forEach { dayLetter ->
                    Text(
                        text = dayLetter,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                calendar.weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { day ->
                            if (!day.inMonth) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val isCompleted = completedDates.contains(day.dateKey)
                                val cellShape = RoundedCornerShape(6.dp)
                                val shortLabel = DailyChallengeSeeds.formatShortDailyDate(day.dateKey)
                                val dayDescription = stringResource(
                                    if (isCompleted) R.string.stats_daily_calendar_cd_completed
                                    else R.string.stats_daily_calendar_cd_incomplete,
                                    shortLabel
                                )
                                val borderModifier = if (day.isToday) {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = if (isCompleted) {
                                            if (colorblindMode && isDark) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f)
                                        } else {
                                            colors.primaryText.copy(alpha = 0.75f)
                                        },
                                        shape = cellShape
                                    )
                                } else if (colorblindMode && isCompleted) {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = completedContentColor.copy(alpha = 0.5f),
                                        shape = cellShape
                                    )
                                } else {
                                    Modifier
                                }
                                val bgColor = when {
                                    isCompleted -> completedFill
                                    day.isFuture -> futureFill
                                    else -> incompleteFill
                                }
                                val textColor = when {
                                    isCompleted -> completedContentColor
                                    day.isToday -> colors.primaryText
                                    day.isFuture -> colors.secondaryText.copy(alpha = 0.45f)
                                    else -> colors.secondaryText
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(cellShape)
                                        .background(bgColor)
                                        .then(borderModifier)
                                        .semantics {
                                            contentDescription = dayDescription
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (isCompleted || day.isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
