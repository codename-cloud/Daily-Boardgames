package com.example.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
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
private fun rememberDailyStreakDialogCopy(
    streak: DailyStreak,
    isDailySweep: Boolean
): DailyStreakDialogCopy {
    val count = streak.currentStreak
    val isAwardedToday = streak.isWinAwardedToday
    val dayWord = stringResource(if (count == 1) R.string.streak_day_singular else R.string.streak_day_plural)

    if (isDailySweep) {
        return when {
            !isAwardedToday && count == 0 -> DailyStreakDialogCopy(
                title = stringResource(R.string.streak_sweep_start_title),
                subtitle = stringResource(R.string.streak_sweep_start_subtitle),
                buttonLabel = stringResource(R.string.streak_btn_lets_play)
            )
            !isAwardedToday -> DailyStreakDialogCopy(
                title = stringResource(R.string.streak_sweep_count_title, count),
                subtitle = stringResource(R.string.streak_sweep_pending_subtitle, count, dayWord),
                buttonLabel = stringResource(R.string.streak_btn_lets_play)
            )
            count <= 1 -> DailyStreakDialogCopy(
                title = stringResource(R.string.streak_sweep_earned_title),
                subtitle = stringResource(R.string.streak_sweep_earned_subtitle),
                buttonLabel = stringResource(R.string.streak_btn_keep_it_up)
            )
            else -> DailyStreakDialogCopy(
                title = stringResource(R.string.streak_sweep_count_title, count),
                subtitle = stringResource(R.string.streak_sweep_active_subtitle, count),
                buttonLabel = stringResource(R.string.streak_btn_keep_it_up)
            )
        }
    }

    return when {
        !isAwardedToday && count == 0 -> DailyStreakDialogCopy(
            title = stringResource(R.string.streak_game_start_title),
            subtitle = stringResource(R.string.streak_game_start_subtitle),
            buttonLabel = stringResource(R.string.streak_btn_lets_play)
        )
        !isAwardedToday -> DailyStreakDialogCopy(
            title = stringResource(R.string.streak_game_count_title, count),
            subtitle = stringResource(R.string.streak_game_pending_subtitle, count, dayWord),
            buttonLabel = stringResource(R.string.streak_btn_lets_play)
        )
        count <= 1 -> DailyStreakDialogCopy(
            title = stringResource(R.string.streak_game_first_win_title),
            subtitle = stringResource(R.string.streak_game_first_win_subtitle),
            buttonLabel = stringResource(R.string.streak_btn_keep_it_up)
        )
        else -> DailyStreakDialogCopy(
            title = stringResource(R.string.streak_game_count_title, count),
            subtitle = stringResource(R.string.streak_game_active_subtitle, count),
            buttonLabel = stringResource(R.string.streak_btn_keep_it_up)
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
                imageVector = AppIcons.LocalFireDepartment,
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
    val (hours, minutes) = hoursAndMinutesUntilMidnight(nowMillis)
    return when {
        hours > 0 -> "Resets in ${hours}h ${minutes}m"
        minutes > 0 -> "Resets in ${minutes}m"
        else -> "Resets in <1m"
    }
}

private fun hoursAndMinutesUntilMidnight(nowMillis: Long): Pair<Int, Int> {
    val nextMidnight = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val totalMinutes = ((nextMidnight - nowMillis).coerceAtLeast(0L) / 60_000L).toInt()
    return (totalMinutes / 60) to (totalMinutes % 60)
}

@Composable
private fun rememberResetCountdownText(nowMillis: Long): String {
    val (hours, minutes) = remember(nowMillis) { hoursAndMinutesUntilMidnight(nowMillis) }
    return when {
        hours > 0 -> stringResource(R.string.streak_resets_in_hm, hours, minutes)
        minutes > 0 -> stringResource(R.string.streak_resets_in_m, minutes)
        else -> stringResource(R.string.streak_resets_in_lt_1m)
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
    val copy = rememberDailyStreakDialogCopy(streak, isDailySweep = isDailySweep)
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
    val resetCountdownText = rememberResetCountdownText(nowMillis)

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
                            fontFamily = OutfitFontFamily,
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
                        fontFamily = OutfitFontFamily,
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
