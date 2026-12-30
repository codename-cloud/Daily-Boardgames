package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.common.DailyStreakBadge
import com.example.common.rememberArcadeThemeColors
import com.example.ui.theme.ColorblindSuccessDark
import com.example.ui.theme.ColorblindSuccessLight
import com.example.ui.theme.LocalColorblindMode
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun GameSelectionCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true
) {
    val colorblindMode = LocalColorblindMode.current
    val colors = rememberArcadeThemeColors(isOledMode)
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val successColor = when {
        colorblindMode && (isDark || isOledMode) -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        isDark || isOledMode -> Color(0xFF4ADE80)
        else -> Color(0xFF16A34A)
    }
    val successSolid = if (colorblindMode) ColorblindSuccessLight else Color(0xFF16A34A)
    val borderWidth = 1.25.dp
    val borderColor = if (isCompletedToday) {
        successColor.copy(alpha = if (isDark || isOledMode) 0.50f else 0.55f)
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
                        successColor.copy(alpha = if (isDark || isOledMode) 0.05f else 0.04f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_play_game, entry.title),
                onClick = onClick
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
                            .background(if (isDark || isOledMode) Color(0xFF0F172A).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.94f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_completed_today),
                            tint = successColor,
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
                            .background(successSolid)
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
                    .defaultMinSize(minHeight = 82.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCompletedToday) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_completed_today),
                            tint = successColor,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.isInProgress) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(successSolid)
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

@Composable
internal fun CompactGameRowCard(
    entry: GameMenuEntry,
    isOledMode: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true
) {
    val colorblindMode = LocalColorblindMode.current
    val colors = rememberArcadeThemeColors(isOledMode)
    val shape = RoundedCornerShape(12.dp)
    val isCompletedToday = entry.dailyStreak.isWinAwardedToday
    val successColor = when {
        colorblindMode && (isDark || isOledMode) -> ColorblindSuccessDark
        colorblindMode -> ColorblindSuccessLight
        isDark || isOledMode -> Color(0xFF4ADE80)
        else -> Color(0xFF16A34A)
    }
    val successSolid = if (colorblindMode) ColorblindSuccessLight else Color(0xFF16A34A)
    val borderWidth = 1.25.dp
    val borderColor = if (isCompletedToday) {
        successColor.copy(alpha = if (isDark || isOledMode) 0.50f else 0.55f)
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
                        successColor.copy(alpha = if (isDark || isOledMode) 0.05f else 0.04f)
                    )
                } else {
                    Modifier
                }
            )
            .border(borderWidth, borderColor, shape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_play_game, entry.title),
                onClick = onClick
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
                            .background(if (isDark || isOledMode) Color(0xFF0F172A).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.94f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.home_completed_today),
                            tint = successColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else if (isCompletedToday) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.home_completed_today),
                tint = successColor,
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
                        .background(successSolid)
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
