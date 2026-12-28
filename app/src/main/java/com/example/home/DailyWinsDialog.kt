package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.common.ShareResultActionRow
import com.example.common.ShareResultUtils
import com.example.common.formatTimeUntilMidnight
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.ColorblindSuccessDark
import com.example.ui.theme.ColorblindSuccessLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.common.AppIcons

@Composable
fun DailyWinsDialog(
    trackedGames: List<GameMenuEntry>,
    dailyStreaks: Map<GameDestination, DailyStreak>,
    isOledMode: Boolean,
    sweepStreakCount: Int = 0,
    onSelectGame: (GameDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val totalCount = trackedGames.size
    val completedCount = trackedGames.count { entry ->
        (dailyStreaks[entry.destination] ?: entry.dailyStreak).isWinAwardedToday
    }
    val allCompleted = totalCount > 0 && completedCount >= totalCount
    val remainingCount = (totalCount - completedCount).coerceAtLeast(0)
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val colorblindMode = LocalColorblindMode.current
    val greenAccent = when {
        colorblindMode && isDark -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        else -> Color(0xFF16A34A)
    }
    val greenText = when {
        colorblindMode -> greenAccent
        isDark -> Color(0xFF4ADE80)
        else -> Color(0xFF15803D)
    }
    val progressColor = if (allCompleted) greenAccent else MaterialTheme.colorScheme.primary
    val iconTint = when {
        allCompleted -> when {
            colorblindMode -> greenAccent
            isDark -> Color(0xFF22C55E)
            else -> Color(0xFF15803D)
        }
        else -> Color(0xFFF59E0B)
    }
    val badgeBg = when {
        allCompleted -> greenAccent.copy(alpha = if (isDark) 0.18f else 0.12f)
        else -> colors.pillInactiveBg
    }
    val badgeBorder = when {
        allCompleted -> greenAccent.copy(alpha = if (isDark) 0.5f else 0.35f)
        else -> colors.cardBorder
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val resetLabel = remember(nowMillis) { formatTimeUntilMidnight(nowMillis) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.EmojiEvents,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (allCompleted) R.string.home_daily_sweep_complete else R.string.daily_wins_title
                        ),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            allCompleted -> stringResource(R.string.daily_wins_all_completed)
                            remainingCount == 1 -> stringResource(R.string.daily_wins_left_singular, remainingCount)
                            else -> stringResource(R.string.daily_wins_left_plural, remainingCount)
                        },
                        fontSize = 12.sp,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$completedCount / $totalCount",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = if (allCompleted) greenText else colors.primaryText,
                        modifier = Modifier.testTag("daily_wins_dialog_counter")
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_wins_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = progressColor,
                    trackColor = if (isDark) Color(0xFF1F2937) else Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                val listScrollState = rememberScrollState()
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp)
                            .verticalScroll(listScrollState),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trackedGames.forEach { entry ->
                            val streak = dailyStreaks[entry.destination] ?: entry.dailyStreak
                            val wonToday = streak.isWinAwardedToday
                            val rowBg = if (wonToday) {
                                greenAccent.copy(alpha = if (isDark) 0.12f else 0.08f)
                            } else {
                                colors.cardBackground
                            }
                            val rowBorder = if (wonToday) {
                                greenAccent.copy(alpha = if (isDark) 0.35f else 0.25f)
                            } else {
                                colors.cardBorder
                            }
                            val statusText = when {
                                wonToday -> stringResource(R.string.stats_won_today)
                                entry.isInProgress -> stringResource(R.string.daily_wins_status_in_progress)
                                else -> stringResource(R.string.daily_wins_status_not_started)
                            }
                            val statusColor = when {
                                wonToday -> greenText
                                entry.isInProgress -> entry.accentColor
                                else -> colors.secondaryText
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(rowBg)
                                    .border(1.dp, rowBorder, RoundedCornerShape(10.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(R.string.daily_wins_cd_open_game, entry.title, statusText),
                                        onClick = { onSelectGame(entry.destination) }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("daily_wins_item_${entry.destination.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (wonToday) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        AppIcons.RadioButtonUnchecked
                                    },
                                    contentDescription = stringResource(
                                        if (wonToday) R.string.daily_wins_cd_completed else R.string.daily_wins_cd_incomplete
                                    ),
                                    tint = if (wonToday) greenAccent else entry.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = statusText,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (wonToday || entry.isInProgress) FontWeight.Medium else FontWeight.Normal,
                                        color = statusColor,
                                        maxLines = 1
                                    )
                                }

                                if (!wonToday) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.secondaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (listScrollState.canScrollBackward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(colors.dialogSurface, Color.Transparent)
                                    )
                                )
                        )
                    }

                    if (listScrollState.canScrollForward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(24.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, colors.dialogSurface)
                                    )
                                )
                        )
                    }
                }

                if (completedCount > 0) {
                    val context = LocalContext.current
                    val completedTitles = trackedGames.filter { entry ->
                        (dailyStreaks[entry.destination] ?: entry.dailyStreak).isWinAwardedToday
                    }.map { it.title }
                    val sweepShareText = ShareResultUtils.buildDailySweepShareText(
                        context = context,
                        completedCount = completedCount,
                        totalCount = totalCount,
                        sweepStreak = sweepStreakCount,
                        completedTitles = completedTitles,
                        allCompleted = allCompleted
                    )
                    ShareResultActionRow(
                        shareText = sweepShareText,
                        clipboardLabel = stringResource(R.string.daily_wins_share_clipboard_label),
                        shareTag = "daily_wins_share_button",
                        copyTag = "daily_wins_copy_button",
                        collapsible = true,
                        isOledMode = isOledMode,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = resetLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_wins_reset_countdown")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = if (allCompleted) {
                    ButtonDefaults.buttonColors(
                        containerColor = greenAccent,
                        contentColor = Color.White
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("close_daily_wins_dialog")
            ) {
                Text(
                    text = stringResource(if (allCompleted) R.string.action_awesome else R.string.action_close),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
