package com.example.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R

/**
 * Minesweeper-style top HUD shared by arcade games:
 * - Top row: Left LED counter, center Smiley reset button, right LED timer
 * - Action row: Back to menu, game title, Settings, Stats
 */
@Composable
fun ArcadeGameHUD(
    title: String,
    leftCounterValue: Int,
    leftCounterTag: String,
    timerSeconds: Int,
    status: GameStatus,
    isOledMode: Boolean,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
    onReplayDeal: (() -> Unit)? = null,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    isPaused: Boolean = false,
    onTogglePause: (() -> Unit)? = null,
    showTimer: Boolean = true,
    showLeftCounter: Boolean = true,
    leftCounterLabel: String = stringResource(R.string.hud_label_left),
    leftCounterIsWarning: Boolean = false,
    landscapeActionsContent: (@Composable RowScope.() -> Unit)? = null,
    subRowLeftContent: (@Composable RowScope.(isCondensed: Boolean) -> Unit)? = null,
    subRowRightContent: (@Composable RowScope.(isCondensed: Boolean) -> Unit)? = null,
    subRowContent: (@Composable () -> Unit)? = null,
    isDailyChallenge: Boolean = false,
    isDailyChallengeCompletedToday: Boolean = false,
    onOpenDailyChallenge: (() -> Unit)? = null,
    highlightResetPulse: Boolean = false
) {
    val colors = rememberArcadeThemeColors(isOledMode, boardTheme)
    val appSettings by AppSettingsStore.settings.collectAsStateWithLifecycle()
    var showRestartConfirmDialog by remember { mutableStateOf(false) }
    val handleResetAction: () -> Unit = {
        when {
            onReplayDeal != null && status != GameStatus.READY -> showRestartConfirmDialog = true
            status == GameStatus.RUNNING && appSettings.confirmRestartInProgress -> showRestartConfirmDialog = true
            else -> onResetClick()
        }
    }
    val isLandscape = rememberIsLandscapeLayout()

    val backCd = stringResource(R.string.cd_back_to_games)
    val resumeCd = stringResource(R.string.cd_resume_game)
    val pauseCd = stringResource(R.string.cd_pause_game)
    val statsCd = stringResource(R.string.cd_game_statistics)
    val settingsCd = stringResource(R.string.cd_game_settings)
    val timeLabel = stringResource(R.string.hud_label_time)

    if (isLandscape) {
        // Single-row compact HUD in landscape to maximize vertical board space
        Layout(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backCd,
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }

                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .weight(1f, fill = false)
                    )

                    if (onTogglePause != null && (status == GameStatus.RUNNING || isPaused)) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_game_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else AppIcons.Pause,
                                contentDescription = if (isPaused) resumeCd else pauseCd,
                                modifier = Modifier.size(20.dp),
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else colors.primaryText
                            )
                        }
                    }

                    if (onOpenDailyChallenge != null) {
                        DailyChallengeHudChip(
                            isDailyChallenge = isDailyChallenge,
                            isCompletedToday = isDailyChallengeCompletedToday,
                            isOledMode = isOledMode,
                            onClick = onOpenDailyChallenge,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.BarChart,
                            contentDescription = statsCd,
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = settingsCd,
                            modifier = Modifier.size(20.dp),
                            tint = colors.primaryText
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (showLeftCounter) {
                        DigitalCounter(
                            value = leftCounterValue,
                            testTag = leftCounterTag,
                            label = leftCounterLabel,
                            isWarning = leftCounterIsWarning,
                            isOledMode = isOledMode,
                            compact = true
                        )
                    }

                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction,
                        highlightPulse = highlightResetPulse
                    )

                    if (showTimer) {
                        DigitalCounter(
                            value = timerSeconds,
                            testTag = "counter_timer",
                            label = timeLabel,
                            isTimeFormat = true,
                            isOledMode = isOledMode,
                            compact = true
                        )
                    }
                }

                if (landscapeActionsContent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                    ) {
                        landscapeActionsContent?.invoke(this)
                    }
                }
            }
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val centerPlaceable = measurables[1].measure(constraints.copy(minWidth = 0))
            val maxRightWidth = (totalWidth - centerPlaceable.width).coerceAtLeast(0)
            val rightPlaceable = measurables.getOrNull(2)?.measure(
                constraints.copy(minWidth = 0, maxWidth = maxRightWidth)
            )
            val rightWidth = rightPlaceable?.width ?: 0
            val idealCenterX = ((totalWidth - centerPlaceable.width) / 2).coerceAtLeast(0)
            val maxCenterXForRight = (totalWidth - centerPlaceable.width - rightWidth).coerceAtLeast(0)
            val leftNaturalWidth = measurables[0].maxIntrinsicWidth(constraints.maxHeight)
            val centerX = minOf(maxOf(idealCenterX, leftNaturalWidth), maxCenterXForRight)
            val leftPlaceable = measurables[0].measure(
                constraints.copy(minWidth = 0, maxWidth = centerX.coerceAtLeast(0))
            )
            val height = maxOf(
                leftPlaceable.height,
                centerPlaceable.height,
                rightPlaceable?.height ?: 0
            )
            layout(totalWidth, height) {
                leftPlaceable.placeRelative(0, (height - leftPlaceable.height) / 2)
                centerPlaceable.placeRelative(centerX, (height - centerPlaceable.height) / 2)
                rightPlaceable?.placeRelative(totalWidth - rightWidth, (height - rightPlaceable.height) / 2)
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(colors.hudBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Navigation + Quick settings bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backCd,
                            tint = colors.primaryText
                        )
                    }

                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onTogglePause != null && (status == GameStatus.RUNNING || isPaused)) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_game_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else AppIcons.Pause,
                                contentDescription = if (isPaused) resumeCd else pauseCd,
                                tint = if (isPaused) MaterialTheme.colorScheme.primary else colors.primaryText
                            )
                        }
                    }

                    if (onOpenDailyChallenge != null) {
                        DailyChallengeHudChip(
                            isDailyChallenge = isDailyChallenge,
                            isCompletedToday = isDailyChallengeCompletedToday,
                            isOledMode = isOledMode,
                            onClick = onOpenDailyChallenge,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.BarChart,
                            contentDescription = statsCd,
                            tint = colors.primaryText
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = settingsCd,
                            tint = colors.primaryText
                        )
                    }
                }
            }

            val hasCountersRow = showLeftCounter || showTimer
            val hasStructuredSubRow =
                subRowLeftContent != null || subRowRightContent != null
            if (hasCountersRow) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (showLeftCounter) {
                        DigitalCounter(
                            value = leftCounterValue,
                            testTag = leftCounterTag,
                            label = leftCounterLabel,
                            isWarning = leftCounterIsWarning,
                            isOledMode = isOledMode,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }

                    if (showTimer) {
                        DigitalCounter(
                            value = timerSeconds,
                            testTag = "counter_timer",
                            label = timeLabel,
                            isTimeFormat = true,
                            isOledMode = isOledMode,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }

            if (hasStructuredSubRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        subRowLeftContent?.invoke(this, true)
                    }
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GameResetButton(
                            status = status,
                            isOledMode = isOledMode,
                            onClick = handleResetAction,
                            highlightPulse = highlightResetPulse
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        subRowRightContent?.invoke(this, true)
                    }
                }
            } else if (subRowContent != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    ) {
                        subRowContent()
                    }
                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction,
                        modifier = Modifier.align(Alignment.Center),
                        highlightPulse = highlightResetPulse
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GameResetButton(
                        status = status,
                        isOledMode = isOledMode,
                        onClick = handleResetAction,
                        highlightPulse = highlightResetPulse
                    )
                }
            }
        }
    }

    if (showRestartConfirmDialog) {
        if (onReplayDeal != null) {
            DealResetDialog(
                gameTitle = title,
                isInProgress = status == GameStatus.RUNNING,
                isOledMode = isOledMode,
                onNewDeal = {
                    showRestartConfirmDialog = false
                    onResetClick()
                },
                onReplayDeal = {
                    showRestartConfirmDialog = false
                    onReplayDeal()
                },
                onDismiss = { showRestartConfirmDialog = false }
            )
        } else {
            RestartConfirmationDialog(
                gameTitle = title,
                isOledMode = isOledMode,
                onConfirm = {
                    showRestartConfirmDialog = false
                    onResetClick()
                },
                onDismiss = { showRestartConfirmDialog = false }
            )
        }
    }
}
