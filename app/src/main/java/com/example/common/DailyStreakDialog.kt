package com.example.common

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar
import kotlinx.coroutines.delay

internal data class DailyStreakDialogCopy(
    val title: String,
    val subtitle: String,
    val buttonLabel: String
)

internal fun resolveDailyStreakDialogCopy(
    streak: DailyStreak,
    isDailySweep: Boolean = false
): DailyStreakDialogCopy {
    val count = streak.currentStreak
    val isAwardedToday = streak.isWinAwardedToday

    if (isDailySweep) {
        return when {
            !isAwardedToday && count == 0 -> DailyStreakDialogCopy(
                title = "Start a Sweep Streak!",
                subtitle = "Complete every tracked game in the same day to earn a Daily Sweep and start your streak!",
                buttonLabel = "Let's Play!"
            )
            !isAwardedToday -> {
                val dayLabel = if (count == 1) "day" else "days"
                DailyStreakDialogCopy(
                    title = "$count-Day Sweep Streak!",
                    subtitle = "You've earned a Daily Sweep $count $dayLabel in a row! Finish all tracked games today to keep it alive.",
                    buttonLabel = "Let's Play!"
                )
            }
            count <= 1 -> DailyStreakDialogCopy(
                title = "Daily Sweep Earned!",
                subtitle = "You completed all tracked games today! Earn a Daily Sweep every day to build your streak.",
                buttonLabel = "Keep it Up!"
            )
            else -> DailyStreakDialogCopy(
                title = "$count-Day Sweep Streak!",
                subtitle = "You've earned a Daily Sweep $count days in a row! Come back tomorrow to keep it going.",
                buttonLabel = "Keep it Up!"
            )
        }
    }

    return when {
        !isAwardedToday && count == 0 -> DailyStreakDialogCopy(
            title = "Start a Streak!",
            subtitle = "Win a board today to light the flame and start your daily streak!",
            buttonLabel = "Let's Play!"
        )
        !isAwardedToday -> {
            val dayLabel = if (count == 1) "day" else "days"
            DailyStreakDialogCopy(
                title = "$count-Day Streak!",
                subtitle = "You've won a board $count $dayLabel in a row! Win a board today to keep the flame alive!",
                buttonLabel = "Let's Play!"
            )
        }
        count <= 1 -> DailyStreakDialogCopy(
            title = "First Win of the Day!",
            subtitle = "You completed your first board today! Win a game every day to keep your streak burning.",
            buttonLabel = "Keep it Up!"
        )
        else -> DailyStreakDialogCopy(
            title = "$count-Day Streak!",
            subtitle = "You've won a board $count days in a row! Come back tomorrow to keep the flame alive.",
            buttonLabel = "Keep it Up!"
        )
    }
}

@Composable
fun DailyStreakBadge(
    streak: DailyStreak,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimWhenUncompleted: Boolean = false
) {
    val count = streak.currentStreak
    val isAwarded = streak.isWinAwardedToday
    val badgeAlpha by animateFloatAsState(
        targetValue = if (dimWhenUncompleted && !isAwarded) 0.45f else 1f,
        label = "daily_streak_badge_alpha"
    )

    Box(
        modifier = modifier
            .testTag("daily_streak_badge")
            .alpha(badgeAlpha)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isAwarded -> Color(0xFFE65100).copy(alpha = 0.25f)
                    isOledMode -> Color(0xFF1E1E1E)
                    isDark -> Color(0xFF334155)
                    else -> Color(0xFFE2E8F0)
                }
            )
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.streak_view_cd, count),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = null,
                tint = if (isAwarded) Color(0xFFFF9800) else if (isDark || isOledMode) Color(0xFF94A3B8) else Color(0xFF64748B),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.stats_days_short, count),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isAwarded) Color(0xFFFF9800) else if (isDark || isOledMode) Color.White else Color(0xFF1E293B)
            )
        }
    }
}

internal fun formatTimeUntilMidnight(nowMillis: Long = System.currentTimeMillis()): String {
    val nextMidnight = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val totalMinutes = ((nextMidnight - nowMillis).coerceAtLeast(0L) / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "Resets in ${hours}h ${minutes}m"
        minutes > 0 -> "Resets in ${minutes}m"
        else -> "Resets in <1m"
    }
}

@Composable
fun DailyStreakDialog(
    streak: DailyStreak,
    isOledMode: Boolean = false,
    gameLabel: String? = null,
    isDailySweep: Boolean = false,
    onDismiss: () -> Unit
) {
    val copy = resolveDailyStreakDialogCopy(streak, isDailySweep = isDailySweep)
    val isDark = LocalIsDarkTheme.current
    val effectiveOled = isDark && isOledMode
    val isLandscape = rememberIsLandscapeLayout()
    val containerColor = if (effectiveOled) Color(0xFF121212) else MaterialTheme.colorScheme.surface
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val resetCountdownText = remember(nowMillis) { formatTimeUntilMidnight(nowMillis) }

    if (isLandscape) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = containerColor,
                tonalElevation = if (effectiveOled) 0.dp else 6.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("daily_streak_dialog")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StreakFlameBadge(
                            isOledMode = effectiveOled,
                            badgeSize = 58.dp,
                            iconSize = 32.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (gameLabel != null) {
                            Text(
                                text = gameLabel.uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                color = Color(0xFFFF9800),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = copy.title,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            textAlign = TextAlign.Center,
                            color = if (effectiveOled) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = copy.subtitle,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            color = if (effectiveOled) Color(0xFFCCCCCC) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StreakStatsCard(
                            streak = streak,
                            isDark = isDark,
                            isOledMode = effectiveOled,
                            compact = true
                        )
                        if (streak.maxFreezes > 0) {
                            StreakFreezeCard(
                                streak = streak,
                                isDark = isDark,
                                isOledMode = effectiveOled,
                                compact = true
                            )
                        }
                        Text(
                            text = resetCountdownText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (effectiveOled) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("daily_streak_reset_countdown")
                        )
                        StreakConfirmButton(
                            label = copy.buttonLabel,
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = containerColor,
            title = null,
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .testTag("daily_streak_dialog"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    StreakFlameBadge(
                        isOledMode = effectiveOled,
                        badgeSize = 80.dp,
                        iconSize = 44.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (gameLabel != null) {
                        Text(
                            text = gameLabel.uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = Color(0xFFFF9800),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Text(
                        text = copy.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        textAlign = TextAlign.Center,
                        color = if (effectiveOled) Color.White else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = copy.subtitle,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        color = if (effectiveOled) Color(0xFFCCCCCC) else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    StreakStatsCard(
                        streak = streak,
                        isDark = isDark,
                        isOledMode = effectiveOled,
                        compact = false
                    )

                    if (streak.maxFreezes > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        StreakFreezeCard(
                            streak = streak,
                            isDark = isDark,
                            isOledMode = effectiveOled,
                            compact = false
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = resetCountdownText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (effectiveOled) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("daily_streak_reset_countdown")
                    )
                }
            },
            confirmButton = {
                StreakConfirmButton(
                    label = copy.buttonLabel,
                    onClick = onDismiss
                )
            }
        )
    }
}

@Composable
private fun StreakFlameBadge(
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
            imageVector = Icons.Default.LocalFireDepartment,
            contentDescription = null,
            tint = Color(0xFFFF9800),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun StreakStatsCard(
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
                        imageVector = Icons.Default.LocalFireDepartment,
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
                        imageVector = Icons.Default.EmojiEvents,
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
private fun StreakFreezeCard(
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
                        imageVector = Icons.Default.AcUnit,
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
                            imageVector = Icons.Default.AcUnit,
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
private fun StreakConfirmButton(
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
