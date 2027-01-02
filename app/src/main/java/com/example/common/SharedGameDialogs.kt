package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OutfitFontFamily
import com.example.home.GameDestination

/**
 * Shared confirmation dialog for switching difficulty or mode mid-game while
 * [AppSettings.confirmRestartInProgress] is enabled.
 */
@Composable
fun <T> ModeSwitchConfirmationDialog(
    pendingTarget: T?,
    gameTitle: String,
    isOledMode: Boolean,
    labelFor: (T) -> String,
    onConfirmSwitch: (T) -> Unit,
    onDismiss: () -> Unit
) {
    pendingTarget?.let { target ->
        RestartConfirmationDialog(
            gameTitle = gameTitle,
            isOledMode = isOledMode,
            title = stringResource(R.string.dialog_switch_mode_title, labelFor(target)),
            confirmLabel = stringResource(R.string.action_switch),
            onConfirm = {
                onDismiss()
                onConfirmSwitch(target)
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
fun RestartConfirmationDialog(
    gameTitle: String,
    isOledMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.dialog_restart_title, gameTitle),
    message: String = stringResource(R.string.dialog_restart_message),
    confirmLabel: String = stringResource(R.string.action_restart)
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 14.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("confirm_restart_dialog")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_restart_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_restart_accept_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun DealResetDialog(
    gameTitle: String,
    isInProgress: Boolean,
    isOledMode: Boolean,
    onNewDeal: () -> Unit,
    onReplayDeal: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val title = if (isInProgress) {
        stringResource(R.string.dialog_deal_reset_title, gameTitle)
    } else {
        stringResource(R.string.dialog_deal_new_title, gameTitle)
    }
    val message = if (isInProgress) {
        stringResource(R.string.dialog_deal_reset_message)
    } else {
        stringResource(R.string.dialog_deal_new_message)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 14.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("confirm_restart_dialog")
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNewDeal,
                    colors = if (isInProgress) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_restart_accept_button")
                ) {
                    Text(stringResource(R.string.action_new_deal), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onReplayDeal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("confirm_replay_deal_button")
                ) {
                    Text(stringResource(R.string.action_replay_current_deal), fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cancel_restart_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
        dismissButton = null
    )
}

@Composable
fun ResetStatsConfirmationDialog(
    categoryLabel: String?,
    isOledMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val subject = categoryLabel?.takeIf { it.isNotBlank() }?.let {
        stringResource(R.string.dialog_reset_stats_subject, it)
    } ?: stringResource(R.string.dialog_reset_stats_subject_default)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Text(
                text = stringResource(R.string.dialog_reset_stats_title),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_reset_stats_body, subject),
                fontSize = 14.sp,
                color = colors.secondaryText,
                modifier = Modifier.testTag("confirm_reset_stats_dialog")
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_reset_stats_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_reset_stats_button")
            ) {
                Text(stringResource(R.string.action_reset), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ArcadeVictoryDialog(
    title: String,
    subtitle: String,
    isNewBest: Boolean,
    isOledMode: Boolean,
    onPlayAgain: () -> Unit,
    onBackToHome: () -> Unit,
    onDismiss: () -> Unit,
    nextDailyGame: GameDestination? = null,
    onPlayNextGame: ((GameDestination) -> Unit)? = null,
    newBestTimeLabel: String? = null,
    titleIcon: ImageVector = AppIcons.Celebration,
    titleIconTint: Color = Color(0xFFF59E0B),
    primaryButtonColor: Color? = null,
    dialogTestTag: String = "arcade_victory_dialog",
    customContent: (@Composable () -> Unit)? = null,
    detailContent: (@Composable () -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode)
    val primaryBtnColors = if (primaryButtonColor != null) {
        ButtonDefaults.buttonColors(containerColor = primaryButtonColor, contentColor = Color.White)
    } else {
        ButtonDefaults.buttonColors()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = titleIcon,
                    contentDescription = null,
                    tint = titleIconTint,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag(dialogTestTag),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (customContent != null) {
                    customContent()
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isNewBest) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.dialog_new_best_time),
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Icon(
                            imageVector = AppIcons.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (!newBestTimeLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = newBestTimeLabel,
                            color = colors.secondaryText,
                            fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (detailContent != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    detailContent()
                }
            }
        },
        confirmButton = {
            if (nextDailyGame != null && onPlayNextGame != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = { onPlayNextGame(nextDailyGame) },
                        colors = primaryBtnColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("victory_next_game_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_next_game, stringResource(gameTitleResFor(nextDailyGame))),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onBackToHome,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("victory_home_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_games),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = onPlayAgain,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("victory_play_again_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_play_again),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("victory_home_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_games),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = onPlayAgain,
                        colors = primaryBtnColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("victory_play_again_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_play_again),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        },
        dismissButton = null
    )
}

@Composable
fun GamePausedOverlay(
    gameTitle: String,
    timerSeconds: Int,
    isOledMode: Boolean,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    boardTheme: GameBoardTheme = GameBoardTheme.DEFAULT,
    subtitle: String? = null,
    showTimer: Boolean = true,
    onBackToHome: (() -> Unit)? = null
) {
    val colors = rememberArcadeThemeColors(isOledMode, boardTheme)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.screenBackground)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .padding(24.dp)
            .testTag("game_paused_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = colors.cardBackground,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Pause,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.dialog_paused_title, gameTitle),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )

                val formattedTime = formatGameTime(timerSeconds)
                val infoLine = when {
                    !subtitle.isNullOrBlank() && showTimer -> "$subtitle • $formattedTime"
                    !subtitle.isNullOrBlank() -> subtitle
                    showTimer -> stringResource(R.string.dialog_paused_elapsed, formattedTime)
                    else -> null
                }
                if (infoLine != null) {
                    Text(
                        text = infoLine,
                        fontSize = 14.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.action_resume_game), fontWeight = FontWeight.Bold)
                }

                if (onBackToHome != null) {
                    TextButton(
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("paused_back_home_button")
                    ) {
                        Text(stringResource(R.string.action_back_to_games))
                    }
                }
            }
        }
    }
}

fun formatNewBestCaption(
    showTimer: Boolean,
    timeSeconds: Int,
    previousBestSeconds: Int?
): String? {
    val delta = previousBestSeconds?.takeIf { timeSeconds < it }?.let { it - timeSeconds }
    val deltaText = delta?.let { "−${formatGameTime(it)}" }
    return when {
        !showTimer && deltaText != null -> "Best: ${formatGameTime(timeSeconds)} ($deltaText)"
        !showTimer -> "Best: ${formatGameTime(timeSeconds)}"
        deltaText != null -> "$deltaText faster than previous best"
        else -> null
    }
}

