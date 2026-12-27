package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun DailyChallengeHudChip(
    isDailyChallenge: Boolean,
    isCompletedToday: Boolean,
    isOledMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFFF59E0B)
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val isDark = LocalIsDarkTheme.current
    val completedGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val pillShape = RoundedCornerShape(999.dp)

    val containerColor = when {
        !isDailyChallenge -> colors.pillInactiveBg.copy(alpha = if (isDark) 0.85f else 0.92f)
        isCompletedToday -> Color(0xFF10B981).copy(alpha = if (isDark) 0.20f else 0.14f)
        else -> accentColor.copy(alpha = if (isDark) 0.20f else 0.14f)
    }
    val borderColor = when {
        !isDailyChallenge -> if (isOledMode) Color(0xFF2D3748) else colors.cardBorder
        isCompletedToday -> Color(0xFF10B981).copy(alpha = 0.72f)
        else -> accentColor.copy(alpha = 0.72f)
    }
    val contentColor = when {
        !isDailyChallenge -> colors.secondaryText
        isCompletedToday -> completedGreen
        else -> accentColor
    }

    val cdText = when {
        !isDailyChallenge -> stringResource(R.string.daily_challenge_status_random)
        isCompletedToday -> stringResource(R.string.cd_daily_challenge_active_done)
        else -> stringResource(R.string.cd_daily_challenge_active)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) {
                contentDescription = cdText
            }
            .clip(pillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("daily_challenge_hud_chip"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(28.dp)
                .clip(pillShape)
                .background(containerColor)
                .border(1.dp, borderColor, pillShape)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = when {
                    isDailyChallenge && isCompletedToday -> Icons.Default.Check
                    isDailyChallenge -> Icons.Default.DateRange
                    else -> AppIcons.Shuffle
                },
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.5.dp)
            )
            Text(
                text = stringResource(
                    if (isDailyChallenge) R.string.daily_challenge_chip_label else R.string.daily_challenge_chip_random_label
                ),
                fontSize = 11.sp,
                fontWeight = if (isDailyChallenge) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DailyChallengeDialog(
    gameTitle: String,
    variantLabel: String,
    dateKey: String,
    isDailyModeActive: Boolean,
    todayRecord: DailyChallengeRecord?,
    isOledMode: Boolean,
    onPlayDaily: () -> Unit,
    onPlayRandom: () -> Unit,
    onDismiss: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    isDailyLockedOutToday: Boolean = false,
    lockedOutMessage: String? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val shortDate = DailyChallengeSeeds.formatShortDailyDate(dateKey)
    val completedGreen = Color(0xFF10B981)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.daily_challenge_dialog_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = colors.primaryText
                    )
                    Text(
                        text = "$gameTitle • $variantLabel • $shortDate",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.secondaryText
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_challenge_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (isDailyModeActive) accentColor.copy(alpha = 0.14f) else colors.cardBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDailyModeActive) accentColor.copy(alpha = 0.5f) else colors.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isDailyModeActive) AppIcons.AutoAwesome else AppIcons.Shuffle,
                            contentDescription = null,
                            tint = if (isDailyModeActive) accentColor else colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isDailyModeActive) {
                                stringResource(R.string.daily_challenge_status_daily, shortDate)
                            } else {
                                stringResource(R.string.daily_challenge_status_random)
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.daily_challenge_dialog_desc),
                    fontSize = 13.5.sp,
                    color = colors.secondaryText,
                    lineHeight = 19.sp
                )

                if (todayRecord != null) {
                    val details = buildList {
                        todayRecord.bestTimeSeconds?.let {
                            add(stringResource(R.string.daily_challenge_best_time, formatGameTime(it)))
                        }
                        todayRecord.lastGuessesUsed?.let {
                            add(stringResource(R.string.daily_challenge_guesses_used, it))
                        }
                        todayRecord.lastMoves?.let {
                            add(stringResource(R.string.daily_challenge_moves_used, it))
                        }
                        if (todayRecord.completions > 1) {
                            add(stringResource(R.string.daily_challenge_completions_count, todayRecord.completions))
                        }
                    }
                    Surface(
                        color = completedGreen.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, completedGreen.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = completedGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.daily_challenge_completed_today),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = completedGreen
                                )
                                if (details.isNotEmpty()) {
                                    Text(
                                        text = details.joinToString(" • "),
                                        fontSize = 12.sp,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                        }
                    }
                } else if (isDailyLockedOutToday && !lockedOutMessage.isNullOrBlank()) {
                    val lockedAmber = Color(0xFFF59E0B)
                    Surface(
                        color = lockedAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, lockedAmber.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = lockedOutMessage,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = colors.primaryText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isDailyLockedOutToday) {
                    Button(
                        onClick = onPlayDaily,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("daily_challenge_play_daily_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (todayRecord != null || isDailyModeActive) {
                                stringResource(R.string.daily_challenge_action_replay_daily)
                            } else {
                                stringResource(R.string.daily_challenge_action_play_daily)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onPlayRandom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("daily_challenge_play_random_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDailyModeActive) {
                                stringResource(R.string.daily_challenge_action_switch_random)
                            } else {
                                stringResource(R.string.daily_challenge_action_play_random)
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = onPlayRandom,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("daily_challenge_play_random_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.daily_challenge_action_play_random),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("daily_challenge_close_button")
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        },
        dismissButton = null
    )
}

@Composable
fun DailyChallengeSettingsRow(
    isDailyChallenge: Boolean,
    isCompletedToday: Boolean = false,
    onSelectDaily: () -> Unit,
    onSelectRandom: () -> Unit,
    titleColor: Color,
    subTextColor: Color,
    modifier: Modifier = Modifier
) {
    val todayShort = DailyChallengeSeeds.formatShortDailyDate(DailyChallengeSeeds.currentDailyDateKey())
    val dailyLabel = stringResource(R.string.daily_challenge_settings_daily_label)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.daily_challenge_settings_title),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor
        )
        Text(
            text = stringResource(R.string.daily_challenge_settings_subtitle, todayShort),
            fontSize = 12.sp,
            color = subTextColor
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isSelectedDaily = isDailyChallenge
            val dailyBg = if (isSelectedDaily) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
            val dailyBorder = if (isSelectedDaily) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dailyBg)
                    .border(if (isSelectedDaily) 1.5.dp else 1.dp, dailyBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onSelectDaily)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("settings_mode_daily_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSelectedDaily) MaterialTheme.colorScheme.primary else titleColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = dailyLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    fontWeight = if (isSelectedDaily) FontWeight.Bold else FontWeight.Medium,
                    color = titleColor
                )
            }

            val isSelectedRandom = !isDailyChallenge
            val randomBg = if (isSelectedRandom) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
            val randomBorder = if (isSelectedRandom) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(randomBg)
                    .border(if (isSelectedRandom) 1.5.dp else 1.dp, randomBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onSelectRandom)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("settings_mode_random_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = AppIcons.Shuffle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSelectedRandom) MaterialTheme.colorScheme.primary else titleColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.daily_challenge_settings_random_label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    fontWeight = if (isSelectedRandom) FontWeight.Bold else FontWeight.Medium,
                    color = titleColor
                )
            }
        }
    }
}
