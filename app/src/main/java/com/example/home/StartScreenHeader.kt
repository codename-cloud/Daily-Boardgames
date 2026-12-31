package com.example.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.AppIcons
import com.example.common.ArcadeThemeColors
import com.example.common.DailyStreak
import com.example.common.darkenForWhiteText
import com.example.common.rememberArcadeStatusColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailySweepHeaderRow(
    dailySweepStreak: DailyStreak,
    completedTodayCount: Int,
    totalTrackedGames: Int,
    nextDailyGame: GameMenuEntry?,
    showDailySweepCelebration: Boolean,
    forcedCompactCards: Boolean,
    isDark: Boolean,
    colors: ArcadeThemeColors,
    onStreakClick: () -> Unit,
    onSweepStatusClick: () -> Unit,
    onPlayNextGame: (GameDestination) -> Unit
) {
    val allCompleted = totalTrackedGames > 0 && completedTodayCount >= totalTrackedGames
    val remainingToday = (totalTrackedGames - completedTodayCount).coerceAtLeast(0)
    val counterPulseScale by animateFloatAsState(
        targetValue = if (showDailySweepCelebration) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
        label = "daily_sweep_pill_pulse"
    )

    val statusColors = rememberArcadeStatusColors(isOledMode = false)
    val hasSweepStreak = dailySweepStreak.currentStreak > 0
    val streakBg = if (hasSweepStreak) statusColors.streakBg else colors.pillInactiveBg
    val streakBorder = if (hasSweepStreak) statusColors.streakBorder else colors.cardBorder
    val streakIconTint = if (hasSweepStreak) statusColors.streakAccent else colors.secondaryText
    val streakTextColor = if (hasSweepStreak) statusColors.streakText else colors.secondaryText

    val sweepBg = if (allCompleted) statusColors.successBg else colors.pillInactiveBg
    val sweepBorder = if (allCompleted) statusColors.successBorder else colors.cardBorder
    val sweepIconTint = if (allCompleted) statusColors.successAccent else colors.secondaryText
    val sweepTextColor = if (allCompleted) statusColors.successText else colors.primaryText
    val sweepLabel = if (allCompleted) {
        stringResource(R.string.home_daily_sweep_complete)
    } else {
        stringResource(R.string.home_games_left, remainingToday)
    }

    val pillSpacing = if (forcedCompactCards) 8.dp else 6.dp
    val pillHorizontalPadding = if (forcedCompactCards) 10.dp else 8.dp
    val nextHorizontalPadding = if (forcedCompactCards) 11.dp else 9.dp
    val pillTextSize = if (forcedCompactCards) 11.5.sp else 11.sp
    val pillIconSize = if (forcedCompactCards) 14.dp else 13.dp

    val streakPillClickLabel = stringResource(
        R.string.cd_view_daily_sweep_streak,
        dailySweepStreak.currentStreak
    )
    val streakFreezesCd = stringResource(
        R.string.cd_streak_freezes_available,
        dailySweepStreak.freezesAvailable
    )
    val sweepPillClickLabel = if (allCompleted) {
        stringResource(R.string.cd_daily_sweep_completed_view)
    } else {
        stringResource(R.string.cd_daily_games_left_view, remainingToday)
    }

    val streakPill: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = streakPillClickLabel,
                    onClick = onStreakClick
                )
                .testTag("home_daily_sweep_streak_pill"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(streakBg)
                    .border(1.dp, streakBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = pillHorizontalPadding, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = AppIcons.LocalFireDepartment,
                    contentDescription = null,
                    tint = streakIconTint,
                    modifier = Modifier.size(pillIconSize)
                )
                Text(
                    text = stringResource(R.string.home_streak_days_short, dailySweepStreak.currentStreak),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = pillTextSize,
                    color = streakTextColor,
                    maxLines = 1,
                    softWrap = false
                )
                if (dailySweepStreak.freezesAvailable > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.AcUnit,
                            contentDescription = streakFreezesCd,
                            tint = statusColors.freezeAccent,
                            modifier = Modifier.size((pillIconSize.value - 1f).dp)
                        )
                        Text(
                            text = dailySweepStreak.freezesAvailable.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (pillTextSize.value - 0.5f).sp,
                            color = statusColors.freezeText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    val sweepPill: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = sweepPillClickLabel,
                    onClick = onSweepStatusClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = counterPulseScale
                        scaleY = counterPulseScale
                    }
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(sweepBg)
                    .border(1.dp, sweepBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = pillHorizontalPadding, vertical = 6.dp)
                    .testTag("home_daily_sweep_status_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = AppIcons.EmojiEvents,
                    contentDescription = null,
                    tint = sweepIconTint,
                    modifier = Modifier.size(pillIconSize)
                )
                Text(
                    text = sweepLabel,
                    fontFamily = if (allCompleted) OutfitFontFamily else JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = pillTextSize,
                    color = sweepTextColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    val nextPill: @Composable (Modifier) -> Unit = { boxModifier ->
        if (nextDailyGame != null) {
            val shortcutLabel = if (nextDailyGame.isInProgress) {
                stringResource(R.string.home_resume_game, nextDailyGame.title)
            } else {
                stringResource(R.string.home_next_game, nextDailyGame.title)
            }
            val nextPillBg = if (nextDailyGame.isInProgress) {
                statusColors.inProgressSolid
            } else {
                darkenForWhiteText(nextDailyGame.accentColor)
            }
            Box(
                modifier = boxModifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = shortcutLabel,
                        onClick = { onPlayNextGame(nextDailyGame.destination) }
                    )
                    .testTag("home_play_next_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(nextPillBg)
                        .padding(horizontal = nextHorizontalPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(pillIconSize + 1.dp)
                    )
                    Text(
                        text = shortcutLabel,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = pillTextSize,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val shouldWrap = forcedCompactCards || maxWidth < 395.dp
        if (shouldWrap) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(pillSpacing, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                streakPill()
                sweepPill()
                if (nextDailyGame != null) {
                    nextPill(Modifier)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(pillSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                streakPill()
                sweepPill()
                if (nextDailyGame != null) {
                    nextPill(Modifier.weight(1f, fill = false))
                }
            }
        }
    }
}

@Composable
internal fun OtherGamesFolderHeader(
    otherGamesCount: Int,
    isExpanded: Boolean,
    colors: ArcadeThemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pausedOtherGamesCount: Int = 0
) {
    val statusColors = rememberArcadeStatusColors()
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "other_games_chevron_rotation"
    )
    val folderShape = RoundedCornerShape(10.dp)
    val toggleLabel = if (isExpanded) {
        stringResource(R.string.cd_collapse_other_games)
    } else {
        stringResource(R.string.cd_expand_other_games)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(folderShape)
            .background(colors.cardBackground)
            .border(1.dp, colors.cardBorder, folderShape)
            .clickable(
                role = Role.Button,
                onClickLabel = toggleLabel,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("other_games_folder_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isExpanded) AppIcons.FolderOpen else AppIcons.Folder,
                contentDescription = null,
                tint = Color(0xFF60A5FA),
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = stringResource(R.string.home_other_games),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = colors.primaryText
                )
                Text(
                    text = stringResource(R.string.home_other_games_subtitle),
                    fontSize = 11.sp,
                    color = colors.secondaryText
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (pausedOtherGamesCount > 0 && !isExpanded) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColors.inProgressBg)
                        .border(1.dp, statusColors.inProgressBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("other_games_paused_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColors.inProgressAccent)
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.home_other_games_paused,
                            pausedOtherGamesCount,
                            pausedOtherGamesCount
                        ),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColors.inProgressText,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.pillInactiveBg)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = otherGamesCount.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.primaryText,
                    modifier = Modifier.testTag("other_games_count")
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) {
                    stringResource(R.string.cd_collapse)
                } else {
                    stringResource(R.string.cd_expand)
                },
                tint = colors.secondaryText,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}
