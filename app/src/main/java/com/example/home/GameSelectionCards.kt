package com.example.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.DailyStreakBadge
import com.example.common.rememberArcadeStatusColors
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GameSelectionCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    onLongClick: (() -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val statusColors = rememberArcadeStatusColors(isOledMode)
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val borderWidth = 1.25.dp
    val borderColor = if (isCompletedToday) {
        statusColors.successBorder
    } else {
        colors.cardBorder
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(entry.testTag)
            .clip(shape)
            .background(colors.cardBackground)
            .then(
                if (isCompletedToday) {
                    Modifier.background(
                        statusColors.successAccent.copy(alpha = if (isDark || isOledMode) 0.05f else 0.04f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_play_game, entry.title),
                onClick = onClick,
                onLongClick = onLongClick?.let { callback ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                }
            )
    ) {
        if (showArtwork) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                GameTileArtwork(
                    entry = entry,
                    modifier = Modifier.fillMaxSize()
                )

                if (isCompletedToday) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(statusColors.badgeBackdrop),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_completed_today),
                            tint = statusColors.successAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (entry.isInProgress) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(statusColors.inProgressSolid)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_resume_label),
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                DailyStreakBadge(
                    streak = entry.dailyStreak,
                    isOledMode = isOledMode,
                    isDark = isDark,
                    onClick = onStreakClick,
                    dimWhenUncompleted = true,
                    modifier = Modifier.testTag("${entry.testTag}_streak_badge")
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(entry.accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 92.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCompletedToday) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.home_completed_today),
                                tint = statusColors.successAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = entry.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val statusText = when {
                        isCompletedToday -> stringResource(R.string.home_status_won_today)
                        entry.isInProgress -> stringResource(R.string.home_status_paused)
                        entry.wins > 0 -> stringResource(R.string.home_status_wins_count, entry.wins)
                        else -> stringResource(R.string.home_status_ready)
                    }
                    val statusTextColor = when {
                        isCompletedToday -> statusColors.successText
                        entry.isInProgress -> statusColors.inProgressText
                        else -> colors.secondaryText
                    }
                    Text(
                        text = statusText,
                        fontSize = 11.5.sp,
                        fontWeight = if (isCompletedToday || entry.isInProgress) FontWeight.Medium else FontWeight.Normal,
                        color = statusTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.isInProgress) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusColors.inProgressSolid)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = stringResource(R.string.home_resume_label),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                    DailyStreakBadge(
                        streak = entry.dailyStreak,
                        isOledMode = isOledMode,
                        isDark = isDark,
                        onClick = onStreakClick,
                        dimWhenUncompleted = true,
                        modifier = Modifier.testTag("${entry.testTag}_streak_badge")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactGameRowCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    onLongClick: (() -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val statusColors = rememberArcadeStatusColors(isOledMode)
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val borderWidth = 1.25.dp
    val borderColor = if (isCompletedToday) {
        statusColors.successBorder
    } else {
        colors.cardBorder
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(entry.testTag)
            .clip(shape)
            .background(colors.cardBackground)
            .then(
                if (isCompletedToday) {
                    Modifier.background(
                        statusColors.successAccent.copy(alpha = if (isDark || isOledMode) 0.05f else 0.04f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_play_game, entry.title),
                onClick = onClick,
                onLongClick = onLongClick?.let { callback ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                }
            )
            .padding(
                horizontal = if (showArtwork) 8.dp else 12.dp,
                vertical = if (showArtwork) 8.dp else 12.dp
            )
            .defaultMinSize(minHeight = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showArtwork) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                GameTileArtwork(
                    entry = entry,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCompletedToday) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(statusColors.badgeBackdrop),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_completed_today),
                            tint = statusColors.successAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else if (isCompletedToday) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.home_completed_today),
                tint = statusColors.successAccent,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(entry.accentColor)
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = entry.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (entry.isInProgress) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColors.inProgressSolid)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_resume_label),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        DailyStreakBadge(
            streak = entry.dailyStreak,
            isOledMode = isOledMode,
            isDark = isDark,
            onClick = onStreakClick,
            dimWhenUncompleted = true,
            modifier = Modifier.testTag("${entry.testTag}_streak_badge")
        )
    }
}
