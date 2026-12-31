package com.example.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.R
import com.example.home.GameDestination
import com.example.ui.theme.LocalIsDarkTheme

@Composable
internal fun GameBoardThemeSelectorSection(
    selectedTheme: GameBoardTheme,
    onSelectTheme: (GameBoardTheme) -> Unit,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val isDark = LocalIsDarkTheme.current
    SettingsOptionChipGrid(
        sectionTitle = stringResource(R.string.settings_board_theme_title),
        sectionSubtitle = stringResource(R.string.settings_board_theme_desc),
        sectionTestTag = "game_board_theme_section",
        items = GameBoardTheme.entries,
        selectedItem = selectedTheme,
        onSelectItem = onSelectTheme,
        labelFor = { it.label },
        testTagFor = { "game_board_theme_option_${it.name.lowercase()}" },
        effectiveOledMode = effectiveOledMode,
        titleColor = titleColor,
        subTextColor = subTextColor
    ) { theme ->
        val swatchSurface = if (isDark) theme.swatchDark else theme.swatchLight
        val swatchAccent = if (isDark) theme.darkInkAccent else theme.lightSolidAccent
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(swatchSurface, swatchAccent)
                    )
                )
                .border(
                    1.dp,
                    if (isDark || theme != GameBoardTheme.DEFAULT) {
                        Color.White.copy(alpha = 0.45f)
                    } else {
                        Color(0xFF64748B)
                    },
                    CircleShape
                )
        )
    }
}

@Composable
internal fun HomeOrderAndDailyWinsSection(
    gameOrder: List<GameDestination>,
    dailyWinsGames: Set<GameDestination>,
    onToggleDailyWinsGame: (GameDestination, Boolean) -> Unit,
    onMoveGameOrder: ((GameDestination, Int) -> Unit)?,
    effectiveOledMode: Boolean,
    titleColor: Color,
    subTextColor: Color
) {
    val orderedGames = remember(gameOrder) {
        val unique = gameOrder.distinct()
        unique + GameDestination.entries.filterNot { it in unique }
    }
    val haptics = LocalHapticFeedback.current
    var draggedGame by remember { mutableStateOf<GameDestination?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableIntStateOf(0) }
    val currentOrder by rememberUpdatedState(orderedGames)
    val currentOnMove by rememberUpdatedState(onMoveGameOrder)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_wins_settings_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (onMoveGameOrder != null) {
                stringResource(R.string.settings_home_order_title)
            } else {
                stringResource(R.string.settings_daily_wins_tracker_title)
            },
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = titleColor
        )
        Text(
            text = if (onMoveGameOrder != null) {
                stringResource(R.string.settings_home_order_desc)
            } else {
                stringResource(R.string.settings_daily_wins_tracker_desc)
            },
            fontSize = 12.sp,
            color = subTextColor
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (effectiveOledMode) {
                    Color(0xFF1E1E1E)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                orderedGames.forEachIndexed { index, game ->
                    val isIncluded = game in dailyWinsGames
                    val canToggleOff = !(isIncluded && dailyWinsGames.size <= 1)
                    val isDragging = draggedGame == game
                    val gameTitle = gameTitleFor(game)
                    val dragCd = stringResource(R.string.cd_drag_to_reorder, gameTitle)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isDragging) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .onSizeChanged { size ->
                                if (size.height > 0 && rowHeightPx == 0) {
                                    rowHeightPx = size.height
                                }
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .then(
                                    if (onMoveGameOrder != null) {
                                        Modifier
                                            .semantics { contentDescription = dragCd }
                                            .pointerInput(game) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        draggedGame = game
                                                        dragOffsetY = 0f
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onDragEnd = {
                                                        draggedGame = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggedGame = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val stepPx = rowHeightPx.coerceAtLeast(100).toFloat()
                                                        val idx = currentOrder.indexOf(game)
                                                        if (dragOffsetY > stepPx * 0.65f && idx in 0 until currentOrder.lastIndex) {
                                                            currentOnMove?.invoke(game, 1)
                                                            dragOffsetY -= stepPx
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        } else if (dragOffsetY < -stepPx * 0.65f && idx > 0) {
                                                            currentOnMove?.invoke(game, -1)
                                                            dragOffsetY += stepPx
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                )
                                            }
                                            .testTag("drag_handle_${game.name.lowercase()}")
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(start = if (onMoveGameOrder != null) 4.dp else 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onMoveGameOrder != null) {
                                DragHandleDots(
                                    color = if (isDragging) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        subTextColor.copy(alpha = 0.65f)
                                    }
                                )
                            }
                            Text(
                                text = gameTitle,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            if (onMoveGameOrder != null) {
                                val canMoveUp = index > 0
                                val canMoveDown = index < orderedGames.lastIndex
                                IconButton(
                                    onClick = { onMoveGameOrder(game, -1) },
                                    enabled = canMoveUp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_game_up_${game.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.settings_move_game_up_cd, gameTitle),
                                        tint = if (canMoveUp) titleColor else subTextColor.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveGameOrder(game, 1) },
                                    enabled = canMoveDown,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_game_down_${game.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.settings_move_game_down_cd, gameTitle),
                                        tint = if (canMoveDown) titleColor else subTextColor.copy(alpha = 0.28f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Switch(
                                checked = isIncluded,
                                enabled = canToggleOff,
                                onCheckedChange = { checked ->
                                    onToggleDailyWinsGame(game, checked)
                                },
                                modifier = Modifier.testTag("daily_wins_toggle_${game.name.lowercase()}")
                            )
                        }
                    }
                    if (index < orderedGames.lastIndex) {
                        HorizontalDivider(
                            color = subTextColor.copy(alpha = 0.14f)
                        )
                    }
                }
            }
        }

        if (dailyWinsGames.size <= 1) {
            Text(
                text = stringResource(R.string.settings_min_one_game_active),
                fontSize = 11.sp,
                color = subTextColor
            )
        }
    }
}

@Composable
private fun DragHandleDots(color: Color) {
    Canvas(modifier = Modifier.size(width = 12.dp, height = 18.dp)) {
        val radius = 1.6.dp.toPx()
        val xs = listOf(size.width * 0.28f, size.width * 0.72f)
        val ys = listOf(size.height * 0.2f, size.height * 0.5f, size.height * 0.8f)
        for (y in ys) {
            for (x in xs) {
                drawCircle(color = color, radius = radius, center = Offset(x, y))
            }
        }
    }
}

@Composable
internal fun TutorialActionButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("watch_tutorial_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = AppIcons.HelpOutline,
            contentDescription = null,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun AppUpdatesActionButton(
    availableTag: String?,
    onClick: () -> Unit
) {
    val hasUpdate = availableTag != null
    val statusColors = rememberArcadeStatusColors()
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("open_app_updates_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = AppIcons.SystemUpdate,
            contentDescription = null,
            tint = if (hasUpdate) statusColors.successAccent else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = if (hasUpdate) {
                stringResource(R.string.settings_update_available_tag, availableTag)
            } else {
                stringResource(R.string.settings_github_updates_version, BuildConfig.VERSION_NAME)
            },
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun ResetDailyStreaksSection(
    streaksJustReset: Boolean,
    subTextColor: Color,
    onRequestConfirm: () -> Unit
) {
    OutlinedButton(
        onClick = onRequestConfirm,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("reset_all_daily_streaks_button"),
        shape = RoundedCornerShape(10.dp)
    ) {
        Icon(
            imageVector = AppIcons.RestartAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = stringResource(R.string.settings_reset_all_streaks),
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (streaksJustReset) {
        Text(
            text = stringResource(R.string.settings_streaks_reset_done),
            fontSize = 12.sp,
            color = subTextColor,
            modifier = Modifier
                .padding(top = 6.dp)
                .testTag("streaks_reset_confirmation_text")
        )
    }
}

@Composable
internal fun BackupRestoreSection(
    statusMessage: String?,
    statusIsError: Boolean,
    titleColor: Color,
    subTextColor: Color,
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit,
    isBusy: Boolean = false
) {
    val statusColors = rememberArcadeStatusColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_restore_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_backup_restore_title),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = titleColor
            )
            Text(
                text = stringResource(R.string.settings_backup_restore_desc),
                fontSize = 12.sp,
                color = subTextColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onExportClick,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("export_backup_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = AppIcons.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_export),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onRestoreClick,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("restore_backup_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = AppIcons.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_restore),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                fontSize = 12.sp,
                color = if (statusIsError) MaterialTheme.colorScheme.error else statusColors.successText,
                modifier = Modifier.testTag("backup_status_message")
            )
        }
    }
}
