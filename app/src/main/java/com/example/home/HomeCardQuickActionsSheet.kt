package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.AppIcons
import com.example.common.darkenForWhiteText
import com.example.common.rememberArcadeStatusColors
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeCardQuickActionsSheet(
    entry: GameMenuEntry,
    isTrackedInDailySweep: Boolean,
    canRemoveFromDailySweep: Boolean,
    canMoveToTop: Boolean,
    isOledMode: Boolean,
    onPlay: () -> Unit,
    onViewStreak: () -> Unit,
    onToggleDailySweep: (Boolean) -> Unit,
    onMoveToTop: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = rememberArcadeThemeColors(isOledMode)
    val statusColors = rememberArcadeStatusColors(isOledMode)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val accentSolid = darkenForWhiteText(entry.accentColor)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.dialogSurface,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("home_quick_actions_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = 28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(entry.accentColor)
                )
                Text(
                    text = entry.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                when {
                    isCompletedToday -> StatusPill(
                        label = stringResource(R.string.home_status_won_today),
                        bg = statusColors.successBg,
                        border = statusColors.successBorder,
                        textColor = statusColors.successText
                    )
                    entry.isInProgress -> StatusPill(
                        label = stringResource(R.string.home_status_paused),
                        bg = statusColors.inProgressBg,
                        border = statusColors.inProgressBorder,
                        textColor = statusColors.inProgressText
                    )
                }
            }

            // Mini stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.pillInactiveBg)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickStatItem(
                    label = stringResource(R.string.home_quick_actions_wins_label),
                    value = entry.wins.toString(),
                    colors = colors
                )
                QuickStatItem(
                    label = stringResource(R.string.home_quick_actions_streak_label),
                    value = stringResource(R.string.home_streak_days_short, entry.dailyStreak.currentStreak),
                    colors = colors
                )
                QuickStatItem(
                    label = stringResource(R.string.home_quick_actions_best_label),
                    value = entry.statsSummary.bestTimeSeconds?.let { formatBestTimeCompact(it) }
                        ?: stringResource(R.string.home_quick_actions_no_best),
                    colors = colors
                )
            }

            // Daily Challenge status indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (entry.isDailyChallengeCompletedToday) {
                            statusColors.successBg
                        } else {
                            colors.pillInactiveBg
                        }
                    )
                    .border(
                        1.dp,
                        if (entry.isDailyChallengeCompletedToday) {
                            statusColors.successBorder
                        } else {
                            colors.cardBorder
                        },
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("quick_action_daily_challenge_status"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (entry.isDailyChallengeCompletedToday) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.DateRange
                    },
                    contentDescription = null,
                    tint = if (entry.isDailyChallengeCompletedToday) {
                        statusColors.successAccent
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        if (entry.isDailyChallengeCompletedToday) {
                            R.string.home_daily_challenge_done
                        } else {
                            R.string.home_daily_challenge_open
                        }
                    ),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.isDailyChallengeCompletedToday) {
                        statusColors.successText
                    } else {
                        colors.primaryText
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Primary Play / Resume button
            Button(
                onClick = {
                    onDismiss()
                    onPlay()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (entry.isInProgress) statusColors.inProgressSolid else accentSolid,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("quick_action_play_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (entry.isInProgress) {
                        stringResource(R.string.home_quick_actions_resume, entry.title)
                    } else {
                        stringResource(R.string.home_quick_actions_play, entry.title)
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = colors.cardBorder)

            // Secondary actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onViewStreak()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quick_action_streak_button")
                ) {
                    Icon(
                        imageVector = AppIcons.LocalFireDepartment,
                        contentDescription = null,
                        tint = statusColors.streakAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_quick_actions_streak),
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }

                val toggleEnabled = !isTrackedInDailySweep || canRemoveFromDailySweep
                OutlinedButton(
                    onClick = {
                        onToggleDailySweep(!isTrackedInDailySweep)
                        onDismiss()
                    },
                    enabled = toggleEnabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("quick_action_toggle_sweep_button")
                ) {
                    Icon(
                        imageVector = if (isTrackedInDailySweep) AppIcons.EmojiEvents else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (toggleEnabled) {
                            if (isTrackedInDailySweep) statusColors.sweepGold else statusColors.successAccent
                        } else {
                            colors.secondaryText.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTrackedInDailySweep) {
                            stringResource(R.string.home_quick_actions_remove_sweep)
                        } else {
                            stringResource(R.string.home_quick_actions_include_sweep)
                        },
                        color = if (toggleEnabled) colors.primaryText else colors.secondaryText.copy(alpha = 0.6f),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!toggleEnabled) {
                    Text(
                        text = stringResource(R.string.home_quick_actions_last_tracked_hint),
                        fontSize = 11.5.sp,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (canMoveToTop) {
                    OutlinedButton(
                        onClick = {
                            onMoveToTop()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_action_move_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_quick_actions_move_top),
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickStatItem(
    label: String,
    value: String,
    colors: com.example.common.ArcadeThemeColors
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = colors.primaryText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = colors.secondaryText,
            maxLines = 1
        )
    }
}

private fun formatBestTimeCompact(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins > 0) "${mins}m ${secs.toString().padStart(2, '0')}s" else "${secs}s"
}
