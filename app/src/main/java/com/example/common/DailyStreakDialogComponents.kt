package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
internal fun StreakFlameBadge(
    isOledMode: Boolean,
    badgeSize: Dp,
    iconSize: Dp
) {
    val badgeGradient = if (isOledMode) {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF262626),
                Color(0xFF121212)
            )
        )
    } else {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF2D3748),
                Color(0xFF1A202C)
            )
        )
    }

    Box(
        modifier = Modifier
            .size(badgeSize)
            .clip(CircleShape)
            .background(badgeGradient)
            .border(
                width = 2.dp,
                color = Color(0xFFFF9800).copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.LocalFireDepartment,
            contentDescription = null,
            tint = Color(0xFFFF9800),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
internal fun StreakStatsCard(
    streak: DailyStreak,
    isDark: Boolean,
    isOledMode: Boolean,
    compact: Boolean
) {
    val count = streak.currentStreak
    val cardContainerColor = when {
        isOledMode -> Color(0xFF1E1E1E)
        isDark -> Color(0xFF101318)
        else -> Color(0xFF1A202C)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 16.dp,
                    vertical = if (compact) 10.dp else 12.dp
                ),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.stats_current_streak),
                    fontSize = 11.sp,
                    color = Color(0xFFAAAAAA),
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.streak_count_days,
                            count,
                            stringResource(if (count == 1) R.string.streak_day_singular else R.string.streak_day_plural)
                        ),
                        fontSize = if (compact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFB74D)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.stats_longest_streak),
                    fontSize = 11.sp,
                    color = Color(0xFFAAAAAA),
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.streak_count_days,
                            streak.longestStreak,
                            stringResource(if (streak.longestStreak == 1) R.string.streak_day_singular else R.string.streak_day_plural)
                        ),
                        fontSize = if (compact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD54F)
                    )
                }
            }
        }
    }
}

@Composable
internal fun StreakFreezeCard(
    streak: DailyStreak,
    isDark: Boolean,
    isOledMode: Boolean,
    compact: Boolean
) {
    val iceAccent = Color(0xFF38BDF8)
    val cardBg = when {
        streak.freezeUsedDate != null -> iceAccent.copy(alpha = if (isDark || isOledMode) 0.16f else 0.12f)
        isOledMode -> Color(0xFF161B22)
        isDark -> Color(0xFF0F172A)
        else -> Color(0xFFF0F9FF)
    }
    val cardBorder = if (streak.freezeUsedDate != null) {
        iceAccent.copy(alpha = 0.55f)
    } else {
        iceAccent.copy(alpha = if (isDark || isOledMode) 0.30f else 0.38f)
    }
    val titleTextColor = if (isDark || isOledMode) Color(0xFFE0F2FE) else Color(0xFF0C4A6E)
    val subTextColor = if (isDark || isOledMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val statusText = when {
        streak.freezeUsedDate != null ->
            stringResource(R.string.streak_freeze_used_status)
        streak.freezesAvailable >= streak.maxFreezes ->
            stringResource(R.string.streak_freeze_max_status)
        else -> {
            val d = streak.daysUntilNextFreeze
            val dayWord = stringResource(if (d == 1) R.string.streak_day_singular else R.string.streak_day_plural)
            stringResource(R.string.streak_freeze_next_status, d, dayWord)
        }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
            .testTag("streak_freeze_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 12.dp else 14.dp,
                    vertical = if (compact) 8.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.AcUnit,
                        contentDescription = null,
                        tint = iceAccent,
                        modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                    )
                    Text(
                        text = stringResource(R.string.stats_streak_freeze),
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleTextColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(streak.maxFreezes) { idx ->
                        val active = idx < streak.freezesAvailable
                        Icon(
                            imageVector = AppIcons.AcUnit,
                            contentDescription = null,
                            tint = if (active) iceAccent else subTextColor.copy(alpha = 0.28f),
                            modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                        )
                    }
                    Text(
                        text = "${streak.freezesAvailable}/${streak.maxFreezes}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (streak.freezesAvailable > 0) iceAccent else subTextColor
                    )
                }
            }
            Text(
                text = statusText,
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                lineHeight = if (compact) 13.sp else 15.sp,
                color = if (streak.freezeUsedDate != null) titleTextColor else subTextColor
            )
        }
    }
}

@Composable
internal fun StreakConfirmButton(
    label: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFE65100),
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("close_daily_streak_button")
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
